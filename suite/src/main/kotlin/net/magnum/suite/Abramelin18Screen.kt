package net.magnum.suite

import net.magnum.ui.FilterChip
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.Abramelin18
import net.magnum.core.Abramelin18.Choice
import net.magnum.core.Abramelin18.Part
import net.magnum.core.AstroEngine
import net.magnum.core.CalendarExport
import net.magnum.core.RiteFlags
import net.magnum.core.Settings
import net.magnum.ui.*
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** The eighteen months of Abramelin (Dehn's text): his dates, each day's list with sun times, the book's own steps, and the two editions side by side. */
object Abramelin18Book {
    data class Rite(val part: String, val name: String, val page: String, val why: String, val steps: List<String>)
    data class Diff(val topic: String, val dehn: String, val dp: String, val mathers: String, val mp: String)
    data class Sq(val id: String, val ch: Int, val title: String, val purpose: String, val page: String, val rows: List<String>, val flag: Boolean, val m: List<String>, val mp: String, val l: List<String>)
    private fun same(a: Char?, b: Char) = a == b || (a != null && listOf("IJ", "UV", "GQ").any { a in it && b in it })
    /** Cells [row, column] where [b] has another letter than [a]. '.' is a cell the book leaves blank; I/J, U/V and G/Q count as one letter. */
    fun differ(a: List<String>, b: List<String>): Set<Pair<Int, Int>> = b.indices.flatMap { r -> b[r].indices.mapNotNull { c -> val x = a.getOrNull(r)?.getOrNull(c); if (b[r][c] != '.' && !same(x, b[r][c])) r to c else null } }.toSet()
    data class Book(val rites: List<Rite>, val diffs: List<Diff>, val questions: List<String>, val squares: List<Sq>)
    fun parse(s: String): Book { val o = JSONObject(s); val r = o.getJSONArray("rites"); val c = o.getJSONArray("compare"); val q = o.getJSONArray("questions")
        return Book((0 until r.length()).map { r.getJSONObject(it) }.map { x -> val st = x.getJSONArray("steps"); Rite(x.getString("part"), x.getString("name"), x.getString("page"), x.optString("why"), (0 until st.length()).map(st::getString)) },
            (0 until c.length()).map { c.getJSONObject(it) }.map { Diff(it.getString("topic"), it.getString("dehn"), it.getString("dp"), it.getString("mathers"), it.getString("mp")) }, (0 until q.length()).map(q::getString),
            o.getJSONArray("squares").let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { x -> fun l(k: String) = x.getJSONArray(k).let { j -> (0 until j.length()).map(j::getString) }
                Sq(x.getString("id"), x.getInt("ch"), x.getString("title"), x.getString("purpose"), x.getString("page"), l("rows"), x.getBoolean("flag"), l("m"), x.getString("mp"), l("l")) } }) }
    fun sp(ctx: Context) = ctx.getSharedPreferences("abramelin18", Context.MODE_PRIVATE)
    /** The year whose Passover comes next. */
    fun nextYear(today: LocalDate) = if (Abramelin18.passover(today.year).isAfter(today)) today.year else today.year + 1
    fun choice(ctx: Context, today: LocalDate) = sp(ctx).let { Choice(it.getInt("year", nextYear(today)), it.getBoolean("afterFeast", false), it.getBoolean("sunday", false)) }
    fun keep(ctx: Context, c: Choice) = sp(ctx).edit().putInt("year", c.year).putBoolean("afterFeast", c.afterFeast).putBoolean("sunday", c.sunday).apply()
    fun done(ctx: Context, d: LocalDate): Set<String> = sp(ctx).getStringSet("done_$d", emptySet()).orEmpty()
    fun toggle(ctx: Context, d: LocalDate, id: String): Set<String> { val n = done(ctx, d).let { if (id in it) it - id else it + id }; sp(ctx).edit().putStringSet("done_$d", n).apply(); return n }
    /** The feasts and turning points as calendar days, for any calendar app. */
    fun ics(c: Choice): String { val z = Settings.current.zone; return CalendarExport.ics(Abramelin18.plan(c).map { s -> val d = s.from.atStartOfDay(z); CalendarExport.Ev(d, d, "Abramelin: ${s.part.label} begins", "${s.days} days, to ${s.to}", allDay = true) } +
        Abramelin18.later(c).map { (d, t) -> val x = d.atStartOfDay(z); CalendarExport.Ev(x, x, "Abramelin", t, allDay = true) }) }
}

