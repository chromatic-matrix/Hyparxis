package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

class HekateMonthTest {
    private val eng = AstroEngine(Place("Greenwich", 51.48, 0.0, java.time.ZoneId.of("UTC")))
    @Test fun phasesFollowTheBook() {
        val nm = HekateMonth.nextNew(eng, ZonedDateTime.of(2026, 12, 1, 0, 0, 0, 0, ZoneOffset.UTC))!!
        assertEquals("Hekate", HekateMonth.phaseAt(eng, nm).goddess)
        assertEquals("Artemis", HekateMonth.phaseAt(eng, nm.plusDays(3)).goddess)
        assertEquals("Hekahermes", HekateMonth.phaseAt(eng, nm.plusHours(177)).goddess)   // ~7.4 days: first quarter
        assertEquals("Selene", HekateMonth.phaseAt(eng, nm.plusHours(354)).goddess)       // ~14.8 days: full
        assertEquals("Hermekate", HekateMonth.phaseAt(eng, nm.plusHours(531)).goddess)
    }
    @Test fun nineNightsEndOnTheNewMoon() {
        val nm = HekateMonth.nextNew(eng, ZonedDateTime.of(2026, 12, 1, 0, 0, 0, 0, ZoneOffset.UTC))!!
        val n = HekateMonth.nineNights(nm); assertEquals(9, n.size); assertEquals(nm.toLocalDate(), n.last()); assertEquals(nm.toLocalDate().minusDays(8), n.first())
        val last = HekateMonth.lastNew(eng, nm.plusDays(5))!!; assertTrue(Math.abs(last.toEpochSecond() - nm.toEpochSecond()) < 60)
        assertEquals(6, HekateMonth.night(last, nm.toLocalDate().plusDays(5)))
    }
}
