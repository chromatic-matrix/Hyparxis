package net.magnum.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.TemporalAdjusters

/**
 * Rufus Opus's Seven Spheres cycle (Seven Spheres, 2014, pp. 86-87; the owner's copy ARCHIVE-BOOK-PLM-0026, paraphrased): begin with
 * Jupiter on a Thursday, then every five days the next sphere in Chaldean order, each landing on its own weekday: Mars (+5, Tuesday),
 * Sun (+10, Sunday), Venus (+15, Friday), Mercury (+20, Wednesday), Moon (+25, Monday), and Saturn (+30, Saturday), which the book makes optional.
 * pp. 72-74: a waxing Moon suits increase, a waning Moon decrease, banishing and ascent; each date is labelled with its phase.
 */
object SevenSpheres {
    val ORDER = listOf("Jupiter" to 0L, "Mars" to 5L, "Sun" to 10L, "Venus" to 15L, "Mercury" to 20L, "Moon" to 25L, "Saturn" to 30L)
    data class Day(val planet: String, val date: LocalDate, val waxing: Boolean?, val optional: Boolean)
    /** The cycle beginning on the first Thursday on or after [from]. */
    fun cycle(from: LocalDate, eng: AstroEngine? = null): List<Day> {
        val start = from.with(TemporalAdjusters.nextOrSame(DayOfWeek.THURSDAY))
        return ORDER.map { (p, d) -> val date = start.plusDays(d)
            val wax = eng?.let { e -> val t = e.time(date.atTime(12, 0).atZone(e.place.zone)); val el = ((e.longitude("Moon", t) - e.longitude("Sun", t)) % 360 + 360) % 360; el < 180 }
            Day(p, date, wax, p == "Saturn") }
    }
}
