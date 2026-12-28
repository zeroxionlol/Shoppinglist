package de.zeroxion.einkaufsliste.recipes.data

import de.zeroxion.einkaufsliste.parsing.ParsedItem
import de.zeroxion.einkaufsliste.recipes.logic.CookidooParser
import de.zeroxion.einkaufsliste.recipes.logic.RecipeParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CookidooLiveTest {
    @Test
    fun ofentortellini() = runBlocking {
        val text = "Schau dir dieses köstliche Rezept an, das ich auf Cookidoo® gefunden habe: Ofentortellini " +
            "https://cookidoo.de/recipes/recipe/de-DE/r773453"
        val recipe = Cookidoo.load(CookidooParser.findLink(text)!!)!!
        assertEquals("Ofentortellini", recipe.name)
        val items = RecipeParser.parseIngredients(recipe.ingredients)
        assertTrue(items.toString(), ParsedItem("Gouda", 200.0, "g") in items)
        assertTrue(items.toString(), ParsedItem("Knoblauchzehen", 2.0, null) in items)
        assertEquals(items.toString(), 19, items.size)
    }
}
