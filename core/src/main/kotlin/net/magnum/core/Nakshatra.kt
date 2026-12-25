package net.magnum.core

import org.json.JSONObject
import java.time.LocalDate

/**
 * The lunar mansions of India and the Vimshottari periods, from Dreyer, Vedic Astrology (tables 9.1 pdf 244, 2.1 pdf 60; balance rule pdf 246-250).
 * The book works in the sidereal zodiac with Krishnamurti's ayanamsa. Its table of that ayanamsa runs 1900-2010; outside it the app carries on at the
 * table's own average yearly step, which is the app's extension and is said so on screen. The other three systems are placed by their printed 1997 values,
 * held at a fixed distance from Krishnamurti: an approximation, since their rates differ slightly.
 * Dreyer gives no deities or symbols; those shown come from a second book, Behari, and are marked as his, his caste column included (owner, 25 Dec 2026).
 */
object Nakshatra {
    data class One(val n: Int, val name: String, val from: String, val to: String, val lord: String, val years: Int, val deity: String = "", val symbol: String = "", val aim: String = "", val impulse: String = "", val evolving: String = "", val material: String = "", val animal: String = "", val sex: String = "", val caste: String = "", val temper: String = "", val kind: String = "", val direction: String = "")
    data class System(val name: String, val min1997: Int, val note: String)
    data class Period(val lord: String, val start: LocalDate, val end: LocalDate, val balance: Boolean)
    class Data(val book: String, val list: List<One>, val ayanamsa: Map<Int, Int>, val systems: List<System>, val second: String = "") {
        val first get() = ayanamsa.keys.min(); val last get() = ayanamsa.keys.max()
        /** Krishnamurti's ayanamsa in degrees for a year: the printed table, or beyond it the table's average step. */
        fun krishnamurti(year: Int): Double { ayanamsa[year]?.let { return it / 60.0 }; val step = (ayanamsa.getValue(last) - ayanamsa.getValue(first)).toDouble() / (last - first)
            return if (year > last) (ayanamsa.getValue(last) + step * (year - last)) / 60.0 else (ayanamsa.getValue(first) - step * (first - year)) / 60.0 }
        /** Raman's own rule from his Hindu Predictive Astrology (pdf 144, 149): zero year 397, fifty and a third seconds of arc a year. It gives 22 22 for 1997, as Dreyer prints. */
        fun raman(year: Int): Double = (year - 397) * (50.0 + 1.0 / 3) / 3600
        fun ayanamsa(system: System, year: Int): Double = if (system.name.contains("Raman")) raman(year) else krishnamurti(year) + (system.min1997 - systems.first { it.name.contains("Krishnamurti") }.min1997) / 60.0
        fun sidereal(tropical: Double, ay: Double) = (((tropical - ay) % 360) + 360) % 360
        /** floor(minutes / 800), as the book's rule has it. */
        fun of(sidereal: Double): One = list[(Math.round(sidereal * 60 * 1000) / 1000.0 / 800).toInt().coerceIn(0, 26)]
        /** The mahadasas from birth: the balance of the first by the Moon's place in her mansion, then the fixed order, 120 years in all. Years of 365.25 days, as the book reckons. */
        fun periods(siderealMoon: Double, birth: LocalDate): List<Period> { val m = siderealMoon * 60; val i = (m / 800).toInt().coerceIn(0, 26); val left = (i + 1) * 800 - m
            val out = ArrayList<Period>(); var at = birth; var days = left * list[i].years / 800 * 365.25; var k = i
            repeat(9) { val end = birth.plusDays(Math.round(days)); out += Period(list[k % 9].lord, at, end, it == 0); at = end; k += 1; days += list[k % 9].years * 365.25 }
            return out }
        private val order get() = list.take(9)
        private fun yearsOf(lord: String) = order.first { it.lord == lord }.years
        /**
         * The sub-periods inside one period: each lord takes the share of the whole that his years are of 120, beginning with the period's own lord
         * (Raman, Hindu Predictive Astrology pdf 31: D x S / 120 years; Dreyer table 9.4 pdf 251). Used once for the bhuktis of a mahadasa and again for the antaras of a bhukti.
         * [fullStart] is where the period would begin if it ran whole; parts that ended before [from] are dropped.
         */
        fun parts(lord: String, fullStart: LocalDate, fullDays: Double, from: LocalDate = fullStart): List<Period> { val i = order.indexOfFirst { it.lord == lord }; var acc = 0.0; val out = ArrayList<Period>()
            repeat(9) { k -> val l = order[(i + k) % 9]; val a = fullStart.plusDays(Math.round(acc)); acc += fullDays * l.years / 120; val b = fullStart.plusDays(Math.round(acc)); if (b.isAfter(from)) out += Period(l.lord, if (a.isBefore(from)) from else a, b, a.isBefore(from)) }
            return out }
        fun bhuktis(p: Period, birth: LocalDate): List<Period> { val days = yearsOf(p.lord) * 365.25; return parts(p.lord, p.end.minusDays(Math.round(days)), days, birth) }
        /** Months and days of a sub-period the way the books print them (30-day months, days rounded down). */
        fun monthsDays(major: String, sub: String): Pair<Int, Int> { val m = yearsOf(major) * yearsOf(sub) * 12.0 / 120; return m.toInt() to Math.round((m - m.toInt()) * 30).toInt() }
    }
    private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("nakshatra.json").bufferedReader().use { it.readText() }).also { kept = it }
    fun parse(text: String): Data { val o = JSONObject(text); val a = o.getJSONArray("nakshatras"); val y = o.getJSONObject("ayanamsa"); val s = o.getJSONArray("systems")
        val list = List(a.length()) { val x = a.getJSONObject(it); One(x.getInt("n"), x.getString("name"), x.getString("from"), x.getString("to"), x.getString("lord"), x.getInt("years"), x.optString("deity"), x.optString("symbol"), x.optString("aim"), x.optString("impulse"), x.optString("evolving"), x.optString("material"), x.optString("animal"), x.optString("sex"), x.optString("caste"), x.optString("temper"), x.optString("kind"), x.optString("direction")) }
        val ay = HashMap<Int, Int>(); for (k in y.keys()) ay[k.toInt()] = y.getInt(k)
        val sys = List(s.length()) { val x = s.getJSONObject(it); System(x.getString("name"), x.getInt("min1997"), x.optString("note")) }
        return Data(o.getString("book"), list, ay, sys, o.optString("second")) }
}