private val A18 = DateTimeFormatter.ofPattern("EEE d MMM yyyy"); private val A18T = DateTimeFormatter.ofPattern("h:mm a")
private const val A18_CARE = "This is a long retreat with fasting and little sleep. Before the third half-year speak with a doctor, and tell one person you trust. The book itself says a lasting illness means you stop, and begin again another year. Voices or visions outside prayer, days without sleep, or despair are reasons to stop and get help now. Charcoal needs an open window and a carbon monoxide alarm."

@Composable
fun Abramelin18Screen(back: () -> Unit) {
    val ctx = LocalContext.current; val today = remember { LocalDate.now(Settings.current.zone) }
    var c by remember { mutableStateOf(Abramelin18Book.choice(ctx, today)) }; fun set(n: Choice) { c = n; Abramelin18Book.keep(ctx, n) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val book by produceState<Result<Abramelin18Book.Book>?>(null) { value = withContext(Dispatchers.IO) { runCatching { Abramelin18Book.parse(ctx.assets.open("abramelin18.json").bufferedReader().use { it.readText() }) } } }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("The eighteen months", "The Book of Abramelin, Dehn's text", Gold, back)
        ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = androidx.compose.ui.graphics.Color.Transparent, contentColor = Gold) { listOf("Your road", "The day", "The steps", "Two editions", "Squares").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t, fontSize = 15.sp) }) } }
        when (tab) {
            0 -> A18Road(c, today, ::set)
            1 -> A18Day(c, today)
            else -> { val b = book; if (b == null) LinearProgressIndicator(Modifier.fillMaxWidth()) else b.onFailure { Text("The book's steps could not be opened: ${it.message}", Modifier.padding(16.dp), color = Ink) }.onSuccess { when (tab) { 2 -> A18Steps(it, Abramelin18.partOn(c, today)); 3 -> A18Compare(it); else -> A18Squares(it) } } }
        }
    }
}

@Composable
private fun A18Road(c: Choice, today: LocalDate, set: (Choice) -> Unit) {
    val ctx = LocalContext.current; val plan = remember(c) { Abramelin18.plan(c) }; val now = Abramelin18.partOn(c, today)
    var msg by rememberSaveable { mutableStateOf("") }
    val save = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/calendar")) { uri -> if (uri != null) msg = runCatching { ctx.contentResolver.openOutputStream(uri)!!.use { it.write(Abramelin18Book.ics(c).toByteArray()) }; "Saved. Open the file to add the dates to your calendar." }.getOrElse { "Could not save: ${it.message}" } }
    LazyColumn(state = rememberKeptListState()) {
        item { Section(if (now == Part.BEFORE) "${java.time.temporal.ChronoUnit.DAYS.between(today, plan[0].from)} days until you could begin" else now.label) {
            Text("From the morning after Passover, through three half-years, to the end of Tabernacles the year after. Then the Angel.", color = Ink, fontSize = 16.sp, lineHeight = 22.sp)
            Row(verticalAlignment = Alignment.CenterVertically) { OutlinedButton({ set(c.copy(year = c.year - 1)) }, enabled = c.year > today.year - 3) { Text("Earlier") }; Text("Spring ${c.year}", Modifier.padding(horizontal = 14.dp), color = Gold, fontSize = 18.sp); OutlinedButton({ set(c.copy(year = c.year + 1)) }) { Text("Later") } } } }
        items(plan, key = { it.part.key }) { s -> val on = s.part == now
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp).clip(RoundedCornerShape(12.dp)).background(if (on) Gold.copy(alpha = .22f) else Gold.copy(alpha = .06f)).padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(s.part.label, color = if (on) Gold else Ink, fontSize = 18.sp, fontFamily = TitleFont); Text("${s.from.format(A18)} to ${s.to.format(A18)}", color = Soft, fontSize = 14.sp) }
                Text("${s.days}\ndays", color = Gold, fontSize = 15.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center) } }
        Abramelin18.clash(c)?.let { d -> item { Section("A Sabbath falls among the spirit days") { Text("${d.format(A18)} is your Sabbath and also a day of calling. The book forbids calling spirits on the Sabbath for life (p. 161), and does not say what to do when the two meet. Ask this of your Angel first.", color = Ink, fontSize = 15.sp, lineHeight = 21.sp) } } }
        item { Section("Your choices") {
            Text("Begin", color = Soft, fontSize = 14.sp); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilterChip(!c.afterFeast, { set(c.copy(afterFeast = false)) }, { Text("After its first day") }); FilterChip(c.afterFeast, { set(c.copy(afterFeast = true)) }, { Text("After all eight days") }) }
            Text("The book says only “the first morning after Passover” (p. 126).", color = Dim, fontSize = 13.sp)
            Text("Sabbath", Modifier.padding(top = 8.dp), color = Soft, fontSize = 14.sp); Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { FilterChip(!c.sunday, { set(c.copy(sunday = false)) }, { Text("Saturday") }); FilterChip(c.sunday, { set(c.copy(sunday = true)) }, { Text("Sunday") }) }
            Text("Saturday for Jews, Sunday for Christians (p. 131).", color = Dim, fontSize = 13.sp) } }
        item { Section("Before you decide") { Text(A18_CARE, color = Ink, fontSize = 15.sp, lineHeight = 21.sp); Text("The book asks for a person between 25 and 50 in good health.", color = Soft, fontSize = 14.sp) } }
        item { A18Inventory() }
        item { Folio("After the work", Gold, key = "a18_after", summary = "What runs on for years") { Abramelin18.later(c).forEach { (d, t) -> KV(d.format(A18), t) } } }
        item { Column(Modifier.padding(16.dp)) { OutlinedButton({ save.launch("abramelin-${c.year}.ics") }) { Text("Save these dates for your calendar") }; if (msg.isNotBlank()) Text(msg, color = Soft, fontSize = 14.sp)
            Text("Page numbers are pages of your scan. Feast dates are worked out from the Jewish calendar; each feast begins at sunset the evening before.", Modifier.padding(top = 8.dp), color = Dim, fontSize = 13.sp) } }
    }
}

