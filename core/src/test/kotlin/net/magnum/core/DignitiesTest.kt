package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class DignitiesTest {
    @Test fun egyptianBoundsAddUpToThirtyPerSignAndToTheGreaterYears() {
        Dignities.EGYPTIAN_BOUNDS.forEachIndexed { s, b -> assertEquals("sign $s", 30, b.last().second); assertEquals(5, b.size); assertEquals(5, b.map { it.first }.toSet().size)
            b.zipWithNext().forEach { (x, y) -> assertTrue(y.second > x.second) } }
        val totals = HashMap<String, Int>()
        Dignities.EGYPTIAN_BOUNDS.forEach { b -> var st = 0; b.forEach { (l, e) -> totals[l] = (totals[l] ?: 0) + e - st; st = e } }
        assertEquals(Dignities.GREATER_YEARS, totals)          // Jupiter 79, Venus 82, Mercury 76, Mars 66, Saturn 57 (George pdf 242; Brennan)
    }
    @Test fun boundLordsAtTheEdges() {
        assertEquals("Jupiter", Dignities.boundLord(0.0)); assertEquals("Venus", Dignities.boundLord(6.0)); assertEquals("Jupiter", Dignities.boundLord(5.999))
        assertEquals("Saturn", Dignities.boundLord(29.99)); assertEquals("Venus", Dignities.boundLord(30.0)); assertEquals("Saturn", Dignities.boundLord(359.99))
        assertEquals("Jupiter", Dignities.boundLord(90 + 25.5)); assertEquals("Saturn", Dignities.boundLord(90 + 26.0))      // Cancer: Jupiter to 26, not 25 (George Table 10 misprint)
        assertEquals(Triple("Mercury", 12, 20), Dignities.bound(15.0)); assertEquals("Jupiter", Dignities.boundLord(-355.0)); assertEquals("Venus", Dignities.boundLord(-354.0))      // -355 = 5 Aries; -354 = 6 Aries
    }
    @Test fun facesFollowTheChaldeanOrderFromMarsInAries() {
        val expect = listOf("Mars", "Sun", "Venus", "Mercury", "Moon", "Saturn", "Jupiter", "Mars", "Sun")      // Aries I-III, Taurus I-III, Gemini I-III (George Table 18)
        assertEquals(expect, (0 until 9).map { Dignities.faceLord(it * 10 + 5.0) })
        assertEquals("Mars", Dignities.faceLord(355.0))          // Pisces III is Mars, so Aries I (Mars) repeats it: the known doubling at the year's turn
        assertEquals("Saturn", Dignities.faceLord(120.0)); assertEquals(36, (0 until 36).map { Dignities.faceLord(it * 10 + 1.0) }.size)
    }
    @Test fun talismanDignityNowNamesBoundAndFace() {
        assertEquals("bound", Talisman.dignity("Mercury", 15.0, isDay = true))          // 15 Aries: Mercury's bound; Sun's triplicity by day not Mercury
        assertEquals("face", Talisman.dignity("Sun", 85.0, isDay = false))              // 25 Gemini by night: bound of Saturn, face of the Sun
        assertEquals("detriment", Talisman.dignity("Venus", 25.0, isDay = true))        // 25 Aries is Venus's face, but detriment comes first
        assertEquals("peregrine", Talisman.dignity("Mercury", 45.0, isDay = true))      // 15 Taurus: bound Jupiter, face Moon
        assertEquals("domicile", Talisman.dignity("Mars", 15.0))
    }
}
