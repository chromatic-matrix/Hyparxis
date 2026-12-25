package net.magnum.suite

import net.magnum.ui.FilterChip
import android.app.WallpaperManager
import android.graphics.Bitmap
import android.net.Uri
import android.speech.tts.TextToSpeech
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.CHALDEAN
import net.magnum.core.CoreDb
import net.magnum.core.Kamea
import net.magnum.core.RiteFlags
import net.magnum.core.Settings
import net.magnum.ui.*
import java.io.File
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** What gazing mode shows: the picture, and the statement with its binding (both may be blank). */
data class GazeSpec(val bmp: Bitmap, val title: String, val statement: String, val binding: String)

private fun toast(ctx: android.content.Context, s: String) = android.os.Handler(android.os.Looper.getMainLooper()).post { Toast.makeText(ctx, s, Toast.LENGTH_SHORT).show() }
private val TIME = DateTimeFormatter.ofPattern("h:mm a")

/**
 * My talismans (Workshop): the owner's own talismans, amulets and sigil plates, made outside the app and kept private (built in from
 * assets/my_talismans, or imported on the phone). A grid by purpose with filters; a key page per piece (zoom, flip, wallpaper, share);
 * gazing mode; the statement sigil bench; and a "piece for this hour" card. Kind of claim: personal practice. The app records what the
 * owner wrote of each piece and promises nothing beyond it.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyTalismansScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    var reload by remember { mutableIntStateOf(0) }; var hair by remember { mutableStateOf(MyPieces.hair(ctx)) }
    val loaded by produceState<MyPieces.Loaded?>(null, reload) { value = withContext(Dispatchers.IO) { runCatching { MyPieces.loadAll(ctx) }.getOrElse { MyPieces.Loaded(emptyList(), it.message) } } }
    var page by remember { mutableStateOf<MyPieces.Piece?>(null) }
    var gaze by remember { mutableStateOf<GazeSpec?>(null) }
    var bench by rememberSaveable { mutableStateOf(false) }
    var importing by remember { mutableStateOf<List<Uri>?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris -> if (uris.isNotEmpty()) importing = uris }

    // over everything, so the screen under it (the bench with its statement, a piece's page) is still there when it closes
    gaze?.let { g -> androidx.compose.ui.window.Dialog({ gaze = null }, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { GazingMode(g) { gaze = null } } }
    importing?.let { uris -> BackHandler { importing = null }; ImportForm(uris, { importing = null }) { importing = null; reload++ }; return }
    if (bench) { BackHandler { bench = false }; StatementSigilBench({ gaze = it }, { reload++ }) { bench = false }; return }
    page?.let { p -> BackHandler { page = null }; PiecePage(p, { gaze = it }, { page = null; reload++ }) { page = null }; return }

    val all = loaded?.pieces ?: emptyList()
    var kind by rememberSaveable { mutableStateOf("") }
    var planet by rememberSaveable { mutableStateOf("") }
    val shown = all.filter { (kind.isEmpty() || it.kind == kind) && (planet.isEmpty() || planet in it.planets) }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { TopBar("My talismans", if (loaded == null) "Reading your pieces…" else "${all.size} pieces · ${all.count { it.origin == MyPieces.Origin.IMPORTED }} added on this phone", Gold, back) }
        item { Text("Your own talismans, amulets and sigil plates, kept on this phone only. They serve your practice: meditation, focus on your goals, the rite. " +
            "Each page shows what you wrote of the piece; the app adds no claim of its own.", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Dim, fontSize = 12.sp) }
        item { FlowRow(Modifier.padding(horizontal = 12.dp)) {
            Button({ bench = true }, Modifier.padding(4.dp)) { Text("Statement sigil bench") }
            FilterChip(hair, { hair = true; MyPieces.setHair(ctx, true) }, { Text("Large and clear") }, Modifier.padding(4.dp)); FilterChip(!hair, { hair = false; MyPieces.setHair(ctx, false) }, { Text("As painted") }, Modifier.padding(4.dp))
            OutlinedButton({ runCatching { picker.launch(arrayOf("image/*", "application/pdf")) } }, Modifier.padding(4.dp)) { Text("Import from phone") } } }
        if (all.isNotEmpty()) item { HourCard(all) { page = it } }
        if (loaded != null && all.isEmpty()) item { Section("No pieces yet", Gold) {
            Text(loaded?.builtInStatus ?: "No pieces were found.", color = Ink, fontSize = 14.sp)
            Text("To add pieces: press Import from phone and choose pictures (the first becomes the front, the second the back), or a PDF, whose pages become pictures. " +
                "Pieces can also be built into the app: index.json and the images in assets/my_talismans (the format is in proj/MY_TALISMANS_FORMAT.md). " +
                "The statement sigil bench makes a figure you can keep here as a piece.", color = Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)) } }
        loaded?.builtInStatus?.takeIf { all.isNotEmpty() }?.let { s -> item { Text(s, Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp) } }
        if (all.isNotEmpty()) {
            item { LazyRow(Modifier.padding(horizontal = 8.dp)) {
                item { FilterChip(kind.isEmpty(), { kind = "" }, { Text("Every kind") }, Modifier.padding(2.dp)) }
                items(MyPieces.KINDS.filter { k -> all.any { it.kind == k } } + all.map { it.kind }.filter { it !in MyPieces.KINDS }.distinct()) { k ->
                    FilterChip(kind == k, { kind = if (kind == k) "" else k }, { Text(k.replaceFirstChar { it.uppercase() }) }, Modifier.padding(2.dp)) } } }
            item { LazyRow(Modifier.padding(horizontal = 8.dp)) {
                item { FilterChip(planet.isEmpty(), { planet = "" }, { Text("Every planet") }, Modifier.padding(2.dp)) }
                items(CHALDEAN) { p -> FilterChip(planet == p, { planet = if (planet == p) "" else p }, { Text("${GLYPH[p] ?: ""} $p") }, Modifier.padding(2.dp)) } } }
            if (shown.isEmpty()) item { EmptyLine("No piece of this kind and planet.") }
            shown.groupBy { it.purpose }.toSortedMap(String.CASE_INSENSITIVE_ORDER).forEach { (purpose, list) ->
                item { Text(purpose.uppercase(), Modifier.padding(start = 16.dp, top = 14.dp, bottom = 2.dp), color = Gold, fontFamily = ArtTitleFont, fontSize = 13.sp, letterSpacing = 2.sp) }
                list.chunked(2).forEach { row -> item { Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp)) {
                    row.forEach { p -> PieceTile(p, Modifier.weight(1f)) { page = p } }
                    if (row.size == 1) Spacer(Modifier.weight(1f)) } } }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun rememberPieceImage(p: MyPieces.Piece, rel: String, maxDim: Int): State<ImageBitmap?> {
    val ctx = LocalContext.current
    return produceState<ImageBitmap?>(null, p.id, p.dir, rel, maxDim, MyPieces.hair(ctx)) { value = withContext(Dispatchers.IO) { runCatching { MyPieces.bitmap(ctx, p, rel, maxDim)?.asImageBitmap() }.getOrNull() } }
}

@Composable
private fun PieceTile(p: MyPieces.Piece, modifier: Modifier, onClick: () -> Unit) {
    val img by rememberPieceImage(p, p.images.front.ifBlank { p.gazeImage }, 420)
    Column(modifier.padding(5.dp).clip(RoundedCornerShape(12.dp)).background(StyleBible.VoidBlack).border(1.dp, Gold.copy(alpha = .3f), RoundedCornerShape(12.dp))
        .clickable(onClick = onClick).semantics(mergeDescendants = true) { contentDescription = "${p.title}, ${p.kind}" }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
            img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } ?: Text(GLYPH[p.planets.firstOrNull() ?: ""] ?: "✦", color = Gold, fontSize = 40.sp) }
        WholeWords(p.title, color = Ink, size = 13f, font = ArtTitleFont, align = TextAlign.Center)
        Text(p.kind + if (p.planets.isNotEmpty()) " · " + p.planets.joinToString(" ") { GLYPH[it] ?: it } else "", color = Dim, fontSize = 11.sp, maxLines = 1)
    }
}

/** "Piece for this hour": the hour's planet (the app's planetary hours) and the Moon (waxing shows talismans, waning amulets). */
@Composable
private fun HourCard(all: List<MyPieces.Piece>, open: (MyPieces.Piece) -> Unit) {
    val sky by produceState<Triple<net.magnum.core.PlanetaryHour, Boolean, String>?>(null) {
        value = withContext(Dispatchers.Default) { runCatching { val now = ZonedDateTime.now(Settings.current.zone); val e = AstroEngine(); val m = e.moon(now)
            Triple(e.currentHour(now), m.waxing, m.phaseName) }.getOrNull() } }
    val s = sky ?: return
    val (hour, waxing, phase) = s
    val list = MyPieces.forHour(all, hour.ruler, waxing)
    val anyOfPlanet = all.filter { hour.ruler in it.planets }
    Section("Piece for this hour", PLANET_COLOR[hour.ruler]?.legibleOnPanel() ?: Gold) {
        Text("Hour of ${hour.ruler} ${GLYPH[hour.ruler] ?: ""} until ${hour.end.format(TIME)} · Moon ${if (waxing) "waxing" else "waning"} ($phase)", color = Ink, fontSize = 14.sp)
        Text("Your rotation rule: a waxing Moon shows talismans, a waning Moon shows amulets, of the hour's planet.",
            color = Dim, fontSize = 12.sp)
        Button({ WorkshopState.tool.value = "hourwall" }, Modifier.padding(vertical = 4.dp)) { Text("Let it be my wallpaper, hour by hour") }
        val pick = list.ifEmpty { anyOfPlanet }
        if (list.isEmpty()) Text(if (anyOfPlanet.isEmpty()) "None of your pieces belongs to ${hour.ruler} yet." else "No ${if (waxing) "talisman" else "amulet"} of ${hour.ruler}; other pieces of the planet:",
            color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        if (pick.isNotEmpty()) Row(Modifier.fillMaxWidth()) { pick.take(3).forEach { p -> PieceTile(p, Modifier.weight(1f)) { open(p) } }; repeat(3 - pick.take(3).size) { Spacer(Modifier.weight(1f)) } }
    }
}

/** A picture to pinch-zoom up to 8 ×, double-tap to reset. */
@Composable
private fun ZoomImage(img: ImageBitmap?, key: Any, modifier: Modifier, desc: String, onTap: () -> Unit = {}) {
    var scale by remember(key) { mutableFloatStateOf(1f) }; var off by remember(key) { mutableStateOf(Offset.Zero) }
    val st = rememberTransformableState { z, pan, _ -> scale = (scale * z).coerceIn(1f, 8f); off = if (scale <= 1f) Offset.Zero else off + pan }
    Box(modifier.clip(RoundedCornerShape(4.dp)).transformable(st).pointerInput(key) { detectTapGestures(onTap = { onTap() }, onDoubleTap = { scale = 1f; off = Offset.Zero }) }, contentAlignment = Alignment.Center) {
        img?.let { Image(it, desc, Modifier.fillMaxSize().graphicsLayer(scaleX = scale, scaleY = scale, translationX = off.x, translationY = off.y), contentScale = ContentScale.Fit) }
            ?: Text("Loading…", color = Dim, fontSize = 12.sp)
    }
}

/** The wallpaper a piece makes: its own wallpaper image filling the screen, else its gazing image or front centred on black. */
private fun wallpaperFor(ctx: android.content.Context, p: MyPieces.Piece): Bitmap? {
    val dm = ctx.resources.displayMetrics; val W = dm.widthPixels; val H = dm.heightPixels
    val out = Bitmap.createBitmap(W, H, Bitmap.Config.ARGB_8888); val c = android.graphics.Canvas(out); c.drawColor(android.graphics.Color.BLACK)
    val paint = android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)
    val wp = MyPieces.bitmap(ctx, p, p.images.wallpaper, maxOf(W, H))
    if (wp != null) { val s = maxOf(W.toFloat() / wp.width, H.toFloat() / wp.height); val dw = wp.width * s; val dh = wp.height * s
        c.drawBitmap(wp, null, android.graphics.RectF((W - dw) / 2, (H - dh) / 2, (W + dw) / 2, (H + dh) / 2), paint); return out }
    val src = MyPieces.bitmap(ctx, p, p.gazeImage, maxOf(W, H)) ?: return null
    val s = minOf(W * .8f / src.width, H * .6f / src.height); val dw = src.width * s; val dh = src.height * s
    c.drawBitmap(src, null, android.graphics.RectF((W - dw) / 2, (H - dh) / 2, (W + dw) / 2, (H + dh) / 2), paint)
    return out
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PiecePage(p: MyPieces.Piece, onGaze: (GazeSpec) -> Unit, onDeleted: () -> Unit, back: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val front by rememberPieceImage(p, p.images.front.ifBlank { p.gazeImage }, 4096)
    val backImg by rememberPieceImage(p, p.images.back, 4096)
    var flipped by remember(p.id) { mutableStateOf(false) }
    val still = reducedMotion()
    val rot by animateFloatAsState(if (flipped) 180f else 0f, if (still) snap<Float>() else tween<Float>(600), label = "flip")
    fun large(rel: String) = SacredView.show(SeeItem("mine:${p.id}", p.title, p.kind.replaceFirstChar { it.uppercase() }, credit = p.claim, load = { c -> MyPieces.bitmap(c, p, rel, 4096) },
        sections = listOf(SeeSection("The piece", listOf("Purpose" to p.purpose, "Planets" to p.planets.joinToString(", "), "Statement" to p.statement, "Election" to p.election).filter { it.second.isNotBlank() }.map { SeeFact(it.first, it.second, "") })) +
            MyPieces.SECTIONS.mapNotNull { (k, h) -> p.sections[k]?.let { SeeSection(h, listOf(SeeFact("", it, ""))) } } + (if (p.sources.isEmpty()) emptyList() else listOf(SeeSection("Sources", p.sources.map { SeeFact("", it, "") })))))
    var wall by remember { mutableStateOf<Bitmap?>(null) }
    var askDelete by remember { mutableStateOf(false) }
    val density = LocalDensity.current.density
    val showingRel = if (rot > 90f && p.images.back.isNotBlank()) p.images.back else p.images.front.ifBlank { p.gazeImage }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { TopBar(p.title, listOf(p.kind.replaceFirstChar { it.uppercase() }, p.purpose, p.planets.joinToString(" ") { "${GLYPH[it] ?: ""} $it" }).filter { it.isNotBlank() }.joinToString(" · "), Gold, back) }
        item { Box(Modifier.fillMaxWidth().height(400.dp).padding(8.dp).background(StyleBible.VoidBlack, RoundedCornerShape(8.dp))
                .graphicsLayer { rotationY = rot; cameraDistance = 14f * density }) {
            if (rot <= 90f) ZoomImage(front, "f", Modifier.fillMaxSize(), p.title + ", front") { large(p.images.front.ifBlank { p.gazeImage }) }
            else Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) { ZoomImage(backImg, "b", Modifier.fillMaxSize(), p.title + ", back") { large(p.images.back) } } } }
        item { Text("Tap to open it large, light it and read about it.", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 11.sp) }
        item { FlowRow(Modifier.padding(horizontal = 10.dp)) {
            if (p.images.back.isNotBlank()) OutlinedButton({ flipped = !flipped }, Modifier.padding(3.dp)) { Text(if (flipped) "Show front" else "Turn over") }
            Button({ large(showingRel) }, Modifier.padding(3.dp)) { Text("Open large, with light") }
            Button({ scope.launch { val b = withContext(Dispatchers.IO) { MyPieces.bitmap(ctx, p, p.gazeImage, 2048) }
                if (b != null) onGaze(GazeSpec(b, p.title, p.statement, p.binding)) else toast(ctx, "This piece has no picture to gaze at.") } }, Modifier.padding(3.dp)) { Text("Gaze") }
            OutlinedButton({ scope.launch { wall = withContext(Dispatchers.IO) { runCatching { wallpaperFor(ctx, p) }.getOrNull() }; if (wall == null) toast(ctx, "No picture for a wallpaper.") } }, Modifier.padding(3.dp)) { Text("Set as wallpaper") }
            OutlinedButton({ scope.launch(Dispatchers.IO) { MyPieces.exportCopy(ctx, p, showingRel)?.let { (f, mime) -> FigureTools.share(ctx, f, mime, p.title) } ?: toast(ctx, "No picture to share.") } }, Modifier.padding(3.dp)) { Text("Share") }
            OutlinedButton({ scope.launch(Dispatchers.IO) { val r = MyPieces.exportCopy(ctx, p, showingRel)?.let { (f, mime) -> PlateExport.toDownloads(ctx, f, mime) }
                toast(ctx, r?.let { "Saved to $it" } ?: "Saving needs Android 10 or later; use Share instead.") } }, Modifier.padding(3.dp)) { Text("Save image") }
            if (p.origin == MyPieces.Origin.IMPORTED) TextButton({ askDelete = true }, Modifier.padding(3.dp)) { Text("Delete", color = Warn) }
        } }
        item { Section("The piece", Gold) { SelectionContainer { Column {
            if (p.statement.isNotBlank()) KV("Statement", p.statement)
            if (p.binding.isNotBlank()) KV("Binding", p.binding)
            if (p.sigilLetters.isNotBlank()) KV("Sigil letters", p.sigilLetters)
            KV("Kind", p.kind); if (p.planets.isNotEmpty()) KV("Planets", p.planets.joinToString(", "))
            KV("Kind of claim", p.claim)
            Text(if (p.origin == MyPieces.Origin.BUILT_IN) "Built into this copy of the app from your private folder." else "Added on this phone.", color = Dim, fontSize = 12.sp)
        } } } }
        MyPieces.SECTIONS.forEach { (k, h) -> p.sections[k]?.let { t -> item { Section(h, Gold) { SelectionContainer { Text(t, color = Ink, fontSize = 14.sp, lineHeight = 20.sp) } } } } }
        if (p.sources.isNotEmpty()) item { Section("Sources", Gold) { SelectionContainer { Column { p.sources.forEach { Text("· $it", color = Ink, fontSize = 13.sp) } } } } }
        if (p.election.isNotBlank()) item { Section("Election", Gold) { SelectionContainer { Text(p.election, color = Ink, fontSize = 14.sp) } } }
        if (p.sections.isEmpty() && p.statement.isBlank()) item { EmptyLine("No key page text for this piece yet (see proj/MY_TALISMANS_FORMAT.md for the sections).") }
        item { Spacer(Modifier.height(24.dp)) }
    }
    wall?.let { bmp -> WallpaperDialog(bmp) { wall = null } }
    if (askDelete) AlertDialog(onDismissRequest = { askDelete = false },
        confirmButton = { TextButton({ askDelete = false; if (MyPieces.delete(p)) onDeleted() else toast(ctx, "Could not delete it.") }) { Text("Delete", color = Warn) } },
        dismissButton = { TextButton({ askDelete = false }) { Text("Keep it") } },
        title = { Text("Delete \"${p.title}\"?") }, text = { Text("This removes the piece and its copied pictures from the app. The files you imported from stay where they were.") })
}

