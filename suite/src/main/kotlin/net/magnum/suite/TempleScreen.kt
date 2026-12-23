package net.magnum.suite

import net.magnum.ui.FilterChip
import android.view.WindowManager
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import net.magnum.core.WorkingTemple
import net.magnum.core.WorkingTemple.Dir
import net.magnum.ui.*
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The working temple: a rite performed with the hands. You stand in the middle, turn to the four quarters, light the candles, trace the stars in flame with a
 * finger, and hold the screen for one breath to vibrate a Name. The order comes from [WorkingTemple]; rooms and tools are painted when a pack brings them
 * (room__hermetic-east, tool__play-candle-lit), and drawn here until then.
 */
private val TEMPLES = listOf("hermetic" to "Hermetic order", "solomon" to "Solomon’s tower", "kemet" to "Kemet", "hekate" to "Hekate’s crossroads", "abramelin" to "Abramelin’s house", "enochian" to "Dee’s study", "vault" to "Vault of the adepts", "garden" to "Forest garden", "home" to "Your own room", "saturn" to "Saturn", "jupiter" to "Jupiter", "mars" to "Mars", "sun" to "Sun", "venus" to "Venus", "mercury" to "Mercury", "moon" to "Moon")

@Composable
fun TempleScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val sp = remember { ctx.getSharedPreferences("temple", 0) }
    var rite by rememberSaveable { mutableStateOf("") }; var room by rememberSaveable { mutableStateOf(sp.getString("room", "hermetic") ?: "hermetic") }
    val r = WorkingTemple.RITES.firstOrNull { it.key == rite }
    if (r != null) { TempleStage(r, room) { done -> if (done) sp.edit().putInt("done_${r.key}", sp.getInt("done_${r.key}", 0) + 1).putString("last_${r.key}", java.time.LocalDate.now().toString()).apply(); rite = "" }; return }
    val ix = paintedIndex()
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("The working temple", "Perform a rite with your own hands", Gold, back)
        LazyColumn(state = rememberKeptListState()) {
            item { Text("Where you stand", Modifier.padding(start = 18.dp, top = 10.dp), color = Soft, fontSize = 14.sp) }
            item { LazyRow(contentPadding = PaddingValues(horizontal = 14.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { items(TEMPLES, key = { it.first }) { (k, n) -> val have = remember(ix, k) { FlowArt.find(ix, "room__$k-east") != null }
                FilterChip(room == k, { room = k; sp.edit().putString("room", k).apply() }, { Text(if (have) "$n ✦" else n, fontSize = 15.sp) }) } } }
            if (ix == null || TEMPLES.none { FlowArt.find(ix, "room__${it.first}-east") != null }) item { Text("The rooms are drawn simply for now. Your painted temples from Flow will stand here when their pack is in.", Modifier.padding(horizontal = 18.dp, vertical = 6.dp), color = Dim, fontSize = 13.sp) }
            items(WorkingTemple.RITES, key = { it.key }) { x -> val n = sp.getInt("done_${x.key}", 0)
                Section(x.name) { Text(x.about + ".", color = Ink, fontSize = 16.sp, lineHeight = 22.sp); Text(x.source, color = Dim, fontSize = 13.sp)
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) { Button({ rite = x.key }) { Text("Begin", fontSize = 16.sp) }; if (n > 0) Text("Performed $n ${if (n == 1) "time" else "times"}, last ${sp.getString("last_${x.key}", "")}", Modifier.padding(start = 14.dp), color = Soft, fontSize = 13.sp) } } }
        }
    }
}

