package net.magnum.core

import net.magnum.core.LangTools.Temurah
import org.junit.Assert.*
import org.junit.Test

class LangToolsTest {
    @Test fun atbashOfSheshachIsBabel() = assertEquals("בבל", LangTools.temurah("ששך", Temurah.ATBASH))   // Jeremiah 25:26, the classic example
    @Test fun albamAndAvgadTables() {
        assertEquals('ל', LangTools.exchange('א', Temurah.ALBAM)); assertEquals('ת', LangTools.exchange('כ', Temurah.ALBAM)); assertEquals('א', LangTools.exchange('ל', Temurah.ALBAM))
        assertEquals('ב', LangTools.exchange('א', Temurah.AVGAD)); assertEquals('א', LangTools.exchange('ת', Temurah.AVGAD)); assertEquals('ת', LangTools.exchange('א', Temurah.AVGAD_BACK))
        // AtBash and AlBam are their own inverses; AvGad reversed undoes AvGad
        val w = "יהוה אדני"; Temurah.values().forEach { t -> if (t == Temurah.ATBASH || t == Temurah.ALBAM) assertEquals(w, LangTools.temurah(LangTools.temurah(w, t), t)) }
        assertEquals(w, LangTools.temurah(LangTools.temurah(w, Temurah.AVGAD), Temurah.AVGAD_BACK))
        assertEquals("בבל", LangTools.temurah("ששך", Temurah.ATBASH))
    }
    @Test fun notariqonMakesAgla() = assertEquals("אגלא", LangTools.notariqon("אתה גבור לעולם אדני"))
    @Test fun formulaShowsEveryLetter() {
        assertEquals("א 1 + ג 3 + ל 30 + א 1 = 35", LangTools.formula("אגלא"))
        assertEquals("ם 600 = 600", LangTools.formula("ם", Lang.Method.GADOL))
        assertEquals("ι 10 + η 8 + σ 200 + ο 70 + υ 400 + ς 200 = 888", LangTools.greekFormula("Ἰησοῦς").lowercase())
    }
    @Test fun ownScheme() {
        val s = LangTools.parseScheme("Mine", "A=1 B=2\nC: 3, Z=26")
        assertEquals(mapOf('A' to 1, 'B' to 2, 'C' to 3, 'Z' to 26), s.values); assertEquals(32, s.value("abcz!")); assertEquals("A 1 + Z 26 = 27", s.formula("az"))
        assertEquals(s, LangTools.parseScheme("Mine", s.text()))
    }
    @Test fun rootsPointsCompare() {
        assertTrue(LangTools.hasRoot("משמרת", "שמר")); assertFalse(LangTools.hasRoot("מרש", "שמר")); assertTrue(LangTools.hasRoot("מלך", "מלכ"))
        val pointed = "שָׁלוֹם"; assertEquals("שלום", LangTools.stripPoints(pointed)); assertEquals(3, LangTools.points(pointed).size)
        val c = LangTools.compare("אחד", "אהבה"); assertEquals(listOf(Lang.Method.STANDARD, Lang.Method.GADOL), c.equalBy.take(2)); assertEquals("א", c.sharedLetters)   // both 13
    }
}
