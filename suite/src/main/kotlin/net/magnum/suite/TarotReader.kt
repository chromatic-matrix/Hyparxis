package net.magnum.suite

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.text.ClickableText
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.magnum.core.*
import net.magnum.ui.*

/** The owner's own wording of the reader's instructions, if he changed them. */
object ReaderPrompt {
    private fun sp(c: Context) = c.getSharedPreferences("tarot_reader", Context.MODE_PRIVATE)
    fun original(c: Context, kind: String = "tarot") = c.assets.open(if (kind == "oracle") "oracle_reader_prompt.txt" else "tarot_reader_prompt.txt").bufferedReader().use { it.readText() }
    fun get(c: Context, kind: String = "tarot") = sp(c).getString(if (kind == "oracle") "prompt_oracle" else "prompt", null)?.takeIf { it.contains("{{MINED_BOOK_RECORDS_PAYLOAD}}") && it.contains("{{DRAWN_CARDS_JSON_OR_LIST}}") } ?: original(c, kind)
    fun set(c: Context, t: String?, kind: String = "tarot") = sp(c).edit().apply { val k = if (kind == "oracle") "prompt_oracle" else "prompt"; if (t == null) remove(k) else putString(k, t) }.apply()
}

/**
 * A reading made from the owner's books. The books' own words, their differences and the pattern of the table are shown at once, without any AI.
 * An AI may then weave them: on the phone card by card, or a large one with the whole reading in a single prompt. Every number in its answer opens the passage.
 */
