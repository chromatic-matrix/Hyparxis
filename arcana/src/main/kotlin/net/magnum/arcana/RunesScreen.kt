package net.magnum.arcana

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.combinedClickable

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

val RunicFont = FontFamily(Font(net.magnum.ui.R.font.noto_runic))
private val AETT_COLOR = listOf(Gold, Color(0xFF46A6B9), Color(0xFFD84343))   // gold, Blueshift, red: display colours only

/** Skinner's rows (L35-L37) and the mined books' rows for a rune, Skinner first. */
private fun runeRows(core: CoreDb, r: Runes.Rune): Pair<List<List<String>>, List<List<String>>> {
    val sk = Runes.names(r).firstNotNullOfOrNull { n -> core.skinnerFor("Elder Futhark rune $n").takeIf { it.isNotEmpty() } } ?: emptyList()
    val th = (runCatching { core.minedCorrespondences("ARCHIVE-BOOK-NOR-0008", "Rune ") }.getOrDefault(emptyList()) +
        runCatching { core.minedCorrespondences("ARCHIVE-BOOK-NOR-0017", "Rune ") }.getOrDefault(emptyList()))
        .filter { row -> Runes.names(r).any { n -> row[0].equals("Rune $n", true) || row[0].startsWith("Rune $n ", true) } }
    return sk to th
}

/** The Elder Futhark as a wheel of three aettir; tap a rune to open it. */
data class WheelRune(val glyph: String, val name: String, val aett: Int)

@Composable
fun RuneWheel(selected: Int?, items: List<WheelRune> = Runes.FUTHARK.map { WheelRune(it.glyph, it.name, it.aett) }, onPick: (Int) -> Unit) {
    val still = Settings.effects != "full" || reducedMotion()
    val spin by if (still) remember { mutableFloatStateOf(0f) } else rememberInfiniteTransition(label = "wheel").animateFloat(0f, 360f, infiniteRepeatable(tween(240_000, easing = LinearEasing)), label = "spin")
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f).padding(12.dp)) {
        val d = constraints.maxWidth.toFloat(); val c = d / 2f; val rad = d * 0.40f
        val dens = LocalDensity.current
        val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
        Canvas(Modifier.fillMaxSize()) {
            // a carved ring of stone compartments between gold fillets, a night of stars and a star of the wheel's number inside
            val o = Offset(c, c); val out = rad * 1.17f; val inn = rad * 0.83f
            drawCircle(Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.6f), Color.Transparent), o, out * 1.12f), out * 1.12f, o)
            drawCircle(Jewel.gold(Offset(c - out, c - out), Offset(c + out, c + out)), out, o); drawCircle(Color(0xFF14110F), out - rad * 0.03f, o)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF3A3129), Color(0xFF26201C), Color(0xFF15120F)), o, out), out - rad * 0.035f, o)
            for (i in items.indices) { val a = Math.toRadians(-90.0 + spin + i * 360.0 / items.size); val e = Offset(cos(a).toFloat(), sin(a).toFloat())
                drawLine(Color.Black.copy(alpha = 0.7f), o + e * inn + Offset(1.5f, 1.5f), o + e * (out - rad * 0.035f) + Offset(1.5f, 1.5f), rad * 0.018f); drawLine(StyleBible.GoldBody, o + e * inn, o + e * (out - rad * 0.035f), rad * 0.011f) }
            drawCircle(Jewel.gold(Offset(c + inn, c + inn), Offset(c - inn, c - inn)), inn, o); drawCircle(Color(0xFF0A0E18), inn - rad * 0.028f, o)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF1E3350), Color(0xFF0E1626), Color(0xFF080B12)), o, inn), inn - rad * 0.03f, o)
            val ri = inn - rad * 0.06f; val pts = List(items.size) { i -> val a = Math.toRadians(-90.0 + spin + i * 360.0 / items.size); o + Offset(cos(a).toFloat(), sin(a).toFloat()) * ri }
            for (i in pts.indices) { drawLine(StyleBible.GoldLight.copy(alpha = 0.28f), pts[i], pts[(i + items.size / 3) % items.size], 1.2f); drawCircle(StyleBible.GoldLight, rad * 0.012f, pts[i]) }
            val step0 = 360f / items.size
            for (a in 0..2) { val first = items.indexOfFirst { it.aett == a }; val cnt = items.count { it.aett == a }
                drawArc(AETT_COLOR[a].copy(alpha = 0.55f), -90f + spin + first * step0 + 2f, cnt * step0 - 4f, false, Offset(c - rad * 1.12f, c - rad * 1.12f), Size(rad * 2.24f, rad * 2.24f), style = Stroke(3f)) }
            drawCircle(Color.White.copy(alpha = 0.12f), rad * 0.62f, Offset(c, c), style = Stroke(1.5f))
        }
        val step = 360.0 / items.size
        items.forEachIndexed { i, r ->
            val ang = Math.toRadians((-90.0 + spin + i * step + step / 2)); val x = c + rad * cos(ang).toFloat(); val y = c + rad * sin(ang).toFloat()
            val sz = with(dens) { 34.dp.toPx() }
            Box(Modifier.offset { IntOffset((x - sz / 2).roundToInt(), (y - sz / 2).roundToInt()) }.size(34.dp)
                .background(if (selected == i) AETT_COLOR[r.aett].copy(alpha = 0.35f) else Color.Transparent, CircleShape).clickable { haptic.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress); onPick(i) }, contentAlignment = Alignment.Center) {
                Text(r.glyph, fontFamily = RunicFont, fontSize = 22.sp, color = Color(0xFFFFF3D6),
                    style = TextStyle(shadow = Shadow(AETT_COLOR[r.aett], Offset.Zero, 14f)))
            }
        }
        Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
            val r = selected?.let { items.getOrNull(it) }
            Text(r?.glyph ?: items.take(6).joinToString("") { it.glyph }, fontFamily = RunicFont, fontSize = if (r != null) 64.sp else 22.sp, color = Color.White,
                style = TextStyle(shadow = Shadow(r?.let { AETT_COLOR[it.aett] } ?: Gold, Offset.Zero, 28f)))
            Text(r?.name ?: if (items.size == 16) "Younger Futhark" else "Elder Futhark", fontFamily = TitleFont, fontSize = 15.sp, color = Gold)
        }
    }
}

