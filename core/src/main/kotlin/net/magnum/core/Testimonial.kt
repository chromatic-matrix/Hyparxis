package net.magnum.core

import org.json.JSONArray
import org.json.JSONObject
import java.time.Duration
import java.time.ZonedDateTime

/**
 * Berengario Ganell, Summa Sacre Magice (1346; ed. Skinner; record ARCHIVE-BOOK-UNC-0035; assets/testimonial.json from tools/gen_testimonial.py).
 * The book's teaching: all things change their names with the season, by day and by night, and by the hour, and the names in force at this moment
 * are called as witnesses (pp. 38-107). This object looks the names up; the words are the source's, the astronomy is the app's.
 */
object Testimonial {
    enum class Season(val key: String, val label: String) { SPRING("spring", "Spring"), SUMMER("summer", "Summer"), AUTUMN("autumn", "Autumn"), WINTER("winter", "Winter") }
    data class Line(val group: String, val what: String, val name: String, val page: String)
    data class Spirit(val name: String, val quarter: String, val appearance: String, val legions: String, val order: String, val office: String, val page: String)
    data class Rite(val name: String, val page: String, val purpose: String, val why: String, val steps: List<String>)
    data class Book(val o: JSONObject) {
        val source: String get() = o.getJSONObject("source").let { it.optString("author") + ". " + it.optString("title") + ". " + it.optString("edition") }
        val spirits: List<Spirit> = o.getJSONArray("spirits").objs { Spirit(it.optString("name"), it.optString("quarter"), it.optString("appearance"), it.optString("legions"), it.optString("former order"), it.optString("office"), it.optString("page")) }
        val rites: List<Rite> = o.getJSONArray("rites").objs { r -> Rite(r.optString("name"), r.optString("page"), r.optString("purpose"), r.optString("why"), r.getJSONArray("steps").let { a -> List(a.length()) { a.getString(it) } }) }
        val theory: List<List<String>> = o.getJSONArray("theory").let { a -> List(a.length()) { i -> a.getJSONArray(i).let { b -> List(b.length()) { b.optString(it) } } } }
        val letters: Map<Char, String> = o.getJSONObject("letters").let { l -> l.keys().asSequence().associate { it[0] to l.getString(it) } }
    }
    private inline fun <T> JSONArray.objs(f: (JSONObject) -> T): List<T> = List(length()) { f(getJSONObject(it)) }
    fun parse(text: String) = Book(JSONObject(text))

    /** Everything the tables need to know about a moment. [weekday] 1 = Monday; [month] 1 = January; [hour] 1..12; [signs] planet -> sign index 0..11. */
    data class Moment(val season: Season, val isDay: Boolean, val hour: Int, val weekday: Int, val month: Int, val lunarDay: Int, val mansion: Int, val signs: Map<String, Int>)

    /** The source's seasons turn on the 24th of March, June, September and December (p. 64). */
    fun seasonByDate(month: Int, day: Int): Season { val n = month * 100 + day
        return when { n in 324..623 -> Season.SPRING; n in 624..923 -> Season.SUMMER; n in 924..1223 -> Season.AUTUMN; else -> Season.WINTER } }
    /** The same quarters by the Sun's entry into Aries, Cancer, Libra and Capricorn (the app's suggestion, not the source's rule). */
    fun seasonBySun(longitude: Double): Season = Season.values()[((((longitude % 360) + 360) % 360) / 90).toInt().coerceIn(0, 3)]
    /** Day of the Moon, 1 to 30: whole days since the exact conjunction, plus one. */
    fun lunarDay(newMoon: ZonedDateTime, now: ZonedDateTime): Int = (Duration.between(newMoon, now).toHours() / 24).toInt().plus(1).coerceIn(1, 30)

    fun moment(eng: AstroEngine, at: ZonedDateTime, bySun: Boolean): Moment {
        val h = eng.currentHour(at); val t = eng.time(at); val day = Daily.planetaryDate(eng, at)
        var nm = eng.nextPhase(at.minusDays(31), 0.0); while (true) { val n = eng.nextPhase(nm.plusDays(1), 0.0); if (n.isAfter(at)) break; nm = n }
        val signs = PLANETS.associateWith { (((eng.longitude(it, t) % 360) + 360) % 360 / 30).toInt() }
        return Moment(if (bySun) seasonBySun(eng.longitude("Sun", t)) else seasonByDate(at.monthValue, at.dayOfMonth), h.isDay, if (h.index > 12) h.index - 12 else h.index,
            day.dayOfWeek.value, at.monthValue, lunarDay(nm, at), (eng.longitude("Moon", t) / (360.0 / 28)).toInt() + 1, signs)
    }
    val PLANETS = listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon")
    val SIGNS = listOf("Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces")
    val DAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    val MONTHS = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