/** Preview, then home and/or lock, then confirm. */
@Composable
private fun WallpaperDialog(bmp: Bitmap, close: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    val img = remember(bmp) { bmp.asImageBitmap() }
    var which by remember { mutableIntStateOf(WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK) }
    var busy by remember { mutableStateOf(false) }
    AlertDialog(onDismissRequest = close, title = { Text("Set as wallpaper") },
        text = { Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Image(img, "Wallpaper preview", Modifier.height(300.dp).aspectRatio(bmp.width.toFloat() / bmp.height).border(1.dp, Gold.copy(alpha = .5f)), contentScale = ContentScale.Fit)
            Row(Modifier.padding(top = 8.dp)) {
                listOf("Home" to WallpaperManager.FLAG_SYSTEM, "Lock" to WallpaperManager.FLAG_LOCK, "Both" to (WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK)).forEach { (l, f) ->
                    FilterChip(which == f, { which = f }, { Text(l) }, Modifier.padding(2.dp)) } } } },
        confirmButton = { TextButton({ busy = true; scope.launch { val ok = withContext(Dispatchers.IO) { runCatching { WallpaperManager.getInstance(ctx).setBitmap(bmp, null, true, which) }.isSuccess }
            toast(ctx, if (ok) "Wallpaper set" else "The phone did not accept the wallpaper."); close() } }, enabled = !busy) { Text("Confirm") } },
        dismissButton = { TextButton(close) { Text("Cancel") } })
}

