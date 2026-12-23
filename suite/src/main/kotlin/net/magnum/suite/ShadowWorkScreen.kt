package net.magnum.suite

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.ShadowWork
import net.magnum.ui.*
import org.json.JSONArray
import org.json.JSONObject

/** The shadow journal: kept only on this phone, in the app's own files. */
object ShadowJournal {
    data class Entry(val on: String, val prompt: String, val source: String, val text: String)
    private fun file(ctx: android.content.Context) = java.io.File(ctx.filesDir, "shadow_journal.json")
    fun all(ctx: android.content.Context): List<Entry> = runCatching { JSONArray(file(ctx).readText()).let { a -> (0 until a.length()).map { a.getJSONObject(it).let { o -> Entry(o.optString("on"), o.optString("prompt"), o.optString("source"), o.optString("text")) } } } }.getOrDefault(emptyList())
    private fun save(ctx: android.content.Context, l: List<Entry>) = file(ctx).writeText(JSONArray(l.map { JSONObject().put("on", it.on).put("prompt", it.prompt).put("source", it.source).put("text", it.text) }).toString())
    fun add(ctx: android.content.Context, prompt: String, source: String, text: String) = save(ctx, listOf(Entry(java.time.LocalDate.now().toString(), prompt, source, text.trim())) + all(ctx))
    fun remove(ctx: android.content.Context, i: Int) = save(ctx, all(ctx).filterIndexed { k, _ -> k != i })
}