@Composable
private fun A18Inventory() { val ctx = LocalContext.current; var have by remember { mutableStateOf(Abramelin18Book.sp(ctx).getStringSet("have", emptySet()).orEmpty()) }
    Folio("What to gather", Gold, key = "a18_have", summary = "${have.size} of ${Abramelin18.INVENTORY.size} ready") { Abramelin18.INVENTORY.forEachIndexed { i, (w, p) -> A18Check(w, "p. $p", i.toString() in have) { have = if (i.toString() in have) have - i.toString() else have + i.toString(); Abramelin18Book.sp(ctx).edit().putStringSet("have", have).apply() } } } }

@Composable
private fun A18Check(what: String, note: String, on: Boolean, tap: () -> Unit) { Row(Modifier.fillMaxWidth().clickable(onClick = tap).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) { Checkbox(on, null, Modifier.padding(end = 12.dp))
    Column(Modifier.weight(1f)) { Text(what, color = if (on) Soft else Ink, fontSize = 16.sp, lineHeight = 22.sp, textDecoration = if (on) TextDecoration.LineThrough else null); if (note.isNotBlank()) Text(note, color = Dim, fontSize = 13.sp) } } }

@Composable
private fun A18Day(c: Choice, today: LocalDate) {
    val ctx = LocalContext.current; var off by rememberSaveable { mutableIntStateOf(0) }; val d = today.plusDays(off.toLong()); val part = Abramelin18.partOn(c, d); val tasks = remember(c, d) { Abramelin18.tasks(c, d) }
    var done by remember(d) { mutableStateOf(Abramelin18Book.done(ctx, d)) }; val first = Abramelin18.plan(c)[0].from
    val sun by produceState<Pair<ZonedDateTime, ZonedDateTime>?>(null, d) { value = withContext(Dispatchers.Default) { runCatching { AstroEngine().let { it.sunEvent(d, true) to it.sunEvent(d, false) } }.getOrNull() } }
    LazyColumn(state = rememberKeptListState()) {
        item { Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) { OutlinedButton({ off-- }) { Text("‹") }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) { Text(if (off == 0) "Today" else d.format(A18), color = Gold, fontSize = 19.sp, fontFamily = TitleFont); Text(Abramelin18.plan(c).firstOrNull { it.part == part && !d.isBefore(it.from) && !d.isAfter(it.to) }?.let { "${part.label} · day ${java.time.temporal.ChronoUnit.DAYS.between(it.from, d) + 1} of ${it.days}" } ?: part.label, color = Soft, fontSize = 14.sp) }
            OutlinedButton({ off++ }) { Text("›") } } }
        if (part == Part.BEFORE) item { Row(Modifier.padding(horizontal = 14.dp)) { OutlinedButton({ off = java.time.temporal.ChronoUnit.DAYS.between(today, first).toInt() }) { Text("See the first day") } } }
        item { net.magnum.ui.FlowPicture(when (part) { Part.BEFORE -> "vis__abramelin-02-summer"; Part.H1 -> if (d == first) "vis__abramelin-01-first-morning" else "vis__abramelin-02-summer"; Part.H2 -> "vis__abramelin-03-winter"; Part.H3 -> if (d == Abramelin18.plan(c)[2].from) "vis__abramelin-05-oil" else "vis__abramelin-04-white-robe"
            Part.ANGEL -> listOf("vis__abramelin-06-ashes", "vis__abramelin-07-the-light", "vis__abramelin-09-counsel")[java.time.temporal.ChronoUnit.DAYS.between(Abramelin18.plan(c)[3].from, d).toInt().coerceIn(0, 2)]; Part.SPIRITS -> "vis__abramelin-11-oath"; Part.PRAISE, Part.AFTER -> "vis__abramelin-12-praise" }, height = 260.dp) }
        for ((at, title) in listOf("dawn" to "Before sunrise", "noon" to "Before the midday meal", "" to "In the day", "dusk" to "After sunset")) { val l = tasks.filter { it.at == at }; if (l.isEmpty()) continue
            item(key = "s_$at") { val s = sun; Section(title + when (at) { "dawn" -> s?.let { " · be there at ${it.first.minusMinutes(30).format(A18T)}" }.orEmpty(); "dusk" -> s?.let { " · from ${it.second.format(A18T)}" }.orEmpty(); else -> "" }) {
                l.forEach { t -> A18Check(t.what, "p. ${t.page}", t.id in done) { done = Abramelin18Book.toggle(ctx, d, t.id) } } } } }
        if (off != 0) item { TextButton({ off = 0 }, Modifier.padding(horizontal = 14.dp)) { Text("Back to today") } }
        item { Text("The words of the prayers are your own: the book gives none, and says to pray from the heart (pp. 126-127).", Modifier.padding(16.dp), color = Dim, fontSize = 13.sp) }
    }
}

