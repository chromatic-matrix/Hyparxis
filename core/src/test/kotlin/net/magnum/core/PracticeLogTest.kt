package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class PracticeLogTest {
    @Test fun streakCountsBackFromTodayOrYesterday() {
        val t = LocalDate.of(2026, 12, 3)
        assertEquals(3, PracticeLog.streak(setOf(t, t.minusDays(1), t.minusDays(2), t.minusDays(4)), t))
        assertEquals(2, PracticeLog.streak(setOf(t.minusDays(1), t.minusDays(2)), t))   // not yet practised today: streak kept
        assertEquals(0, PracticeLog.streak(setOf(t.minusDays(2)), t))
    }
    @Test fun entriesRoundTripThroughJson() {
        val e = PracticeEntry(java.time.ZonedDateTime.parse("2026-12-03T07:10-05:00[America/New_York]"), "Lesser Banishing Ritual", "MR-1", 12, "Jupiter", "Mars",
            "Taurus", "Waning gibbous", 4, 3, 5, null, 4, "calm", LocalDate.of(2026, 12, 10), "")
        assertEquals(e, PracticeEntry.of(e.json()))
    }
}
