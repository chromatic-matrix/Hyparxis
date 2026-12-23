package net.magnum.suite

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.magnum.ui.*

/** How a matter laid on the desk is put to the reader: the facts as given, the owner's books as the only ground for meaning, differing books side by side. */
object AskAboutPrompt {
    const val SYSTEM = "You read for the owner of a private library of books on magic, astrology and religion, inside his own study app. He is an experienced practitioner; write plainly and with respect for the traditions. " +
        "Rest every statement of meaning on a numbered passage and cite it like [3]. Where passages differ, set each side out and say what the difference would change for him. Where they are silent, say that his books, as searched, do not cover it; " +
        "anything you add from outside them must be marked 'outside your books'. Keep names, spellings and numbers exactly as written. Speak of what a tradition holds and teaches, not of proven effects. Never invent a source, a page or a quotation."
    fun build(a: AskAbout, question: String, passages: List<Assistant.Passage>) = buildString {
        append("Matter: ").append(a.title).append("\n\n")
        if (a.image != null) append("The attached picture is the screen of the app as he sees it now. Read what it shows before answering.\n\n")
        if (a.facts.isNotBlank()) append(if (a.form != null) "The design sheet (take every line as given):\n" else "What the app worked out from the sky and his chart (take these as given; do not recompute them):\n").append(a.facts.trim()).append("\n\n")
        if (passages.isNotEmpty()) { append("Passages from his books:\n"); passages.forEach { append("[${it.n}] ${it.source}\n${it.text}\n\n") } }
        append("He asks: ").append(question.trim()).append("\n\n").append(a.form ?: "Answer in this order: 1. What it is, in two or three sentences. 2. What his books say of it, with citations, differences kept. 3. What it means for him here, joined to the facts above. 4. Two or three things to do or to look at next in practice.")
    }
}

