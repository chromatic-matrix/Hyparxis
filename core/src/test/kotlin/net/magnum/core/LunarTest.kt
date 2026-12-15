package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.ZonedDateTime
class LunarTest {
    @Test fun monthIsConsistent() {
        val eng = AstroEngine(); val from = ZonedDateTime.of(2026, 11, 22, 9, 0, 0, 0, HOME.zone)
        val mo = Lunar.month(eng, from, 30)
        assertTrue(mo.phases.size in 4..5); assertTrue(mo.phases.zipWithNext().all { (a, b) -> a.first.isBefore(b.first) })
        assertTrue("about 13 signs in 30 days, got ${mo.signs.size}", mo.signs.size in 11..14)
        mo.signs.zipWithNext().forEach { (a, b) -> assertEquals(SIGNS[(SIGNS.indexOf(a.sign) + 1) % 12], b.sign); assertEquals(a.void.end, b.enter) }
        mo.signs.forEach { assertFalse(it.void.start.isAfter(it.void.end)) }
        val ics = Lunar.ics(eng, mo); assertEquals(ics, Lunar.ics(eng, mo))
        File(System.getProperty("daily.out") ?: "build/daily").apply { mkdirs() }.let { File(it, "lunar_month_2026-11-22.ics").writeText(ics) }
        mo.phases.forEach { println("${it.second} ${it.first}") }
    }
    @Test fun eightLunationPhases() {
        org.junit.Assert.assertEquals("New Moon", lunationPhase(10.0)); org.junit.Assert.assertEquals("Crescent", lunationPhase(45.0))
        org.junit.Assert.assertEquals("Full Moon", lunationPhase(200.0)); org.junit.Assert.assertEquals("Balsamic", lunationPhase(359.9))
        org.junit.Assert.assertEquals("New Moon", lunationPhase(-1.0 + 1.0))
    }
}
