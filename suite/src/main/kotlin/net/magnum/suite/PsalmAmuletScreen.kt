package net.magnum.suite

import net.magnum.ui.FilterChip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb
import net.magnum.core.HebrewCiphers
import net.magnum.core.PsalmAmulet
import net.magnum.core.PsalmFinder
import net.magnum.core.RiteFlags
import net.magnum.ui.*

private val PA_TABS = listOf("Finder", "Psalm", "Names and ciphers", "Counter", "About")

private data class PaData(val book: PsalmAmulet.Book?, val app: List<PsalmFinder.Use>)

/** Shared state of the tool, so the finder can open a psalm or the counter. */
private object PaState { val tab = mutableIntStateOf(0); val psalm = mutableIntStateOf(42); val count = mutableIntStateOf(7) }

@Composable
fun PsalmAmuletScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val data by produceState<PaData?>(null) { value = withContext(Dispatchers.IO) {
        PaData(PsalmAmulet.load(ctx), runCatching { CoreDb.get(ctx).psalmUses() }.getOrDefault(emptyList())) } }
    var tab by PaState.tab
    var showFlagged by rememberSaveable { mutableStateOf(RiteFlags.showFlagged(ctx)) }
    val setFlagged: (Boolean) -> Unit = { showFlagged = it; RiteFlags.setShowFlagged(ctx, it) }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("Psalm amulets", "Swart, Book of Magical Psalms Part 2 (Psalms 42-89): uses, Names, ciphers and counted recitation", Gold, back)
        val d = data
        if (d == null) { BtEmpty("Opening…"); return@Column }
        val b = d.book
        if (b == null) { BtEmpty("psalm_amulet.json is not in this build (tools/gen_psalm_amulet.py makes it from the mined record). The app's own psalm uses are in Grimoire, Psalms."); return@Column }
        ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = Color.Transparent) { PA_TABS.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } }
        when (tab) {
            0 -> PaFinder(b, d.app, showFlagged, setFlagged)
            1 -> PaPsalm(b, d.app, showFlagged, setFlagged)
            2 -> PaNames(b)
            3 -> PaCounter(b)
            else -> PaAbout(b)
        }
    }
}

private fun paOpenPsalm(n: Int) { PaState.psalm.intValue = n; PaState.tab.intValue = 1 }

@Composable
private fun PaUseCard(b: PsalmAmulet.Book, u: PsalmAmulet.Use) {
    Section(u.name) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${b.short} · p. ${u.page}", color = Gold, fontSize = 12.sp, modifier = Modifier.weight(1f, fill = false))
            if (u.flagged) BtTag(RiteFlags.BADGE)
        }
        if (u.flagged) { BtNote(RiteFlags.WARNING); BtNote("Why flagged: ${u.flag}.", Dim) }
        Text("Restated from the book with its page; names and words of power as the book transliterates them. Traditional use as the book records it; the app makes no claim about results.", color = Dim, fontSize = 11.sp)
        if (u.preparation.isNotBlank()) BtField("Preparation", u.preparation)
        if (u.materials.isNotBlank()) BtField("Materials", u.materials)
        if (u.timing.isNotBlank() && u.timing != "none stated") BtField("When", u.timing)
        u.steps.forEachIndexed { i, s -> SelectionContainer { Text("${i + 1}. $s", color = Ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 3.dp)) } }
        u.words.forEach { SelectionContainer { Text(it, color = Soft, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp)) } }
        u.cautions.forEach { BtNote(it) }
        if (u.withheld.isNotBlank()) BtNote("Left out by the record: ${u.withheld}", Dim)
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            u.psalms.forEach { p -> TextButton({ paOpenPsalm(p) }) { Text("Psalm $p") } }
            if (!u.flagged) u.counts.forEach { c -> TextButton({ PaState.psalm.intValue = u.psalms.firstOrNull() ?: PaState.psalm.intValue; PaState.count.intValue = c; PaState.tab.intValue = 3 }) { Text("Count ×$c") } }
        }
    }
}

@Composable
private fun PaAppUseCard(u: PsalmFinder.Use) {
    Section("Psalm ${u.psalm}${if (u.verses.isNotBlank()) ":" + u.verses else ""} · ${u.need}") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(u.sourceLine, color = Gold, fontSize = 12.sp, modifier = Modifier.weight(1f, fill = false))
            if (u.flagged) BtTag(RiteFlags.BADGE)
        }
        Text("From the app's psalm uses (Grimoire, Psalms), another book or another reading of Swart; kept apart.", color = Dim, fontSize = 11.sp)
        if (u.flagged) BtNote(RiteFlags.WARNING)
        u.steps.forEachIndexed { i, s -> Text("${i + 1}. $s", color = Ink, fontSize = 13.sp) }
        if (u.withheldNote.isNotBlank()) BtNote(u.withheldNote, Dim)
    }
}

