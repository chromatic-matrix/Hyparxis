package net.magnum.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.CoreDb
import net.magnum.core.Study
import net.magnum.core.Study.Grade

/** All decks the apps can build: static, from the content database, and the script fonts. */
fun allStudyDecks(ctx: android.content.Context, core: CoreDb): List<Study.Deck> {
    val eno = runCatching { val o = org.json.JSONObject(ctx.assets.open("enochian/alphabet.json").bufferedReader().readText()).getJSONArray("letters")
        (0 until o.length()).map { o.getJSONObject(it).let { l -> l.getString("name") to l.getString("latin") } } }.getOrDefault(emptyList())
    return Study.staticDecks() + Study.dbDecks(core) + Study.scriptDecks(eno)
}

@Composable
private fun CardFace(c: Study.Card, big: Boolean) {
    val face = ScriptFonts.of(c.font)
    Text(c.front, Modifier.fillMaxWidth(), fontSize = if (face != null) 64.sp else if (big) 34.sp else 22.sp, fontFamily = face, textAlign = TextAlign.Center,
        color = if (face != null) Color(0xFF1A1410) else Ink, style = TextStyle(textDirection = if (c.rtl) TextDirection.Rtl else TextDirection.Content))
}

/**
 * Study: today's review (spaced repetition), decks, curriculum, quiz and progress. The card front is drawn in its script's
 * font where it has one (Enochian, Theban, Celestial, Malachim, Passing of the River).
 */
@Composable
fun StudyScreen(core: CoreDb, accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val store = remember { Study.Store(ctx) }
    val decks = remember { allStudyDecks(ctx, core) }
    val byKey = remember(decks) { decks.associateBy { it.key } }
    var tab by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Study", "Spaced repetition from your sources", accent, onBack)
        ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = Color.Transparent) {
            listOf("Today", "Decks", "Curriculum", "Quiz", "Progress").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) }
        }
        when (tab) {
            0 -> ReviewTab(decks, store, accent, tick) { tick++ }
            1 -> DecksTab(decks, store, accent, tick) { tick++ }
            2 -> CurriculumTab(byKey, store, accent, tick) { tick++ }
            3 -> QuizTab(decks, store, accent)
            else -> ProgressTab(decks, store, accent, tick)
        }
    }
}

@Composable
private fun ReviewTab(decks: List<Study.Deck>, store: Study.Store, accent: Color, tick: Int, changed: () -> Unit) {
    val today = Study.today()
    var queue by remember(tick) { mutableStateOf(Study.queue(decks, store, today)) }
    var shown by remember(queue) { mutableStateOf(false) }
    val c = queue.firstOrNull()
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        Text("${queue.size} to review today · ${store.newPerDay} new cards a day", color = Dim, fontSize = 12.sp)
        if (c == null) { Section("All done for today", accent) { Text("Nothing is due. Add decks under Decks, or take a quiz.") }; return }
        val st = store.state(c.id); val deck = decks.firstOrNull { it.key == c.deck }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().weight(1f).background(if (c.font.isNotBlank()) Color(0xFFFDFAF2) else Raised, RoundedCornerShape(18.dp)).clickable { shown = true }.padding(20.dp),
            verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(deck?.title ?: "", color = if (c.font.isNotBlank()) Color(0xFF6A5A40) else Dim, fontSize = 12.sp)
            Spacer(Modifier.height(10.dp)); CardFace(c, true)
            if (shown) {
                Spacer(Modifier.height(16.dp)); HorizontalDivider(color = accent.copy(alpha = 0.4f)); Spacer(Modifier.height(12.dp))
                Text(c.back, fontSize = 20.sp, textAlign = TextAlign.Center, color = if (c.font.isNotBlank()) Color(0xFF1A1410) else Ink)
                if (c.note.isNotBlank()) Text(c.note, fontSize = 12.sp, color = Dim, textAlign = TextAlign.Center)
                if (c.source.isNotBlank()) Text(c.source, fontSize = 12.sp, color = if (c.font.isNotBlank()) Color(0xFF6A5A40) else Dim, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 8.dp))
            } else Text("Tap to show the answer", Modifier.padding(top = 18.dp), color = Dim, fontSize = 12.sp)
        }
        if (shown) {
            val pv = Study.preview(st, today)
            Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Grade.values().forEach { g ->
                    Button({ if (!st.seen) store.countNew(today); store.save(c.id, Study.schedule(st, g, today), g, today)
                        queue = if (g == Grade.AGAIN) queue.drop(1) + c else queue.drop(1); shown = false },
                        Modifier.weight(1f), contentPadding = PaddingValues(4.dp)) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) { Text(g.label, fontSize = 13.sp); Text(days(pv.getValue(g)), fontSize = 12.sp) } }
                }
            }
        }
    }
}

