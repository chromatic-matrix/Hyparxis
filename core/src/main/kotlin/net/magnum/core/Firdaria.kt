package net.magnum.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Firdaria (firdar): the medieval Perso-Arabic planetary periods, 75 years to the cycle.
 *
 * Periods and their lengths are the standard ones (Abu Ma'shar; Bonatti): Sun 10, Venus 8, Mercury 13, Moon 9, Saturn 11,
 * Jupiter 12, Mars 7, North Node 3, South Node 2. A day birth begins from the Sun, a night birth from the Moon, each then
 * following the descending (Chaldean) order. Where the Nodes fall in a NIGHT chart is an old disagreement, so it is an option
 * here and never a silent default: after Mars (Bonatti's reading) or at the end of the cycle.
 *
 * Each planetary period is divided into seven equal sub-periods, the first ruled by the period's own lord, the rest in
 * Chaldean order. The Nodes' periods are not divided.
 *
 * Dates: a period begins on the birthday anniversary; a sub-period begins after k sevenths of the days between the two
 * anniversaries (whole days, rounded down). Checked privately against the owner's own export (astro-seek, day birth,
 * equal sub-periods): all 12 period dates identical; the 70 sub-period dates agree to within one day (that site's
 * rounding rule is not published).
 */
object Firdaria {
    const val CYCLE = 75
    /** Descending order of the spheres, cyclic. */
    val CHALDEAN = net.magnum.core.CHALDEAN
    val YEARS = mapOf("Sun" to 10, "Venus" to 8, "Mercury" to 13, "Moon" to 9, "Saturn" to 11, "Jupiter" to 12, "Mars" to 7, "North Node" to 3, "South Node" to 2)

    enum class Sect(val label: String) { DAY("Day birth"), NIGHT_NODES_AFTER_MARS("Night birth, Nodes after Mars"), NIGHT_NODES_LAST("Night birth, Nodes at the end") }

    fun order(sect: Sect): List<String> = when (sect) {
        Sect.DAY -> listOf("Sun", "Venus", "Mercury", "Moon", "Saturn", "Jupiter", "Mars", "North Node", "South Node")
        Sect.NIGHT_NODES_AFTER_MARS -> listOf("Moon", "Saturn", "Jupiter", "Mars", "North Node", "South Node", "Sun", "Venus", "Mercury")
        Sect.NIGHT_NODES_LAST -> listOf("Moon", "Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "North Node", "South Node")
    }

    data class Sub(val lord: String, val start: LocalDate, val end: LocalDate)
    data class Period(val lord: String, val years: Int, val start: LocalDate, val end: LocalDate, val subs: List<Sub>, val cycle: Int) { val isNode get() = subs.isEmpty() }

    /** The seven sub-lords of a planet's period, starting from the planet itself. */
    fun subLords(lord: String): List<String> { val i = CHALDEAN.indexOf(lord); return if (i < 0) emptyList() else List(7) { CHALDEAN[(i + it) % 7] } }

    /** Every period from birth until [until] (exclusive start), across as many 75-year cycles as needed. [end] dates are exclusive. */
    fun periods(birth: LocalDate, sect: Sect, until: LocalDate = birth.plusYears(CYCLE.toLong())): List<Period> {
        val out = ArrayList<Period>(); var age = 0; var cycle = 1; val ord = order(sect)
        while (true) {
            for (lord in ord) {
                val y = YEARS.getValue(lord); val s = birth.plusYears(age.toLong()); val e = birth.plusYears((age + y).toLong())
                if (!s.isBefore(until)) return out
                val days = ChronoUnit.DAYS.between(s, e)
                val subs = subLords(lord).mapIndexed { k, l -> Sub(l, s.plusDays(days * k / 7), if (k == 6) e else s.plusDays(days * (k + 1) / 7)) }
                out += Period(lord, y, s, e, subs, cycle); age += y
            }
            cycle++
        }
    }

    data class Now(val period: Period, val sub: Sub?, val nextSub: Sub?, val nextPeriod: Period?)
    /** The period and sub-period in force on [on]; null before birth. */
    fun at(birth: LocalDate, sect: Sect, on: LocalDate): Now? {
        if (on.isBefore(birth)) return null
        val all = periods(birth, sect, on.plusYears(14)); val i = all.indexOfFirst { !on.isBefore(it.start) && on.isBefore(it.end) }; if (i < 0) return null
        val p = all[i]; val j = p.subs.indexOfFirst { !on.isBefore(it.start) && on.isBefore(it.end) }
        val next = all.getOrNull(i + 1)
        return Now(p, p.subs.getOrNull(j), if (j >= 0) p.subs.getOrNull(j + 1) ?: next?.subs?.firstOrNull() else null, next)
    }
}

/**
 * The planetary year of life as Zalewski gives it (Talismans & Evocations of the Golden Dawn, p. 104; record SOL-0060): the first year
 * from birth is the Sun's, the following years follow the order of the planetary hours (Sun, Venus, Mercury, Moon, Saturn, Jupiter, Mars).
 */
object PlanetaryYear {
    val ORDER = listOf("Sun", "Venus", "Mercury", "Moon", "Saturn", "Jupiter", "Mars")
    /** Year of life (1 = birth to first birthday) and its ruler on [on]. */
    fun at(birth: java.time.LocalDate, on: java.time.LocalDate): Pair<Int, String> {
        val y = java.time.Period.between(birth, on).years + 1; return y to ORDER[(y - 1) % 7] }
}
