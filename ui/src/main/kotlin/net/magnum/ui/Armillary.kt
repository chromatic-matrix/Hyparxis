package net.magnum.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.sunPosition
import net.magnum.core.SIGN_GLYPHS
import kotlin.math.*

/**
 * Geometry of the armillary sphere (equatorial frame: x toward 0° Aries, z toward the north celestial pole).
 * Pure functions; the drawing below only projects what these return.
 */
object ArmillaryGeometry {
    const val OBLIQUITY = 23.44
    /** A point on the circle of declination [decDeg] at right ascension angle [t] (radians). */
    fun parallel(decDeg: Double, t: Double): DoubleArray { val d = Math.toRadians(decDeg); return doubleArrayOf(cos(d) * cos(t), cos(d) * sin(t), sin(d)) }
    /** A point on the colure (great circle through the poles) at right ascension [raDeg], parameter [t]. */
    fun colure(raDeg: Double, t: Double): DoubleArray { val a = Math.toRadians(raDeg); return doubleArrayOf(cos(t) * cos(a), cos(t) * sin(a), sin(t)) }
    /** The point of ecliptic longitude [lonDeg] on the ecliptic, in the equatorial frame. */
    fun ecliptic(lonDeg: Double): DoubleArray { val l = Math.toRadians(lonDeg); val e = Math.toRadians(OBLIQUITY)
        return doubleArrayOf(cos(l), sin(l) * cos(e), sin(l) * sin(e)) }
    /** View rotation: turn about the pole by [yaw], then tilt the pole toward the viewer by [pitch] (degrees). Returns (x screen, y up, depth toward viewer). */
    fun view(p: DoubleArray, yaw: Double, pitch: Double): DoubleArray {
        val a = Math.toRadians(yaw); val b = Math.toRadians(pitch)
        val x1 = p[0] * cos(a) - p[1] * sin(a); val y1 = p[0] * sin(a) + p[1] * cos(a); val z1 = p[2]
        return doubleArrayOf(x1, z1 * cos(b) + y1 * sin(b), -y1 * cos(b) + z1 * sin(b))
    }
}

private fun DrawScope.ring(points: (Double) -> DoubleArray, yaw: Double, pitch: Double, c: Offset, r: Float, front: Color, back: Color, width: Float) {
    val n = 120; var prev: DoubleArray? = null
    for (i in 0..n) { val t = 2 * PI * i / n; val v = ArmillaryGeometry.view(points(t), yaw, pitch)
        prev?.let { p -> val z = (p[2] + v[2]) / 2
            drawLine(if (z >= 0) front else back, Offset(c.x + r * p[0].toFloat(), c.y - r * p[1].toFloat()), Offset(c.x + r * v[0].toFloat(), c.y - r * v[1].toFloat()),
                if (z >= 0) width else width * 0.6f, cap = StrokeCap.Round) }
        prev = v }
}

/**
 * The armillary sphere, drawn in 2D from exact spherical geometry (no 3D engine): the equator, the two tropics and polar
 * circles, the solstitial and equinoctial colures, the ecliptic band with its twelve signs from 0° Aries, the Earth at the
 * centre, and a gilt Sun bead at the Sun's real ecliptic longitude for the chosen date. Drag to turn the sphere.
 * Replaced the Filament 3D version in 0.36, which crashed on the owner's phone.
 */
