package net.magnum.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Kamea
import org.json.JSONObject
import kotlin.math.cos
import kotlin.math.sin

data class CubeLetter(val letter: String, val cls: String, val attribution: String, val position: String, val kind: String, val dirs: List<String>, val tarot: String)
fun loadCube(ctx: android.content.Context): List<CubeLetter> = runCatching {
    val a = JSONObject(ctx.assets.open("cube_of_space.json").bufferedReader().use { it.readText() }).getJSONArray("letters")
    (0 until a.length()).map { a.getJSONObject(it) }.map { o -> CubeLetter(o.getString("letter"), o.getString("class"), o.getString("attribution"), o.getString("position"), o.getString("kind"),
        o.getJSONArray("dirs").let { d -> (0 until d.length()).map { d.getString(it) } }, o.optString("tarot")) }
}.getOrDefault(emptyList())

object CubeState { val open = mutableStateOf(false); val sel = mutableStateOf<String?>(null); fun reset() { open.value = false; sel.value = null } }

private val AXIS = mapOf("east" to Triple(1.0, 0.0, 0.0), "west" to Triple(-1.0, 0.0, 0.0), "above" to Triple(0.0, 1.0, 0.0), "below" to Triple(0.0, -1.0, 0.0),
    "south" to Triple(0.0, 0.0, 1.0), "north" to Triple(0.0, 0.0, -1.0))

/** The two end points of a letter's place on the cube, in cube coordinates (-1..1). */
fun cubeSegment(c: CubeLetter): Pair<Triple<Double, Double, Double>, Triple<Double, Double, Double>> {
    fun add(a: Triple<Double, Double, Double>, b: Triple<Double, Double, Double>) = Triple(a.first + b.first, a.second + b.second, a.third + b.third)
    return when (c.kind) {
        "edge" -> { val f = add(AXIS.getValue(c.dirs[0]), AXIS.getValue(c.dirs[1])); val free = listOf(0, 1, 2).first { i -> listOf(f.first, f.second, f.third)[i] == 0.0 }
            fun with(v: Double) = when (free) { 0 -> f.copy(first = v); 1 -> f.copy(second = v); else -> f.copy(third = v) }
            with(-1.0) to with(1.0) }
        "interior axis" -> AXIS.getValue(c.dirs[0]) to AXIS.getValue(c.dirs[1])
        "face" -> AXIS.getValue(c.dirs[0]).let { it to it }
        else -> Triple(0.0, 0.0, 0.0) to Triple(0.0, 0.0, 0.0)
    }
}

