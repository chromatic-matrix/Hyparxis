package net.magnum.core

import android.database.Cursor
import java.time.LocalDate

/**
 * Angels from Richard Webster, Encyclopedia of Angels (Llewellyn 2009), record ARCHIVE-BOOK-THE-0012, as tools/gen_angels.py writes them
 * (tables angel, angel_corr, angel_rule, angel_invoke, angel_disagreement, angel_meta). A modern encyclopedia's attributions: every value
 * keeps its page, and where the record gives two sources they are both kept. The readers return empty lists when the build has no such
 * table; call them off the main thread. The finding, date and index logic below them is plain Kotlin over the loaded rows.
 */
object Angels {
    data class Angel(val id: Int, val name: String, val variants: String, val kind: String, val recordKind: String, val rank: String, val choir: String,
                     val governs: String, val planet: String, val sign: String, val day: String, val hour: String, val month: String, val element: String,
                     val direction: String, val heaven: String, val sephirah: String, val tarot: String, val mansion: String, val shem: String,
                     val purpose: String, val source: String, val page: String, val flag: String, val flagNote: String, val seeId: Int) {
        /** A fallen angel or a demon: hidden unless "Show fallen angels and demons" is on. */
        val fallen: Boolean get() = kind == "fallen" || kind == "demon" || flag == "fallen"
        /** An entry the record flags as baneful or coercive: follows "Show flagged workings". */
        val flagged: Boolean get() = flag == "coercive"
        /** The 72 numbers (one of the 72 by the birth-date table's order), usually one, two for a name the table gives twice. */
        val shemNumbers: List<Int> get() = shem.split('|').mapNotNull { it.trim().toIntOrNull() }
    }
    data class Corr(val key: String, val value: String, val page: String, val flagged: Boolean)
    data class Rule(val id: Int, val kind: String, val source: String, val from: Int, val to: Int, val names: List<String>, val extra: String,
                    val text: String, val page: String, val spellings: Set<String>)
    data class Invoke(val ritual: String, val purpose: String, val steps: List<String>, val page: String, val flag: String, val cautions: String) {
        val flagged: Boolean get() = flag.contains("coercive") || flag.contains("baneful")
    }
    data class Disagreement(val n: Int, val text: String, val names: List<String>)
    /** What the record's rules give for one date: the guardian table and the entries (side by side), whether they differ, the record's own
     *  logged disagreements about those angels, and the weekday, month, Olympian and Steiner rules for that date. */
    data class DateResult(val date: LocalDate, val table: List<Rule>, val entries: List<Rule>, val differ: Boolean, val logged: List<Disagreement>,
                          val weekday: List<Rule>, val month: List<Rule>, val olympian: List<Rule>, val steiner: List<Rule>)
    data class Today(val date: LocalDate, val weekdayName: String, val monthName: String, val planet: String, val weekdayRules: List<Rule>,
                     val monthRules: List<Rule>, val byWeekday: List<Angel>, val byMonth: List<Angel>, val byPlanet: List<Angel>)

    /** Filterable fields: the label shown and how to read it from an angel. */
    val FILTERS: List<Pair<String, (Angel) -> String>> = listOf(
        "Planet" to { a -> a.planet }, "Day" to { a -> a.day }, "Sign" to { a -> a.sign }, "Month" to { a -> a.month },
        "Element" to { a -> a.element }, "Choir" to { a -> a.choir }, "Kind" to { a -> a.kind })
    /** Cross-indexes built only from stored values. */
    val INDEXES: List<Pair<String, (Angel) -> String>> = listOf(
        "By planet" to { a -> a.planet }, "By day" to { a -> a.day }, "By sign" to { a -> a.sign }, "By heaven" to { a -> a.heaven },
        "By sephirah" to { a -> a.sephirah }, "By Tarot trump" to { a -> a.tarot })
    val WEEKDAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")
    val MONTHS = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")
    private val ORDER = mapOf(
        "Planet" to listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn", "Uranus", "Neptune", "Pluto"),
        "Day" to WEEKDAYS, "Month" to MONTHS,
        "Sign" to listOf("Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"),
        "Element" to listOf("Fire", "Air", "Water", "Earth"), "Kind" to listOf("angel", "archangel", "fallen", "demon", "other"),
        "By planet" to listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn", "Uranus", "Neptune", "Pluto"),
        "By day" to WEEKDAYS,
        "By sign" to listOf("Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces"),
        "By heaven" to listOf("First Heaven", "Second Heaven", "Third Heaven", "Fourth Heaven", "Fifth Heaven", "Sixth Heaven", "Seventh Heaven"),
        "By sephirah" to listOf("Kether", "Chokmah", "Binah", "Chesed", "Geburah", "Tiphareth", "Netzach", "Hod", "Yesod", "Malkuth"))