@Composable
fun ArmillaryScreen(accent: Color, onBack: () -> Unit) {
    var days by remember { mutableFloatStateOf(0f) }
    var yaw by remember { mutableFloatStateOf(-35f) }
    var pitch by remember { mutableFloatStateOf(20f) }
    val date = remember(days) { java.time.LocalDate.now().plusDays(days.roundToLong()) }
    val lon = remember(date) { try { sunPosition(Time.fromMillisecondsSince1970(date.atTime(12, 0).toInstant(java.time.ZoneOffset.UTC).toEpochMilli())).elon } catch (e: Exception) { 0.0 } }
    val brass = Color(0xFFC9A54E); val brassDark = Color(0xFF6E5622)
    Column(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Lapis, Obsidian)))) {
        TopBar("Armillary sphere", "The Sun on the ecliptic · $date", accent, onBack)
        Canvas(Modifier.fillMaxWidth().weight(1f).padding(8.dp)
            .semantics { contentDescription = "Armillary sphere. The Sun at ${signOf(lon)} on the ecliptic, $date. Drag to turn." }
            .pointerInput(Unit) { detectDragGestures { _, d -> yaw += d.x * 0.4f; pitch = (pitch - d.y * 0.3f).coerceIn(-85f, 85f) } }) {
            val c = center; val r = size.minDimension * 0.42f; val y = yaw.toDouble(); val p = pitch.toDouble()
            drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.10f), Color.Transparent), c, r * 1.25f), r * 1.25f, c)
            val back = brassDark.copy(alpha = 0.45f)
            // the stand's meridian ring (fixed to the viewer) and the horizon-like outer circle
            drawCircle(Brush.sweepGradient(listOf(brass, brassDark, brass, brassDark, brass), c), r * 1.06f, c, style = Stroke(r * 0.035f))
            ring({ t -> ArmillaryGeometry.parallel(0.0, t) }, y, p, c, r, brass, back, 3.2f)                                   // equator
            for (d in listOf(ArmillaryGeometry.OBLIQUITY, -ArmillaryGeometry.OBLIQUITY)) ring({ t -> ArmillaryGeometry.parallel(d, t) }, y, p, c, r, brass.copy(alpha = 0.85f), back, 2f)
            for (d in listOf(90 - ArmillaryGeometry.OBLIQUITY, -(90 - ArmillaryGeometry.OBLIQUITY))) ring({ t -> ArmillaryGeometry.parallel(d, t) }, y, p, c, r, brass.copy(alpha = 0.7f), back, 1.6f)
            for (a in listOf(0.0, 90.0)) ring({ t -> ArmillaryGeometry.colure(a, t) }, y, p, c, r, brass.copy(alpha = 0.8f), back, 1.8f)       // colures
            // the ecliptic band: two edges 6° either side, and the sign divisions
            ring({ t -> ArmillaryGeometry.ecliptic(Math.toDegrees(t)) }, y, p, c, r, accent, accent.copy(alpha = 0.35f), 4f)
            for (k in 0 until 12) {
                val a = ArmillaryGeometry.view(ArmillaryGeometry.ecliptic(k * 30.0), y, p); val m = ArmillaryGeometry.view(ArmillaryGeometry.ecliptic(k * 30.0 + 15), y, p)
                val front = a[2] >= 0
                drawCircle(if (front) accent else accent.copy(alpha = 0.35f), if (front) 3.5f else 2f, Offset(c.x + r * a[0].toFloat(), c.y - r * a[1].toFloat()))
                glyph(SIGN_GLYPHS[k], Offset(c.x + r * 1.1f * m[0].toFloat(), c.y - r * 1.1f * m[1].toFloat()), r * (if (m[2] >= 0) 0.085f else 0.06f), if (m[2] >= 0) accent else accent.copy(alpha = 0.4f))
            }
            // axis through the poles
            val np = ArmillaryGeometry.view(doubleArrayOf(0.0, 0.0, 1.15), y, p); val sp = ArmillaryGeometry.view(doubleArrayOf(0.0, 0.0, -1.15), y, p)
            drawLine(brass.copy(alpha = 0.8f), Offset(c.x + r * sp[0].toFloat(), c.y - r * sp[1].toFloat()), Offset(c.x + r * np[0].toFloat(), c.y - r * np[1].toFloat()), 2.5f)
            // the Earth
            drawCircle(Brush.radialGradient(listOf(Color(0xFF5E8FBF), Color(0xFF1E3B5A), Color(0xFF0B1826)), c + Offset(-r * 0.04f, -r * 0.04f), r * 0.16f), r * 0.14f, c)
            // the Sun bead
            val s = ArmillaryGeometry.view(ArmillaryGeometry.ecliptic(lon), y, p); val so = Offset(c.x + r * s[0].toFloat(), c.y - r * s[1].toFloat())
            drawCircle(Brush.radialGradient(listOf(Color(0xFFFFF3B0), Color(0xFFE9B232), Color(0x00E9B232)), so, r * 0.12f), r * 0.12f, so)
            drawCircle(Color(0xFFFFE07A), r * 0.045f, so); glyph("☉", so, r * 0.07f, Obsidian, bold = true)
        }
        Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
            androidx.compose.material3.Slider(days, { days = it }, valueRange = -366f..366f)
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                FilterChip(false, { days = 0f }, { Text("Today") }, Modifier.padding(2.dp))
                listOf("Spring equinox" to 0.0, "Summer solstice" to 90.0, "Autumn equinox" to 180.0, "Winter solstice" to 270.0).forEach { (l, target) ->
                    FilterChip(false, { days = (((target - lon + 360) % 360) / 0.9856).toFloat().let { if (it > 366) it - 365.25f else it } + days }, { Text(l) }, Modifier.padding(2.dp)) }
                FilterChip(false, { yaw = -35f; pitch = 20f }, { Text("Reset view") }, Modifier.padding(2.dp))
            }
            Text("Sun at %.1f° ecliptic longitude (%s). Rings: equator, tropics, polar circles, colures, ecliptic with the twelve signs. Drag to turn.".format(lon, signOf(lon)), fontSize = 12.sp, color = Dim)
        }
    }
}

private fun signOf(lon: Double): String { val s = net.magnum.core.SIGNS
    val l = ((lon % 360) + 360) % 360; return "%d° %s".format((l % 30).toInt(), s[(l / 30).toInt()]) }
