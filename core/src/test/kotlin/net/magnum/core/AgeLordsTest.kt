package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Test

class AgeLordsTest {
    @Test fun ptolemyMatchesLouisTable() {
        assertEquals("Moon", AgeLords.ptolemy(3.9).lord); assertEquals("Mercury", AgeLords.ptolemy(4.0).lord)
        assertEquals("Sun", AgeLords.ptolemy(32.8).lord); assertEquals(41.0, AgeLords.ptolemy(32.8).to, 0.0)
        assertEquals("Saturn", AgeLords.ptolemy(97.9).lord); assertEquals("Moon", AgeLords.ptolemy(99.0).lord)
        assertEquals(98, AgeLords.PTOLEMY.last().let { it.second + it.third })
    }
    @Test fun alanLeoSevenYearSigns() {
        assertEquals("Aries", AgeLords.leo(6.9).lord); assertEquals("Leo", AgeLords.leo(32.8).lord)
        assertEquals("Pisces", AgeLords.leo(83.0).lord); assertEquals("Aries", AgeLords.leo(84.0).lord); assertEquals("Gemini", AgeLords.leo(100.0).lord)
        assertEquals("Summer", AgeLords.season(32.8)); assertEquals("Winter", AgeLords.season(70.0))
    }
}
