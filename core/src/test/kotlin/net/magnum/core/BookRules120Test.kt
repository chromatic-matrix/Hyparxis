package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.DayOfWeek
import java.time.ZoneId
import java.time.ZonedDateTime

/** 1.20: rules the books state, worked out. Each test uses the book's own example or figures where it gives one. */
class BookRules120Test {
    private val utc = ZoneId.of("UTC"); private val eng = AstroEngine(Place("Greenwich", 51.4769, 0.0, utc))
    private fun at(sign: Int, d: Double) = sign * 30 + d

    /** George p. 506, the Onassis chart: Venus 21°46' Gemini between Mars's ray (14°49' Virgo) and Saturn's (24°39' Sagittarius) is maltreated; Mars between Jupiter's ray (9°34') and Venus's is bonified. */
    @Test fun onassisEnclosure() {
        val lon = mapOf("Venus" to at(2, 21.77), "Mars" to at(5, 14.82), "Saturn" to at(8, 24.65), "Jupiter" to at(2, 9.57), "Sun" to at(9, 29.0), "Moon" to at(10, 2.0), "Mercury" to at(9, 1.0))
        val rows = Testimony.chart(lon, Testimony.PLANETS.associateWith { 1.0 }, at(0, 5.0), true)
        val venus = rows.first { it.planet == "Venus" }.findings; assertTrue(venus.toString(), venus.any { !it.good && it.how.startsWith("enclosed") && it.cancelled == null })
        val mars = rows.first { it.planet == "Mars" }.findings; assertTrue(mars.toString(), mars.any { it.good && it.how.startsWith("enclosed") && it.cancelled == null }) }
    /** The book's hypothetical: Sun 20 Libra between Mars's ray at 5 and Saturn's at 28, the Moon's ray at 24 intervenes. */
    @Test fun intervention() {
        val lon = mapOf("Sun" to at(6, 20.0), "Mars" to at(9, 5.0), "Saturn" to at(3, 28.0), "Moon" to at(10, 24.0), "Venus" to at(7, 1.0), "Jupiter" to at(11, 1.0), "Mercury" to at(7, 2.0))
        val f = Testimony.chart(lon, Testimony.PLANETS.associateWith { 1.0 }, at(0, 5.0), true).first { it.planet == "Sun" }.findings.first { it.how.startsWith("enclosed") }
        assertNotNull(f.cancelled); assertTrue(f.cancelled!!.startsWith("Moon")) }
    @Test fun joysOvercomingAndTestimony() {
        // Ascendant Aries: Mars in Cancer (house 4), Saturn in Capricorn (10): neither in a bad house, so no overcoming. Move Saturn to Taurus (house 2): it overcomes Leo by the superior square.
        val lon = mapOf("Sun" to at(4, 10.0), "Saturn" to at(1, 20.0), "Mars" to at(5, 3.0), "Venus" to at(6, 12.0), "Jupiter" to at(8, 12.0), "Moon" to at(2, 5.0), "Mercury" to at(0, 9.0))
        val rows = Testimony.chart(lon, Testimony.PLANETS.associateWith { 1.0 }, at(0, 1.0), true).associateBy { it.planet }
        assertTrue(rows.getValue("Sun").findings.any { !it.good && it.by == "Saturn" && it.how.startsWith("overcome") })
        assertTrue(rows.getValue("Mercury").joy); assertTrue(rows.getValue("Moon").joy); assertTrue(rows.getValue("Mars").joy); assertFalse(rows.getValue("Sun").joy)
        assertEquals(listOf("Venus", "Jupiter"), rows.getValue("Sun").plus); assertEquals(listOf("Saturn"), rows.getValue("Sun").minus)
        assertTrue(rows.getValue("Venus").own.contains("domicile")) }

