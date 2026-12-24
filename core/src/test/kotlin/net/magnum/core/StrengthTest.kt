package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class StrengthTest {
    private fun dms(sign: Int, d: Int, m: Int) = sign * 30 + d + m / 60.0
    /** Lilly's 1634 figure: the places follow from the antiscions he prints (an antiscion is as far from 0 Cancer on the other side). Jupiter is "exalted" in his own words. */
    @Test fun lillysFigureEssentials() {
        val sky = mapOf("Saturn" to Strength.Body(dms(8, 15, 19), 0.03), "Jupiter" to Strength.Body(dms(3, 17, 31), 0.08), "Mars" to Strength.Body(dms(6, 16, 12), 0.5),
            "Sun" to Strength.Body(dms(4, 3, 10), 0.98), "Venus" to Strength.Body(dms(4, 25, 34), 1.0), "Mercury" to Strength.Body(dms(4, 17, 45), 1.0), "Moon" to Strength.Body(dms(4, 19, 7), 13.0))
        assertEquals(Dignities.antiscion(sky.getValue("Jupiter").lon), dms(2, 12, 29), 0.02)
        val j = Strength.score(Strength.Book.LILLY, "Jupiter", sky, dms(6, 14, 0), true)
        assertTrue(j.lines.any { it.what == "in its exaltation" && it.points == 4 }); assertTrue(j.lines.any { it.what == "in place 10" && it.points == 5 })
        val sun = Strength.score(Strength.Book.LILLY, "Sun", sky, dms(6, 14, 0), true); assertTrue(sun.lines.any { it.what == "in its own sign" && it.points == 5 }); assertTrue(sun.lines.none { it.what == "direct" })
        val mars = Strength.score(Strength.Book.LILLY, "Mars", sky, dms(6, 14, 0), true); assertTrue(mars.lines.any { it.what == "in its detriment" }); assertTrue(mars.lines.any { it.what == "in place 1" })
    }
    @Test fun theThreeBooksDifferWhereTheirTablesDiffer() {
        val sky = mapOf("Sun" to Strength.Body(100.0, 0.98), "Saturn" to Strength.Body(250.0, -0.02), "Jupiter" to Strength.Body(10.0, 0.08), "Venus" to Strength.Body(130.0, 1.2), "Mars" to Strength.Body(200.0, 0.5), "Mercury" to Strength.Body(95.0, 1.0), "Moon" to Strength.Body(40.0, 13.5))
        fun pts(b: Strength.Book, p: String, what: String) = Strength.score(b, p, sky, 0.0, true).lines.firstOrNull { it.what.startsWith(what) }?.points
        assertEquals(3, pts(Strength.Book.LILLY, "Venus", "in place 5")); assertEquals(3, pts(Strength.Book.WILSON, "Venus", "in place 5")); assertEquals(5, pts(Strength.Book.WILSON, "Mars", "free from combustion")); assertEquals(3, pts(Strength.Book.PAPUS, "Venus", "in place 5"))
        assertEquals(-5, pts(Strength.Book.LILLY, "Saturn", "retrograde")); assertNull(pts(Strength.Book.PAPUS, "Saturn", "retrograde"))
        assertEquals(-5, pts(Strength.Book.LILLY, "Mercury", "combust")); assertEquals(5, pts(Strength.Book.LILLY, "Mars", "free from combustion"))
        assertNull(pts(Strength.Book.PAPUS, "Mercury", "free of the Combust Way")); assertEquals(5, pts(Strength.Book.PAPUS, "Mars", "free of the Combust Way"))
    }
    @Test fun viaCombustaFollowsTheChosenBook() {
        val was = Elections.via
        try { Elections.via = 0; assertTrue(Elections.viaCombusta(190.0)); assertFalse(Elections.viaCombusta(214.0)); Elections.via = 2; assertFalse(Elections.viaCombusta(190.0)); assertTrue(Elections.viaCombusta(214.0))
            Elections.via = 3; assertTrue(Elections.viaCombusta(80.0)); assertFalse(Elections.viaCombusta(200.0)) } finally { Elections.via = was }
    }
    @Test fun ascentKeepsItsSourcesApart() {
        assertEquals(7, Ascent.GATES.size); assertEquals("Saturn", Ascent.GATES.last().planet); assertTrue(Ascent.GATES.last().planetBy.contains("inference")); assertTrue(Ascent.GATES.take(6).all { it.planetBy == Ascent.LEWIS })
    }
}
