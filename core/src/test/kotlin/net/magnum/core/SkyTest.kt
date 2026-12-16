package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.cos
import kotlin.math.sin

class SkyTest {
    // an invented observer, not the owner's place
    private val place = Place("Test hill", 40.0, -75.0, ZoneId.of("America/New_York"))
    private val z = ZonedDateTime.of(2026, 3, 10, 21, 30, 0, 0, place.zone)
    private fun apart(a: Sky.Point, b: Sky.Point): Double { fun v(p: Sky.Point) = doubleArrayOf(cos(Math.toRadians(p.alt)) * sin(Math.toRadians(p.az)), cos(Math.toRadians(p.alt)) * cos(Math.toRadians(p.az)), sin(Math.toRadians(p.alt)))
        val x = v(a); val y = v(b); return Math.toDegrees(acos((x[0] * y[0] + x[1] * y[1] + x[2] * y[2]).coerceIn(-1.0, 1.0))) }

    @Test fun signsAreThirtyDegreesApartOnTheSky() { val r = Sky.ring(place, z)
        for (i in 0 until 12) assertEquals(30.0, apart(r.cusps[i], r.cusps[(i + 1) % 12]), 0.01)
        assertEquals(12, r.cusps.size); assertEquals(7, r.planets.size) }

    @Test fun theSunStandsWhereItsDegreeOfTheZodiacStands() { val r = Sky.ring(place, z); val sun = r.planets.first { it.name == "Sun" }
        val eng = AstroEngine(place); val p = Sky.ecliptic(sun.lon, eng.time(z), io.github.cosinekitty.astronomy.Observer(place.lat, place.lon, 0.0))
        assertTrue("Sun by its own position and by its zodiac degree differ by ${apart(p, Sky.Point(sun.az, sun.alt))}", apart(p, Sky.Point(sun.az, sun.alt)) < 0.05) }

    @Test fun anglesLieOnHorizonAndMeridian() { val r = Sky.ring(place, z); val asc = r.angle("ASC"); val dsc = r.angle("DSC"); val mc = r.angle("MC"); val ic = r.angle("IC")
        assertEquals(0.0, asc.alt, 0.01); assertEquals(0.0, dsc.alt, 0.01); assertTrue(asc.az > 0 && asc.az < 180); assertTrue(dsc.az > 180 && dsc.az < 360)
        assertTrue(mc.alt > 0); assertTrue(ic.alt < 0); assertEquals(0.0, sin(Math.toRadians(mc.az)), 1e-4); assertEquals(0.0, sin(Math.toRadians(ic.az)), 1e-4)
        assertEquals(180.0, abs(asc.lon - dsc.lon), 0.01); assertEquals(180.0, abs(mc.lon - ic.lon), 0.01) }

    @Test fun atSunriseTheSunIsOnTheHorizonInTheEast() { val eng = AstroEngine(place); val rise = eng.sunEvent(LocalDate.of(2026, 3, 10), true); val sun = Sky.ring(place, rise).planets.first { it.name == "Sun" }
        assertTrue("altitude at sunrise ${sun.alt}", sun.alt > -1.3 && sun.alt < 0.2); assertTrue(sun.az > 60 && sun.az < 120) }

    @Test fun signDegreeReadsPlainly() { assertEquals("6° Aquarius", Sky.signDegree(306.4)); assertEquals("0° Aries", Sky.signDegree(360.0)) }
}
