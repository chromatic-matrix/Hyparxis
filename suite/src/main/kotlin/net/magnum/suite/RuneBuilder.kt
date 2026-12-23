@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package net.magnum.suite

import net.magnum.ui.FilterChip
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.RiteFlags
import net.magnum.core.RuneStaves
import net.magnum.ui.*

/**
 * Runes after Michael Kelly, Aegishjalmur (record NOR-0003; data assets/rune_builder.json from tools/gen_rune_builder.py, logic
 * core/RuneStaves.kt): the 24 with Kelly's meanings, postures and rune songs; the bind-rune builder; the Helm of Awe designer; the rune
 * song trainer with a breath pacer; the book's rites with their cautions. The Oracle's rune screen (cast, wheel, Thorsson and Skinner
 * rows) stays where it is.
 */
private val RB_TABS = listOf("Runes", "Bind rune", "Helm", "Song trainer", "Rites", "About")

@Composable
fun RuneBuilderScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val data = remember { runCatching { RuneStaves.parse(ctx.assets.open("rune_builder.json").bufferedReader().use { it.readText() }) }.getOrNull() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Rune builder", "Kelly, Ægishjálmur", Gold, back)
        if (data == null) { Text("The rune data is not in this build (assets/rune_builder.json, made from the mined record NOR-0003).", Modifier.padding(16.dp), color = Dim); return@Column }
        ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = Color.Transparent) { RB_TABS.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } }
        Box(Modifier.weight(1f)) {
            when (tab) { 0 -> RunesTab(data); 1 -> BindTab(data); 2 -> HelmTab(data); 3 -> SongTab(data); 4 -> RitesTab(data); else -> RbAboutTab(data) }
        }
    }
}

/** Segments in a box: [segs] in their own units are scaled to fit with a margin, y down. */
private fun fit(segs: List<RuneStaves.Seg>, w: Float, h: Float, pad: Float): (Float, Float) -> Offset {
    val xs = segs.flatMap { listOf(it.x1, it.x2) }; val ys = segs.flatMap { listOf(it.y1, it.y2) }
    val x0 = xs.minOrNull() ?: 0f; val x1 = xs.maxOrNull() ?: 1f; val y0 = ys.minOrNull() ?: 0f; val y1 = ys.maxOrNull() ?: 1f
    val k = minOf((w - 2 * pad) / (x1 - x0).coerceAtLeast(0.2f), (h - 2 * pad) / (y1 - y0).coerceAtLeast(0.2f))
    val ox = (w - (x1 - x0) * k) / 2 - x0 * k; val oy = (h - (y1 - y0) * k) / 2 - y0 * k
    return { x, y -> Offset(ox + x * k, oy + y * k) }
}

@Composable
private fun StrokeFigure(segs: List<RuneStaves.Seg>, modifier: Modifier, color: Color = Gold, width: Float = 6f, label: String = "") {
    Canvas(modifier.semantics { contentDescription = label }) {
        val p = fit(segs, size.width, size.height, size.minDimension * 0.08f)
        segs.forEach { s -> drawLine(color, p(s.x1, s.y1), p(s.x2, s.y2), width, cap = StrokeCap.Round) }
    }
}

/** The same drawing as a PNG in Downloads/Hyparxis; returns where, or null. */
private fun exportPng(ctx: android.content.Context, segs: List<RuneStaves.Seg>, name: String): String? = runCatching {
    val side = 1200; val bmp = android.graphics.Bitmap.createBitmap(side, side, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp); c.drawColor(android.graphics.Color.WHITE)
    val paint = android.graphics.Paint().apply { color = android.graphics.Color.BLACK; strokeWidth = 34f; strokeCap = android.graphics.Paint.Cap.ROUND; isAntiAlias = true }
    val p = fit(segs, side.toFloat(), side.toFloat(), side * 0.1f)
    segs.forEach { s -> val a = p(s.x1, s.y1); val b = p(s.x2, s.y2); c.drawLine(a.x, a.y, b.x, b.y, paint) }
    val f = java.io.File(ctx.cacheDir, "$name-${System.currentTimeMillis() / 1000}.png")
    f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    PlateExport.toDownloads(ctx, f, "image/png") ?: f.absolutePath
}.getOrNull()

