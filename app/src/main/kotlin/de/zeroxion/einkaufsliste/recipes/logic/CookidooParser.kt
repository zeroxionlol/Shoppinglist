package de.zeroxion.einkaufsliste.recipes.logic

import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import org.json.JSONTokener

/** A link to a recipe on Cookidoo; [name] is the dish if the shared text contained it. */
data class CookidooLink(val name: String?, val url: String)

/** Name and ingredient lines ("200 g Gouda") of a Cookidoo page. */
data class CookidooRecipe(val name: String, val ingredients: List<String>)

/** Understands what the Cookidoo app shares and the recipe data in a Cookidoo page. */
object CookidooParser {

    /** cookidoo.de, .at, .ch, .international, .co.uk, .com.au, .thermomix.com … */
    private val link = Regex(
        "https?://(?:www\\.)?(cookidoo\\.(?:thermomix\\.com|com?\\.[a-z]{2}|[a-z]{2,})/[^\\s<>\"]+)",
        RegexOption.IGNORE_CASE,
    )

    /** Machine-readable recipe data (schema.org) that Cookidoo puts into every recipe page. */
    private val structuredData = Regex(
        "<script[^>]*application/ld\\+json[^>]*>(.*?)</script>",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL),
    )

    private val whitespace = Regex("[\\s\\u00A0]+")

    /**
     * Finds the link in a shared text such as
     * "Schau dir dieses köstliche Rezept an, das ich auf Cookidoo® gefunden habe: Ofentortellini https://cookidoo.de/…".
     * The name of the dish is what stands between the first colon and the link.
     */
    fun findLink(text: String): CookidooLink? {
        val match = link.find(text) ?: return null
        val name = tidy(text.substring(0, match.range.first).substringAfter(':', ""))
        return CookidooLink(
            name = name.ifEmpty { null },
            url = "https://" + match.groupValues[1].trimEnd('.', ',', ';', '!', '?', ')', '“', '”'),
        )
    }

    /** Returns null if the page has no recipe with ingredients. */
    fun parsePage(html: String): CookidooRecipe? = structuredData.findAll(html).firstNotNullOfOrNull { block ->
        try {
            findRecipe(JSONTokener(block.groupValues[1].trim()).nextValue())
        } catch (e: JSONException) {
            null
        }
    }

    private fun findRecipe(node: Any?): CookidooRecipe? = when (node) {
        is JSONArray -> (0 until node.length()).firstNotNullOfOrNull { findRecipe(node.opt(it)) }
        is JSONObject -> {
            val lines = node.optJSONArray("recipeIngredient")
                ?.let { array -> (0 until array.length()).map { tidy(array.optString(it)) } }
                .orEmpty()
                .filter { it.isNotEmpty() }
            if (lines.isNotEmpty()) CookidooRecipe(tidy(node.optString("name")), lines) else findRecipe(node.optJSONArray("@graph"))
        }
        else -> null
    }

    private fun tidy(text: String): String = text
        .replace("&nbsp;", " ").replace("&quot;", "\"").replace("&#39;", "'").replace("&amp;", "&")
        .replace(whitespace, " ")
        .trim()
}
