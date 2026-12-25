package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
class StoneCastTest {
    private fun f(at: Double, r: Double = .5) = StoneCast.Fall("x", r, at)
    @Test fun houses() { assertEquals(listOf(1), StoneCast.houses(f(255.0))); assertEquals(listOf(4), StoneCast.houses(f(165.0))); assertEquals(listOf(7), StoneCast.houses(f(75.0))); assertEquals(listOf(10), StoneCast.houses(f(345.0))); assertEquals(listOf(12), StoneCast.houses(f(285.0))); assertEquals(listOf(12, 1), StoneCast.houses(f(270.0))) }
    @Test fun year() { val t = LocalDate.of(2026, 6, 21); assertEquals(LocalDate.of(2026, 6, 21), StoneCast.date(f(180.0), t)); assertEquals(LocalDate.of(2026, 12, 21), StoneCast.date(f(0.0), t)); assertEquals(LocalDate.of(2027, 3, 20), StoneCast.date(f(90.0), t)); val w = StoneCast.date(f(213.0), t); assertTrue("$w", w.isAfter(LocalDate.of(2026, 6, 21)) && w.isBefore(LocalDate.of(2026, 8, 1)))
        for (a in 0 until 360) assertFalse(StoneCast.date(f(a.toDouble()), t).isBefore(t)); for (a in 0 until 360) assertTrue(StoneCast.date(f(a.toDouble()), t).isBefore(t.plusDays(367))) }
    @Test fun answers() { val me = StoneCast.Fall("me", 0.0, 0.0); assertTrue(StoneCast.yesNo(me, f(10.0, .2), f(90.0, .9)).startsWith("Yes")); assertTrue(StoneCast.yesNo(me, f(10.0, .9), f(90.0, .5)).startsWith("No")); assertTrue(StoneCast.yesNo(me, f(10.0, .5), f(90.0, .52)).startsWith("Undecided")) 
        val c = (0 until 400).flatMap { StoneCast.cast(List(8) { "s$it" }, java.util.Random(it.toLong())) }; val out = c.count { StoneCast.off(it) } / c.size.toDouble(); assertTrue("$out", out in .02..0.12) }
}
