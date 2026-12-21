package net.magnum.ui

import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.CoreDb
import net.magnum.core.SIGN_GLYPHS
import kotlin.math.cos
import kotlin.math.sin

/**
 * Portae Angelicae: the four quarters of the temple as the Golden Dawn's Lesser Banishing Ritual of the Pentagram sets them
 * (Regardie, The Golden Dawn): the archangel, the divine name vibrated, the element and the Kerub of each quarter, with
 * the six-rayed star in the column at the centre and a crown of the twelve signs around. A static plan: no tracing lines.
 */
object Portae {
    data class Gate(val dir: String, val angle: Double, val archangel: String, val hebrew: String, val name: String, val nameHebrew: String,
                    val element: String, val kerub: String, val kerubSign: Int, val colour: Color, val line: String)
    /** East at the top, as temple plans are drawn; angle = screen angle of the gate (counter-clockwise from the right). */
    val GATES = listOf(
        Gate("East", 90.0, "Raphael", "רפאל", "YHVH", "יהוה", "Air", "Man (Aquarius)", 10, Color(0xFFE8D04A), "Before me Raphael"),
        Gate("South", 0.0, "Michael", "מיכאל", "ADNI", "אדני", "Fire", "Lion (Leo)", 4, Color(0xFFD8453A), "On my right hand Michael"),
        Gate("West", 270.0, "Gabriel", "גבריאל", "AHIH", "אהיה", "Water", "Eagle (Scorpio)", 7, Color(0xFF3F6FD0), "Behind me Gabriel"),
        Gate("North", 180.0, "Uriel", "אוריאל", "AGLA", "אגלא", "Earth", "Bull (Taurus)", 1, Color(0xFF4F7A4A), "On my left hand Uriel"),
    )
    /** Gate at a tap: the nearest gate centre within the outer ring, given the diagram's clockwise rotation. */
    fun gateAt(tap: Offset, c: Offset, r: Float, rotDeg: Float): Gate? = GATES.minByOrNull { g ->
        val a = Math.toRadians(g.angle - rotDeg); val p = Offset(c.x + r * 0.62f * cos(a).toFloat(), c.y - r * 0.62f * sin(a).toFloat()); (p - tap).getDistance()
    }?.takeIf { g -> val a = Math.toRadians(g.angle - rotDeg); (Offset(c.x + r * 0.62f * cos(a).toFloat(), c.y - r * 0.62f * sin(a).toFloat()) - tap).getDistance() < r * 0.3f }
}

private fun DrawScope.hebrewWord(text: String, at: Offset, px: Float, color: Color) = drawIntoCanvas { cv ->
    val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textAlign = android.graphics.Paint.Align.CENTER; textSize = px; this.color = color.toArgbInt(); isFakeBoldText = true }
    val fm = p.fontMetrics; cv.nativeCanvas.drawText(text, at.x, at.y - (fm.ascent + fm.descent) / 2f, p)
}
private fun Color.toArgbInt(): Int = android.graphics.Color.argb((alpha * 255).toInt(), (red * 255).toInt(), (green * 255).toInt(), (blue * 255).toInt())

private fun DrawScope.star(c: Offset, r: Float, n: Int, k: Int, color: Color, w: Float) {
    val pts = (0 until n).map { val a = Math.toRadians(90.0 + it * 360.0 / n); Offset(c.x + r * cos(a).toFloat(), c.y - r * sin(a).toFloat()) }
    for (cyc in net.magnum.core.Instrument.starCycles(n, k)) { val p = Path(); p.moveTo(pts[cyc[0]].x, pts[cyc[0]].y); cyc.drop(1).forEach { p.lineTo(pts[it].x, pts[it].y) }; p.close()
        drawPath(p, color, style = Stroke(w)) }
}

