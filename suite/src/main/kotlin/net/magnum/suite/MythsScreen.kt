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
import net.magnum.core.DAY_RULER
import net.magnum.core.Hellenistic
import net.magnum.core.Myths
import net.magnum.core.Natal
import net.magnum.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.launch

/** How the owner marks whether a god of his chart rings true: a plain tally kept on the phone, so the matches can be tested over time rather than taken on trust. */
object MythRing {
    private fun prefs(ctx: android.content.Context) = ctx.getSharedPreferences("myth_ring", android.content.Context.MODE_PRIVATE)
    val changed = mutableIntStateOf(0)
    /** [mark] is "yes", "unsure" or "no"; one mark a day for each god is kept. */
    fun mark(ctx: android.content.Context, god: String, mark: String) { prefs(ctx).edit().putString("$god|${java.time.LocalDate.now()}", mark).apply(); changed.intValue++ }
    fun tally(ctx: android.content.Context, god: String): Triple<Int, Int, Int> { val v = prefs(ctx).all.filterKeys { it.startsWith("$god|") }.values
        return Triple(v.count { it == "yes" }, v.count { it == "unsure" }, v.count { it == "no" }) }
}

/** Stories and gods: the tellings of the mythology books, the gods behind today's planet, and the gods a chart puts first, each with its rule. */
@Composable
fun MythsScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { runCatching { Myths.load(ctx) }.getOrNull() }
    var tab by rememberSaveable { mutableIntStateOf(0) }; var q by rememberSaveable { mutableStateOf("") }; var kind by rememberSaveable { mutableStateOf("") }; var book by rememberSaveable { mutableStateOf("") }
    var story by rememberSaveable { mutableStateOf<String?>(null) }; var being by rememberSaveable { mutableStateOf<String?>(null) }
    if (d == null) { Column(Modifier.fillMaxSize().statusBarsPadding()) { TopBar("Stories and gods", null, Gold, back); Text("The stories could not be opened.", Modifier.padding(16.dp), color = Soft) }; return }
    story?.let { id -> d.story(id)?.let { s -> StoryPage(d, s, { being = it; story = null }) { story = null }; return } }
    being?.let { id -> d.being(id)?.let { b -> BeingPage(d, b, { story = it }) { being = null }; return } }
    val leads by produceState<List<Myths.Lead>?>(null) { value = withContext(Dispatchers.Default) { runCatching { if (!Natal.isSet) Natal.load(ctx)
        if (!Natal.isSet) null else { val eng = net.magnum.core.AstroEngine(net.magnum.core.Place(Natal.placeName, Natal.lat, Natal.lon, Natal.BIRTH.zone))
            Myths.signature(Natal.ASC, Natal.positions(eng), Hellenistic.profection(Natal.ASC, Natal.BIRTH.toLocalDate(), java.time.LocalDate.now()).lord) } }.getOrNull() } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Stories and gods", "${d.stories.size} stories and ${d.beings.size} beings from ${d.books.size} books", Gold, back) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("Today", "Stories", "Gods and beings", "The gods of your chart", "The ascent").forEachIndexed { i, t -> FilterChip(tab == i, { tab = i }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
        when (tab) {
            0 -> { val planet = DAY_RULER.getValue(java.time.LocalDate.now().dayOfWeek)
                item { Text("Today is the day of $planet. These are the gods each book sets behind that planet, with a story of each. The link is a naming, shown with its reason; it does not say the gods are one god.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
                d.godsOf(planet).forEach { g -> item { GodCard(d, g, java.time.LocalDate.now().dayOfYear, { story = it }, { being = it }) } } }
            1 -> { item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 6.dp), label = { Text("A name, a thing or a word of the story") }, singleLine = true)
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { FilterChip(book.isBlank(), { book = "" }, { Text("All books") }, Modifier.padding(end = 6.dp)); d.books.forEach { b -> FilterChip(book == b.id, { book = if (book == b.id) "" else b.id }, { Text(b.title.take(28)) }, Modifier.padding(end = 6.dp)) } }
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { d.kinds.forEach { k -> FilterChip(kind == k, { kind = if (kind == k) "" else k }, { Text(k) }, Modifier.padding(end = 6.dp)) } } }
                val found = d.find(q, kind, book)
                item { Text("${found.size} stories", Modifier.padding(16.dp, 4.dp), color = Dim, fontSize = 12.sp) }
                items(found, key = { it.id }) { s -> Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Open the story") { story = s.id }.padding(16.dp, 8.dp)) { Text(s.title, color = Ink, fontSize = 16.sp); Text(s.kind + " · " + s.figures.take(4).joinToString(", "), color = Soft, fontSize = 13.sp) } } }
            2 -> { item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 6.dp), label = { Text("A name or a domain") }, singleLine = true) }
                items(d.findBeings(q), key = { it.id }) { b -> Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Open this being") { being = b.id }.padding(16.dp, 8.dp)) { Text(b.name, color = Ink, fontSize = 16.sp); if (b.domain.isNotBlank()) Text(b.domain, color = Soft, fontSize = 13.sp, maxLines = 2) } } }
            4 -> { item { Text("The soul's way up through seven zones, from your books. The Hermetic text lists what is given up at each zone and names no planets; the planet beside each is another book's reading, and is marked. At each gate you can keep a dated note of your own work on what is given up there; the notes go to your journal. What a tradition teaches of the soul is shown as that tradition's teaching.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
                item { Section("Before the gates", Gold) { Text(net.magnum.core.Ascent.BEFORE, color = Ink, fontSize = 15.sp, lineHeight = 22.sp) } }
                net.magnum.core.Ascent.GATES.forEach { g -> item { Section("Gate ${g.n}", Gold) { Text("Given up: ${g.givenUp}.", color = Ink, fontSize = 16.sp, lineHeight = 23.sp)
                    Text(net.magnum.core.Ascent.SOURCE, color = Dim, fontSize = 12.sp)
                    Text("${g.planet}: ${g.planetBy}.", Modifier.padding(top = 6.dp), color = if (g.n == 7) Gold else Soft, fontSize = 13.sp, lineHeight = 19.sp)
                    GateJournal(g.n, g.givenUp, g.planet)
                    d.godsOf(g.planet).take(3).forEach { god -> Text("• ${god.name}", Modifier.clickable(onClickLabel = "Open this god") { d.being(god.name, god.book)?.let { being = it.id } }.padding(vertical = 3.dp), color = Ink, fontSize = 14.sp) } } } }
                item { Section("Beyond the seven", Gold) { net.magnum.core.Ascent.AFTER.forEach { Text(it, Modifier.padding(bottom = 4.dp), color = Ink, fontSize = 15.sp, lineHeight = 22.sp) }; Text(net.magnum.core.Ascent.CAUTION, color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
                item { Section("A different ladder: the Mithraic grades", Gold) { net.magnum.core.Ascent.MITHRAIC.forEachIndexed { i, (grade, planet) -> Text("${i + 1}. $grade: $planet", color = Ink, fontSize = 15.sp, lineHeight = 22.sp) }
                    Text(net.magnum.core.Ascent.MITHRAIC_SOURCE + ". Seven grades of initiation in another cult, each under a planet; their order of planets is not the Hermetic one, and the two are not the same ladder.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
                item { Section("Other ancient lists, which do not agree", Gold) { net.magnum.core.Ascent.OTHER.forEach { (src, rows) -> Text(src, Modifier.padding(top = 6.dp), color = Gold, fontSize = 13.sp); Text(rows.joinToString("; ") { it.first + ": " + it.second }, color = Ink, fontSize = 14.sp, lineHeight = 20.sp) }
                    Text("As reported by " + net.magnum.core.Ascent.LEWIS + ". Each list is its own; none is laid over another.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp) } } }
            else -> { item { Text("The planets your chart puts first, by rules of the whole-sign Hellenistic method you use, in this order: the light of the sect, the lord of the Ascendant, planets in the four angular places, the lord of this year. The order is this app's, not a book's. Under each planet are the gods each tradition names for it and their stories.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
                if (leads == null) item { Text(if (Natal.isSet) "Working out your chart…" else "No birth profile is set yet: enter it in Settings, Your birth data.", Modifier.padding(16.dp), color = Soft, fontSize = 14.sp) }
                else { leads!!.forEach { l -> item { Section(l.planet, Gold) { l.reasons.forEach { Text("• ${it.rule} (${it.page})", color = Ink, fontSize = 14.sp, lineHeight = 20.sp) } } }
                        d.godsOf(l.planet).forEach { g -> item { GodCard(d, g, 0, { story = it }, { being = it }, ring = true) } } }
                    item { ChartReading(d, leads!!) }
                    item { Text("With seven planets and hundreds of stories, some story will always seem to fit. That is why each match shows its rule, and why you can mark whether a god rings true: over months the tally shows which rules hold for you and which do not. These are a tradition's symbols offered for reflection, not findings about you.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } } }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun GodCard(d: Myths.Data, g: Myths.God, pick: Int, openStory: (String) -> Unit, openBeing: (String) -> Unit, ring: Boolean = false) {
    val ctx = LocalContext.current; val b = d.being(g.name, g.book) ?: return; val st = remember(g) { d.storiesOf(g.name, g.book) }
    Section(g.name, Gold) { Text(g.why.replaceFirstChar { it.uppercase() } + ".", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
        if (b.domain.isNotBlank()) Text(b.domain, Modifier.padding(top = 4.dp), color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
        if (st.isNotEmpty()) { val s = st[pick % st.size]; Text(s.title, Modifier.padding(top = 8.dp), color = Gold, fontSize = 16.sp); Text(s.telling, color = Ink, fontSize = 14.sp, lineHeight = 21.sp)
            Text("Restated from ${d.source(s)}.", color = Dim, fontSize = 12.sp)
            Row { TextButton({ openStory(s.id) }) { Text("Open the story") }; TextButton({ openBeing(b.id) }) { Text(if (st.size > 1) "All ${st.size} stories of ${g.name}" else "About ${g.name}") } } }
        else TextButton({ openBeing(b.id) }) { Text("About ${g.name}") }
        if (ring) { val t = remember(g.name, MythRing.changed.intValue) { MythRing.tally(ctx, g.name) }
            Row(Modifier.horizontalScroll(rememberScrollState())) { listOf("yes" to "Rings true", "unsure" to "Unsure", "no" to "Does not").forEach { (k, label) -> AssistChip({ MythRing.mark(ctx, g.name, k) }, { Text(label) }, Modifier.padding(end = 6.dp)) } }
            if (t.first + t.second + t.third > 0) Text("Your marks so far: rings true ${t.first}, unsure ${t.second}, does not ${t.third}.", color = Dim, fontSize = 12.sp) } }
}

@Composable
private fun StoryPage(d: Myths.Data, s: Myths.Story, openBeing: (String) -> Unit, back: () -> Unit) {
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar(s.title, d.source(s), Gold, back) }
        if (s.conjectures.isNotEmpty()) item { ConjectureBadge(s.conjectures) }
        item { val clip = androidx.compose.ui.platform.LocalClipboardManager.current; var copied by remember(s.id) { mutableStateOf(false) }
            Section("The story", Gold) { Text(s.telling, color = Ink, fontSize = 16.sp, lineHeight = 24.sp); Text("Restated from the book in the app's words; the pages are given above.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp)
                if (s.book in MODERN_RETELLING) Text("Modern author: this book's stories are its author's own retellings, and its offerings and visions are the author's suggestions, not old lore.", Modifier.padding(top = 4.dp), color = Gold, fontSize = 12.sp, lineHeight = 17.sp)
                OutlinedButton({ clip.setText(androidx.compose.ui.text.AnnotatedString(net.magnum.core.PicturePrompt.story(s.title, s.telling))); copied = true }, Modifier.padding(top = 8.dp)) { Text(if (copied) "Prompt copied" else "Copy a picture prompt for this story") } } }
        if (s.variants.isNotEmpty()) item { Section("Told otherwise", Gold) { s.variants.forEach { Text("• $it", color = Ink, fontSize = 14.sp, lineHeight = 20.sp) } } }
        if (s.figures.isNotEmpty()) item { Section("Who is in it", Gold) { s.figures.forEach { f -> val b = d.being(f, s.book)
            Text(f, Modifier.fillMaxWidth().clickable(enabled = b != null, onClickLabel = "Open $f") { b?.let { openBeing(it.id) } }.padding(vertical = 5.dp), color = if (b != null) Gold else Soft, fontSize = 15.sp) } } }
        if (s.places.isNotEmpty()) item { Section("Places, rites and things tied to it", Gold) { s.places.forEach { (t, p) -> Text("• $t" + (if (p.isNotBlank()) " (p. $p)" else ""), color = Ink, fontSize = 14.sp, lineHeight = 20.sp) } } }
        if (s.motifs.isNotEmpty()) item { Section("What recurs in it", Gold) { Text(s.motifs.joinToString(" · "), color = Soft, fontSize = 14.sp, lineHeight = 20.sp)
            val kin = remember(s.id) { d.stories.filter { o -> o.id != s.id && o.motifs.any { it in s.motifs } }.take(6) }
            if (kin.isNotEmpty()) Text("Other stories with one of these: " + kin.joinToString("; ") { it.title + " (" + (d.books.firstOrNull { b -> b.id == it.book }?.title?.take(18) ?: it.book) + ")" } + ". A shared motif is a likeness the app notes; it does not say one story comes from the other.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun BeingPage(d: Myths.Data, b: Myths.Being, openStory: (String) -> Unit, back: () -> Unit) {
    val st = remember(b.id) { d.storiesOf(b.name, b.book) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar(b.name, d.source(b), Gold, back) }
        if (b.headword) item { Text(if (b.kind.isBlank()) "An encyclopedia headword: it may be a being, but also a place, a book, an object or an idea." else "An encyclopedia entry for a ${b.kind}, not a being.", Modifier.padding(16.dp, 4.dp), color = Dim, fontSize = 12.sp) }
        else if (b.kind.isNotBlank()) item { Text(b.kind.replaceFirstChar { it.uppercase() }, Modifier.padding(16.dp, 4.dp), color = Dim, fontSize = 12.sp) }
        if (b.conjectures.isNotEmpty()) item { ConjectureBadge(b.conjectures) }
        item { Section("Who this is", Gold) { if (b.others.isNotEmpty()) Text("Also called: " + b.others.joinToString(", "), color = Soft, fontSize = 14.sp)
            if (b.domain.isNotBlank()) Text(b.domain, color = Ink, fontSize = 15.sp, lineHeight = 22.sp); if (b.kin.isNotBlank()) Text("Kin: ${b.kin}", Modifier.padding(top = 4.dp), color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
            if (b.symbols.isNotBlank()) Text("Signs and animals: ${b.symbols}", Modifier.padding(top = 4.dp), color = Ink, fontSize = 14.sp, lineHeight = 20.sp) } }
        if (b.appearance.isNotBlank()) item { Section("How the book describes the figure", Gold) { Text(b.appearance, color = Ink, fontSize = 14.sp, lineHeight = 21.sp) } }
        if (st.isNotEmpty()) item { Section("Stories", Gold) { st.forEach { s -> Text(s.title, Modifier.fillMaxWidth().clickable(onClickLabel = "Open the story") { openStory(s.id) }.padding(vertical = 6.dp), color = Gold, fontSize = 15.sp) } } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}


/** Claude writes the chart's gods as one reading, from the rules and stories on this screen and nothing else (owner, 24 Dec 2026: Claude option 2). */
@Composable
private fun ChartReading(d: Myths.Data, leads: List<Myths.Lead>) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); var busy by remember { mutableStateOf(false) }; var answer by rememberSaveable { mutableStateOf("") }
    val has = remember { Assistant.key(ctx, Assistant.Engine.CLAUDE).isNotBlank() }
    Section("Read as one", Gold) {
        Text(if (has) "Claude can write what is on this screen as one reading. It is sent the rules and story titles shown here, not your birth data." else "Add your Claude key in Settings to have this written as one reading.", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
        if (has) OutlinedButton({ busy = true; scope.launch { answer = runCatching { Assistant.ask(ctx, Assistant.Engine.CLAUDE, chartPrompt(d, leads), longest = 1400, system = CHART_SYSTEM) }.getOrElse { "Could not get an answer: " + (it.message ?: it.javaClass.simpleName) }; busy = false } }, Modifier.padding(top = 6.dp), enabled = !busy) { Text(if (busy) "Writing…" else if (answer.isBlank()) "Write the reading" else "Write it again") }
        if (answer.isNotBlank()) Text(answer, Modifier.padding(top = 8.dp), color = Ink, fontSize = 15.sp, lineHeight = 23.sp)
        if (has) { val sp = remember(answer) { Assistant.spent(ctx) }; val u = remember(answer) { Assistant.usage(ctx) }
            Text("Claude this month through the app: about $" + "%.2f".format(sp.first) + " by list prices, ${u.third} calls. Your Console's Cost page is the true figure.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp) }
    }
}
internal const val CHART_SYSTEM = "You write for one practitioner's private study app. Use ONLY the planets, rules, gods and story titles given. Do not add placements, aspects, stories or meanings that are not given. " +
    "For each planet, say by which rule the chart puts it forward (name the rule), then what its gods and their listed stories suggest as themes to reflect on. Keep each tradition's gods apart; never say two gods are the same god. " +
    "Write plainly, in the second person, about 350 words. End with one sentence that these are a tradition's symbols offered for reflection, to be tested against experience, not findings about the person."
internal fun chartPrompt(d: Myths.Data, leads: List<Myths.Lead>): String = leads.joinToString("\n\n") { l ->
    "PLANET: ${l.planet}\nRULES: " + l.reasons.joinToString("; ") { it.rule + " (" + it.page + ")" } + "\n" + d.godsOf(l.planet).joinToString("\n") { g ->
        "GOD: ${g.name} (${d.books.firstOrNull { it.id == g.book }?.title ?: g.book}). Why linked: ${g.why}. Domain: ${d.being(g.name, g.book)?.domain.orEmpty()}. Stories: " + d.storiesOf(g.name, g.book).take(6).joinToString("; ") { it.title } } }

/** Books whose stories are the author's own retellings and whose offerings and visions are the author's suggestions (owner, 24 Dec 2026: label them). */
internal val MODERN_RETELLING = setOf("M24MYT-033", "M24MYT-131", "ARCHIVE-BOOK-M24MYT-033", "ARCHIVE-BOOK-M24MYT-131")

/** What the author himself marks as his own conjecture on these pages (owner, 24 Dec 2026: "Yes the badge"). */
@Composable
private fun ConjectureBadge(list: List<String>) { Section("The author's own conjecture", Gold) {
    Text("On these pages the author says in his own words that this is his guess, not something attested:", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
    list.forEach { Text("• $it", Modifier.padding(top = 4.dp), color = Ink, fontSize = 14.sp, lineHeight = 20.sp) } } }


/** A dated note at one gate of the ascent, kept in the journal (Ledger) under the kind "Ascent". The practice of journalling the gates is the owner's own; the books give only the list. */
@Composable
private fun GateJournal(n: Int, givenUp: String, planet: String) {
    val ctx = androidx.compose.ui.platform.LocalContext.current; var open by remember { mutableStateOf(false) }; var note by remember { mutableStateOf("") }
    val sp = remember { ctx.getSharedPreferences("ascent_journal", android.content.Context.MODE_PRIVATE) }; var count by remember { mutableIntStateOf(sp.getInt("gate_$n", 0)) }; var last by remember { mutableStateOf(sp.getString("gate_${n}_last", "") ?: "") }
    if (count > 0) Text("Your notes at this gate: $count, the last on $last", Modifier.padding(top = 6.dp), color = Gold, fontSize = 13.sp)
    if (!open) OutlinedButton({ open = true }, Modifier.padding(top = 4.dp)) { Text("Write at gate $n") }
    else { OutlinedTextField(note, { note = it }, Modifier.fillMaxWidth().padding(top = 6.dp), label = { Text("What of this did you meet today, and what did you set down?") }, minLines = 3)
        Row { Button({ if (note.isNotBlank()) { val at = java.time.LocalDateTime.now().toString().take(16); net.magnum.core.UserDb(ctx).add(net.magnum.core.LedgerEntry(0, at, "Ascent", "Gate $n: $planet", "To give up: $givenUp", "", note.trim(), ""))
                count += 1; last = at.take(10); sp.edit().putInt("gate_$n", count).putString("gate_${n}_last", last).apply(); note = ""; open = false } }, Modifier.padding(top = 4.dp)) { Text("Keep in my journal") }
            TextButton({ open = false }) { Text("Close") } } }
}
