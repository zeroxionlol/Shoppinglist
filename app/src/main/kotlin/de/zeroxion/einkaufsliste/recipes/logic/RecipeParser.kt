package de.zeroxion.einkaufsliste.recipes.logic

import de.zeroxion.einkaufsliste.data.Quantity
import de.zeroxion.einkaufsliste.parsing.ItemParser
import de.zeroxion.einkaufsliste.parsing.ParsedItem
import java.util.Locale

/**
 * Turns the ingredient lines of a recipe into shopping list products.
 *
 * Understands the usual ways of writing ingredients:
 *  - "600 g Kartoffeln", "2 Zwiebeln", "1 Prise Salz", "¼ TL Pfeffer", "1/2 Bund Petersilie"
 *  - amount at the end, as in recipe apps: "Kartoffeln 600 g", "Möhren – 120 g", "Eier: 3"
 *  - ranges: "1 - 2 Knoblauchzehen" -> 2, so that enough is bought
 *  - preparation notes are dropped: "Möhren, in Würfeln (1 cm)" -> "Möhren", "3 geh. TL Brühe" -> 3 TL Brühe
 *  - text copied from a recipe app where name, note and amount are separate lines
 *    ("Möhren" / "in Würfeln (1 cm)" / "120 g") becomes one product
 */
object RecipeParser {

    private val de = Locale.GERMAN

    private val bullet = Regex("^\\s*(?:[-*•·–—>✅☐☑✔️]+|\\d+[.)](?=\\s)|\\[[ xX]?])\\s*")
    private val parentheses = Regex("\\s*\\([^)]*\\)")
    private val fillerWords = Regex(
        "(?<!\\p{L})(?:geh\\.|gehäufte?[rnsm]?|gestr\\.|gestrichene?[rnsm]?|ca\\.|circa|etwa|knapp|reichlich)(?!\\p{L})\\s*",
        RegexOption.IGNORE_CASE,
    )

    /** "1 - 2 Knoblauchzehen", "3–4 Prisen Pfeffer" – only at the start, "Mehl Type 405 – 500 g" is no range. */
    private val leadingRange = Regex("^\\d+(?:[.,]\\d+)?\\s*[-–—]\\s*(?=\\d)")

    /** A comma that is not part of a number like "1,5". Everything after it is a preparation note. */
    private val noteComma = Regex("(?<!\\d),|,(?!\\d)")

    /** "Kartoffeln 600 g", "Möhren – 120 g", "Eier: 3", "Pfeffer 0,25 TL" */
    private val trailingAmount = Regex(
        "^(.*?\\p{L}.*?)\\s*(?:[-–—:]\\s*)?\\s(\\d+(?:[.,]\\d+)?)\\s*([\\p{L}.]+)?$",
    )

    /** A line that is only an amount: "120 g", "3 TL", "2". */
    private val amountOnly = Regex("^(\\d+(?:[.,]\\d+)?)\\s*([\\p{L}.]+)?$")

    /** Lines that only describe the preparation: "in Würfeln (1 cm)", "nach Belieben", "zum Bestreuen". */
    private val noteStarts = setOf("in", "im", "zum", "zur", "für", "nach", "ohne", "je", "à", "oder", "evtl.")

    /** Parses one ingredient line. Returns null for empty lines, headings like "Für die Soße:" and notes. */
    fun parseIngredient(line: String): ParsedItem? {
        val text = clean(line) ?: return null
        if (isNote(text)) return null
        parseAmountOnly(text)?.let { return null }

        // Amount at the end ("Kartoffeln 600 g") – only if what follows the number really is a unit.
        if (!text.first().isDigit()) {
            trailingAmount.find(text)?.let { m ->
                val name = m.groupValues[1].trim().trimEnd('-', '–', '—', ':').trim()
                val amount = Quantity.parseNumber(m.groupValues[2])
                val unitWord = m.groupValues[3]
                val unit = if (unitWord.isEmpty()) null else Quantity.canonicalUnit(unitWord)
                val isTypeNumber = name.lowercase(de).let { it.endsWith(" type") || it.endsWith(" typ") }
                if (name.isNotEmpty() && amount != null && amount > 0 && !isTypeNumber &&
                    (unitWord.isEmpty() || unit != null)
                ) {
                    return ParsedItem(capitalize(name), amount, unit)
                }
            }
        }
        return ItemParser.parseFragment(text)
    }