private fun days(d: Int) = when { d <= 1 -> "1 day"; d < 31 -> "$d days"; d < 365 -> "${d / 30} mo"; else -> "%.1f yr".format(d / 365.0) }

@Composable
private fun DecksTab(decks: List<Study.Deck>, store: Study.Store, accent: Color, tick: Int, changed: () -> Unit) {
    var active by remember(tick) { mutableStateOf(store.activeDecks()) }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("New cards a day: ${store.newPerDay}", Modifier.weight(1f))
            TextButton({ store.newPerDay = (store.newPerDay - 5).coerceAtLeast(0); changed() }) { Text("−5") }
            TextButton({ store.newPerDay = (store.newPerDay + 5).coerceAtMost(60); changed() }) { Text("+5") } } }
        decks.groupBy { it.area }.forEach { (area, ds) ->
            item { Text(area.uppercase(), Modifier.padding(start = 14.dp, top = 10.dp), color = accent, fontSize = 12.sp, fontFamily = TitleFont, letterSpacing = 2.sp) }
            items(ds) { d ->
                val m = Study.deckMastery(d, store)
                Row(Modifier.fillMaxWidth().clickable {
                    active = if (d.key in active) active - d.key else active + d.key; store.setActive(active); changed() }.padding(horizontal = 12.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(d.key in active, { on -> active = if (on) active + d.key else active - d.key; store.setActive(active); changed() })
                    Column(Modifier.weight(1f)) {
                        Text("${d.title} (${d.cards.size})", fontSize = 15.sp); Text(d.about, fontSize = 12.sp, color = Dim)
                        LinearProgressIndicator({ m }, Modifier.fillMaxWidth().padding(top = 4.dp).height(4.dp), color = accent, trackColor = Raised)
                    }
                }
            }
        }
        item { Text("Mastered = the card's next review is three weeks or more away. Turning a deck off keeps its progress.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}

@Composable
private fun CurriculumTab(byKey: Map<String, Study.Deck>, store: Study.Store, accent: Color, tick: Int, changed: () -> Unit) {
    var free by remember(tick) { mutableStateOf(store.noPressure) }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Switch(free, { free = it; store.noPressure = it; changed() }); Text("  No-pressure mode: every module open", fontSize = 13.sp) }
            if (!free) Text("Modules open when the ones they build on are 60% mastered.", Modifier.padding(horizontal = 14.dp), fontSize = 12.sp, color = Dim) }
        items(Study.CURRICULUM) { m ->
            val open = Study.unlocked(m, byKey, store); val mm = Study.moduleMastery(m, byKey, store)
            Section(m.title, if (open) accent else Dim) {
                LinearProgressIndicator({ mm }, Modifier.fillMaxWidth().height(5.dp), color = accent, trackColor = Raised)
                Text("${(mm * 100).toInt()}% mastered · decks: " + m.decks.mapNotNull { byKey[it]?.title }.joinToString(", "), fontSize = 12.sp)
                if (m.needs.isNotEmpty()) Text("Builds on: " + m.needs.mapNotNull { n -> Study.CURRICULUM.firstOrNull { it.key == n }?.title }.joinToString(", "), fontSize = 12.sp, color = Dim)
                Text("Read and practise: ${m.reading}", fontSize = 12.sp, color = Dim)
                if (open) TextButton({ store.setActive(store.activeDecks() + m.decks.filter { it in byKey }); changed() }) { Text("Study this module") }
                else Text("Locked until its foundations are 60% mastered (or turn on no-pressure mode).", fontSize = 12.sp, color = Dim)
            }
        }
    }
}

