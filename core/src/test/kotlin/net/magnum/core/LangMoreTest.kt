package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class LangMoreTest {
    @Test fun abjadKnownValues() {
        assertEquals(28, Arabic.LETTERS.size); assertEquals(28, Arabic.LETTERS.map { it.glyph }.toSet().size)
        assertEquals((1..9).toList() + (10..90 step 10) + (100..1000 step 100), Arabic.LETTERS.map { it.east })
        assertEquals(Arabic.LETTERS.map { it.east }.sorted(), Arabic.LETTERS.map { it.west }.sorted())            // the western order uses the same 28 numbers
        assertEquals(setOf('س', 'ص', 'ش', 'ض', 'ظ', 'غ'), Arabic.LETTERS.filter { it.east != it.west }.map { it.glyph }.toSet())
        assertEquals(14, Arabic.LETTERS.count { it.sun })
        assertEquals(66, Arabic.abjad("الله")); assertEquals(92, Arabic.abjad("محمد"))
        assertEquals(786, Arabic.abjad("بسم الله الرحمن الرحيم")); assertEquals(786, Arabic.abjad("بِسْمِ اللَّهِ الرَّحْمَنِ الرَّحِيمِ"))   // vowel marks carry no number
        assertEquals(131, Arabic.abjad("سلام")); assertEquals(371, Arabic.abjad("سلام", Arabic.Rules(western = true)))
        assertEquals(Arabic.abjad("حكمه"), Arabic.abjad("حكمة")); assertEquals(Arabic.abjad("حكمت"), Arabic.abjad("حكمة", Arabic.Rules(taMarbutaAs400 = true)))
        assertEquals(41, Arabic.abjad("ماء") - 1); assertEquals(41, Arabic.abjad("ماء", Arabic.Rules(hamzaCounts = false)))
        assertEquals(0, Arabic.count("پ").single().value)                                                           // a Persian letter is shown, not guessed
        assertTrue(Arabic.article("الشمس")!!.startsWith("Sun letter")); assertTrue(Arabic.article("القمر")!!.startsWith("Moon letter")); assertNull(Arabic.article("نار"))
        assertEquals(28, Arabic.WORDS.count { it.group == "Mansions" }); assertEquals(7, Arabic.WORDS.count { it.group == "Planets" }); assertEquals(7, Arabic.WORDS.count { it.group == "Days" })
        assertTrue(Arabic.WORDS.all { w -> Arabic.count(w.arabic).all { it.asLetter != null } })                    // every word is spelt in letters the counter knows
    }

    @Test fun agrippaLatinNumbers() {
        assertEquals(27, Latin.AGRIPPA.size); assertEquals((1..9).toList() + (10..90 step 10) + (100..900 step 100), Latin.AGRIPPA.map { it.second })
        assertEquals(1 + 30 + 5 + 40, Latin.agrippaSum("AMEN"))
        assertEquals(600 + 50 + 8 + 1 + 40 + 40 + 5 + 90, Latin.agrippaSum("Iohannes"))                              // his own example of consonant I
        assertEquals(700 + 1 + 20 + 5 + 40 + 100 + 9 + 40 + 9 + 1 + 40 + 200 + 90, Latin.agrippaSum("Valentinianus"))   // consonant V, then vowel u
        assertEquals(800 + 5 + 80 + 50 + 40 + 400 + 30 + 200 + 90, Latin.agrippaSum("Hieronymus"))                   // aspirate HI
        assertEquals(900 + 9 + 20 + 8 + 5 + 20 + 30 + 200 + 90, Latin.agrippaSum("Huilhelmus"))                      // aspirate HU
        assertEquals(Latin.agrippaSum("IESUS").let { 600 + 5 + 90 + 200 + 90 }, Latin.agrippaSum("Jesus"))
        assertEquals("Sun", Latin.rulingPlanet(1)); assertEquals(3, 2721 % 9)
        assertEquals("Jupiter", Latin.rulingPlanet(2721));                                                        // remainder 3 is Jupiter in his rule assertEquals("Mars", Latin.rulingPlanet(18)); assertEquals("Saturn", Latin.rulingPlanet(8)); assertEquals("Moon", Latin.rulingPlanet(16))
    }

    @Test fun romanNumeralsBothWays() {
        for (n in 1..3999) assertEquals(n, Latin.fromRoman(Latin.toRoman(n)!!))
        assertEquals("MDLIX", Latin.toRoman(1559)); assertEquals(1801, Latin.fromRoman("mdccci")); assertEquals(4, Latin.fromRoman("IV"))
        assertNull(Latin.fromRoman("IIII")); assertNull(Latin.fromRoman("IC")); assertNull(Latin.fromRoman("")); assertNull(Latin.fromRoman("ABC")); assertNull(Latin.toRoman(0)); assertNull(Latin.toRoman(4000))
    }

    @Test fun latinGlossAndFrequency() {
        assertEquals("holy", Latin.gloss("Sanctum")!!.meaning); assertEquals("I conjure, I bind by oath", Latin.gloss("CONJURO")!!.meaning); assertNull(Latin.gloss("xyzzy"))
        val f = Latin.frequency("Conjuro et confirmo super vos, Angeli fortes Dei, et sancti, in nomine Adonay, et per nomen", 5)
        assertEquals("et", f[0].first); assertEquals(3, f[0].second); assertEquals("and", f[0].third!!.meaning)
        assertEquals(Latin.GLOSSARY.sumOf { it.forms.split(' ').size }, Latin.GLOSSARY.flatMap { it.forms.split(' ') }.toSet().size)   // no form is glossed twice
    }

    @Test fun copticLettersAreTheCodePointsTheyClaim() {
        assertEquals(32, Coptic.LETTERS.size)
        for (l in Coptic.LETTERS) assertEquals("COPTIC CAPITAL LETTER " + l.unicode, Character.getName(l.codePoint))
        assertEquals(listOf(1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 20, 30, 40, 50, 60, 70, 80, 100, 200, 300, 400, 500, 600, 700, 800), Coptic.LETTERS.take(25).map { it.value })
        val iao = Coptic.LETTERS.first { it.unicode == "IAUDA" }.glyph + Coptic.LETTERS.first { it.unicode == "ALFA" }.glyph + Coptic.LETTERS.first { it.unicode == "OOU" }.glyph
        assertEquals(811, Coptic.value(iao)); assertEquals(811, Coptic.value(iao.lowercase())); assertEquals(Lang.isopsephy("ΙΑΩ"), Coptic.value(iao))
    }
}
