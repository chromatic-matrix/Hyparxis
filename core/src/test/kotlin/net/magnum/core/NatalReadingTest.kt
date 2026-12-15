package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class NatalReadingTest {
    @Test fun housesAndGuidance() {
        assertEquals(1, NatalReading.houseOf(5.0, 0.0)); assertEquals(12, NatalReading.houseOf(355.0, 0.0)); assertEquals(12, NatalReading.houseOf(300.0, 345.0)); assertEquals(11, NatalReading.houseOf(280.0, 345.0))
        val g = NatalReading.guidance("Mars", listOf("exaltation"), 11); assertTrue(g.first().contains("ally")); assertTrue(g.last().contains("friends"))
        assertTrue(NatalReading.guidance("Venus", listOf("fall (debility)"), 1).first().contains("debilitated"))
        assertEquals("Capricorn", NatalReading.signOf(298.0))
    }
}
