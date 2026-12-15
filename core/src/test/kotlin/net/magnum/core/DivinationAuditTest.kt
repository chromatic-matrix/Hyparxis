package net.magnum.core

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class DivinationAuditTest {
    private val d = LocalDate.of(2026, 12, 7)

    /** "Partly" counts as half; readings still waiting do not count toward accuracy. */
    @Test fun accuracy() {
        val m = listOf(DivinationAudit.Mark(1, d, DivinationAudit.Verdict.YES), DivinationAudit.Mark(2, d, DivinationAudit.Verdict.PARTLY),
            DivinationAudit.Mark(3, d, DivinationAudit.Verdict.NO), DivinationAudit.Mark(4, d.plusDays(30), null))
        val s = DivinationAudit.score("Tarot", m)
        assertEquals(3, s.judged); assertEquals(1, s.waiting); assertEquals(0.5, s.accuracy!!, 1e-9)
        assertNull(DivinationAudit.score("Runes", emptyList()).accuracy)
    }

    /** Only closed windows without a verdict are due, oldest first. */
    @Test fun dueList() {
        val m = listOf(DivinationAudit.Mark(1, d.minusDays(1), null), DivinationAudit.Mark(2, d.minusDays(9), null),
            DivinationAudit.Mark(3, d.plusDays(1), null), DivinationAudit.Mark(4, d.minusDays(3), DivinationAudit.Verdict.YES))
        assertEquals(listOf(2L, 1L), DivinationAudit.due(m, d).map { it.entryId })
    }
}
