package net.magnum.suite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.Natal
import net.magnum.ui.*
import org.json.JSONArray
import org.json.JSONObject

data class Galdr(val n: Int, val title: String, val poem: String, val poemByApp: Boolean, val words: List<String>, val manuscript: List<String>, val meaning: String, val advice: String, val apart: Boolean, val page: String)
object Galdrs { private fun l(a: JSONArray) = List(a.length()) { a.getString(it) }; private var kept: List<Galdr>? = null
    fun load(ctx: android.content.Context): List<Galdr> = kept ?: JSONObject(ctx.assets.open("galdrs.json").bufferedReader().use { it.readText() }).getJSONArray("galdrs").let { a -> List(a.length()) { a.getJSONObject(it).let { x -> Galdr(x.getInt("n"), x.getString("t"), x.getString("o"), x.getString("by") == "app", l(x.getJSONArray("w")), l(x.getJSONArray("ms")), x.getString("m"), x.getString("a"), x.getBoolean("f"), x.getString("pg")) } } }.also { kept = it } }

/** Thirty-eight chants of the Poetic Edda chosen by need, with a counting ring. The four that curse or force are shown whole and have no chanting ring (his standing rule: known in full, kept apart from the players). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GaldrScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val all = remember { Galdrs.load(ctx) }; var open by rememberSaveable { mutableIntStateOf(0) }; val g = all.firstOrNull { it.n == open }
    if (g != null) { androidx.activity.compose.BackHandler { open = 0 }; var said by rememberSaveable(g.n) { mutableIntStateOf(0) }; var of by rememberSaveable { mutableIntStateOf(9) }; var ms by rememberSaveable(g.n) { mutableStateOf(false) }
        LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) { item { TopBar(g.title, "Galdr ${g.n} of 38", Gold) { open = 0 } }
            if (g.apart) item { Text("This chant curses or forces another person. It is shown whole, to be known; it has no chanting ring.", Modifier.padding(16.dp, 6.dp), color = Warn, fontSize = 14.sp, lineHeight = 20.sp) }
            item { Section("The words", Gold) { (if (ms) g.manuscript else g.words).forEach { Text(it, Modifier.padding(vertical = 3.dp), color = Ink, fontSize = 21.sp, lineHeight = 31.sp) }; TextButton({ ms = !ms }) { Text(if (ms) "Show the verse lines" else "Show it as the manuscript writes it") } } }
            if (!g.apart) item { Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { Box(Modifier.size(230.dp).clip(CircleShape).clickable(onClickLabel = "Count one") { if (said < of) said++ }, contentAlignment = Alignment.Center) { Canvas(Modifier.matchParentSize().padding(12.dp)) { val r = size.minDimension / 2 - 8; for (i in 0 until of) { val a = -Math.PI / 2 + 2 * Math.PI * i / of; val p = Offset(center.x + (r * Math.cos(a)).toFloat(), center.y + (r * Math.sin(a)).toFloat()); if (i < said) drawCircle(Gold, 11f, p) else drawCircle(Gold.copy(alpha = .5f), 9f, p, style = Stroke(2.5f)) } }
                    Text(if (said >= of) "Let it ring out" else if (said == 0) "Chant it,\nthen touch" else "$said", color = if (said >= of) Gold else Ink, fontSize = if (said in 1 until of) 44.sp else 19.sp, lineHeight = 26.sp, textAlign = TextAlign.Center) }
                FlowRow { listOf(3, 9, 12, 27).forEach { n -> FilterChip(of == n, { of = n; said = 0 }, { Text("$n times") }, Modifier.padding(end = 6.dp)) } }; if (said > 0) TextButton({ said = 0 }) { Text("Begin again") }; Text("The book gives no number of repetitions; choose your own. Stop while the force is still strong (pdf 58).", Modifier.padding(8.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp, textAlign = TextAlign.Center) } }
            item { Section("What it says", Gold) { Text(g.meaning, color = Ink, fontSize = 16.sp, lineHeight = 24.sp); Text("The app's plain sense, not a scholar's translation.", color = Dim, fontSize = 12.sp) } }
            item { Section("How the book uses it", Gold) { Text(g.advice, color = Ink, fontSize = 16.sp, lineHeight = 24.sp); Text("Enoksen, Galdrs of the Edda, pdf ${g.page}. ${g.poem}" + if (g.poemByApp) " (the poem named by the app; the book leaves it out)" else "", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            if (!g.apart) item { Section("Your note", Gold) { StationJournal("galdr", g.n, "Galdr", g.title, "") } }; item { Spacer(Modifier.height(40.dp)) } }; return }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) { item { TopBar("Galdrs of the Edda", "Thirty-eight chants in Old Norse, chosen by need", Gold, back) }
        item { Text("Verses of the Poetic Edda that Enoksen gives as galdrs, spoken spells. The Old Norse is the thirteenth-century text; the uses are his, a modern author's. Say them aloud, in the first person, with force.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        items(all.filter { !it.apart }, key = { it.n }) { x -> Column(Modifier.fillMaxWidth().clickable { open = x.n }.padding(16.dp, 7.dp)) { Text(x.title, color = Ink, fontSize = 17.sp); Text(x.words.first(), color = Gold, fontSize = 14.sp, lineHeight = 19.sp) } }
        item { Text("Kept apart: these curse or force", Modifier.padding(16.dp, 14.dp, 16.dp, 2.dp), color = Warn, fontSize = 15.sp) }; items(all.filter { it.apart }, key = { it.n }) { x -> Text(x.title, Modifier.fillMaxWidth().clickable { open = x.n }.padding(16.dp, 7.dp), color = Ink, fontSize = 17.sp) }; item { Spacer(Modifier.height(40.dp)) } }
}

data class WorkStage(val n: Int, val name: String, val sign: String, val letter: String, val intelligence: String, val faculty: String, val direction: String, val key: String, val planets: String, val centres: String, val element: String, val meaning: String, val page: String, val tribe: String)
data class TowerStep(val name: String, val purpose: String, val timing: String, val preparation: String, val steps: List<String>, val page: String) { /** How many times the book asks for it, when it names a number. */ val times: Int get() = when { "twenty" in timing -> 20; "twelve" in timing -> 12; "thirty" in timing -> 30; "seven days" in timing -> 7; "once only" in timing -> 1; else -> 0 } }
object GreatWork { class Data(val stages: List<WorkStage>, val stars: List<List<String>>, val tower: List<TowerStep>, val practices: List<TowerStep>); private var kept: Data? = null; private fun l(a: JSONArray?) = if (a == null) emptyList() else List(a.length()) { a.getString(it) }
    fun load(ctx: android.content.Context): Data = kept ?: JSONObject(ctx.assets.open("greatwork.json").bufferedReader().use { it.readText() }).let { o -> val s = o.getJSONArray("stages"); val t = o.getJSONArray("tower"); val p = o.getJSONArray("practices"); val r = o.getJSONArray("stars")
        Data(List(s.length()) { s.getJSONObject(it).let { x -> WorkStage(x.getInt("n"), x.getString("st"), x.getString("z"), x.getString("h"), x.getString("i"), x.getString("f"), x.getString("d"), x.getString("k"), x.getString("pl"), x.getString("c"), x.getString("e"), x.getString("m"), x.getString("pg"), x.getString("tr")) } }, List(r.length()) { l(r.getJSONArray(it)) },
            List(t.length()) { t.getJSONObject(it).let { x -> TowerStep(x.getString("name"), x.optString("purpose"), x.optString("timing"), x.optString("preparation"), l(x.optJSONArray("steps")), x.optString("pages")) } }, List(p.length()) { p.getJSONObject(it).let { x -> TowerStep(x.getString("name"), x.optString("why"), x.optString("duration"), "", l(x.optJSONArray("steps")), x.optString("page")) } }) }.also { kept = it }
    /** Equal temperament with A at 440, one octave from A: the book names the notes and gives no octave. */
    val HZ = mapOf("A" to 220.0, "A-sharp" to 233.08, "C" to 261.63, "D" to 293.66, "E" to 329.63, "F-sharp" to 369.99, "G-sharp" to 415.30)
    val COLOUR = mapOf("blue-violet" to 0xFF5B4BD6, "orange" to 0xFFF08A24, "red" to 0xFFE0322E, "violet" to 0xFF9B45D9, "green" to 0xFF2FAE5B, "blue" to 0xFF2F6FE0, "yellow" to 0xFFF4D03F) }

