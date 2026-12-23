package net.magnum.suite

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.ArsSacra
import net.magnum.core.AstroEngine
import net.magnum.core.CoreDb
import net.magnum.core.Kemet
import net.magnum.core.PlanetaryHour
import net.magnum.core.SIGNS
import net.magnum.core.Settings
import net.magnum.ui.*
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private val KM_TABS = listOf("Today", "Ceremonies", "Calendar", "Hours", "Neteru", "Tables", "About")
private val KemetRed = Color(0xFFC62828)
private val KM_HM = DateTimeFormatter.ofPattern("h:mm a")
private val KM_DAY = DateTimeFormatter.ofPattern("EEE d MMM yyyy")
private val KM_CATEGORY = linkedMapOf("Heb" to "Hebu (festivals)", "devotion" to "Devotions and offerings", "purification" to "Purifications and anointings",
    "consecration" to "Consecrations", "invoking" to "Invocations", "hymn" to "Hymns", "practice" to "Practices", "amulet" to "Amulets",
    "protection" to "Protection", "thaumaturgy" to "Healing gesture", "execration" to "Execration", "other" to "Other rites and descriptions",
    "memoir" to "Reported (memoir)")

/** What the app computes for this moment; each part null when it could not be computed, with the reason in [missing]. */
private data class KmNow(val now: ZonedDateTime, val sunLon: Double?, val elong: Double?, val hour: PlanetaryHour?, val hours: List<PlanetaryHour>,
                         val noon: ZonedDateTime?, val lunar: Kemet.LunarMonth?, val lunarNext: List<Pair<ZonedDateTime, Kemet.Upcoming>>, val missing: List<String>)

private fun kmCompute(times: List<Kemet.TimeRow>, now: ZonedDateTime): KmNow {
    val eng = AstroEngine(); val miss = mutableListOf<String>()
    val t = eng.time(now)
    val sun = runCatching { eng.longitude("Sun", t) }.getOrNull()
    val el = runCatching { ((eng.longitude("Moon", t) - eng.longitude("Sun", t)) % 360.0 + 360.0) % 360.0 }.getOrNull()
    if (sun == null) miss += "the Sun's longitude"
    if (el == null) miss += "the Moon's elongation"
    val hours = runCatching {
        val sr = eng.sunEvent(now.toLocalDate(), true)
        eng.planetaryHours(if (now.isBefore(sr)) now.toLocalDate().minusDays(1) else now.toLocalDate())
    }.getOrDefault(emptyList())
    val hour = hours.lastOrNull { !now.isBefore(it.start) && now.isBefore(it.end) }
    if (hours.isEmpty()) miss += "sunrise and sunset at your place (the hours)"
    val noon = runCatching { eng.sunTransit(hours.firstOrNull()?.start?.toLocalDate() ?: now.toLocalDate()) }.getOrNull()
    val heliacal = Kemet.ofKind(times, "observance").firstOrNull { it.name.contains("Sopdet") && it.startMd.isNotBlank() }?.let { Kemet.md(it.startMd) }
    val lunar = if (heliacal == null) null else runCatching { Kemet.lunarMonth(eng, now, heliacal) }.getOrNull()
    if (lunar == null) miss += "the lunar month (needs the printed rising of Sopdet and the New Moons)"
    val next = runCatching { Kemet.lunarUpcoming(eng, now, times) }.getOrDefault(emptyList())
    if (next.isEmpty()) miss += "the next New and Full Moon"
    return KmNow(now, sun, el, hour, hours, noon, lunar, next, miss)
}

@Composable
fun KemetScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val core = remember { CoreDb.get(ctx) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var openRite by rememberSaveable { mutableStateOf<Int?>(null) }
    var openDeity by rememberSaveable { mutableStateOf<Int?>(null) }
    var openTable by rememberSaveable { mutableStateOf<Int?>(null) }
    val anyOpen = openRite != null || openDeity != null || openTable != null
    androidx.activity.compose.BackHandler(enabled = anyOpen) { openRite = null; openDeity = null; openTable = null }
    LaunchedEffect(Unit) {   // opened from a search hit
        SearchOpen.kemetRite.value?.let { openRite = it; SearchOpen.kemetRite.value = null }
        SearchOpen.kemetDeity.value?.let { openDeity = it; SearchOpen.kemetDeity.value = null } }
    var loaded by remember { mutableStateOf(false) }
    val data by produceState<Kemet.Data?>(null) {
        value = withContext(Dispatchers.IO) { runCatching { Kemet.load(core) }.getOrNull() }
        loaded = true
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("Kemet", "Clark's temple calendar, hours and ceremonies: what the book assigns", Gold) {
            if (anyOpen) { openRite = null; openDeity = null; openTable = null } else back()
        }
        val d = data
        val r = openRite; val g = openDeity; val tb = openTable
        when {
            !loaded -> Text("Opening…", Modifier.padding(16.dp), color = Dim)
            d == null -> EmptyLine("The Kemet tables are not in this build of the database (tools/gen_kemet.py adds them from the record of Clark's book).")
            r != null -> d.rites.firstOrNull { it.id == r }?.let { KmRitePage(it) } ?: EmptyLine("This rite is not in the record.")
            g != null -> d.deities.firstOrNull { it.id == g }?.let { KmDeityPage(core, it) } ?: EmptyLine("This Neter is not in the record.")
            tb != null -> d.tables.firstOrNull { it.id == tb }?.let { KmTablePage(it) } ?: EmptyLine("This table is not in the record.")
            else -> {
                KemetHeaderArt()   // art skin: the nine painted Neteru with the winged scarab (decorative)
                ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = Color.Transparent) {
                    KM_TABS.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) }
                }
                when (tab) {
                    0 -> KmTodayTab(d) { openRite = it }
                    1 -> KmCeremoniesTab(d) { openRite = it }
                    2 -> KmCalendarTab(d)
                    3 -> KmHoursTab(d)
                    4 -> KmNeteruTab(d) { openDeity = it }
                    5 -> KmTablesTab(d) { openTable = it }
                    else -> KmAboutTab(d)
                }
            }
        }
    }
}

// ---------------- small parts

