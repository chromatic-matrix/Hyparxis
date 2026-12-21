package net.magnum.core

/**
 * Sigils on planetary magic squares, as Regardie describes (How to Make and Use Talismans, pp. 31-42 of your copy):
 * spell the name in Hebrew, take each letter's number, reduce any number too large for the square by Aiq Beker (drop zeros:
 * Lamed 30 -> 3 on Saturn; Resh 200 -> 2 on Saturn but 20 on Mars), then trace a line through the cells in order.
 * Western numerology (A-I = 1-9, J-R = 1-9, S-Z = 1-8) is his alternative (pp. 39-42).
 */
object Kamea {
    data class Letter(val name: String, val glyph: String, val value: Int)
    val HEBREW = listOf(Letter("Aleph", "א", 1), Letter("Beth", "ב", 2), Letter("Gimel", "ג", 3), Letter("Daleth", "ד", 4), Letter("Heh", "ה", 5),
        Letter("Vav", "ו", 6), Letter("Zayin", "ז", 7), Letter("Cheth", "ח", 8), Letter("Teth", "ט", 9), Letter("Yod", "י", 10), Letter("Kaph", "כ", 20),
        Letter("Lamed", "ל", 30), Letter("Mem", "מ", 40), Letter("Nun", "נ", 50), Letter("Samekh", "ס", 60), Letter("Ayin", "ע", 70), Letter("Peh", "פ", 80),
        Letter("Tzaddi", "צ", 90), Letter("Qoph", "ק", 100), Letter("Resh", "ר", 200), Letter("Shin", "ש", 300), Letter("Tav", "ת", 400))

    fun parse(rows: String): List<List<Int>> = rows.split("/").map { r -> r.trim().split(Regex("\\s+")).map { it.toInt() } }

    /** The magic constant of each planet's square: Saturn 15, Jupiter 34, Mars 65, Sun 111, Venus 175, Mercury 260, Moon 369. */
    val CONSTANT = mapOf("Saturn" to 15, "Jupiter" to 34, "Mars" to 65, "Sun" to 111, "Venus" to 175, "Mercury" to 260, "Moon" to 369)

    /**
     * What keeps [g] from being a true magic square of [constant]: numbers 1..n*n once each, every row, column and both diagonals
     * summing to the constant. Empty when it is one. (The same check tools/build_core.py makes on the kamea table at build time.)
     */
    fun magicProblems(g: List<List<Int>>, constant: Int): List<String> {
        val n = g.size; val out = ArrayList<String>()
        if (n < 3 || g.any { it.size != n }) return listOf("not $n x $n")
        if (g.flatten().sorted() != (1..n * n).toList()) out += "numbers are not 1..${n * n} once each"
        g.forEachIndexed { i, r -> if (r.sum() != constant) out += "row ${i + 1} sums to ${r.sum()}" }
        for (j in 0 until n) { val s = (0 until n).sumOf { g[it][j] }; if (s != constant) out += "column ${j + 1} sums to $s" }
        val d1 = (0 until n).sumOf { g[it][it] }; val d2 = (0 until n).sumOf { g[it][n - 1 - it] }
        if (d1 != constant) out += "diagonal sums to $d1"
        if (d2 != constant) out += "anti-diagonal sums to $d2"
        return out
    }

    /**
     * Aiq Beker. [full] = drop every zero (Regardie's worked examples: Zazel and Bartzabel, p. 32; the usual Golden Dawn sigils);
     * otherwise drop only as many zeros as needed to fit the square (his step text on p. 31: Resh 200 -> 20 on Mars). The book is inconsistent.
     */
    fun reduce(v: Int, max: Int, full: Boolean = true): Int { var x = v; while ((full || x > max) && x >= 10 && x % 10 == 0) x /= 10; return x }

    /** English "Kabbalah" table as Cortubí prints it (Creating Sigils with Planetary Magick Squares, p. 36): A-I 1-9, J-R 10-90, S-Z 100-800. */
    fun englishKabbalah(c: Char): Int? = c.uppercaseChar().let { if (it !in 'A'..'Z') null else { val i = it - 'A'; listOf(1, 10, 100)[i / 9] * (i % 9 + 1) } }

    /** How a phrase is prepared before tracing (Cortubí pp. 24, 39-40). */
    enum class Prep(val label: String) { ALL("Every letter"), CONSONANTS_ONCE("Consonants, each once"), NO_REPEATS("Every letter, no number twice in a row") }
    fun prepare(phrase: String, prep: Prep, table: (Char) -> Int?): List<Int> {
        val letters = phrase.uppercase().filter { it in 'A'..'Z' }
        return when (prep) {
            Prep.ALL -> letters.mapNotNull(table)
            Prep.CONSONANTS_ONCE -> letters.filter { it !in "AEIOU" }.toList().distinct().mapNotNull(table)
            Prep.NO_REPEATS -> letters.mapNotNull(table).fold(mutableListOf()) { acc, v -> if (acc.lastOrNull() != v) acc += v; acc }
        }
    }

    /** Western (Pythagorean) values as Regardie gives them. */
    fun western(c: Char): Int? = c.uppercaseChar().let { if (it in 'A'..'Z') (it - 'A') % 9 + 1 else null }

    /** Cell (row, col) of each number in order, after reduction. Numbers that still do not fit are skipped and reported. */
    data class Trace(val numbers: List<Int>, val cells: List<Pair<Int, Int>>, val skipped: List<Int>)
    fun trace(values: List<Int>, square: List<List<Int>>, full: Boolean = true): Trace {
        val n = square.size; val max = n * n
        val where = buildMap { square.forEachIndexed { r, row -> row.forEachIndexed { c, v -> put(v, r to c) } } }
        val red = values.map { reduce(it, max, full) }
        return Trace(red, red.mapNotNull { where[it] }, red.filter { it !in where })
    }
}
