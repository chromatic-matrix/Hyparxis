package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime
import kotlin.math.abs

/** Against the Swiss Ephemeris 2.10.03 (pyswisseph: MEAN_APOG, OSCU_APOG) at 0h UT on 1 January. */
class LilithTest {
    private val eng = AstroEngine()
    private fun arc(a: Double, b: Double) = abs(((a - b + 540) % 360) - 180)
    private fun t(y: Int) = eng.time(ZonedDateTime.of(y, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC))
    @Test fun meanAgreesWithSwissEphemeris() {
        mapOf(1990 to 216.40798511634853, 2000 to 263.4086695116393, 2026 to 241.25473352594668).forEach { (y, sw) -> assertTrue("$y ${Lilith.mean(t(y))}", arc(Lilith.mean(t(y)), sw) < 0.25) }      // Meeus's mean apogee vs the Swiss Ephemeris's corrected mean apogee: they differ by up to about 0.2 deg by design
    }
    @Test fun osculatingAgreesWithSwissEphemeris() {
        mapOf(1990 to 227.3514089993894, 2000 to 252.21259333856906, 2026 to 262.04489274868274).forEach { (y, sw) -> assertTrue("$y ${Lilith.osculating(t(y))} vs $sw", arc(Lilith.osculating(t(y)), sw) < 1.0) }
    }
}
