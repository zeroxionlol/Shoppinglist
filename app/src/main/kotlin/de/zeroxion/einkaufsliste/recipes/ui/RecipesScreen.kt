package de.zeroxion.einkaufsliste.recipes.ui

import android.content.ActivityNotFoundException
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTopAppBarState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import de.zeroxion.einkaufsliste.R
import de.zeroxion.einkaufsliste.data.Quantity
import de.zeroxion.einkaufsliste.parsing.ParsedItem
import de.zeroxion.einkaufsliste.recipes.data.Recipe
import de.zeroxion.einkaufsliste.recipes.logic.CookidooParser
import de.zeroxion.einkaufsliste.recipes.logic.CookidooRecipe
import de.zeroxion.einkaufsliste.recipes.logic.RecipeParser
import de.zeroxion.einkaufsliste.ui.components.RecipeColor
import de.zeroxion.einkaufsliste.ui.theme.BrandGradient
import kotlinx.coroutines.launch

/** Which recipe the editor shows; [recipe] == null means a new recipe. */
private data class EditorTarget(val recipe: Recipe?)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecipesScreen(viewModel: RecipesViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(rememberTopAppBarState())
    var editor by remember { mutableStateOf<EditorTarget?>(null) }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            val result = snackbarHostState.showSnackbar(
                message = msg.text,
                actionLabel = msg.actionLabel,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) msg.action?.invoke()
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            LargeTopAppBar(
                title = { Text("Rezepte", style = MaterialTheme.typography.headlineMedium) },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
                scrollBehavior = scrollBehavior,
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { editor = EditorTarget(null) },
                containerColor = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ) {
                Icon(Icons.Rounded.Add, contentDescription = "Rezept hinzufügen")
            }
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = padding.calculateTopPadding() + 4.dp,
                bottom = padding.calculateBottomPadding() + 96.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "summary") { SummaryCard(state.rows.size) }

            if (state.rows.isEmpty()) {
                item(key = "empty") { EmptyRecipes(onCreate = { editor = EditorTarget(null) }) }
            }

            items(state.rows, key = { it.recipe.id }) { row ->
                RecipeCard(
                    row = row,
                    onEdit = { editor = EditorTarget(row.recipe) },
                    onAddToList = { viewModel.addToShoppingList(row.recipe) },
                    modifier = Modifier.animateItem(),
                )
            }
        }
    }

    editor?.let { target ->
        RecipeEditorSheet(
            recipe = target.recipe,
            onImport = viewModel::importFromCookidoo,
            onDismiss = { editor = null },
            onSave = { name, ingredients, url, note ->
                viewModel.save(target.recipe, name, ingredients, url, note)
                editor = null
            },
            onDelete = target.recipe?.let { recipe ->
                {
                    viewModel.delete(recipe)
                    editor = null
                }
            },
        )
    }
}

@Composable
private fun SummaryCard(count: Int) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(BrandGradient)
            .padding(20.dp),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(end = 48.dp)) {
            Text(
                text = when (count) {
                    0 -> "Deine Rezepte"
                    1 -> "1 Rezept"
                    else -> "$count Rezepte"
                },
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
            )
            Text(
                text = if (count == 0) {
                    "Einmal anlegen, immer wieder einkaufen"
                } else {
                    "Ein Tipp setzt alle Zutaten auf die Einkaufsliste"
                },
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.85f),
            )
        }
        Text("🍲", style = MaterialTheme.typography.displaySmall, modifier = Modifier.align(Alignment.TopEnd))
    }
}

@Composable
private fun EmptyRecipes(onCreate: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 40.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(96.dp)
                .clip(CircleShape)
                .background(RecipeColor.copy(alpha = 0.18f))
                .clickable(onClick = onCreate),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painterResource(R.drawable.ic_recipe),
                contentDescription = null,
                tint = RecipeColor,
                modifier = Modifier.size(44.dp),
            )
        }
        Text("Noch keine Rezepte", style = MaterialTheme.typography.titleLarge)
        Text(
            "Tippe auf +, gib den Namen und die Zutaten ein – eine pro Zeile.\n" +
                "Du kannst die Zutaten auch aus einer Rezept-App kopieren und einfügen\n" +
                "oder ein Thermomix-Rezept per Cookidoo-Link übernehmen.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(4.dp))
        Button(onClick = onCreate) {
            Icon(Icons.Rounded.Add, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Rezept anlegen")
        }
    }
}

