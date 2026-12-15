package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class TransitReadingTest {
    @Test fun tones() {
        assertEquals(1, TransitReading.read("Jupiter", "trine", "Sun", true).tone)
        assertEquals(-1, TransitReading.read("Saturn", "square", "Moon", true).tone)
        assertEquals(0, TransitReading.read("Venus", "square", "Mars", false).tone)
        assertTrue(TransitReading.read("Saturn", "opposite", "Venus", true).practice.contains("Banishing"))
        assertTrue(TransitReading.read("Pluto", "conjunct", "Moon", true).practice.contains("long passage"))
    }

    // An invented sample chart in round numbers (no real person's chart): Ascendant 15° Aries, Midheaven 15° Capricorn.
    private val asc = 15.0
    private val natal = mapOf("Sun" to 100.0, "Moon" to 200.0, "Mercury" to 90.0, "Venus" to 359.5, "Mars" to 45.0, "Jupiter" to 250.0,
        "Saturn" to 300.0, "Ascendant" to asc, "Midheaven" to 285.0)
    private fun M(lon: Double, speed: Double, next: Double = speed) = TransitReading.Moving(lon, speed, next)
    private fun one(sky: Map<String, TransitReading.Moving>, t: String, n: String) = TransitReading.transits(natal, asc, sky).single { it.transiting == t && it.natal == n }

    @Test fun aspectAcrossTheWrap() {
        val sep = one(mapOf("Jupiter" to M(0.5, 0.2)), "Jupiter", "Venus")             // 0.5° against 359.5°: one degree past
        assertEquals("conjunct", sep.aspect); assertEquals(1.0, sep.orb, 1e-9); assertFalse(sep.applying); assertEquals(5.0, sep.days!!, 1e-9)
        val app = one(mapOf("Mars" to M(358.0, 0.5)), "Mars", "Venus")                    // 1.5° before, moving forward
        assertTrue(app.applying); assertEquals(3.0, app.days!!, 1e-9)
        val opp = one(mapOf("Saturn" to M(179.0, 0.03)), "Saturn", "Venus")              // opposition across 180/0
        assertEquals("opposite", opp.aspect); assertEquals(0.5, opp.orb, 1e-9)
    }

    @Test fun retrogradeApplyingAndSeparating() {
        val app = one(mapOf("Saturn" to M(301.0, -0.03)), "Saturn", "Saturn")            // retrograde back toward 300°
        assertTrue(app.retrograde); assertTrue(app.applying); assertEquals(1.0 / 0.03, app.days!!, 1e-6)
        val sep = one(mapOf("Saturn" to M(299.0, -0.03)), "Saturn", "Saturn")            // retrograde away from 300°
        assertFalse(sep.applying); assertTrue(sep.reading.contains("Separating"))
        val sq = one(mapOf("Mars" to M(31.0, -0.3)), "Mars", "Saturn")                   // square across the wrap: 300° + 90° = 30°, Mars retrograde from 31°
        assertEquals("square", sq.aspect); assertTrue(sq.applying); assertEquals(1.0 / 0.3, sq.days!!, 1e-6)
    }

    @Test fun houses() {
        val h = one(mapOf("Saturn" to M(101.0, 0.03)), "Saturn", "Sun")
        assertEquals(4, h.transitHouse); assertEquals(4, h.natalHouse); assertEquals(listOf(5), h.ruledHouses)    // Sun rules Leo, the 5th from Aries
        val m = one(mapOf("Jupiter" to M(91.0, 0.1)), "Jupiter", "Mercury")
        assertEquals(listOf(3, 6), m.ruledHouses)                                                                 // Gemini and Virgo
        val outer = one(mapOf("Pluto" to M(301.0, 0.01)), "Pluto", "Saturn")
        assertEquals(11, outer.transitHouse); assertEquals(listOf(10, 11), outer.ruledHouses)                    // Capricorn and Aquarius
        assertTrue(TransitReading.ruledHouses("Uranus", asc).isEmpty())
    }

    @Test fun rankingAndOrbs() {
        val all = TransitReading.transits(natal, asc, mapOf("Saturn" to M(101.0, 0.03), "Moon" to M(90.3, 13.0)))
        assertEquals("Saturn", all.first().transiting); assertEquals("Sun", all.first().natal)
        assertTrue(all.any { it.transiting == "Moon" && it.natal == "Mercury" })
        assertTrue(all.zipWithNext().all { (a, b) -> a.weight >= b.weight })
        // The Moon counts within half a day of exact (13° a day → 6.5°), other fast bodies keep their stated orb.
        assertTrue(TransitReading.transits(natal, asc, mapOf("Moon" to M(104.0, 13.0))).any { it.natal == "Sun" })
        assertTrue(TransitReading.transits(natal, asc, mapOf("Venus" to M(104.0, 1.2))).none { it.natal == "Sun" })
        assertTrue(one(mapOf("Saturn" to M(100.5, 0.03)), "Saturn", "Sun").tight)
        val p = one(mapOf("Saturn" to M(190.0, 0.03)), "Saturn", "Sun")
        assertEquals("square", p.aspect); assertTrue(p.practice.contains("caution"))
        assertTrue(one(mapOf("Jupiter" to M(220.0, 0.2)), "Jupiter", "Sun").practice.contains("Thursday"))
    }

    @Test fun ingressesAndStations() {
        val ing = TransitReading.ingresses(asc, mapOf("Mars" to M(29.0, 0.5), "Saturn" to M(10.0, 0.03)))
        assertEquals(1, ing.size); assertEquals(2.0, ing[0].days, 1e-9); assertTrue(ing[0].text.contains("Taurus")); assertTrue(ing[0].text.contains("2nd house"))
        val back = TransitReading.ingresses(asc, mapOf("Mercury" to M(30.5, -1.0)))
        assertTrue(back.single().text.contains("Aries") && back.single().text.contains("retrograde"))
        val st = TransitReading.stations(asc, mapOf("Mercury" to M(50.0, 0.05, 0.01), "Jupiter" to M(50.0, 0.001, 0.004), "Mars" to M(50.0, 0.5)))
        assertEquals(2, st.size)
        assertTrue(st.first { it.body == "Mercury" }.text.contains("turning retrograde")); assertTrue(st.first { it.body == "Jupiter" }.text.contains("turning direct"))
        assertNull(one(mapOf("Mercury" to M(100.5, 0.05)), "Mercury", "Sun").days)
    }

    @Test fun natalAnglesAndLots() {
        val (day, lots) = NatalReading.lots(0.0, 270.0, 30.0)          // Sun high in the 10th: a day chart
        assertTrue(day)
        assertEquals("Leo", lots[0].sign); assertEquals(5, lots[0].house); assertEquals("Sun", lots[0].lord)
        assertEquals("Sagittarius", lots[1].sign); assertEquals(9, lots[1].house)
        val (night, nl) = NatalReading.lots(0.0, 90.0, 30.0)
        assertFalse(night); assertEquals("Gemini", nl[0].sign); assertEquals("Aquarius", nl[1].sign)   // night: Fortune = Asc + Sun − Moon = 60°, Spirit = Asc + Moon − Sun = 300°
        assertTrue(NatalReading.ascendantReading(asc, natal).contains("Mars"))
        assertTrue(NatalReading.midheavenReading(285.0, asc, natal).contains("Capricorn"))
        assertTrue(NatalReading.aspectReading("Sun", "trine", "Jupiter").contains("harmony"))
    }
}
