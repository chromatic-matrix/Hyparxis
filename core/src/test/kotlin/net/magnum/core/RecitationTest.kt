package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class RecitationTest {
    @Test fun roundTripAndSittings() {
        val i = Recitation.Item(7, "Ayat al-Kursi", "Q 2:255", 7, Recitation.When.BOTH, "Majmu'at al-Awrad p. 12")
        assertEquals(i, Recitation.from(Recitation.json(i))); assertEquals(2, Recitation.sittings(i))
        assertEquals(1, Recitation.sittings(i.copy(`when` = Recitation.When.MORNING)))
        assertEquals(1, Recitation.from(Recitation.json(i).put("count", 0)).count)
    }
}

class RuleOfNameTest {
    @org.junit.Test fun sevens() {
        org.junit.Assert.assertEquals("Sun", Arabic.planetOfName(8)); org.junit.Assert.assertEquals("Saturn", Arabic.planetOfName(14))
        org.junit.Assert.assertEquals(308, Arabic.abjad("رزاق"))      // Razzāq without the article = 308, as the litany book counts it
        org.junit.Assert.assertEquals("Jupiter" to "favourable", Arabic.compatibility(1, 2))
    }
}
