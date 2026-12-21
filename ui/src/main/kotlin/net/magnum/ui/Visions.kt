package net.magnum.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

/**
 * Visions: what the operator is asked to see, drawn as light rather than as a diagram (owner request 14 Dec 2026).
 * Each scene follows the Golden Dawn teaching as Regardie gives it (colours, places, names), labelled as tradition;
 * your own book's wording comes first. Scenes step through the rite; the light breathes so the eye can rest in it.
 */

// ── light ────────────────────────────────────────────────────────────────────────────────────────────
/** A body of light: a soft halo, a bright core and a white heart, like a sphere seen with the eyes closed. */
fun DrawScope.lightSphere(c: Offset, r: Float, col: Color, power: Float = 1f) {
    if (power <= 0f) return
    drawCircle(Brush.radialGradient(listOf(col.copy(alpha = 0.55f * power), col.copy(alpha = 0.18f * power), Color.Transparent), c, r * 3.2f), r * 3.2f, c)
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.95f * power), col.copy(alpha = power), col.copy(alpha = 0.6f * power)), c, r), r, c)
}
/** A shaft of light from [a] to [b]: a wide faint glow with a narrow bright core. */
fun DrawScope.lightBeam(a: Offset, b: Offset, col: Color, w: Float, power: Float = 1f) {
    if (power <= 0f) return
    drawLine(col.copy(alpha = 0.18f * power), a, b, w * 4f, StrokeCap.Round); drawLine(col.copy(alpha = 0.45f * power), a, b, w * 1.8f, StrokeCap.Round)
    drawLine(Color.White.copy(alpha = 0.9f * power), a, b, w * 0.6f, StrokeCap.Round)
}
private fun DrawScope.label(t: String, at: Offset, px: Float, col: Color, align: android.graphics.Paint.Align = android.graphics.Paint.Align.CENTER) =
    drawContext.canvas.nativeCanvas.drawText(t, at.x, at.y, android.graphics.Paint().apply { color = col.toArgb(); textSize = px; textAlign = align; isAntiAlias = true; typeface = android.graphics.Typeface.SERIF })

// ── the body ─────────────────────────────────────────────────────────────────────────────────────────
/** Arm angles in degrees from straight down (0) through out to the side (90) to straight up (180); positive = the figure's own right. */
data class Pose(val name: String, val rUpper: Float, val rFore: Float, val lUpper: Float, val lFore: Float, val lean: Float = 0f, val step: Float = 0f, val headTilt: Float = 0f,
                val handToFace: Boolean = false, val crossed: Boolean = false)
val POSES = mapOf(
    "stand" to Pose("Standing, arms at the sides", 6f, 6f, 6f, 6f),
    "cross" to Pose("Arms out in a cross (Osiris Slain, T)", 90f, 90f, 90f, 90f, headTilt = 8f),
    "l" to Pose("Isis Mourning (L)", 180f, 180f, 90f, 90f, headTilt = -12f),
    "v" to Pose("Apophis and Typhon (V)", 145f, 145f, 145f, 145f, headTilt = -14f),
    "x" to Pose("Osiris Risen (X)", 40f, 150f, 40f, 150f, headTilt = 10f, crossed = true),
    "enterer" to Pose("Sign of the Enterer (Horus): arms thrust forward toward you", 85f, 85f, 85f, 85f, lean = 0f, step = 1f),
    "silence" to Pose("Sign of Silence (Harpocrates)", 6f, 6f, 30f, 170f, handToFace = true),
    "prayer" to Pose("Hands joined at the breast", 30f, 150f, 30f, 150f, crossed = true),
)
/** A figure of light seen from the front, in [p]: a luminous body with soft limbs, an aura and a brighter core line.
 *  The figure's right is on the viewer's left (you face it as a mirror). Arms reaching forward are drawn foreshortened, with light streaming out. */
