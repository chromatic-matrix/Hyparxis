package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NatalReadTest {
    @Test fun wholeSignHouses() {
        assertEquals(1, NatalRead.wholeSignHouse(340.0, Natal.ASC)); assertEquals(12, NatalRead.wholeSignHouse(306.0, Natal.ASC))   // Pisces rising: Aquarius = 12th
        assertEquals(5, NatalRead.wholeSignHouse(113.0, Natal.ASC)); assertEquals("Cancer", NatalRead.sign(113.0))
        assertEquals("1st", NatalRead.ordinal(1)); assertEquals("12th", NatalRead.ordinal(12)); assertEquals("2nd", NatalRead.ordinal(2))
    }
    @Test fun aspectKeyForms() {
        assertTrue(NatalRead.aspectKeys("Moon", "Venus", "square").contains("Moon square/opposition Venus"))
        assertTrue(NatalRead.aspectKeys("Venus", "Moon", "trine").contains("Moon sextile/trine Venus"))
        assertTrue(NatalRead.aspectKeys("Jupiter", "Ascendant", "conjunct").contains("Jupiter conjunct Ascendant/Opposition Descendant"))
    }
}
