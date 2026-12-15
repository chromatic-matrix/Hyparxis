package net.magnum.core

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * Decennials (planetary decades). The owner's books give only a glossary line (George vol. 2, pdf 597: equal ten-year, nine-month
 * intervals, each under one planet); the procedure here is the one his two chart exports use, and it reproduces every period date in
 * both (EphemerisCrossCheck-style private test):
 *  - each major period is 129 months of 30 days (3,870 days); the seven follow the planets' zodiacal order from the starting planet;
 *  - each major period divides into seven sub-periods, from its own lord in the same order, of the planet's minor years in months
 *    (Saturn 30, Jupiter 12, Mars 15, Sun 19, Venus 8, Mercury 20, Moon 25: 129 in all), again of 30 days.
 * Where to start is the setting the two exports differ on (owner's decision: show both, labelled): from the Sun or from the Moon.
 */
object Decennials {
    val MINOR = mapOf("Saturn" to 30, "Jupiter" to 12, "Mars" to 15, "Sun" to 19, "Venus" to 8, "Mercury" to 20, "Moon" to 25)
    const val MAJOR_DAYS = 129L * 30
    data class Sub(val lord: String, val start: LocalDate, val end: LocalDate)
    data class Period(val lord: String, val start: LocalDate, val end: LocalDate, val subs: List<Sub>)

    fun order(lon: Map<String, Double>, start: String): List<String> { val s = lon.getValue(start)
        return MINOR.keys.sortedBy { (((lon.getValue(it) - s) % 360) + 360) % 360 } }

    fun periods(birth: LocalDate, lon: Map<String, Double>, start: String, until: LocalDate = birth.plusYears(100)): List<Period> {
        val ord = order(lon, start); val out = ArrayList<Period>(); var t = birth; var k = 0
        while (t.isBefore(until)) {
            val lord = ord[k % 7]; val i = ord.indexOf(lord); var u = t
            val subs = (0 until 7).map { j -> val l = ord[(i + j) % 7]; val e = u.plusDays(MINOR.getValue(l) * 30L); Sub(l, u, e).also { u = e } }
            out += Period(lord, t, t.plusDays(MAJOR_DAYS), subs); t = t.plusDays(MAJOR_DAYS); k++
        }
        return out
    }
    fun at(periods: List<Period>, on: LocalDate): Pair<Period, Sub>? = periods.firstOrNull { !on.isBefore(it.start) && on.isBefore(it.end) }?.let { p -> p to p.subs.first { !on.isBefore(it.start) && on.isBefore(it.end) } }
}
