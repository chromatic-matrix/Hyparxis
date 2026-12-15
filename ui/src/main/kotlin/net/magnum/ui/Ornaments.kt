package net.magnum.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import net.magnum.core.Settings
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

val MATERIALS = listOf("glass" to "Hour glass", "frosted" to "Frosted panel", "brass" to "Polished brass", "stone" to "Black stone",
    "crystal" to "Crystal", "liquid" to "Liquid metal", "plain" to "Plain (fastest)")
val ORNAMENTS = listOf("none" to "None", "sacred" to "Sacred geometry accents", "hud" to "Celestial HUD", "deco" to "Art Deco astronomy",
    "kemet" to "Egyptian temple", "grimoire" to "Illuminated grimoire")
val ORNAMENT_NOTE = mapOf(
    "sacred" to "Corner rosettes built from the Seed of Life (seven circles), a hexagram in each upper corner, and a fine double rule.",
    "hud" to "Corner brackets, range ticks and a bearing mark, like an instrument display.",
    "deco" to "Stepped corners and a sunburst fan behind each heading, after 1920s-30s observatory and planetarium design.",
    "kemet" to "A winged sun disk over each heading and a zigzag band along the foot of each card (motifs common in Egyptian temple decoration; drawn here, not copied).",
    "grimoire" to "A ruled manuscript frame with corner squares, curling flourishes and a rubricated (red) mark before each heading.")

/** Card fill for the chosen material. [tint] is the hour-glass colour when the cosmos is on. */
fun materialFill(m: String, tint: Color?, cosmosOn: Boolean): Brush = when (m) {
    "frosted" -> Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.13f), (tint ?: Panel).copy(alpha = 0.50f), (tint ?: Panel).copy(alpha = 0.58f)))
    "brass" -> Brush.verticalGradient(listOf(Color(0xF2201A10), Color(0xF2141008)))
    "stone" -> Brush.linearGradient(listOf(Color(0xF0141317), Color(0xF00B0A0D), Color(0xF0121115)))
    "crystal" -> Brush.linearGradient(listOf((tint ?: Panel).copy(alpha = 0.42f), Color.White.copy(alpha = 0.06f), (tint ?: Panel).copy(alpha = 0.52f)), Offset.Zero, Offset(900f, 900f))
    "liquid" -> Brush.verticalGradient(listOf(Color(0xEE1A1C24), Color(0xEE0E0F14)))
    "plain" -> Brush.verticalGradient(listOf(Panel, Panel))
    else -> Brush.verticalGradient(List(2) { if (cosmosOn && tint != null) tint.copy(alpha = 0.62f) else Panel })
}

/** Border for the chosen material; liquid metal's sheen moves when effects are on. */
fun Modifier.materialBorder(m: String, edge: List<Color>, shape: Shape, accent: Color): Modifier = composed {
    when (m) {
        "brass" -> border(1.6.dp, Brush.linearGradient(listOf(Color(0xFF6E4F17), Color(0xFFF0D58A), Color(0xFF8A6526), Color(0xFFF7E7AE), Color(0xFF6E4F17))), shape)
        "stone" -> border(1.dp, Color(0xFF34313B), shape)
        "crystal" -> border(1.2.dp, Brush.sweepGradient(listOf(Color(0xAAFF7A9C), Color(0xAAFFE27A), Color(0xAA7AFFB2), Color(0xAA7AC8FF), Color(0xAAC77AFF), Color(0xAAFF7A9C))), shape)
        "frosted" -> border(1.dp, Color.White.copy(alpha = 0.28f), shape)
        "liquid" -> {
            val level = rememberEffectsLevel()
            val x by if (level == "full") rememberInfiniteTransition(label = "sheen").animateFloat(-600f, 1400f, infiniteRepeatable(tween(5200, easing = LinearEasing)), label = "x") else remember { androidx.compose.runtime.mutableFloatStateOf(400f) }
            border(1.4.dp, Brush.linearGradient(listOf(Color(0xFF5A5F6E), Color(0xFFE9EEF8), accent.copy(alpha = 0.9f), Color(0xFF5A5F6E)), Offset(x, 0f), Offset(x + 420f, 160f), androidx.compose.ui.graphics.TileMode.Clamp), shape)
        }
        "plain" -> this@materialBorder
        else -> if (edge.isNotEmpty()) border(1.dp, Brush.sweepGradient(edge.map { it.copy(alpha = 0.55f) }), shape) else this@materialBorder
    }
}

