package net.magus.app

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*

/** The hour as the Magus header shows it (from Magus's own [Hours] settings, so chimes and header agree). */
data class DeckStatus(val day: String, val dayWord: String, val hour: String, val minsLeft: Int, val fraction: Float, val free: Boolean, val next: String?)
data class Door(val glyph: String, val label: String, val action: () -> Unit)

/** The four web instruments, with text-style glyphs (no emoji). */
val PAGES = listOf(Triple("✦", "Practice", "practice.html"), Triple("✺", "Cosmos", "cosmos.html"), Triple("◷", "Clock", "clock.html"), Triple("⛤", "Sigils", "sigil.html"))

private val Faint = Color(0xFFBDB6DA)

/**
 * Magus instrument deck (1.14.0), replacing the grey Android buttons: an hour orb (ring = how much of the planetary hour
 * has run, in the ruler's colour), the hour line, glass tabs for the four pages, a scrolling strip of glass doors to the
 * trackers and sister apps, and a menu for chimes and backup. Haptic tick on every press.
 */
@Composable
fun InstrumentDeck(st: DeckStatus?, page: String, pages: List<Triple<String, String, String>>, onPage: (String) -> Unit, doors: List<Door>, menu: List<Door>) {
    val hap = LocalHapticFeedback.current
    val hc = PLANET_COLOR[st?.hour] ?: Brass
    var open by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(hc.copy(alpha = 0.22f), Color(0xCC0B0A1A), Color.Transparent)))) {
        Row(Modifier.fillMaxWidth().padding(start = 14.dp, end = 6.dp, top = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            HourOrb(st, hc, Modifier.size(48.dp))
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(st?.let { "${it.hour} hour · ${it.minsLeft} min left" } ?: "Reading the hour…", color = lighten(hc), fontFamily = TitleFont, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(st?.let { "${GLYPH[it.day] ?: ""} ${it.dayWord.replaceFirstChar { c -> c.uppercase() }} day · ${if (it.free) "free time" else "at work"}${it.next?.let { n -> " · next ${GLYPH[n] ?: ""} $n" } ?: ""}" } ?: "",
                    color = Faint, fontSize = 12.sp, maxLines = 1)
            }
            Box {
                Glyph("⋯") { hap.performHapticFeedback(HapticFeedbackType.LongPress); open = true }
                DropdownMenu(open, { open = false }) { menu.forEach { d -> DropdownMenuItem({ Text("${d.glyph}  ${d.label}") }, { open = false; d.action() }) } }
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            pages.forEach { (g, label, file) ->
                val on = page == file
                val shape = RoundedCornerShape(14.dp)
                Column(Modifier.weight(1f).clip(shape)
                    .background(if (on) Brush.verticalGradient(listOf(hc.copy(alpha = 0.55f), hc.copy(alpha = 0.18f))) else Brush.verticalGradient(listOf(Color(0x33FFFFFF), Color(0x0FFFFFFF))))
                    .border(BorderStroke(1.dp, Brush.sweepGradient(listOf(Brass, if (on) hc else BrassDark, Brass))), shape)
                    .clickable { hap.performHapticFeedback(HapticFeedbackType.TextHandleMove); onPage(file) }.padding(vertical = 7.dp),
                    horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(g, fontFamily = SymbolFont, fontSize = 18.sp, color = if (on) Color.White else Brass)
                    Text(label.uppercase(), fontFamily = TitleFont, fontSize = 12.sp, letterSpacing = 1.2.sp, color = if (on) Color.White else Faint, maxLines = 1)
                }
            }
        }
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(start = 10.dp, end = 10.dp, bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            doors.forEach { d ->
                Row(Modifier.clip(CircleShape).background(Color(0x26FFFFFF)).border(1.dp, Brass.copy(alpha = 0.45f), CircleShape)
                    .clickable { hap.performHapticFeedback(HapticFeedbackType.TextHandleMove); d.action() }.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(d.glyph, color = Brass, fontSize = 13.sp); Spacer(Modifier.width(6.dp)); Text(d.label, color = Ink, fontSize = 12.sp, fontFamily = TitleFont)
                }
            }
        }
        Box(Modifier.fillMaxWidth().height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, hc.copy(alpha = 0.8f), Brass, Color.Transparent))))
    }
}

/** Hour orb: brass bezel, a ring showing the elapsed part of the hour in the ruler's colour, and the ruler's glyph. */
@Composable
private fun HourOrb(st: DeckStatus?, hc: Color, modifier: Modifier) {
    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2; val c = Offset(size.width / 2, size.height / 2)
            drawCircle(Brush.radialGradient(listOf(hc.copy(alpha = 0.55f), Color(0xFF14112A)), c, r), r, c)
            drawCircle(Brush.sweepGradient(listOf(Brass, BrassDark, Brass), c), r, c, style = Stroke(2.5f))
            val w = r * 0.16f
            drawArc(Color.White.copy(alpha = 0.12f), 0f, 360f, false, Offset(w, w), Size(size.width - 2 * w, size.height - 2 * w), style = Stroke(w))
            drawArc(hc, -90f, 360f * (st?.fraction ?: 0f), false, Offset(w, w), Size(size.width - 2 * w, size.height - 2 * w), style = Stroke(w, cap = StrokeCap.Round))
        }
        Text(GLYPH[st?.hour] ?: "✦", color = Color.White, fontSize = 18.sp)
    }
}

@Composable
private fun Glyph(g: String, onClick: () -> Unit) =
    Box(Modifier.size(44.dp).clip(CircleShape).clickable(onClick = onClick), contentAlignment = Alignment.Center) { Text(g, color = Brass, fontSize = 24.sp) }

private fun lighten(c: Color) = Color(c.red + (1 - c.red) * 0.35f, c.green + (1 - c.green) * 0.35f, c.blue + (1 - c.blue) * 0.35f)
