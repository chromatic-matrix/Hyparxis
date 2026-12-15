package net.magus.app
import net.magnum.core.*
import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime
class BriefTest {
    @Test fun briefLines() {
        val eng = AstroEngine(); val now = ZonedDateTime.of(2026, 11, 22, 9, 30, 0, 0, HOME.zone)
        val l = Brief.lines(eng, now, Brief.Trackers("Moon 1 of 6 · Phase 1", "Neophyte: 2 of 6 months", "Step I"))
        assertEquals(4, l.size); assertTrue(l[0].startsWith("Day of Sun")); assertTrue(l[1].contains("next Full Moon Tue 24 Nov"))
        assertTrue(l[2].contains("year lord Mars")); assertTrue(l[3].contains("Abramelin Moon 1") && l[3].contains("Bardon Step I"))
        assertEquals(3, Brief.lines(eng, now, Brief.Trackers(null, null, null)).size)
        l.forEach { println(it) }
    }
}
