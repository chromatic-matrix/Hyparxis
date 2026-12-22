package net.magnum.core

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONObject
import java.io.File

/** A rite. [flagged]: a working meant to harm, bind, coerce or compel (tools/gen_flags.py, the shared rule in tools/harm_rules.py), with [flagReason]
 *  in plain words; shown only behind "Show flagged workings" and never suggested (see [RiteFlags]). */
data class Ritual(val id: String, val name: String, val family: String, val layer: String, val timing: String, val textStatus: String, val record: JSONObject?,
                  val flagged: Boolean = false, val flagReason: String = "")
data class MinedNote(val archiveId: String, val book: String, val section: String, val body: String) {
    /** Body is JSON from the mining record: an object of fields, or a plain string. Returns (headline, detail lines, page). */
    fun parts(): Triple<String, List<String>, String> {
        val t = body.trim()
        if (!t.startsWith("{")) return Triple(runCatching { org.json.JSONTokener(t).nextValue().toString() }.getOrDefault(t), emptyList(), "")
        val o = JSONObject(t); val keys = o.keys().asSequence().toList()
        val headKey = listOf("name", "entity", "rule", "title").firstOrNull { o.has(it) } ?: keys.first()
        fun show(v: Any?): String = when (v) { is org.json.JSONArray -> (0 until v.length()).joinToString("\n") { "${it + 1}. ${v.get(it)}" }; null -> ""; else -> v.toString() }
        val head = if (headKey == "entity" && o.has("key")) "${o.optString("entity")}: ${o.optString("key")} = ${show(o.opt("value"))}" else show(o.opt(headKey))
        val skip = setOf(headKey, "page", "ethics_flag") + if (headKey == "entity") setOf("key", "value") else emptySet()
        return Triple(head, keys.filter { it !in skip && show(o.opt(it)).isNotBlank() && show(o.opt(it)) != "null" }.map { "${it.replace('_', ' ')}: ${show(o.opt(it))}" }, o.optString("page"))
    }
}
data class SourceHit(val archiveId: String, val title: String, val author: String?, val pages: List<Int>)
data class Entity(val id: String, val kind: String, val name: String, val layer: String)
data class Link(val rel: String, val other: Entity, val outgoing: Boolean)
data class TarotAlt(val card: String, val image: String, val gsName: String, val gsSubtitle: String, val gsPage: Int, val gsNote: String,
    val gdTitle: String, val gdMeaning: String, val gdDesign: String, val gdSephirah: String, val gdAngels: String, val gdText: String, val gdPage: String, val thoth: String)
/** A card as one of your mined books describes it (table tarot_source; e.g. The Book of Thoth, Wen's Thoth glossary). */
data class TarotSource(val card: String, val sourceId: String, val source: String, val title: String, val number: String, val letter: String, val attribution: String,
    val dates: String, val design: String, val meaning: String, val divinatory: String, val yesNo: String, val page: String)
data class DecanInfo(val name: String, val ruler: String, val tarot: String, val shem: List<String>, val goetiaDay: String, val goetiaNight: String)

/** Read-only access to core.sqlite (shipped as an asset; copied once per build version). */
class CoreDb private constructor(val db: SQLiteDatabase) {
    companion object {
        @Volatile private var inst: CoreDb? = null
        fun get(ctx: Context): CoreDb = inst ?: synchronized(this) {
            inst ?: run {
                val f = File(ctx.filesDir, "core.sqlite")
                val stamp = File(ctx.filesDir, "core.version")
                val ver = ctx.packageManager.getPackageInfo(ctx.packageName, 0).lastUpdateTime.toString()
                if (!f.exists() || !stamp.exists() || stamp.readText() != ver) {
                    val tmp = File(ctx.filesDir, "core.sqlite.part")   // unpack to a temporary file, then swap, so an interrupted first launch never leaves half a database
                    val src = runCatching { java.util.zip.GZIPInputStream(ctx.assets.open("core.sqlite.gzdb"), 1 shl 16) }.getOrElse { ctx.assets.open("core.sqlite") }
                    src.use { i -> tmp.outputStream().buffered(1 shl 16).use { o -> i.copyTo(o, 1 shl 16) } }
                    listOf("-wal", "-shm", "-journal").forEach { File(f.path + it).delete() }   // left by book packs; must never meet a new database
                    if (!tmp.renameTo(f)) { f.delete(); tmp.renameTo(f) }
                    stamp.writeText(ver)
                }
                val packs = BookPacks.files(ctx)   // books brought by expansion packs; a fresh database after an update gets them back here
                if (packs.isNotEmpty() || File(ctx.filesDir, "overlay/installed.json").exists()) runCatching { BookPacks.sync(f, packs) }
                CoreDb(SQLiteDatabase.openDatabase(f.path, null, SQLiteDatabase.OPEN_READONLY)).also { inst = it }
            }
        }
    }

    private fun q(sql: String, vararg a: String) = db.rawQuery(sql, a)

    fun planetAttrs(planet: String): Map<String, String> = q("SELECT key,value FROM attr WHERE entity_id=?", "ENT-PLA-${planet.uppercase()}").use { c ->
        buildMap { while (c.moveToNext()) put(c.getString(0), c.getString(1)) } }

    fun planetLinks(planet: String): Map<String, String> = q(
        "SELECT l.rel, b.name FROM link l JOIN entity b ON b.id=l.b WHERE l.a=?", "ENT-PLA-${planet.uppercase()}").use { c ->
        buildMap { while (c.moveToNext()) put(c.getString(0), c.getString(1)) } }

    fun sephirahOf(planet: String): Pair<String, String>? = q(
        """SELECT s.name, (SELECT q.name FROM link l2 JOIN entity q ON q.id=l2.b WHERE l2.a=s.id AND l2.rel='qliphah')
           FROM link l JOIN entity s ON s.id=l.b WHERE l.a=? AND l.rel='sephirah'""", "ENT-PLA-${planet.uppercase()}").use { c ->
        if (c.moveToFirst()) c.getString(0) to (c.getString(1) ?: "") else null }

    /** Everything known about decan [index] (0-35, from 0° Aries): Skinner first (rulers, Picatrix and Agrippa images, Egyptian names and gods,
     *  decan angels), then the Picatrix record (Attrell & Porreca). Rows: source, key, value, page. */
    fun decanLore(index: Int): List<List<String>> {
        val signs = listOf("Aries","Taurus","Gemini","Cancer","Leo","Virgo","Libra","Scorpio","Sagittarius","Capricorn","Aquarius","Pisces")
        val sign = signs[index / 3]; val d = index % 3; val ord = listOf("1st", "2nd", "3rd")[d]
        val byPos = listOf(listOf("H56","H60","H63","H66","H69","A35"), listOf("H57","H61","H64","H67","H70","A37"), listOf("H58","H62","H65","H68","H71","A39"))[d]
        val out = mutableListOf<List<String>>()
        q("SELECT tbl, title, col, value, book_page FROM skinner WHERE entity LIKE ? AND tbl IN ('H54','H55','H59','" + byPos.joinToString("','") + "') ORDER BY tbl", "$sign (%").use { cur ->
            while (cur.moveToNext()) {
                val tbl = cur.getString(0); val col = cur.getString(2) ?: ""
                if (tbl in setOf("H54", "H55", "H59") && !col.replace("lst", "1st").startsWith(ord)) continue
                val label = when (tbl) { "H54" -> "Planetary ruler - Traditional"; "H55" -> "Planetary ruler - Golden Dawn (as Skinner prints it)"; else -> (cur.getString(1) ?: col).ifBlank { col } }
                out += listOf("Skinner $tbl", label, cur.getString(3) ?: "", "p. ${cur.getString(4) ?: ""}")
            }
        }
        q("SELECT key, value, page FROM decan_face WHERE sign=? AND n=? ORDER BY rowid", sign, (d + 1).toString()).use { cur ->
            while (cur.moveToNext()) out += listOf("Picatrix (Attrell & Porreca)", cur.getString(0) ?: "", cur.getString(1) ?: "", "p. ${cur.getString(2) ?: ""}") }
        return out
    }
    fun decan(index: Int): DecanInfo? {
        val sign = SIGNS[index / 3]; val roman = listOf("I", "II", "III")[index % 3]
        val id = "ENT-DEC-${sign.uppercase()}-$roman"
        val links = q("SELECT l.rel, b.name FROM link l JOIN entity b ON b.id=l.b WHERE l.a=?", id).use { c ->
            buildList { while (c.moveToNext()) add(c.getString(0) to c.getString(1)) } }
        if (links.isEmpty()) return null
        val tarot = q("SELECT value FROM attr WHERE entity_id=? AND key='tarot'", id).use { if (it.moveToFirst()) it.getString(0) else "" }
        return DecanInfo("$sign $roman", links.first { it.first == "ruler" }.second, tarot,
            links.filter { it.first == "shem" }.map { it.second }, links.firstOrNull { it.first == "goetia_day" }?.second ?: "",
            links.firstOrNull { it.first == "goetia_night" }?.second ?: "")
    }

    fun shemName(n: Int): String = q("SELECT name FROM entity WHERE kind='SHM' AND name LIKE ?", "%02d %%".format(n)).use {
        if (it.moveToFirst()) it.getString(0) else "#$n" }

    fun mansionUses(n: Int): String = q("SELECT a.value FROM attr a JOIN entity e ON e.id=a.entity_id WHERE e.kind='MAN' AND e.name LIKE ? AND a.key='uses'", "%02d %%".format(n)).use {
        if (it.moveToFirst()) it.getString(0) else "" }

