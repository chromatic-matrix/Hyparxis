package net.magnum.ui

import android.content.Context
import android.graphics.Matrix
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import kotlinx.coroutines.delay
import org.json.JSONArray
import java.io.File

/**
 * Pictures and films made from the Flow commission list (tools/flow). A pack brings them; each has the file name of its job, for example
 * spirit__01-bael or loop__candle, so a screen only has to name the job it wants. Nothing is drawn while no pack holds it.
 */
object FlowArt {
    const val MOVING = "flow_moving"
    fun key(name: String): String = name.replace('-', '_')
    /** The picture of job [name], or the first whose name starts with it at a word boundary ("spirit__01" finds spirit__01-bael). */
    fun find(index: PaintedIndex?, name: String): PaintedPicture? { val k = key(name); val m = index?.pictures ?: return null
        return m[k] ?: m.entries.filter { it.key.startsWith(k + "_") }.minByOrNull { it.key }?.value }
    fun film(ctx: Context, name: String): File? = Packs.file(ctx, "film/$name.mp4") ?: Packs.file(ctx, "film/$name.webm")
    /** Every film on the phone, by name. */
    fun films(ctx: Context): List<File> = File(Packs.root(ctx), "film").listFiles { f -> f.extension in setOf("mp4", "webm") }?.sortedBy { it.name } ?: emptyList()
    /** loop__black-mirror -> "Black mirror". */
    fun title(f: File): String = f.nameWithoutExtension.substringAfter("__").replace('-', ' ').replace('_', ' ').replaceFirstChar { it.uppercase() }
    fun moving(ctx: Context): Boolean = ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE).getBoolean(MOVING, true)
    fun setMoving(ctx: Context, on: Boolean) { ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE).edit().putBoolean(MOVING, on).apply(); Packs.generation.intValue++ }
    /** The scale that makes a [vw] x [vh] film cover a [w] x [h] view: x and y factors for a TextureView, which stretches by itself. */
    fun cover(vw: Int, vh: Int, w: Int, h: Int): Pair<Float, Float> { if (vw <= 0 || vh <= 0 || w <= 0 || h <= 0) return 1f to 1f
        val s = maxOf(w.toFloat() / vw, h.toFloat() / vh); return (vw * s / w) to (vh * s / h) }
}

/** The picture of a Flow job, if a pack brought it; tap to see it large. Returns whether anything is shown. */
@Composable
fun FlowPicture(name: String, modifier: Modifier = Modifier, height: Dp = 230.dp): Boolean {
    val p = FlowArt.find(paintedIndex(), name) ?: return false
    val h = with(LocalDensity.current) { height.roundToPx() }
    val img by rememberArtImage(p.path, h * 2, h)
    Box(modifier.fillMaxWidth().height(height).padding(horizontal = 12.dp, vertical = 6.dp).clip(RoundedCornerShape(12.dp)).background(StyleBible.VoidBlack)
        .clickable { SacredView.show(p) }.semantics { role = Role.Button; contentDescription = p.caption }, contentAlignment = Alignment.Center) {
        img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = if (p.w > p.h) ContentScale.Crop else ContentScale.Fit) } }
    return true
}

/** Plays a film from a pack without sound, filling its box. It stops while the app is in the background. [onEnd] is called once when a film that does not loop is over (or cannot be played). */
@Composable
fun FilmView(file: File, modifier: Modifier = Modifier, loop: Boolean = true, onEnd: () -> Unit = {}) {
    val end by rememberUpdatedState(onEnd); val owner = LocalLifecycleOwner.current
    val player = remember(file.path) { arrayOfNulls<MediaPlayer>(1) }; val done = remember(file.path) { booleanArrayOf(false) }
    fun finish() { if (!done[0]) { done[0] = true; end() } }
    DisposableEffect(file.path, owner) {
        val o = LifecycleEventObserver { _, e -> runCatching { when (e) { Lifecycle.Event.ON_PAUSE -> player[0]?.pause(); Lifecycle.Event.ON_RESUME -> player[0]?.start(); else -> Unit } } }
        owner.lifecycle.addObserver(o); onDispose { owner.lifecycle.removeObserver(o); runCatching { player[0]?.release() }; player[0] = null } }
    key(file.path) { AndroidView(modifier = modifier, factory = { c -> TextureView(c).apply { isOpaque = false
        fun fit(mp: MediaPlayer) { val (sx, sy) = FlowArt.cover(mp.videoWidth, mp.videoHeight, width, height); setTransform(Matrix().apply { setScale(sx, sy, width / 2f, height / 2f) }) }
        surfaceTextureListener = object : TextureView.SurfaceTextureListener {
            override fun onSurfaceTextureAvailable(st: SurfaceTexture, w: Int, h: Int) { runCatching {
                player[0] = MediaPlayer().apply { setSurface(Surface(st)); setDataSource(file.path); isLooping = loop; setVolume(0f, 0f)
                    setOnPreparedListener { fit(it); it.start() }; setOnCompletionListener { if (!loop) finish() }; setOnErrorListener { _, _, _ -> finish(); true }; prepareAsync() } }.onFailure { finish() } }
            override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, w: Int, h: Int) { player[0]?.let { runCatching { fit(it) } } }
            override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean { runCatching { player[0]?.release() }; player[0] = null; return true }
            override fun onSurfaceTextureUpdated(st: SurfaceTexture) {} } } }) }
}

