package net.magnum.arcana

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*
import kotlin.math.*

private val Dim2: androidx.compose.ui.graphics.Color get() = Dim
private val TRUMPS = listOf("The Fool", "The Magician", "The High Priestess", "The Empress", "The Emperor", "The Hierophant", "The Lovers", "The Chariot",
    "Strength (Fortitude)", "The Hermit", "Wheel of Fortune", "Justice", "The Hanged Man", "Death", "Temperance", "The Devil", "The Tower", "The Star",
    "The Moon", "The Sun", "The Last Judgment", "The World")
/** Golden Dawn order: path 19 (Teth, Leo) is Strength and path 22 (Lamed, Libra) is Justice. */
fun trumpForPath(path: Int): String = when (path) { 19 -> "Strength (Fortitude)"; 22 -> "Justice"; else -> TRUMPS.getOrElse(path - 11) { "" } }
private val KEY_COLS = listOf("II", "III", "V", "VI", "XI", "XIII", "XIV", "XCIX", "XIX", "XXXIV", "XXXVIII", "XXXIX", "XL", "XLI", "XLII")

private fun DrawScope.paintSwatch(sw: TreeOfLife.Swatch, center: Offset, r: Float, seed: Int) {
    val cs = sw.colors.map { Color(it) }
    when (sw.pattern) {
        TreeOfLife.Pattern.SOLID -> drawCircle(cs[0], r, center)
        TreeOfLife.Pattern.QUARTERED -> cs.take(4).forEachIndexed { i, c -> drawArc(c, -90f + i * 90f, 90f, true, Offset(center.x - r, center.y - r), Size(2 * r, 2 * r)) }
        TreeOfLife.Pattern.BANDS -> cs.forEachIndexed { i, c -> drawCircle(c, r * (1f - i / cs.size.toFloat()), center) }
        TreeOfLife.Pattern.RAYED -> { drawCircle(cs[0], r, center); for (k in 0 until 16) { val a = k * PI / 8
            drawLine(cs[1 + k % (cs.size - 1)], center, center + Offset((r * cos(a)).toFloat(), (r * sin(a)).toFloat()), r * 0.12f) } }
        TreeOfLife.Pattern.FLECKED -> { drawCircle(cs[0], r, center); val rnd = java.util.Random(seed.toLong())
            repeat(26) { val a = rnd.nextDouble() * 2 * PI; val d = sqrt(rnd.nextDouble()) * r * 0.88
                drawCircle(cs[1 + it % (cs.size - 1)], r * 0.07f, center + Offset((d * cos(a)).toFloat(), (d * sin(a)).toFloat())) } }
    }
}

private fun DrawScope.paintPath(sw: TreeOfLife.Swatch, a: Offset, b: Offset, w: Float) {
    val cs = sw.colors.map { Color(it) }
    drawLine(Color.Black.copy(alpha = 0.6f), a, b, w + 4f, StrokeCap.Round)
    when (sw.pattern) {
        TreeOfLife.Pattern.SOLID -> drawLine(cs[0], a, b, w, StrokeCap.Round)
        TreeOfLife.Pattern.QUARTERED, TreeOfLife.Pattern.BANDS -> { val n = cs.size
            for (i in 0 until n) drawLine(cs[i], a + (b - a) * (i / n.toFloat()), a + (b - a) * ((i + 1) / n.toFloat()), w) }
        TreeOfLife.Pattern.RAYED -> { drawLine(cs[0], a, b, w, StrokeCap.Round); drawLine(cs[1], a, b, w * 0.3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(w * 0.8f, w * 0.6f))) }
        TreeOfLife.Pattern.FLECKED -> { drawLine(cs[0], a, b, w, StrokeCap.Round); val len = (b - a).getDistance(); val steps = (len / (w * 0.9f)).toInt()
            for (i in 1 until steps) { val t = i / steps.toFloat(); val off = if (i % 2 == 0) 0.22f else -0.22f
                val n = Offset(-(b - a).y, (b - a).x) / len; drawCircle(cs[1 + i % (cs.size - 1)], w * 0.13f, a + (b - a) * t + n * (w * off)) } }
    }
}

