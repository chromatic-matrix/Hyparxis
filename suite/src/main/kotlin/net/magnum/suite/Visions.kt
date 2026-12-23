package net.magnum.suite

import net.magnum.ui.FilterChip
import android.content.Context
import android.speech.tts.TextToSpeech
import android.view.WindowManager
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.ui.*
import org.json.JSONArray

/**
 * What is seen in the rites and what the beings look like: one list (assets/visions.json, tools/flow/gen_vision.py), each entry with its source, or "imagined"
 * where no old book describes the being. The words are always there; the picture joins them when a pack brings the job of that name.
 */
object Visions {
    data class V(val file: String, val title: String, val see: String, val source: String)
    data class Group(val name: String, val items: List<V>)
    /** These follow one another as steps of one working; the others are galleries. */
    val STEPS = setOf("Lesser pentagram, step by step", "Middle pillar and body of light", "The operation of Abramelin", "The ascent to Helios Mithras", "Kelley’s vision and the Watchtowers", "The seven palaces and the Chariot", "Journeys to the seven planets", "Alchemy as a vision")
    fun parse(s: String): List<Group> { val a = JSONArray(s); return (0 until a.length()).map { a.getJSONObject(it) }.map { g -> val i = g.getJSONArray("items"); Group(g.getString("g"), (0 until i.length()).map { i.getJSONObject(it) }.map { V(it.getString("f"), it.getString("t"), it.getString("d"), it.getString("s")) }) } }
    /** The picture of [v]: its own, or the nearest one the app already holds (the Goetia picture of the same number, an archangel's portrait, a Sephirah). */
    fun picture(ix: PaintedIndex?, v: V): PaintedPicture? = FlowArt.find(ix, v.file) ?: stand(v.file)?.let { FlowArt.find(ix, it) }
    fun stand(f: String): String? { val k = f.substringAfter("__")
        Regex("goetia2?-(\\d\\d)-").find(k)?.let { return "spirit__" + it.groupValues[1] }
        Regex("shem-(\\d\\d)-").find(k)?.let { return "genius__" + it.groupValues[1] }
        for (a in listOf("michael", "gabriel", "raphael", "cassiel", "samael")) if (k.startsWith("archangel-$a") || (k.startsWith("lbrp") && k.endsWith(a))) return "archangel_$a"
        Regex("(sephirah|temple)-0?(\\d+)").find(k)?.let { return "sephirah_" + it.groupValues[2] }
        return null }
    fun sp(ctx: Context) = ctx.getSharedPreferences("visions", Context.MODE_PRIVATE)
    fun search(all: List<Group>, q: String): List<V> { val w = q.trim().lowercase().split(' ').filter { it.isNotBlank() }; return if (w.isEmpty()) emptyList() else all.flatMap { it.items }.filter { v -> val t = "${v.title} ${v.see}".lowercase(); w.all { it in t } } }
}

/** The words of one vision on another page (the angel's own page, for example), with its source. Nothing when the list has no such entry. */
@Composable
fun VisionWords(prefix: String) { val ctx = LocalContext.current
    val v by produceState<Visions.V?>(null, prefix) { value = withContext(Dispatchers.IO) { runCatching { Visions.parse(ctx.assets.open("visions.json").bufferedReader().use { it.readText() }).flatMap { it.items }.firstOrNull { it.file.startsWith(prefix) } }.getOrNull() } }
    v?.let { x -> Section("To see it with the inner eye") { Text(x.see.replaceFirstChar { it.uppercase() } + ".", color = Ink, fontSize = 16.sp, lineHeight = 23.sp); Text(x.source, color = Dim, fontSize = 13.sp) } } }

/** The words of one vision as a single soft line, for a rite. */
@Composable
fun VisionLine(file: String) { val ctx = LocalContext.current
    val v by produceState<Visions.V?>(null, file) { value = withContext(Dispatchers.IO) { runCatching { Visions.parse(ctx.assets.open("visions.json").bufferedReader().use { it.readText() }).flatMap { it.items }.firstOrNull { it.file == file } }.getOrNull() } }
    v?.let { Text(it.see.replaceFirstChar { c -> c.uppercase() } + ".", Modifier.padding(top = 10.dp), color = Color.White, fontSize = 16.sp, lineHeight = 23.sp, textAlign = TextAlign.Center) } }

