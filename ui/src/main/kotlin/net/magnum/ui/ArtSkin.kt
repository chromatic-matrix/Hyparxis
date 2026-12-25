package net.magnum.ui

import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.graphics.drawscope.withTransform
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.unit.TextUnit
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

/*
 * The art skin (owner, 21 Dec 2026: "use Ars Sacra and all the sacred art research to make the app look more artistic ... the UI, icons,
 * theme ... what I actually see"). Real painted and gilded art on screen, cut by tools/gen_art_skin.py into assets/art:
 * museum works flagged public domain (Met Open Access CC0, Art Institute of Chicago) and plates painted for the app.
 * Backdrops behind each tab, gilded nine-slice frames round cards and texts, header bands, picture tiles, medallions and a gallery.
 * Nothing is decoded on the main thread or during composition (produceState on Dispatchers.IO); bitmaps are down-sampled to the
 * size they are drawn at and held in one LRU cache capped at 64 MB; nothing animates. A missing manifest or image draws nothing,
 * so the app looks exactly as before. Settings: Archive -> Settings -> Look and feel -> "Art skin", "Frames", "Backdrop".
 */

/** The pure parts: nine-slice geometry, the crop that covers a view, the decode sample size, WCAG contrast. Tested in suite ArtSkinTest. */
object ArtMath {
    /** One piece of a nine-slice: the source rectangle in the bitmap and where it is drawn. */
    data class Cell(val sx: Int, val sy: Int, val sw: Int, val sh: Int, val dx: Float, val dy: Float, val dw: Float, val dh: Float)

    /**
     * A true nine-slice of a [srcW] x [srcH] frame cut at [slice] (left, top, right, bottom as fractions of the source), drawn round a
     * [dstW] x [dstH] box with the frame [border] px thick on average. Corners keep their aspect (one scale); edges are tiled in whole
     * tiles, each stretched a little so a whole number fits (CSS border-image "round"); the centre is left empty.
     */
    fun nineSlice(srcW: Int, srcH: Int, slice: List<Float>, dstW: Float, dstH: Float, border: Float): List<Cell> {
        if (srcW <= 0 || srcH <= 0 || slice.size < 4 || dstW <= 0f || dstH <= 0f || border <= 0f) return emptyList()
        val l = (slice[0] * srcW).roundToInt().coerceIn(1, srcW / 2); val t = (slice[1] * srcH).roundToInt().coerceIn(1, srcH / 2)
        val r = (slice[2] * srcW).roundToInt().coerceIn(1, srcW / 2); val b = (slice[3] * srcH).roundToInt().coerceIn(1, srcH / 2)
        var s = border / ((l + t + r + b) / 4f)
        s = min(s, min(dstW / (l + r), dstH / (t + b)))           // a small box: the corners shrink so they never overlap
        val L = l * s; val T = t * s; val R = r * s; val B = b * s
        val out = ArrayList<Cell>(16)
        out += Cell(0, 0, l, t, 0f, 0f, L, T); out += Cell(srcW - r, 0, r, t, dstW - R, 0f, R, T)
        out += Cell(0, srcH - b, l, b, 0f, dstH - B, L, B); out += Cell(srcW - r, srcH - b, r, b, dstW - R, dstH - B, R, B)
        val midW = srcW - l - r; val midH = srcH - t - b
        val spanX = dstW - L - R; val spanY = dstH - T - B
        if (midW > 0 && spanX > 0.5f) { val n = tiles(spanX, midW * s); val w = spanX / n
            for (i in 0 until n) { out += Cell(l, 0, midW, t, L + i * w, 0f, w, T); out += Cell(l, srcH - b, midW, b, L + i * w, dstH - B, w, B) } }
        if (midH > 0 && spanY > 0.5f) { val n = tiles(spanY, midH * s); val h = spanY / n
            for (i in 0 until n) { out += Cell(0, t, l, midH, 0f, T + i * h, L, h); out += Cell(srcW - r, t, r, midH, dstW - R, T + i * h, R, h) } }
        return out
    }

    /** How many whole tiles of length [tile] fill [span] (at least one). */
    fun tiles(span: Float, tile: Float): Int = if (tile <= 0f) 1 else max(1, (span / tile).roundToInt())

    /** The source rectangle (x, y, w, h) of a [srcW] x [srcH] image that covers a [dstW] x [dstH] view, centred on the focal point ([fx], [fy] fractions). */
    fun coverRect(srcW: Int, srcH: Int, dstW: Int, dstH: Int, fx: Float = 0.5f, fy: Float = 0.5f): IntArray {
        if (srcW <= 0 || srcH <= 0 || dstW <= 0 || dstH <= 0) return intArrayOf(0, 0, max(srcW, 0), max(srcH, 0))
        val aspect = dstW.toFloat() / dstH
        var w = srcW.toFloat(); var h = w / aspect
        if (h > srcH) { h = srcH.toFloat(); w = h * aspect }
        val x = (fx * srcW - w / 2).coerceIn(0f, srcW - w); val y = (fy * srcH - h / 2).coerceIn(0f, srcH - h)
        return intArrayOf(x.roundToInt(), y.roundToInt(), w.roundToInt().coerceAtMost(srcW), h.roundToInt().coerceAtMost(srcH))
    }

