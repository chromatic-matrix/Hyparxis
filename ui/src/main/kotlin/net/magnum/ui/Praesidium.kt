package net.magnum.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.CoreDb
import net.magnum.core.RitualTiming
import net.magnum.core.Settings
import java.time.ZonedDateTime

/** The book this room is drawn from (mined 8 Dec 2026, every page; record ARCHIVE-BOOK-REF-0016). */
const val PRAESIDIUM_ID = "ARCHIVE-BOOK-REF-0016"

/**
 * Praesidium: the protection room of the Workshop. Every protective method the book gives, as a card with its purpose,
 * materials, names and psalms, its stated timing and tradition, the page, and the timing score for this hour (the same
 * score as the rites: planet of the hour and day, the Moon's light, void of course, transits). Then the materials and the
 * names, and a door to the protective figures of Mesopotamia. Paraphrased tables; the book stays the authority.
 */
@Composable
fun PraesidiumScreen(accent: Color = Color(0xFFB9C8E8), onMesopotamia: () -> Unit, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val tables by produceState<List<CoreDb.BookTable>?>(null) { value = withContext(Dispatchers.IO) { runCatching { CoreDb.get(ctx).bookTables(PRAESIDIUM_ID) }.getOrDefault(emptyList()) } }
    val sky by produceState<RitualTiming.Sky?>(null) { value = withContext(Dispatchers.Default) { runCatching { RitualTiming.skyAt(AstroEngine(), ZonedDateTime.now(Settings.current.zone)) }.getOrNull() } }
    var bestFirst by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Praesidium", "Protection, warding and cleansing · as the book gives them", onBack = onBack) }
        item { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { PaintedPiece("scarab_hero2", 150.dp, 120.dp) } }   // art skin: the winged scarab as the protection emblem
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).clip(RoundedCornerShape(topStart = 70.dp, topEnd = 70.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                .background(Brush.verticalGradient(listOf(Lapis, Obsidian))).damask(accent, 0.07f, 30f)
                .border(1.5.dp, Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.2f))), RoundedCornerShape(topStart = 70.dp, topEnd = 70.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                .padding(vertical = 18.dp, horizontal = 14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.size(86.dp)) { sigilMedallion(5, "✠", accent) }
                Text("PRAESIDIUM · PROTECTION", Modifier.padding(top = 8.dp), color = accent, fontFamily = TitleFont, fontSize = 18.sp, letterSpacing = 4.sp)
                Text("Scuto circumdabit te veritas eius · his truth shall compass thee with a shield (Psalm 91:4, Vulgate 90:5)",
                    color = Soft, fontSize = 12.sp, fontFamily = BookFont, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 4.dp))
                GuillocheBand(accent, Modifier.fillMaxWidth().padding(top = 10.dp), 8.dp)
            }
        }
        item { SourceBadge("A. Shippey, Praesidium: A Handbook of Magical Defense and Protection (2016)", "", "extracted facts, private study", accent) }
        val ts = tables
        if (ts == null) { item { Text("Opening the handbook…", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        if (ts.isEmpty()) { item { Text("The Praesidium tables are not in this build's database yet.", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        val methods = ts.firstOrNull { it.title.contains("method", true) }
        if (methods != null) {
            val idx = { name: String -> methods.cols.indexOfFirst { it.contains(name, true) } }
            val iM = idx("method"); val iP = idx("purpose"); val iMat = idx("material"); val iN = idx("name"); val iT = idx("timing"); val iTr = idx("tradition"); val iPg = idx("page")
            fun cell(r: List<String>, i: Int) = if (i in r.indices) r[i].trim() else ""
            val scored = methods.rows.map { r -> r to sky?.let { s -> runCatching { RitualTiming.score(cell(r, iM), "protection", cell(r, iT).takeUnless { it.equals("none stated", true) } ?: "", cell(r, iP), s) }.getOrNull() } }
            val shown = if (bestFirst) scored.sortedByDescending { it.second?.total ?: 0 } else scored
            item { Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("${methods.rows.size} METHODS", Modifier.weight(1f), color = accent, fontFamily = TitleFont, fontSize = 13.sp, letterSpacing = 2.sp)
                FilterChip(bestFirst, { bestFirst = !bestFirst }, { Text("✦ Best now first") }) } }
            items(shown) { (r, sc) ->
                Folio(cell(r, iM), accent, key = "praes-" + cell(r, iM), summary = cell(r, iP) + (sc?.let { " · timing ${it.total} ${it.label}" } ?: "")) {
                    sc?.let { Row(verticalAlignment = Alignment.CenterVertically) { ScoreBadge(it); Text(it.label + (it.planet?.let { p -> " · ${GLYPH[p] ?: ""} $p" } ?: ""), color = Soft, fontSize = 13.sp) }
                        it.reasons.take(4).forEach { rs -> Text((if (rs.good == true) "+ " else if (rs.good == false) "− " else "· ") + rs.text, fontSize = 12.sp, color = Dim) } }
                    listOf("Purpose" to iP, "Materials" to iMat, "Names and psalms" to iN, "Timing as the book states" to iT, "Tradition" to iTr, "Page" to iPg)
                        .forEach { (l, i) -> cell(r, i).takeIf { it.isNotBlank() && !it.equals("none", true) }?.let { KV(l, it) } }
                }
            }
        }
        ts.filter { it !== methods && !it.title.contains("diagram", true) }.forEach { t ->
            item { Folio(t.title, accent, key = "praes-t-" + t.title, summary = "${t.rows.size} entries") {
                t.rows.forEach { r -> KV(r.firstOrNull() ?: "", r.drop(1).filter { it.isNotBlank() }.joinToString(" · ")) } } }
        }
        item { Folio("Safety", Warn, key = "praes-safety", summary = "Fire, smoke, plants and the body") {
            Text("Candles and incense: never unattended, a fire-safe dish, air the room. Plants and powders are for bottles, sachets and circles, not for eating or the skin, unless a physician says otherwise; the book itself flags mayapple as poisonous. Protection rites support, and do not replace, ordinary safety and help from people.",
                fontSize = 13.sp, color = Ink)
        } }
        item { PortalGallery("Further protectors", listOf(
            Portal("Mesopotamian protectors", "Lamassu, apkallu, Pazuzu and the household guardians, as Black and Green describe them", "𒀭", 8, Color(0xFFE6CA90), "Tabulae · the tablets") { onMesopotamia() },
        ), accent) }
        item { Spacer(Modifier.height(32.dp)) }
    }
}