@Composable
private fun KmChip(text: String = Kemet.UNSURE, color: Color = Gold) {
    Text(text, color = color, fontSize = 11.sp,
        modifier = Modifier.padding(top = 3.dp).border(1.dp, color.copy(alpha = 0.7f), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
}

/** One thing the book assigns: a heading, what it says, where, and (when the record is unsure of it) the chip with the record's words. */
@Composable
private fun KmLine(title: String, body: String, page: String, unsure: String = "", app: String = "") {
    Column(Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
        Text(title, color = Gold, fontSize = 13.sp)
        if (body.isNotBlank()) Text(body, color = Ink, fontSize = 15.sp, lineHeight = 21.sp)
        if (page.isNotBlank()) Text(page, color = Soft, fontSize = 12.sp)
        if (app.isNotBlank()) Text(app, color = Dim, fontSize = 12.sp)
        if (unsure.isNotBlank()) { KmChip(); Text(unsure, color = Dim, fontSize = 12.sp) }
    }
}

private fun kmPage(r: Kemet.TimeRow) = Kemet.pageLabel(r.page, r.bookPage)

// ---------------- Today

@Composable
private fun KmTodayTab(d: Kemet.Data, openRite: (Int) -> Unit) {
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(60_000); tick++ } }
    val now by produceState<KmNow?>(null, tick) { value = withContext(Dispatchers.Default) { runCatching { kmCompute(d.times, ZonedDateTime.now(Settings.current.zone)) }.getOrNull() } }
    val n = now
    if (n == null) { Text("Reading the Sun and Moon…", Modifier.padding(16.dp), color = Dim); return }
    val today = n.now.toLocalDate()
    val rule = d.times.filter { it.kind == "rule" }
    fun ruleAt(page: String) = rule.firstOrNull { it.page == page }
    val tropSign = n.sunLon?.let { SIGNS[(it / 30.0).toInt().coerceIn(0, 11)] }
    val trop = tropSign?.let { Kemet.seasonOfSign(d.times, it) }
    val sid = Kemet.seasonByDate(d.times, today, true)
    val heb = Kemet.ofKind(d.times, "heb")
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "head") {
            OrnateWrap(Gold, Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                Column(Modifier.padding(12.dp)) {
                    Text(n.now.format(KM_DAY) + " · " + n.now.format(KM_HM), color = Ink, fontSize = 18.sp, fontFamily = TitleFont)
                    Text("What Clark's system assigns to this day and hour, by the book's own rules. Each line gives its page; the app's arithmetic is named where it is used.",
                        color = Soft, fontSize = 12.sp)
                }
            }
        }
        item(key = "season") {
            Section("Ceremony season", Gold) {
                SelectionContainer { Column {
                    val r155 = ruleAt("155")
                    if (r155 != null) Text("The book: ${r155.detail} (${kmPage(r155)})", color = Dim, fontSize = 12.sp)
                    if (trop != null) {
                        val m = Kemet.detailMap(trop)
                        KmLine("By the Sun's tropical sign (computed: Sun at ${"%.1f".format(n.sunLon ?: 0.0)}°, ${trop.sign})",
                            "Season of ${trop.deity} · ${m["Egyptian season"] ?: ""} · solar month ${trop.egyptian} · ${m["Greek/Coptic month"] ?: ""}",
                            "Table 13, " + kmPage(trop), trop.unsure)
                    } else KmLine("By the Sun's tropical sign", "Not computed: the Sun's place could not be read.", "")
                    if (sid != null) {
                        KmLine("By Table 13's printed sidereal dates", "Season of ${sid.deity} (${sid.sign}), from ${Kemet.detailMap(sid)["sidereal ingress"] ?: sid.altMd}",
                            "Table 13, " + kmPage(sid), sid.unsure,
                            "These are the dates as the table prints them. The Sun's true entry into the constellation this year, with its New and Full Moon, is worked out below under \"Worked out for your place\".")
                    }
                    val ingress = Kemet.seasons(d.times).filter { Kemet.md(it.startMd)?.let { m -> m.monthValue == today.monthValue && m.dayOfMonth == today.dayOfMonth } == true ||
                        Kemet.md(it.altMd)?.let { m -> m.monthValue == today.monthValue && m.dayOfMonth == today.dayOfMonth } == true }
                    ingress.forEach { KmLine("Today is a printed ingress date", "The Sun's ingress into ${it.sign}: the Iru ceremony of ${it.deity} may be held (Table 13)", "Table 13, " + kmPage(it), it.unsure) }
                    val seasonSigns = listOfNotNull(trop?.sign, sid?.sign).distinct()
                    seasonSigns.forEach { sg ->
                        heb.firstOrNull { it.sign == sg }?.let { h ->
                            KmLine("The season's Heb (Table 20) · $sg", "${h.name} (${h.egyptian}), for ${h.deity}: ${Kemet.detailMap(h)["service"] ?: ""}", "Table 20, " + kmPage(h), h.unsure)
                        }
                        d.rites.firstOrNull { it.category == "seasonal" && it.season == sg }?.let { rt ->
                            TextButton({ openRite(rt.id) }) { Text("Open: ${rt.name}") }
                        }
                    }
                    Kemet.ofKind(d.times, "program_month").firstOrNull { it.ord == today.monthValue }?.let { p ->
                        KmLine("This month in the Suggested Program", p.name + " · " + p.detail, kmPage(p), p.unsure)
                    }
                } }
            }
        }
        item(key = "moon") {
            Section("The Moon", Gold) {
                SelectionContainer { Column {
                    val el = n.elong
                    if (el == null) KmLine("Lunar day (Table 9)", "Not computed: the Moon's elongation could not be read.", "")
                    else {
                        val day = Kemet.lunarDay(el)
                        val row = Kemet.ofKind(d.times, "lunar_day").firstOrNull { it.ord == day }
                        KmLine("Lunar day $day of 30 (Table 9, elongation ${"%.1f".format(el)}°)",
                            row?.let { "Table 9 gives ${it.value?.toInt() ?: ""}° for day $day" + (if (it.detail.isNotBlank()) ": ${it.detail}" else "") } ?: "",
                            row?.let { kmPage(it) } ?: "", row?.unsure ?: "",
                            "The app's reading of Table 9: day n reaches n × 12° of elongation, counted from the conjunction. The book also says the month is counted from the first visible crescent (p. 86, PDF 120); the app does not compute visibility.")
                        val q = Kemet.lunarQuarter(el)
                        Kemet.ofKind(d.times, "lunar_quarter").firstOrNull { it.ord == q }?.let {
                            KmLine("${it.name} of the Moon (Figure 30)", it.deity, kmPage(it), it.unsure, "The app's reading: quarters of 90° of elongation.")
                        }
                    }
                    val lm = n.lunar
                    if (lm != null) {
                        val row = Kemet.ofKind(d.times, "lunar_month").firstOrNull { it.ord == lm.month }
                        KmLine("Lunar month ${lm.month} (Figure 33)", (row?.name ?: "") + (row?.detail?.takeIf { it.isNotBlank() }?.let { ": $it" } ?: "") +
                            " · since the New Moon of ${lm.since.format(KM_DAY)}", row?.let { kmPage(it) } ?: "", row?.unsure ?: "",
                            "The app's reckoning: month 1 from the first New Moon (conjunction) after Table 13's printed rising of Sopdet; this lunar year began ${lm.yearStart.format(KM_DAY)}, the next (Wag) falls ${lm.nextYearStart.format(KM_DAY)}.")
                    } else KmLine("Lunar month (Figure 33)", "Not computed.", "")
                    n.lunarNext.forEach { (z, u) -> KmLine(u.title, z.format(KM_DAY) + " · " + z.format(KM_HM) + " · " + u.note, u.page, u.unsure) }
                    ruleAt("156")?.let { KmLine("The book's rule for the Moon in a season", it.detail, kmPage(it), it.unsure) }
                } }
            }
        }
        item(key = "hour") {
            Section("The hour", Gold) {
                SelectionContainer { Column {
                    val h = n.hour
                    if (h == null) KmLine("Hour", "Not computed: sunrise and sunset could not be found for your place.", "")
                    else if (h.isDay) {
                        KmLine("Day hour ${h.index} of 12 (${h.start.format(KM_HM)}–${h.end.format(KM_HM)})",
                            "The book names no Neter for each single day hour. It gives the daily hymns by the Sun's station: Khepri at dawn, Ra at noon, Atum in the evening.",
                            Kemet.ofKind(d.times, "day_station").firstOrNull()?.let { kmPage(it) } ?: "", "",
                            "Hours as the book says they are calculated: twelve unequal hours of day and of night (as planetary hours, p. 121, PDF 155).")
                    } else {
                        val nh = h.index - 12
                        val row = Kemet.ofKind(d.times, "night_hour").firstOrNull { it.ord == nh }
                        val m = row?.let { Kemet.detailMap(it) } ?: emptyMap()
                        KmLine("Night hour $nh of 12 (${h.start.format(KM_HM)}–${h.end.format(KM_HM)})",
                            row?.let { "In the Book of Hours vigil: ${it.deity}; recited by the ${m["reciter"] ?: ""}; offering ${m["offering"] ?: ""}" } ?: "",
                            row?.let { kmPage(it) } ?: "", row?.unsure ?: "",
                            "These are the hours of the Book of Hours, the night vigil the book sets in the season of Nut (Pisces); the book does not give them as the deity of every night's hour.")
                    }
                } }
            }
        }
        item(key = "sky") { KmSkySection(d, n) }
        if (n.missing.isNotEmpty()) item(key = "not") { Section("Could not be read now", Gold) { n.missing.forEach { Text("• $it", color = Soft, fontSize = 13.sp) } } }
        item(key = "tail") { Spacer(Modifier.height(24.dp)) }
    }
}

