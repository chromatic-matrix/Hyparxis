package net.magnum.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateCentroid
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import net.magnum.ui.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * The one viewer for every picture in the app (owner request, 21 Dec 2026: "tap anything in the app and zoom into a high resolution full size
 * image", with a summary of everything he needs to know about it). Any screen calls [SacredView.show]; the host at the app's root draws it over
 * everything, dialogs included. The picture is the full-size original where the build carries one (assets/art_hi), and can be lit in real time:
 * a candle that moves as the phone is tilted, a torch under the finger, a window looked through, a slow breath. The light is computed from the
 * picture's own brightness (an estimate of relief, not a scan of a real object). The summary comes from assets/art_about.json, whose every row
 * is copied from the app's own tables with its source (tools/gen_art_about.py).
 */

data class SeeFact(val label: String, val value: String, val source: String)
data class SeeSection(val title: String, val facts: List<SeeFact>)
data class SeeItem(val key: String, val title: String, val kind: String = "", val path: String = "", val hi: String = "", val credit: String = "", val link: String = "",
              val sections: List<SeeSection> = emptyList(), val load: ((Context) -> Bitmap?)? = null, 
              /** set on an upgraded picture: the version it stands in for */ val first: SeeItem? = null, val extra: (@Composable () -> Unit)? = null)

/** The summaries and the list of full-size pictures, read once off the main thread. */
object ArtAbout {
    class About(val title: String, val kind: String, val sections: List<SeeSection>)
    @Volatile private var about: JSONObject? = null
    @Volatile private var hiKeys: Set<String>? = null
    fun reload() { hiKeys = null; about = null }
    @Synchronized private fun load(ctx: Context) {
        if (hiKeys != null) return
        fun read(p: String) = runCatching { JSONObject(ctx.assets.open(p).bufferedReader().use { it.readText() }) }.getOrNull()
        about = read("art_about.json")?.also { base -> Packs.data(ctx, "art_about").forEach { f -> runCatching { val o = JSONObject(f.readText()); o.keys().forEach { k -> base.put(k, o.get(k)) } } } }; hiKeys = read("art_hi.json")?.keys()?.asSequence()?.toSet() ?: emptySet()
    }
    /** Background threads only. */
    fun of(ctx: Context, key: String): About? { load(ctx.applicationContext); return about?.optJSONObject(key)?.let { parse(it) } }
    /** The full-size picture from the art pack the owner added (filesDir/art_hi), if it is there. */
    fun hiFile(ctx: Context, key: String): java.io.File? = if (key.isBlank() || !key.matches(Regex("[A-Za-z0-9_]+"))) null else Packs.file(ctx, "art_hi/$key.webp")
    fun hiPath(ctx: Context, key: String): String? { load(ctx.applicationContext); return if (key.isNotBlank() && key in hiKeys.orEmpty()) "art_hi/$key.webp" else null }
    fun parse(o: JSONObject): About {
        val s = o.optJSONArray("s"); val out = ArrayList<SeeSection>()
        if (s != null) for (i in 0 until s.length()) { val sec = s.optJSONArray(i) ?: continue; val rows = sec.optJSONArray(1) ?: continue
            out += SeeSection(sec.optString(0), (0 until rows.length()).mapNotNull { j -> rows.optJSONArray(j)?.let { r -> SeeFact(r.optString(0), r.optString(1), r.optString(2)) } }) }
        return About(o.optString("t"), o.optString("k"), out)
    }
}

object SacredView {
    /** Set just before [show] to open a two-version picture on its first (true) or new (false) version, whichever the app shows; used once. */
    var wantFirst: Boolean? = null
    var items by mutableStateOf<List<SeeItem>>(emptyList()); private set
    var at by mutableIntStateOf(0)
    fun show(item: SeeItem) = show(listOf(item), 0)
    /** Pictures the owner removed are left out; the place in the list follows the picture asked for. */
    fun show(list: List<SeeItem>, i: Int) { val ctx = appCtx; val asked = list.getOrNull(i)
        val shown = if (ctx == null) list else list.filter { !Hidden.isHidden(ctx, it.key) }; if (shown.isEmpty()) return
        at = shown.indexOf(asked).let { if (it < 0) i.coerceIn(0, shown.size - 1) else it }; items = shown }
    /** Set by the host so lists can be checked against the removed pictures. */
    @Volatile var appCtx: Context? = null
    /** After the picture on show is removed: the next one, or the viewer closes when none is left. */
    fun dropCurrent() { val l = items.filterIndexed { k, _ -> k != at }; if (l.isEmpty()) close() else { at = at.coerceIn(0, l.size - 1); items = l } }
    fun close() { items = emptyList(); at = 0 }

    fun of(p: PaintedPicture): SeeItem = SeeItem(p.key, p.name.ifBlank { p.caption.trimEnd('.') }, path = p.path, hi = p.key,
        credit = p.sourceLine.trimEnd('.') + ". " + (PaintedPictures.index?.note?.trimEnd('.')?.plus(".") ?: ""))
    /** A painted picture, with the rest of its set to swipe through. */
    fun show(p: PaintedPicture) { val set = PaintedPictures.index?.inSet(p.set).orEmpty(); val i = set.indexOfFirst { it.key == p.key }
        if (i < 0) show(of(p)) else show(set.map { of(it) }, i) }
    fun of(a: ArtAsset, hi: String = a.key): SeeItem = SeeItem(a.key, a.credit.title.ifBlank { "Picture" }, path = a.path, hi = hi, credit = a.credit.licence.trimEnd('.') + ".", link = a.credit.url)
    fun of(w: ArtWork, extra: (@Composable () -> Unit)? = null): SeeItem = SeeItem(w.key, w.credit.title, "Museum work", w.gallery, "work_" + w.key, "Public domain (CC0) per the museum.", w.credit.url,
        listOf(SeeSection("The work", listOf("Maker" to w.credit.maker, "Date" to w.credit.date, "Culture" to w.credit.culture, "Kept at" to w.credit.museum)
            .filter { it.second.isNotBlank() }.map { SeeFact(it.first, it.second, "") })), extra = extra)
    /** A cut piece (statuette, scarab, zodiac medallion, letter), with its category to swipe through. */
    fun showPiece(key: String?) { val m = ArtSkin.manifest ?: return; val a = ArtSkin.piece(key) ?: return
        val set = m.pieces.values.filter { it.category == a.category }.sortedBy { it.key }; show(set.map { of(it) }, set.indexOfFirst { it.key == a.key }.coerceAtLeast(0)) }
    fun showMedallion(key: String?) { val a = ArtSkin.medallion(key) ?: return; show(of(a)) }
    /** The work or painting behind a tab, whole. */
    fun showBackdrop(area: String) { val a = ArtSkin.backdropFor(area) ?: return; val w = ArtSkin.manifest?.works?.let { m -> m[a.key] ?: m.values.firstOrNull { it.credit.url.isNotBlank() && it.credit.url == a.credit.url } }
        show(if (w != null) of(w) else SeeItem(a.key, a.credit.title.ifBlank { "Backdrop" }, "Backdrop", a.path, "back_" + a.key, a.credit.licence)) }
    /** A bundled figure (seal, pentacle, printed plate). */
    fun showFile(path: String, title: String, credit: String = "") = show(SeeItem(path, title, path = path, credit = credit, load = { c ->
        runCatching { Packs.open(c, path).use { BitmapFactory.decodeStream(it) } }.getOrNull()?.let { onPaper(it, path.contains("the144/g_")) } }))
    /** Line art with a clear ground is laid on paper (or black, as printed), so its ink shows. */
    private fun onPaper(b: Bitmap, dark: Boolean): Bitmap { if (!b.hasAlpha()) return b
        val o = Bitmap.createBitmap(b.width, b.height, Bitmap.Config.ARGB_8888); o.eraseColor(if (dark) android.graphics.Color.BLACK else 0xFFF6F1E4.toInt()); android.graphics.Canvas(o).drawBitmap(b, 0f, 0f, null); return o }
}

/** The Workshop's statement sigil bench, offered to the Grimoire's tile (set by the suite; the Grimoire app alone keeps its own small screen). */
object SigilHooks { var screen: (@Composable (back: () -> Unit) -> Unit)? = null }

// ---------------------------------------------------------------- ways to open it

/** Tap a picture to see it whole. Inside a button, use [holdToSee] so the button keeps its tap. */
fun Modifier.tapToSee(label: String = "See this picture large", open: () -> Unit): Modifier = this.clickable(onClickLabel = label, role = Role.Image, onClick = open)

/**
 * Makes any drawn figure (a chart, seal, square, hexagram) open in the viewer: its content is drawn again at up to four times the size, so lines
 * and letters stay sharp instead of being enlarged.
 */
fun Modifier.magnify(title: String, kind: String = "Drawn figure", sections: List<SeeSection> = emptyList(), credit: String = ""): Modifier = composed {
    val layer = rememberGraphicsLayer(); val scope = rememberCoroutineScope(); var px by remember { mutableStateOf(IntSize.Zero) }; var want by remember { mutableIntStateOf(0) }
    LaunchedEffect(want) { if (want > 0) { withFrameNanos { }; withFrameNanos { }
        runCatching { layer.toImageBitmap().asAndroidBitmap().copy(Bitmap.Config.ARGB_8888, false) }.getOrNull()?.let { b -> SacredView.show(SeeItem("drawn:$title", title, kind, credit = credit, sections = sections, load = { b })) }
        want = 0 } }
    this.onSizeChanged { px = it }.drawWithContent {
        if (want > 0 && px.width > 0) { val k = min(4f, 2600f / max(px.width, px.height)).coerceAtLeast(1f)
            layer.record(size = IntSize((px.width * k).roundToInt(), (px.height * k).roundToInt())) { scale(k, k, Offset.Zero) { this@drawWithContent.drawContent() } } }
        drawContent()
    }.clickable(onClickLabel = "See $title large", role = Role.Image) { scope.launch { want++ } }
}

// ---------------------------------------------------------------- tilt

/** The phone's tilt from where it was being held (each axis about -1..1), smoothed; the resting position is followed slowly. Zero while not [active]. */
@Composable
fun rememberTilt(active: Boolean): State<Offset> {
    val ctx = LocalContext.current; val out = remember { mutableStateOf(Offset.Zero) }
    DisposableEffect(active) {
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val s = sm?.getDefaultSensor(Sensor.TYPE_GAME_ROTATION_VECTOR) ?: sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        if (!active || s == null) { out.value = Offset.Zero; return@DisposableEffect onDispose { } }
        val l = object : SensorEventListener {
            var bx = Float.NaN; var by = 0f; val r = FloatArray(9)
            override fun onAccuracyChanged(a: Sensor?, b: Int) {}
            override fun onSensorChanged(e: SensorEvent) {
                SensorManager.getRotationMatrixFromVector(r, e.values)
                val x = r[6]; val y = r[7]                       // gravity along the screen's own axes: steady however the phone is turned
                if (bx.isNaN()) { bx = x; by = y }
                bx += (x - bx) * 0.004f; by += (y - by) * 0.004f
                val t = Offset(((x - bx) / 0.38f).coerceIn(-1f, 1f), ((by - y) / 0.38f).coerceIn(-1f, 1f))
                val o = out.value; out.value = Offset(o.x + (t.x - o.x) * 0.16f, o.y + (t.y - o.y) * 0.16f)
            }
        }
        sm?.registerListener(l, s, SensorManager.SENSOR_DELAY_GAME); onDispose { sm?.unregisterListener(l) }
    }
    return out
}

// ---------------------------------------------------------------- light

private const val LIGHT_AGSL = """
uniform shader img; uniform float2 isz; uniform float s; uniform float2 o; uniform float2 tilt; uniform float2 lamp; uniform float mode; uniform float breath; uniform float px; uniform float2 res;
float lum(float2 p) { return dot(img.eval(clamp(p, float2(0.5), isz - 0.5)).rgb, half3(0.30, 0.59, 0.11)); }
float soft(float2 p, float r) { return 0.25 * (lum(p + float2(r, 0)) + lum(p - float2(r, 0)) + lum(p + float2(0, r)) + lum(p - float2(0, r))); }
half4 main(float2 xy) {
  float2 p = (xy - o) / s;
  if (mode > 2.5 && mode < 3.5) { float h0 = soft(p, isz.x * 0.006); p += tilt * (h0 - 0.45) * isz.x * 0.035; }
  else if (mode < 1.5) { float h0 = soft(p, isz.x * 0.004); p += tilt * (h0 - 0.45) * isz.x * 0.012; }
  if (p.x < 0.0 || p.y < 0.0 || p.x > isz.x || p.y > isz.y) return half4(0.0, 0.0, 0.0, 1.0);
  half4 c4 = img.eval(p); half3 c = c4.rgb;
  float e = max(1.0, 1.3 / s);
  float gx = lum(p + float2(e, 0)) - lum(p - float2(e, 0)); float gy = lum(p + float2(0, e)) - lum(p - float2(0, e));
  float3 n = normalize(float3(-gx * 5.5, -gy * 5.5, 1.0));
  float l0 = dot(c, half3(0.30, 0.59, 0.11)); half3 warm = half3(1.0, 0.86, 0.62);
  if (mode < 1.5) {
    float2 q = (xy - res * 0.5) / px - tilt * 0.55;
    float3 L = normalize(float3(-q * 1.9 + float2(0.0, -0.15), 0.75)); float d = max(dot(n, L), 0.0);
    float3 H = normalize(L + float3(0.0, 0.0, 1.0)); float sp = pow(max(dot(n, H), 0.0), 26.0) * smoothstep(0.12, 0.6, l0);
    float pool = 0.34 + 1.05 * exp(-dot(q, q) * 4.2);
    c = c * mix(half3(1.0), half3(1.08, 0.98, 0.84), 0.6) * (0.28 + 0.95 * d) * pool + warm * sp * pool * 0.34;
  } else if (mode < 2.5) {
    float2 v = lamp - xy; float R = px * 0.19; float f = exp(-dot(v, v) / (2.0 * R * R));
    float3 L = normalize(float3(v / (R * 1.6), 0.7)); float d = max(dot(n, L), 0.0);
    float3 H = normalize(L + float3(0.0, 0.0, 1.0)); float sp = pow(max(dot(n, H), 0.0), 40.0);
    c = c * (0.03 + 1.75 * f * d) * half3(1.06, 0.98, 0.86) + warm * sp * f * smoothstep(0.1, 0.6, l0) * 0.45;
  } else if (mode < 3.5) {
    float3 L = normalize(float3(tilt.x, tilt.y - 0.25, 1.0)); c = c * (0.5 + 0.62 * max(dot(n, L), 0.0));
  } else {
    c = c * (0.55 + 0.6 * breath) + warm * pow(l0, 3.0) * breath * 0.35;
  }
  return half4(min(c, half3(1.0)), 1.0);
}"""

enum class SeeLight(val label: String, val hint: String) {
    PLAIN("As it is", "The picture as it is"), CANDLE("Candle", "Tilt the phone: the light moves over the relief"), TORCH("Torch", "Dark room: move one finger to light it, two fingers to zoom"),
    WINDOW("Window", "Tilt the phone to look around inside"), BREATH("Breath", "The light swells for 4, falls for 6: breathe with it") }

/** Pure geometry, for tests: the top-left that keeps an image of [iw]x[ih] at [s] covering, or centred in, a view of [vw]x[vh]. */
object SeeMath {
    fun clamp(o: Offset, iw: Int, ih: Int, s: Float, vw: Int, vh: Int): Offset {
        fun ax(v: Float, i: Float, w: Int) = if (i <= w) (w - i) / 2f else v.coerceIn(w - i, 0f)
        return Offset(ax(o.x, iw * s, vw), ax(o.y, ih * s, vh)) }
    fun fit(iw: Int, ih: Int, vw: Int, vh: Int) = min(vw / iw.toFloat(), vh / ih.toFloat())
    fun cover(iw: Int, ih: Int, vw: Int, vh: Int) = max(vw / iw.toFloat(), vh / ih.toFloat())
    /** Zooms by [z] about screen point [c]. */
    fun zoom(o: Offset, s: Float, z: Float, c: Offset): Offset = c - (c - o) * z
    /** The part of the image on screen: x, y, w, h in image pixels. */
    fun visible(o: Offset, s: Float, iw: Int, ih: Int, vw: Int, vh: Int): IntArray { val x0 = ((-o.x) / s).coerceIn(0f, iw - 1f); val y0 = ((-o.y) / s).coerceIn(0f, ih - 1f)
        val x1 = ((vw - o.x) / s).coerceIn(x0 + 1f, iw.toFloat()); val y1 = ((vh - o.y) / s).coerceIn(y0 + 1f, ih.toFloat())
        return intArrayOf(x0.toInt(), y0.toInt(), (x1 - x0).toInt().coerceAtLeast(1), (y1 - y0).toInt().coerceAtLeast(1)) }
    /** Breath light 0..1 at [t] seconds: 4 in, 6 out. */
    fun breath(t: Float): Float { val u = t % 10f; val x = if (u < 4f) u / 4f else 1f - (u - 4f) / 6f; return x * x * (3 - 2 * x) }
}

@RequiresApi(33)
private class LightBrush(bmp: Bitmap) {
    val rs = RuntimeShader(LIGHT_AGSL)
    init { rs.setInputShader("img", BitmapShader(bmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR }); rs.setFloatUniform("isz", bmp.width.toFloat(), bmp.height.toFloat()) }
    fun brush(s: Float, o: Offset, tilt: Offset, lamp: Offset, mode: Int, breath: Float, w: Float, h: Float): ShaderBrush { rs.setFloatUniform("s", s); rs.setFloatUniform("o", o.x, o.y); rs.setFloatUniform("tilt", tilt.x, tilt.y)
        rs.setFloatUniform("lamp", lamp.x, lamp.y); rs.setFloatUniform("mode", mode.toFloat()); rs.setFloatUniform("breath", breath); rs.setFloatUniform("px", w); rs.setFloatUniform("res", w, h); return ShaderBrush(rs) }
}

// ---------------------------------------------------------------- the viewer

/** Placed once at the app's root: draws the open picture over everything. */
@Composable
fun SacredViewHost() {
    SacredView.appCtx = androidx.compose.ui.platform.LocalContext.current.applicationContext
    if (SacredView.items.isEmpty()) return
    val dens = LocalDensity.current
    Dialog({ SacredView.close() }, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        CompositionLocalProvider(LocalDensity provides Density(dens.density, dens.fontScale)) { SacredViewer() } }
}

private fun loadBitmap(ctx: Context, it: SeeItem): Bitmap? = it.load?.invoke(ctx) ?: ArtAbout.hiFile(ctx, it.hi)?.let { f -> runCatching { BitmapFactory.decodeFile(f.path) }.getOrNull() } ?: run {
    val p = ArtAbout.hiPath(ctx, it.hi) ?: it.path
    runCatching { Packs.open(ctx, p).use { s -> BitmapFactory.decodeStream(s, null, BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.ARGB_8888 }) } }.getOrNull() }