@Composable
private fun TempleStage(rite: WorkingTemple.Rite, room: String, leave: (Boolean) -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val haptic = LocalHapticFeedback.current; val still = reducedMotion()
    var at by rememberSaveable { mutableIntStateOf(0) }; var dir by rememberSaveable { mutableIntStateOf(0) }   // dir counts quarters turned to the right, without wrapping
    val pan = remember { Animatable(dir.toFloat()) }; var lit by rememberSaveable { mutableStateOf(false) }; var smoke by rememberSaveable { mutableStateOf(false) }
    val stars = remember { mutableStateMapOf<Dir, WorkingTemple.TraceMark>() }; var line by rememberSaveable { mutableIntStateOf(0) }; var ask by remember { mutableStateOf(false) }
    val act = rite.acts.getOrNull(at); val facing = Dir.entries[Math.floorMod(dir, 4)]
    fun next() { haptic.performHapticFeedback(HapticFeedbackType.LongPress); at++ }
    fun turnTo(n: Int) { dir = n; scope.launch { if (still) pan.snapTo(n.toFloat()) else pan.animateTo(n.toFloat(), tween(700, easing = FastOutSlowInEasing)) } }
    LaunchedEffect(at, dir) { val a = act; if (a is WorkingTemple.Turn && facing == a.to) { if (a.to == Dir.EAST && at > 5) line = 4 else if (at > 5) line = maxOf(line, a.to.ordinal); kotlinx.coroutines.delay(if (still) 200 else 800); if (rite.acts.getOrNull(at) === a) at++ } }
    val view = LocalView.current; DisposableEffect(Unit) { val w = (view.context as? android.app.Activity)?.window; w?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); onDispose { w?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } }
    androidx.activity.compose.BackHandler { if (act == null) leave(true) else ask = true }
    val beat by if (still) remember { mutableFloatStateOf(.5f) } else rememberInfiniteTransition(label = "flame").animateFloat(0f, 1f, infiniteRepeatable(tween(1900, easing = LinearEasing)), label = "beat")
    var wpx by remember { mutableIntStateOf(1) }
    Box(Modifier.fillMaxSize().background(Color.Black).clipToBounds().onSizeChanged { wpx = it.width.coerceAtLeast(1) }
        .pointerInput(act is WorkingTemple.Turn || act == null) { if (act is WorkingTemple.Turn || act == null) detectHorizontalDragGestures(onDragEnd = { turnTo(pan.value.roundToInt()) }, onDragCancel = { turnTo(pan.value.roundToInt()) }) { _, dx -> scope.launch { pan.snapTo((pan.value - dx / wpx).coerceIn(dir - 1f, dir + 1f)) } } }) {
        // ---- the room, turning ----
        val base = floor(pan.value).toInt(); for (n in base..base + 1) { val d = Dir.entries[Math.floorMod(n, 4)]
            Box(Modifier.fillMaxSize().offset { IntOffset(((n - pan.value) * wpx).roundToInt(), 0) }) { Wall(room, d, lit); stars[d]?.let { m -> Canvas(Modifier.fillMaxWidth().fillMaxHeight(.62f).align(Alignment.TopCenter)) { star(m.path, m.path.size, Color(m.colour), beat, .72f) } }
                if (line > 0 && (line == 4 || d.ordinal <= line)) Canvas(Modifier.fillMaxSize()) { val y = size.height * .33f; drawLine(Color.White.copy(alpha = .28f), Offset(0f, y), Offset(size.width, y), 14f); drawLine(Color.White.copy(alpha = .8f), Offset(0f, y), Offset(size.width, y), 3f) } } }
        // ---- altar ----
        Altar(Modifier.align(Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(.36f), lit, smoke, beat, (act as? WorkingTemple.Use)?.thing) { thing ->
            if (thing == "bell") scope.launch { runCatching { strikeBell(528.0, .7) } }
            if ((act as? WorkingTemple.Use)?.thing == thing) { when (thing) { "candle" -> { lit = !lit; if (!lit) smoke = false }; "censer" -> smoke = true }; next() } }
        // ---- the act ----
        when (act) {
            is WorkingTemple.Trace -> key(at) { TraceStar(act, beat, still) { stars[facing] = WorkingTemple.TraceMark(act.path, act.colour); next() } }
            is WorkingTemple.Vibrate -> key(at) { Vibrate(act.word) { next() } }
            is WorkingTemple.Body -> key(at) { BodyTouch(act) { next() } }
            is WorkingTemple.See -> key(at) { SeeVision(act) { next() } }
            else -> Unit
        }
        // ---- words ----
        Column(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = .85f), Color.Transparent))).statusBarsPadding().padding(horizontal = 18.dp, vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) { TextButton({ if (act == null) leave(true) else ask = true }) { Text("Leave") }; Text("${facing.label} · ${facing.element}", Modifier.weight(1f), color = Gold, fontSize = 17.sp, fontFamily = TitleFont, textAlign = TextAlign.Center); Text(if (act == null) "" else "${at + 1}/${rite.acts.size}", Modifier.width(64.dp), color = Soft, fontSize = 13.sp, textAlign = TextAlign.End) }
            Text(act?.say ?: "It is done. Stand quietly a moment, eat a little bread, and write down what you noticed.", color = Color.White, fontSize = 18.sp, lineHeight = 25.sp, textAlign = TextAlign.Center) }
        if (act is WorkingTemple.Turn && facing != act.to) Button({ turnTo(dir + 1) }, Modifier.align(Alignment.CenterEnd).padding(end = 14.dp)) { Text("Turn right ›", fontSize = 16.sp) }
        if (act == null) Button({ leave(true) }, Modifier.align(Alignment.Center)) { Text("Leave the temple", fontSize = 17.sp) }
        if (ask) AlertDialog({ ask = false }, { TextButton({ ask = false; at = maxOf(at, rite.acts.size - 1) }) { Text("Close the rite") } }, dismissButton = { Row { TextButton({ leave(false) }) { Text("Just leave") }; TextButton({ ask = false }) { Text("Go on") } } }, title = { Text("Leave now?") }, text = { Text("The rite is open. It is better to close it: put out the candles and thank what you called.") })
    }
}

