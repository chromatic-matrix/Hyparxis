package net.magnum.core

import android.database.Cursor

/**
 * The ARS SACRA lab's data (tables as_*, tools/gen_ars_sacra.py): curated motifs and correspondences, the lab's conflict groups with every
 * rival kept, the decans stream by stream, the tree of 10 sephiroth and 22 paths with colour-scale names, and the 72 triads (consonants only).
 * Every reader returns an empty list (or null) when the build has no such table. Call off the main thread.
 */
object ArsSacra {
    data class Motif(val id: String, val label: String, val searchTerm: String, val cls: String, val tradition: String, val description: String,
                     val stub: Boolean, val stage: String, val grade: String, val epistemic: String, val rights: String, val provenance: String,
                     val labConflict: String, val edges: Int)
    data class Edge(val id: String, val predicate: String, val predicateOriginal: String, val value: String, val scheme: String, val source: String,
                    val epistemic: String, val grade: String, val conflictGroup: String)
    data class Rival(val groupId: String, val predicate: String, val value: String, val scheme: String, val source: String, val trivial: Boolean)
    data class DecanStream(val idx: Int, val sign: String, val decanNo: Int, val stream: String, val ruler: String, val name: String,
                           val image: String, val source: String, val note: String)
    data class TreeRow(val kind: String, val n: Int, val name: String, val letter: String, val letterClass: String, val joins: String, val trump: String,
                       val astro: String, val astroSource: String, val intelligence: String, val king: String, val queen: String, val emperor: String,
                       val empress: String, val scaleSource: String, val hexLab: String, val motifId: String)
    data class Triad(val n: Int, val hebrew: String, val normalized: String, val translit: String, val positions: String, val angel: String)
    /** A passage of the app's own books that mentions a motif: the book, its page (blank when the record gives none) and the words. */
    data class Passage(val source: String, val page: String, val text: String)

    private fun s(c: Cursor, i: Int): String = if (c.isNull(i)) "" else c.getString(i)
    private fun hasTable(core: CoreDb, t: String): Boolean = core.db.rawQuery("SELECT name FROM sqlite_master WHERE type='table' AND name=?", arrayOf(t)).use { it.moveToFirst() }

    /** Whether this build's database carries the lab's tables. */
    fun available(core: CoreDb): Boolean = hasTable(core, "as_motif")

    private const val MOTIF_COLS = "id,label,search_term,class,tradition,description,stub,stage,evidence_grade,epistemic_tag,rights,provenance,lab_conflict_note,n_edges"
    private fun motifOf(c: Cursor) = Motif(s(c, 0), s(c, 1), s(c, 2), s(c, 3), s(c, 4), s(c, 5), c.getInt(6) == 1, s(c, 7), s(c, 8), s(c, 9), s(c, 10), s(c, 11), s(c, 12), c.getInt(13))

    /** Motifs whose label or tradition contains [query] (label matches first); for a blank query, the motifs with most correspondences. */
    fun search(core: CoreDb, query: String, limit: Int = 80): List<Motif> {
        if (!hasTable(core, "as_motif")) return emptyList()
        val t = query.trim()
        val cur = if (t.isEmpty()) core.db.rawQuery("SELECT $MOTIF_COLS FROM as_motif ORDER BY stub, n_edges DESC, label LIMIT $limit", null)
            else core.db.rawQuery("SELECT $MOTIF_COLS FROM as_motif WHERE label LIKE ? OR tradition LIKE ? ORDER BY (label LIKE ?) DESC, (label LIKE ?) DESC, stub, label LIMIT $limit",
                arrayOf("%$t%", "%$t%", "$t%", "%$t%"))
        return cur.use { c -> buildList { while (c.moveToNext()) add(motifOf(c)) } }
    }

    fun motif(core: CoreDb, id: String): Motif? = if (!hasTable(core, "as_motif")) null else
        core.db.rawQuery("SELECT $MOTIF_COLS FROM as_motif WHERE id=?", arrayOf(id)).use { c -> if (c.moveToFirst()) motifOf(c) else null }

    /** The motif's curated correspondences, by predicate then scheme. */
    fun edges(core: CoreDb, id: String): List<Edge> = if (!hasTable(core, "as_edge")) emptyList() else
        core.db.rawQuery("SELECT id,predicate,predicate_original,object,scheme,source,epistemic_tag,evidence_grade,conflict_group FROM as_edge WHERE subject=? ORDER BY predicate, scheme, rowid LIMIT 400",
            arrayOf(id)).use { c -> buildList { while (c.moveToNext()) add(Edge(s(c, 0), s(c, 1), s(c, 2), s(c, 3), s(c, 4), s(c, 5), s(c, 6), s(c, 7), s(c, 8))) } }

