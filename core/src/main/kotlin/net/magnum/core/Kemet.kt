package net.magnum.core

import android.database.Cursor
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.MonthDay
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.floor

/**
 * Kemet: the temple calendar, hours, ceremonies, Neteru and tables of Rosemary Clark, The Sacred Magic of Ancient Egypt (Llewellyn 2003),
 * record ARCHIVE-BOOK-HGA-0003, tables kemet_* (tools/gen_kemet.py). The book is in copyright: steps are the record's restatement,
 * spoken parts are anchors only (slot, opening words, length, page).
 *
 * The app adds only arithmetic, each piece named where it is shown:
 *  - the season by the Sun's tropical sign (computed), or by Table 13's printed sidereal dates (the book, p. 121: purists use sidereal);
 *  - the lunar day by Table 9's twelve degrees of elongation a day, read as day n = elongation up to n x 12 degrees (the app's reading);
 *  - the Moon's quarter by 90 degrees of elongation (the app's reading of Figure 30);
 *  - the lunar month: month 1 from the first New Moon (conjunction) after Table 13's printed heliacal rising of Sopdet (August 3), one
 *    month per New Moon to month 12, then Djehutet (month 0) until the next year begins (the app's reckoning of the rule on p. 90);
 *  - the hour: twelve unequal hours of day and of night, as the book says hours are calculated (as planetary hours, p. 121).
 * Pages: the record gives PDF pages of the scan; book page = PDF page minus 34 from PDF 37 (the record's rule).
 */
object Kemet {
    const val BOOK = "Rosemary Clark, The Sacred Magic of Ancient Egypt (2003)"
    const val APP_CAUTION = "the app's caution, not the book's"
    const val UNSURE = "unsure in the source record"

    data class Anchor(val slot: String, val purpose: String, val opening: String, val length: String, val page: String, val bookPage: String)
    data class Rite(val id: Int, val name: String, val category: String, val season: String, val purpose: String, val timing: String, val place: String,
                    val materials: String, val preparation: String, val steps: List<String>, val words: List<String>, val spoken: List<Anchor>,
                    val pages: String, val bookPages: String, val flag: String, val cautions: List<String>, val hazard: String, val substitute: String,
                    val withheld: String, val notes: String, val unsure: List<String>) {
        /** Behind the app's "Show flagged workings" switch: the record flags it as baneful or coercive. */
        val flagged: Boolean get() = flag.isNotBlank()
    }
    data class Cited(val text: String, val page: String)
    data class Deity(val id: Int, val name: String, val sources: String, val family: String, val principle: String, val function: String,
                     val roles: List<Cited>, val epithets: List<Cited>, val correspondences: List<Cited>, val dekans: List<Cited>, val page: String,
                     val bookPage: String, val unsure: List<String>)
    data class TimeRow(val id: Int, val kind: String, val ord: Int, val name: String, val egyptian: String, val sign: String, val deity: String,
                       val startMd: String, val endMd: String, val altMd: String, val value: Double?, val detail: String, val page: String,
                       val bookPage: String, val unsure: String)
    data class BookTable(val id: Int, val name: String, val page: String, val bookPage: String, val columns: List<String>, val rows: List<List<String>>,
                         val unsure: List<String>)
    data class Data(val rites: List<Rite>, val deities: List<Deity>, val times: List<TimeRow>, val tables: List<BookTable>, val meta: Map<String, String>)
    /** One dated observance from today: what the book (or the app's reckoning) puts on that date. */
    data class Upcoming(val date: LocalDate, val title: String, val note: String, val page: String, val unsure: String)
    /** The lunar month by the app's reckoning: [month] 1-12, or 0 for Djehutet; [since] the New Moon that began it. */
    data class LunarMonth(val month: Int, val since: ZonedDateTime, val yearStart: ZonedDateTime, val nextYearStart: ZonedDateTime)

    // ---------------- pure helpers

    /** "p. 198-201 (PDF 232-235)"; front matter has no book page: "PDF p. 9". */
    fun pageLabel(page: String, bookPage: String): String = when {
        page.isBlank() -> "no page in the record"
        bookPage.isBlank() -> "PDF p. $page"
        else -> "p. $bookPage (PDF $page)"
    }

