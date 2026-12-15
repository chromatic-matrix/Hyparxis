package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class InstrumentTest {
    @Test fun starPolygonsVisitEveryVertexOnce() {
        for ((planet, n) in Instrument.ORDER) {
            val cycles = Instrument.starCycles(n, Instrument.starStep(n))
            val all = cycles.flatten()
            assertEquals(planet, n, all.size); assertEquals(planet, (0 until n).toSet(), all.toSet())
        }
        assertEquals(2, Instrument.starCycles(6, 2).size)      // the hexagram is two triangles
        assertEquals(1, Instrument.starCycles(7, 3).size)      // the heptagram {7/3} is one line
        assertEquals(listOf(0, 2, 4, 1, 3), Instrument.starCycles(5, 2)[0])   // pentagram order
    }

    @Test fun risingDegreeSitsAtTheLeft() {
        assertEquals(180.0, Instrument.eclipticAngle(123.0, 123.0), 1e-9)
        assertEquals(270.0, Instrument.eclipticAngle(213.0, 123.0), 1e-9)   // 90° later is below the horizon (counter-clockwise)
        assertEquals(0.0, Instrument.eclipticAngle(303.0, 123.0), 1e-9)     // the setting degree at the right
    }

    private fun hours(): List<PlanetaryHour> {
        val z = ZoneId.of("UTC"); val rise = ZonedDateTime.of(2026, 6, 21, 5, 0, 0, 0, z)
        val day = 14 * 3600L / 12; val night = 10 * 3600L / 12
        return (0 until 24).map { i ->
            val s = if (i < 12) rise.plusSeconds(day * i) else rise.plusSeconds(day * 12 + night * (i - 12))
            val e = if (i < 12) s.plusSeconds(day) else s.plusSeconds(night)
            PlanetaryHour(i, CHALDEAN[i % 7], s, e, i < 12)
        }
    }

    @Test fun unequalHourDial() {
        val h = hours()
        assertEquals(180.0, Instrument.hourAngle(h[0].start, h)!!, 1e-6)        // sunrise at the left
        assertEquals(90.0, Instrument.hourAngle(h[6].start, h)!!, 1e-6)         // noon at the top
        assertEquals(0.0, Instrument.hourAngle(h[12].start, h)!!, 1e-6)         // sunset at the right
        assertEquals(270.0, Instrument.hourAngle(h[18].start, h)!!, 1e-6)       // midnight at the bottom
        assertNull(Instrument.hourAngle(h[0].start.minusMinutes(1), h))
        val arcs = Instrument.hourArcs(h)
        assertEquals(24, arcs.size); assertEquals(-360.0, arcs.sumOf { it.second }, 1e-6)
        assertTrue(arcs.all { it.second < 0 && it.second > -20 })
    }

    @Test fun moonAndCrowding() {
        assertEquals(0.0, Instrument.litFraction(0.0), 1e-9); assertEquals(1.0, Instrument.litFraction(180.0), 1e-9); assertEquals(0.5, Instrument.litFraction(90.0), 1e-9)
        val r = Instrument.rings(mapOf("Sun" to 10.0, "Mercury" to 12.0, "Venus" to 14.0, "Mars" to 100.0))
        assertEquals(0, r["Sun"]); assertEquals(1, r["Mercury"]); assertEquals(2, r["Venus"]); assertEquals(0, r["Mars"])
        assertTrue(Instrument.describe(mapOf("Sun" to 10.0), 0.0, "Sun", "Full", 100).contains("Hour of Sun"))
    }
}
