package net.magnum.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Backdrop worlds (from the owner's Magus visual brainstorm, 30 Nov): each is a base light plus a procedural motif drawn
 * over the hour-coloured nebula, so the planetary-hour glass colours still shift in every world. All motifs are
 * decorative, not data. Cheap Canvas drawing (no shaders, no bitmaps) so they run on any phone; "Still" freezes them.
 */
val UNIVERSES = listOf("nebula" to "Nebula", "shader" to "Deep nebula (GPU)", "aether" to "Aether (HUD cockpit)", "crystallum" to "Crystallum (crystal)", "viridarium" to "Viridarium (living roots)",
    "hyperion" to "Hyperion (portal)", "kemet" to "Kemet (star temple)", "logos" to "Logos (workstation)",
    "deepfield" to "Deep field (GPU)", "aurora" to "Aurora (GPU)", "orbits" to "Orrery orbits (GPU)", "crystal" to "Crystal facets (GPU)",
    "fractal" to "Fractal mandala (GPU)", "fluid" to "Marbled flow (GPU)")
val UNIVERSE_NOTE = mapOf(
    "nebula" to "Drifting nebula clouds in the colours of the hour.",
    "shader" to "Fractal nebula drawn on the graphics chip (Android 13+; older phones show the plain nebula), in the hour's colours.",
    "aether" to "Celestial intelligence cockpit: slow holographic range rings and bearing ticks over the nebula.",
    "crystallum" to "Crystalline intelligence: prismatic facets that catch the hour's light.",
    "viridarium" to "Living botanical intelligence: bioluminescent roots growing up from below.",
    "hyperion" to "Multidimensional navigation: a portal tunnel of rings flowing toward you.",
    "kemet" to "Temple intelligence: a lapis ceiling of gold five-pointed stars, as painted on Egyptian temple and tomb ceilings.",
    "logos" to "Scientific workstation: quiet graph-paper grid, nebula dimmed for reading.",
    "deepfield" to "A deep-field sky: dust lit in the hour's colours, the brightest stars with six-pointed spikes like James Webb images; the Moon's glow follows its real phase.",
    "aurora" to "Curtains of aurora in the hour's colours, brighter when the real Moon is dark.",
    "orbits" to "Seven orbits around a central light, each body trailing light.",
    "crystal" to "Crystal facets with prismatic edges catching the hour's light.",
    "fractal" to "A slowly breathing kaleidoscope with six-fold symmetry: the psychedelic layer.",
    "fluid" to "Marbled flow, like hand-marbled endpapers, in the hour's colours.")

/** Base gradient (top, middle, bottom) and how strongly the nebula shows, per world. */
fun universeBase(u: String): Pair<List<Color>, Float> = when (u) {
    "aether" -> listOf(Color(0xFF04121F), Color(0xFF061A2C), Color(0xFF020812)) to 0.8f
    "crystallum" -> listOf(Color(0xFF120A24), Color(0xFF1B1036), Color(0xFF070514)) to 0.9f
    "viridarium" -> listOf(Color(0xFF041410), Color(0xFF06201A), Color(0xFF020A07)) to 0.6f
    "hyperion" -> listOf(Color(0xFF0A0420), Color(0xFF120830), Color(0xFF030110)) to 1.0f
    "kemet" -> listOf(Color(0xFF0B1640), Color(0xFF0A1238), Color(0xFF050A1E)) to 0.45f
    "logos" -> listOf(Color(0xFF0E1218), Color(0xFF11161E), Color(0xFF080A0E)) to 0.3f
    "deepfield", "orbits" -> listOf(Color(0xFF020208), Color(0xFF03030C), Color(0xFF010104)) to 1.0f
    "aurora" -> listOf(Color(0xFF030A14), Color(0xFF040C18), Color(0xFF02060C)) to 1.0f
    "crystal", "fractal", "fluid" -> listOf(Color(0xFF0A0616), Color(0xFF0C0818), Color(0xFF05030C)) to 1.0f
    else -> listOf(Color(0xFF1B1840), Night, Color(0xFF07061A)) to 1.0f
}

/** Seeded geometry so motifs are stable between frames. */
class UniverseSeeds(seed: Long = 1949L) {
    private val r = java.util.Random(seed)
    val facets = List(26) { FloatArray(7) { r.nextFloat() } }
    val roots: List<List<Offset>> = buildList { repeat(7) { k -> grow(this, Offset(0.08f + k * 0.14f + r.nextFloat() * 0.05f, 1.02f), -PI / 2 + (r.nextFloat() - 0.5) * 0.5, 0.16f, 0) } }
    private fun grow(out: MutableList<List<Offset>>, a: Offset, ang: Double, len: Float, depth: Int) {
        if (depth > 4 || len < 0.02f) return
        val pts = mutableListOf(a); var p = a; var t = ang
        repeat(6) { t += (r.nextDouble() - 0.5) * 0.5; p = Offset(p.x + (cos(t) * len / 6 * 0.6).toFloat(), p.y + (sin(t) * len / 6).toFloat()); pts += p }
        out += pts
        val n = if (depth < 2) 2 else 1 + r.nextInt(2)
        repeat(n) { grow(out, p, t + (r.nextDouble() - 0.5) * 1.3, len * (0.62f + r.nextFloat() * 0.2f), depth + 1) }
    }
}

/** Draws the world's motif. [t] runs 0..1 over the slow drift cycle; [tw] 0..1 is the fast twinkle. */
fun DrawScope.drawUniverse(u: String, t: Float, tw: Float, accent: Color, seeds: UniverseSeeds) {
    val w = size.width; val h = size.height
    when (u) {
        "aether" -> {
            val c = Offset(w * 0.5f, h * 0.32f); val cyan = Color(0xFF5FE1FF)
            for (i in 1..5) drawCircle(cyan.copy(alpha = 0.10f - i * 0.012f), w * 0.16f * i, c, style = Stroke(1.2f))
            rotate(t * 360f, c) { for (k in 0 until 72) { val a = k * 5.0 * PI / 180; val r0 = w * 0.62f; val r1 = r0 + if (k % 6 == 0) w * 0.05f else w * 0.02f
                drawLine(cyan.copy(alpha = 0.18f), Offset(c.x + r0 * cos(a).toFloat(), c.y + r0 * sin(a).toFloat()), Offset(c.x + r1 * cos(a).toFloat(), c.y + r1 * sin(a).toFloat()), 1.2f) } }
            rotate(-t * 720f, c) { drawArc(accent.copy(alpha = 0.22f), 0f, 70f, false, Offset(c.x - w * 0.4f, c.y - w * 0.4f), Size(w * 0.8f, w * 0.8f), style = Stroke(3f)) }
            val y = h * ((t * 3f) % 1f); drawLine(Brush.horizontalGradient(listOf(Color.Transparent, cyan.copy(alpha = 0.10f), Color.Transparent)), Offset(0f, y), Offset(w, y), 2f)
        }
        "crystallum" -> seeds.facets.forEachIndexed { i, f ->
            val cx = f[0] * w; val cy = f[1] * h; val s = w * (0.06f + f[2] * 0.16f); val rot = f[3] * 6.28f + t * 6.28f * (if (i % 2 == 0) 1 else -1) * 0.2f
            val p = Path().apply { for (k in 0 until 3) { val a = rot + k * 2.094f; val q = Offset(cx + s * cos(a), cy + s * sin(a)); if (k == 0) moveTo(q.x, q.y) else lineTo(q.x, q.y) }; close() }
            val glow = 0.05f + 0.07f * ((sin((tw + f[4]) * 6.28f) + 1) / 2)
            drawPath(p, Brush.linearGradient(listOf(Color(0xFFFF7AD9).copy(alpha = glow), Color(0xFF7AE0FF).copy(alpha = glow), accent.copy(alpha = glow)), Offset(cx - s, cy - s), Offset(cx + s, cy + s)))
            drawPath(p, Color.White.copy(alpha = glow * 1.4f), style = Stroke(1f))
        }
        "viridarium" -> seeds.roots.forEachIndexed { i, pts ->
            val path = Path().apply { pts.forEachIndexed { k, q -> if (k == 0) moveTo(q.x * w, q.y * h) else lineTo(q.x * w, q.y * h) } }
            drawPath(path, Color(0xFF3CFFB0).copy(alpha = 0.10f), style = Stroke(5f))
            drawPath(path, Color(0xFF9BFFD6).copy(alpha = 0.22f), style = Stroke(1.4f))
            val k = ((t * 8f + i * 0.13f) % 1f) * (pts.size - 1); val q = pts[k.toInt().coerceIn(0, pts.size - 1)]
            drawCircle(Brush.radialGradient(listOf(Color(0xFFB8FFE0).copy(alpha = 0.55f), Color.Transparent), Offset(q.x * w, q.y * h), 10f), 10f, Offset(q.x * w, q.y * h))
        }
        "hyperion" -> { val c = Offset(w * 0.5f, h * 0.4f)
            for (i in 0 until 10) { val f = ((i / 10f) + t * 6f) % 1f; val r = w * 0.04f + f * f * w * 1.1f
                drawOval(Brush.sweepGradient(listOf(accent.copy(alpha = 0.25f * f), Color(0xFF9C7BFF).copy(alpha = 0.18f * f), Color(0xFF5FE1FF).copy(alpha = 0.2f * f), accent.copy(alpha = 0.25f * f)), c),
                    Offset(c.x - r, c.y - r * 0.62f), Size(2 * r, 2 * r * 0.62f), style = Stroke(1.5f + 3f * f)) } }
        "kemet" -> { val gold = Color(0xFFE6C15A); val step = w / 7f
            for (row in 0..(h / step).toInt() + 1) for (col in 0..7) { val x = col * step + if (row % 2 == 0) 0f else step / 2; val y = row * step + step * 0.4f
                val a = (0.18f + 0.12f * ((sin((tw + row * 0.17f + col * 0.11f) * 6.28f) + 1) / 2)); star5(Offset(x, y), step * 0.16f, gold.copy(alpha = a)) }
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, gold.copy(alpha = 0.10f), Color.Transparent), 0f, h * 0.06f), size = Size(w, h * 0.06f)) }
        "logos" -> { val g = Color(0xFF8FB8FF); val s = w / 12f
            var x = 0f; var k = 0; while (x < w) { drawLine(g.copy(alpha = if (k % 4 == 0) 0.10f else 0.04f), Offset(x, 0f), Offset(x, h), 1f); x += s; k++ }
            var y = 0f; k = 0; while (y < h) { drawLine(g.copy(alpha = if (k % 4 == 0) 0.10f else 0.04f), Offset(0f, y), Offset(w, y), 1f); y += s; k++ } }
    }
}

private fun DrawScope.star5(c: Offset, r: Float, col: Color) {
    val p = Path(); for (k in 0 until 10) { val rr = if (k % 2 == 0) r else r * 0.42f; val a = -PI / 2 + k * PI / 5
        val q = Offset(c.x + rr * cos(a).toFloat(), c.y + rr * sin(a).toFloat()); if (k == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y) }
    p.close(); drawPath(p, col)
}