/** Shadow work from the owner's books: the books' safeguards first, then the daily question, the thirty-day course, spreads, exercises and the ideas. */
@Composable
fun ShadowWorkScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { runCatching { ShadowWork.load(ctx) }.getOrNull() }; val sp = remember { ctx.getSharedPreferences("shadow_work", 0) }
    var tick by remember { mutableIntStateOf(0) }; var agreed by remember { mutableStateOf(sp.getBoolean("gate_read", false)) }; var tab by rememberSaveable { mutableStateOf("Today") }
    var perform by remember { mutableStateOf<ShadowWork.Work?>(null) }; var openWork by rememberSaveable { mutableStateOf<String?>(null) }; var openSpread by rememberSaveable { mutableStateOf<String?>(null) }; var group by rememberSaveable { mutableStateOf("") }
    if (d == null) { Column(Modifier.fillMaxSize().statusBarsPadding()) { TopBar("Shadow work", "", Gold, back); Text("This part is not in this build.", Modifier.padding(16.dp), color = Dim) }; return }
    perform?.let { w -> RitualPlayer(w.name, "shadow:${w.name}", d.steps(w), Gold) { perform = null } }
    fun src(book: String, page: String) = "${d.books[book].orEmpty()}, p. $page"
    @Composable fun Safeguards() { Section("Before you begin: what the books say", Gold) { d.gate.forEach { (b, t) -> Text("• $t", Modifier.padding(vertical = 3.dp), color = Ink, fontSize = 14.sp, lineHeight = 20.sp); Text(d.books[b].orEmpty(), color = Dim, fontSize = 11.sp) } }
        Section("When to pause", Gold) { d.rules.filter { it.topic in setOf("gate", "pacing", "pause", "stop") }.forEach { Text("• ${it.rule} (${src(it.book, it.page)})", Modifier.padding(vertical = 2.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } }
        Text(ShadowWork.OWN_LINE, Modifier.padding(16.dp), color = Warn, fontSize = 14.sp, lineHeight = 20.sp)
        Text("Restated from the books, each with its page. This is self-study from two books, not therapy or medical advice, as both books say of themselves.", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp) }
    if (!agreed) { LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) { item { TopBar("Shadow work", "Read this first", Gold, back) }; item { Safeguards() }
        item { Button({ sp.edit().putBoolean("gate_read", true).apply(); agreed = true }, Modifier.fillMaxWidth().padding(16.dp)) { Text("I have read this. Begin.", fontSize = 16.sp) } } }; return }
    androidx.activity.compose.BackHandler(enabled = openWork != null || openSpread != null) { openWork = null; openSpread = null }
    openWork?.let { n -> d.works.firstOrNull { it.name == n }?.let { w -> LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) { item { TopBar(w.name, "${w.kind.replaceFirstChar { it.uppercase() }} · ${src(w.book, w.page)}", Gold) { openWork = null } }
        item { Section("What it is for", Gold) { Text(w.purpose, color = Ink, fontSize = 15.sp, lineHeight = 22.sp); if (w.theme.isNotBlank()) Text("Theme: ${w.theme}", color = Soft, fontSize = 13.sp); listOf("Needs" to w.materials, "How long" to w.duration, "How often" to w.frequency).forEach { (k, v) -> if (v.isNotBlank()) Text("$k: $v", color = Soft, fontSize = 13.sp) } } }
        if (w.warning.isNotBlank()) item { Text("The book's caution: ${w.warning}", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Warn, fontSize = 14.sp, lineHeight = 20.sp) }
        item { Button({ perform = w }, Modifier.fillMaxWidth().padding(horizontal = 12.dp)) { Text("Do it step by step", fontSize = 16.sp) } }
        item { Section("The steps", Gold) { w.steps.forEachIndexed { i, st -> Text("${i + 1}. $st", Modifier.padding(vertical = 3.dp), color = Ink, fontSize = 15.sp, lineHeight = 22.sp) }; if (w.record.isNotBlank()) Text("Afterwards, write down: ${w.record}", Modifier.padding(top = 4.dp), color = Soft, fontSize = 13.sp)
            Text("Restated from ${src(w.book, w.page)}.", color = Dim, fontSize = 12.sp) } }; item { Spacer(Modifier.height(24.dp)) } }; return } }
    openSpread?.let { n -> d.spreads.firstOrNull { it.name == n }?.let { s -> LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) { item { TopBar(s.name, "A spread · ${d.books[s.book].orEmpty()}" + (if (s.page.isNotBlank()) ", p. ${s.page}" else ""), Gold) { openSpread = null } }
        item { Section("What it is for", Gold) { Text(s.purpose, color = Ink, fontSize = 15.sp, lineHeight = 22.sp); if (s.needs.isNotBlank()) Text("Needs: ${s.needs}", color = Soft, fontSize = 13.sp); if (s.warning.isNotBlank()) Text("The book's caution: ${s.warning}", color = Warn, fontSize = 13.sp) } }
        item { Section("The positions", Gold) { s.positions.forEach { (p, q) -> Text(p, Modifier.padding(top = 6.dp), color = Gold, fontSize = 14.sp); Text(q, color = Ink, fontSize = 15.sp, lineHeight = 22.sp) } } }
        if (s.steps.isNotEmpty()) item { Section("How to lay it", Gold) { s.steps.forEachIndexed { i, st -> Text("${i + 1}. $st", Modifier.padding(vertical = 2.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }; Text("Draw from your own deck, or use the Tarot reader or the Oracle in the Workshop. The book reads the cards as mirrors for reflection, not as prediction.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        item { Spacer(Modifier.height(24.dp)) } }; return } }
    val today = java.time.LocalDate.now(); val began = sp.getLong("course_began", 0L); tick
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Shadow work", "From your books: journal, course, spreads, exercises", Gold, back) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("Today", "Journal", "Prompts", "Spreads", "Exercises", "Ideas", "Safeguards").forEach { t -> FilterChip(tab == t, { tab = t }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
        when (tab) {
            "Today" -> { val list = listOfNotNull(d.courseDay(began, today.toEpochDay())?.let { "Day ${it.day} of 30" to it }, d.daily?.let { "The daily question" to it })
                item { if (began <= 0L) Section("The thirty-day course", Gold) { Text("Knight's six weeks of prompts, five a week: one question a day for thirty days (pp. 179-182).", color = Soft, fontSize = 14.sp, lineHeight = 20.sp)
                        Button({ sp.edit().putLong("course_began", today.toEpochDay()).apply(); tick++ }, Modifier.padding(top = 6.dp)) { Text("Begin the course today") } }
                    else if (d.courseDay(began, today.toEpochDay()) == null) Section("The thirty-day course", Gold) { Text("The thirty days are done.", color = Ink, fontSize = 15.sp); TextButton({ sp.edit().putLong("course_began", 0L).apply(); tick++ }) { Text("Begin it again") } } }
                items(list) { (label, p) -> var text by rememberSaveable(p.text) { mutableStateOf("") }; var saved by remember(p.text) { mutableStateOf(false) }
                    Section(label, Gold) { Text(p.text, color = Ink, fontSize = 17.sp, lineHeight = 24.sp); Text(src(p.book, p.page) + (if (p.group.isNotBlank()) " · ${p.group}" else ""), color = Dim, fontSize = 12.sp)
                        OutlinedTextField(text, { text = it; saved = false }, Modifier.fillMaxWidth().padding(top = 6.dp), label = { Text("Write here") }, minLines = 4)
                        Button({ ShadowJournal.add(ctx, p.text, src(p.book, p.page), text); saved = true; text = "" }, enabled = text.isNotBlank(), modifier = Modifier.padding(top = 4.dp)) { Text("Keep it in the journal") }; if (saved) Text("Kept.", color = Gold, fontSize = 13.sp) } }
                item { Text("Go slowly. On a bad day, or when you are without support, the books say to leave it for another day. Safeguards has their words in full.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            "Journal" -> { val js = ShadowJournal.all(ctx)
                item { Text(if (js.isEmpty()) "Nothing kept yet. What you write under Today or Prompts is kept here, on this phone only." else "${js.size} entries, newest first. Kept on this phone only. Mística's rule is a review of the month at each new Moon (p. 50).", Modifier.padding(16.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
                items(js.size) { i -> val e = js[i]; Section(e.on, Gold) { Text(e.prompt, color = Gold, fontSize = 14.sp, lineHeight = 20.sp); Text(e.text, Modifier.padding(top = 4.dp), color = Ink, fontSize = 15.sp, lineHeight = 22.sp); Text(e.source, color = Dim, fontSize = 11.sp); TextButton({ ShadowJournal.remove(ctx, i); tick++ }) { Text("Remove") } } } }
            "Prompts" -> { item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { d.groups.forEach { g -> FilterChip(group == g, { group = if (group == g) "" else g }, { Text(g) }, Modifier.padding(end = 6.dp)) } } }
                val ps = d.prompts.filter { group.isBlank() || it.group == group }
                item { Text("${ps.size} questions" + (if (group.isBlank()) " from both books. Choose a group above." else " in this group."), Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Dim, fontSize = 12.sp) }
                items(ps) { p -> Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) { Text(p.text, color = Ink, fontSize = 15.sp, lineHeight = 22.sp); Text(src(p.book, p.page) + (if (p.group.isNotBlank()) " · ${p.group}" else ""), color = Dim, fontSize = 11.sp) } } }
            "Spreads" -> items(d.spreads) { s -> Column(Modifier.fillMaxWidth().clickable { openSpread = s.name }.padding(horizontal = 16.dp, vertical = 8.dp)) { Text(s.name, color = Ink, fontSize = 16.sp); Text("${s.positions.size} cards · ${s.purpose}", color = Dim, fontSize = 12.sp) } }
            "Exercises" -> items(d.works) { w -> Column(Modifier.fillMaxWidth().clickable { openWork = w.name }.padding(horizontal = 16.dp, vertical = 8.dp)) { Text(w.name, color = Ink, fontSize = 16.sp); Text("${w.kind} · ${w.purpose}", color = Dim, fontSize = 12.sp, maxLines = 2) } }
            "Ideas" -> items(d.ideas) { i -> Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 7.dp)) { Text(i.term, color = Gold, fontSize = 15.sp); Text(i.meaning, color = Ink, fontSize = 14.sp, lineHeight = 20.sp); Text("${i.attribution} · ${src(i.book, i.page)}", color = Dim, fontSize = 11.sp) } }
            else -> item { Safeguards() }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