// ---------------- Ceremonies

@Composable
private fun KmCeremoniesTab(d: Kemet.Data, openRite: (Int) -> Unit) {
    val ctx = LocalContext.current
    var showFlagged by rememberSaveable { mutableStateOf(DailyPracticeStore.showFlagged(ctx)) }
    val flagged = d.rites.count { it.flagged }
    val shown = d.rites.filter { showFlagged || !it.flagged }
    val bySeason = SIGNS.map { sg -> sg to shown.filter { it.season == sg } }.filter { it.second.isNotEmpty() }
    val others = shown.filter { it.season.isBlank() }.groupBy { it.category }.toList().sortedBy { (c, _) -> KM_CATEGORY.keys.toList().indexOf(c).let { if (it < 0) 99 else it } }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "switch") {
            Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Show flagged workings (harm, binding, compelling)", color = Soft, fontSize = 13.sp, modifier = Modifier.weight(1f))
                    Switch(showFlagged, { showFlagged = it; DailyPracticeStore.setShowFlagged(ctx, it) })
                }
                Text(if (showFlagged) "$flagged flagged working listed, with a red tag." else "$flagged flagged working hidden. Turn the switch on to see it.",
                    color = if (showFlagged) KemetRed else Dim, fontSize = 12.sp)
                Text("The ceremonies by season (Table 13), then the other rites. Each page restates the record; the spoken words are in your copy at the page given.",
                    color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            }
        }
        bySeason.forEach { (sg, list) ->
            val s = Kemet.seasonOfSign(d.times, sg)
            item(key = "h:$sg") { Text("Season of ${s?.deity ?: ""} · $sg", Modifier.padding(16.dp, 14.dp, 16.dp, 2.dp), color = Gold, fontSize = 16.sp, fontFamily = TitleFont) }
            items(list, key = { "r" + it.id }) { KmRiteRow(it) { openRite(it.id) } }
        }
        others.forEach { (cat, list) ->
            item(key = "c:$cat") { Text(KM_CATEGORY[cat] ?: cat, Modifier.padding(16.dp, 14.dp, 16.dp, 2.dp), color = Gold, fontSize = 16.sp, fontFamily = TitleFont) }
            items(list, key = { "r" + it.id }) { KmRiteRow(it) { openRite(it.id) } }
        }
    }
}

