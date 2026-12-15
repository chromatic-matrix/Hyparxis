package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class TalismanTest {
    private val fm = AstroEngine(HOME)
    @Test fun ascendantMatchesChartOnFile() {
        val (asc, mc) = Angles.ascMc(fm, Natal.BIRTH)
        assertEquals(Natal.ASC, asc, 0.3); assertEquals(Natal.MC, mc, 0.3)
    }
    @Test fun dignities() {
        assertEquals("domicile", Talisman.dignity("Saturn", 300.0)); assertEquals("exaltation", Talisman.dignity("Sun", 10.0))
        assertEquals("fall", Talisman.dignity("Sun", 190.0)); assertEquals("detriment", Talisman.dignity("Moon", 280.0))
        // Lilly's triplicity rulers as printed in Warnock's appendix
        assertEquals("triplicity", Talisman.dignity("Jupiter", 130.0, isDay = false))      // Leo by night
        assertEquals("face", Talisman.dignity("Jupiter", 130.0, isDay = true))      // 10 Leo: bound of Venus, second face (decan) Jupiter
        assertEquals("peregrine", Talisman.dignity("Jupiter", 128.0, isDay = true)) // 8 Leo: bound of Venus, face of Saturn
        assertEquals("triplicity", Talisman.dignity("Mars", 340.0, isDay = true))           // Pisces: water, Mars day and night
        assertEquals("triplicity", Talisman.dignity("Saturn", 70.0, isDay = true))          // Gemini by day
        assertEquals("fall", Talisman.dignity("Mars", 100.0, isDay = true))                 // Cancer: fall outranks triplicity
        assertEquals("triplicity", Talisman.dignity("Moon", 160.0, isDay = false))          // Virgo by night
    }
    @Test fun applyingSquareCounts() {
        val now = mapOf("Sun" to 0.0, "Moon" to 85.0, "Mercury" to 200.0, "Venus" to 220.0, "Mars" to 300.0, "Jupiter" to 150.0, "Saturn" to 250.0)
        val later = now + ("Moon" to 86.0)
        assertTrue(Talisman.applyingHard(now, later, "Moon").any { it.contains("square of Sun") })
    }

    @Test fun kingsQuarters() {
        val d = java.time.LocalDate.of(2026, 12, 1); val z = HOME.zone
        assertEquals("Oriens", KingsQuarter.at(fm, java.time.ZonedDateTime.of(d, java.time.LocalTime.of(9, 0), z)).king)
        assertEquals("Amaymon", KingsQuarter.at(fm, java.time.ZonedDateTime.of(d, java.time.LocalTime.of(15, 0), z)).king)
        assertEquals("Paymon", KingsQuarter.at(fm, java.time.ZonedDateTime.of(d, java.time.LocalTime.of(21, 0), z)).king)
        assertEquals("Egin", KingsQuarter.at(fm, java.time.ZonedDateTime.of(d, java.time.LocalTime.of(3, 0), z)).king)
    }
}