@Composable
fun VisionsScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val ix = paintedIndex()
    val all by produceState<Result<List<Visions.Group>>?>(null) { value = withContext(Dispatchers.IO) { runCatching { Visions.parse(ctx.assets.open("visions.json").bufferedReader().use { it.readText() }) } } }
    var group by rememberSaveable { mutableStateOf("") }; var at by rememberSaveable { mutableIntStateOf(-1) }; var q by rememberSaveable { mutableStateOf("") }
    val r = all; val groups = r?.getOrNull().orEmpty(); val g = groups.firstOrNull { it.name == group }
    if (g != null && at in g.items.indices) { VisionPlayer(g, at, { at = it }) { at = -1 }; return }
    androidx.activity.compose.BackHandler(g != null) { group = "" }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar(g?.name ?: "What you see", if (g == null) "The beings, and each step of the rites, for the inner eye" else "${g.items.size} visions", Gold) { if (g != null) group = "" else back() }
        if (r == null) LinearProgressIndicator(Modifier.fillMaxWidth())
        r?.onFailure { Text("The list could not be opened: ${it.message}", Modifier.padding(16.dp), color = Ink) }
        key(group) { LazyColumn(state = rememberKeptListState()) {
            if (g == null) {
                item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp), label = { Text("Find a name or a thing seen") }, singleLine = true) }
                val hits = Visions.search(groups, q)
                if (q.isNotBlank()) { item { Text("${hits.size} found", Modifier.padding(horizontal = 18.dp), color = Soft, fontSize = 14.sp) }
                    items(hits.take(60), key = { it.file }) { v -> VisionRow(v, ix) { val h = groups.first { x -> v in x.items }; group = h.name; at = h.items.indexOf(v) } } }
                else items(groups, key = { it.name }) { x -> val have = remember(ix, x) { x.items.count { FlowArt.find(ix, it.file) != null } }
                    Row(Modifier.fillMaxWidth().clickable { group = x.name }.padding(horizontal = 18.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) { Text(x.name, color = Ink, fontSize = 18.sp, fontFamily = TitleFont); Text((if (x.name in Visions.STEPS) "In order, one after the other" else "Choose any") + if (have > 0) " · $have painted" else "", color = Soft, fontSize = 14.sp) }
                        Text("${x.items.size}", color = Gold, fontSize = 18.sp) } }
                item { Text("Every line names its book. “Imagined” means no old book describes the being. The words are here now; the paintings join them from your vision pack.", Modifier.padding(18.dp), color = Dim, fontSize = 13.sp, lineHeight = 18.sp) }
            } else { item { Button({ at = 0 }, Modifier.fillMaxWidth().padding(16.dp)) { Text(if (g.name in Visions.STEPS) "Begin with the first" else "Look through all", fontSize = 17.sp) } }
                items(g.items, key = { it.file }) { v -> VisionRow(v, ix) { at = g.items.indexOf(v) } } }
        } }
    }
}

@Composable
private fun VisionRow(v: Visions.V, ix: PaintedIndex?, tap: () -> Unit) { val p = remember(v, ix) { Visions.picture(ix, v) }
    Row(Modifier.fillMaxWidth().clickable(onClick = tap).padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        if (p != null) { val img by rememberArtImage(p.path, 200, 200); Box(Modifier.size(64.dp).clip(RoundedCornerShape(10.dp)).background(Color.Black)) { img?.let { Image(it, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) } }; Spacer(Modifier.width(14.dp)) }
        Column(Modifier.weight(1f)) { Text(v.title, color = Ink, fontSize = 17.sp); Text(v.see, color = Soft, fontSize = 14.sp, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) } } }