@Composable
fun TarotReaderScreen(req: ReaderRequest, back: () -> Unit) {
    val ctx = LocalContext.current; val clip = LocalClipboardManager.current; val scope = rememberCoroutineScope()
    val ev by produceState<TarotReader.Evidence?>(null) { value = withContext(Dispatchers.IO) { runCatching { TarotReader.load(ctx, req.kind) }.getOrNull() } }
    var notes by rememberSaveable { mutableStateOf(req.notes) }; var question by rememberSaveable { mutableStateOf(req.question) }; val r = req.copy(question = question, notes = notes)
    val full = remember(ev) { ev?.let { TarotReader.select(it, req, 6500) }.orEmpty() }
    var open by rememberSaveable { mutableIntStateOf(-1) }; var show by remember { mutableStateOf<TarotReader.Line?>(null) }
    var answer by rememberSaveable { mutableStateOf("") }; var used by remember { mutableStateOf<List<TarotReader.Line>>(emptyList()) }; var status by rememberSaveable { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    var local by remember { mutableStateOf("checking") }; LaunchedEffect(Unit) { local = runCatching { Assistant.localStatus() }.getOrDefault("unavailable") }
    var consent by remember { mutableStateOf<Pair<Assistant.Engine, String>?>(null) }; var paste by rememberSaveable { mutableStateOf(false) }; var edit by remember { mutableStateOf<String?>(null) }; var saved by remember(answer) { mutableStateOf(false) }
    var replies by rememberSaveable { mutableStateOf("") }; var clar by remember { mutableStateOf<ReaderRequest?>(null) }
    fun prompt() = ev!!.let { TarotReader.prompt(ReaderPrompt.get(ctx, req.kind), it, r, full) }
    fun send(e: Assistant.Engine, p: String, lines: List<TarotReader.Line>) { busy = true; status = "Reading. A long spread can take a minute or two."; scope.launch { answer = runCatching { Assistant.ask(ctx, e, p, 8000) }.getOrElse { status = "No answer: ${it.message}"; "" }; used = lines; if (answer.isNotBlank()) status = ""; busy = false } }
    fun onPhone() { val evd = ev ?: return; busy = true; answer = ""; used = emptyList(); scope.launch { val parts = mutableListOf<String>(); val all = mutableListOf<TarotReader.Line>()
        runCatching { for (i in r.cards.indices) { status = "Reading card ${i + 1} of ${r.cards.size} on this phone…"
                val ls = withContext(Dispatchers.Default) { val short = TarotReader.select(evd, r, 4200, only = i, clip = 420).map { it.index }.toSet(); full.filter { it.at == i && it.index in short } }
                val t = Assistant.ask(ctx, Assistant.Engine.LOCAL, TarotReader.cardPrompt(evd, r, ls, i)); parts += t; all += ls
                answer = "## 2. CARD BY CARD\n" + parts.mapIndexed { k, x -> "### Position ${k + 1}, ${r.cards[k].position}: ${r.cards[k].card}${if (r.cards[k].reversed) " (reversed)" else ""}\n$x" }.joinToString("\n\n"); used = all.toList() }
            if (r.cards.size > 1) { status = "Joining the cards…"; answer = answer + "\n\n## 4. THE ANSWER\n" + Assistant.ask(ctx, Assistant.Engine.LOCAL, TarotReader.joinPrompt(r, parts)) }; status = "" }.onFailure { status = "The phone's model stopped: ${it.message}. What it wrote so far is kept." }
        busy = false } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), state = rememberKeptListState()) {
        item { TopBar("Read from my books", "${r.spread} · ${r.cards.size} card${if (r.cards.size == 1) "" else "s"}", Gold, back) }
        item { Column(Modifier.padding(horizontal = 16.dp)) { OutlinedTextField(question, { question = it }, Modifier.fillMaxWidth(), label = { Text("Your question") }); OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Anything that matters here (optional)") }) } }
        val e = ev; if (e == null) { item { Text("Opening your books…", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        item { Section("The table", Gold) { Text(TarotReader.table(r).lines().last { it.isNotBlank() }, color = Ink, fontSize = 16.sp, lineHeight = 23.sp) } }
        itemsIndexed(r.cards) { i, c -> val rows = e.cards[c.card].orEmpty(); val dif = e.differ[c.card].orEmpty()
            Section("${i + 1}. ${c.position}", Gold) {
                Text(c.card + if (c.reversed) " (reversed)" else "", color = Ink, fontSize = 20.sp, fontFamily = TitleFont); if (c.meaning.isNotBlank()) Text(c.meaning, color = Dim, fontSize = 14.sp)
                rows.filter { it.field == (if (c.reversed) "reversed" else "meaning") }.distinctBy { it.book }.take(if (open == i) 40 else 3).forEach { x -> Text("${e.books[x.book].title}: ${x.text.take(260)}${if (x.text.length > 260) " …" else ""}", Modifier.padding(top = 6.dp), color = Ink, fontSize = 15.sp, lineHeight = 21.sp) }
                dif.forEach { d -> Text("Books differ on ${d.what.replaceFirstChar { c -> if (d.what.startsWith("Hebrew")) c else c.lowercaseChar() }}: " + d.sides.joinToString("; ") { (v, ix) -> "$v (${ix.map { e.books[rows[it].book].title.substringBefore(',') }.distinct().take(5).joinToString(", ")})" }, Modifier.padding(top = 8.dp), color = Gold, fontSize = 15.sp, lineHeight = 21.sp) }
                if (open == i) rows.filter { it.field !in setOf("meaning", "reversed") || (it.field == "meaning") == c.reversed }.groupBy { it.field }.forEach { (f, l) -> Text(f.replaceFirstChar { it.uppercase() }, Modifier.padding(top = 10.dp), color = Gold, fontSize = 14.sp)
                    l.forEach { x -> Text("${x.text.take(300)}  (${e.books[x.book].title}${if (x.page.isNotBlank()) ", p. ${x.page}" else ""})", Modifier.padding(top = 3.dp), color = Soft, fontSize = 14.sp, lineHeight = 19.sp) } }
                TextButton({ open = if (open == i) -1 else i }) { Text(if (open == i) "Show less" else "All ${rows.size} lines from ${rows.map { it.book }.distinct().size} books") } } }
        item { Section("Weave it into one reading", Gold) {
            Text("Everything above comes straight from your books, with no AI. An AI can now join it, using only these passages.", color = Ink, fontSize = 15.sp, lineHeight = 21.sp)
            Button({ clip.setText(AnnotatedString(prompt())); paste = true; status = "Copied. Paste it into Claude, then bring the answer back here to check it."
                runCatching { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, if (req.kind == "oracle") "Oracle reading" else "Tarot reading"); putExtra(Intent.EXTRA_TEXT, prompt()) }, "Send the reading to…")) } }, Modifier.fillMaxWidth().padding(top = 8.dp), enabled = !busy) { Text("Send to the Claude app (best reading, no key)") }
            OutlinedButton({ onPhone() }, Modifier.fillMaxWidth().padding(top = 6.dp), enabled = !busy && local == "available") { Text(if (local == "available") "Read on this phone (${Assistant.localName.ifBlank { "Gemini Nano" }})" else "On this phone: Gemini Nano is $local") }
            Row { listOf(Assistant.Engine.CLAUDE to "Claude key", Assistant.Engine.GEMINI to "Gemini key").forEach { (en, l) -> TextButton({ if (Assistant.key(ctx, en).isBlank()) status = "No ${en.label} key is saved. Add one under Archive, Ask your books, API keys." else consent = en to prompt() }, enabled = !busy) { Text("Use my $l") } } }
            Row { TextButton({ paste = !paste }) { Text("Paste an answer") }; TextButton({ edit = ReaderPrompt.get(ctx, req.kind) }) { Text("Edit the instructions") } }
            if (paste) TextButton({ clip.getText()?.text?.let { if (it.length > 80 && !it.startsWith("# ROLE")) { answer = it; used = full; status = ""; paste = false } else status = "The clipboard does not hold an answer yet." } }) { Text("Take the answer from the clipboard") }
            if (status.isNotBlank()) Text(status, color = Gold, fontSize = 15.sp) } }
        if (answer.isNotBlank()) { val by = used.ifEmpty { full }.associateBy { it.n }; val slips = TarotReader.check(answer, used.ifEmpty { full }, r)
            item { Section("Check of this answer", if (slips.isEmpty()) Gold else Color(0xFFE08A5A)) { if (slips.isEmpty()) Text("Every number points to a real passage, and every card is covered. This does not prove the reading right: tap a number to see what the book says.", color = Ink, fontSize = 15.sp, lineHeight = 21.sp) else slips.forEach { Text(it, color = Ink, fontSize = 15.sp, lineHeight = 21.sp, modifier = Modifier.padding(bottom = 4.dp)) } } }
            answer.split(Regex("(?m)^(?=## )")).filter { it.isNotBlank() }.forEach { part -> val head = part.lineSequence().first().takeIf { it.startsWith("## ") }?.removePrefix("## ")
                item { Section(head ?: "The reading", Gold) { part.lines().drop(if (head != null) 1 else 0).filter { it.isNotBlank() }.forEach { l -> CitedText(l) { n -> show = by[n] } } } } }
            item { Section("Go further", Gold) {
                OutlinedTextField(replies, { replies = it }, Modifier.fillMaxWidth(), label = { Text("Your answers to its questions") }, minLines = 2)
                clar?.cards?.forEach { Text("Clarifier for ${it.position}: ${it.card}${if (it.reversed) " (reversed)" else ""}", Modifier.padding(top = 6.dp), color = Ink, fontSize = 16.sp) }
                Text("Draw one clarifier for:", Modifier.padding(top = 8.dp), color = Dim, fontSize = 14.sp)
                @OptIn(ExperimentalLayoutApi::class) FlowRow { r.cards.forEachIndexed { i, c -> net.magnum.ui.FilterChip(false, { val taken = (r.cards + clar?.cards.orEmpty()).map { it.card }.toSet(); val deck = (if (req.kind == "oracle") e.cards.keys.toList() else CoreDb.get(ctx).tarot().map { it[0] }).filter { it !in taken }
                    Tarot.deal(deck, 1).firstOrNull()?.let { d -> clar = r.copy(cards = clar?.cards.orEmpty() + ReaderCard(d.card, d.reversed, c.position, "clarifies ${c.card}")) } }, { Text("${i + 1} ${c.position}", maxLines = 1) }, Modifier.padding(end = 4.dp)) } }
                Button({ val p = TarotReader.followUp(e, r, answer, replies, clar, 5000); clip.setText(AnnotatedString(p)); paste = true
                    runCatching { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, p) }, "Send the second round to…")) } }, Modifier.fillMaxWidth().padding(top = 8.dp), enabled = replies.isNotBlank() || clar != null) { Text("Send the second round") }
                TextButton({ UserDb(ctx).add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), if (req.kind == "oracle") "Oracle" else "Tarot", "Reading from my books: ${r.spread}", question, "", TarotReader.table(r) + "\n" + answer, "")); saved = true }, enabled = !saved) { Text(if (saved) "Saved to your journal" else "Save to journal") } } } }
        item { Spacer(Modifier.height(48.dp)) }
    }
    show?.let { l -> AlertDialog({ show = null }, title = { Text("[${l.n}] ${r.cards[l.at].card}", fontSize = 18.sp) }, text = { Column { Text(TarotReader.cite(l), color = Gold, fontSize = 14.sp); Text(l.row.text, Modifier.padding(top = 6.dp), fontSize = 16.sp, lineHeight = 22.sp) } }, confirmButton = { TextButton({ show = null }) { Text("Close") } }) }
    consent?.let { (en, p) -> AlertDialog({ consent = null }, title = { Text("Send to ${en.label}?") }, text = { Text("Your question, your notes, the cards and ${full.size} book passages (${p.length / 1000} thousand characters) go to ${en.label}, ${Assistant.model(ctx, en)}, and are billed to your key. No birth data, journal or files.", fontSize = 15.sp) },
        confirmButton = { TextButton({ consent = null; send(en, p, full) }) { Text("Send") } }, dismissButton = { TextButton({ consent = null }) { Text("Cancel") } }) }
    edit?.let { t0 -> var t by remember { mutableStateOf(t0) }; AlertDialog({ edit = null }, title = { Text("The reader's instructions") }, text = { Column { Text("Keep the parts in double braces: the app fills them.", fontSize = 13.sp, color = Dim); OutlinedTextField(t, { t = it }, Modifier.fillMaxWidth().height(380.dp), textStyle = TextStyle(fontSize = 13.sp)) } },
        confirmButton = { TextButton({ ReaderPrompt.set(ctx, t, req.kind); edit = null }) { Text("Save") } }, dismissButton = { TextButton({ ReaderPrompt.set(ctx, null, req.kind); edit = null }) { Text("Back to the original") } }) }
}

/** One line of an answer: headings, bold marks and passage numbers that open the passage. */
@Composable
private fun CitedText(line: String, onCite: (Int) -> Unit) {
    val head = line.startsWith("###"); val s = line.trimStart('#', ' ').replace(Regex("^[-*] "), "• "); val ink = Ink; val gold = Gold
    val t = buildAnnotatedString { var i = 0; Regex("\\*\\*(.+?)\\*\\*|\\[(\\d{1,4})\\]").findAll(s).forEach { m -> append(s.substring(i, m.range.first)); i = m.range.last + 1
        if (m.groupValues[2].isNotEmpty()) { pushStringAnnotation("n", m.groupValues[2]); withStyle(SpanStyle(color = gold, fontWeight = FontWeight.Bold)) { append(m.value) }; pop() } else withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(m.groupValues[1]) } }; append(s.substring(i)) }
    ClickableText(t, Modifier.padding(top = if (head) 12.dp else 5.dp), style = TextStyle(color = if (head) gold else ink, fontSize = if (head) 18.sp else 16.sp, lineHeight = 23.sp, fontFamily = if (head) TitleFont else BookFont)) { o -> t.getStringAnnotations("n", o, o).firstOrNull()?.let { onCite(it.item.toInt()) } }
}
