package net.magus.app
import org.junit.Assert.*
import org.junit.Test
import java.time.*
class HoursTest {
    private val s = Hours.Settings(net.magnum.core.HOME.lat, net.magnum.core.HOME.lon, net.magnum.core.HOME.zone, setOf(3, 4, 5, 6, 0), 750, 1230, true, true)
    @Test fun hoursAreContiguousAndStartWithDayRuler() {
        for (d in listOf(LocalDate.of(2026, 11, 22), LocalDate.of(2027, 3, 14), LocalDate.of(2026, 11, 1), LocalDate.of(2027, 6, 21))) {
            val day = Hours.forDate(d, s)
            assertEquals(24, day.hours.size); assertEquals(day.ruler, day.hours[0].planet)
            for (i in 0 until 23) assertEquals(day.hours[i].end, day.hours[i + 1].start)
            assertEquals(Hours.DR[d.dayOfWeek.value % 7], day.ruler)
            val sunrise = day.hours[0].start.atZone(s.zone)
            assertEquals(d, sunrise.toLocalDate()); assertTrue(sunrise.hour in 5..8)
        }
    }
    @Test fun beforeSunriseBelongsToPreviousDay() {
        val t = ZonedDateTime.of(2026, 11, 22, 3, 0, 0, 0, s.zone).toInstant()   // Sunday 3 AM is still Saturday's night
        val (day, i) = Hours.at(t, s)
        assertEquals("Saturn", day.ruler); assertTrue(i in 12..23)
        assertTrue(!t.isBefore(day.hours[i].start) && t.isBefore(day.hours[i].end))
        assertTrue(Hours.nextBoundary(t, s).isAfter(t))
    }
    @Test fun sunday22NovMatchesAstraVector() {
        // 22 Nov 2026 at the home place: sunrise 6:53 AM, sunset 5:33 PM (same engine as Astra's validated vectors)
        val day = Hours.forDate(LocalDate.of(2026, 11, 22), s)
        assertEquals("06:53", Hours.hm(day.hours[0].start, s.zone)); assertEquals("17:33", Hours.hm(day.hours[12].start, s.zone))
        val m = Hours.moon(ZonedDateTime.of(2026, 11, 22, 9, 30, 0, 0, s.zone).toInstant(), s)
        assertEquals("Taurus", m.sign); assertTrue(m.waxing)
    }
}
