package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.app.WallpaperManager
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class StudioMode { VIEW, WIPE, TRACE }

/** Loads both versions of a figure (enhanced and exact) for the studio. */
@Composable
private fun rememberFigureBitmaps(f: Figure, maxPx: Int): Pair<Bitmap?, Bitmap?> {
    val ctx = LocalContext.current
    var enh by remember(f.fid) { mutableStateOf<Bitmap?>(null) }; var orig by remember(f.fid) { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(f.fid) { withContext(Dispatchers.IO) {
        orig = FigureAtlas.bitmap(ctx, f, maxPx, original = true)
        enh = if (f.enhanceable) FigureAtlas.bitmap(ctx, f.copy(review = false), maxPx, original = false) else orig
    } }
    return enh to orig
}

@Composable
fun FigureStudio(f: Figure, accent: Color, onClose: () -> Unit) {
    val ctx = LocalContext.current; val view = LocalView.current; val scope = rememberCoroutineScope()
    val (enh, orig) = rememberFigureBitmaps(f, 2000)
    var showOriginal by remember(f.fid) { mutableStateOf(!FigureAtlas.useEnhanced(f, false)) }
    var mode by remember { mutableStateOf(StudioMode.VIEW) }
    var focus by rememberSaveable { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }; var off by remember { mutableStateOf(Offset.Zero) }
    var wipe by remember { mutableFloatStateOf(0.5f) }
    val strokes = remember(f.fid) { mutableStateListOf<List<Offset>>() }; var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var figAlpha by remember { mutableFloatStateOf(0.45f) }; var box by remember { mutableStateOf(IntSize.Zero) }; var score by remember { mutableStateOf<Float?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }; var exportMenu by rememberSaveable { mutableStateOf(false) }; var wallMenu by rememberSaveable { mutableStateOf(false) }
    val shown = if (showOriginal) orig else (enh ?: orig)
    DisposableEffect(focus) { view.keepScreenOn = focus; onDispose { view.keepScreenOn = false } }
    val name = f.fid
    fun doTask(label: String, block: suspend () -> Unit) { busy = label; scope.launch { runCatching { withContext(Dispatchers.Default) { block() } }
        .onFailure { Toast.makeText(ctx, "$label failed: ${it.message}", Toast.LENGTH_LONG).show() }; busy = null } }

    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(if (focus) Color.Black else Night)) {
            if (!focus) Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(f.caption.ifBlank { f.kind.replaceFirstChar { it.uppercase() } }, Modifier.weight(1f), color = accent, fontSize = 15.sp, maxLines = 2)
                TextButton(onClose) { Text("Close") }
            }
            if (!focus) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                if (f.enhanceable) {
                    FilterChip(!showOriginal, { showOriginal = false }, { Text("Enhanced") }, Modifier.padding(2.dp))
                    FilterChip(showOriginal, { showOriginal = true }, { Text("Original") }, Modifier.padding(2.dp))
                    FilterChip(mode == StudioMode.WIPE, { mode = if (mode == StudioMode.WIPE) StudioMode.VIEW else StudioMode.WIPE }, { Text("Before / after") }, Modifier.padding(2.dp))
                }
                FilterChip(mode == StudioMode.TRACE, { mode = if (mode == StudioMode.TRACE) StudioMode.VIEW else StudioMode.TRACE; scale = 1f; off = Offset.Zero }, { Text("Trace") }, Modifier.padding(2.dp))
                FilterChip(false, { focus = true }, { Text("Focus") }, Modifier.padding(2.dp))
                Box { FilterChip(false, { exportMenu = true }, { Text("Export") }, Modifier.padding(2.dp))
                    DropdownMenu(exportMenu, { exportMenu = false }) {
                        val src = "${f.title}, p. ${f.page}"
                        DropdownMenuItem({ Text("Image (PNG)") }, { exportMenu = false; shown?.let { b -> doTask("PNG") { FigureTools.share(ctx, FigureTools.png(ctx, b, name), "image/png", f.caption.ifBlank { name }) } } })
                        DropdownMenuItem({ Text("Print-ready PDF (Letter)") }, { exportMenu = false; shown?.let { b -> doTask("PDF") { FigureTools.share(ctx, FigureTools.pdf(ctx, b, name, f.caption.ifBlank { f.kind }, src, true), "application/pdf", name) } } })
                        DropdownMenuItem({ Text("Print-ready PDF (A4)") }, { exportMenu = false; shown?.let { b -> doTask("PDF") { FigureTools.share(ctx, FigureTools.pdf(ctx, b, name, f.caption.ifBlank { f.kind }, src, false), "application/pdf", name) } } })
                        DropdownMenuItem({ Text("Vector trace (SVG)") }, { exportMenu = false; shown?.let { b -> doTask("SVG") { FigureTools.share(ctx, FigureTools.svgFile(ctx, b, name, f.caption.ifBlank { name }, src), "image/svg+xml", name) } } })
                        listOf(40f, 60f, 90f).forEach { mm -> DropdownMenuItem({ Text("Relief plaque for 3D printing (STL, ${mm.toInt()} mm)") }, { exportMenu = false
                            shown?.let { b -> doTask("STL") { FigureTools.share(ctx, FigureTools.stlFile(ctx, b, "${name}_${mm.toInt()}mm", mm), "model/stl", name) } } }) }
                    } }
                Box { FilterChip(false, { wallMenu = true }, { Text("Wallpaper") }, Modifier.padding(2.dp))
                    DropdownMenu(wallMenu, { wallMenu = false }) {
                        listOf(Triple("Home screen, night gold", true, WallpaperManager.FLAG_SYSTEM), Triple("Lock screen, night gold", true, WallpaperManager.FLAG_LOCK),
                            Triple("Both, night gold", true, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK), Triple("Both, parchment", false, WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)).forEach { (label, night, which) ->
                            DropdownMenuItem({ Text(label) }, { wallMenu = false; shown?.let { b -> doTask("Wallpaper") { FigureTools.setWallpaper(ctx, b, accent.toArgb(), night, which)
                                withContext(Dispatchers.Main) { Toast.makeText(ctx, "Wallpaper set", Toast.LENGTH_SHORT).show() } } } })
                        }
                    } }
            }
            Box(Modifier.fillMaxWidth().weight(1f).clipToBounds().onSizeChanged { box = it }
                .then(if (mode == StudioMode.TRACE) Modifier else Modifier.pointerInput(f.fid, mode) {
                    if (mode == StudioMode.WIPE) detectDragGestures { ch, _ -> wipe = (ch.position.x / size.width).coerceIn(0f, 1f) }
                    else detectTransformGestures { _, pan, zoom, _ -> scale = (scale * zoom).coerceIn(1f, 10f); off += pan }
                }), contentAlignment = Alignment.Center) {
                val layer = Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = off.x; translationY = off.y }
                val paper = Modifier.background(Color(0xFFF4EEDC))
                when {
                    shown == null -> Text(if (f.mode == "OWN_COPY") "Link your copy in My library to see this figure (p. ${f.page})" else "Loading…", color = Dim)
                    mode == StudioMode.WIPE && enh != null && orig != null -> Box(layer.then(paper)) {
                        Image(orig.asImageBitmap(), "Original", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
                        Image(enh.asImageBitmap(), "Enhanced", Modifier.fillMaxSize().drawWithContent { clipRect(left = size.width * wipe) { this@drawWithContent.drawContent() } }, contentScale = ContentScale.Fit)
                        Canvas(Modifier.fillMaxSize()) { drawLine(accent, Offset(size.width * wipe, 0f), Offset(size.width * wipe, size.height), 3f) }
                        Text("Original", Modifier.align(Alignment.TopStart).padding(6.dp).background(Color(0xAA000000)).padding(4.dp), color = Color.White, fontSize = 12.sp)
                        Text("Enhanced", Modifier.align(Alignment.TopEnd).padding(6.dp).background(Color(0xAA000000)).padding(4.dp), color = Color.White, fontSize = 12.sp)
                    }
                    mode == StudioMode.TRACE -> Box(Modifier.fillMaxSize().then(paper)) {
                        Image(shown.asImageBitmap(), f.caption, Modifier.fillMaxSize().graphicsLayer { alpha = figAlpha }, contentScale = ContentScale.Fit)
                        Canvas(Modifier.fillMaxSize().pointerInput(f.fid) {
                            detectDragGestures(onDragStart = { current = listOf(it) }, onDragEnd = { strokes += current; current = emptyList(); score = null }) { ch, _ -> current = current + ch.position }
                        }) {
                            fun draw(pts: List<Offset>) { if (pts.size < 2) return; val p = Path().apply { moveTo(pts[0].x, pts[0].y); pts.drop(1).forEach { lineTo(it.x, it.y) } }
                                drawPath(p, accent, style = Stroke(5f, cap = StrokeCap.Round, join = StrokeJoin.Round)) }
                            strokes.forEach { draw(it) }; draw(current)
                        }
                    }
                    else -> Image(shown.asImageBitmap(), f.caption, layer.then(paper), contentScale = ContentScale.Fit)
                }
                if (focus) TextButton({ focus = false }, Modifier.align(Alignment.TopEnd)) { Text("Exit focus", color = Color(0x88FFFFFF)) }
                busy?.let { Text("$it…", Modifier.align(Alignment.BottomCenter).padding(8.dp).background(Color(0xCC000000)).padding(8.dp), color = Color.White) }
            }
            if (!focus && mode == StudioMode.TRACE) Column(Modifier.padding(horizontal = 12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Figure", color = Dim, fontSize = 12.sp); Slider(figAlpha, { figAlpha = it }, Modifier.weight(1f), valueRange = 0f..1f)
                    TextButton({ if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex); score = null }) { Text("Undo") }
                    TextButton({ strokes.clear(); score = null }) { Text("Clear") }
                    TextButton({ shown?.let { b -> val bw = box.width.toFloat(); val bh = box.height.toFloat()
                        val s = minOf(bw / b.width, bh / b.height); val dw = b.width * s; val dh = b.height * s; val ox = (bw - dw) / 2; val oy = (bh - dh) / 2
                        score = FigureTools.traceScore(b, strokes.map { st -> st.map { ((it.x - ox) / dw) to ((it.y - oy) / dh) } }) } }) { Text("Check") }
                }
                score?.let { Text("%.0f%% of your strokes lie on the figure's lines.".format(it * 100), color = accent, fontSize = 12.sp) }
            }
            if (!focus) Column(Modifier.fillMaxWidth().heightIn(max = 200.dp).verticalScroll(net.magnum.ui.rememberKeptScrollState()).padding(12.dp)) {
                KV("Source", "${f.title}, p. ${f.page}"); KV("Kind", f.kind)
                if (f.entities.isNotEmpty()) KV("Belongs to", f.entities.joinToString(", ")); if (f.purpose.isNotBlank()) KV("Purpose", f.purpose)
                if (f.text.isNotBlank()) KV("Legible in the figure", f.text); if (f.condition.isNotBlank() && f.condition != "clear") KV("Condition", f.condition)
                if (f.enhanceable) Text(if (showOriginal) "Showing the exact crop." else FigureAtlas.enhancementLabel(f), fontSize = 12.sp, color = accent.copy(alpha = 0.85f))
                if (f.review) Text("The enhanced version of this figure differs from the scan more than usual, so the original is shown first. Compare before relying on fine details.", fontSize = 12.sp, color = Color(0xFFFFB86B))
                Text(if (f.mode == "BUNDLE") "Public-domain original; enhancement sharpens and cleans the scan, it does not redraw the figure. SVG and STL are traced from its ink."
                    else "Shown from your own copy of the book at this page region; not stored in the app.", fontSize = 12.sp, color = Dim)
            }
        }
    }
}

