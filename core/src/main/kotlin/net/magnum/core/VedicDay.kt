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
