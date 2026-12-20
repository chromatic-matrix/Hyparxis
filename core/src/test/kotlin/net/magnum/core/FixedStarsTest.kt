package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

/** Precession, orbs, conjunctions and mansions for fixed stars. Every star and mansion here is invented. */
class FixedStarsTest {
    private fun star(id: Int, lon: Double?, lat: Double? = 0.0) = FixedStars.Star(id, "Star $id", "", "", "", "", lon, "", lat, "", "", "", null, "", "", "", "1", "", "Book", "Author")
    private val y2020 = ZonedDateTime.of(2020, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC)

    @Test fun precessionOverACenturyIsAboutOneDegreeTwentyFourMinutes() {
        // general precession in longitude is about 50.29" a year: 100 years is about 1.397°
        val (lon, lat) = FixedStars.precess(100.0, 0.0, y2020)
        assertEquals(100.0 + 100 * 50.29 / 3600, lon, 0.02)
        assertEquals(0.0, lat, 0.02)                       // the ecliptic itself turns very slowly: a few hundredths of a degree at most
        assertEquals(100.0, FixedStars.precess(100.0, 0.0, FixedStars.EPOCH).first, 1e-6)   // no time passed: same place
    }

    @Test fun precessionWrapsPastPisces() {
        val lon = FixedStars.precess(359.5, 0.0, y2020).first
        assertTrue("got $lon", lon in 0.8..0.95)
    }

    @Test fun starWithoutLongitudeIsNeverPlaced() {
        assertNull(FixedStars.longitudeOn(star(1, null), y2020))
        assertNotNull(FixedStars.longitudeOn(star(2, 10.0), y2020))
    }

    @Test fun orbIsHisWhenOneFigureElseTheAppsDefault() {
        assertEquals(1.0, FixedStars.orb(emptyList()).degrees, 0.0)
        assertTrue(FixedStars.orb(emptyList()).label.contains("app's default"))
        val one = listOf(FixedStars.Rule("orb", "Allow 2°", 2.0, "50"))
        assertEquals(2.0, FixedStars.orb(one).degrees, 0.0); assertTrue(FixedStars.orb(one).label.contains("Robson"))
        val two = one + FixedStars.Rule("orb", "Allow 5° for the first magnitude", 5.0, "51")
        assertEquals(1.0, FixedStars.orb(two).degrees, 0.0)
        assertEquals(0.5, FixedStars.orb(one, custom = 0.5).degrees, 0.0)
    }

    @Test fun conjunctionsByLongitudeOnly() {
        val a = star(1, 0.0, lat = 30.0); val b = star(2, 0.0)
        val hits = FixedStars.conjunctions(mapOf("Mars" to 100.5, "Sun" to 200.0, "Ascendant" to 359.7), listOf(a to 101.0, b to 0.2), orb = 1.0)
        assertEquals(listOf("Mars", "Ascendant"), hits.map { it.point })       // the star's latitude does not matter
        assertEquals(0.5, hits[0].separation, 1e-9); assertEquals(0.5, hits[1].separation, 1e-9)
        assertTrue(FixedStars.conjunctions(mapOf("Sun" to 103.0), listOf(a to 101.0), 1.0).isEmpty())
    }

    @Test fun mansionByHisLimitsWithWrap() {
        fun m(n: Int, from: Double?) = FixedStars.Mansion(n, "M$n", "", from, null, "sig $n", "1", "")
        val ms = listOf(m(1, 0.0), m(2, 12.0), m(3, 350.0), m(4, null))
        assertEquals(1, FixedStars.mansionAt(5.0, ms)?.n)
        assertEquals(2, FixedStars.mansionAt(12.0, ms)?.n)
        assertEquals(2, FixedStars.mansionAt(200.0, ms)?.n)
        assertEquals(3, FixedStars.mansionAt(355.0, ms)?.n)
        assertNull(FixedStars.mansionAt(5.0, emptyList()))
    }

    @Test fun textForAPoint() {
        val w = listOf(FixedStars.WithPoint(1, "Sun", "Sun", "a", "9"), FixedStars.WithPoint(1, "Ascendant", "rising", "b", "9"))
        assertEquals("b", FixedStars.textFor("Ascendant", 1, w)?.text); assertNull(FixedStars.textFor("Moon", 1, w))
    }
}
