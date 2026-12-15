package net.magnum.core

/**
 * Keys for reading the natal chart against a book of delineations (Riske, AST-0010, and any book that uses
 * "<Planet> in <Sign>", "<Planet> in <n>th house", grouped aspect names). Houses are whole-sign from the Ascendant
 * (the owner's chosen system); the book's own text may assume another house system.
 */
object NatalRead {
    val SIGNS = net.magnum.core.SIGNS
    fun sign(lon: Double) = SIGNS[(((lon % 360) + 360) % 360 / 30).toInt()]
    fun wholeSignHouse(lon: Double, asc: Double): Int = ((((lon % 360) + 360) % 360 / 30).toInt() - (((asc % 360) + 360) % 360 / 30).toInt() + 12) % 12 + 1
    fun ordinal(n: Int) = "$n" + when { n in 11..13 -> "th"; n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"; else -> "th" }

    /** Possible headings for an aspect between [a] and [b], in the orders and groupings books use. */
    fun aspectKeys(a: String, b: String, aspect: String): List<String> {
        val forms = when (aspect) { "conjunct" -> listOf("conjunct", "conjunction"); "square" -> listOf("square/opposition", "square")
            "opposite" -> listOf("square/opposition", "opposition", "opposite"); "sextile" -> listOf("sextile/trine", "sextile"); "trine" -> listOf("sextile/trine", "trine"); else -> listOf(aspect) }
        val angle = mapOf("Ascendant" to "Ascendant/Opposition Descendant", "Midheaven" to "Midheaven/Opposition IC")
        return buildList {
            for (f in forms) for ((x, y) in listOf(a to b, b to a)) {
                add("$x $f $y")
                if (f == "conjunct" || f == "opposition" || f == "opposite") angle[y]?.let { add("$x conjunct $it") }
            }
        }.distinct()
    }
}
