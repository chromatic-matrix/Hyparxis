package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class HoraryTest {
    private fun chart(lon: Map<String, Double>, v: Map<String, Double> = emptyMap(), asc: Double = 10.0, hour: String = "Mars") =
        Horary.Chart(CHALDEAN.associateWith { lon[it] ?: 0.0 }, mapOf("Sun" to 0.98, "Moon" to 13.2, "Mercury" to 1.2, "Venus" to 1.1, "Mars" to 0.6, "Jupiter" to 0.08, "Saturn" to 0.03) + v, asc, hour, true)
    @Test fun applyingAndSeparating() {
        /* Aries rising: Mars is the querent; place 7 is Libra, ruled by Venus. Venus at 10 Gemini, Mars at 14 Aquarius: a trine 4 degrees from exact; Venus the faster closes it. */
        val c = chart(mapOf("Venus" to 70.0, "Mars" to 314.0, "Moon" to 100.0, "Sun" to 200.0, "Saturn" to 250.0, "Jupiter" to 150.0, "Mercury" to 215.0))
        val k = Horary.contact(c, "Mars", "Venus")!!; assertEquals("trine", k.aspect); assertEquals(4.0, k.gap, 0.01); assertTrue(k.applying); assertEquals(8.0, k.days!!, 0.3); assertTrue(k.perfectsInSign)
        assertTrue(Horary.testimonies(c, 7).any { it.text.contains("apply to a trine") && !it.caution })
        val past = chart(mapOf("Venus" to 78.0, "Mars" to 314.0, "Moon" to 100.0, "Sun" to 200.0)); assertFalse(Horary.contact(past, "Mars", "Venus")!!.applying)
        assertTrue(Horary.testimonies(past, 7).any { it.text.contains("separating") })
        assertNull(Horary.contact(chart(mapOf("Venus" to 100.0, "Mars" to 314.0)), "Mars", "Venus"))   /* 146 apart: outside the moieties of any aspect */
    }
    @Test fun theConsiderations() {
        val early = Horary.considerations(chart(mapOf("Moon" to 100.0, "Sun" to 200.0, "Saturn" to 250.0), asc = 1.5)); assertTrue(early.any { it.text.contains("first three degrees") })
        val late = Horary.considerations(chart(mapOf("Moon" to 100.0, "Sun" to 200.0, "Saturn" to 250.0), asc = 28.0)); assertTrue(late.any { it.text.contains("last three degrees") })
        assertTrue(Horary.considerations(chart(mapOf("Moon" to 100.0, "Sun" to 200.0, "Saturn" to 250.0))).any { it.text.contains("agrees with the Ascendant") })   /* Mars hour, Aries rising */
        assertTrue(Horary.considerations(chart(mapOf("Moon" to 100.0, "Sun" to 200.0, "Saturn" to 250.0), hour = "Venus")).any { it.text.contains("neither the Ascendant's ruler") })
        /* the Moon at 29 Cancer with every planet early in its sign and behind her next aspect points: void of course */
        val void = chart(mapOf("Moon" to 119.5, "Sun" to 2.0, "Mercury" to 3.0, "Venus" to 4.0, "Mars" to 5.0, "Jupiter" to 6.0, "Saturn" to 7.0))
        assertNull(Horary.moonNext(void)); assertTrue(Horary.considerations(void).any { it.text.contains("void of course") && it.text.contains("not much hindered") })
        val busy = chart(mapOf("Moon" to 100.0, "Sun" to 223.0)); assertEquals("Sun", Horary.moonNext(busy)!!.b); assertEquals("trine", Horary.moonNext(busy)!!.aspect)
        assertTrue(Horary.considerations(chart(mapOf("Moon" to 100.0, "Sun" to 200.0, "Saturn" to 15.0))).any { it.text.contains("Saturn is in the first place") })
    }
    @Test fun avelarsRowsAsHisWorkedSheetHasThem() {
        /* Florbela Espanca's Saturn, 3 deg 28 Scorpio in the first house (pdf 233-237): essential 0, peregrine -5, house +5, free of the Sun +5, direct +4. */
        val sky = mapOf("Saturn" to Strength.Body(213.47, 0.1), "Sun" to Strength.Body(256.0, 1.02), "Moon" to Strength.Body(15.0, 12.6), "Jupiter" to Strength.Body(100.0, -0.12), "Mars" to Strength.Body(10.0, 0.2), "Venus" to Strength.Body(257.8, 1.25), "Mercury" to Strength.Body(240.0, 1.38))
        val s = Strength.score(Strength.Book.AVELAR, "Saturn", sky, 212.0, false); fun pts(w: String) = s.lines.firstOrNull { it.what.startsWith(w) }?.points
        assertEquals(-5, pts("peregrine")); assertEquals(5, pts("house 1")); assertEquals(5, pts("free of combustion")); assertEquals(4, pts("direct")); assertEquals(2, pts("fast")); assertEquals(2, pts("oriental")); assertEquals(1, pts("increasing"))
        val v = Strength.score(Strength.Book.AVELAR, "Venus", sky, 212.0, false); assertEquals(-6, v.lines.first { it.what.startsWith("combust") }.points)   /* her Venus, 1 deg 49 from the Sun */
        val j = Strength.score(Strength.Book.AVELAR, "Jupiter", sky, 212.0, false); assertEquals(4, j.lines.first { it.what == "exaltation" }.points); assertEquals(-5, j.lines.first { it.what == "retrograde" }.points); assertEquals(2, j.lines.first { it.what.startsWith("house 9") }.points)
        val q = Strength.score(Strength.Book.AVELAR, "Saturn", sky, 212.0, false, houseOf = { 12 }); assertEquals(-5, q.lines.first { it.what == "house 12" }.points)
    }
}
