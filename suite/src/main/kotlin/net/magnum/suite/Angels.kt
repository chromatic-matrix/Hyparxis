package net.magnum.suite

import net.magnum.ui.FilterChip
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.Angels
import net.magnum.core.ArsSacra
import net.magnum.core.CoreDb
import net.magnum.core.DAY_RULER
import net.magnum.ui.*
import java.time.LocalDate

private val ANG_TABS = listOf("Find", "By date", "Today", "Index", "About")
private val AngWarn = Color(0xFFC62828)
private const val ANG_HONESTY = "A modern encyclopedia's attributions; sources differ and are shown side by side where recorded."
private const val ANG_BOOK = "Encyclopedia of Angels"

/** Everything the screen reads once: the rows, the rules and the record's logged disagreements. */
private class AngData(val all: List<Angels.Angel>, val rules: List<Angels.Rule>, val logged: List<Angels.Disagreement>, val meta: Map<String, String>)

private fun angChosenOf(s: String): Map<String, String> = s.split(';').mapNotNull { p -> p.split('=', limit = 2).takeIf { it.size == 2 }?.let { it[0] to it[1] } }.toMap()
private fun angChosenStr(m: Map<String, String>): String = m.entries.joinToString(";") { "${it.key}=${it.value}" }
private fun angPretty(s: String): String = Angels.values(s).joinToString(", ")
private fun angSummary(a: Angels.Angel): String = listOf(a.kind, angPretty(a.rank).ifBlank { angPretty(a.choir) }, angPretty(a.planet), angPretty(a.sign), angPretty(a.day))
    .filter { it.isNotBlank() }.distinct().joinToString(" · ")

/**
 * Angels: Richard Webster's Encyclopedia of Angels (record ARCHIVE-BOOK-THE-0012) as a finder, a date rule, today's angels and
 * cross-indexes, every value with its page (tables angel*, tools/gen_angels.py; core/Angels.kt). Fallen angels and demons are hidden
 * unless their switch is on; entries the record flags as coercive follow "Show flagged workings". No birth data is read or kept:
 * the date is chosen by hand.
 */
@Composable
fun AngelsScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val core = remember { CoreDb.get(ctx) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var openId by rememberSaveable { mutableIntStateOf(0) }
    var showFallen by rememberSaveable { mutableStateOf(false) }
    var showFlagged by rememberSaveable { mutableStateOf(DailyPracticeStore.showFlagged(ctx)) }
    androidx.activity.compose.BackHandler(enabled = openId != 0) { openId = 0 }
    LaunchedEffect(Unit) { SearchOpen.angel.value?.let { openId = it; SearchOpen.angel.value = null } }   // opened from a search hit
    val data by produceState<AngData?>(null) {
        value = withContext(Dispatchers.IO) {
            runCatching { if (!Angels.available(core)) AngData(emptyList(), emptyList(), emptyList(), emptyMap())
                else AngData(Angels.all(core), Angels.rules(core), Angels.disagreements(core), Angels.meta(core)) }
                .getOrDefault(AngData(emptyList(), emptyList(), emptyList(), emptyMap()))
        }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("Angels", "Webster's Encyclopedia of Angels: finder, date rule, cross-index", Gold) { if (openId != 0) { openId = 0 } else { back() } }
        val d = data
        if (d == null) {
            Text("Opening…", Modifier.padding(16.dp), color = Dim)
        } else if (d.all.isEmpty()) {
            EmptyLine("The angel tables are not in this build of the database (tools/gen_angels.py adds them).")
        } else if (openId != 0) {
            AngPage(core, d, openId, showFlagged) { openId = it }
        } else {
            AngelsHeaderArt()   // art skin: four painted archangel figures, unlabelled (the paintings are generic)
            ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = Color.Transparent) {
                ANG_TABS.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) }
            }
            val switches: @Composable () -> Unit = {
                AngSwitches(d, showFallen, showFlagged, { showFallen = it }, { showFlagged = it; DailyPracticeStore.setShowFlagged(ctx, it) })
            }
            when (tab) {
                0 -> AngFindTab(d, showFallen, showFlagged, switches) { openId = it }
                1 -> AngDateTab(d) { openId = it }
                2 -> AngTodayTab(d, showFallen, showFlagged) { openId = it }
                3 -> AngIndexTab(d, showFallen, showFlagged, switches) { openId = it }
                else -> AngAboutTab(d)
            }
        }
    }
}

