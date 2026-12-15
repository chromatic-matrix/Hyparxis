package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class LangTest {
    @Test fun hebrewGematria() {
        assertEquals(26, Lang.gematria("יהוה"))
        assertEquals(45, Lang.gematria("אגיאל")); assertEquals(2080, Lang.gematria("תפתרתרת")); assertEquals(666, Lang.gematria("סורת"))
        assertEquals(91, Lang.gematria("אמן")); assertEquals(741, Lang.gematria("אמן", Lang.Method.GADOL))
        assertEquals(10 + 5 + 6 + 5, Lang.gematria("יהוה", Lang.Method.ORDINAL)); assertEquals(22, Lang.gematria("ת", Lang.Method.ORDINAL))
        assertEquals(1 + 3 + 1 + 1 + 3, Lang.gematria("אגיאל", Lang.Method.KATAN))
        assertEquals(22, Lang.HEBREW.size); assertEquals(1495, Lang.HEBREW.sumOf { it.value })
    }
    @Test fun allSevenPlanetaryNamesMatchAgrippasNumbers() {
        val n = mapOf("זזאל" to 45, "יהפיאל" to 136, "הסמאל" to 136, "גראפיאל" to 325, "ברצבאל" to 325, "נכיאל" to 111, "הגיאל" to 49, "קדמאל" to 175, "טיריאל" to 260, "חשמודאי" to 369)
        for ((w, v) in n) assertEquals(w, v, Lang.gematria(w))
    }
    @Test fun transliteration() {
        assertEquals("AGYAL", Lang.hebToLatin("אגיאל"))
        assertEquals("אמן", Lang.latinToHebrew("Amen"))
        assertEquals("שלום", Lang.latinToHebrew("Shalom"))
        assertEquals("ם", Lang.finals("מ")); assertEquals("שלום", Lang.finals("שלומ")); assertEquals("מים", Lang.finals("םימ"))
    }
    @Test fun greekIsopsephy() {
        assertEquals(365, Lang.isopsephy("ΑΒΡΑΣΑΞ")); assertEquals(365, Lang.isopsephy("Μειθρας"))
        assertEquals(365, Lang.isopsephy(Lang.latinToGreek("Abrasax")))
        assertEquals(888, Lang.isopsephy("Ἰησοῦς"))
        assertEquals("αβρασαξ", Lang.latinToGreek("Abrasax"))
    }
    @Test fun englishAndEnochian() {
        assertEquals(1 + 2 + 3, Lang.englishOrdinal("abc")); assertEquals(21, Lang.ENOCHIAN.size)
        assertEquals(listOf("Un", "Pa"), Lang.enochianNames("ab").map { it.second })
    }
    @Test fun uniliteralsAreDistinctAndInBlock() {
        assertEquals(25, Lang.UNILITERALS.size); assertEquals(25, Lang.UNILITERALS.map { it.codePoint }.toSet().size)
        assertTrue(Lang.UNILITERALS.all { it.codePoint in 0x13000..0x1342F })
        assertEquals(listOf("ꜣ", "m", "n"), Lang.englishToUniliterals("Amen").let { l -> listOf(l[0].translit, l[1].translit, l[3].translit) })
    }
}