    /**
     * All ingredients of a recipe. A line with only an amount belongs to the ingredient above it.
     * The same ingredient twice is added up if the units match.
     */
    fun parseIngredients(lines: List<String>): List<ParsedItem> {
        val result = LinkedHashMap<String, ParsedItem>()
        var lastKey: String? = null
        for (line in lines) {
            val text = clean(line) ?: continue
            if (isNote(text)) continue
            val onlyAmount = parseAmountOnly(text)
            if (onlyAmount != null) {
                val key = lastKey ?: continue
                val previous = result[key] ?: continue
                if (previous.amount == null) {
                    result[key] = previous.copy(amount = onlyAmount.first, unit = onlyAmount.second)
                }
                lastKey = null
                continue
            }
            val item = parseIngredient(line) ?: continue
            val key = item.name.lowercase(de)
            val existing = result[key]
            result[key] = when {
                existing == null -> item
                existing.amount != null && item.amount != null && existing.unit == item.unit ->
                    existing.copy(amount = existing.amount + item.amount)
                else -> existing
            }
            lastKey = key.takeIf { item.amount == null }
        }
        return result.values.toList()
    }

    /** Splits pasted or typed text into ingredient lines (one per line, empty lines removed). */
    fun splitLines(text: String): List<String> =
        text.replace("\r", "").split('\n').map { it.trim() }.filter { it.isNotEmpty() }

    /** Removes bullets, notes in brackets or after a comma and words like "geh." – null if nothing is left. */
    private fun clean(line: String): String? {
        var text = normalizeFractions(line.trim())
        if (text.isEmpty() || text.endsWith(":")) return null
        text = text.replace(bullet, "").replace(leadingRange, "").replace(parentheses, " ").replace(fillerWords, "")
        noteComma.find(text)?.let { text = text.substring(0, it.range.first) }
        text = text.replace(Regex("\\s+"), " ").trim().trimEnd('.', ';', '-', '–').trim()
        return text.ifEmpty { null }
    }

    private fun isNote(text: String): Boolean {
        val first = text.substringBefore(' ')
        return first.first().isLowerCase() && first.lowercase(de) in noteStarts
    }

    private fun parseAmountOnly(text: String): Pair<Double, String?>? {
        val m = amountOnly.find(text) ?: return null
        val amount = Quantity.parseNumber(m.groupValues[1])?.takeIf { it > 0 } ?: return null
        val unitWord = m.groupValues[2]
        if (unitWord.isEmpty()) return amount to null
        val unit = Quantity.canonicalUnit(unitWord) ?: return null
        return amount to unit
    }

    /** "½" -> "0,5", "1/2" -> "0,5", "1 ½" and "1 1/2" -> "1,5" */
    private fun normalizeFractions(text: String): String = text
        .replace(Regex("(?:(\\d+)\\s+)?(\\d+)\\s*/\\s*(\\d+)")) { m ->
            val whole = m.groupValues[1].toDoubleOrNull() ?: 0.0
            val a = m.groupValues[2].toDouble()
            val b = m.groupValues[3].toDouble()
            if (b == 0.0) m.value else Quantity.formatNumber(Math.round((whole + a / b) * 100) / 100.0)
        }
        .replace(Regex("(\\d*)\\s*([½¼¾⅓⅔⅕⅛])")) { m ->
            val decimals = fractions.getValue(m.groupValues[2])
            val whole = m.groupValues[1]
            if (whole.isEmpty()) m.value.replace(m.groupValues[2], "0,$decimals") else "$whole,$decimals"
        }

    private val fractions = mapOf("½" to "5", "¼" to "25", "¾" to "75", "⅓" to "33", "⅔" to "67", "⅕" to "2", "⅛" to "13")

    private fun capitalize(text: String): String =
        text.replaceFirstChar { if (it.isLowerCase()) it.titlecase(de) else it.toString() }
}