// ---------------- gazing mode ----------------

/** The charging methods the owner chose (quiz 4), each described neutrally. Modern practice (Spare and later chaos magic) unless noted. */
val CHARGING_METHODS = listOf(
    "Gazing to stillness" to "Look at the figure softly, without straining, until thought quiets and the figure is all that is held. Blink when you need to. Stop when attention settles or the timer ends.",
    "Breath" to "Slow, even breathing while gazing; some count four in, a light pause, four out. Breathe normally if counting distracts.",
    "Mantra or the statement aloud" to "Say the statement with its binding, or a short mantra, aloud or under the breath until the words run without effort; then fall silent and gaze.",
    "The death posture" to "Austin Osman Spare's term: a brief full effort of body and attention, then complete release and stillness while the figure is held in mind. " +
        "Caution: do not strain, and do not hold the breath to faintness. Skip it if you have heart, blood-pressure or seizure concerns.",
    "Forgetting" to "After charging, put the figure out of sight and let the statement drop from mind; practitioners advise not dwelling on it. A review date in your journal keeps the goal without dwelling.",
    "Burning or deleting after charging" to "Burn a paper figure safely (a fireproof dish, nothing nearby that catches, never unattended) or delete the image. The bench keeps nothing unless you save it.",
    "Ritual consecration" to "Charge it inside your usual rite: opening and banishing, the planet's invocation, the statement with its binding, and the licence to depart where spirits are named. A piece's page carries your own consecration text.",
    "At the planetary hour" to "Charge it in the hour of the planet its purpose belongs to. The hour now is shown at the top of gazing mode; Find an hour gives the next ones.",
)

