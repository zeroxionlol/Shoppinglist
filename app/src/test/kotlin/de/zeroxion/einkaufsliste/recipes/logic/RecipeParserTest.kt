package de.zeroxion.einkaufsliste.recipes.logic

import de.zeroxion.einkaufsliste.parsing.ParsedItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecipeParserTest {

    private fun p(line: String) = RecipeParser.parseIngredient(line)

    @Test
    fun amountInFront() {
        assertEquals(ParsedItem("Kartoffeln", 600.0, "g"), p("600 g Kartoffeln"))
        assertEquals(ParsedItem("Zwiebeln", 2.0, null), p("2 Zwiebeln"))
        assertEquals(ParsedItem("Salz", 1.0, "Prise"), p("1 Prise Salz"))
        assertEquals(ParsedItem("Milch", 1.5, "l"), p("1,5 l Milch"))
        assertEquals(ParsedItem("Knoblauch", 2.0, "Zehe"), p("2 Zehen Knoblauch"))
    }

    @Test
    fun amountAtTheEnd() {
        assertEquals(ParsedItem("Kartoffeln", 600.0, "g"), p("Kartoffeln 600 g"))
        assertEquals(ParsedItem("Möhren", 120.0, "g"), p("Möhren – 120 g"))
        assertEquals(ParsedItem("Eier", 3.0, null), p("Eier: 3"))
        assertEquals(ParsedItem("Pfeffer", 0.25, "TL"), p("Pfeffer ¼ TL"))
    }

    @Test
    fun fractionsAndFillerWords() {
        assertEquals(ParsedItem("Pfeffer", 0.25, "TL"), p("¼ TL Pfeffer"))
        assertEquals(ParsedItem("Petersilie", 0.5, "Bund"), p("1/2 Bund Petersilie"))
        assertEquals(ParsedItem("Gemüsebrühe", 3.0, "TL"), p("3 geh. TL Gemüsebrühe"))
        assertEquals(ParsedItem("Mehl", 1.0, "EL"), p("1 gestrichener EL Mehl"))
    }

    @Test
    fun notesAreDropped() {
        assertEquals(ParsedItem("Möhren", 120.0, "g"), p("120 g Möhren, in Würfeln (1 cm)"))
        assertEquals(ParsedItem("Tomaten", 1.0, "Dose"), p("1 Dose (400 g) Tomaten"))
        assertEquals(ParsedItem("Mehl Type 405", 500.0, "g"), p("500 g Mehl Type 405"))
        assertEquals(ParsedItem("Mehl Type 405", null, null), p("Mehl Type 405"))
        assertNull(p("Für die Soße:"))
        assertNull(p("nach Belieben"))
        assertNull(p("   "))
    }

    @Test
    fun copiedFromRecipeApp() {
        val text = """
            Möhren
            in Würfeln (1 cm)
            120 g
            Staudensellerie
            in Würfeln (1 cm)
            300 g
            Butter
            30 g
            Gewürzpaste für Gemüsebrühe, selbst gemacht
            3 geh. TL
            Pfeffer
            ¼ TL
        """.trimIndent()
        assertEquals(
            listOf(
                ParsedItem("Möhren", 120.0, "g"),
                ParsedItem("Staudensellerie", 300.0, "g"),
                ParsedItem("Butter", 30.0, "g"),
                ParsedItem("Gewürzpaste für Gemüsebrühe", 3.0, "TL"),
                ParsedItem("Pfeffer", 0.25, "TL"),
            ),
            RecipeParser.parseIngredients(RecipeParser.splitLines(text)),
        )
    }

    @Test
    fun sameIngredientIsAddedUp() {
        val items = RecipeParser.parseIngredients(listOf("200 g Butter", "- 50 g Butter", "Salz", "1 Prise Salz"))
        assertEquals(listOf(ParsedItem("Butter", 250.0, "g"), ParsedItem("Salz", null, null)), items)
    }

    @Test
    fun rangesUseTheLargerAmount() {
        assertEquals(ParsedItem("Knoblauchzehen", 2.0, null), p("1 - 2 Knoblauchzehen"))
        assertEquals(ParsedItem("Pfeffer", 4.0, "Prise"), p("3–4 Prisen Pfeffer"))
        assertEquals(ParsedItem("Zucker", 1.5, "TL"), p("1 - 1 ½ TL Zucker"))
        assertEquals(ParsedItem("Mehl Type 405", 500.0, "g"), p("Mehl Type 405 – 500 g"))
    }

    @Test
    fun mixedFractions() {
        assertEquals(ParsedItem("Gewürzpaste für Gemüsebrühe", 1.5, "TL"), p("1 ½ geh. TL Gewürzpaste für Gemüsebrühe, selbst gemacht"))
        assertEquals(ParsedItem("Milch", 1.25, "l"), p("1 ¼ l Milch"))
        assertEquals(ParsedItem("Zucker", 2.5, "EL"), p("2 1/2 EL Zucker"))
    }

    @Test
    fun unitsUsedByCookidoo() {
        assertEquals(ParsedItem("Vanillezucker", 1.0, "Päckchen"), p("1 Pck. Vanillezucker"))
        assertEquals(ParsedItem("Hefe", 0.5, "Würfel"), p("½ Würfel Hefe"))
        assertEquals(ParsedItem("Petersilie", 5.0, "Stängel"), p("5 Stängel Petersilie"))
        assertEquals(ParsedItem("Rosmarin", 2.0, "Zweig"), p("2 Zweige Rosmarin"))
        assertEquals(ParsedItem("Gelatine", 6.0, "Blatt"), p("6 Blatt Gelatine"))
        assertEquals(ParsedItem("Butter", null, null), p("etwas Butter"))
    }
}
