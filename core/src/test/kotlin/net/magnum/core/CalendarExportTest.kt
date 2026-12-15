package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class CalendarExportTest {
    @Test fun writesValidIcsWithElectionsAndLunarDays() {
        val eng = AstroEngine(Place("Greenwich", 51.48, 0.0, ZoneId.of("UTC")))
        val ev = CalendarExport.events(eng, ZonedDateTime.of(2026, 12, 3, 0, 0, 0, 0, ZoneId.of("UTC")), 30)
        assertTrue(ev.any { it.title.startsWith("Election") }); assertTrue(ev.any { it.title.startsWith("New Moon") }); assertTrue(ev.any { it.title == "Full Moon" })
        val ics = CalendarExport.ics(ev)
        assertTrue(ics.startsWith("BEGIN:VCALENDAR\r\n") && ics.endsWith("END:VCALENDAR\r\n"))
        assertEquals(ics.split("BEGIN:VEVENT").size - 1, ev.size); assertTrue(ics.lines().all { it.trimEnd('\r').length <= 75 })
    }
}
