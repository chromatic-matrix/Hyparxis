package net.magnum.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZonedDateTime

/**
 * Native homes for what the old Magus web pages kept in the WebView's storage (practice.html "mp.*", cosmos.html "cosmos.*"),
 * in the same shapes, so nothing is lost when the data moves (see WebImport).
 *  - Habits: the thirteen daily practices of practice.html, per date: 2 = done, 1 = the minimum, absent = not done.
 *  - Minutes: ritual minutes per date (practice.html counter "mins").
 *  - Palaces: memory palaces (cosmos.html "palaces"): name -> ordered loci {l: locus, i: item, m: image or story}.
 */
object Habits {
    val LIST = listOf("dawn" to "Dawn adoration + QC/LBRP", "affirm" to "Affirmations + statement of intent", "study" to "Study block",
        "alpha" to "Alphabet / Anki", "energy" to "Energy: breath, mudra, element", "work" to "Work anchors (mantra + micro-practices)",
        "evening" to "Evening meditation", "mental" to "Bardon mental exercise", "journal" to "Journal + review + gratitude",
        "bed" to "Bedtime autosuggestion", "body" to "Body training", "biz" to "One business action", "money" to "Spending logged")
    private fun p(ctx: Context) = ctx.getSharedPreferences("practice_habits", Context.MODE_PRIVATE)
    fun all(ctx: Context): JSONObject = runCatching { JSONObject(p(ctx).getString("habits", "{}") ?: "{}") }.getOrDefault(JSONObject())
    fun saveAll(ctx: Context, h: JSONObject) { p(ctx).edit().putString("habits", h.toString()).apply() }
    fun value(h: JSONObject, day: LocalDate, key: String): Int = h.optJSONObject(day.toString())?.optInt(key, 0) ?: 0
    fun set(ctx: Context, day: LocalDate, key: String, v: Int) {
        val h = all(ctx); val d = h.optJSONObject(day.toString()) ?: JSONObject()
        if (v > 0) d.put(key, v) else d.remove(key)
        if (d.length() == 0) h.remove(day.toString()) else h.put(day.toString(), d); saveAll(ctx, h)
    }
    /** Days in a row with the habit done or at its minimum, ending at [today] (or yesterday if today is still open). */
    fun streak(h: JSONObject, key: String, today: LocalDate): Int {
        var d = if (value(h, today, key) > 0) today else today.minusDays(1); var n = 0
        while (value(h, d, key) > 0 && n < 3660) { n++; d = d.minusDays(1) }
        return n
    }
    /** The day's score as practice.html counted it: done 1, minimum 0.5, over all habits. */
    fun score(h: JSONObject, day: LocalDate): Double = LIST.sumOf { (k, _) -> when (value(h, day, k)) { 2 -> 1.0; 1 -> 0.5; else -> 0.0 } } / LIST.size

    // ritual minutes per date
    fun minutes(ctx: Context): JSONObject = runCatching { JSONObject(p(ctx).getString("mins", "{}") ?: "{}") }.getOrDefault(JSONObject())
    fun addMinutes(ctx: Context, day: LocalDate, m: Int) { val o = minutes(ctx); o.put(day.toString(), o.optInt(day.toString(), 0) + m); p(ctx).edit().putString("mins", o.toString()).apply() }
    fun saveMinutes(ctx: Context, o: JSONObject) { p(ctx).edit().putString("mins", o.toString()).apply() }

    /** Share of days the habit was kept, grouped by a label of the day (weekday, day ruler or Moon phase). */
    fun rateBy(h: JSONObject, days: List<LocalDate>, label: (LocalDate) -> String): Map<String, Double> =
        days.groupBy(label).mapValues { (_, ds) -> ds.sumOf { score(h, it) } / ds.size }
}

object Palaces {
    private fun p(ctx: Context) = ctx.getSharedPreferences("memory_palaces", Context.MODE_PRIVATE)
    fun all(ctx: Context): JSONObject = runCatching { JSONObject(p(ctx).getString("palaces", "{}") ?: "{}") }.getOrDefault(JSONObject())
    fun saveAll(ctx: Context, o: JSONObject) { p(ctx).edit().putString("palaces", o.toString()).apply() }
    data class Locus(val locus: String, val item: String, val image: String)
    fun loci(o: JSONObject, name: String): List<Locus> = o.optJSONArray(name)?.let { a -> (0 until a.length()).mapNotNull { a.optJSONObject(it) }
        .map { Locus(it.optString("l"), it.optString("i"), it.optString("m")) } } ?: emptyList()
    fun put(ctx: Context, name: String, loci: List<Locus>) { val o = all(ctx)
        o.put(name, JSONArray(loci.map { JSONObject().put("l", it.locus).put("i", it.item).put("m", it.image) })); saveAll(ctx, o) }
    fun delete(ctx: Context, name: String) { val o = all(ctx); o.remove(name); saveAll(ctx, o) }
}