/** The Cube of Space: drag to turn it; tap a letter to light its place, with its attribution and Tarot key. */
@Composable
fun CubeOfSpaceScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val cube = remember { loadCube(ctx) }
    var sel by CubeState.sel
    var yaw by remember { mutableFloatStateOf(0.6f) }; var pitch by remember { mutableFloatStateOf(0.45f) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Cube of Space", "The 22 letters on the cube (Townley, after Sefer Yetzirah)", accent, onBack) }
        if (cube.isEmpty()) { item { Section("Not available", accent) { Text("The cube table is missing from this build.") } }; return@LazyColumn }
        item { Section("The cube", accent) {
            val ink = Ink; val dim = Dim
            val cctx = LocalContext.current; val stones = remember { STONE.keys.associateWith { k -> runCatching { cctx.assets.open("cube/$k.webp").use { android.graphics.BitmapFactory.decodeStream(it) } }.getOrNull() } }
            var glass by remember { mutableStateOf(false) }
            Canvas(Modifier.fillMaxWidth().aspectRatio(1f).pointerInput(Unit) { detectDragGestures { _, d -> yaw += d.x / 220f; pitch = (pitch + d.y / 220f).coerceIn(-1.4f, 1.4f) } }
                .semantics { contentDescription = "Cube of Space" + (sel?.let { ", $it highlighted" } ?: "") }) {
                drawSolidCube(cube.map { l -> val (p, q) = cubeSegment(l); CubePart(l.letter, Kamea.HEBREW.firstOrNull { it.name == l.letter }?.glyph ?: l.letter.take(1), l.kind, l.attribution, p, q) }, yaw.toDouble(), pitch.toDouble(), glass, sel, accent, stones)
            }
            Row(Modifier.padding(bottom = 6.dp)) { FilterChip(!glass, { glass = false }, { Text("Solid stone") }, Modifier.padding(end = 6.dp)); FilterChip(glass, { glass = true }, { Text("Clear, to see within") }) }
            Text("Drag to turn the cube. Edges: the 12 simple letters; faces: the doubles; dashed axes: the mothers; the centre: Tav.", fontSize = 12.sp, color = dim)
            Row(Modifier.horizontalScroll(rememberScrollState())) { cube.forEach { l -> FilterChip(sel == l.letter, { sel = if (sel == l.letter) null else l.letter }, { Text(l.letter) }, Modifier.padding(2.dp)) } }
        } }
        cube.firstOrNull { it.letter == sel }?.let { l -> item { Section("${Kamea.HEBREW.firstOrNull { it.name == l.letter }?.glyph ?: ""} ${l.letter}", accent) {
            KV("Class", l.cls); KV("Attribution", l.attribution); KV("Place on the cube", l.position); if (l.tarot.isNotBlank()) KV("Tarot key", l.tarot) } } }
        item { Text("Kevin Townley, The Cube of Space (1993), pp. 29-35 and 98-100, paraphrased; Tarot keys as he uses Paul Foster Case's attributions.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

internal class CubePart(val name: String, val glyph: String, val kind: String, val attribution: String, val a: Triple<Double, Double, Double>, val b: Triple<Double, Double, Double>)
private val STONE = mapOf("Mercury" to 0xFFD9B23A, "Moon" to 0xFF3F6FC4, "Venus" to 0xFF1F8A55, "Jupiter" to 0xFF6B3FA0, "Mars" to 0xFFB3262B, "Sun" to 0xFFD9772B, "Saturn" to 0xFF2E2F6E)

/** The cube as a solid thing in perspective: six stone faces in the colours of their planets with the letter cut in, gold beams for the twelve edges, the mothers and Tav within. */
internal fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSolidCube(parts: List<CubePart>, yaw: Double, pitch: Double, glass: Boolean, sel: String?, accent: Color, stones: Map<String, android.graphics.Bitmap?> = emptyMap()) {
    val s = size.minDimension * 0.235f; val cx = size.width / 2; val cy = size.height / 2
    fun turn(p: Triple<Double, Double, Double>): Triple<Double, Double, Double> { val x = p.first * cos(yaw) + p.third * sin(yaw); val z = -p.first * sin(yaw) + p.third * cos(yaw)
        return Triple(x, p.second * cos(pitch) - z * sin(pitch), p.second * sin(pitch) + z * cos(pitch)) }
    fun at(p: Triple<Double, Double, Double>): Offset { val t = turn(p); val k = 5.0 / (5.0 - t.third); return Offset((cx + s * t.first * k).toFloat(), (cy - s * t.second * k).toFloat()) }
    fun mid(p: CubePart) = Triple((p.a.first + p.b.first) / 2, (p.a.second + p.b.second) / 2, (p.a.third + p.b.third) / 2)
    val pt = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textAlign = android.graphics.Paint.Align.CENTER }
    fun beam(p: Offset, q: Offset, w: Float, on: Boolean) { val base = if (on) accent else Color(0xFFB8863B); drawLine(Color(0xFF2A1A08), p, q, w * 1.35f, androidx.compose.ui.graphics.StrokeCap.Round); drawLine(base, p, q, w, androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(Color(0xFFFFE9B0), p + Offset(-w * .2f, -w * .2f), q + Offset(-w * .2f, -w * .2f), w * .25f, androidx.compose.ui.graphics.StrokeCap.Round) }
    fun medal(o: Offset, r: Float, glyph: String, on: Boolean) = drawIntoCanvas { cv -> val n = cv.nativeCanvas; pt.shader = android.graphics.RadialGradient(o.x - r * .35f, o.y - r * .4f, r * 1.7f, intArrayOf(0xFFFFEFC0.toInt(), if (on) accent.toArgb() else 0xFFC4923F.toInt(), 0xFF4A2F10.toInt()), null, android.graphics.Shader.TileMode.CLAMP)
        n.drawCircle(o.x, o.y, r, pt); pt.shader = null; pt.textSize = r * 1.35f; pt.color = 0xFF1C1006.toInt(); n.drawText(glyph, o.x, o.y + r * .45f, pt) }
    fun face(p: CubePart) { val c = mid(p); val nrm = turn(c); val up = if (kotlin.math.abs(c.second) > .5) Triple(0.0, 0.0, -c.second) else Triple(0.0, 1.0, 0.0)
        val r = Triple(up.second * c.third - up.third * c.second, up.third * c.first - up.first * c.third, up.first * c.second - up.second * c.first)
        fun k(i: Int, j: Int) = at(Triple(c.first + r.first * i + up.first * j, c.second + r.second * i + up.second * j, c.third + r.third * i + up.third * j))
        val q = listOf(k(-1, 1), k(1, 1), k(1, -1), k(-1, -1)); val m = android.graphics.Matrix(); m.setPolyToPoly(floatArrayOf(0f, 0f, 200f, 0f, 200f, 200f, 0f, 200f), 0, q.flatMap { listOf(it.x, it.y) }.toFloatArray(), 0, 4)
        val light = (.62 + .30 * nrm.second - .22 * nrm.first + .22 * nrm.third).coerceIn(.28, 1.1).toFloat(); val on = p.name == sel; val col = Color(STONE.entries.firstOrNull { it.key in p.attribution }?.value ?: 0xFF6B6B78)
        fun ch(v: Float, f: Float): Int = (v * 255 * f).toInt().coerceIn(0, 255)
        fun sh(f: Float, al: Int): Int = android.graphics.Color.argb(al, ch(col.red, f), ch(col.green, f), ch(col.blue, f))
        val al = if (glass) 70 else 255
        drawIntoCanvas { cv -> val n = cv.nativeCanvas; n.save(); n.concat(m); pt.style = android.graphics.Paint.Style.FILL
            pt.shader = android.graphics.LinearGradient(0f, 0f, 200f, 200f, intArrayOf(sh(light * 1.35f, al), sh(light, al), sh(light * .55f, al)), null, android.graphics.Shader.TileMode.CLAMP); n.drawRect(0f, 0f, 200f, 200f, pt); pt.shader = null
            val stone = stones.entries.firstOrNull { it.key in p.attribution }?.value
            if (stone != null) { pt.alpha = if (glass) 95 else 255; pt.isFilterBitmap = true; n.drawBitmap(stone, null, android.graphics.RectF(0f, 0f, 200f, 200f), pt); pt.alpha = 255; pt.color = android.graphics.Color.argb(((1.05f - light) * 190).toInt().coerceIn(0, 170) * al / 255, 0, 0, 0); n.drawRect(0f, 0f, 200f, 200f, pt) }
            val rnd = java.util.Random(p.name.hashCode().toLong()); pt.style = android.graphics.Paint.Style.STROKE   // veins of the stone, always the same for a letter
            if (stone == null) repeat(9) { val path = android.graphics.Path(); var x = rnd.nextFloat() * 200; var y = 0f; path.moveTo(x, y); while (y < 200f) { x = (x + rnd.nextFloat() * 44 - 22).coerceIn(0f, 200f); y += 22; path.lineTo(x, y.coerceAtMost(200f)) }
                pt.strokeWidth = .5f + rnd.nextFloat(); pt.color = if (it % 3 == 0) android.graphics.Color.argb(al / 3, 255, 226, 150) else android.graphics.Color.argb(al / 5, 0, 0, 0); n.drawPath(path, pt) }
            for ((d, w, cl) in listOf(Triple(14f, 5f, 0xFF3A2409.toInt()), Triple(14f, 3f, 0xFFD8A851.toInt()), Triple(20f, 1f, 0xFFF4DB9A.toInt()))) { pt.strokeWidth = w; pt.color = cl; pt.alpha = if (glass) 150 else 255; n.drawRect(d, d, 200 - d, 200 - d, pt) }
            pt.style = android.graphics.Paint.Style.FILL; pt.textSize = 118f; for ((d, cl) in listOf(2.6f to 0xFFFFF0C4.toInt(), -2.2f to 0xFF120A04.toInt(), 0f to (if (on) accent.toArgb() else 0xFFE3B75E.toInt()))) { pt.color = cl; n.drawText(p.glyph, 100f + d, 142f + d, pt) }
            n.restore() } }
    val (faces, rest) = parts.partition { it.kind != "edge" && it.kind != "interior axis" && kotlin.math.abs(mid(it).first) + kotlin.math.abs(mid(it).second) + kotlin.math.abs(mid(it).third) > .5 }
    val order = faces.sortedBy { turn(mid(it)).third }; val edges = parts.filter { it.kind == "edge" }.sortedBy { turn(mid(it)).third }; val inner = rest.filter { it.kind != "edge" }
    fun near(p: CubePart) = faces.any { f -> val c = mid(f); val m = mid(p); val on = c.first * m.first + c.second * m.second + c.third * m.third > .5; val t = turn(c); on && t.third > (t.first * t.first + t.second * t.second + t.third * t.third) / 5.0 }
    fun seen(f: CubePart): Boolean { val t = turn(mid(f)); return t.third > 1.0 / 5.0 }
    drawOval(Color.Black.copy(alpha = .45f), Offset(cx - s * 1.5f, cy + s * 1.62f), androidx.compose.ui.geometry.Size(s * 3f, s * .42f))
    if (glass) { order.filterNot { seen(it) }.forEach { face(it) }; edges.filterNot { near(it) }.forEach { beam(at(it.a), at(it.b), s * .05f, it.name == sel); medal(at(mid(it)), s * .10f, it.glyph, it.name == sel) }
        inner.filter { it.kind == "interior axis" }.forEach { beam(at(it.a), at(it.b), s * .035f, it.name == sel); val h = Triple(it.a.first * .5, it.a.second * .5, it.a.third * .5); medal(at(h), s * .13f, it.glyph, it.name == sel) }
        inner.filter { it.kind != "interior axis" }.forEach { medal(at(mid(it)), s * .17f, it.glyph, it.name == sel) } }
    order.filter { seen(it) }.forEach { face(it) }
    edges.filter { near(it) }.forEach { beam(at(it.a), at(it.b), s * .07f, it.name == sel) }; edges.filter { near(it) }.forEach { medal(at(mid(it)), s * .13f, it.glyph, it.name == sel) }
}