fun DrawScope.bodyFigure(c: Offset, h: Float, p: Pose, col: Color = Color(0xFFCFC6F0)) {
    val head = Offset(c.x + p.lean * h / 500f, c.y - h * 0.40f); val neck = Offset(c.x, c.y - h * 0.32f)
    val hip = Offset(c.x, c.y + h * 0.06f); val sh = h * 0.115f; val limbW = h * 0.045f
    fun limb(from: Offset, deg: Float, len: Float, side: Int): Offset { val a = Math.toRadians(deg.toDouble()); return Offset(from.x + side * (len * sin(a)).toFloat(), from.y + (len * cos(a)).toFloat()) }
    val forward = p.step > 0f
    val rS = Offset(neck.x - sh, neck.y + h * 0.025f); val lS = Offset(neck.x + sh, neck.y + h * 0.025f)
    val armK = if (forward) 0.42f else 1f
    val rE = limb(rS, p.rUpper, h * 0.15f * armK, -1); val lE = limb(lS, p.lUpper, h * 0.15f * armK, 1)
    val rH = if (p.crossed) Offset(c.x + sh * 0.45f, neck.y + h * 0.09f) else limb(rE, p.rFore, h * 0.14f * armK, -1)
    val lH = when { p.handToFace -> Offset(head.x + h * 0.008f, head.y + h * 0.05f); p.crossed -> Offset(c.x - sh * 0.45f, neck.y + h * 0.11f); else -> limb(lE, p.lFore, h * 0.14f * armK, 1) }
    val rF = Offset(c.x - h * 0.07f, c.y + h * 0.5f); val lF = Offset(c.x + h * 0.07f + p.step * h * 0.03f, c.y + h * 0.5f - p.step * h * 0.02f)
    val rK = Offset((hip.x - sh * 0.4f + rF.x) / 2, (hip.y + rF.y) / 2); val lK = Offset((hip.x + sh * 0.4f + lF.x) / 2, (hip.y + lF.y) / 2)
    // the aura: an egg of light round the whole body
    drawOval(Brush.radialGradient(listOf(col.copy(alpha = 0.20f), col.copy(alpha = 0.07f), Color.Transparent), Offset(c.x, c.y - h * 0.02f), h * 0.62f),
        Offset(c.x - h * 0.36f, c.y - h * 0.62f), Size(h * 0.72f, h * 1.22f))
    val body = Brush.verticalGradient(listOf(col.copy(alpha = 0.95f), col.copy(alpha = 0.75f), col.copy(alpha = 0.55f)), head.y, c.y + h * 0.5f)
    fun seg(a: Offset, b: Offset, w0: Float) { drawLine(col.copy(alpha = 0.18f), a, b, w0 * 2.2f, StrokeCap.Round); drawLine(body, a, b, w0, StrokeCap.Round); drawLine(Color.White.copy(alpha = 0.35f), a, b, w0 * 0.25f, StrokeCap.Round) }
    // legs, then torso, then arms over it
    seg(Offset(hip.x - sh * 0.4f, hip.y), rK, limbW * 1.25f); seg(rK, rF, limbW * 1.05f); seg(Offset(hip.x + sh * 0.4f, hip.y), lK, limbW * 1.25f); seg(lK, lF, limbW * 1.05f)
    val torso = Path().apply { moveTo(rS.x, rS.y - h * 0.01f)
        cubicTo(neck.x - sh * 0.4f, neck.y - h * 0.02f, neck.x + sh * 0.4f, neck.y - h * 0.02f, lS.x, lS.y - h * 0.01f)
        cubicTo(lS.x + sh * 0.15f, lS.y + h * 0.12f, hip.x + sh * 0.55f, hip.y - h * 0.12f, hip.x + sh * 0.62f, hip.y + h * 0.02f)
        lineTo(hip.x - sh * 0.62f, hip.y + h * 0.02f)
        cubicTo(hip.x - sh * 0.55f, hip.y - h * 0.12f, rS.x - sh * 0.15f, rS.y + h * 0.12f, rS.x, rS.y - h * 0.01f); close() }
    drawPath(torso, col.copy(alpha = 0.18f), style = Stroke(limbW * 1.6f)); drawPath(torso, body)
    drawLine(col.copy(alpha = 0.9f), Offset(neck.x, head.y), neck, limbW * 0.9f, StrokeCap.Round)
    seg(rS, rE, limbW); seg(rE, rH, limbW * 0.85f); seg(lS, lE, limbW); seg(lE, lH, limbW * 0.85f)
    listOf(rH, lH).forEach { drawCircle(Color.White.copy(alpha = 0.8f), limbW * 0.55f, it) }
    if (forward) listOf(rH, lH).forEach { hnd -> for (k in 1..3) drawCircle(Color.White.copy(alpha = 0.22f / k), limbW * (1f + k * 1.3f), hnd, style = Stroke(limbW * 0.25f)) }
    drawOval(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.9f), col), head, h * 0.07f), Offset(head.x - h * 0.055f, head.y - h * 0.068f), Size(h * 0.11f, h * 0.136f))
}

