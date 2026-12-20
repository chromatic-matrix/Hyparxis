package net.magnum.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.LongOperation
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object WordsState { val open = mutableStateOf(false) }
object SolomonState { val open = mutableStateOf(false) }
object OperationState { val open = mutableStateOf(false) }

private val WbWarn = Color(0xFFE0A070); private val WbGood = Color(0xFF9FD8A0)
private fun asset(ctx: android.content.Context, name: String, key: String): List<JSONObject> = runCatching {
    val a = JSONObject(ctx.assets.open(name).bufferedReader().use { it.readText() }).getJSONArray(key); List(a.length()) { a.getJSONObject(it) } }.getOrDefault(emptyList())

/** Words of power from the papyri records: search a word, see every rite that uses it, its purpose and page. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordsOfPowerScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val all by produceState(emptyList<JSONObject>()) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { asset(ctx, "words_of_power.json", "words") } }
    var q by rememberSaveable { mutableStateOf("") }
    val hits = remember(q, all) { val n = q.trim().lowercase(); if (n.length < 2) emptyList() else all.filter { it.optString("w").lowercase().contains(n) || it.optString("u").lowercase().contains(n) || it.optString("r").lowercase().contains(n) }.take(120) }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Words of power", "Voces magicae of the papyri · ${all.size} entries", accent, onBack) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp).semantics { contentDescription = "Search words of power" }, label = { Text("A word, a god's name, or a purpose") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
        if (q.trim().length < 2) item { Column(Modifier.padding(horizontal = 14.dp)) {
            Text("Type at least two letters. Try a formula or a purpose:", fontSize = 13.sp, color = Dim)
            FlowRow { listOf("IAŌ", "ABRASAX", "ABLANATHANALBA", "SABAŌTH", "dream", "headache", "protection", "love").forEach { s -> AssistChip({ q = s }, { Text(s) }, Modifier.padding(2.dp)) } }
            Text("Words are given exactly as the edition prints them (Greek, Coptic or transliterated). The same word under several rites shows how widely a formula travelled; it does not make the rites one rite.", fontSize = 12.sp, color = Dim, lineHeight = 16.sp) } }
        else if (hits.isEmpty()) item { Text("Nothing recorded under that. Greek entries need Greek letters; transliterated ones are in capitals with long marks (Ō, Ē).", Modifier.padding(14.dp), color = Dim) }
        items(hits) { h -> Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 7.dp)) {
            Text(h.optString("w"), fontSize = 16.sp, color = accent)
            Text(h.optString("r"), fontSize = 13.sp)
            if (h.optString("u").isNotBlank()) Text(h.optString("u"), fontSize = 12.sp, color = Dim)
            Text(h.optString("b") + " · " + h.optString("p") + if (h.optBoolean("e")) " · harmful or compelling rite: recorded with cautions" else "", fontSize = 12.sp, color = if (h.optBoolean("e")) WbWarn else Dim) } }
        if (hits.size == 120) item { Text("Showing the first 120; type more to narrow.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** The spirits of the Testament of Solomon tradition: what each does, the star it is under, and what thwarts it. Search by complaint. */