private const val HOW = "Films and pictures come in packs. Make them in Google Flow from the master prompt, put them in your Drive folder “Hyparxis Flow in”, and the finished pack is added under Settings, Expansion packs."

/** Living pictures: every film on the phone, played full screen for as long as you choose. */
@Composable
fun LivingPicturesScreen(accent: Color = Gold, onBack: () -> Unit) {
    val ctx = LocalContext.current; val gen = Packs.generation.intValue; val films = remember(gen) { FlowArt.films(ctx) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }; var minutes by rememberSaveable { mutableIntStateOf(5) }; var moving by remember(gen) { mutableStateOf(FlowArt.moving(ctx)) }
    val f = films.firstOrNull { it.name == open }
    if (f != null) { FilmSitting(f, minutes) { open = null }; return }
    LazyColumn(state = rememberKeptListState()) {
        item { TopBar("Living pictures", "Flames, water, smoke and halls to gaze into", accent, onBack) }
        item { Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Moving backgrounds behind the tabs", Modifier.weight(1f), color = Ink, fontSize = 16.sp); Switch(moving, { moving = it; FlowArt.setMoving(ctx, it) }) } }
        if (films.isEmpty()) item { Section("No films yet", accent) { Text(HOW, color = Ink, fontSize = 16.sp, lineHeight = 22.sp) } }
        else item { Column(Modifier.padding(horizontal = 16.dp)) { Text("Close by itself after", color = Soft, fontSize = 14.sp)
            Row { listOf(1, 3, 5, 10, 20, 0).forEach { m -> FilterChip(minutes == m, { minutes = m }, { Text(if (m == 0) "Never" else "$m min") }, Modifier.padding(end = 6.dp)) } } } }
        items(films.sortedBy { !it.name.startsWith("loop__") }) { x -> Row(Modifier.fillMaxWidth().clickable { open = x.name }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(FlowArt.title(x), color = Ink, fontSize = 18.sp); Text(if (x.name.startsWith("loop__")) "Repeats without a seam" else "Plays once", color = Dim, fontSize = 13.sp) }
            Text("Open", color = accent, fontSize = 16.sp) } }
        item { Spacer(Modifier.height(40.dp)) } }
}

@Composable
private fun FilmSitting(f: File, minutes: Int, close: () -> Unit) {
    val view = LocalView.current; var bar by remember { mutableStateOf(true) }
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    LaunchedEffect(f.path, minutes) { if (minutes > 0) { delay(minutes * 60_000L); close() } }
    LaunchedEffect(bar) { if (bar) { delay(4000); bar = false } }
    androidx.activity.compose.BackHandler { close() }
    Box(Modifier.fillMaxSize().background(Color.Black).clickable(remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, null) { bar = true }) {
        FilmView(f, Modifier.fillMaxSize(), f.name.startsWith("loop__"))
        if (bar) Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().background(Color(0x99000000)).statusBarsPadding().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(FlowArt.title(f), Modifier.weight(1f).padding(start = 8.dp), color = Color.White, fontSize = 17.sp); TextButton(close) { Text("Close") } } }
}

/** One palace of the visual memory palaces (assets/visual_palaces.json, made by tools/flow/gen_palaces.py from the same text the pictures are painted from). */
data class VisualPalace(val key: String, val title: String, val tradition: String, val plan: String, val places: List<String>)
object VisualPalaces {
    @Volatile private var all: List<VisualPalace>? = null
    fun load(ctx: Context): List<VisualPalace> = all ?: runCatching { val a = JSONArray(ctx.assets.open("visual_palaces.json").bufferedReader().use { it.readText() })
        List(a.length()) { a.getJSONObject(it).let { o -> val p = o.getJSONArray("places"); VisualPalace(o.getString("key"), o.getString("title"), o.optString("tradition"), o.getString("plan"), List(p.length()) { i -> p.getString(i) }) } } }.getOrDefault(emptyList()).also { if (it.isNotEmpty()) all = it }
    private fun sp(ctx: Context) = ctx.getSharedPreferences("visual_palaces", Context.MODE_PRIVATE)
    fun kept(ctx: Context, palace: String, place: Int): String = sp(ctx).getString("$palace/$place", "") ?: ""
    fun keep(ctx: Context, palace: String, place: Int, t: String) = sp(ctx).edit().putString("$palace/$place", t).apply()
}