@Composable
private fun KmRiteRow(r: Kemet.Rite, open: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable { open() }.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(r.name, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (r.flagged) Text("flagged", color = Color.White, fontSize = 11.sp,
                modifier = Modifier.padding(start = 6.dp).border(1.dp, KemetRed, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
        }
        Text(listOf(r.timing.takeIf { it != "none stated" } ?: "", Kemet.pageLabel(r.pages, r.bookPages)).filter { it.isNotBlank() }.joinToString(" · "),
            color = Soft, fontSize = 12.sp, maxLines = 2)
        if (r.unsure.isNotEmpty()) KmChip()
    }
}

@Composable
private fun KmRitePage(r: Kemet.Rite) {
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        if (r.flagged) item(key = "warn") {
            Section("Warning: a flagged working", KemetRed) {
                SelectionContainer { Column {
                    Text("The record flags this rite: ${r.flag}. What it is for, as recorded: ${r.purpose}", color = KemetRed, fontSize = 14.sp)
                    Text("Kept so that you can recognise such a working and understand it. The app never puts it in a set, a course or a reminder.", fontSize = 13.sp,
                        modifier = Modifier.padding(top = 6.dp))
                } }
            }
        }
        item(key = "head") {
            OrnateWrap(Gold, Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                SelectionContainer { Column(Modifier.padding(12.dp)) {
                    Text(r.name, color = Ink, fontSize = 21.sp, fontFamily = TitleFont)
                    Text(Kemet.pageLabel(r.pages, r.bookPages) + " · " + Kemet.BOOK, color = Soft, fontSize = 12.sp)
                } }
            }
        }
        item(key = "what") {
            Section("What the book assigns", Gold) {
                SelectionContainer { Column {
                    KV("Purpose", r.purpose)
                    KV("Season", r.season)
                    KV("Timing", r.timing)
                    KV("Place", r.place)
                    KV("Tools and offerings", r.materials.takeIf { it != "none stated" } ?: "")
                    KV("Preparation", r.preparation)
                } }
            }
        }
        if (r.unsure.isNotEmpty()) item(key = "unsure") {
            Section("Unsure in the source record", Gold) {
                SelectionContainer { Column { KmChip(); r.unsure.forEach { Text(it, color = Soft, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp)) } } }
            }
        }
        if (r.steps.isNotEmpty()) item(key = "steps") {
            Section("Steps, as the record restates them", Gold) {
                SelectionContainer { Column {
                    r.steps.forEachIndexed { i, st -> Text("${i + 1}. $st", color = Ink, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(vertical = 3.dp)) }
                } }
            }
        }
        if (r.spoken.isNotEmpty()) item(key = "spoken") {
            Section("The spoken parts", Gold) {
                SelectionContainer { Column {
                    Text("The book is in copyright: only where each spoken part begins is kept here.", color = Dim, fontSize = 12.sp)
                    r.spoken.forEach { a ->
                        Text(a.slot, color = Gold, fontSize = 14.sp, modifier = Modifier.padding(top = 8.dp))
                        if (a.purpose.isNotBlank()) Text(a.purpose, color = Soft, fontSize = 13.sp)
                        if (a.opening.isNotBlank()) Text("Begins: \u201c${a.opening}\u201d" + (if (a.length.isNotBlank()) " · ${a.length}" else ""), color = Ink, fontSize = 14.sp)
                        Text("The full words are on " + Kemet.pageLabel(a.page, a.bookPage) + " of your copy.", color = Soft, fontSize = 12.sp)
                    }
                } }
            }
        }
        if (r.words.isNotEmpty()) item(key = "words") {
            Section("Egyptian words as printed", Gold) {
                SelectionContainer { Column { r.words.forEach { Text(it, color = Ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp)) } } }
            }
        }
        val book = r.cautions.filter { !it.contains("the app") }
        val app = r.cautions.filter { it.contains("the app") }
        if (r.cautions.isNotEmpty() || r.hazard.isNotBlank() || r.substitute.isNotBlank()) item(key = "cautions") {
            Section("Cautions", Gold) {
                SelectionContainer { Column {
                    book.forEach { Text("• $it", color = Ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp)) }
                    if (app.isNotEmpty()) Text("Added by the app (${Kemet.APP_CAUTION}):", color = Gold, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                    app.forEach { Text("• $it", color = Soft, fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp)) }
                    if (r.hazard.isNotBlank()) KV("Hazards noted", r.hazard)
                    if (r.substitute.isNotBlank()) KV("Substitute", r.substitute)
                } }
            }
        }
        if (r.notes.isNotBlank() || r.withheld.isNotBlank()) item(key = "notes") {
            Section("Record notes", Gold) {
                SelectionContainer { Column {
                    if (r.notes.isNotBlank()) Text(r.notes, color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
                    if (r.withheld.isNotBlank()) Text("Withheld: ${r.withheld}", color = Dim, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                } }
            }
        }
        item(key = "tail") { Tailpiece(1, Gold, Modifier.fillMaxWidth().padding(vertical = 12.dp)) }
    }
}

// ---------------- Calendar