/** One vision filling the screen. Look, then close your eyes: the picture goes dark and the words are read aloud, slowly, if you want them. */
@Composable
private fun VisionPlayer(g: Visions.Group, at: Int, go: (Int) -> Unit, close: () -> Unit) {
    val ctx = LocalContext.current; val v = g.items[at]; val p = Visions.picture(paintedIndex(), v); val own = FlowArt.find(paintedIndex(), v.file) != null
    var dark by rememberSaveable { mutableStateOf(false) }; var voice by rememberSaveable { mutableStateOf(Visions.sp(ctx).getBoolean("voice", false)) }; var pace by rememberSaveable { mutableIntStateOf(0) }
    var ready by remember { mutableStateOf(false) }; val tts = remember { arrayOfNulls<TextToSpeech>(1) }
    DisposableEffect(voice) { if (voice) tts[0] = TextToSpeech(ctx) { ready = it == TextToSpeech.SUCCESS; tts[0]?.setSpeechRate(.8f) }; onDispose { tts[0]?.stop(); tts[0]?.shutdown(); tts[0] = null; ready = false } }
    LaunchedEffect(at, ready) { if (ready) tts[0]?.speak("${v.title}. ${v.see}", TextToSpeech.QUEUE_FLUSH, null, v.file) }
    LaunchedEffect(at, pace) { if (pace > 0) { delay(pace * 1000L); if (at < g.items.lastIndex) go(at + 1) else pace = 0 } }
    val view = LocalView.current; DisposableEffect(Unit) { val w = (view.context as? android.app.Activity)?.window; w?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON); onDispose { w?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) } }
    androidx.activity.compose.BackHandler { if (dark) dark = false else close() }
    if (dark) { Box(Modifier.fillMaxSize().background(Color.Black).clickable { dark = false }, contentAlignment = Alignment.Center) { Text("Build it behind your eyes.\nTouch to look again.", color = Color(0xFF5A5348), fontSize = 17.sp, textAlign = TextAlign.Center) }; return }
    Column(Modifier.fillMaxSize().background(Color.Black).statusBarsPadding().navigationBarsPadding()) {
        TopBar(v.title, "${at + 1} of ${g.items.size}", Gold, close)
        val film = FlowArt.film(ctx, v.file.replace("vis__", "film__"))
        if (film != null && FlowArt.moving(ctx)) FilmView(film, Modifier.fillMaxWidth().weight(1f)) else if (p != null) { val img by rememberArtImage(p.path, 1440, 1440)
            Box(Modifier.fillMaxWidth().weight(1f).clickable { SacredView.show(p) }, contentAlignment = Alignment.Center) { img?.let { Image(it, p.caption, Modifier.fillMaxSize(), contentScale = ContentScale.Fit) } } }
        Column(Modifier.then(if (p == null && film == null) Modifier.weight(1f) else Modifier.heightIn(max = 230.dp)).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp), verticalArrangement = Arrangement.Center) {
            Text(v.see.replaceFirstChar { it.uppercase() } + ".", color = Ink, fontSize = if (p == null) 23.sp else 17.sp, lineHeight = if (p == null) 33.sp else 24.sp)
            Text(v.source + if (p != null && !own) ". The picture shown is an earlier one of the same being or place." else "", Modifier.padding(top = 8.dp), color = Dim, fontSize = 13.sp) }
        Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(voice, { voice = !voice; Visions.sp(ctx).edit().putBoolean("voice", voice).apply() }, { Text("Read aloud") }); FilterChip(pace > 0, { pace = when (pace) { 0 -> 20; 20 -> 45; 45 -> 90; else -> 0 } }, { Text(if (pace == 0) "Turn by itself" else "Every $pace s") }) }
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ go(at - 1) }, enabled = at > 0) { Text("Back") }; Button({ dark = true }, Modifier.weight(1f)) { Text("Close your eyes", fontSize = 16.sp) }; OutlinedButton({ go(at + 1) }, enabled = at < g.items.lastIndex) { Text("Next") } } }
}
