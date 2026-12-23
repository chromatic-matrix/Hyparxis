package net.magnum.ui

import android.graphics.Paint
import androidx.compose.animation.core.animateFloat
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import kotlin.math.*

/*
 * Draco Imperialis: the ouroboros as an engraved and enamelled dragon, drawn entirely in code.
 *
 *  - The body runs once round the ring from the tail, which the jaws hold, to the neck. It is coloured in seven stretches,
 *    one per planet in the order of the owner's circle designs (from the head anticlockwise: Mars, Jupiter, Saturn, Moon,
 *    Mercury, Venus, and the Sun at the head), or in one planet's colours for a planetary realm.
 *  - Each scale is a small rounded diamond with its own shading and highlight, laid in staggered rows; a belly of
 *    transverse plates runs along the inner side, and a crest of gilded spines along the outer side.
 *  - Along the spine, almond cartouches carry the planet's glyph and then its Latin name in Agrippa's Theban letters
 *    (SOL, MARS, IVPITER, SATVRNVS, LVNA, MERCVRIVS, VENVS); the screens say so in English beside the drawing.
 *  - The head has horns, brow ridge, a lit eye with a slit pupil, nostril, teeth, a fanned frill and trailing barbels.
 * It is an illustration, not a copy of any historical image.
 */
object Draco {
    /** The owner's circle palette, by planet (enamel base colours). */
    val ENAMEL = mapOf("Sun" to Color(0xFFD4A62A), "Mars" to Color(0xFFB3262A), "Jupiter" to Color(0xFF2452A8), "Saturn" to Color(0xFF34343F),
        "Moon" to Color(0xFF6B3FA3), "Mercury" to Color(0xFFD9821E), "Venus" to Color(0xFF23905A))
    /** From the head, anticlockwise round the ring. */
    val ORDER = listOf("Mars", "Jupiter", "Saturn", "Moon", "Mercury", "Venus", "Sun")
    val LATIN = mapOf("Sun" to "SOL", "Mars" to "MARS", "Jupiter" to "IVPITER", "Saturn" to "SATVRNVS", "Moon" to "LVNA", "Mercury" to "MERCVRIVS", "Venus" to "VENVS")
    const val CAPTION = "The dragon's seven coloured stretches are the seven planets; the almond cartouches on its back carry each planet's glyph and its Latin name in Theban letters (Sol, Mars, Iupiter, Saturnus, Luna, Mercurius, Venus)."
}

private fun Color.mixC(o: Color, t: Float) = Color(red + (o.red - red) * t, green + (o.green - green) * t, blue + (o.blue - blue) * t, alpha + (o.alpha - alpha) * t)

/**
 * Draws the dragon round centre [c] at radius [r] with body width [w0]. [planet] null = the seven-coloured dragon;
 * a planet name = that planet's dragon (its enamel on every scale, its metal on the spines). [theban] supplies the
 * Theban paint (from [CalligraphyPaints]); without it the cartouches show only glyphs.
 */