    /** The largest power-of-two sample size that still leaves the image at least [reqW] x [reqH] (1 when either is unknown). */
    fun sampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        if (reqW <= 0 || reqH <= 0) return 1
        var s = 1
        while (srcW / (s * 2) >= reqW && srcH / (s * 2) >= reqH) s *= 2
        return s
    }

    /**
     * Lays a title of words ([lens] letters each) as lines of square letter tiles: the largest tile size from [maxH] down toward [minH] px at
     * which every line fits [maxW] in at most [maxLines] lines (a space is [gap] of a tile; lines break only between words). If none fits, the
     * size that fits the longest word, as many lines as it needs. Returns the tile size and each line's word indices.
     */
    fun titleLayout(lens: List<Int>, maxW: Float, maxH: Float, minH: Float, maxLines: Int = 2, gap: Float = 0.4f): Pair<Float, List<List<Int>>> {
        if (lens.isEmpty() || maxH <= 0f) return maxH to emptyList()
        fun wrap(h: Float): List<List<Int>>? {
            val lines = ArrayList<MutableList<Int>>(); var w = 0f
            lens.forEachIndexed { i, n -> val ww = n * h
                if (ww > maxW + 0.5f) return null
                if (lines.isEmpty() || w + gap * h + ww > maxW + 0.5f) { lines += mutableListOf(i); w = ww } else { lines.last() += i; w += gap * h + ww } }
            return lines
        }
        var h = maxH; val step = max(1f, maxH * 0.05f)
        while (h >= minH) { val l = wrap(h); if (l != null && l.size <= maxLines) return h to l; h -= step }
        val hh = min(minH, maxW / max(1, lens.max()))
        return hh to (wrap(hh) ?: lens.indices.map { listOf(it) })
    }

    /** The words of [s], lower case, split at spaces, hyphens and other separators ("Het-Her" -> het, her). */
    fun nameTokens(s: String): List<String> = s.lowercase().split(Regex("[^\\p{L}'’]+")).filter { it.isNotEmpty() }

    /** The key whose names (any of them, as whole words in order) appear in [name]; the longest name wins ("Sekhmet-Bast" -> Sekhmet). */
    fun matchName(name: String, names: Map<String, List<String>>): String? {
        val t = nameTokens(name); if (t.isEmpty()) return null
        var best: String? = null; var bestLen = 0
        names.forEach { (k, aliases) -> aliases.forEach { a -> val at = nameTokens(a)
            if (at.isNotEmpty() && at.size <= t.size && (0..t.size - at.size).any { i -> t.subList(i, i + at.size) == at } && a.length > bestLen) { best = k; bestLen = a.length } } }
        return best
    }

    private fun lin(c: Int): Double { val v = c / 255.0; return if (v <= 0.04045) v / 12.92 else ((v + 0.055) / 1.055).pow(2.4) }
    /** WCAG 2.1 relative luminance of an sRGB colour. */
    fun relLum(r: Int, g: Int, b: Int): Double = 0.2126 * lin(r) + 0.7152 * lin(g) + 0.0722 * lin(b)
    /** WCAG 2.1 contrast ratio between two relative luminances. */
    fun contrast(l1: Double, l2: Double): Double = (max(l1, l2) + 0.05) / (min(l1, l2) + 0.05)
    /** A colour [over] blended with alpha [a] over [under] in sRGB, as Android composites: the result's relative luminance. */
    fun lumUnderScrim(under: Triple<Int, Int, Int>, over: Triple<Int, Int, Int>, a: Float): Double {
        fun mix(x: Int, y: Int) = (x * (1 - a) + y * a).roundToInt().coerceIn(0, 255)
        return relLum(mix(under.first, over.first), mix(under.second, over.second), mix(under.third, over.third))
    }
}

/** Who made a work and where it is kept, or that it was painted for the app. */
data class ArtCreditInfo(val title: String, val maker: String, val date: String, val culture: String, val museum: String, val url: String,
                         val licence: String, val painted: Boolean = false) {
    /** "Title, maker, date. Museum. Public domain", or the painted note. */
    val line: String get() = if (painted) "$title. $licence."
        else listOf(title, maker, date).filter { it.isNotBlank() }.joinToString(", ") + (if (museum.isNotBlank()) ". $museum" else "") + ". Public domain"
}

/** One asset of the skin: a backdrop, band, frame, plate or medallion. Fractions: [slice] and [pad] (left, top, right, bottom) for frames;
 *  [hole] and [text] (x0, y0, x1, y1) for plates. */
data class ArtAsset(val key: String, val path: String, val credit: ArtCreditInfo, val slice: List<Float> = emptyList(), val pad: List<Float> = emptyList(),
                    val hole: List<Float> = emptyList(), val text: List<Float> = emptyList(), val scrim: Float = 0.3f, val w: Int = 0, val h: Int = 0, val shape: String = "",
                    /** pieces (second painted set): [alpha] the fill or glaze alpha the generator checked for contrast; [ink] and [glaze] a banner's text and glaze
                     *  colours ("#RRGGBB"); [caps] a banner's end caps as a fraction of its width (only the middle stretches) */
                    val alpha: Float = 0f, val category: String = "", val ink: String = "", val glaze: String = "", val caps: Float = 0f)

/** One work of the pack: its tile, its gallery image and the scrim it needs as a backdrop. */
data class ArtWork(val key: String, val category: String, val tile: String, val gallery: String, val w: Int, val h: Int, val scrim: Float, val hero: Boolean, val credit: ArtCreditInfo)

/** art/manifest.json, as tools/gen_art_skin.py writes it. */
class ArtManifest(val works: Map<String, ArtWork>, val backdrops: Map<String, ArtAsset>, val bands: Map<String, ArtAsset>, val frames: Map<String, ArtAsset>,
                  val plates: Map<String, ArtAsset>, val medallions: Map<String, ArtAsset>, val areaBands: Map<String, String>, val areaMedallions: Map<String, String>,
                  val toolArt: Map<String, String>, val areaTiles: Map<String, String>, val categories: Map<String, String>,
                  /** the second painted set: icons, the 26 capitals, scarabs, banners, dividers, textures, statuettes, angels, zodiac (key -> piece) */
                  val pieces: Map<String, ArtAsset> = emptyMap(), val toolIcons: Map<String, String> = emptyMap(), val areaIcons: Map<String, String> = emptyMap(),
                  val deityNames: Map<String, List<String>> = emptyMap(), val pieceCategories: Map<String, String> = emptyMap()) {
    companion object {
        private fun JSONObject?.strings(): Map<String, String> { val o = this ?: return emptyMap(); return o.keys().asSequence().associateWith { o.optString(it) } }
        private fun floats(o: JSONObject, k: String): List<Float> { val a = o.optJSONArray(k) ?: return emptyList(); return (0 until a.length()).map { a.optDouble(it).toFloat() } }
        private fun credit(o: JSONObject) = ArtCreditInfo(o.optString("title"), o.optString("maker"), o.optString("date"), o.optString("culture"),
            o.optString("museum"), o.optString("url"), o.optString("licence"), o.optBoolean("painted", false))
        private fun assets(o: JSONObject?): Map<String, ArtAsset> { val m = o ?: return emptyMap()
            return m.keys().asSequence().mapNotNull { k -> val e = m.optJSONObject(k) ?: return@mapNotNull null
                val p = e.optString("path"); if (p.isBlank()) null else k to ArtAsset(k, "art/$p", credit(e), floats(e, "slice"), floats(e, "pad"), floats(e, "hole"),
                    floats(e, "text"), e.optDouble("scrim", 0.3).toFloat(), e.optInt("w"), e.optInt("h"), e.optString("shape"),
                    e.optDouble("alpha", 0.0).toFloat(), e.optString("category"), e.optString("ink"), e.optString("glaze"), e.optDouble("caps", 0.0).toFloat()) }.toMap() }
        private fun lists(o: JSONObject?): Map<String, List<String>> { val m = o ?: return emptyMap()
            return m.keys().asSequence().associateWith { k -> val a = m.optJSONArray(k); if (a == null) emptyList() else (0 until a.length()).map { a.optString(it) } } }
        /** Parses the manifest; throws on text that is not JSON (the loader catches it and keeps the skin off). */
        fun parse(json: String): ArtManifest {
            val o = JSONObject(json)
            val worksJ = o.optJSONObject("works")
            val works = worksJ?.keys()?.asSequence()?.mapNotNull { k -> val e = worksJ.optJSONObject(k) ?: return@mapNotNull null
                k to ArtWork(k, e.optString("category"), e.optString("tile").let { if (it.isBlank()) "" else "art/$it" }, e.optString("gallery").let { if (it.isBlank()) "" else "art/$it" },
                    e.optInt("w"), e.optInt("h"), e.optDouble("scrim", 0.6).toFloat(), e.optBoolean("hero", false), credit(e)) }?.toMap() ?: emptyMap()
            return ArtManifest(works, assets(o.optJSONObject("backdrops")), assets(o.optJSONObject("bands")), assets(o.optJSONObject("frames")),
                assets(o.optJSONObject("plates")), assets(o.optJSONObject("medallions")), o.optJSONObject("area_bands").strings(), o.optJSONObject("area_medallions").strings(),
                o.optJSONObject("tool_art").strings(), o.optJSONObject("area_tiles").strings(), o.optJSONObject("categories").strings(),
                assets(o.optJSONObject("pieces")), o.optJSONObject("tool_icons").strings(), o.optJSONObject("area_icons").strings(), lists(o.optJSONObject("deity_names")),
                o.optJSONObject("piece_categories").strings())
        }
    }
}

