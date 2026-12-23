@file:OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
package net.magnum.suite

import net.magnum.ui.FilterChip
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.Casting
import net.magnum.core.CoreDb
import net.magnum.core.EarthGeomancy
import net.magnum.core.Geomancy
import net.magnum.core.LedgerEntry
import net.magnum.core.MinedLibrary
import net.magnum.core.RiteFlags
import net.magnum.core.UserDb
import net.magnum.ui.*

/**
 * The geomancy workbench after Greer, Earth Divination, Earth Magic (record DIV-0011; data assets/geomancy_earth.json from
 * tools/gen_geomancy_earth.py, reader core/EarthGeomancy.kt). It sits beside the Oracle's geomancy (Greer's Art and Practice of Geomancy,
 * arcana GeomancyScreen) and uses the same chart arithmetic. Tabs: cast, reading, talisman checker, sigils (listed, never drawn),
 * meditation and scrying course.
 */
private val GEO_TABS = listOf("Cast", "Reading", "Talisman", "Sigils", "Course", "About")

/** The chart on the table, kept while the owner moves between tabs and tools. */
private object EarthGeoSession {
    var question by mutableStateOf("")
    var quesited by mutableIntStateOf(2)
    var mothers by mutableStateOf(List(4) { listOf(1, 1, 1, 1) })
    var counts by mutableStateOf("")
    var struck by mutableStateOf(listOf<Int>())
    var chart by mutableStateOf<Geomancy.Chart?>(null)
    var how by mutableStateOf("")
    var saved by mutableStateOf(false)
}

@Composable
fun GeomancyScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val data = remember { runCatching { EarthGeomancy.parse(ctx.assets.open("geomancy_earth.json").bufferedReader().use { it.readText() }) }.getOrNull() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Geomancy workbench", "Greer, Earth Divination, Earth Magic", Gold, back)
        if (data == null) { Text("The geomancy data is not in this build (assets/geomancy_earth.json, made from the mined record DIV-0011).", Modifier.padding(16.dp), color = Dim); return@Column }
        ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = Color.Transparent) {
            GEO_TABS.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } }
        Box(Modifier.weight(1f)) {
            when (tab) {
                0 -> GeoCastTab(data) { tab = 1 }
                1 -> GeoReadingTab(data)
                2 -> GeoTalismanTab(data) { tab = 0 }
                3 -> GeoSigilsTab(data)
                4 -> GeoCourseTab(data)
                else -> GeoAboutTab(data)
            }
        }
    }
}

/** A figure drawn as its points: four rows, one point or two. */
@Composable
fun GeoFigure(f: List<Int>, size: Dp = 34.dp, color: Color = Gold) {
    Canvas(Modifier.size(size * 0.7f, size).semantics { contentDescription = EarthGeomancy.nameOf(f) }) {
        val r = this.size.width * 0.1f; val rowH = this.size.height / 4f
        f.forEachIndexed { i, v -> val y = rowH * (i + 0.5f)
            if (v == 1) drawCircle(color, r, Offset(this.size.width / 2, y))
            else { drawCircle(color, r, Offset(this.size.width * 0.28f, y)); drawCircle(color, r, Offset(this.size.width * 0.72f, y)) } }
    }
}

@Composable
private fun FigCell(label: String, f: List<Int>, modifier: Modifier = Modifier, hi: Boolean = false) {
    Column(modifier.padding(2.dp).border(1.dp, if (hi) Gold else Dim.copy(alpha = .4f), RoundedCornerShape(6.dp)).padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        GeoFigure(f, 30.dp); Text(EarthGeomancy.nameOf(f), fontSize = 10.sp, lineHeight = 11.sp, maxLines = 2); Text(label, fontSize = 9.sp, color = Dim) }
}

@Composable
private fun ShieldChart(c: Geomancy.Chart) {
    Text("Shield chart (read right to left)", fontSize = 12.sp, color = Dim)
    Row(Modifier.fillMaxWidth()) {
        (3 downTo 0).forEach { FigCell("D${it + 1}", c.daughters[it], Modifier.weight(1f)) }
        (3 downTo 0).forEach { FigCell("M${it + 1}", c.mothers[it], Modifier.weight(1f)) } }
    Row(Modifier.fillMaxWidth()) { (3 downTo 0).forEach { FigCell("Niece ${it + 1}", c.nieces[it], Modifier.weight(1f)) } }
    Row(Modifier.fillMaxWidth().padding(horizontal = 40.dp)) { FigCell("Left Witness", c.leftWitness, Modifier.weight(1f)); FigCell("Right Witness", c.rightWitness, Modifier.weight(1f)) }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
        FigCell("Judge", c.judge, Modifier.width(90.dp), hi = true); FigCell("Reconciler", c.reconciler, Modifier.width(90.dp)) }
}