/** Draws the decoration layer over a card (decoration only; never covers the content area). */
fun Modifier.ornament(kind: String, accent: Color): Modifier = if (kind == "none") this else drawWithContent {
    drawContent()
    val a = accent.copy(alpha = 0.55f); val faint = accent.copy(alpha = 0.28f); val u = 6.dp.toPx()
    when (kind) {
        "sacred" -> {
            insetRule(5.dp.toPx(), faint, 0.8f); insetRule(8.dp.toPx(), faint.copy(alpha = 0.16f), 0.6f)
            seedOfLife(Offset(14.dp.toPx(), size.height - 14.dp.toPx()), 4.dp.toPx(), faint)
            seedOfLife(Offset(size.width - 14.dp.toPx(), size.height - 14.dp.toPx()), 4.dp.toPx(), faint)
            hexagram(Offset(size.width - 16.dp.toPx(), 16.dp.toPx()), 7.dp.toPx(), a)
        }
        "hud" -> {
            val L = 16.dp.toPx(); val i = 4.dp.toPx(); val st = Stroke(1.4f)
            listOf(Offset(i, i) to (1f to 1f), Offset(size.width - i, i) to (-1f to 1f), Offset(i, size.height - i) to (1f to -1f), Offset(size.width - i, size.height - i) to (-1f to -1f)).forEach { (o, d) ->
                drawLine(a, o, Offset(o.x + L * d.first, o.y), 1.6f); drawLine(a, o, Offset(o.x, o.y + L * d.second), 1.6f) }
            for (k in 0..12) { val x = size.width * 0.55f + k * 7.dp.toPx(); if (x < size.width - 24.dp.toPx()) drawLine(faint, Offset(x, i + 2f), Offset(x, i + (if (k % 4 == 0) 9f else 5f)), 1f) }
            val c = Offset(size.width - 22.dp.toPx(), 22.dp.toPx()); drawCircle(faint, 6.dp.toPx(), c, style = st); drawLine(faint, Offset(c.x - 9.dp.toPx(), c.y), Offset(c.x + 9.dp.toPx(), c.y), 1f); drawLine(faint, Offset(c.x, c.y - 9.dp.toPx()), Offset(c.x, c.y + 9.dp.toPx()), 1f)
        }
        "deco" -> {
            for (k in 0..2) { val o = (4 + k * 4).dp.toPx(); val L = (22 - k * 5).dp.toPx()
                listOf(Offset(o, o) to (1f to 1f), Offset(size.width - o, o) to (-1f to 1f), Offset(o, size.height - o) to (1f to -1f), Offset(size.width - o, size.height - o) to (-1f to -1f)).forEach { (p, d) ->
                    drawLine(if (k == 0) a else faint, p, Offset(p.x + L * d.first, p.y), 1.2f); drawLine(if (k == 0) a else faint, p, Offset(p.x, p.y + L * d.second), 1.2f) } }
            val c = Offset(size.width - 34.dp.toPx(), 0f)
            for (k in 0..10) { val ang = PI * (k / 10.0); drawLine(faint, c, Offset(c.x + cos(ang).toFloat() * 30.dp.toPx(), c.y + sin(ang).toFloat() * 30.dp.toPx()), 1f) }
            drawArc(a, 0f, 180f, false, Offset(c.x - 10.dp.toPx(), c.y - 10.dp.toPx()), Size(20.dp.toPx(), 20.dp.toPx()), style = Stroke(1.4f))
        }
        "kemet" -> {
            val c = Offset(size.width - 40.dp.toPx(), 14.dp.toPx()); val r = 4.5.dp.toPx()
            drawCircle(a, r, c)
            for (side in listOf(-1f, 1f)) for (k in 0..3) {   // tapered feather rows of each wing
                val y = c.y - r * 0.4f + k * 2.2f; val len = (26 - k * 5).dp.toPx()
                drawLine(if (k == 0) a else faint, Offset(c.x + side * (r + 1f), y), Offset(c.x + side * (r + len), y - (3 - k) * 1.2f), 1.4f) }
            val y0 = size.height - 7.dp.toPx(); var x = 10.dp.toPx(); val zig = Path().apply { moveTo(x, y0) }
            while (x < size.width - 10.dp.toPx()) { zig.lineTo(x + u / 2, y0 - u * 0.6f); zig.lineTo(x + u, y0); x += u }
            drawPath(zig, faint, style = Stroke(1.1f)); drawLine(faint, Offset(10.dp.toPx(), y0 + 2.5f), Offset(size.width - 10.dp.toPx(), y0 + 2.5f), 0.8f)
        }
        "grimoire" -> {
            val o = 5.dp.toPx(); insetRule(o, faint, 1f); insetRule(o + 3.dp.toPx(), faint.copy(alpha = 0.18f), 0.7f)
            val q = 5.dp.toPx()
            listOf(Offset(o, o), Offset(size.width - o, o), Offset(o, size.height - o), Offset(size.width - o, size.height - o)).forEach { drawRect(a, Offset(it.x - q / 2, it.y - q / 2), Size(q, q)) }
            curl(Offset(size.width - 18.dp.toPx(), size.height - 16.dp.toPx()), 9.dp.toPx(), faint)
            curl(Offset(18.dp.toPx(), size.height - 16.dp.toPx()), -9.dp.toPx(), faint)
            val d = Offset(10.dp.toPx(), 24.dp.toPx()); val s = 3.dp.toPx()
            drawPath(Path().apply { moveTo(d.x, d.y - s); lineTo(d.x + s, d.y); lineTo(d.x, d.y + s); lineTo(d.x - s, d.y); close() }, Color(0xFFC8372D))
        }
    }
}

