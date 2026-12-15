package net.magnum.core

import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * Hellenistic techniques as Brennan gives them (Hellenistic Astrology, 2017): sect (p. 219), Lots of Fortune and Spirit (pp. 539, 552),
 * annual profections (p. 563), zodiacal releasing with loosing of the bond (pp. 582-603), Egyptian bounds (p. 304). Whole sign places.
 * Tables (releasing years, bounds) are passed in from core.sqlite so the numbers come from the book, not from this code.
 */
object Hellenistic {
    val LORD = mapOf("Aries" to "Mars", "Taurus" to "Venus", "Gemini" to "Mercury", "Cancer" to "Moon", "Leo" to "Sun", "Virgo" to "Mercury",
        "Libra" to "Venus", "Scorpio" to "Mars", "Sagittarius" to "Jupiter", "Capricorn" to "Saturn", "Aquarius" to "Saturn", "Pisces" to "Jupiter")
    private fun n(x: Double) = ((x % 360) + 360) % 360
    fun sign(lon: Double) = SIGNS[(n(lon) / 30).toInt()]
    /** Whole sign place (1-12) of a longitude, counting from the rising sign. */
    fun place(lon: Double, asc: Double) = ((SIGNS.indexOf(sign(lon)) - SIGNS.indexOf(sign(asc)) + 12) % 12) + 1

    /** Day chart: the Sun is above the Ascendant-Descendant axis (p. 219). Houses 1-6 run below the horizon from the Ascendant. */
    fun isDay(asc: Double, sun: Double) = n(sun - asc) >= 180.0
    fun fortune(asc: Double, sun: Double, moon: Double, day: Boolean) = n(if (day) asc + moon - sun else asc + sun - moon)
    fun spirit(asc: Double, sun: Double, moon: Double, day: Boolean) = n(if (day) asc + sun - moon else asc + moon - sun)

    data class Profection(val age: Int, val sign: String, val place: Int, val lord: String)
    /** At completed age N the profected sign is the rising sign + N (p. 563). */
    fun profection(asc: Double, birth: LocalDate, on: LocalDate): Profection {
        val age = ChronoUnit.YEARS.between(birth, on).toInt()
        val s = SIGNS[(SIGNS.indexOf(sign(asc)) + age) % 12]
        return Profection(age, s, age % 12 + 1, LORD.getValue(s))
    }

    data class Period(val level: Int, val sign: String, val start: ZonedDateTime, val end: ZonedDateTime, val loosing: Boolean)

    /** Sub-periods of one parent period: from the parent's sign in zodiacal order; on returning to it, jump once to the opposite sign (loosing of the bond, p. 603). */
    fun subPeriods(parent: Period, years: Map<String, Int>, unitDays: Double): List<Period> {
        val out = mutableListOf<Period>()
        var i = SIGNS.indexOf(parent.sign); var t = parent.start; var loosed = false; var first = true
        while (t.isBefore(parent.end)) {
            var s = SIGNS[i]; var lb = false
            if (!first && s == parent.sign && !loosed) { s = SIGNS[(i + 6) % 12]; i = (i + 6) % 12; loosed = true; lb = true }
            val end = t.plusSeconds((years.getValue(s) * unitDays * 86400).toLong()).let { if (it.isAfter(parent.end)) parent.end else it }
            out += Period(parent.level + 1, s, t, end, lb); t = end; i = (i + 1) % 12; first = false
        }
        return out
    }

    /** Level-1 periods from birth (360-day years) starting at the lot's sign, then level-2 (30-day months) for each. */
    fun releasing(lotSign: String, birth: ZonedDateTime, years: Map<String, Int>, until: ZonedDateTime): List<Pair<Period, List<Period>>> {
        val out = mutableListOf<Pair<Period, List<Period>>>()
        var i = SIGNS.indexOf(lotSign); var t = birth
        while (t.isBefore(until)) {
            val s = SIGNS[i]; val end = t.plusSeconds((years.getValue(s) * 360.0 * 86400).toLong())
            val p = Period(1, s, t, end, false); out += p to subPeriods(p, years, 30.0); t = end; i = (i + 1) % 12
        }
        return out
    }
    /** Peak periods: signs angular to the Lot of Fortune (1st, 4th, 7th, 10th from it); the 10th is strongest (p. 600). */
    fun angularToFortune(sign: String, fortuneSign: String): Int? = ((SIGNS.indexOf(sign) - SIGNS.indexOf(fortuneSign) + 12) % 12).let { if (it % 3 == 0) it + 1 else null }

    /** Egyptian bound lord of a longitude, from rows like "Jupiter: 0°-6° ...". */
    fun boundLord(lon: Double, bounds: Map<String, List<String>>): String? {
        val d = n(lon) % 30
        return bounds[sign(lon)]?.firstNotNullOfOrNull { v -> Regex("""(\w+): (\d+)°-(\d+)°""").find(v)?.let { m -> if (d >= m.groupValues[2].toDouble() && d < m.groupValues[3].toDouble()) m.groupValues[1] else null } }
    }
}