fun DrawScope.dracoOuroboros(c: Offset, r: Float, w0: Float, planet: String? = null, theban: Paint? = null, gold: Color = Color(0xFFE2C275)) {
    val headDeg = 86.0                 // head centre (top of the ring); it faces anticlockwise, toward the tail
    val tailDeg = 97.0                 // the tail tip, held in the jaws
    val neckDeg = headDeg - 1.0 + 360  // the body runs on under the head, so the neck flows into it
    fun at(deg: Double, rr: Float) = Offset(c.x + rr * cos(Math.toRadians(deg)).toFloat(), c.y - rr * sin(Math.toRadians(deg)).toFloat())
    val span = neckDeg - tailDeg
    fun width(deg: Double): Float { val s = ((deg - tailDeg) / span).toFloat(); return w0 * (if (s < 0.22f) 0.12f + 0.88f * (s / 0.22f).pow(0.8f) else if (s > 0.95f) 1f - (s - 0.95f) * 1.6f else 1f) }
    fun enamelAt(deg: Double): Color {
        if (planet != null) return Draco.ENAMEL[planet] ?: gold
        // seven stretches from the head going round (anticlockwise means increasing degrees from the neck's far side)
        val fromHead = ((neckDeg - deg) / span).coerceIn(0.0, 1.0)            // 0 at the neck, 1 at the tail
        val idx = (fromHead * 7).coerceAtMost(6.999); val i = idx.toInt(); val f = (idx - i).toFloat()
        val order = listOf("Sun") + Draco.ORDER.dropLast(1).reversed()          // neck(Sun) … then Venus, Mercury, Moon, Saturn, Jupiter, Mars toward the tail
        val a = Draco.ENAMEL.getValue(order[i]); val b = Draco.ENAMEL.getValue(order[min(i + 1, 6)])
        return if (f > 0.88f) a.mixC(b, (f - 0.88f) / 0.12f * 0.5f) else if (f < 0.12f && i > 0) a.mixC(Draco.ENAMEL.getValue(order[i - 1]), (0.12f - f) / 0.12f * 0.5f) else a
    }
    val metal = if (planet != null) (PLANET_METAL[planet] ?: gold) else gold
    val step = 0.6
    // 1 · shadow and dark outline under the whole body
    var d = tailDeg
    while (d < neckDeg) { val e = d + step; drawLine(Color.Black.copy(alpha = 0.55f), at(d, r - 2f), at(e, r - 2f), width(d) + w0 * 0.22f, cap = StrokeCap.Round); d = e }
    d = tailDeg
    while (d < neckDeg) { val e = d + step; drawLine(enamelAt(d).mixC(Color.Black, 0.7f), at(d, r), at(e, r), width(d) + 3f, cap = StrokeCap.Round); d = e }
    // 2 · the belly: pale plates on the inner side, ruled across
    d = tailDeg
    while (d < neckDeg) { val e = d + step; val w = width(d); val belly = enamelAt(d).mixC(Color(0xFFEBDDB0), 0.55f)
        drawLine(belly, at(d, r - w * 0.3f), at(e, r - w * 0.3f), w * 0.36f, cap = StrokeCap.Butt); d = e }
    d = tailDeg + 1.0
    while (d < neckDeg - 0.5) { val w = width(d); drawLine(enamelAt(d).mixC(Color.Black, 0.55f), at(d, r - w * 0.12f), at(d, r - w * 0.48f), max(0.8f, w * 0.03f)); d += max(1.1, (w / r * 57.3 * 0.22)) }
    d = tailDeg
    while (d < neckDeg) { val e = d + step; val w = width(d); drawLine(enamelAt(d).mixC(Color.Black, 0.55f), at(d, r + w * 0.16f), at(e, r + w * 0.16f), w * 0.62f, cap = StrokeCap.Butt); d = e }
    // 3 · the scales: staggered rows of rounded diamonds across the back
    val circ = r * Math.toRadians(1.0).toFloat()     // pixels per degree
    d = tailDeg + 0.4; var col = 0
    while (d < neckDeg - 0.3) {
        val w = width(d); val s = max(2.4f, w * 0.19f); val rows = max(1, ((w * 0.6f) / (s * 0.95f)).toInt() + 1)
        val base = enamelAt(d); val hi = base.mixC(Color.White, 0.55f); val lo = base.mixC(Color.Black, 0.55f)
        val ang = Math.toRadians(d); val tx = -sin(ang).toFloat(); val ty = -cos(ang).toFloat()   // tangent (increasing degrees)
        val nx = cos(ang).toFloat(); val ny = -sin(ang).toFloat()                                 // outward normal
        for (k in (0 until rows).reversed()) {    // outer rows first, so each inner row overlaps the one beyond it
            val across = -w * 0.12f + (k + if (col % 2 == 0) 0f else 0.5f) * s * 0.95f
            if (across > w * 0.46f || across < -w * 0.14f) continue
            val p = Offset(c.x + (r + across) * nx, c.y + (r + across) * ny)
            val dl = s * 1.0f; val dw = s * 0.72f
            val path = Path().apply {
                moveTo(p.x + tx * dl, p.y + ty * dl)
                quadraticBezierTo(p.x + nx * dw * 1.1f, p.y + ny * dw * 1.1f, p.x - tx * dl * 0.7f, p.y - ty * dl * 0.7f)
                quadraticBezierTo(p.x - nx * dw * 1.1f, p.y - ny * dw * 1.1f, p.x + tx * dl, p.y + ty * dl); close() }
            drawPath(path, Brush.radialGradient(listOf(hi, base, lo), Offset(p.x + nx * dw * 0.4f + tx * dl * 0.2f, p.y + ny * dw * 0.4f + ty * dl * 0.2f), dl * 1.3f))
            drawPath(path, lo.mixC(Color.Black, 0.4f), style = Stroke(max(0.6f, s * 0.09f)))
            drawCircle(Color.White.copy(alpha = 0.55f), max(0.6f, s * 0.12f), Offset(p.x + nx * dw * 0.35f + tx * dl * 0.25f, p.y + ny * dw * 0.35f + ty * dl * 0.25f))
        }
        d += (s * 1.02f / circ).toDouble(); col++
    }
    // 4 · the crest: gilded spines along the outer edge, leaning back toward the tail
    d = tailDeg + 4
    while (d < neckDeg - 2) { val w = width(d); if (w > w0 * 0.3f) {
        val h = w * 0.34f; val b1 = at(d - 0.9, r + w * 0.46f); val b2 = at(d + 0.9, r + w * 0.46f); val tip = at(d + 1.6, r + w * 0.46f + h)
        drawPath(Path().apply { moveTo(b1.x, b1.y); lineTo(tip.x, tip.y); lineTo(b2.x, b2.y); close() }, Brush.linearGradient(listOf(metal.mixC(Color.Black, 0.45f), metal, metal.mixC(Color.White, 0.5f)), b1, tip))
        drawPath(Path().apply { moveTo(b1.x, b1.y); lineTo(tip.x, tip.y); lineTo(b2.x, b2.y) }, metal.mixC(Color.Black, 0.6f), style = Stroke(0.8f)) }
        d += max(2.4, (w / circ * 0.55).toDouble()) }
    // rim light along the outer edge
    d = tailDeg
    while (d < neckDeg) { val e = d + step; val w = width(d); drawLine(Color.White.copy(alpha = 0.16f), at(d, r + w * 0.4f), at(e, r + w * 0.4f), max(1f, w * 0.05f)); d = e }
    // 5 · cartouches along the spine: each planet's glyph, then its Latin name in Theban
    val order = listOf("Sun") + Draco.ORDER.dropLast(1).reversed()
    val segs = if (planet != null) listOf(planet) else order
    segs.forEachIndexed { si, p ->
        val from = if (planet != null) tailDeg + span * 0.24 else neckDeg - span * (si + 1) / 7.0
        val to = if (planet != null) neckDeg - span * 0.04 else neckDeg - span * si / 7.0
        val marks = listOf(GLYPH[p] ?: "") + (Draco.LATIN[p] ?: "").map { it.toString() }
        val n = marks.size; val gap = (to - from) / (n + 1)
        if (width(from) < w0 * 0.5f) return@forEachIndexed
        marks.forEachIndexed { k, m ->
            val dd = to - gap * (k + 1); val w = width(dd); val cen = at(dd, r + w * 0.14f)
            val ang = Math.toRadians(dd); val tx = -sin(ang).toFloat(); val ty = -cos(ang).toFloat(); val nx = cos(ang).toFloat(); val ny = -sin(ang).toFloat()
            val L = min(gap.toFloat() * circ * 0.46f, w * 0.34f); val H = L * 0.52f
            val almond = Path().apply { moveTo(cen.x + tx * L, cen.y + ty * L)
                quadraticBezierTo(cen.x + nx * H * 2f, cen.y + ny * H * 2f, cen.x - tx * L, cen.y - ty * L)
                quadraticBezierTo(cen.x - nx * H * 2f, cen.y - ny * H * 2f, cen.x + tx * L, cen.y + ty * L); close() }
            drawPath(almond, Color(0xFF0B0B12)); drawPath(almond, Brush.linearGradient(listOf(gold.mixC(Color.White, 0.4f), gold, gold.mixC(Color.Black, 0.4f)), cen + Offset(tx * L, ty * L), cen - Offset(tx * L, ty * L)), style = Stroke(max(1f, L * 0.11f)))
            if (k == 0) glyph(m, cen, L * 0.85f, gold.mixC(Color.White, 0.3f), bold = true)
            else if (theban != null) drawIntoCanvas { cv -> theban.textSize = L * 0.95f; theban.color = gold.mixC(Color.White, 0.2f).toArgb(); val fm = theban.fontMetrics
                cv.nativeCanvas.save(); cv.nativeCanvas.rotate((-(dd) + 90).toFloat() + 180f, cen.x, cen.y)
                cv.nativeCanvas.drawText(m, cen.x, cen.y - (fm.ascent + fm.descent) / 2f, theban); cv.nativeCanvas.restore() }
        }
    }
    // 6 · the tail: a spade-tipped end inside the jaws
    run { val tip = at(tailDeg, r); val back = at(tailDeg - 1.8, r); val ang = Math.toRadians(tailDeg); val nx = cos(ang).toFloat(); val ny = -sin(ang).toFloat()
        val sw = w0 * 0.3f; val fw = Offset(tip.x + (tip.x - back.x) * 1.2f, tip.y + (tip.y - back.y) * 1.2f)
        drawPath(Path().apply { moveTo(back.x + nx * sw * 0.3f, back.y + ny * sw * 0.3f); lineTo(tip.x + nx * sw, tip.y + ny * sw); lineTo(fw.x, fw.y); lineTo(tip.x - nx * sw, tip.y - ny * sw); lineTo(back.x - nx * sw * 0.3f, back.y - ny * sw * 0.3f); close() },
            Brush.linearGradient(listOf(metal.mixC(Color.White, 0.4f), metal, metal.mixC(Color.Black, 0.5f)), tip + Offset(nx * sw, ny * sw), tip - Offset(nx * sw, ny * sw))) }
    // 7 · the head, then a jewelled gold collar where the skull meets the neck (a dragon "gorged", as heralds say)
    dracoHead(at(headDeg, r), Math.toRadians(headDeg), w0, enamelAt(neckDeg - 0.5), metal, gold)

}

