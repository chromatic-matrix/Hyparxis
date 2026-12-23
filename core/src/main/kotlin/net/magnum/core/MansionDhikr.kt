package net.magnum.core

import org.json.JSONObject

/**
 * Al-Kattani's practice for the Moon's mansion from the owner's copy of Manbaʿ Uṣūl al-Ḥikma, pp. 658-671 (tools/gen_mansion_dhikr.py -> mansion_dhikr.json):
 * the verse, the Names with their counts, and the aim, as the record holds them. The book gives 26 mansions; the 2nd and the 28th are absent. The Names are
 * left in the book's own transliteration and are not translated. An entry aimed against a person keeps its mark and is shown only with flagged workings on.
 */
object MansionDhikr {
    data class Row(val mansion: Int, val name: String, val verse: String, val names: String, val aim: String, val flagged: Boolean, val page: String)
    class Data(val book: String, val rows: List<Row>) { fun of(mansion: Int) = rows.firstOrNull { it.mansion == mansion } }
    fun parse(json: String): Data { val o = JSONObject(json); val a = o.getJSONArray("rows")
        return Data(o.getString("book"), (0 until a.length()).map { a.getJSONObject(it).let { x -> Row(x.getInt("mansion"), x.getString("name"), x.optString("verse"), x.getString("names"), x.getString("aim"), x.optBoolean("flag"), x.optString("page")) } }) }
    @Volatile private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("mansion_dhikr.json").bufferedReader().use { it.readText() }).also { kept = it }
}
