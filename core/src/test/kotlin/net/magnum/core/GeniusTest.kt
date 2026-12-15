package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime

class GeniusTest {
    private val eng = AstroEngine(Place("test", 0.0, 0.0, ZoneId.of("UTC")))
    /** Warnock pp. 66-68: Henry VIII, Sun 14 Cancer, Moon 11 Aries, ASC 27 Virgo, Fortune 24 Gemini, prenatal Full Moon 8 Capricorn -> ALVGS. */
    @Test fun theBooksWorkedExample() {
        val pl = listOf(90 + 14.5, 11.2, 150 + 27.9, 60 + 24.1, 270 + 8.7)
        assertEquals(listOf(104, 11, 177, 84, 278), pl.map { Genius.absoluteDegree(it) })
        assertEquals("ALVGS", Genius.name(pl))
        assertEquals(0, Genius.absoluteDegree(0.0)); assertEquals(359, Genius.absoluteDegree(359.99)); assertEquals('A', Genius.letter(26.0, Genius.Alphabet.ENGLISH))
        assertEquals(23, Genius.Alphabet.LATIN.letters.length); assertEquals(22, Genius.Alphabet.HEBREW.letters.length)
        assertEquals("א", Genius.letter(22.0, Genius.Alphabet.HEBREW).toString())
        // the book's Fortune: day formula ASC + Moon - Sun = 177 + 11 - 104 = 84 (24 Gemini)
        assertEquals(84.0, Hellenistic.fortune(177.0, 104.0, 11.0, true), 1e-9)
    }
    @Test fun prenatalSyzygyIsTheLastLunationBefore() {
        // Full Moon 2024-01-25 17:54 UT; New Moon 2024-02-09 22:59 UT (published times)
        val s = Genius.prenatalSyzygy(eng, ZonedDateTime.of(2024, 2, 5, 12, 0, 0, 0, ZoneOffset.UTC))
        assertEquals("Full Moon", s.kind); assertEquals(25, s.at.dayOfMonth); assertEquals(17, s.at.hour)
        val n = Genius.prenatalSyzygy(eng, ZonedDateTime.of(2024, 2, 12, 0, 0, 0, 0, ZoneOffset.UTC))
        assertEquals("New Moon", n.kind); assertEquals(9, n.at.dayOfMonth); assertEquals(22, n.at.hour)
        val sunAtNew = eng.longitude("Sun", eng.time(n.at)); assertEquals(sunAtNew, n.lon, 0.01)
    }
    @Test fun natalTestFollowsThePagesRule() {
        val z = ZonedDateTime.of(2024, 2, 5, 12, 0, 0, 0, ZoneOffset.UTC)
        val f = Genius.natalTest(eng, z, 0.0); assertEquals(7, f.size)
        assertTrue(f.all { it.verdict in setOf("strong", "fine", "yellow flag") && it.why.isNotBlank() })
        // 5 Feb 2024: Saturn in Pisces direct, Sun in Aquarius (detriment) -> yellow flag; Mars in Capricorn (exaltation) -> strong
        assertEquals("yellow flag", f.first { it.planet == "Sun" }.verdict); assertEquals("strong", f.first { it.planet == "Mars" }.verdict)
    }
}

class AlmutenTest {
    @Test fun essentialPointsAtAPlace() {
        // 15 Aries: Mars domicile 5, Sun exaltation 4 + day triplicity 3, Jupiter triplicity 3, Saturn triplicity 3 - fall 4, Mercury bound 2, Sun face 1, Venus detriment -5
        assertEquals(5, Almuten.pointsAt("Mars", 15.0)); assertEquals(8, Almuten.pointsAt("Sun", 15.0)); assertEquals(3, Almuten.pointsAt("Jupiter", 15.0))
        assertEquals(-1, Almuten.pointsAt("Saturn", 15.0)); assertEquals(2, Almuten.pointsAt("Mercury", 15.0)); assertEquals(-5, Almuten.pointsAt("Venus", 15.0)); assertEquals(0, Almuten.pointsAt("Moon", 15.0))
        assertEquals(listOf(12, 6, 3, 9, 7, 1, 10, 4, 5, 11, 8, 2).sum(), Almuten.HOUSE_POINTS.sum())
    }
    @Test fun totalsAddTheThreeParts() {
        val lons = Almuten.PLANETS.associateWith { 15.0 }       // everything in Aries, Ascendant Aries: all in the 1st house
        val s = Almuten.scores(List(5) { 15.0 }, lons, 0.0, "Sun", "Mars")
        assertEquals("Sun", s.first().planet); assertEquals(5 * 8 + 7 + 12, s.first().total); assertEquals(5 * 5 + 6 + 12, s.first { it.planet == "Mars" }.total)
        assertTrue(s.all { it.houseNumber == 1 }); assertEquals(Almuten.scores(List(5) { 15.0 }, lons, 0.0, null, null).first { it.planet == "Sun" }.total, 5 * 8 + 12)
    }

    /** The day and hour of birth at the birth place: a known public case (a Wednesday morning in Florida, sunrise near 7:17 EST),
     *  so the day is Mercury's and the second day-hour, the Moon's. Uses a neutral moment, not the owner's data. */
    @Test fun dayAndHourOfBirthAtTheBirthPlace() {
        val saved = Natal.BIRTH; val wasSet = Natal.isSet; val n = Natal.placeName; val la = Natal.lat; val lo = Natal.lon; val a = Natal.ASC; val m = Natal.MC
        try {
            Natal.set(java.time.ZonedDateTime.of(2026, 1, 28, 8, 45, 0, 0, java.time.ZoneId.of("America/New_York")), HOME.name, HOME.lat, HOME.lon)
            val (day, hour, h) = Natal.birthRulers()!!
            assertEquals("Mercury", day); assertEquals("Moon", hour); assertTrue(h.start.hour == 8)
            Natal.set(java.time.ZonedDateTime.of(2026, 1, 28, 5, 0, 0, 0, java.time.ZoneId.of("America/New_York")), HOME.name, HOME.lat, HOME.lon)
            assertEquals("Mars", Natal.birthRulers()!!.first)      // before sunrise: still Tuesday's night
        } finally { if (wasSet) Natal.set(saved, n, la, lo, a, m) }
    }
}