@Composable
private fun KmCalendarTab(d: Kemet.Data) {
    val today = remember { LocalDate.now(Settings.current.zone) }
    val printed = remember(d) { Kemet.upcoming(d.times, today, 120) }
    val lunar by produceState<List<Kemet.Upcoming>>(emptyList()) {
        value = withContext(Dispatchers.Default) { runCatching { Kemet.lunarUpcoming(AstroEngine(), ZonedDateTime.now(Settings.current.zone), d.times).map { it.second } }.getOrDefault(emptyList()) }
    }
    val next = remember(printed, lunar) { (printed + lunar).sortedBy { it.date } }
    val heb = Kemet.ofKind(d.times, "heb")
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "nexthead") { Text("Next observances (120 days)", Modifier.padding(16.dp, 12.dp, 16.dp, 2.dp), color = Gold, fontSize = 16.sp, fontFamily = TitleFont) }
        item(key = "nextnote") {
            Text("From the book's printed dates (Table 13, Figure 36, the Suggested Program, dated rules), and the next New Moon, lunar day 8 and Full Moon computed by the app.",
                Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp)
        }
        items(next.withIndex().toList(), key = { "n" + it.index }) { (_, u) ->
            SelectionContainer { Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                val days = Kemet.daysBetween(today, u.date)
                Text(u.date.format(KM_DAY) + if (days == 0L) " · today" else " · in $days days", color = Soft, fontSize = 12.sp)
                Text(u.title, color = Ink, fontSize = 15.sp)
                if (u.note.isNotBlank()) Text(u.note, color = Dim, fontSize = 12.sp, maxLines = 3)
                Text(u.page, color = Dim, fontSize = 11.sp)
                if (u.unsure.isNotBlank()) { KmChip(); Text(u.unsure, color = Dim, fontSize = 11.sp, maxLines = 3) }
            } }
        }
        item(key = "seasonhead") { Text("The twelve ceremony seasons (Table 13)", Modifier.padding(16.dp, 16.dp, 16.dp, 2.dp), color = Gold, fontSize = 16.sp, fontFamily = TitleFont) }
        items(Kemet.ofKind(d.times, "season"), key = { "s" + it.id }) { s ->
            val m = Kemet.detailMap(s)
            Section(if (s.sign.isBlank()) s.name else "${s.sign} · season of ${s.deity}", Gold) {
                SelectionContainer { Column {
                    m.forEach { (k, v) -> KV(k, v) }
                    heb.firstOrNull { it.sign == s.sign && s.sign.isNotBlank() }?.let { h ->
                        KV("Heb (Table 20)", "${h.name} (${h.egyptian})")
                    }
                    Text("Table 13, " + kmPage(s), color = Dim, fontSize = 11.sp)
                    if (s.unsure.isNotBlank()) { KmChip(); Text(s.unsure, color = Dim, fontSize = 11.sp) }
                } }
            }
        }
        item(key = "hebhead") { Text("The twelve Hebu (Table 20)", Modifier.padding(16.dp, 16.dp, 16.dp, 2.dp), color = Gold, fontSize = 16.sp, fontFamily = TitleFont) }
        items(heb, key = { "h" + it.id }) { h ->
            val m = Kemet.detailMap(h)
            SelectionContainer { Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text("${h.ord}. ${h.name} · ${h.egyptian}", color = Ink, fontSize = 15.sp)
                Text("${h.sign} · ${h.deity} · ${m["energy dynamic"] ?: ""} · ${m["service"] ?: ""}", color = Soft, fontSize = 12.sp)
                if (!m["recommended for"].isNullOrBlank()) Text("Recommended for, as printed: ${m["recommended for"]}", color = Dim, fontSize = 12.sp)
                Text(kmPage(h), color = Dim, fontSize = 11.sp)
                if (h.unsure.isNotBlank()) { KmChip(); Text(h.unsure, color = Dim, fontSize = 11.sp) }
            } }
        }
        item(key = "solar") {
            Section("The solar (civil) calendar (Table 10)", Gold) {
                SelectionContainer { Column {
                    Kemet.ofKind(d.times, "solar_month").groupBy { it.detail }.forEach { (season, ms) -> KV(season, ms.joinToString(", ") { it.name }) }
                    KV("Epagomenal days", Kemet.ofKind(d.times, "epagomenal_day").joinToString("; ") { it.name })
                    Kemet.ofKind(d.times, "solar_month").firstOrNull()?.let { Text(kmPage(it), color = Dim, fontSize = 11.sp) }
                    Text("The book says this civil calendar no longer keeps step with the Sothic year, and uses the zodiac seasons above to reconcile them.", color = Dim, fontSize = 12.sp)
                } }
            }
        }
        item(key = "lunar") {
            Section("The lunar calendar (Figure 33)", Gold) {
                SelectionContainer { Column {
                    Kemet.ofKind(d.times, "lunar_month").forEach { KV("Month ${it.ord}", it.name + if (it.detail.isNotBlank()) " (${it.detail})" else "") }
                    Kemet.ofKind(d.times, "lunar_month").firstOrNull()?.let { Text(kmPage(it), color = Dim, fontSize = 11.sp) }
                } }
            }
        }
        item(key = "points") {
            Section("Solstices, equinoxes and dated observances", Gold) {
                SelectionContainer { Column {
                    (Kemet.ofKind(d.times, "solar_point") + Kemet.ofKind(d.times, "observance")).forEach { o ->
                        KmLine(o.name, (Kemet.md(o.startMd)?.let { "${it.month.name.lowercase().replaceFirstChar { c -> c.uppercase() }} ${it.dayOfMonth}" } ?: "no date printed") +
                            (if (o.egyptian.isNotBlank()) " · ${o.egyptian}" else ""), kmPage(o), o.unsure)
                    }
                } }
            }
        }
        item(key = "ruleshead") { Text("Every timing rule in the record", Modifier.padding(16.dp, 16.dp, 16.dp, 2.dp), color = Gold, fontSize = 16.sp, fontFamily = TitleFont) }
        items(Kemet.ofKind(d.times, "rule"), key = { "u" + it.id }) { r ->
            SelectionContainer { Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)) {
                Text(r.detail, color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
                Text(r.name + " · " + kmPage(r), color = Dim, fontSize = 11.sp)
            } }
        }
        item(key = "tail") { Spacer(Modifier.height(24.dp)) }
    }
}

// ---------------- Hours

