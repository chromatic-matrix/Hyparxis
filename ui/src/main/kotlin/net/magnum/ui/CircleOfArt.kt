package net.magnum.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

object ArtCircleState { val open = mutableStateOf(false) }
/** Set by the app that carries AR (the Suite): opens the circle on the real floor. Null where AR is not built in. */
object ArHooks { var openCircle: (() -> Unit)? = null }

/**
 * The circle of art (owner request 14 Dec 2026): a 9 ft working circle drawn for the operator standing at its centre facing East.
 * Every inscription is set with its tops outward, so it reads upright from the centre. It is a composed circle, not a copy of one
 * grimoire's figure: each ring is a set of names the Golden Dawn and the Solomonic books use, and the guide below gives each with its
 * meaning and source.
 */
object CircleOfArt {
    data class Ring(val name: String, val words: List<String>, val script: String, val english: String, val source: String)
    val QUARTER_NAMES = listOf("יהוה", "אדני", "אהיה", "אגלא")                 // E S W N, as the LBRP vibrates them
    val QUARTER_LATIN = listOf("YHVH", "ADONAI", "EHEIEH", "AGLA")
    val ARCHANGELS = listOf("רפאל" to "RAPHAEL", "מיכאל" to "MICHAEL", "גבריאל" to "GABRIEL", "אוריאל" to "AURIEL")
    val QUARTER_COLOURS = listOf(Color(0xFFF2D94E), Color(0xFFE0402E), Color(0xFF3B6FE0), Color(0xFF8C8A3A))
    val RINGS = listOf(
        Ring("Outer ring", QUARTER_NAMES, "Hebrew", "YHVH, Adonai (my Lord), Eheieh (I am), AGLA (Thou art mighty for ever, O Lord)", "the four names of the Lesser Ritual of the Pentagram (Golden Dawn, Regardie)"),
        Ring("Second ring", QUARTER_LATIN, "Latin letters", "the same four names, so they can be read and vibrated", "as above"),
        Ring("Seven sanctuaries", SacredNames.HEBREW.values.toList(), "Hebrew", SacredNames.PLANETS_ENGLISH, SacredNames.SOURCE),
        Ring("Quarters", ARCHANGELS.map { it.first }, "Hebrew", "Raphael (East, air), Michael (South, fire), Gabriel (West, water), Auriel (North, earth)", "the archangels of the quarters (Golden Dawn)"),
    )
    const val FEET = 9.0

    /** Words set round a circle of radius [r], tops outward, as many repetitions of [words] as fit, evenly spaced. */
    fun DrawScope.ringWords(c: Offset, r: Float, words: List<String>, p: android.graphics.Paint, px: Float, sep: Float = 0.9f, startDeg: Float = 0f) = drawContext.canvas.nativeCanvas.let { cv ->
        p.textSize = px; p.textAlign = android.graphics.Paint.Align.CENTER
        val widths = words.map { p.measureText(it).coerceAtLeast(px) }
        val unit = widths.sum() + words.size * px * sep; val circ = 2 * PI.toFloat() * r
        val reps = max(1, (circ / unit).toInt()); val scale = circ / (unit * reps)
        var along = 0f
        repeat(reps) { words.forEachIndexed { i, w -> val span = (widths[i] + px * sep) * scale; val mid = along + span / 2
            val deg = startDeg + mid / circ * 360f
            cv.save(); cv.rotate(deg, c.x, c.y); cv.drawText(w, c.x, c.y - r + px * 0.35f, p); cv.restore(); along += span } }
    }

