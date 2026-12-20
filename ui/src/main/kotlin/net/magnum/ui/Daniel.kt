package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Daniel
import net.magnum.core.Settings
import org.json.JSONObject
import java.time.LocalDate
import java.time.format.DateTimeFormatter

/** One row of an omen table: what it is keyed by, the paraphrased entry, the pdf page, and whether the book lacks it. */
data class DanielRow(val key: String, val says: String, val page: String, val gap: Boolean, val month: Int?)
data class DanielTable(val id: String, val title: String, val printedAs: String, val keyedBy: String, val calendar: String, val complete: Boolean, val note: String, val rows: List<DanielRow>)
data class DanielData(val title: String, val tables: List<DanielTable>, val parallelDays: Map<Int, String> = emptyMap(), val parallelSource: String = "") {
    fun table(id: String) = tables.firstOrNull { it.id == id }
    /** The lunar-day entry, or the gap row that covers the day (days 5 to 11 are absent from this translation). */
    fun lunarDay(day: Int): DanielRow? = table("lunar_days")?.rows?.let { rows ->
        rows.firstOrNull { it.key == day.toString() } ?: rows.firstOrNull { r -> r.gap && r.key.split("-").mapNotNull { it.trim().toIntOrNull() }.let { it.size == 2 && day in it[0]..it[1] } } }
    fun yearByWeekday(weekday: String): DanielRow? = table("year_weekday")?.rows?.firstOrNull { it.key == weekday }
    /** The sky-sign tables, each with the rows keyed to the given Syriac month (1 = Kanun al-Thani/January). */
    fun skySigns(month: Int): List<Pair<DanielTable, List<DanielRow>>> = tables.filter { it.id !in NOT_MONTHLY }.map { t -> t to t.rows.filter { it.month == month } }
    companion object { val NOT_MONTHLY = setOf("lunar_days", "year_weekday", "year_sign") }
}

/** Reads assets/daniel.json; a missing or damaged file gives null and the screen says so (it never throws). */
fun loadDaniel(ctx: Context): DanielData? = runCatching {
    val o = JSONObject(ctx.assets.open("daniel.json").bufferedReader().use { it.readText() })
    val tables = o.getJSONArray("tables").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.map { t ->
        DanielTable(t.getString("id"), t.getString("title"), t.optString("printed_as"), t.optString("keyed_by"), t.optString("calendar"), t.optBoolean("complete"), t.optString("note"),
            t.getJSONArray("rows").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.map { r ->
                DanielRow(r.getString("key"), r.getString("says"), r.optString("page"), r.optBoolean("gap"), if (r.isNull("month")) null else r.getInt("month")) })
    }
    val par = o.optJSONObject("parallel_lunar_days"); val days = par?.optJSONObject("days")
    DanielData(o.getJSONObject("source").optString("title"), tables, days?.keys()?.asSequence()?.mapNotNull { k -> k.toIntOrNull()?.let { it to days.getString(k) } }?.toMap() ?: emptyMap(), par?.optString("source") ?: "")
}.getOrNull()

/** What the owner last chose on the almanac screen; kept while other screens are open over it. */
object DanielState {
    val open = mutableStateOf(false)
    val newYear = mutableStateOf(Daniel.NewYear.TISHRIN)
    val old = mutableStateOf(false)
    val month = mutableStateOf<Int?>(null)
    val expanded = mutableStateOf<String?>(null)
    fun reset() { open.value = false; newYear.value = Daniel.NewYear.TISHRIN; old.value = false; month.value = null; expanded.value = null }
}

@Composable
private fun OmenRow(r: DanielRow, accent: Color) {
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp)) {
        Text(r.key, color = if (r.gap) Dim else accent, fontSize = 13.sp)
        Text(if (r.gap) "Not in this translation. " + r.says.removePrefix("NOT IN THE BOOK").trimStart(':', ' ', '.').replaceFirstChar { it.uppercase() } else r.says, fontSize = 14.sp, color = if (r.gap) Dim else Ink)
        if (r.page.isNotBlank()) Text("pdf p. ${r.page}", fontSize = 12.sp, color = Dim)
    }
}

/**
 * The Daniel almanac: omen lore by the day of the lunar month, by the weekday the year enters, and by the Syriac month
 * a sky sign is seen in. Everything shown is paraphrase of the owner's copy, labelled as printed and unverified.
 */
