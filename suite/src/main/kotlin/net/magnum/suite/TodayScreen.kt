package net.magnum.suite

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.animation.core.animateFloat
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.magnum.core.*
import net.magnum.ui.*
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Everything the Today screen shows, computed once off the main thread. */
data class TodayData(val codex: Codex, val practice: PracticeRef?, val retro: List<String>, val elections: List<Pair<String, Election>>,
                     val transits: List<Transit>, val hekate: HekateMonth.Phase?, val reading: Triple<String, String, String>?,
                     val magusDay: org.json.JSONObject?, val year: Triple<String, String, String>?, val sky: SkyNow?)

fun loadToday(ctx: android.content.Context, now: ZonedDateTime = ZonedDateTime.now(Settings.current.zone)): TodayData {
    val eng = AstroEngine(); val core = CoreDb.get(ctx)
    val codex = CodexBuilder.build(eng, core, now)
    val retro = runCatching { Condition.chart(eng, now, Natal.ASC).rows.filter { it.retrograde || it.station != null }
        .map { r -> r.planet + (if (r.station != null) " stationing" else " retrograde") } }.getOrDefault(emptyList())
    val elections = runCatching { listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn").flatMap { p ->
        Elections.find(eng, p, true, now, days = 7).take(1).map { p to it } }.sortedByDescending { it.second.score }.take(4) }.getOrDefault(emptyList())
    val transits = if (Natal.isSet) runCatching { Natal.transits(eng, now).take(6) }.getOrDefault(emptyList()) else emptyList()
    val reading = runCatching { core.pdWorks().firstOrNull { it.title.contains("Orphic", true) }?.let { w ->
        val secs = core.pdSections(w.work); val (seq, title) = secs[now.dayOfYear % secs.size]
        core.pdText(w.work, seq)?.let { (txt, page) -> Triple(title, txt.take(900), "${w.title}, p. $page") } } }.getOrNull()
    // Magus practice-page data (owner choice B2): the day's planet themes, and the year and season from profection and Firdaria
    val md = runCatching { org.json.JSONObject(ctx.assets.open("magus_day.json").bufferedReader().use { it.readText() }) }.getOrNull()
    val year = if (!Natal.isSet || md == null) null else runCatching {
        val today = now.toLocalDate(); val prof = Hellenistic.profection(Natal.ASC, Natal.BIRTH.toLocalDate(), today)
        val dayBirth = Condition.chart(eng, Natal.BIRTH, Natal.ASC).day
        val f = Firdaria.at(Natal.BIRTH.toLocalDate(), if (dayBirth) Firdaria.Sect.DAY else Firdaria.Sect.NIGHT_NODES_AFTER_MARS, today)
        val y = md.getJSONObject("YEAR").optJSONArray(prof.lord)
        Triple("Profection year: ${prof.place}${Daily.ordinalSuffix(prof.place)} place, ${prof.sign}, lord ${prof.lord}" + (y?.let { ": " + it.optString(0) } ?: ""),
            y?.let { "\u201c" + it.optString(1) + "\u201d " + it.optString(2) } ?: "",
            f?.let { "Firdaria: ${it.period.lord}" + (it.sub?.let { s -> " / ${s.lord} until ${s.end}" } ?: "") + (md.getJSONObject("FIRD").optString(it.sub?.lord ?: it.period.lord).takeIf { t -> t.isNotBlank() }?.let { t -> ". $t" } ?: "") } ?: "")
    }.getOrNull()
    val sky = runCatching { val t = eng.time(now)
        SkyNow(now, CHALDEAN.associateWith { eng.longitude(it, t) }, Angles.ascMc(eng, now).first, codex.hours, codex.currentHour.ruler,
            codex.moon.elongation, codex.moon.phaseName, codex.moon.illuminatedPercent) }.getOrNull()
    return TodayData(codex, codex.practiceRef(core), retro, elections, transits, runCatching { HekateMonth.phaseAt(eng, now) }.getOrNull(), reading,
        md?.getJSONObject("P")?.optJSONObject(codex.dayRuler), year, sky)
}

/** "Continue where you left off" (1.01): the last three things opened, from the Recents store, each a tap to reopen it the way the
 *  Recently opened page does. Nothing at all when nothing has been opened. */
@Composable
private fun ContinueRecents() {
    val ctx = LocalContext.current
    val tick by net.magnum.ui.RecentsState.tick
    val last = remember(tick) { runCatching { Recents.Store(ctx).all().take(3) }.getOrDefault(emptyList()) }
    if (last.isEmpty()) return
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp)
        .background(Gold.copy(alpha = 0.08f), androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 6.dp)) {
        Text("CONTINUE WHERE YOU LEFT OFF", color = Gold, fontSize = 11.sp, letterSpacing = 2.sp, fontFamily = TitleFont)
        last.forEach { e ->
            Row(Modifier.fillMaxWidth().clickable { net.magnum.ui.RecentsState.reopen(e.ref) }.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(e.label, Modifier.weight(1f), color = Ink, fontSize = 14.sp, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(Recents.kindName(e.kind), Modifier.padding(start = 8.dp), color = Dim, fontSize = 12.sp)
            }
        }
    }
}