@Composable
fun AskAboutScreen(req: AskAbout, back: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val clip = LocalClipboardManager.current
    var question by rememberSaveable { mutableStateOf(req.question) }; var answer by rememberSaveable { mutableStateOf("") }; var status by rememberSaveable { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    var passages by remember { mutableStateOf<List<Assistant.Passage>>(emptyList()) }; var facts by rememberSaveable { mutableStateOf(false) }; var consent by remember { mutableStateOf<String?>(null) }
    val hasKey = Assistant.key(ctx, Assistant.Engine.CLAUDE).isNotBlank(); var engine by remember { mutableStateOf(if (hasKey) Assistant.Engine.CLAUDE else Assistant.Engine.LOCAL) }
    var model by remember { mutableStateOf(Assistant.model(ctx, Assistant.Engine.CLAUDE)) }; var freely by remember { mutableStateOf(Assistant.freely(ctx)) }; var use by remember(answer) { mutableStateOf(Assistant.usage(ctx)) }
    var key by remember { mutableStateOf("") }
    fun send(p: String) { busy = true; status = "Reading…"; scope.launch { answer = runCatching { Assistant.ask(ctx, engine, p, if (engine == Assistant.Engine.LOCAL) 1500 else req.longest, req.image.takeIf { engine == Assistant.Engine.CLAUDE }, (req.system ?: AskAboutPrompt.SYSTEM).takeIf { engine == Assistant.Engine.CLAUDE }) }
        .getOrElse { status = "No answer: ${it.message}"; "" }; if (answer.isNotBlank()) status = ""; busy = false } }
    fun start() { busy = true; status = "Finding the passages in your books…"; scope.launch {
        val ps = withContext(Dispatchers.IO) { runCatching { Assistant.retrieve(ctx, (req.search ?: (req.title + " " + question)).take(400), if (engine == Assistant.Engine.LOCAL) 2500 else if (req.form != null) 22000 else 14000) }.getOrDefault(emptyList()) }; passages = ps; busy = false
        val p = if (engine == Assistant.Engine.LOCAL) AskAboutPrompt.build(AskAbout(req.title, req.facts.take(1800), question, form = req.form), question, ps) else AskAboutPrompt.build(req, question, ps)
        when { engine == Assistant.Engine.CLAUDE && !hasKey && Assistant.key(ctx, engine).isBlank() -> status = "Put your Claude key in the box below first."
            engine == Assistant.Engine.CLAUDE && !freely -> consent = p
            else -> send(p) } } }
    Column(Modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState())) {
        TopBar(if (req.form != null) "Compose from my books" else "Read from my books", req.title, Gold, back)
        Column(Modifier.padding(horizontal = 16.dp)) {
            req.image?.let { b -> val bmp = remember(b) { android.graphics.BitmapFactory.decodeByteArray(b, 0, b.size) }
                if (bmp != null) androidx.compose.foundation.Image(bmp.asImageBitmap(), "The screen you asked about", Modifier.height(180.dp).padding(bottom = 8.dp)) }
            OutlinedTextField(question, { question = it }, Modifier.fillMaxWidth(), label = { Text("What you ask") }, minLines = 2)
            if (req.facts.isNotBlank()) { Text(if (facts) "Hide what is sent with it" else "See what the app worked out (sent with your question)", Modifier.clickable { facts = !facts }.padding(vertical = 10.dp), color = Gold, fontSize = 14.sp)
                if (facts) SelectionContainer { Text(req.facts, color = Soft, fontSize = 13.sp, lineHeight = 18.sp) } }
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 6.dp)) { listOf(Assistant.Engine.CLAUDE, Assistant.Engine.LOCAL).forEach { e -> FilterChip(engine == e, { engine = e }, { Text(e.label, fontSize = 13.sp) }, Modifier.padding(end = 6.dp)) } }
            if (engine == Assistant.Engine.CLAUDE) {
                Row(Modifier.horizontalScroll(rememberScrollState())) { Assistant.CLAUDE_MODELS.forEach { (m, l) -> FilterChip(model == m, { model = m; Assistant.save(ctx, Assistant.Engine.CLAUDE, Assistant.key(ctx, Assistant.Engine.CLAUDE), m) }, { Text(l, fontSize = 13.sp) }, Modifier.padding(end = 6.dp)) } }
                if (!hasKey && Assistant.key(ctx, Assistant.Engine.CLAUDE).isBlank()) { OutlinedTextField(key, { key = it }, Modifier.fillMaxWidth(), label = { Text("Your Claude key (kept only on this phone)") }, singleLine = true, visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation())
                    TextButton({ Assistant.save(ctx, Assistant.Engine.CLAUDE, key, model); status = "Key saved on this phone." }, enabled = key.isNotBlank()) { Text("Save the key") } }
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Switch(freely, { freely = it; Assistant.setFreely(ctx, it) }); Text("  Send to Claude without asking each time", color = Ink, fontSize = 14.sp) }
                Text("This month through the app: ${"%,d".format(use.first)} tokens sent, ${"%,d".format(use.second)} written, ${use.third} readings. Your Console shows what that cost.", color = Dim, fontSize = 12.sp)
            } else Text("Answered on this phone by Gemini Nano. Nothing leaves it; the answer is shorter and the screen's picture is not read.", color = Dim, fontSize = 12.sp)
            Row(Modifier.padding(top = 8.dp)) { Button({ start() }, enabled = !busy && question.isNotBlank()) { Text(if (req.form != null) (if (answer.isBlank()) "Compose" else "Compose again") else if (answer.isBlank()) "Read" else "Read again") }
                if (answer.isNotBlank()) TextButton({ clip.setText(AnnotatedString(answer)) }) { Text("Copy") }
                if (answer.isNotBlank() && req.keepAs != null) TextButton({ RiteStore.add(ctx, req.keepAs!!, req.facts, answer); status = "Kept in My rites." }) { Text("Keep in My rites") } }
            if (status.isNotBlank()) Text(status, Modifier.padding(vertical = 10.dp), color = Dim, fontSize = 14.sp)
        }
        if (answer.isNotBlank()) Section(if (req.form != null) "The rite" else "The reading", Gold) { SelectionContainer { Text(answer, color = Ink, fontSize = 16.sp, lineHeight = 24.sp) } }
        if (passages.isNotEmpty()) Section("Passages used (${passages.size})", Gold) { passages.forEach { p -> Text("[${p.n}] ${p.source}", Modifier.fillMaxWidth().clickable(enabled = p.ref.startsWith("arcana://")) { SuiteNav.library(p.ref) }.padding(vertical = 4.dp), color = Soft, fontSize = 13.sp) } }
        Spacer(Modifier.height(32.dp))
    }
    consent?.let { p -> AlertDialog(onDismissRequest = { consent = null }, title = { Text("Send this to Claude?") },
        text = { Text("Your question, what the app worked out, ${passages.size} passages from your books" + (if (req.image != null) " and the picture of the screen" else "") + ": about ${"%,d".format(p.length)} characters, sent to Anthropic with your own key.") },
        confirmButton = { TextButton({ consent = null; send(p) }) { Text("Send") } }, dismissButton = { TextButton({ consent = null }) { Text("Not now") } }) }
}


/** The rites the owner has kept: the design sheet and the composed rite, in a file inside the app. */
object RiteStore {
    data class Rite(val title: String, val on: String, val sheet: String, val text: String)
    private fun file(ctx: android.content.Context) = java.io.File(ctx.filesDir, "my_rites.json")
    fun all(ctx: android.content.Context): List<Rite> = runCatching { val a = org.json.JSONArray(file(ctx).readText()); (0 until a.length()).map { a.getJSONObject(it).let { o -> Rite(o.getString("title"), o.optString("on"), o.optString("sheet"), o.optString("text")) } } }.getOrDefault(emptyList())
    private fun write(ctx: android.content.Context, l: List<Rite>) { val a = org.json.JSONArray(); l.forEach { a.put(org.json.JSONObject().put("title", it.title).put("on", it.on).put("sheet", it.sheet).put("text", it.text)) }; val f = file(ctx); val t = java.io.File(f.path + ".tmp"); t.writeText(a.toString()); t.renameTo(f); changed.intValue++ }
    fun add(ctx: android.content.Context, title: String, sheet: String, text: String) = write(ctx, listOf(Rite(title, java.time.LocalDate.now().toString(), sheet, text)) + all(ctx))
    fun remove(ctx: android.content.Context, i: Int) = write(ctx, all(ctx).filterIndexed { k, _ -> k != i })
    val changed = androidx.compose.runtime.mutableIntStateOf(0)
}
