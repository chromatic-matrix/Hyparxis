package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime
class ElectionsTest {
    @Test fun jupiterElectionsAreJupiterHoursAndNeverVoidAtTop() {
        val eng = AstroEngine(); val from = ZonedDateTime.of(2026, 11, 23, 0, 0, 0, 0, HOME.zone)
        val r = Elections.find(eng, "Jupiter", true, from, 14)
        assertTrue(r.isNotEmpty()); assertTrue(r.all { it.hour.ruler == "Jupiter" })
        assertTrue(r.first().cautions.none { it.contains("void") })
        r.take(3).forEach { println("${it.hour.start} ${it.score} ${it.reasons} ${it.cautions}") }
    }
}

class ElectionFactorsTest {
    @Test fun viaCombustaAndRaysBoundaries() {
        assertTrue(Elections.viaCombusta(188.0)); assertTrue(Elections.viaCombusta(212.9)); assertFalse(Elections.viaCombusta(213.0)); assertFalse(Elections.viaCombusta(187.9))
    }
    @Test fun factorsSumToScoreAndKeysAreKnown() {
        val eng = AstroEngine(); val from = ZonedDateTime.of(2026, 11, 23, 0, 0, 0, 0, HOME.zone)
        val known = setOf("HOUR", "DAY", "PHASE", "VOID", "MOON_RAYS", "VIA_COMBUSTA", "MOON_DIGNITY", "PLANET_DIGNITY", "RETRO", "PLANET_BEAMS", "SECT", "FREE")
        for (p in CHALDEAN) for (drawing in listOf(true, false)) for (e in Elections.find(eng, p, drawing, from, 7)) {
            assertEquals(e.score, e.factors.sumOf { it.points }); assertTrue(e.factors.all { it.key in known })
            if (e.hour.ruler in setOf("Sun", "Jupiter", "Saturn")) assertEquals(e.hour.isDay, e.factors.any { it.key == "SECT" })
        }
    }
    @Test fun thursdayNightHourAfterMidnightIsNotJupitersDay() {
        // Thursday 26 Nov 2026 1-5 AM is still Wednesday's planetary night (Mercury's day)
        val eng = AstroEngine(); val hrs = eng.planetaryHours(java.time.LocalDate.of(2026, 11, 25))
        val late = hrs.filter { !it.isDay && it.start.toLocalDate() == java.time.LocalDate.of(2026, 11, 26) && it.ruler == "Jupiter" }
        late.forEach { h -> assertFalse(Elections.score(eng, "Jupiter", true, h, h.start.plusMinutes(10)).factors.any { it.key == "DAY" }) }
    }
}

class ElectionSpeedAndMoonTextTest {
    @Test fun cachedVoidWindowsGiveTheSameAnswers() {
        val eng = AstroEngine(); val from = ZonedDateTime.of(2026, 11, 23, 0, 0, 0, 0, HOME.zone)
        val t0 = System.nanoTime(); val fast = Elections.find(eng, "Venus", true, from, 14); val ms = (System.nanoTime() - t0) / 1_000_000
        val slow = eng.planetaryHours(from.toLocalDate()).filter { it.ruler == "Venus" && it.start.isAfter(from) }
            .map { h -> Elections.score(eng, "Venus", true, h, h.start.plusMinutes(java.time.Duration.between(h.start, h.end).toMinutes() / 2)) }
        slow.forEach { s -> fast.firstOrNull { it.hour.start == s.hour.start }?.let { assertEquals(s.factors, it.factors) } }
        val cache = Elections.VoidCache(eng)
        (0 until 14 * 24).forEach { cache.at(from.plusHours(it.toLong())) }
        assertTrue("one void search per Moon sign, got ${cache.searches}", cache.searches in 5..8)
        println("14-day Venus search: $ms ms")
    }
    @Test fun moonSubtitleNeverThrows() {
        val eng = AstroEngine(); var z = ZonedDateTime.of(2026, 11, 1, 0, 0, 0, 0, HOME.zone)
        repeat(60) { val m = eng.moon(z); val s = WidgetText.moonSubtitle(m); assertTrue(s.contains("% lit")); z = z.plusHours(12) }
    }
}
