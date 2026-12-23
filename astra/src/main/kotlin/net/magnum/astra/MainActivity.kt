package net.magnum.astra

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.nativeCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch
import net.magnum.core.*
import net.magnum.ui.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private val HM = DateTimeFormatter.ofPattern("h:mm a")
private val DAY = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy")

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        net.magnum.ui.AppStyle.defaultTitle = "orbitron"
        super.onCreate(savedInstanceState)
        Settings.load(this)
        Chimes.channels(this)
        if (android.os.Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 7)
        Thread { Chimes.arm(applicationContext) }.start()
        ElectState.fromLink(intent?.data); RitualLink.from(intent?.data); route.value = intent?.data?.host
        setContent { AstraApp(route) }
    }
    override fun onNewIntent(intent: android.content.Intent) { super.onNewIntent(intent); ElectState.fromLink(intent.data); RitualLink.from(intent.data); route.value = intent.data?.host }
    private val route = mutableStateOf<String?>(null)
}

private val TABS = listOf("today", "hours", "moon", "elect", "rituals", "ledger")

@Composable
fun AstraApp(route: MutableState<String?> = mutableStateOf(null)) {
    val ctx = LocalContext.current
    val core = remember { CoreDb.get(ctx) }
    val scope = rememberCoroutineScope()
    var codex by remember { mutableStateOf<Codex?>(null) }
    LaunchedEffect(Unit) {
        while (true) {
            // a fresh engine each minute, so a changed location in Settings takes effect
            codex = withContext(Dispatchers.Default) { CodexBuilder.build(AstroEngine(), core, ZonedDateTime.now(Settings.current.zone)) }
            delay(60_000)
        }
    }
    var tab by net.magnum.ui.rememberKeptInt("cos:tab", 0)            // kept when the owner goes to another area and back, and when the app is closed
    var open by net.magnum.ui.rememberKept("cos:open")
    LaunchedEffect(open) { open?.let { id -> kotlinx.coroutines.withContext(Dispatchers.IO) { runCatching { core.ritual(id)?.name } }.getOrNull()?.let { net.magnum.ui.RecentsState.opened(ctx, "ritual", "g:" + net.magnum.core.Kept.stackJson(listOf(listOf("Rit", id))), it) } } }
    LaunchedEffect(tab) { if (tab != 4 && tab != 0) net.magnum.ui.RecentsState.opened(ctx, "chart", "c:" + TABS[tab.coerceIn(0, TABS.lastIndex)], "Cosmos: " + listOf("Today", "Hours", "Moon", "Elect", "Rituals", "Ledger")[tab.coerceIn(0, 5)]) }
    LaunchedEffect(route.value) { route.value?.let { r -> TABS.indexOf(r).takeIf { it >= 0 }?.let { tab = it; open = null }; route.value = null } }
    LaunchedEffect(RitualLink.id.value) { RitualLink.id.value?.let { open = it; RitualLink.id.value = null } }
    var settingsTick by remember { mutableIntStateOf(0) }
    val accent = remember(codex?.dayRuler, settingsTick) { themeAccent(codex?.dayRuler) }
    MagnumTheme(accent) {
        val tabStates = androidx.compose.runtime.saveable.rememberSaveableStateHolder()     // T-UX-01: a tab keeps its place while another screen is open over it
        Surface(Modifier.fillMaxSize(), color = Base) {
            if (net.magnum.ui.AftercareState.open.value) { BackHandler { net.magnum.ui.AftercareState.open.value = false }; net.magnum.ui.AftercareScreen(accent) { net.magnum.ui.AftercareState.open.value = false }; return@Surface }   // over a rite page too: the ritual player offers it after logging
            if (open != null) { BackHandler { open = null }; RitualDetail(core, open!!, { open = null }) { open = it }; return@Surface }
            if (SettingsState.open.value) { BackHandler { SettingsState.open.value = false }; SettingsScreen(true, { SettingsState.open.value = false }) {
                settingsTick++; Thread { Chimes.arm(ctx.applicationContext) }.start()
                scope.launch { codex = withContext(Dispatchers.Default) { CodexBuilder.build(AstroEngine(), core, ZonedDateTime.now(Settings.current.zone)) } } }; return@Surface }
            if (ConcordState.open.value) { BackHandler { ConcordState.open.value = false }; ConcordanceScreen(CoreDb.get(LocalContext.current)) { ConcordState.open.value = false }; return@Surface }
            if (HousesState.open.value) { BackHandler { HousesState.open.value = false }; HouseSystemsScreen(accent) { HousesState.open.value = false }; return@Surface }
            if (net.magnum.ui.GeniusState.open.value) { BackHandler { net.magnum.ui.GeniusState.open.value = false }; net.magnum.ui.GeniusScreen(accent, { net.magnum.ui.GeniusState.open.value = false }); return@Surface }
            if (net.magnum.ui.ConditionState.open.value) { BackHandler { net.magnum.ui.ConditionState.open.value = false }; net.magnum.ui.ConditionScreen(accent, { net.magnum.ui.ConditionState.open.value = false }); return@Surface }
            if (net.magnum.ui.CircleState.open.value) { BackHandler { net.magnum.ui.CircleState.open.value = false }; net.magnum.ui.HeptameronCircleScreen(accent, { net.magnum.ui.CircleState.open.value = false }); return@Surface }
            if (net.magnum.ui.DanielState.open.value) { BackHandler { net.magnum.ui.DanielState.open.value = false }; net.magnum.ui.DanielAlmanacScreen(accent, { net.magnum.ui.DanielState.open.value = false }); return@Surface }
            if (AmuletState.open.value) { BackHandler { AmuletState.open.value = false }; net.magnum.ui.AmuletsScreen(accent, { AmuletState.open.value = false }); return@Surface }
            if (ScryState.open.value) { BackHandler { ScryState.open.value = false }; ScryingScreen(accent, { ScryState.open.value = false }) { id -> ScryState.open.value = false; open = id }; return@Surface }
            if (SquaresState.open.value) { BackHandler { SquaresState.open.value = false }; AngelSquaresScreen(CoreDb.get(LocalContext.current), accent) { SquaresState.open.value = false }; return@Surface }
            if (TalismanState.open.value) { BackHandler { TalismanState.open.value = false }; TalismanScreen(accent) { TalismanState.open.value = false }; return@Surface }
            if (TextsState.open.value) { BackHandler { TextsState.open.value = false }; PdLibraryScreen(CoreDb.get(LocalContext.current)) { TextsState.open.value = false }; return@Surface }
            if (AstroToolsState.open.value) { BackHandler { AstroToolsState.open.value = false }; net.magnum.ui.AstroToolsScreen(accent) { AstroToolsState.open.value = false }; return@Surface }
            if (TransitsState.open.value) { BackHandler { TransitsState.open.value = false }; TransitsScreen(accent) { TransitsState.open.value = false }; return@Surface }
            if (ForecastState.open.value) { BackHandler { ForecastState.open.value = false }; ForecastScreen(accent) { ForecastState.open.value = false }; return@Surface }
            if (ExtendedChartState.open.value) { BackHandler { ExtendedChartState.open.value = false }; ExtendedChartScreen(accent) { ExtendedChartState.open.value = false }; return@Surface }
            if (ChartReadState.open.value) { BackHandler { ChartReadState.open.value = false }; ChartReadScreen(accent) { ChartReadState.open.value = false }; return@Surface }
            if (LibState.open.value) { BackHandler { LibState.open.value = false }; MyLibraryScreen(CoreDb.get(LocalContext.current)) { LibState.open.value = false }; return@Surface }
            if (LexiconState.open.value) { BackHandler { LexiconState.open.value = false }; LexiconScreen(accent) { LexiconState.open.value = false }; return@Surface }
            if (net.magnum.ui.ArtCircleState.open.value) { BackHandler { net.magnum.ui.ArtCircleState.open.value = false }; net.magnum.ui.CircleOfArtScreen(accent, { net.magnum.ui.ArtCircleState.open.value = false }, net.magnum.ui.ArHooks.openCircle); return@Surface }
            if (net.magnum.ui.IntentState.open.value) { BackHandler { net.magnum.ui.IntentState.open.value = false }; net.magnum.ui.IntentStudioScreen(accent) { net.magnum.ui.IntentState.open.value = false }; return@Surface }
            if (net.magnum.ui.WordsState.open.value) { BackHandler { net.magnum.ui.WordsState.open.value = false }; net.magnum.ui.WordsOfPowerScreen(accent) { net.magnum.ui.WordsState.open.value = false }; return@Surface }
            if (net.magnum.ui.SolomonState.open.value) { BackHandler { net.magnum.ui.SolomonState.open.value = false }; net.magnum.ui.SolomonSpiritsScreen(accent) { net.magnum.ui.SolomonState.open.value = false }; return@Surface }
            if (net.magnum.ui.OperationState.open.value) { BackHandler { net.magnum.ui.OperationState.open.value = false }; net.magnum.ui.OperationPlannerScreen(accent) { net.magnum.ui.OperationState.open.value = false }; return@Surface }
            if (net.magnum.ui.LiberReshState.open.value) { BackHandler { net.magnum.ui.LiberReshState.open.value = false }; net.magnum.ui.LiberReshScreen(accent) { net.magnum.ui.LiberReshState.open.value = false }; return@Surface }
            if (BehenianState.open.value) { BackHandler { BehenianState.open.value = false }; BehenianScreen(accent) { BehenianState.open.value = false }; return@Surface }
            if (MansionState.open.value) { BackHandler { MansionState.open.value = false }; MansionScreen(core, accent) { MansionState.open.value = false }; return@Surface }
            if (YearState.open.value && codex != null) { BackHandler { YearState.open.value = false }; YearScreen(codex!!, accent) { YearState.open.value = false }; return@Surface }
            if (ChartState.open.value && codex != null) { BackHandler { ChartState.open.value = false }; ChartScreen(codex!!, accent) { ChartState.open.value = false }; return@Surface }
            Scaffold(containerColor = Base, bottomBar = { BottomTabs(listOf("Today", "Hours", "Moon", "Elect", "Rituals", "Ledger"), tab) { tab = it } }) { pad ->
                Box(Modifier.padding(pad)) {
                    val c = codex
                    if (c == null) Text("Calculating the sky…", Modifier.padding(24.dp))
                    else tabStates.SaveableStateProvider("tab$tab") { CompositionLocalProvider(net.magnum.ui.LocalPlaceKey provides "c:tab$tab") { when (tab) {
                        0 -> Today(c, accent) { open = it }
                        1 -> Hours(c, accent)
                        2 -> MoonScreen(c, accent)
                        3 -> ElectionScreen(c, accent)
                        4 -> RitualList(core) { open = it }
                        else -> LedgerScreen(c, accent)
                    } } }
                }
            }
        }
    }
}