/** The dragon's head at [hc], the ring's angle [ang] (radians); it faces along the ring toward increasing angle. */
private fun DrawScope.dracoHead(hc: Offset, ang: Double, w0: Float, enamel: Color, metal: Color, gold: Color) {
    // forward (toward the tail) and up (outward), tilted 12° nose-up so the skull's back settles onto the curving neck
    val ftx = -sin(ang).toFloat(); val fty = -cos(ang).toFloat(); val fnx = cos(ang).toFloat(); val fny = -sin(ang).toFloat()
    val ct = cos(Math.toRadians(12.0)).toFloat(); val st = sin(Math.toRadians(12.0)).toFloat()
    val tx = ct * ftx + st * fnx; val ty = ct * fty + st * fny; val nx = -st * ftx + ct * fnx; val ny = -st * fty + ct * fny
    val u = w0 * 1.12f
    fun L(x: Float, y: Float) = Offset(hc.x + (x * tx + y * nx) * u, hc.y + (x * ty + y * ny) * u)
    fun poly(vararg pts: Pair<Float, Float>, smooth: Boolean = true): Path = Path().apply {
        val q = pts.map { L(it.first, it.second) }; moveTo(q[0].x, q[0].y)
        if (!smooth) q.drop(1).forEach { lineTo(it.x, it.y) } else for (i in 1 until q.size) { val m = Offset((q[i - 1].x + q[i].x) / 2, (q[i - 1].y + q[i].y) / 2); quadraticBezierTo(q[i - 1].x, q[i - 1].y, m.x, m.y) }
        if (smooth) lineTo(q.last().x, q.last().y); close() }
    val dark = enamel.mixC(Color.Black, 0.65f); val light = enamel.mixC(Color.White, 0.45f)
    // horns, sweeping back over the neck
    for ((y0, len, wv) in listOf(Triple(0.78f, 2.3f, 0.2f), Triple(0.6f, 1.9f, 0.16f))) {
        val horn = poly(-0.35f to y0, -1.0f to y0 + 0.35f, -1.6f to y0 + 0.55f, -0.35f - len to y0 + 0.62f, -1.5f to y0 + 0.35f, -0.9f to y0 + 0.08f, -0.2f to y0 - wv, smooth = true)
        drawPath(horn, Brush.linearGradient(listOf(Color(0xFFF2E6C4), Color(0xFFB59A62), Color(0xFF5E4A26)), L(-0.3f, y0), L(-0.35f - len, y0 + 0.6f)))
        drawPath(horn, Color(0xFF3A2C14), style = Stroke(1f))
        for (k in 1..5) { val t = k / 6f; drawLine(Color(0xFF6E5A30), L(-0.35f - len * t * 0.95f, y0 + 0.62f * t + 0.03f), L(-0.35f - len * t * 0.95f + 0.12f, y0 + 0.62f * t - 0.12f), 0.9f) }
    }
    // the frill behind the jaw: a fan of spines with a membrane
    val frillRoot = -0.95f to -0.15f
    val tips = listOf(-2.0f to 0.05f, -2.15f to -0.4f, -2.0f to -0.85f, -1.7f to -1.2f, -1.25f to -1.35f)
    drawPath(Path().apply { val r0 = L(frillRoot.first, frillRoot.second); moveTo(r0.x, r0.y); tips.forEach { val p = L(it.first, it.second); lineTo(p.x, p.y) }; close() }, Brush.radialGradient(listOf(enamel.mixC(Color.White, 0.2f).copy(alpha = 0.9f), enamel.mixC(Color.Black, 0.5f).copy(alpha = 0.85f)), L(frillRoot.first, frillRoot.second), u * 2.2f))
    tips.forEach { drawLine(gold, L(frillRoot.first, frillRoot.second), L(it.first, it.second), 1.4f) }
    // lower jaw (open), mouth, upper head
    val lower = poly(-0.55f to -0.05f, 0.4f to -0.42f, 1.35f to -0.55f, 1.55f to -0.48f, 0.9f to -0.3f, -0.2f to -0.12f)
    drawPath(poly(-0.5f to -0.02f, 0.6f to -0.28f, 1.45f to -0.45f, 1.55f to 0.05f, 0.4f to 0.05f), Color(0xFF3A0A10))   // the mouth's dark
    drawPath(lower, Brush.linearGradient(listOf(light, enamel, dark), L(0f, -0.1f), L(0f, -0.6f))); drawPath(lower, dark.mixC(Color.Black, 0.5f), style = Stroke(1.1f))
    val upper = poly(-2.05f to 0.42f, -1.7f to 0.56f, -1.3f to 0.66f, -0.9f to 0.78f, -0.25f to 0.82f, 0.15f to 0.68f, 0.7f to 0.52f, 1.35f to 0.36f, 1.78f to 0.2f, 1.7f to 0.04f, 1.1f to 0.04f, 0.2f to -0.02f, -0.55f to -0.05f, -1.05f to -0.3f, -1.6f to -0.42f, -2.05f to -0.38f)
    drawPath(upper, Brush.linearGradient(listOf(light, enamel, dark), L(0f, 0.85f), L(0f, -0.2f))); drawPath(upper, dark.mixC(Color.Black, 0.5f), style = Stroke(1.2f))
    for (k in 0..2) { val x = -0.95f - k * 0.22f; val y = -0.28f - k * 0.08f
        drawPath(poly(x to y, x - 0.32f to y - 0.32f, x - 0.14f to y + 0.02f, smooth = false), Brush.linearGradient(listOf(metal.mixC(Color.White, 0.4f), metal.mixC(Color.Black, 0.4f)), L(x, y), L(x - 0.3f, y - 0.3f))) }
    drawPath(Path().apply { val a = L(-0.6f, 0.62f); val b = L(0.6f, 0.47f); val e = L(1.55f, 0.24f); moveTo(a.x, a.y); quadraticBezierTo(b.x, b.y, e.x, e.y) }, Color.White.copy(alpha = 0.35f), style = Stroke(u * 0.06f, cap = StrokeCap.Round))
    // teeth
    for (k in 0..7) { val x = 0.15f + k * 0.18f; drawPath(poly(x to 0.04f, x + 0.06f to -0.13f, x + 0.12f to 0.04f, smooth = false), Color(0xFFF4EEDC)) }
    for (k in 0..6) { val x = 0.2f + k * 0.18f; val y = -0.28f - k * 0.03f; drawPath(poly(x to y, x + 0.06f to y + 0.14f, x + 0.12f to y - 0.01f, smooth = false), Color(0xFFF4EEDC)) }
    // head scales and brow ridge
    for (k in 0..9) { val x = -1.3f + k * 0.26f; val y = 0.45f - abs(x - 0.0f) * 0.12f
        drawArc(dark.copy(alpha = 0.7f), 200f, 140f, false, L(x - 0.1f, y + 0.1f).let { Offset(it.x - u * 0.1f, it.y - u * 0.1f) }, androidx.compose.ui.geometry.Size(u * 0.2f, u * 0.2f), style = Stroke(0.9f)) }
    drawPath(poly(-0.4f to 0.66f, 0.05f to 0.84f, 0.55f to 0.62f, 0.05f to 0.68f), metal.mixC(Color.White, 0.2f))
    // a jewelled gold collar where the skull meets the neck (the dragon "gorged", as heralds say)
    for ((x, sh) in listOf(-2.05f to 0.45f, -1.88f to 0f, -1.71f to 0.3f)) drawLine(gold.mixC(Color.Black, sh), L(x, -0.55f), L(x, 0.62f), u * 0.13f, cap = StrokeCap.Round)
    for (k in 0..4) { val pp = L(-1.88f, -0.42f + k * 0.24f); drawCircle(if (k == 2) Color(0xFF2E9E5B) else Color(0xFFB0124A), u * 0.065f, pp); drawCircle(Color.White.copy(alpha = 0.6f), u * 0.022f, pp + Offset(-u * 0.02f, -u * 0.02f)) }
    // the eye: amber, lit, with a slit pupil
    val eye = L(0.22f, 0.45f); val er = u * 0.17f
    drawCircle(Brush.radialGradient(listOf(Color(0xFFFFE9A0).copy(alpha = 0.6f), Color.Transparent), eye, er * 2.6f), er * 2.6f, eye)
    drawOval(Brush.radialGradient(listOf(Color(0xFFFFF2B0), Color(0xFFF0A22A), Color(0xFF7A3A08)), eye, er), topLeft = Offset(eye.x - er, eye.y - er * 0.7f), size = androidx.compose.ui.geometry.Size(er * 2, er * 1.4f))
    drawOval(Color.Black, topLeft = Offset(eye.x - er * 0.16f, eye.y - er * 0.62f), size = androidx.compose.ui.geometry.Size(er * 0.32f, er * 1.24f))
    drawCircle(Color.White, er * 0.18f, Offset(eye.x - er * 0.35f, eye.y - er * 0.3f))
    // nostril and barbels trailing back
    drawCircle(Color.Black.copy(alpha = 0.8f), u * 0.05f, L(1.5f, 0.24f))
    for ((y1, y2) in listOf(0.1f to -0.9f, 0.0f to -1.4f)) {
        val p0 = L(1.55f, y1); val p1 = L(0.6f, y1 - 0.9f); val p2 = L(-0.6f, y2 + 0.4f); val p3 = L(-1.4f, y2)
        drawPath(Path().apply { moveTo(p0.x, p0.y); cubicTo(p1.x, p1.y, p2.x, p2.y, p3.x, p3.y) }, gold, style = Stroke(1.4f, cap = StrokeCap.Round)) }
}

/** Loading ring (UI audit option 2): the ouroboros turning slowly, with a line of text beneath. Replaces bare "Reading the sky…" lines. */
@androidx.compose.runtime.Composable
fun OuroborosLoader(text: String, modifier: androidx.compose.ui.Modifier = androidx.compose.ui.Modifier, planet: String? = null) {
    val turn by androidx.compose.animation.core.rememberInfiniteTransition(label = "ouro").animateFloat(0f, 360f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(9000, easing = androidx.compose.animation.core.LinearEasing)), label = "turn")
    androidx.compose.foundation.layout.Column(modifier.fillMaxWidth().padding(vertical = 18.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
        val ring = rememberRingDragon(planet)
        androidx.compose.foundation.Canvas(androidx.compose.ui.Modifier.size(120.dp).semantics { contentDescription = text }) {
            rotate(turn) { if (!paintedDragon(ring, center, size.minDimension * 0.38f)) dracoOuroboros(center, size.minDimension * 0.38f, size.minDimension * 0.07f, planet) } }
        androidx.compose.material3.Text(text, androidx.compose.ui.Modifier.padding(top = 8.dp), color = Dim, fontSize = 14.sp)
    }
}
