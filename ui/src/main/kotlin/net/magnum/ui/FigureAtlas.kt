package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.rememberScrollState as rss
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** One exact figure from a book: shipped crop (public domain) or a page region of the owner's own copy (in copyright). */
data class Figure(val fid: String, val aid: String, val title: String, val page: Int, val bbox: List<Double>, val kind: String, val caption: String,
                  val obj: String, val entities: List<String>, val purpose: String, val text: String, val condition: String, val mode: String, val asset: String,
                  val enh: String = "", val enhNote: String = "", val review: Boolean = false) {
    /** True when an AI-enhanced version ships (public domain) or can be made on the phone (own copy). */
    val enhanceable get() = enh.isNotBlank() || mode == "OWN_COPY"
}

object FigureAtlas {
    @Volatile private var cache: List<Figure>? = null
    fun all(ctx: android.content.Context): List<Figure> = cache ?: runCatching {
        val a = JSONObject(ctx.assets.open("figures.json").bufferedReader().use { it.readText() }).getJSONArray("figures")
        (0 until a.length()).map { a.getJSONObject(it) }.map { o ->
            fun arr(k: String) = o.optJSONArray(k)?.let { x -> (0 until x.length()).map { x.get(it).toString() } } ?: emptyList()
            Figure(o.getString("fid"), o.getString("aid"), o.optString("title"), o.optInt("page"), arr("bbox").map { it.toDouble() }, o.optString("kind"), o.optString("caption"),
                o.optString("object"), arr("entities"), o.optString("purpose"), o.optString("text"), o.optString("condition"), o.optString("mode"), o.optString("asset"),
                o.optString("enh"), o.optString("enhNote"), o.optBoolean("review"))
        }
    }.getOrDefault(emptyList()).also { cache = it }
    /** Figures belonging to a rite: same book, on one of its pages (or the next, where plates follow the text), or named like it. */
    fun forSources(ctx: android.content.Context, aidPages: Map<String, List<Int>>, name: String = ""): List<Figure> = all(ctx).filter { f ->
        val pages = aidPages[f.aid] ?: return@filter false
        pages.any { f.page == it || f.page == it + 1 } || (name.isNotBlank() && f.obj.isNotBlank() && (f.obj.contains(name, true) || name.contains(f.obj, true)))
    }
    fun forEntity(ctx: android.content.Context, entity: String): List<Figure> = all(ctx).filter { f -> f.entities.any { it.equals(entity, true) } || f.caption.contains(entity, true) }

    /** Which version to show: the enhanced one by default (unless flagged for review), the exact crop when [original]. */
    fun useEnhanced(f: Figure, original: Boolean) = !original && net.magnum.core.Settings.figureEnhanced && f.enhanceable && !f.review

    private fun decodeAsset(ctx: android.content.Context, path: String, maxPx: Int): Bitmap? {
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; ctx.assets.open(path).use { BitmapFactory.decodeStream(it, null, o) }
        var sample = 1; while (maxOf(o.outWidth, o.outHeight) / (sample * 2) >= maxPx) sample *= 2
        return ctx.assets.open(path).use { BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample }) }
    }

    /** Decode the figure: the shipped crop (or its enhanced version), or the same region rendered from the owner's own PDF
     *  (enhanced = rendered at twice the size, downsampled for clean edges, then levels and sharpening on the phone). Null when the owner's copy is not linked. */
    fun bitmap(ctx: android.content.Context, f: Figure, maxPx: Int = 1400, original: Boolean = false): Bitmap? = runCatching {
        val enhanced = useEnhanced(f, original)
        if (f.asset.isNotBlank()) decodeAsset(ctx, if (enhanced && f.enh.isNotBlank()) f.enh else f.asset, maxPx)
        else {
            val uri = MyLibrary.uriFor(ctx, f.aid) ?: return null
            val big = enhanced && maxPx >= 1200
            if (big) cachedSR(ctx, f)?.let { return it }
            val target = if (big) 640 else if (enhanced) (maxPx * 2).coerceAtMost(4000) else maxPx
            val raw = ctx.contentResolver.openFileDescriptor(uri, "r")!!.use { pfd -> PdfRenderer(pfd).use { r -> r.openPage((f.page - 1).coerceIn(0, r.pageCount - 1)).use { pg ->
                val (x0, y0, x1, y1) = f.bbox.map { it.toFloat() }
                val regionW = (x1 - x0) * pg.width; val regionH = (y1 - y0) * pg.height
                val s = (target / maxOf(regionW, regionH)).coerceAtMost(if (enhanced) 12f else 6f)
                val bmp = Bitmap.createBitmap((regionW * s).toInt().coerceAtLeast(1), (regionH * s).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
                bmp.eraseColor(android.graphics.Color.WHITE)
                val m = android.graphics.Matrix().apply { postScale(s, s); postTranslate(-x0 * pg.width * s, -y0 * pg.height * s) }
                pg.render(bmp, null, m, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); bmp } } }
            when {
                !enhanced -> raw
                big -> (OnDeviceSR.upscale(ctx, raw)?.let { FigureTools.clean(it) } ?: FigureTools.clean(raw)).also { saveSR(ctx, f, it) }
                else -> FigureTools.clean(FigureTools.scaled(raw, maxPx))
            }
        }
    }.getOrNull()

    /** AI-upscaled renders of own-copy figures are kept in the app's private cache (never backed up or shared). */
    private fun srFile(ctx: android.content.Context, f: Figure) = java.io.File(ctx.cacheDir, "figure_sr/${f.fid}.webp")
    private fun cachedSR(ctx: android.content.Context, f: Figure): Bitmap? = srFile(ctx, f).takeIf { it.exists() }?.let { BitmapFactory.decodeFile(it.path) }
    private fun saveSR(ctx: android.content.Context, f: Figure, b: Bitmap) { runCatching { val file = srFile(ctx, f); file.parentFile?.mkdirs()
        java.io.FileOutputStream(file).use { b.compress(Bitmap.CompressFormat.WEBP, 90, it) } } }

    fun enhancementLabel(f: Figure): String = when {
        f.enh.isNotBlank() -> "AI-enhanced: ${f.enhNote}. The exact crop is one tap away."
        f.mode == "OWN_COPY" -> "Enhanced on your phone from your copy: AI super-resolution 4x (Real-ESRGAN general x4v3) when enlarged, then levels and sharpening; thumbnails use a supersampled render. The plain render is one tap away."
        else -> ""
    }
}

