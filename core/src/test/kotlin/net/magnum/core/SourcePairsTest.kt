package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

/** Two books side by side, on invented items (no book is read); the generator is tested by tools/test_gen_psalm_uses.py. */
class SourcePairsTest {
    private val set = SourcePairs.SetInfo("s", "Two", "A", "Book A", "B", "Book B", "")
    private fun it(arc: String, n: Int?, kind: String = "hymn", deity: String = "God $n") = SourcePairs.Item("s", arc, if (kind == "hymn") "hymn:$n" else "working:$n", kind, n, "Title $n", deity)
    private val items = listOf(it("A", 1, deity = "HECATE"), it("A", 8), it("B", 0), it("B", 1, deity = "Hekate"), it("B", 1, "working"))
    private val pairs = listOf(SourcePairs.Pair("s", "A", "hymn:1", "B", "hymn:1", "same hymn number (1)", "pair"),
        SourcePairs.Pair("t", "A", "DP-1", "C", "DP-9", "same text", "same_text"))

    @Test fun pairedUnpairedAndWorkings() {
        val rows = SourcePairs.rows(set, items, pairs)
        assertEquals(listOf(0, 1, 8), rows.map { it.number })
        val one = rows.first { it.number == 1 }
        assertTrue(one.paired); assertEquals("same hymn number (1)", one.basis); assertEquals(1, one.workings.size); assertEquals("HECATE", one.label)
        assertNull(rows.first { it.number == 8 }.b); assertNull(rows.first { it.number == 0 }.a)   // left unpaired, never guessed
        assertNull(rows.first { it.number == 8 }.basis)
    }

    @Test fun sameTextAndSearch() {
        assertEquals(mapOf("DP-9" to ("DP-1" to "same text")), SourcePairs.sameText(pairs))
        val rows = SourcePairs.rows(set, items, pairs)
        assertEquals(listOf(1), SourcePairs.search(rows, "hekate").map { it.number })
        assertEquals(listOf(8), SourcePairs.search(rows, "8").map { it.number })
        assertEquals(3, SourcePairs.search(rows, " ").size)
    }

    @Test fun reprintsLeftOutOfBrowsingAndSets() {
        val x = DailyPractice.Item("DP-9", "prayer", "hymn", "Orphic Hymn: To the Earth", book = "Crash", page = "13", sameAs = "DP-1", sameAsNote = "same text")
        val y = x.copy(id = "DP-1", sameAs = "", sameAsNote = "")
        assertEquals(listOf("DP-1"), DailyPractice.filter(listOf(x, y), DailyPractice.Filter()).map { it.id })
        assertFalse(DailyPractice.eligible(x, DailyPractice.SetKind.MORNING, false))
    }
}
