package de.zeroxion.einkaufsliste.recipes.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * A saved recipe. Ingredients are kept as the lines the user typed or pasted ("600 g Kartoffeln"),
 * so nothing is lost; they are turned into products only when they go onto the shopping list.
 */
data class Recipe(
    val id: String,
    val name: String,
    val ingredients: List<String>,
    val createdAt: Long,
    /** Web page of the recipe (Cookidoo) to look up the preparation. */
    val url: String? = null,
    /** Free text of the user, e.g. tips for next time. */
    val note: String? = null,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("ingredients", JSONArray().apply { ingredients.forEach { put(it) } })
        put("createdAt", createdAt)
        url?.let { put("url", it) }
        note?.let { put("note", it) }
    }

    companion object {
        fun fromJson(json: JSONObject): Recipe {
            val array = json.optJSONArray("ingredients") ?: JSONArray()
            return Recipe(
                id = json.getString("id"),
                name = json.getString("name"),
                ingredients = (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() },
                createdAt = json.optLong("createdAt", System.currentTimeMillis()),
                url = json.optString("url").ifBlank { null },
                note = json.optString("note").ifBlank { null },
            )
        }
    }
}