@Composable
fun Today(c: Codex, accent: Color, onRitual: (String) -> Unit) {
    Column(Modifier.verticalScroll(net.magnum.ui.rememberKeptScrollState()).padding(bottom = 24.dp)) {
        net.magnum.ui.ChapterHero("Cosmos", "${GLYPH[c.dayRuler]} ${c.dayRuler} day · ${c.now.format(DAY)}", "Astra inclinant, non necessitant · the stars incline, they do not compel", c.dayRuler)
        CrashNotice()
        net.magnum.ui.CoronaStellarum(accent) { BehenianState.open.value = true }
        run { val h = c.currentHour; val f = java.time.Duration.between(h.start, c.now).seconds.toFloat() / java.time.Duration.between(h.start, h.end).seconds.coerceAtLeast(1)
            HudRing(GLYPH[h.ruler] ?: "", "${h.ruler} hour", listOf("${h.start.format(HM)} – ${h.end.format(HM)}", "☽ ${c.moon.phaseName} · ${c.moon.sign}"), f, LocalCosmos.current.let { if (it.on) it.glass.edge.first().c() else accent }) }
        Section("Now", accent) {
            KV("Planetary hour", "${GLYPH[c.currentHour.ruler]} ${c.currentHour.ruler}  ${c.currentHour.start.format(HM)}–${c.currentHour.end.format(HM)}")
            val ctxA = LocalContext.current
            val ang = remember(c.currentHour.start) { CoreDb.get(ctxA).hourAngels()[c.currentHour.isDay to ((c.currentHour.index - 1) % 12 + 1)] }
            ang?.let { KV("Angel of the hour (Ars Paulina)", it[1] + if (it[0].isNotBlank()) " · hour ${it[0]}" else "") }
            c.nextHour?.let { KV("Next hour", "${GLYPH[it.ruler]} ${it.ruler} at ${it.start.format(HM)}") }
            KV("Sunrise / sunset", "${c.sunrise.format(HM)} / ${c.sunset.format(HM)}")
            AskBooks("My reading for today", "Write my reading for today from my books: what this day, hour and Moon favour, what they warn against, and one working, one study and one devotion that fit the day.", "Write today's reading from my books") {
                "Date ${c.date}. Day of ${c.dayRuler}. Planetary hour now: ${c.currentHour.ruler} (${if (c.currentHour.isDay) "day" else "night"} hour ${(c.currentHour.index - 1) % 12 + 1}). Moon in ${c.moon.sign}, ${c.moon.phaseName}, ${c.moon.illuminatedPercent}% lit, ${if (c.moon.waxing) "waxing" else "waning"}; mansion ${c.moon.mansion} ${c.moon.mansionName}; void of course now: ${c.moon.voidNow}. Day intent in the app: ${c.dayIntent}" }
        }
        Section("Moon", accent) {
            if (c.moon.voidNow) Text("☽ VOID OF COURSE until ${c.moon.void?.end?.format(HM)} — no new workings", color = net.magnum.ui.Warn, fontWeight = FontWeight.Bold)
            KV("Phase", "${c.moon.phaseName} · ${c.moon.illuminatedPercent}% · ${c.moon.phaseMode}")
            KV("Sign", "%.0f° %s".format(c.moon.degreeInSign, c.moon.sign))
            KV("Mansion", "${c.moon.mansion} ${c.moon.mansionName} (GD sidereal ${c.moon.mansionGD})")
            KV("Mansion uses", c.mansionUses)
            net.magnum.ui.MansionPaintings(c.moon.mansion, size = 120.dp)   // art skin: the tropical mansion's images, Picatrix, Agrippa and Jackson
            KV("Drawing / money", if (c.drawingOk) "Yes — waxing and not void" else "Not now — banish, cleanse, protect")
            c.moon.void?.let { if (!c.moon.voidNow) KV("Next void", "${it.start.format(HM)} → ${it.end.format(HM)} (${it.lastAspect ?: "no aspect"})") }
        }
        run { val ctxD = LocalContext.current   // daily devotions: Heptameron day conjuration, planetary prayers, hymn (opens in Arcana), practices
            DailyDevotions(CoreDb.get(ctxD), onRitual, { n -> runCatching { ctxD.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("arcana://hymn/$n"))) } }, c.dayRuler) }
        net.magnum.ui.HeptarchiaCard(c.dayRuler, accent)
        net.magnum.ui.SevenSpheresCard(accent, c.date)
        Section("Correspondences of ${c.dayRuler}", accent) {
            KV("Divine name", c.planetLinks["divine_name"] ?: "")
            KV("Archangel", c.planetLinks["archangel"] ?: "")
            KV("Angel", c.planetLinks["day_angel"] ?: "")
            KV("Intelligence", c.planetLinks["intelligence"] ?: "")
            KV("Spirit", c.planetLinks["spirit"] ?: "")
            KV("Olympic spirit", c.planetLinks["olympic_spirit"] ?: "")
            c.sephirah?.let { KV("Sephirah", "${it.first} · shadow: ${it.second}") }
            KV("Colour", c.planet["Colours: King scale / Queen scale / common"] ?: "")
            KV("Incense", c.planet["Incense"] ?: ""); KV("Metal", c.planet["Metal"] ?: ""); KV("Stones", c.planet["Stones"] ?: "")
            KV("Orphic hymn", c.planet["Orphic hymn"] ?: ""); KV("Psalm", c.planet["Psalm"] ?: "")
            KV("Virtue / vice", c.planet["Virtue to practise / vice to watch"] ?: "")
            KV("Agrippa square", c.planet["agrippa_table_square"]?.let { "${it}×$it, line ${c.planet["agrippa_table_line"]}, total ${c.planet["agrippa_table_total"]}" } ?: "")
        }
        Section("Sun's decan and angels", accent) {
            // art skin: the painted faces of this decan, Picatrix and Agrippa side by side, each with its source
            c.sunDecan?.name?.let { dn -> net.magnum.ui.DecanPaintings(dn.substringBefore(' '), when (dn.substringAfter(' ').trim()) { "II", "2" -> 2; "III", "3" -> 3; else -> 1 }, size = 132.dp) }
            c.sunDecan?.let { KV("Decan", "${it.name} · ruler ${it.ruler}"); KV("Tarot", it.tarot); KV("Shem pair", it.shem.joinToString(" · ")); KV("Goetia", "${it.goetiaDay} (day) / ${it.goetiaNight} (night)") }
            KV("Shem of the day", c.shemOfDay)
            c.sunDecan?.let { d -> val chk = remember(d.name) { runCatching { val e = AstroEngine(); val z = java.time.ZonedDateTime.now(e.place.zone)
                    val ps = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
                    fun at(t: java.time.ZonedDateTime) = e.time(t).let { tt -> ps.associateWith { e.longitude(it, tt) } }
                    DecanElection.check(d.ruler, at(z), at(z.plusHours(1))) }.getOrNull() }
                chk?.let { cs -> Text("Make this face's image now? ${cs.count { it.pass }} of 3 (Picatrix rule)", Modifier.padding(top = 6.dp), fontSize = 13.sp, color = accent)
                    cs.forEach { k -> Text("${if (k.pass) "✓" else "✗"} ${k.name}: ${k.note}", fontSize = 12.sp, color = if (k.pass) Color(0xFF9FD8A0) else Color(0xFFE0A070)) } } }
            runCatching { AstroEngine().let { e -> Tattva.now(e, java.time.ZonedDateTime.now(e.place.zone)) } }.getOrNull()?.let { (a, b) ->
                KV("Tattva in course (Golden Dawn)", "${a.tattva.name} until ${a.until.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a"))} by the 24-minute course (p. 792); ${b.tattva.name} by the two-hour course (p. 767)") }
            runCatching { KingsQuarter.at(AstroEngine(), java.time.ZonedDateTime.now()) }.getOrNull()?.let { q -> KV("Quarter of the day (Crowhurst)", "${q.king}, King of the ${q.quarter} (${q.element}) until ${q.until.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a"))}") }
            var lore by rememberSaveable { mutableStateOf(false) }
            TextButton(onClick = { lore = !lore }) { Text(if (lore) "Hide the decan's images and names" else "Images, faces, Egyptian names and angels of this decan →") }
            if (lore) {
                val ctx = androidx.compose.ui.platform.LocalContext.current
                val rows = remember(c.sunDecan?.name) { runCatching { val e = AstroEngine(); CoreDb.get(ctx).decanLore(e.decanIndex(e.time(java.time.ZonedDateTime.now(e.place.zone)))) }.getOrDefault(emptyList()) }
                rows.groupBy { it[0] }.forEach { (src, rs) ->
                    Text(src, Modifier.padding(top = 6.dp), fontSize = 12.sp, color = accent)
                    rs.forEach { r -> KV(r[1], r[2]) }
                    Text(rs.map { it[3] }.distinct().joinToString(", "), fontSize = 12.sp, color = net.magnum.ui.Dim)
                }
                c.sunDecan?.name?.let { dn -> val cop = remember(dn) { CoreDb.get(ctx).minedCorrespondences("ARCHIVE-BOOK-PLM-0001", "Decan $dn").filter { it[0] == "Decan $dn" } }
                    if (cop.isNotEmpty()) { Text("Austin Coppock, 36 Faces", Modifier.padding(top = 8.dp), fontSize = 12.sp, color = accent)
                        cop.forEach { r -> KV(r[1].replace('_', ' '), r[2]) }; Text("Paraphrased; pages ${cop.map { it[3] }.distinct().take(4).joinToString(", ")}", fontSize = 12.sp, color = net.magnum.ui.Dim) } }
                Text("Skinner is shown first; Picatrix (your 2019 translation) follows, then Coppock, unmerged.", fontSize = 12.sp, color = Dim)
            }
        }
        runCatching { val e = AstroEngine(); val t = e.time(java.time.ZonedDateTime.now(e.place.zone)); e.longitude("Sun", t) to e.longitude("Moon", t) }.getOrNull()?.let { (sl, ml) ->
            val tide = AurumSolis.tide(sl); val q = AurumSolis.quarter(sl, ml)
            Section("Aurum Solis Temporal Modes", accent) {
                KV("Now", "Tide of $tide · lunar quarter $q")
                listOf(1, 2, 3).forEach { m -> val ok = AurumSolis.permitted(m, q, tide)
                    Text("${if (ok) "✓" else "✗"} Mode $m: " + AurumSolis.RITES.filter { it.second == m }.joinToString("; ") { it.first }, fontSize = 12.sp, color = if (ok) Color(0xFF9FD8A0) else Color(0xFFE0A070)) }
                Text("Denning & Phillips, Planetary Magick p. 106: tides by the equinoxes and solstices (northern seasons as written); mode 1 = quarters 1-2, not Overturning; mode 2 = quarter 2, not Overturning; mode 3 = any but the 4th quarter.", fontSize = 12.sp, color = net.magnum.ui.Dim)
            } }
        EgyptianDaySection(accent)
        Section("Intent", accent) { Text(c.dayIntent) }
        Section("Lunar practice", accent) { Text(c.phasePractice); Spacer(Modifier.height(6.dp)); KV("Mantra", c.phaseMantra); KV("Avoid", c.phaseAvoid) }
        Section("Rituals for now", accent) {
            net.magnum.ui.SigilChips(c.suggestions.map { r -> Triple(r.name + if (r.record != null) " · guided" else "", if (r.record != null) "✠" else "✦") { onRitual(r.id) } }, accent)
        }
        TransitSection(c, accent)
        TimeLordsSection(c, accent)
        net.magnum.ui.SigilChips(listOf(Triple("Sky settings: place, orb, void rule, alerts", "⚙") { SettingsState.open.value = true }), accent, Modifier.padding(horizontal = 12.dp))
        ExportSection(c, accent, onRitual)
    }
}

