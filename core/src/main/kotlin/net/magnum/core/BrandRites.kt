package net.magnum.core

import org.json.JSONObject

/**
 * Damon Brand's forty-nine Enochian rites as a paced course (tools/gen_brand_rites.py -> brand_rites.json and brand_sigils/): names and words exactly as his
 * book prints them, the steps restated, and each rite's sigil as a picture from the owner's own copy, for his own use. The words of each call are read from
 * the book's page; the app gives the page and how the call opens. The pacing is the book's: one rite at a time, in order, once a day; three days at least,
 * seven as the rule, and rest or move on after eleven.
 */
object BrandRites {
    data class Rite(val n: Int, val name: String, val purpose: String, val pages: String, val timing: String, val say: String, val powers: List<Pair<String, String>>, val steps: List<String>,
                    val callPage: String, val callOpens: String, val closing: String, val why: String, val sigil: String, val sigilPage: Int)
    data class Rule(val topic: String, val rule: String, val page: String)
    class Data(val book: String, val rites: List<Rite>, val rules: List<Rule>, val safety: List<String>)
    const val LEAST = 3; const val USUAL = 7; const val MOST = 11
    /** Where a rite stands by the days it has been done (pp. 13-14, 56-57). */
    fun standing(days: Int): String = when { days <= 0 -> "not begun"; days < LEAST -> "$days of at least $LEAST days"; days < USUAL -> "$days days: the book's least is met; seven is its rule"; days < MOST -> "$days days: done by the book's rule"
        else -> "$days days: the book says to rest or move on" }
    /** The rite the course is at: the first, in the book's order, not yet done for three days. Null when all are. */
    fun current(d: Data, days: (Int) -> Int): Rite? = d.rites.firstOrNull { days(it.n) < LEAST }
    /** The steps for the player: the record's steps, with the call's page set into the step that speaks it. */
    fun steps(r: Rite): List<String> = r.steps.map { st -> if (st.startsWith("Speak the call") && r.callPage.isNotBlank()) "$st\n\nThe words are in your copy, p. ${r.callPage}" + (if (r.callOpens.isNotBlank()) ": they open “${r.callOpens}…”" else "") + "." else st }
    fun parse(json: String): Data { val o = JSONObject(json); val a = o.getJSONArray("rites"); val ru = o.getJSONArray("rules"); val sa = o.getJSONArray("safety")
        return Data(o.getString("book"), (0 until a.length()).map { a.getJSONObject(it).let { x -> val p = x.getJSONArray("powers"); val st = x.getJSONArray("steps")
            Rite(x.getInt("n"), x.getString("name"), x.optString("purpose"), x.optString("pages"), x.optString("timing"), x.optString("say"), (0 until p.length()).map { p.getJSONArray(it).let { q -> q.getString(0) to q.getString(1) } },
                (0 until st.length()).map { st.getString(it) }, x.optString("call_page"), x.optString("call_opens"), x.optString("closing"), x.optString("why"), x.getString("sigil"), x.optInt("sigil_page")) } },
            (0 until ru.length()).map { ru.getJSONObject(it).let { x -> Rule(x.optString("topic"), x.optString("rule"), x.optString("page")) } }, (0 until sa.length()).map { sa.getString(it) }) }
    @Volatile private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("brand_rites.json").bufferedReader().use { it.readText() }).also { kept = it }
}