object TodayState { val journal = mutableStateOf(false); fun reset() { journal.value = false } }

/** "New in this version": the newest tools ([WhatsNew.NEW_TOOLS]) with an Open button each, opened the way the Workshop opens a tool by id.
 *  "Hide" keeps it away until the version changes (store "new_strip", key "dismissed" = the version it was hidden for). */
@Composable
fun NewInVersionStrip() {
    val ctx = LocalContext.current
    val version = remember { runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "" }
    val sp = remember { ctx.getSharedPreferences("new_strip", android.content.Context.MODE_PRIVATE) }
    var show by remember { mutableStateOf(version.isNotBlank() && WhatsNew.stripShows(sp.getString("dismissed", null), version)) }
    if (!show) return
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 6.dp).background(Night.copy(alpha = 0.6f), shape)
        .border(1.dp, Gold.copy(alpha = 0.55f), shape).padding(horizontal = 10.dp, vertical = 6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("NEW IN THIS VERSION", Modifier.weight(1f), color = Gold, fontSize = 12.sp, letterSpacing = 2.sp, fontFamily = TitleFont)
            TextButton({ sp.edit().putString("dismissed", version).apply(); show = false }) { Text("Hide", color = Dim) }
        }
        Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            WhatsNew.NEW_TOOLS.forEach { (id, title) ->
                Column(Modifier.border(1.dp, Gold.copy(alpha = 0.3f), shape).padding(start = 10.dp, end = 2.dp, top = 4.dp), horizontalAlignment = Alignment.Start) {
                    Text(title, color = Ink, fontSize = 13.sp)
                    TextButton({ WorkshopState.tool.value = id; SuiteNav.area.value = Area.WORKSHOP }, Modifier.semantics { contentDescription = "Open $title" }) { Text("Open", color = Gold) }
                }
            }
        }
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun TodayScreen() {
    val ctx = LocalContext.current
    var journal by TodayState.journal
    if (journal) { androidx.activity.compose.BackHandler { journal = false }; PracticeLogScreen(Gold) { journal = false }; return }
    var now by remember { mutableStateOf(ZonedDateTime.now(Settings.current.zone)) }
    var reload by remember { mutableIntStateOf(0) }
    var failed by remember { mutableStateOf<String?>(null) }
    val data by produceState<TodayData?>(null, reload) { withContext(Dispatchers.Default) { runCatching { loadToday(ctx) } }
        .onSuccess { value = it; failed = null }.onFailure { failed = it.message ?: it.javaClass.simpleName } }
    LaunchedEffect(Unit) { var n = 0; while (true) { delay(30_000); now = ZonedDateTime.now(Settings.current.zone); n++; if (n % 20 == 0) reload++ } }   // the sky is recomputed every 10 minutes
    var inspect by rememberSaveable { mutableStateOf<String?>(null) }
    val hm = DateTimeFormatter.ofPattern("h:mm a")
    val listState = androidx.compose.foundation.lazy.rememberLazyListState(); val scope = rememberCoroutineScope()
    val marks = remember { HashMap<String, Int>() }
    CompositionLocalProvider(LocalCornerStyle provides CornerStyle.PLANETARY) { LazyColumn(Modifier.fillMaxSize(), state = listState) {
        var n = 0
        fun androidx.compose.foundation.lazy.LazyListScope.cItem(mark: String?, content: @Composable androidx.compose.foundation.lazy.LazyItemScope.() -> Unit) { if (mark != null) marks[mark] = n; n++; item(content = content) }
        cItem(null) { NewInVersionStrip() }   // the newest tools with "Open" buttons; hidden until the next version once dismissed (audit D-05/D-61)
        cItem(null) { TodayHeader(now) }
        n++; stickyHeader { TodayChapters(marks, listState.firstVisibleItemIndex) { i -> scope.launch { listState.animateScrollToItem(i) } } }
        cItem(null) { ContinueRecents() }   // the last three things opened, shown before the sky is read; nothing when the list is empty
        val d = data
        if (d == null) { cItem(null) { val f = failed
            if (f == null) net.magnum.ui.OuroborosLoader("Reading the sky…")
            else Column(Modifier.padding(24.dp)) { Text("The sky could not be read just now.", color = androidx.compose.ui.graphics.Color(0xFFE0A070)); Text(f, fontSize = 12.sp, color = Dim)
                androidx.compose.material3.Button({ failed = null; reload++ }, Modifier.padding(top = 8.dp)) { Text("Try again") } } }; return@LazyColumn }
        val c = d.codex; val h = c.hours.firstOrNull { !now.isBefore(it.start) && now.isBefore(it.end) } ?: c.currentHour
        d.sky?.let { sky -> cItem(null) {
            ObservatoryHero(sky.copy(now = now, hourRuler = h.ruler), Gold, Modifier.padding(horizontal = 8.dp), onPlanet = { inspect = it }, onOpen = { SuiteNav.area.value = Area.COSMOS })
            Text("Rising degree at the left (east). Day hours across the top, night hours below; the needle is now. Tap a planet. " +
                "The Hebrew round the rim names the planets: Shabbathai (Saturn), Tzedeq (Jupiter), Madim (Mars), Shemesh (Sun), Nogah (Venus), Kokab (Mercury), Levanah (Moon).",
                color = Soft, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp))
        } }
        cItem(null) { Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
            val left = Duration.between(now, h.end).toMinutes().coerceAtLeast(0)
            NowCell(h.ruler, "Hour of ${h.ruler}", "until ${h.end.format(hm)}\n${left / 60}h ${left % 60}m left") { inspect = h.ruler }
            NowCell("Moon", c.moon.phaseName, "${c.moon.illuminatedPercent}% lit\n" + "%.0f° %s".format(c.moon.degreeInSign, c.moon.sign)) { inspect = "Moon" }
            NowCell(c.dayRuler, "Day of ${c.dayRuler}", "sunrise ${c.sunrise.format(hm)}\nsunset ${c.sunset.format(hm)}") { inspect = c.dayRuler }
        } }
        c.nextHour?.let { n -> cItem(null) { Text("Next: hour of ${n.ruler} at ${n.start.format(hm)}", color = Soft, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) } }
        cItem(null) { EngravedDivider(Gold, Modifier.padding(horizontal = 40.dp, vertical = 10.dp)) }
        cItem("practice") { Text("CONTINUE", color = Gold, fontSize = 12.sp, letterSpacing = 3.sp, fontFamily = TitleFont, modifier = Modifier.padding(start = 20.dp, bottom = 2.dp)) }
        // Kept places (owner, 20 Dec 2026): where he was when the app last closed, and a rite left part way. One line each; nothing jumps by itself.
        SuiteNav.resume.value?.let { p -> net.magnum.core.Kept.placeLine(p)?.let { line -> cItem(null) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                androidx.compose.material3.TextButton({ SuiteNav.goTo(p) }, Modifier.weight(1f)) { Text(line, color = Gold) }
                androidx.compose.material3.TextButton({ SuiteNav.resume.value = null }) { Text("Dismiss", color = Soft, fontSize = 12.sp) } } } } }
        cItem(null) { Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
            androidx.compose.material3.TextButton({ net.magnum.ui.RecentsState.open.value = true }) { Text("Recently opened", color = Gold) }
            androidx.compose.material3.TextButton({ net.magnum.ui.FavState.open.value = true }) { Text("Favourites", color = Gold) } } }
        cItem(null) { val rite = remember(now.minute / 5) { net.magnum.core.Kept.latest(net.magnum.core.Kept.Store(ctx).rituals(), System.currentTimeMillis()) }
            rite?.let { r -> androidx.compose.material3.TextButton({ SuiteNav.library("arcana://ritual/" + r.key) }, Modifier.padding(horizontal = 12.dp)) {
                Text("Continue: ${r.name}, step ${r.step + 1} of ${r.total}", color = Gold) } } }
        cItem(null) { val prog by produceState<org.json.JSONObject?>(null) { value = withContext(Dispatchers.IO) { runCatching { org.json.JSONObject(ctx.assets.open("program_days.json").bufferedReader().use { it.readText() }) }.getOrNull() } }   // off the main thread (D-13)
            prog?.optJSONArray(now.toLocalDate().toString())?.let { a ->
                val enc = a.optJSONArray(2)?.let { e -> (0 until e.length()).mapNotNull { e.optJSONArray(it) }.joinToString("\n") { x -> x.optString(2).removePrefix("⚠").trim() + " (" + x.optString(0) + " to " + x.optString(1) + ")" } } ?: ""
                EnamelCard("Programme day ${a.optInt(0)}", a.optString(1) + if (enc.isNotBlank()) "\n$enc" else "", Gold, emblem = { ToolEmblem(5, Gold, 46.dp, "${a.optInt(0)}") }) { journal = true } } }
        d.practice?.let { p -> cItem(null) { EnamelCard("Today's practice", p.title, Gold, emblem = { PlanetSeal(c.dayRuler, 46.dp) }) { SuiteNav.library(p.deepLink ?: "arcana://today") } } }
        cItem(null) { EnamelCard("Daily practice", "Morning and bedtime sets from your books, for the time you have", Gold, emblem = { ToolEmblem(4, Gold, 46.dp, "☼") }) { net.magnum.ui.DailyPracticeState.open.value = true } }
        cItem(null) { val day = now.dayOfWeek
            val dp by produceState<net.magnum.core.PsalmFinder.DayPsalm?>(null, day) { value = withContext(Dispatchers.IO) { runCatching { net.magnum.core.PsalmFinder.forWeekday(CoreDb.get(ctx).psalmWeekdays(), day) }.getOrNull() } }
            dp?.let { p -> EnamelCard("Psalm for today: ${p.psalm}", "The Authorised Daily Prayer Book (Singer) appoints it for the ${p.bookDay} (pdf p. ${p.page}). Tap for the psalm and every use your books give it.",
                Gold, emblem = { ToolEmblem(4, Gold, 46.dp, "ש") }) { net.magnum.ui.PsalmsState.psalm.value = p.psalm; net.magnum.ui.PsalmsState.open.value = true } } }
        cItem(null) { val core = remember { CoreDb.get(ctx) }
            val due by produceState(-1) { value = withContext(Dispatchers.Default) { runCatching { Study.queue(allStudyDecks(ctx, core), Study.Store(ctx), Study.today()).size }.getOrDefault(0) } }
            EnamelCard("Study", when { due < 0 -> "Counting cards…"; due > 0 -> "$due cards to review today"; else -> "Nothing due today" }, Gold, emblem = { ToolEmblem(7, Gold, 46.dp, "✎") }) { SuiteNav.library("arcana://study") } }
        cItem(null) { val tick by PracticeLogState.tick; val log = remember(tick) { PracticeLog.all(ctx) }; val days = PracticeLog.days(log); val today = now.toLocalDate()
            EnamelCard("Practice journal", "Streak ${PracticeLog.streak(days, today)} days · ${log.count { !it.at.toLocalDate().isBefore(today.minusDays(29)) }} sessions in 30 days" +
                (PracticeLog.followUpsDue(log, today).takeIf { it.isNotEmpty() }?.let { "\nFollow-ups due: " + it.joinToString(", ") { e -> e.title } } ?: ""),
                Gold, emblem = { ToolEmblem(9, Gold, 46.dp, "☽") }) { journal = true } }
        cItem(null) { val soon by produceState<List<Timeline.Item>?>(null) { value = withContext(Dispatchers.Default) { runCatching {
                Timeline.events(AstroEngine(), ZonedDateTime.now(Settings.current.zone), 7).filter { it.kind != "Void" && it.kind != "Moon" }.take(3) }.getOrDefault(emptyList()) } }
            EnamelCard("Coming up", soon?.joinToString("\n") { it.at.format(DateTimeFormatter.ofPattern("EEE d")) + " · " + it.title } ?: "Looking ahead…",
                Gold, emblem = { ToolEmblem(6, Gold, 46.dp, "⟿") }) { WorkshopState.tool.value = "timeline"; SuiteNav.area.value = Area.WORKSHOP } }
        cItem(null) { val best by produceState<List<Pair<net.magnum.core.Ritual, RitualTiming.Score>>?>(null) { value = withContext(Dispatchers.Default) { runCatching {
                val sky = RitualTiming.skyAt(AstroEngine(), ZonedDateTime.now(Settings.current.zone))
                net.magnum.core.RiteFlags.suggestible(CoreDb.get(ctx).rituals()).filter { it.record != null && RitualTaxonomy.categoryOf(it) != "historical" }   // never a flagged working (D-02)
                    .map { it to RitualTiming.score(it.name, it.family, it.record?.optString("timing")?.ifBlank { null } ?: it.timing, it.record?.optString("objective") ?: "", sky) }
                    .sortedByDescending { it.second.total }.take(3) }.getOrDefault(emptyList()) } }
            EnamelCard("Best rites now", best?.joinToString("\n") { "${it.second.total} · ${it.first.name}" } ?: "Weighing the hour…", Gold,
                emblem = { ToolEmblem(5, Gold, 46.dp, "✦") }) { best?.firstOrNull()?.let { SuiteNav.library("arcana://ritual/" + it.first.id) } } }
        cItem(null) { EnamelCard("Search the archive", "Rites, names, figures, texts, books, notes", Gold, emblem = { ToolEmblem(8, Gold, 46.dp, "⌕") }) { SuiteNav.area.value = Area.ARCHIVE } }
        cItem(null) { EngravedDivider(Gold, Modifier.padding(horizontal = 40.dp, vertical = 10.dp)) }
        d.magusDay?.let { p -> cItem(null) { Folio("Day of ${c.dayRuler}: " + p.optString("word").lowercase().replaceFirstChar { it.uppercase() }, Gold, initiallyOpen = true, key = "day", summary = p.optString("theme").take(90)) {
            Text(p.optString("theme"), fontSize = 15.sp, fontFamily = BookFont)
            listOf("intent" to "Intent", "mantra" to "Mantra", "mudra" to "Mudra", "body" to "Body", "prayer" to "Prayer", "autosuggestion" to "Autosuggestion",
                "hours_plan" to "Hours plan", "work" to "Work", "music" to "Music", "shadow" to "Shadow work", "journal" to "Journal prompt", "natal" to "In your chart")
                .forEach { (k, l) -> p.optString(k).takeIf { it.isNotBlank() && !it.startsWith("[") }?.let { KV(l, it) } }
            p.optJSONArray("affirmations")?.let { a -> if (a.length() > 0) KV("Affirmations", (0 until a.length()).joinToString("\n") { "\u2022 " + a.getString(it) }) }
        } } }
        cItem("moon") { Folio("Moon", Gold, key = "moon", summary = "${c.moon.phaseName} in ${c.moon.sign} · mansion ${c.moon.mansion} ${c.moon.mansionName}" + if (c.moon.voidNow) " · void of course" else "") {
            val m = c.moon
            Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.CenterVertically) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) { net.magnum.ui.MansionDial(m.mansion, androidx.compose.ui.graphics.Color(0xFFB8C7E0), 64.dp); Text("Mansion ${m.mansion}", fontSize = 12.sp, color = Dim) }
                if (artSkinOn() && ArtSkin.zodiacKey(m.sign) != null) Column(horizontalAlignment = Alignment.CenterHorizontally) { SignMedallion(m.sign, 64.dp); Text("Moon in ${m.sign}", fontSize = 12.sp, color = Dim) }
                remember(now.toLocalDate()) { runCatching { AstroEngine().let { e -> e.decanIndex(e.time(now)) } }.getOrNull() }?.let { di ->
                    val sign = listOf("Aries","Taurus","Gemini","Cancer","Leo","Virgo","Libra","Scorpio","Sagittarius","Capricorn","Aquarius","Pisces")[di / 3]
                    Column(horizontalAlignment = Alignment.CenterHorizontally) { net.magnum.ui.DecanDial(sign, di % 3 + 1, Gold, 64.dp); Text("Sun's decan", fontSize = 12.sp, color = Dim) } }
                Column(horizontalAlignment = Alignment.CenterHorizontally) { if (hasMedallion(c.dayRuler)) Medallion(c.dayRuler, 64.dp) else PlanetSeal(c.dayRuler, 64.dp); Text("Day of ${c.dayRuler}", fontSize = 12.sp, color = Dim) }
            }
            // art skin: the painted faces of the Sun's decan (Picatrix and Agrippa side by side, captioned with their sources)
            remember(now.toLocalDate()) { runCatching { AstroEngine().let { e -> e.decanIndex(e.time(now)) } }.getOrNull() }?.let { di ->
                DecanPaintings(net.magnum.ui.ArtSkin.ZODIAC[di / 3].replaceFirstChar { it.uppercase() }, di % 3 + 1, Modifier.padding(bottom = 4.dp), 132.dp) }
            // art skin: the images of the Moon's mansion (tropical, as named above) in Picatrix, Agrippa and Jackson, side by side with sources
            net.magnum.ui.MansionPaintings(m.mansion, Modifier.padding(bottom = 4.dp), 120.dp)
            KV("Phase", "${m.phaseName}, ${m.illuminatedPercent}% lit")
            KV("Sign", "%.0f° %s".format(m.degreeInSign, m.sign) + " · mansion ${m.mansion} ${m.mansionName}")
            KV("Void", if (m.voidNow) "void of course now" + (m.void?.let { " until ${it.end.format(hm)}" } ?: "") else (m.void?.let { "next void ${it.start.format(hm)}" } ?: "not void"))
            d.hekate?.let { KV("Hekate (Grayle)", "${it.goddess}: ${it.aspect}") }
            if (c.mansionUses.isNotBlank()) KV("Mansion uses", c.mansionUses.take(220))
        } }
        cItem("day") { Folio("For this day", Gold, key = "forday", summary = "Intent, Moon practice, mantra and the Shem angel of the day") {
            if (c.dayIntent.isNotBlank()) KV("Intent of the day", c.dayIntent)
            if (c.phasePractice.isNotBlank()) KV("For this Moon", c.phasePractice)
            if (c.phaseMantra.isNotBlank()) KV("Moon mantra", c.phaseMantra)
            if (c.phaseAvoid.isNotBlank()) KV("Avoid", c.phaseAvoid)
            KV("Shem angel of the day", c.shemOfDay)
            c.shemOfDay.substringBefore(' ').toIntOrNull()?.let { n -> The144.byNumber(ctx, n) }?.let { p ->
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 6.dp)) {
                    AssetSeal("the144/s_%02d.webp".format(p.n), 84.dp, false)
                    Column(Modifier.padding(start = 12.dp)) { Text("Psalm verse (The 144, Moone)", color = Gold, fontSize = 12.sp, fontFamily = TitleFont)
                        Text(p.psalm, fontSize = 15.sp, color = Ink); Text("Paired with ${p.goetia} in the book", fontSize = 12.sp, color = Dim) } } }
            d.practice?.let { p -> SigilChips(listOf(Triple("Open ${p.title} in the Grimoire", "✠") { SuiteNav.library(p.deepLink ?: "arcana://today") }), Gold) }
        } }
        if (d.retro.isNotEmpty()) cItem(null) { Folio("Retrograde and stations", Gold, key = "retro", summary = d.retro.joinToString(" · ")) { Text(d.retro.joinToString(" · "), fontSize = 14.sp) } }
        d.year?.let { (a, b, f) -> cItem(null) { Folio("Year and season", Gold, initiallyOpen = true, key = "year", summary = "Profection and Firdaria") { Text(a, fontSize = 14.sp); if (b.isNotBlank()) Text(b, fontSize = 13.sp, color = Dim); if (f.isNotBlank()) Text(f, fontSize = 13.sp) } } }
        if (d.elections.isNotEmpty()) cItem("hours") { Folio("Best hours this week", Gold, key = "elect", summary = d.elections.joinToString(" · ") { it.first }) {
            d.elections.forEach { (p, e) -> KV(p, e.hour.start.format(DateTimeFormatter.ofPattern("EEE d MMM h:mm a")) + " · score ${e.score}" + (e.reasons.firstOrNull()?.let { " · $it" } ?: ""))
                TextButton({ runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_INSERT).setData(android.provider.CalendarContract.Events.CONTENT_URI)
                    .putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME, e.hour.start.toInstant().toEpochMilli())
                    .putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME, e.hour.end.toInstant().toEpochMilli())
                    .putExtra(android.provider.CalendarContract.Events.TITLE, "Hour of $p (election)").putExtra(android.provider.CalendarContract.Events.DESCRIPTION, e.reasons.joinToString("\n"))) } }) { Text("Add to calendar") } }
            val scope = rememberCoroutineScope(); var calMsg by rememberSaveable { mutableStateOf("") }; var ics by remember { mutableStateOf<String?>(null) }
            val saveIcs = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
                val body = ics; ics = null; if (uri != null && body != null) calMsg = runCatching { ctx.contentResolver.openOutputStream(uri)!!.use { it.write(body.toByteArray()) }; "Saved. Open the file to add the events to your calendar." }.getOrElse { "Could not save: ${it.message}" } }
            TextButton({ calMsg = "Preparing…"; scope.launch { ics = withContext(Dispatchers.Default) { CalendarExport.ics(CalendarExport.events(AstroEngine(), ZonedDateTime.now(Settings.current.zone), 30)) }
                saveIcs.launch("magus-calendar-${java.time.LocalDate.now()}.ics") } }) { Text("Export the next 30 days (elections, New and Full Moons, Deipnon, Noumenia) →") }
            if (calMsg.isNotBlank()) Text(calMsg, fontSize = 12.sp, color = Dim)
            SigilChips(listOf(Triple("All elections in the Cosmos", "☉") { SuiteNav.area.value = Area.COSMOS }), Gold)
        } }
        cItem("transits") { Folio("Your transits", Gold, key = "transits", summary = if (!Natal.isSet) "Birth data not set" else "${d.transits.size} close transits") {
            if (!Natal.isSet) Text("Enter your birth data in Archive → Settings to see transits to your chart.", color = Dim)
            else if (d.transits.isEmpty()) { EmptyEmblem(Gold); Text("No close transits right now.", color = Dim) }
            else d.transits.forEach { t -> KV("${t.transiting} ${t.aspect} ${t.natal}", "orb %.1f°".format(t.orb) + if (t.applying) ", applying" else ", separating") }
        } }
        cItem(null) { SevenSpheresCard(Gold) }
        d.reading?.let { (title, text, src) -> cItem("hymn") { Folio("Hymn of the day", Gold, key = "hymn", summary = title) {
            Text(title, color = Gold, fontSize = 15.sp); Text(text + if (text.length >= 900) " …" else "", fontSize = 15.sp, fontFamily = BookFont); Text(src, fontSize = 12.sp, color = Dim)
        } } }
        cItem(null) { Tailpiece(1, Gold) }
        cItem(null) { Spacer(Modifier.height(24.dp)) }
    } }
    inspect?.let { p -> PlanetInspector(p, data?.sky, data?.codex) { inspect = null } }
}

