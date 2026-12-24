package net.magnum.core

/**
 * Magic squares made by the rules the books state.
 *  - A square for any sum in the four elemental forms of the Occult Encyclopedia of Magic Squares (pp. 10-11, 14, 19-20, 41): its own base pattern for
 *    the order and element, every cell raised by the whole part and the n largest cells by the remainder too.
 *  - The first number of a wafq for a wanted sum, Manbaʿ Uṣūl al-Ḥikma pp. 56-58, 64: (S - d·n·(n²-1)/2) / n, whole numbers only.
 *  - A four-square from a constant, Shams al-Maʿārif p. 725: (N - 30) / 4, the remainder added to the last four cells in order.
 *  - A name from a number, the Encyclopedia pp. 29-31: take away the ending's value (adding 360 first when nothing would be left), spell what remains in
 *    Hebrew letters in spoken order, and add the ending: AL (31) for an angel, Takesh (329) for a jinn.
 * Every square is tested before it is returned: all rows, all columns and both diagonals.
 */
object Wafq {
    val ELEMENTS = listOf("Fire", "Air", "Water", "Earth")
    class Pattern(val grid: List<List<Int>>, val remainder: Boolean)
    class Square(val grid: List<List<Int>>, val sum: Int, val note: String) { val n get() = grid.size; val least get() = grid.minOf { it.min() }; val greatest get() = grid.maxOf { it.max() } }
    fun parse(json: String): Map<String, Pattern> { val o = org.json.JSONObject(json); return o.keys().asSequence().associateWith { k -> val p = o.getJSONObject(k); val g = p.getJSONArray("grid")
        Pattern((0 until g.length()).map { i -> g.getJSONArray(i).let { r -> (0 until r.length()).map { r.getInt(it) } } }, p.optBoolean("remainder")) } }
    @Volatile private var kept: Map<String, Pattern>? = null
    fun patterns(ctx: android.content.Context) = kept ?: parse(ctx.assets.open("square_patterns.json").bufferedReader().use { it.readText() }).also { kept = it }

    fun lines(g: List<List<Int>>): List<Int> { val n = g.size; return g.map { it.sum() } + (0 until n).map { j -> g.sumOf { it[j] } } + g.indices.sumOf { g[it][it] } + g.indices.sumOf { g[it][n - 1 - it] } }
    fun magic(g: List<List<Int>>, sum: Int) = lines(g).all { it == sum }
    fun constant(n: Int) = n * (n * n + 1) / 2
    /** The orders 3 to 10 that can carry [sum] in this element, each with why not when it cannot. */
    fun fits(patterns: Map<String, Pattern>, sum: Int, element: String): List<Pair<Int, String?>> = (3..10).map { n -> val p = patterns["${n}x$n $element"]; val m = constant(n)
        n to when { p == null -> "the book prints no $element pattern of this order"; sum < m -> "the least sum of this order is $m"; (sum - m) % n != 0 && (n == 3 || !p.remainder) -> "the sum leaves a remainder this order cannot carry"; else -> null } }
    /** The Encyclopedia's rule: each cell = rank + q, and + rem for the n largest ranks. */
    fun forSum(patterns: Map<String, Pattern>, sum: Int, n: Int, element: String): Square? { val p = patterns["${n}x$n $element"] ?: return null; val m = constant(n); if (sum < m) return null
        val q = (sum - m) / n; val rem = (sum - m) % n; if (rem != 0 && (n == 3 || !p.remainder)) return null
        val g = p.grid.map { r -> r.map { it + q + if (it > n * (n - 1)) rem else 0 } }; if (!magic(g, sum)) return null
        return Square(g, sum, if (rem == 0) "Every cell is the pattern's number plus $q." else "Every cell is the pattern's number plus $q; the $n largest carry $rem more, so the series skips.") }
    /** Manbaʿ's first number for sum [s], side [n] and step [d]; null when it is not whole or less than one. */
    fun first(s: Int, n: Int, d: Int = 1): Int? { val top = s - d * n * (n * n - 1) / 2; return if (top > 0 && top % n == 0) top / n else null }
    /** A square in the pattern's order beginning at [first] and rising by [d]. */
    fun rising(p: Pattern, first: Int, d: Int = 1): Square { val g = p.grid.map { r -> r.map { first + d * (it - 1) } }; return Square(g, g[0].sum(), "Begins at $first and rises by $d.") }
    /** Shams al-Maʿārif's four-square of constant [n4]. */
    fun shams(patterns: Map<String, Pattern>, n4: Int): Square? = if (n4 < 34) null else forSum(patterns, n4, 4, "Earth")?.let { Square(it.grid, it.sum, "(N - 30) / 4 = ${(n4 - 30) / 4}, remainder ${(n4 - 30) % 4}" + if ((n4 - 30) % 4 != 0) ", added to the last four cells." else ".") }

