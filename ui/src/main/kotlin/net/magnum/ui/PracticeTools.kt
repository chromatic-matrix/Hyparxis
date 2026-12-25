package net.magnum.ui

import android.annotation.SuppressLint
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.*
import org.json.JSONObject
import java.time.Duration
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/*
 * Native versions of the features of the old Magus web pages (practice.html, cosmos.html, clock.html), with their data
 * moved over by WebImport. What the native app already did is not repeated here: the day card, hours and elections are in
 * the Cosmos, the results ledger is the practice journal, spaced repetition is Study, the Tree of Life is in the Grimoire,
 * the seals and square check are in the Grimoire's seal gallery and languages.
 */

private val DF = DateTimeFormatter.ofPattern("EEE d MMM")
private val HM = DateTimeFormatter.ofPattern("h:mm a")

// ------------------------------------------------------------------ habits, heat map and analytics (practice.html)

@Composable
fun HabitsScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val today = remember { LocalDate.now(Settings.current.zone) }
    var day by rememberSaveable { mutableStateOf(today.toString()) }
    val h = remember(tick) { Habits.all(ctx) }
    val d = LocalDate.parse(day)
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Habits", "The thirteen daily practices · streaks · analytics", accent, onBack) }
        item { Row(Modifier.sideways().padding(horizontal = 12.dp)) { listOf("Day", "90 days", "Analytics").forEachIndexed { i, l -> FilterChip(tab == i, { tab = i }, { Text(l) }, Modifier.padding(end = 6.dp)) } } }
        when (tab) {
            0 -> {
                item { Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton({ day = d.minusDays(1).toString() }) { Text("◀") }
                    Text(d.format(DateTimeFormatter.ofPattern("EEEE d MMMM")) + if (d == today) " · today" else "", Modifier.weight(1f), color = Ink, fontFamily = TitleFont, textAlign = TextAlign.Center)
                    TextButton({ if (d.isBefore(today)) day = d.plusDays(1).toString() }) { Text("▶") } } }
                item { Text("Tap once for done, twice for the minimum, again to clear.", Modifier.padding(horizontal = 16.dp), fontSize = 12.sp, color = Soft) }
                items(Habits.LIST) { (k, name) -> val v = Habits.value(h, d, k)
                    Row(Modifier.fillMaxWidth().clickable { Habits.set(ctx, d, k, when (v) { 0 -> 2; 2 -> 1; else -> 0 }); tick++ }.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(26.dp).clip(CircleShape).background(when (v) { 2 -> accent; 1 -> accent.copy(alpha = 0.45f); else -> Ink.copy(alpha = 0.08f) }),
                            contentAlignment = Alignment.Center) { Text(when (v) { 2 -> "✓"; 1 -> "½"; else -> "" }, color = Obsidian, fontSize = 14.sp) }
                        Text(name, Modifier.weight(1f).padding(start = 12.dp), color = Ink, fontSize = 14.sp)
                        val s = Habits.streak(h, k, today); if (s > 0) Text("$s d", color = accent, fontSize = 13.sp)
                    } }
                item { Text("Day score ${(Habits.score(h, d) * 100).toInt()}%", Modifier.padding(16.dp), color = Soft, fontSize = 13.sp) }
            }
            1 -> items(Habits.LIST) { (k, name) -> Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text(name, color = Ink, fontSize = 13.sp)
                Canvas(Modifier.fillMaxWidth().height(18.dp).semantics { contentDescription = "$name over 90 days" }) {
                    val w = size.width / 90f
                    for (i in 0 until 90) { val v = Habits.value(h, today.minusDays((89 - i).toLong()), k)
                        drawRoundRect(when (v) { 2 -> accent; 1 -> accent.copy(alpha = 0.45f); else -> Ink.copy(alpha = 0.07f) }, Offset(i * w + 0.5f, 2f), Size(w - 1f, size.height - 4f), CornerRadius(2f)) }
                } } }
            else -> item { HabitAnalytics(h, today, accent) }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun HabitAnalytics(h: JSONObject, today: LocalDate, accent: Color) {
    val ctx = LocalContext.current
    var range by rememberSaveable { mutableIntStateOf(30) }
    val data by produceState<Map<String, Map<String, Double>>?>(null, range) {
        value = withContext(Dispatchers.Default) {
            val eng = AstroEngine(); val days = (0 until range).map { today.minusDays(it.toLong()) }
            val phase = days.associateWith { runCatching { eng.moon(it.atTime(12, 0).atZone(Settings.current.zone)).phaseName }.getOrDefault("") }
            val prog = runCatching { JSONObject(ctx.assets.open("program_days.json").bufferedReader().use { it.readText() }) }.getOrNull()
            val workRate = if (prog == null) emptyMap() else Habits.rateBy(h, days.filter { prog.optJSONArray(it.toString())?.length() ?: 0 >= 4 }) {
                if (prog.optJSONArray(it.toString())?.optBoolean(3) == true) "Work days" else "Free days" }
            mapOf("Work vs free days" to workRate, "By weekday" to Habits.rateBy(h, days) { it.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH) },
                "By day ruler" to Habits.rateBy(h, days) { eng.dayRuler(it) },
                "By Moon phase" to Habits.rateBy(h, days) { phase[it] ?: "" },
                "By habit" to Habits.LIST.associate { (k, n) -> n to days.count { Habits.value(h, it, k) > 0 }.toDouble() / days.size })
        } }
    Column(Modifier.padding(horizontal = 16.dp)) {
        Row { listOf(7, 30, 90, 365).forEach { r -> FilterChip(range == r, { range = r }, { Text("$r d") }, Modifier.padding(end = 6.dp)) } }
        val mins = remember(range) { val m = Habits.minutes(ctx); (0 until range).sumOf { m.optInt(today.minusDays(it.toLong()).toString(), 0) } }
        val days = (0 until range).map { today.minusDays(it.toLong()) }
        Text("Overall ${(days.sumOf { Habits.score(h, it) } / range * 100).toInt()}% · $mins ritual minutes logged", color = Ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 6.dp))
        val dd = data
        if (dd == null) Text("Counting…", color = Dim)
        else dd.forEach { (title, m) -> Text(title, color = accent, fontFamily = TitleFont, fontSize = 14.sp, modifier = Modifier.padding(top = 10.dp))
            m.forEach { (k, v) -> Bar(k, v, accent) } }
        Text("Done counts 1 and the minimum ½, as on the old practice page. Days with nothing ticked count 0.", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun Bar(label: String, frac: Double, accent: Color) = Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
    Text(label, Modifier.width(130.dp), fontSize = 12.sp, color = Soft, maxLines = 1)
    Box(Modifier.weight(1f).height(12.dp).clip(CircleShape).background(Ink.copy(alpha = 0.08f))) {
        Box(Modifier.fillMaxWidth(frac.toFloat().coerceIn(0f, 1f)).fillMaxHeight().background(accent)) }
    Text(" ${(frac * 100).toInt()}%", fontSize = 12.sp, color = Ink, modifier = Modifier.width(44.dp))
}