private enum class AfterPhase { OFF, GAZE, LIGHT }

/** A slow, smooth 0..1..0 wave of [periodS] seconds (never faster than 0.2 Hz: the shortest period offered is 6 s). */
@Composable
private fun slowPulse(periodS: Int): Float {
    val t = rememberInfiniteTransition(label = "pulse")
    val v by t.animateFloat(0f, 1f, infiniteRepeatable(tween(periodS.coerceAtLeast(5) * 500, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "pulse")
    return v
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GazingMode(g: GazeSpec, close: () -> Unit) {
    val ctx = LocalContext.current; val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    val reduce = reducedMotion()
    val img = remember(g.bmp) { g.bmp.asImageBitmap() }
    var halo by rememberSaveable { mutableStateOf(false) }
    var pulse by rememberSaveable { mutableStateOf(false) }
    var period by rememberSaveable { mutableIntStateOf(8) }
    var fix by rememberSaveable { mutableStateOf(false) }
    var words by rememberSaveable { mutableStateOf(false) }
    var controls by remember { mutableStateOf(false) }
    var hint by remember { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(4500); hint = false }
    var methods by remember { mutableStateOf(false) }
    var timerMin by rememberSaveable { mutableIntStateOf(5) }
    var left by remember { mutableIntStateOf(-1) }             // seconds left on the session timer; -1 = not running
    var after by remember { mutableStateOf(AfterPhase.OFF) }
    var gazeS by rememberSaveable { mutableIntStateOf(30) }
    var afterLeft by remember { mutableIntStateOf(0) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }; var ttsReady by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { val t = TextToSpeech(ctx) { ttsReady = it == TextToSpeech.SUCCESS }; tts = t; onDispose { t.stop(); t.shutdown() } }
    val hour by produceState<net.magnum.core.PlanetaryHour?>(null) { value = withContext(Dispatchers.Default) { runCatching { AstroEngine().currentHour(ZonedDateTime.now(Settings.current.zone)) }.getOrNull() } }
    LaunchedEffect(left > 0) { while (left > 0) { delay(1000); left-- } }
    LaunchedEffect(after) {
        if (after == AfterPhase.GAZE) { afterLeft = gazeS; while (afterLeft > 0) { delay(1000); afterLeft-- }; after = AfterPhase.LIGHT }
        else if (after == AfterPhase.LIGHT) { afterLeft = 30; while (afterLeft > 0) { delay(1000); afterLeft-- }; after = AfterPhase.OFF } }
    val v = if (pulse) slowPulse(period) else 1f
    val light by animateFloatAsState(if (after == AfterPhase.LIGHT) 1f else 0f, tween(1500), label = "light")   // a slow fade, never a flash
    val accent = Gold
    val spoken = listOf(g.statement, g.binding).filter { it.isNotBlank() }.joinToString(" ")
    val taps = remember { MutableInteractionSource() }
    val ground = remember(g.bmp) { runCatching { Color(g.bmp.getPixel(0, 0)) }.getOrDefault(Color.Black) }   // the picture's own ground, so no square shows round it
    Box(Modifier.fillMaxSize().background(ground).clickable(taps, null) { controls = !controls }) {
        BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            val side = minOf(maxWidth, maxHeight) * .92f
            if (halo) Canvas(Modifier.size(side * 1.5f)) { drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = .30f * (.75f + .25f * v)), Color.Transparent)), size.minDimension / 2) }
            Image(img, g.title, Modifier.size(side).graphicsLayer { alpha = if (pulse) .8f + .2f * v else 1f; val s = if (pulse) .985f + .03f * v else 1f; scaleX = s; scaleY = s }, contentScale = ContentScale.Fit)
            if (fix) Box(Modifier.size(7.dp).background(Color(0xFFE34234), CircleShape))
        }
        if (hint && !controls) Text("Still. Tap for the timer, words and other tools; this line fades.", Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(24.dp), color = Color(0xFF6F6A62), fontSize = 14.sp, textAlign = TextAlign.Center)
        if (light > 0f) Box(Modifier.fillMaxSize().background(Color(0xFFE9E6DF).copy(alpha = light)))
        Column(Modifier.align(Alignment.TopCenter).statusBarsPadding().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val dim = if (after == AfterPhase.LIGHT) Color(0xFF555555) else Color(0xFF8A8580)
            if (left >= 0) Text(if (left == 0) "Time" else "%d:%02d".format(left / 60, left % 60), color = dim, fontSize = 16.sp)
            if (after == AfterPhase.GAZE) Text("Gaze at the centre · $afterLeft s", color = dim, fontSize = 13.sp)
            if (after == AfterPhase.LIGHT) Text("Look at the light field · $afterLeft s", color = dim, fontSize = 13.sp)
        }
        if (words && spoken.isNotBlank()) Text(spoken, Modifier.align(Alignment.BottomCenter).padding(bottom = if (controls) 300.dp else 40.dp, start = 24.dp, end = 24.dp),
            color = Color(0xFFBFB6A0), fontSize = 16.sp, textAlign = TextAlign.Center)
        if (controls) Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().heightIn(max = 280.dp).background(Color(0xCC0B0A10)).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(g.title, Modifier.weight(1f), color = accent, fontFamily = TitleFont, fontSize = 14.sp, maxLines = 1)
                hour?.let { Text("Hour of ${it.ruler} until ${it.end.format(TIME)}", color = Dim, fontSize = 12.sp) }
                TextButton(close) { Text("Close", color = accent) } }
            FlowRow {
                FilterChip(halo, { halo = !halo }, { Text("Soft halo") }, Modifier.padding(2.dp))
                FilterChip(pulse, { pulse = !pulse }, { Text("Slow pulse") }, Modifier.padding(2.dp))
                FilterChip(fix, { fix = !fix }, { Text("Centre point") }, Modifier.padding(2.dp))
                if (spoken.isNotBlank()) FilterChip(words, { words = !words }, { Text("Show statement") }, Modifier.padding(2.dp))
                if (spoken.isNotBlank() && ttsReady) FilterChip(false, { tts?.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "gaze") }, { Text("Speak it") }, Modifier.padding(2.dp))
                FilterChip(false, { methods = true }, { Text("Charging methods") }, Modifier.padding(2.dp))
            }
            if (pulse) Row(verticalAlignment = Alignment.CenterVertically) { Text("One breath of the pulse:", color = Dim, fontSize = 12.sp)
                listOf(6, 8, 10, 12).forEach { s -> FilterChip(period == s, { period = s }, { Text("$s s") }, Modifier.padding(2.dp)) } }
            if (reduce) Text("Your phone asks for reduced motion, so the pulse starts off; switch it on here if you want it.", color = Dim, fontSize = 11.sp)
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Timer:", color = Dim, fontSize = 12.sp)
                listOf(1, 3, 5, 10, 15, 20).forEach { m -> FilterChip(timerMin == m && left >= 0, { timerMin = m; left = m * 60 }, { Text("$m min") }, Modifier.padding(2.dp)) }
                if (left >= 0) TextButton({ left = -1 }) { Text("Stop", color = accent) } }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Afterimage:", color = Dim, fontSize = 12.sp)
                listOf(30, 45, 60).forEach { s -> FilterChip(gazeS == s, { gazeS = s }, { Text("$s s") }, Modifier.padding(2.dp)) }
                TextButton({ after = if (after == AfterPhase.OFF) AfterPhase.GAZE else AfterPhase.OFF; if (after == AfterPhase.GAZE) controls = false }) {
                    Text(if (after == AfterPhase.OFF) "Begin" else "Stop", color = accent) } }
            Text("Afterimage: gaze at the centre point for the time chosen, then the screen fades to a plain light field for 30 s to watch the afterimage. Tap anywhere to hide or show these controls.",
                color = Dim, fontSize = 11.sp)
        }
    }
    if (methods) AlertDialog(onDismissRequest = { methods = false }, confirmButton = { TextButton({ methods = false }) { Text("Close") } },
        title = { Text("Charging methods you chose") },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) {
            Text("Described neutrally, as modern practice (Spare and later chaos magic) unless the text says otherwise.", fontSize = 12.sp, color = Dim)
            CHARGING_METHODS.forEach { (t, d) -> Text(t, Modifier.padding(top = 8.dp), fontFamily = TitleFont, fontSize = 14.sp); Text(d, fontSize = 13.sp) } } })
}

