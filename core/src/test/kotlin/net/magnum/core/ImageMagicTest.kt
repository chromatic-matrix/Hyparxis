package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ImageMagicTest {
    private val z = ZoneId.of("America/New_York"); private val p = Place("NY", 40.7, -74.0, z)
    private val from = ZonedDateTime.of(2026, 12, 6, 12, 0, 0, 0, z)
    @Test fun signsAsInThabit() { assertTrue(ImageMagic.commanding(4)); assertFalse(ImageMagic.commanding(9)); assertFalse(ImageMagic.shortAscension(6)) }   // Leo commanding, Capricorn obeying, Libra long
    @Test fun perfectNatureIsTheMoonInTheFirstDegreeOfAries() {
        val w = ImageMagic.perfectNature(from, 2); assertEquals(2, w.size)
        val eng = AstroEngine(p)
        w.forEach { (a, b) -> val m1 = eng.longitude("Moon", eng.time(a)); val m2 = eng.longitude("Moon", eng.time(b))
            assertEquals(1.0 / 60, m1, 0.01); assertEquals(59.0 / 60, m2, 0.01); assertTrue(java.time.Duration.between(a, b).toMinutes() in 90L..150L) }
        val gap = java.time.Duration.between(w[0].first, w[1].first).toHours() / 24.0; assertEquals(27.3, gap, 0.5)      // the tropical month
    }
    @Test fun nextRisingIsTheSignChange() {
        val eng = AstroEngine(p); val r = ImageMagic.nextRisings(6, from, p, 2)                                   // Libra rising
        assertEquals(2, r.size); r.forEach { t -> assertEquals(6, ImageMagic.sign(Angles.ascMc(eng, t, p.lat, p.lon).first)); assertEquals(5, ImageMagic.sign(Angles.ascMc(eng, t.minusMinutes(1), p.lat, p.lon).first)) }
        assertEquals(24.0, java.time.Duration.between(r[0], r[1]).toMinutes() / 60.0, 0.2)                          // once a sidereal day
    }
    @Test fun moldWindowsSatisfyTheirRule() {
        val eng = AstroEngine(p); val w = ImageMagic.moldWindows(from, p, 30)
        assertNotNull(w["Chest"]); w.forEach { (part, win) -> win?.let { assertTrue(part, ImageMagic.partHolds(part, eng, it.first)) } }
    }
}