@Composable
fun FigureImage(f: Figure, modifier: Modifier = Modifier, maxPx: Int = 700, contentScale: ContentScale = ContentScale.Fit, original: Boolean = false) {
    val ctx = LocalContext.current
    var bmp by remember(f.fid, original) { mutableStateOf<Bitmap?>(null) }; var tried by remember(f.fid, original) { mutableStateOf(false) }
    LaunchedEffect(f.fid, original) { bmp = withContext(Dispatchers.IO) { FigureAtlas.bitmap(ctx, f, maxPx, original) }; tried = true }
    Box(modifier.background(Color(0xFFF4EEDC)).semantics { contentDescription = "Figure ${f.caption.ifBlank { f.kind }}" }, contentAlignment = Alignment.Center) {
        bmp?.let { Image(it.asImageBitmap(), f.caption, Modifier.fillMaxSize(), contentScale = contentScale) }
            ?: Text(if (!tried) "…" else if (f.mode == "OWN_COPY") "Link your copy in My library to see this figure (p. ${f.page})" else "Missing", Modifier.padding(6.dp), fontSize = 12.sp, color = Color(0xFF6B5B3A))
    }
}

/** Full-screen figure: pinch-zoom, Enhanced / Original, before-after wipe, focus mode, finger tracing, exports and wallpaper. */
@Composable
fun FigureViewer(f: Figure, accent: Color, onClose: () -> Unit) = FigureStudio(f, accent, onClose)

object FigureGalleryState { val kind = mutableStateOf("all"); val book = mutableStateOf("all"); val open = mutableStateOf<String?>(null); fun reset() { kind.value = "all"; book.value = "all"; open.value = null } }