    /** The whole circle at [c] with radius [R]; [glow] 0..1 animates the light. East is at the top. */
    fun DrawScope.drawCircleOfArt(c: Offset, R: Float, cal: CalligraphyPaints, glow: Float = 0.6f) {
        val gold = Color(0xFFE3C275); val pale = Color(0xFFF4E7C0)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF1A1440), Color(0xFF0C0A24), Color(0xFF05040F)), c, R * 1.05f), R * 1.05f, c)
        drawCircle(Brush.radialGradient(listOf(Color.Transparent, gold.copy(alpha = 0.10f + 0.08f * glow), Color.Transparent), c, R * 1.08f), R * 1.08f, c)
        // borders
        listOf(0.985f to 0.006f, 0.965f to 0.002f, 0.88f to 0.003f, 0.865f to 0.0015f, 0.79f to 0.002f, 0.56f to 0.003f, 0.545f to 0.0015f).forEach { (f, w) ->
            drawCircle(gold, R * f, c, style = Stroke(R * w)) }
        // a degree scale between the borders, every degree, longer every ten
        for (d in 0 until 360) { val a = Math.toRadians(d.toDouble()); val r0 = R * if (d % 10 == 0) 0.966f else 0.975f
            drawLine(gold.copy(alpha = if (d % 10 == 0) 0.9f else 0.45f), Offset(c.x + r0 * cos(a).toFloat(), c.y + r0 * sin(a).toFloat()), Offset(c.x + R * 0.984f * cos(a).toFloat(), c.y + R * 0.984f * sin(a).toFloat()), R * 0.0015f) }
        // outer ring: the four names in Hebrew, large
        with(this@drawCircleOfArt) { ringWords(c, R * 0.93f, QUARTER_NAMES, cal.hebrew(pale), R * 0.052f, 1.4f) }
        // second ring: the same in Latin letters
        with(this@drawCircleOfArt) { ringWords(c, R * 0.832f, QUARTER_LATIN, cal.latin(gold.copy(alpha = 0.95f)), R * 0.03f, 1.6f) }
        // seven sanctuaries
        val planets = SacredNames.HEBREW.keys.toList()
        val sv = (0 until 7).map { i -> val a = Math.toRadians(-90.0 + i * 360.0 / 7 + 360.0 / 14); Offset(c.x + R * 0.67f * cos(a).toFloat(), c.y + R * 0.67f * sin(a).toFloat()) }
        for (i in 0 until 7) drawLine(gold.copy(alpha = 0.22f + 0.1f * glow), sv[i], sv[(i + 3) % 7], R * 0.0025f)      // the heptagram {7/3} joining the sanctuaries
        planets.forEachIndexed { i, pl -> val m = sv[i]
            val pc = PLANET_COLOR[pl] ?: gold; val mr = R * 0.062f
            drawCircle(Brush.radialGradient(listOf(pc.copy(alpha = 0.55f + 0.2f * glow), pc.copy(alpha = 0.15f), Color.Transparent), m, mr * 1.8f), mr * 1.8f, m)
            drawCircle(Color(0xFF0C0A24), mr, m); drawCircle(pc, mr, m, style = Stroke(R * 0.004f))
            glyph(GLYPH[pl] ?: "", m, mr * 0.9f, pale, true)
            val deg = (i * 360.0 / 7 + 360.0 / 14).toFloat()
            drawContext.canvas.nativeCanvas.apply { save(); rotate(deg, c.x, c.y)
                val hp = cal.hebrew(pale); hp.textSize = R * 0.026f; drawText(SacredNames.HEBREW.getValue(pl), c.x, c.y - R * 0.67f - mr * 1.25f, hp)
                val lp = cal.latin(pale.copy(alpha = 0.9f)); lp.textSize = R * 0.019f; drawText(SacredNames.LATIN.getValue(pl), c.x, c.y - R * 0.67f + mr * 1.75f, lp); restore() } }
        // quarters: pentagrams of light with the archangels
        for (q in 0 until 4) { val deg = q * 90f; val a = Math.toRadians(-90.0 + deg); val m = Offset(c.x + R * 0.44f * cos(a).toFloat(), c.y + R * 0.44f * sin(a).toFloat())
            val pr = R * 0.085f; val pts = (0 until 5).map { val t = Math.toRadians(-90.0 + deg + it * 72.0); Offset(m.x + pr * cos(t).toFloat(), m.y + pr * sin(t).toFloat()) }
            drawCircle(Brush.radialGradient(listOf(QUARTER_COLOURS[q].copy(alpha = 0.35f + 0.2f * glow), Color.Transparent), m, pr * 2.2f), pr * 2.2f, m)
            listOf(0, 2, 4, 1, 3, 0).zipWithNext().forEach { (i, j) -> lightBeam(pts[i], pts[j], Color(0xFF8FBFFF), R * 0.004f, 0.8f + 0.2f * glow) }
            drawContext.canvas.nativeCanvas.apply { save(); rotate(deg, c.x, c.y)
                val hp = cal.hebrew(QUARTER_COLOURS[q]); hp.textSize = R * 0.034f; drawText(ARCHANGELS[q].first, c.x, c.y - R * 0.44f + pr * 1.55f, hp)
                val lp = cal.latin(pale); lp.textSize = R * 0.02f; drawText(ARCHANGELS[q].second + " · " + listOf("EAST", "SOUTH", "WEST", "NORTH")[q], c.x, c.y - R * 0.44f + pr * 2.05f, lp); restore() } }
        // centre: the six-rayed star, the operator's place, the arrow to the East
        val hr = R * 0.12f
        listOf(-90.0, 90.0).forEach { rot -> val t = (0 until 3).map { val a = Math.toRadians(rot + it * 120.0); Offset(c.x + hr * cos(a).toFloat(), c.y + hr * sin(a).toFloat()) }
            (t + t.first()).zipWithNext().forEach { (a, b) -> lightBeam(a, b, Color(0xFFFFD25A), R * 0.004f, 0.75f + 0.25f * glow) } }
        lightSphere(c, R * 0.025f, Color.White, 0.6f + 0.4f * glow)
        val arrow = Path().apply { moveTo(c.x, c.y - R * 0.27f); lineTo(c.x - R * 0.02f, c.y - R * 0.235f); lineTo(c.x + R * 0.02f, c.y - R * 0.235f); close() }
        drawPath(arrow, pale.copy(alpha = 0.8f))
        val lp = cal.latin(pale.copy(alpha = 0.85f)); lp.textSize = R * 0.02f
        drawContext.canvas.nativeCanvas.drawText("STAND HERE · FACE EAST", c.x, c.y + R * 0.2f, lp)
    }

    /** A square bitmap of the circle, [px] pixels across (for printing, the AR floor texture, or sharing). */
    fun bitmap(ctx: android.content.Context, px: Int = 4096): android.graphics.Bitmap {
        val img = ImageBitmap(px, px); val cal = CalligraphyPaints(ctx)
        androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(androidx.compose.ui.unit.Density(1f), androidx.compose.ui.unit.LayoutDirection.Ltr, Canvas(img), Size(px.toFloat(), px.toFloat())) {
            drawCircleOfArt(Offset(px / 2f, px / 2f), px / 2f * 0.97f, cal, 0.6f) }
        return img.asAndroidBitmap()
    }
}