// ------------------------------------------------------------------ mantra and affirmation counter (practice.html)

@Composable
fun CounterScreen(accent: Color, initialText: String = "", initialGoal: Int? = null, countKey: String? = null, onBack: () -> Unit) {
    val ctx = LocalContext.current; val haptic = LocalHapticFeedback.current
    var text by rememberSaveable { mutableStateOf(initialText) }
    // with a [countKey] the count is kept on the phone, so leaving the counter part way keeps it (owner, 20 Dec 2026)
    val kept = remember { net.magnum.core.Kept.Store(ctx) }
    var n by rememberSaveable { mutableIntStateOf(countKey?.let { kept.count(it) } ?: 0) }
    LaunchedEffect(n) { countKey?.let { kept.setCount(it, n) } }
    var goal by rememberSaveable { mutableStateOf((initialGoal ?: 108).toString()) }
    val g = goal.toIntOrNull() ?: 0
    Column(Modifier.fillMaxSize()) {
        TopBar("Counter", "Mantras, names and affirmations", accent, onBack)
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("What you are repeating (optional)") })
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(goal, { goal = it.filter(Char::isDigit).take(5) }, Modifier.width(120.dp), label = { Text("Goal") }, singleLine = true)
            listOf(7, 21, 72, 108).forEach { q -> TextButton({ goal = q.toString() }, contentPadding = PaddingValues(horizontal = 6.dp)) { Text("$q", maxLines = 1, softWrap = false) } } }
        Box(Modifier.fillMaxWidth().weight(1f).padding(16.dp).clip(CircleShape).background(androidx.compose.ui.graphics.Brush.radialGradient(listOf(accent.copy(alpha = 0.35f), Lapis, Obsidian)))
            .clickable { n++; haptic.performHapticFeedback(if (g > 0 && n % g == 0) HapticFeedbackType.LongPress else HapticFeedbackType.TextHandleMove) }
            .semantics { contentDescription = "Count $n. Tap to add one." }, contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text("$n", color = Ink, fontSize = 72.sp, fontFamily = TitleFont)
                if (g > 0) Text("of $g" + if (n >= g) " · rounds ${n / g}" else "", color = Soft, fontSize = 16.sp)
                if (text.isNotBlank()) Text(text, color = accent, fontSize = 16.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp))
            } }
        Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            OutlinedButton({ n = 0 }) { Text("Reset") }
            Button({ PracticeLog.log(ctx, (text.ifBlank { "Mantra" }) + " × $n", notes = "From the counter"); n = 0 }, enabled = n > 0) { Text("Log to journal") } }
    }
}

