package de.zeroxion.einkaufsliste.recipes.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.zeroxion.einkaufsliste.data.ShoppingRepository
import de.zeroxion.einkaufsliste.parsing.ParsedItem
import de.zeroxion.einkaufsliste.recipes.data.Cookidoo
import de.zeroxion.einkaufsliste.recipes.data.Recipe
import de.zeroxion.einkaufsliste.recipes.data.RecipeRepository
import de.zeroxion.einkaufsliste.recipes.logic.CookidooParser
import de.zeroxion.einkaufsliste.recipes.logic.CookidooRecipe
import de.zeroxion.einkaufsliste.recipes.logic.RecipeParser
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.IOException
import java.util.Locale

data class RecipeRow(
    val recipe: Recipe,
    val ingredients: List<ParsedItem>,
    /** How many of its ingredients are open on the shopping list right now. */
    val openOnList: Int,
)

data class RecipesUiState(val rows: List<RecipeRow> = emptyList())

data class RecipeMessage(val text: String, val actionLabel: String? = null, val action: (() -> Unit)? = null)

sealed interface CookidooImport {
    data class Success(val recipe: CookidooRecipe) : CookidooImport
    data class Failure(val message: String) : CookidooImport
}

class RecipesViewModel(
    private val repository: RecipeRepository,
    private val shopping: ShoppingRepository,
) : ViewModel() {

    val uiState: StateFlow<RecipesUiState> = combine(repository.recipes, shopping.items) { recipes, items ->
        val openByRecipe = items.filter { !it.checked && it.recipe != null }.groupingBy { it.recipe!! }.eachCount()
        RecipesUiState(
            rows = recipes
                .sortedBy { it.name.lowercase(Locale.GERMAN) }
                .map { r ->
                    RecipeRow(
                        recipe = r,
                        ingredients = RecipeParser.parseIngredients(r.ingredients),
                        openOnList = openByRecipe[r.name] ?: 0,
                    )
                },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), RecipesUiState())

    private val _messages = Channel<RecipeMessage>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    /** Loads the recipe behind a link shared from Cookidoo (Thermomix). [sharedText] may contain more than the link. */
    suspend fun importFromCookidoo(sharedText: String): CookidooImport {
        val link = CookidooParser.findLink(sharedText)
            ?: return CookidooImport.Failure("Darin steckt kein Link zu Cookidoo")
        return try {
            Cookidoo.load(link)?.let { CookidooImport.Success(it) }
                ?: CookidooImport.Failure("Auf der Seite wurden keine Zutaten gefunden")
        } catch (e: IOException) {
            CookidooImport.Failure("Cookidoo ist nicht erreichbar. Prüfe den Link und die Internetverbindung.")
        }
    }

    /** Saves a new ([existing] == null) or changed recipe. [ingredientsText] has one ingredient per line. */
    fun save(existing: Recipe?, name: String, ingredientsText: String, url: String?, note: String) {
        val lines = RecipeParser.splitLines(ingredientsText)
        val newName = name.trim()
        if (newName.isEmpty()) return
        viewModelScope.launch {
            repository.save(existing?.id, newName, lines, url, note.trim().ifEmpty { null })
            // Products already on the list move along with a renamed recipe.
            if (existing != null && existing.name != newName) shopping.renameRecipe(existing.name, newName)
        }
    }

    fun delete(recipe: Recipe) {
        viewModelScope.launch {
            val removed = repository.delete(recipe.id) ?: return@launch
            _messages.send(
                RecipeMessage("„${removed.name}“ gelöscht", "Rückgängig") {
                    viewModelScope.launch { repository.restore(removed) }
                },
            )
        }
    }

    /** Copies all ingredients onto the shopping list, grouped under the recipe name. */
    fun addToShoppingList(recipe: Recipe) {
        val parsed = RecipeParser.parseIngredients(recipe.ingredients)
        if (parsed.isEmpty()) {
            _messages.trySend(RecipeMessage("„${recipe.name}“ hat keine Zutaten"))
            return
        }
        viewModelScope.launch {
            val result = shopping.add(parsed, recipe = recipe.name)
            val count = result.count
            _messages.send(
                RecipeMessage(
                    if (count == 1) "1 Zutat steht unter „${recipe.name}“ auf der Liste"
                    else "$count Zutaten stehen unter „${recipe.name}“ auf der Liste",
                    "Rückgängig",
                ) {
                    viewModelScope.launch { shopping.restore(result.previous, result.added.map { it.id }) }
                },
            )
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                RecipesViewModel(RecipeRepository.get(app), ShoppingRepository.get(app))
            }
        }
    }
}
