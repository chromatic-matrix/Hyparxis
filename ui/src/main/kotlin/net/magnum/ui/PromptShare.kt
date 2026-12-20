package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import java.time.ZonedDateTime
import androidx.compose.foundation.layout.ExperimentalLayoutApi

/** Copy or share a composed prompt (the owner's template + the app's input block). Nothing is sent anywhere by the app. */
@Composable
fun PromptActions(title: String, build: () -> String) {
    val ctx = LocalContext.current; val clip = LocalClipboardManager.current
    var copied by rememberSaveable { mutableStateOf(false) }
    Row {
        TextButton(onClick = { clip.setText(AnnotatedString(build())); copied = true }) { Text("Copy prompt") }
        TextButton(onClick = {
            val i = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_SUBJECT, title); putExtra(Intent.EXTRA_TEXT, build()) }
            ctx.startActivity(Intent.createChooser(i, "Send prompt to…")) }) { Text("Share to an AI app") }
        if (copied) Text("Copied", Modifier.padding(12.dp), color = Gold)
    }
}

/** "Ask an AI" panel for a tarot reading, using the owner's Hermetic Tarot prompts. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TarotPromptPanel(core: CoreDb, question: String, cards: List<PromptPack.CardIn>, deck: String, appVersion: String) {
    var open by rememberSaveable { mutableStateOf(false) }
    var astro by rememberSaveable { mutableStateOf(true) }
    var natal by rememberSaveable { mutableStateOf(false) }
    var mode by remember { mutableStateOf(PromptPack.TAROT_MODES[1]) }
    var impressions by rememberSaveable { mutableStateOf("") }
    Section("Ask an AI about this reading") {
        Text("Uses your own master prompt (Hermetic Tarot interpreter${if (astro) " + astrology" else ""}) with this spread filled into its input format. You paste or share it into AI Studio, Claude or another app.", fontSize = 12.sp, color = Dim)
        if (!open) TextButton(onClick = { open = true }) { Text("Prepare prompt") } else {
            Text("Reading mode", fontSize = 12.sp, color = Gold)
            FlowRow { PromptPack.TAROT_MODES.forEach { m -> FilterChip(selected = m == mode, onClick = { mode = m }, label = { Text(m, fontSize = 12.sp) }, modifier = Modifier.padding(2.dp)) } }
            Row { Checkbox(astro, { astro = it }); Text("Include the current sky (tarot + astrology prompt)", Modifier.padding(top = 12.dp), fontSize = 13.sp) }
            if (astro) Row { Checkbox(natal, { natal = it }); Text("Include my natal chart and transits (private data)", Modifier.padding(top = 12.dp), fontSize = 13.sp) }
            OutlinedTextField(impressions, { impressions = it }, Modifier.fillMaxWidth(), label = { Text("My own impressions (optional)") })
            PromptActions("Tarot reading") {
                val t = core.promptTemplate(if (astro) "tarot_astrology" else "hermetic_tarot")
                val eng = AstroEngine(); val now = ZonedDateTime.now(eng.place.zone)
                val input = PromptPack.tarotInput(question, mode, cards, deck, impressions,
                    if (astro) PromptPack.skyLines(eng, now) else emptyList(), if (astro && natal) PromptPack.natalLines(eng, now) else null)
                PromptPack.compose(t?.third ?: "", input, "READING INPUT (prepared by Arcana Magnum $appVersion from its own tables; source of template: ${t?.second ?: "missing"})")
            }
        }
    }
}

/** Dream journal shaped by the owner's Dream Interpretation prompt (feelings first, personal associations, patterns). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DreamJournal(core: CoreDb, appVersion: String, onBack: () -> Unit) {
    LockedGate("Your dream journal") { DreamJournalBody(core, appVersion, onBack) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DreamJournalBody(core: CoreDb, appVersion: String, onBack: () -> Unit) {
    val ctx = LocalContext.current; val udb = remember { UserDb(ctx) }
    var tick by remember { mutableIntStateOf(0) }
    val past = remember(tick) { udb.list().filter { it.kind == "Dream" } }
    var title by rememberSaveable { mutableStateOf("") }; var dream by rememberSaveable { mutableStateOf("") }
    var emotion by rememberSaveable { mutableStateOf("") }; var assoc by rememberSaveable { mutableStateOf("") }
    var sleep by rememberSaveable { mutableStateOf("") }; var events by rememberSaveable { mutableStateOf("") }
    var type by rememberSaveable { mutableStateOf("ordinary") }
    val types = listOf("ordinary", "vivid", "recurring", "nightmare", "lucid", "incubated", "hypnagogic")
    fun record(e: LedgerEntry) = PromptPack.dreamInput(e.notes, e.intent, e.title, e.sky, e.outcome)
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Dream journal", "Record first, interpret later · ${past.size} dreams", onBack = onBack) }
        item { Section("New dream") {
            Text("Write it down before anything else. Your prompt's rule: feelings and your own associations come before symbol dictionaries.", fontSize = 12.sp, color = Dim)
            OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Short title") })
            OutlinedTextField(dream, { dream = it }, Modifier.fillMaxWidth().heightIn(min = 140.dp), label = { Text("The dream, in order, present tense") })
            OutlinedTextField(emotion, { emotion = it }, Modifier.fillMaxWidth(), label = { Text("Feeling on waking") })
            OutlinedTextField(assoc, { assoc = it }, Modifier.fillMaxWidth(), label = { Text("My own associations to the main images") })
            OutlinedTextField(sleep, { sleep = it }, Modifier.fillMaxWidth(), label = { Text("Sleep notes (time, wakings)") })
            OutlinedTextField(events, { events = it }, Modifier.fillMaxWidth(), label = { Text("Recent life events") })
            FlowRow { types.forEach { t -> FilterChip(selected = t == type, onClick = { type = t }, label = { Text(t, fontSize = 12.sp) }, modifier = Modifier.padding(2.dp)) } }
            Row {
                TextButton(enabled = dream.isNotBlank(), onClick = {
                    val eng = AstroEngine(); val now = ZonedDateTime.now(eng.place.zone); val m = eng.moon(now)
                    udb.add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Dream", title.ifBlank { dream.take(40) }, "$type; woke feeling: $emotion",
                        "Moon ${Natal.format(m.longitude)}, ${m.phaseName}", "$dream\n\nAssociations: $assoc", "Sleep: $sleep\nRecent events: $events"))
                    title = ""; dream = ""; emotion = ""; assoc = ""; sleep = ""; events = ""; tick++ }) { Text("Save dream") }
            }
        } }
        items(past) { e -> Section("${e.at} · ${e.title}") {
            Text(e.intent, fontSize = 12.sp, color = Gold); Text(e.notes.take(600), fontSize = 13.sp)
            if (e.sky.isNotBlank()) Text(e.sky, fontSize = 12.sp, color = Dim)
            PromptActions("Dream: ${e.title}") {
                val t = core.promptTemplate("dream_interpretation")
                val earlier = past.filter { it.id < e.id }.take(12).map { "${it.at.take(10)} ${it.title} (${it.intent.substringBefore(';')})" }
                PromptPack.compose(t?.third ?: "", record(e) + (if (earlier.isEmpty()) "" else "\n- prior related dreams (titles only, newest first):\n" + earlier.joinToString("\n") { "  $it" }),
                    "DREAM INPUT (from my journal in Arcana Magnum $appVersion)") }
        } }
    }
}

/** This app's versionName (Arcana has no BuildConfig). */
fun appVersion(ctx: android.content.Context): String = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName ?: "" }.getOrDefault("")