/** Which app area the screens below belong to ("today", "cosmos", "grimoire", "workshop", "archive"): chooses bands, frames and tiles. */
val LocalArtArea = compositionLocalOf { "today" }
/** True where an art backdrop is drawn behind the screen: [Base] is then transparent so it shows. */
val LocalArtBackdrop = compositionLocalOf { false }
/** True: the next Section is a text plate with a gilded frame and a dark centre (as [LocalPlate], without changing the code-drawn ornament). */
val LocalArtPlate = compositionLocalOf { false }

/** The most ornamental of the bundled title faces (Cinzel Decorative, SIL OFL), for picture tiles and gallery headings. */
val ArtTitleFont: FontFamily by lazy { FontFamily(Font(R.font.cinzel_decorative)) }

/** The skin: settings, manifest and bitmap cache. */
object ArtSkin {
    const val KEY = "art_skin"; const val FRAMES_KEY = "art_frames"; const val BACKDROP_PREFIX = "art_backdrop_"
    const val LETTERS_KEY = "art_letters"; const val SEAL_KEY = "art_seal_stone"; const val READER_PLATE_KEY = "art_reader_plate"
    /** The twelve signs as the zodiac medallions are keyed (zodiac_aries ...). */
    val ZODIAC = listOf("aries", "taurus", "gemini", "cancer", "leo", "virgo", "libra", "scorpio", "sagittarius", "capricorn", "aquarius", "pisces")
    private const val ZODIAC_GLYPHS = "♈♉♊♋♌♍♎♏♐♑♒♓"
    /** The painted divider bar for each area (header flourish and section separators at Rich and Maximal). */
    val AREA_DIVIDERS = mapOf("today" to "div_scroll", "cosmos" to "div_jewel", "grimoire" to "div_knot", "workshop" to "div_laurel", "archive" to "div_lotus",
        "kemet" to "div_wings", "angels" to "div_scroll", "tarot" to "div_knot")
    val AREAS = listOf("today" to "Today", "cosmos" to "Cosmos", "grimoire" to "Grimoire", "workshop" to "Workshop", "archive" to "Archive")
    val FRAME_MODES = listOf("auto" to "Auto by density", "always" to "Always", "never" to "Never")
    private const val VOID = 0xFF09090B
    private val flag = mutableStateOf(true)
    private val framesMode = mutableStateOf("auto")
    private val lettersFlag = mutableStateOf(true)
    private val sealStone = mutableStateOf("")
    private val readerPlateChoice = mutableStateOf("auto")
    private val backdropChoice = mutableStateMapOf<String, String>()
    private val manifestState = mutableStateOf<ArtManifest?>(null)
    @Volatile private var prefsLoaded = false
    @Volatile private var manifestRequested = false
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE)
    /** Off by default only under the Robolectric test runner (so screen tests see the layout they were written for). */
    private val defaultOn: Boolean get() = !android.os.Build.FINGERPRINT.contains("robolectric")

    /** Reads the settings (cheap) and starts reading the manifest off the main thread, once. */
    fun ensure(ctx: Context) {
        if (!prefsLoaded) { prefsLoaded = true; val p = prefs(ctx)
            flag.value = p.getBoolean(KEY, defaultOn); framesMode.value = p.getString(FRAMES_KEY, "auto") ?: "auto"
            lettersFlag.value = p.getBoolean(LETTERS_KEY, true); sealStone.value = p.getString(SEAL_KEY, "") ?: ""
            readerPlateChoice.value = p.getString(READER_PLATE_KEY, "auto") ?: "auto"
            AREAS.forEach { (a, _) -> backdropChoice[a] = p.getString(BACKDROP_PREFIX + a, "auto") ?: "auto" } }
        if (!manifestRequested) { manifestRequested = true; val app = ctx.applicationContext
            Thread { val m = runCatching { app.assets.open("art/manifest.json").bufferedReader().use { ArtManifest.parse(it.readText()) } }.getOrNull()
                if (m != null) android.os.Handler(android.os.Looper.getMainLooper()).post { manifestState.value = m } }.apply { isDaemon = true; name = "art-manifest" }.start() }
    }
    /** The manifest, or null (not yet read, or not in this build). */
    val manifest: ArtManifest? get() = manifestState.value
    /** True when the skin is switched on and its manifest is loaded. */
    val on: Boolean get() = flag.value && manifestState.value != null
    val switchedOn: Boolean get() = flag.value
    val frames: String get() = framesMode.value
    fun backdropSetting(area: String): String = backdropChoice[area] ?: "auto"
    /** Painted illuminated capitals for titles and initials (Settings -> Look and feel); on by default with the skin. */
    val letters: Boolean get() = lettersFlag.value
    fun setLetters(ctx: Context, v: Boolean) { ensure(ctx); prefs(ctx).edit().putBoolean(LETTERS_KEY, v).apply(); lettersFlag.value = v }
    /** The scarab chosen as the seal stone (Amulets, gallery): a piece key, or "" for the winged scarab. */
    val seal: String get() = sealStone.value
    /** The plate long texts are laid in: "auto" (each reader's own) or a plate key (the elements plate, a planet's plate ...). */
    val readerPlate: String get() = readerPlateChoice.value
    fun setReaderPlate(ctx: Context, key: String) { ensure(ctx); prefs(ctx).edit().putString(READER_PLATE_KEY, key).apply(); readerPlateChoice.value = key }
    /** The plates offered as reader frames: the second set's (elements, planets), whose centre is round. */
    fun readerPlates(): List<ArtAsset> = manifest?.plates?.values?.filter { it.category == "plates" }?.sortedBy { it.key } ?: emptyList()
    fun setSeal(ctx: Context, key: String) { ensure(ctx); prefs(ctx).edit().putString(SEAL_KEY, key).apply(); sealStone.value = key }
    fun setOn(ctx: Context, v: Boolean) { ensure(ctx); prefs(ctx).edit().putBoolean(KEY, v).apply(); flag.value = v }
    fun setFrames(ctx: Context, v: String) { ensure(ctx); prefs(ctx).edit().putString(FRAMES_KEY, v).apply(); framesMode.value = v }
    /** [v]: "auto" (the area's own), "stars" (no art: the backdrop as before) or a work's key from the gallery. */
    fun setBackdrop(ctx: Context, area: String, v: String) { ensure(ctx); prefs(ctx).edit().putString(BACKDROP_PREFIX + area, v).apply(); backdropChoice[area] = v }

    /** The backdrop for [area] as the settings ask, or null for none. Painted backdrops are preferred; museum ones follow. */
    fun backdropFor(area: String): ArtAsset? {
        val m = manifest ?: return null
        return when (val c = backdropSetting(area)) {
            "stars" -> null
            "auto" -> m.backdrops["painted_$area"] ?: m.backdrops[area]
            else -> m.backdrops[c] ?: m.works[c]?.takeIf { it.gallery.isNotBlank() }?.let { w -> ArtAsset(w.key, w.gallery, w.credit, scrim = w.scrim.coerceIn(0.3f, 0.95f), w = w.w, h = w.h) }
        }
    }
    fun band(area: String): ArtAsset? { val m = manifest ?: return null; return m.bands[m.areaBands[area] ?: ""] ?: m.bands[area] }
    fun frame(key: String?): ArtAsset? { val m = manifest ?: return null; return key?.let { m.frames[it] } }
    fun plate(key: String?): ArtAsset? { val m = manifest ?: return null; return key?.let { m.plates[it] } }
    /** A medallion: the painted one for [key] first (planets and elements), then the museum one. */
    fun medallion(key: String?): ArtAsset? { val m = manifest ?: return null; val k = key?.lowercase() ?: return null; return m.medallions["painted_$k"] ?: m.medallions[k] }
    /** A piece of the second painted set by key, or null. */
    fun piece(key: String?): ArtAsset? { val m = manifest ?: return null; return key?.let { m.pieces[it] } }
    /** The painted emblem for a tool: by id, then by title (null when none, or not in this build). */
    fun toolIconKey(idOrTitle: String?): String? { val m = manifest ?: return null; return idOrTitle?.let { m.toolIcons[it] }?.takeIf { m.pieces.containsKey(it) } }
    /** The emblem of an area tab ("today" ... "archive") or a bar button ("search", "help", "settings"). */
    fun areaIconKey(area: String): String? { val m = manifest ?: return null; return m.areaIcons[area]?.takeIf { m.pieces.containsKey(it) } }
    /** The illuminated capital for a letter A-Z (either case), else null. */
    fun letterKey(c: Char): String? = when (c) { in 'A'..'Z' -> "letter_$c"; in 'a'..'z' -> "letter_${c.uppercaseChar()}"; else -> null }
    /** The zodiac medallion for a sign named in English (any case) or by its glyph, else null. */
    fun zodiacKey(sign: String?): String? {
        val t = sign?.replace("\uFE0E", "")?.trim()?.lowercase() ?: return null
        val name = ZODIAC.firstOrNull { it == t } ?: ZODIAC_GLYPHS.indexOf(t.firstOrNull() ?: ' ').takeIf { it >= 0 && t.length == 1 }?.let { ZODIAC[it] } ?: return null
        return "zodiac_$name".takeIf { piece(it) != null }
    }
    /** The zodiac medallion for an ecliptic longitude in degrees. */
    fun zodiacKeyAt(lon: Double): String? = zodiacKey(ZODIAC[(((lon % 360.0) + 360.0) % 360.0 / 30.0).toInt().coerceIn(0, 11)])
    /** The Egyptian statuette for a Neter by name (Thoth/Djehuty, Isis/Aset/Auset, Osiris/Asar ...), else null. */
    fun deityKey(name: String?): String? { val m = manifest ?: return null; return name?.let { ArtMath.matchName(it, m.deityNames) }?.takeIf { m.pieces.containsKey(it) } }
    /** The painted divider for an area. */
    fun dividerKey(area: String): String? = (AREA_DIVIDERS[area] ?: AREA_DIVIDERS["today"])?.takeIf { piece(it) != null }
    fun areaMedallion(area: String): ArtAsset? { val m = manifest ?: return null; return medallion(m.areaMedallions[area]) }
    /** The work pictured on a tool's tile: by id, then by title, then the area's default. */
    fun toolWork(idOrTitle: String?, area: String): ArtWork? { val m = manifest ?: return null
        return (idOrTitle?.let { m.toolArt[it] } ?: m.areaTiles[area])?.let { m.works[it] } }
    /** The frame for cards in [area]; [plate] for full texts (a heavier frame). */
    fun frameKeyFor(area: String, plate: Boolean): String = if (plate) when (area) { "cosmos" -> "louis"; "grimoire" -> "rococo"; "workshop" -> "scrolls"; "archive" -> "cassetta"; else -> "gilt_acanthus" }
        else when (area) { "cosmos" -> "canaletto"; "grimoire" -> "rococo_design"; "workshop" -> "carved_dark"; "archive" -> "cassetta"; else -> "gilt_acanthus" }

    // ---- bitmaps: decoded off the main thread, down-sampled, one LRU capped at 64 MB (or a quarter of the heap, whichever is less)
    private val capKb = (min(64L * 1024 * 1024, Runtime.getRuntime().maxMemory() / 4) / 1024).toInt().coerceAtLeast(4096)
    private val cache = object : LruCache<String, Bitmap>(capKb) { override fun sizeOf(key: String, value: Bitmap) = (value.byteCount / 1024).coerceAtLeast(1) }
    // Evicted bitmaps are dropped, not recycle()d: a screen may still be drawing one, and on API 26+ their pixels are freed with the object.
    private fun cacheKey(path: String, sample: Int) = "$path@$sample"
    fun cached(path: String, reqW: Int, reqH: Int): ImageBitmap? { for (s in intArrayOf(1, 2, 4, 8)) cache.get(cacheKey(path, s))?.let { if (it.width >= reqW / 2) return it.asImageBitmap() }; return null }
    /** After packs or the upgrade switch change: every picture is read again. */
    fun forget() = cache.evictAll()
    /** Blocking decode (background threads only); null if the asset is missing. */
    fun decode(ctx: Context, asked: String, reqW: Int, reqH: Int): ImageBitmap? = runCatching {
        val path = Upgrades.path(ctx, asked)
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        Packs.open(ctx, path).use { BitmapFactory.decodeStream(it, null, bounds) }
        val s = ArtMath.sampleSize(bounds.outWidth, bounds.outHeight, reqW, reqH)
        cache.get(cacheKey(path, s))?.asImageBitmap() ?: Packs.open(ctx, path).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = s }) }
            ?.also { cache.put(cacheKey(path, s), it) }?.asImageBitmap()
    }.getOrNull()
}