    @Test fun lunarDayRules() {
        assertEquals(listOf(2, 4, 6, 8, 10, 12, 14), (1..30).filter { MoonRules.mayConjure(it, it <= 15) })
        assertEquals((1..15).filter { it !in setOf(8, 11, 14, 15) } + (19..23), (1..30).filter { MoonRules.solomonGood(it) })
        assertEquals(false, MoonRules.mayCall(DayOfWeek.SUNDAY, "Mars", 4).pass); assertEquals(true, MoonRules.mayCall(DayOfWeek.SUNDAY, "Sun", 4).pass); assertEquals(false, MoonRules.mayCall(DayOfWeek.TUESDAY, "Mars", 2).pass)
        assertEquals(true, MoonRules.mayCall(DayOfWeek.THURSDAY, "Jupiter", null).pass); assertEquals(true, MoonRules.mayCall(DayOfWeek.MONDAY, "Saturn", null).pass)
        assertEquals(listOf(true, true, false), MoonRules.via(194.5).map { it.inside }); assertEquals(listOf(true, false, true), MoonRules.via(220.0).map { it.inside }); assertEquals(listOf(false, true, false), MoonRules.via(190.0).map { it.inside })
        assertTrue(MoonRules.bond(100.0, 95.0).under); assertTrue(MoonRules.bond(280.0, 95.0).under); assertFalse(MoonRules.bond(140.0, 95.0).under); assertEquals(110.0, MoonRules.bond(100.0, 95.0).release!!, 1e-9)
        val (age, nm) = MoonRules.age(eng, ZonedDateTime.of(2026, 12, 23, 12, 0, 0, 0, utc)); assertTrue("$age $nm", age in 14..16)   // New Moon 9 December 2026
        assertEquals(12, MoonRules.PGM_SIGN.size); assertTrue(MoonRules.PGM_SIGN[5].startsWith("anything")) }
    @Test fun hellenisticVoid() {
        // Moon 10 Aries; Venus 20 Gemini (sextile sign) is reached at 20 Aries; with every planet in aversion or behind her, void.
        val reach = MoonRules.hellenisticVoid(mapOf("Moon" to 10.0, "Sun" to at(1, 5.0), "Mercury" to at(1, 9.0), "Venus" to at(2, 20.0), "Mars" to at(5, 1.0), "Jupiter" to at(7, 2.0), "Saturn" to at(11, 3.0)))
        assertFalse(reach.void); assertEquals("Venus", reach.next); assertEquals(10.0, reach.gap!!, 1e-9); assertEquals("sextile", reach.aspect)
        // Moon 25 Aries: she is void when every planet stands at 27 degrees of a sign in aversion to Aries (her five degrees left there reach no ray, and in Taurus she stops at 25)
        assertTrue(MoonRules.hellenisticVoid(mapOf("Moon" to 25.0, "Sun" to at(5, 27.0), "Mercury" to at(5, 27.5), "Venus" to at(7, 27.0), "Mars" to at(1, 27.0), "Jupiter" to at(7, 28.0), "Saturn" to at(11, 27.0))).void)
        // and at 5 Taurus she would meet the trine of a Sun at 5 Virgo, across the sign boundary
        assertEquals("Sun", MoonRules.hellenisticVoid(mapOf("Moon" to 25.0, "Sun" to at(5, 5.0), "Mercury" to at(5, 27.5), "Venus" to at(7, 27.0), "Mars" to at(1, 27.0), "Jupiter" to at(7, 28.0), "Saturn" to at(11, 27.0))).next) }
    @Test fun moonFitnessRuns() { val f = MoonRules.fit(eng, ZonedDateTime.of(2026, 12, 23, 20, 0, 0, 0, utc), "Venus"); assertEquals(10, f.checks.size); assertEquals(f.fit, f.checks.none { it.pass == false }) }
    @Test fun sealsAndVenusNights() {
        val w = MoonRules.sealWindows(eng, ZonedDateTime.of(2027, 1, 1, 0, 0, 0, 0, utc), 30, 1); val sun = w.first { it.seal.planet == "Sun" }
        assertEquals(4, sun.start.monthValue); assertTrue(sun.start.dayOfMonth in 7..9); assertTrue(java.time.Duration.between(sun.start, sun.end).toHours() in 22..26)
        w.forEach { x -> val l = eng.longitude(x.seal.planet, eng.time(x.start.plusSeconds(java.time.Duration.between(x.start, x.end).seconds / 2))); assertEquals(x.seal.planet, x.seal.sign, (l / 30).toInt()); assertEquals(x.seal.degree - 1, (l % 30).toInt()) }
        assertTrue(w.map { it.seal.planet }.toSet().containsAll(setOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")))
        MoonRules.venusNights(eng, ZonedDateTime.of(2027, 1, 1, 0, 0, 0, 0, utc), 3).forEach { assertEquals("Venus", it.third.ruler); assertEquals("Venus", it.tenth.ruler); assertFalse(it.third.isDay) } }

    @Test fun lifeTimes() { val b = ZonedDateTime.of(1990, 6, 15, 8, 30, 0, 0, utc)
        val sat = LifeTimes.returns(eng, b, "Saturn", b.plusYears(20), b.plusYears(65)); assertTrue(sat.toString(), sat.first().age in 28.5..30.5); assertTrue(sat.last().age in 57.5..60.5)
        sat.forEach { assertEquals(eng.longitude("Saturn", eng.time(b)), eng.longitude("Saturn", eng.time(it.at)), 0.01) }
        val node = LifeTimes.returns(eng, b, "North Node", b.plusYears(10), b.plusYears(40)); assertEquals(18.6, node.first().age, 0.2)
        val act = LifeTimes.activations(b); assertTrue(act.any { it.planet == "Venus" && it.age == 8.0 }); assertTrue(act.any { it.planet == "Saturn" && it.age == 10.0 }); assertTrue(act.any { it.planet == "Jupiter" && it.age == 24.0 })
        val p = LifeTimes.monthly(5.0, b, ZonedDateTime.of(2026, 12, 23, 0, 0, 0, 0, utc)); assertEquals(36, p.years); assertEquals(6, p.months); assertEquals(0, p.yearSign); assertEquals(6, p.monthSign); assertEquals(5.0 + 36 * 30 % 360 + 15.0, p.point, 1e-9)
        val d = LifeTimes.moonDays(eng, b); assertEquals(30.0, ((d[0].place - eng.longitude("Moon", eng.time(b))) + 360) % 360, 1e-9)
        val pre = LifeTimes.prenatal(eng, b, 100.0); assertTrue(pre.at.isBefore(b) && java.time.Duration.between(pre.at, b).toDays() < 16)
        // Saturn was retrograde on 15 June 1990 and stationed direct on 23 September 1990: about a hundred days, so about age 100
        val dir = LifeTimes.directAges(eng, b).first { it.planet == "Saturn" }; assertEquals(9, dir.at.monthValue); assertTrue(dir.age in 97.0..103.0)
        // the total solar eclipse of 22 July 1990: a birth that day is an eclipse birth
        assertEquals("solar", LifeTimes.eclipseBirth(eng, ZonedDateTime.of(1990, 7, 22, 3, 0, 0, 0, utc)).kind); assertNull(LifeTimes.eclipseBirth(eng, b).kind) }
}