// ------------------------------------------------------------------ memory palace (cosmos.html)

@Composable
fun PalaceScreen(core: CoreDb, accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val all = remember(tick) { Palaces.all(ctx) }
    val names = remember(all) { all.keys().asSequence().toList() }
    var cur by rememberSaveable { mutableStateOf<String?>(null) }
    val name = cur?.takeIf { it in names } ?: names.firstOrNull()
    var walk by rememberSaveable { mutableIntStateOf(-1) }; var shown by rememberSaveable { mutableStateOf(false) }
    var locus by rememberSaveable { mutableStateOf("") }; var itemT by rememberSaveable { mutableStateOf("") }; var img by rememberSaveable { mutableStateOf("") }
    var newName by rememberSaveable { mutableStateOf("") }
    val loci = if (name == null) emptyList() else Palaces.loci(all, name)
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Memory palace", "The method of loci: rooms, items, images, and a walk to recall them", accent, onBack) }
        item { Row(Modifier.sideways().padding(horizontal = 12.dp)) { names.forEach { n -> FilterChip(n == name, { cur = n; walk = -1 }, { Text(n.take(22)) }, Modifier.padding(end = 6.dp)) } } }
        item { Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(newName, { newName = it }, Modifier.weight(1f), label = { Text("New palace") }, singleLine = true)
            TextButton({ if (newName.isNotBlank()) { Palaces.put(ctx, newName.trim(), emptyList()); cur = newName.trim(); newName = ""; tick++ } }) { Text("Create") } } }
        item { Folio("Templates", accent, key = "paltpl", summary = "Build a palace from the app's own tables") {
            TextButton({ Palaces.put(ctx, "Planetary week", palaceFromPlanets(ctx)); cur = "Planetary week"; tick++ }) { Text("Planetary week: seven rooms from the day themes") }
            TextButton({ Palaces.put(ctx, "Tree of Life temple", palaceFromTree(core)); cur = "Tree of Life temple"; tick++ }) { Text("Tree of Life temple: ten Sephiroth from Liber 777") } } }
        if (name != null) {
            if (walk >= 0) item { Section("Walk: $name", accent) {
                if (walk >= loci.size) { Text("Walk complete. Walk it backwards tomorrow.", color = Ink); TextButton({ walk = -1 }) { Text("Close") } }
                else { val x = loci[walk]
                    Text("${walk + 1}/${loci.size} · ${x.locus}", color = accent, fontFamily = TitleFont, fontSize = 16.sp)
                    if (x.image.isNotBlank()) Text(x.image, color = Soft, fontSize = 13.sp)
                    Text(if (shown) x.item else "…", color = Ink, fontSize = 18.sp, modifier = Modifier.padding(vertical = 10.dp))
                    Row { Button({ shown = true }) { Text("Reveal") }; Spacer(Modifier.width(10.dp)); OutlinedButton({ shown = false; walk++ }) { Text("Next") } } } } }
            else item { Row(Modifier.padding(horizontal = 12.dp)) { Button({ walk = 0; shown = false }, enabled = loci.isNotEmpty()) { Text("Walk the palace") }
                Spacer(Modifier.width(8.dp)); OutlinedButton({ Palaces.delete(ctx, name); cur = null; tick++ }) { Text("Delete palace") } } }
            loci.forEachIndexed { i, x -> item { Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)) {
                Text("${i + 1}", Modifier.width(28.dp), color = accent, fontFamily = TitleFont)
                Column(Modifier.weight(1f)) { Text(x.locus, color = Ink, fontSize = 14.sp); Text(x.item, color = Soft, fontSize = 13.sp); if (x.image.isNotBlank()) Text(x.image, color = Dim, fontSize = 12.sp) }
                TextButton({ Palaces.put(ctx, name, loci.filterIndexed { j, _ -> j != i }); tick++ }) { Text("✕") } } } }
            item { Section("Add a locus", accent) {
                OutlinedTextField(locus, { locus = it }, Modifier.fillMaxWidth(), label = { Text("Locus (place in the palace)") }, singleLine = true)
                OutlinedTextField(itemT, { itemT = it }, Modifier.fillMaxWidth(), label = { Text("Item to remember") })
                OutlinedTextField(img, { img = it }, Modifier.fillMaxWidth(), label = { Text("Image or story") })
                Button({ if (itemT.isNotBlank()) { Palaces.put(ctx, name, loci + Palaces.Locus(locus.ifBlank { "Locus ${loci.size + 1}" }, itemT, img)); locus = ""; itemT = ""; img = ""; tick++ } }) { Text("Add") } } }
        } else item { Text("No palace yet: create one or load a template.", Modifier.padding(16.dp), color = Dim) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

private fun palaceFromPlanets(ctx: android.content.Context): List<Palaces.Locus> = runCatching {
    val md = JSONObject(ctx.assets.open("magus_day.json").bufferedReader().use { it.readText() }).getJSONObject("P")
    CHALDEAN.mapNotNull { p -> md.optJSONObject(p)?.let { o -> Palaces.Locus("Room of $p (${o.optString("day")})", "${o.optString("word")} · mantra: ${o.optString("mantra")}", o.optString("theme")) } }
}.getOrDefault(emptyList())

private fun palaceFromTree(core: CoreDb): List<Palaces.Locus> = (1..10).mapNotNull { n -> runCatching {
    val cells = core.t777Row(n.toString()); fun col(word: String) = cells.firstOrNull { it[1].contains(word, true) && it[2].isNotBlank() }?.get(2) ?: ""
    val name = cells.firstOrNull { it[2].isNotBlank() }?.get(2) ?: "Sephirah $n"
    Palaces.Locus("Temple $n", listOf(col("God Name"), col("Archangel"), col("Choir")).filter { it.isNotBlank() }.joinToString(" · ").ifBlank { name }, "Liber 777, row $n")
}.getOrNull() }

// ------------------------------------------------------------------ hour finder and study timer (clock.html, cosmos.html)

@Composable
fun HourFinderScreen(accent: Color, onBack: () -> Unit) {
    var planet by rememberSaveable { mutableStateOf("Jupiter") }
    val now = remember { ZonedDateTime.now(Settings.current.zone) }
    val hours by produceState<List<PlanetaryHour>?>(null, planet) { value = withContext(Dispatchers.Default) { runCatching {
        val eng = AstroEngine(); (-1..13).flatMap { eng.planetaryHours(now.toLocalDate().plusDays(it.toLong())) }.filter { it.ruler == planet && it.end.isAfter(now) }.take(20) }.getOrDefault(emptyList()) } }
    var timerEnd by rememberSaveable { mutableStateOf<String?>(null) }
    var left by remember { mutableStateOf("") }
    LaunchedEffect(timerEnd) { val e = timerEnd?.let(ZonedDateTime::parse) ?: return@LaunchedEffect
        while (true) { val s = Duration.between(ZonedDateTime.now(e.zone), e).seconds; if (s <= 0) { left = "The hour has ended."; timerEnd = null; break }
            left = "%d:%02d left in this study block".format(s / 60, s % 60); delay(1000) } }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Find an hour", "The next hours of a planet, and a study timer to the end of this hour", accent, onBack) }
        item { Row(Modifier.sideways().padding(horizontal = 12.dp)) { CHALDEAN.forEach { p -> FilterChip(p == planet, { planet = p }, { Text(GLYPH[p] ?: p) }, Modifier.padding(end = 4.dp)) } } }
        val hs = hours
        if (hs == null) item { Text("Calculating…", Modifier.padding(16.dp), color = Dim) }
        else items(hs) { h -> Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)) {
            Text(h.start.format(DF), Modifier.width(100.dp), color = Soft, fontSize = 13.sp)
            Text("${h.start.format(HM)} – ${h.end.format(HM)}", Modifier.weight(1f), color = Ink, fontSize = 14.sp)
            Text(if (h.isDay) "day" else "night", color = Dim, fontSize = 12.sp) } }
        item { Section("Planetary-hour study timer", accent) {
            val cur = remember { runCatching { AstroEngine().currentHour(ZonedDateTime.now(Settings.current.zone)) }.getOrNull() }
            Text(cur?.let { "Now: hour of ${it.ruler}, until ${it.end.format(HM)}" } ?: "", color = Ink, fontSize = 14.sp)
            if (left.isNotBlank()) Text(left, color = accent, fontSize = 18.sp, fontFamily = TitleFont, modifier = Modifier.padding(vertical = 6.dp))
            Row { Button({ timerEnd = cur?.end?.toString(); left = "" }, enabled = cur != null && timerEnd == null) { Text("Start a block to the end of this hour") }
                Spacer(Modifier.width(8.dp)); OutlinedButton({ timerEnd = null; left = "" }) { Text("Stop") } }
            Text("The screen keeps the time; there is no alarm. Log the block in the journal when you finish.", fontSize = 12.sp, color = Dim) } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

// ------------------------------------------------------------------ timeline (cosmos.html)

@Composable
fun TimelineScreen(accent: Color, onBack: () -> Unit) {
    var days by rememberSaveable { mutableIntStateOf(30) }
    val kinds = listOf("Election", "Lunation", "Lunar month", "Ingress", "Station", "Transit", "Moon", "Void")
    var off by remember { mutableStateOf(setOf("Moon", "Void")) }
    val items by produceState<List<Timeline.Item>?>(null, days) { value = withContext(Dispatchers.Default) { Timeline.events(AstroEngine(), ZonedDateTime.now(Settings.current.zone), days) } }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Timeline", "Elections, lunations, ingresses, stations, Moon signs and void of course", accent, onBack) }
        item { Row(Modifier.sideways().padding(horizontal = 12.dp)) { listOf(14, 30, 90).forEach { d -> FilterChip(days == d, { days = d }, { Text("$d days") }, Modifier.padding(end = 6.dp)) } } }
        item { Row(Modifier.sideways().padding(horizontal = 12.dp)) { kinds.forEach { k -> FilterChip(k !in off, { off = if (k in off) off - k else off + k }, { Text(k, fontSize = 12.sp) }, Modifier.padding(end = 4.dp)) } } }
        val its = items
        if (its == null) item { Text("Calculating the coming sky…", Modifier.padding(16.dp), color = Dim) }
        else its.filter { it.kind !in off }.groupBy { it.at.toLocalDate() }.forEach { (d, list) ->
            item { Text(d.format(DateTimeFormatter.ofPattern("EEEE d MMMM")), Modifier.padding(16.dp, 12.dp, 16.dp, 2.dp), color = accent, fontFamily = TitleFont, fontSize = 14.sp) }
            items(list) { e -> Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text(e.kind.uppercase(), Modifier.width(84.dp).padding(top = 2.dp), color = accent.copy(alpha = 0.8f), fontSize = 12.sp, letterSpacing = 1.sp)
                Column(Modifier.weight(1f)) { Text((if (e.kind == "Ingress" || e.kind == "Station" || e.kind == "Transit") "" else e.at.format(HM) + "  ") + e.title, color = Ink, fontSize = 14.sp)
                    if (e.detail.isNotBlank()) Text(e.detail, color = Dim, fontSize = 12.sp, maxLines = 2) } } }
        }
        item { Text("Computed on the phone (Astronomy Engine). Ingresses and stations are found by the day from noon positions.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
    }
}

// ------------------------------------------------------------------ the seven planets (practice.html "Planets")

@Composable
fun SevenPlanetsScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val md = remember { runCatching { JSONObject(ctx.assets.open("magus_day.json").bufferedReader().use { it.readText() }).getJSONObject("P") }.getOrNull() }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("The seven planets", "Each day's theme, intent, prayer, mantra, mudra and practices", accent, onBack) }
        item { SevenRealmsStrip(DAY_RULER[LocalDate.now(Settings.current.zone).dayOfWeek] ?: "Sun", Modifier.padding(vertical = 8.dp)) }
        CHALDEAN.forEach { p -> val o = md?.optJSONObject(p) ?: return@forEach
            item { Folio("$p · ${o.optString("day")} · ${o.optString("word")}", PLANET_COLOR[p] ?: accent, key = "seven-$p", summary = o.optString("theme").take(100)) {
                Row(verticalAlignment = Alignment.CenterVertically) { if (hasMedallion(p)) Medallion(p, 64.dp) else PlanetSeal(p, 64.dp); Text(o.optString("theme"), Modifier.padding(start = 12.dp), fontSize = 14.sp, fontFamily = BookFont, color = Ink) }
                PlanetPaintings(p, Modifier.padding(vertical = 4.dp), 120.dp)   // Agrippa's images of the planet, painted (art skin)
                listOf("sephirah" to "Sephirah", "intent" to "Statement of intent", "prayer" to "Prayer", "mantra" to "Mantra", "mudra" to "Mudra", "body" to "Body",
                    "hours_plan" to "Hours", "language" to "Language", "music" to "Music", "shadow" to "Shadow work", "journal" to "Journal prompt")
                    .forEach { (k, l) -> o.optString(k).takeIf { it.isNotBlank() && !it.startsWith("[") }?.let { KV(l, it) } }
                listOf("affirmations" to "Affirmations", "autosuggestion" to "Autosuggestions", "work" to "Work practices").forEach { (k, l) ->
                    o.optJSONArray(k)?.let { a -> if (a.length() > 0) KV(l, (0 until a.length()).joinToString("\n") { "• " + a.optString(it) }) } }
            } } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

// ------------------------------------------------------------------ moving the old pages' data (WebImport)

/** Reads the old pages' storage through a one-off, invisible WebView on the same origin, then merges it (copy-first). */
object WebStorageImporter {
    @SuppressLint("SetJavaScriptEnabled", "JavascriptInterface")
    fun run(act: android.app.Activity, onDone: (String) -> Unit = {}) {
        val web = WebView(act)
        web.settings.javaScriptEnabled = true
        web.addJavascriptInterface(object { @JavascriptInterface fun done(json: String) {
            Thread { val msg = try { val r = WebImport.apply(act.applicationContext, JSONObject(json))
                    "Moved: ${r.habitsDays} habit days, ${r.minutesDays} minute days, ${r.palaces} palaces, ${r.ledger} ledger entries" } catch (e: Exception) { "Could not read the old pages' data: ${e.message}" }
                act.runOnUiThread { runCatching { web.destroy() }; onDone(msg) } }.start() } }, "MagusExport")
        web.loadUrl("file:///android_asset/ls_export.html")
    }
}

@Composable
fun WebImportScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var msg by remember { mutableStateOf(WebImport.summary(ctx)) }
    var paste by rememberSaveable { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Data from the old pages", "Habits, minutes, memory palaces and the results ledger", accent, onBack) }
        item { Section("On this phone", accent) {
            Text(if (msg.isBlank()) "Not moved yet." else "Last move: $msg", color = Ink, fontSize = 14.sp)
            Button({ (ctx as? android.app.Activity)?.let { a -> msg = "Reading…"; WebStorageImporter.run(a) { msg = it } } }) { Text("Move the data again") }
            Text("Copy-first: the old pages keep their copy, nothing already in the app is overwritten, and a raw backup is kept in the app's private files.", fontSize = 12.sp, color = Dim) } }
        item { Section("From the separate Magus app", accent) {
            Text("The old stand-alone Magus app keeps its own storage, which this app cannot read. In it, use each page's Export box (Copy), then paste here.", fontSize = 13.sp, color = Soft)
            OutlinedTextField(paste, { paste = it }, Modifier.fillMaxWidth().heightIn(min = 120.dp), label = { Text("Paste the exported JSON") })
            Button({ msg = runCatching { val o = JSONObject(paste.trim()); val raw = JSONObject()
                    o.keys().forEach { k -> val v = o.get(k); val key = when { k.startsWith("mp.") || k.startsWith("cosmos.") -> k; k == "palaces" -> "cosmos.palaces"; else -> "mp.$k" }
                        raw.put(key, if (v is String) v else v.toString()) }
                    val r = WebImport.apply(ctx, raw); "Moved: ${r.habitsDays} habit days, ${r.minutesDays} minute days, ${r.palaces} palaces, ${r.ledger} ledger entries" }
                .getOrElse { "That is not JSON the app can read: ${it.message}" } }, enabled = paste.isNotBlank()) { Text("Import") } } }
    }
}
