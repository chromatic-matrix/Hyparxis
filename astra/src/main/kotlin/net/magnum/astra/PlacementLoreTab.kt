package net.magnum.astra

import net.magnum.ui.FilterChip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.PlacementLore
import net.magnum.ui.*

/** The line at the top of every book-reading view (owner's rule: tradition, not prediction, said plainly on screen). */
internal const val TRADITION_NOT_PREDICTION = "These are readings from the tradition in your books, not predictions. Each is the book's own statement, restated (or quoted, for books in the public domain), with its page."

private val NOT_YET = "Fixed stars: see the tab Fixed stars (Robson). Not covered here yet: zodiacal releasing, decennials and firdaria as readings, antiscia, lunar mansions, returns, progressions and primary directions."

/**
 * Every extended placement of the natal chart (sect, lots, the year's profection, and for each planet and the Ascendant its sign, place,
 * condition, bound, decan and triplicity lords), each with an expandable explanation: what the placement is, what each of the owner's
 * books says of it with the page, and where two books say opposing things, both side by side. Tropical zodiac, whole-sign places.
 */
@Composable
internal fun PlacementLoreTab(accent: Color) {
    if (!net.magnum.core.Natal.isSet) { Text("Set your birth data first (Settings, Your birth data).", Modifier.padding(16.dp), color = Dim); return }
    val ctx = LocalContext.current
    val data by produceState<Triple<List<PlacementLore.Placement>, List<PlacementLore.Statement>, Boolean>?>(null) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching {
        val core = net.magnum.core.CoreDb.get(ctx); val n = net.magnum.core.Natal
        val eng = net.magnum.core.AstroEngine(net.magnum.core.Place(n.placeName, n.lat, n.lon, n.BIRTH.zone))
        val seven = setOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
        val pos = n.positions(eng).filterKeys { it in seven }
        val day = net.magnum.core.Hellenistic.isDay(n.ASC, pos.getValue("Sun"))
        val lots = net.magnum.core.Lots.all(n.ASC, pos, day).map { it.name to it.lon }
        val age = PlacementLore.age(n.BIRTH.toLocalDate(), java.time.LocalDate.now(n.BIRTH.zone))
        val ps = PlacementLore.placements(pos, n.ASC, age, lots)
        Triple(ps, core.placementStatements(PlacementLore.allKeys(ps)), core.hasPlacementReadings()) }.getOrNull() } }
    // Tradition filter (kept across closing the app's screen): "All", or one group. Hellenistic and medieval first, modern after.
    var only by rememberSaveable { mutableStateOf("All") }
    val d = data
    val present = remember(d) { d?.second?.filter { it.kind != "definition" }?.map { PlacementLore.traditionGroup(it.tradition) }?.distinct()?.sortedBy { PlacementLore.traditionRank(it) } ?: emptyList() }
    val readings = remember(d, only) { d?.let { x -> x.first.map { PlacementLore.read(it, x.second, if (only == "All") null else setOf(only)) } } }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { Text(TRADITION_NOT_PREDICTION, Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp), fontSize = 14.sp, color = Soft, lineHeight = 19.sp) }
        item { Text("Tropical zodiac, whole-sign places counted from the rising sign, Hellenistic method. Values in each heading are computed by the app; the readings under them are your books'.",
            Modifier.padding(horizontal = 14.dp, vertical = 6.dp), fontSize = 12.sp, color = Dim, lineHeight = 16.sp) }
        if (d == null || readings == null) { item { net.magnum.ui.OuroborosLoader("Gathering your books' readings…") }; return@LazyColumn }
        if (!d.third) item { Text("This build's content database has no book-reading table yet; the explanations below show only the app's own definitions until the next full build.",
            Modifier.padding(14.dp), fontSize = 13.sp, color = Dim) }
        if (present.size > 1) item {
            Column(Modifier.padding(horizontal = 14.dp)) {
                Text("Show readings from", fontSize = 12.sp, color = Dim)
                Row(Modifier.fillMaxWidth().horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (listOf("All") + present).forEach { g -> FilterChip(only == g, { only = g }, label = { Text(g, fontSize = 12.sp) }) }
                }
                Text("Grouped by tradition inside each placement: Hellenistic and medieval first, modern after.", fontSize = 11.sp, color = Dim)
            }
        }
        val groups = readings.groupBy { it.placement.group }
        groups.forEach { (g, rs) ->
            item { Text(g.uppercase(), Modifier.padding(start = 14.dp, top = 16.dp, bottom = 2.dp), color = accent, fontSize = 13.sp, fontFamily = TitleFont, letterSpacing = 2.sp) }
            items(rs, key = { "${it.placement.group}|${it.placement.title}" }) { r -> PlacementRow(r, PLANET_COLOR[g] ?: accent) }
        }
        item { Text(NOT_YET, Modifier.padding(14.dp), fontSize = 12.sp, color = Dim, lineHeight = 16.sp) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** One placement: its computed value, and on request its explanation, each book's reading and the disagreements. */
@Composable
internal fun PlacementRow(r: PlacementLore.Reading, accent: Color) {
    val p = r.placement
    var open by rememberSaveable(p.group + "|" + p.title) { mutableStateOf(false) }
    val count = r.books.sumOf { it.statements.size }
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
        Text(p.title, color = accent, fontSize = 15.sp, fontFamily = TitleFont)
        if (p.value.isNotBlank()) Text(p.value, fontSize = 13.sp, color = Soft, lineHeight = 18.sp)
        TextButton({ open = !open }, contentPadding = PaddingValues(0.dp)) {
            Text(if (open) "Hide the explanation" else if (count > 0) "Explanation and your books' readings ($count from ${r.books.size} ${if (r.books.size == 1) "book" else "books"}) →" else "Explanation →", fontSize = 13.sp)
        }
        // art skin: a decan placement ("decan:<Sign>:<n>") shows that face as painted, Picatrix and Agrippa side by side
        p.keys.firstOrNull { it.startsWith("decan:") }?.split(':')?.takeIf { it.size == 3 }?.let { k -> k[2].toIntOrNull()?.let { n -> net.magnum.ui.DecanPaintings(k[1], n, size = 120.dp) } }
        if (open) LoreBody(r, accent)
        HorizontalDivider(Modifier.padding(top = 4.dp), color = Dim.copy(alpha = 0.25f))
    }
}

