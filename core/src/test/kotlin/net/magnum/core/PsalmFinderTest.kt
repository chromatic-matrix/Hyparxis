package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek

/** The Psalm finder on invented uses (no book is read); the generator is tested by tools/test_gen_psalm_uses.py. */
class PsalmFinderTest {
    private fun u(id: String, n: Int, need: String, fams: List<String>, book: String, flagged: Boolean = false, seq: Int = 0) =
        PsalmFinder.Use(id, n, need = need, families = fams, book = book, page = "pdf 9", flagged = flagged, seq = seq)
    private val uses = listOf(
        u("a", 4, "alleviate insomnia", listOf("sleep and dreams"), "Book A"),
        u("b", 4, "restful sleep", listOf("sleep and dreams"), "Book B"),
        u("c", 4, "win a lawsuit", listOf("court and justice"), "Book C"),
        u("d", 91, "protection on a journey", listOf("protection", "travel"), "Book A"),
        u("e", 109, "against an enemy", listOf("enemies"), "Book B", flagged = true),
        u("f", 23, "sleep well", listOf("sleep and dreams"), "Book A", seq = 2))

    @Test fun byNeedGroupsByPsalmAndPutsAgreementFirst() {
        val hits = PsalmFinder.byNeed(uses, "sleep and dreams", "")
        assertEquals(listOf(4, 23), hits.map { it.psalm })            // psalm 4: two books agree, first
        assertEquals(2, hits[0].books); assertEquals(listOf("Book A", "Book B"), hits[0].uses.map { it.book })
        assertEquals(listOf(91), PsalmFinder.byNeed(uses, null, "journey").map { it.psalm })
        assertEquals(listOf(91), PsalmFinder.byNeed(uses, "protection", "journey").map { it.psalm })
        assertTrue(PsalmFinder.byNeed(uses, null, "").isEmpty())
    }

    @Test fun flaggedHiddenUnlessSwitchedOn() {
        assertTrue(PsalmFinder.byNeed(PsalmFinder.visible(uses, false), "enemies", "").isEmpty())
        assertEquals(listOf(109), PsalmFinder.byNeed(PsalmFinder.visible(uses, true), "enemies", "").map { it.psalm })
    }

    @Test fun byPsalmKeepsBooksApartAndSaysWhereTheyDiffer() {
        val p = PsalmFinder.forPsalm(uses, 4)
        assertEquals(listOf("Book A", "Book B", "Book C"), p.map { it.first })
        val line = PsalmFinder.disagreement(p)!!
        assertTrue(line, line.contains("Book C: court and justice"))
        assertNull(PsalmFinder.disagreement(PsalmFinder.forPsalm(uses.filter { it.book != "Book C" }, 4)))   // two books, same kind of use
        assertNull(PsalmFinder.disagreement(PsalmFinder.forPsalm(uses, 91)))                                   // one book
    }

    @Test fun numberings() {
        assertEquals("8", PsalmFinder.greekOf(8)); assertEquals("9", PsalmFinder.greekOf(10)); assertEquals("22", PsalmFinder.greekOf(23))
        assertEquals("113", PsalmFinder.greekOf(115)); assertEquals("114 and 115", PsalmFinder.greekOf(116)); assertEquals("146 and 147", PsalmFinder.greekOf(147))
        assertEquals("150", PsalmFinder.greekOf(150))
        assertEquals(listOf(9, 10), PsalmFinder.hebrewOf(9)); assertEquals(listOf(23), PsalmFinder.hebrewOf(22)); assertEquals(listOf(116), PsalmFinder.hebrewOf(115))
        assertEquals(listOf(147), PsalmFinder.hebrewOf(146)); assertEquals(listOf(91), PsalmFinder.hebrewOf(90))
        for (h in 1..150) PsalmFinder.greekOf(h).split(" and ").forEach { g -> assertTrue("$h", h in PsalmFinder.hebrewOf(g.toInt())) }
        assertFalse(PsalmFinder.numberingDiffers(1)); assertTrue(PsalmFinder.numberingNote(91).contains("90"))
    }

    @Test fun weekdayPsalm() {
        val rows = listOf(PsalmFinder.DayPsalm("Sunday", 24, "First Day of the Week", "Prayer Book", "175"), PsalmFinder.DayPsalm("Saturday", 92, "the Sabbath Day", "Prayer Book", "181"))
        assertEquals(92, PsalmFinder.forWeekday(rows, DayOfWeek.SATURDAY)?.psalm)
        assertNull(PsalmFinder.forWeekday(rows, DayOfWeek.MONDAY))
    }
}
