package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RunesTest {
    @Test fun twentyFourInThreeAettir() {
        assertEquals(24, Runes.FUTHARK.size); assertEquals((0x16A0).toChar().toString(), Runes.FUTHARK[0].glyph)
        assertEquals(listOf(8, 8, 8), Runes.FUTHARK.groupBy { it.aett }.values.map { it.size })
        assertEquals("Tiwaz", Runes.FUTHARK.first { it.aett == 2 }.name); assertEquals("Othala", Runes.FUTHARK.last().name)
    }
    @Test fun glyphsAreDistinctRunicLetters() {
        assertEquals(24, Runes.FUTHARK.map { it.glyph }.toSet().size)
        assertTrue(Runes.FUTHARK.all { it.glyph.codePointAt(0) in 0x16A0..0x16F8 })
    }
    @Test fun transliterate() {
        assertEquals("ᚦᛟᚱ", Runes.write("Thor")); assertEquals("ᛟᛞᛁᚾ", Runes.write("Odin"))
        assertEquals("ᛁᛜ", Runes.write("ing")); assertEquals("ᚨ᛫ᛒ", Runes.write("a b"))
    }
    @Test fun drawIsWithoutReplacement() {
        val d = Runes.draw(24, false, java.util.Random(1)); assertEquals(24, d.map { it.rune.n }.toSet().size); assertTrue(d.none { it.reversed })
        assertEquals(9, Runes.draw(9, true).size)
    }
    @Test fun youngerFutharkSixteenInAettirOfSixFiveFive() {
        assertEquals(16, Runes.YOUNGER.size); assertEquals(16, Runes.YOUNGER.map { it.glyph }.toSet().size)
        assertEquals(listOf(6, 5, 5), Runes.YOUNGER.groupBy { it.aett }.values.map { it.size })
        assertEquals("yr", Runes.YOUNGER.last().id); assertEquals(0x16E6, Runes.YOUNGER.last().glyph.codePointAt(0))
    }
}