@Composable
private fun KmHoursTab(d: Kemet.Data) {
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { delay(60_000); tick++ } }
    val now by produceState<KmNow?>(null, tick) { value = withContext(Dispatchers.Default) { runCatching { kmCompute(d.times, ZonedDateTime.now(Settings.current.zone)) }.getOrNull() } }
    val n = now
    val night = Kemet.ofKind(d.times, "night_hour")
    val stations = Kemet.ofKind(d.times, "day_station")
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "note") {
            Section("How the book counts the hours", Gold) {
                SelectionContainer { Column {
                    Text("Twelve hours of day from sunrise and twelve of night from sunset, unequal with the seasons (the book: calculated as planetary hours, p. 121, PDF 155). " +
                        "The book names no Neter for each single day hour; for the day it gives the hymns by the Sun's station. The twelve night hours below are those of the " +
                        "Book of Hours vigil, which the book sets in the season of Nut (Pisces).", color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
                    stations.forEach { KV(it.name.replaceFirstChar { c -> c.uppercase() }, it.deity) }
                    stations.firstOrNull()?.let { Text("Praise of Khepri and Praise of Ra, " + kmPage(it), color = Dim, fontSize = 11.sp) }
                    if (n?.noon != null) Text("Today the Sun is on the meridian (noon) at ${n.noon.format(KM_HM)}.", color = Soft, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                } }
            }
        }
        if (n == null) item(key = "wait") { Text("Reading sunrise and sunset…", Modifier.padding(16.dp), color = Dim) }
        else if (n.hours.isEmpty()) item(key = "none") { EmptyLine("Sunrise and sunset could not be found for your place today, so the hours are not shown.") }
        else {
            item(key = "dayhead") { Text("Day hours", Modifier.padding(16.dp, 12.dp, 16.dp, 2.dp), color = Gold, fontSize = 16.sp, fontFamily = TitleFont) }
            items(n.hours.filter { it.isDay }, key = { "d" + it.index }) { h -> KmHourRow(h, h == n.hour, "no Neter printed for this hour", "", "", "") }
            item(key = "nighthead") { Text("Night hours (the Book of Hours)", Modifier.padding(16.dp, 12.dp, 16.dp, 2.dp), color = Gold, fontSize = 16.sp, fontFamily = TitleFont) }
            items(n.hours.filter { !it.isDay }, key = { "n" + it.index }) { h ->
                val row = night.firstOrNull { it.ord == h.index - 12 }
                val m = row?.let { Kemet.detailMap(it) } ?: emptyMap()
                KmHourRow(h, h == n.hour, row?.deity ?: "", row?.let { "Reciter ${m["reciter"] ?: ""} · offering ${m["offering"] ?: ""} · places: ${m["places named"] ?: ""}" } ?: "",
                    row?.let { kmPage(it) } ?: "", row?.unsure ?: "")
            }
        }
        item(key = "tail") { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun KmHourRow(h: PlanetaryHour, current: Boolean, deity: String, detail: String, page: String, unsure: String) {
    val n = if (h.isDay) h.index else h.index - 12
    SelectionContainer {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp)
            .then(if (current) Modifier.border(1.5.dp, Gold, RoundedCornerShape(10.dp)) else Modifier).padding(horizontal = 8.dp, vertical = 6.dp)) {
            Text("${if (h.isDay) "Day" else "Night"} hour $n · ${h.start.format(KM_HM)}–${h.end.format(KM_HM)}" + if (current) " · now" else "",
                color = if (current) Gold else Soft, fontSize = 13.sp)
            Text(deity, color = Ink, fontSize = 15.sp)
            if (detail.isNotBlank()) Text(detail, color = Dim, fontSize = 12.sp)
            if (page.isNotBlank()) Text(page, color = Dim, fontSize = 11.sp)
            if (unsure.isNotBlank()) { KmChip(); Text(unsure, color = Dim, fontSize = 11.sp) }
        }
    }
}

// ---------------- Neteru

@Composable
private fun KmNeteruTab(d: Kemet.Data, openDeity: (Int) -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    val list = remember(q, d) { val t = q.trim(); if (t.isEmpty()) d.deities else d.deities.filter { it.name.contains(t, true) || it.principle.contains(t, true) || it.function.contains(t, true) } }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "search") {
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true, label = { Text("Search the Neteru") },
                trailingIcon = { ClearButton(q) { q = "" } })
        }
        if (list.isEmpty()) item(key = "empty") { EmptyLine("No Neter in the record matches \"${q.trim()}\".") }
        items(list, key = { "g" + it.id }) { g ->
            Row(Modifier.fillMaxWidth().clickable { openDeity(g.id) }.padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                // art skin: the painted statuette for the nine Neteru painted as statuettes, else the devotional image painted for this Neter
                if (!DeityStatue(g.name, 52.dp, Modifier.padding(end = 10.dp))) NeterThumb(g.name, 52.dp, Modifier.padding(end = 10.dp))
                Column(Modifier.weight(1f)) {
                Text(g.name, color = Ink, fontSize = 15.sp)
                Text(listOf(g.family, listOf(g.principle, g.function).filter { it.isNotBlank() }.joinToString(" / "), g.sources).filter { it.isNotBlank() }.joinToString(" · "),
                    color = Soft, fontSize = 12.sp, maxLines = 2)
                }
            }
        }
    }
}

@Composable
private fun KmDeityPage(core: CoreDb, g: Kemet.Deity) {
    val term = g.name.trim()
    var books by remember(g.id) { mutableStateOf<List<ArsSacra.Passage>?>(null) }
    LaunchedEffect(g.id) {
        books = if (term.length < 4) emptyList() else withContext(Dispatchers.IO) {
            runCatching { ArsSacra.inYourBooks(core, term, 40).filter { !it.source.contains("Sacred Magic of Ancient Egypt", true) }.take(20) }.getOrDefault(emptyList())
        }
    }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "head") {
            OrnateWrap(Gold, Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                SelectionContainer { Column(Modifier.padding(12.dp)) {
                    // art skin: the painted statuette above, and the name on the painted cartouche (ink checked at 4.5:1 by the generator)
                    DeityStatue(g.name, 200.dp, Modifier.align(Alignment.CenterHorizontally).padding(bottom = 6.dp))
                    ArtBanner("cartouche", height = 52.dp) { Text(g.name, color = artBannerInk("cartouche") ?: Ink, fontSize = 22.sp, fontFamily = TitleFont) }
                    Text("Named in: ${g.sources} · " + Kemet.pageLabel(g.page, g.bookPage), color = Soft, fontSize = 12.sp)
                } }
            }
        }
        // art skin: the devotional image painted for this Neter from Clark's record (matched by exact name only), and Djehuti's shrine
        item(key = "neterart") { Column { NeterPainting(g.name)
            if (ArtMath.nameTokens(g.name) == listOf("djehuti")) ExtraPainting("shrine_djehuti") } }
        item(key = "t1") {
            Section("What the book assigns", Gold) {
                SelectionContainer { Column {
                    KV("Family", g.family); KV("Principle", g.principle); KV("Function", g.function)
                    g.roles.forEach { KmLine("Named in the text", it.text, Kemet.pageOf(it.page)) }
                    if (g.family.isBlank() && g.roles.isEmpty()) Text("Named in the book's tables (${g.sources}); see the correspondences below.", color = Dim, fontSize = 13.sp)
                } }
            }
        }
        if (g.epithets.isNotEmpty()) item(key = "ep") {
            Section("Epithets and other names", Gold) {
                SelectionContainer { Column { g.epithets.forEach { KmLine("", it.text, Kemet.pageOf(it.page)) } } }
            }
        }
        if (g.correspondences.isNotEmpty()) item(key = "corrhead") { Text("Correspondences in the book", Modifier.padding(16.dp, 10.dp, 16.dp, 2.dp), color = Gold, fontSize = 15.sp) }
        items(g.correspondences.withIndex().toList(), key = { "c" + it.index }) { (_, c) ->
            SelectionContainer { Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text(c.text, color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
                Text(Kemet.pageOf(c.page), color = Dim, fontSize = 11.sp)
            } }
        }
        item(key = "dekans") {
            Section("Dekans", Gold) {
                SelectionContainer { Column {
                    if (g.dekans.isEmpty()) Text("The book names no dekan for ${g.name}.", color = Dim, fontSize = 13.sp)
                    else {
                        g.dekans.forEach { KmLine("", it.text, Kemet.pageOf(it.page)) }
                        Text("The Ars Sacra decans table (Ars Sacra, Decans tab) holds the 36 decans in other sources' schemes (Picatrix, Agrippa, the Liber Hermetis and rulers by scheme), not this book's dekans.",
                            color = Soft, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    }
                } }
            }
        }
        if (g.unsure.isNotEmpty()) item(key = "unsure") {
            Section("Where the record is unsure, naming ${g.name}", Gold) {
                SelectionContainer { Column { KmChip(); g.unsure.forEach { Text(it, color = Soft, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) } } }
            }
        }
        item(key = "books") {
            Section("In your other books", Gold) {
                val b = books
                when {
                    term.length < 4 -> Text("The name is too short to look for in the books.", color = Dim, fontSize = 13.sp)
                    b == null -> Text("Looking for \"$term\"…", color = Dim, fontSize = 13.sp)
                    b.isEmpty() -> Text("No text or note in your other books names \"$term\".", color = Dim, fontSize = 13.sp)
                    else -> SelectionContainer { Column {
                        Text("Passages naming \"$term\" (up to 20; plain text match, so other traditions and spellings appear as their books give them).", color = Dim, fontSize = 12.sp)
                        b.forEach { p ->
                            Text(p.text, color = Ink, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 8.dp))
                            Text(p.source + if (p.page.isNotBlank()) ", p. ${p.page}" else ", no page given", color = Soft, fontSize = 12.sp)
                        }
                    } }
                }
            }
        }
        item(key = "tail") { Spacer(Modifier.height(24.dp)) }
    }
}

