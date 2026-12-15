package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Test

class TarotLayerTest {
    private fun alt(card: String, gs: String) = TarotAlt(card, "tarot/gs/$card.webp", gs, "", 1, "", "", "m", "", "", "", "", "", "")
    private val alts = mapOf(
        "Knight of Wands" to alt("Knight of Wands", "King of Wands"),
        "King of Wands" to alt("King of Wands", "Prince of Wands"),
        "Page of Wands" to alt("Page of Wands", "Princess of Wands"),
        "The Fool" to alt("The Fool", "0 The Fool"))

    @Test fun bookTMappingIsDefault() {
        assertEquals("King of Wands", gsFor("Knight of Wands", alts, false)!!.gsName)
        assertEquals("Prince of Wands", gsFor("King of Wands", alts, false)!!.gsName)
    }
    @Test fun byNameMapping() {
        assertEquals("King of Wands", gsFor("King of Wands", alts, true)!!.gsName)
        assertEquals("Prince of Wands", gsFor("Knight of Wands", alts, true)!!.gsName)
        assertEquals("Princess of Wands", gsFor("Page of Wands", alts, true)!!.gsName)
        assertEquals("0 The Fool", gsFor("The Fool", alts, true)!!.gsName)
    }
}
