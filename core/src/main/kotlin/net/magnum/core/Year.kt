package net.magnum.core

import io.github.cosinekitty.astronomy.*
import java.time.Instant
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs

/** One astronomical event of the year. kind: phase, ingress, station, eclipse. */
data class SkyEvent(val at: ZonedDateTime, val kind: String, val title: String, val detail: String)

/**
 * Year-ahead sky calendar from Astronomy Engine: exact lunar phases, planetary sign ingresses (Sun to Pluto; the Moon is left to the
 * monthly calendar), retrograde and direct stations, and solar and lunar eclipses. Ingresses and stations are found by daily stepping
 * and bisection to under a minute. Geocentric, tropical.
 */
object Year {
    val PLANETS = listOf("Sun", "Mercury", "Venus", "Mars", "Jupiter", "Saturn", "Uranus", "Neptune", "Pluto")
    private fun wrap(x: Double) = ((x % 360) + 540) % 360 - 180
    private fun z(eng: AstroEngine, t: Time): ZonedDateTime = Instant.ofEpochMilli(t.toMillisecondsSince1970()).atZone(eng.place.zone)

    fun events(eng: AstroEngine, from: ZonedDateTime, days: Int = 366): List<SkyEvent> {
        val out = mutableListOf<SkyEvent>(); val t0 = eng.time(from); val t1 = t0.addDays(days.toDouble())
        // phases
        listOf(0.0 to "New Moon", 90.0 to "First Quarter", 180.0 to "Full Moon", 270.0 to "Last Quarter").forEach { (lon, name) ->
            var t = from
            while (true) { val p = eng.nextPhase(t, lon); if (!p.isBefore(from.plusDays(days.toLong()))) break
                out += SkyEvent(p, "phase", name, "Moon ${Natal.format(eng.longitude("Moon", eng.time(p)))}"); t = p.plusHours(1) }
        }
        for (pl in PLANETS) {
            var prevT = t0; var prevL = eng.longitude(pl, t0); var prevD = wrap(eng.longitude(pl, t0.addDays(0.5)) - prevL)
            var t = t0.addDays(1.0)
            while (t.ut <= t1.ut) {
                val l = eng.longitude(pl, t); val d = wrap(eng.longitude(pl, t.addDays(0.5)) - l)
                if ((prevL / 30).toInt() != (l / 30).toInt()) {   // sign change between prevT and t
                    var a = prevT; var b = t
                    repeat(30) { val m = a.addDays((b.ut - a.ut) / 2); if ((eng.longitude(pl, m) / 30).toInt() == (prevL / 30).toInt()) a = m else b = m }
                    val s = SIGNS[(l / 30).toInt()]; val retro = d < 0
                    out += SkyEvent(z(eng, b), "ingress", "$pl enters $s${if (retro) " (retrograde)" else ""}", "Ingress, ${if (retro) "moving backward" else "direct"}")
                }
                if (pl != "Sun" && prevD * d < 0) {                 // speed changed sign: station
                    var a = prevT; var b = t
                    repeat(30) { val m = a.addDays((b.ut - a.ut) / 2); val dm = wrap(eng.longitude(pl, m.addDays(0.5)) - eng.longitude(pl, m)); if (dm * prevD > 0) a = m else b = m }
                    val goingRetro = prevD > 0
                    out += SkyEvent(z(eng, b), "station", "$pl stations ${if (goingRetro) "retrograde" else "direct"}", "at ${Natal.format(eng.longitude(pl, b))}")
                }
                prevT = t; prevL = l; prevD = d; t = t.addDays(1.0)
            }
        }
        var le = searchLunarEclipse(t0)
        while (le.peak.ut < t1.ut) { out += SkyEvent(z(eng, le.peak), "eclipse", "Lunar eclipse (${le.kind.name.lowercase()})", "Moon ${Natal.format(eng.longitude("Moon", le.peak))}"); le = nextLunarEclipse(le.peak) }
        var se = searchGlobalSolarEclipse(t0)
        while (se.peak.ut < t1.ut) { out += SkyEvent(z(eng, se.peak), "eclipse", "Solar eclipse (${se.kind.name.lowercase()})", "Sun ${Natal.format(eng.longitude("Sun", se.peak))}; visibility depends on location"); se = nextGlobalSolarEclipse(se.peak) }
        return out.sortedBy { it.at }
    }

    private val UTC = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
    fun ics(events: List<SkyEvent>, from: ZonedDateTime): String {
        fun u(x: ZonedDateTime) = UTC.format(x.withZoneSameInstant(ZoneOffset.UTC))
        val L = mutableListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//Magnum//Astra Operandi Year//EN", "CALSCALE:GREGORIAN", "METHOD:PUBLISH", "X-WR-CALNAME:Sky year")
        val stamp = u(from.toLocalDate().atStartOfDay(from.zone))
        events.forEach { e ->
            val uid = "${e.kind}-${e.title.lowercase().replace(Regex("[^a-z]+"), "-")}-${u(e.at).take(8)}"
            L += listOf("BEGIN:VEVENT", "UID:$uid@astra.magnum.net", "DTSTAMP:$stamp", "DTSTART:${u(e.at)}", "DTEND:${u(e.at.plusMinutes(1))}", "SUMMARY:${e.title}", "DESCRIPTION:${e.detail}. Calculated by ${Daily.ENGINE_VERSION}.", "TRANSP:TRANSPARENT", "END:VEVENT")
        }
        L += "END:VCALENDAR"; return L.joinToString("\r\n") + "\r\n"
    }
}