/** Practice of the day plus exports: calendar file (.ics), daily report (.pdf), snapshot (.json). Files go where the user chooses. */
@Composable
fun ExportSection(c: Codex, accent: Color, onRitual: (String) -> Unit) {
    val ctx = LocalContext.current
    val core = remember { CoreDb.get(ctx) }
    val practice = remember(c.date) { c.practiceRef(core) }
    var msg by rememberSaveable { mutableStateOf("") }
    var pending by remember { mutableStateOf<ByteArray?>(null) }
    fun saver(mime: String) = androidx.activity.result.contract.ActivityResultContracts.CreateDocument(mime)
    val save: (android.net.Uri?) -> Unit = { uri ->
        val bytes = pending
        if (uri != null && bytes != null) msg = try { ctx.contentResolver.openOutputStream(uri)!!.use { it.write(bytes) }; "Saved ${bytes.size} bytes." } catch (e: Exception) { "Could not save: ${e.message}" }
        pending = null
    }
    val ics = androidx.activity.compose.rememberLauncherForActivityResult(saver("text/calendar"), save)
    val pdf = androidx.activity.compose.rememberLauncherForActivityResult(saver("application/pdf"), save)
    val json = androidx.activity.compose.rememberLauncherForActivityResult(saver("application/json"), save)
    Section("Practice of the day", accent) {
        if (practice == null) Text("No practice selected.") else {
            Text(practice.title, fontWeight = FontWeight.Bold)
            Text("Source: ${practice.sourceId ?: "not recorded"} · ${practice.completeness}", fontSize = 12.sp, color = Dim)
            Row {
                TextButton(onClick = { onRitual(practice.practiceId) }) { Text("Open here") }
                TextButton(onClick = {
                    try { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(practice.deepLink)).setPackage("net.magnum.arcana")) }
                    catch (e: Exception) { msg = "Arcana Magnum is not installed." }
                }) { Text("Open in Arcana Magnum") }
            }
        }
    }
    Section("Export today", accent) {
        val eng = remember { AstroEngine() }
        Row {
            TextButton(onClick = { pending = Daily.ics(eng, c.date, practice).toByteArray(); ics.launch("planetary_hours_${c.date}.ics") }) { Text("Calendar .ics") }
            TextButton(onClick = { pending = Daily.pdf(Daily.reportLines(eng, c.now, practice, core.version(), Natal.transits(eng, c.now).take(10).map { "Transit: ${it.transiting} ${it.aspect} natal ${it.natal}, orb %.1f deg, ${if (it.applying) "applying" else "separating"}".format(it.orb) }), "Astra Operandi ${net.magnum.ui.AppInfo.version}"); pdf.launch("daily_report_${c.date}.pdf") }) { Text("Report .pdf") }
            TextButton(onClick = { pending = Daily.snapshotJson(eng, c.now, practice, core.version()).toByteArray(); json.launch("daily_snapshot_${c.date}.json") }) { Text("Data .json") }
        }
        Text("The calendar file can be imported again without creating duplicates.", fontSize = 12.sp, color = Dim)
        if (msg.isNotEmpty()) Text(msg, fontSize = 12.sp, color = accent)
    }
}

