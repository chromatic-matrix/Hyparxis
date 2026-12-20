package net.magnum.core

/**
 * Two books side by side (tables source_pair_set, source_pair and paired_text; tools/gen_source_pairs.py). A pair set names two works;
 * each join of an item of one to an item of the other carries its basis ("same hymn number (15); Taylor names it ..."). Items only one
 * book has stay unpaired: nothing is guessed. Relation "same_text" marks a reprint of another book's words (listed once, under the original).
 * First set: the Orphic hymns in Thomas Taylor (1824) and in Sara L. Mastros's Orphic Hymns Grimoire.
 */
object SourcePairs {
    data class SetInfo(val id: String, val title: String, val aArchive: String, val aLabel: String, val bArchive: String, val bLabel: String, val note: String)
    data class Item(
        val setId: String, val archiveId: String, val key: String, val kind: String, val number: Int?, val title: String, val deity: String = "",
        val incense: String = "", val planet: String = "", val planetBasis: String = "", val text: String = "", val page: String = "",
        val rights: String = "", val details: Map<String, List<String>> = emptyMap(), val flagged: Boolean = false, val flagReason: String = "",
        val ritId: String = "", val dpId: String = "", val seq: Int = 0) {
        fun detail(k: String): String = details[k]?.joinToString("; ").orEmpty()
    }
    data class Pair(val setId: String, val aArchive: String, val aKey: String, val bArchive: String, val bKey: String, val basis: String, val relation: String)

    /** One line of the side-by-side list: work A's item, work B's item (either may be missing), the join basis, B's attached workings. */
    data class Row(val number: Int?, val a: Item?, val b: Item?, val basis: String?, val workings: List<Item> = emptyList()) {
        val paired: Boolean get() = a != null && b != null
        val label: String get() = a?.deity?.takeIf { it.isNotBlank() } ?: b?.deity ?: a?.title ?: b?.title ?: ""
    }

    /** The rows of [set], by number (unnumbered last): every pair, then every item of either book left unpaired. Workings (kind "working")
     *  of book B go with the row whose B item has their number. */
    fun rows(set: SetInfo, items: List<Item>, pairs: List<Pair>): List<Row> {
        val a = items.filter { it.archiveId == set.aArchive && it.kind != "working" }.associateBy { it.key }
        val b = items.filter { it.archiveId == set.bArchive && it.kind != "working" }.associateBy { it.key }
        val works = items.filter { it.archiveId == set.bArchive && it.kind == "working" }.groupBy { it.number }
        val joins = pairs.filter { it.setId == set.id && it.relation == "pair" && it.aKey in a && it.bKey in b }
        val usedA = joins.map { it.aKey }.toSet(); val usedB = joins.map { it.bKey }.toSet()
        val out = joins.map { p -> val x = a.getValue(p.aKey); val y = b.getValue(p.bKey); Row(x.number ?: y.number, x, y, p.basis, works[y.number].orEmpty()) } +
            a.values.filter { it.key !in usedA }.map { Row(it.number, it, null, null) } +
            b.values.filter { it.key !in usedB }.map { Row(it.number, null, it, null, works[it.number].orEmpty()) }
        return out.sortedWith(compareBy<Row>({ it.number == null }, { it.number ?: 0 }, { if (it.a != null) 0 else 1 }))
    }

    /** Reprints: the reprint's key to (the original's key, basis), from pairs of relation "same_text". */
    fun sameText(pairs: List<Pair>): Map<String, kotlin.Pair<String, String>> =
        pairs.filter { it.relation == "same_text" }.associate { it.bKey to (it.aKey to it.basis) }

    /** Rows whose number, either book's name for the god, or title contains [q] (case ignored); all rows for a blank query. */
    fun search(rows: List<Row>, q: String): List<Row> { val t = q.trim(); if (t.isEmpty()) return rows
        return rows.filter { r -> r.number?.toString() == t || listOfNotNull(r.a?.deity, r.b?.deity, r.a?.title, r.b?.title, r.a?.incense).any { it.contains(t, true) } } }
}
