package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.Duration
import java.time.ZoneOffset
import java.time.ZonedDateTime

class MansionTimesTest {
    private val eng = AstroEngine()
    private val from = ZonedDateTime.of(2026, 12, 3, 0, 0, 0, 0, ZoneOffset.UTC)
    @Test fun windowsAreAboutADayAndTheMoonIsInsideThem() {
        for (sid in listOf(false, true)) for (n in listOf(1, 7, 14, 28)) {
            val w = MansionTimes.next(eng, n, from, sid)!!; val h = Duration.between(w.start, w.end).toMinutes() / 60.0
            assertTrue("$n $sid $h", h in 20.0..30.0)
            assertEquals(n, MansionTimes.index(eng, w.start.plusMinutes(5), sid)); assertEquals(n, MansionTimes.index(eng, w.end.minusMinutes(5), sid))
            assertNotEquals(n, MansionTimes.index(eng, w.start.minusMinutes(5), sid)); assertNotEquals(n, MansionTimes.index(eng, w.end.plusMinutes(5), sid))
            assertTrue(!w.end.isBefore(from) && w.start.isBefore(from.plusDays(30)))
        }
    }
    @Test fun siderealRunsAboutTwoDaysLaterThanTropical() {
        // the GD ayanamsa is about 25 degrees, so the Moon reaches the sidereal mansion roughly 1.9 days after the tropical one
        val a = MansionTimes.next(eng, 10, from, false)!!; var b = MansionTimes.next(eng, 10, a.start, true)!!
        val d = Duration.between(a.start, b.start).toHours() / 24.0; assertTrue("$d", d in 1.5..2.5)
    }
}
