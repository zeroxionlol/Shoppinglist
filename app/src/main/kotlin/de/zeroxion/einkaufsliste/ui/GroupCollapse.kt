package de.zeroxion.einkaufsliste.ui

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import de.zeroxion.einkaufsliste.data.Category
import de.zeroxion.einkaufsliste.data.ShoppingItem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Identifies a group on the list: a supermarket section or – if [recipe] is set – a recipe. */
fun groupKey(category: Category, recipe: String?): String =
    if (recipe != null) "recipe-$recipe" else category.name

private val ShoppingItem.groupKey: String get() = groupKey(category, recipe)

/**
 * Collapses or expands the group [key]. Groups that are no longer on the list ([existing]) are
 * forgotten, so old recipe names do not pile up.
 */
fun toggleGroup(collapsed: Set<String>, key: String, existing: Set<String>): Set<String> {
    val current = collapsed intersect existing
    return if (key in current) current - key else current + key
}

/** Groups that got an open product they did not have before (added, unchecked, moved, undone). */
fun groupsWithNewItems(before: List<ShoppingItem>, after: List<ShoppingItem>): Set<String> {
    val known = before.filter { !it.checked }.mapTo(HashSet()) { it.id to it.groupKey }
    return after.filter { !it.checked && (it.id to it.groupKey) !in known }.mapTo(HashSet()) { it.groupKey }
}

/** Remembers which groups of the shopping list are collapsed, also after the app was closed. */
class CollapsedGroups private constructor(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences("einkaufsliste", Context.MODE_PRIVATE)

    private val _keys = MutableStateFlow(prefs.getStringSet(KEY, emptySet())?.toSet() ?: emptySet())
    val keys: StateFlow<Set<String>> = _keys.asStateFlow()

    fun toggle(key: String, existing: Set<String>) = set(toggleGroup(_keys.value, key, existing))

    fun expand(keys: Set<String>) = set(_keys.value - keys)

    private fun set(value: Set<String>) {
        if (value == _keys.value) return
        _keys.value = value
        prefs.edit { putStringSet(KEY, value) }
    }

    companion object {
        private const val KEY = "collapsedGroups"

        @Volatile
        private var instance: CollapsedGroups? = null

        fun get(context: Context): CollapsedGroups =
            instance ?: synchronized(this) { instance ?: CollapsedGroups(context).also { instance = it } }
    }
}