/** The circle on screen: pinch to zoom (to read any inscription), drag to move, double-tap to reset; the guide below. */
@Composable
fun CircleOfArtScreen(accent: Color, onBack: () -> Unit, onAr: (() -> Unit)? = null) {
    val cal = rememberCalligraphy()
    var scale by remember { mutableFloatStateOf(1f) }; var pan by remember { mutableStateOf(Offset.Zero) }
    val glow by rememberInfiniteTransition(label = "circle").animateFloat(0f, 1f, infiniteRepeatable(tween(5000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "g")
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Circle of art", "9 ft · for the operator at the centre, facing East", accent, onBack) }
        item { Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
            Canvas(Modifier.fillMaxSize().semantics { contentDescription = "The circle of art: four names, seven planetary sanctuaries, four quarters, the star at the centre. Pinch to zoom." }
                .pointerInput(Unit) { detectTransformGestures { _, p, z, _ -> scale = (scale * z).coerceIn(1f, 12f); pan = if (scale <= 1.01f) Offset.Zero else pan + p } }
                .pointerInput(Unit) { detectTapGestures(onDoubleTap = { scale = 1f; pan = Offset.Zero }) }) {
                withTransform({ translate(pan.x, pan.y); scale(scale, scale, center) }) { with(CircleOfArt) { drawCircleOfArt(center, size.minDimension / 2 * 0.98f, cal, glow) } } }
            Text(if (scale > 1.01f) "×%.1f · double-tap to reset".format(scale) else "Pinch to read the inscriptions", Modifier.align(androidx.compose.ui.Alignment.BottomCenter).padding(6.dp), fontSize = 12.sp, color = Dim) } }
        if (onAr != null) item { Button(onAr, Modifier.fillMaxWidth().padding(12.dp)) { Text("Place it on the floor (AR)") } }
        item { Section("What the circle says", accent) {
            CircleOfArt.RINGS.forEach { r -> Text(r.name, Modifier.padding(top = 6.dp), color = accent, fontSize = 15.sp); Text(r.words.joinToString("  ·  "), fontSize = 17.sp)
                Text("${r.script}: ${r.english}", fontSize = 14.sp); Text("Source: ${r.source}", fontSize = 12.sp, color = Dim) }
            Text("Centre", Modifier.padding(top = 6.dp), color = accent, fontSize = 15.sp); Text("The six-rayed star in gold: \"in the column stands the six-rayed star\". The arrow points East; you stand on the star.", fontSize = 14.sp)
            Text("Every inscription is set with its top outward, so you read it upright from the centre. A composed circle: its parts come from the Golden Dawn and the planetary tables, not from one grimoire's figure.", fontSize = 12.sp, color = Dim) } }
        item { Section("How to use it", accent) {
            listOf("Lay out or project the circle so the arrow points to true East (the AR view turns it by the compass).", "Enter from the West side, walk sunwise (clockwise) to the centre and face East.",
                "Open with the Qabalistic Cross and the Lesser Banishing Ritual of the Pentagram: trace each pentagram over the one drawn at its quarter, vibrating the name written there.",
                "Call the archangels at their quarters as the names stand. Work at the centre; do not reach or step outside the outer ring during the operation.",
                "Close with the banishing ritual again and leave by the West, walking sunwise.").forEachIndexed { i, t -> Text("${i + 1}. $t", fontSize = 14.sp, lineHeight = 20.sp) } } }
        item { Section("Consecrating it", accent) {
            Text("A common Golden Dawn pattern (tradition; follow your own book where it differs): purify the circle with water, sprinkling at the East, South, West and North, saying \"So therefore first the priest who governeth the works of fire must sprinkle with the lustral waters of the loud resounding sea\"; then consecrate with fire, censing the four quarters, saying \"And when after all the phantoms are vanished, thou shalt see that holy and formless fire…\" (Golden Dawn Neophyte ritual, from the Chaldean Oracles; public domain). Then trace the circle once sunwise with the wand or sword, and declare it consecrated.", fontSize = 14.sp, lineHeight = 20.sp)
            Text("A projected circle cannot be sprinkled or censed: consecrate the space and the chalk line instead.", fontSize = 12.sp, color = Dim) } }
        item { Section("Second protection: the chalk line", accent) {
            Text("With the AR circle placed, walk round it once sunwise and draw a chalk line on the real floor along its outer ring (a 9 ft circle is about 28 ft 3 in round). Then the circle holds even if the phone is put down or the AR view drifts.", fontSize = 14.sp, lineHeight = 20.sp)
            Text("Tip: tie a string 4 ft 6 in long to a peg at the centre and walk the chalk round at its end.", fontSize = 13.sp, color = Dim) } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
