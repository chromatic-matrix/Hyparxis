package net.magnum.core

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Acceptance tests: the app engine must match the Python/Swiss Ephemeris almanac (ASTRA-MAGNUM XIX.4). */
class AstroEngineTest {
    private val eng = AstroEngine()
    private val v = JSONObject(javaClass.classLoader!!.getResource("vectors.json")!!.readText())
    private val fmt = DateTimeFormatter.ofPattern("h:mm a", Locale.US)
    private fun minutesApart(a: ZonedDateTime, b: ZonedDateTime) = Math.abs(Duration.between(a, b).toSeconds()) / 60.0
    private fun localTime(d: LocalDate, s: String) = LocalTime.parse(s.uppercase(), fmt).atDate(d).atZone(HOME.zone)

    @Test fun sunriseSunsetAndDayRuler() {
        val sun = v.getJSONObject("sun")
        for (k in sun.keys()) {
            val d = LocalDate.parse(k); val a = sun.getJSONArray(k)
            assertTrue("sunrise $k", minutesApart(eng.sunEvent(d, true), localTime(d, a.getString(0))) <= 1.5)
            assertTrue("sunset $k", minutesApart(eng.sunEvent(d, false), localTime(d, a.getString(1))) <= 1.5)
            assertEquals("day ruler $k", a.getString(2), eng.dayRuler(d))
        }
    }

    @Test fun planetaryHoursMatchAlmanac() {
        val hours = v.getJSONObject("hours")
        for (k in hours.keys()) {
            val d = LocalDate.parse(k); val exp = hours.getJSONArray(k); val got = eng.planetaryHours(d)
            assertEquals(24, got.size)
            for (i in 0 until 24) {
                val e = exp.getJSONArray(i)
                assertEquals("ruler $k #${i + 1}", e.getString(0), got[i].ruler)
                val lt = LocalTime.parse(e.getString(1).uppercase(), fmt)
                val day = if (i >= 12 && lt.isBefore(LocalTime.NOON)) d.plusDays(1) else d
                val expStart = lt.atDate(day).atZone(HOME.zone)
                assertTrue("start $k #${i + 1}: ${got[i].start} vs $expStart", minutesApart(got[i].start, expStart) <= 1.5)
            }
        }
    }

    @Test fun lunarPhasesWithinTwoMinutes() {
        val ph = v.getJSONArray("phases")
        val target = mapOf("New Moon" to 0.0, "First Quarter" to 90.0, "Full Moon" to 180.0, "Last Quarter" to 270.0)
        for (i in 0 until ph.length()) {
            val e = ph.getJSONArray(i); val exp = ZonedDateTime.parse(e.getString(0))
            val got = eng.nextPhase(exp.minusDays(2), target.getValue(e.getString(1)))
            assertTrue("${e.getString(1)} $exp vs $got", minutesApart(got, exp) <= 2.0)
        }
    }

    @Test fun moonIngressWithinTwoMinutes() {
        val ing = v.getJSONArray("ingress")
        for (i in 0 until ing.length()) {
            val e = ing.getJSONArray(i); val exp = ZonedDateTime.parse(e.getString(0))
            val got = eng.zoned(eng.nextMoonIngress(eng.time(exp.minusHours(3))))
            assertTrue("ingress $exp vs $got", minutesApart(got, exp) <= 2.0)
        }
    }

    @Test fun voidOfCourseMatchesAlmanac() {
        val voc = v.getJSONArray("voc")
        for (i in 0 until voc.length()) {
            val e = voc.getJSONArray(i); val start = ZonedDateTime.parse(e.getString(0)); val end = ZonedDateTime.parse(e.getString(1))
            val w = eng.voidWindow(eng.time(end.minusMinutes(2)))
            assertTrue("void start $start vs ${w.start}", minutesApart(w.start, start) <= 3.0)
            assertTrue("void end $end vs ${w.end}", minutesApart(w.end, end) <= 2.0)
        }
    }

    @Test fun chaldeanDecansAndShem() {
        assertEquals("Mars", eng.decanRuler(0))      // Aries I
        assertEquals("Saturn", eng.decanRuler(12))   // Leo I (GD starts here)
        for (i in 0 until 35) assertEquals((CHALDEAN.indexOf(eng.decanRuler(i)) + 1) % 7, CHALDEAN.indexOf(eng.decanRuler(i + 1)))
    }

    @Test fun goldenDawnAyanamsaNearMathersTable() {
        // Mathers' table: 27°04' for 1800 (almanac check reproduced this within ~1').
        val t = eng.time(ZonedDateTime.of(1800, 7, 1, 0, 0, 0, 0, ZoneOffset.UTC))
        assertEquals(27 + 4 / 60.0, eng.gdAyanamsa(t), 3.0 / 60)
    }
}
