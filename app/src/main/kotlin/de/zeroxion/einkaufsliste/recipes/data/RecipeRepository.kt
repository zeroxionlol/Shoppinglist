package de.zeroxion.einkaufsliste.recipes.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.io.File
import java.util.UUID

/** The saved recipes, stored in `rezepte.json`. */
class RecipeRepository private constructor(private val file: File) {

    private val mutex = Mutex()
    private val _recipes = MutableStateFlow(load())
    val recipes: StateFlow<List<Recipe>> = _recipes.asStateFlow()

    /** Creates a new recipe ([id] == null) or changes an existing one. Returns the saved recipe. */
    suspend fun save(
        id: String?,
        name: String,
        ingredients: List<String>,
        url: String?,
        note: String?,
    ): Recipe = mutate { list ->
        val i = if (id == null) -1 else list.indexOfFirst { it.id == id }
        if (i >= 0) {
            list[i] = list[i].copy(name = name.trim(), ingredients = ingredients, url = url, note = note)
            list[i]
        } else {
            Recipe(UUID.randomUUID().toString(), name.trim(), ingredients, System.currentTimeMillis(), url, note)
                .also { list += it }
        }
    }

    suspend fun delete(id: String): Recipe? = mutate { list ->
        val i = list.indexOfFirst { it.id == id }
        if (i >= 0) list.removeAt(i) else null
    }

    /** Undo for [delete]. */
    suspend fun restore(recipe: Recipe) = mutate { list ->
        if (list.none { it.id == recipe.id }) list += recipe
    }

    private suspend fun <T> mutate(block: (MutableList<Recipe>) -> T): T = mutex.withLock {
        val list = _recipes.value.toMutableList()
        val result = block(list)
        _recipes.value = list.toList()
        withContext(Dispatchers.IO) { save(list) }
        result
    }

    private fun load(): List<Recipe> = try {
        if (!file.exists()) {
            emptyList()
        } else {
            val array = JSONArray(file.readText())
            (0 until array.length()).map { Recipe.fromJson(array.getJSONObject(it)) }
        }
    } catch (e: Exception) {
        emptyList()
    }

    private fun save(list: List<Recipe>) {
        val array = JSONArray()
        list.forEach { array.put(it.toJson()) }
        val tmp = File(file.parentFile, file.name + ".tmp")
        tmp.writeText(array.toString())
        if (!tmp.renameTo(file)) {
            file.writeText(array.toString())
            tmp.delete()
        }
    }

    companion object {
        @Volatile
        private var instance: RecipeRepository? = null

        fun get(context: Context): RecipeRepository =
            instance ?: synchronized(this) {
                instance ?: RecipeRepository(File(context.applicationContext.filesDir, "rezepte.json"))
                    .also { instance = it }
            }
    }
}