@Composable
fun SolomonSpiritsScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val all = remember { asset(ctx, "solomon_spirits.json", "spirits") }
    var q by rememberSaveable { mutableStateOf("") }
    val hits = remember(q) { val n = q.trim().lowercase(); if (n.isEmpty()) all else all.filter { s -> listOf("n", "o", "s", "t").any { s.optString(it).lowercase().contains(n) } } }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Solomon's spirits", "What afflicts, under which star, and what thwarts it", accent, onBack) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp).semantics { contentDescription = "Search Solomon's spirits" }, label = { Text("A complaint, a spirit, an angel or a sign") }, singleLine = true) }
        item { Text("${hits.size} of ${all.size}. Try: fever, sleep, child, quarrel, Michael, Raphael.", Modifier.padding(horizontal = 14.dp), fontSize = 12.sp, color = Dim) }
        items(hits) { s -> Section(s.optString("n"), accent) {
            KV("Does", s.optString("o"))
            if (s.optString("s").isNotBlank()) KV("Star or sign", s.optString("s"))
            Text("Thwarted by: " + s.optString("t").ifBlank { "not stated" }, fontSize = 14.sp, color = if (s.optString("t").let { it.isBlank() || it.startsWith("not stated") }) Dim else WbGood)
            if (s.optString("l").isNotBlank()) KV("Solomon's sentence", s.optString("l"))
            Text("p. ${s.optString("p")}", fontSize = 12.sp, color = Dim) } }
        item { Text("From Claude Lecouteux, King Solomon the Magus (2022), in paraphrase with page numbers; he reports the Testament of Solomon and its kin. A tradition's account of spirits and remedies: for illness, see a physician as well.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim, lineHeight = 16.sp) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** Long operations: start a work of many days from a template or your own length, mark each day kept, see the phase and what was missed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OperationPlannerScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current; val sp = remember { ctx.getSharedPreferences("long_operations", android.content.Context.MODE_PRIVATE) }
    fun load() = sp.all.values.mapNotNull { (it as? String)?.let(LongOperation::decode) }.sortedBy { it.start }
    var runs by remember { mutableStateOf(load()) }
    fun save(r: LongOperation.Run) { sp.edit().putString(r.id, LongOperation.encode(r)).apply(); runs = load() }
    val today = remember { LocalDate.now() }; val F = remember { DateTimeFormatter.ofPattern("EEE d MMM yyyy") }
    var adding by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Long operations", "Works of many days: count, phase, days kept", accent, onBack) }
        if (runs.isEmpty() && !adding) item { Text("Nothing under way. Begin a novena, a nine-day preparation, a lunar month, the six moons of Abramelin, or a work of your own length.", Modifier.padding(14.dp), color = Dim) }
        items(runs, key = { it.id }) { r -> val t = LongOperation.template(r); val s = LongOperation.status(r, today)
            Section(r.title, accent, Modifier.semantics { contentDescription = "Operation ${r.title}" }) {
                Text(s.state.replaceFirstChar { it.uppercase() }, fontSize = 16.sp, color = accent)
                LinearProgressIndicator({ (s.day.coerceIn(0, s.total)).toFloat() / s.total }, Modifier.fillMaxWidth().padding(vertical = 6.dp), color = accent)
                if (s.day in 1..s.total) KV("Phase", "${s.phase} · day ${s.phaseDay} of ${s.phaseDays}")
                s.mark?.let { KV("Today", it) }; s.nextMark?.let { (d, m) -> KV("Day $d", "$m (${r.start.plusDays(d - 1L).format(F)})") }
                KV("Runs", "${r.start.format(F)} to ${s.ends.format(F)}")
                KV("Days kept", "${s.keptCount} of ${s.total}" + if (s.missed.isNotEmpty()) " · not marked: " + s.missed.take(12).joinToString(", ") + if (s.missed.size > 12) "…" else "" else "")
                if (s.day in 1..s.total) Button({ save(LongOperation.toggle(r, s.day)) }, Modifier.padding(top = 6.dp)) { Text(if (s.day in r.kept) "Today is marked kept (undo)" else "Mark today kept") }
                if (s.broken != null && s.day in 1..s.total) OutlinedButton({ save(LongOperation.restart(r, today)) }, Modifier.padding(top = 4.dp)) { Text("Begin again from day 1 today") }
                if (s.missed.isNotEmpty() && s.day in 1..s.total) FlowRow { s.missed.takeLast(5).forEach { d -> AssistChip({ save(LongOperation.toggle(r, d)) }, { Text("Mark day $d") }, Modifier.padding(2.dp)) } }
                if (t.note.isNotBlank()) Text(t.note, fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
                if (t.missedRule.isNotBlank()) Text("Missed day: ${t.missedRule}", fontSize = 12.sp, color = WbWarn, lineHeight = 16.sp)
                t.hazards.forEach { Text(it, fontSize = 12.sp, color = WbWarn, lineHeight = 16.sp) }
                Text("Source: ${t.source}${if (t.page.isNotBlank()) ", pp. ${t.page}" else ""}. The daily duties are read in your own book.", fontSize = 12.sp, color = Dim)
                var sure by remember { mutableStateOf(false) }
                TextButton({ if (sure) { sp.edit().remove(r.id).apply(); runs = load() } else sure = true }) { Text(if (sure) "Tap again to remove this operation" else "Remove", color = if (sure) WbWarn else Dim) }
            } }
        item { TextButton({ adding = !adding }, Modifier.padding(horizontal = 8.dp)) { Text(if (adding) "Cancel" else "Begin an operation") } }
        if (adding) item { var pick by rememberSaveable { mutableStateOf("novena") }; var title by rememberSaveable { mutableStateOf("") }
            var start by rememberSaveable { mutableStateOf(today.toString()) }; var days by rememberSaveable { mutableStateOf("21") }; var err by rememberSaveable { mutableStateOf("") }
            Column(Modifier.padding(horizontal = 14.dp)) {
                FlowRow { (LongOperation.TEMPLATES.map { it.key to it.name } + ("custom" to "My own length")).forEach { (k, n) -> FilterChip(pick == k, { pick = k }, { Text(n, fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
                LongOperation.TEMPLATES.firstOrNull { it.key == pick }?.let { t -> Text("${t.days} days · ${t.source}${if (t.page.isNotBlank()) ", pp. ${t.page}" else ""}. ${t.note}" + if (t.missedRule.isNotBlank()) " Missed day: ${t.missedRule}" else "", fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
                    t.hazards.forEach { Text(it, fontSize = 12.sp, color = WbWarn, lineHeight = 16.sp) } }
                OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Name of the work (optional)") }, singleLine = true)
                OutlinedTextField(start, { start = it }, Modifier.fillMaxWidth(), label = { Text("First day (YYYY-MM-DD)") }, singleLine = true)
                if (pick == "custom") OutlinedTextField(days, { days = it.filter(Char::isDigit).take(4) }, Modifier.fillMaxWidth(), label = { Text("Number of days") }, singleLine = true)
                if (err.isNotBlank()) Text(err, color = WbWarn, fontSize = 12.sp)
                Button({ val d = runCatching { LocalDate.parse(start.trim()) }.getOrNull(); val n = days.toIntOrNull() ?: 0
                    if (d == null) err = "That date is not in the form 2027-01-31." else if (pick == "custom" && n !in 1..3650) err = "Give a number of days from 1 to 3650."
                    else { val name = title.trim().ifBlank { LongOperation.TEMPLATES.firstOrNull { it.key == pick }?.name ?: "My work" }
                        save(LongOperation.Run(System.currentTimeMillis().toString(36), pick, name, d, customDays = if (pick == "custom") n else 0)); adding = false; err = "" } }, Modifier.padding(vertical = 8.dp)) { Text("Begin") } } }
        item { BackPlanner(accent) }
        item { Text("Kept on this phone only. Marking a day is your own record; nothing is sent anywhere.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** Count the preparation back from the date of the working (records of Rankine, Skinner, the Picatrix rites and Morgan). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BackPlanner(accent: Color) {
    var open by rememberSaveable { mutableStateOf(false) }
    TextButton({ open = !open }, Modifier.padding(horizontal = 8.dp)) { Text(if (open) "Hide the back-planner" else "Count back from the date of a working") }
    if (!open) return
    val today = remember { LocalDate.now(net.magnum.core.Settings.current.zone) }; val F = remember { DateTimeFormatter.ofPattern("EEE d MMM yyyy") }
    var key by rememberSaveable { mutableStateOf(LongOperation.BACK.first().key) }; var date by rememberSaveable { mutableStateOf(today.plusDays(30).toString()) }
    var variant by rememberSaveable { mutableIntStateOf(0) }; var planet by rememberSaveable { mutableStateOf("Sun") }
    val bt = LongOperation.BACK.first { it.key == key }; val d = runCatching { LocalDate.parse(date.trim()) }.getOrNull()
    val plan = remember(key, d, variant, planet) { d?.let { LongOperation.backPlan(key, it, today, variant, planet) } }
    val sky = remember(key, plan?.working) { plan?.let { p -> runCatching { val eng = net.magnum.core.AstroEngine(); val z = net.magnum.core.Settings.current.zone
        when (key) {
            "rankine" -> if (eng.moon(p.working.atTime(12, 0).atZone(z)).waxing) "The Moon is waxing at noon on ${p.working.format(F)}." else "The Moon is waning at noon on ${p.working.format(F)}; the book wants a waxing Moon (p. 142)."
            "morgan" -> { val first = p.working.minusDays(13); val lq = eng.nextPhase(first.minusDays(8).atStartOfDay(z), 270.0).toLocalDate()
                if (lq == first) "Day 1 falls on the Moon's last quarter, as the book asks." else "The Moon's last quarter nearest the start is ${lq.format(F)}; to begin then, set the last day to ${lq.plusDays(13).format(F)}." }
            else -> "" } }.getOrDefault("") } } ?: ""
    Section("Back-planner", accent, Modifier.semantics { contentDescription = "Back-planner" }) {
        FlowRow { LongOperation.BACK.forEach { b -> FilterChip(key == b.key, { key = b.key; variant = 0 }, { Text(b.name, fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
        Text(bt.source, fontSize = 12.sp, color = Dim)
        OutlinedTextField(date, { date = it }, Modifier.fillMaxWidth(), label = { Text(if (key == "morgan") "Last day of the consecration (YYYY-MM-DD)" else "Date of the working (YYYY-MM-DD)") }, singleLine = true)
        if (d == null) Text("That date is not in the form 2027-01-31.", color = WbWarn, fontSize = 12.sp)
        if (bt.variants.isNotEmpty()) FlowRow { bt.variants.forEachIndexed { i, v -> FilterChip(variant == i, { variant = i }, { Text(v, fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
        if (bt.needsPlanet) FlowRow { LongOperation.SABEAN_ANGEL.keys.forEach { p -> FilterChip(planet == p, { planet = p }, { Text(p, fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
        plan?.let { p ->
            if (p.moved.isNotBlank()) Text(p.moved, fontSize = 13.sp, color = WbWarn)
            if (sky.isNotBlank()) Text(sky, fontSize = 13.sp, color = accent)
            p.steps.forEach { st -> Column(Modifier.padding(vertical = 5.dp)) {
                Text(st.from.format(F) + (st.to?.takeIf { it != st.from }?.let { " to " + it.format(F) } ?: "") + if (st.time.isNotBlank()) " · ${st.time}" else "", fontSize = 13.sp, color = if (st.from == p.working) accent else Soft)
                Text(st.what, fontSize = 14.sp, lineHeight = 19.sp)
                if (st.page.isNotBlank()) Text("p. ${st.page}", fontSize = 12.sp, color = Dim) } }
        }
        bt.notes.forEach { Text(it, Modifier.padding(top = 4.dp), fontSize = 12.sp, color = Dim, lineHeight = 16.sp) }
        bt.hazards.forEach { Text(it, Modifier.padding(top = 4.dp), fontSize = 12.sp, color = WbWarn, lineHeight = 16.sp) }
        Text(bt.missing, Modifier.padding(top = 4.dp), fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
        Text(LongOperation.NOT_OFFERED, Modifier.padding(top = 4.dp), fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
    }
}