@Composable
fun RunesScreen(core: CoreDb, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var sel by remember { mutableStateOf<Int?>(null) }
    var tab by remember { mutableIntStateOf(0) }
    var younger by rememberSaveable { mutableStateOf(false) }
    val yRows = remember { runCatching { core.minedCorrespondences("ARCHIVE-BOOK-NOR-0017", "Rune (Younger) ") }.getOrDefault(emptyList()) }
    LazyColumn(Modifier.fillMaxSize().background(Base), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Runes", "Elder Futhark · Skinner L35-L40 first, then Thorsson", onBack = onBack) }
        item { TabRow(tab, containerColor = Color.Transparent) { listOf("Wheel", "Cast", "Write").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } } }
        if (tab == 0) item { RunicAstrologySection() }      // on the Wheel tab only, so the Cast and Write tabs keep their layout
        when (tab) {
            0 -> {
                item { Row(Modifier.padding(horizontal = 12.dp)) { FilterChip(!younger, { younger = false; sel = null }, { Text("Elder Futhark · 24") }); Spacer(Modifier.width(8.dp))
                    FilterChip(younger, { younger = true; sel = null }, { Text("Younger Futhark · 16") }) } }
                if (younger) {
                    item { RuneWheel(sel, Runes.YOUNGER.map { WheelRune(it.glyph, it.name, it.aett) }) { sel = it } }
                    sel?.let { i -> val y = Runes.YOUNGER[i]; val rows = yRows.filter { it[0] == "Rune (Younger) ${y.id}" }
                        item { Section("${y.n}. ${y.name}  ${y.glyph}") {
                            KV("Unicode", "U+%04X (long-branch form)".format(y.glyph.codePointAt(0)))
                            rows.forEach { KV(it[1].removeSuffix(" (Thorsson)"), it[2]) }
                            Text("Thorsson, Northern Magic, paraphrased (rune-poem originals are the Old Norwegian and Old Icelandic texts, restored from OCR: check diacritics against an edition); pp. ${rows.map { it[3] }.distinct().take(6).joinToString(", ")}.", fontSize = 12.sp, color = Dim) } }
                    }
                    if (sel == null) item { Text("The Viking-age row of 16 runes, as Thorsson's Northern Magic teaches it. Aettir: fé to kaun, hagall to sól, týr to ýr.", Modifier.padding(16.dp), fontSize = 13.sp, color = Dim) }
                } else {
                item { RuneWheel(sel) { sel = it } }
                sel?.let { i -> val r = Runes.FUTHARK[i]; val (sk, th) = runeRows(core, r)
                    item { net.magnum.ui.FlowPicture("rune__" + r.name.lowercase().filter { it in 'a'..'z' }) }
                    item { Section("${r.n}. ${r.name}  ${r.glyph}") {
                        KV("Aett", "${Runes.AETTIR[r.aett]}, rune ${r.inAett} of 8"); KV("Sound", r.sound); KV("Unicode", "U+%04X RUNIC LETTER %s".format(r.glyph.codePointAt(0), r.unicodeName))
                    } }
                    if (sk.isNotEmpty()) item { Section("Skinner's tables") { sk.forEach { KV("${it[0]} ${it[1]}", it[2]) }; Text("Skinner, Complete Magician's Tables, p. ${sk.first()[3]}", fontSize = 12.sp, color = Dim) } }
                    if (th.isNotEmpty()) item { Section("Thorsson (Futhark; Northern Magic)") { th.forEach { KV(it[1], it[2]) }; Text("Paraphrased; pp. ${th.map { it[3] }.distinct().take(6).joinToString(", ")}. Thorsson's own system where he says so.", fontSize = 12.sp, color = Dim) } }
                    else item { Text("Thorsson's Elder Futhark readings come from his Futhark (being mined); Northern Magic is built on the Younger row.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
                }
                if (sel == null) item { Text("Tap a rune. The three arcs are the aettir: Freyr's, Hagal's and Tyr's.", Modifier.padding(16.dp), fontSize = 13.sp, color = Dim) }
                }
            }
            1 -> item { RuneCast(core, ctx) }
            else -> item { RuneWriter() }
        }
    }
}

@Composable
private fun RuneCast(core: CoreDb, ctx: android.content.Context) {
    var n by remember { mutableIntStateOf(3) }; var rev by rememberSaveable { mutableStateOf(false) }
    var drawn by remember { mutableStateOf<List<Runes.Drawn>>(emptyList()) }
    var q by rememberSaveable { mutableStateOf("") }; var saved by rememberSaveable { mutableStateOf(false) }
    val spreads = remember { listOf("ARCHIVE-BOOK-NOR-0008", "ARCHIVE-BOOK-NOR-0017").flatMap { a -> runCatching { core.minedCorrespondences(a, "Rune spread ") }.getOrDefault(emptyList()) } }
    Section("Cast the runes") {
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), label = { Text("Question (optional)") })
        Row { listOf(1, 3, 9).forEach { k -> FilterChip(n == k, { n = k }, { Text("$k") }, Modifier.padding(2.dp)) }
            Spacer(Modifier.width(8.dp)); FilterChip(rev, { rev = !rev }, { Text("Murkstaves (reversed)") }) }
        val pool = rememberPool(); var poolTick by remember { mutableIntStateOf(0) }
        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center) {
            HoldToCast(pool, if (drawn.isEmpty()) "Hold with the question in mind, release to draw" else "Hold and release to draw again") { drawn = Runes.draw(n, rev, pool); saved = false; poolTick++ } }
        PoolLine(pool, poolTick)
        var byHand by rememberSaveable { mutableStateOf(false) }
        TextButton({ byHand = !byHand; if (byHand) { drawn = emptyList(); saved = false } }) { Text(if (byHand) "Done entering my own runes" else "I drew my own runes: enter them") }
        if (byHand) { Text("Tap each rune in the order drawn; long-press for a murkstave (reversed).", fontSize = 12.sp, color = Dim)
            FlowRowRunes { Runes.FUTHARK.filter { r -> drawn.none { it.rune == r } }.forEach { r ->
                Text(r.glyph, Modifier.padding(4.dp).combinedClickableCompat({ drawn = drawn + Runes.Drawn(r, false); saved = false }, { drawn = drawn + Runes.Drawn(r, true); saved = false }).padding(6.dp),
                    fontFamily = RunicFont, fontSize = 28.sp, color = Color.White) } }
            if (drawn.isNotEmpty()) TextButton({ drawn = drawn.dropLast(1) }) { Text("Remove last") } }
        if (drawn.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), horizontalArrangement = Arrangement.Center) {
                drawn.forEach { d -> Text(d.rune.glyph, Modifier.padding(4.dp).rotate(if (d.reversed) 180f else 0f), fontFamily = RunicFont, fontSize = if (drawn.size > 3) 30.sp else 48.sp,
                    color = Color.White, style = TextStyle(shadow = Shadow(AETT_COLOR[d.rune.aett], Offset.Zero, 22f))) }
            }
            drawn.forEachIndexed { i, d -> KV("${i + 1}", d.rune.name + if (d.reversed) " (murkstave)" else "") }
            TextButton(enabled = !saved, onClick = {
                UserDb(ctx).add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Runes", q.ifBlank { "Rune cast" }, if (byHand) "${drawn.size} runes, own set, entered by hand" else "$n runes",
                    "", drawn.joinToString(" · ") { it.rune.name + if (it.reversed) " (murkstave)" else "" }, "")); saved = true }) { Text(if (saved) "Saved to journal" else "Save to journal") }
        }
        if (spreads.isNotEmpty()) { Text("Layouts in Thorsson", Modifier.padding(top = 8.dp), fontSize = 13.sp, color = Gold); spreads.take(30).forEach { KV(it[0].removePrefix("Rune spread "), it[2]) } }
        Text("The staves come out of the bag one at a time at the instant you release, no stave twice; the draw takes in your touch and the phone's movement in your hand. With murkstaves on, a stave lies either way up as it comes, except the nine that look the same either way (Gebo, Hagalaz, Naudhiz, Isa, Jera, Eihwaz, Sowilo, Ingwaz, Dagaz), which cannot be reversed.", fontSize = 12.sp, color = Dim)
    }
}