    /** Book page(s) for the record's PDF page(s): minus 34 from PDF 37 ("232-235" -> "198-201"); blank for front matter or no page. */
    fun bookPageOf(pdf: String): String {
        val nums = Regex("\\d+").findAll(pdf).map { it.value.toInt() }.toList()
        if (nums.isEmpty() || nums.any { it < 37 }) return ""
        val out = nums.map { (it - 34).toString() }
        return if (pdf.contains('-') && out.size == 2) out.joinToString("-") else out.joinToString(", ")
    }
    /** [pageLabel] for a PDF page the record gives alone. */
    fun pageOf(pdf: String): String = pageLabel(pdf, bookPageOf(pdf))

    /** "03-21" -> March 21; null when blank or not of that form. */
    fun md(s: String): MonthDay? = runCatching { val p = s.trim().split('-'); MonthDay.of(p[0].toInt(), p[1].toInt()) }.getOrNull()

    /** The next date on or after [from] with month-day [m] (29 February falls to 1 March in other years). */
    fun nextOn(m: MonthDay, from: LocalDate): LocalDate {
        fun at(y: Int): LocalDate = if (m.isValidYear(y)) m.atYear(y) else LocalDate.of(y, 3, 1)
        val d = at(from.year); return if (d.isBefore(from)) at(from.year + 1) else d
    }

    /** Lunar day 1-30 by Table 9: day n reaches n x 12 degrees of elongation (the app's reading: day n = elongation in ((n-1) x 12, n x 12]). */
    fun lunarDay(elongation: Double): Int { val e = ((elongation % 360.0) + 360.0) % 360.0; return ceil(e / 12.0).toInt().coerceIn(1, 30) }

    /** Quarter 1-4 of the lunation by 90 degrees of elongation (the app's reading of Figure 30). */
    fun lunarQuarter(elongation: Double): Int { val e = ((elongation % 360.0) + 360.0) % 360.0; return (floor(e / 90.0).toInt() + 1).coerceIn(1, 4) }

    /** The twelve zodiac seasons of Table 13 (Sopdet's epagomenal row left out: it has no sign). */
    fun seasons(times: List<TimeRow>): List<TimeRow> = times.filter { it.kind == "season" && it.sign.isNotBlank() }.sortedBy { it.ord }
    fun seasonOfSign(times: List<TimeRow>, sign: String): TimeRow? = seasons(times).firstOrNull { it.sign == sign }

    /** The season whose printed ingress date (tropical, or [sidereal]) is the latest on or before [date], counting round the year. */
    fun seasonByDate(times: List<TimeRow>, date: LocalDate, sidereal: Boolean): TimeRow? {
        val dated = seasons(times).mapNotNull { r -> md(if (sidereal) r.altMd else r.startMd)?.let { it to r } }
        if (dated.isEmpty()) return null
        val today = MonthDay.from(date)
        return (dated.filter { !it.first.isAfter(today) }.maxByOrNull { it.first } ?: dated.maxByOrNull { it.first })?.second
    }

    fun ofKind(times: List<TimeRow>, kind: String): List<TimeRow> = times.filter { it.kind == kind }.sortedBy { it.ord }

    /** Read a JSON object kept in a row's detail ("{}" when the detail is plain text). */
    fun detailMap(r: TimeRow): Map<String, String> = runCatching { val o = JSONObject(r.detail); o.keys().asSequence().associateWith { o.optString(it) } }.getOrDefault(emptyMap())

    /** Dated observances from [today] for [days] days, from the printed dates only (seasons, Figure 36, the Suggested Program, dated rules). */
    fun upcoming(times: List<TimeRow>, today: LocalDate, days: Long = 366): List<Upcoming> {
        val out = mutableListOf<Upcoming>()
        fun add(m: MonthDay?, title: String, note: String, r: TimeRow) { if (m != null) out += Upcoming(nextOn(m, today), title, note, pageLabel(r.page, r.bookPage), r.unsure) }
        for (r in seasons(times)) {
            add(md(r.startMd), "Season of ${r.deity} begins (${r.sign}, tropical date)", "Table 13's tropical ingress; the Iru ceremony of ${r.deity} may be held at the ingress", r)
            add(md(r.altMd), "Season of ${r.deity} begins (${r.sign}, sidereal date)", "Table 13's sidereal ingress, the date the book says purists use", r)
        }
        for (r in ofKind(times, "solar_point")) add(md(r.startMd), r.name, "Figure 36's printed date", r)
        for (r in ofKind(times, "observance")) add(md(r.startMd), r.name, r.detail, r)
        for (r in ofKind(times, "program_month")) add(md(r.startMd), "Suggested Program: ${r.name} (this month's Heb)", r.detail, r)
        val end = today.plusDays(days)
        return out.filter { !it.date.isAfter(end) }.sortedWith(compareBy({ it.date }, { it.title }))
    }

