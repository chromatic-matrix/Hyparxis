package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class DeckMapperTest {
    @Test fun waiteStyleNames() {
        assertEquals("Strength (Fortitude)", DeckMapper.cardFor("RWS_Tarot_08_Strength.jpg"))
        assertEquals("The Fool", DeckMapper.cardFor("RWS_Tarot_00_Fool.jpg"))
        assertEquals("Ace of Cups", DeckMapper.cardFor("Cups01.jpg")); assertEquals("Ten of Pentacles", DeckMapper.cardFor("Pents10.jpg"))
        assertEquals("King of Swords", DeckMapper.cardFor("swords_king.png")); assertEquals("Page of Wands", DeckMapper.cardFor("Wands14".replace("14", "11") + ".jpg"))
        assertEquals("Queen of Wands", DeckMapper.cardFor("Wands13.jpg")); assertEquals("Five of Swords", DeckMapper.cardFor("five-of-swords.webp"))
        assertEquals("The Last Judgment", DeckMapper.cardFor("20 Judgement.png")); assertEquals("Wheel of Fortune", DeckMapper.cardFor("major_10_wheel_of_fortune.png"))
    }
    @Test fun thothAndGoldenDawnCourts() {
        assertEquals("Justice", DeckMapper.cardFor("VIII Adjustment.jpg")); assertEquals("Strength (Fortitude)", DeckMapper.cardFor("XI Lust.jpg"))
        assertEquals("Page of Pentacles", DeckMapper.cardFor("Princess of Disks.jpg", DeckMapper.Courts.THOTH))
        assertEquals("King of Cups", DeckMapper.cardFor("Prince of Cups.jpg", DeckMapper.Courts.THOTH))
        assertEquals("Knight of Wands", DeckMapper.cardFor("Knight of Wands.jpg", DeckMapper.Courts.THOTH))
        assertEquals("Knight of Wands", DeckMapper.cardFor("the_king_of_wands.jpg", DeckMapper.Courts.GOLDEN_DAWN))   // Book T: mounted King = Waite Knight
        assertEquals("King of Wands", DeckMapper.cardFor("the_prince_of_wands.jpg", DeckMapper.Courts.GOLDEN_DAWN))
        assertEquals("The World", DeckMapper.cardFor("XXI The Universe.jpg")); assertEquals("Temperance", DeckMapper.cardFor("XIV Art.jpg"))
    }
    @Test fun goldenSerpentFileNamesMapCompletely() {
        // The user's Golden Serpent files use King/Queen/Prince/Princess (Book T) and Thoth-style trump names
        val gs = listOf("0_the_fool", "i_the_magus", "ii_the_high_priestess", "iii_the_empress", "iv_the_emperor", "v_the_hierophant", "vi_the_lovers", "vii_the_chariot",
            "viii_strength", "ix_the_hermit", "x_wheel_of_fortune", "xi_justice", "xii_the_hanged_man", "xiii_death", "xiv_temperance", "xv_the_devil", "xvi_the_tower",
            "xvii_the_star", "xviii_the_moon", "xix_the_sun", "xx_the_last_judgement", "xxi_the_world") .map { "$it.jpg" } +
            DeckMapper.SUITS.flatMap { s -> listOf("ace", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten", "princess", "prince", "queen", "king").map { "${it}_of_${s.lowercase()}.jpg" } }
        val r = DeckMapper.map(gs, DeckMapper.Courts.GOLDEN_DAWN)
        assertTrue("missing ${r.missing} dup ${r.duplicates.keys} unmatched ${r.unmatched}", r.complete)
        assertEquals(78, r.mapped.size)
    }
    @Test fun incompleteDeckIsReported() {
        val r = DeckMapper.map(listOf("fool.jpg", "magician.jpg", "notes.txt", "fool_alt.jpg"))
        assertFalse(r.complete); assertEquals(76, r.missing.size); assertTrue("The Fool" in r.duplicates)
    }
    @Test fun zipSafety() {
        assertTrue(DeckMapper.safeEntry("deck/fool.jpg")); assertFalse(DeckMapper.safeEntry("../x/fool.jpg")); assertFalse(DeckMapper.safeEntry("/abs/fool.jpg"))
        assertFalse(DeckMapper.safeEntry("deck/readme.txt")); assertFalse(DeckMapper.safeEntry("a\\..\\b.png"))
    }
    @Test fun fullThothDeckWithAtuNumbersAndSubtitles() {
        val thoth = listOf("The Fool", "The Magus", "The Priestess", "The Empress", "The Emperor", "The Hierophant", "The Lovers", "The Chariot", "Adjustment", "The Hermit",
            "Fortune", "Lust", "The Hanged Man", "Death", "Art", "The Devil", "The Tower", "The Star", "The Moon", "The Sun", "The Aeon", "The Universe")
        val files = thoth.mapIndexed { i, n -> "Atu $i $n.png" } + listOf("Wands", "Cups", "Swords", "Disks").flatMap { s ->
            listOf("Ace of $s.png") + listOf("Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten").map { "$it of $s - Strength.png" } +
            listOf("Princess of $s.png", "Prince of $s.png", "Queen of $s.png", "Knight of $s.png") }
        assertEquals(DeckMapper.Courts.THOTH, DeckMapper.guessCourts(files))
        val r = DeckMapper.map(files, DeckMapper.guessCourts(files))
        assertTrue("missing ${r.missing} unmatched ${r.unmatched} dup ${r.duplicates.keys}", r.complete)
        assertEquals("Atu 8 Adjustment.png", r.mapped["Justice"]); assertEquals("Atu 11 Lust.png", r.mapped["Strength (Fortitude)"])
        assertEquals("Nine of Wands - Strength.png", r.mapped["Nine of Wands"])          // a Thoth subtitle never becomes a trump
    }
    @Test fun numberedDeckAndCourtGuess() {
        val files = (0..21).map { "major_%02d.jpg".format(it) } + listOf("wands", "cups", "swords", "coins").flatMap { s -> (1..10).map { "${s}_%02d.jpg".format(it) } + listOf("page", "knight", "queen", "king").map { "${s}_$it.jpg" } }
        assertEquals(DeckMapper.Courts.WAITE, DeckMapper.guessCourts(files))
        val r = DeckMapper.map(files); assertTrue("missing ${r.missing}", r.complete); assertEquals("major_08.jpg", r.mapped["Strength (Fortitude)"])
        assertEquals(DeckMapper.Courts.GOLDEN_DAWN, DeckMapper.guessCourts(listOf("King of Wands.jpg", "Prince of Wands.jpg", "Princess of Wands.jpg")))
        assertNull(DeckMapper.cardFor("IMG_0042.jpg")); assertNull(DeckMapper.cardFor("back.jpg"))
    }
}
