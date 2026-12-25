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
import net.magnum.core.Descent
import net.magnum.core.Myths
import net.magnum.ui.*
import org.json.JSONObject

/** The Bard's path (owner, 25 Dec 2026: "All"): the tale of Ceridwen and Taliesin walked chapter by chapter, and the bardic poems, both from Davies 1809. His own theories are shown and badged ("Show them"). */
object BardPoems {
    data class Poem(val title: String, val page: String, val telling: String, val line: String, val source: String, val reading: String, val basis: String)
    private var kept: List<Poem>? = null
    fun load(ctx: android.content.Context): List<Poem> = kept ?: runCatching { parse(ctx.assets.open("bard_poems.json").bufferedReader().use { it.readText() }) }.getOrDefault(emptyList()).also { kept = it }
    fun parse(text: String): List<Poem> { val a = JSONObject(text).getJSONArray("poems")
        return List(a.length()) { val x = a.getJSONObject(it); Poem(x.optString("t"), x.optString("pg"), x.optString("r"), x.optString("q"), x.optString("s"), x.optString("d"), x.optString("b")) } }
}

/** The four changes of the chase, as the tale gives them (Davies pdf 249-250): what Gwion becomes, and what Ceridwen becomes to catch him. */
val CHASE = listOf("a hare" to "a greyhound", "a fish" to "an otter", "a bird" to "a sparrow-hawk", "a grain of wheat" to "a black crested hen")