/** Interactive Tree of Life: tap a Sephirah or a path; colours drawn from Liber 777's four scales. */
@Composable
fun TreeScreen(core: CoreDb, onBack: () -> Unit, onRow: (String, String) -> Unit, onCard: (String) -> Unit) {
    val ctx = LocalContext.current
    var scale by rememberSaveable { mutableStateOf("XV") }
    var sel by remember { mutableIntStateOf(6) }
    val gods = remember(sel) { skinnerGods(core, sel) }
    var showLetters by rememberSaveable { mutableStateOf(true) }
    var flow by rememberSaveable { mutableStateOf("") }   // "" none, "flash" Lightning Flash 1->10, "serpent" Serpent of Wisdom 32->11
    val still = Settings.effects != "full" || reducedMotion()
    val flowT by if (still) remember { mutableFloatStateOf(1f) } else rememberInfiniteTransition(label = "flow").animateFloat(0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "t")
    val alts = remember { core.tarotAlts() }
    val byName = remember { TarotPrefs.courtsByName(ctx) }
    val colours = remember(scale) { (1..32).associateWith { n -> core.t777Row(n.toString()).firstOrNull { it[0] == scale }?.get(2) ?: "" } }
    val queen = remember { (1..32).associateWith { n -> core.t777Row(n.toString()).firstOrNull { it[0] == "XVI" }?.get(2) ?: "" } }
    fun sw(n: Int) = TreeOfLife.swatch(colours[n] ?: "", queen[n])
    val pulse by rememberInfiniteTransition(label = "pulse").animateFloat(0.6f, 1f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "p")
    val row = remember(sel) { if (sel in 1..32) core.t777Row(sel.toString()) else emptyList() }
    val notes = remember(sel) { core.treeNotes(sel) }
    val xs = remember(sel) { if (sel in 1..32) core.xsourceForRow(sel.toString()) else emptyList() }
    val title = if (sel == 0) "Daath (Knowledge)" else if (sel <= 10) "${sel}. ${TreeOfLife.SEPHIROTH[sel - 1]}" else "Path $sel · ${TreeOfLife.letter(sel)}"
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Tree of Life", "Tap a Sephirah or a path · Liber 777 colour scales", onBack = onBack) }
        // art skin: the painted Tree plate, each Sephirah's magical image in its socket; a tap on a socket selects that Sephirah below
        item { net.magnum.ui.TreeOfLifePlate(height = 420.dp, selected = sel.takeIf { it in 1..10 }) { sel = it } }
        item { LazyRow(Modifier.padding(horizontal = 8.dp)) {
            items(TreeOfLife.SCALES) { (c, l) -> FilterChip(scale == c, { scale = c }, { Text(l, fontSize = 12.sp) }, Modifier.padding(2.dp)) }
            item { FilterChip(showLetters, { showLetters = !showLetters }, { Text("Letters", fontSize = 12.sp) }, Modifier.padding(2.dp)) }
            item { FilterChip(flow == "flash", { flow = if (flow == "flash") "" else "flash" }, { Text("Lightning Flash", fontSize = 12.sp) }, Modifier.padding(2.dp)) }
            item { FilterChip(flow == "serpent", { flow = if (flow == "serpent") "" else "serpent" }, { Text("Serpent of Wisdom", fontSize = 12.sp) }, Modifier.padding(2.dp)) } } }
        item {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(8.dp).background(Brush.verticalGradient(listOf(Color(0xFF14112E), Color(0xFF07060F)).map { if (LocalCosmos.current.on) it.copy(alpha = 0.55f) else it }), androidx.compose.foundation.shape.RoundedCornerShape(12.dp))) {
                val wPx = constraints.maxWidth.toFloat()
                val h = 600.dp
                Canvas(Modifier.fillMaxWidth().height(h).pointerInput(scale) {
                    detectTapGestures { p ->
                        val W = size.width.toFloat(); val H = size.height.toFloat()
                        fun pt(n: Int) = TreeOfLife.POS.getValue(n).let { (x, y) -> Offset(W / 2 + x * W * 0.32f, H * 0.07f + y * H * 0.105f) }
                        val r = W * 0.075f
                        val node = (0..10).minByOrNull { (pt(it) - p).getDistance() }!!
                        if ((pt(node) - p).getDistance() < r * 1.25f) { sel = node; return@detectTapGestures }
                        fun segDist(a: Offset, b: Offset): Float { val ab = b - a; val t = (((p - a).x * ab.x + (p - a).y * ab.y) / (ab.x * ab.x + ab.y * ab.y)).coerceIn(0f, 1f); return (a + ab * t - p).getDistance() }
                        TreeOfLife.PATHS.minByOrNull { (_, e) -> segDist(pt(e.first), pt(e.second)) }?.let { (n, e) -> if (segDist(pt(e.first), pt(e.second)) < r * 0.6f) sel = n }
                    } }) {
                    val W = size.width; val H = size.height
                    fun pt(n: Int) = TreeOfLife.POS.getValue(n).let { (x, y) -> Offset(W / 2 + x * W * 0.32f, H * 0.07f + y * H * 0.105f) }
                    val r = W * 0.075f; val pw = r * 0.34f
                    // faint pillars
                    for (x in listOf(-1f, 0f, 1f)) drawLine(Color.White.copy(alpha = 0.04f), Offset(W / 2 + x * W * 0.32f, 0f), Offset(W / 2 + x * W * 0.32f, H), r * 1.6f)
                    TreeOfLife.PATHS.forEach { (n, e) -> val a = pt(e.first); val b = pt(e.second)
                        if (n == sel) drawLine(Gold.copy(alpha = 0.45f * pulse), a, b, pw * 2.4f, StrokeCap.Round)
                        paintPath(sw(n), a, b, pw) }
                    if (showLetters) TreeOfLife.PATHS.forEach { (n, e) -> val m = (pt(e.first) + pt(e.second)) / 2f
                        drawCircle(Color(0xCC0B0A1A), r * 0.32f, m)
                        drawContext.canvas.nativeCanvas.drawText(TreeOfLife.letter(n), m.x, m.y + r * 0.13f, android.graphics.Paint().apply { color = android.graphics.Color.WHITE; textSize = r * 0.42f; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true }) }
                    // Light flowing on the Tree: Lightning Flash (Kether to Malkuth through the ten in order) or the Serpent (paths 32 to 11).
                    if (flow.isNotEmpty()) {
                        val segs: List<Pair<Offset, Offset>> = if (flow == "flash") (1..9).map { k -> Pair(pt(k), pt(k + 1)) }
                            else (32 downTo 11).mapNotNull { n -> TreeOfLife.PATHS[n]?.let { e -> val a = pt(e.first); val b = pt(e.second); if (a.y >= b.y) Pair(a, b) else Pair(b, a) } }
                        val head = flowT * segs.size
                        segs.forEachIndexed { i, (a, b) ->
                            val lit = (head - i).coerceIn(0f, 1f); if (lit <= 0f) return@forEachIndexed
                            val end = a + (b - a) * lit; val col = if (flow == "flash") Color(0xFFFFF2B0) else Color(0xFF7CF5C8)
                            drawLine(col.copy(alpha = 0.18f), a, end, pw * 3.2f, StrokeCap.Round); drawLine(col.copy(alpha = 0.85f), a, end, pw * 0.7f, StrokeCap.Round)
                            if (lit < 1f) drawCircle(Brush.radialGradient(listOf(Color.White, col.copy(alpha = 0.5f), Color.Transparent), end, r * 0.6f), r * 0.6f, end)
                        }
                    }
                    // Daath
                    drawCircle(Color.White.copy(alpha = if (sel == 0) 0.8f else 0.35f), r * 0.85f, pt(0), style = Stroke(3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f))))
                    for (n in 1..10) { val c = pt(n)
                        val own = Color(sw(n).colors[0].toInt() or 0xFF000000.toInt())
                        drawCircle(Brush.radialGradient(listOf(own.copy(alpha = 0.35f), Color.Transparent), c, r * 1.9f), r * 1.9f, c)
                        if (n == sel) drawCircle(Gold.copy(alpha = 0.5f * pulse), r * 1.35f, c)
                        drawCircle(Color.Black, r + 3f, c); paintSwatch(sw(n), c, r, n * 31)
                        drawCircle(if (n == sel) Gold else Color.White.copy(alpha = 0.5f), r, c, style = Stroke(if (n == sel) 5f else 2f))
                        val p = android.graphics.Paint().apply { textSize = r * 0.62f; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true; isFakeBoldText = true
                            val bg = sw(n).colors[0]; val lum = ((bg shr 16 and 0xFF) * 0.3 + (bg shr 8 and 0xFF) * 0.59 + (bg and 0xFF) * 0.11); color = if (lum > 140) android.graphics.Color.BLACK else android.graphics.Color.WHITE }
                        drawContext.canvas.nativeCanvas.drawText("$n", c.x, c.y + r * 0.22f, p)
                        drawContext.canvas.nativeCanvas.drawText(TreeOfLife.SEPHIROTH[n - 1], c.x, c.y + r * 1.55f, android.graphics.Paint().apply { color = 0xFFE3C26B.toInt(); textSize = r * 0.36f; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true })
                    }
                }
            }
        }
        item {
            Section(title) {
                if (sel in 1..10) net.magnum.ui.SephirahPainting(sel, size = 160.dp)   // art skin: its magical image (Skinner, after Liber 777), painted
                if (sel in 11..32) { val e = TreeOfLife.PATHS.getValue(sel)
                    Text("Joins ${TreeOfLife.SEPHIROTH[e.first - 1]} and ${TreeOfLife.SEPHIROTH[e.second - 1]}", fontSize = 13.sp, color = Dim2)
                    val trump = trumpForPath(sel)
                    Row(verticalAlignment = Alignment.Top) {
                        (Decks.image(ctx, trump) ?: gsFor(trump, alts, byName)?.image)?.let { CardImage(it, false, 150.dp, 4, onClick = { onCard(trump) }) }
                        Column(Modifier.padding(start = 12.dp)) {
                            Text(trump, color = Gold, fontSize = 16.sp)
                            alts[trump]?.let { Text(it.gdMeaning, fontSize = 13.sp, lineHeight = 18.sp) }
                            TextButton(onClick = { onCard(trump) }) { Text("Open the card") }
                        }
                    }
                }
                if (sel == 0) Text("Daath is not a Sephirah in the count of ten and has no row in Liber 777; it is drawn dashed. Notes from your books follow.", fontSize = 13.sp, color = Dim2)
                if (sel in 1..32) {
                    Text("Colour scales", color = Gold, fontSize = 14.sp)
                    TreeOfLife.SCALES.forEach { (c, l) -> val v = row.firstOrNull { it[0] == c }?.get(2) ?: ""
                        val s = TreeOfLife.swatch(v, row.firstOrNull { it[0] == "XVI" }?.get(2))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                            Canvas(Modifier.size(26.dp)) { paintSwatch(s, center, size.minDimension / 2, sel * 7 + c.length) }
                            Text("  $l: $v${if (!s.exact) " (colour approximated)" else ""}", fontSize = 13.sp) } }
                    KEY_COLS.forEach { k -> row.firstOrNull { it[0] == k && it[2].isNotBlank() }?.let { KV(it[1], it[2]) } }
                    TextButton(onClick = { onRow(sel.toString(), title) }) { Text("Full Liber 777 row") }
                }
            }
        }
        if (xs.isNotEmpty()) item { Section("Skinner first · compared with Liber 777") {
            xs.forEach { x -> Column(Modifier.padding(vertical = 4.dp)) {
                Text("${x[0]} · ${x[3]}", fontSize = 12.sp, color = Dim2)
                Text(x[4], fontSize = 14.sp)
                if (x[8] != "same") Text("777: ${x[6]}", fontSize = 13.sp, color = Dim2)
                Text(agreeMark(x[8]) + " · Skinner p. ${x[5]} · 777 p. ${x[7]}", fontSize = 12.sp, color = agreeColor(x[8])) } }
        } }
        val nat = gods.filter { it[0].startsWith("N") }
        if (nat.isNotEmpty()) item { Section("Animals, plants, stones and perfumes (Skinner N)") {
            nat.forEach { g -> KV(g[1].substringAfter(' ').trimEnd('.'), g[2]) }
            Text("Skinner, book p. ${nat.map { it[3] }.distinct().joinToString(", ")}. Correspondences only; some plants named are poisonous.", fontSize = 12.sp, color = Dim2) } }
        val zones = gods.filter { it[0].startsWith("Z") }
        if (zones.isNotEmpty()) item { Section("Body, soul and subtle anatomy (Skinner Z)") {
            zones.forEach { g -> KV(g[1].substringAfter(' ').trimEnd('.'), g[2]) }
            Text("Skinner, book p. ${zones.map { it[3] }.distinct().joinToString(", ")}. Traditional attributions, not medical information.", fontSize = 12.sp, color = Dim2) } }
        val grades = gods.filter { it[0].startsWith("O") }
        if (grades.isNotEmpty()) item { Section("Grades, passwords and attainments (Skinner O)") {
            grades.forEach { g -> KV(g[1].substringAfter(' ').trimEnd('.'), g[2]) }
            Text("Skinner, book p. ${grades.map { it[3] }.distinct().joinToString(", ")}. Golden Dawn and A.A. grade names differ at 2°=9° (Theoricus / Zelator): both shown.", fontSize = 12.sp, color = Dim2) } }
        val kab = gods.filter { it[0].startsWith("K") }
        if (kab.isNotEmpty()) item { Section("Names, palaces, heavens, earths and hells (Skinner K)") {
            kab.forEach { g -> KV(g[1].substringAfter(' ').trimEnd('.'), g[2]) }
            Text("Skinner, book p. ${kab.map { it[3] }.distinct().joinToString(", ")}. Hebrew-letter columns are not shown yet.", fontSize = 12.sp, color = Dim2) } }
        if (gods.any { it[0].startsWith("P") }) item { Section("Gods of the pantheons on this ${if (sel in 1..10) "Sephirah" else "path"} (Skinner P)") {
            gods.filter { it[0].startsWith("P") }.forEach { g -> KV(g[1].substringAfter(' ').trimEnd('.'), g[2]) }
            Text("Skinner, Complete Magician's Tables, book p. ${gods.filter { it[0].startsWith("P") }.map { it[3] }.distinct().joinToString(", ")}. Attribution is correspondence, not identity.", fontSize = 12.sp, color = Dim2) } }
        if (notes.isNotEmpty()) notes.groupBy { it[0] }.forEach { (src, ns) -> item {
            Section(src) { ns.forEach { n -> KV(n[1], n[2] + if (n[3].isNotBlank()) " (p. ${n[3]})" else "") }
                Text("Paraphrased from your copy.", fontSize = 12.sp, color = Dim2) }
        } }
        item { Text("Colours: Liber 777 cols. XV–XVIII (1909, public domain); the painted tints are an approximation of the named colours. Paths and letters: the Golden Dawn arrangement, checked against 777 col. XII and Greer's text. " +
            "Where Greer and Cicero differ (e.g. archangels of Hod and Tiphareth, place of Daath), both are shown.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim2) }
    }
}