/** Two figures side by side (stacked on a portrait phone) with one shared zoom. */
@Composable
fun FigureCompare(a: Figure, b: Figure, accent: Color, onClose: () -> Unit) {
    var scale by remember { mutableFloatStateOf(1f) }; var off by remember { mutableStateOf(Offset.Zero) }
    var original by rememberSaveable { mutableStateOf(false) }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Night)) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Side by side", Modifier.weight(1f), color = accent, fontSize = 15.sp)
                FilterChip(original, { original = !original }, { Text(if (original) "Originals" else "Enhanced") })
                TextButton(onClose) { Text("Close") }
            }
            BoxWithConstraints(Modifier.fillMaxWidth().weight(1f).pointerInput(Unit) { detectTransformGestures { _, pan, zoom, _ -> scale = (scale * zoom).coerceIn(1f, 8f); off += pan } }) {
                val wide = maxWidth > maxHeight
                @Composable fun pane(f: Figure, m: Modifier) = Column(m.padding(4.dp)) {
                    Box(Modifier.weight(1f).fillMaxWidth().clipToBounds()) {
                        FigureImage(f, Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = off.x; translationY = off.y }, maxPx = 1600, original = original)
                    }
                    Text("${f.caption.ifBlank { f.kind }} · ${f.title.take(40)}, p. ${f.page}", color = Dim, fontSize = 12.sp, maxLines = 2)
                }
                if (wide) Row(Modifier.fillMaxSize()) { pane(a, Modifier.weight(1f).fillMaxHeight()); pane(b, Modifier.weight(1f).fillMaxHeight()) }
                else Column(Modifier.fillMaxSize()) { pane(a, Modifier.weight(1f).fillMaxWidth()); pane(b, Modifier.weight(1f).fillMaxWidth()) }
            }
        }
    }
}