@Composable
private fun HouseChart(c: Geomancy.Chart, q: Int) {
    Text("House chart (houses 1-12 hold Mothers, Daughters and Nieces in order; the layout is the app's, the book's blank form is on PDF p. 233)", fontSize = 12.sp, color = Dim)
    (0 until 3).forEach { r -> Row(Modifier.fillMaxWidth()) { (0 until 4).forEach { k -> val h = r * 4 + k + 1
        FigCell("House $h", c.houses[h - 1], Modifier.weight(1f), hi = h == 1 || h == q) } } }
}

@Composable
private fun GeoCastTab(d: EarthGeomancy.Data, toReading: () -> Unit) {
    val s = EarthGeoSession; val pool = rememberPool(); val ctx = LocalContext.current
    fun cast(c: Geomancy.Chart, how: String) { s.chart = c; s.how = how; s.saved = false; s.mothers = c.mothers }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { Section("Question") {
            OutlinedTextField(s.question, { s.question = it; s.saved = false }, Modifier.fillMaxWidth(), label = { Text("One clearly phrased question (PDF p. 71)") })
            Text("House of the matter asked about: ${s.quesited}", fontSize = 13.sp)
            LazyRow { items((2..12).toList()) { h -> FilterChip(s.quesited == h, { s.quesited = h }, { Text("$h") }, Modifier.padding(2.dp)) } }
            d.houses.getOrNull(s.quesited - 1)?.let { h -> Text("Greer (PDF p. ${h.greerPage}): ${h.greer}", fontSize = 12.sp); if (h.pietro.isNotBlank()) Text("Pietro de Abano's questions (PDF p. ${h.pietroPage}): ${h.pietro}", fontSize = 12.sp, color = Dim) }
        } }
        item { Section("The four Mothers") {
            Text("Tap a row of points to change it: one point or two. Lines run Fire (head), Air, Water, Earth.", fontSize = 12.sp, color = Dim)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                (0 until 4).forEach { m -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Mother ${m + 1}", fontSize = 12.sp)
                    (0 until 4).forEach { k -> val v = s.mothers[m][k]
                        Text(if (v == 1) "●" else "●   ●", Modifier.clickable { s.mothers = s.mothers.mapIndexed { i, f -> if (i == m) f.mapIndexed { j, x -> if (j == k) 3 - x else x } else f }; s.chart = null }
                            .padding(vertical = 6.dp, horizontal = 10.dp), color = Gold, fontSize = 16.sp) }
                    Text(EarthGeomancy.nameOf(s.mothers[m]), fontSize = 11.sp, color = Dim) } } }
            Row { TextButton({ cast(EarthGeomancy.fromMothers(s.mothers), "Mothers set by hand") }) { Text("Cast from these Mothers") }
                TextButton({ pool.stir(System.nanoTime()); val l = Casting.strikeLines(pool); s.struck = l; cast(Geomancy.cast(l), "lines struck by the app: ${l.joinToString(" ")}") }) { Text("Strike the lines for me") } }
        } }
        item { Section("Or count your own marks") {
            Text("Sixteen counts of marks made without counting, four lines to a Mother; odd gives one point, even two (PDF pp. 13-14, 76).", fontSize = 12.sp, color = Dim)
            OutlinedTextField(s.counts, { s.counts = it }, Modifier.fillMaxWidth(), label = { Text("e.g. 13 10 17 15 22 9 14 13 17 11 14 18 12 16 10 19") })
            val parsed = EarthGeomancy.parseCounts(s.counts)
            TextButton({ parsed?.let { cast(Geomancy.cast(it), "your counts: ${it.joinToString(" ")}") } }, enabled = parsed != null) { Text(if (parsed == null) "Sixteen numbers needed" else "Cast from the counts") }
            Text("Or mark the sand: one quick stroke per line.", fontSize = 12.sp, color = Dim)
            net.magnum.arcana.SandTray(pool, s.struck) { l -> s.struck = l; if (l.size == 16) cast(Geomancy.cast(l), "strokes on the tray: ${l.joinToString(" ")}") }
            TextButton({ s.struck = emptyList() }) { Text("Smooth the tray") }
        } }
        s.chart?.let { c ->
            item { Section("The chart") {
                Text("Cast from ${s.how}.", fontSize = 12.sp, color = Dim)
                if (!EarthGeomancy.judgeValid(c)) Text("The Judge has an odd number of points: an addition error (${d.page("Judge validity")}).", color = Warn)
                ShieldChart(c); Spacer(Modifier.height(8.dp)); HouseChart(c, s.quesited)
                Row { TextButton(toReading) { Text("Read the chart →") }
                    if (!s.saved) TextButton({ val n = EarthGeomancy::nameOf
                        UserDb(ctx).add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Geomancy", "Judge ${n(c.judge)} (Earth Divination workbench)", s.question, "",
                            "House of the matter ${s.quesited}. Houses: " + c.houses.mapIndexed { i, f -> "${i + 1} ${n(f)}" }.joinToString(", ") +
                                "; Witnesses ${n(c.rightWitness)} / ${n(c.leftWitness)}; Reconciler ${n(c.reconciler)}; cast from ${s.how}", ""))
                        s.saved = true }) { Text("Save to journal") } else Text("Saved", Modifier.padding(12.dp), color = Gold) }
            } }
        }
    }
}

