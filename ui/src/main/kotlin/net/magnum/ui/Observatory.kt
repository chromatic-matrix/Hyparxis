package net.magnum.ui

import androidx.compose.foundation.layout.*
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * The sky at any moment, from the engine: planets (tropical, geocentric), the rising degree for the chosen place,
 * the planetary hours of that day, the Moon's phase, and which planets are retrograde (longitude falling over the next hour).
 * Returns null if the engine cannot compute that moment (for example no sunrise at a polar latitude).
 */
fun computeSky(eng: AstroEngine, t: ZonedDateTime): SkyNow? = try {
    val tt = eng.time(t); val later = eng.time(t.plusHours(1))
    val lons = CHALDEAN.associateWith { eng.longitude(it, tt) }
    val retro = CHALDEAN.filter { it != "Sun" && it != "Moon" }.filter { p ->
        val d = ((eng.longitude(p, later) - lons.getValue(p)) % 360 + 540) % 360 - 180; d < 0 }.toSet()
    var hours = eng.planetaryHours(t.toLocalDate())
    if (hours.isNotEmpty() && t.isBefore(hours[0].start)) hours = eng.planetaryHours(t.toLocalDate().minusDays(1))
    val h = hours.firstOrNull { !t.isBefore(it.start) && t.isBefore(it.end) } ?: hours.first()
    val m = eng.moon(t)
    SkyNow(t, lons, Angles.ascMc(eng, t).first, hours, h.ruler, m.elongation, m.phaseName, m.illuminatedPercent, retro)
} catch (e: Exception) { System.err.println("Magnum observatory: $e"); null }

private fun fmtOffset(h: Int): String = if (h >= 48) "${h / 24} d ${h % 24} h" else "$h h"

/**
 * The one observatory: the live instrument on Today, with "Travel in time" folding out a scrubber (a week either way by
 * hours) and the planets in words. At offset 0 it shows [live] as given; any other moment is computed on a worker thread.
 */
@Composable
fun ObservatoryHero(live: SkyNow, accent: Color, modifier: Modifier = Modifier, onPlanet: (String) -> Unit = {}, onOpen: () -> Unit = {}) {
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var travel by rememberSaveable { mutableStateOf(false) }
    val t = live.now.withSecond(0).withNano(0).plusHours(offset.toLong())
    val other by produceState<SkyNow?>(null, offset) { value = if (offset == 0) null else withContext(Dispatchers.Default) { computeSky(AstroEngine(), t) } }
    val s = if (offset == 0) live else other ?: live
    Column(modifier) {
        CelestialInstrument(s, accent, onPlanet = onPlanet, onOpen = onOpen)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
            SigilChips(listOf(Triple(if (travel) "Back to now" else "Travel in time", if (travel) "◉" else "⟲") { if (travel) offset = 0; travel = !travel }), accent, Modifier.wrapContentWidth())
        }
        if (travel) Column(Modifier.padding(horizontal = 16.dp)) {
            Text(t.format(DateTimeFormatter.ofPattern("EEE d MMM yyyy, h:mm a")) + when { offset == 0 -> " · now"; offset > 0 -> " · ${fmtOffset(offset)} ahead"; else -> " · ${fmtOffset(-offset)} ago" },
                color = Ink, fontSize = 15.sp, fontFamily = TitleFont, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Text("Hour of ${s.hourRuler} · Moon ${s.moonPhase}, ${s.moonLit}% lit", color = Soft, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
            Slider(offset.coerceIn(-168, 168).toFloat(), { offset = it.toInt() }, valueRange = -168f..168f, steps = 335, modifier = Modifier.fillMaxWidth())
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                listOf("−1 d" to -24, "−1 h" to -1, "Now" to 0, "+1 h" to 1, "+1 d" to 24).forEach { (l, d) ->
                    OutlinedButton({ offset = if (d == 0) 0 else offset + d }, contentPadding = PaddingValues(horizontal = 8.dp)) { Text(l, fontSize = 12.sp) } }
            }
            CHALDEAN.forEach { p -> s.lons[p]?.let { lon ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                    Text(GLYPH[p] ?: "", color = PLANET_COLOR[p] ?: accent, fontSize = 18.sp, modifier = Modifier.width(28.dp))
                    Text(p, color = Ink, fontSize = 14.sp, modifier = Modifier.width(80.dp))
                    Text(Houses.fmt(lon), color = Ink, fontSize = 14.sp, modifier = Modifier.weight(1f))
                    if (p in s.retro) Text("retrograde", color = Warn, fontSize = 12.sp)
                } } }
            KV("Rising", Houses.fmt(s.asc) + " at ${Settings.current.name}")
            Text("Tropical zodiac, geocentric, true equinox of date; Astronomy Engine on the phone. Retrograde = longitude falling over the next hour.", fontSize = 12.sp, color = Dim)
        }
    }
}