@Composable
fun DanielAlmanacScreen(accent: Color, onBack: () -> Unit, today: LocalDate = LocalDate.now(Settings.current.zone)) {
    val ctx = LocalContext.current
    val data = remember { loadDaniel(ctx) }
    var newYear by DanielState.newYear; var old by DanielState.old; var pick by DanielState.month; var expanded by DanielState.expanded
    val F = remember { DateTimeFormatter.ofPattern("EEE d MMM yyyy") }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Daniel's almanac", "Malhamat Dāniyāl: omens by day, month and year", accent, onBack) }
        if (data == null) { item { Section("Not available", accent) { Text("The almanac data file is missing from this build.") } }; return@LazyColumn }
        item { Section("What this is", accent) {
            Text("Omen lore from the owner's copy of The Book of Daniel the Prophet (tr. John Friend). Every entry is a paraphrase with its pdf page, shown as printed and unverified.", fontSize = 13.sp)
            Text("The translation is damaged in places, and the book is not medieval as it stands: its remedy section mentions vaccinations in 1897 and 1899. Where the book lacks an entry, this screen says so instead of filling it from elsewhere. This is historical omen lore for study; it is not a forecast.", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
        } }
        item { Section("Today's lunar day", accent) {
            val l = remember(today) { Daniel.lunarDay(today) }
            if (l == null) Text("The lunar calendar tables do not cover this date.", color = Dim)
            else {
                Text("Day ${l.day} of ${l.monthName} ${l.year}", color = accent, fontSize = 16.sp)
                data.lunarDay(l.day)?.let { OmenRow(it.copy(key = if (it.gap) "Days ${it.key}" else "Day ${it.key}"), accent) } ?: Text("No entry for this day.", color = Dim)
                data.parallelDays[l.day]?.let { p -> Text("From a parallel lunary (not this book): $p", Modifier.padding(top = 4.dp), fontSize = 13.sp)
                    Text(data.parallelSource, fontSize = 12.sp, color = Dim) }
                Text("The day is read from the Umm al-Qura civil calendar. A month begun by sighting the crescent can run a day earlier or later.", fontSize = 12.sp, color = Dim)
            }
        } }
        item { Section("The year by the day it enters", accent) {
            Text("The book gives seven forecasts by the weekday of the year's first day, but does not say which New Year it means. Choose one:", fontSize = 12.sp, color = Dim)
            Row(Modifier.horizontalScroll(rememberScrollState())) { Daniel.NewYear.entries.forEach { k ->
                FilterChip(newYear == k, { newYear = k }, { Text(k.label) }, Modifier.padding(2.dp)) } }
            Text(newYear.about, fontSize = 12.sp, color = Dim)
            val entry = remember(newYear, old, today) { Daniel.yearEntry(newYear, today, old && newYear != Daniel.NewYear.MUHARRAM) }
            if (entry == null) Text("Not computable for this date.", color = Dim)
            else { val wd = Daniel.weekdayName(entry.dayOfWeek)
                Text("This year entered on ${entry.format(F)}", Modifier.padding(top = 6.dp), fontSize = 14.sp)
                data.yearByWeekday(wd)?.let { OmenRow(it, accent) } ?: Text("No entry for $wd.", color = Dim) }
        } }
        item { Section("Sky signs by Syriac month", accent) {
            val cur = remember(today, old) { Daniel.syriac(today, old) }
            val m = pick ?: cur.month
            Text("Today is ${cur.day} ${cur.name}" + if (old) " in the old (Julian) reckoning." else ".", fontSize = 14.sp)
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                Switch(old, { old = it; pick = null }, Modifier.semantics { contentDescription = "Old reckoning: count the Syriac months by the Julian calendar" })
                Text("  Old reckoning (Julian calendar, 13 days later this century)", fontSize = 12.sp, color = Dim) }
            Row(Modifier.horizontalScroll(rememberScrollState())) { (listOf(10, 11, 12) + (1..9)).forEach { k ->
                FilterChip(m == k, { pick = k }, { Text(Daniel.SYRIAC[k - 1]) }, Modifier.padding(2.dp)) } }
            val signs = remember(m) { data.skySigns(m) }
            signs.forEach { (t, rows) ->
                Text(t.title.uppercase(), Modifier.padding(top = 10.dp), color = Gold, fontSize = 12.sp, letterSpacing = 1.sp)
                if (rows.isEmpty()) Text("No entry for ${Daniel.SYRIAC[m - 1]} in this list" + (if (t.complete) "." else ": the list is incomplete in this translation."), fontSize = 12.sp, color = Dim)
                else rows.forEach { OmenRow(it, accent) }
            }
            Text("Syriac months are solar months; today they are the Levant's names for the Gregorian months. The lists were read from damaged text: see each whole list below for lost headings and contradictions.", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 8.dp))
        } }
        item { Section("Every list in full", accent) {
            data.tables.forEach { t ->
                val on = expanded == t.id
                TextButton({ expanded = if (on) null else t.id }, Modifier.semantics { contentDescription = (if (on) "Close: " else "Open: ") + t.title }) {
                    Text((if (on) "▾ " else "▸ ") + t.title + "  (${t.rows.count { !it.gap }} entries" + (if (t.complete) ")" else ", incomplete)")) }
                if (on) Column(Modifier.padding(start = 8.dp)) {
                    Text("Printed as: ${t.printedAs}", fontSize = 12.sp, color = Dim); Text("Keyed by: ${t.keyedBy}", fontSize = 12.sp, color = Dim)
                    if (t.note.isNotBlank()) Text(t.note, fontSize = 12.sp, color = Dim, modifier = Modifier.padding(vertical = 4.dp))
                    t.rows.forEach { OmenRow(it, accent) }
                }
            }
        } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** Name reckonings from the same book (pdf 17 and 48): a birth sign and a ruling planet counted from the abjad value of a name written in Arabic. */
@Composable
fun DanielNameReckoning(accent: Color) {
    var name by rememberSaveable { mutableStateOf("") }; var father by rememberSaveable { mutableStateOf("") }
    Section("Name reckonings (Daniel almanac)", accent) {
        Text("Two historical reckonings from The Book of Daniel the Prophet. Both need the names written in Arabic letters; the result changes with the spelling.", fontSize = 12.sp, color = Dim)
        OutlinedTextField(name, { name = it }, label = { Text("Name, in Arabic letters") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        OutlinedTextField(father, { father = it }, label = { Text("Father's name, in Arabic letters") }, singleLine = true, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
        val s = remember(name) { Daniel.birthSign(name) }; val p = remember(name, father) { Daniel.rulingPlanet(name, father) }
        if (name.isNotBlank() && s == null) Text("No Arabic letters found in the name.", color = Dim, fontSize = 12.sp)
        if (s != null) { Text("Sign by the name: ${s.result ?: "not stated"}", Modifier.padding(top = 8.dp), color = accent, fontSize = 15.sp)
            Text("Abjad ${s.sum}, cast out by twelves. ${s.note}  (pdf p. 17)", fontSize = 12.sp, color = Dim) }
        if (p != null) { Text("Planet by the two names: ${GLYPH[p.result] ?: ""} ${p.result}", Modifier.padding(top = 8.dp), color = accent, fontSize = 15.sp)
            Text("Abjad ${p.sum}, cast out by sevens. ${p.note}  (pdf p. 48)", fontSize = 12.sp, color = Dim) }
        val today = remember { java.time.LocalDate.now(Settings.current.zone).dayOfWeek }; var day by remember { mutableStateOf(today) }
        Text("Setting out on a journey (pdf p. 12)", Modifier.padding(top = 10.dp), color = accent)
        @OptIn(ExperimentalLayoutApi::class) FlowRow { java.time.DayOfWeek.values().forEach { d -> FilterChip(day == d, { day = d }, { Text(d.name.take(3).lowercase().replaceFirstChar { it.uppercase() }) }, Modifier.padding(2.dp)) } }
        val tr = remember(name, day) { Daniel.travel(name, day) }
        if (tr != null) { Text(tr.result ?: "", color = accent, fontSize = 15.sp); Text("Abjad ${tr.sum}, cast out by threes. ${tr.note}", fontSize = 12.sp, color = Dim) }
        Text("An illness begun on this weekday (pdf p. 13): ${Daniel.ILLNESS[day]}", Modifier.padding(top = 6.dp), fontSize = 12.sp)
        Text("A historical omen only, not medical guidance.", fontSize = 12.sp, color = Dim)
        Text("These are counting games on a name's number, recorded as the book gives them. A chart cast for a birth time is a different thing and will usually disagree.", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
    }
}
