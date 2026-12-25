package net.magnum.core

import org.json.JSONObject

/** When each idea first appears and who is said to have taken it from whom (tools/gen_provenance.py, from Campion's history). A claim keeps the status the book gives it. */
object Provenance {
    data class Moment(val whenText: String, val where: String, val what: String, val source: String, val page: String, val themes: List<String>)
    data class Claim(val claim: String, val status: String, val who: String, val page: String, val themes: List<String>) {
        /** How firmly the book states it, read from its own wording. */
        val weight get() = status.lowercase().let { when { "reject" in it || "overturned" in it -> "rejected"; "disput" in it || "debat" in it || "contest" in it || "uncertain" in it -> "disputed"; "attest" in it || "document" in it -> "attested"; else -> "the author's judgment" } } }
    class Data(val book: String, val themes: List<String>, val timeline: List<Moment>, val borrowings: List<Claim>)
    private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("provenance.json").bufferedReader().use { it.readText() }).also { kept = it }
    private fun strs(a: org.json.JSONArray): List<String> = List(a.length()) { a.getString(it) }
    fun parse(text: String): Data {
        val o = JSONObject(text)
        val t = o.getJSONArray("timeline")
        val b = o.getJSONArray("borrowings")
        val tl = List(t.length()) { val x = t.getJSONObject(it); Moment(x.optString("when"), x.optString("where"), x.optString("what"), x.optString("src"), x.optString("pg"), strs(x.getJSONArray("th"))) }
        val bo = List(b.length()) { val x = b.getJSONObject(it); Claim(x.optString("claim"), x.optString("status"), x.optString("who"), x.optString("pg"), strs(x.getJSONArray("th"))) }
        return Data(o.getString("book"), strs(o.getJSONArray("themes")), tl, bo)
    }
}