@Composable
private fun AngSwitches(d: AngData, showFallen: Boolean, showFlagged: Boolean, setFallen: (Boolean) -> Unit, setFlagged: (Boolean) -> Unit) {
    val mains = remember(d) { d.all.filter { it.seeId == 0 } }
    val fallen = remember(mains) { mains.count { it.fallen } }
    val flagged = remember(mains) { mains.count { it.flagged } }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Show fallen angels and demons", Modifier.weight(1f), color = Soft, fontSize = 13.sp)
            Switch(showFallen, setFallen, Modifier.semantics { contentDescription = "Show fallen angels and demons" })
        }
        Text(if (showFallen) "$fallen fallen angels and demons are listed, each marked \"fallen\"." else "$fallen fallen angels and demons are hidden.",
            color = Dim, fontSize = 12.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Show flagged workings (harm, binding, compelling)", Modifier.weight(1f), color = Soft, fontSize = 13.sp)
            Switch(showFlagged, setFlagged, Modifier.semantics { contentDescription = "Show flagged workings (harm, binding, compelling)" })
        }
        Text(if (showFlagged) "$flagged flagged entries are listed, each with a red tag and a warning." else "$flagged flagged entries are hidden.",
            color = if (showFlagged) AngWarn else Dim, fontSize = 12.sp)
    }
}

@Composable
private fun AngTag(text: String, color: Color) {
    Text(text, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(end = 6.dp, top = 2.dp).background(color, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
}

@Composable
private fun AngRow(a: Angels.Angel, open: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().clickable { open(a.id) }.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(a.name, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f, fill = false))
            Spacer(Modifier.width(8.dp))
            if (a.fallen) AngTag("fallen", AngWarn.copy(alpha = 0.7f))
            if (a.flagged) AngTag("flagged", AngWarn)
        }
        val sum = angSummary(a)
        Text(listOf(sum, "p. ${a.page}").filter { it.isNotBlank() }.joinToString(" · "), color = Soft, fontSize = 12.sp, maxLines = 2)
    }
}