// ── scenes ───────────────────────────────────────────────────────────────────────────────────────────
private val KETHER = Color(0xFFFFFFFF); private val DAATH = Color(0xFFB9A7E0); private val TIPH = Color(0xFFFFD25A); private val YESOD = Color(0xFF9B59D0)
private val MALK = listOf(Color(0xFFD8C36A), Color(0xFF7D8B3A), Color(0xFF8C3B26), Color(0xFF2B2B2B))
private val Field = Color(0xFF07061A)

/** One scene: its steps (each with what to see, and the word to vibrate), and how to draw it at a step with a breathing value 0..1. */
data class VisionScene(val title: String, val steps: List<Pair<String, String>>, val source: String, val draw: DrawScope.(step: Int, breath: Float) -> Unit)

val QABALISTIC_CROSS = VisionScene("The Qabalistic Cross", listOf(
    "A sphere of brilliant white light above the crown of your head. Touch the forehead and draw the light down into it." to "ATEH",
    "Bring the hand to the breast: a shaft of light descends through the body to the feet and on into the earth." to "MALKUTH",
    "Touch the right shoulder: a point of light there." to "ve-GEBURAH",
    "Draw across to the left shoulder: a beam crosses the body from right to left." to "ve-GEDULAH",
    "Clasp the hands at the breast where the beams meet: a cross of light in the body, the heart glowing." to "le-OLAHM, AMEN"),
    "Golden Dawn (Regardie, The Golden Dawn); colours and order as there") { s, b ->
    val h = size.height * 0.80f; val c = Offset(size.width / 2, size.height * 0.56f)
    drawRect(Field); bodyFigure(c, h, if (s >= 4) POSES.getValue("prayer") else POSES.getValue("stand"))
    val crown = Offset(c.x, c.y - h * 0.58f); val feet = Offset(c.x, c.y + h * 0.5f); val heart = Offset(c.x, c.y - h * 0.24f)
    val rS = Offset(c.x - h * 0.12f, c.y - h * 0.29f); val lS = Offset(c.x + h * 0.12f, c.y - h * 0.29f); val br = 0.75f + 0.25f * b
    lightSphere(crown, h * 0.05f, KETHER, br)
    if (s >= 0) lightSphere(Offset(c.x, c.y - h * 0.42f), h * 0.025f, KETHER, 0.8f * br)
    if (s >= 1) lightBeam(crown, Offset(feet.x, feet.y + h * 0.06f), KETHER, h * 0.012f, br)
    if (s >= 2) lightSphere(rS, h * 0.025f, KETHER, br)
    if (s >= 3) lightBeam(rS, lS, KETHER, h * 0.012f, br)
    if (s >= 4) lightSphere(heart, h * 0.045f, Color(0xFFFFF2C0), br)
}

val MIDDLE_PILLAR = VisionScene("The Middle Pillar", listOf(
    "Above the head: Kether, a sphere of brilliant white light." to "EHEIEH",
    "A shaft descends to the throat: Daath, a sphere of soft grey-lavender light." to "YHVH ELOHIM",
    "On down to the heart: Tiphareth, a sphere of golden-yellow light." to "YHVH ELOAH ve-DAATH",
    "To the genitals: Yesod, a sphere of violet light." to "SHADDAI EL CHAI",
    "To the feet: Malkuth, a sphere in the four colours of earth: citrine, olive, russet and black." to "ADONAI ha-ARETZ",
    "The pillar stands whole. Circulate: draw the light up the back and down the front, then up through you as a fountain falling round you." to "(breathe)"),
    "Golden Dawn (Regardie, The Middle Pillar and The Golden Dawn); colours as there") { s, b ->
    val h = size.height * 0.80f; val c = Offset(size.width / 2, size.height * 0.56f)
    drawRect(Field); bodyFigure(c, h, POSES.getValue("stand"), Color(0xFF8E86B8))
    val pts = listOf(Offset(c.x, c.y - h * 0.58f), Offset(c.x, c.y - h * 0.33f), Offset(c.x, c.y - h * 0.22f), Offset(c.x, c.y + h * 0.06f), Offset(c.x, c.y + h * 0.5f))
    val cols = listOf(KETHER, DAATH, TIPH, YESOD, MALK[0]); val br = 0.7f + 0.3f * b
    for (i in 1..min(s, 4)) lightBeam(pts[i - 1], pts[i], Color(0xFFEDE6FF), h * 0.008f, 0.8f * br)
    for (i in 0..min(s, 4)) { val r = h * if (i == 0) 0.055f else 0.04f
        if (i == 4) { lightSphere(pts[4], r, MALK[0], br); for (q in 0 until 4) drawArc(MALK[q], q * 90f - 135f, 90f, true, Offset(pts[4].x - r * 0.8f, pts[4].y - r * 0.8f), Size(r * 1.6f, r * 1.6f), alpha = 0.85f * br) }
        else lightSphere(pts[i], r, cols[i], br) }
    if (s >= 5) { val t = b * 2 * PI.toFloat(); val rx = h * 0.2f
        for (k in 0 until 18) { val a = t + k * (2 * PI / 18).toFloat(); val y = c.y - h * 0.05f + h * 0.55f * sin(a); val x = c.x + rx * cos(a) * 0.9f
            drawCircle(Color.White.copy(alpha = 0.25f + 0.25f * cos(a).absoluteValue), h * 0.006f, Offset(x, y)) } }
}

