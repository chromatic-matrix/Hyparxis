package net.magnum.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import net.magnum.core.Palette
import net.magnum.core.SkyGeometry
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

val Brass = Color(0xFFC9A45C); val BrassDark = Color(0xFF6B5428)

private val ASPECT_COLOUR = mapOf("conjunct" to Color(0xFFE8D08A), "sextile" to Color(0xFF5FD3C2), "trine" to Color(0xFF6FA8FF), "square" to Color(0xFFFF6B6B), "opposite" to Color(0xFFE05AA0))

/**
 * Brass astrolabe (Magus's observatory). Everything drawn from calculation is geometry: the zodiac ring (0° Aries at the
 * left, signs counter-clockwise as on a chart), the planets at their longitudes (℞ when retrograde), chords for the major
 * aspects between them (lit for the selected planet), the 24 planetary hours coloured by ruler with a hand at the moment
 * shown, and at the hub the Moon lit to its calculated illumination (waxing lit on the right, as seen from the north).
 *
 * Touch (1.14.0): tap a planet to select it (tap empty space to clear); drag around the ring to turn time, one full turn
 * = 24 hours (clockwise = forward). The hub and the corners are left free so the page still scrolls.
 */
@Composable
fun AstrolabeDial(planets: Map<String, Double>, hours: List<Pair<String, Boolean>>, currentHour: Int, hourFraction: Float, modifier: Modifier = Modifier,
                  retro: Set<String> = emptySet(), selected: String? = null, moon: Pair<Float, Boolean>? = null, travelling: Boolean = false,
                  onTap: ((String?) -> Unit)? = null, onTurn: ((Float) -> Unit)? = null, onTurnEnd: (() -> Unit)? = null) {
    val still = net.magnum.core.Settings.effects != "full" || reducedMotion()
    val shimmer by if (still) remember { mutableFloatStateOf(0f) } else rememberInfiniteTransition(label = "brass").animateFloat(0f, 360f, infiniteRepeatable(tween(20_000, easing = LinearEasing)), label = "sh")
    val pulse by if (still) remember { mutableFloatStateOf(0.5f) } else rememberInfiniteTransition(label = "pulse").animateFloat(0f, 1f, infiniteRepeatable(tween(1_600), RepeatMode.Reverse), label = "p")
    val ctx = LocalContext.current
    val symbols = remember { runCatching { ctx.resources.getFont(R.font.noto_symbols) }.getOrNull() }
    val signs = listOf("♈︎", "♉︎", "♊︎", "♋︎", "♌︎", "♍︎", "♎︎", "♏︎", "♐︎", "♑︎", "♒︎", "♓︎")
    val glyph = mapOf("Sun" to "☉", "Moon" to "☽", "Mercury" to "☿", "Venus" to "♀", "Mars" to "♂", "Jupiter" to "♃", "Saturn" to "♄").mapValues { it.value + "︎" }
    val hits = remember(planets) { SkyGeometry.aspects(planets) }
    val lonNow by rememberUpdatedState(planets)
    var gesture = Modifier.fillMaxWidth().aspectRatio(1f).padding(androidx.compose.ui.unit.Dp(8f))
    if (onTap != null) gesture = gesture.pointerInput(Unit) {
        detectTapGestures { p -> val c = Offset(size.width / 2f, size.height / 2f); val R = minOf(size.width, size.height) / 2f
            val hit = lonNow.entries.map { (n, lon) -> val a = Math.toRadians(180.0 - lon); n to hypot(p.x - (c.x + R * 0.72f * cos(a).toFloat()), p.y - (c.y - R * 0.72f * sin(a).toFloat())) }
                .filter { it.second < R * 0.11f }.minByOrNull { it.second }?.first
            onTap(hit) }
    }
    if (onTurn != null) gesture = gesture.pointerInput(Unit) {
        var last: Float? = null
        detectDragGestures(onDragStart = { p -> val c = Offset(size.width / 2f, size.height / 2f); val R = minOf(size.width, size.height) / 2f
                val d = hypot(p.x - c.x, p.y - c.y); last = if (d > R * 0.3f && d < R * 1.02f) Math.toDegrees(atan2((p.y - c.y).toDouble(), (p.x - c.x).toDouble())).toFloat() else null },
            onDragEnd = { if (last != null) onTurnEnd?.invoke(); last = null }, onDragCancel = { if (last != null) onTurnEnd?.invoke(); last = null }) { ch, _ ->
            val l = last ?: return@detectDragGestures
            val c = Offset(size.width / 2f, size.height / 2f)
            val a = Math.toDegrees(atan2((ch.position.y - c.y).toDouble(), (ch.position.x - c.x).toDouble())).toFloat()
            var d = a - l; if (d > 180f) d -= 360f; if (d < -180f) d += 360f
            last = a; ch.consume(); onTurn(d)
        }
    }
    Canvas(modifier.then(gesture)) {
        val c = Offset(size.width / 2, size.height / 2); val R = size.minDimension / 2
        fun at(lon: Double, r: Float): Offset { val a = Math.toRadians(180.0 - lon); return Offset(c.x + r * cos(a).toFloat(), c.y - r * sin(a).toFloat()) }
        drawCircle(Brush.sweepGradient(listOf(Brass, BrassDark, Brass, Color(0xFFE8D08A), Brass), c), R, c)
        drawCircle(Brush.radialGradient(listOf(Color(0xFF221C44), Color(0xFF14112A), Color(0xFF0C0A1C)), c, R * 0.93f), R * 0.93f, c)
        if (travelling) drawCircle(Color(0xFF6FA8FF).copy(alpha = 0.25f + 0.35f * pulse), R * 0.975f, c, style = Stroke(R * 0.02f))
        for (i in 0 until 360 step 5) { val a = at(i.toDouble(), R * 0.93f); val b = at(i.toDouble(), R * (if (i % 30 == 0) 0.80f else if (i % 10 == 0) 0.86f else 0.89f)); drawLine(Brass.copy(alpha = 0.8f), a, b, if (i % 30 == 0) 2.5f else 1f) }
        val p = android.graphics.Paint().apply { color = 0xFFE8D08A.toInt(); textSize = R * 0.085f; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true; symbols?.let { typeface = it } }
        for (k in 0 until 12) { val q = at(k * 30 + 15.0, R * 0.865f); drawContext.canvas.nativeCanvas.drawText(signs[k], q.x, q.y + R * 0.03f, p) }
        drawCircle(Brass.copy(alpha = 0.7f), R * 0.80f, c, style = Stroke(2f))
        // aspect chords (calculated): all faint, the selected planet's lit
        hits.forEach { h -> val lit = selected == null || h.a == selected || h.b == selected
            val col = (ASPECT_COLOUR[h.aspect] ?: Brass).copy(alpha = if (selected == null) 0.35f else if (lit) 0.9f else 0.08f)
            drawLine(col, at(planets.getValue(h.a), R * 0.62f), at(planets.getValue(h.b), R * 0.62f), if (lit && selected != null) 3f else 1.5f,
                pathEffect = if (h.aspect == "sextile" || h.aspect == "trine") null else PathEffect.dashPathEffect(floatArrayOf(10f, 6f))) }
        // planets
        val pp = android.graphics.Paint().apply { color = android.graphics.Color.WHITE; textSize = R * 0.085f; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true; setShadowLayer(12f, 0f, 0f, 0xFFE3C26B.toInt()); symbols?.let { typeface = it } }
        val rp = android.graphics.Paint().apply { color = 0xFFFF8A8A.toInt(); textSize = R * 0.045f; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true }
        planets.forEach { (n, lon) -> val q = at(lon, R * 0.72f); drawLine(Brass.copy(alpha = 0.35f), at(lon, R * 0.80f), q, 1.5f)
            val pc = PLANET_COLOR[n] ?: Brass
            if (n == selected) { drawCircle(Brush.radialGradient(listOf(pc.copy(alpha = 0.75f), Color.Transparent), q, R * 0.13f), R * 0.13f, q); drawCircle(pc, R * 0.075f + R * 0.01f * pulse, q, style = Stroke(2.5f)) }
            drawContext.canvas.nativeCanvas.drawText(glyph[n] ?: n.take(1), q.x, q.y + R * 0.03f, pp)
            if (n in retro) drawContext.canvas.nativeCanvas.drawText("℞", q.x + R * 0.06f, q.y - R * 0.04f, rp) }
        // planetary hours ring
        val r0 = R * 0.56f; val r1 = R * 0.44f
        hours.forEachIndexed { i, (ruler, _) -> val col = Color((Palette.CLASSIC[ruler] ?: 0xFFE3C26B).toInt())
            val sweep = 360f / hours.size; val start = -90f + i * sweep
            drawArc(col.copy(alpha = if (i == currentHour) 0.95f else 0.35f), start + 0.8f, sweep - 1.6f, false, Offset(c.x - (r0 + r1) / 2, c.y - (r0 + r1) / 2), Size(r0 + r1, r0 + r1), style = Stroke(r0 - r1)) }
        val handA = Math.toRadians(-90.0 + (currentHour + hourFraction) * 360.0 / hours.size.coerceAtLeast(1))
        drawLine(if (travelling) Color(0xFF9CC4FF) else Color(0xFFE8D08A), c, Offset(c.x + R * 0.6f * cos(handA).toFloat(), c.y + R * 0.6f * sin(handA).toFloat()), 3f)
        // hub: the Moon at its calculated illumination
        val mr = R * 0.13f
        drawCircle(Brush.sweepGradient(listOf(Brass, BrassDark, Brass), c), mr * 1.18f, c)
        if (moon == null) drawCircle(Brush.sweepGradient(listOf(Brass, BrassDark, Brass), c), mr, c) else drawMoon(c, mr, moon.first.coerceIn(0f, 1f), moon.second)
        rotateGlint(c, R, shimmer)
    }
}

/** Lit fraction k: the lit half-disc (right if waxing), then an ellipse of half-width r·|1−2k| lit (gibbous) or dark (crescent). */
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawMoon(c: Offset, r: Float, k: Float, waxing: Boolean) {
    val dark = Color(0xFF1A1830); val lit = Color(0xFFF2EBD3)
    drawCircle(dark, r, c)
    drawArc(lit, if (waxing) -90f else 90f, 180f, true, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r))
    val w = r * kotlin.math.abs(1 - 2 * k)
    drawOval(if (k > 0.5f) lit else dark, Offset(c.x - w, c.y - r), Size(2 * w, 2 * r))
    drawCircle(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.35f)), c, r), r, c)
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.rotateGlint(c: Offset, R: Float, deg: Float) {
    val a = Math.toRadians(deg.toDouble()); val q = Offset(c.x + R * 0.965f * cos(a).toFloat(), c.y + R * 0.965f * sin(a).toFloat())
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.7f), Color.Transparent), q, R * 0.08f), R * 0.08f, q)
}
