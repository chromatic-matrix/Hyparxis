package net.magus.app

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.*
import net.magnum.ui.*
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Magus home (1.13.0): the brass observatory. Astrolabe with the sky and the day's planetary hours, today's rulers,
 * Moon and lunation phase, time lords, your practice trackers, and doors into every Magus page and tracker. The
 * original web pages (Practice, Clock, Cosmos, Sigils) are unchanged and open from here.
 */
/** Shown under the astrolabe: the moment displayed, how far from now, and a way back; or the gesture hint. */
@Composable
private fun TravelBar(s: Sky, travelling: Boolean, offsetMin: Float, onNow: () -> Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        if (travelling) {
            val m = (offsetMin / 10f).toInt() * 10; val sign = if (m < 0) "−" else "+"; val a = kotlin.math.abs(m)
            Column(Modifier.weight(1f)) {
                Text(s.now.format(DateTimeFormatter.ofPattern("EEE d MMM · h:mm a")), color = Color(0xFF9CC4FF), fontFamily = TitleFont, fontSize = 15.sp)
                Text("Time travel $sign${a / 1440}d ${a % 1440 / 60}h ${a % 60}m · planets, hours and Moon recalculated", color = Dim, fontSize = 12.sp)
            }
            OutlinedButton(onNow) { Text("Return to now") }
        } else Text("Turn the ring to travel in time (one turn = 24 hours) · tap a planet", Modifier.fillMaxWidth(), color = Dim, fontSize = 12.sp,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
    }
}

/** Selected planet: position, motion, calculated aspects to the other bodies, and its hours today. */
@Composable
private fun PlanetCard(n: String, s: Sky, onClose: () -> Unit) {
    Section("${GLYPH[n] ?: ""} $n", PLANET_COLOR[n] ?: Brass) {
        KV("Position", SkyGeometry.format(s.planets.getValue(n)))
        s.motion[n]?.let { KV("Motion", "%+.2f° a day%s".format(it, if (it < 0) " · retrograde" else "")) }
        val hits = SkyGeometry.aspects(s.planets).filter { it.a == n || it.b == n }
        KV("Aspects", if (hits.isEmpty()) "none within orb" else hits.joinToString("\n") { h -> "${h.aspect} ${if (h.a == n) h.b else h.a} (orb %.1f°)".format(h.orb) })
        val own = s.hours.filter { it.ruler == n }
        KV("Its hours", own.joinToString(", ") { it.start.format(DateTimeFormatter.ofPattern("h:mm a")) })
        TextButton(onClose) { Text("Clear selection") }
    }
}

class ObservatoryActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        AppStyle.defaultTitle = "cinzel"
        Settings.load(this)
        setContent { var tick by remember { mutableIntStateOf(0) }
            MagnumTheme(Brass) { key(tick) { Observatory(this) { tick++ } } } }
    }
}

private data class Sky(val planets: Map<String, Double>, val hours: List<PlanetaryHour>, val cur: Int, val frac: Float, val day: String, val moon: MoonState, val now: ZonedDateTime,
                       val retro: Set<String>, val motion: Map<String, Double>)

private val BODIES = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")

private fun skyAt(eng: AstroEngine, now: ZonedDateTime): Sky {
    val t = eng.time(now); val t2 = eng.time(now.plusHours(12))
    val date = Daily.planetaryDate(eng, now); val hs = eng.planetaryHours(date)
    val i = hs.indexOfFirst { !now.isBefore(it.start) && now.isBefore(it.end) }.coerceAtLeast(0)
    val f = Duration.between(hs[i].start, now).seconds.toFloat() / Duration.between(hs[i].start, hs[i].end).seconds.coerceAtLeast(1)
    val lon = BODIES.associateWith { eng.longitude(it, t) }
    val motion = BODIES.associateWith { SkyGeometry.dailyMotion(lon.getValue(it), eng.longitude(it, t2), 12.0) }
    return Sky(lon, hs, i, f, eng.dayRuler(date), eng.moon(now), now, motion.filterValues { it < 0 }.keys, motion)
}

/** Asset readers for the Observatory cards. Each returns plain data and never throws: a faulty asset hides its card, it must not close the app
 *  (1.28.0-1.29.0 closed when "Squares of the hour" came into view: its grid had been written as text, not as an array). */
