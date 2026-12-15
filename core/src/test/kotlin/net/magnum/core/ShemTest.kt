package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Test

class ShemTest {
    @Test fun goldenDawnCountStartsAtLeo() {
        assertEquals(1, Shem.gd(120.0)); assertEquals(1, Shem.gd(124.99)); assertEquals(2, Shem.gd(125.0))
        assertEquals(72, Shem.gd(119.99)); assertEquals(49, Shem.gd(0.0))   // 0° Aries = 240° after 0° Leo = quinance 49
    }
    @Test fun skinnerCountStartsAtAries() { assertEquals(1, Shem.fromAries(0.0)); assertEquals(72, Shem.fromAries(359.9)); assertEquals(25, Shem.fromAries(120.0)) }
    @Test fun decans() { assertEquals(0, Shem.decan(9.9)); assertEquals(35, Shem.decan(359.0)) }
    @Test fun goeticSpiritsByDecanBothCounts() {
        assertEquals(1, Shem.goeticByDecan(2.0, false)); assertEquals(37, Shem.goeticByDecan(7.0, false)); assertEquals(2, Shem.goeticByDecan(12.0, false))
        assertEquals(72, Shem.goeticByDecan(359.0, false)); assertEquals(36, Shem.goeticByDecan(352.0, false))
        assertEquals(1, Shem.goeticByDecan(121.0, true)); assertEquals(13, Shem.goeticByDecan(121.0, false))      // 1 Leo: Bael (GD) or Beleth (from Aries)
        assertEquals((1..72).toSet(), (0 until 72).map { Shem.goeticByDecan(it * 5 + 2.5, false) }.toSet())
    }
}