/** The title band of Today: name, date, place, and a search action. */
@Composable
fun TodayHeader(now: ZonedDateTime) {
    // The sanctum header (owner: "I don't like the top"): the present hour as a living medallion over a GPU nebula in its colours.
    val hour = remember(now.hour, now.minute / 5) { runCatching { net.magnum.core.AstroEngine().let { e -> e.currentHour(now) } }.getOrNull() }
    val dayRuler = remember(now.toLocalDate()) { runCatching { net.magnum.core.AstroEngine().dayRuler(now.toLocalDate()) }.getOrDefault("Sun") }
    val ruler = hour?.ruler ?: dayRuler
    val pc = (net.magnum.ui.PLANET_COLOR[ruler] ?: Gold)
    val t by androidx.compose.animation.core.rememberInfiniteTransition(label = "sanctum").animateFloat(0f, 1f,
        androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(90_000, easing = androidx.compose.animation.core.LinearEasing)), label = "t")
    val frac = hour?.let { h -> (Duration.between(h.start, now).seconds.toFloat() / Duration.between(h.start, h.end).seconds.coerceAtLeast(1)).coerceIn(0f, 1f) } ?: 0f
    val hm = DateTimeFormatter.ofPattern("h:mm a")
    Box(Modifier.fillMaxWidth().height(250.dp)) {
        if (!net.magnum.ui.ShaderNebula(t, listOf(pc, pc.copy(alpha = 0.6f), Gold), Night)) Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(pc.copy(alpha = 0.35f), Lapis, Night))))
        Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent, Night))))
        Column(Modifier.fillMaxSize().statusBarsPadding().padding(horizontal = 18.dp, vertical = 6.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                // the app's name in the painted illuminated capitals with the art skin (the plain name stays, hidden, for tests and TalkBack)
                val paintedName = illuminatedTitleOn("HYPARXIS")
                Box(Modifier.weight(1f)) {
                    Text("HYPARXIS", Modifier.hiddenIf(paintedName), color = Ink.copy(alpha = 0.85f), fontSize = 13.sp, letterSpacing = 5.sp, fontFamily = net.magnum.ui.BookFont)
                    if (paintedName) IlluminatedTitle("HYPARXIS", 26.dp, semantic = false, maxLines = 1) }
                androidx.compose.material3.TextButton({ ArCircleState.open.value = true }, Modifier.semantics { contentDescription = "Open the AR studio" }) { Text("AR", color = Gold, fontSize = 16.sp, letterSpacing = 2.sp, fontFamily = net.magnum.ui.BookFont) }
                // the art skin: the painted lamp (help) and lens (search) over the glyphs, which stay (hidden) as before
                androidx.compose.material3.IconButton({ net.magnum.ui.GuideState.open.value = true }, Modifier.semantics { contentDescription = "How to: the guide" }) { Box(contentAlignment = Alignment.Center) {
                    val lamp = PaintedPiece(ArtSkin.areaIconKey("help"), 32.dp); Text("?", Modifier.hiddenIf(lamp), color = Ink, fontSize = 22.sp) } }
                androidx.compose.material3.IconButton({ PaletteState.open.value = true }, Modifier.semantics { contentDescription = "Open the command palette" }) { Box(contentAlignment = Alignment.Center) {
                    val lens = PaintedPiece(ArtSkin.areaIconKey("search"), 32.dp); Text("⌕", Modifier.hiddenIf(lens), color = Ink, fontSize = 24.sp) } }
            }
            Spacer(Modifier.weight(1f))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) { val r = size.minDimension / 2; val w = 5.dp.toPx()
                        drawCircle(Brush.radialGradient(listOf(pc.copy(alpha = 0.45f), Color.Transparent), center, r), r, center)
                        drawCircle(pc.copy(alpha = 0.25f), r - w, center, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
                        drawArc(pc, -90f, 360f * frac, false, androidx.compose.ui.geometry.Offset(w, w), androidx.compose.ui.geometry.Size(size.width - 2 * w, size.height - 2 * w),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(w, cap = androidx.compose.ui.graphics.StrokeCap.Round)) }
                    PlanetSeal(ruler, 72.dp)
                }
                Spacer(Modifier.width(16.dp))
                Column {
                    Text("Hour of $ruler", color = Color.White, fontSize = 30.sp, fontFamily = net.magnum.ui.BookFont)
                    hour?.let { h -> val left = Duration.between(now, h.end).toMinutes().coerceAtLeast(0)
                        Text("until ${h.end.format(hm)} · ${if (left >= 60) "${left / 60}h " else ""}${left % 60}m left", color = Ink, fontSize = 15.sp) }
                    Text(now.format(DateTimeFormatter.ofPattern("EEEE d MMMM")) + " · day of $dayRuler", color = Soft, fontSize = 14.sp)
                    Text(Settings.current.name, color = Soft.copy(alpha = 0.8f), fontSize = 13.sp)
                }
            }
            Spacer(Modifier.height(10.dp))
        }
    }
}