    /**
     * Red Magick, pp. 96, 100-101: the verse square. key = (T - 30) / 4 whole, and each of the sixteen places of the model square (four quarters, each cut
     * into a top, left, right and bottom triangle: 7 4 13 10 / 1 8 9 16 / 3 6 11 14 / 5 2 15 12) holds key + place - 1. Each quarter then totals T when nothing is left over.
     * The book names a remainder (its case: 16,787, key 4,189, remainder 1, p. 96) and does not say where it goes: it is reported, not placed.
     */
    class KeySquare(val total: Int, val key: Int, val remainder: Int, /** top-left, top-right, bottom-left, bottom-right; each top, left, right, bottom */ val quarters: List<List<Int>>) { val quarterSum get() = quarters[0].sum() }
    val KEY_MODEL = listOf(listOf(7, 4, 13, 10), listOf(1, 8, 9, 16), listOf(3, 6, 11, 14), listOf(5, 2, 15, 12))
    fun keySquare(total: Int): KeySquare? = if (total < 34) null else ((total - 30) / 4).let { k -> KeySquare(total, k, (total - 30) % 4, KEY_MODEL.map { q -> q.map { k + it - 1 } }) }

    private val UNITS = "אבגדהוזחט"; private val TENS = "יכלמנסעפצ"; private val HUND = "קרשת"
    private val LAT = mapOf('א' to "A", 'ב' to "B", 'ג' to "G", 'ד' to "D", 'ה' to "H", 'ו' to "V", 'ז' to "Z", 'ח' to "Ch", 'ט' to "T", 'י' to "Y", 'כ' to "K", 'ל' to "L", 'מ' to "M", 'נ' to "N", 'ס' to "S", 'ע' to "O", 'פ' to "P", 'צ' to "Tz", 'ק' to "Q", 'ר' to "R", 'ש' to "Sh", 'ת' to "Th")
    /** A number below 1000 in Hebrew letters, hundreds first (Tav repeated for each 400). */
    private fun below1000(x: Int): String { var v = x; val sb = StringBuilder(); while (v >= 400) { sb.append('ת'); v -= 400 }; if (v >= 100) { sb.append(HUND[v / 100 - 1]); v %= 100 }; if (v >= 10) { sb.append(TENS[v / 10 - 1]); v %= 10 }; if (v > 0) sb.append(UNITS[v - 1]); return sb.toString() }
    fun letters(x: Int): String = if (x >= 1000) (if (x / 1000 > 1) below1000(x / 1000) else "") + "תתר" + below1000(x % 1000) else below1000(x)
    data class Name(val kind: String, val residual: Int, val hebrew: String, val latin: String, val added360: Boolean)
    /** The angel and the jinn of a key number, in Hebrew, by the Encyclopedia's rule. Vowels are the reader's to supply: the book says to vocalise freely. */
    fun names(key: Int): List<Name> = listOf(Triple("Angel", 31, "אל"), Triple("Jinn", 329, "שכט")).map { (kind, v, end) -> val add = key - v <= 0; val r = key - v + if (add) 360 else 0; val h = letters(r) + end
        Name(kind, r, h, h.map { LAT[it] ?: "" }.joinToString("-"), add) }
}
