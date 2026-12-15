package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class IChingTest {
    @Test fun trigrams() {
        assertEquals("Heaven" to "Earth", IChing.primary(listOf(8, 8, 8, 7, 7, 7)))      // Heaven above, Earth below
        assertEquals("Thunder", IChing.trigramOf(listOf(1, 0, 0)))
    }
    @Test fun changingLines() {
        val v = listOf(9, 7, 7, 8, 8, 6)
        assertEquals(listOf(1, 6), IChing.changing(v))
        assertEquals("Mountain" to "Wind", IChing.relating(v))          // 9,7,7 -> 0,1,1 Wind below; 8,8,6 -> 0,0,1 Mountain above
    }
    @Test fun coinOdds() {
        val r = java.util.Random(7); val n = 80_000; val c = IntArray(10)
        repeat(n / 6) { IChing.cast(r).forEach { c[it]++ } }
        val tot = c.sum().toDouble()
        assertEquals(1 / 8.0, c[6] / tot, 0.01); assertEquals(3 / 8.0, c[7] / tot, 0.01); assertEquals(3 / 8.0, c[8] / tot, 0.01); assertEquals(1 / 8.0, c[9] / tot, 0.01)
    }
    @Test fun glyphs() { assertEquals("䷀", IChing.glyph(1)); assertEquals("䷿", IChing.glyph(64)) }
}
