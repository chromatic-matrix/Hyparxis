package net.magnum.core

/**
 * Checks a number square (wafq / kamea) as printed: the sum of every row, column and the two diagonals, whether they agree, and
 * which lines break the pattern. Given a target (for example the abjad value of the divine name the square is built on, as al-Buni's
 * squares are), it also says which lines miss the target. Misprints in the books show up here; nothing is corrected automatically.
 */
object SquareCheck {
    data class Line(val label: String, val sum: Long)
    data class Result(val n: Int, val lines: List<Line>, val constant: Long?, val target: Long?, val odd: List<Line>, val repeats: List<Long>) {
        /** Every row, column and both diagonals share one sum. */
        val magic: Boolean get() = lines.map { it.sum }.distinct().size == 1
    }

    /** [cells] row by row; null for an unreadable cell (its lines are then left out of the comparison). */
    fun check(cells: List<List<Long?>>, target: Long? = null): Result {
        val n = cells.size; require(n >= 3 && cells.all { it.size == n }) { "a square needs n rows of n cells, n at least 3" }
        val lines = mutableListOf<Pair<String, List<Long?>>>()
        for (r in 0 until n) lines += "row ${r + 1}" to cells[r]
        for (c in 0 until n) lines += "column ${c + 1}" to cells.map { it[c] }
        lines += "diagonal (top left to bottom right)" to (0 until n).map { cells[it][it] }
        lines += "diagonal (top right to bottom left)" to (0 until n).map { cells[it][n - 1 - it] }
        val sums = lines.filter { (_, v) -> v.all { it != null } }.map { (l, v) -> Line(l, v.sumOf { it!! }) }
        // the common sum: the target if given, else the most frequent
        val common = target ?: sums.groupingBy { it.sum }.eachCount().maxByOrNull { it.value }?.key
        val reps = cells.flatten().filterNotNull().groupingBy { it }.eachCount().filter { it.value > 1 }.keys.sorted()
        return Result(n, sums, common, target, sums.filter { it.sum != common }, reps)
    }

    /** Cells from text: rows on separate lines, numbers separated by spaces or commas; "?" marks an unreadable cell. Arabic-Indic digits are accepted. */
    fun parse(text: String): List<List<Long?>> = text.lines().map { it.trim() }.filter { it.isNotEmpty() }.map { row ->
        row.split(Regex("[\\s,;]+")).filter { it.isNotEmpty() }.map { t -> val w = t.map { ch -> if (ch in '٠'..'٩') ('0' + (ch - '٠')) else if (ch in '۰'..'۹') ('0' + (ch - '۰')) else ch }.joinToString("")
            if (w == "?") null else w.toLongOrNull() } }
}
