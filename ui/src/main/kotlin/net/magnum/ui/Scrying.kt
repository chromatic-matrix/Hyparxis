package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import kotlinx.coroutines.delay
import net.magnum.core.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

/**
 * Scrying (owner's request, 1 Dec 2026). The app gives a surface to gaze into (black mirror, crystal, tattva door), the methods as they
 * stand in the owner's books, the timing those books name, and a record of each sitting. It adds nothing to what is seen: no pictures
 * are generated and nothing is suggested. Data comes from assets/scrying.json (tools/gen_scrying.py): the mined procedures (paraphrased,
 * with pages) and Trithemius's crystal rite from Barrett's Magus (1801, public domain, complete).
 */
data class ScryMethod(val id: String, val name: String, val speculum: String, val source: String, val objective: String, val timing: String,
                      val materials: String, val steps: List<String>, val notes: String)
class ScryData(val methods: List<ScryMethod>, val crystalTitle: String, val crystalSource: String, val crystalText: String, val tattvaSource: String)

fun loadScrying(ctx: Context): ScryData? = runCatching {
    val o = org.json.JSONObject(ctx.assets.open("scrying.json").bufferedReader().use { it.readText() })
    val ms = o.getJSONArray("methods"); val c = o.optJSONObject("crystal_text")
    ScryData((0 until ms.length()).mapNotNull { i -> runCatching { val m = ms.getJSONObject(i); val st = m.getJSONArray("steps")
        ScryMethod(m.getString("id"), m.getString("name"), m.optString("speculum"), m.optString("source"), m.optString("objective"), m.optString("timing"),
            m.optString("materials"), (0 until st.length()).map { st.getString(it) }, m.optString("notes")) }.getOrNull() },
        c?.optString("title").orEmpty(), c?.optString("source").orEmpty(), c?.optString("text").orEmpty(), o.optString("tattva_source"))
}.getOrNull()

private val SPECULA = listOf("mirror" to "Black mirror", "crystal" to "Crystal", "tattva" to "Tattva door")
private fun tattvaColour(name: String) = when (name) { "Akasa" -> Color(0xFF1B1464); "Vayu" -> Color(0xFF4FB3F0); "Tejas" -> Color(0xFFE0261C); "Apas" -> Color(0xFFC9CED6); else -> Color(0xFFF7D417) }

/** One tattva symbol, [h] high, centred on [c]: the shapes of p. 767 (egg, circle, upright triangle, crescent, square). The crescent is drawn horns upward, as is usual; the text says only "a silver crescent". */
private fun DrawScope.tattvaShape(t: Tattva.T, c: Offset, h: Float) {
    val col = tattvaColour(t.name)
    when (t.shape) {
        "egg" -> drawOval(col, Offset(c.x - h * 0.36f, c.y - h / 2), Size(h * 0.72f, h))
        "circle" -> drawCircle(col, h / 2, c)
        "triangle" -> { val s = h / 0.866f; drawPath(Path().apply { moveTo(c.x, c.y - h / 2); lineTo(c.x + s / 2, c.y + h / 2); lineTo(c.x - s / 2, c.y + h / 2); close() }, col) }
        "crescent" -> { val outer = Path().apply { addOval(Rect(c.x - h / 2, c.y - h / 2, c.x + h / 2, c.y + h / 2)) }
            val cut = Path().apply { addOval(Rect(c.x - h * 0.42f, c.y - h * 0.80f, c.x + h * 0.42f, c.y + h * 0.04f)) }
            val moon = Path().apply { op(outer, cut, PathOperation.Difference) }
            drawPath(moon, col); drawPath(moon, Color(0xFF8C929C), style = Stroke(h * 0.012f)) }
        else -> drawRect(col, Offset(c.x - h / 2, c.y - h / 2), Size(h, h))
    }
}

/** The card as the book has it made: the symbol about two and a half inches high pasted on a clean card set upright; a sub-tattva as a small symbol in the centre of the larger. */
private fun DrawScope.tattvaCard(main: Tattva.T, sub: Tattva.T?) {
    val w = size.minDimension * 0.66f; val h = (w * 1.45f).coerceAtMost(size.height * 0.86f)
    drawRoundRect(Color(0xFFF7F5EF), Offset(center.x - w / 2, center.y - h / 2), Size(w, h), CornerRadius(w * 0.03f))
    val sym = w * 0.62f
    tattvaShape(main, center, sym)
    if (sub != null && sub.name != main.name) tattvaShape(sub, center, sym * 0.22f)
}

