package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
class KameaTest {
    private val saturn = Kamea.parse("4 9 2 / 3 5 7 / 8 1 6")
    @Test fun regardieWorkedExamples() {
        // Zazel on Saturn: Zayin 7, Aleph 1, Zayin 7, Lamed 30 -> 3 (Regardie p. 31-32)
        val v = listOf("Zayin", "Aleph", "Zayin", "Lamed").map { n -> Kamea.HEBREW.first { it.name == n }.value }
        val t = Kamea.trace(v, saturn); assertEquals(listOf(7, 1, 7, 3), t.numbers); assertTrue(t.skipped.isEmpty())
        assertEquals(listOf(1 to 2, 2 to 1, 1 to 2, 1 to 0), t.cells)
        // Bartzabel on Mars: Beth 2, Resh 200 -> 2, Tzaddi 90 -> 9, Beth 2, Aleph 1, Lamed 30 -> 3 (p. 32)
        val b = listOf("Beth", "Resh", "Tzaddi", "Beth", "Aleph", "Lamed").map { n -> Kamea.HEBREW.first { it.name == n }.value }
        assertEquals(listOf(2, 2, 9, 2, 1, 3), b.map { Kamea.reduce(it, 25) })          // full reduction, as his example
        assertEquals(20, Kamea.reduce(200, 25, full = false))                            // his step text: Resh 20 on Mars
        assertEquals(2, Kamea.reduce(200, 9, full = false)); assertEquals(10, Kamea.reduce(10, 16, full = false)); assertEquals(1, Kamea.reduce(10, 16))
        assertEquals(1, Kamea.western('A')); assertEquals(9, Kamea.western('I')); assertEquals(1, Kamea.western('J')); assertEquals(8, Kamea.western('Z'))
    }
}
