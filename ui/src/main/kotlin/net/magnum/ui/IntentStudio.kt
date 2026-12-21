package net.magnum.ui

import android.speech.tts.TextToSpeech
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.magnum.core.Intent
import net.magnum.core.StatementSigil
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object IntentState { val open = mutableStateOf(false) }

/** One statement kept by the owner: its words, the daily target, and a log of repetitions (one ISO date per repetition). */
private data class Statement(val id: String, val text: String, val target: Int, val log: List<String>)

/**
 * Intent studio: write a statement of intent or an affirmation, check its wording, see its reduction sigil, and repeat it aloud
 * with the phone speaking it (or silently), counting the repetitions and the days kept. Kept on the phone only.
 */
@Composable
fun IntentStudioScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current; val sp = remember { ctx.getSharedPreferences("intent_studio", android.content.Context.MODE_PRIVATE) }
    fun load(): List<Statement> = runCatching { val a = JSONArray(sp.getString("all", "[]")); List(a.length()) { a.getJSONObject(it).let { j ->
        Statement(j.getString("id"), j.getString("text"), j.optInt("target", 9), j.optJSONArray("log")?.let { l -> List(l.length()) { l.getString(it) } } ?: emptyList()) } } }.getOrDefault(emptyList())
    var all by remember { mutableStateOf(load()) }
    fun store(list: List<Statement>) { all = list; sp.edit().putString("all", JSONArray(list.map { s -> JSONObject().put("id", s.id).put("text", s.text).put("target", s.target).put("log", JSONArray(s.log.takeLast(4000))) }).toString()).apply() }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }; var ttsReady by remember { mutableStateOf(false) }
    DisposableEffect(Unit) { val t = TextToSpeech(ctx) { ttsReady = it == TextToSpeech.SUCCESS }; tts = t; onDispose { t.stop(); t.shutdown() } }
    val today = remember { LocalDate.now() }
    var draft by rememberKeptText("draft:intent")             // kept on the phone until kept as a statement or cleared
    var running by remember { mutableStateOf<String?>(null) }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Intent studio", "Statements of intent, affirmations, sigils and repetition", accent, onBack) }
        item { Section("Write a statement", accent) {
            OutlinedTextField(draft, { draft = it }, Modifier.fillMaxWidth().semantics { contentDescription = "Statement of intent" }, label = { Text("It is my will to… / I am… / I have…") })
            Intent.check(draft).forEach { n -> Text((if (n.ok) "✓ " else "◦ ") + n.text, fontSize = 13.sp, color = if (n.ok) Color(0xFF9FD8A0) else Color(0xFFE0C08A)) }
            if (draft.isNotBlank()) { val letters = StatementSigil.reduce(draft)
                KV("Letters for the sigil", letters.ifBlank { "none (no consonants)" })
                if (letters.length >= 2) SigilGrid(draft, accent, Modifier.size(160.dp).padding(top = 6.dp)) }
            Row { Button({ if (draft.isNotBlank()) { store(all + Statement(System.currentTimeMillis().toString(36), draft.trim(), 9, emptyList())); draft = "" } }, enabled = draft.isNotBlank()) { Text("Keep it") }
                if (ttsReady && draft.isNotBlank()) TextButton({ tts?.speak(draft, TextToSpeech.QUEUE_FLUSH, null, "d") }) { Text("Hear it") } }
            Text("The checks are the common working rules (first person, what you want, present tense, one breath). They advise; keep your own words if you prefer them.", fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
        } }
        items(all, key = { it.id }) { s -> val done = Intent.countToday(s.log, today); val streak = Intent.streak(s.log, today)
            Section(s.text, accent, Modifier.semantics { contentDescription = "Statement ${s.text}" }) {
                Text("Today $done of ${s.target} · ${if (streak > 0) "$streak day${if (streak == 1) "" else "s"} running" else "not begun"}", fontSize = 14.sp, color = if (done >= s.target) Color(0xFF9FD8A0) else accent)
                LinearProgressIndicator({ (done.toFloat() / s.target).coerceAtMost(1f) }, Modifier.fillMaxWidth().padding(vertical = 6.dp), color = accent)
                Row { listOf(3, 7, 9, 21, 108).forEach { n -> FilterChip(s.target == n, { store(all.map { if (it.id == s.id) it.copy(target = n) else it }) }, { Text("$n") }, Modifier.padding(2.dp)) } }
                Row { Button({ store(all.map { if (it.id == s.id) it.copy(log = it.log + today.toString()) else it }) }) { Text("Said it once") }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton({ running = if (running == s.id) null else s.id }) { Text(if (running == s.id) "Stop" else if (ttsReady) "Speak the rest" else "Pace the rest") } }
                if (running == s.id) LaunchedEffect(s.id) {
                    var left = (s.target - Intent.countToday(s.log, today)).coerceAtLeast(1)
                    while (left > 0 && running == s.id) {
                        if (ttsReady) tts?.speak(s.text, TextToSpeech.QUEUE_FLUSH, null, s.id)
                        delay(1200L + s.text.length * 70L)
                        store(all.map { if (it.id == s.id) it.copy(log = it.log + today.toString()) else it }); left-- }
                    running = null }
                var sure by remember { mutableStateOf(false) }
                TextButton({ if (sure) store(all.filter { it.id != s.id }) else sure = true }) { Text(if (sure) "Tap again to remove" else "Remove", color = if (sure) Color(0xFFE0A070) else Dim) }
            } }
        item { Text("Speak along with the phone, or let it pace you silently if no voice is installed. Everything stays on this phone.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** The reduction sigil on the 5×5 letter grid: a line through each kept letter in order, a dot at the start and a bar at the end. */
@Composable
fun SigilGrid(text: String, accent: Color, modifier: Modifier) {
    val cells = remember(text) { StatementSigil.cells(text) }
    Canvas(modifier.magnify("Sigil of the statement", "Sigil").semantics { contentDescription = "Sigil of the statement" }) {
        val st = size.minDimension / 5f; fun c(p: Pair<Int, Int>) = Offset(p.first * st + st / 2, p.second * st + st / 2)
        for (i in 0..5) { drawLine(Color(0xFF2E2B55), Offset(i * st, 0f), Offset(i * st, 5 * st), 1f); drawLine(Color(0xFF2E2B55), Offset(0f, i * st), Offset(5 * st, i * st), 1f) }
        cells.zipWithNext().forEach { (a, b) -> drawLine(accent, c(a), c(b), 4f, StrokeCap.Round) }
        cells.firstOrNull()?.let { drawCircle(accent, st * 0.12f, c(it)) }
        if (cells.size >= 2) { val a = c(cells[cells.size - 2]); val b = c(cells.last()); val dx = b.x - a.x; val dy = b.y - a.y; val l = kotlin.math.hypot(dx, dy).coerceAtLeast(1f)
            val nx = -dy / l * st * 0.18f; val ny = dx / l * st * 0.18f; drawLine(accent, Offset(b.x - nx, b.y - ny), Offset(b.x + nx, b.y + ny), 4f, StrokeCap.Round) }
    }
}