/** The image at an art asset [path], decoded on a background thread at about [reqW] x [reqH] px; null until ready, or if missing. */
@Composable
fun rememberArtImage(path: String?, reqW: Int, reqH: Int): State<ImageBitmap?> {
    val ctx = LocalContext.current
    val bucketW = if (reqW <= 0) 0 else Integer.highestOneBit(reqW); val bucketH = if (reqH <= 0) 0 else Integer.highestOneBit(reqH)
    val gen = Packs.generation.intValue
    val first = remember(path, gen) { path?.let { ArtSkin.cached(Upgrades.path(ctx, it), bucketW, bucketH) } }
    return produceState(first, path, bucketW, bucketH, gen) {
        if (path != null) value = withContext(Dispatchers.IO) { ArtSkin.decode(ctx.applicationContext, path, bucketW, bucketH) }
    }
}

/** True when the art skin is on (settings read, manifest loaded). */
@Composable
fun artSkinOn(): Boolean { val ctx = LocalContext.current; remember { ArtSkin.ensure(ctx); 0 }; return ArtSkin.on }

/** True when cards here get a gilded art frame: the skin on, and "Frames" Always, or Auto with decorative touches at Rich or Maximal. */
@Composable
fun artFramesOn(): Boolean {
    if (!artSkinOn()) return false
    return when (ArtSkin.frames) { "never" -> false; "always" -> true; else -> decorOn() && ornamentDensity() >= OrnamentDensity.RICH }
}