@Composable
private fun RecipeCard(
    row: RecipeRow,
    onEdit: () -> Unit,
    onAddToList: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var expanded by rememberSaveable(row.recipe.id) { mutableStateOf(false) }
    val rotation by animateFloatAsState(if (expanded) 180f else 0f, label = "arrow")
    val count = row.ingredients.size

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier
                .clickable { expanded = !expanded }
                .animateContentSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(RecipeColor.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text("🍲", style = MaterialTheme.typography.titleLarge)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        row.recipe.name,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        buildString {
                            append(if (count == 1) "1 Zutat" else "$count Zutaten")
                            if (row.openOnList > 0) append(" · ${row.openOnList} auf der Liste")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (row.openOnList > 0) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Rezept bearbeiten")
                }
                Icon(
                    Icons.Rounded.KeyboardArrowDown,
                    contentDescription = if (expanded) "Zutaten ausblenden" else "Zutaten zeigen",
                    modifier = Modifier.rotate(rotation),
                )
            }

            if (expanded) {
                IngredientList(row.ingredients)
            } else if (count > 0) {
                Text(
                    row.ingredients.joinToString(" · ") { it.name },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            row.recipe.note?.let { RecipeNote(it, expanded) }

            FilledTonalButton(
                onClick = onAddToList,
                enabled = count > 0,
                modifier = Modifier.fillMaxWidth().height(48.dp),
            ) {
                Icon(painterResource(R.drawable.ic_cart), contentDescription = null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Text(if (row.openOnList > 0) "Nochmal auf die Einkaufsliste" else "Auf die Einkaufsliste")
            }

            row.recipe.url?.let { OpenCookidooButton(it) }
        }
    }
}

/** The user's note: one line while the card is collapsed, the whole text when it is expanded. */
@Composable
private fun RecipeNote(note: String, expanded: Boolean) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(RecipeColor.copy(alpha = 0.12f))
            .padding(horizontal = 14.dp, vertical = 10.dp),
    ) {
        Text("📝", style = MaterialTheme.typography.bodyMedium)
        Spacer(Modifier.width(10.dp))
        Text(
            if (expanded) note else note.replace("\n", " "),
            style = MaterialTheme.typography.bodyMedium,
            maxLines = if (expanded) Int.MAX_VALUE else 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

/** Opens the recipe in the Cookidoo app or, if it is not installed, in the browser. */
@Composable
private fun OpenCookidooButton(url: String) {
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            try {
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: ActivityNotFoundException) {
                Toast.makeText(context, "Keine App zum Öffnen gefunden", Toast.LENGTH_SHORT).show()
            }
        },
        modifier = Modifier.fillMaxWidth().height(48.dp),
    ) {
        Icon(painterResource(R.drawable.ic_recipe), contentDescription = null, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(10.dp))
        Text("Bei Cookidoo ansehen")
    }
}

