package net.magnum.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.mutableStateOf
import org.json.JSONObject

/**
 * The owner's own seals: medallions, scarabs and rings he painted on a magenta ground, cut out so they sit on any page (24 Dec 2026).
 * They come in the pack "seals" (data/seals.yours.json, art_hi/seal_NNNN.webp with transparency). One may be chosen to be worn in the title bar.
 */
object Seal {
    data class One(val id: String, val what: String, val ring: Boolean)
    val chosen = mutableStateOf("")
    private val cache = HashMap<String, Bitmap?>()
    fun all(ctx: Context): List<One> = runCatching { Packs.data(ctx, "seals").flatMap { f -> val a = JSONObject(f.readText()).getJSONArray("seals"); List(a.length()) { a.getJSONObject(it).let { o -> One(o.getString("id"), o.optString("what"), o.optBoolean("ring")) } } } }.getOrDefault(emptyList()).filter { Packs.file(ctx, "art_hi/${it.id}.webp") != null }
    fun load(ctx: Context) { chosen.value = ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE).getString("seal", "") ?: "" }
    fun choose(ctx: Context, id: String) { chosen.value = id; ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE).edit().putString("seal", id).apply() }
    /** The planet the owner has given a seal, or "" (his own assignment; no book is behind it). */
    fun planetOf(ctx: Context, id: String): String = ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE).getString("seal_planet_$id", "") ?: ""
    fun give(ctx: Context, id: String, planet: String) = ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE).edit().putString("seal_planet_$id", planet).apply()
    fun forPlanet(ctx: Context, planet: String): List<One> = all(ctx).filter { planetOf(ctx, it.id) == planet }
    fun bitmap(ctx: Context, id: String, small: Boolean): Bitmap? = if (id.isBlank()) null else cache.getOrPut(id + small) { Packs.file(ctx, "art_hi/$id.webp")?.let { f -> runCatching { BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = if (small) 6 else 1 }) }.getOrNull() } }
}
