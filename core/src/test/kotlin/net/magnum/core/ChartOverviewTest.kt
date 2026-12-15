package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class ChartOverviewTest {
    /** Hand-made positions: Sun 5° Aries, Moon 6° Leo, Jupiter 4° Sagittarius form a grand trine in Fire; Mars 5° Libra opposes the Sun. */
    @Test fun grandTrineAndKite() {
        val b = mapOf("Sun" to 5.0, "Moon" to 126.0, "Jupiter" to 244.0, "Mars" to 185.0)
        val p = ChartOverview.patterns(b)
        assertTrue(p.any { it.name == "Grand trine" && it.bodies.toSet() == setOf("Sun", "Moon", "Jupiter") })
        assertTrue(p.any { it.name == "Kite" && "Mars" in it.bodies })
    }
    /** Sun 0° Aries opposite Moon 0° Libra, both square Saturn 0° Capricorn: a T-square; add Venus 0° Cancer for a grand cross. */
    @Test fun tSquareAndGrandCross() {
        val t = ChartOverview.patterns(mapOf("Sun" to 0.0, "Moon" to 180.0, "Saturn" to 270.0))
        assertEquals("Saturn", t.single { it.name == "T-square" }.bodies.last())
        val g = ChartOverview.patterns(mapOf("Sun" to 0.0, "Moon" to 180.0, "Saturn" to 270.0, "Venus" to 90.0))
        assertTrue(g.any { it.name == "Grand cross" })
    }
    /** Yod: Mercury 0° Taurus sextile Venus 0° Cancer, both quincunx Pluto 0° Sagittarius... 150° from each. */
    @Test fun yod() {
        val p = ChartOverview.patterns(mapOf("Mercury" to 30.0, "Venus" to 90.0, "Pluto" to 240.0))
        assertEquals("Pluto", p.single { it.name == "Yod" }.bodies.last())
    }
    /** Elements, modes, hemispheres (whole sign from the Ascendant) and stelliums. */
    @Test fun tallies() {
        val o = ChartOverview.of(mapOf("Sun" to 10.0, "Moon" to 12.0, "Mercury" to 20.0, "Venus" to 200.0), asc = 0.0)
        assertEquals(listOf("Sun", "Moon", "Mercury"), o.elements.getValue("Fire")); assertEquals(listOf("Venus"), o.elements.getValue("Air"))
        assertEquals(4, o.modes.getValue("Cardinal").size)
        assertEquals(listOf("Venus"), o.above); assertEquals(listOf("Sun", "Moon", "Mercury"), o.stelliums.getValue("Aries"))
    }
}