/** Ingredients with the amount on the right, like in a recipe app. */
@Composable
private fun IngredientList(ingredients: List<ParsedItem>) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        ingredients.forEachIndexed { index, item ->
            if (index > 0) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                    modifier = Modifier.padding(horizontal = 14.dp),
                )
            }
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(item.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                item.amount?.let { amount ->
                    Spacer(Modifier.width(12.dp))
                    Text(
                        Quantity.format(amount, item.unit),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RecipeEditorSheet(
    recipe: Recipe?,
    onImport: suspend (sharedText: String) -> CookidooImport,
    onDismiss: () -> Unit,
    onSave: (name: String, ingredients: String, url: String?, note: String) -> Unit,
    onDelete: (() -> Unit)?,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var name by rememberSaveable(recipe?.id) { mutableStateOf(recipe?.name.orEmpty()) }
    var text by rememberSaveable(recipe?.id) { mutableStateOf(recipe?.ingredients?.joinToString("\n").orEmpty()) }
    var note by rememberSaveable(recipe?.id) { mutableStateOf(recipe?.note.orEmpty()) }
    val parsed = remember(text) { RecipeParser.parseIngredients(RecipeParser.splitLines(text)) }

    var showThermomix by rememberSaveable { mutableStateOf(false) }
    var url by rememberSaveable(recipe?.id) { mutableStateOf(recipe?.url) }
    var lastImport by rememberSaveable { mutableStateOf("") }

    val paste: () -> Unit = {
        val clip = readClipboard(context)
        if (clip.isNotEmpty()) text = if (text.isBlank()) clip else text.trimEnd() + "\n" + clip
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(if (recipe == null) "Neues Rezept" else "Rezept bearbeiten", style = MaterialTheme.typography.headlineSmall)
            if (recipe == null) {
                FilledTonalButton(
                    onClick = { showThermomix = true },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                ) {
                    Text("Thermomix")
                }
            }
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.replace("\n", " ") },
                label = { Text("Name") },
                placeholder = { Text("z. B. Kartoffelsuppe") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                label = { Text("Zutaten – eine pro Zeile") },
                placeholder = { Text("600 g Kartoffeln\n2 Zwiebeln\n200 ml Sahne\nSalz") },
                minLines = 6,
                maxLines = 14,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )
            AssistChip(
                onClick = paste,
                label = { Text("📋  Aus Zwischenablage einfügen") },
                shape = CircleShape,
            )

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Notiz") },
                placeholder = { Text("z. B. Beim nächsten Mal weniger Salz") },
                minLines = 2,
                maxLines = 8,
                shape = RoundedCornerShape(16.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences),
                modifier = Modifier.fillMaxWidth(),
            )

            url?.let { OpenCookidooButton(it) }

            if (parsed.isNotEmpty()) {
                Text(
                    if (parsed.size == 1) "Erkannt: 1 Zutat" else "Erkannt: ${parsed.size} Zutaten",
                    style = MaterialTheme.typography.titleSmall,
                )
                IngredientList(parsed)
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (onDelete != null) {
                    OutlinedButton(
                        onClick = onDelete,
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        modifier = Modifier.height(52.dp),
                    ) {
                        Icon(Icons.Rounded.Delete, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text("Löschen")
                    }
                }
                Button(
                    onClick = { onSave(name, text, url, note) },
                    enabled = name.isNotBlank() && parsed.isNotEmpty(),
                    modifier = Modifier.weight(1f).height(52.dp),
                ) {
                    Text("Speichern")
                }
            }
        }
    }

    if (showThermomix) {
        ThermomixDialog(
            onImport = onImport,
            onImported = { imported ->
                val lines = imported.ingredients.joinToString("\n")
                name = imported.name
                // Ingredients typed by hand stay; those of a previous import are replaced.
                val typed = text.removeSuffix(lastImport).trimEnd()
                text = if (typed.isEmpty()) lines else typed + "\n" + lines
                lastImport = lines
                url = imported.url
                showThermomix = false
            },
            onDismiss = { showThermomix = false },
        )
    }
}

/** Asks for the text or link shared from Cookidoo and loads the recipe as soon as it has been pasted. */
@Composable
private fun ThermomixDialog(
    onImport: suspend (sharedText: String) -> CookidooImport,
    onImported: (CookidooRecipe) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var input by rememberSaveable { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }

    val load: () -> Unit = {
        if (!loading) {
            loading = true
            error = null
            scope.launch {
                when (val result = onImport(input)) {
                    is CookidooImport.Success -> onImported(result.recipe)
                    is CookidooImport.Failure -> error = result.message
                }
                loading = false
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Thermomix-Rezept") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Tippe in Cookidoo beim Rezept auf „Teilen“, kopiere den Text und füge ihn hier ein.")
                OutlinedTextField(
                    value = input,
                    onValueChange = { new ->
                        // More than one new character at once: pasted, so there is nothing left to type.
                        val pasted = new.length > input.length + 1
                        input = new
                        error = null
                        if (pasted && CookidooParser.findLink(new) != null) load()
                    },
                    label = { Text("Link von Cookidoo") },
                    placeholder = { Text("https://cookidoo.de/…") },
                    enabled = !loading,
                    isError = error != null,
                    supportingText = error?.let { message -> { Text(message) } },
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                AssistChip(
                    onClick = {
                        val clip = readClipboard(context)
                        if (clip.isNotEmpty()) {
                            input = clip
                            load()
                        }
                    },
                    enabled = !loading,
                    label = { Text("📋  Aus Zwischenablage einfügen") },
                    shape = CircleShape,
                )
            }
        },
        confirmButton = {
            TextButton(onClick = load, enabled = !loading && input.isNotBlank()) {
                if (loading) {
                    CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Lädt …")
                } else {
                    Text("Übernehmen")
                }
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Abbrechen") } },
    )
}

private fun readClipboard(context: Context): String =
    context.getSystemService(ClipboardManager::class.java)?.primaryClip
        ?.takeIf { it.itemCount > 0 }
        ?.getItemAt(0)
        ?.coerceToText(context)
        ?.toString()
        .orEmpty()
        .trim()
