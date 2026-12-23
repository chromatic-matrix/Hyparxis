package net.magnum.core

import org.json.JSONObject

/**
 * Shadow work from two of the owner's books (tools/gen_shadow.py -> shadow_work.json): Knight, Dark Shadow, Golden Shadow, and Mística, The Esoteric Carl Jung.
 * Prompts are the books' questions restated, exercises their steps restated, each with its page. The books' own safeguards open the work and stay one tap away.
 * The app adds nothing to them but one line of its own about a crisis, which says it is the app's. This is self-study from books, not therapy, and the books say so.
 */
object ShadowWork {
    data class Prompt(val book: String, val group: String, val text: String, val page: String, val day: Int)
    data class Spread(val book: String, val name: String, val purpose: String, val theme: String, val needs: String, val page: String, val positions: List<Pair<String, String>>, val steps: List<String>, val warning: String)
    data class Work(val book: String, val kind: String, val name: String, val purpose: String, val theme: String, val materials: String, val page: String, val steps: List<String>, val duration: String, val frequency: String, val record: String, val warning: String)
    data class Idea(val book: String, val term: String, val meaning: String, val attribution: String, val page: String)
    data class Rule(val book: String, val topic: String, val rule: String, val page: String)
    class Data(val books: Map<String, String>, val gate: List<Pair<String, String>>, val rules: List<Rule>, val prompts: List<Prompt>, val spreads: List<Spread>, val works: List<Work>, val ideas: List<Idea>) {
        /** The thirty prompts of Knight's six-week course, in order (pp. 179-182). */
        val course: List<Prompt> = prompts.filter { it.day > 0 }.sortedBy { it.day }
        /** The day's prompt of the course: day one on the day it was begun, one a day, none before it begins or after the thirtieth. */
        fun courseDay(beganEpochDay: Long, todayEpochDay: Long): Prompt? = if (beganEpochDay <= 0) null else course.getOrNull((todayEpochDay - beganEpochDay).toInt())
        /** Mística's Shadow Journal question, asked daily (p. 50). */
        val daily: Prompt? = prompts.firstOrNull { it.book == "M" && it.page == "50" }
        val groups: List<String> = prompts.map { it.group }.filter { it.isNotBlank() }.distinct()
        /** The steps for the ritual player: what is needed, the steps, then what the book says to write down. */
        fun steps(w: Work): List<String> = listOfNotNull(if (w.materials.isNotBlank()) "Have ready: ${w.materials}." else null, if (w.warning.isNotBlank()) "The book's caution: ${w.warning}" else null) + w.steps + listOfNotNull(if (w.record.isNotBlank()) "Afterwards, write down: ${w.record}." else null)
    }
    /** The app's own line, shown with the books' safeguards and marked as the app's. Neither book gives one. */
    const val OWN_LINE = "The app's own note, not from either book: if you are thinking of harming yourself, or you are in danger, stop here and call your local emergency number or a crisis line now. This work can wait."
    fun parse(json: String): Data { val o = JSONObject(json); val b = o.getJSONObject("books")
        fun <T> rows(k: String, f: (org.json.JSONArray) -> T): List<T> = o.getJSONArray(k).let { a -> (0 until a.length()).map { f(a.getJSONArray(it)) } }
        fun strs(a: org.json.JSONArray) = (0 until a.length()).map { a.getString(it) }
        val sp = o.getJSONArray("spreads"); val wk = o.getJSONArray("works")
        return Data(b.keys().asSequence().associateWith { b.getString(it) }, rows("gate") { it.getString(0) to it.getString(1) }, rows("rules") { Rule(it.getString(0), it.getString(1), it.getString(2), it.getString(3)) },
            rows("prompts") { Prompt(it.getString(0), it.getString(1), it.getString(2), it.getString(3), it.getInt(4)) },
            (0 until sp.length()).map { sp.getJSONObject(it).let { x -> val p = x.getJSONArray("positions"); Spread(x.getString("book"), x.getString("name"), x.optString("purpose"), x.optString("theme"), x.optString("needs"), x.optString("page"), (0 until p.length()).map { p.getJSONArray(it).let { q -> q.getString(0) to q.getString(1) } }, strs(x.getJSONArray("steps")), x.optString("warning")) } },
            (0 until wk.length()).map { wk.getJSONObject(it).let { x -> Work(x.getString("book"), x.optString("kind"), x.getString("name"), x.optString("purpose"), x.optString("theme"), x.optString("materials"), x.optString("page"), strs(x.getJSONArray("steps")), x.optString("duration"), x.optString("frequency"), x.optString("record"), x.optString("warning")) } },
            rows("ideas") { Idea(it.getString(0), it.getString(1), it.getString(2), it.getString(3), it.getString(4)) }) }
    @Volatile private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("shadow_work.json").bufferedReader().use { it.readText() }).also { kept = it }
}
