package net.magnum.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * A. M. Janos, The 72 Genii of the Tetragrammaton (record ARCHIVE-BOOK-THE-0022; assets/genii.json from tools/gen_genii.py).
 * Every field is as printed; the book gives no Hebrew letters and no seals. The three rules for finding a genius are the record's
 * computable rules: the 5-degree segment counted from 0° Aries (n = floor(L/5)+1), the 20-minute slot of the clock day
 * (n = floor(t/20)+1), and the printed 5-day date spans. Where the printed list disagrees with a rule (the boundary minute of a slot,
 * a misprinted span) both are given, never silently mended. Correspondence is not identity: the comparison with Moone's The 144 keeps
 * each book's own entry.
 */
object Genii {
    data class Genius(
        val n: Int, val heading: String, val pronunciation: String, val forms: List<String>, val latin: String, val office: String,
        val sign: String, val signAlt: String, val degrees: String, val datesPrinted: String, val timePrinted: String,
        /** start month, start day, end month, end day as printed; [spanOk] false when the printed span cannot be read (end before start). */
        val span: List<Int>, val spanOk: Boolean, val planet: String, val orderNotes: String, val choir: String,
        val psalmPrinted: String, val psalm: Int, val verseFrom: Int, val verseTo: Int, val kjvQuoted: String, val kjvMatchesApp: Boolean?,
        val rudd: String, val hebrew: String, val seal: String, val page: String, val notes: List<String>) {
        val psalmRef: String get() = "Psalm $psalm:$verseFrom" + if (verseTo != verseFrom) "-$verseTo" else ""
        /** The Bardon, Agrippa and Abulafia forms, in the book's order. */
        val formLabels: List<Pair<String, String>> get() = listOf("Bardon", "Agrippa", "Abulafia").zip(forms)
    }
    data class Rule(val name: String, val procedure: String, val example: String, val page: String)
    data class Method(val name: String, val pages: String, val timing: String, val steps: List<String>, val preparation: String, val cautions: List<String>, val notes: String)
    data class Book(val title: String, val author: String, val archiveId: String, val rights: String, val rules: List<Rule>, val disagreements: List<String>,
                    val safety: List<String>, val openQuestions: List<String>, val method: Method?, val gaps: List<String>, val overlaps: List<String>, val genii: List<Genius>) {
        fun byNumber(n: Int): Genius? = genii.getOrNull(n - 1)?.takeIf { it.n == n } ?: genii.firstOrNull { it.n == n }
        val sourceLine: String get() = "$author, $title"
    }

    private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else List(length()) { optString(it) }
    private fun JSONArray?.ints(): List<Int> = if (this == null) emptyList() else List(length()) { optInt(it) }

    fun parse(text: String): Book {
        val o = JSONObject(text); val src = o.getJSONObject("source")
        val g = o.getJSONArray("genii")
        val genii = List(g.length()) { i -> g.getJSONObject(i).let { x ->
            Genius(x.getInt("n"), x.optString("heading"), x.optString("pronunciation"), x.optJSONArray("forms").strings(), x.optString("latin"), x.optString("office"),
                x.optString("sign"), x.optString("sign_alt"), x.optString("degrees"), x.optString("dates_printed"), x.optString("time_printed"),
                x.optJSONArray("span").ints(), x.optBoolean("span_ok", true), x.optString("planet"), x.optString("order_notes"), x.optString("choir"),
                x.optString("psalm_printed"), x.optInt("psalm"), x.optInt("verse_from"), x.optInt("verse_to"), x.optString("kjv_quoted"),
                if (x.isNull("kjv_matches_app") || !x.has("kjv_matches_app")) null else x.optBoolean("kjv_matches_app"),
                x.optString("rudd"), x.optString("hebrew"), x.optString("seal"), x.optString("page"), x.optJSONArray("notes").strings()) } }
        val r = o.optJSONArray("rules") ?: JSONArray()
        val rules = List(r.length()) { i -> r.getJSONObject(i).let { Rule(it.optString("name"), it.optString("procedure"), it.optString("example"), it.optString("page")) } }
        val m = o.optJSONObject("method")?.let { Method(it.optString("name"), it.optString("pages"), it.optString("timing"), it.optJSONArray("steps").strings(),
            it.optString("preparation"), it.optJSONArray("cautions").strings(), it.optString("notes")) }
        return Book(src.optString("title"), src.optString("author"), src.optString("archive_id"), src.optString("rights"), rules,
            o.optJSONArray("disagreements").strings(), o.optJSONArray("safety").strings(), o.optJSONArray("open_questions").strings(), m,
            o.optJSONArray("gaps").strings(), o.optJSONArray("overlaps").strings(), genii)
    }