    /** All names in force at [m], in the order of the book's own testimony (pp. 38-56). */
    fun names(b: Book, m: Moment): List<Line> {
        val out = mutableListOf<Line>(); val s = m.season.key; val d = if (m.isDay) "day" else "night"; val o = b.o
        fun add(g: String, w: String, a: JSONArray?) { if (a != null && a.optString(0).isNotBlank()) out += Line(g, w, a.optString(0), a.optString(1)) }
        fun rows(g: String, a: JSONArray, keep: (String) -> Boolean = { true }) = (0 until a.length()).forEach { i -> a.getJSONArray(i).let { r -> if (keep(r.optString(0))) add(g, r.optString(0), JSONArray().put(r.optString(1)).put(r.optString(2))) } }
        add("Hour and day", "Hour ${m.hour} of the $d", o.getJSONObject("hours").getJSONArray(d).optJSONArray(m.hour - 1))
        add("Hour and day", DAYS[m.weekday - 1] + if (m.isDay) "" else " night", o.getJSONObject("week").getJSONObject(s).getJSONArray(d).optJSONArray(m.weekday - 1))
        add("Hour and day", "Angel of ${DAYS[m.weekday - 1]}", o.getJSONArray("week_angels").optJSONArray(m.weekday - 1))
        rows("The holy names of this season", o.getJSONObject("holy").getJSONArray(s))
        val other = if (m.isDay) "night" else "day"
        rows(m.season.label + " and its angels", o.getJSONObject("season").getJSONArray(s)) { !Regex("\\b$other\\b").containsMatchIn(it) || Regex("\\b$d\\b").containsMatchIn(it) }
        add("Month and signs", MONTHS[m.month - 1], o.getJSONObject("months").getJSONArray(s).optJSONArray(m.month - 1))
        SIGNS.forEachIndexed { i, x -> add("Month and signs", x, o.getJSONObject("signs").getJSONObject(s).getJSONArray(d).optJSONArray(i)) }
        rows("Earth, sea, waters and abyss", o.getJSONObject("earth").getJSONArray(s))
        PLANETS.forEach { p ->
            o.getJSONObject("planets").getJSONObject(s).getJSONObject(d).getJSONArray(p).let { a -> (0 until a.length()).forEach { i -> val r = a.getJSONArray(i)
                add("The seven planets", p + r.optString(0).let { if (it.isBlank()) "" else ", $it" }, JSONArray().put(r.optString(1)).put(r.optString(2))) } }
            val sg = m.signs[p] ?: return@forEach
            add("The seven planets", "$p in ${SIGNS[sg]}", o.getJSONObject("planet_sign").getJSONArray(p).optJSONArray(sg)) }
        rows("The four natural winds", o.getJSONObject("winds").getJSONArray(s))
        add("The Moon", "Day ${m.lunarDay} of the Moon", o.getJSONArray("lunar").optJSONArray(m.lunarDay - 1))
        add("The Moon", "Mansion ${m.mansion}", o.getJSONArray("mansions").optJSONArray(m.mansion - 1))
        return out
    }
    fun planetAngels(b: Book, p: String): List<Line> = b.o.getJSONObject("planet_all").getJSONArray(p).let { a -> List(a.length()) { i -> a.getJSONArray(i).let { Line(p, it.optString(0), it.optString(1), it.optString(2)) } } }

    /** The literal revolution (pp. 225-232): the letter's spelled name, then every letter of the last ring replaced by its own spelled name. */
    fun revolutions(b: Book, letter: Char, rings: Int): List<String> {
        val out = mutableListOf(b.letters[letter] ?: return emptyList())
        repeat(rings - 1) { out += out.last().map { c -> b.letters[c] ?: b.letters[BASE[c] ?: c] ?: c.toString() }.joinToString("") }
        return out
    }
    private val BASE = mapOf('ן' to 'נ', 'ך' to 'כ', 'ם' to 'מ', 'ץ' to 'צ')
}
