package net.magnum.core

import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Arbatel (1575), Aphorisms 16-17 as read in Peterson's edition (pdf 60-61, 72-73):
 *  - each governor is called on his planet's day, in its first hour (from sunrise); keep him no longer than an hour;
 *  - the governors rule the ages in periods of 490 years from 60 BC: Bethor, Phaleg, Och, Hagith (to AD 1900).
 * The text stops at 1900. What follows is marked as the reader's continuation of the printed order, not the Arbatel's statement.
 */
object OlympicTime {
    val PLANET = mapOf("Aratron" to "Saturn", "Bethor" to "Jupiter", "Phaleg" to "Mars", "Och" to "Sun", "Hagith" to "Venus", "Ophiel" to "Mercury", "Phul" to "Moon")
    private val ORDER = listOf("Aratron", "Bethor", "Phaleg", "Och", "Hagith", "Ophiel", "Phul")

    data class Age(val governor: String, val from: Int, val to: Int, val stated: Boolean)

    /** Ruler of the age containing astronomical year [y] (negative = BC; 60 BC = −59 astronomical is not used: the book's "60 BC" is taken as −60). */
    fun age(y: Int): Age? {
        if (y < -60) return null
        val k = Math.floorDiv(y + 60, 490); val from = -60 + 490 * k
        return Age(ORDER[(1 + k) % 7], from, from + 490, k <= 3)
    }

    /** The next first-hour-of-the-day window for [spirit] on or after [from], at [place]. */
    fun nextWindow(spirit: String, from: ZonedDateTime, place: Place): PlanetaryHour? {
        val planet = PLANET[spirit] ?: return null; val eng = AstroEngine(place)
        var d: LocalDate = from.toLocalDate()
        repeat(9) { if (eng.dayRuler(d) == planet) { val h = eng.planetaryHours(d).firstOrNull(); if (h != null && h.end.isAfter(from)) return h }; d = d.plusDays(1) }
        return null
    }
}