private val VoidColor = Color(0xFF09090B)

/**
 * The full-bleed backdrop of an app area: the work cropped to cover the view, the void scrim it needs for 7:1 body text, and a soft vignette.
 * "Reduce decoration for reading" dims it further. Draws nothing when the skin is off, the tab is set to Stars, or the image is missing.
 */
@Composable
fun AreaBackdrop(areaKey: String, modifier: Modifier = Modifier) {
    val on = artSkinOn()
    // the light "Illuminated parchment" theme: its page is the painted parchment, not a dark painting
    if (on && LightPage && ParchmentGround(modifier)) return
    // a hall made in Flow for this tab, by day or by night, and its film when moving backgrounds are on; only while the tab's backdrop is on Auto
    val ctx = LocalContext.current; val night = remember { java.time.LocalTime.now().hour.let { it < 7 || it >= 18 } }
    val temple = if (on && ArtSkin.backdropSetting(areaKey) == "auto") ArtSkin.manifest?.backdrops?.get("temple_$areaKey") else null   // the stone temple hall is the tab's own; a Flow hall when it has none
    val hall = if (temple == null && on && ArtSkin.backdropSetting(areaKey) == "auto") paintedIndex()?.let { ix -> FlowArt.find(ix, "hall__$areaKey-${if (night) "night" else "day"}") ?: FlowArt.find(ix, "hall__$areaKey") } else null
    val film = remember(areaKey, night, Packs.generation.intValue, hall?.key) { if (hall != null && FlowArt.moving(ctx)) FlowArt.film(ctx, "loop__hall-$areaKey${if (night) "" else "-day"}") else null }
    val a = hall?.let { ArtAsset(it.key, it.path, it.credit(""), scrim = 0.45f, w = it.w, h = it.h) } ?: temple ?: if (on) ArtSkin.backdropFor(areaKey) else null
    val tilt = rememberHallTilt(temple != null && !reduceForReading())
    var size by remember { mutableStateOf(IntSize.Zero) }
    val img by rememberArtImage(if (size.width > 0) a?.path else null, size.width, size.height)
    if (a == null) return
    val dim = if (reduceForReading()) 0.25f else 0f
    Box(modifier.fillMaxSize().onSizeChanged { size = it }) {
        val bmp = img ?: return@Box
        if (film != null) { FilmView(film, Modifier.fillMaxSize()); Box(Modifier.fillMaxSize().background(VoidColor.copy(alpha = (0.45f + dim).coerceAtMost(0.95f)))); return@Box }
        Box(Modifier.fillMaxSize().drawWithCache {
            val w = this.size.width.roundToInt().coerceAtLeast(1); val h = this.size.height.roundToInt().coerceAtLeast(1)
            val src = ArtMath.coverRect(bmp.width, bmp.height, w, h)
            val scrim = VoidColor.copy(alpha = (a.scrim + dim).coerceIn(0f, 0.95f))
            val vig = Brush.radialGradient(listOf(Color.Transparent, VoidColor.copy(alpha = 0.55f)), Offset(w / 2f, h / 2f), max(w, h) * 0.75f)
            onDrawBehind {
                val t = tilt?.value
                if (t == null) drawImage(bmp, IntOffset(src[0], src[1]), IntSize(src[2], src[3]), IntOffset.Zero, IntSize(w, h), filterQuality = FilterQuality.Medium)
                else for (k in 0..2) {   // three depths of the hall: near walls move most, the far end least, each a smaller oval window into the same picture
                    val g = 1.07f - k * .012f; val dx = t.x * w * (.034f - k * .013f); val dy = t.y * h * (.017f - k * .0065f); val dw = (w * g).roundToInt(); val dh = (h * g).roundToInt()
                    val at = IntOffset(((w - dw) / 2f + dx).roundToInt(), ((h - dh) / 2f + dy).roundToInt())
                    if (k == 0) drawImage(bmp, IntOffset(src[0], src[1]), IntSize(src[2], src[3]), at, IntSize(dw, dh), filterQuality = FilterQuality.Medium)
                    else drawContext.canvas.let { cv -> val q = if (k == 1) .40f else .24f; val box = androidx.compose.ui.geometry.Rect(w * (.5f - q), h * (.56f - q), w * (.5f + q), h * (.56f + q))
                        cv.saveLayer(box, androidx.compose.ui.graphics.Paint()); drawImage(bmp, IntOffset(src[0], src[1]), IntSize(src[2], src[3]), at, IntSize(dw, dh), filterQuality = FilterQuality.Medium)
                        withTransform({ scale(1f, box.height / box.width, box.center) }) { drawRect(Brush.radialGradient(0f to Color.Black, .72f to Color.Black, 1f to Color.Transparent, center = box.center, radius = box.width / 2), Offset(box.left, box.center.y - box.width / 2), androidx.compose.ui.geometry.Size(box.width, box.width), blendMode = androidx.compose.ui.graphics.BlendMode.DstIn) }; cv.restore() } }
                drawRect(scrim); drawRect(vig)
            }
        })
    }
}

/**
 * A gilded frame drawn as a true nine-slice round the content (corners at their own aspect, edges tiled), [border] thick.
 * [darkCentre] lays the void under the content first (text plates). The content's padding is the caller's: use [artFramePadding].
 * [frameKey] null: the area's card frame. Returns the modifier unchanged when there is no frame to draw.
 */
@Composable
fun Modifier.artFrame(frameKey: String? = null, border: Dp = 16.dp, darkCentre: Boolean = false): Modifier {
    val on = artSkinOn(); val area = LocalArtArea.current
    val f = if (on) ArtSkin.frame(frameKey ?: ArtSkin.frameKeyFor(area, darkCentre)) ?: ArtSkin.frame(ArtSkin.frameKeyFor("today", darkCentre)) else null
    val img = rememberArtImage(f?.path, (f?.w ?: 0) / 2, (f?.h ?: 0) / 2).value
    if (f == null || img == null) return this
    return this.drawWithCache {
        val b = border.toPx()
        val cells = ArtMath.nineSlice(img.width, img.height, f.slice, size.width, size.height, b)
        val centre = VoidColor.copy(alpha = 0.82f)
        onDrawWithContent {
            if (darkCentre) drawRect(centre, Offset(b * 0.5f, b * 0.5f), Size((size.width - b).coerceAtLeast(0f), (size.height - b).coerceAtLeast(0f)))
            drawContent()
            cells.forEach { c -> drawImage(img, IntOffset(c.sx, c.sy), IntSize(c.sw, c.sh), IntOffset(c.dx.roundToInt(), c.dy.roundToInt()),
                IntSize(ceil(c.dw).toInt().coerceAtLeast(1), ceil(c.dh).toInt().coerceAtLeast(1)), filterQuality = FilterQuality.Medium) }
        }
    }
}

