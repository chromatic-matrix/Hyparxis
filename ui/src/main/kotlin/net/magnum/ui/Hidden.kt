package net.magnum.ui

import android.content.Context
import androidx.compose.runtime.mutableIntStateOf
import org.json.JSONObject

/**
 * Pictures the owner has removed by hand (the viewer's Remove button). A removed picture is left out of every gallery and of the viewer;
 * if it came by picture pack its files are deleted from the phone, which gives the space back. Nothing is lost for good: Archive, Removed pictures brings
 * a built-in picture back at a tap, and a pack's picture comes back when its pack is added again and the picture restored.
 */
object Hidden {
    /** Read by galleries so they redraw when a picture is removed or brought back. */
    val tick = mutableIntStateOf(0)
    private fun sp(ctx: Context) = ctx.getSharedPreferences("removed_pictures", Context.MODE_PRIVATE)
    @Volatile private var keys: Set<String>? = null
    private fun all(ctx: Context): Set<String> = keys ?: sp(ctx).all.keys.toSet().also { keys = it }
    fun isHidden(ctx: Context, key: String): Boolean = key.isNotBlank() && key in all(ctx)
    /** Removes [item]: remembered by key with its title, and any file of it that a pack brought is deleted. Returns the bytes freed. */
    fun hide(ctx: Context, item: SeeItem): Long { if (item.key.isBlank()) return 0
        var freed = 0L; listOfNotNull(Packs.file(ctx, item.path), ArtAbout.hiFile(ctx, item.hi), Packs.file(ctx, "art_hi/${item.key}.webp")).distinct().forEach { f -> freed += f.length(); f.delete() }
        sp(ctx).edit().putString(item.key, JSONObject().put("title", item.title).put("kind", item.kind).put("on", java.time.LocalDate.now().toString()).toString()).apply()
        keys = null; tick.intValue++; PaintedPictures.reload(); return freed }
    /** Removes one version of a picture that has two ([key] ends in #up or #first). The new version's file came by pack and is deleted; the first is built in and is hidden. */
    fun hideVersion(ctx: Context, key: String, title: String, file: java.io.File?): Long { val freed = file?.length() ?: 0L; file?.delete()
        sp(ctx).edit().putString(key, JSONObject().put("title", title).put("kind", if (key.endsWith("#up")) "the new version" else "the first version").put("on", java.time.LocalDate.now().toString()).toString()).apply()
        keys = null; tick.intValue++; ArtSkin.forget(); Packs.generation.intValue++; PaintedPictures.reload(); return freed }
    fun restore(ctx: Context, key: String) { sp(ctx).edit().remove(key).apply(); keys = null; tick.intValue++; ArtSkin.forget(); Packs.generation.intValue++; PaintedPictures.reload() }
    /** key, title, kind, day removed; newest first. */
    fun list(ctx: Context): List<List<String>> = sp(ctx).all.mapNotNull { (k, v) -> runCatching { JSONObject(v as String).let { listOf(k, it.optString("title", k), it.optString("kind"), it.optString("on")) } }.getOrNull() }.sortedByDescending { it[3] }
}