@Composable
fun PortaeScreen(core: CoreDb, accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var sel by rememberSaveable { mutableStateOf("East") }
    var align by rememberSaveable { mutableStateOf(false) }
    var azimuth by remember { mutableFloatStateOf(90f) }
    var rite by rememberSaveable { mutableStateOf<String?>(null) }
    rite?.let { id -> BackHandler { rite = null }; RitualDetail(core, id, { rite = null }) { rite = it }; return }
    // Align to the room: the phone's compass turns the plan so its East gate faces true East (rotation-vector sensor).
    DisposableEffect(align) {
        val sm = ctx.getSystemService(android.content.Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        val l = object : SensorEventListener {
            val m = FloatArray(9); val o = FloatArray(3)
            override fun onSensorChanged(e: SensorEvent) { SensorManager.getRotationMatrixFromVector(m, e.values); SensorManager.getOrientation(m, o)
                azimuth = ((Math.toDegrees(o[0].toDouble()) + 360) % 360).toFloat() }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {} }
        if (align && sensor != null) sm.registerListener(l, sensor, SensorManager.SENSOR_DELAY_UI)
        onDispose { sm?.unregisterListener(l) }
    }
    val rot = if (align) 90f - azimuth else 0f          // clockwise rotation of the plan
    val g = Portae.GATES.first { it.dir == sel }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Portae Angelicae", "The four quarters of the temple", accent, onBack) }
        item { Box(Modifier.fillMaxWidth().aspectRatio(1f).background(Brush.radialGradient(listOf(Lapis, Obsidian))).damask(accent, 0.06f)
            .semantics { contentDescription = "Temple plan, East at the top: Raphael in the East, Michael in the South, Gabriel in the West, Uriel in the North; the six-rayed star at the centre; the twelve signs around. Tap a gate." }
            .pointerInput(rot) { detectTapGestures { t -> val c = Offset(size.width / 2f, size.height / 2f); Portae.gateAt(t, c, minOf(size.width, size.height) / 2f, rot)?.let { sel = it.dir } } }) {
            Canvas(Modifier.fillMaxSize()) {
                val c = center; val r = size.minDimension / 2
                rotate(rot, c) {
                    // Corona Stellarum: a ring of the twelve signs with eight-rayed stars between them
                    drawCircle(Brush.sweepGradient(listOf(accent, accent.copy(alpha = 0.4f), accent), c), r * 0.95f, c, style = Stroke(2f))
                    drawCircle(accent.copy(alpha = 0.5f), r * 0.83f, c, style = Stroke(1f))
                    for (i in 0 until 12) { val a = Math.toRadians(90.0 - i * 30.0); val p = Offset(c.x + r * 0.89f * cos(a).toFloat(), c.y - r * 0.89f * sin(a).toFloat())
                        glyph(SIGN_GLYPHS[i], p, r * 0.07f, accent)
                        val a2 = Math.toRadians(75.0 - i * 30.0); star(Offset(c.x + r * 0.89f * cos(a2).toFloat(), c.y - r * 0.89f * sin(a2).toFloat()), r * 0.025f, 8, 3, accent.copy(alpha = 0.8f), 1f) }
                    // the circle of the temple floor
                    drawCircle(accent.copy(alpha = 0.25f), r * 0.78f, c, style = Stroke(1.2f))
                    // the four gates
                    Portae.GATES.forEach { gate -> val a = Math.toRadians(gate.angle); val gc = Offset(c.x + r * 0.62f * cos(a).toFloat(), c.y - r * 0.62f * sin(a).toFloat())
                        val on = gate.dir == sel; val w = r * 0.34f; val h = r * 0.36f
                        rotate(-(gate.angle - 90).toFloat(), gc) {
                            val arch = Path(); arch.moveTo(gc.x - w / 2, gc.y + h / 2); arch.lineTo(gc.x - w / 2, gc.y - h * 0.1f)
                            arch.arcTo(androidx.compose.ui.geometry.Rect(gc.x - w / 2, gc.y - h / 2 - w * 0.1f, gc.x + w / 2, gc.y - h * 0.1f + w * 0.4f), 180f, 180f, false)
                            arch.lineTo(gc.x + w / 2, gc.y + h / 2); arch.close()
                            drawPath(arch, Brush.verticalGradient(listOf(gate.colour.copy(alpha = if (on) 0.9f else 0.55f), Obsidian), gc.y - h / 2, gc.y + h / 2))
                            drawPath(arch, accent.copy(alpha = if (on) 1f else 0.6f), style = Stroke(if (on) 3f else 1.6f))
                            star(Offset(gc.x, gc.y - h * 0.18f), w * 0.2f, 5, 2, Color.White.copy(alpha = 0.85f), 1.4f)       // the flaming pentagram, drawn as a still figure
                        }
                        hebrewWord(gate.hebrew, gc + Offset(0f, r * 0.06f), r * 0.06f, Color.White)
                        glyph(gate.archangel, gc + Offset(0f, r * 0.13f), r * 0.04f, accent)
                    }
                    // the altar and the six-rayed star in the column
                    drawRoundRect(Brush.verticalGradient(listOf(Color(0xFF2A2A30), Obsidian)), Offset(c.x - r * 0.13f, c.y - r * 0.13f), Size(r * 0.26f, r * 0.26f), CornerRadius(4f))
                    drawRoundRect(accent, Offset(c.x - r * 0.13f, c.y - r * 0.13f), Size(r * 0.26f, r * 0.26f), CornerRadius(4f), style = Stroke(1.5f))
                    star(c, r * 0.1f, 6, 2, accent, 2f)
                    glyph("E", Offset(c.x, c.y - r * 0.995f + r * 0.03f), r * 0.04f, accent, bold = true)
                }
            }
        } }
        item { Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Portae.GATES.forEach { x -> FilterChip(x.dir == sel, { sel = x.dir }, { Text(x.dir) }, Modifier.padding(end = 4.dp)) }
            Spacer(Modifier.weight(1f)); FilterChip(align, { align = !align }, { Text(if (align) "Aligned" else "Align to room") }) } }
        item { Folio("${g.dir}: ${g.archangel}", g.colour, initiallyOpen = true, key = "gate") {
            SourceBadge("Regardie, The Golden Dawn: the Lesser Banishing Ritual of the Pentagram", "", "", accent)
            // art skin: the element's painted medallion (all four elements are painted) and the Kerub's sign
            if (artSkinOn()) Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.Center) {
                if (hasMedallion(g.element)) Medallion(g.element, 56.dp, Modifier.padding(horizontal = 6.dp))
                SignMedallion(ArtSkin.ZODIAC.getOrNull(g.kerubSign), 56.dp, Modifier.padding(horizontal = 6.dp)) }
            KV("Archangel", "${g.archangel}  ${g.hebrew}"); KV("Divine name", "${g.name}  ${g.nameHebrew}"); KV("Element", g.element)
            KV("Kerub", "${g.kerub}  ${SIGN_GLYPHS[g.kerubSign]}"); KV("In the rite", "“${g.line}”")
            Text("The Kerubic signs follow the Golden Dawn's attribution of the four Holy Living Creatures; other traditions place the quarters differently.", fontSize = 12.sp, color = Dim)
            TextButton({ rite = "RIT-002" }) { Text("Open the Lesser Banishing Ritual of the Pentagram →") }
        } }
        item { Text("“Align to room” uses the phone's compass so the East gate faces east; keep the phone flat and away from metal.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
    }
}
