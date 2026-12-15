package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class DignitiesReceptionTest {
    @Test fun majorDignities() {
        assertTrue("domicile" in Dignities.dignitiesAt("Mars", 5.0, day = true))            // 5° Aries
        assertTrue("exaltation" in Dignities.dignitiesAt("Sun", 19.0, day = true))           // 19° Aries
        assertTrue("triplicity (in sect)" in Dignities.dignitiesAt("Sun", 125.0, day = true)) // Leo by day
        assertTrue("fall (debility)" in Dignities.dignitiesAt("Sun", 190.0, day = true))      // Libra
        assertTrue("detriment (debility)" in Dignities.dignitiesAt("Venus", 15.0, day = false)) // Aries
    }
    @Test fun mutualReceptionByDomicile() {
        // Mars in Taurus (Venus's domicile) and Venus in Aries (Mars's domicile): the classic mutual reception.
        val r = Dignities.reception("Mars", 40.0, "Venus", 10.0, day = true)
        assertTrue(r.mutual); assertTrue(r.mutualByMajor)
        assertFalse(Dignities.reception("Mars", 100.0, "Venus", 200.0, day = true).mutualByMajor)
    }
    @Test fun antiscia() {
        assertEquals(165.0, Dignities.antiscion(15.0), 1e-9)          // 15° Aries -> 15° Virgo
        assertEquals(345.0, Dignities.contraAntiscion(15.0), 1e-9)    // 15° Aries -> 15° Pisces
        assertEquals("antiscion", Dignities.antisciaContact(15.0, 165.5))
        assertNull(Dignities.antisciaContact(15.0, 170.0))
    }
}