@Composable
fun BardScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val poems = remember { BardPoems.load(ctx) }; val myths = remember { runCatching { Myths.load(ctx) }.getOrNull() }
    val chapters = remember { myths?.stories?.filter { it.book == "M24MYT-294" && it.title.startsWith("Hanes Taliesin") }?.sortedBy { it.title }.orEmpty() }; val after = remember { myths?.stories?.firstOrNull { it.book == "M24MYT-294" && it.title.startsWith("Liberation of Elphin") } }
    var tab by rememberSaveable { mutableIntStateOf(0) }; var step by rememberSaveable { mutableIntStateOf(0) }; var change by rememberSaveable { mutableIntStateOf(0) }; var q by rememberSaveable { mutableStateOf("") }; var open by rememberSaveable { mutableIntStateOf(-1) }
    val heads = listOf("The house in the lake", "The cauldron", "The chase", "The weir", "The strong tower")
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("The Bard's path", "Ceridwen, Gwion and Taliesin", Gold, back) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { FilterChip(tab == 0, { tab = 0 }, { Text("Walk the tale") }, Modifier.padding(end = 6.dp)); FilterChip(tab == 1, { tab = 1 }, { Text("The poems (${poems.size})") }) } }
        if (tab == 0) {
            item { Text("The tale as Edward Davies printed it in 1809 from the Hanes Taliesin, retold here in the app's words. One chapter at a time; at each you can keep a note in your journal.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
            val s = (chapters + listOfNotNull(after)).getOrNull(step)
            if (s == null) item { Text("The tale is not in this build's stories.", Modifier.padding(16.dp), color = Soft) } else {
                item { Section("${step + 1} of ${chapters.size + (if (after != null) 1 else 0)}: ${heads.getOrElse(step) { "" }}", Gold) { Text(s.telling, color = Ink, fontSize = 17.sp, lineHeight = 26.sp); Text("Davies, pdf ${s.pages}", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp) } }
                if (step == 2) item { Section("The four changes", Gold) { val (g, c) = CHASE[change]
                    Text("Gwion is $g. Ceridwen is $c.", color = Ink, fontSize = 20.sp, lineHeight = 28.sp)
                    Text(if (change < 3) "Each time he changes to escape, and each time she takes the shape that hunts it." else "She swallows the grain, carries it nine months, and bears the child who will be Taliesin.", Modifier.padding(top = 6.dp), color = Soft, fontSize = 15.sp, lineHeight = 21.sp)
                    Row(Modifier.padding(top = 8.dp)) { OutlinedButton({ if (change > 0) change-- }, enabled = change > 0) { Text("Before") }; Spacer(Modifier.width(8.dp)); Button({ if (change < 3) change++ }, enabled = change < 3) { Text("He changes again") } } } }
                item { Section("Your note", Gold) { StationJournal("bard", step + 1, "Bard's path", heads.getOrElse(step) { "Chapter" }, listOf("What in you is hidden and wants to be received?", "What have you tended long, and what came of it by accident?", "What shape do you take to escape, and what shape hunts it?", "What did you draw up when you expected something else?", "Whom would you free by what you know?").getOrElse(step) { "" }) } }
                item { Row(Modifier.padding(16.dp)) { OutlinedButton({ if (step > 0) step-- }, enabled = step > 0) { Text("Back a chapter") }; Spacer(Modifier.width(8.dp)); Button({ step++; change = 0 }, enabled = step < chapters.size - (if (after == null) 1 else 0)) { Text("Go on") } } }
                item { Text("The questions are the app's own, not the book's. Another telling of Taliesin's birth is in Stories and gods.", Modifier.padding(16.dp, 0.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        } else {
            item { Text("The poems Davies translated, each restated with one line of his own version. Under each is his interpretation, marked: he held that Druid religion was a broken memory of Noah's Flood, which scholars today reject.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
            item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 4.dp), label = { Text("Find a poem, a bard or a word") }, singleLine = true) }
            val w = q.trim().lowercase(); val found = poems.withIndex().filter { (_, p) -> w.isBlank() || (p.title + p.telling + p.source).lowercase().contains(w) }
            item { Text("${found.size} poems", Modifier.padding(16.dp, 2.dp), color = Dim, fontSize = 12.sp) }
            items(found, key = { it.index }) { (i, p) -> Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Open this poem") { open = if (open == i) -1 else i }.padding(16.dp, 8.dp)) { Text(p.title, color = if (open == i) Gold else Ink, fontSize = 16.sp, lineHeight = 22.sp); Text("${p.source} · Davies, pdf ${p.page}", color = Dim, fontSize = 12.sp)
                if (open == i) { Text(p.telling, Modifier.padding(top = 6.dp), color = Ink, fontSize = 16.sp, lineHeight = 24.sp); if (p.line.isNotBlank()) Text("“${p.line}”", Modifier.padding(top = 6.dp), color = Gold, fontSize = 15.sp, lineHeight = 22.sp)
                    if (p.reading.isNotBlank()) { Text(if (p.basis.contains("conject", true)) "DAVIES'S CONJECTURE, 1809" else "DAVIES'S READING", Modifier.padding(top = 10.dp), color = Gold, fontSize = 12.sp, letterSpacing = 1.sp); Text(p.reading, color = Soft, fontSize = 14.sp, lineHeight = 21.sp) } } } }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}

/** The descent through seven gates (Dalley): one thing taken at each, a time below, and each given back in the opposite order. */
@Composable
fun DescentScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val sp = remember { ctx.getSharedPreferences("descent", android.content.Context.MODE_PRIVATE) }; var at by remember { mutableIntStateOf(sp.getInt("at", 0)) }
    fun go(n: Int) { at = n.coerceIn(0, 16); sp.edit().putInt("at", at).apply() }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("The descent", "Seven gates down, seven gates back", Gold, back) }
        item { Text("The goddess Ishtar goes down to the land of no return. At each of seven gates one thing is taken from her; below she is dead; and on the way up each thing is given back, the last taken first. From Stephanie Dalley's translation (pdf 177-185), told in the app's words. Your place is kept, so the way can take an evening or a week.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        item { Text(when { at == 0 -> "At the threshold"; at <= 7 -> "Going down: gate $at of 7"; at == 8 -> "Below"; at <= 15 -> "Coming up: gate ${at - 8} of 7"; else -> "Returned" }, Modifier.padding(16.dp, 4.dp), color = Gold, fontSize = 20.sp) }
        when { at == 0 -> item { Section("Before the first gate", Gold) { Text("She comes to the gate and threatens to break it and loose the dead on the living. The keeper is told to let her in, by the old rule: at every gate, something is taken.", color = Ink, fontSize = 17.sp, lineHeight = 26.sp); Text("Decide what you are going down to look at. Go only as far as is good for you tonight; you can come up from any gate.", Modifier.padding(top = 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) } }
            at <= 7 -> { val g = Descent.GATES[at - 1]; item { Section("Gate ${g.n}", Gold) { Text("Taken: ${g.item} ${g.where}.", color = Ink, fontSize = 20.sp, lineHeight = 28.sp); Text("What do you set down here?", Modifier.padding(top = 8.dp), color = Gold, fontSize = 16.sp); Text("${Descent.SOURCE}, pdf 179-182. The question is the app's own.", color = Dim, fontSize = 12.sp) } }
                item { Section("Your note", Gold) { StationJournal("descent_down", g.n, "Descent", "Gate ${g.n} going down: ${g.item}", "What do you set down here?") } } }
            at == 8 -> { item { Section("Below", Gold) { Text(Descent.BELOW, color = Ink, fontSize = 17.sp, lineHeight = 26.sp); Text("${Descent.SOURCE}, pdf 177-185", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp) } }; item { Section("Your note", Gold) { StationJournal("descent_below", 1, "Descent", "Below", "What is there when everything has been set down?") } } }
            at <= 15 -> { val g = Descent.RETURN[at - 9]; item { Section("Gate ${at - 8} on the way up", Gold) { Text("Given back: ${g.item} ${g.where}.", color = Ink, fontSize = 20.sp, lineHeight = 28.sp)
                    Text("This is what was taken at gate ${g.n} on the way down.", Modifier.padding(top = 6.dp), color = Soft, fontSize = 14.sp); Text("Do you take it back as it was, or changed?", Modifier.padding(top = 8.dp), color = Gold, fontSize = 16.sp) } }
                item { Section("Your note", Gold) { StationJournal("descent_up", g.n, "Descent", "Gate ${at - 8} coming up: ${g.item}", "Do you take it back as it was, or changed?") } } }
            else -> item { Section("The ransom", Gold) { Text(Descent.RANSOM, color = Ink, fontSize = 17.sp, lineHeight = 26.sp); Text(Descent.STATE, Modifier.padding(top = 8.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } } }
        item { Row(Modifier.padding(16.dp)) { OutlinedButton({ go(at - 1) }, enabled = at > 0) { Text("Back") }; Spacer(Modifier.width(8.dp)); if (at < 16) Button({ go(at + 1) }) { Text(if (at < 7) "Through the next gate" else if (at == 7) "Go below" else if (at < 15) "Up through the next gate" else "Come out") } else Button({ go(0) }) { Text("Begin again") } }
            if (at in 1..7) TextButton({ go(16 - at) }, Modifier.padding(horizontal = 8.dp)) { Text("Turn back from here and be given everything back") } }
        item { Section("The keepers of the gates", Gold) { Descent.KEEPERS.forEachIndexed { i, (a, b) -> Text("${i + 1}. $a" + (if (a != b) " (Uruk tablet: $b)" else ""), color = Ink, fontSize = 15.sp, lineHeight = 22.sp) }; Text("From another poem of the same book: ${Descent.KEEPERS_SOURCE}. The Descent itself names only one gatekeeper's office.", Modifier.padding(top = 4.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        item { Section("Its mirror", Gold) { Text("In Stories and gods, The ascent, the Hermetic soul gives up seven things on the way up and does not take them back. Here seven are taken on the way down and returned. The two come from peoples and ages far apart; the likeness of the number is worth looking at, and is not evidence that one came from the other.", color = Soft, fontSize = 14.sp, lineHeight = 21.sp) } }
        item { Spacer(Modifier.height(32.dp)) }
    }
}

/** A dated note at one station of a walked path, kept in the journal under [kind]. */
@Composable
fun StationJournal(path: String, n: Int, kind: String, title: String, ask: String) {
    val ctx = LocalContext.current; var note by remember(path, n) { mutableStateOf("") }; val sp = remember { ctx.getSharedPreferences("path_journal", android.content.Context.MODE_PRIVATE) }; var count by remember(path, n) { mutableIntStateOf(sp.getInt("${path}_$n", 0)) }; var last by remember(path, n) { mutableStateOf(sp.getString("${path}_${n}_last", "") ?: "") }
    if (ask.isNotBlank()) Text(ask, color = Gold, fontSize = 15.sp, lineHeight = 21.sp)
    if (count > 0) Text("Your notes here: $count, the last on $last. They are in your practice journal.", color = Soft, fontSize = 13.sp, lineHeight = 18.sp)
    OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth().padding(top = 4.dp), label = { Text("Write here") }, minLines = 2)
    Button({ val now = java.time.LocalDateTime.now().toString().take(16); net.magnum.core.UserDb(ctx).add(net.magnum.core.LedgerEntry(0, now, kind, title, ask, "", note.trim(), "")); count++; last = now.take(10); sp.edit().putInt("${path}_$n", count).putString("${path}_${n}_last", last).apply(); note = "" }, Modifier.padding(top = 6.dp), enabled = note.isNotBlank()) { Text("Keep in my journal") }
}
