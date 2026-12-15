package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class PetitionTest {
    @Test fun jupiterInCancerWithWaxingMoonInTrine() {
        // Jupiter 15° Cancer (exalted), Sun 0° Aries
        val r = Petition.check("Jupiter", 105.0, false, 0.0, 225.0, true)      // Moon 225°: waning, trine Jupiter
        assertTrue(r.checks[0].pass); assertTrue(r.checks[1].pass); assertTrue(r.checks[2].pass)
        assertFalse(r.checks[3].pass); assertTrue(r.checks[4].pass)
        assertEquals(5, r.checks.size)
        val good = Petition.check("Jupiter", 105.0, false, 0.0, 165.0, true)   // Moon 165°: waxing, sextile Jupiter
        assertTrue(good.checks.all { it.pass }); assertTrue(good.verdict.startsWith("All"))
    }
    @Test fun retrogradeCombustAndFallFail() {
        val r = Petition.check("Saturn", 5.0, true, 0.0, 90.0, true)          // Saturn in fall in Aries, retrograde, combust
        assertFalse(r.checks[0].pass); assertFalse(r.checks[1].pass); assertFalse(r.checks[2].pass)
        assertTrue(r.verdict.startsWith("Not fit"))
        assertTrue(Petition.check("Venus", 0.1, false, 0.0, 90.0, true).checks[2].pass)   // cazimi
    }
}