    /** The lunar month by the app's reckoning from the printed heliacal rising of Sopdet ([heliacal], Table 13: August 3). */
    fun lunarMonth(eng: AstroEngine, now: ZonedDateTime, heliacal: MonthDay): LunarMonth {
        fun yearStartAfter(year: Int): ZonedDateTime {
            val d = if (heliacal.isValidYear(year)) heliacal.atYear(year) else LocalDate.of(year, 3, 1)
            return eng.nextPhase(d.atStartOfDay(eng.place.zone), 0.0)
        }
        var start = yearStartAfter(now.year)
        if (now.isBefore(start)) start = yearStartAfter(now.year - 1)
        val next = yearStartAfter(start.year + 1).let { if (!it.isAfter(start)) yearStartAfter(start.year + 2) else it }
        var month = 1; var since = start
        while (true) {
            val nm = eng.nextPhase(since.plusDays(1), 0.0)
            if (nm.isAfter(now) || !nm.isBefore(next)) break
            since = nm; month++
        }
        return LunarMonth(if (month <= 12) month else 0, since, start, next)
    }

    /** Next exact New Moon, the start of lunar day 8 (Table 9's Six Day Feast row, 84 degrees), the Full Moon and the start of day 16
     *  (Fourteen Day Feast row, 180 degrees, the same instant), from [now]. */
    fun lunarUpcoming(eng: AstroEngine, now: ZonedDateTime, times: List<TimeRow>): List<Pair<ZonedDateTime, Upcoming>> {
        val t9 = ofKind(times, "lunar_day"); val t9p = t9.firstOrNull()?.let { pageLabel(it.page, it.bookPage) } ?: ""
        val newM = eng.nextPhase(now, 0.0); val full = eng.nextPhase(now, 180.0); val six = eng.nextPhase(now, 84.0)
        fun sign(z: ZonedDateTime) = SIGNS[floor(eng.longitude("Moon", eng.time(z)) / 30.0).toInt().coerceIn(0, 11)]
        return listOf(
            newM to Upcoming(newM.toLocalDate(), "New Moon (Moon in ${sign(newM)}, tropical)", "conjunction; the book counts the month from the first visible crescent (p. 86, PDF 120)", t9p, ""),
            six to Upcoming(six.toLocalDate(), "Lunar day 8 begins: Six Day Feast (Table 9)", "Table 9 places the Six Day Feast at day 8 (96 degrees); the day begins at 84 degrees by the app's reading", t9p, ""),
            full to Upcoming(full.toLocalDate(), "Full Moon (Moon in ${sign(full)}, tropical); day 16, Fourteen Day Feast, follows", "the Communion rite of a season is reserved for its Full Moon (p. 122, PDF 156)", t9p, ""),
        ).sortedBy { it.first }
    }

    // ---------------- readers (call off the main thread)

