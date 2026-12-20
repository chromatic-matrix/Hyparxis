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
            Canvas(Modifier.fillMaxWidth().aspectRatio(1f).pointerInput(Unit) { detectDragGestures { _, d -> yaw += d.x / 220f; pitch = (pitch + d.y / 220f).coerceIn(-1.4f, 1.4f) } }
                .semantics { contentDescription = "Cube of Space" + (sel?.let { ", $it highlighted" } ?: "") }) {
                val s = size.minDimension * 0.27f; val c = Offset(size.width / 2, size.height / 2)
                fun proj(p: Triple<Double, Double, Double>): Offset { val x1 = p.first * cos(yaw) + p.third * sin(yaw); val z1 = -p.first * sin(yaw) + p.third * cos(yaw)
                    val y2 = p.second * cos(pitch) - z1 * sin(pitch); return Offset(c.x + s * x1.toFloat(), c.y - s * y2.toFloat()) }
                val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textAlign = android.graphics.Paint.Align.CENTER; textSize = s * 0.16f }
                cube.forEach { l -> val (a, b) = cubeSegment(l); val on = l.letter == sel; val col = if (on) accent else when (l.kind) { "edge" -> ink.copy(alpha = 0.7f); "interior axis" -> dim; else -> dim }
                    when (l.kind) { "edge" -> drawLine(col, proj(a), proj(b), if (on) 7f else 3f)
                        "interior axis" -> drawLine(col, proj(a), proj(b), if (on) 6f else 2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f)))
                        else -> drawCircle(col, if (on) s * 0.09f else s * 0.05f, proj(a)) }
                    val m = proj(Triple((a.first + b.first) / 2, (a.second + b.second) / 2, (a.third + b.third) / 2))
                    val mid = if (l.kind == "interior axis") proj(a) else m
                    drawIntoCanvas { cv -> paint.color = (if (on) accent else ink).toArgb(); cv.nativeCanvas.drawText(Kamea.HEBREW.firstOrNull { it.name == l.letter }?.glyph ?: l.letter.take(1), mid.x, mid.y - s * 0.06f, paint) } }
            }
            Text("Drag to turn the cube. Edges: the 12 simple letters; faces: the doubles; dashed axes: the mothers; the centre: Tav.", fontSize = 12.sp, color = dim)
            Row(Modifier.horizontalScroll(rememberScrollState())) { cube.forEach { l -> FilterChip(sel == l.letter, { sel = if (sel == l.letter) null else l.letter }, { Text(l.letter) }, Modifier.padding(2.dp)) } }
        } }
        cube.firstOrNull { it.letter == sel }?.let { l -> item { Section("${Kamea.HEBREW.firstOrNull { it.name == l.letter }?.glyph ?: ""} ${l.letter}", accent) {
            KV("Class", l.cls); KV("Attribution", l.attribution); KV("Place on the cube", l.position); if (l.tarot.isNotBlank()) KV("Tarot key", l.tarot) } } }
        item { Text("Kevin Townley, The Cube of Space (1993), pp. 29-35 and 98-100, paraphrased; Tarot keys as he uses Paul Foster Case's attributions.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