// ---------------- statement sigil bench ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun <T> ChipRow(title: String, options: List<T>, chosen: T, label: (T) -> String, pick: (T) -> Unit) {
    Text(title, Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp)
    FlowRow { options.forEach { o -> FilterChip(o == chosen, { pick(o) }, { Text(label(o), fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
}

@Composable
private fun FigureCanvas(prims: List<SigilFigure.Prim>, modifier: Modifier) {
    Canvas(modifier) { drawIntoCanvas { SigilFigure.paint(it.nativeCanvas, size.minDimension, prims) } }
}

/** The bench on its own (the Grimoire's Statement sigil tile opens it). */
@Composable
fun SigilBenchScreen(back: () -> Unit) {
    var gaze by remember { mutableStateOf<GazeSpec?>(null) }
    StatementSigilBench({ gaze = it }, { }, back)
    gaze?.let { g -> androidx.compose.ui.window.Dialog({ gaze = null }, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) { GazingMode(g) { gaze = null } } }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun StatementSigilBench(onGaze: (GazeSpec) -> Unit, onSaved: () -> Unit, back: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var statement by rememberSaveable { mutableStateOf("") }
    var binding by rememberSaveable { mutableStateOf(SigilBench.DEFAULT_BINDING) }
    var rule by rememberSaveable { mutableStateOf(SigilBench.Rule.VOWELS_AND_REPEATS) }
    var planet by rememberSaveable { mutableStateOf("Jupiter") }
    var numerals by rememberSaveable { mutableStateOf(SigilFigure.Numerals.WESTERN) }
    var line by rememberSaveable { mutableStateOf(SigilFigure.Line.FINE) }
    var term by rememberSaveable { mutableStateOf(SigilFigure.Terminal.CIRCLE_BAR) }
    var enc by rememberSaveable { mutableStateOf(SigilFigure.Enclosure.CIRCLE) }
    var colour by rememberSaveable { mutableStateOf(SigilFigure.Colourway.GOLD) }
    var guides by rememberSaveable { mutableStateOf(false) }
    var hebrew by rememberSaveable { mutableStateOf(listOf<String>()) }
    var chosen by rememberSaveable { mutableStateOf(SigilFigure.Method.GRID) }
    var saving by remember { mutableStateOf(false) }
    var replay by remember { mutableIntStateOf(0) }
    val still = reducedMotion()
    val pen = remember { androidx.compose.animation.core.Animatable(1f) }
    val squares = remember { runCatching { CoreDb.get(ctx).kameaRows() }.getOrDefault(emptyList()) }
    val full = SigilBench.withBinding(statement, binding)
    val flagged = SigilBench.targetsAnother(statement)
    val selfWords = SigilBench.selfBindingWords(statement)
    val letters = full?.let { SigilBench.reduce(it, rule) } ?: ""
    val square = squares.firstOrNull { it.first == planet }?.let { runCatching { SigilFigure.Square(it.first, Kamea.parse(it.second), it.third) }.getOrNull() }
    val style = SigilFigure.Style(line, term, enc, colour, planet, guides)
    val figures = remember(full, letters, rule, square, numerals, hebrew, style) {
        if (full == null || flagged) emptyList() else SigilFigure.Method.values().mapNotNull { m ->
            SigilFigure.plan(m, letters, full, square, numerals, hebrew, rule == SigilBench.Rule.VOWELS_AND_REPEATS)?.let { pl -> Triple(m, pl, SigilFigure.build(pl, style, full)) } } }
    val sel = figures.firstOrNull { it.first == chosen } ?: figures.firstOrNull()
    // the pen draws the chosen figure once, then it holds still
    LaunchedEffect(letters, sel?.first, replay, still) { if (still || sel == null) pen.snapTo(1f) else { pen.snapTo(0f); pen.animateTo(1f, tween(4200, easing = androidx.compose.animation.core.LinearEasing)) } }
    fun hold() { sel?.let { (_, _, prims) -> scope.launch { val b = withContext(Dispatchers.Default) { SigilFigure.bitmap(prims, 2048) }; onGaze(GazeSpec(b, "Statement sigil", statement.trim(), binding.trim())) } } }
    fun name() = "sigil_" + letters.take(12).ifBlank { "figure" } + "_" + (sel?.first?.name?.lowercase() ?: "")

    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { TopBar("Statement sigil bench", "Modern method (Spare and later chaos magic) · not a historical seal", Gold, back) }
        item { Section("Statement and binding", Gold) {
            OutlinedTextField(statement, { statement = it }, Modifier.fillMaxWidth().semantics { contentDescription = "Statement" }, label = { Text("It is my will to… / I am… / I have…") })
            net.magnum.core.Intent.check(statement).forEach { n -> Text((if (n.ok) "✓ " else "◦ ") + n.text, fontSize = 12.sp, color = if (n.ok) Color(0xFF9FD8A0) else Color(0xFFE0C08A)) }
            OutlinedTextField(binding, { binding = it }, Modifier.fillMaxWidth().padding(top = 6.dp), label = { Text("Binding (added to every statement)") })
            if (binding.isBlank()) { Text("A binding is needed before the bench goes on.", color = Warn, fontSize = 13.sp)
                TextButton({ binding = SigilBench.DEFAULT_BINDING }) { Text("Restore: ${SigilBench.DEFAULT_BINDING}") } }
            Text("Statements here are first person: what you want for yourself.", color = Dim, fontSize = 12.sp)
        } }
        if (selfWords.isNotEmpty() && !flagged) item { Section("A vow or self-binding", Gold) {
            Text("This statement binds you (${selfWords.joinToString(", ") { "\u201C$it\u201D" }}). Your failsafes, if you want them; the bench goes on either way:", color = Ink, fontSize = 13.sp)
            FlowRow { SigilBench.failsafes(java.time.LocalDate.now().plusMonths(3)).forEach { f ->
                OutlinedButton({ statement = statement.trimEnd().trimEnd('.') + ", " + f }, Modifier.padding(2.dp)) { Text("+ $f", fontSize = 12.sp) } } }
            Text("A review date can be edited in the text.", color = Dim, fontSize = 11.sp) } }
        if (flagged) { item { Section("A flagged working", Warn) {
            Text(RiteFlags.WARNING, color = Ink, fontSize = 13.sp)
            Text("This statement seems to name harm to, or control of, another person, so the bench does not draw it. Say what you want for yourself, or for a harm with no one named.",
                color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) } }; item { Spacer(Modifier.height(24.dp)) }; return@LazyColumn }
        if (full == null) { item { EmptyLine(if (statement.isBlank()) "Write a statement to begin." else "Add a binding to go on.") }; return@LazyColumn }
        item { Section("Letter reduction", Gold) {
            ChipRow("Rule", SigilBench.Rule.values().toList(), rule, { it.label }) { rule = it }
            Text(rule.plain, color = Dim, fontSize = 12.sp)
            SelectionContainer { Column { SigilBench.steps(full, rule).forEachIndexed { i, s -> Text("${i + 1}. ${s.label}", Modifier.padding(top = 4.dp), color = Gold, fontSize = 12.sp); Text(s.text.ifBlank { "(none)" }, color = Ink, fontSize = 14.sp) } } }
            KV("Letters for the figure", letters.ifBlank { "none" })
            if (letters.length > 20) { val short = SigilBench.reduce(full, SigilBench.Rule.VOWELS_AND_REPEATS)   /* a long line of letters crosses itself into a knot: say so, and offer the short rule */
                Text("${letters.length} letters is a long path: the figure will cross itself many times and read as a dense knot. Striking repeated letters as well leaves ${short.length} ($short), which draws as a clear figure.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 13.sp, lineHeight = 19.sp)
                if (rule != SigilBench.Rule.VOWELS_AND_REPEATS) OutlinedButton({ rule = SigilBench.Rule.VOWELS_AND_REPEATS }, Modifier.padding(top = 4.dp)) { Text("Use the ${short.length} letters") } }
        } }
        item { Section("How it is drawn", Gold) {
            ChipRow("Line", SigilFigure.Line.values().toList(), line, { it.label }) { line = it }
            ChipRow("Ends", SigilFigure.Terminal.values().toList(), term, { it.label }) { term = it }
            ChipRow("Enclosure", SigilFigure.Enclosure.values().toList(), enc, { it.label }) { enc = it }
            ChipRow("Colour", SigilFigure.Colourway.values().toList(), colour, { it.label }) { colour = it }
            ChipRow("Kamea", CHALDEAN, planet, { "${GLYPH[it] ?: ""} $it" }) { planet = it }
            ChipRow("Letters to numbers (kamea)", SigilFigure.Numerals.values().toList(), numerals, { it.label }) { numerals = it }
            Row(verticalAlignment = Alignment.CenterVertically) { Switch(guides, { guides = it }); Text("  Show the grid, square or ring behind the line", color = Ink, fontSize = 13.sp) }
        } }
        item { Folio("Rose Cross (needs your own Hebrew spelling)", Gold, key = "bench-rose", summary = if (hebrew.isEmpty()) "Not spelled" else hebrew.joinToString(" ")) {
            Text("The app has the Golden Dawn rose of 22 petals from Zalewski, but no sourced way to spell an English statement in Hebrew, so it does not guess one. " +
                "Spell a name or word yourself, letter by letter, and the Rose Cross figure is drawn with the others.", color = Dim, fontSize = 12.sp)
            Text(if (hebrew.isEmpty()) "Tap the letters in order." else hebrew.joinToString(" ") { l -> "${Kamea.HEBREW.first { it.name == l }.glyph} $l" }, color = Ink, fontSize = 14.sp)
            FlowRow { Kamea.HEBREW.forEach { L -> OutlinedButton({ hebrew = hebrew + L.name }, Modifier.padding(2.dp), contentPadding = PaddingValues(6.dp)) { Text("${L.glyph} ${L.name}", fontSize = 12.sp) } } }
            if (hebrew.isNotEmpty()) Row { TextButton({ hebrew = hebrew.dropLast(1) }) { Text("Undo") }; TextButton({ hebrew = emptyList() }) { Text("Clear") } }
            val en = remember(letters) { net.magnum.core.RoseCross.latin(letters) }
            if (en.path.size >= 2) { OutlinedButton({ hebrew = en.path }, Modifier.padding(top = 4.dp)) { Text("Place the kept letters by Echols' rose of English letters") }
                Text("Ritual, pp. 169-172, prints the rose with English letters on its petals. Your kept letters fall: " + en.placed.joinToString("; ") + "." + (if (en.twoPetals.isNotEmpty()) " Printed on two petals each, the first taken here: " + en.twoPetals.joinToString("; ") + ". Undo and tap the other petal to change one." else "") + (if (en.left.isNotEmpty()) " Not on the rose, left out: " + en.left.joinToString(", ") + "." else ""), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        } }
        item { Text("THE FIGURES, SIDE BY SIDE", Modifier.padding(start = 16.dp, top = 12.dp), color = Gold, fontFamily = TitleFont, fontSize = 12.sp, letterSpacing = 2.sp) }
        item { FlowRow(Modifier.padding(horizontal = 8.dp)) { figures.forEach { (m, _, prims) ->
            Column(Modifier.padding(4.dp).width(108.dp).border(if (sel?.first == m) 2.dp else 1.dp, Gold.copy(alpha = if (sel?.first == m) 1f else .3f), RoundedCornerShape(6.dp))
                .clickable { chosen = m }.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                FigureCanvas(prims, Modifier.size(98.dp)); Text(m.label, color = Ink, fontSize = 10.sp, textAlign = TextAlign.Center, maxLines = 2) } } } }
        if (letters.isBlank()) item { EmptyLine("This rule keeps no letters for this statement.") }
        sel?.let { (m, pl, prims) -> item { Section(m.label, Gold) {
            val done = pen.value >= 1f
            Box(Modifier.fillMaxWidth().aspectRatio(1f).clickable(enabled = done, onClickLabel = "Hold it still, full screen") { hold() }, contentAlignment = Alignment.Center) { FigureCanvas(if (done) prims else SigilFigure.partial(prims, pen.value), Modifier.fillMaxSize()) }
            Text(if (done) "Complete. It holds still now: tap it to fill the screen with the sigil alone." else "Drawing…", color = if (done) Gold else Dim, fontSize = 14.sp)
            Row { Button({ hold() }, Modifier.padding(2.dp), enabled = done) { Text("Hold it still, full screen") }; OutlinedButton({ replay++ }, Modifier.padding(2.dp)) { Text("Draw it again") } }
            Text(pl.note, color = Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            SigilBench.chant(letters, full.orEmpty()).takeIf { it.length > 3 }?.let { KV("The same sigil as a chant", it); KV("About the chant", "Your books turn the kept letters into sounds by adding a few vowels (Liber Azag pdf 38; Monograms of Thought pdf 34). Here the vowels are your statement's own, in order, which is the app's rule. Change them to what feels right.") }
            if (m == SigilFigure.Method.KAMEA) KV("Numbers traced", pl.glyphs.ifBlank { "none" })
            FlowRow {
                OutlinedButton({ scope.launch(Dispatchers.IO) { FigureTools.share(ctx, FigureTools.png(ctx, SigilFigure.bitmap(prims), name()), "image/png", "Sigil") } }, Modifier.padding(2.dp)) { Text("Share PNG") }
                OutlinedButton({ scope.launch(Dispatchers.IO) { val f = File(File(ctx.cacheDir, "figure_exports").apply { mkdirs() }, name() + ".svg"); f.writeText(SigilFigure.svg(prims, "Statement sigil: ${m.label}"))
                    FigureTools.share(ctx, f, "image/svg+xml", "Sigil") } }, Modifier.padding(2.dp)) { Text("Share SVG") }
                OutlinedButton({ scope.launch(Dispatchers.IO) { val r = PlateExport.toDownloads(ctx, FigureTools.png(ctx, SigilFigure.bitmap(prims), name()), "image/png")
                    toast(ctx, r?.let { "Saved to $it" } ?: "Saving needs Android 10 or later; use Share instead.") } }, Modifier.padding(2.dp)) { Text("Save PNG") }
                OutlinedButton({ saving = true }, Modifier.padding(2.dp)) { Text("Save to my pieces") }
            } } } }
        if (sel != null) SigilRiteItems(planet, { planet = it }, statement.trim(), binding.trim()) { hold() }
        item { Spacer(Modifier.height(24.dp)) }
    }
    if (saving) sel?.let { (m, pl, prims) ->
        var title by remember { mutableStateOf(statement.trim().let { t -> if (t.length <= 80) t else t.take(80).substringBeforeLast(' ') }) }   /* the whole statement where it fits, never cut inside a word */; var purpose by remember { mutableStateOf("Statement sigils") }
        AlertDialog(onDismissRequest = { saving = false }, title = { Text("Save to my pieces") },
            text = { Column { OutlinedTextField(title, { title = it }, label = { Text("Title") }); OutlinedTextField(purpose, { purpose = it }, label = { Text("Purpose group") }) } },
            confirmButton = { TextButton({ saving = false; scope.launch { val ok = withContext(Dispatchers.IO) { runCatching {
                MyPieces.saveGenerated(ctx, SigilFigure.bitmap(prims), MyPieces.blank("statement sigil").copy(title = title.ifBlank { "Statement sigil" }, purpose = purpose.ifBlank { "Statement sigils" },
                    planets = if (m == SigilFigure.Method.KAMEA) listOf(planet) else emptyList(), statement = statement.trim(), binding = binding.trim(), sigilLetters = letters,
                    sections = mapOf("contents" to "${m.label}. ${pl.note} Reduction: ${rule.label}.")))
                }.isSuccess }; toast(ctx, if (ok) "Saved to My talismans" else "Could not save it."); if (ok) onSaved() } }) { Text("Save") } },
            dismissButton = { TextButton({ saving = false }) { Text("Cancel") } })
    }
}

// ---------------- import ----------------

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImportForm(uris: List<Uri>, cancel: () -> Unit, done: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var title by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf("talisman") }
    var purpose by rememberSaveable { mutableStateOf("") }
    var planets by rememberSaveable { mutableStateOf(listOf<String>()) }
    var statement by rememberSaveable { mutableStateOf("") }
    var binding by rememberSaveable { mutableStateOf(SigilBench.DEFAULT_BINDING) }
    var letters by rememberSaveable { mutableStateOf("") }
    val notes = MyPieces.SECTIONS.associate { (k, _) -> k to rememberSaveable(k) { mutableStateOf("") } }
    var election by rememberSaveable { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { TopBar("Add a piece", "${uris.size} file${if (uris.size == 1) "" else "s"} chosen · copied into the app, kept on this phone", Gold, cancel) }
        item { Text("In the order chosen: the first picture is the front, the second the back, the rest extra pictures. A PDF's pages become pictures (up to 12).",
            Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp) }
        item { Section("The piece", Gold) {
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Title") })
            ChipRow("Kind", MyPieces.KINDS, kind, { it }) { kind = it }
            OutlinedTextField(purpose, { purpose = it }, Modifier.fillMaxWidth(), label = { Text("Purpose group (e.g. Protection, Wealth, Learning)") })
            Text("Planets", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp)
            FlowRow { CHALDEAN.forEach { p -> FilterChip(p in planets, { planets = if (p in planets) planets - p else planets + p }, { Text("${GLYPH[p] ?: ""} $p") }, Modifier.padding(2.dp)) } }
            OutlinedTextField(statement, { statement = it }, Modifier.fillMaxWidth(), label = { Text("Statement (optional)") })
            OutlinedTextField(binding, { binding = it }, Modifier.fillMaxWidth(), label = { Text("Binding") })
            OutlinedTextField(letters, { letters = it }, Modifier.fillMaxWidth(), label = { Text("Sigil letters (optional)") })
        } }
        item { Folio("Key page text (optional)", Gold, key = "import-notes") {
            MyPieces.SECTIONS.forEach { (k, h) -> val st = notes.getValue(k); OutlinedTextField(st.value, { st.value = it }, Modifier.fillMaxWidth().padding(top = 4.dp), label = { Text(h) }) }
            OutlinedTextField(election, { election = it }, Modifier.fillMaxWidth().padding(top = 4.dp), label = { Text("Election notes") })
        } }
        item { Row(Modifier.padding(12.dp)) {
            Button({ busy = true; scope.launch { val ok = withContext(Dispatchers.IO) { runCatching { MyPieces.import(ctx, uris, MyPieces.blank(kind).copy(title = title.ifBlank { "Untitled piece" },
                purpose = purpose.ifBlank { "Other" }, planets = planets, statement = statement.trim(), binding = binding.trim(), sigilLetters = letters.trim(),
                sections = notes.mapValues { it.value.value.trim() }.filterValues { it.isNotEmpty() }, election = election.trim())) }.isSuccess }
                busy = false; toast(ctx, if (ok) "Added to My talismans" else "Could not copy the files."); if (ok) done() } }, enabled = !busy) { Text(if (busy) "Copying…" else "Add it") }
            TextButton(cancel) { Text("Cancel") } } }
    }
}