private fun DrawScope.mistIn(clip: Path, c: Offset, r: Float, t: Float, strength: Float) = clipPath(clip) {
    for (i in 0 until 6) {
        val a = t * (0.021f + i * 0.004f) + i * 1.9f; val b = t * (0.017f + i * 0.003f) + i * 0.7f
        val p = Offset(c.x + cos(a) * r * 0.55f + sin(b * 1.3f) * r * 0.2f, c.y + sin(a * 0.8f) * r * 0.5f + cos(b) * r * 0.2f)
        val rad = r * (0.42f + 0.12f * sin(b * 0.9f))
        drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = strength * (0.75f + 0.25f * sin(a * 1.7f))), Color.Transparent), p, rad), rad, p)
    }
}

private fun DrawScope.candleGlow(t: Float) {
    val f = 0.075f + 0.02f * sin(t * 7.3f) + 0.012f * sin(t * 13.1f + 1f) + 0.008f * sin(t * 23.7f + 2f)
    listOf(Offset(size.width * 0.08f, size.height * 0.97f), Offset(size.width * 0.92f, size.height * 0.97f)).forEachIndexed { i, p ->
        val rad = size.minDimension * 0.55f; val k = f * (if (i == 0) 1f else 0.85f + 0.15f * sin(t * 5.1f))
        drawCircle(Brush.radialGradient(listOf(Color(0xFFFFB45A).copy(alpha = k), Color.Transparent), p, rad), rad, p)
    }
}

/** A dark disc of polished black: nothing in it but a rim, a faint sheen and, if chosen, candlelight at the edges and a slow mist. */
private fun DrawScope.blackMirror(t: Float, glow: Boolean, mist: Boolean) {
    val r = size.minDimension * 0.44f; val c = center
    if (glow) candleGlow(t)
    val disc = Path().apply { addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r)) }
    drawCircle(Brush.radialGradient(listOf(Color(0xFF07070B), Color.Black), c, r), r, c)
    if (mist) mistIn(disc, c, r, t, 0.035f)
    drawCircle(Color(0xFF2B2B36), r, c, style = Stroke(r * 0.018f))
    drawArc(Color.White.copy(alpha = 0.06f), 200f, 55f, false, Offset(c.x - r * 0.93f, c.y - r * 0.93f), Size(r * 1.86f, r * 1.86f), style = Stroke(r * 0.02f))
}

/** A clear globe on a dark pedestal (Barrett: "of the bigness of a small orange ... on an ivory or ebony pedestal"). */
private fun DrawScope.crystalBall(t: Float, glow: Boolean, mist: Boolean) {
    val r = size.minDimension * 0.36f; val c = Offset(center.x, center.y - r * 0.12f)
    if (glow) candleGlow(t)
    val base = Path().apply { moveTo(c.x - r * 0.55f, c.y + r * 1.42f); lineTo(c.x + r * 0.55f, c.y + r * 1.42f); lineTo(c.x + r * 0.34f, c.y + r * 0.9f); lineTo(c.x - r * 0.34f, c.y + r * 0.9f); close() }
    drawPath(base, Color(0xFF0C0A12)); drawPath(base, Color(0xFF8A6D2F).copy(alpha = 0.5f), style = Stroke(r * 0.012f))
    val globe = Path().apply { addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r)) }
    drawCircle(Brush.radialGradient(listOf(Color(0x14FFFFFF), Color(0x06B8CCFF), Color(0x1EFFFFFF), Color(0x05FFFFFF)), Offset(c.x - r * 0.25f, c.y - r * 0.3f), r * 1.35f), r, c)
    if (mist) mistIn(globe, c, r, t, 0.05f)
    drawCircle(Color.White.copy(alpha = 0.22f), r, c, style = Stroke(r * 0.012f))
    drawOval(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent), Offset(c.x - r * 0.42f, c.y - r * 0.5f), r * 0.2f), Offset(c.x - r * 0.6f, c.y - r * 0.66f), Size(r * 0.36f, r * 0.3f))
    drawArc(Color.White.copy(alpha = 0.08f), 20f, 70f, false, Offset(c.x - r * 0.86f, c.y - r * 0.86f), Size(r * 1.72f, r * 1.72f), style = Stroke(r * 0.03f))
}

