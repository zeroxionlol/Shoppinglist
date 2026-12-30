package de.zeroxion.einkaufsliste.recipes

import de.zeroxion.einkaufsliste.recipes.data.Recipe
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeJsonTest {
    private val url = "https://cookidoo.de/recipes/recipe/de-DE/r773453"

    @Test
    fun linkIsStored() {
        val recipe = Recipe("1", "Ofentortellini", listOf("200 g Gouda"), 5L, url)
        assertEquals(recipe, Recipe.fromJson(JSONObject(recipe.toJson().toString())))
    }

    @Test
    fun noteIsStored() {
        val recipe = Recipe("1", "Suppe", listOf("2 Zwiebeln"), 5L, note = "Weniger Salz\nReicht für 2 Tage")
        assertEquals(recipe, Recipe.fromJson(JSONObject(recipe.toJson().toString())))
    }

    @Test
    fun recipesWithoutNote() {
        val old = JSONObject("""{"id":"1","name":"Suppe","ingredients":["2 Zwiebeln"],"createdAt":5}""")
        assertNull(Recipe.fromJson(old).note)
    }

    @Test
    fun recipesWithoutLink() {
        val old = JSONObject("""{"id":"1","name":"Suppe","ingredients":["2 Zwiebeln"],"createdAt":5}""")
        assertNull(Recipe.fromJson(old).url)
        val recipe = Recipe("1", "Suppe", listOf("2 Zwiebeln"), 5L)
        assertEquals(recipe, Recipe.fromJson(JSONObject(recipe.toJson().toString())))
    }
}