@Composable
private fun A18Steps(b: Abramelin18Book.Book, now: Part) { LazyColumn(state = rememberKeptListState()) {
    item { Section("Settle the oil first") { Text("The English text and the German recipe printed on the same page do not agree (p. 136). English: myrrh 1, cinnamon ½, cassia 1, galanga 1. German: calamus ½, and no galanga. The incense differs too. Choose before you make either.", color = Ink, fontSize = 16.sp, lineHeight = 22.sp) } }
    for (p in Part.entries) { val l = b.rites.filter { it.part == p.key }; if (l.isEmpty()) continue
        item(key = "h_${p.key}") { Text(p.label + if (p == now) " (now)" else "", Modifier.padding(start = 18.dp, top = 14.dp), color = Gold, fontSize = 19.sp, fontFamily = TitleFont) }
        items(l, key = { it.name }) { r -> Folio(r.name, Gold, key = "a18_${r.name.hashCode()}", summary = "${r.steps.size} steps · p. ${r.page}") { r.steps.forEachIndexed { i, s -> Text("${i + 1}. $s", Modifier.padding(vertical = 4.dp), color = Ink, fontSize = 16.sp, lineHeight = 22.sp) }
            if (r.why.isNotBlank()) Text("Why: ${r.why}", Modifier.padding(top = 6.dp), color = Soft, fontSize = 14.sp) } } }
    item { Folio("What the book leaves unclear", Gold, key = "a18_q", summary = "${b.questions.size} points") { b.questions.forEach { Text("• $it", Modifier.padding(vertical = 4.dp), color = Ink, fontSize = 15.sp, lineHeight = 21.sp) } } }
} }

@Composable
private fun A18Compare(b: Abramelin18Book.Book) { val ctx = LocalContext.current; val sp = Abramelin18Book.sp(ctx); var picks by remember { mutableStateOf(b.diffs.associate { it.topic to sp.getString("pick_${it.topic}", "").orEmpty() }) }
    LazyColumn(state = rememberKeptListState()) {
        item { Text("Where the German text and Mathers' French text part ways. Choose one for each point; your choices stay here as your own rule.", Modifier.padding(16.dp), color = Soft, fontSize = 15.sp) }
        itemsIndexed(b.diffs, key = { i, _ -> i }) { _, x -> Section(x.topic) { val pick = picks[x.topic].orEmpty()
            for ((k, name, text, pg) in listOf(listOf("d", "Dehn", x.dehn, x.dp), listOf("m", "Mathers", x.mathers, x.mp))) Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).background(if (pick == k) Gold.copy(alpha = .2f) else Gold.copy(alpha = 0f)).clickable { val v = if (pick == k) "" else k; picks = picks + (x.topic to v); sp.edit().putString("pick_${x.topic}", v).apply() }.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                RadioButton(pick == k, null, Modifier.padding(end = 10.dp)); Column { Text(name + if (pg.isNotBlank()) ", p. $pg" else "", color = Gold, fontSize = 14.sp); Text(text, color = Ink, fontSize = 16.sp, lineHeight = 22.sp) } } } }
    } }