/** One wall: the painted room when a pack holds it, else a plain drawn temple in the quarter's colours. */
@Composable
private fun Wall(room: String, d: Dir, lit: Boolean) { val p = FlowArt.find(paintedIndex(), "room__$room-${d.label.lowercase()}")
    val img = p?.let { rememberArtImage(it.path, 2048, 2048).value }
    if (img != null) { Image(img, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop); if (!lit) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = .45f))); return }
    val (a, b) = when (d) { Dir.EAST -> Color(0xFF8A6A12) to Color(0xFF43245F); Dir.SOUTH -> Color(0xFF8C1F12) to Color(0xFF1C3A1B); Dir.WEST -> Color(0xFF123F86) to Color(0xFF7A3E0C); Dir.NORTH -> Color(0xFF1E3B1C) to Color(0xFF14100B) }
    Canvas(Modifier.fillMaxSize()) { val w = size.width; val h = size.height; val fl = h * .62f; val k = if (lit) 1f else .45f
        drawRect(Brush.verticalGradient(listOf(Color(0xFF05060D), b.copy(alpha = .9f * k), a.copy(alpha = .95f * k)), 0f, fl), size = Size(w, fl))
        drawRect(Brush.radialGradient(listOf(a.copy(alpha = .75f * k), Color.Transparent), Offset(w / 2, fl * .8f), w * .8f), size = Size(w, fl))
        var s = d.ordinal * 7919 + 17; repeat(70) { s = (s * 1103515245 + 12345) and 0x7fffffff; val x = (s % 1000) / 1000f * w; s = (s * 1103515245 + 12345) and 0x7fffffff; val y = (s % 1000) / 1000f * fl * .5f; drawCircle(Color.White.copy(alpha = .15f + (s % 50) / 100f), 1.2f + (s % 3), Offset(x, y)) }
        // floor of black and white squares running to the horizon
        val vp = Offset(w / 2, fl - h * .16f)
        fun px(i: Float, y: Float): Float = vp.x + (i * w * .2f) * (y - vp.y) / (h - vp.y)
        var y0 = fl; var row = 0
        while (y0 < h) { val y1 = minOf(h, y0 + (y0 - vp.y) * .16f + 4f); for (i in -14..13) { val q = Path().apply { moveTo(px(i.toFloat(), y0), y0); lineTo(px(i + 1f, y0), y0); lineTo(px(i + 1f, y1), y1); lineTo(px(i.toFloat(), y1), y1); close() }; drawPath(q, if (Math.floorMod(i + row, 2) == 0) Color(0xFFCFC6AE).copy(alpha = .5f * k) else Color(0xFF0C0B0A)) }; y0 = y1; row++ }
        // two pillars at the edges
        for ((x, c) in listOf(w * .06f to Color(0xFF101014), w * .94f to Color(0xFFE9E3D2))) { drawRect(Brush.horizontalGradient(listOf(c.copy(alpha = .5f), c, c.copy(alpha = .4f)), x - w * .05f, x + w * .05f), Offset(x - w * .05f, h * .1f), Size(w * .1f, fl - h * .06f)); drawRect(Gold.copy(alpha = .7f * k), Offset(x - w * .065f, h * .09f), Size(w * .13f, h * .015f)); drawRect(Gold.copy(alpha = .7f * k), Offset(x - w * .065f, fl + h * .03f), Size(w * .13f, h * .015f)) } } }

