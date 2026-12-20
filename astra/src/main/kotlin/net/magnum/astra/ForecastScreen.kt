package net.magnum.astra

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.*
import net.magnum.ui.*

object ForecastState { val open = mutableStateOf(false) }
object AstroToolsState { val open = mutableStateOf(false) }
object ConcordState { val open = mutableStateOf(false) }

/** Forecast: computed transits, slow-planet houses, progressed Moon and coming lunations, each with Rushman's and Teal's readings (paraphrased, paged). */
@Composable
fun ForecastScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val core = remember { CoreDb.get(ctx) }
    var data by remember { mutableStateOf<List<Pair<Forecast.Event, List<Pair<String, List<String>>>>>?>(null) }
    LaunchedEffect(Unit) { data = withContext(Dispatchers.Default) {
        val books = listOf("ARCHIVE-BOOK-AST-0005" to "Rushman", "ARCHIVE-BOOK-PLM-0003" to "Teal").map { (id, who) -> who to core.minedCorrespondences(id, "") }
        val eng = AstroEngine()
        Forecast.events(eng, java.time.ZonedDateTime.now(eng.place.zone)).map { e -> e to books.flatMap { (who, list) -> Forecast.match(list, e).map { who to it } } }
    } }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Forecast", "Your transits, progressions and lunations with readings from Rushman and Teal", accent, onBack) }
        val d = data
        if (d == null) item { net.magnum.ui.OuroborosLoader("Calculating the year ahead…") }
        else d.groupBy { it.first.group }.forEach { (g, list) ->
            item { Text(g.uppercase(), Modifier.padding(start = 16.dp, top = 14.dp), color = accent, fontFamily = TitleFont, fontSize = 13.sp, letterSpacing = 1.5.sp) }
            list.forEach { (e, hits) -> item { Section(e.title, accent) {
                Text(e.detail, fontSize = 12.sp, color = Dim)
                if (hits.isEmpty()) Text("No entry in these two books for this one.", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
                hits.forEach { (who, en) -> Column(Modifier.padding(top = 8.dp)) {
                    Text("$who · ${en[0]}", fontSize = 12.sp, color = Gold); Text(en[2], fontSize = 14.sp, color = Ink); Text("p. ${en[3]}", fontSize = 12.sp, color = Dim) } }
            } } }
        }
        item { PrimaryDirectionsSection(accent) }
        item { SolarArcSection(accent) }
        item { Text("Events are calculated for your chart (whole-sign houses from your Ascendant; progressed Moon by a day for a year). Readings are paraphrased from Carol Rushman, The Art of Predictive Astrology, and Celeste Teal, Identifying Planetary Triggers (with Dr J. H. Smith's transit notes); where they disagree both are shown. Open your copies for the full text.",
            Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
    }
}

/** Primary directions of your natal points to the Midheaven and Ascendant, with the age each falls due (13 Dec 2026). */
@Composable
private fun PrimaryDirectionsSection(accent: Color) {
    if (!net.magnum.core.Natal.isSet) return
    val dirs by produceState<List<net.magnum.core.PrimaryDirections.Direction>?>(null) { value = withContext(Dispatchers.Default) { runCatching {
        val n = net.magnum.core.Natal; val eng = AstroEngine(net.magnum.core.Place(n.placeName, n.lat, n.lon, n.BIRTH.zone))
        val (ramc, eps) = net.magnum.core.Houses.frame(eng, n.BIRTH, n.lon)
        net.magnum.core.PrimaryDirections.toAngles(n.positions(eng), ramc, n.lat, eps, maxArc = 100.0) }.getOrDefault(emptyList()) } }
    val age = java.time.temporal.ChronoUnit.DAYS.between(net.magnum.core.Natal.BIRTH.toLocalDate(), java.time.LocalDate.now()) / 365.2425
    Section("Primary directions to the angles", accent) {
        Text("Your natal points carried by the diurnal motion to the Midheaven and Ascendant (zodiacal, zero latitude). Age by the Naibod key, Ptolemy's key in brackets. Shown: ten years either side of your present age.", fontSize = 12.sp, color = Dim)
        val d = dirs
        if (d == null) Text("Calculating…", fontSize = 12.sp, color = Dim)
        else d.filter { kotlin.math.abs(it.ageNaibod - age) <= 10 }.forEach { x ->
            val now = kotlin.math.abs(x.ageNaibod - age) < 1
            Text("${x.promissor} to the ${x.angle} · age ${"%.1f".format(x.ageNaibod)} (${"%.1f".format(x.agePtolemy)})" + if (now) " · in force now" else "",
                fontSize = 13.sp, color = if (now) accent else Ink, modifier = Modifier.padding(top = 4.dp)) }
    }
}

/** Solar arc directions: natal points moved by the progressed Sun's arc, against the natal chart (13 Dec 2026). */
@Composable
private fun SolarArcSection(accent: Color) {
    if (!net.magnum.core.Natal.isSet) return
    val res by produceState<Pair<Double, List<net.magnum.core.SolarArc.Hit>>?>(null) { value = withContext(Dispatchers.Default) { runCatching {
        val n = net.magnum.core.Natal; val eng = AstroEngine(net.magnum.core.Place(n.placeName, n.lat, n.lon, n.BIRTH.zone))
        val ageDays = java.time.Duration.between(n.BIRTH.toInstant(), java.time.Instant.now()).toMinutes() / 1440.0
        val prog = n.BIRTH.plusSeconds((ageDays / 365.2422 * 86400).toLong())            // a day for a year
        val arc = net.magnum.core.SolarArc.arc(eng.longitude("Sun", eng.time(n.BIRTH)), eng.longitude("Sun", eng.time(prog)))
        arc to net.magnum.core.SolarArc.hits(n.points(eng), arc) }.getOrNull() } }
    Section("Solar arc directions", accent) {
        val r = res
        if (r == null) { Text("Calculating…", fontSize = 12.sp, color = Dim); return@Section }
        Text("Every natal point moved forward by ${"%.2f".format(r.first)}°, the distance your progressed Sun has travelled since birth. Contacts within 1° of a natal point, about a year either side of exact.", fontSize = 12.sp, color = Dim)
        if (r.second.isEmpty()) Text("No solar arc contact within 1° now.", fontSize = 13.sp)
        r.second.forEach { h -> Text("Directed ${h.directed} ${h.aspect} natal ${h.natal} · ${"%.2f".format(h.orb)}° ${if (h.applying) "applying, about ${"%.0f".format(h.orb * 12)} months to exact" else "separating"}",
            fontSize = 13.sp, color = if (h.orb < 0.25) accent else Ink, modifier = Modifier.padding(top = 4.dp)) }
    }
}
