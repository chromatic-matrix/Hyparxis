package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneOffset
import java.time.ZonedDateTime

class BehenianTest {
    private val algol2021 = 56 + 27 / 60.0
    @Test fun epochIsUnchanged() {
        assertEquals(algol2021, Behenian.longitude(algol2021, ZonedDateTime.of(2021, 3, 15, 0, 0, 0, 0, ZoneOffset.UTC)), 0.01)
    }
    @Test fun precessionMovesAboutOneDegreeIn72Years() {
        val a = Behenian.longitude(algol2021, ZonedDateTime.of(2021, 3, 15, 0, 0, 0, 0, ZoneOffset.UTC))
        val b = Behenian.longitude(algol2021, ZonedDateTime.of(2093, 3, 15, 0, 0, 0, 0, ZoneOffset.UTC))
        assertEquals(1.0, b - a, 0.01)
    }
    @Test fun arcWraps() { assertEquals(2.0, Behenian.arc(359.0, 1.0), 1e-9); assertEquals(-2.0, Behenian.arc(1.0, 359.0), 1e-9) }
    @Test fun findsCrossingOfALinearBody() {
        val t0 = ZonedDateTime.of(2026, 1, 1, 0, 0, 0, 0, ZoneOffset.UTC)
        val lon = { z: ZonedDateTime -> (350.0 + java.time.Duration.between(t0, z).toMinutes() / 1440.0 * 13.2) % 360 }   // a Moon-like body, 13.2°/day
        val hit = Behenian.nextConjunction(lon, 10.0, t0)!!
        assertEquals(20.0 / 13.2, java.time.Duration.between(t0, hit).toMinutes() / 1440.0, 0.001)
    }
    @Test fun labels() { assertEquals("26° Taurus 27'", Behenian.label(algol2021)) }

    @Test fun moonReachesAlgolWithinAMonthWithTheRealEngine() {
        val eng = AstroEngine(); val from = ZonedDateTime.of(2026, 11, 23, 0, 0, 0, 0, ZoneOffset.UTC)
        val star = Behenian.longitude(algol2021, from)
        val hit = Behenian.nextConjunction({ z -> eng.longitude("Moon", eng.time(z)) }, star, from, days = 30)!!
        assertTrue(java.time.Duration.between(from, hit).toDays() in 0..28)
        assertEquals(0.0, Behenian.arc(star, eng.longitude("Moon", eng.time(hit))), 0.01)
    }
}