@Composable
private fun Altar(modifier: Modifier, lit: Boolean, smoke: Boolean, beat: Float, wanted: String?, use: (String) -> Unit) { Box(modifier) {
    Canvas(Modifier.fillMaxSize()) { val w = size.width; val h = size.height; val t = Path().apply { moveTo(w * .1f, h * .42f); lineTo(w * .9f, h * .42f); lineTo(w, h * .72f); lineTo(0f, h * .72f); close() }
        drawPath(t, Brush.verticalGradient(listOf(Color(0xFF2A1A10), Color(0xFF120B07)), h * .4f, h * .72f)); drawPath(t, Gold.copy(alpha = .6f), style = Stroke(3f)); drawRect(Color(0xFF0B0705), Offset(0f, h * .72f), Size(w, h * .28f)); if (lit) drawRect(Brush.radialGradient(listOf(Color(0x66FFC46B), Color.Transparent), Offset(w / 2, h * .4f), w * .55f)) }
    Row(Modifier.fillMaxWidth().fillMaxHeight(.72f).padding(horizontal = 16.dp).align(Alignment.TopCenter), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        Thing("candle", if (lit) "candle-lit" else "candle-unlit", "candle", 84.dp, wanted == "candle", beat, flame = lit, onUse = use); Thing("censer", if (smoke) "censer-lit" else "censer-cold", "censer", 78.dp, wanted == "censer", beat, smoke = smoke, onUse = use)
        if (wanted?.startsWith("weapon-") == true) Thing(wanted, when (wanted.substringAfter('-')) { "Fire" -> "wand-fire"; "Air" -> "wand-almond"; "Water" -> "cup-empty"; else -> "pentacle-earth" }, "chalice", 88.dp, true, beat, onUse = use)
        if (wanted == "sigil") Thing("sigil", "black-silk", "talisman_disc", 84.dp, true, beat, onUse = use)
        Thing("bell", "bell", "bell", 70.dp, wanted == "bell", beat, onUse = use); Thing("candle", if (lit) "candle-lit" else "candle-unlit", "candle", 84.dp, wanted == "candle", beat, flame = lit, onUse = use) } } }

@Composable
private fun Thing(thing: String, flow: String, piece: String, size: Dp, wanted: Boolean, beat: Float, flame: Boolean = false, smoke: Boolean = false, onUse: (String) -> Unit) {
    val p = FlowArt.find(paintedIndex(), "tool__play-$flow") ?: when (flow) { "candle-lit" -> FlowArt.find(paintedIndex(), "tool__play-candle-unlit"); "censer-lit" -> FlowArt.find(paintedIndex(), "tool__play-censer-cold"); else -> null }; val img by rememberArtImage(p?.path ?: "pieces/$piece.webp", 256, 256)
    Box(Modifier.size(size).clip(RoundedCornerShape(12.dp)).clickable { onUse(thing) }.semantics { contentDescription = thing }, contentAlignment = Alignment.Center) {
        if (wanted) Canvas(Modifier.fillMaxSize()) { drawCircle(Brush.radialGradient(listOf(Gold.copy(alpha = .55f), Color.Transparent)), this.size.minDimension * (.46f + .06f * sin(beat * 6.283f))) }
        img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Fit, colorFilter = if ((thing == "candle" && !flame && p == null)) ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(.25f) }) else null) } ?: Text(thing, color = Gold, fontSize = 13.sp)
        if (flame) Canvas(Modifier.fillMaxSize()) { drawCircle(Brush.radialGradient(listOf(Color(0xCCFFD98A), Color(0x33FF9A3C), Color.Transparent), Offset(this.size.width / 2, this.size.height * .2f), this.size.width * (.42f + .03f * sin(beat * 12.56f))), center = Offset(this.size.width / 2, this.size.height * .2f), radius = this.size.width * .5f) }
        if (smoke) Canvas(Modifier.fillMaxSize()) { for (i in 0..5) { val t = (beat + i / 6f) % 1f; drawCircle(Color.White.copy(alpha = .22f * (1 - t)), 6f + 22f * t, Offset(this.size.width / 2 + 14f * sin((t + i) * 5f), this.size.height * (.4f - .5f * t))) } } } }