@Composable
internal fun LoreBody(r: PlacementLore.Reading, accent: Color) {
    Text("What this is", Modifier.padding(top = 4.dp), color = accent, fontSize = 13.sp)
    val def = r.definition
    if (def != null) { Text(def.text, fontSize = 14.sp, lineHeight = 20.sp); Source(def) }
    else { Text(r.placement.appDefinition, fontSize = 14.sp, lineHeight = 20.sp); Text("Definition by the app (none of your books gives one in the mined records).", fontSize = 12.sp, color = Dim) }
    Text("What your books say", Modifier.padding(top = 10.dp), color = accent, fontSize = 13.sp)
    if (r.books.isEmpty()) Text("Your books give no passage for this.", fontSize = 14.sp, color = Soft)
    val tg = r.byTradition
    tg.forEach { (g, books) ->
        if (tg.size > 1 || g != "Tradition not stated") Text(g.uppercase(), Modifier.padding(top = 10.dp), color = Dim, fontSize = 11.sp, letterSpacing = 1.5.sp)
        books.forEach { b ->
            Text(b.book + (if (b.author.isNotBlank()) " · ${b.author}" else ""), Modifier.padding(top = 6.dp), color = accent.copy(alpha = 0.9f), fontSize = 13.sp, fontFamily = TitleFont)
            b.statements.forEach { s -> Statement(s) }
        }
    }
    if (r.disagreements.isNotEmpty()) {
        Text("Where the books disagree", Modifier.padding(top = 12.dp), color = accent, fontSize = 13.sp)
        Text("Both are shown; the app does not choose between them.", fontSize = 12.sp, color = Dim)
        r.disagreements.take(8).forEach { x ->
            Text(x.reason, Modifier.padding(top = 6.dp), fontSize = 12.sp, color = Soft)
            Row(Modifier.fillMaxWidth().padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Column(Modifier.weight(1f)) { Text(x.a.book, fontSize = 12.sp, color = accent); Statement(x.a) }
                Column(Modifier.weight(1f)) { Text(x.b.book, fontSize = 12.sp, color = accent); Statement(x.b) }
            }
        }
        if (r.disagreements.size > 8) Text("and ${r.disagreements.size - 8} more pairs of this kind.", fontSize = 12.sp, color = Dim)
    }
    if (r.magicAndElection.isNotEmpty()) {
        Text("Also in your books: magic and elections for this placement", Modifier.padding(top = 12.dp), color = accent, fontSize = 13.sp)
        r.magicAndElection.groupBy { it.book }.forEach { (book, l) -> Text(book, Modifier.padding(top = 6.dp), fontSize = 12.sp, color = accent); l.forEach { Statement(it) } }
    }
}

@Composable
private fun Statement(s: PlacementLore.Statement) {
    Text(s.label, Modifier.padding(top = 4.dp), fontSize = 11.sp, color = Dim)
    Text(s.text, fontSize = 14.sp, lineHeight = 20.sp, fontFamily = if (s.rights == "public domain") BookFont else null)
    Source(s)
}

@Composable
private fun Source(s: PlacementLore.Statement) {
    val bits = listOfNotNull(s.book, s.pageLabel, s.tradition.takeIf { it.isNotBlank() }?.let { "tradition: $it" }, if (s.rights == "public domain") "public domain, the author's words" else "restated by the reader")
    Text(bits.joinToString(" · "), fontSize = 11.sp, color = Dim)
}

/** The book readings for one lot named in the owner's chart files (Lots tab). */
@Composable
internal fun LotBooksBlock(name: String, accent: Color) {
    val ctx = LocalContext.current
    val k = remember(name) { PlacementLore.lotKey(name) }
    val r by produceState<PlacementLore.Reading?>(null, k) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching {
        val p = PlacementLore.Placement("Lots", name, "", listOf("lot:$k"), listOf("lot:$k", "technique:lots"), PlacementLore.APP_DEFINITION.getValue("lot"))
        PlacementLore.read(p, net.magnum.core.CoreDb.get(ctx).placementStatements(p.keys + p.defKeys)) }.getOrNull() } }
    var open by rememberSaveable("lotbooks|$name") { mutableStateOf(false) }
    val rr = r ?: return
    TextButton({ open = !open }, contentPadding = PaddingValues(0.dp)) { Text(if (open) "Hide your books' readings" else "What your books say of this lot →", fontSize = 13.sp) }
    if (open) { Text(TRADITION_NOT_PREDICTION, fontSize = 12.sp, color = Dim, lineHeight = 16.sp); LoreBody(rr, accent) }
}