/** One of the three medallions under the instrument: the hour, the Moon, the day. */
@Composable
fun RowScope.NowCell(planet: String, title: String, line: String, onClick: () -> Unit) {
    Column(Modifier.weight(1f).clickable(onClick = onClick).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        PlanetSeal(planet, 58.dp)
        Text(title, color = Ink, fontSize = 14.sp, fontFamily = TitleFont, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp), maxLines = 2)
        Text(line, color = Soft, fontSize = 12.sp, textAlign = TextAlign.Center)
    }
}

/** The inspector a planet opens: its medallion, computed place, today's roles, and the ways onward. */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PlanetInspector(planet: String, sky: SkyNow?, codex: Codex?, onClose: () -> Unit) {
    androidx.compose.material3.ModalBottomSheet(onDismissRequest = onClose, containerColor = Panel) {
        Column(Modifier.fillMaxWidth().verticalScroll(androidx.compose.foundation.rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 28.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            PlanetSeal(planet, 110.dp)
            Text(planet, color = Ink, fontSize = 24.sp, fontFamily = TitleFont, modifier = Modifier.padding(top = 8.dp))
            Text("Star of ${Instrument.ORDER[planet] ?: 0} points: the order of its square in Agrippa (modern medallion design)", color = Soft, fontSize = 12.sp, textAlign = TextAlign.Center)
            EngravedDivider(PLANET_COLOR[planet] ?: Gold, Modifier.padding(vertical = 8.dp))
            Column(Modifier.fillMaxWidth()) {
                sky?.lons?.get(planet)?.let { KV("Place now", Houses.fmt(it) + " (tropical, computed)") }
                codex?.let { cx ->
                    if (cx.dayRuler == planet) KV("Today", "Ruler of the day")
                    if (cx.currentHour.ruler == planet) KV("This hour", "Ruler of the present hour")
                    val next = cx.hours.firstOrNull { it.ruler == planet && it.start.isAfter(ZonedDateTime.now(Settings.current.zone)) }
                    next?.let { KV("Next hour", it.start.format(DateTimeFormatter.ofPattern("h:mm a"))) }
                }
            }
            val path = BookTablesNav.PLANET_PATH[planet]
            val ctx = LocalContext.current
            val cells by produceState<List<List<String>>>(emptyList(), planet) { value = withContext(Dispatchers.IO) { path?.let { runCatching { CoreDb.get(ctx).t777Row(it) }.getOrNull() } ?: emptyList() } }
            if (cells.isNotEmpty()) Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
                Text("In Liber 777 (path $path)", color = PLANET_COLOR[planet] ?: Gold, fontFamily = TitleFont, fontSize = 14.sp)
                SourceBadge("Liber 777, 1909 edition", "", "public domain", Gold)
                cells.filter { it[2].isNotBlank() }.take(10).forEach { c -> KV(c[1].take(34), c[2]) }
                TextButton({ onClose(); BookTablesNav.mode.value = 1; BookTablesNav.key.value = path ?: "11"; ArchiveState.room.value = "tables"; SuiteNav.area.value = Area.ARCHIVE }) {
                    Text("Compare every source for path $path →") }
            }
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.SpaceEvenly) {
                androidx.compose.material3.OutlinedButton({ onClose(); WorkshopState.planet.value = planet; WorkshopState.tool.value = "regna"; SuiteNav.area.value = Area.WORKSHOP }) { Text("Its realm") }
                androidx.compose.material3.OutlinedButton({ onClose(); SuiteNav.area.value = Area.COSMOS }) { Text("Cosmos") }
                androidx.compose.material3.OutlinedButton({ onClose(); SuiteNav.search(planet) }) { Text("Search the books") }
            }
        }
    }
}

/** The chapter strip at the top of Today (UI audit option 3): one chip per chapter, the current one lit; tapping scrolls there. */
@Composable
private fun TodayChapters(marks: Map<String, Int>, first: Int, go: (Int) -> Unit) {
    val names = listOf("now" to "Now", "practice" to "Practice", "moon" to "Moon", "day" to "Day", "hours" to "Hours", "transits" to "Transits", "hymn" to "Hymn")
    val at = names.mapNotNull { (k, l) -> (if (k == "now") 0 else marks[k])?.let { Triple(k, l, it) } }.sortedBy { it.third }
    val current = at.lastOrNull { it.third <= first }?.first ?: "now"
    androidx.compose.foundation.lazy.LazyRow(Modifier.fillMaxWidth().background(net.magnum.ui.Night.copy(alpha = 0.94f)).padding(horizontal = 6.dp, vertical = 4.dp)) {
        items(at.size) { j -> val (k, l, i) = at[j]
            androidx.compose.material3.FilterChip(k == current, { go(i) }, { Text(l, fontSize = 14.sp) }, Modifier.padding(horizontal = 3.dp)) } }
}