/** A star along [path] with [done] corners reached: flame drawn as three strokes of light. */
private fun DrawScope.star(path: List<String>, done: Int, c: Color, beat: Float, scale: Float, finger: Offset? = null) { val side = minOf(size.width, size.height) * scale; val o = Offset((size.width - side) / 2, (size.height - side) / 2); val tr = WorkingTemple.Tracer(path)
    fun pt(i: Int): Offset = tr.at(i).let { Offset(o.x + it.first * side, o.y + it.second * side) }
    val seg = (1 until done).map { pt(it - 1) to pt(it) } + (if (finger != null && done in 1 until path.size) listOf(pt(done - 1) to finger) else emptyList())
    for ((w, a) in listOf(34f to .16f, 18f to .34f, 7f to .95f)) { val col = if (w < 10f) lerp(c, Color.White, .65f) else c.copy(alpha = a * (.85f + .15f * sin(beat * 12.56f))); seg.forEach { (p, q) -> drawLine(col, p, q, w, StrokeCap.Round) } } }

@Composable
private fun TraceStar(act: WorkingTemple.Trace, beat: Float, still: Boolean, done: () -> Unit) {
    val tr = remember { WorkingTemple.Tracer(act.path) }; var n by remember { mutableIntStateOf(0) }; var finger by remember { mutableStateOf<Offset?>(null) }; val haptic = LocalHapticFeedback.current
    Canvas(Modifier.fillMaxWidth().fillMaxHeight(.72f).semantics { contentDescription = "Star to trace"; onClick("Trace it for me") { done(); true } }.pointerInput(Unit) { awaitEachGesture {
        val side = minOf(size.width, size.height) * .82f; val ox = (size.width - side) / 2; val oy = (size.height - side) / 2
        fun feed(p: Offset) { finger = p; if (tr.feed((p.x - ox) / side, (p.y - oy) / side)) { n = tr.done; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove); if (tr.finished) done() } }
        val d = awaitFirstDown(); feed(d.position); while (true) { val e = awaitPointerEvent(); val c = e.changes.first(); if (!c.pressed) break; c.consume(); feed(c.position) }; finger = null; tr.lift(); n = tr.done } }) {
        val side = minOf(size.width, size.height) * .82f; val o = Offset((size.width - side) / 2, (size.height - side) / 2)
        fun pt(i: Int): Offset = tr.at(i).let { Offset(o.x + it.first * side, o.y + it.second * side) }
        for (i in 1 until act.path.size) drawLine(Color.White.copy(alpha = .13f), pt(i - 1), pt(i), 5f, StrokeCap.Round)
        star(act.path, n, Color(act.colour), beat, .82f, finger)
        if (n < act.path.size) { val t = pt(n); drawCircle(Color(act.colour).copy(alpha = .35f), 46f + (if (still) 0f else 10f * sin(beat * 6.283f)), t); drawCircle(Color.White, 14f, t)
            if (n > 0) { val s = pt(n - 1); val k = if (still) .5f else beat; drawCircle(Color.White.copy(alpha = .8f), 8f, Offset(s.x + (t.x - s.x) * k, s.y + (t.y - s.y) * k)) } } }
}

@Composable
private fun BoxScope.Vibrate(word: String, done: () -> Unit) { val fill = remember { Animatable(0f) }; val scope = rememberCoroutineScope()
    Column(Modifier.align(Alignment.Center).padding(bottom = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(250.dp).semantics { contentDescription = "Hold to vibrate $word"; onClick("Count this breath") { done(); true } }.pointerInput(Unit) { awaitEachGesture { awaitFirstDown(); val j = scope.launch { fill.animateTo(1f, tween(((1f - fill.value) * 6000).toInt().coerceAtLeast(1), easing = LinearEasing)); done() }
            waitForUpOrCancellation(); if (fill.value < 1f) { j.cancel(); scope.launch { fill.animateTo(0f, tween(900)) } } } }, contentAlignment = Alignment.Center) {
            Canvas(Modifier.fillMaxSize()) { val v = fill.value; for (i in 1..5) { val k = (v * 5 - i + 1).coerceIn(0f, 1f); drawCircle(Gold.copy(alpha = .3f * k), size.minDimension * (.18f + .075f * i) , style = Stroke(6f)) }; drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE9B0).copy(alpha = .25f + .6f * v), Color.Transparent)), size.minDimension * (.2f + .3f * v)); drawArc(Gold, -90f, 360f * v, false, style = Stroke(10f, cap = StrokeCap.Round), topLeft = Offset(8f, 8f), size = Size(size.width - 16f, size.height - 16f)) }
            Text(word, color = Color.White, fontSize = 27.sp, lineHeight = 34.sp, fontFamily = TitleFont, textAlign = TextAlign.Center) }
        Text("Hold for the whole breath", color = Color.White.copy(alpha = .8f), fontSize = 15.sp) } }

