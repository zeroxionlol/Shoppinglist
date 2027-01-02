package de.zeroxion.einkaufsliste.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import de.zeroxion.einkaufsliste.data.Category
import de.zeroxion.einkaufsliste.data.Quantity
import de.zeroxion.einkaufsliste.data.ShoppingItem
import de.zeroxion.einkaufsliste.data.ShoppingRepository
import de.zeroxion.einkaufsliste.parsing.ItemParser
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * A group of open products: one supermarket section, or – if [recipe] is set – the ingredients
 * that were added for that recipe.
 */
data class CategoryGroup(
    val category: Category,
    val items: List<ShoppingItem>,
    val recipe: String? = null,
    val collapsed: Boolean = false,
) {
    val key: String get() = groupKey(category, recipe)
}

data class ShoppingUiState(
    val groups: List<CategoryGroup> = emptyList(),
    val checked: List<ShoppingItem> = emptyList(),
    val openCount: Int = 0,
    val totalCount: Int = 0,
    val showChecked: Boolean = true,
) {
    val isEmpty: Boolean get() = totalCount == 0
    val checkedCount: Int get() = totalCount - openCount
}

/** One-off messages for the snackbar, optionally with an undo action. */
data class UiMessage(
    val text: String,
    val undo: List<ShoppingItem> = emptyList(),
    val removeOnUndo: List<String> = emptyList(),
    /** A deleted section and the ids of the products that were in it. */
    val undoCategory: Pair<Category, List<String>>? = null,
) {
    val canUndo: Boolean get() = undo.isNotEmpty() || removeOnUndo.isNotEmpty() || undoCategory != null
}