@Composable
fun Hours(c: Codex, accent: Color) {
    val core = CoreDb.get(LocalContext.current)
    val angels = remember { core.hourAngels() }
    val hygro = remember(c.date) { core.hygroHours(c.date.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH)) }
    var open by remember { mutableStateOf<Int?>(null) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Planetary hours", "${c.dayRuler} day · sunrise ${c.sunrise.format(HM)}", accent) }
        item { net.magnum.ui.PlanetFigureHero(c.dayRuler, accent, "${c.dayRuler} day · exact figure from your public-domain books") }
        items(c.hours) { h ->
            val now = h.start == c.currentHour.start
            val n = (h.index - 1) % 12 + 1
            val a = angels[h.isDay to n]
            Column(Modifier.fillMaxWidth().background(if (now) (PLANET_COLOR[h.ruler] ?: Gold).copy(alpha = .25f) else Color.Transparent)
                .clickable { open = if (open == h.index) null else h.index }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row {
                    Text("${h.index}", Modifier.width(32.dp), color = Dim)
                    Text("${GLYPH[h.ruler]} ${h.ruler}", Modifier.weight(1f), color = PLANET_COLOR[h.ruler] ?: Gold, fontSize = 16.sp)
                    Text("${h.start.format(HM)} – ${h.end.format(HM)}", fontSize = 14.sp)
                }
                if (a != null) Text("${if (h.isDay) "Day" else "Night"} hour $n${if (a[0].isNotBlank()) " · ${a[0]}" else ""} · angel ${a[1]}",
                    Modifier.padding(start = 32.dp), fontSize = 12.sp, color = net.magnum.ui.Soft)
                val hy = hygro[h.index]
                if (hy != null) Text("Hygromanteia: angel ${hy[2]}${if (hy[6] == "1") " · use: historical only" else if (hy[1].isNotBlank()) " · ${hy[1]}" else ""}",
                    Modifier.padding(start = 32.dp), fontSize = 12.sp, color = net.magnum.ui.Soft)
                if (open == h.index && hy != null) Text("Hygromanteia (Marathakis 2011), Monacensis 70: ${hy[0].ifBlank { "planet not given" }} hour; angel ${hy[2]}, demon ${hy[3]} (p. ${hy[5]}); use p. ${hy[4]}.${if (hy[6] == "1") " The source's use for this hour is aimed at others and is recorded as historical only." else ""} Manuscripts differ; this is one of them.",
                    Modifier.padding(start = 32.dp, top = 4.dp), fontSize = 12.sp, color = Dim)
                if (open == h.index && a != null) Text("As read: ${a[2]}. Ars Paulina, Henson's Complete Lemegeton pp. ${a[3]}. Each angel rules the same numbered hour every day; its office follows the planet of that hour on that weekday (p. 99). Spellings from OCR of a poor scan: check against the page.",
                    Modifier.padding(start = 32.dp, top = 4.dp), fontSize = 12.sp, color = Dim)
            }
        }
    }
}

@Composable
fun MoonScreen(c: Codex, accent: Color) {
    val m = c.moon
    val ctx = LocalContext.current
    val eng = remember { AstroEngine() }
    var month by remember { mutableStateOf<LunarMonth?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(c.date) { runCatching { withContext(Dispatchers.Default) { Lunar.month(eng, c.now, 30) } }.onSuccess { month = it }.onFailure { err = it.message } }
    var pending by remember { mutableStateOf<ByteArray?>(null) }
    val save = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        val bytes = pending; if (uri != null && bytes != null) runCatching { ctx.contentResolver.openOutputStream(uri)!!.use { it.write(bytes) } }; pending = null }
    val D = DateTimeFormatter.ofPattern("EEE d MMM h:mm a")
    Column(Modifier.verticalScroll(net.magnum.ui.rememberKeptScrollState())) {
        TopBar("☽ ${m.phaseName}", WidgetText.moonSubtitle(m), accent)
        net.magnum.ui.PortalGallery("Rooms of the Moon and the stars", listOf(
            net.magnum.ui.Portal("Year ahead", "Phases, ingresses, stations and eclipses", "☉", 12, motto = "Annus · the year") { YearState.open.value = true },
            net.magnum.ui.Portal("Lunar mansions", "The dial of twenty-eight, Picatrix and Jackson", "☽", 28, Color(0xFFB8C7E0), "Mansiones lunae · the Moon's stations") { MansionState.open.value = true },
            net.magnum.ui.Portal("Behenian stars", "The fifteen stars: live places and Moon passages", "✶", 15, Color(0xFFE8D08A), "Stellae fixae · the fixed stars") { BehenianState.open.value = true },
            net.magnum.ui.Portal("Circle of art", "The 9 ft working circle: every name legible, its guide, consecration and the chalk line", "◯", 4, Color(0xFFE3C275), "Circulus · the circle") { net.magnum.ui.ArtCircleState.open.value = true },
            net.magnum.ui.Portal("Intent studio", "Statements of intent, affirmations, sigils, spoken repetition", "✎", 5, Color(0xFFE6C6E8), "Voluntas · the will") { net.magnum.ui.IntentState.open.value = true },
            net.magnum.ui.Portal("Long operations", "Novenas, the six moons, ninety days; count back from a working date", "⧖", 9, Color(0xFFD8B26A), "Opus longum · the long work") { net.magnum.ui.OperationState.open.value = true },
            net.magnum.ui.Portal("Liber Resh", "The four adorations of the Sun: times, facing, words, reminders", "☉", 4, Color(0xFFF0C860), "Resh vel Helios") { net.magnum.ui.LiberReshState.open.value = true },
            net.magnum.ui.Portal("Resting until", "Rest periods and warning signs after a rite, from the books", "☾", 3, Color(0xFFB8C7E0), "Quies · the rest after the work") { net.magnum.ui.AftercareState.open.value = true },
            net.magnum.ui.Portal("Words of power", "Voces magicae of the papyri, with every rite that uses them", "Ω", 7, Color(0xFFB7E0C9), "Voces magicae · the barbarous names") { net.magnum.ui.WordsState.open.value = true },
            net.magnum.ui.Portal("Solomon's spirits", "What afflicts, under which star, and the angel that thwarts it", "✡", 6, Color(0xFFE0C0B0), "Testamentum Salomonis") { net.magnum.ui.SolomonState.open.value = true },
            net.magnum.ui.Portal("Daniel's almanac", "Lunar day, the year and the omens of the sky", "☾", 7, Color(0xFFC9B6E8), "Somniale · the book of omens") { net.magnum.ui.DanielState.open.value = true },
        ), accent, "Luna regit humida · the Moon rules the moist")
        run {
            val core = remember { CoreDb.get(ctx) }; val lp = lunationPhase(m.elongation)
            val rows = remember(m.sign, lp) { runCatching { core.minedCorrespondences("ARCHIVE-BOOK-AST-0006", "") }.getOrDefault(emptyList())
                .filter { it[0] == "Moon in ${m.sign}" || it[0] == "Lunation phase $lp" } }
            if (rows.isNotEmpty()) Section("The Moon now (Haydn Paul)", accent) {
                KV("Lunation phase", "$lp (${"%.0f".format(((m.elongation % 360) + 360) % 360)}° from the Sun)")
                rows.forEach { r -> KV("${r[0]} · ${r[1]}", r[2]) }
                Text("Haydn Paul, The Astrological Moon, paraphrased; pdf pp. ${rows.map { it[3] }.distinct().take(4).joinToString(", ")}. Written for natal Moons; read as the mood of the sky.", fontSize = 12.sp, color = Dim)
            }
        }
        Section("Monthly rites", accent) {
            val nm = remember(c.date) { eng.nextPhase(c.now, 0.0) }; val fm = remember(c.date) { eng.nextPhase(c.now, 180.0) }
            val DD = DateTimeFormatter.ofPattern("EEE d MMM h:mm a")
            Row { Text("New Moon ${nm.format(DD)}", Modifier.weight(1f), fontSize = 13.sp); TextButton(onClick = { RitualLink.id.value = "RIT-190" }) { Text("Rite") } }
            Row { Text("Full Moon ${fm.format(DD)}", Modifier.weight(1f), fontSize = 13.sp); TextButton(onClick = { RitualLink.id.value = "RIT-191" }) { Text("Rite") } }
            val nmSign = remember(nm) { SkyGeometry.SIGNS[(eng.longitude("Sun", eng.time(nm)) / 30).toInt() % 12] }
            val omen = remember(nmSign) { runCatching { CoreDb.get(ctx).minedCorrespondences("ARCHIVE-BOOK-PLM-0034", "New Moon in $nmSign") }.getOrDefault(emptyList()).firstOrNull { it[0] == "New Moon in $nmSign" } }
            omen?.let { KV("New Moon in $nmSign: Burj Nameh observance", it[2]); Text("Persian Zoroastrian omen poem as given by Payam Nabarz, Stellar Magic (paraphrased; pdf p. ${it[3]})", fontSize = 12.sp, color = net.magnum.ui.Dim) }
            Text("A notification arrives at each exact phase and opens the rite.", fontSize = 12.sp, color = Dim)
        }
        Section("Position", accent) {
            KV("Moon", "%.2f° %s".format(m.degreeInSign, m.sign)); KV("Next sign", "${m.void?.nextSign} at ${m.nextIngress.format(HM)}")
            KV("Mansion", "${m.mansion} ${m.mansionName} (GD sidereal ${m.mansionGD})"); KV("Uses (Agrippa)", c.mansionUses)
            net.magnum.ui.MansionPaintings(m.mansion, size = 120.dp)   // art skin: the tropical mansion's images, Picatrix, Agrippa and Jackson
            KV("Phase work", if (m.waxing) "Waxing: drawing, growth, talismans (not while void)" else "Waning: banishing, cleansing, protection, release")
        }
        MoonByBooksSection(c.now, accent)
        Section("Void of course", accent) {
            m.void?.let {
                KV("Status", if (m.voidNow) "VOID now" else "Not void")
                KV("Traditional", "${it.start.format(D)} → ${it.end.format(D)}")
                KV("Modern start", it.modernStart.format(D))
                KV("Last aspect", it.lastAspect ?: "none in this sign")
                Text("Traditional: last Ptolemaic aspect to Sun–Saturn before the sign change. Modern adds Uranus, Neptune, Pluto.", fontSize = 12.sp, color = Dim)
            }
        }
        val mo = month
        if (err != null) Section("Next 30 days", accent) { Text("Could not calculate: $err", color = net.magnum.ui.Warn) }
        else if (mo == null) Section("Next 30 days", accent) { Text("Calculating the lunar month…") }
        else {
            Section("Exact phases", accent) { mo.phases.forEach { (t, n) -> KV(n, t.format(D)) } }
            Section("Signs and void-of-course, next 30 days", accent) {
                mo.signs.forEach { sp ->
                    Text("${sp.sign}: enters ${sp.enter.format(D)}", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    Text("   void ${sp.void.start.format(D)} → ${sp.void.end.format(D)}${sp.void.lastAspect?.let { " (after $it)" } ?: ""}", fontSize = 12.sp, color = net.magnum.ui.Soft)
                }
            }
            Section("Calendar", accent) {
                TextButton(onClick = { pending = Lunar.ics(eng, mo).toByteArray(); save.launch("lunar_month_${c.date}.ics") }) { Text("Export these 30 days as a calendar file (.ics)") }
                Text("Phases, sign changes and void-of-course windows. Re-importing updates events rather than duplicating them.", fontSize = 12.sp, color = Dim)
            }
        }
    }
}

private val SLOTS = listOf("On waking", "Morning rite", "Midday", "Afternoon", "Evening", "Bedtime (LBRP)")

@Composable
fun LedgerScreen(c: Codex, accent: Color) {
    val ctx = LocalContext.current
    val udb = remember { UserDb(ctx) }
    val day = c.date.toString()
    var done by remember(day) { mutableStateOf(udb.slots(day)) }
    var entries by remember { mutableStateOf(udb.list()) }
    var title by rememberSaveable { mutableStateOf("") }; var intent by rememberSaveable { mutableStateOf("") }; var notes by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf("Ritual") }
    Column(Modifier.verticalScroll(net.magnum.ui.rememberKeptScrollState()).padding(bottom = 24.dp)) {
        TopBar("Ledger", "Practice record · ${c.date}", accent)
        Section("Today's slots", accent) {
            SLOTS.forEach { s ->
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                    Checkbox(s in done, { v -> udb.toggle(day, s, v); done = udb.slots(day) }); Text(s)
                }
            }
            Text("${done.size}/${SLOTS.size} done — skipping is fine; the minimum is QC + LBRP.", color = Dim, fontSize = 12.sp)
        }
        Section("Record a working", accent) {
            Row { listOf("Ritual", "Talisman", "Sigil", "Spell", "Divination", "Meditation").forEach { k -> FilterChip(kind == k, { kind = k }, { Text(k, fontSize = 12.sp) }, Modifier.padding(end = 4.dp)) } }
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Title") })
            OutlinedTextField(intent, { intent = it }, Modifier.fillMaxWidth(), label = { Text("Statement of intent") })
            OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notes, sensations, results") })
            val sky = "${c.currentHour.ruler} hour, ${c.dayRuler} day; Moon ${"%.0f".format(c.moon.degreeInSign)}° ${c.moon.sign}, ${c.moon.phaseName} ${c.moon.illuminatedPercent}%, mansion ${c.moon.mansion}${if (c.moon.voidNow) ", VOID" else ""}"
            Text("Sky snapshot: $sky", fontSize = 12.sp, color = Dim)
            Button(onClick = {
                if (title.isNotBlank()) { udb.add(LedgerEntry(0, c.now.toString().take(16), kind, title, intent, sky, notes, "")); entries = udb.list(); title = ""; intent = ""; notes = "" }
            }, Modifier.padding(top = 8.dp)) { Text("Save to Ledger") }
        }
        Section("History (${entries.size})", accent) {
            entries.take(50).forEach { e ->
                Text("${e.at.replace('T', ' ')} · ${e.kind} · ${e.title}", fontWeight = FontWeight.SemiBold)
                Text("${e.intent}\n${e.sky}${if (e.notes.isNotBlank()) "\n" + e.notes else ""}", fontSize = 12.sp, color = Dim)
                Spacer(Modifier.height(8.dp))
            }
            TextButton(onClick = {
                val f = java.io.File(ctx.getExternalFilesDir(null), "ledger.md"); f.writeText(udb.exportMarkdown())
                android.widget.Toast.makeText(ctx, "Exported to ${f.path}", android.widget.Toast.LENGTH_LONG).show()
            }) { Text("Export to Markdown (Obsidian)") }
        }
    }
}

