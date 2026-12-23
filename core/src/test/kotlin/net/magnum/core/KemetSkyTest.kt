package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

/** The book's own dates are the test: January 2002 (p. 154) and the rising of Sirius on 3 August 2000 in Egypt (p. 150). */
class KemetSkyTest {
    private val cairo = Place("Cairo", 29.85, 31.25, ZoneId.of("Africa/Cairo")); private val eng = AstroEngine(cairo)
    @Test fun theBooksOwnSeason() { val s = KemetSky.season(eng, ZonedDateTime.of(2002, 1, 20, 12, 0, 0, 0, cairo.zone))
        assertEquals(9, s.sign); assertEquals(LocalDate.of(2002, 1, 15), s.start.toLocalDate()); assertTrue("the book prints 14 February; the exact moment is late on the 13th, Universal Time: ${s.end}", java.time.Duration.between(s.end, ZonedDateTime.of(2002, 2, 14, 0, 0, 0, 0, ZoneId.of("UTC"))).abs().toHours() < 12)
        assertEquals(listOf(LocalDate.of(2002, 1, 28)), s.fullMoons.map { it.withZoneSameInstant(ZoneId.of("UTC")).toLocalDate() }); assertEquals(listOf(LocalDate.of(2002, 2, 12)), s.newMoons.map { it.toLocalDate() }) }
    @Test fun siriusStandsWhereTheBookPutsIt() { val t = eng.time(ZonedDateTime.of(2000, 1, 1, 0, 0, 0, 0, cairo.zone)); assertEquals(79.25, KemetSky.sidereal(KemetSky.siriusLon(t), t), 1e-6); assertEquals(1, KemetSky.dekanOf(KemetSky.siriusLon(t) + 0.01, t)); assertEquals(36, KemetSky.dekanOf(KemetSky.siriusLon(t) - 0.01, t)) }
    @Test fun sopdetRisesOnTheBooksDay() { assertEquals(LocalDate.of(2000, 8, 3), KemetSky.heliacal(cairo, 2000)!!.toLocalDate()); assertEquals(LocalDate.of(2000, 8, 2), KemetSky.heliacal(cairo, 2000, 8.0)!!.toLocalDate()); assertEquals(LocalDate.of(2000, 8, 4), KemetSky.heliacal(cairo, 2000, 10.0)!!.toLocalDate())
        val north = KemetSky.heliacal(Place("x", 51.5, 0.0, ZoneId.of("UTC")), 2026)!!.toLocalDate(); assertTrue(north.isAfter(LocalDate.of(2026, 8, 15))) }
    @Test fun aNewDekanAboutEveryTenDays() { val d = KemetSky.dusk(eng, LocalDate.of(2026, 12, 23)); assertTrue(d.dekan in 1..36); val span = java.time.temporal.ChronoUnit.DAYS.between(d.since, d.next); assertTrue("$span", span in 8..12)
        assertEquals(d.dekan % 36 + 1, KemetSky.dusk(eng, d.next).dekan)
        val n = KemetSky.night(eng, LocalDate.of(2026, 3, 20)); assertTrue("${n.size}", n.size in 17..20); assertTrue(n.zipWithNext().all { (a, b) -> b.second == a.second % 36 + 1 && b.first.isAfter(a.first) }) }
    @Test fun eclipsesAreFound() { val e = KemetSky.eclipses(eng, ZonedDateTime.of(2026, 12, 23, 0, 0, 0, 0, cairo.zone)); assertTrue(e.count { !it.solar } == 2 && e.any { it.solar }); assertTrue(e.all { it.peak.year in 2026..2029 })
        val total = KemetSky.eclipses(eng, ZonedDateTime.of(2027, 7, 25, 0, 0, 0, 0, cairo.zone)).first { it.solar }; assertEquals(LocalDate.of(2027, 8, 2), total.peak.toLocalDate()); assertEquals("total", total.kind) }
}
