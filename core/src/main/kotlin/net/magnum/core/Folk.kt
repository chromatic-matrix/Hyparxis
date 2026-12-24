package net.magnum.core

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Old lore from Grimm's Teutonic Mythology, vols 1-4 (tools/gen_folk.py): superstitions, charms, customs, herb and stone lore.
 * Owner, 24 Dec 2026: lore only. This is what the book reports people believed or did. Nothing here is a reading about a person, a remedy, or a rite to perform;
 * charms and customs from it are never built into the rite designer.
 */
object Folk {
    data class Row(val kind: String, val title: String, val text: String, val words: List<String>, val steps: List<String>, val source: String, val book: String, val page: String, val flags: String, val seasons: List<Int>, val wordsChecked: Boolean)
    data class Season(val label: String, val m1: Int, val d1: Int, val m2: Int, val d2: Int) {
        fun holds(d: LocalDate): Boolean { val x = d.monthValue * 100 + d.dayOfMonth; val a = m1 * 100 + d1; val b = m2 * 100 + d2; return if (a <= b) x in a..b else x >= a || x <= b } }
    class Data(val books: Map<String, String>, val seasons: List<Season>, val rows: List<Row>) {
        fun of(kind: String) = rows.filter { it.kind == kind }
        fun seasonsOn(d: LocalDate) = seasons.indices.filter { seasons[it].holds(d) }
        fun onDay(d: LocalDate): List<Row> { val s = seasonsOn(d).toSet(); return rows.filter { r -> r.seasons.any { it in s } } }
        fun find(kind: String, q: String): List<Row> { val w = q.trim().lowercase(); return of(kind).filter { w.isBlank() || it.title.lowercase().contains(w) || it.text.lowercase().contains(w) || it.source.lowercase().contains(w) } }
        fun source(r: Row) = (books[r.book] ?: r.book) + (if (r.page.isNotBlank()) ", pdf ${r.page}" else "")
    }
    private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("folk.json").bufferedReader().use { it.readText() }).also { kept = it }
    private fun strs(a: JSONArray?) = if (a == null) emptyList() else List(a.length()) { a.optString(it) }
    private fun ints(a: JSONArray?) = if (a == null) emptyList() else List(a.length()) { a.optInt(it) }
    fun parse(text: String): Data { val o = JSONObject(text); val b = o.getJSONObject("books"); val rows = ArrayList<Row>()
        fun each(key: String, f: (JSONObject) -> Row) { val a = o.getJSONArray(key); for (i in 0 until a.length()) rows += f(a.getJSONObject(i)) }
        each("superstitions") { x -> Row("superstition", "No. " + x.optString("no"), x.optString("t"), emptyList(), emptyList(), x.optString("src"), x.optString("b"), x.optString("pg"), strs(x.optJSONArray("fl")).joinToString(", "), ints(x.optJSONArray("se")), false) }
        each("charms") { x -> Row("charm", x.optString("n"), listOf(x.optString("for"), x.optString("tm")).filter { it.isNotBlank() }.joinToString(". "), strs(x.optJSONArray("w")), strs(x.optJSONArray("st")), "", x.optString("b"), x.optString("pg"), x.optString("fl"), ints(x.optJSONArray("se")), x.optString("ws").contains("page image", true)) }
        each("herbs") { x -> Row("herb", x.optString("n"), x.optString("t"), emptyList(), emptyList(), listOf(x.optString("k"), x.optString("o")).filter { it.isNotBlank() }.joinToString("; "), x.optString("b"), x.optString("pg"), x.optString("fl"), emptyList(), false) }
        each("customs") { x -> Row("custom", x.optString("n"), x.optString("t"), emptyList(), emptyList(), x.optString("k"), x.optString("b"), x.optString("pg"), x.optString("fl"), ints(x.optJSONArray("se")), false) }
        val s = o.getJSONArray("seasons")
        return Data(b.keys().asSequence().associateWith { b.getString(it) }, List(s.length()) { s.getJSONArray(it).let { a -> Season(a.getString(0), a.getInt(1), a.getInt(2), a.getInt(3), a.getInt(4)) } }, rows) }
}