/** Free windows from the plan: Wed–Sun 06:00–11:15 and after 21:45; Mon/Tue all day (settings screen later). */
fun isFree(h: PlanetaryHour): Boolean = Settings.free.isFree(h)

@Composable
fun ElectionScreen(c: Codex, accent: Color) {
    val core = CoreDb.get(LocalContext.current)
    var planet by ElectState.planet
    var drawing by ElectState.drawing
    val key = "$planet|$drawing|" + ZonedDateTime.now(Settings.current.zone).let { "${it.toLocalDate()}T${it.hour}" } + "|" + Settings.current.let { "${it.lat},${it.lon}" }
    var res by remember { mutableStateOf(ElectState.kept[key]) }                     // T-UX-01: a search already made this hour is shown at once
    var err by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(key) {
        ElectState.kept[key]?.let { res = it; return@LaunchedEffect }
        res = null; err = null; ElectState.searches++
        // never hang silently: any failure is shown on screen
        runCatching { withContext(Dispatchers.Default) { Elections.find(AstroEngine(), planet, drawing, ZonedDateTime.now(Settings.current.zone), 14, ::isFree) } }
            .onSuccess { res = it; if (ElectState.kept.size > 24) ElectState.kept.clear(); ElectState.kept[key] = it }.onFailure { err = "${it.javaClass.simpleName}: ${it.message}" }
    }
    val F = DateTimeFormatter.ofPattern("EEE d MMM h:mm a")
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Elections", "Best $planet hours in the next 14 days", accent) }
        item {
            androidx.compose.foundation.lazy.LazyRow(Modifier.padding(horizontal = 8.dp)) { items(CHALDEAN) { p -> FilterChip(planet == p, { planet = p }, { Text("${GLYPH[p] ?: ""} $p") }, Modifier.padding(2.dp)) } }
            Row(Modifier.padding(horizontal = 8.dp)) {
                FilterChip(drawing, { drawing = true }, { Text("Drawing / growth") }, Modifier.padding(2.dp))
                FilterChip(!drawing, { drawing = false }, { Text("Banishing / removal") }, Modifier.padding(2.dp))
            }
            Text("Practical election: scores the planet's own hours by day, sect, Moon phase, void of course, the Sun's rays, the Via Combusta, dignity, retrograde and your free time. Tap Why? for the rule and page behind each factor. Guidance from traditional rules, not a guarantee.",
                Modifier.padding(12.dp), fontSize = 12.sp, color = Dim)
        }
        val r = res
        if (err != null) item { Text("The search failed: $err", Modifier.padding(16.dp), color = net.magnum.ui.Warn) }
        else if (r == null) item { Text("Searching 14 days of $planet hours…", Modifier.padding(16.dp)) }
        else if (r.isEmpty()) item { Text("No $planet hours found in the next 14 days.", Modifier.padding(16.dp)) }
        else { item { val common = r.map { it.cautions.toSet() }.reduce { x, y -> x intersect y }; val clean = r.count { it.cautions.isEmpty() }
            Section("The fortnight for $planet", accent, Modifier.semantics { contentDescription = "Election summary" }) {
                Text(if (clean > 0) "$clean of the best ${r.size} hours carry no caution. Best score ${r.first().score}." else "No $planet hour in the next 14 days is free of cautions. The best available scores ${r.first().score}.",
                    fontSize = 14.sp, color = if (clean > 0) Color(0xFF9FD8A0) else Color(0xFFFFB074))
                if (common.isNotEmpty()) { Text("What holds every one of these hours back:", Modifier.padding(top = 4.dp), fontSize = 12.sp, color = Dim)
                    common.forEach { Text("⚠ $it", fontSize = 13.sp, color = Color(0xFFFFB074)) }
                    Text("These belong to the planet's present state or the season, so no hour in this span escapes them. Work with the best hour and name the weakness in the rite, or wait for the planet's condition to change (see Planetary condition).", fontSize = 12.sp, color = Dim) } } }
          items(r) { e ->
            var why by remember(e.hour.start) { mutableStateOf(false) }
            Section("${e.hour.start.format(F)} – ${e.hour.end.format(HM)} · score ${e.score}", PLANET_COLOR[planet] ?: accent) {
                Text("✓ " + e.reasons.joinToString("  ✓ "), fontSize = 13.sp)
                if (e.cautions.isNotEmpty()) Text("⚠ " + e.cautions.joinToString("  ⚠ "), fontSize = 13.sp, color = Color(0xFFFFB074))
                TextButton(onClick = { why = !why }) { Text(if (why) "Hide the rules" else "Why? Rules from your books") }
                if (why) e.factors.forEach { f ->
                    Text("${if (f.points >= 0) "+" else ""}${f.points}  ${f.text}", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    core.electBasis(f.key).forEach { (book, page, rule) ->
                        Text(rule, fontSize = 12.sp); Text("$book, p. $page", fontSize = 12.sp, color = accent)
                    }
                }
            }
        }
        }
        item { BookElectionsSection(c.now, planet, accent) }
        item { SealWindowsSection(c.now, accent) }
    }
}


