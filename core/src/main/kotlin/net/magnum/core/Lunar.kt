package net.magnum.core

import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class SignPeriod(val sign: String, val enter: ZonedDateTime, val void: VoidWindow)
data class LunarMonth(val from: ZonedDateTime, val to: ZonedDateTime, val phases: List<Pair<ZonedDateTime, String>>, val signs: List<SignPeriod>)

/** The Moon over the coming days: exact phases, sign ingresses, and the void-of-course window of each sign. All from [AstroEngine]. */
object Lunar {
    private val PH = listOf(0.0 to "New Moon", 90.0 to "First Quarter", 180.0 to "Full Moon", 270.0 to "Last Quarter")
    fun month(eng: AstroEngine, from: ZonedDateTime, days: Int = 30): LunarMonth {
        val to = from.plusDays(days.toLong())
        val phases = PH.flatMap { (lon, name) -> generateSequence(eng.nextPhase(from, lon)) { eng.nextPhase(it.plusHours(1), lon) }.takeWhile { it.isBefore(to) }.map { it to name }.toList() }.sortedBy { it.first }
        val signs = mutableListOf<SignPeriod>()
        var t = from
        while (t.isBefore(to)) {
            val vw = eng.voidWindow(eng.time(t))
            val sign = SIGNS[(eng.longitude("Moon", eng.time(t)) / 30).toInt()]
            signs += SignPeriod(sign, if (signs.isEmpty()) t else signs.last().void.end, vw)
            t = vw.end.plusMinutes(5)
        }
        return LunarMonth(from, to, phases, signs.drop(1).ifEmpty { signs })
    }
    private val UTC = DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
    private fun u(z: ZonedDateTime) = UTC.format(z.withZoneSameInstant(ZoneOffset.UTC))
    /** Calendar of a lunar month. UIDs are derived from the event times, so re-importing updates rather than duplicates. */
    fun ics(eng: AstroEngine, mo: LunarMonth): String {
        val L = mutableListOf("BEGIN:VCALENDAR", "VERSION:2.0", "PRODID:-//Magnum//Astra Operandi Lunar//EN", "CALSCALE:GREGORIAN", "METHOD:PUBLISH", "X-WR-CALNAME:Moon")
        val stamp = u(mo.from.toLocalDate().atStartOfDay(mo.from.zone))
        fun ev(uid: String, a: ZonedDateTime, b: ZonedDateTime, sum: String, desc: String) { L += listOf("BEGIN:VEVENT", "UID:$uid@astra.magnum.net", "DTSTAMP:$stamp", "DTSTART:${u(a)}", "DTEND:${u(b)}", "SUMMARY:$sum", "DESCRIPTION:$desc", "TRANSP:TRANSPARENT", "END:VEVENT") }
        mo.phases.forEach { (t, n) -> ev("phase-${u(t).take(13)}", t, t.plusMinutes(1), n, "Exact ${n}. Calculated by ${Daily.ENGINE_VERSION}.") }
        mo.signs.forEach { sp ->
            ev("ingress-${u(sp.enter).take(13)}", sp.enter, sp.enter.plusMinutes(1), "Moon enters ${sp.sign}", "Sign ingress.")
            if (sp.void.end.isAfter(sp.void.start)) ev("voc-${u(sp.void.end).take(13)}", sp.void.start, sp.void.end, "Moon void of course", "Traditional definition (Sun to Saturn). Last aspect: ${sp.void.lastAspect ?: "none"}. Ends when the Moon enters ${sp.void.nextSign}.")
        }
        L += "END:VCALENDAR"; return L.joinToString("\r\n") + "\r\n"
    }
}

/** The 8 lunation phases (45° each from the New Moon, Rudhyar's scheme as Haydn Paul gives it, AST-0006) for a Sun-Moon elongation. */
fun lunationPhase(elongation: Double): String {
    val e = ((elongation % 360.0) + 360.0) % 360.0
    return listOf("New Moon", "Crescent", "First Quarter", "Gibbous", "Full Moon", "Disseminating", "Third Quarter", "Balsamic")[(e / 45.0).toInt().coerceIn(0, 7)]
}
