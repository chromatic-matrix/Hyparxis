package net.magnum.core

/**
 * "In your books": every mined item of every record as a row (tools/gen_mined_items.py; audit section 2, 21 Dec 2026): correspondences,
 * names, timing rules, tables, materia, disagreements and source texts, each with its book and page, browsable by book and by kind and
 * searchable in full text (FTS4). Traditions are never merged: an item is always shown with the book it came from. Items the shared harm
 * rule flags are left out unless the caller passes showFlagged (the "Show flagged workings" switch, [RiteFlags.showFlagged]).
 * Every function returns empty on a database built before the table existed. Call off the main thread.
 */
object MinedLibrary {
    data class Item(val id: Long, val archiveId: String, val work: String, val kind: String, val name: String, val text: String, val page: String,
                    val flags: String, val flagReason: String) {
        private val flagSet get() = flags.split(',').map { it.trim() }.toSet()
        val flagged: Boolean get() = "flagged" in flagSet
        val publicDomain: Boolean get() = "public domain" in flagSet
        val unsure: Boolean get() = "unsure" in flagSet
        /** The lines of the text; for a disagreement, its sides (one per line, each with the source the record names). */
        fun lines(): List<String> = text.split('\n').map { it.trim() }.filter { it.isNotEmpty() }
    }
    data class Book(val book: Int, val archiveId: String, val work: String, val counts: Map<String, Int>) { val total: Int get() = counts.values.sum() }
    data class Stats(val items: Int, val books: Int, val byKind: Map<String, Int>, val flagged: Int)

    /** The kinds, in the order the screens list them. */
    val KINDS = listOf("theory", "correspondence", "name", "timing", "rule", "table", "materia", "disagreement", "source_text", "chapter")
    fun kindLabel(k: String): String = when (k) {
        "correspondence" -> "Correspondences"; "name" -> "Names"; "timing" -> "Timing rules"; "table" -> "Tables"; "materia" -> "Materia"
        "theory" -> "Theory"; "rule" -> "Worked rules"; "chapter" -> "Chapter by chapter"; "disagreement" -> "Disagreements"; "source_text" -> "Source texts"; else -> k.replace('_', ' ') }

    /** A full-text query from what the owner typed: each word (letters and digits of any script) as a prefix, all words required. */
    fun ftsQuery(q: String): String = q.split(Regex("\\s+")).map { w -> w.filter { it.isLetterOrDigit() } }.filter { it.isNotEmpty() }.take(8).joinToString(" ") { "$it*" }
    /** Every word of a name, each restricted to the name column ("name:Michael name:Gabriel"; FTS4 without the enhanced syntax takes no
     *  column-restricted phrase), or "" when it has no letters. */
    fun namePhrase(name: String): String = name.split(Regex("\\s+")).map { w -> w.filter { it.isLetterOrDigit() } }.filter { it.isNotEmpty() }.take(8)
        .joinToString(" ") { "name:$it" }

    @Volatile private var fts: Boolean? = null
    /** Whether this phone's SQLite can read the full-text index (checked once); without it the searches fall back to plain substring matches. */
    private fun ftsWorks(core: CoreDb): Boolean = fts ?: runCatching { core.db.rawQuery("SELECT docid FROM mined_item_fts WHERE mined_item_fts MATCH 'a*' LIMIT 1", null).use { it.moveToFirst() }; true }
        .getOrDefault(false).also { fts = it }

    fun available(core: CoreDb): Boolean = runCatching { core.db.rawQuery("SELECT 1 FROM mined_item LIMIT 1", null).use { it.moveToFirst() } }.getOrDefault(false)

    private const val COLS = "i.id, b.archive_id, b.work, i.kind, i.name, i.text, i.page, i.flags, i.flag_reason"
    private fun rows(core: CoreDb, sql: String, args: List<String>): List<Item> = runCatching { core.db.rawQuery(sql, args.toTypedArray()).use { c ->
        fun s(i: Int) = if (c.isNull(i)) "" else c.getString(i)
        buildList { while (c.moveToNext()) add(Item(c.getLong(0), s(1), s(2), s(3), s(4), s(5), s(6), s(7), s(8))) } } }.getOrDefault(emptyList())
    // "+i.kind": keeps SQLite from starting at the kind index and probing the full-text index once per row (seconds instead of milliseconds)
    private fun kindsSql(kinds: Collection<String>) = if (kinds.isEmpty()) "" else " AND +i.kind IN (" + kinds.joinToString(",") { "?" } + ")"
    private fun flagSql(showFlagged: Boolean) = if (showFlagged) "" else " AND (i.flags IS NULL OR i.flags NOT LIKE '%flagged%')"

    /** Items whose name or text holds every word of [query] (as a prefix), of the given [kinds] (all when empty), at most [limit]. */
    fun search(core: CoreDb, query: String, kinds: Collection<String> = emptyList(), limit: Int = 100, showFlagged: Boolean = false): List<Item> {
        val m = ftsQuery(query); if (m.isEmpty()) return emptyList()
        if (ftsWorks(core)) return rows(core, "SELECT $COLS FROM mined_item_fts f JOIN mined_item i ON i.id = f.docid JOIN mined_book b ON b.book = i.book " +
            "WHERE mined_item_fts MATCH ?" + kindsSql(kinds) + flagSql(showFlagged) + " LIMIT $limit", listOf(m) + kinds)
        // no full-text index on this phone's SQLite: a plain substring search of names and texts
        val like = "%" + query.trim() + "%"
        return rows(core, "SELECT $COLS FROM mined_item i JOIN mined_book b ON b.book = i.book WHERE (i.name LIKE ? OR i.text LIKE ?)" +
            kindsSql(kinds) + flagSql(showFlagged) + " LIMIT $limit", listOf(like, like) + kinds)
    }

