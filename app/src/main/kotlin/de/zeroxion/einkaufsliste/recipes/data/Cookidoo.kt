package de.zeroxion.einkaufsliste.recipes.data

import de.zeroxion.einkaufsliste.recipes.logic.CookidooLink
import de.zeroxion.einkaufsliste.recipes.logic.CookidooParser
import de.zeroxion.einkaufsliste.recipes.logic.CookidooRecipe
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Loads recipes from public Cookidoo pages (Thermomix), no account needed. */
object Cookidoo {
    private const val USER_AGENT = "Einkaufsliste-Android/1.0 (github.com/zeroxionlol/Shoppinglist)"
    private const val TIMEOUT_MS = 15_000

    /** @return null if the page has no ingredients. @throws IOException if the page cannot be loaded. */
    suspend fun load(link: CookidooLink): CookidooRecipe? = withContext(Dispatchers.IO) {
        CookidooParser.parsePage(getHtml(link.url))?.let { it.copy(name = link.name ?: it.name, url = link.url) }
    }

    private fun getHtml(url: String): String {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = TIMEOUT_MS
            conn.readTimeout = TIMEOUT_MS
            conn.setRequestProperty("User-Agent", USER_AGENT)
            conn.setRequestProperty("Accept", "text/html")
            conn.setRequestProperty("Accept-Language", "de-DE,de;q=0.9")
            if (conn.responseCode !in 200..299) throw IOException("HTTP ${conn.responseCode}")
            return conn.inputStream.bufferedReader().use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
