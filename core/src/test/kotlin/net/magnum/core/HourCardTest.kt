package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class HourCardTest {
    private val eng = AstroEngine(HOME)
    @Test fun cardIsConsistentAcrossADay() {
        var t = ZonedDateTime.of(2026, 11, 23, 0, 7, 0, 0, eng.place.zone)
        repeat(48) {
            val c = HourCards.of(eng, t)
            assertTrue(c.fraction in 0.0..1.0); assertFalse(t.isBefore(c.start)); assertTrue(t.isBefore(c.end))
            assertTrue(c.ordinal in 1..12)
            assertEquals(CHALDEAN[(CHALDEAN.indexOf(c.ruler) + 1) % 7], c.next)       // the next hour follows the Chaldean order
            assertTrue(c.receipt.contains(HOME.name.substringBefore(",")))
            t = t.plusMinutes(30)
        }
    }
    @Test fun firstHourOfTheDayBelongsToTheDayRuler() {
        val date = java.time.LocalDate.of(2026, 11, 23)
        val first = eng.planetaryHours(date).first()
        val c = HourCards.of(eng, first.start.plusMinutes(1))
        assertEquals(1, c.ordinal); assertTrue(c.isDay); assertEquals(c.dayRuler, c.ruler); assertEquals("Moon", c.dayRuler)   // 23 Nov 2026 is a Monday
    }
    @Test fun ordinals() { assertEquals("1st", HourCards.ordinal(1)); assertEquals("2nd", HourCards.ordinal(2)); assertEquals("11th", HourCards.ordinal(11)); assertEquals("12th", HourCards.ordinal(12)) }
}