@Composable
private fun RuleLine(l: EarthGeomancy.Line) {
    Column(Modifier.padding(vertical = 4.dp)) {
        Text(l.text, fontSize = 14.sp, color = when (l.tone) { '!' -> Warn; '-' -> Warn.copy(alpha = .85f); else -> Ink })
        Text("${l.rule}${if (l.page.isNotBlank()) " · PDF p. ${l.page}" else ""}", fontSize = 11.sp, color = Dim)
    }
}

@Composable
private fun GeoReadingTab(d: EarthGeomancy.Data) {
    val s = EarthGeoSession; val c = s.chart
    if (c == null) { Text("Cast a chart first (the Cast tab).", Modifier.padding(16.dp), color = Dim); return }
    val lines = remember(c, s.quesited) { EarthGeomancy.read(c, s.quesited, d) }
    var special by rememberSaveable { mutableStateOf("") }
    var event by rememberSaveable { mutableIntStateOf(0) }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { Text("Question: ${s.question.ifBlank { "(none written)" }} · house of the matter ${s.quesited}", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), fontSize = 13.sp) }
        lines.groupBy { it.section }.forEach { (sec, ls) -> item { Section(sec) { ls.forEach { RuleLine(it) } } } }
        item { Section("Particular questions") {
            Text("The book's rules for particular questions read only certain houses. Pick one that fits your question.", fontSize = 12.sp, color = Dim)
            val kinds = listOf("lost" to "Lost object", "news" to "News or rumour", "dream" to "A dream", "weather" to "Weather and crops", "treasure" to "Buried treasure", "travel" to "Travel dangers")
            FlowRow { kinds.forEach { (k, t) -> FilterChip(special == k, { special = if (special == k) "" else k }, { Text(t) }, Modifier.padding(2.dp)) } }
            if (special.isNotBlank()) EarthGeomancy.special(special, c, d).forEach { RuleLine(it) }
            Text("When will it happen? House of the event:", fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp))
            LazyRow { items((1..12).toList()) { h -> FilterChip(event == h, { event = if (event == h) 0 else h }, { Text("$h") }, Modifier.padding(2.dp)) } }
            if (event > 0) EarthGeomancy.timing(c, event, d).forEach { RuleLine(it) }
        } }
        item { Text(d.derivedNote, Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
    }
}

/**
 * The talisman checker. The owner asked for care here: some figures can work badly in some talismans. It reports what the sources say,
 * warnings first; it never calls a figure safe, and it marks where the sources differ.
 */