/**
 * One-time, copy-first move of the old web pages' stored data into the native stores. The raw storage is kept in a file
 * (web_storage_backup.json in app-private files) and the WebView's own copy is never deleted. Merging never overwrites
 * native data: a habit already set natively for a date wins; a ledger entry is skipped if the journal already has it.
 */
object WebImport {
    data class Result(val habitsDays: Int, val minutesDays: Int, val palaces: Int, val ledger: Int)
    private fun parse(raw: JSONObject, key: String): Any? = raw.optString(key, "").takeIf { it.isNotBlank() }?.let { s ->
        runCatching { if (s.trim().startsWith("[")) JSONArray(s) else JSONObject(s) }.getOrNull() }

    fun done(ctx: Context): Boolean = ctx.getSharedPreferences("web_import", Context.MODE_PRIVATE).getBoolean("done", false)

    /** [raw]: every localStorage key -> its string value, as the export page reads them. */
    fun apply(ctx: Context, raw: JSONObject, eng: AstroEngine = AstroEngine()): Result {
        runCatching { java.io.File(ctx.filesDir, "web_storage_backup.json").writeText(raw.toString()) }
        var hd = 0; var md = 0; var pl = 0; var lg = 0
        (parse(raw, "mp.habits") as? JSONObject)?.let { web -> val h = Habits.all(ctx)
            web.keys().forEach { d -> val w = web.optJSONObject(d) ?: return@forEach; val n = h.optJSONObject(d) ?: JSONObject()
                var changed = false; w.keys().forEach { k -> if (!n.has(k) && w.optInt(k, 0) > 0) { n.put(k, w.optInt(k)); changed = true } }
                if (changed) { h.put(d, n); hd++ } }
            Habits.saveAll(ctx, h) }
        (parse(raw, "mp.mins") as? JSONObject)?.let { web -> val m = Habits.minutes(ctx)
            web.keys().forEach { d -> if (!m.has(d) && web.optInt(d, 0) > 0) { m.put(d, web.optInt(d)); md++ } }; Habits.saveMinutes(ctx, m) }
        (parse(raw, "cosmos.palaces") as? JSONObject)?.let { web -> val o = Palaces.all(ctx)
            web.keys().forEach { k -> if (!o.has(k) && (web.optJSONArray(k)?.length() ?: 0) > 0) { o.put(k, web.getJSONArray(k)); pl++ } }; Palaces.saveAll(ctx, o) }
        (parse(raw, "mp.ledger") as? JSONArray)?.let { web -> val have = PracticeLog.all(ctx).map { it.at.toLocalDate().toString() + "|" + it.title }.toSet()
            for (i in 0 until web.length()) { val e = web.optJSONObject(i) ?: continue
                val date = runCatching { LocalDate.parse(e.optString("d")) }.getOrNull() ?: continue
                val title = listOf(e.optString("p"), e.optString("m")).filter { it.isNotBlank() }.joinToString(": ").ifBlank { "Working" }
                if ("$date|$title" in have) continue
                val at = date.atTime(12, 0).atZone(Settings.current.zone)
                val notes = "Intent: " + e.optString("i") + " (from the old Results ledger)"
                val entry = PracticeLog.log(ctx, title, null, 0, notes = notes, at = at, eng = eng)
                val rating = e.opt("s")?.toString()?.takeIf { it.isNotBlank() }
                val outcome = listOfNotNull(e.optString("r").takeIf { it.isNotBlank() }, rating?.let { "rating $it/5" }, e.optString("rd").takeIf { it.isNotBlank() }?.let { "result on $it" }).joinToString(" · ")
                if (outcome.isNotBlank()) PracticeLog.setOutcome(ctx, entry.at, outcome)
                lg++ } }
        ctx.getSharedPreferences("web_import", Context.MODE_PRIVATE).edit().putBoolean("done", true).putString("summary", "$hd habit days, $md minute days, $pl palaces, $lg ledger entries").apply()
        return Result(hd, md, pl, lg)
    }
    fun summary(ctx: Context): String = ctx.getSharedPreferences("web_import", Context.MODE_PRIVATE).getString("summary", "") ?: ""
}

/**
 * The timeline of the coming days (from cosmos.html's timeline, computed live instead of from a precomputed file):
 * elections, New and Full Moons, Deipnon and Noumenia (CalendarExport), plus sign ingresses and stations of the planets.
 * Ingresses and stations are found by the day (noon positions), so their date is exact to the day, not the hour.
 */
