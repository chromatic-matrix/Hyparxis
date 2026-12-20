package net.magnum.suite

import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*
import kotlin.math.ceil
import kotlin.math.sin

object CandleState { val open = mutableStateOf(false) }

/** How much of a candle has burned, 0 to 1, from when it was lit and how long it is meant to last. Not lit: 0. */
fun candleBurned(litAtMs: Long, minutes: Int, nowMs: Long): Float = if (litAtMs <= 0L || minutes <= 0) 0f else ((nowMs - litAtMs) / (minutes * 60_000f)).coerceIn(0f, 1f)

/**
 * A candle that burns for the time you set (owner, 15 Dec 2026): any colour, four shapes, carved with words, names, runes and signs.
 * It keeps burning by the clock while the app is closed. It is drawn by arithmetic and gives no signs; the screen says so.
 */
@Composable
fun CandleScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val sp = remember { ctx.getSharedPreferences("candle", Context.MODE_PRIVATE) }; val view = LocalView.current
    DisposableEffect(Unit) { view.keepScreenOn = true; onDispose { view.keepScreenOn = false } }
    var litAt by remember { mutableLongStateOf(sp.getLong("lit", 0L)) }; var minutes by remember { mutableIntStateOf(sp.getInt("minutes", 60)) }
    var hue by remember { mutableFloatStateOf(sp.getFloat("hue", 48f)) }; var tone by remember { mutableStateOf(sp.getString("tone", "colour") ?: "colour") }
    var shape by remember { mutableStateOf(sp.getString("shape", "pillar") ?: "pillar") }; var carve by remember { mutableStateOf(sp.getString("carve", "") ?: "") }
    var real by remember { mutableStateOf(sp.getBoolean("real", false)) }; var panel by remember { mutableStateOf(true) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }; var t by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) { val t0 = System.nanoTime(); while (true) { withFrameNanos { n -> t = (n - t0) / 1e9f }; now = System.currentTimeMillis() } }
    fun save() { sp.edit().putLong("lit", litAt).putInt("minutes", minutes).putFloat("hue", hue).putString("tone", tone).putString("shape", shape).putString("carve", carve).putBoolean("real", real).apply() }
    val wax = when (tone) { "white" -> Color(0xFFF4EFE2); "black" -> Color(0xFF1B1B1F); "gold" -> Color(0xFFD4AF37); "silver" -> Color(0xFFBFC3CC); "brown" -> Color(0xFF6B4226); else -> Color.hsv(hue, 0.78f, 0.86f) }
    val burned = candleBurned(litAt, minutes, now); val alight = litAt > 0L && burned < 1f
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Canvas(Modifier.fillMaxSize().clickable(interactionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }, indication = null) { panel = !panel }) {
            val w = size.width; val h = size.height; val base = h * (if (panel) 0.52f else 0.86f); val cx = w / 2
            val bw = w * (when (shape) { "taper" -> 0.10f; "glass" -> 0.30f; "seven" -> 0.20f; else -> 0.26f }); val full = h * (when (shape) { "taper" -> 0.40f; "glass" -> 0.36f; else -> 0.34f }) * (if (panel) 0.8f else 1f)
            val left = 1f - burned * (if (shape == "glass") 0.92f else 0.86f); val ch = full * left; val top = base - ch
            val dark = Color(wax.red * 0.55f, wax.green * 0.55f, wax.blue * 0.55f); val body = Brush.horizontalGradient(listOf(dark, wax, wax, dark), cx - bw / 2, cx + bw / 2)
            if (alight) drawCircle(Brush.radialGradient(listOf(Color(0x55FFB347), Color(0x00FFB347)), Offset(cx, top - bw * 0.3f), w * 0.75f), w * 0.75f, Offset(cx, top - bw * 0.3f))
            when (shape) {
                "seven" -> { val r = full / 14f; val knobs = ceil(7 * left).toInt().coerceIn(0, 7)     // seven knobs, one burned each seventh of the time
                    for (k in 0 until knobs) drawCircle(Brush.radialGradient(listOf(wax, dark), Offset(cx - r * 0.3f, base - r - k * 2 * r - r * 0.3f), r * 1.6f), r * 1.08f, Offset(cx, base - r - k * 2 * r)) }
                "glass" -> { drawRoundRect(Color(0x33FFFFFF), Offset(cx - bw / 2 - 6f, base - full - 10f), Size(bw + 12f, full + 10f), CornerRadius(10f))
                    drawRect(body, Offset(cx - bw / 2, top), Size(bw, ch)); drawRoundRect(Color(0x66FFFFFF), Offset(cx - bw / 2 - 6f, base - full - 10f), Size(bw + 12f, full + 10f), CornerRadius(10f), style = androidx.compose.ui.graphics.drawscope.Stroke(3f)) }
                else -> drawRoundRect(body, Offset(cx - bw / 2, top), Size(bw, ch), CornerRadius(bw * 0.12f))
            }
            // the carving sits at fixed places on the candle and is lost from the top down as the wax goes
            if (carve.isNotBlank() && shape != "seven") clipRect(cx - bw / 2, top, cx + bw / 2, base) {
                val lines = carve.trim().lines().flatMap { l -> if (shape == "taper") l.map { it.toString() } else l.chunked(when { l.length <= 10 -> 10; else -> 12 }) }.take(if (shape == "taper") 28 else 9)
                // letters as large as the candle allows: the widest line fills four fifths of its width
                val probe = android.graphics.Paint().apply { textSize = 100f; typeface = android.graphics.Typeface.SERIF }; val widest = lines.maxOf { probe.measureText(it) }.coerceAtLeast(1f)
                val ts = if (shape == "taper") bw * 0.7f else (bw * 0.8f * 100f / widest).coerceAtMost(bw * 0.3f).coerceAtMost(full * 0.62f / (lines.size * 1.3f)); val step = if (shape == "taper") ts * 1.05f else ts * 1.3f
                val deep = Color(wax.red * 0.3f, wax.green * 0.3f, wax.blue * 0.3f)
                val cut = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = ts; textAlign = android.graphics.Paint.Align.CENTER; color = deep.toArgb(); typeface = android.graphics.Typeface.SERIF; isFakeBoldText = true }
                val lip = android.graphics.Paint(cut).apply { color = Color.White.copy(alpha = 0.45f).toArgb() }
                val y0 = base - full + full * (if (shape == "taper") 0.2f else 0.34f) + ts
                lines.forEachIndexed { i, l -> drawContext.canvas.nativeCanvas.drawText(l, cx + 1.5f, y0 + i * step + 1.5f, lip); drawContext.canvas.nativeCanvas.drawText(l, cx, y0 + i * step, cut) } }
            val tip = if (shape == "seven") base - ceil(7 * left).toInt().coerceIn(0, 7) * (full / 7f) else top
            if (alight) { drawLine(Color(0xFF2A2018), Offset(cx, tip), Offset(cx, tip - bw * 0.10f - 6f), 4f)
                val sway = (sin(t * 2.3f) * 0.5f + sin(t * 5.1f + 1.3f) * 0.3f + sin(t * 11.7f) * 0.12f) * bw.coerceAtLeast(60f) * 0.05f; val fh = (bw.coerceIn(70f, 220f)) * (0.62f + 0.05f * sin(t * 7.3f) + 0.03f * sin(t * 17f)); val fw = fh * 0.34f; val fy = tip - bw * 0.10f - 4f
                fun flame(sc: Float) = Path().apply { moveTo(cx, fy + 4f); cubicTo(cx - fw * sc, fy - fh * 0.18f * sc, cx - fw * 0.55f * sc + sway * 0.4f, fy - fh * 0.62f * sc, cx + sway, fy - fh * sc)
                    cubicTo(cx + fw * 0.55f * sc + sway * 0.4f, fy - fh * 0.62f * sc, cx + fw * sc, fy - fh * 0.18f * sc, cx, fy + 4f); close() }
                drawPath(flame(1f), Brush.verticalGradient(listOf(Color(0xFFFFE9A8), Color(0xFFFFB03A), Color(0xFFE2571C)), fy - fh, fy + 4f)); drawPath(flame(0.52f), Brush.verticalGradient(listOf(Color(0xFFFFFBEA), Color(0xFFFFE08A)), fy - fh * 0.52f, fy)); drawCircle(Color(0xFF3F6BD8).copy(alpha = 0.32f), fw * 0.16f, Offset(cx, fy - fh * 0.06f)) }
            drawLine(Color(0x33FFFFFF), Offset(cx - w * 0.3f, base), Offset(cx + w * 0.3f, base), 2f)
        }
        if (panel) Column(Modifier.align(androidx.compose.ui.Alignment.BottomCenter).fillMaxWidth().fillMaxHeight(0.46f).background(Color(0xE60A0A14)).verticalScroll(net.magnum.ui.rememberKeptScrollState()).padding(12.dp)) {
            Row { Text("Candle", color = Gold, fontSize = 18.sp, modifier = Modifier.weight(1f)); TextButton(onBack) { Text("Close") } }
            val left = ((1f - burned) * minutes).toInt()
            Text(when { litAt <= 0L -> "Not lit. Tap the candle to hide these controls for gazing."; burned >= 1f -> "Burned out after ${span(minutes)}."
                else -> "Burning: ${span(minutes - left)} gone, ${span(left)} left; out at " + java.time.Instant.ofEpochMilli(litAt + minutes * 60_000L).atZone(java.time.ZoneId.systemDefault()).format(java.time.format.DateTimeFormatter.ofPattern("EEE HH:mm")) + ". It burns on by the clock while the app is closed." }, color = Color.White, fontSize = 13.sp)
            Row { if (!alight) Button({ litAt = System.currentTimeMillis(); save() }, Modifier.padding(2.dp)) { Text(if (burned >= 1f) "Light a new one" else "Light") } else OutlinedButton({ litAt = 0L; save() }, Modifier.padding(2.dp)) { Text("Snuff") } }
            Chips(listOf(15 to "15 min", 60 to "1 hour", 180 to "3 hours", 420 to "7 hours", 1440 to "1 day", 4320 to "3 days", 10080 to "7 days"), minutes) { minutes = it; save() }
            Chips(listOf("taper" to "Taper", "pillar" to "Pillar", "seven" to "Seven knobs", "glass" to "Seven-day glass"), shape) { shape = it; save() }
            Chips(listOf("colour" to "Colour", "white" to "White", "black" to "Black", "gold" to "Gold", "silver" to "Silver", "brown" to "Brown"), tone) { tone = it; save() }
            if (tone == "colour") Slider(hue, { hue = it }, valueRange = 0f..360f, onValueChangeFinished = { save() }, colors = SliderDefaults.colors(thumbColor = wax, activeTrackColor = wax))
            OutlinedTextField(carve, { carve = it.take(160); save() }, label = { Text("Carve: words, names, runes, signs") }, modifier = Modifier.fillMaxWidth(), minLines = 1, maxLines = 4)
            Row(Modifier.horizontalScroll(rememberScrollState())) { "☉☽♂☿♃♀♄△▽ᚠᚢᚦᚨᚱᚲᚷᚹᚺᚾᛁᛃᛇᛈᛉᛊᛏᛒᛖᛗᛚᛜᛞᛟ".codePoints().toArray().forEach { cp -> val g = String(Character.toChars(cp)); TextButton({ carve = (carve + g).take(160); save() }, contentPadding = PaddingValues(4.dp), modifier = Modifier.widthIn(min = 34.dp)) { Text(g, fontSize = 18.sp) } } }
            Chips(listOf(false to "On screen only", true to "Beside a real candle"), real) { real = it; save() }
            if (real) Text("With a real flame: a steady holder on a surface that cannot burn, nothing above or beside it, never left alone, and out before you sleep. Copy the carving above onto the wax before lighting.", color = Color(0xFFFFD27A), fontSize = 12.sp)
            Text("This flame is drawn by arithmetic. It moves the same whatever you ask, so it gives no signs. Read omens only from a real candle.", color = Color(0xFF9A93B0), fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

private fun span(min: Int): String = when { min >= 2880 -> "${min / 1440} days"; min >= 120 -> "${min / 60} hours"; min >= 60 -> "1 hour ${min % 60} min"; else -> "$min min" }
