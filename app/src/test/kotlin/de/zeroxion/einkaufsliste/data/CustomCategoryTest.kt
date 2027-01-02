package de.zeroxion.einkaufsliste.data

import de.zeroxion.einkaufsliste.parsing.ParsedItem
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

class CustomCategoryTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun repository() =
        ShoppingRepository(File(folder.root, "einkaufsliste.json"), File(folder.root, "kategorien.json"))

    private val pets = Category.create("Haustier", "🐶", 0xFF2D7FF9, listOf("Hundefutter"))

    private fun ShoppingRepository.item(name: String) = items.value.first { it.name == name }

    private suspend fun ShoppingRepository.move(name: String, category: Category) {
        val item = item(name)
        update(item.id, item.name, item.amount, item.unit, category, null)
    }

    @Test
    fun builtInSectionsStillGuessed() {
        assertEquals(Category.DAIRY, Category.guess("Vollmilch"))
        assertEquals(Category.MEAT, Category.guess("Hackfleisch"))
        assertEquals(Category.OTHER, Category.guess("Hundefutter"))
        assertEquals(Category.OTHER, Category.all(listOf(pets)).last())
    }

    @Test
    fun ownSectionCollectsMatchingProductsAndSurvivesRestart() = runBlocking {
        val repo = repository()
        repo.add(listOf(ParsedItem("Hundefutter"), ParsedItem("Milch")))
        repo.saveCategory(pets)
        assertEquals(pets, repo.item("Hundefutter").category)
        assertEquals(Category.DAIRY, repo.item("Milch").category)

        val restarted = repository()
        assertEquals(listOf(pets), restarted.customCategories.value)
        assertEquals(repo.items.value, restarted.items.value)
    }

    @Test
    fun movedProductIsRemembered() = runBlocking {
        val repo = repository()
        repo.saveCategory(pets)
        repo.add(listOf(ParsedItem("Milch")))
        repo.move("Milch", pets)
        repo.clearAll()
        repo.add(listOf(ParsedItem("Milch")))
        assertEquals(pets.id, repo.item("Milch").category.id)

        repo.move("Milch", Category.DAIRY)
        repo.clearAll()
        repo.add(listOf(ParsedItem("Milch")))
        assertEquals(Category.DAIRY, repo.item("Milch").category)
    }

    @Test
    fun renameDeleteAndUndo() = runBlocking {
        val repo = repository()
        repo.saveCategory(pets)
        repo.add(listOf(ParsedItem("Hundefutter")))
        val renamed = pets.copy(label = "Hund")
        repo.saveCategory(renamed)
        assertEquals("Hund", repo.item("Hundefutter").category.label)

        val moved = repo.deleteCategory(pets.id)
        assertTrue(repo.customCategories.value.isEmpty())
        assertEquals(Category.OTHER, repo.item("Hundefutter").category)

        repo.restoreCategory(renamed, moved)
        assertEquals(renamed, repo.item("Hundefutter").category)
    }
}
