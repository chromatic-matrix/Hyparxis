package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.ZonedDateTime
class YearTest {
    @Test fun year2027() {
        val eng = AstroEngine(); val from = ZonedDateTime.of(2027, 1, 1, 0, 0, 0, 0, HOME.zone)
        val ev = Year.events(eng, from, 365)
        val by = ev.groupBy { it.kind }
        assertTrue(by.getValue("phase").size in 48..51)
        // Sun enters each sign once a year
        assertEquals(12, ev.count { it.title.startsWith("Sun enters") })
        // Mercury stations retrograde three or four times a year, each followed by a direct station
        val mr = ev.count { it.title == "Mercury stations retrograde" }; assertTrue(mr in 3..4); assertTrue(ev.count { it.title == "Mercury stations direct" } in 3..4)
        // 2027 eclipses: total solar 2 Aug 2027, annular solar 6 Feb 2027; penumbral lunar 20 Feb, 18 Jul, 17 Aug 2027
        val ecl = by.getValue("eclipse").map { "${it.at.toLocalDate()} ${it.title}" }
        assertTrue(ecl.toString(), ecl.any { it.startsWith("2027-08-02 Solar eclipse (total)") })
        assertTrue(ecl.toString(), ecl.any { it.startsWith("2027-02-06 Solar eclipse (annular)") })
        assertTrue(ecl.toString(), ecl.any { it.startsWith("2027-02-20 Lunar eclipse") })
        // Sun enters Aries at the March equinox: 20 Mar 2027 20:24 UTC = 16:24 EDT
        val eq = ev.first { it.title == "Sun enters Aries" }.at
        assertEquals(java.time.LocalDate.of(2027, 3, 20), eq.toLocalDate()); assertEquals(16, eq.hour); assertEquals(24, eq.minute)  // 20:24 UTC
        val ics = Year.ics(ev, from); assertEquals(ics, Year.ics(ev, from))
        File(System.getProperty("daily.out") ?: "build/daily").apply { mkdirs() }.let { File(it, "sky_year_2027.ics").writeText(ics) }
        println(ecl); println("${ev.size} events")
    }
}