@Composable
private fun PaFinder(b: PsalmAmulet.Book, app: List<PsalmFinder.Use>, showFlagged: Boolean, setFlagged: (Boolean) -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    var appToo by rememberSaveable { mutableStateOf(true) }
    val uses = remember(q, showFlagged) { PsalmAmulet.visible(b.uses, showFlagged).filter { PsalmAmulet.matches(it, q) } }
    val idx = remember(q, showFlagged) { b.index.filter { (showFlagged || !it.flagged) && PsalmAmulet.matches(it, q) } }
    val other = remember(q, showFlagged, appToo) { if (!appToo || q.isBlank()) emptyList() else PsalmFinder.visible(app, showFlagged).filter { PsalmAmulet.matches(it, q) }.take(60) }
    val hidden = remember { b.uses.count { it.flagged } + b.index.count { it.flagged } + app.count { it.flagged } }
    LazyColumn(Modifier.fillMaxSize()) {
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true, label = { Text("A need (\"childbirth\", \"travel\") or a psalm number") }) }
        item { Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Include the app's other psalm uses (all books, labelled)", Modifier.weight(1f), color = Soft, fontSize = 13.sp)
            Switch(appToo, { appToo = it }, Modifier.semantics { contentDescription = "Include the app's other psalm uses" }) } }
        item { BtFlaggedSwitch(showFlagged, hidden, setFlagged) }
        if (idx.isNotEmpty()) item { Section("Swart's Index of Magical Applications (Part 2 psalms)") {
            idx.take(80).forEach { e -> Row(Modifier.fillMaxWidth().clickable(enabled = e.psalms.isNotEmpty()) { paOpenPsalm(e.psalms.first()) }.padding(vertical = 3.dp)) {
                Column(Modifier.weight(1f)) { Text(e.need, color = Ink, fontSize = 13.sp); Text("${e.category} · Psalms ${e.refs} · p. ${e.page}", color = Dim, fontSize = 11.sp) }
                if (e.flagged) BtTag(RiteFlags.BADGE) } }
            if (idx.size > 80) Text("${idx.size - 80} more: type more words to narrow.", color = Dim, fontSize = 12.sp)
            Text("Index entries were parsed from the book's index; a few verse numbers may be off (the record's note).", color = Dim, fontSize = 11.sp)
        } }
        item { Text("${uses.size} uses in Swart Part 2" + if (appToo && q.isNotBlank()) " · ${other.size} from the app's psalm uses" else "", Modifier.padding(16.dp, 6.dp), color = Dim, fontSize = 12.sp) }
        items(uses, key = { it.id }) { PaUseCard(b, it) }
        if (other.isNotEmpty()) items(other, key = { "app:" + it.id }) { PaAppUseCard(it) }
    }
}

@Composable
private fun PaPsalm(b: PsalmAmulet.Book, app: List<PsalmFinder.Use>, showFlagged: Boolean, setFlagged: (Boolean) -> Unit) {
    val ctx = LocalContext.current
    var n by PaState.psalm
    var showText by rememberSaveable { mutableStateOf(false) }
    val mine = remember(n, showFlagged) { PsalmAmulet.visible(b.uses.filter { n in it.psalms }, showFlagged) }
    val others = remember(n, showFlagged) { PsalmFinder.visible(app.filter { it.psalm == n }, showFlagged) }
    LazyColumn(Modifier.fillMaxSize()) {
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
            (42..89).forEach { p -> FilterChip(n == p, { n = p }, { Text("$p", fontSize = 12.sp) }, Modifier.padding(2.dp)) } } }
        item { BtFlaggedSwitch(showFlagged, b.uses.count { n in it.psalms && it.flagged } + app.count { it.psalm == n && it.flagged }, setFlagged) }
        item { Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Show Psalm $n in full (King James Version)", Modifier.weight(1f), color = Soft, fontSize = 13.sp); Switch(showText, { showText = it }) } }
        if (showText) item { Psalter.get(ctx, n)?.let { p -> Section("Psalm $n") { PsalmText(p, showHebrew = false)
            Text("Swart numbers verses the Hebrew way (the superscription counts); the KJV may run one or two lower.", color = Dim, fontSize = 11.sp) } } ?: BtEmpty("The Psalter is not in this build.") }
        item { Text("Swart Part 2: ${mine.size} entries · the app's other books: ${others.size}", Modifier.padding(16.dp, 6.dp), color = Dim, fontSize = 12.sp) }
        items(mine, key = { it.id }) { PaUseCard(b, it) }
        items(others, key = { "app:" + it.id }) { PaAppUseCard(it) }
    }
}