@Composable
private fun GeoTalismanTab(d: EarthGeomancy.Data, toCast: () -> Unit) {
    val ctx = LocalContext.current
    var fig by rememberSaveable { mutableStateOf("Fortuna Major") }
    var house by rememberSaveable { mutableIntStateOf(0) }
    var purpose by rememberSaveable { mutableStateOf("") }
    var situation by rememberSaveable { mutableStateOf("") }
    var searched by remember { mutableStateOf<List<MinedLibrary.Item>?>(null) }
    var searching by remember { mutableStateOf(false) }
    val showFlagged = remember { RiteFlags.showFlagged(ctx) }
    val f = d.byName[fig] ?: return
    val others = d.others[fig].orEmpty()
    LaunchedEffect(fig) { searched = null; searching = false }
    // the warnings any source gives, gathered first
    val warnings = buildList {
        if (f.evil || f.cls.startsWith("M")) add("Greer's wording, as the record's reader classes it: ${f.bookWords} (class ${f.cls}, derived; PDF p. ${f.pages}).")
        if (f.unfav.isNotEmpty()) add("Greer, the figure table: ${f.houseUnfavText} (PDF p. ${f.pages}).")
        if (house > 0 && house in f.unfav) add("The house of your purpose is house $house, one where Greer lists ${f.name} as unfavourable (a divination rule, not stated as a talisman rule).")
        others.filter { it.polarity == "U" || it.polarity == "M" || it.talisman && it.value.contains("omitted") }.forEach { add("${it.author}, ${it.work}: ${it.key}: ${it.value} (p. ${it.page}).") }
        f.recordSafety.forEach { add("The record: $it") }
    }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { Section("Purpose and figure") {
            OutlinedTextField(purpose, { purpose = it }, Modifier.fillMaxWidth(), label = { Text("Your purpose, in one clear sentence") })
            Text("The area of life it touches (Greer's houses, PDF pp. 94-95):", fontSize = 12.sp, color = Dim)
            LazyRow { items((1..12).toList()) { h -> FilterChip(house == h, { house = if (house == h) 0 else h }, { Text("$h") }, Modifier.padding(2.dp)) } }
            if (house > 0) Text("House $house: ${d.houses[house - 1].greer}", fontSize = 12.sp)
            Text("Figure", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
            FlowRow { d.figs.forEach { x -> FilterChip(fig == x.name, { fig = x.name }, { Text(x.name, fontSize = 12.sp) }, Modifier.padding(2.dp),
                leadingIcon = { GeoFigure(x.rows, 18.dp) }) } }
            Text("The book's own advice for choosing: ${d.sigilChoice.firstOrNull() ?: ""} (PDF p. ${d.sigilChoicePages})", fontSize = 12.sp, color = Dim)
        } }
        if (warnings.isNotEmpty()) item { Section("What the sources warn about ${f.name}", accent = Warn) {
            warnings.forEach { Text("• $it", fontSize = 14.sp, modifier = Modifier.padding(vertical = 3.dp)) } } }
        item { Section(f.name) {
            Row(verticalAlignment = Alignment.CenterVertically) { GeoFigure(f.rows, 54.dp); Spacer(Modifier.width(12.dp))
                Column { Text("${f.english} · ${f.keyword}", fontSize = 15.sp); Text("${f.planet} · ${f.sign} · outer ${f.outer}, inner ${f.inner} · ${f.quality}", fontSize = 13.sp, color = Dim) } }
            KV("Meaning", f.meaning); KV("Book's words", f.bookWords)
            KV("Class", "${f.cls}: derived by the record's reader from the book's wording. The book prints no favourable/unfavourable list.")
            KV("Houses", listOf(f.houseFavText, f.houseUnfavText, f.houseStrText).filter { it.isNotBlank() }.joinToString("; "))
            if (house > 0) KV("Your house", when (house) { in f.unfav -> "unfavourable in house $house"; in f.fav -> "favourable in house $house"; else -> "no relation listed for house $house" } +
                (if (house in f.str) "; strengthened there" else "") + " (divination, not a talisman rule)")
            KV("Colours", "traditional ${f.colors["traditional"] ?: ""}; King scale ${f.colors["GD_King"] ?: ""} (either may colour the talisman border)")
            Text("Commentary (restated): ${f.commentary}", fontSize = 13.sp, color = Soft, modifier = Modifier.padding(top = 4.dp))
            Text("PDF p. ${f.pages}", fontSize = 11.sp, color = Dim)
        } }
        item { Section("The sources side by side") {
            f.compare.forEach { r ->
                Text(r.field + if (r.differs) "  ·  the sources differ" else "", color = if (r.differs) Warn else Gold, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                r.values.forEach { v -> Text("${v.who}: ${v.value}${if (v.polarity.isNotBlank()) " [${v.polarity}]" else ""} (${v.key}; p. ${v.page})", fontSize = 12.sp) } }
            if (f.recordDisagreements.isNotEmpty()) { Text("Disagreements the record notes", color = Warn, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                f.recordDisagreements.forEach { Text("• $it", fontSize = 12.sp) } }
            Text("Letters in brackets: the app's reading of each source's wording (F favourable, U unfavourable, M mixed, N neutral), used only to show where they differ.", fontSize = 11.sp, color = Dim)
        } }
        if (others.isNotEmpty()) item { Section("Other books on ${f.name}") {
            others.sortedByDescending { it.talisman }.groupBy { "${it.author}, ${it.work}" }.forEach { (w, rs) ->
                Text(w, color = Gold, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                rs.forEach { o -> Text("${if (o.talisman) "Talismans · " else ""}${o.key}: ${o.value} (p. ${o.page})", fontSize = 12.sp) } } } }
        item { Section("Making it, by the book") {
            d.elements.firstOrNull { it.element == f.outer }?.let { e ->
                KV("Element", "${e.element} (the figure's outer element)"); KV("Name of God", "${e.godName} (${e.pronunciation})"); KV("Faces", e.direction)
                KV("Colour seen", e.colour); KV("Disposal", e.disposal); Text("PDF p. ${e.pages}", fontSize = 11.sp, color = Dim) }
            d.rites.forEach { r -> if (r.cautions.isNotEmpty()) { Text(r.name, color = Gold, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                r.cautions.forEach { Text("• $it", fontSize = 12.sp, color = Warn) }; Text("PDF p. ${r.pages}", fontSize = 11.sp, color = Dim) } }
            d.rites.firstOrNull { it.name.startsWith("Making") }?.let { r -> Text("Making (PDF p. ${r.pages})", color = Gold, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                r.steps.forEachIndexed { i, st -> Text("${i + 1}. $st", fontSize = 12.sp) } }
        } }
        item { Section("The book's check") {
            Text("Greer: cast a chart asking what the results will be if you use this sigil, with the situation to be changed as the house of the quesited (PDF p. ${d.sigilChoicePages}).", fontSize = 13.sp)
            TextButton({ EarthGeoSession.question = "What will be the results if I use the sigil of ${f.name}" + (if (purpose.isNotBlank()) " for: $purpose" else "") + "?"
                if (house in 2..12) EarthGeoSession.quesited = house; EarthGeoSession.chart = null; toCast() }) { Text("Set up that chart →") }
            Text("The book's advanced way: the figure of the situation plus the figure to add gives the outcome wanted. Figure of the situation:", fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
            FlowRow { d.figs.forEach { x -> FilterChip(situation == x.name, { situation = x.name }, { Text(x.name, fontSize = 11.sp) }, Modifier.padding(1.dp)) } }
            d.byName[situation]?.let { sx -> val add = EarthGeomancy.figureToAdd(sx.rows, f.rows)
                Text("${sx.name} + ${EarthGeomancy.nameOf(add)} = ${f.name}. The figure to work with is ${EarthGeomancy.nameOf(add)}; read its warnings too.", fontSize = 14.sp, color = Gold) }
        } }
        item { Section("Everything your books say about ${f.name}") {
            val core = remember { CoreDb.get(ctx) }
            LaunchedEffect(fig, searching) { if (searching) searched = withContext(Dispatchers.IO) { MinedLibrary.byEntity(core, f.name, 120, showFlagged).filter { it.archiveId != "ARCHIVE-BOOK-DIV-0011" } } }
            if (!searching) TextButton({ searching = true }) { Text("Search the mined books") }
            else when (val hits = searched) {
                null -> Text("Searching...", fontSize = 12.sp, color = Dim)
                else -> { if (hits.isEmpty()) Text("Nothing found under this name.", fontSize = 12.sp, color = Dim)
                    hits.forEach { h -> Text("${h.work}: ${h.name}: ${h.text.take(240)} ${MinedLibrary.pageLabel(h.page)}${if (h.flagged) " · ${RiteFlags.BADGE}" else ""}", fontSize = 12.sp, modifier = Modifier.padding(vertical = 2.dp)) } } }
        } }
        item { Text("The checker never calls a figure safe. It reports what the sources say, warnings first, and where they disagree.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
    }
}

@Composable
private fun GeoSigilsTab(d: EarthGeomancy.Data) {
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { Text("The record describes the geomantic sigils in words only, and the words are approximate. The app does not draw them: open your copy at the page.", Modifier.padding(16.dp), fontSize = 13.sp, color = Warn) }
        d.sigils.groupBy { it.figure }.forEach { (fig, ss) -> item { Section(fig) {
            d.byName[fig]?.let { Row(verticalAlignment = Alignment.CenterVertically) { GeoFigure(it.rows, 28.dp); Text("  outer element ${it.outer}: the ${it.outer} sigil ritual", fontSize = 12.sp, color = Dim) } }
            ss.forEach { s -> Text("Form ${s.form} (${s.diagram}, PDF p. ${s.page}): ${s.description}", fontSize = 13.sp, modifier = Modifier.padding(vertical = 3.dp)) } } } }
        item { Section("Sigils of the Planetary Spirits") {
            d.spiritSigils.forEach { s -> Text("${s[0]} (${s[1]}), PDF p. ${s[3]}: ${s[2]}", fontSize = 13.sp, modifier = Modifier.padding(vertical = 3.dp)) } } }
    }
}

/** The book's meditation and scrying course (PDF pp. 164-176): sixteen sessions in chapter-2 order, each logged to the journal. */
@Composable
private fun GeoCourseTab(d: EarthGeomancy.Data) {
    val ctx = LocalContext.current; val udb = remember { UserDb(ctx) }
    var done by remember { mutableStateOf(emptySet<String>()) }
    var note by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(Unit) { done = withContext(Dispatchers.IO) { udb.list().filter { it.kind == "Geomantic meditation" }.map { it.title }.toSet() } }
    val scry = d.safety.filter { it.contains("scrying", true) }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { Section("Timing") { d.courseTiming.forEach { (r, p) -> Text("• $r (PDF p. $p)", fontSize = 13.sp) } } }
        item { Section("Fourfold breath pacer") { BreathPacer(listOf("Breathe in" to 4, "Hold" to 4, "Breathe out" to 4, "Hold empty" to 4), "Counts of four, as the book gives them (PDF pp. 167-168); one second a count is the app's pace.") } }
        item { Section("Sixteen meditations") {
            OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("Images and ideas from the session (saved with it)") })
            d.figs.forEach { f -> Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                GeoFigure(f.rows, 24.dp); Text("  ${f.n}. ${f.name}", Modifier.weight(1f), fontSize = 14.sp)
                val t = "Meditation on ${f.name}"
                if (t in done) Text("done", color = Gold, fontSize = 12.sp)
                else TextButton({ udb.add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Geomantic meditation", t, "", "", note, "")); done = done + t; note = "" }) { Text("Log session") } } }
            Text("Each session goes to your journal (Ledger) as a geomantic meditation.", fontSize = 11.sp, color = Dim)
        } }
        if (scry.isNotEmpty()) item { Section("Before scrying", accent = Warn) { scry.forEach { Text("• $it", fontSize = 13.sp) } } }
        d.practices.forEach { p -> item { Section(p.name) {
            p.steps.forEachIndexed { i, st -> Text("${i + 1}. $st", fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp)) }
            Text("${if (p.duration.isNotBlank()) p.duration + " · " else ""}PDF p. ${p.page}", fontSize = 11.sp, color = Dim) } } }
    }
}

@Composable
private fun GeoAboutTab(d: EarthGeomancy.Data) {
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { Section("Source") { Text("${d.author}, ${d.title}.", fontSize = 14.sp); Text(d.rights, fontSize = 12.sp, color = Dim); Text(d.pageNote, fontSize = 12.sp, color = Dim)
            Text("The Oracle's geomancy (Greer's other book, The Art and Practice of Geomancy) stays where it is; this workbench keeps the two books apart.", fontSize = 12.sp, color = Dim) } }
        item { Section("Cautions the record gives") { d.safety.forEach { Text("• $it", fontSize = 13.sp) } } }
        item { Section("Disagreements") { d.disagreements.forEach { Text("• $it", fontSize = 13.sp) } } }
        item { Section("Open questions") { d.openQuestions.forEach { Text("• $it", fontSize = 13.sp) } } }
        item { Section("The rules") { d.rules.forEach { r -> Text(r.name, color = Gold, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp)); Text(r.procedure, fontSize = 12.sp)
            if (r.example.isNotBlank()) Text("Example: ${r.example}", fontSize = 12.sp, color = Soft); Text("PDF p. ${r.page}", fontSize = 11.sp, color = Dim) } } }
    }
}
