package net.magnum.core

import android.content.Context
import org.json.JSONArray
import java.io.File

/**
 * Daily practice ids became stable in 1.07 (audit D-17): record + section + item key instead of the steps' wording. The generator writes
 * table daily_practice_id_map (old id -> new id); this moves, once per database build, everything the owner saved under an old id:
 * favourites, ratings, the day's sets (store "daily_practice"), "Recently opened" and "Favourites" entries ("p:<id>"), the kept open item,
 * counter and count, and voice recordings (practice_voice/<id>.m4a). Course progress is kept by book and day number, so it needs no move.
 */
object PracticeIdMigration {
    /** The daily_practice store after the move: (values to put, keys to remove). Pure, for the test. */
    fun prefs(all: Map<String, Any?>, map: Map<String, String>): Pair<Map<String, Any?>, Set<String>> {
        val put = LinkedHashMap<String, Any?>(); val remove = LinkedHashSet<String>()
        fun id(s: String) = map[s] ?: s
        for ((k, v) in all) {
            when {
                k == "favourites" && v is Set<*> -> { val now = v.filterIsInstance<String>().map(::id).toSet(); if (now != v) put[k] = now }
                (k.startsWith("rating:") || k.startsWith("last:")) -> { val p = k.substringBefore(':'); val old = k.substringAfter(':'); val nu = map[old]
                    if (nu != null && nu != old) { remove += k; if (!all.containsKey("$p:$nu")) put["$p:$nu"] = v } }
                k.startsWith("set:") && v is String -> { val now = v.split(',').joinToString(",") { if (it.isBlank()) it else id(it) }; if (now != v) put[k] = now }
            }
        }
        return put to remove
    }

    /** A list of entries stored as JSON objects with a ref "r" ("Recently opened" and "Favourites"): "p:<old>" becomes "p:<new>". */
    fun refsJson(json: String?, map: Map<String, String>): String? {
        if (json.isNullOrBlank()) return null
        val a = runCatching { JSONArray(json) }.getOrNull() ?: return null
        var changed = false
        for (i in 0 until a.length()) { val o = a.optJSONObject(i) ?: continue; val r = o.optString("r")
            if (r.startsWith("p:")) map[r.removePrefix("p:")]?.let { o.put("r", "p:$it"); changed = true } }
        return if (changed) a.toString() else null
    }

    /** Runs the move once for this database build (marker "ids_moved_for" in the daily_practice store). Call off the main thread. */
    fun runOnce(ctx: Context, core: CoreDb) {
        val dp = ctx.getSharedPreferences("daily_practice", Context.MODE_PRIVATE)
        val build = runCatching { core.version() }.getOrDefault("")
        if (dp.getString("ids_moved_for", null) == build) return
        val map = core.dailyPracticeIdMap()
        if (map.isNotEmpty()) {
            val (put, remove) = prefs(dp.all, map)
            val e = dp.edit(); remove.forEach { e.remove(it) }
            put.forEach { (k, v) -> @Suppress("UNCHECKED_CAST") when (v) { is Set<*> -> e.putStringSet(k, v as Set<String>); is String -> e.putString(k, v); is Int -> e.putInt(k, v); is Boolean -> e.putBoolean(k, v); is Long -> e.putLong(k, v); is Float -> e.putFloat(k, v) } }
            e.apply()
            for (store in listOf("recents", "favourites")) { val sp = ctx.getSharedPreferences(store, Context.MODE_PRIVATE)
                refsJson(sp.getString("list", null), map)?.let { sp.edit().putString("list", it).apply() } }
            // the kept open item and counter ("v:dp:open", "v:dp:counter") and the counter's count ("count:<id>") in store "kept_state" (Kept.Store)
            val kept = ctx.getSharedPreferences("kept_state", Context.MODE_PRIVATE); val ke = kept.edit()
            kept.all.forEach { (k, v) ->
                if (k.startsWith("v:dp:") && v is String) map[v]?.let { ke.putString(k, it) }
                if (k.startsWith("count:") && v is Int) map[k.removePrefix("count:")]?.let { n -> if (!kept.contains("count:$n")) { ke.remove(k); ke.putInt("count:$n", v) } } }
            ke.apply()
            val dir = File(ctx.filesDir, PracticeVoice.DIR)
            if (dir.isDirectory) map.forEach { (o, n) -> val f = File(dir, PracticeVoice.fileName(o)); val t = File(dir, PracticeVoice.fileName(n))
                if (f.isFile && !t.exists()) f.renameTo(t) }
        }
        dp.edit().putString("ids_moved_for", build).apply()
    }
}