@Composable
private fun PaNames(b: PsalmAmulet.Book) {
    val ctx = LocalContext.current
    var input by rememberSaveable { mutableStateOf("") }
    var ps by rememberSaveable { mutableStateOf("42") }; var vs by rememberSaveable { mutableStateOf("2") }
    var q by rememberSaveable { mutableStateOf("") }
    val letters = HebrewCiphers.letters(input)
    LazyColumn(Modifier.fillMaxSize()) {
        item { Section("Cipher calculator") {
            Text("Type or tap Hebrew letters, or take them from a verse of the Hebrew Psalter (Westminster Leningrad Codex, public domain, in the app). Points and accents are dropped; finals count as their letters.", color = Dim, fontSize = 12.sp)
            OutlinedTextField(input, { input = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Hebrew letters") })
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                (HebrewCiphers.ALEPHBET.reversed() + "ךםןףץ").forEach { c -> TextButton({ input += c }, Modifier.semantics { contentDescription = "Add ${HebrewCiphers.name(c)}" }) { Text("$c", fontSize = 20.sp) } }
            }
            Row { TextButton({ input = input.dropLast(1) }) { Text("Delete") }; TextButton({ input = "" }) { Text("Clear") } }
            if (letters.isNotEmpty()) {
                SelectionContainer { Column {
                    HebrewCiphers.Cipher.entries.forEach { c -> Text("${c.label}: ${HebrewCiphers.apply(c, letters)}", color = Ink, fontSize = 18.sp, modifier = Modifier.padding(vertical = 2.dp)) }
                    Text("Ayak Bachar groups: " + letters.map { c -> "$c → " + HebrewCiphers.ayakBachar(c).joinToString(" ") }.joinToString(" · "), color = Soft, fontSize = 14.sp)
                    Text("Letters: " + letters.map { HebrewCiphers.name(it) }.joinToString(", ") + " · gematria ${HebrewCiphers.gematria(letters)} (finals high: ${HebrewCiphers.gematria(letters, true)})", color = Dim, fontSize = 12.sp)
                } }
            }
            Text("Achas Beta here is the three-row table (א→ח→ס→א; ת alone, kept). Atbash and Albam undo themselves; Achas Beta needs three steps, so its backwards form is given too.", color = Dim, fontSize = 11.sp)
        } }
        item { Section("Take letters from a verse") {
            Row { OutlinedTextField(ps, { ps = it.filter(Char::isDigit).take(3) }, Modifier.width(100.dp), singleLine = true, label = { Text("Psalm") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Spacer(Modifier.width(8.dp))
                OutlinedTextField(vs, { vs = it.filter(Char::isDigit).take(3) }, Modifier.width(100.dp), singleLine = true, label = { Text("Verse") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)) }
            val words = remember(ps, vs) { ps.toIntOrNull()?.let { p -> Psalter.get(ctx, p)?.he?.getOrNull((vs.toIntOrNull() ?: 0) - 1) }?.split(' ', '־')?.map { HebrewCiphers.letters(it) }?.filter { it.isNotEmpty() } }
            if (words == null) Text("No such verse in the Hebrew Psalter (Hebrew numbering: the superscription is verse 1 where there is one).", color = Dim, fontSize = 12.sp)
            else { Text("Tap a word to add its letters. Hebrew verse numbers, as Swart uses them.", color = Dim, fontSize = 11.sp)
                Row(Modifier.horizontalScroll(rememberScrollState())) { words.reversed().forEach { w -> TextButton({ input += w }) { Text(w, fontSize = 18.sp) } } } }
        } }
        item { Section("Derivations the book states (record)") {
            Text("Check them with the calculator. Where the record calls the Hebrew garbled or a cipher uncertain, no letters are supplied.", color = Dim, fontSize = 11.sp)
            b.derivations.forEach { d -> Text("${d.text} (p. ${d.page})", color = Ink, fontSize = 13.sp, modifier = Modifier.padding(vertical = 3.dp)); if (d.garbled) BtNote("Needs checking against the page image.", Dim) }
        } }
        item { Section("Amulets and squares with Hebrew") { b.objects.filter { it.hebrewRows.isNotEmpty() || it.hebrewNote.isNotBlank() }.forEach { o ->
            Text("${o.name} (p. ${o.page})", color = Gold, fontSize = 13.sp)
            o.hebrewRows.forEachIndexed { i, r -> Text(if (r.isBlank()) "Row ${i + 1}: needs checking against the page image" else "Row ${i + 1}: $r", color = if (r.isBlank()) BtWarn else Ink, fontSize = if (r.isBlank()) 12.sp else 22.sp) }
            BtNote(o.hebrewNote, Dim)
        } } }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true, label = { Text("Find a Name or construct") }) }
        val cs = b.constructs.filter { q.isBlank() || (it.name + " " + it.role).contains(q, true) }
        items(cs, key = { it.name + it.page }) { c -> Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
            SelectionContainer { Text(c.name, color = Ink, fontSize = 15.sp) }
            Text("${c.kind} · ${c.role} · p. ${c.page}", color = Soft, fontSize = 12.sp)
            Text("Hebrew: ${c.hebrew}", color = if (c.needsImage) BtWarn else Dim, fontSize = 11.sp)
        } }
    }
}

