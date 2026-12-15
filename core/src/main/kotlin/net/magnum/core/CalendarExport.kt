package net.magnum.core

import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Calendar sync (owner choice P1): election windows and lunar days as an iCalendar (.ics) file any calendar app imports. */
object CalendarExport {
    data class Ev(val start: ZonedDateTime, val end: ZonedDateTime, val title: String, val description: String, val allDay: Boolean = false)
    private val UTC = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'"); private val DAY = DateTimeFormatter.ofPattern("yyyyMMdd")
    private fun esc(s: String) = s.replace("\\", "\\\\").replace(";", "\\;").replace(",", "\\,").replace("\n", "\\n")
    private fun fold(line: String): String = line.chunked(73).joinToString("\r\n ")
    fun ics(events: List<Ev>, stamp: ZonedDateTime = ZonedDateTime.now(ZoneOffset.UTC)): String = buildString {
        append("BEGIN:VCALENDAR\r\nVERSION:2.0\r\nPRODID:-//Magus Suite//Elections and lunar days//EN\r\nCALSCALE:GREGORIAN\r\n")
        events.forEachIndexed { i, e ->
            append("BEGIN:VEVENT\r\n"); append(fold("UID:magus-${e.start.toEpochSecond()}-$i@magus.suite") + "\r\n")
            append("DTSTAMP:" + stamp.withZoneSameInstant(ZoneOffset.UTC).format(UTC) + "\r\n")
            if (e.allDay) { append("DTSTART;VALUE=DATE:" + e.start.format(DAY) + "\r\n"); append("DTEND;VALUE=DATE:" + e.start.plusDays(1).format(DAY) + "\r\n") }
            else { append("DTSTART:" + e.start.withZoneSameInstant(ZoneOffset.UTC).format(UTC) + "\r\n"); append("DTEND:" + e.end.withZoneSameInstant(ZoneOffset.UTC).format(UTC) + "\r\n") }
            append(fold("SUMMARY:" + esc(e.title)) + "\r\n"); append(fold("DESCRIPTION:" + esc(e.description)) + "\r\n"); append("END:VEVENT\r\n")
        }
        append("END:VCALENDAR\r\n")
    }
    /** The next [days] days: the best election hour per planet per week, new and full Moons, the Deipnon (new-moon day) and Noumenia (the day after). */
    fun events(eng: AstroEngine, from: ZonedDateTime, days: Int = 30): List<Ev> {
        val out = mutableListOf<Ev>()
        for (w in 0 until (days + 6) / 7) { val start = from.plusDays(7L * w)
            listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn").forEach { p -> runCatching { Elections.find(eng, p, true, start, days = 7).firstOrNull()?.let { e ->
                out += Ev(e.hour.start, e.hour.end, "Election: hour of $p (score ${e.score})", (e.reasons + e.cautions.map { "Caution: $it" }).joinToString("\n")) } } } }
        var t = from
        while (t.isBefore(from.plusDays(days.toLong()))) {
            val nm = HekateMonth.nextNew(eng, t) ?: break
            if (nm.isAfter(from.plusDays(days.toLong()))) break
            out += Ev(nm, nm.plusMinutes(1), "New Moon (Deipnon)", "Hekate's supper at the crossroads at midnight of the new-moon day.", allDay = true)
            out += Ev(nm.plusDays(1), nm.plusDays(1), "Noumenia", "First day of the lunar month: offerings to the household gods.", allDay = true)
            runCatching { io.github.cosinekitty.astronomy.searchMoonPhase(180.0, eng.time(nm), 30.0)?.let { fm ->
                val z = java.time.Instant.ofEpochMilli(fm.toMillisecondsSince1970()).atZone(from.zone)
                if (z.isBefore(from.plusDays(days.toLong()))) out += Ev(z, z.plusMinutes(1), "Full Moon", "Full Moon at ${z.format(DateTimeFormatter.ofPattern("h:mm a"))}.", allDay = true) } }
            t = nm.plusDays(2)
        }
        return out.filter { !it.end.isBefore(from) }.sortedBy { it.start }
    }
}
