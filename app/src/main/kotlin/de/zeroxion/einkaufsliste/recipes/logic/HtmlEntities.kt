package de.zeroxion.einkaufsliste.recipes.logic

/** Turns HTML entities into characters: "1 &frac12; TL" -> "1 ½ TL", "K&auml;se" and "K&#228;se" -> "Käse". */
object HtmlEntities {

    private val entity = Regex("&(?:#(\\d{1,7})|#[xX]([0-9a-fA-F]{1,6})|([A-Za-z][A-Za-z0-9]*));")

    /** The names for the characters 160 to 255 in their order. */
    private val latin1 = (
        "nbsp iexcl cent pound curren yen brvbar sect uml copy ordf laquo not shy reg macr " +
            "deg plusmn sup2 sup3 acute micro para middot cedil sup1 ordm raquo frac14 frac12 frac34 iquest " +
            "Agrave Aacute Acirc Atilde Auml Aring AElig Ccedil Egrave Eacute Ecirc Euml Igrave Iacute Icirc Iuml " +
            "ETH Ntilde Ograve Oacute Ocirc Otilde Ouml times Oslash Ugrave Uacute Ucirc Uuml Yacute THORN szlig " +
            "agrave aacute acirc atilde auml aring aelig ccedil egrave eacute ecirc euml igrave iacute icirc iuml " +
            "eth ntilde ograve oacute ocirc otilde ouml divide oslash ugrave uacute ucirc uuml yacute thorn yuml"
        ).split(' ').withIndex().associate { (i, name) -> name to (160 + i).toChar().toString() }

    private val named = latin1 + mapOf(
        "amp" to "&", "quot" to "\"", "apos" to "'", "lt" to "<", "gt" to ">",
        "ndash" to "–", "mdash" to "—", "hellip" to "…", "bull" to "•", "euro" to "€", "trade" to "™",
        "lsquo" to "‘", "rsquo" to "’", "sbquo" to "‚", "ldquo" to "“", "rdquo" to "”", "bdquo" to "„",
        "OElig" to "Œ", "oelig" to "œ",
        "half" to "½", "frac13" to "⅓", "frac23" to "⅔", "frac15" to "⅕", "frac18" to "⅛", "frasl" to "/",
    )

    /** Unknown entities stay as they are. */
    fun decode(text: String): String = entity.replace(text) { m ->
        val (decimal, hex, name) = m.destructured
        when {
            name.isNotEmpty() -> named[name]
            else -> (if (decimal.isNotEmpty()) decimal.toInt() else hex.toInt(16))
                .takeIf { it in 32..0x10FFFF && it !in 0xD800..0xDFFF }
                ?.let { String(Character.toChars(it)) }
        } ?: m.value
    }
}
