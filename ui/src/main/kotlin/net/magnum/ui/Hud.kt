package net.magnum.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Settings
import kotlin.math.cos
import kotlin.math.sin

/**
 * Hologram HUD ring (Astra's style): three counter-rotating rings with degree ticks, an arc showing how far the planetary
 * hour has run, and the hour ruler's glyph at the centre with readouts. Still when effects are off or reduced motion is on.
 */
@Composable
fun HudRing(glyph: String, title: String, readouts: List<String>, fraction: Float, colour: Color, modifier: Modifier = Modifier) {
    val still = Settings.effects != "full" || reducedMotion()
    val t by if (still) remember { mutableFloatStateOf(0f) } else rememberInfiniteTransition(label = "hud").animateFloat(0f, 360f, infiniteRepeatable(tween(60_000, easing = LinearEasing)), label = "spin")
    val cyan = Color(0xFF7FE3FF)
    Box(modifier.fillMaxWidth().aspectRatio(1.6f), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxHeight().aspectRatio(1f)) {
            val c = Offset(size.width / 2, size.height / 2); val r = size.minDimension / 2 * 0.92f
            rotate(t, c) { for (i in 0 until 72) { val a = Math.toRadians(i * 5.0); val l = if (i % 6 == 0) 0.10f else 0.05f
                drawLine(cyan.copy(alpha = if (i % 6 == 0) 0.7f else 0.35f), Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat()),
                    Offset(c.x + r * (1 - l) * cos(a).toFloat(), c.y + r * (1 - l) * sin(a).toFloat()), 2f) } }
            rotate(-t * 1.6f, c) { drawArc(cyan.copy(alpha = 0.45f), 0f, 300f, false, Offset(c.x - r * 0.8f, c.y - r * 0.8f), Size(r * 1.6f, r * 1.6f), style = Stroke(1.5f)) }
            drawArc(colour.copy(alpha = 0.25f), -90f, 360f, false, Offset(c.x - r * 0.68f, c.y - r * 0.68f), Size(r * 1.36f, r * 1.36f), style = Stroke(10f))
            drawArc(colour, -90f, 360f * fraction.coerceIn(0f, 1f), false, Offset(c.x - r * 0.68f, c.y - r * 0.68f), Size(r * 1.36f, r * 1.36f), style = Stroke(10f))
            rotate(t * 0.7f, c) { for (k in 0 until 3) { val a = Math.toRadians(k * 120.0)
                drawCircle(colour.copy(alpha = 0.8f), 4f, Offset(c.x + r * 0.8f * cos(a).toFloat(), c.y + r * 0.8f * sin(a).toFloat())) } }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(glyph, fontSize = 44.sp, color = Color.White, style = TextStyle(shadow = Shadow(colour, Offset.Zero, 30f)))
            Text(title, fontFamily = TitleFont, fontSize = 13.sp, color = cyan)
            readouts.forEach { Text(it, fontSize = 12.sp, color = cyan.copy(alpha = 0.8f)) }
        }
    }
}