private fun <T> safe(block: () -> T): T? = runCatching(block).getOrNull()
internal data class BehStar(val name: String, val lon2021: Double, val stones: String, val plants: String, val hermes: String)
internal data class VerPractice(val name: String, val steps: List<String>, val page: String)
private fun assetText(ctx: Context, name: String) = ctx.assets.open(name).bufferedReader().use { it.readText() }
internal fun behenianStars(ctx: Context): List<BehStar> = safe {
    val a = org.json.JSONObject(assetText(ctx, "behenian.json")).getJSONArray("stars")
    (0 until a.length()).mapNotNull { i -> safe { val o = a.getJSONObject(i); val h = o.optJSONArray("hermes")
        val quad = (0 until (h?.length() ?: 0)).mapNotNull { h?.optJSONObject(it) }.filter { it.optString("version") == "Quadripertitus" }
        BehStar(o.getString("star").substringBefore(" ("), o.getDouble("lon2021"), o.optString("stones"), o.optString("plants"),
            quad.firstOrNull { it.optString("key").contains("virtue", true) || it.optString("key").contains("image", true) }?.optString("value").orEmpty()) } } } ?: emptyList()
internal fun vercanusPractices(ctx: Context): List<VerPractice> = safe {
    val a = org.json.JSONObject(assetText(ctx, "vercanus.json")).getJSONArray("practices")
    (0 until a.length()).mapNotNull { i -> safe { val o = a.getJSONObject(i); val st = o.optJSONArray("steps")
        VerPractice(o.getString("name"), (0 until (st?.length() ?: 0)).map { st!!.optString(it) }, o.optString("page")) } } } ?: emptyList()
/** Grid accepted as an array or as array text (the 1.28.0 file had text). */
internal fun planetSquares(ctx: Context): List<CoreDb.Square> = safe {
    val a = org.json.JSONArray(assetText(ctx, "planet_squares.json"))
    (0 until a.length()).mapNotNull { i -> safe { val o = a.getJSONObject(i)
        val g = o.get("grid").let { if (it is org.json.JSONArray) it else org.json.JSONArray(it.toString()) }
        val grid = (0 until g.length()).map { r -> g.getJSONArray(r).let { row -> (0 until row.length()).map { row.getInt(it) } } }
        require(grid.isNotEmpty() && grid.all { it.size == grid.size })
        CoreDb.Square(o.getString("entity"), o.optString("role"), o.optInt("value"), grid.size, o.optString("element"), o.optString("planet"), grid, o.optInt("sum"), o.optInt("ok") == 1, o.optString("note"), o.optString("page")) } } } ?: emptyList()

/** Shem ha-Mephorash names (Skinner's Complete Magician's Tables, A24), generated into assets/shem.json at build time. */
private fun shemNames(ctx: Context): List<String> = runCatching {
    val a = org.json.JSONObject(ctx.assets.open("shem.json").bufferedReader().readText()).getJSONArray("names"); List(a.length()) { a.getString(it) }
}.getOrDefault(emptyList())

