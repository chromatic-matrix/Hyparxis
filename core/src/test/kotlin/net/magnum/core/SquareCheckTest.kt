package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class SquareCheckTest {
    /** The Lo Shu (Saturn square in Agrippa's arrangement) sums to 15 every way. */
    @Test fun saturnSquare() {
        val r = SquareCheck.check(SquareCheck.parse("4 9 2\n3 5 7\n8 1 6"))
        assertTrue(r.magic); assertEquals(15L, r.constant); assertTrue(r.odd.isEmpty()); assertEquals(8, r.lines.size)
    }
    /** One misprinted cell breaks exactly its row, its column and (here) no diagonal; the target picks the right sum. */
    @Test fun misprint() {
        val r = SquareCheck.check(SquareCheck.parse("4 9 2\n3 5 7\n8 11 6"), target = 15)
        assertFalse(r.magic); assertEquals(setOf("row 3", "column 2"), r.odd.map { it.label }.toSet())
    }
    /** Unreadable cells ("?") drop their lines from the check; Arabic-Indic digits are read. */
    @Test fun unreadableAndArabicDigits() {
        val g = SquareCheck.parse("٤ ٩ ٢\n3 ? 7\n8 1 6")
        assertEquals(4L, g[0][0]); assertNull(g[1][1])
        val r = SquareCheck.check(g); assertEquals(15L, r.constant); assertEquals(4, r.lines.size)   // rows 1 and 3, columns 1 and 3
    }
}