private val SIGNS12 = net.magnum.core.SIGNS
private val SIGN_GLYPH = listOf("♈\uFE0E", "♉\uFE0E", "♊\uFE0E", "♋\uFE0E", "♌\uFE0E", "♍\uFE0E", "♎\uFE0E", "♏\uFE0E", "♐\uFE0E", "♑\uFE0E", "♒\uFE0E", "♓\uFE0E")

/** Liber 963, The Treasure-House of Images: the chapter of the rising sign (as the book directs), the Sun's sign, or the Unification. */
@Composable
fun TreasureScreen(core: CoreDb, onBack: () -> Unit) {
    val chapters = remember { core.treasure() }
    val rising = SIGNS12[(Natal.ASC / 30).toInt() % 12]
    val sunSign = remember { runCatching { val e = AstroEngine(); SIGNS12[e.decanIndex(e.time(java.time.ZonedDateTime.now(e.place.zone))) / 3] }.getOrDefault(rising) }
    var sign by remember { mutableStateOf(rising) }
    val key = if (sign == "Unity") chapters.keys.firstOrNull { it.startsWith("Unity") } ?: sign else sign
    val ch = chapters[key]
    val pair = ch?.get(4).orEmpty().split(" on ").map { it.trim().lowercase().replace('-', ' ') }
    val fg = pair.getOrNull(0)?.let { TreeOfLife.colour(it) }?.let { Color(it) } ?: Gold
    val bg = pair.getOrNull(1)?.let { TreeOfLife.colour(it) }?.let { Color(it) } ?: Raised
    val verses = remember(key) { runCatching { org.json.JSONArray(ch?.get(2) ?: "[]").let { a -> (0 until a.length()).map { a.getString(it) } } }.getOrDefault(emptyList()) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Treasure-House of Images", "Liber 963 · Crowley and Fuller, 1910", onBack = onBack) }
        item { LazyRow(Modifier.padding(horizontal = 8.dp)) {
            item { FilterChip(sign == rising, { sign = rising }, { Text("Rising: $rising") }, Modifier.padding(2.dp)) }
            item { FilterChip(sign == sunSign && sunSign != rising, { sign = sunSign }, { Text("Sun: $sunSign") }, Modifier.padding(2.dp)) }
            item { FilterChip(sign == "Unity", { sign = "Unity" }, { Text("Unification") }, Modifier.padding(2.dp)) }
            items(SIGNS12) { s -> FilterChip(sign == s, { sign = s }, { Text("${SIGN_GLYPH[SIGNS12.indexOf(s)]} $s") }, Modifier.padding(2.dp)) } } }
        if (ch == null) item { Text("Chapter not found.", Modifier.padding(16.dp)) } else {
            item {
                Box(Modifier.fillMaxWidth().padding(10.dp).background(Brush.radialGradient(listOf(fg.copy(alpha = 0.55f), bg.copy(alpha = 0.85f), Night)), androidx.compose.foundation.shape.RoundedCornerShape(16.dp)).padding(18.dp)) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        if (sign != "Unity") Text(SIGN_GLYPH[SIGNS12.indexOf(sign)], fontSize = 56.sp, color = fg)
                        Text(ch[0], fontSize = 20.sp, fontFamily = TitleFont, color = Color.White)
                        if (ch[4].isNotBlank()) Text("Colours (Fig. 2): ${ch[4]}", fontSize = 12.sp, color = Color.White.copy(alpha = 0.8f))
                    }
                }
            }
            item { Text(ch[1], Modifier.padding(horizontal = 18.dp), fontSize = 13.sp, color = Dim2, fontStyle = FontStyle.Italic) }
            items(verses.size) { i -> Row(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text("${i + 1}", color = Gold, fontSize = 13.sp, modifier = Modifier.width(26.dp))
                Text(verses[i], fontSize = 16.sp, lineHeight = 24.sp, fontFamily = BookFont) } }
            item { Text(ch[3], Modifier.padding(16.dp), fontSize = 16.sp, lineHeight = 24.sp, fontFamily = BookFont, color = Gold) }
            item { Text("Liber 963 (The Equinox I:3, 1910; public domain), pp. ${ch[5]}. The book directs the student to learn the chapter of the sign rising at birth, or the Unification if it is not known; " +
                "your rising sign is taken from your chart. The Sun's sign is an extra option of this app. Your file is labelled 913; the text calls itself 963.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim2) }
        }
    }
}

