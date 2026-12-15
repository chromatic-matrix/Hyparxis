package net.magnum.core

/**
 * Geomantic chart arithmetic as Greer gives it (The Art and Practice of Geomancy, pp. 73-87, 102-131).
 * A figure is four lines (head/Fire, neck/Air, body/Water, feet/Earth), each 1 (single dot) or 2 (double).
 */
object Geomancy {
    /** Line by line: same = double (2), different = single (1). */
    fun add(a: List<Int>, b: List<Int>): List<Int> = a.indices.map { if (a[it] == b[it]) 2 else 1 }
    fun points(f: List<Int>) = f.sum()

    data class Chart(val mothers: List<List<Int>>, val daughters: List<List<Int>>, val nieces: List<List<Int>>,
                     val rightWitness: List<Int>, val leftWitness: List<Int>, val judge: List<Int>, val reconciler: List<Int>) {
        /** Houses 1-12: Mothers 1-4, Daughters 1-4, Nieces 1-4 (p. 102). */
        val houses: List<List<Int>> get() = mothers + daughters + nieces
        /** Index (projection of points): single points in the first twelve figures, reduced by 12; 0 counts as 12 (p. 129). */
        val index: Int get() = houses.sumOf { f -> f.count { it == 1 } }.let { r -> (r % 12).let { if (it == 0) 12 else it } }
        /** Part of Fortune: all points in the first twelve figures, reduced to 1-12. */
        val partOfFortune: Int get() = houses.sumOf { points(it) }.let { r -> (r % 12).let { if (it == 0) 12 else it } }
    }

    /** [lines]: 16 values, read as odd (single) or even (double), one line at a time, four lines per Mother. */
    fun cast(lines: List<Int>): Chart {
        require(lines.size == 16)
        val m = (0 until 4).map { i -> (0 until 4).map { k -> if (lines[i * 4 + k] % 2 == 1) 1 else 2 } }
        val d = (0 until 4).map { line -> (0 until 4).map { mother -> m[mother][line] } }
        val n = listOf(add(m[0], m[1]), add(m[2], m[3]), add(d[0], d[1]), add(d[2], d[3]))
        val rw = add(n[0], n[1]); val lw = add(n[2], n[3]); val j = add(rw, lw)
        return Chart(m, d, n, rw, lw, j, add(m[0], j))
    }
}