    fun meta(key: String): String = q("SELECT value FROM meta WHERE key=?", key).use { if (it.moveToFirst()) it.getString(0) else "unknown" }
    fun version(): String = "${meta("schema")} built ${meta("built").take(19)}"

    fun content(key: String): JSONObject = q("SELECT body FROM content WHERE key=?", key).use { JSONObject(if (it.moveToFirst()) it.getString(0) else "{}") }

    /** Rites whose name (first) or record mentions any of [words] (case-insensitive), at most [limit]; names first. */
    fun ritualsMatching(words: List<String>, limit: Int = 80): List<Ritual> {
        if (words.isEmpty()) return emptyList()
        val byName = words.joinToString(" OR ") { "lower(name) LIKE ?" }; val byRec = words.joinToString(" OR ") { "lower(record) LIKE ?" }
        val args = words.map { "%${it.lowercase()}%" }
        return q("SELECT $ritualCols, CASE WHEN ($byName) THEN 0 ELSE 1 END AS r FROM ritual WHERE ($byName) OR ($byRec) ORDER BY r, name LIMIT $limit",
            *(args + args + args).toTypedArray()).use { c -> buildList { while (c.moveToNext()) add(ritualAt(c, withRecord = false)) } }
    }

    /** Whether this build's ritual table carries the flag columns (tools/gen_flags.py); an older database reads as unflagged. */
    private val ritualFlagCols: Boolean by lazy { runCatching { q("PRAGMA table_info(ritual)").use { c -> buildList { while (c.moveToNext()) add(c.getString(1)) } }.contains("flagged") }.getOrDefault(false) }
    private val ritualCols get() = "id,name,family,layer,timing,text_status,record" + if (ritualFlagCols) ",flagged,flag_reason" else ""
    private fun ritualAt(c: android.database.Cursor, withRecord: Boolean = true) = Ritual(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5),
        if (withRecord) c.getString(6)?.let { JSONObject(it) } else null, ritualFlagCols && c.getInt(7) == 1, if (ritualFlagCols) c.getString(8) ?: "" else "")

    fun rituals(): List<Ritual> = q("SELECT $ritualCols FROM ritual ORDER BY id").use { c ->
        buildList { while (c.moveToNext()) add(ritualAt(c)) } }

    fun ritual(id: String): Ritual? = q("SELECT $ritualCols FROM ritual WHERE id=?", id).use { c ->
        if (c.moveToFirst()) ritualAt(c) else null }

    private val hasFlagTable: Boolean by lazy { runCatching { q("SELECT 1 FROM sqlite_master WHERE name='flagged_item'").use { it.moveToFirst() } }.getOrDefault(false) }
    /** Keys of the flagged items of a scope ("spell": "name|page" of a Formularium row; "mined": a mined row's rowid) with their reason. */
    fun flaggedItems(scope: String): Map<String, String> = runCatching { q("SELECT key, reason FROM flagged_item WHERE scope=?", scope).use { c ->
        buildMap { while (c.moveToNext()) put(c.getString(0), c.getString(1) ?: "") } } }.getOrDefault(emptyMap())

    fun ritualSources(id: String, limit: Int = 12): List<SourceHit> = q(
        """SELECT s.archive_id, src.title, src.author, GROUP_CONCAT(s.page) FROM ritual_source s JOIN source src ON src.archive_id=s.archive_id
           WHERE s.rit=? GROUP BY s.archive_id ORDER BY MAX(s.heading) DESC, src.priority DESC LIMIT $limit""", id).use { c ->
        buildList { while (c.moveToNext()) add(SourceHit(c.getString(0), c.getString(1) ?: "", c.getString(2),
            c.getString(3).split(',').mapNotNull { it.toIntOrNull() }.distinct().sorted().take(12))) } }


    /** Everything gathered for one Grimoire entry (tools/gen_dossier.py): kind = text | image | ritual ("id|name") | hymn ("num|title"). */
    data class DossierRow(val section: String, val label: String, val value: String, val source: String, val kind: String)
    fun dossier(id: String): List<DossierRow> = runCatching { q("SELECT section,label,value,source,kind FROM dossier WHERE entity_id=? ORDER BY ord", id).use { c ->
        buildList { while (c.moveToNext()) add(DossierRow(c.getString(0), c.getString(1), c.getString(2), c.getString(3) ?: "", c.getString(4))) } } }.getOrDefault(emptyList())
    /** First image and the planet of each entry of a kind, for list rows. */
    fun dossierFaces(kind: String): Map<String, Pair<String?, String?>> = runCatching { q(
        """SELECT e.id, (SELECT value FROM dossier d WHERE d.entity_id=e.id AND d.kind='image' ORDER BY ord LIMIT 1),
                  (SELECT value FROM dossier d WHERE d.entity_id=e.id AND d.section='Planet' ORDER BY ord LIMIT 1) FROM entity e WHERE e.kind=?""", kind).use { c ->
        buildMap { while (c.moveToNext()) put(c.getString(0), c.getString(1) to c.getString(2)) } } }.getOrDefault(emptyMap())
    /** Heptameron day (Latin 1559 + Turner English): keys day, angels, air_king, ministers, wind, perfume, perfume_latin, latin, english, source. */
    fun heptDay(planet: String): Map<String, String>? = runCatching { q("SELECT day,angels,air_king,ministers,wind,perfume,perfume_latin,latin,english,source FROM hept_day WHERE planet=?", planet).use { c ->
        if (!c.moveToFirst()) null else listOf("day","angels","air_king","ministers","wind","perfume","perfume_latin","latin","english","source").mapIndexed { i, k -> k to (c.getString(i) ?: "") }.toMap() } }.getOrNull()

    /** Library concordance: books (archive id, title) mentioning a term, their pdf pages and hit count, most hits first. */
    data class Mention(val archiveId: String, val title: String, val pages: List<Int>, val hits: Int)
    fun mentions(term: String): List<Mention> = runCatching { q("SELECT c.archive_id, COALESCE(s.title, c.archive_id), c.pages, c.hits FROM concord c LEFT JOIN source s ON s.archive_id=c.archive_id WHERE c.term=? COLLATE NOCASE ORDER BY c.hits DESC", term).use { k ->
        buildList { while (k.moveToNext()) add(Mention(k.getString(0), k.getString(1), k.getString(2).split(',').mapNotNull { it.toIntOrNull() }, k.getInt(3))) } } }.getOrDefault(emptyList())
    fun concordTerms(prefix: String): List<String> = runCatching { q("SELECT DISTINCT term FROM concord WHERE term LIKE ? ORDER BY term LIMIT 60", "$prefix%").use { k -> buildList { while (k.moveToNext()) add(k.getString(0)) } } }.getOrDefault(emptyList())
    /** Public-domain full texts (tools/gen_pd_texts.py): works, then sections in order. */
    data class PdWork(val work: String, val title: String, val author: String, val year: String, val sections: Int)
    fun pdWorks(): List<PdWork> = runCatching { q("SELECT work, title, author, year, COUNT(*) FROM pd_text GROUP BY work ORDER BY title").use { c -> buildList { while (c.moveToNext()) add(PdWork(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getInt(4))) } } }.getOrDefault(emptyList())
    fun pdSections(work: String): List<Pair<Int, String>> = runCatching { q("SELECT seq, section FROM pd_text WHERE work=? ORDER BY seq", work).use { c -> buildList { while (c.moveToNext()) add(c.getInt(0) to c.getString(1)) } } }.getOrDefault(emptyList())
    fun pdText(work: String, seq: Int): Pair<String, Int>? = runCatching { q("SELECT text, page FROM pd_text WHERE work=? AND seq=?", work, seq.toString()).use { c -> if (c.moveToNext()) c.getString(0) to c.getInt(1) else null } }.getOrNull()
    fun pdSearch(term: String): List<Triple<String, Int, String>> = runCatching { q("SELECT work, seq, section FROM pd_text WHERE text LIKE ? LIMIT 80", "%$term%").use { c -> buildList { while (c.moveToNext()) add(Triple(c.getString(0), c.getInt(1), c.getString(2))) } } }.getOrDefault(emptyList())
    /** Shadrach's name-valued magic squares (tools/gen_squares.py). */
    data class Square(val entity: String, val role: String, val value: Int, val n: Int, val element: String, val planet: String, val grid: List<List<Int>>, val sum: Int, val ok: Boolean, val note: String, val page: String)
    fun squareEntities(): List<Triple<String, String, Int>> = runCatching { q("SELECT entity, role, MAX(name_value) FROM square WHERE entity<>'' GROUP BY entity ORDER BY role, entity").use { c -> buildList { while (c.moveToNext()) add(Triple(c.getString(0), c.getString(1), c.getInt(2))) } } }.getOrDefault(emptyList())
    fun squares(entity: String): List<Square> = runCatching { q("SELECT entity, role, name_value, n, element, planet, grid, sum, ok, note, page FROM square WHERE entity=? ORDER BY n, element", entity).use { c -> buildList { while (c.moveToNext()) {
        val a = org.json.JSONArray(c.getString(6)); add(Square(c.getString(0), c.getString(1), c.getInt(2), c.getInt(3), c.getString(4), c.getString(5), (0 until a.length()).map { i -> a.getJSONArray(i).let { r -> (0 until r.length()).map { r.getInt(it) } } }, c.getInt(7), c.getInt(8) == 1, c.getString(9) ?: "", c.getString(10) ?: "")) } } } }.getOrDefault(emptyList())
    /** Universal search (Magus Suite): rites, entities (names of angels, spirits, planets...), public-domain texts, book mentions, then (audit
     *  D-04, 21 Dec 2026) Daily practice, psalm uses, Angels, Kemet, Ars Sacra symbols and fixed stars, and last the mined notes. Plain
     *  substring match, so Hebrew, Greek and Latin spellings work as typed. Each hit is a tidy row (D-32): title, kind, source and page, and
     *  a [SearchHit.ref] the suite opens (arcana://…, p:<practice id>, psalm:<n>, angel:<id>, kemet:rite:<id>, kemet:deity:<id>, kemet:,
     *  motif:<id>, stars). Flagged workings are left out unless [showFlagged]; adult practices unless [showAdult]. Call off the main thread. */
    fun searchAll(term: String, per: Int = 20, showFlagged: Boolean = false, showAdult: Boolean = false): List<SearchHit> {
        val t = term.trim(); if (t.length < 2) return emptyList(); val like = "%$t%"; val out = mutableListOf<SearchHit>()
        // flagged workings (audit D-03): left out unless the switch is on; when shown they carry flagged = true for the badge and the warning
        val riteFlag = if (ritualFlagCols) "(flagged=1 OR family LIKE 'Baneful%' OR family LIKE 'Historical%')" else "(family LIKE 'Baneful%' OR family LIKE 'Historical%')"
        runCatching { q("SELECT id,name,family,$riteFlag FROM ritual WHERE (name LIKE ? OR record LIKE ?)" + (if (showFlagged) "" else " AND NOT $riteFlag") + " ORDER BY (name LIKE ?) DESC, name LIMIT $per", like, like, like).use { c ->
            while (c.moveToNext()) out += SearchHit("Rite", c.getString(1), c.getString(2) ?: "", "arcana://ritual/" + c.getString(0), flagged = c.getInt(3) == 1) } }
        runCatching { q("SELECT id,kind,name FROM entity WHERE name LIKE ? ORDER BY length(name) LIMIT $per", like).use { c ->
            while (c.moveToNext()) out += SearchHit("Name", c.getString(2), c.getString(1), "arcana://entity/" + c.getString(0)) } }
        runCatching { q("SELECT work,seq,section,title,page FROM pd_text WHERE section LIKE ? OR text LIKE ? LIMIT $per", like, like).use { c ->
            while (c.moveToNext()) out += SearchHit("Text", c.getString(2), "", "arcana://library", source = c.getString(3) ?: "", page = if (c.isNull(4)) "" else c.getInt(4).toString()) } }
        runCatching { mentions(t.lowercase()).take(per).forEach { m -> out += SearchHit("Book", m.title, m.hits.toString() + " mentions, pages " + m.pages.take(12).joinToString(", "), "arcana://library") } }
        runCatching { q("SELECT id,title,kind,book_title,page,flagged FROM daily_practice WHERE (title LIKE ? OR purpose LIKE ?)" + (if (showFlagged) "" else " AND flagged=0") +
                (if (showAdult) "" else " AND (flags IS NULL OR flags NOT LIKE '%adult%')") + " ORDER BY (title LIKE ?) DESC, title LIMIT $per", like, like, like).use { c ->
            while (c.moveToNext()) out += SearchHit("Practice", c.getString(1), DailyPractice.kindLabel(c.getString(2) ?: ""), "p:" + c.getString(0),
                flagged = c.getInt(5) == 1, source = shortTitle(c.getString(3)), page = c.getString(4) ?: "") } }
        runCatching { q("SELECT psalm,need,book,page,flagged FROM psalm_use WHERE (need LIKE ? OR CAST(psalm AS TEXT)=?)" + (if (showFlagged) "" else " AND flagged=0") + " ORDER BY psalm, seq LIMIT $per", like, t).use { c ->
            while (c.moveToNext()) out += SearchHit("Psalm", "Psalm ${c.getInt(0)}: " + (c.getString(1) ?: ""), "", "psalm:" + c.getInt(0),
                flagged = c.getInt(4) == 1, source = shortTitle(c.getString(2)), page = c.getString(3) ?: "") } }
        runCatching { q("SELECT id,name,kind,rank,source,page,flag FROM angel WHERE see_id=0 AND (name LIKE ? OR variants LIKE ?)" + (if (showFlagged) "" else " AND (flag IS NULL OR flag<>'coercive')") +
                " ORDER BY (name LIKE ?) DESC, length(name) LIMIT $per", like, like, "$t%").use { c ->
            while (c.moveToNext()) out += SearchHit("Angel", c.getString(1), listOf(c.getString(2) ?: "", c.getString(3) ?: "").filter { it.isNotBlank() }.joinToString(", "), "angel:" + c.getInt(0),
                flagged = c.getString(6) == "coercive", source = shortTitle(c.getString(4)), page = c.getString(5) ?: "") } }
        runCatching { q("SELECT id,name,category,pages,flag FROM kemet_rite WHERE (name LIKE ? OR purpose LIKE ?)" + (if (showFlagged) "" else " AND (flag IS NULL OR flag='')") + " ORDER BY ord LIMIT $per", like, like).use { c ->
            while (c.moveToNext()) out += SearchHit("Kemet", c.getString(1), "Ceremony" + (c.getString(2)?.takeIf { it.isNotBlank() }?.let { ", $it" } ?: ""), "kemet:rite:" + c.getInt(0),
                flagged = !c.getString(4).isNullOrBlank(), source = KEMET_SOURCE, page = firstPage(c.getString(3))) } }
        runCatching { q("SELECT id,name,principle,page FROM kemet_deity WHERE name LIKE ? OR epithets LIKE ? OR principle LIKE ? ORDER BY (name LIKE ?) DESC, ord LIMIT $per", like, like, like, like).use { c ->
            while (c.moveToNext()) out += SearchHit("Kemet", c.getString(1), "Neter" + (c.getString(2)?.takeIf { it.isNotBlank() }?.let { ": " + it.take(80) } ?: ""), "kemet:deity:" + c.getInt(0),
                source = KEMET_SOURCE, page = firstPage(c.getString(3))) } }
        runCatching { q("SELECT name,kind,egyptian,page FROM kemet_time WHERE name LIKE ? OR egyptian LIKE ? OR deity LIKE ? ORDER BY ord LIMIT $per", like, like, like).use { c ->
            while (c.moveToNext()) out += SearchHit("Kemet", c.getString(0) + (c.getString(2)?.takeIf { it.isNotBlank() && it != c.getString(0) }?.let { " ($it)" } ?: ""),
                "Calendar: " + (c.getString(1) ?: "").replace('_', ' '), "kemet:", source = KEMET_SOURCE, page = firstPage(c.getString(3))) } }
        runCatching { q("SELECT id,label,class,tradition FROM as_motif WHERE label LIKE ? OR search_term LIKE ? OR description LIKE ? ORDER BY (label LIKE ?) DESC, label LIMIT $per", like, like, like, like).use { c ->
            while (c.moveToNext()) out += SearchHit("Motif", c.getString(1), listOf((c.getString(2) ?: "").replace('_', ' '), c.getString(3) ?: "").filter { it.isNotBlank() }.joinToString(" · "),
                "motif:" + c.getString(0), source = "Ars Sacra lab") } }
        runCatching { q("SELECT name,constellation,magnitude,page,book_title FROM fixed_star WHERE name LIKE ? OR other_names LIKE ? OR constellation LIKE ? ORDER BY (name LIKE ?) DESC, name LIMIT $per", like, like, like, like).use { c ->
            while (c.moveToNext()) out += SearchHit("Star", c.getString(0), listOf(c.getString(1) ?: "", c.getString(2)?.takeIf { it.isNotBlank() }?.let { "magnitude $it" } ?: "").filter { it.isNotBlank() }.joinToString(", "),
                "stars", source = shortTitle(c.getString(4)), page = firstPage(c.getString(3))) } }
        val flaggedNotes = if (hasFlagTable) flaggedItems("mined").keys else emptySet()
        runCatching { q("SELECT m.archive_id, m.section, m.body, m.rowid, COALESCE(s.title, m.archive_id) FROM mined m LEFT JOIN source s ON s.archive_id=m.archive_id WHERE m.section != 'open_questions' AND m.body LIKE ? LIMIT ${per * 2}", like).use { c ->
            var n = 0
            while (c.moveToNext() && n < per) { val f = c.getString(3) in flaggedNotes; if (f && !showFlagged) continue; n++
                val note = MinedNote(c.getString(0), c.getString(4) ?: "", c.getString(1) ?: "", c.getString(2) ?: "")
                val (head, lines, pg) = runCatching { note.parts() }.getOrDefault(Triple(note.section, emptyList(), ""))
                out += SearchHit("Note", plainText(head).take(120).ifBlank { note.section }, (note.section.replace('_', ' ') + (lines.firstOrNull()?.let { ": " + plainText(it).take(140) } ?: "")),
                    "", flagged = f, source = shortTitle(note.book), page = firstPage(pg)) } } }
        return out
    }
    private val KEMET_SOURCE = "Clark, Sacred Magic of Ancient Egypt"
    /** A book's title without its subtitle, at most 60 letters. */
    private fun shortTitle(t: String?): String = (t ?: "").substringBefore(':').substringBefore(" (").trim().take(60)
    /** The page to show from a page field: the pdf page where one is named, else the first number, else the field (short). */
    private fun firstPage(p: String?): String { val s = (p ?: "").trim(); if (s.isEmpty()) return ""
        Regex("pdf\\.?\\s*(?:pp?\\.?\\s*)?(\\d+)", RegexOption.IGNORE_CASE).find(s)?.let { return it.groupValues[1] }
        return Regex("\\d+").find(s)?.value ?: s.take(20) }
    /** Record text without JSON punctuation (quotes, braces, brackets) and with single spaces. */
    private fun plainText(s: String): String = s.replace(Regex("[{}\\[\\]\"]"), " ").replace(Regex("\\s+"), " ").trim().trimEnd(',', ':', ';')

    fun kinds(): List<Pair<String, Int>> = q("SELECT kind, COUNT(*) FROM entity GROUP BY kind ORDER BY kind").use { c ->
        buildList { while (c.moveToNext()) add(c.getString(0) to c.getInt(1)) } }

    fun entities(kind: String): List<Entity> = q("SELECT id,kind,name,layer FROM entity WHERE kind=? ORDER BY name", kind).use { c ->
        buildList { while (c.moveToNext()) add(Entity(c.getString(0), c.getString(1), c.getString(2), c.getString(3))) } }

    /**
     * A kind's entries in their traditional order rather than alphabetical: the Goetia by spirit number, the Hebrew letters
     * in alphabet order, the decans round the zodiac from Aries, the Sephiroth down the Tree, and the rest as the tables list them.
     */
    fun entitiesInOrder(kind: String): List<Entity> {
        val rows = q("SELECT id,kind,name,layer FROM entity WHERE kind=? ORDER BY rowid", kind).use { c -> buildList { while (c.moveToNext()) add(Entity(c.getString(0), c.getString(1), c.getString(2), c.getString(3))) } }
        fun attrOf(key: String): Map<String, String> = q("SELECT a.entity_id,a.value FROM attr a JOIN entity e ON e.id=a.entity_id WHERE e.kind=? AND a.key=?", kind, key).use { c -> buildMap { while (c.moveToNext()) put(c.getString(0), c.getString(1)) } }
        return when (kind) {
            "GOE" -> { val n = attrOf("number"); rows.sortedBy { n[it.id]?.toIntOrNull() ?: 999 } }
            "HEB" -> { val ch = attrOf("ch"); val ab = "אבגדהוזחטיכלמנסעפצקרשת"; rows.sortedBy { ab.indexOf(ch[it.id] ?: "?").let { i -> if (i < 0) 99 else i } } }
            "DEC" -> rows.sortedBy { val sign = SIGNS.indexOf(it.name.substringBefore(' ')); sign * 3 + when (it.name.substringAfter(' ').trim()) { "II" -> 1; "III" -> 2; else -> 0 } }
            "SEP" -> { val tree = listOf("Kether", "Chokmah", "Binah", "Daath", "Chesed", "Geburah", "Tiphareth", "Netzach", "Hod", "Yesod", "Malkuth"); rows.sortedBy { tree.indexOf(it.name).let { i -> if (i < 0) 99 else i } } }
            "SHM", "MAN" -> rows.sortedBy { it.name.substringBefore(' ').toIntOrNull() ?: 999 }
            else -> rows
        }
    }

    fun entity(id: String): Entity? = q("SELECT id,kind,name,layer FROM entity WHERE id=?", id).use { c ->
        if (c.moveToFirst()) Entity(c.getString(0), c.getString(1), c.getString(2), c.getString(3)) else null }

    fun attrs(id: String): List<Pair<String, String>> = q("SELECT key,value FROM attr WHERE entity_id=?", id).use { c ->
        buildList { while (c.moveToNext()) add(c.getString(0) to c.getString(1)) } }

    fun links(id: String): List<Link> {
        val out = mutableListOf<Link>()
        q("SELECT l.rel,e.id,e.kind,e.name,e.layer FROM link l JOIN entity e ON e.id=l.b WHERE l.a=?", id).use { c ->
            while (c.moveToNext()) out += Link(c.getString(0), Entity(c.getString(1), c.getString(2), c.getString(3), c.getString(4)), true) }
        q("SELECT l.rel,e.id,e.kind,e.name,e.layer FROM link l JOIN entity e ON e.id=l.a WHERE l.b=?", id).use { c ->
            while (c.moveToNext()) out += Link(c.getString(0), Entity(c.getString(1), c.getString(2), c.getString(3), c.getString(4)), false) }
        return out
    }

    fun mentions(id: String, limit: Int = 12): List<SourceHit> = q(
        """SELECT m.archive_id, s.title, s.author, GROUP_CONCAT(m.page) FROM mention m JOIN source s ON s.archive_id=m.archive_id
           WHERE m.entity_id=? GROUP BY m.archive_id ORDER BY COUNT(*) DESC LIMIT $limit""", id).use { c ->
        buildList { while (c.moveToNext()) add(SourceHit(c.getString(0), c.getString(1) ?: "", c.getString(2),
            c.getString(3).split(',').mapNotNull { it.toIntOrNull() }.distinct().sorted().take(12))) } }

    /** Deep-mined notes (correspondences, names, timing rules, objects, practices, spells, safety) with their book and page. */
    fun mined(query: String, section: String?, limit: Int = 150): List<MinedNote> = q(
        """SELECT m.archive_id, COALESCE(s.title, m.archive_id), m.section, m.body FROM mined m LEFT JOIN source s ON s.archive_id=m.archive_id
           WHERE m.section != 'open_questions' AND m.body LIKE ? AND (? = '' OR m.section = ?) LIMIT $limit""", "%$query%", section ?: "", section ?: "").use { c ->
        buildList { while (c.moveToNext()) add(MinedNote(c.getString(0), c.getString(1), c.getString(2), c.getString(3))) } }
    fun minedSections(): List<Pair<String, Int>> = q("SELECT section, COUNT(*) FROM mined WHERE section != 'open_questions' GROUP BY section ORDER BY COUNT(*) DESC").use { c ->
        buildList { while (c.moveToNext()) add(c.getString(0) to c.getInt(1)) } }

    /** Rules from the books behind an election factor: (book, page, rule). */
    fun electBasis(factor: String): List<Triple<String, String, String>> = q("SELECT book, page, rule FROM elect_basis WHERE factor=?", factor).use { c ->
        buildList { while (c.moveToNext()) add(Triple(c.getString(0), c.getString(1), c.getString(2))) } }

    /** Orphic hymns. Columns: num, title, purpose, fum_dunn, fum_taylor, taylor_title, taylor_text, taylor_status, pages, planet, planet_page. */
    fun hymns(): List<List<String>> = q("SELECT num,title,purpose,fum_dunn,fum_taylor,taylor_title,taylor_text,taylor_status,pages,planet,planet_page FROM hymn ORDER BY num").use { c ->
        buildList { while (c.moveToNext()) add((0..10).map { c.getString(it) ?: "" }) } }
    fun hymn(num: Int): List<String>? = hymns().firstOrNull { it[0] == num.toString() }
    fun hymnForPlanet(planet: String): List<String>? = hymns().firstOrNull { it[9] == planet }

    /** Ars Paulina angel of a numbered hour (1–12 of the day or of the night): (hour name, angel, raw with variants, page). */
    fun hourAngels(): Map<Pair<Boolean, Int>, List<String>> = q("SELECT isday,num,hour_name,angel,raw,page FROM hour_angel").use { c ->
        buildMap { while (c.moveToNext()) put((c.getInt(0) == 1) to c.getInt(1), (2..5).map { c.getString(it) ?: "" }) } }

    /** Hygromanteia (Monacensis 70) for a planetary weekday: hour 1–24 → (planet, use, angel, demon, page of use, page of angel, historical 0/1). */
    fun hygroHours(weekday: String): Map<Int, List<String>> = q("SELECT num,planet,use,angel,demon,page_use,page_angel,historical FROM hour_hygro WHERE weekday=?", weekday).use { c ->
        buildMap { while (c.moveToNext()) put(c.getInt(0), (1..7).map { c.getString(it) ?: "" }) } }

    /** Full versions of a catalogue ritual in the owner's books, best first: (ritual, note). */
    fun ritualVersions(rit: String): List<Pair<Ritual, String>> = q("SELECT mr, note FROM ritual_version WHERE rit=? ORDER BY rank", rit).use { c ->
        buildList { while (c.moveToNext()) { val n = c.getString(1) ?: ""; ritual(c.getString(0))?.let { add(it to n) } } } }
    /** Catalogue entries a mined ritual is a version of. */
    fun ritualParents(mr: String): List<Ritual> = q("SELECT rit FROM ritual_version WHERE mr=?", mr).use { c ->
        buildList { while (c.moveToNext()) ritual(c.getString(0))?.let { add(it) } } }

    /** Waite, Pictorial Key (public domain). Card fields: card, suit, arcanum, design, up, rev, add_up, add_rev, pages. */
    fun tarot(): List<List<String>> = q("SELECT card,suit,arcanum,design,up,rev,add_up,add_rev,pages FROM tarot ORDER BY arcanum").use { c ->
        buildList { while (c.moveToNext()) add((0..8).map { c.getString(it) ?: "" }) } }
    fun tarotCard(card: String): List<String>? = tarot().firstOrNull { it[0] == card }
    /** Tarot layers keyed by the Waite card name: Golden Serpent image + summary, Golden Dawn Book T, Thoth title. */
    fun tarotAlts(): Map<String, TarotAlt> = q("SELECT card,image,gs_name,gs_subtitle,gs_page,gs_note,gd_title,gd_meaning,gd_design,gd_sephirah,gd_angels,gd_text,gd_page,thoth FROM tarot_alt").use { c ->
        buildMap { while (c.moveToNext()) { val v = (0..13).map { c.getString(it) ?: "" }
            put(v[0], TarotAlt(v[0], v[1], v[2], v[3], v[4].toIntOrNull() ?: 0, v[5], v[6], v[7], v[8], v[9], v[10], v[11], v[12], v[13])) } } }
    fun tarotSources(card: String): List<TarotSource> = runCatching { q("SELECT card,source_id,source,title,number,letter,attribution,dates,design,meaning,divinatory,yes_no,page FROM tarot_source WHERE card=?", card).use { c ->
        buildList { while (c.moveToNext()) { val v = (0..12).map { c.getString(it) ?: "" }; add(TarotSource(v[0], v[1], v[2], v[3], v[4], v[5], v[6], v[7], v[8], v[9], v[10], v[11], v[12])) } } } }.getOrDefault(emptyList())
    /** Golden Dawn esoteric titles of the 22 trumps (Liber 777, col. CLXXX, rows 11-32), Fool first. */
    fun gdTrumpTitles(): List<String> = q("SELECT rowkey, value FROM t777 WHERE col='CLXXX'").use { c ->
        buildMap { while (c.moveToNext()) put(c.getString(0), c.getString(1) ?: "") } }.let { m -> (11..32).map { m["$it"]?.trim()?.trimEnd('.') ?: "" } }
    /** Paraphrased Tree of Life notes (Greer, Cicero) for a node: 1-10 Sephiroth, 11-32 paths, 0 Daath. (source, key, value, page) */
    fun treeNotes(node: Int): List<List<String>> = q("SELECT source, key, value, page FROM tree_note WHERE node=? ORDER BY source, rowid", node.toString()).use { c ->
        buildList { while (c.moveToNext()) add((0..3).map { c.getString(it) ?: "" }) } }
    /** Words from the library with a given number value: (word, refs, count). script = "he" or "el". */
    fun wordsByValue(script: String, value: Int): List<Triple<String, String, Int>> = q("SELECT word, refs, n FROM word_value WHERE script=? AND value=? ORDER BY n DESC LIMIT 60", script, value.toString()).use { c ->
        buildList { while (c.moveToNext()) add(Triple(c.getString(0), c.getString(1) ?: "", c.getInt(2))) } }
    /** Every indexed word of a script: (word, refs, count). */
    fun words(script: String): List<Triple<String, String, Int>> = q("SELECT word, refs, n FROM word_value WHERE script=? ORDER BY n DESC", script).use { c ->
        buildList { while (c.moveToNext()) add(Triple(c.getString(0), c.getString(1) ?: "", c.getInt(2))) } }
    /** Liber 963 chapters: sign -> (title, heading, verses, closing, colours, pages). */
    fun treasure(): Map<String, List<String>> = q("SELECT sign, title, heading, verses, closing, colours, pages FROM treasure").use { c ->
        buildMap { while (c.moveToNext()) put(c.getString(0), (1..6).map { c.getString(it) ?: "" }) } }
    /** Skinner, Complete Magician's Tables: (table code, title, cell count), in book order. */
    fun skinnerTables(): List<Triple<String, String, Int>> = q("SELECT tbl, MIN(title), COUNT(*) FROM skinner GROUP BY tbl").use { c ->
        buildList { while (c.moveToNext()) add(Triple(c.getString(0), c.getString(1) ?: "", c.getInt(2))) } }
        .sortedWith(compareBy({ it.first.takeWhile { ch -> !ch.isDigit() } }, { it.first.dropWhile { ch -> !ch.isDigit() }.takeWhile { ch -> ch.isDigit() }.toIntOrNull() ?: 0 }, { it.first }))
    /** Cells of one Skinner table: row, entity, column, value, pdf page, book page, status. */
    fun skinnerTable(tbl: String): List<List<String>> = q("SELECT row, entity, col, value, pdf_page, book_page, status FROM skinner WHERE tbl=? ORDER BY CAST(row AS INTEGER), row, rowid", tbl).use { c ->
        buildList { while (c.moveToNext()) add((0..6).map { c.getString(it) ?: "" }) } }
    /** All Skinner cells for one entity (e.g. "Geomantic figure Puer"): table, column, value, book page, status. */
    fun skinnerFor(entity: String): List<List<String>> = q("SELECT tbl, col, value, book_page, status FROM skinner WHERE entity=? ORDER BY CAST(SUBSTR(tbl,2) AS INTEGER), rowid", entity).use { c ->
        buildList { while (c.moveToNext()) add((0..4).map { c.getString(it) ?: "" }) } }
    /** Correspondences from one mined book record whose entity starts with [prefix]: entity, key, value, page. */
    fun minedCorrespondences(archiveId: String, prefix: String): List<List<String>> =
        q("SELECT body FROM mined WHERE archive_id=? AND section='correspondences' AND body LIKE ?", archiveId, "%\"entity\": \"" + prefix + "%").use { cur ->
            buildList { while (cur.moveToNext()) runCatching { val o = org.json.JSONObject(cur.getString(0))
                if (o.optString("entity").startsWith(prefix)) add(listOf(o.optString("entity"), o.optString("key"), o.optString("value"), o.optString("page"))) } } }
    /** Every mined row, in any book, whose entity is exactly [entity] (e.g. "Venus in Aries"), with the book's title: (title, key, value, page). */
    fun minedReadings(entity: String): List<List<String>> = q("""SELECT COALESCE(s.title, m.archive_id), m.body FROM mined m LEFT JOIN source s ON s.archive_id=m.archive_id
        WHERE m.section='correspondences' AND m.body LIKE ?""", "%\"entity\": \"" + entity + "%").use { cur ->
        buildList { while (cur.moveToNext()) runCatching { val o = org.json.JSONObject(cur.getString(1)); val e = o.optString("entity")
            if (e == entity || e.startsWith("$entity ") || e.startsWith("$entity(") || e.startsWith("$entity:")) add(listOf(cur.getString(0), o.optString("key"), o.optString("value"), o.optString("page"))) } } }
    /** Whether this build's database carries the book readings of the extended placements (tools/gen_placement_readings.py). */
    fun hasPlacementReadings(): Boolean = q("SELECT name FROM sqlite_master WHERE type='table' AND name='placement_reading'").use { it.moveToFirst() }
    /** Book statements for the given placement keys (see PlacementLore), in book and page order. */
    fun placementStatements(keys: Collection<String>): List<PlacementLore.Statement> = if (keys.isEmpty() || !hasPlacementReadings()) emptyList() else
        keys.distinct().chunked(400).flatMap { part ->
            q("""SELECT key,kind,context,label,statement,rights,archive_id,work,book_title,author,page,page_basis,pdf_page,tradition,facet,value,deg_from,deg_to
                 FROM placement_reading WHERE key IN (${part.joinToString(",") { "?" }}) ORDER BY book_title, rowid""", *part.toTypedArray()).use { c ->
                fun s(i: Int) = if (c.isNull(i)) "" else c.getString(i)
                buildList { while (c.moveToNext()) add(PlacementLore.Statement(s(0), s(1), s(2), s(3), s(4), s(5), s(6), s(7), s(8), s(9), s(10), s(11), s(12), s(13), s(14), s(15),
                    if (c.isNull(16)) null else c.getInt(16), if (c.isNull(17)) null else c.getInt(17))) } } }
    // --- Fixed stars from Robson (tables fixed_star*, tools/gen_fixed_stars.py; read by FixedStars). Empty lists when the table is absent.
    fun fixedStars(): List<FixedStars.Star> = if (!hasTable("fixed_star")) emptyList() else
        q("""SELECT id,name,other_names,bayer,constellation,lon_1920_text,lon_1920,lat_text,lat,ra,decl,magnitude,mag,nature,influence,notes,page,unsure,book_title,author
             FROM fixed_star ORDER BY name""").use { c -> fun s(i: Int) = if (c.isNull(i)) "" else c.getString(i)
            fun d(i: Int) = if (c.isNull(i)) null else c.getDouble(i)
            buildList { while (c.moveToNext()) add(FixedStars.Star(c.getInt(0), s(1), s(2), s(3), s(4), s(5), d(6), s(7), d(8), s(9), s(10), s(11), d(12), s(13), s(14), s(15), s(16), s(17), s(18), s(19))) } }
    fun fixedStarTexts(): List<FixedStars.WithPoint> = if (!hasTable("fixed_star_planet")) emptyList() else
        q("SELECT star_id, point, point_as_printed, text, page FROM fixed_star_planet ORDER BY rowid").use { c -> fun s(i: Int) = if (c.isNull(i)) "" else c.getString(i)
            buildList { while (c.moveToNext()) add(FixedStars.WithPoint(c.getInt(0), s(1), s(2), s(3), s(4))) } }
    fun fixedStarMansions(): List<FixedStars.Mansion> = if (!hasTable("fixed_star_mansion")) emptyList() else {
        // since 1.07 the table carries Robson's three lists (system, star, ruler, spirit, nature; audit D-09); an older build has the first eight columns only
        val sys = runCatching { q("PRAGMA table_info(fixed_star_mansion)").use { c -> buildList { while (c.moveToNext()) add(c.getString(1)) } }.contains("system") }.getOrDefault(false)
        q("SELECT n, name, from_text, from_deg, to_deg, signification, page, unsure" + (if (sys) ", system, star, star_lon_text, ruled_by, spirit, nature" else "") + " FROM fixed_star_mansion ORDER BY rowid").use { c ->
            fun s(i: Int) = if (c.isNull(i)) "" else c.getString(i)
            fun d(i: Int) = if (c.isNull(i)) null else c.getDouble(i)
            buildList { while (c.moveToNext()) add(FixedStars.Mansion(if (c.isNull(0)) null else c.getInt(0), s(1), s(2), d(3), d(4), s(5), s(6), s(7),
                if (sys) s(8) else "", if (sys) s(9) else "", if (sys) s(10) else "", if (sys) s(11) else "", if (sys) s(12) else "", if (sys) s(13) else "")) } } }
    fun fixedStarRules(): List<FixedStars.Rule> = if (!hasTable("fixed_star_rule")) emptyList() else
        q("SELECT kind, text, value, page FROM fixed_star_rule ORDER BY rowid").use { c -> fun s(i: Int) = if (c.isNull(i)) "" else c.getString(i)
            buildList { while (c.moveToNext()) add(FixedStars.Rule(s(0), s(1), if (c.isNull(2)) null else c.getDouble(2), s(3))) } }
    /** Robson's orbs by magnitude (table fixed_star_mag_orb); empty when the build has none. */
    fun fixedStarMagOrbs(): List<FixedStars.MagOrb> = if (!hasTable("fixed_star_mag_orb")) emptyList() else
        q("SELECT magnitude, orb, page FROM fixed_star_mag_orb ORDER BY magnitude").use { c ->
            buildList { while (c.moveToNext()) add(FixedStars.MagOrb(c.getInt(0), c.getDouble(1), if (c.isNull(2)) "" else c.getString(2))) } }
    /** Robson's note on a constellation (nature, influence, page), or null. */
    fun fixedStarConstellation(name: String): List<String>? = if (name.isBlank() || !hasTable("fixed_star_constellation")) null else
        q("SELECT nature, influence, page, unsure FROM fixed_star_constellation WHERE name=? COLLATE NOCASE", name).use { c -> if (c.moveToFirst()) (0..3).map { if (c.isNull(it)) "" else c.getString(it) } else null }
    // --- Daily practice library (table daily_practice, tools/gen_daily_practice.py; read by DailyPractice).
    /** Whether this build's database carries the daily practice library. */
    fun hasDailyPractice(): Boolean = q("SELECT name FROM sqlite_master WHERE type='table' AND name='daily_practice'").use { it.moveToFirst() }
    private fun csv(s: String?): Set<String> = (s ?: "").split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
    /** Whether the table has the tongue and saying columns (tools/gen_daily_practice.py of 16 Dec 2026 on); an older table still opens. */
    private val dpTongues: Boolean by lazy { runCatching { q("PRAGMA table_info(daily_practice)").use { c -> var found = false
        while (c.moveToNext()) if (c.getString(1) == "languages") found = true; found } }.getOrDefault(false) }
    /** Whether the table has the app's translation columns (english_app ...; tools/gen_daily_practice.py of 16 Dec 2026, later run). */
    private val dpApp: Boolean by lazy { runCatching { q("PRAGMA table_info(daily_practice)").use { c -> var found = false
        while (c.moveToNext()) if (c.getString(1) == "english_app") found = true; found } }.getOrDefault(false) }
    /** Whether the table has the flagged / flag_reason / offer columns (owner's ruling of 16 Dec 2026: harmful workings shown with cautions). */
    private val dpFlag: Boolean by lazy { runCatching { q("PRAGMA table_info(daily_practice)").use { c -> var found = false
        while (c.moveToNext()) if (c.getString(1) == "flagged") found = true; found } }.getOrDefault(false) }
    private val dpCols get() = """id,kind,family,title,purpose,time_of_day,length_min,length_note,count,posture,breath,planet,weekday,element,sign,sephirah,lunar_phase,
        archive_id,book_title,author,page,page_basis,rights,tradition,section,flags,safety_level,safety_loads,safety_not_for,safety_gentler,safety_notes,withheld_note,
        """ + (if (dpTongues) "LENGTH(steps)+LENGTH(words)+LENGTH(english)-6, saying, languages" else "LENGTH(steps)+LENGTH(words)-4, '', ''") +
        ", " + (if (dpApp) "(english<>'[]' OR COALESCE(english_app,'')<>'')" else if (dpTongues) "(english<>'[]')" else "0") + ", rowid" +
        (if (dpFlag) ", flagged, flag_reason, offer" else ", 0, '', 1")
    private val dpFull get() = (if (dpTongues) "steps, words, original, translit, english" else "steps, words, '[]', '[]', '[]'") +
        (if (dpApp) ", english_app, translit_app, app_basis, app_note" else ", '', '', '', ''")
    private fun dpRow(c: android.database.Cursor, full: Boolean): DailyPractice.Item {
        fun s(i: Int) = if (c.isNull(i)) "" else c.getString(i)
        fun n(i: Int) = if (c.isNull(i)) null else c.getInt(i)
        fun lines(i: Int) = if (full) DailyPractice.appLines(s(i)) else emptyList()
        // columns 0..35 as in dpCols, 36 the rowid (book order), 37..39 flagged, flag_reason, offer, 40.. the full columns (dpFull)
        return DailyPractice.Item(s(0), s(1), s(2), s(3), s(4), if (full) jsonList(s(40)) else emptyList(), if (full) jsonList(s(41)) else emptyList(),
            csv(s(5)), n(6), s(7), n(8)?.takeIf { it > 0 }, s(9), s(10), csv(s(11)), csv(s(12)), s(13), s(14), s(15), csv(s(16)), s(17), s(18), s(19), s(20), s(21).ifBlank { "pdf" },
            s(22), s(23), s(24), csv(s(25)), s(26), s(27), s(28), s(29), s(30), s(31), (n(32) ?: 0).coerceAtLeast(0), s(33),
            if (full) jsonList(s(42)) else emptyList(), if (full) jsonList(s(43)) else emptyList(), if (full) jsonList(s(44)) else emptyList(), csv(s(34)),
            englishApp = lines(45), translitApp = lines(46), appBasis = if (full) s(47) else "", appNote = if (full) s(48) else "", englishInDb = (n(35) ?: 0) != 0,
            seq = n(36) ?: 0, flagged = (n(37) ?: 0) != 0, flagReason = s(38), offer = (n(39) ?: 1) != 0)
    }
    /** Every item without its steps and words (enough to browse and to build the day's sets). */
    /** Old Daily practice id -> stable id (tools/gen_daily_practice.py, audit D-17); empty on an older database. */
    fun dailyPracticeIdMap(): Map<String, String> = runCatching { q("SELECT old_id, new_id FROM daily_practice_id_map").use { c ->
        buildMap { while (c.moveToNext()) put(c.getString(0), c.getString(1)) } } }.getOrDefault(emptyMap())
    fun dailyPracticeItems(): List<DailyPractice.Item> = if (!hasDailyPractice()) emptyList() else
        q("SELECT $dpCols FROM daily_practice ORDER BY kind, family, title").use { c -> buildList { while (c.moveToNext()) add(sameAs(dpRow(c, false))) } }
    /** One item with its steps and spoken words. */
    fun dailyPracticeItem(id: String): DailyPractice.Item? = if (!hasDailyPractice()) null else
        q("SELECT $dpCols, $dpFull FROM daily_practice WHERE id=?", id).use { c -> if (c.moveToFirst()) sameAs(dpRow(c, true)) else null }
    /** Reprints of another book's words in Daily practice (source_pair relation "same_text"): the reprint's id to (the original's id, basis). */
    val dailyPracticeSameText: Map<String, Pair<String, String>> by lazy { runCatching { if (!hasTable("source_pair")) emptyMap() else SourcePairs.sameText(sourcePairs()) }.getOrDefault(emptyMap()) }
    private fun sameAs(x: DailyPractice.Item) = dailyPracticeSameText[x.id]?.let { (orig, basis) -> x.copy(sameAs = orig, sameAsNote = basis) } ?: x

    // --- Psalm finder (tables psalm_use and psalm_weekday, tools/gen_psalm_uses.py; read by PsalmFinder).
    private fun hasTable(t: String): Boolean = q("SELECT name FROM sqlite_master WHERE type='table' AND name=?", t).use { it.moveToFirst() }
    fun hasPsalmUses(): Boolean = hasTable("psalm_use")
    /** Every use of every psalm from the books, in psalm and book order. */
    fun psalmUses(): List<PsalmFinder.Use> = if (!hasTable("psalm_use")) emptyList() else
        q("""SELECT id,psalm,verses,need,families,steps,materials,timing,names,source_cited,numbering,archive_id,book,author,page,rights,flagged,flag_reason,
             withheld_note,notes,dp_id,seq FROM psalm_use ORDER BY psalm, seq""").use { c -> fun s(i: Int) = if (c.isNull(i)) "" else c.getString(i)
            buildList { while (c.moveToNext()) add(PsalmFinder.Use(s(0), c.getInt(1), s(2), s(3), s(4).split(',').map { it.trim() }.filter { it.isNotEmpty() },
                jsonList(s(5)), s(6), s(7), jsonList(s(8)), s(9), s(10), s(11), s(12), s(13), s(14), s(15), c.getInt(16) != 0, s(17), s(18), s(19), s(20), c.getInt(21))) } }
    /** The psalm the Singer prayer book appoints for each day of the week. */
    fun psalmWeekdays(): List<PsalmFinder.DayPsalm> = if (!hasTable("psalm_weekday")) emptyList() else
        q("SELECT weekday, psalm, book_day, book, page FROM psalm_weekday").use { c -> buildList { while (c.moveToNext())
            add(PsalmFinder.DayPsalm(c.getString(0), c.getInt(1), c.getString(2) ?: "", c.getString(3) ?: "", c.getString(4) ?: "")) } }

    // --- Two books side by side (source_pair_set, source_pair, paired_text; tools/gen_source_pairs.py; read by SourcePairs).
    fun pairSet(id: String): SourcePairs.SetInfo? = if (!hasTable("source_pair_set")) null else
        q("SELECT set_id,title,a_archive,a_label,b_archive,b_label,note FROM source_pair_set WHERE set_id=?", id).use { c ->
            if (c.moveToFirst()) SourcePairs.SetInfo(c.getString(0), c.getString(1) ?: "", c.getString(2), c.getString(3) ?: "", c.getString(4), c.getString(5) ?: "", c.getString(6) ?: "") else null }
    fun pairedItems(setId: String): List<SourcePairs.Item> = if (!hasTable("paired_text")) emptyList() else
        q("""SELECT set_id,archive_id,item_key,kind,number,title,deity,incense,planet,planet_basis,text,page,rights,details,flagged,flag_reason,rit_id,dp_id,seq
             FROM paired_text WHERE set_id=? ORDER BY seq""", setId).use { c -> fun s(i: Int) = if (c.isNull(i)) "" else c.getString(i)
            buildList { while (c.moveToNext()) add(SourcePairs.Item(s(0), s(1), s(2), s(3), if (c.isNull(4)) null else c.getInt(4), s(5), s(6), s(7), s(8), s(9), s(10), s(11), s(12),
                detailsOf(s(13)), c.getInt(14) != 0, s(15), s(16), s(17), c.getInt(18))) } }
    private fun detailsOf(s: String): Map<String, List<String>> = runCatching { val o = JSONObject(s.ifBlank { "{}" })
        o.keys().asSequence().associateWith { k -> o.optJSONArray(k)?.let { a -> List(a.length()) { a.optString(it) } } ?: listOf(o.optString(k)) } }.getOrDefault(emptyMap())
    fun sourcePairs(setId: String? = null): List<SourcePairs.Pair> = if (!hasTable("source_pair")) emptyList() else
        (if (setId == null) q("SELECT set_id,a_archive,a_key,b_archive,b_key,basis,relation FROM source_pair") else q("SELECT set_id,a_archive,a_key,b_archive,b_key,basis,relation FROM source_pair WHERE set_id=?", setId)).use { c ->
            buildList { while (c.moveToNext()) add(SourcePairs.Pair(c.getString(0), c.getString(1), c.getString(2), c.getString(3), c.getString(4), c.getString(5), c.getString(6))) } }
    /** Ids of the items whose title, purpose, steps, words, book or tradition contain [text] (case-insensitive). */
    fun dailyPracticeMatching(text: String): Set<String> = if (!hasDailyPractice() || text.isBlank()) emptySet() else
        q("SELECT id FROM daily_practice WHERE title LIKE ? OR purpose LIKE ? OR steps LIKE ? OR words LIKE ? OR book_title LIKE ? OR tradition LIKE ?" +
            (if (dpTongues) " OR original LIKE ? OR translit LIKE ? OR english LIKE ?" else "") + (if (dpApp) " OR english_app LIKE ? OR translit_app LIKE ?" else ""),
            *Array((if (dpTongues) 9 else 6) + (if (dpApp) 2 else 0)) { "%${text.trim()}%" }).use { c -> buildSet { while (c.moveToNext()) add(c.getString(0)) } }

    /** File name and size of the owner's own PDF for each source (to find it on the phone). */
    fun sourceFiles(): List<Triple<String, String, Long>> = runCatching { q("SELECT f.archive_id, f.filename, COALESCE(f.bytes,0) FROM source_file f").use { c -> buildList { while (c.moveToNext()) add(Triple(c.getString(0), c.getString(1), c.getLong(2))) } } }.getOrDefault(emptyList())
    fun sourceTitle(archiveId: String): String = runCatching { q("SELECT title FROM source WHERE archive_id=?", archiveId).use { c -> if (c.moveToNext()) c.getString(0) else archiveId } }.getOrDefault(archiveId)
    /** The owner's master prompt [id] (title, source, body), or null. */
    fun promptTemplate(id: String): Triple<String, String, String>? = runCatching { q("SELECT title, source, body FROM prompt_template WHERE id=?", id).use { c -> if (c.moveToNext()) Triple(c.getString(0), c.getString(1), c.getString(2)) else null } }.getOrNull()
    /** Search all Skinner cells: table, title, row, entity, column, value, book page. */
    fun skinnerSearch(text: String): List<List<String>> = q("SELECT tbl, title, row, entity, col, value, book_page FROM skinner WHERE value LIKE ? OR entity LIKE ? LIMIT 300", "%$text%", "%$text%").use { c ->
        buildList { while (c.moveToNext()) add((0..6).map { c.getString(it) ?: "" }) } }
    /** Lunar mansion n (1-28): (source, key, value, page, status) from Picatrix and Jackson. */
    fun mansion(n: Int): List<List<String>> = q("SELECT source, key, value, page, status FROM mansion WHERE n=? ORDER BY source DESC, rowid", n.toString()).use { c ->
        buildList { while (c.moveToNext()) add((0..4).map { c.getString(it) ?: "" }) } }
    /** Skinner cells compared with Liber 777 (same column and row): tbl, row, col777, coltitle, skinner, skinner page, 777 value, 777 page, agreement. */
    fun xsource(where: String, arg: String): List<List<String>> = q("SELECT tbl, row, col777, coltitle, skinner, skinner_page, liber777, liber777_page, agreement FROM xsource WHERE $where ORDER BY tbl, CAST(row AS INTEGER)", arg).use { c ->
        buildList { while (c.moveToNext()) add((0..8).map { c.getString(it) ?: "" }) } }
    fun xsourceForRow(row: String) = xsource("row=?", row)
    fun xsourceForTable(tbl: String) = xsource("tbl=?", tbl)
    fun xsourceByAgreement(a: String) = xsource("agreement=?", a)
    /** The 72 Goetic spirits: (n, name, Mathers text, seals JSON). */
    /** The seven Olympic spirits in Turner's order (Aratron..Phul): name, planet, provinces, image, text, character source, text source, variant note. */
    /** Skinner list rows (by row number) for one column, e.g. the 72 Shem angel names. */
    fun skinnerList(list: String, col: String): Map<Int, String> = runCatching { q("SELECT row, value FROM skinner WHERE list=? AND col=?", list, col).use { c -> buildMap { while (c.moveToNext()) c.getString(0).toIntOrNull()?.let { put(it, c.getString(1)) } } } }.getOrDefault(emptyMap())
    fun olympic(): List<List<String>> = q("SELECT name, planet, provinces, file, text, char_source, text_source, variant_note FROM olympic ORDER BY provinces DESC").use { c -> buildList { while (c.moveToNext()) add((0..7).map { c.getString(it) ?: "" }) } }
    fun goetia(): List<List<String>> = q("SELECT n, name, text, seals FROM goetia ORDER BY n").use { c -> buildList { while (c.moveToNext()) add((0..3).map { c.getString(it) ?: "" }) } }
    /** Skinner cells for Goetic spirit n (tables M15, M17, M18): column, value, book page, status. */
    fun skinnerGoetia(n: Int): List<List<String>> = q("SELECT tbl, col, value, book_page, status FROM skinner WHERE tbl IN ('M15','M17','M18') AND row=? ORDER BY tbl, rowid", n.toString()).use { c ->
        buildList { while (c.moveToNext()) add((0..4).map { c.getString(it) ?: "" }) } }
    /** Spread positions: (label, meaning, page). */
    fun spread(name: String): List<Triple<String, String, String>> = q("SELECT label, meaning, page FROM spread WHERE name=? ORDER BY pos", name).use { c ->
        buildList { while (c.moveToNext()) add(Triple(c.getString(0), c.getString(1), c.getString(2))) } }

    /** Geomantic figures: name -> (rows like "1-1-2-1", sequence, attributes [key, value, page]). */
    fun geoFigures(): List<Triple<String, List<Int>, List<List<String>>>> = q("SELECT name, rows, attrs FROM geo_figure ORDER BY seq").use { c ->
        buildList { while (c.moveToNext()) { val a = org.json.JSONArray(c.getString(2))
            add(Triple(c.getString(0), c.getString(1).split("-").map { it.toInt() }, (0 until a.length()).map { i -> a.getJSONArray(i).let { r -> (0 until r.length()).map { r.getString(it) } } })) } } }
    fun geoHouse(n: Int): List<Triple<String, String, String>> = q("SELECT key, value, page FROM geo_house WHERE house=?", n.toString()).use { c ->
        buildList { while (c.moveToNext()) add(Triple(c.getString(0), c.getString(1), c.getString(2))) } }

    /** Brennan p. 582: zodiacal releasing years per sign. */
    fun zrYears(): Map<String, Int> = q("SELECT sign, value FROM hell_sign WHERE key LIKE 'zodiacal releasing period%'").use { c ->
        buildMap { while (c.moveToNext()) put(c.getString(0), c.getString(1).trim().toInt()) } }
    /** Brennan p. 304: Egyptian bounds rows per sign. */
    fun bounds(): Map<String, List<String>> = q("SELECT sign, value FROM hell_sign WHERE key LIKE 'Egyptian bound %' ORDER BY sign, key").use { c ->
        val m = mutableMapOf<String, MutableList<String>>(); while (c.moveToNext()) m.getOrPut(c.getString(0)) { mutableListOf() } += c.getString(1); m }
    fun hellSign(sign: String, keyPrefix: String): String = q("SELECT value FROM hell_sign WHERE sign=? AND key LIKE ? LIMIT 1", sign, "$keyPrefix%").use { if (it.moveToFirst()) it.getString(0) else "" }

    data class Pentacle(val planet: String, val num: Int, val title: String, val mathers: JSONObject?, val mastros: JSONObject?, val flag: String)
    fun pentacles(): List<Pentacle> = q("SELECT planet,num,title,mathers,mastros,flag FROM pentacle").use { c ->
        buildList { while (c.moveToNext()) add(Pentacle(c.getString(0), c.getInt(1), c.getString(2), c.getString(3)?.let { JSONObject(it) }, c.getString(4)?.let { JSONObject(it) }, c.getString(5) ?: "")) } }
        .sortedWith(compareBy({ CHALDEAN.indexOf(it.planet) }, { it.num }))

    /** Planetary magic squares: (planet, rows "a b c / ...", page). */
    fun kameaRows(): List<Triple<String, String, String>> = q("SELECT planet, rows, page FROM kamea").use { c ->
        buildList { while (c.moveToNext()) add(Triple(c.getString(0), c.getString(1), c.getString(2))) } }

    // --- Tables extracted from the books by the readers (book_table): one row per table, cells kept as printed, never merged across books.
    data class BookTable(val archiveId: String, val seq: Int, val title: String, val page: String, val book: String, val cols: List<String>, val rows: List<List<String>>, val rights: String)
    private fun jsonList(s: String?): List<String> = runCatching { val a = org.json.JSONArray(s ?: "[]"); List(a.length()) { a.optString(it) } }.getOrDefault(emptyList())
    private fun jsonRows(s: String?): List<List<String>> = runCatching { val a = org.json.JSONArray(s ?: "[]")
        List(a.length()) { i -> a.optJSONArray(i)?.let { r -> List(r.length()) { r.optString(it) } } ?: listOf(a.optString(i)) } }.getOrDefault(emptyList())
    private fun hasBookTables(): Boolean = q("SELECT name FROM sqlite_master WHERE type='table' AND name='book_table'").use { it.moveToFirst() }
    /** Books that have extracted tables: (archive id, book title, number of tables, number of rows). */
    fun bookTableBooks(): List<List<String>> = if (!hasBookTables()) emptyList() else
        q("SELECT archive_id, MIN(book), COUNT(DISTINCT seq / 1000), SUM(nrows) FROM book_table GROUP BY archive_id ORDER BY MIN(book)").use { c ->
            buildList { while (c.moveToNext()) add((0..3).map { c.getString(it) ?: "" }) } }
    fun bookTables(archiveId: String): List<BookTable> = if (!hasBookTables()) emptyList() else
        q("SELECT archive_id, seq, title, page, book, cols, rows, rights FROM book_table WHERE archive_id=? ORDER BY seq", archiveId).use { c ->
            buildList { while (c.moveToNext()) add(BookTable(c.getString(0), c.getInt(1), c.getString(2) ?: "", c.getString(3) ?: "", c.getString(4) ?: "", jsonList(c.getString(5)), jsonRows(c.getString(6)), c.getString(7) ?: "")) } }
            // big tables are stored in parts (seq = table*1000 + part): join the parts back into one table
            .groupBy { it.seq / 1000 }.map { (n, ps) -> if (ps.size == 1) ps[0].copy(seq = n) else ps[0].copy(seq = n, rows = ps.flatMap { it.rows }) }
    /** Every book's table with exactly this [title] (parts joined), e.g. "Spirits" from each Goetia record. */
    fun bookTablesTitled(title: String): List<BookTable> = if (!hasBookTables()) emptyList() else
        q("SELECT DISTINCT archive_id FROM book_table WHERE title=?", title).use { c -> buildList { while (c.moveToNext()) add(c.getString(0)) } }
            .flatMap { id -> bookTables(id).filter { it.title == title } }
    /** Every table whose cells or title contain [text] (case-insensitive), at most 60. */
    fun bookTableSearch(text: String): List<BookTable> = if (!hasBookTables() || text.isBlank()) emptyList() else
        q("SELECT archive_id, seq, title, page, book, cols, rows, rights FROM book_table WHERE title LIKE ? OR rows LIKE ? OR cols LIKE ? ORDER BY book, seq LIMIT 60", "%$text%", "%$text%", "%$text%").use { c ->
            buildList { while (c.moveToNext()) add(BookTable(c.getString(0), c.getInt(1), c.getString(2) ?: "", c.getString(3) ?: "", c.getString(4) ?: "", jsonList(c.getString(5)), jsonRows(c.getString(6)), c.getString(7) ?: "")) } }
    /** Rows of the books' tables that contain [text] (each with its table, rows removed), at most [limit]; [skip] archive ids are left out. */
    fun bookRowSearch(text: String, limit: Int = 40, skip: Set<String> = emptySet()): List<Pair<BookTable, List<String>>> =
        bookTableSearch(text).filter { it.archiveId !in skip }.flatMap { t -> t.rows.filter { r -> r.any { it.contains(text, true) } }.map { t.copy(rows = emptyList()) to it } }.take(limit)

    /**
     * Comparison by Key Scale row: every book table with a row whose first cell is exactly [key] (as in 777-style tables),
     * paired with that row. Each source stays separate: correspondence is shown side by side, never merged.
     */
    fun bookTableRowsByKey(key: String): List<Pair<BookTable, List<String>>> = if (!hasBookTables()) emptyList() else
        q("SELECT archive_id, seq, title, page, book, cols, rows, rights FROM book_table WHERE rows LIKE ? ORDER BY book, seq", "%[\"$key\"%").use { c ->
            buildList { while (c.moveToNext()) { val t = BookTable(c.getString(0), c.getInt(1), c.getString(2) ?: "", c.getString(3) ?: "", c.getString(4) ?: "", jsonList(c.getString(5)), jsonRows(c.getString(6)), c.getString(7) ?: "")
                t.rows.firstOrNull { it.firstOrNull()?.trim() == key }?.let { add(t.copy(rows = emptyList()) to it) } } } }

    // --- Liber 777 (1909 edition, public domain): rows are Key Scale numbers, columns are Crowley's roman-numbered columns.
    fun t777Rows(): List<Pair<String, String>> = q("SELECT rowkey, MIN(rowlabel) FROM t777 GROUP BY rowkey ORDER BY MIN(rowsort)").use { c ->
        buildList { while (c.moveToNext()) add(c.getString(0) to c.getString(1)) } }
    /** Cells of one row: (column numeral, column title, value, page, flag). */
    fun t777Row(row: String): List<List<String>> = q("SELECT col, coltitle, value, page, flag FROM t777 WHERE rowkey=? ORDER BY colsort, col", row).use { c ->
        buildList { while (c.moveToNext()) add((0..4).map { c.getString(it) ?: "" }) } }
    /** Cells of one column down the rows: (row label, value, page, flag). */
    fun t777Col(col: String): List<List<String>> = q("SELECT rowlabel, value, page, flag FROM t777 WHERE col=? ORDER BY rowsort", col).use { c ->
        buildList { while (c.moveToNext()) add((0..3).map { c.getString(it) ?: "" }) } }
    fun t777ColTitle(col: String): String = q("SELECT coltitle FROM t777 WHERE col=? LIMIT 1", col).use { if (it.moveToFirst()) it.getString(0) else col }
    fun t777Search(text: String): List<List<String>> = q("SELECT rowlabel, col, coltitle, value, rowkey FROM t777 WHERE value LIKE ? OR coltitle LIKE ? ORDER BY rowsort, colsort LIMIT 200", "%$text%", "%$text%").use { c ->
        buildList { while (c.moveToNext()) add((0..4).map { c.getString(it) ?: "" }) } }

    fun sources(filter: String = "", limit: Int = 300): List<Triple<String, String, String>> = q(
        "SELECT archive_id, title, category FROM source WHERE title LIKE ? OR author LIKE ? OR category LIKE ? ORDER BY priority DESC LIMIT $limit",
        "%$filter%", "%$filter%", "%$filter%").use { c -> buildList { while (c.moveToNext()) add(Triple(c.getString(0), c.getString(1) ?: "", c.getString(2) ?: "")) } }

    fun outline(archiveId: String): List<Pair<String, Int?>> = q("SELECT title, page FROM book_outline WHERE archive_id=?", archiveId).use { c ->
        buildList { while (c.moveToNext()) add(c.getString(0) to (if (c.isNull(1)) null else c.getInt(1))) } }
}

/** Which Golden Serpent card illustrates a Waite card. Book T (default): the mounted King is the Waite Knight, the Prince the Waite King, the Princess the Page.
 *  "By name": King = King, Knight = Prince, Page = Princess. */
fun gsFor(card: String, alts: Map<String, TarotAlt>, byName: Boolean): TarotAlt? {
    val a = alts[card] ?: return null
    if (!byName || " of " !in card) return a
    val (rank, suit) = card.split(" of ")
    val gsRank = mapOf("King" to "King", "Queen" to "Queen", "Knight" to "Prince", "Page" to "Princess")[rank] ?: return a
    return alts.values.firstOrNull { it.gsName == "$gsRank of $suit" } ?: a

}
/** One search result: [title], [kind], a short [detail], its book [source] and [page] (shown as "p. N"). [flagged]: a working meant to harm, bind, coerce or compel (listed only while "Show flagged workings" is on). */
data class SearchHit(val kind: String, val title: String, val detail: String, val ref: String, val flagged: Boolean = false, val source: String = "", val page: String = "")