@Composable
private fun A18Squares(b: Abramelin18Book.Book) { val ctx = LocalContext.current; var ch by rememberSaveable { mutableIntStateOf(1) }; var flagged by remember { mutableStateOf(RiteFlags.showFlagged(ctx)) }
    val chapters = remember(b) { b.squares.distinctBy { it.ch }.sortedBy { it.ch } }; val here = b.squares.filter { it.ch == ch }; val shown = here.filter { flagged || !it.flag }
    LazyColumn(state = rememberKeptListState()) {
        item { Text("The word squares of Book Four. They belong to one who has finished the work: the spirits swear on them on the third day (pp. 148-149), and the book says never to use a word you do not understand (p. 161). Red cells are letters that differ; I and J, U and V, G and Q are counted as one letter.", Modifier.padding(16.dp), color = Soft, fontSize = 15.sp, lineHeight = 21.sp) }
        item { BtFlaggedSwitch(flagged, b.squares.count { it.flag }) { flagged = it; RiteFlags.setShowFlagged(ctx, it) } }
        item { androidx.compose.foundation.lazy.LazyRow(contentPadding = PaddingValues(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { items(chapters, key = { it.ch }) { x -> FilterChip(ch == x.ch, { ch = x.ch }, { Text("${x.ch}", fontSize = 16.sp) }) } } }
        item { Text("Chapter $ch. ${here.firstOrNull()?.title.orEmpty()}", Modifier.padding(16.dp), color = Gold, fontSize = 19.sp, fontFamily = TitleFont) }
        if (shown.size < here.size) item { Text("${here.size - shown.size} squares here are for harm or for bending someone's will. They are kept behind the switch above.", Modifier.padding(horizontal = 16.dp), color = Soft, fontSize = 14.sp) }
        items(shown, key = { it.id }) { q -> A18Square(q) }
    } }

@Composable
private fun A18Square(q: Abramelin18Book.Sq) { var other by rememberSaveable(q.id) { mutableStateOf(if (q.m.isNotEmpty()) "m" else "") }
    Section("${q.id}  ${q.purpose}") {
        if (q.flag) Text("Flagged: meant to harm, deceive or compel. Kept so that you know it, not to be used.", color = androidx.compose.ui.graphics.Color(0xFFE59A7A), fontSize = 14.sp)
        if (q.rows.isEmpty()) Text("The book prints no text for this square.", color = Soft, fontSize = 15.sp)
        else Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.weight(1f)) { Text("Dehn, p. ${q.page}", color = Gold, fontSize = 13.sp); A18Grid(q.rows, emptySet()) }
            val o = if (other == "l") q.l else if (other == "m") q.m else emptyList()
            if (o.isNotEmpty()) Column(Modifier.weight(1f)) { Text(if (other == "l") "Leitch" else "Mathers, p. ${q.mp}", color = Gold, fontSize = 13.sp); A18Grid(o, Abramelin18Book.differ(q.rows, o)) } }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { for ((k, n, r) in listOf(Triple("m", "Mathers", q.m), Triple("l", "Leitch's correction", q.l))) if (r.isNotEmpty()) { val n2 = Abramelin18Book.differ(q.rows, r).size
            FilterChip(other == k, { other = if (other == k) "" else k }, { Text(if (n2 == 0) "$n: same" else "$n: $n2 differ", fontSize = 14.sp) }) } }
        if (q.m.isEmpty()) Text("Mathers has no such square.", color = Dim, fontSize = 13.sp)
    } }

@Composable
private fun A18Grid(rows: List<String>, mark: Set<Pair<Int, Int>>) { val w = rows.maxOf { it.length }.coerceAtLeast(1)
    Column(Modifier.widthIn(max = 300.dp)) { rows.forEachIndexed { r, s -> Row { for (c in 0 until w) { val on = r to c in mark
        Box(Modifier.weight(1f).aspectRatio(1f).padding(1.dp).background(if (on) androidx.compose.ui.graphics.Color(0xFF7A2A1C) else androidx.compose.ui.graphics.Color(0xFFF1E3BF)), contentAlignment = Alignment.Center) {
            Text(s.getOrNull(c)?.takeIf { it != '.' }?.toString().orEmpty(), color = if (on) androidx.compose.ui.graphics.Color.White else androidx.compose.ui.graphics.Color(0xFF2A1608), fontSize = if (w > 8) 12.sp else 16.sp, maxLines = 1) } } } } } }
