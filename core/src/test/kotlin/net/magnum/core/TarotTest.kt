package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
class TarotTest {
    @Test fun decanNames() {
        assertEquals("Eight of Wands", Tarot.fromDecan("8 of Wands: Swiftness"))
        assertEquals("Ten of Pentacles", Tarot.fromDecan("10 of Disks: Wealth"))
        assertEquals("Two of Cups", Tarot.fromDecan("2 of Cups: Love"))
        assertNull(Tarot.fromDecan("The Tower"))
    }
    @Test fun dealHasNoRepeats() {
        val deck = (1..78).map { "c$it" }
        repeat(50) { val d = Tarot.deal(deck, 10); assertEquals(10, d.map { it.card }.toSet().size) }
        assertEquals(78, Tarot.deal(deck, 78).map { it.card }.toSet().size)
    }
}
