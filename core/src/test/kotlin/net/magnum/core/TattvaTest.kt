package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class TattvaTest {
    private val rise = ZonedDateTime.of(2026, 12, 1, 6, 58, 0, 0, ZoneId.of("America/New_York"))

    /** The note on p. 792: Akasa from sunrise for twenty-four minutes, then Vayu, Tejas, Apas, Prithivi. */
    @Test fun twentyFourMinuteCourseFromSunrise() {
        val names = (0 until 6).map { Tattva.inCourse(rise, rise.plusMinutes(it * 24L + 5), 24).tattva.name }
        assertEquals(listOf("Akasa", "Vayu", "Tejas", "Apas", "Prithivi", "Akasa"), names)
        val c = Tattva.inCourse(rise, rise.plusMinutes(30), 24)
        assertEquals("Vayu", c.tattva.name); assertEquals(rise.plusMinutes(24), c.since); assertEquals(rise.plusMinutes(48), c.until)
        assertEquals("Prithivi", Tattva.inCourse(rise, rise.minusMinutes(1), 24).tattva.name)      // just before sunrise: the end of the cycle
    }

    /** Regardie's text on p. 767: two hours each, the cycle beginning again after Prithivi. */
    @Test fun twoHourCourseFromSunrise() {
        assertEquals("Akasa", Tattva.inCourse(rise, rise.plusMinutes(119), 120).tattva.name)
        assertEquals("Vayu", Tattva.inCourse(rise, rise.plusMinutes(120), 120).tattva.name)
        assertEquals("Prithivi", Tattva.inCourse(rise, rise.plusHours(9), 120).tattva.name)
        assertEquals("Akasa", Tattva.inCourse(rise, rise.plusHours(10), 120).tattva.name)
    }

    @Test fun symbolsAsPrinted() {
        assertEquals(listOf("egg", "circle", "triangle", "crescent", "square"), Tattva.ALL.map { it.shape })
        assertEquals("yellow", Tattva.of("Prithivi")!!.colour); assertEquals("Fire", Tattva.of("Tejas")!!.element)
    }

    @Test fun usesTheLastSunriseAtThePlace() {
        val eng = AstroEngine(HOME); val noon = ZonedDateTime.of(2026, 12, 1, 12, 0, 0, 0, HOME.zone)
        val (short, long) = Tattva.now(eng, noon)
        val sunrise = eng.sunEvent(noon.toLocalDate(), true)
        assertEquals(Tattva.inCourse(sunrise, noon, 24).tattva, short.tattva); assertEquals(Tattva.inCourse(sunrise, noon, 120).tattva, long.tattva)
        val early = sunrise.minusHours(2); val (s2, _) = Tattva.now(eng, early)
        assertTrue(!s2.since.isAfter(early) && s2.until.isAfter(early))
    }
}