object Timeline {
    data class Item(val at: ZonedDateTime, val kind: String, val title: String, val detail: String)
    private fun norm(x: Double) = ((x % 360) + 360) % 360
    fun planetEvents(eng: AstroEngine, from: ZonedDateTime, days: Int): List<Item> {
        val out = ArrayList<Item>()
        val noon = from.toLocalDate().atTime(12, 0).atZone(from.zone)
        val ps = listOf("Mercury", "Venus", "Mars", "Jupiter", "Saturn", "Sun")
        var prev = ps.associateWith { eng.longitude(it, eng.time(noon.minusDays(1))) }
        var prevMove = ps.associateWith { norm(prev.getValue(it) - eng.longitude(it, eng.time(noon.minusDays(2))) + 180) - 180 }
        for (i in 0..days) {
            val t = noon.plusDays(i.toLong()); val now = ps.associateWith { eng.longitude(it, eng.time(t)) }
            for (p in ps) {
                val a = prev.getValue(p); val b = now.getValue(p); val move = norm(b - a + 180) - 180
                if ((a / 30).toInt() != (b / 30).toInt()) out += Item(t, "Ingress", "$p enters ${SIGNS[(b / 30).toInt() % 12]}" + if (move < 0) " (retrograde)" else "", "By the day: noon positions")
                if (p != "Sun" && prevMove.getValue(p) * move < 0) out += Item(t, "Station", "$p stations " + if (move < 0) "retrograde" else "direct", "at ${Houses.fmt(b)}, by the day")
            }
            prevMove = ps.associateWith { p -> norm(now.getValue(p) - prev.getValue(p) + 180) - 180 }; prev = now
        }
        return out
    }
    /** Moon sign ingresses and void-of-course windows, found from the engine's Moon state each day (exact times). */
    fun moonEvents(eng: AstroEngine, from: ZonedDateTime, days: Int): List<Item> {
        val out = LinkedHashMap<String, Item>(); val end = from.plusDays(days.toLong())
        var t = from
        while (t.isBefore(end)) {
            val m = runCatching { eng.moon(t) }.getOrNull() ?: break
            if (m.nextIngress.isBefore(end)) out.getOrPut("in" + m.nextIngress.toEpochSecond() / 60) {
                Item(m.nextIngress, "Moon", "Moon enters ${SIGNS[((m.longitude / 30).toInt() + 1) % 12]}", "") }
            m.void?.let { v -> if (v.end.isAfter(from) && v.start.isBefore(end)) out.getOrPut("void" + v.start.toEpochSecond() / 60) {
                Item(v.start, "Void", "Moon void of course until " + v.end.format(java.time.format.DateTimeFormatter.ofPattern("EEE h:mm a")),
                    listOfNotNull(v.lastAspect?.let { "Last aspect: $it" }, "Next sign: ${v.nextSign}").joinToString(" · ")) } }
            t = if (m.nextIngress.isAfter(t)) m.nextIngress.plusMinutes(5) else t.plusHours(12)
        }
        return out.values.toList()
    }
    /**
     * Transits to the natal points: the day a slow planet (Sun, Mars, Jupiter, Saturn) perfects a Ptolemaic aspect
     * (0, 60, 90, 120, 180 degrees) to a natal point, found by the sign change of the signed distance between noon positions.
     */
    fun transitEvents(eng: AstroEngine, from: ZonedDateTime, days: Int, natal: Map<String, Double>): List<Item> {
        if (natal.isEmpty()) return emptyList()
        val out = ArrayList<Item>(); val noon = from.toLocalDate().atTime(12, 0).atZone(from.zone)
        val movers = listOf("Sun", "Mars", "Jupiter", "Saturn"); val aspects = listOf(0.0 to "conjunct", 60.0 to "sextile", 90.0 to "square", 120.0 to "trine", 180.0 to "opposite")
        fun d(l: Double, target: Double) = norm(l - target + 180) - 180
        var prev = movers.associateWith { eng.longitude(it, eng.time(noon.minusDays(1))) }
        for (i in 0..days) { val t = noon.plusDays(i.toLong()); val now = movers.associateWith { eng.longitude(it, eng.time(t)) }
            for (p in movers) for ((n, nl) in natal) for ((ang, name) in aspects) for (target in (if (ang == 0.0 || ang == 180.0) listOf(nl + ang) else listOf(nl + ang, nl - ang))) {
                val a = d(prev.getValue(p), target); val b = d(now.getValue(p), target)
                if (kotlin.math.abs(a) < 10 && kotlin.math.abs(b) < 10 && (a == 0.0 || a * b < 0)) out += Item(t, "Transit", "$p $name natal $n", "Exact by the day; natal $n at ${Houses.fmt(nl)}")
            }
            prev = now }
        return out
    }
    fun events(eng: AstroEngine, from: ZonedDateTime, days: Int = 30): List<Item> {
        val cal = runCatching { CalendarExport.events(eng, from, days) }.getOrDefault(emptyList()).map { e ->
            val kind = when { e.title.startsWith("Election") -> "Election"; e.title.contains("Moon") -> "Lunation"; else -> "Lunar month" }
            Item(e.start, kind, e.title, e.description.lineSequence().firstOrNull() ?: "") }
        val natal = if (Natal.isSet) runCatching { Natal.points(eng) }.getOrDefault(emptyMap()) else emptyMap()
        return (cal + planetEvents(eng, from, days) + moonEvents(eng, from, days) + transitEvents(eng, from, days, natal)).sortedBy { it.at }
    }
}
