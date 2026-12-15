package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class RoseCrossTest {
    @Test fun allTwentyTwoPetalsArePlaced() {
        assertEquals(22, RoseCross.SPOTS.size); assertEquals(Kamea.HEBREW.map { it.name }.toSet(), RoseCross.SPOTS.keys)
        assertEquals(-1.0, RoseCross.SPOTS.getValue("Heh").y, 1e-9); assertEquals(1.0, RoseCross.SPOTS.getValue("Lamed").y, 1e-9)     // Aries top, Libra bottom
        assertEquals(0.66, RoseCross.SPOTS.getValue("Daleth").y, 1e-9)                                                                       // Daleth over Libra
        assertEquals(-0.33, RoseCross.SPOTS.getValue("Aleph").y, 1e-9)                                                                       // air petal under the air arm
    }
    /** The book's example, Metatron (MTTRVN): start circle, a wave for the doubled Teth, an end bar. */
    @Test fun metatron() {
        val s = RoseCross.sigil(listOf("Mem", "Teth", "Teth", "Resh", "Vav", "Nun"))
        assertEquals("start circle", s.marks.first().kind); assertEquals("end bar", s.marks.last().kind)
        assertTrue(s.marks.any { it.kind.startsWith("wave") && it.letter == "Teth" }); assertEquals(6, s.path.size)
    }
}
