package net.magnum.core

import org.json.JSONObject

/**
 * The Heptameron circle for a given moment, from the tables in Barrett's The Magus, Book II (1801; public domain), pp. 100-118, 127-128.
 * The book's rule (p. 101): three circles; in the MIDDLE circle, in order, the name of the hour, the angel of the hour, his seal,
 * the angel of the day with his ministers, the name of the season, the angels of the season, the head of the sign, the name of the earth,
 * the names of the sun and moon; in the OUTER circle at the four angles, the king of the air of the day and his three ministers;
 * in the INNER circle four divine names with crosses between; in the centre Alpha to the east, Omega to the west, and a cross.
 *
 * Choices the book does not fix are options here, never silent defaults:
 *  - the day runs from sunrise (planetary day), as the hours do;
 *  - the season by the Sun's sign (spring = Aries to Gemini) or by calendar quarters (March to May);
 *  - the seals and the four divine names are drawn on Barrett's plate and are NOT given here (not transcribed: the plate is too coarse to read).
 */
object HeptameronCircle {
    data class Season(val season: String, val name: String, val angels: List<String>, val headOfSign: String, val earth: String, val sun: String, val moon: String)
    data class Day(val day: String, val planet: String, val angels: List<String>, val king: String, val ministers: List<String>, val wind: String, val perfume: String)
    data class Tables(val hourNames: List<Pair<String, String>>, val seasons: List<Season>, val days: List<Day>, val hourAngels: Map<String, List<String>>, val example: String)

    fun parse(json: String): Tables {
        val o = JSONObject(json)
        fun strs(a: org.json.JSONArray) = (0 until a.length()).map { a.getString(it) }
        val hn = o.getJSONArray("hour_names").let { a -> (0 until a.length()).map { a.getJSONObject(it).let { h -> h.getString("day") to h.getString("night") } } }
        val se = o.getJSONArray("seasons").let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { s ->
            Season(s.getString("season"), s.getString("name"), strs(s.getJSONArray("angels")), s.getString("head_of_sign"), s.getString("earth"), s.getString("sun"), s.getString("moon")) } }
        val dy = o.getJSONArray("days").let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { d ->
            Day(d.getString("day"), d.getString("planet"), strs(d.getJSONArray("angels")), d.getString("king"), strs(d.getJSONArray("ministers")), d.getString("wind"), d.getString("perfume")) } }
        val ha = o.getJSONObject("hour_angels").let { m -> m.keys().asSequence().associateWith { strs(m.getJSONArray(it)) } }
        return Tables(hn, se, dy, ha, o.optString("book_example"))
    }

    enum class SeasonRule(val label: String) { SUN_SIGN("By the Sun's sign (spring from 0° Aries)"), CALENDAR("By calendar quarters (spring = March to May)") }

    /** 0 spring, 1 summer, 2 autumn, 3 winter. */
    fun seasonIndex(rule: SeasonRule, sunLongitude: Double, month: Int): Int = when (rule) {
        SeasonRule.SUN_SIGN -> ((((sunLongitude % 360) + 360) % 360) / 90).toInt() % 4
        SeasonRule.CALENDAR -> ((month - 3 + 12) % 12) / 3
    }

    data class Inscription(val dayName: String, val planet: String, val hourNumber: Int, val isDay: Boolean, val hourName: String, val hourAngel: String,
                           val dayAngels: List<String>, val season: Season, val king: String, val ministers: List<String>, val wind: String, val perfume: String) {
        /** The middle circle in the book's order; seals are named, not drawn. */
        val middle: List<String> get() = listOf(hourName, hourAngel, "(seal of $hourAngel)") + dayAngels + listOf(season.name) + season.angels +
            listOf(season.headOfSign, season.earth, season.sun, season.moon)
        val outer: List<String> get() = listOf(king) + ministers
    }

    /** [planetaryDayRuler] is the planet of the day running from sunrise; [hourIndex] is 1-24 counted from sunrise (13-24 are the night hours). */
    fun compose(t: Tables, planetaryDayRuler: String, hourIndex: Int, seasonIndex: Int): Inscription {
        require(hourIndex in 1..24) { "hour $hourIndex" }
        val d = t.days.first { it.planet == planetaryDayRuler }
        val isDay = hourIndex <= 12; val n = if (isDay) hourIndex else hourIndex - 12
        val s = t.seasons[seasonIndex]
        return Inscription(d.day, d.planet, n, isDay, if (isDay) t.hourNames[n - 1].first else t.hourNames[n - 1].second, t.hourAngels.getValue(d.day)[hourIndex - 1],
            d.angels, s, d.king, d.ministers, d.wind, d.perfume)
    }
}