@Composable
private fun QuizTab(decks: List<Study.Deck>, store: Study.Store, accent: Color) {
    var deck by remember { mutableStateOf<Study.Deck?>(null) }
    var qs by remember { mutableStateOf<List<Study.Question>>(emptyList()) }
    var i by remember { mutableIntStateOf(0) }; var picked by remember { mutableStateOf<Int?>(null) }; var score by remember { mutableIntStateOf(0) }
    val d = deck
    if (d == null || qs.isEmpty()) {
        LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
            item { Text("Choose a deck: ten questions, four choices each, drawn from the same deck.", Modifier.padding(14.dp), color = Dim, fontSize = 12.sp) }
            items(decks.filter { it.cards.map { c -> c.back }.distinct().size >= 4 }) { dk ->
                Text("${dk.title}  ·  ${dk.cards.size} cards", Modifier.fillMaxWidth().clickable { deck = dk; qs = Study.quiz(dk, 10); i = 0; picked = null; score = 0 }.padding(14.dp)) }
        }
        return
    }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        if (i >= qs.size) { Section("Result", accent) { Text("$score of ${qs.size} right."); TextButton({ qs = Study.quiz(d, 10); i = 0; picked = null; score = 0 }) { Text("Again") }; TextButton({ deck = null }) { Text("Another deck") } }; return }
        val q = qs[i]
        Text("${d.title} · question ${i + 1} of ${qs.size} · score $score", color = Dim, fontSize = 12.sp)
        Box(Modifier.fillMaxWidth().padding(vertical = 12.dp).background(if (q.card.font.isNotBlank()) Color(0xFFFDFAF2) else Raised, RoundedCornerShape(16.dp)).padding(18.dp)) { CardFace(q.card, true) }
        q.options.forEachIndexed { k, o ->
            val col = when { picked == null -> Raised; k == q.answer -> Color(0xFF2E6B45); k == picked -> Color(0xFF7A2E2E); else -> Raised }
            Text(o, Modifier.fillMaxWidth().padding(vertical = 4.dp).background(col, RoundedCornerShape(12.dp)).clickable(enabled = picked == null) { picked = k; if (k == q.answer) score++ }.padding(14.dp), color = Ink)
        }
        if (picked != null) { if (q.card.source.isNotBlank()) Text(q.card.source, fontSize = 12.sp, color = Dim)
            Button({ i++; picked = null }, Modifier.padding(top = 8.dp)) { Text(if (i + 1 < qs.size) "Next" else "Finish") } }
    }
}

@Composable
private fun ProgressTab(decks: List<Study.Deck>, store: Study.Store, accent: Color, tick: Int) {
    val ctx = LocalContext.current
    val log = remember(tick) { store.log(30, Study.today()) }
    val total = log.sumOf { it.second }; val ok = log.sumOf { it.third }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { Section("Last 30 days", accent) {
            Text("$total reviews · ${if (total > 0) ok * 100 / total else 0}% recalled", fontSize = 13.sp)
            val mx = (log.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)
            Canvas(Modifier.fillMaxWidth().height(90.dp).padding(top = 8.dp)) {
                val w = size.width / log.size
                log.forEachIndexed { k, (_, n, good) -> val h = size.height * n / mx; val hg = size.height * good / mx
                    drawRect(accent.copy(alpha = 0.3f), Offset(k * w + 1, size.height - h), androidx.compose.ui.geometry.Size(w - 2, h))
                    drawRect(accent, Offset(k * w + 1, size.height - hg), androidx.compose.ui.geometry.Size(w - 2, hg)) }
            }
            Text("Bars: reviews per day; bright part = recalled.", fontSize = 12.sp, color = Dim)
        } }
        item { Section("Mastery by deck", accent) { decks.filter { it.cards.any { c -> store.state(c.id).seen } }.forEach { d ->
            KV(d.title, "${(Study.deckMastery(d, store) * 100).toInt()}% of ${d.cards.size}") } } }
        item { Section("Export", accent) {
            Text("All decks as a tab-separated file that Anki imports (front, back with source, tags).", fontSize = 12.sp)
            TextButton({ val f = java.io.File(ctx.cacheDir, "figure_exports").apply { mkdirs() }.let { java.io.File(it, "magus_flashcards.txt") }
                f.writeText(Study.exportTsv(decks)); FigureTools.share(ctx, f, "text/plain", "Magus flashcards") }) { Text("Export flashcards") }
        } }
    }
}