    /** Items matching a full-text expression given as it stands (plain words and prefixes such as "knot* jupiter*": every word must be present). Empty where the phone has no full-text index. */
    fun match(core: CoreDb, expr: String, kinds: Collection<String> = emptyList(), limit: Int = 20, showFlagged: Boolean = false): List<Item> = if (!ftsWorks(core) || expr.isBlank()) emptyList() else
        rows(core, "SELECT $COLS FROM mined_item_fts f JOIN mined_item i ON i.id = f.docid JOIN mined_book b ON b.book = i.book WHERE mined_item_fts MATCH ?" + kindsSql(kinds) + flagSql(showFlagged) + " LIMIT $limit", listOf(expr) + kinds)

    /** What every book records under [name] itself (a planet, a spirit, an angel, an herb): exact names first, then names that contain it. */
    fun byEntity(core: CoreDb, name: String, limit: Int = 200, showFlagged: Boolean = false): List<Item> {
        val p = namePhrase(name); if (p.isEmpty()) return emptyList()
        val hits = if (ftsWorks(core)) rows(core, "SELECT $COLS FROM mined_item_fts f JOIN mined_item i ON i.id = f.docid JOIN mined_book b ON b.book = i.book " +
            "WHERE mined_item_fts MATCH ?" + flagSql(showFlagged) + " LIMIT ${limit * 2}", listOf(p))
            else rows(core, "SELECT $COLS FROM mined_item i JOIN mined_book b ON b.book = i.book WHERE i.name LIKE ?" + flagSql(showFlagged) + " LIMIT ${limit * 2}", listOf("%" + name.trim() + "%"))
        return hits.sortedWith(compareBy({ if (it.name.equals(name.trim(), ignoreCase = true)) 0 else 1 }, { it.work }, { it.kind })).take(limit)
    }

    /** The recorded disagreements, book by book (one book when [archiveId] is given), each with all its sides. */
    fun disagreements(core: CoreDb, archiveId: String? = null, limit: Int = 500, offset: Int = 0): List<Item> =
        rows(core, "SELECT $COLS FROM mined_item i JOIN mined_book b ON b.book = i.book WHERE i.kind = 'disagreement'" + (if (archiveId != null) " AND b.archive_id = ?" else "") +
            " ORDER BY b.work, i.seq LIMIT $limit OFFSET $offset", listOfNotNull(archiveId))

    /** Every book with its counts per kind, the fullest first. */
    fun books(core: CoreDb): List<Book> = runCatching { core.db.rawQuery("SELECT b.book, b.archive_id, b.work, c.kind, c.n FROM mined_item_count c JOIN mined_book b ON b.book = c.book", null).use { c ->
        val m = LinkedHashMap<Int, Triple<String, String, MutableMap<String, Int>>>()
        while (c.moveToNext()) m.getOrPut(c.getInt(0)) { Triple(c.getString(1) ?: "", c.getString(2) ?: "", LinkedHashMap()) }.third[c.getString(3) ?: ""] = c.getInt(4)
        m.map { (k, v) -> Book(k, v.first, v.second, v.third) }.sortedByDescending { it.total } } }.getOrDefault(emptyList())

    /** One book's items of one kind (all kinds when null), in the record's order. */
    fun byBook(core: CoreDb, archiveId: String, kind: String? = null, limit: Int = 300, offset: Int = 0, showFlagged: Boolean = false): List<Item> =
        rows(core, "SELECT $COLS FROM mined_item i JOIN mined_book b ON b.book = i.book WHERE b.archive_id = ?" + (if (kind != null) " AND i.kind = ?" else "") +
            flagSql(showFlagged) + " ORDER BY i.kind, i.seq LIMIT $limit OFFSET $offset", listOfNotNull(archiveId, kind))

    /** Every item of one kind across the books, book by book (for browsing by kind). */
    fun byKind(core: CoreDb, kind: String, limit: Int = 300, offset: Int = 0, showFlagged: Boolean = false): List<Item> =
        rows(core, "SELECT $COLS FROM mined_item i JOIN mined_book b ON b.book = i.book WHERE i.kind = ?" + flagSql(showFlagged) +
            " ORDER BY b.work, i.seq LIMIT $limit OFFSET $offset", listOf(kind))

    fun stats(core: CoreDb): Stats = runCatching {
        val byKind = core.db.rawQuery("SELECT kind, SUM(n) FROM mined_item_count GROUP BY kind", null).use { c -> buildMap { while (c.moveToNext()) put(c.getString(0) ?: "", c.getInt(1)) } }
        val books = core.db.rawQuery("SELECT COUNT(*) FROM mined_book", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        val flagged = core.db.rawQuery("SELECT COUNT(*) FROM mined_item WHERE flags LIKE '%flagged%'", null).use { if (it.moveToFirst()) it.getInt(0) else 0 }
        Stats(byKind.values.sum(), books, byKind, flagged) }.getOrDefault(Stats(0, 0, emptyMap(), 0))

    /** "p. N" for an item's page, or "" when the record gives none. */
    fun pageLabel(page: String): String = page.trim().let { if (it.isEmpty()) "" else if (it.first().isDigit()) "p. $it" else it }
}