    @Volatile private var cache: Book? = null
    /** assets/genii.json (built from the owner's mined record; absent in a build without it): null when missing or damaged. */
    fun load(ctx: android.content.Context): Book? = cache ?: runCatching { parse(ctx.assets.open("genii.json").bufferedReader().use { it.readText() }) }.getOrNull()?.also { cache = it }

    private fun norm(x: Double) = ((x % 360.0) + 360.0) % 360.0

    /** The record's 5-degree rule: genius n rules zodiac longitude L when n = floor(L/5)+1, counted from 0° Aries (1..72). */
    fun byLongitude(lon: Double): Int = (norm(lon) / 5.0).toInt().coerceIn(0, 71) + 1

    /** The record's 20-minute rule: n = floor(t/20)+1, t = minutes after midnight (0..1439); slot n starts (n-1)*20 minutes after midnight. */
    fun bySlot(minuteOfDay: Int): Int = (Math.floorMod(minuteOfDay, 1440) / 20) + 1

    /** The slot as the printed list puts a whole minute: #1 is "00:01 - 00:20", #72 "11:41 - 00:00", so the boundary minute (00:20, 00:40 ...)
     *  belongs to the slot that ends there and 00:00 to #72. Differs from [bySlot] only on a boundary minute. */
    fun bySlotPrinted(minuteOfDay: Int): Int { val m = Math.floorMod(minuteOfDay, 1440); return if (m == 0) 72 else (m + 19) / 20 }

    /** The record's choir rule: index floor((n-1)/8), 0 Seraphim (Keter) .. 8 Angels (Yesod). */
    val CHOIRS = listOf("Seraphim (Keter)", "Cherubim (Chokmah)", "Thrones (Binah)", "Dominions (Chesed)", "Powers (Tipheret)", "Virtues (Gevurah)",
        "Principalities (Netzach)", "Archangels (Hod)", "Angels (Yesod)")
    fun choir(n: Int): String = CHOIRS[((n - 1) / 8).coerceIn(0, 8)]

    /** The genius or genii whose printed date span holds a day, and how it was found. */
    data class DateHit(val numbers: List<Int>, val how: String)

    /**
     * The printed 5-day spans (the faithful method, the record says). A date two printed spans hold returns both. A date no readable span
     * holds (the misprinted "Jan 26-20" of #62 leaves 26-30 January uncovered; 29 February is in no span) goes to the genius whose printed
     * span starts last on or before it, and [DateHit.how] says so.
     */
    fun byDate(genii: List<Genius>, month: Int, day: Int): DateHit {
        val key = month * 100 + day
        val hits = genii.filter { g -> g.spanOk && g.span.size == 4 && key in (g.span[0] * 100 + g.span[1])..(g.span[2] * 100 + g.span[3]) }.map { it.n }
        if (hits.size == 1) return DateHit(hits, "by the printed dates")
        if (hits.size > 1) return DateHit(hits, "two printed spans overlap on this date; both are given")
        val starts = genii.filter { it.span.size == 4 }.map { (it.span[0] * 100 + it.span[1]) to it }
        val g = (starts.filter { it.first <= key }.maxByOrNull { it.first } ?: starts.maxByOrNull { it.first })?.second
            ?: return DateHit(emptyList(), "no printed span")
        val why = if (!g.spanOk) "the printed span of #${g.n} reads \"${g.datesPrinted}\" (end before start); taken as running to the next printed start"
            else "no printed span holds this date; the genius whose printed span starts last before it"
        return DateHit(listOf(g.n), why)
    }

    /** A loose key for comparing a name across books (letters only, lower case, j read as i, v as u). */
    fun nameKey(s: String): String = s.lowercase().filter { it.isLetter() }.replace('j', 'i').replace('v', 'u')
}
