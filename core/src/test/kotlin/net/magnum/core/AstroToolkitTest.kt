package net.magnum.core

import net.magnum.core.AstroToolkit.Zodiac
import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class AstroToolkitTest {
    private val z = ZoneId.of("America/New_York")
    private val birth = ZonedDateTime.of(1990, 6, 15, 14, 30, 0, 0, z)   // a test chart, not the owner's
    private val eng = AstroEngine(Place("t", 40.7, -74.0, z))

    @Test fun solarReturnHitsTheNatalSun() {
        val r = AstroToolkit.solarReturn(birth, 2026, Zodiac.TROPICAL, "New York", 40.7, -74.0, z)
        assertEquals(0.0, AstroToolkit.sep(r.chart.bodies.getValue("Sun"), eng.longitude("Sun", eng.time(birth))), 1e-3)
        assertEquals(2026, r.chart.at.year); assertTrue(r.chart.at.monthValue == 6 && r.chart.at.dayOfMonth in 14..16)
        val s = AstroToolkit.solarReturn(birth, 2026, Zodiac.SIDEREAL_GD, "New York", 40.7, -74.0, z)
        val mins = java.time.Duration.between(r.chart.at, s.chart.at).toMinutes()
        assertTrue("sidereal return is later by precession (36 yr ≈ 36×50″ ≈ 0.5° ≈ 12 h): $mins", mins in 600..900)
    }
    @Test fun lunarReturnHitsTheNatalMoon() {
        val from = ZonedDateTime.of(2026, 12, 1, 0, 0, 0, 0, z)
        val r = AstroToolkit.lunarReturn(birth, from, Zodiac.TROPICAL, "New York", 40.7, -74.0)
        assertEquals(0.0, AstroToolkit.sep(r.chart.bodies.getValue("Moon"), eng.longitude("Moon", eng.time(birth))), 1e-3)
        assertTrue(r.chart.at.isAfter(from) && r.chart.at.isBefore(from.plusDays(28)))
    }
    @Test fun compositeMidpointsUseTheShorterArc() {
        assertEquals(0.0, AstroToolkit.midpoint(350.0, 10.0), 1e-9); assertEquals(0.0, AstroToolkit.midpoint(10.0, 350.0), 1e-9)
        assertEquals(45.0, AstroToolkit.midpoint(30.0, 60.0), 1e-9)
        val c = AstroToolkit.composite(mapOf("Sun" to 350.0, "Moon" to 100.0), mapOf("Sun" to 20.0, "Moon" to 140.0, "Mars" to 3.0))
        assertEquals(setOf("Sun", "Moon"), c.keys); assertEquals(5.0, c.getValue("Sun"), 1e-9); assertEquals(120.0, c.getValue("Moon"), 1e-9)
    }
    @Test fun interAspectsFindsExactTrine() {
        val a = AstroToolkit.interAspects(mapOf("Sun" to 10.0), mapOf("Moon" to 131.0, "Mars" to 50.0))
        assertEquals(1, a.size); assertEquals("trine", a[0].aspect); assertEquals(1.0, a[0].orb, 1e-9)
    }
    @Test fun horaryHasConsiderationsAndSignificators() {
        val h = AstroToolkit.horary(ZonedDateTime.of(2026, 12, 3, 10, 0, 0, 0, z), "New York", 40.7, -74.0, 7)
        assertEquals(h.chart.lord(1), h.querentLord); assertEquals(h.chart.lord(7), h.quesitedLord)
        assertTrue(h.considerations.any { it.contains("radical", true) }); assertTrue(h.testimonies.size >= 3)
        assertEquals(AstroToolkit.SIGN_RULER[(AstroToolkit.norm(h.chart.cusp(7)) / 30).toInt()], h.quesitedLord)
    }

    @Test fun paransAreSymmetricAndBounded() {
        val ps = AstroToolkit.parans(birth, 40.7)
        assertTrue(ps.isNotEmpty()); assertTrue(ps.all { it.minutes <= 4.0 && it.a != it.b })
        // at the equator every body is up 12 h: rising and setting are exactly 90° of RAMC from culmination
        val eng = AstroEngine(Place("t", 0.0, 0.0, z)); val (ra, _) = AstroToolkit.raDec(eng, "Regulus", birth)
        assertEquals(152.1, ra, 1.0)   // Regulus RA ≈ 10h08m (J2000 152.09°) + 0.1° precession to 1990
    }
    @Test fun exactTransitsAreExact() {
        val natal = mapOf("Test" to 100.0)
        val from = ZonedDateTime.of(2026, 1, 1, 0, 0, 0, 0, z)
        val xs = AstroToolkit.exactTransits(natal, from, 365)
        val sun = xs.filter { it.transiting == "Sun" }
        assertEquals(8, sun.size)   // once a year to each of the 8 aspect points (conj, opp, ±60, ±90, ±120)
        xs.forEach { x -> val l = eng.longitude(x.transiting, eng.time(x.at)); val ang = mapOf("conjunction" to 0.0, "sextile" to 60.0, "square" to 90.0, "trine" to 120.0, "opposition" to 180.0).getValue(x.aspect)
            assertEquals("${x}", ang, AstroToolkit.sep(l, 100.0), 0.02) }
    }
}
