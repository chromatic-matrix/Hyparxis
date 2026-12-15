package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
class PentagramTest {
    private val edges = setOf(setOf("Spirit", "Earth"), setOf("Spirit", "Fire"), setOf("Air", "Water"), setOf("Air", "Fire"), setOf("Water", "Earth"))
    @Test fun regardieRules() {
        for (el in listOf("Earth", "Fire", "Air", "Water")) for (inv in listOf(true, false)) {
            val p = Pentagram.path(el, inv)
            assertEquals(6, p.size); assertEquals(p.first(), p.last()); assertEquals(5, p.dropLast(1).toSet().size)
            p.zipWithNext().forEach { (a, b) -> assertTrue("$a-$b is a line of the star", setOf(a, b) in edges) }
            if (inv) assertEquals("invoke towards the element", el, p[1]) else assertEquals("banish from the element", el, p[0])
        }
        assertEquals(listOf("Spirit", "Earth"), Pentagram.path("Earth", true).take(2))      // p.494: descends from spirit to earth
        assertEquals("Spirit", Pentagram.path("Fire", true)[0]); assertEquals("Water", Pentagram.path("Air", true)[0]); assertEquals("Air", Pentagram.path("Water", true)[0])
        assertEquals(Pentagram.path("Water", true), Pentagram.path("Air", false))           // a known consequence of the rules
    }
    @Test fun spiritPentagramsFollowThePlate() {
        assertEquals(listOf("Fire", "Air"), Pentagram.spirit(active = true, invoking = true).take(2)); assertEquals(listOf("Air", "Fire"), Pentagram.spirit(true, false).take(2))
        assertEquals(listOf("Earth", "Water"), Pentagram.spirit(false, true).take(2)); assertEquals(listOf("Water", "Earth"), Pentagram.spirit(false, false).take(2))
        for (a in listOf(true, false)) for (inv in listOf(true, false)) { val p = Pentagram.spirit(a, inv)
            assertEquals(6, p.size); assertEquals(p.first(), p.last()); p.zipWithNext().forEach { (x, y) -> assertTrue(setOf(x, y) in edges) } }
        assertTrue(Pentagram.spiritIsActive("Fire")); assertTrue(Pentagram.spiritIsActive("Air")); assertTrue(!Pentagram.spiritIsActive("Water")); assertTrue(!Pentagram.spiritIsActive("Earth"))
    }
}