    fun values(s: String): List<String> = s.split('|').map { it.trim() }.filter { it.isNotEmpty() }
    fun md(d: LocalDate): Int = d.monthValue * 100 + d.dayOfMonth

    // ---- readers ----
    private fun s(c: Cursor, i: Int): String = if (c.isNull(i)) "" else c.getString(i)
    private fun hasTable(core: CoreDb, t: String): Boolean = core.db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(t)).use { it.moveToFirst() }
    fun available(core: CoreDb): Boolean = hasTable(core, "angel") && core.db.rawQuery("SELECT 1 FROM angel LIMIT 1", null).use { it.moveToFirst() }

    @Volatile private var cacheAll: List<Angel>? = null
    @Volatile private var cacheRules: List<Rule>? = null

    /** Every row, main entries and the guardian table's second rows alike (lists show only rows with seeId == 0). */
    fun all(core: CoreDb): List<Angel> = cacheAll ?: (if (!hasTable(core, "angel")) emptyList() else
        core.db.rawQuery("""SELECT id,name,variants,kind,record_kind,rank,choir,governs,planet,sign,day,hour,month,element,direction,heaven,sephirah,tarot,
            mansion,shem,purpose,source,page,flag,flag_note,see_id FROM angel ORDER BY name COLLATE NOCASE, id""", null).use { c ->
            buildList { while (c.moveToNext()) add(Angel(c.getInt(0), s(c, 1), s(c, 2), s(c, 3), s(c, 4), s(c, 5), s(c, 6), s(c, 7), s(c, 8), s(c, 9), s(c, 10),
                s(c, 11), s(c, 12), s(c, 13), s(c, 14), s(c, 15), s(c, 16), s(c, 17), s(c, 18), s(c, 19), s(c, 20), s(c, 21), s(c, 22), s(c, 23), s(c, 24),
                c.getInt(25))) } }).also { if (it.isNotEmpty()) cacheAll = it }

    fun rules(core: CoreDb): List<Rule> = cacheRules ?: (if (!hasTable(core, "angel_rule")) emptyList() else
        core.db.rawQuery("SELECT id,kind,source,a_from,a_to,names,extra,text,page,spellings FROM angel_rule ORDER BY id", null).use { c ->
            buildList { while (c.moveToNext()) add(Rule(c.getInt(0), s(c, 1), s(c, 2), c.getInt(3), c.getInt(4), values(s(c, 5)), s(c, 6), s(c, 7), s(c, 8),
                values(s(c, 9)).toSet())) } }).also { if (it.isNotEmpty()) cacheRules = it }

    fun corr(core: CoreDb, id: Int): List<Corr> = if (!hasTable(core, "angel_corr")) emptyList() else
        core.db.rawQuery("SELECT key,value,page,flagged FROM angel_corr WHERE angel_id=? ORDER BY rowid", arrayOf(id.toString())).use { c ->
            buildList { while (c.moveToNext()) add(Corr(s(c, 0), s(c, 1), s(c, 2), c.getInt(3) == 1)) } }

    fun invokes(core: CoreDb, id: Int): List<Invoke> = if (!hasTable(core, "angel_invoke")) emptyList() else
        core.db.rawQuery("SELECT ritual,purpose,steps,page,flag,cautions FROM angel_invoke WHERE angel_id=? ORDER BY rowid", arrayOf(id.toString())).use { c ->
            buildList { while (c.moveToNext()) add(Invoke(s(c, 0), s(c, 1), s(c, 2).split('\n').filter { it.isNotBlank() }, s(c, 3), s(c, 4), s(c, 5))) } }

    fun disagreements(core: CoreDb): List<Disagreement> = if (!hasTable(core, "angel_disagreement")) emptyList() else
        core.db.rawQuery("SELECT n,text,names FROM angel_disagreement ORDER BY n", null).use { c ->
            buildList { while (c.moveToNext()) add(Disagreement(c.getInt(0), s(c, 1), values(s(c, 2)))) } }

    fun meta(core: CoreDb): Map<String, String> = if (!hasTable(core, "angel_meta")) emptyMap() else
        core.db.rawQuery("SELECT key,value FROM angel_meta", null).use { c -> buildMap { while (c.moveToNext()) put(s(c, 0), s(c, 1)) } }

    // ---- finding ----
    /** Main entries only, with fallen angels and demons and flagged entries left out unless their switches are on. */
    fun visible(all: List<Angel>, showFallen: Boolean, showFlagged: Boolean): List<Angel> =
        all.filter { it.seeId == 0 && (showFallen || !it.fallen) && (showFlagged || !it.flagged) }

    /** Name or variant contains [q] (names starting with it first), and every chosen filter value is among the angel's values. */
    fun search(list: List<Angel>, q: String, chosen: Map<String, String>): List<Angel> {
        val t = q.trim().lowercase()
        val getters = FILTERS.toMap()
        val hits = list.filter { a ->
            (t.isEmpty() || a.name.lowercase().contains(t) || a.variants.lowercase().contains(t)) &&
                chosen.all { (f, v) -> getters[f]?.let { g -> v in values(g(a)) } ?: true }
        }
        return if (t.isEmpty()) hits else hits.sortedWith(compareBy({ !it.name.lowercase().startsWith(t) }, { !it.name.lowercase().contains(t) }, { it.name.lowercase() }))
    }

    /** The values a filter can take among [list], in the usual order (planets from the Sun, weekdays from Monday, signs from Aries), others A to Z. */
    fun facet(list: List<Angel>, label: String): List<String> {
        val g = (FILTERS + INDEXES).toMap()[label] ?: return emptyList()
        val all = list.flatMap { values(g(it)) }.distinct()
        return sortValues(label, all)
    }

    private fun sortValues(label: String, vs: List<String>): List<String> {
        val order = ORDER[label]
        if (label == "By Tarot trump") return vs.sortedBy { it.substringBefore(' ').toIntOrNull() ?: 99 }
        return if (order == null) vs.sortedBy { it.lowercase() } else vs.sortedWith(compareBy({ order.indexOf(it).let { i -> if (i < 0) 999 else i } }, { it.lowercase() }))
    }

    /** One cross-index: each stored value with the angels that carry it. */
    fun index(list: List<Angel>, label: String): List<Pair<String, List<Angel>>> {
        val g = INDEXES.toMap()[label] ?: return emptyList()
        val m = LinkedHashMap<String, MutableList<Angel>>()
        list.forEach { a -> values(g(a)).forEach { v -> m.getOrPut(v) { mutableListOf() }.add(a) } }
        return sortValues(label, m.keys.toList()).map { it to m.getValue(it) }
    }

    /** The main entry a rule's name points to, by name (case ignored). */
    fun byName(all: List<Angel>, name: String): Angel? {
        val n = name.trim().lowercase()
        return all.firstOrNull { it.seeId == 0 && it.name.lowercase() == n }
    }

    // ---- dates ----
    private fun sameAngel(a: Rule, b: Rule): Boolean = a.spellings.intersect(b.spellings).isNotEmpty()

    /** The rules for [date]: the guardian table and the entries' own dates, side by side; "differ" when an entry gives an angel the table
     *  does not give for that date (spellings of one name count as the same). Logged disagreements naming any of these angels are added. */
    fun forDate(rules: List<Rule>, logged: List<Disagreement>, date: LocalDate): DateResult {
        val k = md(date)
        val table = rules.filter { it.kind == "guardian" && it.source == "table" && k in it.from..it.to }
        val entries = rules.filter { it.kind == "guardian" && it.source == "entry" && k in it.from..it.to }
        val differ = entries.isNotEmpty() && (entries.any { e -> table.none { sameAngel(it, e) } } || table.any { t -> entries.none { sameAngel(it, t) } })
        val spell = (table + entries).flatMap { it.spellings + it.names.map { n -> n.lowercase() } }.toSet()
        val notes = logged.filter { d -> d.names.any { it.lowercase() in spell } }
        val wd = date.dayOfWeek.value
        val y = date.year
        return DateResult(date, table, entries, differ, notes,
            rules.filter { it.kind == "weekday" && it.from == wd }, rules.filter { it.kind == "month" && it.from == date.monthValue },
            rules.filter { it.kind == "olympian" && y in it.from..it.to }, rules.filter { it.kind == "steiner" && y in it.from..it.to })
    }

    /** Angels the record ties to [date]'s weekday, month and the planet of the day ([planet], from the app's day-ruler table). */
    fun today(all: List<Angel>, rules: List<Rule>, date: LocalDate, planet: String): Today {
        val wd = WEEKDAYS[date.dayOfWeek.value - 1]; val mo = MONTHS[date.monthValue - 1]
        return Today(date, wd, mo, planet,
            rules.filter { it.kind == "weekday" && it.from == date.dayOfWeek.value }, rules.filter { it.kind == "month" && it.from == date.monthValue },
            all.filter { wd in values(it.day) }, all.filter { mo in values(it.month) }, all.filter { planet.isNotEmpty() && planet in values(it.planet) })
    }
}
