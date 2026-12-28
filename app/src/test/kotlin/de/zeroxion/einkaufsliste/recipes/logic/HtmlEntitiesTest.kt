package de.zeroxion.einkaufsliste.recipes.logic

import org.junit.Assert.assertEquals
import org.junit.Test

class HtmlEntitiesTest {
    @Test
    fun namedAndNumericEntities() {
        assertEquals("1 ½ TL", HtmlEntities.decode("1 &frac12; TL"))
        assertEquals("¼ ¾ ⅓ ⅔ ⅛", HtmlEntities.decode("&frac14; &frac34; &frac13; &frac23; &frac18;"))
        assertEquals("Käse Öl Soße crème fraîche", HtmlEntities.decode("K&auml;se &Ouml;l So&szlig;e cr&egrave;me fra&icirc;che"))
        assertEquals("½ ½ '", HtmlEntities.decode("&#189; &#xBD; &#39;"))
        assertEquals("180 °C ÿ", HtmlEntities.decode("180 &deg;C &yuml;"))
    }

    @Test
    fun everythingElseStays() {
        assertEquals("Salz & Pfeffer &unbekannt; &#0;", HtmlEntities.decode("Salz &amp; Pfeffer &unbekannt; &#0;"))
        assertEquals("&frac12;", HtmlEntities.decode("&amp;frac12;"))
    }
}
