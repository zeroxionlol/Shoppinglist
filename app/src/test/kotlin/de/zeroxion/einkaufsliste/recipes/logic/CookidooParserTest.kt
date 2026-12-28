package de.zeroxion.einkaufsliste.recipes.logic

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CookidooParserTest {

    private val url = "https://cookidoo.de/recipes/recipe/de-DE/r773453"

    @Test
    fun sharedTextFromTheCookidooApp() {
        val shared = "Schau dir dieses köstliche Rezept an, das ich auf Cookidoo® gefunden habe: Ofentortellini $url"
        assertEquals(CookidooLink("Ofentortellini", url), CookidooParser.findLink(shared))
    }

    @Test
    fun nameMayContainAColonAndLineBreaks() {
        assertEquals(
            CookidooLink("Pizza: Teig und Belag", url),
            CookidooParser.findLink("Auf Cookidoo® gefunden habe:\nPizza: Teig  und Belag\n$url\n"),
        )
    }

    @Test
    fun linkAlone() {
        assertEquals(CookidooLink(null, url), CookidooParser.findLink("  $url  "))
        assertEquals(CookidooLink(null, url), CookidooParser.findLink("http://cookidoo.de/recipes/recipe/de-DE/r773453"))
        assertEquals(CookidooLink(null, url), CookidooParser.findLink("Das hier ($url)."))
        assertEquals(
            "https://cookidoo.thermomix.com/recipes/recipe/en-US/r1",
            CookidooParser.findLink("https://cookidoo.thermomix.com/recipes/recipe/en-US/r1")?.url,
        )
    }

    @Test
    fun otherLinksAreRejected() {
        assertNull(CookidooParser.findLink(""))
        assertNull(CookidooParser.findLink("Ofentortellini"))
        assertNull(CookidooParser.findLink("https://www.chefkoch.de/rezepte/1"))
        assertNull(CookidooParser.findLink("https://cookidoo.de.example.org/recipes/recipe/de-DE/r1"))
        assertNull(CookidooParser.findLink("https://example.org/cookidoo.de/r1"))
    }

    @Test
    fun ingredientsFromThePage() {
        val html = """
            <html><head><title>Testgericht</title>
            <script type="application/ld+json">{"@type":"BreadcrumbList","name":"Navigation"}</script>
            <script>var x = {"recipeIngredient":["falsch"]};</script>
            <script type="application/ld+json">
            {"@context":"http://schema.org/","@type":"Recipe","name":"Käse &amp; Brot",
             "recipeIngredient":["200 g K\u00e4se"," 1 - 2  Knoblauchzehen ","","1 Pck. Hefe","1 &frac12; TL Zucker"]}
            </script></head><body></body></html>
        """.trimIndent()
        assertEquals(
            CookidooRecipe("Käse & Brot", listOf("200 g Käse", "1 - 2 Knoblauchzehen", "1 Pck. Hefe", "1 ½ TL Zucker")),
            CookidooParser.parsePage(html),
        )
    }

    @Test
    fun recipeInsideAGraphOrList() {
        val graph = """<script type='application/ld+json'>{"@graph":[{"@type":"WebPage"},{"name":"A","recipeIngredient":["1 Ei"]}]}</script>"""
        assertEquals(CookidooRecipe("A", listOf("1 Ei")), CookidooParser.parsePage(graph))
        val list = """<script type="application/ld+json">[{"name":"B","recipeIngredient":["2 Eier"]}]</script>"""
        assertEquals(CookidooRecipe("B", listOf("2 Eier")), CookidooParser.parsePage(list))
    }

    @Test
    fun pageWithoutRecipe() {
        assertNull(CookidooParser.parsePage("<html><body>Anmelden</body></html>"))
        assertNull(CookidooParser.parsePage("""<script type="application/ld+json">{kaputt</script>"""))
        assertNull(CookidooParser.parsePage("""<script type="application/ld+json">{"name":"A","recipeIngredient":[]}</script>"""))
    }
}
