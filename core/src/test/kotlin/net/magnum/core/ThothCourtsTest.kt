package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ThothCourtsTest {
    @Test fun spans() {
        assertEquals("Queen of Wands", ThothCourts.forLongitude(5.0).first)        // 5° Aries: Pisces 20° – Aries 20°
        assertEquals("Prince of Disks", ThothCourts.forLongitude(20.0).first)      // from the 21st degree of Aries
        assertEquals("Prince of Disks", ThothCourts.forLongitude(49.99).first)
        assertEquals("Knight of Wands", ThothCourts.forLongitude(255.0).first)     // 15° Sagittarius
        assertEquals("Queen of Wands", ThothCourts.forLongitude(355.0).first)
        assertEquals("King of Swords", ThothCourts.forLongitude(300.0).second)     // Prince of Swords = Waite King
    }
}
