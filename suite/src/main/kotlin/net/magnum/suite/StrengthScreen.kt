package net.magnum.suite

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.CHALDEAN
import net.magnum.core.Natal
import net.magnum.core.Strength
import net.magnum.ui.*
import java.time.ZonedDateTime

/** Planet strength by three printed point tables side by side (owner, 24 Dec 2026: "All three"). */
@Composable
fun StrengthScreen(back: () -> Unit) {
    val ctx = LocalContext.current; var natal by remember { mutableStateOf(true) }; var quadrant by remember { mutableStateOf(false) }
    data class Sky(val bodies: Map<String, Strength.Body>, val asc: Double, val day: Boolean, val cusps: List<Double>?)
    val sky by produceState<Sky?>(null, natal) { value = null; value = withContext(Dispatchers.Default) { runCatching {
        if (!Natal.isSet) Natal.load(ctx)
        fun at(eng: AstroEngine, z: ZonedDateTime, asc: Double): Sky { val t = eng.time(z); val a = eng.time(z.minusHours(12)); val b = eng.time(z.plusHours(12))
            val bodies = CHALDEAN.associateWith { p -> Strength.Body(eng.longitude(p, t), ((eng.longitude(p, b) - eng.longitude(p, a) + 540) % 360) - 180) }
            return Sky(bodies, asc, net.magnum.core.Condition.above(bodies.getValue("Sun").lon, asc), runCatching { net.magnum.core.Houses.at(net.magnum.core.Houses.System.REGIOMONTANUS, eng, z) }.getOrNull()) }
        if (natal) { if (!Natal.isSet) null else { val eng = AstroEngine(net.magnum.core.Place(Natal.placeName, Natal.lat, Natal.lon, Natal.BIRTH.zone)); at(eng, Natal.BIRTH, Natal.ASC) } }
        else { val eng = AstroEngine(); val z = ZonedDateTime.now(); at(eng, z, net.magnum.core.Angles.ascMc(eng, z).first) } }.getOrNull() } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Planet strength", "Lilly, Wilson, Papus and Avelar side by side", Gold, back) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { FilterChip(natal, { natal = true }, { Text("Your chart") }, Modifier.padding(end = 6.dp)); FilterChip(!natal, { natal = false }, { Text("This hour") }); Spacer(Modifier.width(14.dp)); FilterChip(!quadrant, { quadrant = false }, { Text("Whole sign") }, Modifier.padding(end = 6.dp)); FilterChip(quadrant, { quadrant = true }, { Text("Quadrant houses") }) } }
        item { Text("Four authors score a planet by points for where and how it stands. They do not agree on every row, so each keeps its own total and none is averaged. Houses are whole-sign, your way, or by quadrant (Regiomontanus here; Avelar's own book uses Alcabitius, which the app does not reckon): choose above. A score describes the planet's standing by that author's table; it is not a verdict on a person.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        val s = sky
        if (s == null) item { Text(if (natal && !Natal.isSet) "No birth profile is set yet: enter it in Settings, Your birth data." else "Working it out…", Modifier.padding(16.dp), color = Soft, fontSize = 14.sp) }
        else CHALDEAN.forEach { p -> item { val cz = s.cusps; val hf: ((Double) -> Int)? = if (quadrant && cz != null) { l -> net.magnum.core.Houses.houseOf(l, cz) } else null
            val scores = Strength.Book.values().map { Strength.score(it, p, s.bodies, s.asc, s.day, houseOf = hf, above = { l -> net.magnum.core.Condition.above(l, s.asc) }) }; var open by remember(p, natal, quadrant) { mutableStateOf(false) }
            Section(p, Gold) {
                Text(scores.joinToString("   ") { "${it.book.label} ${if (it.total > 0) "+" else ""}${it.total}" }, color = Ink, fontSize = 17.sp)
                TextButton({ open = !open }) { Text(if (open) "Hide the rows" else "Show every row") }
                if (open) scores.forEach { sc -> Text(sc.book.label + ", " + sc.book.page, Modifier.padding(top = 6.dp), color = Gold, fontSize = 13.sp)
                    sc.lines.forEach { Text("${if (it.points > 0) "+" else ""}${it.points}  ${it.what}", color = Ink, fontSize = 14.sp, lineHeight = 20.sp) } } } } }
        item { Section("What is not counted yet", Gold) { Strength.Book.values().forEach { Text("${it.label}: ${it.notCounted}; the Moon's nodes.", Modifier.padding(bottom = 4.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) }
            Text("Terms and faces come from the tables the app already holds; an author's own term table may differ in places. Lilly's worked tally (his 1634 figure) could not be reproduced as a test, because it needs the houses and motions from the chart page.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
