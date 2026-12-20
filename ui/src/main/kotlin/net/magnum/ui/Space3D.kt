package net.magnum.ui

import androidx.compose.ui.draw.clipToBounds

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.helioVector
import kotlinx.coroutines.delay
import net.magnum.core.CoreDb
import net.magnum.core.TreeOfLife
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.*

/** A camera for small 3D scenes: yaw/pitch orbit, perspective divide. */
class Camera3D(var yaw: Float = 0.6f, var pitch: Float = 0.55f, var zoom: Float = 1f) {
    /** Returns screen point and depth (larger = nearer) for world point (x, y, z), z up. */
    fun project(x: Double, y: Double, z: Double, cx: Float, cy: Float, s: Float): Triple<Float, Float, Float> {
        val cyw = cos(yaw.toDouble()); val syw = sin(yaw.toDouble())
        val x1 = x * cyw - y * syw; val y1 = x * syw + y * cyw
        val cp = cos(pitch.toDouble()); val sp = sin(pitch.toDouble())
        val y2 = y1 * cp - z * sp; val z2 = y1 * sp + z * cp
        val d = 4.0; val f = d / (d + y2.coerceIn(-3.5, 50.0))   // y2 = depth away from viewer
        return Triple((cx + x1 * s * zoom * f).toFloat(), (cy - z2 * s * zoom * f).toFloat(), f.toFloat())
    }
}

private data class OrbBody(val name: String, val glyph: String, val body: Body, val periodDays: Double, val color: Color)
private val ORB = listOf(
    OrbBody("Mercury", "☿", Body.Mercury, 87.97, Color(0xFFB9B4C8)), OrbBody("Venus", "♀", Body.Venus, 224.7, Color(0xFF7BE0A8)),
    OrbBody("Earth", "♁", Body.Earth, 365.256, Color(0xFF6FA8FF)), OrbBody("Mars", "♂", Body.Mars, 686.98, Color(0xFFFF5A4A)),
    OrbBody("Jupiter", "♃", Body.Jupiter, 4332.6, Color(0xFF7FA0FF)), OrbBody("Saturn", "♄", Body.Saturn, 10759.2, Color(0xFF8C7A5A)),
    OrbBody("Uranus", "♅", Body.Uranus, 30688.5, Color(0xFF8FE3E8)), OrbBody("Neptune", "♆", Body.Neptune, 60182.0, Color(0xFF5577FF)))
private const val OBL = 23.4392911 * PI / 180

private fun eclXYZ(b: Body, t: Time): Triple<Double, Double, Double> {
    val v = helioVector(b, t)   // equatorial J2000 -> ecliptic J2000
    return Triple(v.x, v.y * cos(OBL) + v.z * sin(OBL), -v.y * sin(OBL) + v.z * cos(OBL))
}
private fun comp(r: Double, trueScale: Boolean) = if (trueScale) r / 30.0 else sqrt(r) / sqrt(30.0)
private fun timeOf(d: LocalDate) = Time.fromMillisecondsSince1970(d.atStartOfDay().toInstant(ZoneOffset.UTC).toEpochMilli() + 12 * 3600_000L)

/**
 * 3D orrery: heliocentric positions computed on the phone (Astronomy Engine, ecliptic J2000), orbits drawn from the same
 * engine over one period each. Drag to turn, pinch to zoom, slide or play through time. Distances are square-root
 * compressed so Mercury and Neptune fit one screen ("true scale" shows them linear).
 */