/** The Great Work as a year: twelve stages under twelve signs, on which Case and Goddard agree; the seven stars by colour and tone; and Goddard's Tower, walked step by step with the number of times he asks. */
@Composable
fun GreatWorkScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { GreatWork.load(ctx) }; var tab by rememberSaveable { mutableIntStateOf(0) }; val signs = d.stages.map { it.sign }
    val now by produceState(-1) { value = withContext(Dispatchers.Default) { runCatching { val e = AstroEngine(); (e.longitude("Sun", e.time(java.time.ZonedDateTime.now())) / 30).toInt() % 12 }.getOrDefault(-1) } }
    val mine by produceState(-1) { value = withContext(Dispatchers.IO) { runCatching { if (!Natal.isSet) Natal.load(ctx); if (!Natal.isSet) -1 else (Natal.positions(AstroEngine(net.magnum.core.Place(Natal.placeName, Natal.lat, Natal.lon, Natal.BIRTH.zone))).getValue("Sun") / 30).toInt() % 12 }.getOrDefault(-1) } }
    var at by rememberSaveable { mutableIntStateOf(-1) }; val show = if (at >= 0) at else if (now >= 0) now else 0; val sp = remember { ctx.getSharedPreferences("great_work", android.content.Context.MODE_PRIVATE) }; var tick by remember { mutableIntStateOf(0) }; var star by rememberSaveable { mutableIntStateOf(0) }; var aum by rememberSaveable { mutableIntStateOf(0) }; val scope = rememberCoroutineScope(); var open by rememberSaveable { mutableIntStateOf(-1) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("The Great Work", "Twelve stages, seven stars and a tower", Gold, back) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("The twelve stages", "The seven stars", "The tower", "Practices").forEachIndexed { i, t -> FilterChip(tab == i, { tab = i; open = -1 }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
        when (tab) {
            0 -> { item { StageWheel(d.stages, show, now, mine) { at = it } }; val s = d.stages[show]
                item { Section("${s.n}. ${s.name}", Gold) { Text("${s.sign}" + (if (show == now) ". The Sun is here now" else "") + (if (show == mine) ". Your own Sun is here" else "") + ".", color = Gold, fontSize = 16.sp); Text(s.meaning.replaceFirstChar { it.uppercase() } + ".", Modifier.padding(top = 6.dp), color = Ink, fontSize = 17.sp, lineHeight = 25.sp)
                    listOf("Faculty" to s.faculty, "Letter" to s.letter, "Tarot Key" to s.key, "Intelligence" to s.intelligence, "Direction" to s.direction, "Planets" to s.planets, "Centres" to s.centres, "Element" to s.element, "Tribe (Goddard)" to s.tribe).forEach { (k, v) -> KV(k, v) }; Text("Case, Hermetic Alchemy, pdf ${s.page}. Goddard gives the same stage to the same sign (The Tower of Alchemy, pdf 41).", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
                item { Section("Your laboratory note", Gold) { StationJournal("greatwork", s.n, "Great Work", s.name, "What in you is under ${s.name.substringBefore(" (").lowercase()} now?") } }
                item { Text("Reading the stages month by month with the Sun is the app's way of walking them. Goddard says they work together and not strictly in order; Case gives calcination about a year of its own.", Modifier.padding(16.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } }
            1 -> { val r = d.stars[star]; val c = Color(GreatWork.COLOUR[r[2]] ?: 0xFFD9B45B)
                item { Text("Case's daily order of work on the seven inner stars. Hold the colour in mind, sound the note, and intone it three times on AUM, not loudly.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
                item { Column(Modifier.fillMaxWidth().padding(8.dp), horizontalAlignment = Alignment.CenterHorizontally) { Canvas(Modifier.size(250.dp).clip(CircleShape).clickable(onClickLabel = "Sound the note") { scope.launch { strikeBell(GreatWork.HZ.getValue(r[3]), .8) }; if (aum < 3) aum++ }) { val R = size.minDimension / 2; for (k in 6 downTo 1) drawCircle(c.copy(alpha = .16f + .12f * (6 - k)), R * k / 6.2f); val p = androidx.compose.ui.graphics.Path(); for (k in 0 until 7) { val a = -Math.PI / 2 + 2 * Math.PI * (k * 3 % 7) / 7; val q = Offset(center.x + (R * .86f * Math.cos(a)).toFloat(), center.y + (R * .86f * Math.sin(a)).toFloat()); if (k == 0) p.moveTo(q.x, q.y) else p.lineTo(q.x, q.y) }; p.close(); drawPath(p, Color(0xFFF1E6C8), style = Stroke(3f)) }
                    Text("${star + 1}. ${r[1]}", Modifier.padding(top = 8.dp), color = Ink, fontSize = 24.sp); Text("${r[2]}, note ${r[3]}", color = Soft, fontSize = 16.sp); Text(if (aum == 0) "Touch the star and intone" else if (aum < 3) "$aum of 3" else "Three times done", Modifier.padding(4.dp), color = Gold, fontSize = 15.sp)
                    Row { OutlinedButton({ star--; aum = 0 }, enabled = star > 0) { Text("Before") }; Spacer(Modifier.width(8.dp)); Button({ star++; aum = 0 }, enabled = star < d.stars.size - 1) { Text("Next star") } }; Text("Pdf 206. The book names the notes and gives no octave; the app sounds them from the A below middle C.", Modifier.padding(12.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp, textAlign = TextAlign.Center) } } }
            else -> { val list = if (tab == 2) d.tower else d.practices; val by = if (tab == 2) "Goddard, The Tower of Alchemy" else "Case, Hermetic Alchemy"
                item { Text(if (tab == 2) "Goddard's inner castle, built in the order of his book. Do not force the breath or fix the mind on an organ of the body; stop if you feel unwell. Mark each time you do a step." else "The practices Case gives along the way.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
                items(list.size) { i -> val s = list[i]; val key = "t${tab}_$i"; val n = remember(tick) { sp.getInt(key, 0) }; Column(Modifier.fillMaxWidth().clickable { open = if (open == i) -1 else i }.padding(16.dp, 8.dp)) { Text("${i + 1}. ${s.name}", color = if (open == i) Gold else Ink, fontSize = 17.sp, lineHeight = 23.sp); if (s.purpose.isNotBlank()) Text(s.purpose.replaceFirstChar { it.uppercase() }, color = Soft, fontSize = 14.sp, lineHeight = 20.sp); if (n > 0 || s.times > 0) Text(if (s.times > 0) "Done $n of ${s.times}" else "Done $n times", color = Gold, fontSize = 13.sp)
                    if (open == i) { if (s.preparation.isNotBlank()) Text("First: ${s.preparation.removePrefix("preliminaries: ")}", Modifier.padding(top = 6.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp); s.steps.forEachIndexed { k, t -> Text("${k + 1}. $t", Modifier.padding(top = 6.dp), color = Ink, fontSize = 16.sp, lineHeight = 24.sp) }; if (s.timing.isNotBlank() && s.timing != "none stated") Text("How long: ${s.timing}", Modifier.padding(top = 6.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp); Text("$by, pdf ${s.page}", color = Dim, fontSize = 12.sp); Button({ sp.edit().putInt(key, n + 1).apply(); tick++ }, Modifier.padding(top = 6.dp)) { Text("I have done this") } } } } }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun StageWheel(stages: List<WorkStage>, show: Int, now: Int, mine: Int, pick: (Int) -> Unit) { val g = listOf("♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑", "♒", "♓").map { "$it\uFE0E" }
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f).padding(10.dp)) { val W = maxWidth; Canvas(Modifier.matchParentSize()) { val R = size.minDimension / 2; val phases = listOf(Color(0xFF1C1626), Color(0xFFE9E4D6), Color(0xFFB3262B)); drawCircle(Gold, R * .99f, style = Stroke(3f)); drawCircle(Gold.copy(alpha = .6f), R * .66f, style = Stroke(2f)); drawCircle(phases[0], R * .5f); drawCircle(phases[1], R * .36f); drawCircle(phases[2], R * .21f); drawCircle(Gold, R * .06f)
            for (i in 0 until 12) { val a = Math.toRadians(-90.0 + 30 * i - 15); drawLine(Gold.copy(alpha = .5f), Offset(center.x + (R * .66f * Math.cos(a)).toFloat(), center.y + (R * .66f * Math.sin(a)).toFloat()), Offset(center.x + (R * .99f * Math.cos(a)).toFloat(), center.y + (R * .99f * Math.sin(a)).toFloat()), 2f) } }
        stages.forEachIndexed { i, s -> val a = Math.toRadians(-90.0 + 30 * i); val x = W / 2 + W * .5f * .83f * Math.cos(a).toFloat(); val y = W / 2 + W * .5f * .83f * Math.sin(a).toFloat(); Column(Modifier.offset(x - 28.dp, y - 24.dp).size(56.dp, 48.dp).clickable(onClickLabel = s.name) { pick(i) }, horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) { Text(g[i], color = if (i == show) Gold else Ink, fontSize = if (i == show) 27.sp else 20.sp, lineHeight = 28.sp); Text(if (i == now) "now" else if (i == mine) "you" else "${s.n}", color = if (i == now || i == mine) Gold else Soft, fontSize = 11.sp, lineHeight = 12.sp) } } } }
