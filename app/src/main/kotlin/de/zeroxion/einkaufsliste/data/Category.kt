package de.zeroxion.einkaufsliste.data

import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.util.UUID

/**
 * A section of the shopping list: one of the built-in supermarket sections below or one the user created
 * ([isCustom]). Sections are sorted by [order] (roughly the walk through a German supermarket); the user's
 * own ones come after the built-in ones, "Sonstiges" is always last.
 */
data class Category(
    val id: String,
    val label: String,
    val emoji: String,
    val color: Long,
    val order: Long,
    /** Products that are sorted into this section automatically. */
    val keywords: List<String>,
) {
    private val lowerKeywords: List<String> = keywords.map { it.lowercase(Locale.GERMAN) }

    val isCustom: Boolean get() = id.startsWith(CUSTOM_PREFIX)

    /**
     * How well a product name fits this section, 0 = not at all.
     * German compounds carry their meaning at the end ("Vollmilch", "Hackfleisch"),
     * so a match at the end of a word scores higher than one at the beginning.
     */
    fun score(name: String): Int {
        val lower = name.lowercase(Locale.GERMAN).trim()
        if (lower.isEmpty()) return 0
        val tokens = lower.split(tokenSplit).filter { it.isNotEmpty() }
        return lowerKeywords.maxOfOrNull { kw ->
            when {
                lower == kw -> 5
                kw.any { !it.isLetter() } -> if (lower.contains(kw)) 4 else 0
                tokens.any { it == kw } -> 4
                kw.length < 4 -> 0
                tokens.any { it.endsWith(kw) } -> 3
                tokens.any { it.startsWith(kw) } -> 1
                else -> 0
            }
        } ?: 0
    }

    fun hasKeyword(name: String): Boolean = name.trim().lowercase(Locale.GERMAN) in lowerKeywords

    fun toJson(): JSONObject = JSONObject().apply {
        put("id", id)
        put("label", label)
        put("emoji", emoji)
        put("color", color)
        put("order", order)
        put("keywords", JSONArray(keywords))
    }

    companion object {
        private const val CUSTOM_PREFIX = "custom-"
        const val DEFAULT_EMOJI = "🏷️"
        private val tokenSplit = Regex("[^\\p{L}]+")

        val PRODUCE = Category(
            "PRODUCE", "Obst & Gemüse", "🥦", 0xFF2E9E5B, 0,
            listOf(
                "obst", "gemüse", "apfel", "äpfel", "banane", "birne", "tomate", "tomaten", "gurke", "salat",
                "paprika", "zwiebel", "kartoffel", "karotte", "möhre", "möhren", "zucchini", "brokkoli",
                "blumenkohl", "spinat", "beeren", "erdbeere", "erdbeeren", "himbeere", "himbeeren",
                "heidelbeere", "heidelbeeren", "trauben", "zitrone", "zitronen", "limette", "orange", "orangen",
                "mandarine", "mandarinen", "kiwi", "mango", "ananas", "avocado", "knoblauch", "pilze",
                "champignons", "lauch", "porree", "sellerie", "kohl", "radieschen", "ingwer", "kräuter",
                "petersilie", "schnittlauch", "basilikum", "melone", "pfirsich", "kirschen", "aubergine",
                "kürbis", "rucola", "fenchel", "spargel", "frühlingszwiebeln", "mais", "nektarine", "pflaume",
            ),
        )
        val BAKERY = Category(
            "BAKERY", "Brot & Gebäck", "🥐", 0xFFC98A2B, 1,
            listOf(
                "brot", "brötchen", "semmel", "semmeln", "toast", "baguette", "croissant", "brezel", "brezeln",
                "laugen", "kuchen", "wraps", "tortilla", "tortillas", "knäckebrot", "zwieback", "muffins",
            ),
        )
        val DAIRY = Category(
            "DAIRY", "Milch, Käse & Eier", "🧀", 0xFFE0B020, 2,
            listOf(
                "milch", "käse", "joghurt", "jogurt", "quark", "butter", "sahne", "schmand", "frischkäse",
                "mozzarella", "gouda", "parmesan", "feta", "eier", "ei", "margarine", "skyr", "kefir",
                "buttermilch", "pudding", "creme fraiche", "crème fraîche", "hafermilch", "mascarpone",
            ),
        )
        val MEAT = Category(
            "MEAT", "Fleisch & Fisch", "🥩", 0xFFD0503C, 3,
            listOf(
                "fleisch", "hack", "hackfleisch", "wurst", "würstchen", "schinken", "salami", "hähnchen",
                "huhn", "hühnchen", "pute", "steak", "schnitzel", "speck", "bacon", "lachs", "thunfisch",
                "fisch", "garnelen", "rind", "schwein", "aufschnitt", "frikadellen", "bratwurst", "chicken",
                "filet", "gulasch", "leberkäse", "geflügel",
            ),
        )
        val FROZEN = Category(
            "FROZEN", "Tiefkühl", "🧊", 0xFF3D8FD6, 4,
            listOf(
                "tiefkühl", "tk", "pizza", "eis", "pommes", "fischstäbchen", "eiswürfel", "tiefkühlpizza",
                "kroketten", "rahmspinat",
            ),
        )
        val PANTRY = Category(
            "PANTRY", "Vorrat & Konserven", "🥫", 0xFF9C6B3F, 5,
            listOf(
                "nudeln", "pasta", "spaghetti", "penne", "reis", "mehl", "zucker", "salz", "pfeffer", "öl",
                "olivenöl", "essig", "ketchup", "senf", "mayo", "mayonnaise", "soße", "sauce", "gewürz",
                "gewürze", "brühe", "konserve", "bohnen", "linsen", "kichererbsen", "tomatenmark",
                "passierte", "haferflocken", "müsli", "cornflakes", "honig", "marmelade", "nutella",
                "aufstrich", "hefe", "backpulver", "vanillezucker", "grieß", "couscous", "dosentomaten",
                "pesto", "erdnussbutter", "lasagneplatten", "puderzucker", "stärke",
            ),
        )
        val SNACKS = Category(
            "SNACKS", "Süßes & Snacks", "🍫", 0xFFB3478F, 6,
            listOf(
                "schokolade", "schoko", "chips", "kekse", "keks", "gummibärchen", "bonbons", "nüsse", "nuss",
                "popcorn", "riegel", "süßigkeiten", "cracker", "salzstangen", "flips", "kaugummi", "waffeln",
                "lakritz",
            ),
        )
        val DRINKS = Category(
            "DRINKS", "Getränke", "🥤", 0xFF1E9BB0, 7,
            listOf(
                "wasser", "saft", "cola", "limo", "limonade", "bier", "wein", "sekt", "kaffee", "tee",
                "sprudel", "schorle", "fanta", "sprite", "energy", "smoothie", "kakao", "eistee", "mineralwasser",
                "kaffeebohnen", "kaffeepads", "kapseln",
            ),
        )
        val DRUGSTORE = Category(
            "DRUGSTORE", "Drogerie", "🧴", 0xFF7D5BD6, 8,
            listOf(
                "shampoo", "duschgel", "seife", "zahnpasta", "zahncreme", "zahnbürste", "deo", "creme",
                "windeln", "feuchttücher", "taschentücher", "klopapier", "toilettenpapier", "rasierer",
                "tampons", "binden", "pflaster", "sonnencreme", "spülung", "wattepads", "bodylotion",
                "handcreme", "zahnseide", "haargel",
            ),
        )
        val HOUSEHOLD = Category(
            "HOUSEHOLD", "Haushalt", "🧽", 0xFF5C7A8A, 9,
            listOf(
                "spülmittel", "waschmittel", "müllbeutel", "müllsäcke", "alufolie", "frischhaltefolie",
                "backpapier", "schwamm", "schwämme", "küchenrolle", "reiniger", "putzmittel", "batterien",
                "glühbirne", "kerzen", "servietten", "spülmaschinentabs", "tabs", "weichspüler", "entkalker",
                "gefrierbeutel", "geschirrspülmittel",
            ),
        )
        val OTHER = Category("OTHER", "Sonstiges", "🛒", 0xFF6F7B74, Long.MAX_VALUE, emptyList())

        /** The built-in sections. */
        val builtIn: List<Category> = listOf(
            PRODUCE, BAKERY, DAIRY, MEAT, FROZEN, PANTRY,
            SNACKS, DRINKS, DRUGSTORE, HOUSEHOLD, OTHER,
        )

        /** All sections in list order, including the user's own ones. */
        fun all(custom: List<Category>): List<Category> = (builtIn + custom).sortedBy { it.order }

        /** A new section of the user. */
        fun create(label: String, emoji: String, color: Long, keywords: List<String>): Category = Category(
            id = CUSTOM_PREFIX + UUID.randomUUID(),
            label = label,
            emoji = emoji,
            color = color,
            order = System.currentTimeMillis(),
            keywords = keywords,
        )

        /** Guesses the section from a German product name. The user's own sections win a tie. */
        fun guess(name: String, custom: List<Category> = emptyList()): Category =
            (custom + builtIn).map { it to it.score(name) }
                .filter { it.second > 0 }
                .maxByOrNull { it.second }?.first
                ?: OTHER

        fun fromId(id: String?, custom: List<Category> = emptyList()): Category =
            custom.firstOrNull { it.id == id } ?: builtIn.firstOrNull { it.id == id } ?: OTHER

        fun fromJson(json: JSONObject): Category {
            val keywords = json.optJSONArray("keywords") ?: JSONArray()
            return Category(
                id = json.getString("id"),
                label = json.getString("label"),
                emoji = json.optString("emoji").ifBlank { DEFAULT_EMOJI },
                color = json.optLong("color", OTHER.color),
                order = json.optLong("order"),
                keywords = (0 until keywords.length()).map { keywords.getString(it) },
            )
        }

        /** "Hundefutter, Leckerli" -> the single products, without duplicates. */
        fun parseKeywords(text: String): List<String> =
            text.split(',', ';', '\n').map { it.trim() }.filter { it.isNotEmpty() }
                .distinctBy { it.lowercase(Locale.GERMAN) }
    }
}
