package net.magnum.core

import org.json.JSONObject

/** Where the owner left things, kept on the phone (owner, 20 Dec 2026: "anytime I click anything the state starts over").
 *  Pure rules here (tested); [Store] keeps them in the "kept_state" preferences, which the backup and export already include
 *  with every other preference file. Nothing leaves the phone. */
object Kept {
    const val DAY_MS = 86_400_000L

    /** A ritual left part way: the step reached (0-based), the seconds left on a timer, and when it was left. */
    data class RitualPlace(val key: String, val name: String, val step: Int, val total: Int, val timerLeft: Int, val leftAt: Long) {
        fun json(): JSONObject = JSONObject().put("key", key).put("name", name).put("step", step).put("total", total).put("timer", timerLeft).put("at", leftAt)
        companion object { fun of(o: JSONObject) = RitualPlace(o.getString("key"), o.optString("name"), o.optInt("step"), o.optInt("total"), o.optInt("timer"), o.optLong("at")) }
    }
    enum class Offer { NONE, CONTINUE_FIRST, START_AGAIN_FIRST }

    /** What to offer when a ritual with [total] steps is opened again. Nothing to continue at step 1 with no timer,
     *  or when the steps changed under it; left more than a day ago, Start again comes first. */
    fun offer(p: RitualPlace?, total: Int, now: Long): Offer = when {
        p == null || total <= 0 || p.step >= total || p.total != total -> Offer.NONE
        p.step == 0 && p.timerLeft <= 0 -> Offer.NONE
        now - p.leftAt > DAY_MS -> Offer.START_AGAIN_FIRST
        else -> Offer.CONTINUE_FIRST
    }

    /** The ritual to name on Today's continue card: the latest one left within a day. */
    fun latest(all: List<RitualPlace>, now: Long): RitualPlace? = all.filter { now - it.leftAt <= DAY_MS && offer(it, it.total, now) != Offer.NONE }.maxByOrNull { it.leftAt }

    /** "Done today" marks are stored as "date|id"; only today's are kept when one is toggled. */
    fun doneOn(marks: Set<String>, day: String): Set<String> = marks.filter { it.startsWith("$day|") }.map { it.substringAfter('|') }.toSet()
    fun toggle(marks: Set<String>, day: String, id: String): Set<String> {
        val today = marks.filter { it.startsWith("$day|") }.toSet(); val m = "$day|$id"
        return if (m in today) today - m else today + m
    }

    /** The last place in the app: an area name, an inner place in it (may be blank), and a label to show. */
    data class Place(val area: String, val inner: String, val label: String)
    fun placeLine(p: Place?): String? = p?.takeIf { it.area.isNotBlank() && it.area != "TODAY" }?.let { "Back to where you were: ${it.label}" }
    fun placeJson(p: Place): String = JSONObject().put("area", p.area).put("inner", p.inner).put("label", p.label).toString()
    fun placeOf(s: String?): Place? = s?.let { runCatching { JSONObject(it).let { o -> Place(o.getString("area"), o.optString("inner"), o.optString("label")) } }.getOrNull() }

    /** A back stack written as plain strings: each screen is its name then its fields (see ArcanaNav.encode). */
    fun stackJson(s: List<List<String>>): String = org.json.JSONArray(s.map { org.json.JSONArray(it) }).toString()
    fun stackOf(s: String?): List<List<String>> = if (s.isNullOrBlank()) emptyList() else runCatching {
        val a = org.json.JSONArray(s); (0 until a.length()).map { i -> a.getJSONArray(i).let { b -> (0 until b.length()).map { b.getString(it) } } } }.getOrDefault(emptyList())

    /** Scroll places are written as "index,offset"; anything else reads as the top. */
    fun scrollOf(s: String?): Pair<Int, Int> = s?.split(',')?.takeIf { it.size == 2 }?.let { (a, b) -> (a.toIntOrNull() ?: 0).coerceAtLeast(0) to (b.toIntOrNull() ?: 0).coerceAtLeast(0) } ?: (0 to 0)

    class Store(ctx: android.content.Context) {
        private val scroll = ctx.getSharedPreferences("kept_scroll", android.content.Context.MODE_PRIVATE)
        /** The whole back stack of an area, kept when the app is closed. */
        fun stack(area: String): List<List<String>> = stackOf(sp.getString("stack:$area", null))
        fun setStack(area: String, s: List<List<String>>) = sp.edit().putString("stack:$area", stackJson(s)).apply()
        /** The scroll place of one list on one screen; [forget] drops every list of a screen that was closed. */
        fun scroll(key: String): Pair<Int, Int> = scrollOf(scroll.getString(key, null))
        fun setScroll(key: String, index: Int, offset: Int) { val e = scroll.edit(); if (scroll.all.size > 400) e.clear()
            if (index == 0 && offset == 0) e.remove(key) else e.putString(key, "$index,$offset"); e.apply() }
        fun forget(prefix: String) { val e = scroll.edit(); scroll.all.keys.filter { it.startsWith(prefix) }.forEach { e.remove(it) }; e.apply() }
        private val sp = ctx.getSharedPreferences("kept_state", android.content.Context.MODE_PRIVATE)
        fun ritual(key: String): RitualPlace? = sp.getString("rite:$key", null)?.let { runCatching { RitualPlace.of(JSONObject(it)) }.getOrNull() }
        fun rituals(): List<RitualPlace> = sp.all.filterKeys { it.startsWith("rite:") }.values.mapNotNull { runCatching { RitualPlace.of(JSONObject(it as String)) }.getOrNull() }
        fun saveRitual(p: RitualPlace) = sp.edit().putString("rite:${p.key}", p.json().toString()).apply()
        fun clearRitual(key: String) = sp.edit().remove("rite:$key").apply()
        /** Drafts of typed text (journal entry, intention, notes), kept until saved or cleared. */
        fun draft(key: String): String = sp.getString("draft:$key", "") ?: ""
        fun saveDraft(key: String, text: String) = sp.edit().apply { if (text.isEmpty()) remove("draft:$key") else putString("draft:$key", text) }.apply()
        fun string(key: String): String? = sp.getString("v:$key", null)
        fun putString(key: String, v: String?) = sp.edit().apply { if (v == null) remove("v:$key") else putString("v:$key", v) }.apply()
        fun count(id: String): Int = sp.getInt("count:$id", 0)
        fun setCount(id: String, n: Int) = sp.edit().apply { if (n <= 0) remove("count:$id") else putInt("count:$id", n) }.apply()
        fun done(day: String): Set<String> = doneOn(sp.getStringSet("done", emptySet()) ?: emptySet(), day)
        fun toggleDone(day: String, id: String) = sp.edit().putStringSet("done", toggle(sp.getStringSet("done", emptySet()) ?: emptySet(), day, id)).apply()
        fun place(): Place? = placeOf(sp.getString("place", null))
        fun setPlace(p: Place) = sp.edit().putString("place", placeJson(p)).apply()
    }
}
