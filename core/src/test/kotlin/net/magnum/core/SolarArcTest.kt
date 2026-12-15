package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class SolarArcTest {
    @Test fun arcAndHits() {
        assertEquals(30.0, SolarArc.arc(350.0, 20.0), 1e-9)
        val natal = mapOf("Sun" to 10.0, "Mars" to 40.5, "Moon" to 100.0)
        val h = SolarArc.hits(natal, 30.0)                       // directed Sun 40° -> conjunct Mars 40.5, applying; directed Sun square... Moon 100: 60 sextile
        assertTrue(h.any { it.directed == "Sun" && it.natal == "Mars" && it.aspect == "conjunct" && it.applying })
        assertTrue(h.any { it.directed == "Sun" && it.natal == "Moon" && it.aspect == "sextile" })
        assertFalse(SolarArc.hits(natal, 31.2).any { it.directed == "Sun" && it.natal == "Mars" && it.applying })
    }
}