@Composable
private fun PaCounter(b: PsalmAmulet.Book) {
    val ctx = LocalContext.current
    var n by PaState.psalm; var target by PaState.count
    var done by rememberSaveable(n, target) { mutableIntStateOf(0) }
    var showText by rememberSaveable { mutableStateOf(false) }
    val presets = remember(n) { (b.uses.filter { n in it.psalms && !it.flagged }.flatMap { it.counts } + listOf(1, 3, 7)).distinct().sorted() }
    LazyColumn(Modifier.fillMaxSize()) {
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
            (42..89).forEach { p -> FilterChip(n == p, { n = p }, { Text("$p", fontSize = 12.sp) }, Modifier.padding(2.dp)) } } }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Times:", color = Gold, fontSize = 12.sp, modifier = Modifier.padding(6.dp))
            presets.forEach { c -> FilterChip(target == c, { target = c }, { Text("×$c") }, Modifier.padding(2.dp)) } } }
        item { Section("Psalm $n · $done of $target") {
            Button({ if (done < target) done++ }, Modifier.fillMaxWidth().height(96.dp).semantics { contentDescription = "Count one recitation" }) {
                Text(if (done >= target) "Done: $target" else "Recited (${done + 1})", fontSize = 22.sp) }
            Row { TextButton({ if (done > 0) done-- }) { Text("Undo") }; TextButton({ done = 0 }) { Text("Reset") } }
            Text("Counts offered are the ones Swart's uses for this psalm state, and 1, 3, 7. Flagged uses give no counter.", color = Dim, fontSize = 11.sp)
        } }
        item { Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Show the psalm (King James Version)", Modifier.weight(1f), color = Soft, fontSize = 13.sp); Switch(showText, { showText = it }) } }
        if (showText) item { Psalter.get(ctx, n)?.let { p -> Section("Psalm $n") { PsalmText(p, showHebrew = true) } } ?: BtEmpty("The Psalter is not in this build.") }
    }
}

@Composable
private fun PaAbout(b: PsalmAmulet.Book) {
    LazyColumn(Modifier.fillMaxSize()) {
        item { Section("Source") { Text("${b.author}, ${b.title} (${b.archiveId}). ${b.rights}.", color = Soft, fontSize = 13.sp)
            Text("Pages: ${b.pageNote}", color = Dim, fontSize = 12.sp); Text(b.hebrewNote, color = Dim, fontSize = 12.sp)
            Text("The app's Psalms (Grimoire) also holds Swart's three parts from an earlier compiled file; this tool reads the new full record of Part 2. Both are shown, each labelled.", color = Dim, fontSize = 12.sp) } }
        item { Section("Timing rules") { b.timingRules.forEach { (r, a, p) -> Text("· $r ($a, p. $p)", color = Soft, fontSize = 13.sp) } } }
        item { Section("Cautions") { b.safety.forEach { BtNote(it) } } }
        item { Section("Disagreements") { b.disagreements.forEach { BtNote(it, Soft) } } }
        item { Section("Open questions") { b.openQuestions.forEach { Text("· $it", color = Soft, fontSize = 13.sp) } } }
    }
}