@Composable
private fun BoxScope.BodyTouch(act: WorkingTemple.Body, done: () -> Unit) { var n by remember { mutableIntStateOf(0) }; val haptic = LocalHapticFeedback.current
    Box(Modifier.align(Alignment.TopCenter).padding(top = 170.dp).fillMaxWidth(.8f).fillMaxHeight(.52f).semantics { contentDescription = "Figure for the cross"; onClick("Say the next word") { n++; if (n >= act.places.size) done(); true } }.pointerInput(Unit) { awaitEachGesture { val p = awaitFirstDown().position; val (_, x, y) = act.places.getOrNull(n) ?: return@awaitEachGesture
        if (kotlin.math.hypot(p.x / size.width - x, p.y / size.height - y) < .16f) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); n++; if (n >= act.places.size) done() } } }) {
        Canvas(Modifier.fillMaxSize()) { val w = size.width; val h = size.height; val g = Color(0xFFBFD4FF)
            val b = Path().apply { moveTo(w * .5f, h * .24f); cubicTo(w * .74f, h * .24f, w * .74f, h * .36f, w * .72f, h * .6f); lineTo(w * .78f, h); lineTo(w * .22f, h); lineTo(w * .28f, h * .6f); cubicTo(w * .26f, h * .36f, w * .26f, h * .24f, w * .5f, h * .24f); close() }
            drawPath(b, Brush.verticalGradient(listOf(g.copy(alpha = .34f), g.copy(alpha = .05f)))); drawCircle(g.copy(alpha = .4f), w * .1f, Offset(w * .5f, h * .15f))
            fun at(i: Int): Offset = act.places[i].let { Offset(it.second * w, it.third * h) }
            if (n >= 1) drawLine(Color.White, Offset(w * .5f, 0f), at(0), 9f); if (n >= 2) drawLine(Color.White, Offset(w * .5f, 0f), Offset(w * .5f, h), 9f); if (n >= 4) drawLine(Color.White, Offset(0f, at(2).y), Offset(w, at(2).y), 9f)
            for (i in 0 until n) drawCircle(Brush.radialGradient(listOf(Color.White, Color.Transparent), at(i), 50f), 50f, at(i)); if (n < act.places.size) { drawCircle(Gold.copy(alpha = .4f), 52f, at(n)); drawCircle(Gold, 18f, at(n)) } }
        Text(if (n < act.places.size) "Touch the ${act.places[n].first}: ${act.words[n]}" else "", Modifier.align(Alignment.BottomCenter).background(Color.Black.copy(alpha = .55f), RoundedCornerShape(10.dp)).padding(10.dp), color = Color.White, fontSize = 20.sp, textAlign = TextAlign.Center) } }

@Composable
private fun BoxScope.SeeVision(act: WorkingTemple.See, done: () -> Unit) { val ix = paintedIndex(); val v = Visions.V(act.vision, "", "", ""); val p = remember(ix, act.vision) { Visions.picture(ix, v) }
    Column(Modifier.align(Alignment.Center).fillMaxWidth().padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        if (p != null) { val img by rememberArtImage(p.path, 1080, 1080); Box(Modifier.fillMaxWidth().heightIn(max = 430.dp).aspectRatio(if (p.h > 0) (p.w.toFloat() / p.h).coerceIn(.6f, 1.8f) else 1f).clip(RoundedCornerShape(18.dp))) { img?.let { Image(it, p.caption, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } } }
        else Canvas(Modifier.size(220.dp)) { drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .8f), Gold.copy(alpha = .3f), Color.Transparent))) }
        VisionLine(act.vision); Text(act.words, Modifier.padding(vertical = 10.dp), color = Gold, fontSize = 23.sp, lineHeight = 30.sp, fontFamily = TitleFont, textAlign = TextAlign.Center); Button(done) { Text("I see it", fontSize = 16.sp) } } }