private fun DrawScope.insetRule(i: Float, c: Color, w: Float) = drawRoundRect(c, Offset(i, i), Size(size.width - 2 * i, size.height - 2 * i), androidx.compose.ui.geometry.CornerRadius(12.dp.toPx()), style = Stroke(w))

/** Seed of Life: one circle and six around it, each through the centre. */
private fun DrawScope.seedOfLife(c: Offset, r: Float, col: Color) {
    drawCircle(col, r, c, style = Stroke(0.8f))
    for (k in 0 until 6) { val ang = k * PI / 3; drawCircle(col, r, Offset(c.x + (r * cos(ang)).toFloat(), c.y + (r * sin(ang)).toFloat()), style = Stroke(0.8f)) }
    drawCircle(col, r * 2, c, style = Stroke(0.6f))
}

/** Two interlaced triangles in a circle. */
private fun DrawScope.hexagram(c: Offset, r: Float, col: Color) {
    fun tri(rot: Double) = Path().apply { for (k in 0..2) { val ang = rot + k * 2 * PI / 3; val p = Offset(c.x + (r * cos(ang)).toFloat(), c.y + (r * sin(ang)).toFloat()); if (k == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y) }; close() }
    drawPath(tri(-PI / 2), col, style = Stroke(1.1f)); drawPath(tri(PI / 2), col, style = Stroke(1.1f)); drawCircle(col.copy(alpha = col.alpha * 0.6f), r * 1.12f, c, style = Stroke(0.7f))
}

/** A spiral flourish (golden-ratio-ish shrinking arcs). */
private fun DrawScope.curl(c: Offset, r: Float, col: Color) {
    val p = Path(); var rr = r; var ang = 0.0; p.moveTo(c.x + rr, c.y)
    repeat(40) { ang += 0.35; rr *= 0.955f; p.lineTo(c.x + (rr * cos(ang)).toFloat(), c.y + (abs(rr) * sin(ang)).toFloat()) }
    drawPath(p, col, style = Stroke(1.1f))
}
private fun abs(f: Float) = kotlin.math.abs(f)