/** Transits to the natal chart, and the natal positions themselves. Calculated on the device; symbolism is not a prediction. */
@Composable
fun TransitSection(c: Codex, accent: Color) {
    val eng = remember { AstroEngine() }
    val natal = remember { Natal.points(eng) }
    val tr = remember(c.now.toLocalDate(), c.currentHour.start) { Natal.transits(eng, c.now, Settings.transitOrb, natal) }
    var showNatal by rememberSaveable { mutableStateOf(false) }
    Section("Transits to your chart (orb ≤ ${"%.0f".format(Settings.transitOrb)}°)", accent) {
        if (tr.isEmpty()) Text("No transits within orb right now.")
        TextButton({ TransitsState.open.value = true }) { Text("Transits in depth: any day, ranked, with houses, practice and your books →") }
        tr.take(10).forEach { t -> var open by rememberSaveable(t.transiting + t.aspect + t.natal) { mutableStateOf(false) }
            val m = remember(t.transiting, t.aspect, t.natal, t.applying) { TransitReading.read(t.transiting, t.aspect, t.natal, t.applying) }
            Column(Modifier.fillMaxWidth().clickable { open = !open }.padding(vertical = 4.dp)) {
                KV("${GLYPH[t.transiting] ?: ""} ${t.transiting} ${t.aspect} ${GLYPH[t.natal] ?: ""} ${t.natal}", "%.1f° %s".format(t.orb, if (t.applying) "applying" else "separating"))
                if (open) { Text(m.meaning, fontSize = 14.sp, lineHeight = 20.sp)
                    natal[t.natal]?.let { nl -> val hN = net.magnum.core.NatalReading.houseOf(nl, Natal.ASC); val hT = net.magnum.core.NatalReading.houseOf(t.transitLon, Natal.ASC)
                        Text("Where it lands: your natal ${t.natal} stands in house $hN (${net.magnum.core.NatalReading.HOUSE_TOPICS[hN - 1]}); ${t.transiting} is passing through your house $hT (${net.magnum.core.NatalReading.HOUSE_TOPICS[hT - 1]}).", fontSize = 14.sp, lineHeight = 20.sp) }
                    Text("For practice: " + m.practice, fontSize = 14.sp, lineHeight = 20.sp, color = when (m.tone) { 1 -> Color(0xFF9FD8A0); -1 -> Color(0xFFE0A070); else -> Color.Unspecified })
                    Text("Composed from the traditional natures of the planets and aspects; your books' readings are in Extended chart, Reading.", fontSize = 12.sp, color = net.magnum.ui.Dim) }
                else Text(m.headline + " · tap for its meaning", fontSize = 12.sp, color = net.magnum.ui.Dim) } }
        net.magnum.ui.SigilChips(listOf(
            Triple("Transits in depth", "☌") { TransitsState.open.value = true },
            Triple(if (showNatal) "Hide positions" else "Natal positions", "☉") { showNatal = !showNatal },
            Triple("Chart wheel", "♈") { ChartState.open.value = true },
            Triple("Houses", "Ⅻ") { HousesState.open.value = true },
            Triple("Read my chart", "✧") { ChartReadState.open.value = true },
            Triple("Forecast", "☄") { ForecastState.open.value = true },
            Triple("Extended chart", "✶") { ExtendedChartState.open.value = true },
            Triple("Returns · horary · synastry", "☍") { AstroToolsState.open.value = true }), accent)
        if (showNatal) {
            natal.forEach { (p, l) -> KV("${GLYPH[p] ?: ""} $p", Natal.format(l)) }
            Text("Tropical zodiac. Planets calculated by the app and checked against the Swiss Ephemeris chart on file (within 1′). Ascendant and Midheaven are the Swiss Ephemeris values.", fontSize = 12.sp, color = Dim)
        }
    }
    net.magnum.ui.PortalGallery("Workings for your chart", listOf(
        net.magnum.ui.Portal("Talisman election", "Warnock: when to make it, now and the next windows", "⛤", 5, Color(0xFFE0B85A), "Electio · the choosing of the time") { TalismanState.open.value = true },
        net.magnum.ui.Portal("Talismans for your chart", "Warnock's natal test and the name of the genius", "✡", 6, Color(0xFF9FD4B0), "Genius · the guiding spirit") { net.magnum.ui.GeniusState.open.value = true },
        net.magnum.ui.Portal("Planetary condition", "Sect and solar phase, after Demetra George", "☉", 9, Color(0xFFF2B636), "Conditio · the state of a planet") { net.magnum.ui.ConditionState.open.value = true },
        net.magnum.ui.Portal("Astrology lexicon", "Devore's encyclopedia: parts, stars and terms", "א", 22, Color(0xFFB9A6D8), "Lexicon · the word-book") { LexiconState.open.value = true },
    ), accent)
}


/** Hellenistic time lords from the natal chart (Brennan): sect, Lots, this year's profection, zodiacal releasing from Spirit and Fortune. */
@Composable
fun TimeLordsSection(c: Codex, accent: Color) {
    val core = CoreDb.get(LocalContext.current)
    val eng = remember { AstroEngine() }
    val D = DateTimeFormatter.ofPattern("d MMM yyyy")
    val data = remember(c.date) { runCatching {
        val pos = Natal.positions(eng); val sun = pos.getValue("Sun"); val moon = pos.getValue("Moon")
        val day = Hellenistic.isDay(Natal.ASC, sun)
        val f = Hellenistic.fortune(Natal.ASC, sun, moon, day); val sp = Hellenistic.spirit(Natal.ASC, sun, moon, day)
        val prof = Hellenistic.profection(Natal.ASC, Natal.BIRTH.toLocalDate(), c.date)
        val years = core.zrYears(); val bounds = core.bounds()
        fun now(lot: Double) = Hellenistic.releasing(Hellenistic.sign(lot), Natal.BIRTH, years, c.now.plusYears(2))
            .firstOrNull { !c.now.isBefore(it.first.start) && c.now.isBefore(it.first.end) }?.let { (l1, l2s) -> Triple(l1, l2s.firstOrNull { !c.now.isBefore(it.start) && c.now.isBefore(it.end) }, l2s.firstOrNull { it.start.isAfter(c.now) }) }
        mapOf("day" to day, "f" to f, "s" to sp, "prof" to prof, "zrS" to now(sp), "zrF" to now(f), "pos" to pos, "bounds" to bounds)
    } }
    data.getOrNull()?.let { FirdariaCard(accent, it["day"] as Boolean, c.date) }
    DecennialsCard(accent, c.date)
    LilithCard(accent, java.time.ZonedDateTime.now(Settings.current.zone))
    LifeTimesSection(c.now, accent)
    TestimonySection(accent)
    Section("Time lords (Hellenistic, Brennan)", accent) {
        val d = data.getOrNull()
        if (d == null) { Text("Could not calculate: ${data.exceptionOrNull()?.message}", color = net.magnum.ui.Warn); return@Section }
        val f = d["f"] as Double; val sp = d["s"] as Double; val prof = d["prof"] as Hellenistic.Profection
        @Suppress("UNCHECKED_CAST") val pos = d["pos"] as Map<String, Double>
        KV("Chart sect", if (d["day"] as Boolean) "Day chart: the Sun is above the horizon (p. 219)" else "Night chart (p. 219)")
        KV("Lot of Fortune", "${Natal.format(f)} · place ${Hellenistic.place(f, Natal.ASC)} (body, livelihood)")
        KV("Lot of Spirit", "${Natal.format(sp)} · place ${Hellenistic.place(sp, Natal.ASC)} (action, career)")
        KV("Year (profection)", "Age ${prof.age}: ${prof.sign}, place ${prof.place}")
        val lp = pos[prof.lord]
        KV("Lord of the year", "${GLYPH[prof.lord] ?: ""} ${prof.lord}${lp?.let { ", natal ${Natal.format(it)}, place ${Hellenistic.place(it, Natal.ASC)}" } ?: ""}")
        run { val age = java.time.Duration.between(Natal.BIRTH, java.time.ZonedDateTime.now(Natal.BIRTH.zone)).toDays() / 365.2422
            val pt = AgeLords.ptolemy(age); val lo = AgeLords.leo(age)
            KV("Ages of man (Ptolemy)", "${GLYPH[pt.lord] ?: ""} ${pt.lord}, ${AgeLords.STAGE[pt.lord] ?: "second infancy"}, ages ${pt.from.toInt()}-${pt.to.toInt()}")
            KV("Seven-year sign (Alan Leo)", "${lo.lord}, ages ${lo.from.toInt()}-${lo.to.toInt()} · ${AgeLords.season(age)} of the 84-year round")
            Text("Symbolic periods as Anthony Louis tabulates them (Secrets of Predictive Astrology, pdf pp. 59-60, 70).", fontSize = 12.sp, color = Dim) }
        @Composable fun zr(label: String, t: Triple<Hellenistic.Period, Hellenistic.Period?, Hellenistic.Period?>?) {
            if (t == null) return
            val (l1, l2, next) = t; val fs = Hellenistic.sign(f)
            fun peak(s: String) = Hellenistic.angularToFortune(s, fs)?.let { " · ${it}th from Fortune${if (it == 10) " (peak)" else ""}" } ?: ""
            KV(label, "${l1.sign} ${l1.start.format(D)} – ${l1.end.format(D)}${peak(l1.sign)}")
            l2?.let { KV("  sub-period", "${it.sign} until ${it.end.format(D)}${if (it.loosing) " · loosing of the bond" else ""}${peak(it.sign)}") }
            next?.let { KV("  next", "${it.sign} from ${it.start.format(D)}${if (it.loosing) " · LOOSING OF THE BOND" else ""}") }
        }
        @Suppress("UNCHECKED_CAST") zr("Releasing from Spirit", d["zrS"] as Triple<Hellenistic.Period, Hellenistic.Period?, Hellenistic.Period?>?)
        @Suppress("UNCHECKED_CAST") zr("Releasing from Fortune", d["zrF"] as Triple<Hellenistic.Period, Hellenistic.Period?, Hellenistic.Period?>?)
        @Suppress("UNCHECKED_CAST") val b = d["bounds"] as Map<String, List<String>>
        Text("Natal planets: sign lord · bound lord (Egyptian bounds, p. 304)", fontSize = 12.sp, color = accent, modifier = Modifier.padding(top = 6.dp))
        pos.forEach { (p, l) -> KV("${GLYPH[p] ?: ""} $p", "${Natal.format(l)} · place ${Hellenistic.place(l, Natal.ASC)} · ${Hellenistic.LORD[Hellenistic.sign(l)]} · bound ${Hellenistic.boundLord(l, b) ?: "?"}") }
        Text("Whole sign places from your Ascendant. Releasing uses 360-day years and 30-day months, as Brennan describes. These are the tradition's timing techniques, not predictions.", fontSize = 12.sp, color = Dim)
    }
}


