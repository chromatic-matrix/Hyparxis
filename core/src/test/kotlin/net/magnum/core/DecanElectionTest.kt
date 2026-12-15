package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class DecanElectionTest {
    private fun sky(moon: Double) = mapOf("Sun" to 0.0, "Moon" to moon, "Mercury" to 20.0, "Venus" to 150.0, "Mars" to 300.0, "Jupiter" to 200.0, "Saturn" to 250.0)
    @Test fun applyingSextileToVenusPasses() {
        val r = DecanElection.check("Venus", sky(85.0), sky(85.5))          // Moon 85 -> sextile Venus at 145..150: 65 -> 64.5 applying
        assertTrue(r[0].pass); assertTrue(r[1].pass); assertTrue(r[2].pass)
    }
    @Test fun separatingAndMaleficFail() {
        assertNull(DecanElection.applying(95.0, 150.0, 95.5, 150.0))       // 55 -> 54.5 is moving away from 60: separating
        val r = DecanElection.check("Mercury", sky(158.0), sky(158.5))       // Moon applying to square Saturn (92 -> 91.5)
        assertFalse(r[2].pass)
    }
}
