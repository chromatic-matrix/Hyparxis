package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class OlympicTimeTest {
    @Test fun agesAsPrinted() {
        assertEquals("Hagith", OlympicTime.age(1575)!!.governor)                  // the book's own example period 1410-1900
        assertEquals(OlympicTime.Age("Bethor", -60, 430, true), OlympicTime.age(0))
        assertEquals("Och", OlympicTime.age(1000)!!.governor); assertEquals("Phaleg", OlympicTime.age(500)!!.governor)
        val now = OlympicTime.age(2026)!!; assertEquals("Ophiel", now.governor); assertFalse(now.stated); assertEquals(1900, now.from)
        assertNull(OlympicTime.age(-100))
    }
    @Test fun windowIsFirstHourOfThePlanetsDay() {
        val z = ZoneId.of("America/New_York"); val p = Place("NY", 40.7, -74.0, z)
        val w = OlympicTime.nextWindow("Aratron", ZonedDateTime.of(2026, 12, 3, 12, 0, 0, 0, z), p)!!
        assertEquals(java.time.DayOfWeek.SATURDAY, w.start.dayOfWeek); assertEquals("Saturn", w.ruler); assertEquals(1, w.index)
        assertTrue(w.start.hour in 6..7)                                            // December sunrise in New York, about 7:10
    }
}