@Composable
private fun RuneWriter() {
    var t by rememberSaveable { mutableStateOf("") }
    Section("Write in runes") {
        OutlinedTextField(t, { t = it }, Modifier.fillMaxWidth(), label = { Text("Name or word") })
        if (t.isNotBlank()) Text(Runes.write(t), Modifier.padding(vertical = 12.dp), fontFamily = RunicFont, fontSize = 34.sp, color = Color.White,
            style = TextStyle(shadow = Shadow(Gold, Offset.Zero, 18f)))
        Text("A modern letter-for-letter convention (th = Thurisaz, ng = Ingwaz, c/k/q = Kenaz, x = Kenaz + Sowilo, y = Jera, v = Uruz, z = Elhaz). Historical inscriptions spelled by sound, not by letters.", fontSize = 12.sp, color = Dim)
    }
}

/** Statement sigil: a modern method (see core StatementSigil), drawn as light on the 25-letter grid. */
@Composable
fun StatementSigilScreen(onBack: () -> Unit) {
    net.magnum.ui.SigilHooks.screen?.let { it(onBack); return }
    val ctx = LocalContext.current
    var text by rememberSaveable { mutableStateOf("") }; var showGrid by rememberSaveable { mutableStateOf(true) }; var saved by rememberSaveable { mutableStateOf(false) }
    val cells = remember(text) { StatementSigil.cells(text) }
    val still = Settings.effects != "full" || reducedMotion()
    // drawn once, then it holds still (owner, 21 Dec 2026)
    val anim = remember { androidx.compose.animation.core.Animatable(1f) }
    LaunchedEffect(text, still) { if (still) anim.snapTo(1f) else { anim.snapTo(0f); anim.animateTo(1f, tween(3500, easing = LinearEasing)) } }
    val draw = anim.value
    val tint = LocalCosmos.current.let { if (it.on) Color(net.magnum.core.Palette.hourColour(it.hour, it.next, it.fraction).toInt()) else Gold }
    LazyColumn(Modifier.fillMaxSize().background(Base), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Statement sigil", "Modern letter method · not a historical seal", onBack = onBack) }
        item { Section("Your statement") {
            OutlinedTextField(text, { text = it; saved = false }, Modifier.fillMaxWidth(), label = { Text("e.g. My will is strong") })
            if (text.isNotBlank()) KV("Letters kept", StatementSigil.reduce(text).ifBlank { "none" })
            FilterChip(showGrid, { showGrid = !showGrid }, { Text("Show grid") })
        } }
        if (cells.isNotEmpty()) item {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).padding(24.dp)) {
                Canvas(Modifier.magnify("Statement sigil", "Sigil").fillMaxSize()) {
                    val s = size.width / 5f; fun p(c: Pair<Int, Int>) = Offset((c.first + 0.5f) * s, (c.second + 0.5f) * s)
                    if (showGrid) StatementSigil.GRID.forEachIndexed { i, ch -> drawContext.canvas.nativeCanvas.drawText(if (ch == 'I') "I/J" else "$ch", (i % 5 + 0.5f) * s, (i / 5 + 0.5f) * s + 10f,
                        android.graphics.Paint().apply { color = 0x55FFFFFF; textSize = s * 0.28f; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true }) }
                    val upto = draw * (cells.size - 1).coerceAtLeast(1)
                    for (i in 0 until cells.size - 1) { val f = (upto - i).coerceIn(0f, 1f); if (f <= 0f) break
                        val a = p(cells[i]); val b = a + (p(cells[i + 1]) - a) * f
                        drawLine(tint.copy(alpha = 0.25f), a, b, 18f, androidx.compose.ui.graphics.StrokeCap.Round); drawLine(Color.White, a, b, 4f, androidx.compose.ui.graphics.StrokeCap.Round) }
                    drawCircle(Color.White, 10f, p(cells.first()), style = Stroke(4f))
                    if (cells.size > 1 && draw >= 0.999f) { val e = p(cells.last()); val d = e - p(cells[cells.size - 2]); val n = Offset(-d.y, d.x) / d.getDistance().coerceAtLeast(1f) * 16f
                        drawLine(Color.White, e - n, e + n, 4f) }
                }
            }
        }
        if (cells.isNotEmpty()) item { TextButton(enabled = !saved, onClick = {
            UserDb(ctx).add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Sigil", text, "statement sigil", "", StatementSigil.reduce(text), "")); saved = true }) { Text(if (saved) "Saved to journal" else "Save to journal") } }
        item { Text("Method: capitals only, accents and spaces removed, vowels dropped, each letter kept once, then joined on a 5×5 grid (I and J share a cell). Circle = start, bar = end. Same result as your Confluence One prototype.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
    }
}

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun FlowRowRunes(content: @Composable () -> Unit) = androidx.compose.foundation.layout.FlowRow(Modifier.fillMaxWidth()) { content() }

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableCompat(onClick: () -> Unit, onLong: () -> Unit): Modifier = this.combinedClickable(onClick = onClick, onLongClick = onLong)
