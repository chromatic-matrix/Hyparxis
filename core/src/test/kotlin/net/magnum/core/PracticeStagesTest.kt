package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.ZonedDateTime

class PracticeStagesTest {
    private fun entry(checks: Map<String, String> = emptyMap()) = PracticeEntry(ZonedDateTime.of(2026, 12, 1, 20, 0, 0, 0, ZoneOffset.UTC), "Jupiter rite", null, 30,
        "Jupiter", "Jupiter", "Pisces", "Waxing", 25, null, null, null, null, "", LocalDate.of(2026, 12, 2), "", checks)
    @Test fun stagesFallDue() {
        val e = entry()
        assertNull(e.nextDueStage(LocalDate.of(2026, 12, 1)))
        assertEquals("24h", e.nextDueStage(LocalDate.of(2026, 12, 2)))
        assertEquals("24h", e.nextDueStage(LocalDate.of(2026, 12, 9)))   // the earliest unanswered first
        assertEquals("7d", entry(mapOf("24h" to "calm", "3d" to "an offer")).nextDueStage(LocalDate.of(2026, 12, 9)))
        assertNull(entry(mapOf("24h" to "a", "3d" to "b", "7d" to "c")).nextDueStage(LocalDate.of(2026, 12, 20)))
        assertEquals(1, PracticeLog.followUpsDue(listOf(e), LocalDate.of(2026, 12, 2)).size)
    }
    @Test fun jsonRoundTrip() { val e = entry(mapOf("24h" to "felt lighter")); assertEquals(e, PracticeEntry.of(e.json())) }
}