class ShoppingViewModel(
    private val repository: ShoppingRepository,
    private val collapsedGroups: CollapsedGroups,
) : ViewModel() {

    private val showChecked = MutableStateFlow(true)

    val uiState: StateFlow<ShoppingUiState> = combine(
        repository.items,
        showChecked,
        collapsedGroups.keys,
    ) { items, show, collapsed ->
        val open = items.filter { !it.checked }
        // Recipes first (the one added last on top), then the supermarket sections.
        val recipeGroups = open.filter { it.recipe != null }
            .groupBy { it.recipe!! }
            .map { (recipe, list) -> CategoryGroup(Category.OTHER, list.sortedBy { it.createdAt }, recipe) }
            .sortedByDescending { group -> group.items.maxOf { it.createdAt } }
        val categoryGroups = open.filter { it.recipe == null }
            .groupBy { it.category }
            .map { (category, list) -> CategoryGroup(category, list.sortedBy { it.createdAt }) }
            .sortedBy { it.category.order }
        val groups = (recipeGroups + categoryGroups).map { it.copy(collapsed = it.key in collapsed) }
        ShoppingUiState(
            groups = groups,
            checked = items.filter { it.checked }.sortedByDescending { it.checkedAt ?: 0L },
            openCount = open.size,
            totalCount = items.size,
            showChecked = show,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ShoppingUiState())

    /** The sections the user created. */
    val customCategories: StateFlow<List<Category>> = repository.customCategories

    init {
        // A collapsed group opens when a product lands in it, so nothing new stays hidden.
        viewModelScope.launch {
            var before = repository.items.value
            repository.items.collect { items ->
                collapsedGroups.expand(groupsWithNewItems(before, items))
                before = items
            }
        }
    }

    private val _messages = Channel<UiMessage>(Channel.BUFFERED)
    val messages = _messages.receiveAsFlow()

    /** Set when the app was started from the "Per Sprache hinzufügen" shortcut. */
    private val _voiceRequested = MutableStateFlow(false)
    val voiceRequested: StateFlow<Boolean> = _voiceRequested.asStateFlow()

    fun addFromText(text: String, fromSpeech: Boolean = false, source: String? = null) {
        val parsed = ItemParser.parse(text, fromSpeech)
        if (parsed.isEmpty()) {
            if (fromSpeech || source != null) _messages.trySend(UiMessage("Kein Produkt erkannt"))
            return
        }
        viewModelScope.launch {
            val result = repository.add(parsed)
            val msg = when {
                result.count == 1 && result.added.size == 1 -> "„${result.added.first().name}“ hinzugefügt"
                result.count == 1 -> "„${result.updated.first().name}“ ist wieder auf der Liste"
                else -> "${result.count} Produkte hinzugefügt"
            }
            val prefix = if (source != null) "$source: " else ""
            if (fromSpeech || source != null || result.count > 1 || result.updated.isNotEmpty()) {
                _messages.send(
                    UiMessage(
                        text = prefix + msg,
                        undo = result.previous,
                        removeOnUndo = result.added.map { it.id },
                    ),
                )
            }
        }
    }

    fun increase(item: ShoppingItem) {
        viewModelScope.launch { repository.stepAmount(item.id, up = true) }
    }

    fun decrease(item: ShoppingItem) {
        if (!Quantity.canDecrease(item.amount, item.unit)) return
        viewModelScope.launch { repository.stepAmount(item.id, up = false) }
    }

    fun toggle(item: ShoppingItem) {
        viewModelScope.launch { repository.setChecked(item.id, !item.checked) }
    }

    fun delete(item: ShoppingItem) {
        viewModelScope.launch {
            repository.remove(item.id)?.let {
                _messages.send(UiMessage("„${it.name}“ gelöscht", undo = listOf(it)))
            }
        }
    }

    /** [quantity] is free text like "500 g", "3" or "2 Packungen"; empty means 1 piece. */
    /** [recipe] keeps the product in its recipe group; null moves it into the supermarket section. */
    fun update(item: ShoppingItem, name: String, quantity: String, category: Category, recipe: String?) {
        val parsed = Quantity.parse(quantity)
        val amount = parsed?.first ?: 1.0
        val unit = parsed?.second ?: quantity.trim().takeIf { parsed == null && it.isNotEmpty() && it.none(Char::isDigit) }
        viewModelScope.launch { repository.update(item.id, name, amount, unit, category, recipe) }
    }

    fun clearChecked() {
        viewModelScope.launch {
            val removed = repository.clearChecked()
            if (removed.isNotEmpty()) {
                _messages.send(UiMessage("${removed.size} erledigte Produkte entfernt", undo = removed))
            }
        }
    }

    fun clearAll() {
        viewModelScope.launch {
            val removed = repository.clearAll()
            if (removed.isNotEmpty()) {
                _messages.send(UiMessage("Liste geleert", undo = removed))
            }
        }
    }

    fun undo(message: UiMessage) {
        viewModelScope.launch {
            message.undoCategory?.let { (category, itemIds) -> repository.restoreCategory(category, itemIds) }
            if (message.undo.isNotEmpty() || message.removeOnUndo.isNotEmpty()) {
                repository.restore(message.undo, message.removeOnUndo)
            }
        }
    }

    /** Creates a section of the user or saves the changes to it. */
    fun saveCategory(category: Category) {
        viewModelScope.launch { repository.saveCategory(category) }
    }

    fun deleteCategory(category: Category) {
        viewModelScope.launch {
            val itemIds = repository.deleteCategory(category.id)
            _messages.send(UiMessage("Kategorie „${category.label}“ gelöscht", undoCategory = category to itemIds))
        }
    }

    fun toggleShowChecked() {
        showChecked.value = !showChecked.value
    }

    fun toggleGroup(group: CategoryGroup) {
        collapsedGroups.toggle(group.key, existing = uiState.value.groups.mapTo(HashSet()) { it.key })
    }

    fun requestVoice() {
        _voiceRequested.value = true
    }

    fun consumeVoiceRequest() {
        _voiceRequested.value = false
    }

    fun showMessage(text: String) {
        _messages.trySend(UiMessage(text))
    }

    /** Plain text version of the open list for sharing via WhatsApp & Co. */
    fun shareText(): String {
        val state = uiState.value
        val sb = StringBuilder("🛒 Einkaufsliste\n")
        state.groups.forEach { group ->
            if (group.recipe != null) {
                sb.append("\n").append(RECIPE_EMOJI).append(' ').append(group.recipe).append('\n')
            } else {
                sb.append("\n").append(group.category.emoji).append(' ').append(group.category.label).append('\n')
            }
            group.items.forEach { sb.append("• ").append(it.displayText).append('\n') }
        }
        return sb.toString().trim()
    }

    companion object {
        const val RECIPE_EMOJI = "🍲"

        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY]!!
                ShoppingViewModel(ShoppingRepository.get(app), CollapsedGroups.get(app))
            }
        }
    }
}