// ---------------- Tables

@Composable
private fun KmTablesTab(d: Kemet.Data, openTable: (Int) -> Unit) {
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "note") { Text("The book's tables as the record gives them, ${d.tables.size} in all.", Modifier.padding(16.dp, 10.dp, 16.dp, 4.dp), color = Dim, fontSize = 12.sp) }
        items(d.tables, key = { "t" + it.id }) { t ->
            Column(Modifier.fillMaxWidth().clickable { openTable(t.id) }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(t.name, color = Ink, fontSize = 15.sp)
                Text("${t.rows.size} rows · " + Kemet.pageLabel(t.page, t.bookPage), color = Soft, fontSize = 12.sp)
                if (t.unsure.isNotEmpty()) KmChip()
            }
        }
    }
}

@Composable
private fun KmTablePage(t: Kemet.BookTable) {
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "head") {
            SelectionContainer { Column(Modifier.padding(16.dp, 8.dp)) {
                Text(t.name, color = Ink, fontSize = 19.sp, fontFamily = TitleFont)
                Text(Kemet.pageLabel(t.page, t.bookPage) + " · " + Kemet.BOOK, color = Soft, fontSize = 12.sp)
                Text("Columns: " + t.columns.joinToString(" · "), color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
            } }
        }
        if (t.unsure.isNotEmpty()) item(key = "unsure") {
            Section("Unsure in the source record", Gold) {
                SelectionContainer { Column { KmChip(); t.unsure.forEach { Text(it, color = Soft, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) } } }
            }
        }
        items(t.rows.withIndex().toList(), key = { "row" + it.index }) { (i, row) ->
            SelectionContainer {
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp).border(1.dp, Gold.copy(alpha = 0.3f), RoundedCornerShape(8.dp)).padding(8.dp)) {
                    row.forEachIndexed { j, cell -> if (cell.isNotBlank()) KV(t.columns.getOrElse(j) { "column ${j + 1}" }, cell) }
                    if (row.any { it.contains("printed") }) KmChip()
                }
            }
        }
        item(key = "tail") { Spacer(Modifier.height(24.dp)) }
    }
}

// ---------------- About

@Composable
private fun KmAboutTab(d: Kemet.Data) {
    val m = d.meta
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "src") {
            Section("Source", Gold) {
                SelectionContainer { Column {
                    KV("Book", "${m["title"] ?: ""}, ${m["author"] ?: ""}")
                    KV("Edition", m["edition"] ?: "")
                    KV("Record", m["archive_id"] ?: "")
                    KV("Pages", m["page_rule"] ?: "")
                    Text(m["rights"] ?: "", color = Soft, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    Text("Captions say what the book assigns; the app makes no claim about what a rite does. ${d.rites.size} rites, ${d.deities.size} Neteru, " +
                        "${d.times.size} calendar rows, ${d.tables.size} tables.", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                } }
            }
        }
        listOf("safety" to "Safety and caution notes", "open_questions" to "What the record is unsure of", "disagreements" to "Where the book differs from itself").forEach { (k, title) ->
            val list = Kemet.metaList(m, k)
            if (list.isNotEmpty()) item(key = k) {
                Section(title, Gold) {
                    SelectionContainer { Column {
                        if (k != "safety") KmChip()
                        list.forEach { Text("• $it", color = Ink, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(vertical = 3.dp)) }
                    } }
                }
            }
        }
        item(key = "tail") { Tailpiece(2, Gold, Modifier.fillMaxWidth().padding(vertical = 16.dp)) }
    }
}


/** What the book tells how to find, worked out for this place and night: the dekan at dusk, the dekan hours, the sidereal season, Sopdet's rising and eclipses. */
private data class KmSky(val dusk: net.magnum.core.KemetSky.Dusk?, val night: List<Pair<ZonedDateTime, Int>>, val season: net.magnum.core.KemetSky.Season?, val nextSeason: net.magnum.core.KemetSky.Season?,
                         val rising: ZonedDateTime?, val early: ZonedDateTime?, val late: ZonedDateTime?, val yearHere: ZonedDateTime?, val eclipses: List<net.magnum.core.KemetSky.Eclipse>)