private val HEB_NAMES = listOf("Aleph","Beth","Gimel","Daleth","He","Vav","Zayin","Cheth","Teth","Yod","Kaph","Lamed","Mem","Nun","Samekh","Ayin","Peh","Tzaddi","Qoph","Resh","Shin","Tau")
private val PATH_ATTR = mapOf(11 to "Air", 12 to "Mercury", 13 to "Moon", 14 to "Venus", 15 to "Aries", 16 to "Taurus", 17 to "Gemini", 18 to "Cancer", 19 to "Leo", 20 to "Virgo",
    21 to "Jupiter", 22 to "Libra", 23 to "Water", 24 to "Scorpio", 25 to "Sagittarius", 26 to "Capricorn", 27 to "Mars", 28 to "Aquarius", 29 to "Pisces", 30 to "Sun", 31 to "Fire", 32 to "Saturn")
/** Skinner's P tables for a Sephirah (1-10) or path (11-32), using the entity names of the Skinner records. */
private fun skinnerGods(core: CoreDb, sel: Int): List<List<String>> {
    if (sel !in 1..32) return emptyList()
    val ent = if (sel <= 10) "Sephirah $sel ${TreeOfLife.SEPHIROTH[sel - 1]} (path $sel)" else "${PATH_ATTR[sel]} (path $sel, ${HEB_NAMES[sel - 11]})"
    return core.skinnerFor(ent).filter { it[0].startsWith("P") || it[0].startsWith("N") || it[0].startsWith("O") || it[0].startsWith("Z") || (it[0].startsWith("K") && (it[0].drop(1).toIntOrNull() ?: 0) >= 55) }
}