private fun savePicture(ctx: Context, b: Bitmap, title: String): Boolean = runCatching {
    val v = android.content.ContentValues().apply { put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, title.take(60).replace(Regex("[^\\p{L}\\p{N} ._-]"), "") + ".png")
        put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/png"); if (Build.VERSION.SDK_INT >= 29) put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Hyparxis") }
    val u = ctx.contentResolver.insert(android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v)!!
    ctx.contentResolver.openOutputStream(u)!!.use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } }.getOrDefault(false)

@Composable
private fun SacredViewer() {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val list = SacredView.items; val raw = list.getOrNull(SacredView.at) ?: return
    val gen = Packs.generation.intValue; val upKey = remember(raw) { Upgrades.key(raw.path) }
    val better = remember(raw, gen) { Upgrades.alt(ctx, raw) }; val firstGone = remember(raw, gen) { upKey != null && better != null && Upgrades.firstGone(ctx, upKey, raw.path) }
    val shownUp = remember(raw, gen) { Upgrades.showsUp(ctx, raw.path) }   // the version the app shows everywhere for this picture
    var firstVersion by remember(raw) { mutableStateOf((SacredView.wantFirst ?: !shownUp).also { SacredView.wantFirst = null }) }; val item = if (better == null) raw else if (firstGone || !firstVersion) better else raw
    var bmp by remember(item) { mutableStateOf<Bitmap?>(null) }; var failed by remember(item) { mutableStateOf(false) }
    var about by remember(item) { mutableStateOf<ArtAbout.About?>(null) }
    var removing by remember(item) { mutableStateOf(false) }
    if (removing) androidx.compose.material3.AlertDialog(onDismissRequest = { removing = false }, title = { Text("Remove this picture?") },
        text = { Text((if (better != null && !firstGone) "This version of \"${item.title}\" will go; the other version stays and is shown from now on." else "\"${item.title}\" will no longer be shown anywhere in the app.") + (if (Packs.file(ctx, item.path) != null || ArtAbout.hiFile(ctx, item.hi) != null) " Its file came by picture pack and will be deleted from this phone." else " It is built into the app, so it is hidden, not deleted.") + " You can bring it back under Archive, Removed pictures.") },
        confirmButton = { TextButton({ removing = false
            if (better != null && upKey != null && !firstGone) {   // one of two versions goes; the other stays and is shown from now on
                if (item === better) { Hidden.hideVersion(ctx, "$upKey#up", "${raw.title} (the new version)", Packs.file(ctx, better.path)); firstVersion = true }
                else { Hidden.hideVersion(ctx, "$upKey#first", "${raw.title} (the first version)", null); firstVersion = false } }
            else { Hidden.hide(ctx, item); if (item.key != raw.key) Hidden.hide(ctx, raw); SacredView.dropCurrent() } }) { Text("Remove", color = Warn) } },
        dismissButton = { TextButton({ removing = false }) { Text("Keep") } })
    LaunchedEffect(item) { withContext(Dispatchers.IO) { val b = loadBitmap(ctx, item); val a = ArtAbout.of(ctx, item.key); withContext(Dispatchers.Main) { bmp = b; failed = b == null; about = a } } }
    var view by remember { mutableStateOf(IntSize.Zero) }
    var s by remember(item) { mutableFloatStateOf(0f) }; var o by remember(item) { mutableStateOf(Offset.Zero) }
    val gpu = Build.VERSION.SDK_INT >= 33 && net.magnum.core.Settings.effects != "off"
    var light by remember { mutableStateOf(if (gpu && net.magnum.core.Settings.effects == "full") SeeLight.CANDLE else SeeLight.PLAIN) }
    var lamp by remember { mutableStateOf(Offset(400f, 700f)) }
    var chrome by remember { mutableStateOf(true) }; var reading by remember(item) { mutableStateOf(false) }; var note by remember(item) { mutableStateOf("") }
    var patch by remember(item) { mutableStateOf<Pair<Bitmap, IntArray>?>(null) }; var busy by remember(item) { mutableStateOf(false) }; var sizing by remember(item) { mutableStateOf(false) }
    val tilt by rememberTilt(light == SeeLight.CANDLE || light == SeeLight.WINDOW)
    var clock by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(light) { if (light == SeeLight.BREATH) { val t0 = System.nanoTime(); while (true) { withFrameNanos { clock = (System.nanoTime() - t0) / 1e9f } } } }
    fun base(): Float { val b = bmp ?: return 1f; return if (light == SeeLight.WINDOW) SeeMath.cover(b.width, b.height, view.width, view.height) * 1.18f else SeeMath.fit(b.width, b.height, view.width, view.height) }
    fun reset() { val b = bmp ?: return; if (view.width == 0) return; s = base(); o = SeeMath.clamp(Offset((view.width - b.width * s) / 2, (view.height - b.height * s) / 2), b.width, b.height, s, view.width, view.height) }
    LaunchedEffect(bmp, view, light == SeeLight.WINDOW) { reset() }
    fun go(d: Int) { if (list.size > 1) SacredView.at = (SacredView.at + d + list.size) % list.size }
    val torch by rememberUpdatedState(light == SeeLight.TORCH)
    // reading aloud, with the phone's own voice
    val tts = remember { mutableStateOf<android.speech.tts.TextToSpeech?>(null) }; var speaking by remember(item) { mutableStateOf(false) }
    DisposableEffect(item) { onDispose { runCatching { tts.value?.stop() } } }
    DisposableEffect(Unit) { onDispose { runCatching { tts.value?.shutdown() } } }
    val title = item.title.ifBlank { about?.title ?: "Picture" }
    val sections = item.sections + (about?.sections ?: emptyList())

    Box(Modifier.fillMaxSize().background(Color.Black).clipToBounds().onSizeChanged { view = it }
        .pointerInput(item) { awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false).also { if (torch) lamp = it.position }
            var dx = 0f; var dy = 0f; var multi = false
            do { val ev = awaitPointerEvent(); val down = ev.changes.count { it.pressed }; if (down > 1) multi = true
                val b = bmp
                if (b != null && down > 0) { val z = ev.calculateZoom(); val pan = ev.calculatePan(); val c = ev.calculateCentroid(useCurrent = false)
                    if (torch && down == 1 && !multi) lamp = ev.changes.first { it.pressed }.position
                    else { if (z != 1f && c != Offset.Unspecified) { val ns = (s * z).coerceIn(base(), max(base() * 14f, 6f)); o = SeeMath.zoom(o, s, ns / s, c); s = ns }
                        if (s <= base() * 1.02f && !multi) { dx += pan.x; dy += pan.y }
                        o = SeeMath.clamp(o + pan, b.width, b.height, s, view.width, view.height) }
                    if (ev.changes.any { it.positionChanged() } && (multi || abs(dx) + abs(dy) > viewConfiguration.touchSlop || s > base() * 1.02f || torch)) ev.changes.forEach { it.consume() } }
            } while (ev.changes.any { it.pressed })
            if (!multi && !torch && s <= base() * 1.02f) { if (abs(dx) > view.width * 0.2f && abs(dx) > abs(dy) * 1.5f) go(if (dx < 0) 1 else -1) else if (dy < -view.height * 0.1f) { chrome = true; reading = true } }
        } }
        .pointerInput(item) { detectTapGestures(onDoubleTap = { p -> val b = bmp ?: return@detectTapGestures
            if (s > base() * 1.4f) reset() else { val ns = base() * 3.5f; o = SeeMath.clamp(SeeMath.zoom(o, s, ns / s, p), b.width, b.height, ns, view.width, view.height); s = ns } },
            onTap = { if (reading) reading = false else if (!torch) chrome = !chrome }) }
        .semantics { contentDescription = title }) {
        val b = bmp
        if (b == null) Text(if (failed) "This picture is not in this build." else "Opening…", Modifier.align(Alignment.Center), color = Dim, fontSize = 15.sp)
        else if (s > 0f) {
            val lit = remember(b) { if (gpu) runCatching { if (Build.VERSION.SDK_INT >= 33) LightBrush(b) else null }.getOrNull() else null }
            val img = remember(b) { b.asImageBitmap() }; val pimg = remember(patch) { patch?.first?.asImageBitmap() }
            // near its whole size the picture leans like a held object
            val lean = light == SeeLight.CANDLE && s <= base() * 1.05f
            Canvas(Modifier.fillMaxSize().graphicsLayer { if (lean) { rotationY = tilt.x * 7f; rotationX = -tilt.y * 7f; cameraDistance = 14f * density } }) {
                val oo = if (light == SeeLight.WINDOW) SeeMath.clamp(o - Offset(tilt.x * b.width * s * 0.10f, tilt.y * b.height * s * 0.10f), b.width, b.height, s, view.width, view.height) else o
                if (light != SeeLight.PLAIN && lit != null && Build.VERSION.SDK_INT >= 33) drawRect(lit.brush(s, oo, tilt, lamp, light.ordinal, SeeMath.breath(clock), size.width, size.height))
                else drawImage(img, IntOffset.Zero, IntSize(b.width, b.height), IntOffset(oo.x.roundToInt(), oo.y.roundToInt()), IntSize((b.width * s).roundToInt(), (b.height * s).roundToInt()), filterQuality = FilterQuality.High)
                patch?.let { (_, r) -> if (light == SeeLight.PLAIN) drawImage(pimg!!, IntOffset.Zero, IntSize(pimg.width, pimg.height), IntOffset((oo.x + r[0] * s).roundToInt(), (oo.y + r[1] * s).roundToInt()),
                    IntSize((r[2] * s).roundToInt(), (r[3] * s).roundToInt()), filterQuality = FilterQuality.High) }
            }
        }
        if (light == SeeLight.BREATH && chrome && !reading) Text(if (clock % 10f < 4f) "Breathe in" else "Breathe out", Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(top = 96.dp), color = Gold.copy(alpha = .85f), fontFamily = TitleFont, fontSize = 20.sp)
        AnimatedVisibility(chrome, Modifier.align(Alignment.TopCenter), enter = fadeIn(), exit = fadeOut()) {
            Row(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color(0xE6000000), Color.Transparent))).statusBarsPadding().padding(start = 4.dp, end = 12.dp, top = 6.dp, bottom = 22.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton({ SacredView.close() }) { Text("✕", color = Gold, fontSize = 22.sp) }
                Column(Modifier.weight(1f)) { Text(title, color = Ink, fontFamily = TitleFont, fontSize = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val k = item.kind.ifBlank { about?.kind ?: "" }; val c = if (list.size > 1) "${SacredView.at + 1} of ${list.size}" else ""
                    listOf(k, c).filter { it.isNotBlank() }.joinToString(" · ").let { if (it.isNotBlank()) Text(it, color = Soft, fontSize = 13.sp) } }
            }
        }
        AnimatedVisibility(chrome && !reading, Modifier.align(Alignment.BottomCenter), enter = fadeIn(), exit = fadeOut()) {
            Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xF2000000)))).navigationBarsPadding().padding(top = 28.dp, bottom = 8.dp)) {
                val hint = note.ifBlank { if (gpu) light.hint else "Pinch to zoom, double-tap to zoom in, swipe for the next" }
                Text(hint, Modifier.padding(horizontal = 16.dp), color = Gold.copy(alpha = .9f), fontSize = 13.sp)
                sections.firstOrNull()?.facts?.firstOrNull { it.value.isNotBlank() }?.let { Text(it.value, Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Ink, fontSize = 15.sp, lineHeight = 20.sp, maxLines = 3, overflow = TextOverflow.Ellipsis) }
                if (gpu) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp)) { SeeLight.entries.forEach { l -> FilterChip(light == l, { light = l; note = "" }, { Text(l.label) }, Modifier.padding(horizontal = 3.dp)) } }
                Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton({ reading = true }) { Text("Read about it", color = Gold, fontSize = 16.sp) }
                    if (better != null && !firstGone) { TextButton({ firstVersion = !firstVersion }) { Text(if (firstVersion) "✦ New version" else "First picture", color = Gold, fontSize = 16.sp) }
                        val onView = !firstVersion   // true: the new version is on view
                        if (onView == shownUp) Text("Shown in the app", Modifier.padding(horizontal = 8.dp), color = Soft, fontSize = 13.sp)
                        else TextButton({ Upgrades.choose(ctx, raw.path, onView) }) { Text("Show this one in the app", color = Gold, fontSize = 16.sp) } }
                    if (list.size > 1) { TextButton({ go(-1) }) { Text("‹ Previous", color = Ink) }; TextButton({ go(1) }) { Text("Next ›", color = Ink) } }
                    TextButton({ removing = true }) { Text("Remove", color = Warn, fontSize = 16.sp) }
                    TextButton({ val bb = bmp
                        if (bb != null && !busy) { val r = SeeMath.visible(o, s, bb.width, bb.height, view.width, view.height)
                            if (max(r[2], r[3]) > 900) note = "Zoom in closer first: sharpening works on a small part" else { busy = true; note = "Sharpening this part…"
                                scope.launch { val up = withContext(Dispatchers.Default) { runCatching { OnDeviceSR.upscale(ctx, Bitmap.createBitmap(bb, r[0], r[1], r[2], r[3])) }.getOrNull() }
                                    if (up != null) { patch = up to r; light = SeeLight.PLAIN; note = "Sharpened on your phone by AI: the finest detail here is its estimate" } else note = "Sharpening is not available here"; busy = false } } } }) { Text("Sharpen", color = Ink) }
                    TextButton({ bmp?.let { bb -> scope.launch { note = if (withContext(Dispatchers.IO) { savePicture(ctx, bb, title) }) "Saved to Photos, album Hyparxis" else "It could not be saved" } } }) { Text("Save", color = Ink) }
                    TextButton({ sizing = !sizing }) { Text("Print to size", color = Ink) }
                }
                if (sizing) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically) { Text("Longer side:", color = Dim, fontSize = 13.sp)
                    listOf(25, 30, 40, 50, 60, 75, 90, 100, 120, 150, 180).forEach { mm -> TextButton({ bmp?.let { bb -> sizing = false; note = "Making the page…"
                        scope.launch { val f = withContext(Dispatchers.IO) { runCatching { FigureTools.pdfTrue(ctx, bb, title.take(40), mm, title, item.credit) }.getOrNull() }
                            if (f != null) { FigureTools.share(ctx, f, "application/pdf", title); note = "A4 page at $mm mm. Print at 100 per cent and check the 50 mm rule." } else note = "The page could not be made" } } }) { Text("$mm mm", color = Gold) } } }
            }
        }
        AnimatedVisibility(reading, Modifier.align(Alignment.BottomCenter), enter = slideInVertically { it }, exit = slideOutVertically { it }) {
            Column(Modifier.fillMaxWidth().fillMaxHeight(0.72f).background(Color(0xF50B0A12), RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)).clickable(enabled = false) {}.navigationBarsPadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 18.dp, end = 6.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(title, Modifier.weight(1f), color = Gold, fontFamily = TitleFont, fontSize = 21.sp, lineHeight = 26.sp, maxLines = 3, overflow = TextOverflow.Ellipsis)
                    TextButton({
                        if (speaking) { tts.value?.stop(); speaking = false } else { speaking = true
                            val text = (listOf(title) + sections.flatMap { sec -> listOf(sec.title) + sec.facts.map { f -> if (f.label.isBlank()) f.value else "${f.label}: ${f.value}" } }).joinToString(". \n")
                            fun say(t: android.speech.tts.TextToSpeech) { text.chunked(3500).forEachIndexed { i, c -> t.speak(c, if (i == 0) android.speech.tts.TextToSpeech.QUEUE_FLUSH else android.speech.tts.TextToSpeech.QUEUE_ADD, null, "see$i") } }
                            tts.value?.let { say(it) } ?: run { var e: android.speech.tts.TextToSpeech? = null
                                e = android.speech.tts.TextToSpeech(ctx) { st -> if (st == android.speech.tts.TextToSpeech.SUCCESS) { tts.value = e; e?.let { say(it) } } else speaking = false } } } }) { Text(if (speaking) "Stop" else "Read aloud", color = Ink) }
                    TextButton({ reading = false }) { Text("Close", color = Ink) }
                }
                SelectionContainer(Modifier.weight(1f)) { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 18.dp)) {
                    if (sections.isEmpty()) Text("The app holds no written facts about this picture beyond where it comes from.", color = Soft, fontSize = 16.sp)
                    sections.forEach { sec -> val warn = sec.title.startsWith("Flagged")
                        Text(sec.title, Modifier.padding(top = 16.dp, bottom = 4.dp), color = if (warn) Color(0xFFFF9A7A) else Gold, fontFamily = TitleFont, fontSize = 18.sp, lineHeight = 23.sp)
                        if (warn) Text("Shown so you can recognise and avoid them; not a suggestion.", color = Soft, fontSize = 14.sp)
                        var last = ""
                        sec.facts.forEach { f -> Column(Modifier.padding(vertical = 5.dp)) {
                            if (f.label.isNotBlank()) Text(f.label.replaceFirstChar { it.uppercase() }, color = Soft, fontSize = 14.sp)
                            Text(f.value, color = Ink, fontSize = 17.sp, lineHeight = 24.sp)
                            if (f.source.isNotBlank() && f.source != last) Text(f.source, color = Dim, fontSize = 13.sp, lineHeight = 17.sp); last = f.source } } }
                    if (item.credit.isNotBlank()) { Text("Where the picture comes from", Modifier.padding(top = 16.dp, bottom = 4.dp), color = Gold, fontFamily = TitleFont, fontSize = 18.sp); Text(item.credit, color = Ink, fontSize = 15.sp, lineHeight = 21.sp) }
                    if (item.link.isNotBlank()) TextButton({ runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(item.link)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }) { Text("Open the museum's page", color = Gold) }
                    bmp?.let { Text("${it.width} × ${it.height} pixels" + if (item.load == null && ArtAbout.hiFile(ctx, item.hi) == null && item.hi.isNotBlank()) ". The full-size original comes with the full-size art pack (Workshop → Sacred art gallery → Expansion packs)." else "", Modifier.padding(top = 8.dp), color = Dim, fontSize = 13.sp, lineHeight = 17.sp) }
                    if (better != null) androidx.compose.material3.TextButton({ firstVersion = !firstVersion }) { Text(if (firstVersion) "See the new version" else "See the first version") }
                    item.extra?.invoke(); Spacer(Modifier.height(24.dp))
                } }
            }
        }
    }
}
