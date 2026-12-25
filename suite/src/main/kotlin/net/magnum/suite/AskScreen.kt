package net.magnum.suite

import net.magnum.ui.FilterChip
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.magnum.ui.*

object AskState { val question = mutableStateOf(""); val engine = mutableStateOf(Assistant.Engine.LOCAL); fun reset() { question.value = ""; engine.value = Assistant.Engine.LOCAL } }

/** Ask your books: retrieval from the owner's library, answered with citations; cloud engines only after explicit consent. */
@Composable
fun AskScreen(onSearch: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var q by AskState.question; var engine by AskState.engine
    var passages by remember { mutableStateOf<List<Assistant.Passage>>(emptyList()) }
    var answer by rememberSaveable { mutableStateOf("") }; var status by rememberSaveable { mutableStateOf("") }; var busy by rememberSaveable { mutableStateOf(false) }
    var consent by remember { mutableStateOf<String?>(null) }; var keys by rememberSaveable { mutableStateOf(false) }
    var local by rememberSaveable { mutableStateOf("checking") }
    LaunchedEffect(Unit) { local = Assistant.localStatus() }
    fun run(prompt: String) { busy = true; answer = ""; status = "Thinking…"
        scope.launch { answer = runCatching { Assistant.ask(ctx, engine, prompt) }.getOrElse { "Could not get an answer: ${it.message}" }; status = ""; busy = false } }
    fun start() { if (q.isBlank()) return; busy = true; status = "Finding passages in your books…"
        scope.launch {
            val ps = withContext(Dispatchers.IO) { Assistant.retrieve(ctx, q.trim(), if (engine == Assistant.Engine.LOCAL) 3000 else 12000) }; passages = ps; busy = false
            if (ps.isEmpty()) { status = "Nothing in your books matched. Try other words."; return@launch }
            val p = Assistant.prompt(q.trim(), ps)
            when { engine == Assistant.Engine.LOCAL && local != "available" -> status = "Gemini Nano is $local on this phone." + if (local == "downloadable") " Tap Download below." else ""
                   engine != Assistant.Engine.LOCAL && Assistant.key(ctx, engine).isBlank() -> { status = "Add your ${engine.label} key first."; keys = true }
                   engine != Assistant.Engine.LOCAL -> consent = p
                   else -> run(p) } } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Ask your books", "Answers only from your library, with citations", Gold) }
        item { Row(Modifier.padding(horizontal = 12.dp)) { FilterChip(false, onSearch, { Text("Search") }, Modifier.padding(end = 6.dp)); FilterChip(true, {}, { Text("Ask your books") }) } }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), label = { Text("Your question") }, minLines = 2) }
        item { Row(Modifier.sideways().padding(horizontal = 12.dp)) { Assistant.Engine.entries.forEach { e -> FilterChip(engine == e, { engine = e }, { Text(e.label, fontSize = 12.sp) }, Modifier.padding(end = 4.dp)) } } }
        if (engine == Assistant.Engine.LOCAL) item { var survey by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }; var choice by remember { mutableStateOf(Assistant.localChoice) }
            LaunchedEffect(local, choice) { survey = Assistant.localSurvey() }
            Column(Modifier.padding(horizontal = 12.dp)) {
                Text(if (Assistant.localName.isBlank()) "No on-device model is ready ($local)." else "Answering on this phone with ${Assistant.localName}. Nothing leaves the phone.", color = Gold, fontSize = 13.sp)
                Row(Modifier.horizontalScroll(rememberScrollState())) { (listOf("" to "") + survey).forEach { (name, st) ->
                    FilterChip(choice == name, { choice = name; Assistant.localChoice = name; scope.launch { local = Assistant.localStatus() } }, { Text(if (name.isBlank()) "Automatic" else "$name · $st", fontSize = 12.sp) }, Modifier.padding(end = 4.dp)) } }
                Text("These are the Gemini Nano models AICore offers this app. Preview models are Google's early builds: quick, sometimes clumsy. A model marked unavailable is not on this phone for apps yet.", color = Color(0xFF9A93B0), fontSize = 12.sp) } }
        item { Row(Modifier.padding(horizontal = 12.dp)) {
            Button({ start() }, enabled = !busy && q.isNotBlank()) { Text("Ask") }
            if (engine == Assistant.Engine.LOCAL && local == "downloadable") TextButton({ scope.launch { status = "Downloading Gemini Nano…"; runCatching { Assistant.downloadLocal { status = "Download: $it" } }; local = Assistant.localStatus(); status = "Gemini Nano is $local." } }) { Text("Download") }
            TextButton({ keys = !keys }) { Text(if (keys) "Hide keys" else "API keys") } } }
        if (keys) item { ApiKeysSection { status = it } }
        if (status.isNotBlank()) item { Text(status, Modifier.padding(16.dp), color = Dim) }
        if (answer.isNotBlank()) item { Section("Answer (${engine.label})", Gold) { Text(answer, fontSize = 15.sp, lineHeight = 22.sp) } }
        if (passages.isNotEmpty()) {
            item { Text("Sources used (${passages.size})", Modifier.padding(16.dp, 12.dp, 16.dp, 4.dp), color = Gold, fontSize = 15.sp) }
            items(passages) { p -> Column(Modifier.fillMaxWidth().clickable(enabled = p.ref.startsWith("arcana://")) { SuiteNav.library(p.ref) }.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text("[${p.n}] ${p.source}", fontSize = 14.sp); Text(p.text.take(220) + if (p.text.length > 220) "…" else "", fontSize = 12.sp, color = Dim) } }
        }
        item { Text("On this phone, nothing leaves the device. Claude and the Gemini API are used only when you pick them, and only after you approve exactly what is sent.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
        item { Spacer(Modifier.height(24.dp)) }
    }
    consent?.let { p -> AlertDialog(onDismissRequest = { consent = null },
        title = { Text("Send to ${engine.label}?") },
        text = { Column { Text("Your question and ${passages.size} passages from your books (${p.length} characters) will be sent to ${engine.label} (${Assistant.model(ctx, engine)}). Nothing else: no birth data, journals or files.", fontSize = 14.sp)
            Text(p.take(600) + "…", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 8.dp)) } },
        confirmButton = { TextButton({ consent = null; run(p) }) { Text("Send") } }, dismissButton = { TextButton({ consent = null; status = "Not sent." }) { Text("Cancel") } }) }
}

