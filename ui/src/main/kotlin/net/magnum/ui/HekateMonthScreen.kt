package net.magnum.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.AstroEngine
import net.magnum.core.HekateMonth
import org.json.JSONObject
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

data class HekateEpithet(val night: Int, val name: String, val meaning: String)
fun loadHekateEpithets(ctx: android.content.Context): List<HekateEpithet> = runCatching {
    val a = JSONObject(ctx.assets.open("hekate_epithets.json").bufferedReader().use { it.readText() }).getJSONArray("epithets")
    (0 until a.length()).map { a.getJSONObject(it) }.map { HekateEpithet(it.getInt("night"), it.getString("name"), it.optString("meaning")) }
}.getOrDefault(emptyList())

/** Hekate's lunar month (Grayle, The Hekataeon): tonight's phase and goddess, tonight's epithet, the nine nights and the Deipnon. */
@Composable
fun HekateMonthScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val eng = remember { AstroEngine() }
    val now = remember { ZonedDateTime.now() }
    val ph = remember { runCatching { HekateMonth.phaseAt(eng, now) }.getOrNull() }
    val last = remember { runCatching { HekateMonth.lastNew(eng, now) }.getOrNull() }
    val next = remember { runCatching { HekateMonth.nextNew(eng, now) }.getOrNull() }
    val ep = remember { loadHekateEpithets(ctx) }
    val day = DateTimeFormatter.ofPattern("EEE d MMM"); val full = DateTimeFormatter.ofPattern("EEE d MMM HH:mm")
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Hekate's lunar month", "Phases, epithets, the nine nights and the Deipnon (Grayle)", accent, onBack) }
        item { ExtraPainting("shrine_hekate") }   // art skin: the painted shrine of Hekate (interface art, labelled as such)
        ph?.let { p -> item { Section("Tonight", accent) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Canvas(Modifier.size(64.dp).semantics { contentDescription = "Moon phase ${p.name}" }) {
                    val r = size.minDimension / 2; val c = Offset(size.width / 2, size.height / 2)
                    drawCircle(Color(0xFF222233), r, c)
                    val k = Math.cos(Math.toRadians(p.angle)).toFloat()           // terminator: lit fraction from the elongation
                    val waxing = p.angle < 180
                    drawArc(Color(0xFFE8E4D0), if (waxing) -90f else 90f, 180f, true, Offset(c.x - r, c.y - r), Size(2 * r, 2 * r))
                    val w = Math.abs(k) * r
                    drawOval(if (k > 0) Color(0xFF222233) else Color(0xFFE8E4D0), Offset(c.x - w, c.y - r), Size(2 * w, 2 * r))
                    drawCircle(accent, r, c, style = Stroke(2f))
                }
                Spacer(Modifier.width(12.dp))
                Column { Text("${p.name} (${"%.0f".format(p.angle)}°)", fontSize = 16.sp); Text("${p.goddess}: ${p.aspect}", color = accent) }
            }
        } } }
        last?.let { l -> val n = HekateMonth.night(l, now.toLocalDate()); item { Section("Night $n of the lunar month", accent) {
            if (n >= 28) KV("Night 28", "Hekate's Ladder") else ep.firstOrNull { it.night == n }?.let { KV(it.name, it.meaning) }
            Text("Book II gives one epithet a night for 27 nights from the new moon, then the Ladder on night 28.", fontSize = 12.sp, color = Dim)
        } } }
        next?.let { nm -> item { Section("The next new moon", accent) {
            KV("New moon", nm.format(full)); KV("Deipnon", "midnight, ${nm.format(day)}, at a crossroads")
            Text("The nine nights (Book I): rites 1 to 8 at dawn, dusk or midnight; rite 9 at midnight of the new moon.", fontSize = 12.sp, color = Dim)
            HekateMonth.nineNights(nm).forEachIndexed { i, d -> KV("Rite ${i + 1}", d.format(day)) }
        } } }
        item { Section("Phases and goddesses (Book III)", accent) {
            listOf("Waxing crescent" to "Artemis, blessing", "First quarter" to "Hekahermes", "Gibbous" to "Persephone (waxing fertility, waning underworld)",
                "Full" to "Selene", "Last quarter" to "Hermekate", "Waning crescent" to "Artemis, bane", "New / dark" to "Hekate").forEach { (a, b) -> KV(a, b) }
        } }
        item { Text("Jack Grayle, The Hekataeon (2019), pp. 11, 34, 44, 78-93, 149, paraphrased. Phase times computed on this device; the attributions are the book's modern practice, not ancient calendar.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