/** The Figure Atlas: every exact figure mined from the owner's books, filterable by kind and book. */
@Composable
fun FigureGalleryScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val all = remember { FigureAtlas.all(ctx) }
    var kind by FigureGalleryState.kind; var book by FigureGalleryState.book; var open by FigureGalleryState.open
    var comparing by rememberSaveable { mutableStateOf(false) }; val picked = remember { mutableStateListOf<String>() }; var showCompare by rememberSaveable { mutableStateOf(false) }
    val kinds = remember { listOf("all") + all.groupingBy { it.kind }.eachCount().entries.sortedByDescending { it.value }.map { it.key } }
    val books = remember { listOf("all") + all.map { it.title }.distinct() }
    val shown = all.filter { (kind == "all" || it.kind == kind) && (book == "all" || it.title == book) }
    LazyVerticalGrid(GridCells.Adaptive(108.dp), Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Night, Color(0xFF15102A)))), contentPadding = PaddingValues(8.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) { TopBar("Figure Atlas", "${all.size} exact figures from your books", accent, onBack) }
        item(span = { GridItemSpan(maxLineSpan) }) { Column {
            Row(Modifier.horizontalScroll(rememberScrollState())) { kinds.forEach { k -> FilterChip(kind == k, { kind = k }, { Text(k) }, Modifier.padding(2.dp)) } }
            Row(Modifier.horizontalScroll(rememberScrollState())) { books.forEach { b -> FilterChip(book == b, { book = b }, { Text(b.take(28)) }, Modifier.padding(2.dp)) } }
            Row(verticalAlignment = Alignment.CenterVertically) {
                FilterChip(comparing, { comparing = !comparing; picked.clear() }, { Text(if (comparing) "Comparing: pick two (${picked.size}/2)" else "Compare two figures") }, Modifier.padding(2.dp))
                if (comparing && picked.size == 2) Button({ showCompare = true }, Modifier.padding(start = 6.dp)) { Text("Side by side") }
            }
            if (all.isEmpty()) EmptyEmblem()
            if (all.isEmpty()) Text("No figures in this build yet.", Modifier.padding(12.dp), color = Dim)
        } }
        items(shown, key = { it.fid }) { f ->
            val sel = f.fid in picked
            Column(Modifier.padding(4.dp).clip(RoundedCornerShape(10.dp)).border(if (sel) 3.dp else 1.dp, accent.copy(alpha = if (sel) 1f else 0.45f), RoundedCornerShape(10.dp)).clickable {
                if (comparing) { if (sel) picked.remove(f.fid) else if (picked.size < 2) picked.add(f.fid) } else open = f.fid }) {
                FigureImage(f, Modifier.fillMaxWidth().aspectRatio(1f), maxPx = 360)
                Text(f.caption.ifBlank { f.kind }, Modifier.padding(5.dp), fontSize = 12.sp, color = Color.White, maxLines = 2)
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { Spacer(Modifier.height(40.dp)) }
    }
    all.firstOrNull { it.fid == open }?.let { FigureViewer(it, accent) { open = null } }
    if (showCompare && picked.size == 2) { val a = all.first { it.fid == picked[0] }; val b = all.first { it.fid == picked[1] }; FigureCompare(a, b, accent) { showCompare = false } }
}

/** A row of figures for a rite, object or entity; tap to open. */
@Composable
fun FigureStrip(figs: List<Figure>, accent: Color) {
    if (figs.isEmpty()) return
    var open by remember { mutableStateOf<Figure?>(null) }
    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 6.dp)) {
        figs.take(24).forEach { f -> Column(Modifier.width(120.dp).padding(end = 8.dp).clickable { open = f }) {
            FigureImage(f, Modifier.size(120.dp).clip(RoundedCornerShape(8.dp)).border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp)), maxPx = 360)
            Text(f.caption.ifBlank { f.kind } + " · p. ${f.page}", fontSize = 12.sp, color = Dim, maxLines = 2) } }
    }
    open?.let { FigureViewer(it, accent) { open = null } }
}

/** A large card: an exact public-domain figure (pentacle, talisman, seal) for [planet], changing with the hour. */
@Composable
fun PlanetFigureHero(planet: String, accent: Color, subtitle: String = "") {
    val ctx = LocalContext.current
    val figs = remember(planet) { FigureAtlas.all(ctx).filter { f -> f.asset.isNotBlank() && f.kind in setOf("pentacle", "talisman", "seal", "square", "character") &&
        (f.entities.any { it.equals(planet, true) } || f.caption.contains(planet, true)) } }
    if (figs.isEmpty()) return
    val f = figs[(java.time.LocalTime.now().hour + java.time.LocalDate.now().dayOfYear) % figs.size]
    var open by rememberSaveable { mutableStateOf(false) }
    val pulse by androidx.compose.animation.core.rememberInfiniteTransition(label = "hero").animateFloat(0.3f, 0.9f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(3000), androidx.compose.animation.core.RepeatMode.Reverse), label = "g")
    val glow = if (net.magnum.core.Settings.effects == "full") pulse else 0.7f
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).clip(RoundedCornerShape(20.dp))
        .background(Brush.horizontalGradient(listOf(Color(0xFF1B1433), Color(0xFF0E0B1C))))
        .border(1.5.dp, Brush.sweepGradient(listOf(accent.copy(alpha = glow), Color(0x44FFFFFF), accent.copy(alpha = glow * 0.5f))), RoundedCornerShape(20.dp))
        .clickable { open = true }.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        FigureImage(f, Modifier.size(118.dp).clip(RoundedCornerShape(14.dp)), maxPx = 400)
        Column(Modifier.padding(start = 12.dp).weight(1f)) {
            Text(planet.uppercase(), color = accent, fontSize = 12.sp, letterSpacing = 2.sp)
            Text(f.caption.ifBlank { f.kind }, color = Color.White, fontSize = 15.sp, maxLines = 3)
            Text(subtitle.ifBlank { "${f.title}, p. ${f.page}" }, color = Dim, fontSize = 12.sp, maxLines = 2)
            Text("Tap to enlarge · ${figs.size} figures for $planet", color = accent.copy(alpha = 0.8f), fontSize = 12.sp)
        }
    }
    if (open) FigureViewer(f, accent) { open = false }
}
