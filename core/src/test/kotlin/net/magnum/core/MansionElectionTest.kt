package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class MansionElectionTest {
    @Test fun matchesPurposeWords() {
        val works = mapOf(1 to "For journeys and safe travel", 2 to "To find treasure and gain", 3 to "For love between man and wife, and profit", 4 to "")
        val r = MansionElection.match(works, MansionElection.PURPOSES.getValue("Wealth and trade"))
        assertEquals(listOf(2, 3), r.map { it.first })
        assertTrue(MansionElection.match(works, MansionElection.PURPOSES.getValue("Travel")).map { it.first } == listOf(1))
        assertTrue(MansionElection.match(works, MansionElection.words("a")).isEmpty())
        assertEquals(listOf(3), MansionElection.match(works, MansionElection.words("wife")).map { it.first })
    }
    @Test fun moonCondition() {
        assertTrue(MansionElection.moon(10.0, 15.0).combust)
        assertFalse(MansionElection.moon(10.0, 15.0).good)
        val w = MansionElection.moon(100.0, 190.0); assertTrue(w.waxing); assertTrue(w.good)
        val d = MansionElection.moon(100.0, 10.0); assertFalse(d.waxing); assertFalse(d.good)
        assertTrue(MansionElection.moon(350.0, 2.0).underBeams)   // across 0° Aries
    }
}