/** The keys for Claude and the other engines, the test button, the month's cost and the set-up steps. Shown under Ask, and on its own page (Archive, Claude and API keys). */
@Composable
fun ApiKeysSection(onStatus: (String) -> Unit = {}) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); var status by remember { mutableStateOf("") }
    Section("API keys (stored only in this app on this phone)", Gold) {
            Assistant.Engine.entries.filter { it != Assistant.Engine.LOCAL }.forEach { e -> var k by remember { mutableStateOf(Assistant.key(ctx, e)) }; var m by remember { mutableStateOf(Assistant.model(ctx, e)) }
                Text(e.label, color = Gold, fontSize = 14.sp)
                OutlinedTextField(k, { k = it }, Modifier.fillMaxWidth(), label = { Text("Key") }, singleLine = true, visualTransformation = PasswordVisualTransformation())
                OutlinedTextField(m, { m = it }, Modifier.fillMaxWidth(), label = { Text("Model") }, singleLine = true)
                TextButton({ Assistant.save(ctx, e, k, m); status = "${e.label} key saved on this phone."; onStatus(status) }) { Text("Save ${e.label}") } }
            var testing by remember { mutableStateOf(false) }; var tested by rememberSaveable { mutableStateOf("") }; var bud by remember { mutableStateOf(Assistant.budget(ctx).toString()) }
            Button({ testing = true; tested = "Asking Claude…"; scope.launch { tested = Assistant.test(ctx); testing = false } }, enabled = !testing && Assistant.key(ctx, Assistant.Engine.CLAUDE).isNotBlank()) { Text("Test the Claude key") }
            if (tested.isNotBlank()) Text(tested, color = if (tested.startsWith("The key works")) Gold else Ink, fontSize = 14.sp, lineHeight = 20.sp)
            run { val (i, o, n) = Assistant.usage(ctx); val (usd, unpriced) = Assistant.spent(ctx)
                Text("Claude this month, through this app: $n calls, ${(i + o) / 1000} thousand tokens, about $%.2f of your $%d.".format(usd, Assistant.budget(ctx)) + (if (unpriced > 0) " (${unpriced / 1000} thousand tokens could not be priced.)" else ""), Modifier.padding(top = 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp)
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { OutlinedTextField(bud, { v -> bud = v.filter { it.isDigit() }.take(6); bud.toIntOrNull()?.let { Assistant.setBudget(ctx, it) } }, Modifier.width(150.dp), label = { Text("Monthly credit, $") }, singleLine = true) }
                Text("The amount is an estimate by the list prices read on 23 Dec 2026 (a million tokens in / out: Haiku $0.10 / $0.50, Sonnet $2 / $10, Opus $4 / $20, Fable $8 / $40). The Console's Cost page is the true figure. Nothing here stops a call when the amount is reached.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
            Text("To set Claude up: 1. In the Claude Console (platform.claude.com), open API keys and tap Create key; name it and copy it. 2. Paste it in the Claude box above and tap Save Claude. 3. Tap Test the Claude key. 4. Choose the model: Quick for small questions, Full for most work, Deepest or Most advanced for composing rites and hard questions.", Modifier.padding(top = 8.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
            Text("Keys are excluded from cloud backup; they are included in your own encrypted backup file.", fontSize = 12.sp, color = Dim)
        if (status.isNotBlank()) Text(status, color = Gold, fontSize = 14.sp) }
}

/** The keys on a page of their own, so they can be found without first asking a question. */
@Composable
fun ApiKeysScreen(back: () -> Unit) {
    androidx.compose.foundation.lazy.LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Claude and API keys", "Add your key, test it, choose the model, watch the cost", Gold, back) }
        item { ApiKeysSection() }
        item { Text("With a key saved, open Ask (the search page, Ask) or tap the ✦ at the top of any screen to ask about what it shows. What is sent: your question and the passages found in your books for it.", Modifier.padding(16.dp), color = Dim, fontSize = 13.sp, lineHeight = 19.sp) }
        item { Spacer(Modifier.height(24.dp)) } }
}
