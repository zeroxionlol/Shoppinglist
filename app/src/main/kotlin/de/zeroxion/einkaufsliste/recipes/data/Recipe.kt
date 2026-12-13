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
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("name", name)
        put("ingredients", JSONArray().apply { ingredients.forEach { put(it) } })
        put("createdAt", createdAt)
    }

    companion object {
        fun fromJson(json: JSONObject): Recipe {
            val array = json.optJSONArray("ingredients") ?: JSONArray()
            return Recipe(
                id = json.getString("id"),
                name = json.getString("name"),
                ingredients = (0 until array.length()).map { array.optString(it) }.filter { it.isNotBlank() },
                createdAt = json.optLong("createdAt", System.currentTimeMillis()),
            )
        }
    }
}