/** The visual memory palaces: gate, hall and five fixed places; you set one thing to remember at each place and then walk it from memory. */
@Composable
fun VisualPalacesScreen(accent: Color = Gold, onBack: () -> Unit) {
    val ctx = LocalContext.current; val all = remember { VisualPalaces.load(ctx) }
    var at by rememberSaveable { mutableStateOf<String?>(null) }; val p = all.firstOrNull { it.key == at }
    if (p != null) { PalaceWalk(p, accent) { at = null }; return }
    LazyColumn(state = rememberKeptListState()) {
        item { TopBar("Visual memory palaces", "${all.size} places to walk, each with five fixed landmarks", accent, onBack) }
        item { Text("Choose a palace. Give each of its five landmarks one thing you want to remember, picture the two together, then walk it from memory.", Modifier.padding(16.dp, 6.dp), color = Soft, fontSize = 15.sp, lineHeight = 21.sp) }
        items(all) { x -> Column(Modifier.fillMaxWidth().clickable { at = x.key }.padding(vertical = 4.dp)) {
            FlowPicture("palace__${x.key}-hall", height = 170.dp)
            Text(x.title, Modifier.padding(horizontal = 16.dp), color = Ink, fontSize = 19.sp, fontFamily = TitleFont)
            val n = (1..5).count { VisualPalaces.kept(ctx, x.key, it).isNotBlank() }
            Text(if (n == 0) "Empty" else "$n of 5 places filled", Modifier.padding(horizontal = 16.dp).padding(bottom = 8.dp), color = Dim, fontSize = 14.sp) } }
        item { Spacer(Modifier.height(40.dp)) } }
}

@Composable
private fun PalaceWalk(p: VisualPalace, accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current; var step by rememberSaveable(p.key) { mutableIntStateOf(0) }     // 0 the gate, 1 the hall, 2..6 the places
    var film by remember(p.key) { mutableStateOf(false) }; var recall by rememberSaveable(p.key) { mutableStateOf(false) }; var shown by remember(step) { mutableStateOf(false) }
    val enter = remember(p.key, Packs.generation.intValue) { FlowArt.film(ctx, "film__enter-${p.key}") }
    androidx.activity.compose.BackHandler { if (step > 0) step-- else onBack() }
    if (film && enter != null) { Box(Modifier.fillMaxSize().background(Color.Black).clickable { film = false; step = 1 }) { FilmView(enter, Modifier.fillMaxSize(), false) { film = false; step = 1 } }; return }
    LazyColumn {
        item { TopBar(p.title, when (step) { 0 -> "At the gate"; 1 -> "The hall"; else -> "Place ${step - 1} of 5" }, accent, onBack) }
        when (step) {
            0 -> { item { FlowPicture("palace__${p.key}-gate", height = 420.dp) }
                item { Text(p.plan.replaceFirstChar { it.uppercase() } + ".", Modifier.padding(16.dp), color = Ink, fontSize = 17.sp, lineHeight = 24.sp) }
                item { Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) { Text("Walk from memory: what you placed stays hidden until you tap", Modifier.weight(1f), color = Soft, fontSize = 15.sp); Switch(recall, { recall = it }) } }
                item { Button({ if (enter != null) film = true else step = 1 }, Modifier.padding(16.dp)) { Text("Go in") } } }
            1 -> { item { FlowPicture("palace__${p.key}-hall", height = 260.dp) }
                item { Section("Five landmarks, always in this order", accent) { p.places.forEachIndexed { i, x -> Text("${i + 1}. ${x.replaceFirstChar { c -> c.uppercase() }}", Modifier.fillMaxWidth().clickable { step = i + 2 }.padding(vertical = 8.dp), color = Ink, fontSize = 17.sp) } } }
                item { Button({ step = 2 }, Modifier.padding(16.dp)) { Text("To the first place") } } }
            else -> { val n = step - 1; item { FlowPicture("palace__${p.key}-place-$n", height = 340.dp) }
                item { Text(p.places[n - 1].replaceFirstChar { it.uppercase() }, Modifier.padding(16.dp, 8.dp), color = accent, fontSize = 22.sp, fontFamily = TitleFont) }
                item { var t by remember(p.key, n) { mutableStateOf(VisualPalaces.kept(ctx, p.key, n)) }
                    if (recall && !shown) Button({ shown = true }, Modifier.padding(horizontal = 16.dp)) { Text("Show what I placed here") }
                    else if (recall) Text(t.ifBlank { "Nothing placed here yet." }, Modifier.padding(16.dp), color = Ink, fontSize = 18.sp)
                    else OutlinedTextField(t, { t = it; VisualPalaces.keep(ctx, p.key, n, it) }, Modifier.fillMaxWidth().padding(horizontal = 16.dp), label = { Text("What I keep here, and what it is doing with the ${p.places[n - 1].substringAfterLast(' ')}") }) }
                item { Row(Modifier.padding(16.dp)) { OutlinedButton({ step-- }) { Text("Back") }; Spacer(Modifier.width(10.dp)); Button({ if (step < 6) step++ else step = 0 }) { Text(if (step < 6) "Next place" else "Out through the gate") } } } } }
        item { Spacer(Modifier.height(40.dp)) } }
}