@Composable
private fun AngFindTab(d: AngData, showFallen: Boolean, showFlagged: Boolean, switches: @Composable () -> Unit, open: (Int) -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    var chosenStr by rememberSaveable { mutableStateOf("") }
    val chosen = remember(chosenStr) { angChosenOf(chosenStr) }
    val vis = remember(d, showFallen, showFlagged) { Angels.visible(d.all, showFallen, showFlagged) }
    val hits = remember(vis, q, chosen) { Angels.search(vis, q, chosen) }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "q") {
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true, label = { Text("Name or spelling, e.g. Raphael") },
                trailingIcon = { ClearButton(q) { q = "" } })
        }
        item(key = "sw") { switches() }
        Angels.FILTERS.forEach { (label, _) ->
            item(key = "f:$label") {
                val vals = remember(vis, label) { Angels.facet(vis, label) }
                if (vals.isNotEmpty()) Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(label, color = Gold, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 6.dp))
                    vals.forEach { v ->
                        val on = chosen[label] == v
                        FilterChip(on, { chosenStr = angChosenStr(if (on) chosen - label else chosen + (label to v)) }, { Text(v, fontSize = 12.sp) }, Modifier.padding(2.dp))
                    }
                }
            }
        }
        item(key = "count") {
            Text("${hits.size} of ${vis.size} entries" + if (chosen.isNotEmpty()) " · filters: " + chosen.entries.joinToString(", ") { "${it.key} ${it.value}" } else "",
                Modifier.padding(16.dp, 8.dp), color = Dim, fontSize = 12.sp)
            if (chosen.isNotEmpty()) TextButton({ chosenStr = "" }, Modifier.padding(horizontal = 8.dp)) { Text("Clear the filters") }
        }
        if (hits.isEmpty()) item(key = "none") { EmptyLine("No entry matches. The book may spell the name another way, or the entry may be hidden by the switches above.") }
        items(hits, key = { it.id }) { a -> AngRow(a, open) }
        item(key = "foot") { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AngRuleCard(r: Angels.Rule, d: AngData, open: (Int) -> Unit, width: androidx.compose.ui.unit.Dp? = null) {
    val mod = (if (width != null) Modifier.width(width) else Modifier.fillMaxWidth()).padding(end = 8.dp, top = 6.dp)
        .border(1.dp, Gold.copy(alpha = 0.45f), RoundedCornerShape(10.dp)).padding(10.dp)
    Column(mod) {
        r.names.forEach { n ->
            val a = remember(d, n) { Angels.byName(d.all, n) }
            Text(n, color = if (a != null) Gold else Ink, fontSize = 16.sp, modifier = if (a != null) Modifier.clickable { open(a.id) } else Modifier)
        }
        SelectionContainer { Column {
            Text(r.text, color = Ink, fontSize = 13.sp)
            if (r.extra.isNotBlank()) Text(r.extra, color = Soft, fontSize = 12.sp)
            Text(r.source + " · p. " + r.page, color = Dim, fontSize = 11.sp)
        } }
    }
}

@Composable
private fun AngDateTab(d: AngData, open: (Int) -> Unit) {
    val ctx = LocalContext.current
    var epochDay by rememberSaveable { mutableLongStateOf(LocalDate.now().toEpochDay()) }
    val date = LocalDate.ofEpochDay(epochDay)
    val res = remember(d, epochDay) { Angels.forDate(d.rules, d.logged, date) }
    val weekdaysDiffer = remember(res) { res.weekday.map { it.names.firstOrNull() ?: "" }.distinct().size > 1 }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "pick") {
            Section("Angel for a date", Gold) {
                Text("${Angels.WEEKDAYS[date.dayOfWeek.value - 1]}, ${date.dayOfMonth} ${Angels.MONTHS[date.monthValue - 1]} ${date.year}", color = Ink, fontSize = 18.sp, fontFamily = TitleFont)
                Text("Pick any date by hand; nothing about you is read or kept.", color = Dim, fontSize = 12.sp)
                Row {
                    TextButton({
                        android.app.DatePickerDialog(ctx, { _, y, m, dd -> epochDay = LocalDate.of(y, m + 1, dd).toEpochDay() }, date.year, date.monthValue - 1, date.dayOfMonth).show()
                    }) { Text("Choose a date") }
                    TextButton({ epochDay = LocalDate.now().toEpochDay() }) { Text("Today") }
                }
            }
        }
        item(key = "rule") {
            Section("The guardian table (pp. 87-90)", Gold) {
                Text("The book's rule: find the five-day range in the table of the 72; the record also keeps each entry's own dates.", color = Soft, fontSize = 13.sp)
                if (res.table.isEmpty()) Text("The table gives no angel for this date.", color = Dim, fontSize = 13.sp)
                res.table.forEach { AngRuleCard(it, d, open) }
            }
        }
        if (res.entries.isNotEmpty() && !res.differ) item(key = "agree") {
            Section("The entries agree", Gold) {
                res.entries.forEach { AngRuleCard(it, d, open) }
            }
        }
        if (res.differ || res.logged.isNotEmpty()) item(key = "differ") {
            Section("Sources differ", Gold) {
                Text("Each source as the record gives it; none is chosen.", color = Dim, fontSize = 12.sp)
                if (res.differ) Row(Modifier.horizontalScroll(rememberScrollState())) {
                    res.table.forEach { AngRuleCard(it, d, open, 200.dp) }
                    res.entries.forEach { AngRuleCard(it, d, open, 200.dp) }
                }
                SelectionContainer { Column {
                    res.logged.forEach { Text("The record notes: " + it.text, color = Ink, fontSize = 13.sp, modifier = Modifier.padding(top = 8.dp)) }
                } }
            }
        }
        item(key = "weekday") {
            Section("Angels of the weekday", Gold) {
                if (weekdaysDiffer) Text("Sources differ: each list as printed, side by side.", color = Dim, fontSize = 12.sp)
                Row(Modifier.horizontalScroll(rememberScrollState())) { res.weekday.forEach { AngRuleCard(it, d, open, 200.dp) } }
            }
        }
        item(key = "month") { Section("Angel of the month (p. 149)", Gold) { res.month.forEach { AngRuleCard(it, d, open) } } }
        item(key = "years") {
            Section("Rulers of the year", Gold) {
                Text("Olympian spirits by the reign table, and Rudolf Steiner's eras of the Archangels, as the book prints them.", color = Soft, fontSize = 13.sp)
                (res.olympian + res.steiner).forEach { AngRuleCard(it, d, open) }
                if (res.olympian.isEmpty() && res.steiner.isEmpty()) Text("No reign or era in the record covers ${date.year}.", color = Dim, fontSize = 13.sp)
            }
        }
        item(key = "foot") { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AngTodayTab(d: AngData, showFallen: Boolean, showFlagged: Boolean, open: (Int) -> Unit) {
    val today = remember { LocalDate.now() }
    val planet = remember(today) { DAY_RULER[today.dayOfWeek] ?: "" }
    val vis = remember(d, showFallen, showFlagged) { Angels.visible(d.all, showFallen, showFlagged) }
    val t = remember(vis, d, today, planet) { Angels.today(vis, d.rules, today, planet) }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "head") {
            OrnateWrap(Gold, Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text("${t.weekdayName}, ${today.dayOfMonth} ${t.monthName}", color = Ink, fontSize = 20.sp, fontFamily = TitleFont)
                    Text("Day of ${t.planet} (the app's day-ruler table). Angels the record ties to this weekday, month and planet.", color = Soft, fontSize = 13.sp)
                }
            }
        }
        item(key = "wr") {
            Section("${t.weekdayName}: the day tables", Gold) {
                Row(Modifier.horizontalScroll(rememberScrollState())) { t.weekdayRules.forEach { AngRuleCard(it, d, open, 200.dp) } }
            }
        }
        item(key = "mr") { Section("${t.monthName}: the monthly table", Gold) { t.monthRules.forEach { AngRuleCard(it, d, open) } } }
        listOf("Entries naming ${t.weekdayName}" to t.byWeekday, "Entries naming ${t.monthName}" to t.byMonth, "Entries of ${t.planet}" to t.byPlanet).forEach { (title, list) ->
            item(key = "h:$title") { Text("$title (${list.size})", Modifier.padding(16.dp, 12.dp, 16.dp, 2.dp), color = Gold, fontSize = 15.sp, fontFamily = TitleFont) }
            if (list.isEmpty()) item(key = "e:$title") { EmptyLine("None shown.") }
            items(list, key = { "$title:${it.id}" }) { a -> AngRow(a, open) }
        }
        item(key = "foot") { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AngIndexTab(d: AngData, showFallen: Boolean, showFlagged: Boolean, switches: @Composable () -> Unit, open: (Int) -> Unit) {
    var which by rememberSaveable { mutableStateOf(Angels.INDEXES.first().first) }
    val vis = remember(d, showFallen, showFlagged) { Angels.visible(d.all, showFallen, showFlagged) }
    val groups = remember(vis, which) { Angels.index(vis, which) }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "pick") {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                Angels.INDEXES.forEach { (label, _) -> FilterChip(which == label, { which = label }, { Text(label, fontSize = 12.sp) }, Modifier.padding(2.dp)) }
            }
        }
        item(key = "sw") { switches() }
        item(key = "note") {
            Text("Built only from the values the record gives each entry; an entry with none is not listed here.", Modifier.padding(16.dp, 6.dp), color = Dim, fontSize = 12.sp)
        }
        if (groups.isEmpty()) item(key = "none") { EmptyLine("No entry carries a value for this index.") }
        groups.forEach { (value, list) ->
            item(key = "g:$which:$value") {
                Text("$value (${list.size})", Modifier.padding(16.dp, 14.dp, 16.dp, 2.dp), color = Gold, fontSize = 16.sp, fontFamily = TitleFont)
            }
            items(list, key = { "a:$which:$value:${it.id}" }) { a -> AngRow(a, open) }
        }
        item(key = "foot") { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AngPage(core: CoreDb, d: AngData, id: Int, showFlagged: Boolean, open: (Int) -> Unit) {
    val a = remember(d, id) { d.all.firstOrNull { it.id == id } }
    if (a == null) { EmptyLine("This entry is not in the angel tables."); return }
    var corr by remember(id) { mutableStateOf<List<Angels.Corr>>(emptyList()) }
    var invokes by remember(id) { mutableStateOf<List<Angels.Invoke>>(emptyList()) }
    var triads by remember(id) { mutableStateOf<List<ArsSacra.Triad>>(emptyList()) }
    var books by remember(id) { mutableStateOf<List<ArsSacra.Passage>?>(null) }
    LaunchedEffect(id) {
        val got = withContext(Dispatchers.IO) {
            runCatching { Triple(Angels.corr(core, id), Angels.invokes(core, id), if (a.shemNumbers.isEmpty()) emptyList() else ArsSacra.triads(core).filter { it.n in a.shemNumbers }) }.getOrNull()
        }
        corr = got?.first ?: emptyList(); invokes = got?.second ?: emptyList(); triads = got?.third ?: emptyList()
        books = withContext(Dispatchers.IO) {
            runCatching { ArsSacra.inYourBooks(core, a.name, 120).filter { !it.source.contains(ANG_BOOK, ignoreCase = true) }.take(20) }.getOrDefault(emptyList())
        }
    }
    val logged = remember(d, a) { d.logged.filter { x -> x.names.any { it.equals(a.name, ignoreCase = true) } } }
    val shownCorr = corr.filter { showFlagged || !it.flagged }
    val hiddenCorr = corr.size - shownCorr.size
    val shownInvokes = invokes.filter { showFlagged || !it.flagged }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "head") {
            OrnateWrap(Gold, Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                SelectionContainer { Column(Modifier.padding(12.dp)) {
                    Text(a.name, color = Ink, fontSize = 22.sp, fontFamily = TitleFont)
                    if (a.variants.isNotBlank()) Text("(${a.variants})", color = Soft, fontSize = 13.sp)
                    Text(listOf(a.kind, if (a.recordKind != a.kind) "the record says: ${a.recordKind}" else "").filter { it.isNotBlank() }.joinToString(" · "), color = Soft, fontSize = 13.sp)
                } }
            }
        }
        if (a.fallen || a.flagged) item(key = "warn") {
            Section(if (a.flagged) "Flagged" else "Fallen angel or demon", AngWarn) {
                SelectionContainer {
                    Text(if (a.flagged) "Warning: a flagged working. What the source says it does: ${a.flagNote.ifBlank { "it is aimed at harming, binding or compelling" }}."
                        else a.flagNote.ifBlank { "Recorded as the book describes it." }, color = AngWarn, fontSize = 13.sp)
                }
            }
        }
        item(key = "book") {
            Section("What the book gives", Gold) {
                SelectionContainer { Column {
                    Text(Angels.values(a.governs).firstOrNull() ?: "", color = Ink, fontSize = 15.sp, lineHeight = 22.sp)
                    Spacer(Modifier.height(8.dp))
                    KV("Rank", angPretty(a.rank)); KV("Choir", angPretty(a.choir))
                    KV("Also governs", Angels.values(a.governs).drop(1).joinToString("; "))
                    KV("Planet", angPretty(a.planet)); KV("Sign", angPretty(a.sign)); KV("Day", angPretty(a.day)); KV("Hour", angPretty(a.hour))
                    KV("Month", angPretty(a.month)); KV("Element", angPretty(a.element)); KV("Direction", angPretty(a.direction)); KV("Heaven", angPretty(a.heaven))
                    KV("Sephirah", angPretty(a.sephirah)); KV("Tarot trump", angPretty(a.tarot)); KV("Lunar mansion", angPretty(a.mansion))
                    KV("One of the 72", a.shemNumbers.joinToString(", ") { "no. $it" })
                    KV("Invoked for", Angels.values(a.purpose).joinToString("; "))
                    Text("${a.source}, p. ${a.page}", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                } }
            }
        }
        if (a.seeId != 0) item(key = "see") {
            TextButton({ open(a.seeId) }, Modifier.padding(horizontal = 12.dp)) { Text("Open the main entry for ${a.name}") }
        }
        if (triads.isNotEmpty()) item(key = "triad") {
            Section("Hebrew triad", Gold) {
                SelectionContainer { Column {
                    triads.forEach { t ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${t.n}", Modifier.width(36.dp), color = Gold, fontSize = 15.sp)
                            Text(t.normalized, Modifier.width(86.dp), color = Ink, fontSize = 26.sp, fontFamily = FontFamily.Serif, style = TextStyle(textDirection = TextDirection.Rtl))
                            Text(listOf(t.translit, if (t.angel.isNotBlank()) "the lab's name: ${t.angel}" else "").filter { it.isNotBlank() }.joinToString(" · "), color = Ink, fontSize = 13.sp)
                        }
                    }
                    Text("Consonants only, from the lab's triad table; paired with this entry by number (the order of the book's birth-date table), which needs checking.",
                        color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                } }
            }
        }
        if (corr.isNotEmpty()) item(key = "corr") {
            Section("As the record gives it", Gold) {
                SelectionContainer { Column {
                    shownCorr.forEach { c ->
                        Text(c.key, color = Soft, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                        Text(c.value, color = Ink, fontSize = 14.sp)
                        if (c.flagged) Text("Warning: a flagged use (harm, binding or compelling), kept so that you can recognise it.", color = AngWarn, fontSize = 12.sp)
                        Text("p. ${c.page}", color = Dim, fontSize = 11.sp)
                    }
                    if (hiddenCorr > 0) Text("$hiddenCorr flagged lines are hidden (Show flagged workings is off).", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                } }
            }
        }
        if (logged.isNotEmpty()) item(key = "differ") {
            Section("Sources differ", Gold) {
                SelectionContainer { Column { logged.forEach { Text(it.text, color = Ink, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) } } }
            }
        }
        item(key = "invoke") {
            Section("Invoke", Gold) {
                if (invokes.isEmpty()) Text("The record gives no ritual entry for ${a.name}.", color = Dim, fontSize = 13.sp)
                else if (shownInvokes.isEmpty()) Text("The record's ritual entry for ${a.name} is flagged and hidden (Show flagged workings is off).", color = Dim, fontSize = 13.sp)
                SelectionContainer { Column {
                    shownInvokes.forEach { v ->
                        Text(v.ritual, color = Ink, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp))
                        if (v.flagged) Text("Warning: a flagged working. What the source says it does: ${v.purpose}.", color = AngWarn, fontSize = 13.sp)
                        else if (v.purpose.isNotBlank()) Text(v.purpose, color = Soft, fontSize = 13.sp)
                        v.steps.forEachIndexed { i, s -> Text("${i + 1}. $s", color = Ink, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 4.dp)) }
                        if (v.cautions.isNotBlank()) Text("Cautions: ${v.cautions}", color = if (v.flagged) AngWarn else Soft, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        Text("Steps restated by the record, pp. ${v.page}", color = Dim, fontSize = 11.sp)
                    }
                } }
            }
        }
        item(key = "books") {
            Section("In your other books", Gold) {
                val b = books
                when {
                    a.name.length < 3 -> Text("The name is too short to look for in the books.", color = Dim, fontSize = 13.sp)
                    b == null -> Text("Looking for \"${a.name}\"…", color = Dim, fontSize = 13.sp)
                    b.isEmpty() -> Text("No other book's text or note names \"${a.name}\".", color = Dim, fontSize = 13.sp)
                    else -> SelectionContainer { Column {
                        Text("Up to 20 passages naming \"${a.name}\": full texts first, then notes mined from the books.", color = Dim, fontSize = 12.sp)
                        b.forEach { p ->
                            Text(p.text, color = Ink, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 8.dp))
                            Text(p.source + if (p.page.isNotBlank()) ", p. ${p.page}" else ", no page given", color = Soft, fontSize = 12.sp)
                        }
                    } }
                }
            }
        }
        item(key = "foot") { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AngAboutTab(d: AngData) {
    val m = d.meta
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "honesty") {
            Text(ANG_HONESTY, Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp), color = Gold, fontSize = 15.sp, fontFamily = TitleFont)
        }
        item(key = "what") {
            Section("What this is", Gold) {
                SelectionContainer { Column {
                    Text("${m["author"] ?: "Richard Webster"}, ${m["title"] ?: ANG_BOOK} (Llewellyn 2009): an A-to-Z of angels from Jewish, Christian, Islamic, Zoroastrian, " +
                        "Gnostic and magical sources. The book is in copyright, so the entries are the record's own restatements, with names, spellings, numbers and pages exact. " +
                        "A value the record does not give is left empty, never filled in.", color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
                    m["rights"]?.let { Text(it, color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) }
                } }
            }
        }
        item(key = "counts") {
            Section("In this build", Gold) {
                SelectionContainer { Column {
                    KV("Entries", m["count.angel"] ?: ""); KV("Main entries", m["count.main"] ?: ""); KV("Rules", m["count.rule"] ?: "")
                    KV("Correspondences", m["count.corr"] ?: ""); KV("Ritual links", m["count.invoke"] ?: ""); KV("Disagreements", d.logged.size.toString())
                    KV("Record", m["archive_id"] ?: "")
                } }
            }
        }
        item(key = "left") {
            Section("Left out, and why", Gold) {
                SelectionContainer { Column {
                    Text("Not shown: ${m["withheld"] ?: "nothing recorded"}.", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
                    Text("Fallen angels and demons are recorded as the book describes them and hidden until you turn them on; entries the record flags as coercive follow \"Show flagged workings\".",
                        color = Soft, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 6.dp))
                    Text("The date tab never reads your birth data: you choose the date.", color = Soft, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                    m["safety"]?.takeIf { it.isNotBlank() }?.let { Text("The record's safety notes: $it", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp)) }
                } }
            }
        }
        item(key = "tail") { Tailpiece(0, Gold, Modifier.fillMaxWidth().padding(vertical = 16.dp)) }
    }
}