@Composable
fun Orrery3DScreen(accent: Color, onBack: () -> Unit) {
    val cam = remember { Camera3D() }; var tick by remember { mutableIntStateOf(0) }
    var dayOffset by remember { mutableFloatStateOf(0f) }; var playing by rememberSaveable { mutableStateOf(false) }; var trueScale by rememberSaveable { mutableStateOf(false) }
    var outer by rememberSaveable { mutableStateOf(true) }; var focus by remember { mutableStateOf<String?>(null) }
    val today = remember { LocalDate.now() }
    val date = today.plusDays(dayOffset.roundToLong())
    val level = rememberEffectsLevel()
    LaunchedEffect(playing) { while (playing) { delay(33); dayOffset = (dayOffset + 2f).let { if (it > 3650f) -3650f else it } } }
    val bodies = ORB.filter { outer || it.periodDays < 5000 }
    val orbits = remember(outer) { bodies.associate { b -> b.name to (0..96).map { i -> eclXYZ(b.body, timeOf(today.plusDays((b.periodDays * i / 96).toLong()))) } } }
    val pos = remember(date, outer) { bodies.associate { it.name to eclXYZ(it.body, timeOf(date)) } }
    val stars = remember { val r = java.util.Random(11L); List(220) { Triple(r.nextDouble() * 2 - 1, r.nextDouble() * 2 - 1, r.nextDouble() * 2 - 1) } }
    val pulse by rememberInfiniteTransition(label = "sun").animateFloat(0.85f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "p")
    val glow = if (level == "full") pulse else 0.92f
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF05040E), Color(0xFF0E0A22))))) {
        TopBar("Orrery", "Real positions · ${date}", accent, onBack)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp)) {
            FilterChip(playing, { playing = !playing }, { Text(if (playing) "Pause" else "Play") }, Modifier.padding(2.dp))
            FilterChip(false, { dayOffset = 0f; playing = false }, { Text("Today") }, Modifier.padding(2.dp))
            FilterChip(outer, { outer = !outer }, { Text("Outer planets") }, Modifier.padding(2.dp))
            FilterChip(trueScale, { trueScale = !trueScale }, { Text("True distances") }, Modifier.padding(2.dp))
            FilterChip(false, { cam.yaw = 0f; cam.pitch = 1.5f; tick++ }, { Text("From above") }, Modifier.padding(2.dp))
            FilterChip(false, { cam.yaw = 0.6f; cam.pitch = 0.25f; tick++ }, { Text("Edge-on") }, Modifier.padding(2.dp))
        }
        Box(Modifier.fillMaxWidth().weight(1f).pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ -> cam.yaw -= pan.x * 0.006f; cam.pitch = (cam.pitch + pan.y * 0.006f).coerceIn(0.05f, 1.55f); cam.zoom = (cam.zoom * zoom).coerceIn(0.4f, 12f); tick++ }
        }) {
            Canvas(Modifier.fillMaxSize()) {
                tick.let { }
                val cx = size.width / 2; val cy = size.height / 2; val s = min(size.width, size.height) * 0.46f
                stars.forEach { (x, y, z) -> val (px, py, _) = cam.project(x * 6, y * 6, z * 6, cx, cy, s * 0.35f); drawCircle(Color.White.copy(alpha = 0.35f), 1.2f, Offset(px, py)) }
                // ecliptic ring
                val ring = Path(); (0..120).forEach { i -> val a = i * 2 * PI / 120; val (px, py, _) = cam.project(cos(a) * 1.05, sin(a) * 1.05, 0.0, cx, cy, s); if (i == 0) ring.moveTo(px, py) else ring.lineTo(px, py) }
                drawPath(ring, accent.copy(alpha = 0.18f), style = Stroke(1f))
                // zodiac sign marks along the ring (ecliptic longitude 0 = Aries)
                val signs = listOf("♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑", "♒", "♓")
                val tp = android.graphics.Paint().apply { isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER }
                signs.forEachIndexed { i, g -> val a = (i * 30 + 15) * PI / 180; val (px, py, f) = cam.project(cos(a) * 1.12, sin(a) * 1.12, 0.0, cx, cy, s)
                    tp.textSize = 26f * f; tp.color = accent.copy(alpha = 0.55f).toArgbCompat(); drawContext.canvas.nativeCanvas.drawText(g, px, py + 9f * f, tp) }
                orbits.forEach { (n, pts) -> val b = ORB.first { it.name == n }; val p = Path()
                    pts.forEachIndexed { i, (x, y, z) -> val r = sqrt(x * x + y * y + z * z); val k = comp(r, trueScale) / r
                        val (px, py, _) = cam.project(x * k, y * k, z * k, cx, cy, s); if (i == 0) p.moveTo(px, py) else p.lineTo(px, py) }
                    drawPath(p, b.color.copy(alpha = if (focus == null || focus == n) 0.45f else 0.12f), style = Stroke(1.4f)) }
                // Sun
                val (sx, sy, sf) = cam.project(0.0, 0.0, 0.0, cx, cy, s)
                drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3B0), Color(0xFFFFB300).copy(alpha = 0.6f * glow), Color.Transparent), Offset(sx, sy), 46f * sf * glow), 46f * sf * glow, Offset(sx, sy))
                drawCircle(Color(0xFFFFE58A), 10f * sf, Offset(sx, sy))
                // planets, far to near
                pos.entries.map { (n, v) -> val r = sqrt(v.first * v.first + v.second * v.second + v.third * v.third); val k = comp(r, trueScale) / r
                    n to cam.project(v.first * k, v.second * k, v.third * k, cx, cy, s) }.sortedBy { it.second.third }.forEach { (n, pr) ->
                    val b = ORB.first { it.name == n }; val (px, py, f) = pr; val rad = (if (n == "Jupiter" || n == "Saturn") 9f else 6f) * f
                    drawCircle(b.color.copy(alpha = 0.25f), rad * 2.4f, Offset(px, py)); drawCircle(b.color, rad, Offset(px, py))
                    if (n == "Saturn") drawOval(b.color.copy(alpha = 0.7f), Offset(px - rad * 2.2f, py - rad * 0.6f), androidx.compose.ui.geometry.Size(rad * 4.4f, rad * 1.2f), style = Stroke(1.5f))
                    tp.textSize = 28f * f; tp.color = Color.White.copy(alpha = 0.9f).toArgbCompat(); drawContext.canvas.nativeCanvas.drawText(b.glyph, px, py - rad - 6f, tp)
                }
            }
        }
        Column(Modifier.padding(horizontal = 12.dp)) {
            Slider(dayOffset, { dayOffset = it; playing = false }, valueRange = -3650f..3650f)
            Text("${if (dayOffset >= 0) "+" else ""}${dayOffset.roundToInt()} days from today · drag to turn, pinch to zoom", color = Dim, fontSize = 12.sp)
            Row(Modifier.horizontalScroll(rememberScrollState())) { ORB.filter { outer || it.periodDays < 5000 }.forEach { b ->
                val v = pos[b.name] ?: return@forEach; val lon = ((Math.toDegrees(atan2(v.second, v.first)) % 360) + 360) % 360
                FilterChip(focus == b.name, { focus = if (focus == b.name) null else b.name }, { Text("${b.glyph} ${"%.0f".format(lon)}° · ${"%.2f".format(sqrt(v.first * v.first + v.second * v.second + v.third * v.third))} AU", fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
            Text("Heliocentric ecliptic longitudes (the Sun's view), not the geocentric zodiac positions used in charts. Distances ${if (trueScale) "to scale" else "square-root compressed"}; planet sizes not to scale.", color = Dim, fontSize = 12.sp)
            Spacer(Modifier.height(8.dp))
        }
    }
}

private fun Color.toArgbCompat(): Int = android.graphics.Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())

/**
 * The Four Worlds: four Trees of Life stacked (each Malkuth is the next Kether), as Halevi's overlapping Jacob's Ladder, or layered in depth; coloured in the four
 * Liber 777 scales (King/Atziluth, Queen/Briah, Prince/Yetzirah, Princess/Assiah). Drag to turn the ladder in space,
 * pinch to zoom, tap a Sephirah to read its colour in each world.
 */
@Composable
fun FourWorldsScreen(core: CoreDb, accent: Color, onBack: () -> Unit) {
    val cam = remember { Camera3D(yaw = 0.35f, pitch = 0.18f, zoom = 1f) }; var tick by remember { mutableIntStateOf(0) }
    val worlds = remember { listOf("XV" to "Atziluth · King scale", "XVI" to "Briah · Queen scale", "XVII" to "Yetzirah · Prince scale", "XVIII" to "Princess scale · Assiah") }
    val names = remember { worlds.map { (c, _) -> (1..32).associateWith { n -> core.t777Row(n.toString()).firstOrNull { it[0] == c }?.get(2) ?: "" } } }
    val sw = remember { names.map { m -> m.mapValues { (_, v) -> TreeOfLife.swatch(v) } } }
    var spin by rememberSaveable { mutableStateOf(true) }; var sel by remember { mutableStateOf<Pair<Int, Int>?>(null) }; var layout by rememberSaveable { mutableStateOf("stack") }
    val level = rememberEffectsLevel()
    LaunchedEffect(spin, level) { while (spin && level == "full") { delay(33); cam.yaw += 0.004f; tick++ } }
    val hits = remember { mutableListOf<Triple<Float, Float, Pair<Int, Int>>>() }
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color(0xFF07061A), Color(0xFF140F2E))))) {
        TopBar("The Four Worlds", "Four Trees as Jacob's Ladder · Liber 777 colour scales", accent, onBack)
        Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 6.dp)) {
            FilterChip(layout == "stack", { layout = "stack" }, { Text("Stacked: Malkuth to Kether") }, Modifier.padding(2.dp))
            FilterChip(layout == "halevi", { layout = "halevi" }, { Text("Overlapping ladder (Halevi)") }, Modifier.padding(2.dp))
            FilterChip(layout == "layers", { layout = "layers" }, { Text("Layered in depth") }, Modifier.padding(2.dp))
            FilterChip(spin, { spin = !spin }, { Text("Turn slowly") }, Modifier.padding(2.dp))
        }
        Box(Modifier.fillMaxWidth().weight(1f).clipToBounds().pointerInput(Unit) {
            detectTransformGestures { _, pan, zoom, _ -> cam.yaw -= pan.x * 0.006f; cam.pitch = (cam.pitch + pan.y * 0.004f).coerceIn(-0.6f, 0.9f); cam.zoom = (cam.zoom * zoom).coerceIn(0.5f, 6f); tick++ }
        }.pointerInput(Unit) { detectTapGestures { p -> sel = hits.minByOrNull { (x, y, _) -> hypot(x - p.x, y - p.y) }?.takeIf { (x, y, _) -> hypot(x - p.x, y - p.y) < 60f }?.third } }) {
            Canvas(Modifier.fillMaxSize()) {
                tick.let { }; hits.clear()
                val cx = size.width / 2; val cy = size.height / 2; val s = size.height * (when (layout) { "stack" -> 0.027f; "halevi" -> 0.048f; else -> 0.36f })
                // stack: each tree hangs from the Malkuth of the one above (Malkuth = next Kether);
                // halevi: overlapping worlds, the upper Tiphareth is the lower Kether (Z'ev ben Shimon Halevi's Jacob's Ladder), worlds nudged apart in depth;
                // layers: the same Tree four times, one world behind the other
                fun world(w: Int, n: Int): Triple<Double, Double, Double> {
                    val (x, y) = TreeOfLife.POS.getValue(n)
                    return when (layout) {
                        "stack" -> Triple(x * 1.0, 0.0, -(y + w * 8.2) + 16.4)
                        "halevi" -> Triple(x * 1.0, w * 0.35, -(y + w * 4.0) + 10.1)
                        else -> Triple(x * 0.55, (w - 1.5) * 0.9, -(y - 4.1) * 0.27)
                    }
                }
                val items = ArrayList<Pair<Float, DrawScope.() -> Unit>>()
                worlds.indices.forEach { w ->
                    TreeOfLife.PATHS.forEach { (p, ab) -> val (a, b) = ab
                        val pa = world(w, a).let { cam.project(it.first, it.second, it.third, cx, cy, s) }; val pb = world(w, b).let { cam.project(it.first, it.second, it.third, cx, cy, s) }
                        val col = sw[w][p]?.colors?.firstOrNull()?.let { Color(it) } ?: Color.Gray
                        items += ((pa.third + pb.third) / 2) to { drawLine(col.copy(alpha = 0.8f), Offset(pa.first, pa.second), Offset(pb.first, pb.second), 4f * pa.third) } }
                    (1..10).forEach { n -> val pr = world(w, n).let { cam.project(it.first, it.second, it.third, cx, cy, s) }
                        val cols = sw[w][n]?.colors.orEmpty().map { Color(it) }.ifEmpty { listOf(Color.Gray) }
                        val r = (when (layout) { "stack" -> 9f; "halevi" -> 12f; else -> 17f }) * pr.third
                        hits += Triple(pr.first, pr.second, w to n)
                        items += pr.third to {
                            drawCircle(Brush.radialGradient(listOf(cols.first().copy(alpha = 0.45f), Color.Transparent), Offset(pr.first, pr.second), r * 2.2f), r * 2.2f, Offset(pr.first, pr.second))
                            if (n == 10 && cols.size >= 4) cols.take(4).forEachIndexed { i, c -> drawArc(c, 90f * i - 45f, 90f, true, Offset(pr.first - r, pr.second - r), androidx.compose.ui.geometry.Size(r * 2, r * 2)) }
                            else drawCircle(cols.first(), r, Offset(pr.first, pr.second))
                            if (cols.size > 1 && n != 10) drawCircle(cols[1], r * 0.45f, Offset(pr.first, pr.second))
                            drawCircle(if (sel == (w to n)) accent else Color.White.copy(alpha = 0.5f), r, Offset(pr.first, pr.second), style = Stroke(if (sel == (w to n)) 3f else 1f))
                        } }
                }
                items.sortedBy { it.first }.forEach { it.second(this) }
                val tp = android.graphics.Paint().apply { isAntiAlias = true; textSize = 30f; color = android.graphics.Color.argb(200, 255, 230, 170) }
                worlds.indices.forEach { w -> val pr = world(w, 1).let { cam.project(it.first + 1.6, it.second, it.third, cx, cy, s) }
                    tp.textSize = 26f * pr.third; drawContext.canvas.nativeCanvas.drawText(worlds[w].second.substringBefore(" ·"), pr.first, pr.second, tp) }
            }
        }
        Column(Modifier.fillMaxWidth().heightIn(max = 190.dp).verticalScroll(net.magnum.ui.rememberKeptScrollState()).padding(12.dp)) {
            val (w, n) = sel ?: (0 to 6)
            Text("${n}. ${TreeOfLife.SEPHIROTH[n - 1]} in the four worlds", color = accent, fontSize = 14.sp)
            worlds.forEachIndexed { i, (_, label) -> Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(14.dp).background(sw[i][n]?.colors?.firstOrNull()?.let { Color(it) } ?: Color.Gray))
                Text("  $label: ${names[i][n].orEmpty().ifBlank { "—" }}", fontSize = 12.sp, color = if (i == w) Color.White else Dim) } }
            Text("Colour names from Liber 777, columns XV-XVIII; drawn colours are readings of those names (flecks and rays simplified in 3D). The ladder spacing is a teaching layout, not a doctrine.", fontSize = 12.sp, color = Dim)
        }
    }
}
