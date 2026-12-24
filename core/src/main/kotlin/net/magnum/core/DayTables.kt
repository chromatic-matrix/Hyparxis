package net.magnum.core

import org.json.JSONObject

/**
 * Three tables of days and hours as two of the owner's books give them (tools/gen_day_tables.py -> day_tables.json, each tested there against the printed pages):
 * the Key of Solomon's 24 hours from midnight with their names, planets and angels (rows 5 and 12 corrected, by the owner's choice);
 * the seven letters of the days with their Names and lettered squares (Shams al-Ma'arif, ch. 13); and casting a number (ch. 34).
 */
object DayTables {
    val DAYS = listOf("Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday")
    data class Hour(val n: Int, val name: String, val planet: String, val angel: String, /** what the copy prints for this row, when it was corrected */ val printed: String)
    data class DayLetter(val day: String, val letter: String, val letterName: String, val name: String, val planet: String, val page: String, val square: List<List<String>>, val printed: List<List<String>>, val differs: Int)
    data class Tide(val rune: String, val fromMonth: Int, val fromDay: Int, val toMonth: Int, val toDay: Int, /** minutes after midnight when its tide of the day begins; it lasts ninety minutes */ val begins: Int)
    data class Cast(val n: Long, val sign: String, val day: String, val planet: String, val king: String, val mansion: Int, val element: String, val incense: String)
    class Data(val keySource: String, private val order: List<String>, private val ruler: Map<String, String>, private val angel: Map<String, String>, val hourNames: List<String>, private val corrected: Map<Int, Map<String, String>>, val keyNote: String,
               val lettersSource: String, val letters: List<DayLetter>, val lettersNote: String, val runesSource: String, val tides: List<Tide>, val runesNote: String, val castSource: String, val castExample: String, private val kings: Map<Int, String>, private val elements: List<String>, private val incense: List<String>, val castNote: String) {
        /** The planet of hour [h] (1 to 24, counted from midnight as the Key's table is laid out) on [day]: the Chaldean order, the day's ruler on the sixth hour. */
        fun planet(day: String, h: Int): String = order[Math.floorMod(order.indexOf(ruler.getValue(day)) + h - 6, 7)]
        fun hours(day: String): List<Hour> = (1..24).map { h -> val p = planet(day, h); Hour(h, hourNames[h - 1], p, angel.getValue(p), corrected[h]?.get(day).orEmpty()) }
        /** The hour of the Key's table for a clock time: hour 1 runs from midnight to one o'clock. */
        fun hourAt(clockHour: Int): Int = clockHour.coerceIn(0, 23) + 1
        /** The rune whose tide of the year holds [date] (Rune Might, Table 12.1). */
        fun yearRune(date: java.time.LocalDate): Tide { val k = date.monthValue * 100 + date.dayOfMonth
            return tides.first { t -> val a = t.fromMonth * 100 + t.fromDay; val b = t.toMonth * 100 + t.toDay; if (a <= b) k in a..b else k >= a || k <= b } }
        /** The rune whose tide of the day holds the clock time: sixteen tides of an hour and a half, the first from midnight. */
        fun dayRune(time: java.time.LocalTime): Tide = tides[(time.hour * 60 + time.minute) / 90]
        private fun rem(n: Long, by: Int): Int = Math.floorMod(n, by.toLong()).toInt().let { if (it == 0) by else it }
        fun cast(n: Long): Cast { val d = rem(n, 7); val day = DAYS[d - 1]
            return Cast(n, SIGNS[rem(n, 12) - 1], day, ruler.getValue(day), kings[d].orEmpty(), rem(n, 28), elements[rem(n, 4) - 1], incense[rem(n, 3) - 1]) }
    }
    val SIGNS = listOf("Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces")
    fun parse(json: String): Data { val o = JSONObject(json); val k = o.getJSONObject("key"); val l = o.getJSONObject("letters"); val c = o.getJSONObject("cast")
        fun strs(a: org.json.JSONArray) = (0 until a.length()).map { a.getString(it) }
        fun map(x: JSONObject) = x.keys().asSequence().associateWith { x.getString(it) }
        fun grid(a: org.json.JSONArray) = (0 until a.length()).map { strs(a.getJSONArray(it)) }
        val cor = k.getJSONObject("corrected"); val days = l.getJSONArray("days")
        return Data(k.getString("source"), strs(k.getJSONArray("order")), map(k.getJSONObject("ruler")), map(k.getJSONObject("angel")), strs(k.getJSONArray("names")), cor.keys().asSequence().associate { it.toInt() to map(cor.getJSONObject(it)) }, k.getString("note"),
            l.getString("source"), (0 until days.length()).map { days.getJSONObject(it).let { d -> DayLetter(d.getString("day"), d.getString("letter"), d.getString("letter_name"), d.getString("name"), d.getString("planet"), d.getString("page"), grid(d.getJSONArray("square")), grid(d.getJSONArray("printed")), d.getInt("differs")) } }, l.getString("note"),
            o.getJSONObject("runes").getString("source"), o.getJSONObject("runes").getJSONArray("tides").let { t -> (0 until t.length()).map { t.getJSONObject(it).let { x -> Tide(x.getString("rune"), x.getJSONArray("from").getInt(0), x.getJSONArray("from").getInt(1), x.getJSONArray("to").getInt(0), x.getJSONArray("to").getInt(1), x.getInt("begins")) } } }, o.getJSONObject("runes").getString("note"),
            c.getString("source"), c.getString("example"), c.getJSONObject("kings").let { x -> x.keys().asSequence().associate { it.toInt() to x.getString(it) } }, strs(c.getJSONArray("elements")), strs(c.getJSONArray("incense")), c.getString("note")) }
    @Volatile private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("day_tables.json").bufferedReader().use { it.readText() }).also { kept = it }
}