/** The padding that keeps content clear of an [artFrame] of [border]. */
fun artFramePadding(border: Dp): Dp = border + 10.dp

/** The painted plate for [key] when plates are shown here (skin on, frames not Never, reading not reduced), else null. */
@Composable
fun artPlate(key: String): ArtAsset? = if (artFramesOn() && !reduceForReading())
    ArtSkin.plate(ArtSkin.readerPlate.takeIf { it != "auto" && ArtSkin.plate(it) != null } ?: key) else null

/**
 * A painted plate frame at its own aspect, with [content] laid in its centre rectangle and scrolling inside it (long texts: psalms, hymns).
 * Get [plate] from [artPlate]; the frame image appears when decoded (the layout does not move).
 */
@Composable
fun ArtPlateFrame(plate: ArtAsset, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val aspect = if (plate.w > 0 && plate.h > 0) plate.w.toFloat() / plate.h else 0.67f
    val t = plate.text.takeIf { it.size == 4 } ?: listOf(0.25f, 0.28f, 0.75f, 0.75f)
    val hole = plate.hole.takeIf { it.size == 4 } ?: t
    BoxWithConstraints(modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 6.dp).aspectRatio(aspect)) {
        val img by rememberArtImage(plate.path, LocalDensity.current.run { maxWidth.roundToPx() }, LocalDensity.current.run { maxHeight.roundToPx() })
        val W = maxWidth; val H = maxHeight
        Box(Modifier.fillMaxSize().drawBehind {
            val x0 = hole[0] * size.width; val y0 = hole[1] * size.height
            drawRect(VoidColor.copy(alpha = 0.9f), Offset(x0, y0), Size((hole[2] - hole[0]) * size.width, (hole[3] - hole[1]) * size.height))
        })
        img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.FillBounds) }
        Column(Modifier.padding(start = W * t[0] + 4.dp, top = H * t[1] + 4.dp, end = W * (1f - t[2]) + 4.dp, bottom = H * (1f - t[3]) + 4.dp)
            .fillMaxSize().verticalScroll(rememberScrollState()), content = content)
    }
}

/** A header band behind a title (the area's), fading out at the bottom. Nothing when the skin is off or the band is missing. */
@Composable
fun ArtHeaderBand(key: String, modifier: Modifier = Modifier) {
    val on = artSkinOn()
    val a = if (on) ArtSkin.band(key) else null
    var w by remember { mutableStateOf(0) }
    val img by rememberArtImage(if (w > 0) a?.path else null, w, w / 5)
    if (a == null) return
    Box(modifier.onSizeChanged { w = it.width }) {
        val bmp = img ?: return@Box
        Box(Modifier.fillMaxSize().drawWithCache {
            val dw = size.width.roundToInt().coerceAtLeast(1); val dh = size.height.roundToInt().coerceAtLeast(1)
            val src = ArtMath.coverRect(bmp.width, bmp.height, dw, dh, 0.5f, 0.35f)
            onDrawBehind { drawImage(bmp, IntOffset(src[0], src[1]), IntSize(src[2], src[3]), IntOffset.Zero, IntSize(dw, dh), filterQuality = FilterQuality.Medium) }
        })
    }
}

/** A medallion (painted planets and elements first, then museum roundels) at [size]; nothing when missing. */
@Composable
fun Medallion(key: String, size: Dp = 48.dp, modifier: Modifier = Modifier, alpha: Float = 1f): Boolean {
    val on = artSkinOn()
    val a = if (on) ArtSkin.medallion(key) else null
    val px = with(LocalDensity.current) { size.roundToPx() }
    val img by rememberArtImage(a?.path, px, px)
    val bmp = img ?: return false
    Image(bmp, null, if (size >= 44.dp) modifier.size(size).tapToSee { SacredView.showMedallion(key) } else modifier.size(size), alpha = alpha)
    return true
}

/** True when a medallion for [key] exists in this build and the skin is on (for callers choosing between it and a drawn emblem). */
@Composable
fun hasMedallion(key: String): Boolean = artSkinOn() && ArtSkin.medallion(key) != null

