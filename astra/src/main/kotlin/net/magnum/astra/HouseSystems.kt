package net.magnum.astra

import net.magnum.ui.FilterChip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*
import java.time.ZonedDateTime

object HousesState { val open = mutableStateOf(false) }

private val SHORT = mapOf(Houses.System.WHOLE to "Whole", Houses.System.EQUAL to "Equal", Houses.System.PORPHYRY to "Porph.", Houses.System.REGIOMONTANUS to "Regio.", Houses.System.CAMPANUS to "Camp.", Houses.System.PLACIDUS to "Plac.")

/**
 * The chart on file divided by six house systems at once, and the houses of this moment. The cusps are geometry (tested against Swiss
 * Ephemeris); which division to read by is the reader's tradition. Planets whose house changes between systems are marked: those are the
 * placements where the choice of system matters for this chart.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HouseSystemsScreen(accent: Color, onBack: () -> Unit) {
    val eng = remember { AstroEngine() }
    var sys by remember { mutableStateOf(Houses.System.REGIOMONTANUS) }
    val natal = remember {
        val eps = Angles.obliquity(Angles.julianCenturies(eng, Natal.BIRTH)); val (ramc, lat) = Houses.frameFromAngles(Natal.ASC, Natal.MC, eps)
        Houses.System.entries.associateWith { Houses.cusps(it, ramc, eps, lat) }
    }
    val planets = remember { Natal.positions(eng) }
    val now = remember { ZonedDateTime.now() }
    val nowCusps = remember(sys) { runCatching { Houses.at(sys, eng, now) }.getOrNull() }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("House systems", "Your chart divided six ways", accent, onBack) }
        item { Section("Where the planets fall", accent) {
            Text("The house of each planet in each system. A gold number differs from the whole-sign house: there the choice of system changes the reading.", fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
            Row(Modifier.horizontalScroll(rememberScrollState())) { Column {
                Row { Text("", Modifier.width(76.dp)); Houses.System.entries.forEach { Text(SHORT.getValue(it), Modifier.width(54.dp), fontSize = 12.sp, color = Dim) } }
                planets.forEach { (p, lon) ->
                    val whole = natal[Houses.System.WHOLE]?.let { Houses.houseOf(lon, it) }
                    Row(Modifier.padding(vertical = 2.dp)) { Text(p, Modifier.width(76.dp), fontSize = 14.sp)
                        Houses.System.entries.forEach { s -> val h = natal[s]?.let { Houses.houseOf(lon, it) }
                            Text(h?.toString() ?: "–", Modifier.width(54.dp), fontSize = 14.sp, color = if (h != null && h != whole) accent else Ink) } } }
            } }
            val moved = planets.filter { (_, lon) -> Houses.System.entries.mapNotNull { s -> natal[s]?.let { Houses.houseOf(lon, it) } }.toSet().size > 1 }.keys
            Text(if (moved.isEmpty()) "Every planet keeps its house in all six systems." else "Change house between systems: ${moved.joinToString()}.", Modifier.padding(top = 4.dp), fontSize = 12.sp, color = Ink)
        } }
        item { Section("The cusps", accent) {
            Row(Modifier.horizontalScroll(rememberScrollState())) { Houses.System.entries.forEach { s -> FilterChip(sys == s, { sys = s }, { Text(s.label) }, Modifier.padding(2.dp)) } }
            Text(sys.about, fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
            val c = natal[sys]
            if (c == null) Text("Not defined at this latitude.", fontSize = 13.sp) else FlowRow { c.forEachIndexed { i, lon ->
                Column(Modifier.width(108.dp).padding(vertical = 3.dp)) { Text("House ${i + 1}", fontSize = 12.sp, color = Dim); Text(Houses.fmt(lon), fontSize = 14.sp) } } }
            Text("Computed from the Ascendant and Midheaven of your chart on file. Regiomontanus agrees with that chart's own cusps to about a second of arc.", fontSize = 12.sp, color = Dim, lineHeight = 14.sp)
        } }
        item { Section("The houses of this moment", accent) {
            Text("${sys.label}, for the place set in Settings, at ${now.toLocalTime().toString().take(5)}.", fontSize = 12.sp, color = Dim)
            if (nowCusps == null) Text("Not defined at this latitude.", fontSize = 13.sp) else {
                KV("Rising", Houses.fmt(nowCusps[0])); KV("Midheaven (10th cusp)", Houses.fmt(nowCusps[9]))
                val sky = remember(nowCusps) { runCatching { val t = eng.time(now); Natal.BODIES.take(7).associateWith { Houses.houseOf(eng.longitude(it, t), nowCusps) } }.getOrDefault(emptyMap()) }
                sky.filter { it.value in listOf(1, 10, 7, 4) }.forEach { (p, h) -> Text("$p is in the ${if (h == 1) "1st" else if (h == 4) "4th" else if (h == 7) "7th" else "10th"} house now: an angular house", fontSize = 13.sp, color = accent) }
                Text(sky.entries.joinToString("  ") { "${it.key} ${it.value}" }, fontSize = 12.sp, color = Ink)
            }
        } }
        item { Text("Checked against Swiss Ephemeris 2.10 reference cusps (differences under 0.001°). Beyond the polar circles the quadrant systems are not drawn.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}
