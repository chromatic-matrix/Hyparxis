package net.magnum.core

import org.json.JSONObject

/**
 * Raman's quick tests of a day (Hindu Predictive Astrology, pdf 126-127): tarabala, panchaka and Rahu Kala. The tables come from the record (tools/gen_sunstone.py).
 * The sidereal places use Raman's own ayanamsa, since the rules are his. Owner, 25 Dec 2026: a computed verdict is "a potential expression not a guarantee".
 */
object VedicDay {
    class Tables(val tara: Map<Int, Pair<String, String>>, val panchaka: Map<Int, Pair<String, String>>, val rahu: Map<String, Pair<String, String>>)
    fun parse(text: String): Tables { val o = JSONObject(text); fun m(k: String): Map<Int, Pair<String, String>> { val x = o.getJSONObject(k); val out = HashMap<Int, Pair<String, String>>(); for (n in x.keys()) { val y = x.getJSONObject(n); out[n.toInt()] = y.optString("name") to (y.optString("result").ifBlank { y.optString("reading") }) }; return out }
        val r = o.getJSONObject("rahu"); val rm = HashMap<String, Pair<String, String>>(); for (d in r.keys()) rm[d] = r.getJSONArray(d).getString(0) to r.getJSONArray(d).getString(1)
        return Tables(m("tara"), m("panchaka"), rm) }
    private var kept: Tables? = null
    fun load(ctx: android.content.Context): Tables = kept ?: parse(ctx.assets.open("vedic_day.json").bufferedReader().use { it.readText() }).also { kept = it }
    /** One of Raman's lists of days (pdf 124-127), as far as the day alone can test it: weekday, star, lunar day. [printed] holds the rest in his record's words. [days] is by direction for travel, else under "". */
    data class Act(val name: String, val adult: Boolean, val days: Map<String, List<Int>>, val stars: List<Int>, val avoid: List<Int>, val avoidDark: List<Int>, val noFull: Boolean, val noNew: Boolean, val only: List<Int>, val printed: String, val page: String) {
        /** What the day fails, or empty when it passes every test that can be made of it. */
        fun against(weekday: Int, star: Int, tithi: Int, dark: Boolean, direction: String = ""): List<String> { val out = ArrayList<String>()
            (days[direction] ?: days[""])?.let { if (weekday !in it) out += "the weekday" }
            if (stars.isNotEmpty() && star !in stars) out += "the star"
            if (tithi in avoid || (dark && tithi in avoidDark) || (only.isNotEmpty() && tithi !in only)) out += "the lunar day"
            if (noNew && dark && tithi == 15) out += "the new Moon"
            if (noFull && !dark && tithi == 15) out += "the full Moon"
            return out } }
    fun parseActs(text: String): List<Act> { val a = JSONObject(text).getJSONArray("rows"); fun ints(x: org.json.JSONArray?) = if (x == null) emptyList() else List(x.length()) { x.getInt(it) }
        return List(a.length()) { val r = a.getJSONObject(it); val d = r.getJSONObject("days"); val m = LinkedHashMap<String, List<Int>>(); for (k in d.keys()) m[k] = ints(d.getJSONArray(k))
            Act(r.getString("name"), r.optBoolean("adult"), m, ints(r.optJSONArray("stars")), ints(r.optJSONArray("avoid")), ints(r.optJSONArray("avoid_dark")), r.optBoolean("no_full"), r.optBoolean("no_new"), ints(r.optJSONArray("only")), r.optString("printed"), r.optString("page")) } }
    private var acts: List<Act>? = null
    fun loadActs(ctx: android.content.Context): List<Act> = acts ?: parseActs(ctx.assets.open("vedic_acts.json").bufferedReader().use { it.readText() }).also { acts = it }
    data class Found(val date: java.time.LocalDate, val weekday: Int, val star: Int, val tithi: Int, val dark: Boolean)
    /** Each of the next [n] days reckoned at its sunrise, by Raman's ayanamsa. */
    fun ahead(eng: AstroEngine, from: java.time.LocalDate, n: Int, nk: Nakshatra.Data): List<Found> = (0 until n).mapNotNull { k -> runCatching { val day = from.plusDays(k.toLong()); val t = eng.time(eng.sunEvent(day, true)); val moon = eng.longitude("Moon", t); val (ti, dark) = tithi(eng.longitude("Sun", t), moon)
        Found(day, day.dayOfWeek.value % 7 + 1, star(moon - nk.raman(day.year)), ti, dark) }.getOrNull() }
    private fun norm(x: Double) = ((x % 360) + 360) % 360
    /** The lunar day counted within its half, 1-15, and whether the Moon is waning; the book's example counts this way (pdf 126). */
    fun tithi(sun: Double, moon: Double): Pair<Int, Boolean> { val t = (norm(moon - sun) / 12).toInt(); return (t % 15 + 1) to (t >= 15) }
    /** Star number 1-27 of a sidereal longitude. */
    fun star(sidereal: Double) = (norm(sidereal) * 60 / 800).toInt().coerceIn(0, 26) + 1
    /** Count from the birth star to the day's star, both included; the remainder by nine (pdf 126). */
    fun taraRemainder(birthStar: Int, dayStar: Int) = (((dayStar - birthStar) % 27 + 27) % 27 + 1) % 9
    /** Tithi + weekday (Sunday 1) + star + rising sign (Aries 1), the remainder by nine (pdf 126). */
    fun panchakaRemainder(tithi: Int, weekday: Int, star: Int, risingSign: Int) = (tithi + weekday + star + risingSign) % 9
}
