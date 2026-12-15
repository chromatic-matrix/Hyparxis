package net.magnum.core

import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

/**
 * The Egyptian day and hour as David Rankine's Heka gives them (2nd ed. 2022, pp. 134, 154-172; record PGM-0011).
 * The book fixes month 1 day 1 at 1 August: twelve months of thirty days, then five Epagomenal days (27-31 July). It does not treat
 * 29 February; here that day repeats the place of 28 February, stated in the note. A modern author's fixed alignment, not the ancient
 * wandering civil year.
 */
object EgyptianDay {
    val MONTHS = listOf("Djehuti", "Paope", "Hathor", "Koiahk", "Tobe", "Mshir", "Paremhotep", "Parmoute", "Pashons", "Paone", "Epep", "Mesore")
    val SEASONS = listOf("Akhet (inundation)", "Peret (growing)", "Shemu (harvest)")
    /** Gods of the twelve day hours, from sunrise (p. 154-155). */
    val HOUR_GODS = listOf("Maat", "Hu", "Sia", "Asbet", "Igeret", "Set", "Horus", "Khonsu", "Isis", "Heka", "the God entrusted with the tow rope", "the God who gives protection in the twilight")
    data class Date(val index: Int, val month: String, val season: String, val day: Int, val epagomenal: Boolean, val leapNote: Boolean)
    /** 0-based index into the 365-day list for a modern date. */
    fun index(date: LocalDate): Int {
        val d = if (date.monthValue == 2 && date.dayOfMonth == 29) date.minusDays(1) else date
        val nl = LocalDate.of(if (d.monthValue >= 8) 2022 else 2023, d.monthValue, d.dayOfMonth)   // a non-leap year running August 2022 to July 2023
        return ChronoUnit.DAYS.between(LocalDate.of(2022, 8, 1), nl).toInt()
    }
    fun of(date: LocalDate): Date { val k = index(date); val leap = date.monthValue == 2 && date.dayOfMonth == 29
        return if (k < 360) Date(k, MONTHS[k / 30], SEASONS[k / 120], k % 30 + 1, false, leap) else Date(k, "Epagomenal", "the five days upon the year", k - 359, true, leap) }
    /** Day hour 1-12 (or null at night) and its god, from sunrise and sunset. */
    fun hour(now: ZonedDateTime, sunrise: ZonedDateTime, sunset: ZonedDateTime): Pair<Int, String>? {
        if (now.isBefore(sunrise) || !now.isBefore(sunset)) return null
        val n = (ChronoUnit.SECONDS.between(sunrise, now) * 12 / ChronoUnit.SECONDS.between(sunrise, sunset)).toInt().coerceIn(0, 11)
        return (n + 1) to HOUR_GODS[n] }
    /** Incense by the Sun's station (p. 134): frankincense at sunrise, myrrh at midday, kyphi at sunset. */
    fun incense(now: ZonedDateTime, sunrise: ZonedDateTime, sunset: ZonedDateTime): String {
        val noon = sunrise.plusSeconds(ChronoUnit.SECONDS.between(sunrise, sunset) / 2)
        return listOf(sunrise to "frankincense (sunrise)", noon to "myrrh (midday)", sunset to "kyphi (sunset)").minByOrNull { kotlin.math.abs(ChronoUnit.SECONDS.between(it.first, now)) }!!.second }
}

/**
 * The Egyptian lunar month, for comparison with Heka's fixed civil year (owner decision 19, 13 Dec 2026). Day 1 is the day of the
 * conjunction (Morgan counts the first crescent as day 2: Egyptian Magick p. 164). Reidy's Great Recitation falls on lunar day 6, the
 * Full Moon and the last day (Eternal Egypt pp. 121-126); Morgan marks days 6 and 15 for festivals (p. 376).
 */
object EgyptianLunar {
    fun day(lastNew: java.time.LocalDate, today: java.time.LocalDate) = (java.time.temporal.ChronoUnit.DAYS.between(lastNew, today) + 1).toInt()
    /** Reidy's three monthly evenings for the Great Recitation: day 6, the Full Moon's day, and the day before the next New Moon. */
    fun recitation(day: Int, fullDay: Int, lastDay: Int): String? = when (day) {
        6 -> "lunar day 6"; fullDay -> "the Full Moon"; lastDay -> "the month's end (day before the New Moon)"; else -> null }
}
