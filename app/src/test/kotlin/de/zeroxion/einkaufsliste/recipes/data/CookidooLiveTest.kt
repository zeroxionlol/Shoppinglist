package de.zeroxion.einkaufsliste.recipes.data

import de.zeroxion.einkaufsliste.data.Quantity
import de.zeroxion.einkaufsliste.recipes.logic.CookidooParser
import de.zeroxion.einkaufsliste.recipes.logic.RecipeParser
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CookidooLiveTest {
    private fun load(id: String): List<String> = runBlocking {
        val recipe = Cookidoo.load(CookidooParser.findLink("https://cookidoo.de/recipes/recipe/de-DE/$id")!!)!!
        assertEquals("https://cookidoo.de/recipes/recipe/de-DE/$id", recipe.url)
        recipe.ingredients.forEach { assertFalse(it, it.contains('&') || it.contains(';')) }
        RecipeParser.parseIngredients(recipe.ingredients).map { p ->
            listOfNotNull(p.amount?.let { Quantity.format(it, p.unit) }, p.name).joinToString(" ")
        }
    }

    @Test
    fun ofentortellini() = assertEquals(
        """
        200 g Gouda
        6 Scheiben Gekochter Schinken
        1 Zwiebel
        2 Knoblauchzehen
        20 g Öl
        300 g Wasser
        450 g Sahne
        20 g Tomatenmark
        1,5 TL Gewürzpaste für Gemüsebrühe
        1 EL Sojasauce
        1 TL Salz
        4 Prisen Pfeffer
        4 Prisen Muskat
        1,5 TL Zucker
        1,5 EL Schnittlauch
        1,5 EL Speisestärke
        600 g Tortellini
        150 g Erbsen
        150 g Champignons
        """.trimIndent(),
        load("r773453").joinToString("\n"),
    )

    @Test
    fun others() {
        val cake = load("r801520")
        assertEquals(cake.toString(), true, "0,5 Päckchen Backpulver" in cake && "190 g Butter" in cake)
        val soup = load("r568048")
        assertEquals(soup.toString(), true, "0,5 TL Salz" in soup && "0,5 TL Pfeffer" in soup)
        load("r63185")
    }
}
