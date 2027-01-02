package de.zeroxion.einkaufsliste.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import de.zeroxion.einkaufsliste.data.Category
import java.text.BreakIterator

private val EmojiChoices = listOf(
    "🏷️", "🐶", "🐱", "👶", "💊", "🔨", "🌱", "🎁", "🎉",
    "🔥", "🧺", "👕", "✏️", "🧸", "🚗", "🏕️", "🌍", "⭐",
)

/** Colour and its name for the screen reader. */
private val ColorChoices = listOf(
    0xFF2D7FF9 to "Blau",
    0xFF12A594 to "Türkis",
    0xFF5BA829 to "Grün",
    0xFFE5A50A to "Gelb",
    0xFFF0682A to "Orange",
    0xFFE5484D to "Rot",
    0xFFD6409F to "Pink",
    0xFF8E4EC6 to "Lila",
    0xFF8D6E63 to "Braun",
    0xFF687076 to "Grau",
)

/** Overview of the user's own sections: create, change, delete. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesSheet(
    categories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Category) -> Unit,
    onDelete: (Category) -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var creating by rememberSaveable { mutableStateOf(false) }
    var editingId by rememberSaveable { mutableStateOf<String?>(null) }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Eigene Kategorien", style = MaterialTheme.typography.headlineSmall)
            Text(
                if (categories.isEmpty()) {
                    "Lege eigene Kategorien an, z. B. für Haustier, Baumarkt oder Geschenke. " +
                        "Sie stehen auf der Liste unter den festen Kategorien."
                } else {
                    "Verschiebst du ein Produkt in eine eigene Kategorie, landet es beim nächsten Mal von selbst dort."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            categories.forEach { category ->
                CategoryRow(category, onClick = { editingId = category.id })
            }
            Button(
                onClick = { creating = true },
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp).height(52.dp),
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Neue Kategorie")
            }
        }
    }

    val editing = categories.firstOrNull { it.id == editingId }
    if (creating || editing != null) {
        val close = {
            creating = false
            editingId = null
        }
        CategoryDialog(
            category = editing,
            customCategories = categories,
            onDismiss = close,
            onSave = {
                close()
                onSave(it)
            },
            onDelete = {
                close()
                editing?.let(onDelete)
            },
        )
    }
}

@Composable
private fun CategoryRow(category: Category, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .clickable(onClick = onClick)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(category.tint().copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Text(category.emoji, style = MaterialTheme.typography.titleLarge)
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f)) {
            Text(
                category.label,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                category.keywords.joinToString(", ").ifEmpty { "Noch keine Produkte gemerkt" },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Spacer(Modifier.width(8.dp))
        Icon(Icons.Rounded.Edit, contentDescription = "Bearbeiten")
    }
}

/** Creates a section ([category] == null) or changes an existing one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CategoryDialog(
    category: Category?,
    customCategories: List<Category>,
    onDismiss: () -> Unit,
    onSave: (Category) -> Unit,
    onDelete: () -> Unit = {},
) {
    var label by rememberSaveable(category?.id) { mutableStateOf(category?.label.orEmpty()) }
    var emoji by rememberSaveable(category?.id) { mutableStateOf(category?.emoji ?: Category.DEFAULT_EMOJI) }
    var color by rememberSaveable(category?.id) {
        mutableStateOf(
            category?.color
                ?: ColorChoices.map { it.first }.firstOrNull { c -> customCategories.none { it.color == c } }
                ?: ColorChoices.first().first,
        )
    }
    var keywords by rememberSaveable(category?.id) {
        mutableStateOf(category?.keywords.orEmpty().joinToString(", "))
    }

    val name = label.trim()
    val nameTaken = Category.all(customCategories)
        .any { it.id != category?.id && it.label.equals(name, ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (category == null) "Neue Kategorie" else "Kategorie bearbeiten") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = emoji,
                        onValueChange = { emoji = newCharacter(emoji, it) },
                        label = { Text("Symbol", maxLines = 1) },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.width(92.dp),
                    )
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Name") },
                        singleLine = true,
                        isError = nameTaken,
                        supportingText = if (nameTaken) {
                            { Text("Gibt es schon") }
                        } else {
                            null
                        },
                        shape = RoundedCornerShape(16.dp),
                        keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                        modifier = Modifier.weight(1f),
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    EmojiChoices.forEach { choice ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (choice == emoji) Color(color).copy(alpha = 0.28f) else Color.Transparent,
                                )
                                .clickable { emoji = choice },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(choice, style = MaterialTheme.typography.titleLarge)
                        }
                    }
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ColorChoices.forEach { (choice, colorName) ->
                        val selected = choice == color
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color(choice))
                                .border(
                                    width = if (selected) 3.dp else 0.dp,
                                    color = if (selected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                    shape = CircleShape,
                                )
                                .clickable { color = choice }
                                .semantics { contentDescription = colorName },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) Icon(Icons.Rounded.Check, contentDescription = "Ausgewählt", tint = Color.White)
                        }
                    }
                }
                OutlinedTextField(
                    value = keywords,
                    onValueChange = { keywords = it },
                    label = { Text("Produkte (optional)") },
                    placeholder = { Text("z. B. Hundefutter, Leckerli") },
                    supportingText = { Text("Mit Komma trennen. Diese Produkte landen automatisch hier.") },
                    maxLines = 4,
                    shape = RoundedCornerShape(16.dp),
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (category != null) {
                    TextButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    ) {
                        Text("Kategorie löschen")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val symbol = emoji.ifBlank { Category.DEFAULT_EMOJI }
                    val products = Category.parseKeywords(keywords)
                    onSave(
                        category?.copy(label = name, emoji = symbol, color = color, keywords = products)
                            ?: Category.create(name, symbol, color, products),
                    )
                },
                enabled = name.isNotEmpty() && !nameTaken,
            ) {
                Text(if (category == null) "Anlegen" else "Speichern")
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}

/** Keeps a single visible character: a newly typed emoji replaces the old one, wherever the cursor is. */
private fun newCharacter(old: String, text: String): String {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return ""
    val characters = BreakIterator.getCharacterInstance().apply { setText(trimmed) }
    val end = characters.last()
    val last = trimmed.substring(characters.previous(), end)
    characters.first()
    val first = trimmed.substring(0, characters.next())
    return if (last == old) first else last
}