@Composable
private fun KmSkySection(d: Kemet.Data, n: KmNow) {
    val ctx = LocalContext.current; val day = n.now.toLocalDate()
    val names = remember { runCatching { CoreDb.get(ctx).minedCorrespondences("ARCHIVE-BOOK-HGA-0003", "Transit dekan ").filter { it[1] == "spirit" }.associate { it[0].substringAfterLast(' ').toInt() to it[2] } }.getOrDefault(emptyMap()) }
    val sky by produceState<KmSky?>(null, day) { value = withContext(Dispatchers.Default) { val eng = AstroEngine(); val K = net.magnum.core.KemetSky
        val evening = if (n.now.isBefore(runCatching { eng.sunEvent(day, true) }.getOrDefault(n.now))) day.minusDays(1) else day
        val se = runCatching { K.season(eng, n.now) }.getOrNull(); val year = if (n.now.monthValue >= 9) n.now.year + 1 else n.now.year
        fun rise(av: Double) = runCatching { K.heliacal(Settings.current, year, av) }.getOrNull()
        val r = rise(K.ARCUS)
        KmSky(runCatching { K.dusk(eng, evening) }.getOrNull(), runCatching { K.night(eng, evening) }.getOrDefault(emptyList()), se, se?.let { runCatching { K.after(eng, it) }.getOrNull() }, r, rise(8.0), rise(10.0),
            r?.let { runCatching { eng.nextPhase(it, 0.0) }.getOrNull() }, runCatching { K.eclipses(eng, n.now) }.getOrDefault(emptyList())) } }
    val k = sky
    Section("Worked out for your place", Gold) {
        if (k == null) { Text("Reading the stars…", color = Dim, fontSize = 14.sp); return@Section }
        val dm = DateTimeFormatter.ofPattern("EEE d MMM"); val dmy = DateTimeFormatter.ofPattern("EEE d MMM yyyy"); fun nm(i: Int) = names[i]?.let { "$it (dekan $i)" } ?: "dekan $i"
        SelectionContainer { Column {
            net.magnum.core.KemetSky.eclipseNow(k.eclipses, n.now)?.let { e -> KmLine("An eclipse is under way", "${if (e.solar) "Solar" else "Lunar"} eclipse, greatest at ${e.peak.format(KM_HM)}. The book: temple ritual was suspended and the priesthood stayed within the Divine House.", "p. 92, PDF 126") }
            k.dusk?.let { u -> KmLine("Dekan of this ten-day week", "${nm(u.dekan)} rises as the Sun sets (${u.sunset.format(KM_HM)}). It has held the dusk since ${u.since.format(dm)}; ${nm(u.dekan % 36 + 1)} takes its place on ${u.next.format(dm)}.",
                "pp. 105-109, PDF 139-143", app = "The book counts 36 dekans in ten-degree steps from Sirius (Table 12). The app finds the degree on your eastern horizon at your sunset and counts from Sirius's place tonight. The last evening of each week was a day for offerings to the dead (p. 106).") }
            if (k.night.size > 2) KmLine("Tonight's hours by the dekans", k.night.joinToString("\n") { (t, i) -> "${t.format(KM_HM)}  ${nm(i)}" }, "p. 106, PDF 140", app = "Each line is the moment that dekan's first degree rises, from sunset to sunrise. The book: about eighteen cross the night, some forty minutes apart at the equinox.")
            k.season?.let { se -> val neter = Kemet.seasonOfSign(d.times, SIGNS[se.sign])?.deity.orEmpty()
                fun moons(x: net.magnum.core.KemetSky.Season) = (x.newMoons.map { it to "New Moon" } + x.fullMoons.map { it to "Full Moon" }).sortedBy { it.first }.joinToString("; ") { "${it.second} ${it.first.format(dm)} ${it.first.format(KM_HM)}" }
                KmLine("Season by the stars: ${SIGNS[se.sign]}${if (neter.isNotBlank()) ", $neter" else ""}", "The Sun entered the constellation on ${se.start.format(dmy)} and leaves it on ${se.end.format(dmy)}. Its moons: ${moons(se).ifBlank { "none inside these dates" }}." +
                    (k.nextSeason?.let { x -> "\nNext: ${SIGNS[x.sign]} from ${x.start.format(dm)}. Its moons: ${moons(x)}." } ?: ""), "p. 120, PDF 154",
                    app = "The book's rule: a season begins when the Sun enters the constellation, and its New and Full Moon are the ones that fall while the Sun is there. Checked against the book's own example (January 2002: 15 January, Full Moon 28 January, New Moon 12 February). Sidereal places are counted from Sirius at 19°15' Gemini (p. 107).") }
            if (k.rising != null) KmLine("Sopdet's rising at your place", "Sirius is first seen before sunrise on ${k.rising.format(dmy)}, rising at ${k.rising.format(KM_HM)}." + (if (k.early != null && k.late != null && k.early.toLocalDate() != k.late.toLocalDate()) " In very clear air a day or two sooner (${k.early.format(dm)}); in haze later (${k.late.format(dm)})." else "") +
                (k.yearHere?.let { " The lunar year by this rising opens with the New Moon of ${it.format(dmy)}." } ?: ""), "pp. 90, 116, PDF 124, 150",
                app = "The rule used: the first morning Sirius rises while the Sun is still 9 degrees below your horizon. That figure gives the book's own date, 3 August 2000, for Egypt. The printed table keeps 3 August for everyone; your latitude moves it.")
            else KmLine("Sopdet's rising at your place", "Sirius has no such morning at your latitude.", "")
            if (k.eclipses.isNotEmpty()) KmLine("Eclipses", k.eclipses.joinToString("\n") { e -> "${e.peak.format(dmy)} ${e.peak.format(KM_HM)}: ${e.kind} ${if (e.solar) "solar" else "lunar"} eclipse, " + (if (e.seenHere) "seen from your place" else if (e.solar) "not seen from your place" else "Moon below your horizon") },
                "p. 92, PDF 126", app = "The book: ritual is suspended during an eclipse. At a solar eclipse the seventy-five names of Ra are recited; a lunar eclipse is kept as a vigil. Times are of the greatest eclipse, in your zone.")
        } }
        net.magnum.ui.AskBooks("The Egyptian sky tonight: dekan, season, Sopdet and eclipses", "What do my books say about this dekan and this season, their Neteru and observances, and what should I do tonight and this ten-day week?") { buildString {
            k.dusk?.let { append("Dekan rising at dusk: ${nm(it.dekan)}, since ${it.since}, until ${it.next}.\n") }
            k.season?.let { append("Sidereal season: ${SIGNS[it.sign]}, ${it.start.toLocalDate()} to ${it.end.toLocalDate()}; New Moons ${it.newMoons.map { m -> m.toLocalDate() }}, Full Moons ${it.fullMoons.map { m -> m.toLocalDate() }}.\n") }
            k.rising?.let { append("Heliacal rising of Sirius here: ${it.toLocalDate()}.\n") }
            append("Eclipses ahead: " + k.eclipses.joinToString("; ") { e -> "${e.peak.toLocalDate()} ${e.kind} ${if (e.solar) "solar" else "lunar"}${if (e.seenHere) ", seen here" else ""}" }) } }
    }
}
