package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class GlanceTest {
    private fun d(vararg c: String) = c.map { Tarot.Drawn(it, false) }

    /** Fire between Fire is strengthened; Water between Fire is weakened on both sides; trumps stay neutral. */
    @Test fun dignities() {
        val g = Spreads.glance(d("Two of Wands", "Three of Wands", "Four of Wands", "Five of Cups", "Six of Wands", "The Fool"))
        assertEquals("same suit on both sides: greatly strengthened", g.dignities[1].dignity)
        assertEquals("opposed on both sides: greatly weakened", g.dignities[3].dignity)
        assertTrue(g.dignities[5].dignity.startsWith("a trump"))
        assertEquals("one neighbour only", g.dignities[0].dignity)
    }

    /** Tallies: elements, trumps, courts, repeated ranks, the dominant and the lacking element. */
    @Test fun tallies() {
        val g = Spreads.glance(listOf(Tarot.Drawn("Ace of Cups", true), Tarot.Drawn("Ace of Swords", false), Tarot.Drawn("Queen of Cups", false), Tarot.Drawn("The Moon", false), Tarot.Drawn("Two of Cups", false)))
        assertEquals(3, g.elements["Water"]); assertEquals(1, g.elements["Air"]); assertEquals(0, g.elements["Fire"])
        assertEquals(1, g.majors); assertEquals(1, g.courts); assertEquals(1, g.reversed)
        assertEquals(mapOf("Ace" to 2), g.repeatedRanks); assertEquals("Water", g.dominant)
        assertEquals(setOf("Fire", "Earth"), g.lacking.toSet())
    }
}