object ChartState { val open = mutableStateOf(false) }

/**
 * Natal chart wheel: whole sign houses from the Ascendant (Ascendant at the left), natal planets on the inner ring,
 * today's transits on the outer ring, Ptolemaic aspect lines between natal planets (orb 6°). Drawn from calculated positions.
 */
@Composable
fun ChartScreen(c: Codex, accent: Color, onBack: () -> Unit) {
    val eng = remember { AstroEngine() }
    val natal = remember { Natal.points(eng) }
    val transit = remember(c.currentHour.start) { eng.time(c.now).let { t -> Natal.BODIES.associateWith { eng.longitude(it, t) } } }
    val aspects = remember { Natal.natalAspects(Natal.positions(eng)) }
    var showTransits by rememberSaveable { mutableStateOf(true) }
    val SG = listOf("♈\uFE0E", "♉\uFE0E", "♊\uFE0E", "♋\uFE0E", "♌\uFE0E", "♍\uFE0E", "♎\uFE0E", "♏\uFE0E", "♐\uFE0E", "♑\uFE0E", "♒\uFE0E", "♓\uFE0E")
    val ASPC = mapOf("conjunct" to Color(0xFFE3C169), "sextile" to Color(0xFF6FA8DC), "square" to Color(0xFFE06666), "trine" to Color(0xFF93C47D), "opposite" to Color(0xFFE06666))
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Natal chart", Natal.summary() + " · tropical · whole sign", accent, onBack = onBack) }
        item {
            androidx.compose.foundation.Canvas(Modifier.magnify("Chart wheel", "Astrology chart").fillMaxWidth().aspectRatio(1f).padding(8.dp)) {
                val cx = size.width / 2; val cy = size.height / 2; val R = size.minDimension / 2
                val ascSign0 = (Natal.ASC / 30).toInt() * 30.0
                // ecliptic longitude -> screen angle: Ascendant degree at 180° (left), increasing counter-clockwise
                fun ang(lon: Double) = Math.toRadians(180.0 + (lon - Natal.ASC))
                fun pt(lon: Double, r: Float) = androidx.compose.ui.geometry.Offset(cx + r * kotlin.math.cos(ang(lon)).toFloat(), cy - r * kotlin.math.sin(ang(lon)).toFloat())
                val paint = android.graphics.Paint().apply { isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER }
                fun label(t: String, o: androidx.compose.ui.geometry.Offset, sizePx: Float, col: Int) { paint.textSize = sizePx; paint.color = col; drawContext.canvas.nativeCanvas.drawText(t, o.x, o.y + sizePx / 3, paint) }
                val line = Color(0x66E3C169)
                drawCircle(line, R * .98f, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                drawCircle(line, R * .84f, style = androidx.compose.ui.graphics.drawscope.Stroke(2f))
                drawCircle(line, R * .55f, style = androidx.compose.ui.graphics.drawscope.Stroke(1.5f))
                for (i in 0 until 12) {
                    val start = ascSign0 + i * 30
                    drawLine(line, pt(start, R * .55f), pt(start, R * .98f), 1.5f)
                    label(SG[((start / 30).toInt()) % 12], pt(start + 15, R * .91f), R * .085f, android.graphics.Color.rgb(227, 193, 105))
                    label("${i + 1}", pt(start + 15, R * .60f), R * .045f, android.graphics.Color.rgb(140, 136, 168))
                }
                drawLine(accent, pt(Natal.ASC, R * .40f), pt(Natal.ASC, R * 1.0f), 4f); label("ASC", pt(Natal.ASC, R * .35f), R * .045f, android.graphics.Color.WHITE)
                drawLine(accent, pt(Natal.MC, R * .40f), pt(Natal.MC, R * 1.0f), 3f); label("MC", pt(Natal.MC, R * .35f), R * .045f, android.graphics.Color.WHITE)
                aspects.forEach { a -> drawLine(ASPC[a.name] ?: line, pt(natal.getValue(a.a), R * .53f), pt(natal.getValue(a.b), R * .53f), if (a.orb < 2) 2.5f else 1.2f) }
                // natal planets, nudged apart when crowded
                val placed = mutableListOf<Double>()
                Natal.BODIES.sortedBy { natal.getValue(it) }.forEach { p ->
                    var l = natal.getValue(p); while (placed.any { kotlin.math.abs(((it - l + 540) % 360) - 180) < 7 }) l += 7.0; placed += l
                    drawLine(Color.White, pt(natal.getValue(p), R * .55f), pt(natal.getValue(p), R * .58f), 2f)
                    label(GLYPH[p] ?: p.take(2), pt(l, R * .70f), R * .075f, android.graphics.Color.WHITE)
                }
                if (showTransits) Natal.BODIES.forEach { p ->
                    drawCircle(Color(0xFF6FA8DC), R * .012f, pt(transit.getValue(p), R * .84f))
                    label(GLYPH[p] ?: p.take(2), pt(transit.getValue(p), R * 1.0f + R * 0.0f - R * .06f), R * .05f, android.graphics.Color.rgb(111, 168, 220))
                }
            }
        }
        item { Row(Modifier.padding(horizontal = 12.dp)) { FilterChip(showTransits, { showTransits = !showTransits }, { Text("Today's transits (blue)") }) } }
        item {
            Section("Positions", accent) {
                natal.forEach { (p, l) -> KV("${GLYPH[p] ?: ""} $p", "${Natal.format(l)} · house ${Hellenistic.place(l, Natal.ASC)}${if (showTransits && p in transit) " · now ${Natal.format(transit.getValue(p))}" else ""}") }
            }
        }
        item {
            Section("Natal aspects (orb ≤ 6°)", accent) { aspects.forEach { a -> KV("${GLYPH[a.a] ?: ""} ${a.a} ${a.name} ${GLYPH[a.b] ?: ""} ${a.b}", "%.1f°".format(a.orb)) } }
        }
        item { Text("Planets calculated by the app (checked against your Swiss Ephemeris chart within 1′); Ascendant and Midheaven from that chart. Tropical zodiac, whole sign houses from the Ascendant.",
            Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}


/** Elect tab planet, settable from a link: astra://elect/<Planet> (used by Arcana's pentacle pages). */
object ElectState {
    val planet = mutableStateOf("Jupiter")
    val drawing = mutableStateOf(true)
    /** Election searches already made, by planet, kind, hour and place: opening another screen and coming back does not repeat a search. */
    val kept = HashMap<String, List<Election>>()
    var searches = 0
    fun fromLink(u: android.net.Uri?) { if (u?.host == "elect") u.pathSegments.firstOrNull()?.takeIf { it in CHALDEAN }?.let { planet.value = it } }
}


object YearState { val open = mutableStateOf(false) }

/** The coming 12 months of sky events, filterable, exportable as one calendar file. */
@Composable
fun YearScreen(c: Codex, accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val eng = remember { AstroEngine() }
    var ev by remember { mutableStateOf<List<SkyEvent>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { runCatching { withContext(Dispatchers.Default) { Year.events(eng, c.now, 366) } }.onSuccess { ev = it }.onFailure { err = it.message } }
    val kinds = listOf("phase" to "Moon phases", "ingress" to "Sign changes", "station" to "Stations", "eclipse" to "Eclipses")
    var on by remember { mutableStateOf(setOf("ingress", "station", "eclipse")) }
    var pending by remember { mutableStateOf<ByteArray?>(null) }
    val save = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.CreateDocument("text/calendar")) { uri ->
        val b = pending; if (uri != null && b != null) runCatching { ctx.contentResolver.openOutputStream(uri)!!.use { it.write(b) } }; pending = null }
    val M = DateTimeFormatter.ofPattern("MMMM yyyy"); val D = DateTimeFormatter.ofPattern("EEE d MMM h:mm a")
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Year ahead", "From ${c.date} · geocentric, tropical", accent, onBack = onBack) }
        item { androidx.compose.foundation.lazy.LazyRow(Modifier.padding(horizontal = 8.dp)) { items(kinds) { (k, l) -> FilterChip(k in on, { on = if (k in on) on - k else on + k }, { Text(l) }, Modifier.padding(2.dp)) } } }
        val e = ev
        if (err != null) item { Text("Could not calculate: $err", Modifier.padding(16.dp), color = net.magnum.ui.Warn) }
        else if (e == null) item { Text("Calculating the year…", Modifier.padding(16.dp)) }
        else {
            val shown = e.filter { it.kind in on }
            item { TextButton(onClick = { pending = Year.ics(shown, c.now).toByteArray(); save.launch("sky_year_${c.date}.ics") }, Modifier.padding(horizontal = 8.dp)) { Text("Export ${shown.size} events as a calendar file (.ics)") } }
            var month = ""
            shown.forEach { x ->
                val mm = x.at.format(M)
                if (mm != month) { month = mm; item { Text(mm, Modifier.padding(start = 16.dp, top = 14.dp), color = accent, fontSize = 16.sp) } }
                item {
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 5.dp)) {
                        Text(when (x.kind) { "phase" -> "☽"; "eclipse" -> "◐"; "station" -> "℞"; else -> "→" }, Modifier.width(26.dp), color = accent)
                        Column { Text(x.title, fontSize = 14.sp, fontWeight = if (x.kind == "eclipse") FontWeight.Bold else FontWeight.Normal); Text("${x.at.format(D)} · ${x.detail}", fontSize = 12.sp, color = Dim) }
                    }
                }
            }
        }
        item { Text("Calculated on the phone by Astronomy Engine. Ingress and station times are found to within a minute; eclipse visibility depends on where you are.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}


/** astra://ritual/<id> opens a ritual (used by the New and Full Moon notifications). */
object RitualLink {
    val id = mutableStateOf<String?>(null)
    fun from(u: android.net.Uri?) { if (u?.host == "ritual") u.pathSegments.firstOrNull()?.let { id.value = it } }
}

object SettingsState { val open = mutableStateOf(false) }

/** The day ruler's own prayer in Picatrix 3.7 (record PLM-0027, Attrell & Porreca 2019): first form for each planet. */
val PICATRIX_PRAYER = mapOf("Saturn" to "MR-PLM-0027-05", "Jupiter" to "MR-PLM-0027-07", "Mars" to "MR-PLM-0027-11", "Sun" to "MR-PLM-0027-13",
    "Venus" to "MR-PLM-0027-15", "Mercury" to "MR-PLM-0027-17", "Moon" to "MR-PLM-0027-18")

object LibState { val open = androidx.compose.runtime.mutableStateOf(false) }

object TextsState { val open = androidx.compose.runtime.mutableStateOf(false) }
object TalismanState { val open = androidx.compose.runtime.mutableStateOf(false) }
object SquaresState { val open = androidx.compose.runtime.mutableStateOf(false) }
object ScryState { val open = androidx.compose.runtime.mutableStateOf(false) }
object AmuletState { val open = androidx.compose.runtime.mutableStateOf(false) }

/** Today's Egyptian day, festival and auspice, the god of the present day hour and the incense of the Sun's station (Rankine, Heka). */
@Composable
private fun EgyptianDaySection(accent: Color) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val days = remember { runCatching { val a = org.json.JSONObject(ctx.assets.open("egyptian_calendar.json").bufferedReader().use { it.readText() }).getJSONArray("days")
        List(a.length()) { a.getJSONObject(it) } }.getOrDefault(emptyList()) }
    if (days.size != 365) return
    val eng = remember { AstroEngine() }; val now = remember { java.time.ZonedDateTime.now(eng.place.zone) }
    val ed = remember { EgyptianDay.of(now.toLocalDate()) }; val row = days[ed.index]
    var week by rememberSaveable { mutableStateOf(false) }
    fun col(a: String) = when { a.contains("good", true) -> Color(0xFF9FD8A0); a.contains("bad", true) -> Color(0xFFE0A070); else -> net.magnum.ui.Dim }
    Section("Egyptian day", accent, Modifier.semantics { contentDescription = "Egyptian day" }) {
        KV("Date", if (ed.epagomenal) "Epagomenal day ${ed.day} (${ed.season})" else "${ed.month} ${ed.day} · ${ed.season}")
        Text("Auspice: ${row.optString("a").let { if (it == "-") "not given" else it }}", fontSize = 14.sp, color = col(row.optString("a")))
        if (row.optString("f").isNotBlank()) KV("Festival", row.optString("f"))
        if (ed.epagomenal) Text("The five days upon the year: the book holds them unfit for magic, though feasts may be kept.", fontSize = 12.sp, color = Color(0xFFE0A070))
        runCatching { eng.sunEvent(now.toLocalDate(), true) to eng.sunEvent(now.toLocalDate(), false) }.getOrNull()?.let { (rise, set) ->
            val h = EgyptianDay.hour(now, rise, set)
            KV("Hour", h?.let { "day hour ${it.first}: ${it.second}" } ?: "night (the book lists gods for the twelve day hours only)")
            KV("Incense now", EgyptianDay.incense(now, rise, set)) }
        TextButton({ week = !week }) { Text(if (week) "Hide the coming days" else "The next seven days →") }
        if (week) (1..7).forEach { i -> val dt = now.toLocalDate().plusDays(i.toLong()); val e = EgyptianDay.of(dt); val r = days[e.index]
            Text("${dt.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM"))} · ${e.month} ${e.day} · ${r.optString("a").let { if (it == "-") "not given" else it }}" + r.optString("f").let { if (it.isBlank()) "" else " · $it" },
                fontSize = 12.sp, color = col(r.optString("a")), modifier = Modifier.padding(top = 3.dp)) }
        val lunar = remember { runCatching { org.json.JSONObject(ctx.assets.open("egyptian_calendar.json").bufferedReader().use { it.readText() }).optJSONObject("lunar") }.getOrNull() }
        val lm = remember { runCatching { val last = HekateMonth.lastNew(eng, now)!!; val next = HekateMonth.nextNew(eng, now)!!
            val full = eng.nextPhase(last, 180.0); Triple(last.toLocalDate(), next.toLocalDate(), full.toLocalDate()) }.getOrNull() }
        if (lm != null) { val (last, next, full) = lm; val ld = EgyptianLunar.day(last, now.toLocalDate())
            val fullDay = EgyptianLunar.day(last, full); val lastDay = EgyptianLunar.day(last, next.minusDays(1))
            Text("Compare: the lunar reckoning", Modifier.padding(top = 10.dp), fontSize = 13.sp, color = accent)
            KV("Lunar day", "$ld of ${lastDay} (day 1 = the New Moon's day)")
            lunar?.optJSONObject("khonsu")?.optJSONArray("rows")?.let { rs -> if (ld in 1..15) KV("God entering the Moon's eye", rs.getJSONArray(ld - 1).getString(1) + " (Khonsu temple, Karnak; Morgan p. ${lunar.optJSONObject("khonsu")?.optString("page")})") }
            lunar?.optJSONObject("letters")?.optJSONArray("rows")?.let { rs -> if (ld in 1..30) { val r = rs.getJSONArray(ld - 1)
                KV("Letter of the day", "${r.getString(1)} · ${r.getString(3).ifBlank { "no image given" }} · ${r.getString(4)} (Morgan's own proposal, p. ${lunar.optJSONObject("letters")?.optString("page")})") } }
            EgyptianLunar.recitation(ld, fullDay, lastDay)?.let { Text("Tonight: the Great Recitation for the dead ($it), Reidy, Eternal Egypt pp. 121-126.", fontSize = 13.sp, color = Color(0xFF9FD8A0)) }
            if (ld == 6 || ld == 15) Text("Morgan marks lunar days 6 and 15 as festivals (Egyptian Magick p. 376).", fontSize = 12.sp, color = net.magnum.ui.Dim) }
        Text("David Rankine, Heka (2nd ed. 2022), pp. 134, 154-172, p. ${row.optString("p")} for today. A festival on a bad day is not bad for that festival. The book fixes the year at 1 August and does not treat 29 February (shown as 28 February). A modern reckoning, not the ancient wandering year.", fontSize = 12.sp, color = net.magnum.ui.Dim)
    }
}
