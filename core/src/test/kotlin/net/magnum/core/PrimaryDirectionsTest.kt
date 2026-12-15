package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class PrimaryDirectionsTest {
    private val eps = 23.4393
    @Test fun aPointOnTheMidheavenHasArcZero() {
        val ramc = 100.0; val mcLon = Houses.mc(ramc, eps)
        val d = PrimaryDirections.toAngles(mapOf("X" to mcLon), ramc, 40.0, eps).first { it.angle == "MC" }
        assertEquals(0.0, d.arc, 1e-6)
    }
    @Test fun aPointOnTheAscendantHasArcZero() {
        val ramc = 100.0; val lat = 40.0; val ascLon = Houses.asc(ramc, eps, lat)
        val d = PrimaryDirections.toAngles(mapOf("X" to ascLon), ramc, lat, eps, maxArc = 360.0).first { it.angle == "ASC" }
        assertTrue("arc ${d.arc}", d.arc < 1e-6 || d.arc > 360 - 1e-6)
    }
    @Test fun equatorAndKeys() {
        // At the equator oblique ascension equals right ascension; 0° Aries has RA 0.
        assertEquals(PrimaryDirections.ra(30.0, eps), PrimaryDirections.oa(30.0, eps, 0.0), 1e-9)
        assertEquals(0.0, PrimaryDirections.ra(0.0, eps), 1e-9)
        val d = PrimaryDirections.Direction("Sun", "MC", 30.0); assertEquals(30.0, d.agePtolemy, 0.0); assertEquals(30.437, d.ageNaibod, 0.001)
    }
}
