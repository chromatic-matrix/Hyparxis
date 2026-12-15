package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class AstroMapTest {
    @Test fun lines() {
        assertEquals(30.0, AstroMap.mcLine(100.0, 70.0), 1e-9); assertEquals(-150.0, AstroMap.icLine(100.0, 70.0), 1e-9)
        val (r, s) = AstroMap.horizonLines(100.0, 0.0, 70.0, 40.0)!!           // on the equator a body rises 90° before it culminates
        assertEquals(-60.0, r, 1e-9); assertEquals(120.0, s, 1e-9)
        assertNull(AstroMap.horizonLines(0.0, 23.0, 0.0, 80.0))                // circumpolar
        val n = AstroMap.near(mapOf("Sun" to (100.0 to 0.0)), 70.0, 40.0, 31.0)
        assertEquals("Midheaven", n.first().angle); assertEquals(1.0, n.first().degrees, 1e-9); assertEquals(85.3, n.first().km, 0.5)
    }
}