private fun DrawScope.pentagramAt(c: Offset, r: Float, col: Color, power: Float) {
    val pts = (0 until 5).map { val a = Math.toRadians(-90.0 + it * 72.0); Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat()) }
    listOf(0, 2, 4, 1, 3, 0).zipWithNext().forEach { (i, j) -> lightBeam(pts[i], pts[j], col, r * 0.06f, power) }
}

val LBRP = VisionScene("The Lesser Banishing Ritual of the Pentagram (from above)", listOf(
    "Qabalistic Cross: you stand at the centre, a cross of light within you, facing East." to "ATEH … AMEN",
    "East: trace a pentagram of flaming blue-white light, step forward and project it with the Sign of the Enterer." to "YHVH",
    "South: carry the line of white light round to the South; trace the pentagram." to "ADNI",
    "West: on round; the pentagram blazes in the West." to "AHIH",
    "North: the fourth pentagram; close the circle of white light back in the East." to "AGLA",
    "Arms out in a cross. Before you Raphael, in yellow and violet; behind, Gabriel in blue and orange; at your right hand Michael in scarlet and green; at your left Auriel in the colours of earth." to "RAPHAEL · GABRIEL · MICHAEL · AURIEL",
    "About you flame the pentagrams, and in the column stands the six-rayed star. Close with the Qabalistic Cross." to "ATEH … AMEN"),
    "Golden Dawn (Regardie, The Golden Dawn); colours of the archangels as there") { s, b ->
    drawRect(Field); val c = center; val R = size.minDimension * 0.36f; val br = 0.75f + 0.25f * b
    drawCircle(Color(0xFF2E2A5A), R * 1.25f, c, style = Stroke(1f))
    label("EAST", Offset(c.x, c.y - R * 1.6f), R * 0.08f, Color(0xFFBFB8E8)); label("SOUTH", Offset(c.x + R * 1.25f, c.y - R * 0.3f), R * 0.08f, Color(0xFFBFB8E8))
    label("WEST", Offset(c.x, c.y + R * 1.66f), R * 0.08f, Color(0xFFBFB8E8)); label("NORTH", Offset(c.x - R * 1.25f, c.y - R * 0.3f), R * 0.08f, Color(0xFFBFB8E8))
    val quarters = listOf(Offset(c.x, c.y - R), Offset(c.x + R, c.y), Offset(c.x, c.y + R), Offset(c.x - R, c.y))
    val blue = Color(0xFF7FB2FF)
    for (q in 0 until min(4, s)) pentagramAt(quarters[q], R * 0.22f, blue, br)
    if (s >= 2) { val sweep = if (s >= 5) 360f else (s - 1) * 90f
        drawArc(Color.White.copy(alpha = 0.18f * br), -90f, sweep, false, Offset(c.x - R, c.y - R), Size(2 * R, 2 * R), style = Stroke(R * 0.05f))
        drawArc(Color.White.copy(alpha = 0.85f * br), -90f, sweep, false, Offset(c.x - R, c.y - R), Size(2 * R, 2 * R), style = Stroke(R * 0.012f)) }
    if (s >= 5) { val arch = listOf(Triple("Raphael", Color(0xFFF2D94E), Color(0xFF9B6AD8)), Triple("Michael", Color(0xFFE0402E), Color(0xFF3FAF5A)),
            Triple("Gabriel", Color(0xFF3B6FE0), Color(0xFFF09A3A)), Triple("Auriel", Color(0xFF8C8A3A), Color(0xFF6B3B20)))
        arch.forEachIndexed { i, (n, a, bb) -> val p = Offset(c.x + (quarters[i].x - c.x) * 1.12f, c.y + (quarters[i].y - c.y) * 1.12f)
            val q = Offset(c.x + (quarters[i].x - c.x) * 1.0f, c.y + (quarters[i].y - c.y) * 1.0f)
            drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.5f * br), a.copy(alpha = 0.75f * br), bb.copy(alpha = 0.45f * br), Color.Transparent), q, R * 0.42f), R * 0.42f, q)
            val out = when (i) { 0 -> Offset(c.x, c.y - R * 1.48f); 2 -> Offset(c.x, c.y + R * 1.55f); else -> Offset(q.x, q.y + R * 0.5f) }
            label(n, out, R * 0.09f, a) } }
    if (s >= 6) { val hr = R * 0.18f; val tri = { rot: Double -> (0 until 3).map { val a = Math.toRadians(rot + it * 120.0); Offset(c.x + hr * cos(a).toFloat(), c.y + hr * sin(a).toFloat()) } }
        listOf(tri(-90.0), tri(90.0)).forEach { t -> (t + t.first()).zipWithNext().forEach { (a, bb) -> lightBeam(a, bb, Color(0xFFFFD25A), hr * 0.08f, br) } } }
    lightSphere(c, R * 0.06f, Color.White, if (s == 0 || s == 6) br else 0.5f)
    label("you, facing East", Offset(c.x, c.y + R * 0.42f), R * 0.07f, Color(0xFF9F98C8))
}