    /** Where the sources differ for this motif: each rival value with its scheme and source, grouped by the lab's conflict group. */
    fun rivals(core: CoreDb, id: String): List<Rival> = if (!hasTable(core, "as_conflict")) emptyList() else
        core.db.rawQuery("SELECT group_id,predicate,value,scheme,source,trivial_difference FROM as_conflict WHERE subject=? ORDER BY group_id, rowid", arrayOf(id)).use { c ->
            buildList { while (c.moveToNext()) add(Rival(s(c, 0), s(c, 1), s(c, 2), s(c, 3), s(c, 4), c.getInt(5) == 1)) } }

    /** The three decans of [sign], every stream a row of its own, in the lab's order. */
    fun decans(core: CoreDb, sign: String): List<DecanStream> = if (!hasTable(core, "as_decan")) emptyList() else
        core.db.rawQuery("SELECT idx,sign,decan_no,stream,ruler,name,image,source,note FROM as_decan WHERE sign=? ORDER BY decan_no, ord", arrayOf(sign)).use { c ->
            buildList { while (c.moveToNext()) add(DecanStream(c.getInt(0), s(c, 1), c.getInt(2), s(c, 3), s(c, 4), s(c, 5), s(c, 6), s(c, 7), s(c, 8))) } }

    /** The 10 sephiroth, then the 22 paths. */
    fun tree(core: CoreDb): List<TreeRow> = if (!hasTable(core, "as_tree")) emptyList() else
        core.db.rawQuery("""SELECT kind,n,name,hebrew_letter,letter_class,joins,tarot_trump,astro,astro_source,intelligence,king,queen,emperor,empress,scale_source,hex_lab,motif_id
            FROM as_tree ORDER BY n""", null).use { c ->
            buildList { while (c.moveToNext()) add(TreeRow(s(c, 0), c.getInt(1), s(c, 2), s(c, 3), s(c, 4), s(c, 5), s(c, 6), s(c, 7), s(c, 8), s(c, 9), s(c, 10), s(c, 11),
                s(c, 12), s(c, 13), s(c, 14), s(c, 15), s(c, 16))) } }

    fun triads(core: CoreDb): List<Triad> = if (!hasTable(core, "as_triad")) emptyList() else
        core.db.rawQuery("SELECT n,hebrew,hebrew_normalized,transliteration,verse_positions,angel_name FROM as_triad ORDER BY n", null).use { c ->
            buildList { while (c.moveToNext()) add(Triad(c.getInt(0), s(c, 1), s(c, 2), s(c, 3), s(c, 4), s(c, 5))) } }

    /** The generator's own record: counts kept ("count.*"), counts dropped with their reasons ("dropped.<table>.<reason>"), the triad source. */
    fun meta(core: CoreDb): List<Pair<String, String>> = if (!hasTable(core, "as_meta")) emptyList() else
        core.db.rawQuery("SELECT key,value FROM as_meta ORDER BY key", null).use { c -> buildList { while (c.moveToNext()) add(s(c, 0) to s(c, 1)) } }

    /** Up to [limit] passages of the app's own books that name [term]: full public-domain texts first (with their page), then notes mined
     *  from the books (with the page the note gives). Plain substring match; nothing for a term shorter than three letters. */
    fun inYourBooks(core: CoreDb, term: String, limit: Int = 20): List<Passage> {
        val t = term.trim(); if (t.length < 3) return emptyList()
        val out = mutableListOf<Passage>()
        if (hasTable(core, "pd_text")) runCatching {
            core.db.rawQuery("SELECT title, page, substr(text, max(1, instr(lower(text), lower(?)) - 90), 260) FROM pd_text WHERE text LIKE ? LIMIT ${limit / 2}", arrayOf(t, "%$t%")).use { c ->
                while (c.moveToNext()) out += Passage(s(c, 0), if (c.isNull(1)) "" else c.getInt(1).toString(), "…" + s(c, 2).replace('\n', ' ').trim() + "…") } }
        if (hasTable(core, "mined") && out.size < limit) runCatching {
            core.db.rawQuery("""SELECT m.archive_id, COALESCE((SELECT title FROM source WHERE archive_id=m.archive_id LIMIT 1), m.archive_id), m.section, m.body
                FROM mined m WHERE m.body LIKE ? AND m.section != 'open_questions' LIMIT ${limit - out.size}""", arrayOf("%$t%")).use { c ->
                while (c.moveToNext()) {
                    val (head, lines, page) = runCatching { MinedNote(s(c, 0), s(c, 1), s(c, 2), s(c, 3)).parts() }.getOrElse { Triple(s(c, 3).take(240), emptyList<String>(), "") }
                    out += Passage(s(c, 1), page, (listOf(head) + lines.take(2)).joinToString(" · ").take(320))
                } } }
        return out
    }
}
