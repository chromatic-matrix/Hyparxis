package net.magnum.core

import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.moonPhase
import io.github.cosinekitty.astronomy.searchMoonPhase
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime

/** Hekate's lunar month after Grayle, The Hekataeon (CHA-0006): the goddess of each phase (Book III), the nine nights
 *  before the new moon (Book I), the Deipnon, and the 28-night epithet cycle (Book II). Phases are computed; the scheme is the book's. */
object HekateMonth {
    data class Phase(val angle: Double, val name: String, val goddess: String, val aspect: String)
    /** Sun-Moon elongation in degrees (0 new, 90 first quarter, 180 full, 270 last quarter) to the book's phase and goddess. */
    fun phase(angle: Double): Phase { val a = ((angle % 360) + 360) % 360
        return when {
            a < 10 || a >= 350 -> Phase(a, "New / dark moon", "Hekate", "Deipnon; Kerberos")
            a < 80 -> Phase(a, "Waxing crescent", "Artemis", "blessing")
            a < 100 -> Phase(a, "First quarter", "Hekahermes", "the waxing half")
            a < 170 -> Phase(a, "Waxing gibbous", "Persephone", "fertility")
            a < 190 -> Phase(a, "Full moon", "Selene", "the full light")
            a < 260 -> Phase(a, "Waning gibbous", "Persephone", "the underworld")
            a < 280 -> Phase(a, "Last quarter", "Hermekate", "the waning half")
            else -> Phase(a, "Waning crescent", "Artemis", "bane")
        } }
    fun phaseAt(eng: AstroEngine, z: ZonedDateTime): Phase = phase(moonPhase(eng.time(z)))

    private fun zoned(t: Time, z: ZonedDateTime) = Instant.ofEpochMilli(t.toMillisecondsSince1970()).atZone(z.zone)
    fun nextNew(eng: AstroEngine, from: ZonedDateTime): ZonedDateTime? = searchMoonPhase(0.0, eng.time(from), 40.0)?.let { zoned(it, from) }
    fun lastNew(eng: AstroEngine, at: ZonedDateTime): ZonedDateTime? = nextNew(eng, at.minusDays(31))?.let { var n = it
        while (true) { val m = nextNew(eng, n.plusDays(1)) ?: break; if (m.isAfter(at)) break; n = m }; n.takeIf { !it.isAfter(at) } }

    /** Book I: rite n (1..8) on the new moon's local date minus (9 - n) days at a liminal hour; rite 9 at midnight on the new-moon date. */
    fun nineNights(newMoon: ZonedDateTime): List<LocalDate> { val d = newMoon.toLocalDate(); return (1..9).map { d.minusDays((9 - it).toLong()) } }
    /** Book II: the night of the lunar month, 1..28 (night 1 = the new-moon date; 28 = Hekate's Ladder; later nights repeat 28). */
    fun night(lastNewMoon: ZonedDateTime, today: LocalDate): Int = (java.time.temporal.ChronoUnit.DAYS.between(lastNewMoon.toLocalDate(), today) + 1).toInt().coerceIn(1, 28)
}