/** The scenes a ritual should show, from its name and steps. */
fun visionsFor(name: String, steps: String = ""): List<VisionScene> { val t = (name + " " + steps).lowercase()
    return buildList {
        if (t.contains("middle pillar")) add(MIDDLE_PILLAR)
        if ((t.contains("pentagram") && (t.contains("lesser") || t.contains("lbrp") || t.contains("banishing ritual"))) || t.contains("lbrp")) add(LBRP)
        if (t.contains("qabalistic cross") || t.contains("cabalistic cross") || t.contains("kabbalistic cross") || isNotEmpty()) add(QABALISTIC_CROSS)
    }.distinct() }

/** A scene shown step by step, the light breathing; the step's words below. */
@Composable
fun VisionPlayer(scene: VisionScene, accent: Color = Gold, modifier: Modifier = Modifier) {
    var step by remember(scene.title) { mutableIntStateOf(0) }
    val breath by rememberInfiniteTransition(label = "breath").animateFloat(0f, 1f, infiniteRepeatable(tween(4000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "b")
    Column(modifier.fillMaxWidth()) {
        Canvas(Modifier.fillMaxWidth().aspectRatio(0.9f).semantics { contentDescription = "${scene.title}, step ${step + 1}: ${scene.steps[step].first}" }) { scene.draw(this, step, breath) }
        Text("${step + 1} of ${scene.steps.size} · vibrate: ${scene.steps[step].second}", Modifier.padding(top = 6.dp), color = accent, fontSize = 15.sp)
        Text(scene.steps[step].first, fontSize = 15.sp, lineHeight = 21.sp)
        Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            OutlinedButton({ if (step > 0) step-- }, enabled = step > 0) { Text("Back") }
            Button({ step = (step + 1) % scene.steps.size }) { Text(if (step < scene.steps.size - 1) "Next" else "From the start") } }
        Text("As the Golden Dawn teaches it (${scene.source}); tradition, not the only form. Where your book differs, follow your book.", fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
    }
}

/** The poses library: each sign drawn as a figure of light. */
@Composable
fun PoseCard(key: String, accent: Color = Gold) {
    val p = POSES[key] ?: return
    Column(Modifier.width(150.dp).padding(4.dp)) {
        Canvas(Modifier.magnify("Posture", "Posture card").size(150.dp, 190.dp).semantics { contentDescription = p.name }) { drawRect(Field); bodyFigure(Offset(size.width / 2, size.height * 0.52f), size.height * 0.84f, p) }
        Text(p.name, fontSize = 12.sp, color = accent, lineHeight = 15.sp)
    }
}
