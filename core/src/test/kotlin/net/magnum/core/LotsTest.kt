package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class LotsTest {
    private val pos = mapOf("Sun" to 100.0, "Moon" to 220.0, "Mercury" to 85.0, "Venus" to 130.0, "Mars" to 10.0, "Jupiter" to 300.0, "Saturn" to 250.0)
    private fun lot(l: List<Lots.Lot>, n: String) = l.first { it.name == n }.lon

    /** Fortune by day: Sun to Moon from the Ascendant = Asc + Moon - Sun; Spirit is its mirror. */
    @Test fun fortuneAndSpirit() {
        val l = Lots.all(0.0, pos, true)
        assertEquals(120.0, lot(l, "Fortune"), 1e-9); assertEquals(240.0, lot(l, "Spirit"), 1e-9)
        val nl = Lots.all(0.0, pos, false); assertEquals(240.0, lot(nl, "Fortune"), 1e-9)
    }
    /** Paulus's lots by day and their night reversal (they mirror about the Ascendant). */
    @Test fun hermeticLots() {
        val d = Lots.all(0.0, pos, true)
        assertEquals((130.0 - 240.0 + 360) % 360, lot(d, "Eros"), 1e-9)            // Spirit to Venus
        assertEquals(120.0 - 85.0, lot(d, "Necessity"), 1e-9)                       // Mercury to Fortune
        assertEquals(110.0, lot(d, "Courage"), 1e-9)                                // Mars to Fortune
        assertEquals(60.0, lot(d, "Victory"), 1e-9)                                 // Spirit to Jupiter
        assertEquals((120.0 - 250.0 + 360) % 360, lot(d, "Nemesis"), 1e-9)          // Saturn to Fortune
    }
    /** Foundation always lands within 180° after the Ascendant (below the horizon), as Brennan notes. */
    @Test fun foundationBelowHorizon() {
        for (asc in listOf(0.0, 95.0, 271.0)) for (day in listOf(true, false)) {
            val b = lot(Lots.all(asc, pos, day), "Foundation (Basis)"); val after = ((b - asc) % 360 + 360) % 360
            assertTrue(after in 0.0..180.0)
        }
        assertEquals(170.0, Lots.basisArc(10.0, 180.0), 1e-9); assertEquals(20.0, Lots.basisArc(350.0, 10.0), 1e-9)
    }
}
