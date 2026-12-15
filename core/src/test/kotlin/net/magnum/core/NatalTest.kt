package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime
import kotlin.math.abs
class NatalTest {
    // Swiss Ephemeris reference longitudes for the birth moment (astro/chart.json)
    private val ref = mapOf("Sun" to 306.3870042611461, "Moon" to 113.83699492780786, "Mercury" to 321.1518641699518, "Venus" to 308.6602082412108,
        "Mars" to 298.7622939219197, "Jupiter" to 223.00522792764755, "Saturn" to 329.721497743151, "Uranus" to 293.08753904811107,
        "Neptune" to 291.4244273958614, "Pluto" to 237.73637052554744)
    @Test fun natalPositionsMatchSwissEphemerisWithinOneArcminute() {
        val pos = Natal.positions(AstroEngine())
        ref.forEach { (p, l) -> val d = abs(pos.getValue(p) - l); println("%-8s %.5f  diff %.2f arcsec".format(p, pos.getValue(p), d * 3600)); assertTrue("$p off by ${d * 60} arcmin", d < 1.0 / 60) }
    }
    @Test fun transitsAreWithinOrbAndSorted() {
        val eng = AstroEngine(); val tr = Natal.transits(eng, ZonedDateTime.of(2026, 11, 22, 9, 30, 0, 0, HOME.zone))
        assertTrue(tr.isNotEmpty()); assertTrue(tr.all { it.orb <= 3.0 }); assertEquals(tr.sortedBy { it.orb }, tr)
        tr.take(6).forEach { println("${it.transiting} ${it.aspect} natal ${it.natal} orb %.2f ${if (it.applying) "applying" else "separating"}".format(it.orb)) }
        assertEquals("5°01′ Pisces", Natal.format(Natal.ASC))
    }
}

class NatalAspectTest {
    @Test fun natalAspects() {
        val a = Natal.natalAspects(Natal.positions(AstroEngine()))
        // Uranus 23°05' Capricorn and Neptune 21°25' Capricorn: conjunct, 1.7 deg
        assertTrue(a.any { setOf(it.a, it.b) == setOf("Uranus", "Neptune") && it.name == "conjunct" && it.orb in 1.5..1.9 })
        assertTrue(a.all { it.orb <= 6.0 }); assertTrue(a.none { it.a == it.b })
        a.take(8).forEach { println("${it.a} ${it.name} ${it.b} %.2f".format(it.orb)) }
    }
}