    private fun s(c: Cursor, i: Int): String = if (c.isNull(i)) "" else c.getString(i)
    private fun hasTable(core: CoreDb, t: String): Boolean = core.db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(t)).use { it.moveToFirst() }
    private fun strings(json: String): List<String> = runCatching { val a = JSONArray(json); (0 until a.length()).map { a.optString(it) } }.getOrDefault(emptyList())
    private fun cited(json: String): List<Cited> = runCatching { val a = JSONArray(json)
        (0 until a.length()).map { val o = a.optJSONObject(it); if (o == null) Cited(a.optString(it), "") else Cited(o.optString("text"), o.optString("page")) } }.getOrDefault(emptyList())
    private fun anchors(json: String): List<Anchor> = runCatching { val a = JSONArray(json)
        (0 until a.length()).map { val o = a.getJSONObject(it); Anchor(o.optString("slot"), o.optString("purpose"), o.optString("opening_words"), o.optString("length"), o.optString("page"), o.optString("book_page")) } }
        .getOrDefault(emptyList())
    private fun rows(json: String): List<List<String>> = runCatching { val a = JSONArray(json)
        (0 until a.length()).map { i -> val r = a.getJSONArray(i); (0 until r.length()).map { r.optString(it) } } }.getOrDefault(emptyList())

    /** Whether this build's database carries the kemet_* tables. */
    fun available(core: CoreDb): Boolean = hasTable(core, "kemet_rite")

    fun rites(core: CoreDb): List<Rite> = if (!hasTable(core, "kemet_rite")) emptyList() else
        core.db.rawQuery("""SELECT id,name,category,season,purpose,timing,place,materials,preparation,steps,words,spoken,pages,book_pages,flag,cautions,hazard,
            substitute,withheld,notes,unsure FROM kemet_rite ORDER BY ord""", null).use { c -> buildList { while (c.moveToNext()) add(Rite(c.getInt(0), s(c, 1), s(c, 2),
            s(c, 3), s(c, 4), s(c, 5), s(c, 6), s(c, 7), s(c, 8), strings(s(c, 9)), strings(s(c, 10)), anchors(s(c, 11)), s(c, 12), s(c, 13), s(c, 14), strings(s(c, 15)),
            s(c, 16), s(c, 17), s(c, 18), s(c, 19), strings(s(c, 20)))) } }

    fun deities(core: CoreDb): List<Deity> = if (!hasTable(core, "kemet_deity")) emptyList() else
        core.db.rawQuery("SELECT id,name,sources,family,principle,function,role,epithets,correspondences,dekans,page,book_page,unsure FROM kemet_deity ORDER BY ord", null).use { c ->
            buildList { while (c.moveToNext()) add(Deity(c.getInt(0), s(c, 1), s(c, 2), s(c, 3), s(c, 4), s(c, 5), cited(s(c, 6)), cited(s(c, 7)), cited(s(c, 8)),
                cited(s(c, 9)), s(c, 10), s(c, 11), strings(s(c, 12)))) } }

    fun times(core: CoreDb): List<TimeRow> = if (!hasTable(core, "kemet_time")) emptyList() else
        core.db.rawQuery("SELECT id,kind,ord,name,egyptian,sign,deity,start_md,end_md,alt_md,value,detail,page,book_page,unsure FROM kemet_time ORDER BY kind, ord", null).use { c ->
            buildList { while (c.moveToNext()) add(TimeRow(c.getInt(0), s(c, 1), c.getInt(2), s(c, 3), s(c, 4), s(c, 5), s(c, 6), s(c, 7), s(c, 8), s(c, 9),
                if (c.isNull(10)) null else c.getDouble(10), s(c, 11), s(c, 12), s(c, 13), s(c, 14))) } }

    fun tables(core: CoreDb): List<BookTable> = if (!hasTable(core, "kemet_table")) emptyList() else
        core.db.rawQuery("SELECT id,name,page,book_page,columns,rows,unsure FROM kemet_table ORDER BY ord", null).use { c ->
            buildList { while (c.moveToNext()) add(BookTable(c.getInt(0), s(c, 1), s(c, 2), s(c, 3), strings(s(c, 4)), rows(s(c, 5)), strings(s(c, 6)))) } }

    fun meta(core: CoreDb): Map<String, String> = if (!hasTable(core, "kemet_meta")) emptyMap() else
        core.db.rawQuery("SELECT key,value FROM kemet_meta", null).use { c -> buildMap { while (c.moveToNext()) put(s(c, 0), s(c, 1)) } }

    /** Everything at once, or null when the build has no kemet_* tables. */
    fun load(core: CoreDb): Data? = if (!available(core)) null else Data(rites(core), deities(core), times(core), tables(core), meta(core))

    /** A JSON array kept in kemet_meta (safety notes, open questions, disagreements). */
    fun metaList(meta: Map<String, String>, key: String): List<String> = strings(meta[key] ?: "[]")

    /** Days from [a] to [b], for "in N days". */
    fun daysBetween(a: LocalDate, b: LocalDate): Long = ChronoUnit.DAYS.between(a, b)
}