/** A picture tile (hold it, or tap its corner emblem, to see the picture itself): the work cropped square-ish under a gradient scrim, a gilt edge, the title in the ornamental face and a line under it. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun ArtTile(imageKey: String, title: String, subtitle: String, onClick: () -> Unit, modifier: Modifier = Modifier, mark: String = "", height: Dp = 176.dp, icon: String? = null,
            /** a painted tile picture (art/painted2/tiles) shown as the emblem in the corner, before [icon] */ emblemPath: String? = null) {
    // the tool's painted emblem (by [icon], else by title; "" for none) takes the glyph mark's corner
    val iconKey = if (icon == "") null else (icon ?: ArtSkin.toolIconKey(title))?.takeIf { ArtSkin.piece(it) != null }
    val w = ArtSkin.manifest?.works?.get(imageKey)
    val px = with(LocalDensity.current) { height.roundToPx() }
    val slab = DoorStones.of(title)   // the card is a slab of real stone; the old picture stays under a long press
    val img by rememberArtImage(if (slab == null) w?.tile?.ifBlank { null } else null, px, px)
    val shape = RoundedCornerShape(14.dp)
    Box(modifier.padding(5.dp).fillMaxWidth().heightIn(min = height).clip(shape).background(VoidColor)
        .combinedClickable(onLongClickLabel = "See the picture", onLongClick = { w?.let { SacredView.show(SacredView.of(it)) } }, onClick = onClick).semantics(mergeDescendants = true) { role = Role.Button; contentDescription = title }
        .drawWithCache {
            val scrim = Brush.verticalGradient(0f to Color.Transparent, 0.35f to VoidColor.copy(alpha = 0.25f), 1f to VoidColor.copy(alpha = 0.94f))
            val edge = Brush.sweepGradient(listOf(StyleBible.GoldSpecular, StyleBible.GoldShadow, StyleBible.GoldLight, StyleBible.GoldBody, StyleBible.GoldSpecular))
            val u = 1.dp.toPx()
            onDrawWithContent {
                slab?.let { b -> drawImage(b, dstSize = IntSize(maxOf(size.width, size.height).roundToInt() + 1, maxOf(size.width, size.height).roundToInt() + 1)); drawRect(Brush.linearGradient(listOf(Color.White.copy(alpha = .20f), Color.Transparent, Color.Black.copy(alpha = .4f)), Offset.Zero, Offset(size.width, size.height)))
                    drawRect(Color.Black.copy(alpha = .26f)); drawRoundRect(Color.Black.copy(alpha = .7f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()), style = Stroke(11 * u)) }
                img?.let { b -> val src = ArtMath.coverRect(b.width, b.height, size.width.roundToInt().coerceAtLeast(1), size.height.roundToInt().coerceAtLeast(1))
                    drawImage(b, IntOffset(src[0], src[1]), IntSize(src[2], src[3]), IntOffset.Zero, IntSize(size.width.roundToInt(), size.height.roundToInt()), filterQuality = FilterQuality.Medium) }
                drawRect(scrim)
                drawContent()
                drawRoundRect(edge, cornerRadius = androidx.compose.ui.geometry.CornerRadius(14.dp.toPx()), style = Stroke(1.6f * u))
                drawRoundRect(StyleBible.GoldShadow.copy(alpha = 0.7f), Offset(3 * u, 3 * u), Size(size.width - 6 * u, size.height - 6 * u),
                    androidx.compose.ui.geometry.CornerRadius(11.dp.toPx()), style = Stroke(0.8f * u))
            }
        }, contentAlignment = Alignment.BottomStart) {
        if (emblemPath != null) Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(64.dp).clip(RoundedCornerShape(8.dp)).tapToSee { PaintedPictures.index?.pictures?.values?.firstOrNull { it.path == emblemPath }?.let { SacredView.show(it) } }) {
            val ep by rememberArtImage(emblemPath, with(LocalDensity.current) { 58.dp.roundToPx() }, with(LocalDensity.current) { 58.dp.roundToPx() })
            ep?.let { Image(it, null, Modifier.size(64.dp), contentScale = ContentScale.Crop) } }
        else if (iconKey != null) Box(Modifier.align(Alignment.TopEnd).padding(6.dp)) { PaintedPiece(iconKey, 46.dp) }
        else if (mark.isNotBlank()) Box(Modifier.align(Alignment.TopEnd).padding(8.dp).size(28.dp).background(VoidColor.copy(alpha = 0.7f), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center) { Text(mark, color = StyleBible.GoldLight, fontSize = 14.sp) }
        Column(Modifier.fillMaxWidth().padding(start = 11.dp, end = 11.dp, bottom = 10.dp, top = 40.dp)) {
            Text(title, color = Ink, fontFamily = ArtTitleFont, fontSize = 16.sp, lineHeight = 19.sp, maxLines = 3)
            if (subtitle.isNotBlank()) Text(subtitle, color = Soft, fontSize = 13.sp, lineHeight = 16.sp, maxLines = 4, overflow = TextOverflow.Ellipsis, fontFamily = BookFont)
        }
    }
}


/** Settings rows for the skin (Archive -> Settings -> Look and feel). */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun ArtSkinSettings(onChanged: () -> Unit) {
    val ctx = LocalContext.current; remember { ArtSkin.ensure(ctx); 0 }
    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Switch(ArtSkin.switchedOn, { ArtSkin.setOn(ctx, it); onChanged() })
        Text("  Art skin: museum paintings, gilded frames and painted plates", fontSize = 13.sp) }
    Text(if (ArtSkin.manifest == null) "The art is not in this build; the app looks as before." else
        "Backdrops behind each tab, gilded frames round cards and texts, picture tiles and medallions, from works the museums have placed in the public domain and plates painted for the app. Every work is credited in Workshop → Sacred art gallery.",
        fontSize = 12.sp, color = Dim)
    androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
        androidx.compose.material3.Switch(ArtSkin.letters, { ArtSkin.setLetters(ctx, it); onChanged() }, enabled = ArtSkin.switchedOn)
        Text("  Illuminated capitals for titles and first letters", fontSize = 13.sp) }
    if (ArtSkin.readerPlates().isNotEmpty()) {
        Text("Reader frame", Modifier.padding(top = 6.dp), fontSize = 13.sp)
        androidx.compose.foundation.layout.FlowRow {
            net.magnum.ui.FilterChip(ArtSkin.readerPlate == "auto", { ArtSkin.setReaderPlate(ctx, "auto"); onChanged() }, { Text("Auto") }, Modifier.padding(2.dp), enabled = ArtSkin.switchedOn)
            ArtSkin.readerPlates().forEach { p -> net.magnum.ui.FilterChip(ArtSkin.readerPlate == p.key, { ArtSkin.setReaderPlate(ctx, p.key); onChanged() },
                { Text(p.credit.title.removeSuffix(" plate")) }, Modifier.padding(2.dp), enabled = ArtSkin.switchedOn) } }
        Text("The painted plate psalms and hymns are laid in at Rich and Maximal; Auto uses each reader's own.", fontSize = 12.sp, color = Dim)
    }
    Text("Frames", Modifier.padding(top = 6.dp), fontSize = 13.sp)
    androidx.compose.foundation.layout.FlowRow { ArtSkin.FRAME_MODES.forEach { (k, l) ->
        net.magnum.ui.FilterChip(ArtSkin.frames == k, { ArtSkin.setFrames(ctx, k); onChanged() }, { Text(l) }, Modifier.padding(2.dp), enabled = ArtSkin.switchedOn) } }
    Text("Auto: gilded frames at Rich and Maximal density; the drawn corners stay at Minimal and Classic.", fontSize = 12.sp, color = Dim)
    Text("Backdrop", Modifier.padding(top = 6.dp), fontSize = 13.sp)
    ArtSkin.AREAS.forEach { (area, label) -> val cur = ArtSkin.backdropSetting(area)
        androidx.compose.foundation.layout.FlowRow(verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center) {
            Text(label, Modifier.padding(top = 12.dp, end = 6.dp), fontSize = 12.sp, color = Soft)
            net.magnum.ui.FilterChip(cur == "auto", { ArtSkin.setBackdrop(ctx, area, "auto"); onChanged() }, { Text("Auto") }, Modifier.padding(2.dp), enabled = ArtSkin.switchedOn)
            net.magnum.ui.FilterChip(cur == "stars", { ArtSkin.setBackdrop(ctx, area, "stars"); onChanged() }, { Text("Stars") }, Modifier.padding(2.dp), enabled = ArtSkin.switchedOn)
            // the museum backdrops cut for this tab (Auto prefers the painted one where there is one)
            listOf(area to "Museum", area + "2" to "Museum II").filter { ArtSkin.manifest?.backdrops?.containsKey(it.first) == true }.forEach { (k, l) ->
                net.magnum.ui.FilterChip(cur == k, { ArtSkin.setBackdrop(ctx, area, k); onChanged() }, { Text(l) }, Modifier.padding(2.dp), enabled = ArtSkin.switchedOn) }
            if (cur != "auto" && cur != "stars" && ArtSkin.manifest?.backdrops?.containsKey(cur) != true) net.magnum.ui.FilterChip(true, { }, { Text(ArtSkin.manifest?.works?.get(cur)?.credit?.title?.take(28) ?: cur) }, Modifier.padding(2.dp))
        } }
    Text("To use any work as a tab's backdrop, open it in Workshop → Sacred art gallery and choose \"Use as backdrop for…\".", fontSize = 12.sp, color = Dim)
}

