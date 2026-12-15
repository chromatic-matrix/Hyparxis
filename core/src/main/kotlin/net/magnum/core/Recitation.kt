package net.magnum.core

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/**
 * Recitations with counts (wird, litany, psalm, mantra, call): a list you keep, each with how many times and when,
 * a counter for the sitting, and a record of which you completed each day. The counts come from the source you choose.
 */
object Recitation {
    enum class When(val label: String) { MORNING("Morning"), EVENING("Evening"), BOTH("Morning and evening"), ANY("Any time") }
    data class Item(val id: Long, val title: String, val text: String, val count: Int, val `when`: When, val source: String = "")

    fun json(i: Item) = JSONObject().put("id", i.id).put("title", i.title).put("text", i.text).put("count", i.count).put("when", i.`when`.name).put("source", i.source)
    fun from(o: JSONObject) = Item(o.getLong("id"), o.getString("title"), o.optString("text"), o.optInt("count", 1).coerceAtLeast(1),
        runCatching { When.valueOf(o.optString("when")) }.getOrDefault(When.ANY), o.optString("source"))

    /** Which sittings an item needs today: one for morning/evening/any, two for both. */
    fun sittings(i: Item) = if (i.`when` == When.BOTH) 2 else 1

    class Store(ctx: android.content.Context) {
        private val sp = ctx.getSharedPreferences("recitations", android.content.Context.MODE_PRIVATE)
        fun items(): List<Item> = runCatching { JSONArray(sp.getString("items", "[]")).let { a -> (0 until a.length()).map { from(a.getJSONObject(it)) } } }.getOrDefault(emptyList())
        fun save(list: List<Item>) = sp.edit().putString("items", JSONArray(list.map(::json)).toString()).apply()
        fun add(i: Item) = save(items().filter { it.id != i.id } + i)
        fun remove(id: Long) = save(items().filter { it.id != id })
        /** Completed sittings of an item on a day. */
        fun done(id: Long, day: LocalDate = LocalDate.now()) = sp.getInt("d:$day:$id", 0)
        fun complete(id: Long, day: LocalDate = LocalDate.now()) = sp.edit().putInt("d:$day:$id", done(id, day) + 1).apply()
        /** Days in a row (ending today or yesterday) on which every item was fully completed. */
        fun streak(today: LocalDate = LocalDate.now()): Int { val its = items(); if (its.isEmpty()) return 0
            fun full(d: LocalDate) = its.all { done(it.id, d) >= sittings(it) }
            var d = if (full(today)) today else today.minusDays(1); var n = 0
            while (full(d) && n < 3650) { n++; d = d.minusDays(1) }; return n }
    }
}
