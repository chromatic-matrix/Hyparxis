package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class AurumSolisTest {
    @Test fun bookExamples() {   // the record's worked examples (PLM-0004 pdf 140)
        assertFalse(AurumSolis.permitted(2, 1, "Harvest"))
        assertTrue(AurumSolis.permitted(3, 3, "Overturning"))
        assertEquals("Sowing", AurumSolis.tide(45.0)); assertEquals("Overturning", AurumSolis.tide(300.0))
        assertEquals(2, AurumSolis.quarter(350.0, 90.0)); assertEquals(4, AurumSolis.quarter(10.0, 300.0))
        assertFalse(AurumSolis.permitted(1, 1, "Overturning")); assertFalse(AurumSolis.permitted(3, 4, "Sowing"))
    }
}