@Composable
fun Observatory(ctx: Context, onSettings: () -> Unit) {
    val eng = remember { AstroEngine() }
    var sky by remember { mutableStateOf<Sky?>(null) }
    var settings by rememberSaveable { mutableStateOf(false) }
    var offsetMin by remember { mutableFloatStateOf(0f) }        // time travel: minutes from now
    var selected by remember { mutableStateOf<String?>(null) }
    var clock by remember { mutableIntStateOf(0) }
    val hap = androidx.compose.ui.platform.LocalHapticFeedback.current
    val shem = remember { shemNames(ctx) }
    LaunchedEffect(Unit) { while (true) { delay(60_000); clock++ } }
    val step = (offsetMin / 10f).toInt()                          // recalculate every 10 minutes of travel
    LaunchedEffect(step, clock) {
        sky = withContext(Dispatchers.Default) { runCatching { skyAt(eng, ZonedDateTime.now(eng.place.zone).plusMinutes(step * 10L)) }.getOrNull() } ?: sky
    }
    if (settings) { BackHandler { settings = false }; SettingsScreen(false, { settings = false }) { onSettings() }; return }
    if (offsetMin != 0f || selected != null) BackHandler { offsetMin = 0f; selected = null }
    val HM = DateTimeFormatter.ofPattern("h:mm a")
    fun go(cls: Class<*>, extra: Pair<String, String>? = null) = ctx.startActivity(Intent(ctx, cls).apply { extra?.let { putExtra(it.first, it.second) } })
    fun page(p: String) = ctx.startActivity(Intent(ctx, MainActivity::class.java).setData(android.net.Uri.parse("magus://$p")))
    val travelling = step != 0
    LazyColumn(Modifier.fillMaxSize().background(Base)) {
        item { TopBar("Magus", sky?.let { "${it.day} day · ${it.now.format(DateTimeFormatter.ofPattern("EEE d MMM"))}" } ?: "Reading the sky…", Brass) }
        item { CrashNotice() }
        sky?.let { s ->
            item { AstrolabeDial(s.planets, s.hours.map { it.ruler to it.isDay }, s.cur, s.frac, Modifier.padding(horizontal = 24.dp),
                retro = s.retro, selected = selected, moon = s.moon.illuminatedPercent / 100f to s.moon.waxing, travelling = travelling,
                onTap = { hap.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove); selected = if (it == selected) null else it },
                onTurn = { d -> val before = (offsetMin / 60f).toInt(); offsetMin += d * 4f   // 1° = 4 min, a full turn = 24 h
                    if ((offsetMin / 60f).toInt() != before) hap.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove) },
                onTurnEnd = { }) }
            item { TravelBar(s, travelling, offsetMin) { offsetMin = 0f } }
            selected?.let { n -> item { PlanetCard(n, s) { selected = null } } }
        item { Section("The hour", Brass) {
                val h = s.hours[s.cur]; KV("Now", "${h.ruler} hour, ${h.start.format(HM)} – ${h.end.format(HM)}")
                s.hours.getOrNull(s.cur + 1)?.let { KV("Next", "${it.ruler} at ${it.start.format(HM)}") }
                KV("Day ruler", s.day)
                safe { Tattva.now(eng, s.now) }?.let { (a, b) -> KV("Tattva in course", "${a.tattva.name} until ${a.until.format(HM)} (24-minute course, Golden Dawn p. 792) · ${b.tattva.name} by the two-hour course (p. 767)") }
                remember { runCatching { org.json.JSONObject(ctx.assets.open("goetic_quinances.json").bufferedReader().readText()).getJSONArray("names").let { a -> (0 until a.length()).map { a.getString(it) } } }.getOrNull() }?.let { gn ->
                    val sl = s.planets.getValue("Sun"); val a = Shem.goeticByDecan(sl, false); val g = Shem.goeticByDecan(sl, true)
                    KV("Goetic spirit of the Sun's quinance", "${g}. ${gn[g - 1]} counted from 0° Leo (Golden Dawn) · ${a}. ${gn[a - 1]} from 0° Aries (Duvendack). Day spirit in a decan's first five degrees, night spirit in its second.") }
                if (shem.size == 72) KV("Shem angel", "${Shem.gd(s.planets.getValue("Sun"))}. ${shem[Shem.gd(s.planets.getValue("Sun")) - 1]} (Sun's quinance, Golden Dawn count from 0° Leo; Skinner A24)")
            } }
            s.hours.getOrNull(s.cur)?.let { h -> item { net.magnum.ui.PlanetFigureHero(h.ruler, Brass, "Hour of ${h.ruler} · exact figure from your public-domain books") } }
            item { val cop = remember { runCatching { org.json.JSONObject(ctx.assets.open("coppock_decans.json").bufferedReader().readText()) }.getOrNull() }
                val sunLon = s.planets.getValue("Sun"); val dn = SkyGeometry.SIGNS[(sunLon / 30).toInt() % 12] + " " + listOf("I", "II", "III")[((sunLon % 30) / 10).toInt()]
                val hp = s.hours.getOrNull(s.cur)?.ruler
                cop?.optJSONObject(dn)?.let { d -> Section("The face of the Sun · $dn", PLANET_COLOR[hp] ?: Brass) {
                    d.optString("coppock_title").takeIf { it.isNotBlank() }?.let { KV("Coppock's title", it) }
                    d.optString("theme").takeIf { it.isNotBlank() }?.let { KV("Theme", it) }
                    hp?.let { p -> d.optString("magic_" + p.lowercase()).takeIf { it.isNotBlank() }?.let { KV("$p hour in this face", it) } }
                    Text("Austin Coppock, 36 Faces: paraphrased. Turn the ring to see other hours.", fontSize = 12.sp, color = Dim) } } }
            item { val omens = remember { runCatching { org.json.JSONObject(ctx.assets.open("burj_nameh.json").bufferedReader().readText()) }.getOrNull() }
                val nm = remember { runCatching { eng.nextPhase(java.time.ZonedDateTime.now(eng.place.zone), 0.0) }.getOrNull() }
                if (omens != null && nm != null) { val sg = SkyGeometry.SIGNS[(eng.longitude("Sun", eng.time(nm)) / 30).toInt() % 12]
                    omens.optString(sg).takeIf { it.isNotBlank() }?.let { Section("Next New Moon · $sg", Brass) {
                        Text(nm.format(java.time.format.DateTimeFormatter.ofPattern("EEE d MMM, h:mm a")), fontSize = 13.sp, color = Dim)
                        KV("Burj Nameh observance", it) } } } }
            item { val stars = remember { behenianStars(ctx) }
                val hits = remember(stars, s.planets) { safe { val now = ZonedDateTime.now(eng.place.zone)
                    stars.flatMap { st -> val lon = Behenian.longitude(st.lon2021, now)
                        s.planets.filter { (_, l) -> kotlin.math.abs(Behenian.arc(lon, l)) <= 1.5 }.keys.map { p -> Triple(p, st, lon) } } } ?: emptyList() }
                if (hits.isNotEmpty()) Section("On a Behenian star now", Brass) {
                    hits.forEach { (p, st, lon) ->
                        KV("$p on ${st.name}", "${Behenian.label(lon)} · stone ${st.stones} · herb ${st.plants}")
                        if (st.hermes.isNotBlank()) Text(st.hermes, fontSize = 12.sp, color = Dim) }
                    Text("Within 1.5°. Agrippa's stones and herbs; Hermes (Quadripertitus) image/virtue paraphrased from De Quindecim Stellis.", fontSize = 12.sp, color = Dim) } }
            item { val kq = remember(s) { runCatching { KingsQuarter.at(eng, java.time.ZonedDateTime.now(eng.place.zone)) }.getOrNull() }
                kq?.let { q -> Section("Quarter of the day · ${q.king}", Brass) {
                    KV("King of the ${q.quarter}", "${q.king} · ${q.element} · until ${q.until.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a"))}")
                    Text("Crowhurst, Stellas Daemonum (pdf 87-88): spirits under this Cardinal King are strongest now, more so with one of his signs on the matching angle. Paraphrased; persuasion and offerings, not coercion, are his advice.", fontSize = 12.sp, color = Dim) } } }
            item { val ver = remember { vercanusPractices(ctx) }
                if (ver.isNotEmpty()) { val doy = java.time.LocalDate.now().dayOfYear; val pr = ver[doy % ver.size]
                    val prefs = ctx.getSharedPreferences("vercanus", 0); var done by remember { mutableStateOf(prefs.getBoolean("d$doy", false)) }
                    var open by rememberSaveable { mutableStateOf(false) }
                    Section("Energy practice of the day", Brass) {
                        Text(pr.name, fontSize = 16.sp, color = Ink)
                        if (open) pr.steps.forEachIndexed { i, t -> Text("${i + 1}. $t", Modifier.padding(vertical = 3.dp), fontSize = 13.sp, color = Ink) }
                        Row { TextButton({ open = !open }) { Text(if (open) "Hide steps" else "Show ${pr.steps.size} steps") }
                            TextButton({ done = !done; prefs.edit().putBoolean("d$doy", done).putInt("count", (prefs.getInt("count", 0) + if (done) 1 else -1).coerceAtLeast(0)).apply() }) { Text(if (done) "✓ Done today" else "Mark done") } }
                        Text("Wennergren, Ars Vercanus (2014), pdf ${pr.page}; paraphrased. Sessions logged: ${prefs.getInt("count", 0)}.", fontSize = 12.sp, color = Dim) } } }
            item { val all = remember { planetSquares(ctx) }
                val hp = s.hours.getOrNull(s.cur)?.ruler
                val beings = remember(all, hp) { all.filter { it.planet == hp } }
                if (beings.isNotEmpty()) { val names = beings.map { it.entity to it.role }.distinct(); var pick by remember(hp) { mutableStateOf(names.first().first) }
                    Section("Squares of the hour · $hp", PLANET_COLOR[hp] ?: Brass) {
                        Row(Modifier.horizontalScroll(rememberScrollState())) { names.forEach { (n, r) -> FilterChip(pick == n, { pick = n }, { Text("$n · ${r.substringBefore(" of")}") }, Modifier.padding(2.dp)) } }
                        SquarePicker(beings.filter { it.entity == pick }, PLANET_COLOR[hp] ?: Brass)
                        Text("Nineveh Shadrach, Occult Encyclopedia of Magic Squares: each square sums to the being's name value.", fontSize = 12.sp, color = Dim)
                        val forms = remember(hp) { safe { net.magnum.ui.amuletSquareCount(ctx, hp ?: "") } ?: 0 }
                        if (forms > 0) TextButton({ go(AmuletActivity::class.java, "planet" to (hp ?: "")) }) { Text("The $hp square in Jewish amulets: $forms form${if (forms == 1) "" else "s"} (Swart) →") } } } }
            item { EmblemOfTheDay() }
            item { Section("${s.day} in four tongues", Brass) { net.magnum.ui.PlanetInTongues(s.day, Brass) } }
            item { ArchangelPrayerCard(s.day, startOpen = false) }
            item { HeptameronCard(s.day) }
            item { net.magnum.ui.HeptarchiaCard(s.day) }
            item { net.magnum.ui.SevenSpheresCard(Brass) }
            item { TextButton({ go(CircleActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("The Heptameron circle for this hour (Barrett) →") } }
            item { TextButton({ go(ConditionActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Planetary condition: sect and solar phase →") } }
            item { TextButton({ go(GeniusActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Talismans for your chart · name of the genius →") } }
            item { TextButton({ go(TelesmaticActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Telesmatic image from a Hebrew name (GD) →") } }
            item { TextButton({ go(CubeActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("The Cube of Space (22 letters in 3D) →") } }
            item { TextButton({ go(HekateActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Hekate's lunar month: Deipnon and the nine nights →") } }
            item { TextButton({ go(LuckActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Luck and games of chance →") } }
            item { TextButton({ go(VariantsActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Both versions: verified disagreements →") } }
            item { TextButton({ go(FiguresActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Figure Atlas: talismans, seals and plates →") } }
            item { TextButton({ go(StudyActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Study: flashcards, curriculum and quizzes →") } }
            item { TextButton({ go(DivinationJournalActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Divination journal: every reading, what came of it →") } }
            item { TextButton({ go(RecitationActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Daily recitations: counts and a tap counter →") } }
            item { TextButton({ go(AudioStudioActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Audio studio: practice bells, soundscapes, recordings →") } }
            item { TextButton({ go(AstroToolsActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Astrology toolkit: returns, horary, synastry →") } }
            item { TextButton({ go(ArmillaryActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Armillary sphere in 3D: the Sun on today's degree →") } }
            item { TextButton({ go(OrreryActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Orrery in 3D: the planets now, through time →") } }
            item { TextButton({ go(FourWorldsActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("The Four Worlds: four Trees in 3D →") } }
            item { TextButton({ go(JournalActivity::class.java) }, Modifier.padding(horizontal = 12.dp)) { Text("Practice journal: sessions, streaks, results →") } }
            item { val pp = remember { runCatching { org.json.JSONObject(ctx.assets.open("planet_psalms.json").bufferedReader().readText()) }.getOrNull() }
                Section("Psalm and tone of the day", Brass) { DailyPsalm(pp?.optString(s.day), s.day); PlanetTone(s.day) } }
            item { PlanetMedia(s.day, setOf("prayer", "heptameron", "hymn", "tone", "tree")) }
            item { Section("The Moon", Brass) {
                KV("Phase", "${s.moon.phaseName} · ${s.moon.illuminatedPercent}% · ${lunationPhase(s.moon.elongation)} phase")
                KV("Sign", "${s.moon.sign}${if (s.moon.voidNow) " · void of course" else ""} · mansion ${s.moon.mansion} ${s.moon.mansionName}")
                net.magnum.ui.MansionPaintings(s.moon.mansion, size = 120.dp)   // art skin: the mansion's images in Picatrix, Agrippa and Jackson
                val bm = remember(s.moon.mansion) { safe { net.magnum.ui.loadBuniMansions(ctx).firstOrNull { it.n == s.moon.mansion } } }
                if (bm != null) { KV("al-Būnī's letter", "${bm.letter} (${bm.letterName}) = ${bm.value} · ${bm.name}"); KV("Its incense", bm.incense)
                    Text("Shams al-Maʿārif (tr. Inloes), pdf ${bm.page}. The letter's element by Uṣūl ʿIlm al-Ḥurūf: ${bm.letterElement}, angel ${bm.letterAngel}.", fontSize = 12.sp, color = Dim) }
                val dan = remember { safe { net.magnum.ui.loadDaniel(ctx) } }; val ld = remember(s.now.toLocalDate()) { net.magnum.core.Daniel.lunarDay(s.now.toLocalDate()) }
                if (dan != null && ld != null) { val row = dan.lunarDay(ld.day)
                    KV("Lunar day", "${ld.day} ${ld.monthName} ${ld.year}")
                    Text(if (row == null || row.gap) "Daniel's almanac has no entry for this day (days 5 to 11 are missing from the translation)." else "Daniel's almanac: ${row.says}", fontSize = 12.sp)
                    TextButton({ go(DanielActivity::class.java) }) { Text("Daniel's almanac: year and sky omens →") } }
            } }
            item { Section("Time lords", Brass) {
                val prof = Hellenistic.profection(Natal.ASC, Natal.BIRTH.toLocalDate(), s.now.toLocalDate())
                val age = Duration.between(Natal.BIRTH, s.now).toDays() / 365.2422
                KV("Lord of the year", "${prof.lord} (profection to ${prof.sign})")
                KV("Age of life (Ptolemy)", AgeLords.ptolemy(age).let { "${it.lord}, ages ${it.from.toInt()}-${it.to.toInt()}" })
                KV("Seven-year sign (Alan Leo)", AgeLords.leo(age).lord)
                val fir = remember(s.now.toLocalDate()) { safe { val sun = Natal.positions(eng).getValue("Sun")
                    net.magnum.core.Firdaria.at(Natal.BIRTH.toLocalDate(), if (Hellenistic.isDay(Natal.ASC, sun)) net.magnum.core.Firdaria.Sect.DAY else net.magnum.core.Firdaria.Sect.NIGHT_NODES_AFTER_MARS, s.now.toLocalDate()) } }
                remember(s.now.toLocalDate()) { safe { val t0 = eng.time(Natal.BIRTH); val ll = net.magnum.core.Decennials.MINOR.keys.associateWith { eng.longitude(it, t0) }
                    listOf("Sun", "Moon").mapNotNull { st -> net.magnum.core.Decennials.at(net.magnum.core.Decennials.periods(Natal.BIRTH.toLocalDate(), ll, st), s.now.toLocalDate())?.let { st to it } } } }?.forEach { (st, pr) ->
                    KV("Decennial from the $st", "${pr.first.lord} decade · ${pr.second.lord} sub-period") }
                KV("Black Moon Lilith", "mean ${Natal.format(net.magnum.core.Lilith.mean(eng.time(s.now)))} · true ${Natal.format(net.magnum.core.Lilith.osculating(eng.time(s.now)))} (asteroid 1181 not computed)")
                if (fir != null) { val f = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy")
                    KV("Firdaria", "${fir.period.lord} period to ${fir.period.end.format(f)}" + (fir.sub?.let { " · ${it.lord} sub-period to ${it.end.format(f)}" } ?: ""))
                    fir.nextSub?.let { Text("Next: ${it.lord} sub-period from ${it.start.format(f)}. Periods fall on your birthday; sub-period dates agree with your own export to within a day.", fontSize = 12.sp, color = Dim) } }
            } }
        }
        item { Section("Your practice", Brass) {
            val t = remember { Brief.trackers(ctx) }
            KV("Abramelin", t.abramelin ?: "not started"); KV("Golden Dawn grade", t.grade ?: "not started"); KV("Bardon", t.bardon ?: "not started")
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class) androidx.compose.foundation.layout.FlowRow { TextButton({ go(RegimenActivity::class.java) }) { Text("Abramelin") }; TextButton({ go(GradeActivity::class.java) }) { Text("Grades") }
                TextButton({ go(GradeActivity::class.java, "book" to "ninedoors") }) { Text("Nine Doors") }; TextButton({ go(StepsActivity::class.java) }) { Text("Bardon") }; TextButton({ go(TextsActivity::class.java) }) { Text("Texts") }; TextButton({ go(TalismanActivity::class.java) }) { Text("Talisman") }; TextButton({ go(ScryActivity::class.java) }) { Text("Scry") }; TextButton({ go(AmuletActivity::class.java) }) { Text("Amulets") } }
        } }
        item { Section("Instruments", Brass) {
            listOf("Practice and affirmations" to "practice", "Planetary clock" to "clock", "Cosmos" to "cosmos", "Sigils and seals" to "sigils").forEach { (l, p) ->
                Text("$l  →", Modifier.fillMaxWidth().clickable { page(p) }.padding(vertical = 10.dp), fontSize = 16.sp, fontFamily = TitleFont, color = Color(0xFFE8D08A)) }
            Text("Settings: themes, fonts, motion  →", Modifier.fillMaxWidth().clickable { settings = true }.padding(vertical = 10.dp), fontSize = 16.sp, fontFamily = TitleFont, color = Color(0xFFE8D08A))
        } }
    }
}