// ---------------------------------------------------------------- painted lettering and pieces (second painted set, 21 Dec 2026)

/** Hides a plain text visually (it stays for tests, search and screen readers) when [hide], for a painted title drawn over it. */
fun Modifier.hiddenIf(hide: Boolean): Modifier = if (hide) this.alpha(0f) else this

/**
 * A piece of the second painted set (an icon, a scarab, a statuette, a medallion ...) at [width] x [height], fitted, on a transparent ground.
 * Returns false and draws nothing when the skin is off or the piece is not in this build; the box keeps its size while the image decodes.
 */
@Composable
fun PaintedPiece(key: String?, width: Dp, height: Dp = width, modifier: Modifier = Modifier, alpha: Float = 1f, description: String? = null): Boolean {
    val a = if (key != null && artSkinOn()) ArtSkin.piece(key) else null
    if (a == null) return false
    val d = LocalDensity.current
    val img by rememberArtImage(a.path, with(d) { width.roundToPx() }, with(d) { height.roundToPx() })
    Box(modifier.size(width, height)) { img?.let { Image(it, description, Modifier.fillMaxSize(), alpha = alpha, contentScale = ContentScale.Fit) } }
    return true
}

/** True when [text] can be set in the painted capitals: the skin and its lettering on, A-Z and spaces only (any other character: the font). */
@Composable
fun illuminatedTitleOn(text: String): Boolean {
    if (!artSkinOn() || !ArtSkin.letters || ReadingMode.on.value) return false
    val t = text.trim()
    return t.isNotEmpty() && t.length <= 32 && t.all { it == ' ' || it in 'A'..'Z' || it in 'a'..'z' } && t.all { it == ' ' || ArtSkin.piece(ArtSkin.letterKey(it)) != null }
}

/**
 * A title set in the painted illuminated capitals (the 26 verified tiles; spaces as gaps), [height] per letter at most, scaled down or
 * wrapped at word breaks to fit. The row carries [text] as its description ([semantic] false: none, when a hidden plain title beside it
 * already speaks); the letter images are decorative. Returns false, drawing nothing, when the title cannot be set (see [illuminatedTitleOn]).
 */
@Composable
fun IlluminatedTitle(text: String, height: Dp = 30.dp, modifier: Modifier = Modifier, semantic: Boolean = true, centered: Boolean = false, maxLines: Int = 2): Boolean {
    if (!illuminatedTitleOn(text)) return false
    val words = remember(text) { text.trim().split(Regex("\\s+")).filter { it.isNotEmpty() } }
    val sem = if (semantic) Modifier.semantics { contentDescription = text } else Modifier.clearAndSetSemantics { }
    BoxWithConstraints(modifier.then(sem)) {
        val dens = LocalDensity.current
        val maxW = if (constraints.hasBoundedWidth) constraints.maxWidth.toFloat() else Float.MAX_VALUE
        val maxH = with(dens) { height.toPx() }
        val layout = remember(words, maxW, maxH, maxLines) { ArtMath.titleLayout(words.map { it.length }, maxW, maxH, maxH * 0.6f, maxLines) }
        val tile = with(dens) { layout.first.toDp() }
        Column(if (centered) Modifier.fillMaxWidth() else Modifier, horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start) {
            layout.second.forEach { line -> Row(Modifier.padding(vertical = 1.dp)) {
                line.forEachIndexed { j, wi ->
                    if (j > 0) Spacer(Modifier.width(tile * 0.4f))
                    words[wi].forEach { c -> PaintedPiece(ArtSkin.letterKey(c), tile) } } } }
        }
    }
    return true
}

/** The inline-content id of a painted initial (see [paintedInitialContent]). */
const val PAINTED_INITIAL = "art:initial"

/** True when the first letter of a long text ([text] of 40 characters or more, starting A-Z) can be the painted capital. */
@Composable
fun paintedInitialOn(text: String): Boolean = artSkinOn() && ArtSkin.letters && text.length >= 40 && text[0] in 'A'..'Z' && ArtSkin.piece(ArtSkin.letterKey(text[0])) != null

/** The inline content that draws a painted initial [size] square; the text keeps its own first letter as the alternate text. */
fun paintedInitialContent(size: TextUnit): Map<String, InlineTextContent> = mapOf(PAINTED_INITIAL to InlineTextContent(Placeholder(size, size, PlaceholderVerticalAlign.TextTop)) { alt ->
    PaintedInitialImage(alt.firstOrNull() ?: 'A') })

@Composable
private fun PaintedInitialImage(c: Char) {
    val a = ArtSkin.piece(ArtSkin.letterKey(c)) ?: return
    val img by rememberArtImage(a.path, 128, 128)
    img?.let { Image(it, null, Modifier.fillMaxSize().padding(end = 3.dp, bottom = 2.dp), contentScale = ContentScale.Fit) }
}

/** How the phone is held, smoothed, as -1..1 each way, for looking into the temple halls; null (a still picture) when effects are turned down, motion is reduced or there is no sensor. */
@Composable
internal fun rememberHallTilt(on: Boolean): State<Offset>? {
    val ctx = LocalContext.current; val calm = reducedMotion() || net.magnum.core.Settings.effects == "off"; val st = remember { mutableStateOf(Offset.Zero) }
    val sm = remember { ctx.getSystemService(android.content.Context.SENSOR_SERVICE) as? android.hardware.SensorManager }; val g = remember { sm?.getDefaultSensor(android.hardware.Sensor.TYPE_GRAVITY) ?: sm?.getDefaultSensor(android.hardware.Sensor.TYPE_ACCELEROMETER) }
    val live = on && !calm && g != null; val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(live, owner) { if (!live) return@DisposableEffect onDispose { }
        var rest: Offset? = null   // the way you usually hold it slowly becomes level, so the hall always comes back to centre
        val l = object : android.hardware.SensorEventListener { override fun onAccuracyChanged(s: android.hardware.Sensor?, a: Int) {}
            override fun onSensorChanged(e: android.hardware.SensorEvent) { val now = Offset(e.values[0] / 9.81f, e.values[1] / 9.81f); val r = rest ?: now; rest = r + (now - r) * .012f; val d = (now - r) * 2.6f; val want = Offset(d.x.coerceIn(-1f, 1f), (-d.y).coerceIn(-1f, 1f))
                val v = st.value + (want - st.value) * .14f; if ((v - st.value).getDistance() > .0016f) st.value = v } }
        val ob = androidx.lifecycle.LifecycleEventObserver { _, ev -> if (ev == androidx.lifecycle.Lifecycle.Event.ON_RESUME) sm?.registerListener(l, g, android.hardware.SensorManager.SENSOR_DELAY_UI) else if (ev == androidx.lifecycle.Lifecycle.Event.ON_PAUSE) sm?.unregisterListener(l) }
        owner.lifecycle.addObserver(ob); onDispose { owner.lifecycle.removeObserver(ob); sm?.unregisterListener(l) } }
    return if (live) st else null
}