@Composable
private fun RunesTab(d: RuneStaves.Data) {
    var open by rememberSaveable { mutableIntStateOf(0) }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { Text("Glyphs: the Noto Sans Runic font (it holds every Elder Futhark letter) beside the app's straight-stroke standard form used for bind runes.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
        d.runes.forEach { r -> val st = RuneStaves.TABLE[r.n - 1]
            item { Column(Modifier.fillMaxWidth().clickable { open = if (open == r.n) 0 else r.n }.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(st.glyph, fontFamily = net.magnum.arcana.RunicFont, fontSize = 26.sp, color = Ink, modifier = Modifier.width(40.dp))
                    StrokeFigure(st.segs, Modifier.size(30.dp, 40.dp), width = 3f, label = "standard form of ${r.name}")
                    Column(Modifier.padding(start = 10.dp)) { Text("${r.n}. ${r.name} · ${r.sound}", fontSize = 15.sp); Text("${r.meaning} (table, p. ${r.tablePage})", fontSize = 12.sp, color = Dim) } }
                if (open == r.n) {
                    Text("Kelly's Draconian reading (restated, p. ${r.draconianPage}): ${r.draconian}", fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                    Text("Posture (in words; the book's picture is on p. ${r.posturePage}): ${r.posture}", fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                    Text("Rune song (exact, p. ${r.songPage}):", fontSize = 13.sp, color = Gold, modifier = Modifier.padding(top = 4.dp))
                    r.song.forEach { Text(it, fontSize = 15.sp) }
                }
            } } }
    }
}

@Composable
private fun BindTab(d: RuneStaves.Data) {
    val ctx = LocalContext.current
    var parts by remember { mutableStateOf(listOf<RuneStaves.Part>()) }
    var saved by remember { mutableStateOf<String?>(null) }
    val segs = remember(parts) { RuneStaves.bind(parts) }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { Section("Kelly's rule") { Text(d.bindRule.text, fontSize = 13.sp); Text("p. ${d.bindRule.page}", fontSize = 11.sp, color = Dim)
            Text("Here every chosen rune stands on one shared vertical stave. Kelly allows the figure to be adjusted for looks so long as every stave stays traceable; he does not discuss mirroring. Turning a rune upside down makes what he calls its reverse form, with its own sense (spell 16, pp. 129-130).", fontSize = 12.sp, color = Dim) } }
        item { Section("Choose runes") {
            FlowRow { RuneStaves.TABLE.forEach { st -> FilterChip(parts.any { it.stave == st }, {
                parts = if (parts.any { it.stave == st }) parts.filter { it.stave != st } else parts + RuneStaves.Part(st) }, { Text("${st.glyph} ${st.name}", fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
        } }
        item { Box(Modifier.fillMaxWidth().padding(16.dp).height(300.dp).clip(RoundedCornerShape(12.dp)).background(Panel), contentAlignment = Alignment.Center) {
            if (parts.isEmpty()) Text("Choose runes above.", color = Dim) else StrokeFigure(segs, Modifier.fillMaxSize(), width = 9f, label = "bind rune of " + parts.joinToString { it.stave.name }) } }
        if (parts.isNotEmpty()) item { Section("Each stave") {
            parts.forEachIndexed { i, p -> Row(verticalAlignment = Alignment.CenterVertically) {
                StrokeFigure(RuneStaves.place(p), Modifier.size(26.dp, 34.dp), width = 3f)
                Text(" ${p.stave.name}", Modifier.weight(1f), fontSize = 14.sp)
                FilterChip(p.mirror, { parts = parts.toMutableList().also { it[i] = p.copy(mirror = !p.mirror) } }, { Text("mirror") }, Modifier.padding(2.dp))
                FilterChip(p.turn, { parts = parts.toMutableList().also { it[i] = p.copy(turn = !p.turn) } }, { Text("reverse") }, Modifier.padding(2.dp)) }
                RuneStaves.readsAs(p)?.let { o -> Text("As placed, this stave is drawn exactly like ${o.name}: it may be read as ${o.name}.", fontSize = 12.sp, color = Warn) } }
            val (sum, n) = RuneStaves.numberSum(parts.map { it.stave })
            Text("Kelly's number rule (p. ${d.sumRule.page}): the numbers add to $sum; $n staves.", fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            if (parts.any { it.stave.n == 11 }) Text("Isa is the shared stave itself: it is always traceable in a bind rune.", fontSize = 12.sp, color = Dim)
            Row { TextButton({ saved = withContextlessExport(ctx, segs, "bindrune-" + parts.joinToString("-") { it.stave.name }) }) { Text("Save as PNG") }
                saved?.let { Text("Saved: $it", fontSize = 12.sp, color = Gold, modifier = Modifier.padding(12.dp)) } }
        } }
    }
}

private fun withContextlessExport(ctx: android.content.Context, segs: List<RuneStaves.Seg>, name: String): String = exportPng(ctx, segs, name) ?: "could not save"

@Composable
private fun HelmTab(d: RuneStaves.Data) {
    val ctx = LocalContext.current
    val showFlagged = remember { RiteFlags.showFlagged(ctx) }
    var arms by rememberSaveable { mutableIntStateOf(4) }
    var diagonal by rememberSaveable { mutableStateOf(false) }
    var shortDiag by rememberSaveable { mutableStateOf(false) }
    var terminal by rememberSaveable { mutableIntStateOf(15) }
    var mid by rememberSaveable { mutableIntStateOf(0) }
    var bars by rememberSaveable { mutableIntStateOf(0) }
    var saved by remember { mutableStateOf<String?>(null) }
    val helm = remember(arms, diagonal, shortDiag, terminal, mid, bars) {
        RuneStaves.helmSegments(RuneStaves.helm(arms, RuneStaves.TABLE.getOrNull(terminal - 1), RuneStaves.TABLE.getOrNull(mid - 1), bars, shortDiag, diagonal)) }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { Section("Kelly's rule") { Text(d.helmRule.text, fontSize = 13.sp); Text("p. ${d.helmRule.page}", fontSize = 11.sp, color = Dim) } }
        item { Box(Modifier.fillMaxWidth().padding(16.dp).aspectRatio(1f).clip(RoundedCornerShape(12.dp)).background(Panel)) {
            StrokeFigure(helm, Modifier.fillMaxSize(), width = 7f, label = "Helm of Awe design") } }
        item { Section("Design") {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Arms ", fontSize = 13.sp)
                listOf(4, 8).forEach { a -> FilterChip(arms == a, { arms = a }, { Text("$a") }, Modifier.padding(2.dp)) }
                if (arms == 4) FilterChip(diagonal, { diagonal = !diagonal }, { Text("diagonal") }, Modifier.padding(2.dp))
                if (arms == 8) FilterChip(shortDiag, { shortDiag = !shortDiag }, { Text("diagonals shorter") }, Modifier.padding(2.dp)) }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Crossbars on each arm ", fontSize = 13.sp)
                (0..3).forEach { b -> FilterChip(bars == b, { bars = b }, { Text("$b") }, Modifier.padding(2.dp)) } }
            Text("Crossbars: Kelly's helms use one (spell 1, a shield from fallout) or three (spells 3 and 6) (pp. 115-120).", fontSize = 11.sp, color = Dim)
            Text("Rune at each arm's end (objective effects):", fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            FlowRow { FilterChip(terminal == 0, { terminal = 0 }, { Text("none") }, Modifier.padding(2.dp))
                RuneStaves.TABLE.forEach { st -> FilterChip(terminal == st.n, { terminal = st.n }, { Text("${st.glyph} ${st.name}", fontSize = 11.sp) }, Modifier.padding(1.dp)) } }
            Text("Rune at each arm's midpoint (the subjective universe):", fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            FlowRow { FilterChip(mid == 0, { mid = 0 }, { Text("none") }, Modifier.padding(2.dp))
                RuneStaves.TABLE.forEach { st -> FilterChip(mid == st.n, { mid = st.n }, { Text("${st.glyph} ${st.name}", fontSize = 11.sp) }, Modifier.padding(1.dp)) } }
            Text("Drawing convention (the app's): each rune runs along its arm with its head outward, as the elhaz forks point outward in the book's simplest helm (p. 111).", fontSize = 11.sp, color = Dim)
            Row { TextButton({ saved = withContextlessExport(ctx, helm, "helm") }) { Text("Save as PNG") }; saved?.let { Text("Saved: $it", fontSize = 12.sp, color = Gold, modifier = Modifier.padding(12.dp)) } }
        } }
        item { Section("Charging and sending (p. ${d.helmCharging.page})") { Text(d.helmCharging.text, fontSize = 13.sp) } }
        val visible = d.presets.filter { showFlagged || it.flag.isEmpty() }
        val hidden = d.presets.size - visible.size
        item { Section("The book's helms") {
            if (showFlagged && d.presets.any { it.flag.isNotEmpty() }) Text(RiteFlags.WARNING, fontSize = 12.sp, color = Warn)
            if (hidden > 0) Text("$hidden flagged helm${if (hidden == 1) " is" else "s are"} hidden (Settings: Show flagged workings).", fontSize = 12.sp, color = Dim)
            visible.forEach { p -> Column(Modifier.padding(vertical = 6.dp)) {
                if (p.flag.isNotEmpty()) Text("${RiteFlags.BADGE}: ${p.flag.joinToString("; ")}", fontSize = 12.sp, color = Warn)
                Text(p.name, color = Gold, fontSize = 14.sp); if (p.purpose.isNotBlank()) Text(p.purpose, fontSize = 12.sp, color = Soft)
                Text(p.composition, fontSize = 13.sp); Text("Runes: ${p.runes.joinToString().ifBlank { "not given" }} · p. ${p.page}", fontSize = 11.sp, color = Dim)
                if (p.drawable && p.flag.isEmpty()) TextButton({ arms = 4; diagonal = false; terminal = 15; mid = 0; bars = 0 }) { Text("Draw this helm") }
                if (p.whyNotDrawn.isNotBlank()) Text(p.whyNotDrawn, fontSize = 11.sp, color = Dim) } }
        } }
    }
}

/** A breath pacer: the phases in turn, one second a count, with a count-down. Shared by the rune song trainer and the geomancy course. */
@Composable
fun BreathPacer(phases: List<Pair<String, Int>>, note: String, onCycle: () -> Unit = {}) {
    var running by remember { mutableStateOf(false) }
    var phase by remember { mutableIntStateOf(0) }
    var left by remember { mutableIntStateOf(phases.first().second) }
    LaunchedEffect(running, phases) {
        if (!running) return@LaunchedEffect
        while (running) { for (i in phases.indices) { phase = i; for (t in phases[i].second downTo 1) { left = t; delay(1000) } }; onCycle() }
    }
    val (label, secs) = phases[phase.coerceIn(0, phases.size - 1)]
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(72.dp)) { val f = if (running) left / secs.toFloat() else 1f
            drawCircle(Gold.copy(alpha = .2f), size.minDimension / 2); drawCircle(Gold, size.minDimension / 2 * (if (label.startsWith("Breathe in")) 1.05f - f * .6f else if (label.startsWith("Breathe out") || label.startsWith("Sing")) .45f + f * .6f else .75f)) }
        Column(Modifier.padding(start = 12.dp)) { Text(if (running) "$label · $left" else "Ready", fontSize = 18.sp, color = Gold)
            Text(phases.joinToString(" · ") { "${it.first} ${it.second}" }, fontSize = 12.sp, color = Dim) } }
    Row { TextButton({ running = !running; if (running) { phase = 0; left = phases.first().second } }) { Text(if (running) "Stop" else "Start") } }
    Text(note, fontSize = 11.sp, color = Dim)
}

@Composable
private fun SongTab(d: RuneStaves.Data) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("rune_song", android.content.Context.MODE_PRIVATE) }
    var start by remember { mutableLongStateOf(prefs.getLong("start", 0L)) }
    val today = java.time.LocalDate.now().toEpochDay()
    val cycleRune = if (start == 0L) 1 else ((today - start).mod(24L)).toInt() + 1
    var pick by rememberSaveable { mutableIntStateOf(0) }
    val r = d.runes[(if (pick == 0) cycleRune else pick) - 1]
    var count by rememberSaveable { mutableIntStateOf(6) }
    var line by remember(r.n) { mutableIntStateOf(0) }
    var reps by remember(r.n) { mutableIntStateOf(0) }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { Section("Today's rune") {
            Text(if (start == 0L) "Start the 24-day cycle to have one rune a day in order, fehu to othila, then again (${d.songMethod["daily"]?.page?.let { "p. $it" } ?: ""})." else "Day ${cycleRune} of 24: ${d.runes[cycleRune - 1].name}.", fontSize = 13.sp)
            Row { TextButton({ start = today; prefs.edit().putLong("start", today).apply(); pick = 0 }) { Text(if (start == 0L) "Start the cycle today" else "Restart from fehu today") }
                if (pick != 0) TextButton({ pick = 0 }) { Text("Back to today's") } }
            FlowRow { d.runes.forEach { x -> FilterChip(r.n == x.n, { pick = x.n }, { Text(RuneStaves.TABLE[x.n - 1].glyph + " " + x.name, fontSize = 11.sp) }, Modifier.padding(1.dp)) } }
        } }
        item { Section("${r.name}: the song (exact, p. ${r.songPage})") {
            r.song.forEachIndexed { i, l -> Text(l, fontSize = if (i == line) 20.sp else 15.sp, color = if (i == line) Gold else Soft, modifier = Modifier.clickable { line = i }.padding(vertical = 3.dp)) }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Breath count ", fontSize = 13.sp)
                listOf(4, 5, 6, 7, 8).forEach { c -> FilterChip(count == c, { count = c }, { Text("$c") }, Modifier.padding(2.dp)) } }
            BreathPacer(RuneStaves.songCycle(count).map { it.label to it.seconds }, "Kelly (p. ${d.songMethod["breath method"]?.page ?: ""}): ${d.songMethod["breath method"]?.text ?: ""}. Holds of 2 seconds are the app's choice within his 1-2.") {
                if (line + 1 >= r.song.size) { line = 0; reps++ } else line++ }
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Songs sung: $reps of 9", fontSize = 15.sp, color = if (reps >= 9) Gold else Ink)
                TextButton({ reps++ }) { Text("+1") }; TextButton({ reps = 0; line = 0 }) { Text("Reset") } }
            Text("Nine at least, for the first two or three cycles (${d.songMethod["daily"]?.text ?: ""}; p. ${d.songMethod["daily"]?.page ?: ""}).", fontSize = 11.sp, color = Dim)
            d.songMethod["pronunciation key"]?.let { Text("Pronunciation (p. ${it.page}): ${it.text}", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 4.dp)) }
            Text("Posture (p. ${r.posturePage}): ${r.posture}", fontSize = 12.sp, color = Soft, modifier = Modifier.padding(top = 4.dp))
        } }
    }
}

