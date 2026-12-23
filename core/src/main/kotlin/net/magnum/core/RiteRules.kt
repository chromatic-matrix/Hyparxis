package net.magnum.core

import org.json.JSONObject

/**
 * What the owner's books say of how a working is made (tools/gen_rite_rules.py -> rite_rules.json): the design rules of every mined book that has them, filed
 * by method; whole rituals and spells with their steps; and the tables that tie a named oil, blend, colour, fabric, herb or ink to a purpose. The rite
 * designer builds its method sections from these in the books' own order, the book that is about the method first. A working its reader marked baneful or
 * coercive keeps the mark and is never proposed.
 */
object RiteRules {
    private val WORDS = setOf("PRAYER", "RITE", "TIMING"); private val CRAFTS = setOf("CORD", "CANDLE", "STONE")
    data class Rule(val methods: List<String>, val byTopic: List<String>, val topic: String, val rule: String, val why: String, val book: String, val page: String, val weight: Map<String, Double>) { val source get() = book + if (page.isNotBlank()) ", p. $page" else "" }
    data class Work(val methods: List<String>, val name: String, val purpose: String, val timing: String, val materials: String, val steps: List<String>, val book: String, val page: String, val flagged: Boolean, val hazard: String) { val source get() = book + if (page.isNotBlank()) ", p. $page" else "" }
    data class Purpose(val kind: String, val name: String, val use: String, val book: String, val page: String) { val source get() = book + if (page.isNotBlank()) ", p. $page" else "" }
    class Data(val books: List<String>, val rules: List<Rule>, val works: List<Work>, val purpose: List<Purpose>) {
        /** The rules for a method: those whose own topic names it first, then the book most given to it, in the book's order. */
        fun rulesFor(method: String, most: Int = 14) = rules.filter { method in it.methods }.sortedWith(compareBy<Rule> { method in WORDS && it.methods.any { m -> m in CRAFTS } }   // a rule about the words said over a knot belongs to the cord first
            .thenByDescending { method in it.byTopic }.thenByDescending { it.weight[method] ?: 0.0 }).take(most)
        /** The whole working of a method that best meets the words of the aim; never one that is marked. */
        fun workFor(method: String, words: List<String>): Work? = works.filter { method in it.methods && !it.flagged }.maxByOrNull { w -> val t = (w.name + " " + w.purpose).lowercase(); words.count { t.contains(it) } * 10 + (if (w.methods.size == 1) 2 else 0) + minOf(w.steps.size, 9) / 3 }
        /** The workings of a method that their readers marked as aimed against a person or as coercive: named so the owner knows they are in his books; never built into a rite. */
        fun markedFor(method: String, most: Int = 6): List<Work> = works.filter { method in it.methods && it.flagged }.distinctBy { it.name }.take(most)
        /** Whole workings of a method whose name or purpose carries a word of the aim, best first; never a marked one. */
        fun worksFor(method: String, words: List<String>, most: Int = 3): List<Work> = works.filter { method in it.methods && !it.flagged }.map { w -> val t = (w.name + " " + w.purpose).lowercase(); w to words.count { t.contains(it) } }
            .filter { it.second > 0 }.sortedByDescending { it.second }.distinctBy { it.first.name }.take(most).map { it.first }
        /** Named things whose stated use meets the words of the aim, at most [each] of a kind. */
        fun things(words: List<String>, each: Int = 3, most: Int = 12): List<Purpose> = purpose.map { p -> p to words.count { p.use.lowercase().contains(it) } }.filter { it.second > 0 }.sortedByDescending { it.second }
            .groupBy { it.first.kind }.flatMap { it.value.take(each) }.sortedByDescending { it.second }.take(most).map { it.first }
    }
    private fun list(o: JSONObject, k: String) = o.optJSONArray(k)?.let { a -> (0 until a.length()).map { a.getString(it) } } ?: emptyList()
    fun parse(json: String): Data { val o = JSONObject(json); val r = o.getJSONArray("rules"); val w = o.getJSONArray("works"); val p = o.getJSONArray("purpose")
        return Data(list(o, "books"), (0 until r.length()).map { r.getJSONObject(it).let { x -> val ws = x.optJSONObject("w")
                Rule(list(x, "m"), list(x, "t"), x.optString("topic"), x.getString("rule"), x.optString("why"), x.optString("book"), x.optString("page"), ws?.keys()?.asSequence()?.associateWith { ws.optDouble(it, 0.0) } ?: emptyMap()) } },
            (0 until w.length()).map { w.getJSONObject(it).let { x -> Work(list(x, "m"), x.optString("name"), x.optString("purpose"), x.optString("timing"), x.optString("materials"), list(x, "steps"), x.optString("book"), x.optString("page"), x.optBoolean("flag"), x.optString("hazard")) } },
            (0 until p.length()).map { p.getJSONObject(it).let { x -> Purpose(x.optString("kind"), x.optString("name"), x.optString("use"), x.optString("book"), x.optString("page")) } }) }
    @Volatile private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: parse(ctx.assets.open("rite_rules.json").bufferedReader().use { it.readText() }).also { kept = it }
}