@Composable
private fun SpeculumPreview(speculum: String, main: Tattva.T, sub: Tattva.T?, glow: Boolean, mist: Boolean, modifier: Modifier) {
    Canvas(modifier.background(Color.Black)) { when (speculum) { "crystal" -> crystalBall(0f, glow, mist); "tattva" -> tattvaCard(main, sub); else -> blackMirror(0f, glow, mist) } }
}

private fun clock(s: Long) = "%d:%02d".format(s / 60, s % 60)

/**
 * The sitting itself: the whole screen is the speculum and the screen is kept awake. Tap to show or hide the time and the way out.
 * Tattva door, as the book directs (pdf pp. 768-769): the card for about twenty seconds, then a white surface for the after-image,
 * then darkness for the work with closed eyes.
 */
@Composable
private fun GazeView(speculum: String, main: Tattva.T, sub: Tattva.T?, glow: Boolean, mist: Boolean, minutes: Int, onEnd: (Long) -> Unit) {
    val haptic = LocalHapticFeedback.current
    val still = reducedMotion() || Settings.effects == "off"
    Dialog({ }, DialogProperties(usePlatformDefaultWidth = false, dismissOnBackPress = false, dismissOnClickOutside = false, decorFitsSystemWindows = false)) {
        val view = LocalView.current
        DisposableEffect(Unit) {
            view.keepScreenOn = true
            runCatching { (view.parent as? DialogWindowProvider)?.window?.let { w -> w.setDimAmount(0f)
                androidx.core.view.WindowCompat.getInsetsController(w, w.decorView).hide(androidx.core.view.WindowInsetsCompat.Type.systemBars()) } }
            onDispose { view.keepScreenOn = false }
        }
        val started = remember { System.nanoTime() }
        var elapsed by remember { mutableLongStateOf(0L) }
        var controls by rememberSaveable { mutableStateOf(true) }
        var phase by remember { mutableIntStateOf(0) }                 // tattva: 0 card, 1 white surface, 2 darkness
        var rung by rememberSaveable { mutableStateOf(false) }
        val t by produceState(0f, still) { if (!still) while (true) withFrameNanos { value = (it - started) / 1e9f } }
        LaunchedEffect(Unit) { while (true) { delay(1000); elapsed = (System.nanoTime() - started) / 1_000_000_000L
            if (minutes > 0 && !rung && elapsed >= minutes * 60L) { rung = true; controls = true; repeat(3) { haptic.performHapticFeedback(HapticFeedbackType.LongPress); delay(350) } } } }
        LaunchedEffect(Unit) { delay(6000); controls = false }
        if (speculum == "tattva") LaunchedEffect(phase) { when (phase) { 0 -> { delay(20_000); if (phase == 0) { phase = 1; haptic.performHapticFeedback(HapticFeedbackType.LongPress) } }
            1 -> { delay(12_000); if (phase == 1) { phase = 2; haptic.performHapticFeedback(HapticFeedbackType.LongPress) } } } }
        BackHandler { onEnd(elapsed) }
        Box(Modifier.fillMaxSize().background(if (speculum == "tattva" && phase == 1) Color(0xFFF7F5EF) else Color.Black)
            .semantics { contentDescription = "Scrying surface. Tap to show or hide the controls." }
            .clickable(remember { MutableInteractionSource() }, null) { controls = !controls }) {
            Canvas(Modifier.fillMaxSize()) {
                when (speculum) { "crystal" -> crystalBall(t, glow, mist); "tattva" -> if (phase == 0) tattvaCard(main, sub); else -> blackMirror(t, glow, mist) }
            }
            if (controls) Column(Modifier.align(Alignment.BottomCenter).padding(bottom = 36.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                val ink = if (speculum == "tattva" && phase == 1) Color(0xFF55524A) else Dim
                if (speculum == "tattva") Text(when (phase) { 0 -> "Gaze at the symbol: about twenty seconds"; 1 -> "A white surface: the same shape appears in its complementary colour"; else -> "Close your eyes: see it before you, let it grow to a door, and pass through" }, color = ink, fontSize = 13.sp)
                Text(clock(elapsed) + if (minutes > 0) " of $minutes:00" + (if (rung) " · time" else "") else "", color = ink, fontSize = 13.sp)
                Row { if (speculum == "tattva" && phase < 2) TextButton({ phase++ }) { Text("Next") }
                    TextButton({ onEnd(elapsed) }) { Text("End and record") } }
            }
        }
    }
}

internal data class Moment(val line: String, val hourRuler: String, val tattva24: Tattva.Course?, val tattva120: Tattva.Course?)

/** What the owner's books tie a sitting to: the planetary hour (Trithemius), the Moon, the tattva in course (both statements in the Golden Dawn). */
internal fun momentNow(): Moment = runCatching {
    val eng = AstroEngine(); val z = ZonedDateTime.now(eng.place.zone); val h = eng.currentHour(z); val m = eng.moon(z); val (a, b) = Tattva.now(eng, z)
    Moment("${eng.dayRuler(Daily.planetaryDate(eng, z))} day, hour of ${h.ruler} until ${h.end.format(DateTimeFormatter.ofPattern("h:mm a"))} · Moon ${m.phaseName.lowercase()}, ${m.illuminatedPercent}%, in ${m.sign}", h.ruler, a, b)
}.getOrElse { Moment("", "", null, null) }

/** Angels named for the planets in the crystal rite's own text (Barrett 1801): the plate's four, and Michael and Gabriel again in the note on the hours. */
private val TRITHEMIUS_ANGEL = mapOf("Sun" to "Michael", "Moon" to "Gabriel", "Venus" to "Uriel", "Mercury" to "Raphael")

@Composable
fun ScryingScreen(accent: Color, onBack: () -> Unit, onRitual: ((String) -> Unit)? = null) {
    val ctx = LocalContext.current
    val data = remember { loadScrying(ctx) }
    val udb = remember { UserDb(ctx) }
    val moment = remember { momentNow() }
    val HM = remember { DateTimeFormatter.ofPattern("h:mm a") }
    var speculum by rememberSaveable { mutableStateOf("mirror") }
    var main by remember { mutableStateOf(Tattva.ALL[4]) }
    var sub by remember { mutableStateOf<Tattva.T?>(null) }
    var glow by rememberSaveable { mutableStateOf(true) }
    var mist by rememberSaveable { mutableStateOf(false) }
    var minutes by remember { mutableIntStateOf(20) }
    var intent by rememberSaveable { mutableStateOf("") }
    var gazing by rememberSaveable { mutableStateOf(false) }
    var sat by remember { mutableStateOf<Long?>(null) }               // seconds of the sitting just ended: the record form is open
    var seen by rememberSaveable { mutableStateOf("") }
    var mode by rememberSaveable { mutableStateOf("") }
    var tested by rememberSaveable { mutableStateOf(false) }
    var openMethod by remember { mutableStateOf<String?>(null) }
    var showCrystal by rememberSaveable { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    val past = remember(tick) { runCatching { udb.list().filter { it.kind == "Scrying" } }.getOrDefault(emptyList()) }
    val label = SPECULA.first { it.first == speculum }.second + if (speculum == "tattva") ": " + (sub?.takeIf { it.name != main.name }?.let { "${it.name} of ${main.name}" } ?: main.name) else ""

    if (gazing) GazeView(speculum, main, sub, glow, mist, minutes) { secs -> gazing = false; sat = secs }

    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Scrying", "Mirror · crystal · tattva door", accent, onBack) }
        sat?.let { secs -> item {
            Section("Record the sitting", accent) {
                Text("$label · ${clock(secs)}" + if (intent.isNotBlank()) " · $intent" else "", fontSize = 13.sp, color = Dim)
                OutlinedTextField(seen, { seen = it }, Modifier.fillMaxWidth(), label = { Text("What came, in the order it came") }, minLines = 4)
                Text("How it was seen", fontSize = 12.sp, color = Dim)
                Row(Modifier.horizontalScroll(rememberScrollState())) { listOf("In the glass", "As on a screen before it", "In the mind, with the conviction of seeing").forEach { m ->
                    FilterChip(mode == m, { mode = if (mode == m) "" else m }, { Text(m) }, Modifier.padding(2.dp)) } }
                Text("The three ways Denning and Phillips count as valid (Mysteria Magica, p. 84).", fontSize = 12.sp, color = Dim)
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(tested, { tested = it }); Text("  I tested what appeared (names, signs, letters)", fontSize = 13.sp) }
                Row { Button({
                        udb.add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Scrying", "$label · ${clock(secs)}", intent, moment.line +
                            (moment.tattva24?.let { " · tattva ${it.tattva.name} (24-minute course) / ${moment.tattva120?.tattva?.name} (two-hour course)" } ?: ""),
                            seen + (if (mode.isNotBlank()) "\nSeen: $mode." else "") + (if (tested) "\nTested by names and signs." else ""), ""))
                        sat = null; seen = ""; mode = ""; tested = false; tick++ }) { Text("Save to the record") }
                    TextButton({ sat = null }) { Text("Discard") } }
            } } }
        item {
            Section("The moment", accent) {
                if (moment.line.isNotBlank()) Text(moment.line, fontSize = 14.sp, color = Ink)
                if (moment.hourRuler.isNotBlank()) Text("Trithemius: \"thou must observe the planetary hour; and whatever planet rules in that hour, the angel governing the planet thou shalt call\". " +
                    (TRITHEMIUS_ANGEL[moment.hourRuler]?.let { "For the hour of ${moment.hourRuler} his text names $it." } ?: "For ${moment.hourRuler} the angel is in his table of the hours, a plate in your copy that the text does not spell out."), fontSize = 12.sp, color = Dim)
                moment.tattva24?.let { a -> val b = moment.tattva120!!
                    KV("Tattva in course", "${a.tattva.name} (${a.tattva.element}) until ${a.until.format(HM)}, by the note that each runs twenty-four minutes from sunrise (p. 792)")
                    KV("By the other statement", "${b.tattva.name} (${b.tattva.element}) until ${b.until.format(HM)}, by the text that each runs two hours from sunrise (p. 767)")
                    Text("Regardie's Golden Dawn makes both statements; they are shown side by side, not reconciled. The book advises a tattva in harmony with the time of starting.", fontSize = 12.sp, color = Dim) }
            }
        }
        item {
            Section("The speculum", accent) {
                Row(Modifier.horizontalScroll(rememberScrollState())) { SPECULA.forEach { (k, n) -> FilterChip(speculum == k, { speculum = k }, { Text(n) }, Modifier.padding(2.dp)) } }
                SpeculumPreview(speculum, main, sub, glow, mist, Modifier.fillMaxWidth().height(200.dp).padding(vertical = 6.dp))
                if (speculum == "tattva") {
                    Row(Modifier.horizontalScroll(rememberScrollState())) { Tattva.ALL.forEach { t -> FilterChip(main.name == t.name, { main = t; if (sub?.name == t.name) sub = null }, { Text(t.name) }, Modifier.padding(2.dp)) } }
                    Text("${main.name}: ${main.element}. Symbol: a ${main.colour} ${main.shape}.", fontSize = 13.sp, color = Ink)
                    Text("Charged with (a sub-tattva: the smaller symbol in the centre)", fontSize = 12.sp, color = Dim)
                    Row(Modifier.horizontalScroll(rememberScrollState())) { FilterChip(sub == null, { sub = null }, { Text("None") }, Modifier.padding(2.dp))
                        Tattva.ALL.filter { it.name != main.name }.forEach { t -> FilterChip(sub?.name == t.name, { sub = t }, { Text("${t.name} of ${main.name}") }, Modifier.padding(2.dp)) } }
                    if (main.name == "Akasa") Text("In the Order the egg of Akasa was usually kept back until the Second Order, since no traditional names go with it (p. 775).", fontSize = 12.sp, color = Dim)
                    data?.tattvaSource?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = 12.sp, color = Dim) }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) { Switch(glow, { glow = it }); Text("  Candlelight at the edges", fontSize = 13.sp) }
                    Row(verticalAlignment = Alignment.CenterVertically) { Switch(mist, { mist = it }); Text("  A slow mist in the glass", fontSize = 13.sp) }
                    Text(if (speculum == "mirror") "With both off the glass is plain black: on most phones those pixels are simply dark, like a real black mirror." else "A clear globe on a dark stand, as Barrett describes the crystal.", fontSize = 12.sp, color = Dim)
                }
                Text("Length of the sitting", Modifier.padding(top = 6.dp), fontSize = 12.sp, color = Dim)
                Row(Modifier.horizontalScroll(rememberScrollState())) { listOf(5, 10, 20, 40, 0).forEach { m -> FilterChip(minutes == m, { minutes = m }, { Text(if (m == 0) "Open" else "$m min") }, Modifier.padding(2.dp)) } }
                Text("Denning and Phillips give forty minutes to two hours for mirror work, early morning best, evening next (Mysteria Magica, pp. 83-88); the Golden Dawn keeps first tattva visions brief.", fontSize = 12.sp, color = Dim)
                OutlinedTextField(intent, { intent = it }, Modifier.fillMaxWidth(), label = { Text("What you seek, in your own words (optional)") })
                Button({ sat = null; gazing = true }, Modifier.padding(top = 8.dp)) { Text("Begin the gaze") }
                Text("The whole screen becomes the speculum and stays awake. Tap it to see the time or to end. The app shows nothing in the glass and suggests nothing: what you see is yours, and the record keeps it.", fontSize = 12.sp, color = Dim)
            }
        }
        data?.let { d ->
            item { Text("Methods in your books", Modifier.padding(start = 16.dp, top = 10.dp), color = accent, fontSize = 15.sp, fontFamily = TitleFont) }
            items(d.methods.sortedBy { if (it.speculum == speculum) 0 else 1 }, key = { it.id }) { m ->
                Column(Modifier.fillMaxWidth().clickable { openMethod = if (openMethod == m.id) null else m.id }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(m.name, fontSize = 15.sp, color = Ink); Text(m.source, fontSize = 12.sp, color = Dim)
                    if (openMethod == m.id) {
                        if (m.objective.isNotBlank()) Text(m.objective, Modifier.padding(top = 4.dp), fontSize = 13.sp, fontStyle = FontStyle.Italic, color = Ink)
                        if (m.timing.isNotBlank()) KV("When", m.timing)
                        if (m.materials.isNotBlank()) KV("With", m.materials)
                        m.steps.forEachIndexed { i, s -> Text("${i + 1}. $s", Modifier.padding(vertical = 2.dp), fontSize = 13.sp, color = Ink, lineHeight = 18.sp) }
                        if (m.notes.isNotBlank()) Text(m.notes, Modifier.padding(top = 4.dp), fontSize = 12.sp, color = Dim)
                        Row { TextButton({ SPECULA.firstOrNull { it.first == m.speculum }?.let { speculum = it.first } }) { Text("Use its speculum") }
                            if (onRitual != null) TextButton({ onRitual(m.id) }) { Text("Open the full rite") } }
                        Text("Paraphrased from your copy; pages as cited.", fontSize = 12.sp, color = Dim)
                    }
                }
            }
            if (d.crystalText.isNotBlank()) item {
                Section(d.crystalTitle, accent) {
                    Text(d.crystalSource, fontSize = 12.sp, color = Dim)
                    TextButton({ showCrystal = !showCrystal }) { Text(if (showCrystal) "Hide the text" else "Read the full text") }
                    if (showCrystal) { d.crystalText.split("\n\n").forEach { Text(it, Modifier.padding(vertical = 4.dp), fontSize = 15.sp, lineHeight = 22.sp, fontFamily = BookFont, color = Ink) }
                        TextButton({ copyText(ctx, d.crystalTitle, d.crystalText) }) { Text("Copy") } }
                }
            }
        }
        item {
            Section("Your scrying record", accent) {
                if (past.isEmpty()) EmptyEmblem()
                if (past.isEmpty()) Text("No sittings recorded yet.", fontSize = 13.sp, color = Dim)
                past.take(40).forEach { e -> Column(Modifier.padding(vertical = 5.dp)) {
                    Text("${e.at.replace('T', ' ')} · ${e.title}", fontSize = 13.sp, color = accent)
                    if (e.intent.isNotBlank()) Text(e.intent, fontSize = 12.sp, fontStyle = FontStyle.Italic, color = Ink)
                    if (e.sky.isNotBlank()) Text(e.sky, fontSize = 12.sp, color = Dim)
                    if (e.notes.isNotBlank()) Text(e.notes, fontSize = 13.sp, color = Ink) } }
            }
        }
    }
}