@Composable
private fun RitesTab(d: RuneStaves.Data) {
    val ctx = LocalContext.current
    val showFlagged = remember { RiteFlags.showFlagged(ctx) }
    var open by rememberSaveable { mutableStateOf("") }
    val visible = d.rites.filter { showFlagged || it.flag.isEmpty() }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { Section("Practices (breath, meditation, study)") {
            d.practices.forEach { p -> Text(p.name, color = Gold, fontSize = 14.sp, modifier = Modifier.padding(top = 6.dp))
                p.steps.forEachIndexed { i, s -> Text("${i + 1}. $s", fontSize = 13.sp) }; Text("p. ${p.pages}${if (p.timing.isNotBlank()) " · " + p.timing else ""}", fontSize = 11.sp, color = Dim) }
            Text("Rites with a hazard or a flag are never listed here as practices.", fontSize = 11.sp, color = Dim) } }
        item { Section("The book's rites") {
            if (showFlagged) Text(RiteFlags.WARNING, fontSize = 12.sp, color = Warn)
            else if (visible.size < d.rites.size) Text("${d.rites.size - visible.size} flagged rites are hidden (Settings: Show flagged workings).", fontSize = 12.sp, color = Dim)
        } }
        visible.forEach { r -> item { Column(Modifier.fillMaxWidth().clickable { open = if (open == r.name) "" else r.name }.padding(horizontal = 16.dp, vertical = 6.dp)) {
            if (r.flag.isNotEmpty()) Text("${RiteFlags.BADGE}: ${r.flag.joinToString("; ")}", fontSize = 12.sp, color = Warn)
            if (r.hazard.isNotEmpty() || (r.cautions.isNotEmpty() && (r.flag.isNotEmpty()))) {
                if (r.hazard.isNotEmpty()) Text("Hazard: ${r.hazard.joinToString()}", fontSize = 12.sp, color = Warn)
                r.cautions.forEach { Text("Caution: $it", fontSize = 12.sp, color = Warn) } }
            Text(r.name, fontSize = 15.sp, color = Gold); if (r.purpose.isNotBlank()) Text(r.purpose, fontSize = 12.sp, color = Soft)
            Text("p. ${r.pages}", fontSize = 11.sp, color = Dim)
            if (open == r.name) {
                if (r.hazard.isEmpty() && r.flag.isEmpty()) r.cautions.forEach { Text("Caution: $it", fontSize = 12.sp, color = Warn) }
                if (r.timing.isNotBlank()) Text("Timing: ${r.timing}", fontSize = 12.sp)
                r.steps.forEachIndexed { i, s -> Text("${i + 1}. $s", fontSize = 13.sp) } }
        } } }
    }
}

@Composable
private fun RbAboutTab(d: RuneStaves.Data) {
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { Section("Source") { Text("${d.author}, ${d.title}.", fontSize = 14.sp); Text(d.rights, fontSize = 12.sp, color = Dim); Text(d.pageNote, fontSize = 12.sp, color = Dim)
            Text("Stroke drawings: the app's standard forms of the Elder Futhark, each keyed to its Unicode letter (names checked) and compared with the Noto Sans Runic glyphs (tools/check_rune_strokes.py). Kelly's own table glyphs could not be read from the scan.", fontSize = 12.sp, color = Dim) } }
        item { Section("Cautions the record gives") { d.safety.forEach { Text("• $it", fontSize = 13.sp) } } }
        item { Section("Disagreements") { d.disagreements.forEach { Text("• $it", fontSize = 13.sp) } } }
    }
}
