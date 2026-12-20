package net.magnum.core

/**
 * The Psalm finder: every use of a psalm that a mined book gives (table psalm_use, tools/gen_psalm_uses.py), found by need or by psalm.
 * Each book's use stays on its own card with its book and page; books are never merged (correspondence is not identity). Where books give
 * one psalm different kinds of use, [disagreement] says so in one line. Flagged uses (harm, binding, compelling) are shown only when the
 * owner's "Show flagged workings" switch is on, and open with a warning (owner's ruling, 16 Dec 2026).
 */
object PsalmFinder {
    data class Use(
        val id: String, val psalm: Int, val verses: String = "", val need: String, val families: List<String> = emptyList(),
        val steps: List<String> = emptyList(), val materials: String = "", val timing: String = "", val names: List<String> = emptyList(),
        val sourceCited: String = "", val numbering: String = "", val archiveId: String = "", val book: String, val author: String = "",
        val page: String = "", val rights: String = "paraphrase", val flagged: Boolean = false, val flagReason: String = "",
        val withheldNote: String = "", val notes: String = "", val dpId: String = "", val seq: Int = 0) {
        val pageLabel: String get() = when {
            page.isBlank() -> ""
            page.contains("pdf", true) || page.contains("printed", true) -> page
            else -> "p. $page" }
        val sourceLine: String get() = listOf(book, author).filter { it.isNotBlank() }.joinToString(", ") + if (pageLabel.isNotBlank()) " · $pageLabel" else ""
    }

    /** The search families, in the order the picker shows them (the generator's FAMILIES, then "other"). */
    val FAMILIES = listOf("protection", "health", "pregnancy and children", "money and work", "love and marriage", "court and justice", "travel", "enemies",
        "sleep and dreams", "study and wisdom", "peace of mind", "faith and devotion", "home and family", "weather, land and animals", "spirits and exorcism", "other")

    fun visible(uses: List<Use>, showFlagged: Boolean) = if (showFlagged) uses else uses.filter { !it.flagged }

    /** Whether [u] answers the typed words: every word in the book's need, its verses, its families or its steps. */
    fun matches(u: Use, query: String): Boolean {
        val ws = query.lowercase().split(Regex("[\\s,]+")).filter { it.length >= 2 }
        if (ws.isEmpty()) return true
        val hay = (u.need + " " + u.families.joinToString(" ") + " " + u.steps.joinToString(" ")).lowercase()
        return ws.all { hay.contains(it) }
    }

    /** One psalm in the need search: its uses, the books that give it. */
    data class Hit(val psalm: Int, val uses: List<Use>) { val books: Int get() = uses.map { it.book }.distinct().size }

    /** Every psalm any book gives for [family] (null: any) and the typed [query], grouped by psalm; psalms more books agree on come first. */
    fun byNeed(uses: List<Use>, family: String?, query: String): List<Hit> {
        if (family == null && query.isBlank()) return emptyList()
        return uses.filter { (family == null || family in it.families) && matches(it, query) }
            .groupBy { it.psalm }.map { (n, l) -> Hit(n, l.sortedWith(compareBy({ it.book }, { it.seq }))) }
            .sortedWith(compareByDescending<Hit> { it.books }.thenByDescending { it.uses.size }.thenBy { it.psalm })
    }

    /** Every book's uses of psalm [n], book by book (each book's uses in its own order). */
    fun forPsalm(uses: List<Use>, n: Int): List<Pair<String, List<Use>>> =
        uses.filter { it.psalm == n }.groupBy { it.book }.map { (b, l) -> b to l.sortedBy { it.seq } }.sortedBy { it.first }

    /** One line when two or more books give psalm [n] uses of different kinds (by family; "other" ignored), else null. */
    fun disagreement(byBook: List<Pair<String, List<Use>>>): String? {
        val fams = byBook.map { (b, l) -> b to l.flatMap { it.families }.filter { it != "other" }.toSortedSet() }.filter { it.second.isNotEmpty() }
        if (fams.size < 2) return null
        val shared = fams.map { it.second }.reduce { a, b -> a.intersect(b).toSortedSet() }
        if (fams.all { it.second == shared }) return null
        val head = if (shared.isEmpty()) "The books give this psalm different uses" else "The books agree on ${shared.joinToString(", ")}, and differ beyond it"
        return head + ": " + fams.joinToString("; ") { (b, f) -> "${short(b)}: ${(f - shared).ifEmpty { f }.joinToString(", ")}" } + "."
    }
    private fun short(book: String) = book.substringBefore(":").substringBefore(" (").trim()

    // ------------------------------------------------------------------------------------------ numbering
    /**
     * The psalm's number in the Greek (Septuagint) and Latin (Vulgate, Douay) numbering, from the Hebrew / King James number every book in
     * the finder uses. The two differ from Psalm 10 to 147: Hebrew 9-10 are Greek 9; 11-113 are one lower; 114-115 are 113; 116 is 114-115;
     * 117-146 are one lower; 147 is 146-147.
     */
    fun greekOf(hebrew: Int): String = when (hebrew) {
        in 1..8 -> "$hebrew"; 9, 10 -> "9"; in 11..113 -> "${hebrew - 1}"; 114, 115 -> "113"; 116 -> "114 and 115"
        in 117..146 -> "${hebrew - 1}"; 147 -> "146 and 147"; in 148..150 -> "$hebrew"; else -> "" }

    /** The Hebrew / King James number(s) of a Greek or Latin psalm number (the inverse of [greekOf]). */
    fun hebrewOf(greek: Int): List<Int> = when (greek) {
        in 1..8 -> listOf(greek); 9 -> listOf(9, 10); in 10..112 -> listOf(greek + 1); 113 -> listOf(114, 115); 114, 115 -> listOf(116)
        in 116..145 -> listOf(greek + 1); 146, 147 -> listOf(147); in 148..150 -> listOf(greek); else -> emptyList() }

    /** Whether the two numberings differ for Hebrew psalm [hebrew]. */
    fun numberingDiffers(hebrew: Int) = greekOf(hebrew) != hebrew.toString()

    /** The plain note shown on a psalm's page. */
    fun numberingNote(hebrew: Int): String = if (!numberingDiffers(hebrew))
        "Psalm $hebrew has the same number in the Hebrew and King James numbering and in the Greek and Latin (Septuagint, Vulgate, Douay) numbering."
    else "These books use the Hebrew and King James numbering. In the Greek and Latin numbering (Septuagint, Vulgate, Douay) this psalm is ${greekOf(hebrew)}. A Catholic or Orthodox book giving \"Psalm ${greekOf(hebrew).substringBefore(" ")}\" may mean this one."

    // ------------------------------------------------------------------------------------------ the weekday psalm
    data class DayPsalm(val weekday: String, val psalm: Int, val bookDay: String, val book: String, val page: String)

    /** The psalm the Singer prayer book appoints for [weekday] ("Monday" ...), or null when the table has none. */
    fun forWeekday(rows: List<DayPsalm>, weekday: java.time.DayOfWeek): DayPsalm? =
        rows.firstOrNull { it.weekday.equals(weekday.name, ignoreCase = true) }
}
