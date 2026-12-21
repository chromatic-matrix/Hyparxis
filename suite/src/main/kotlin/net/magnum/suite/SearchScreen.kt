package net.magnum.suite

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb
import net.magnum.core.SearchHit
import net.magnum.ui.*

object SearchState { val query = mutableStateOf(""); val ask = mutableStateOf(false); fun reset() { query.value = ""; ask.value = false } }
object ArchiveState { val room = mutableStateOf<String?>(null); fun reset() { room.value = null } }

/** The rooms of the Archive shown when the search box is empty: books, study, journals, settings. */
val ARCHIVE_ROOMS = listOf(
    Tool("tables", "Tables of the books", "Every extracted table, book by book; compare one row across all sources", 4, "▦"),
    Tool("pd", "Library of texts", "Full public-domain texts, read page by page", 6, "📜"),
    Tool("mylib", "My library", "Your own books and files, with bookmarks", 8, "✦"),
    Tool("glossary", "Occult Glossary", "Purucker's terms, Sanskrit to Greek: definitions, see-also links, pages", 7, "ॐ"),
    Tool("occsci", "Occult Sciences", "The arts of divination: astrology to palmistry, cards, dreams and tarot, with the book's calculation rules", 9, "☊"),
    Tool("goetia", "Goetia concordance", "The 72 spirits: what every book says of each, side by side", 9, "♄"),
    Tool("sumerian", "Sumerian lexicon", "Halloran's word-hoard: gods, temples, stars, numbers and months, Sumerian or English", 7, "✳"),
    Tool("esoterica", "Dictionary of Esotericism", "Hanegraaff's 356 articles: people, currents and ideas, with authors and pages", 9, "☿"),
    Tool("ledger", "The Library's Ledger", "How much of the mining plan is done, book by book", 12, "✦"),
    Tool("concord", "Concordance", "Every name and word across the texts", 5, "≡"),
    Tool("variants", "Variants", "Where the sources disagree, side by side", 4, "⇄"),
    Tool("study", "Study", "Flashcards and spaced review", 7, "✎"),
    Tool("journal", "Practice journal", "Sessions, streaks and follow-ups", 9, "☽"),
    Tool("divjournal", "Divination journal", "Readings, and how they turned out", 3, "◈"),
    Tool("import", "Data from the old pages", "Habits, palaces and the results ledger, moved copy-first", 5, "⇪"),
    Tool("settings", "Settings", "Place, birth data, themes, art, notifications", 12, "⚙"),
)

/** One search box over rites, names, figures, full texts, books and mined notes. */
@Composable
fun SearchScreen(refresh: () -> Unit = {}) {
    val ctx = LocalContext.current
    var askMode by SearchState.ask
    if (askMode) { AskScreen { askMode = false }; return }
    var room by ArchiveState.room
    room?.let { r -> val back = { room = null }; androidx.activity.compose.BackHandler { room = null }
        val core = remember { CoreDb.get(ctx) }
        when (r) {
            "tables" -> BookTablesScreen(core, Gold, back); "pd" -> PdLibraryScreen(core, back); "mylib" -> MyLibraryScreen(core, back); "concord" -> ConcordanceScreen(core, back); "glossary" -> GlossaryScreen(Gold, back); "esoterica" -> EsotericaDictionaryScreen(onBack = back); "ledger" -> MiningProgressScreen(Gold, back); "occsci" -> OccultSciencesScreen(onBack = back); "sumerian" -> SumerianLexiconScreen(onBack = back); "goetia" -> GoetiaConcordanceScreen(onBack = back)
            "variants" -> VariantsScreen(Gold, back); "study" -> StudyScreen(core, Gold, back); "journal" -> PracticeLogScreen(Gold, onBack = back)
            "divjournal" -> DivinationJournalScreen(Gold, back); "settings" -> SettingsScreen(true, back) { refresh() }; "import" -> WebImportScreen(Gold, back)
            else -> room = null
        }
        return
    }
    var q by SearchState.query
    var meaning by remember { mutableStateOf<List<net.magnum.core.Meaning.Hit>>(emptyList()) }
    var openFig by remember { mutableStateOf<Figure?>(null) }
    val voice = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult()) { r ->
        r.data?.getStringArrayListExtra(android.speech.RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()?.let { q = it } }
    var hits by remember { mutableStateOf<List<SearchHit>>(emptyList()) }
    var figs by remember { mutableStateOf<List<Figure>>(emptyList()) }
    var busy by rememberSaveable { mutableStateOf(false) }
    var gloss by remember { mutableStateOf<List<GlossEntry>>(emptyList()) }
    var rows by remember { mutableStateOf<List<Pair<CoreDb.BookTable, List<String>>>>(emptyList()) }
    LaunchedEffect(q) {
        if (q.trim().length < 2) { hits = emptyList(); figs = emptyList(); meaning = emptyList(); gloss = emptyList(); rows = emptyList(); return@LaunchedEffect }
        delay(250); busy = true
        val t = q.trim()
        hits = withContext(Dispatchers.IO) { CoreDb.get(ctx).searchAll(t) }
        // Built on the IO thread, but assigned here on the main thread: a state the LazyColumn's items() read must not change from another
        // thread between composition and measure (that left the lazy list's item count out of step: IndexOutOfBounds in IntervalList).
        val found = withContext(Dispatchers.IO) { runCatching { val core = CoreDb.get(ctx)
            val g = core.bookTables(GLOSSARY_ID).firstOrNull { it.title.contains("Glossary", true) }?.let { glossEntries(it) }
                ?.filter { it.term.contains(t, true) || it.definition.contains(t, true) }?.sortedBy { if (it.term.startsWith(t, true)) 0 else if (it.term.contains(t, true)) 1 else 2 }?.take(12) ?: emptyList()
            g to core.bookRowSearch(t, 12, setOf(GLOSSARY_ID)) }.getOrNull() }
        gloss = found?.first ?: emptyList(); rows = found?.second ?: emptyList()
        meaning = withContext(Dispatchers.Default) { runCatching { net.magnum.core.Meaning.get(ctx).search(t, 20) }.getOrDefault(emptyList()) }
        figs = FigureAtlas.all(ctx).filter { f -> f.caption.contains(t, true) || f.entities.any { it.contains(t, true) } || f.text.contains(t, true) }.take(24)
        busy = false
    }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), state = net.magnum.ui.rememberKeptListState()) {
        item { HallHero("Archive", "Search every rite, name, figure, text and note. Ask your books. Keep your journals.", 8) }
        item { androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 12.dp)) {
            androidx.compose.material3.FilterChip(true, {}, { Text("Search") }, Modifier.padding(end = 6.dp))
            androidx.compose.material3.FilterChip(false, { askMode = true }, { Text("Ask your books") }) } }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true, label = { Text("Search everything (any spelling: Hebrew, Greek, Latin)") },
            trailingIcon = { androidx.compose.foundation.layout.Row { net.magnum.ui.ClearButton(q) { q = "" }; androidx.compose.material3.TextButton({ runCatching { voice.launch(android.content.Intent(android.speech.RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(android.speech.RecognizerIntent.EXTRA_LANGUAGE_MODEL, android.speech.RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(android.speech.RecognizerIntent.EXTRA_PREFER_OFFLINE, true).putExtra(android.speech.RecognizerIntent.EXTRA_PROMPT, "Search your books")) } }) { Text("🎙︎") } } }) }
        item { net.magnum.ui.RememberSearch("archive", q); net.magnum.ui.SearchHistoryChips("archive", q.isEmpty()) { q = it } }
        if (q.isEmpty()) item { androidx.compose.foundation.layout.Row(Modifier.padding(horizontal = 8.dp)) {
            androidx.compose.material3.TextButton({ net.magnum.ui.RecentsState.open.value = true }) { Text("Recently opened") }
            androidx.compose.material3.TextButton({ net.magnum.ui.FavState.open.value = true }) { Text("Favourites") } } }
        if (!busy && q.trim().length >= 2 && hits.isEmpty() && figs.isEmpty() && gloss.isEmpty() && rows.isEmpty() && meaning.isEmpty())
            item { net.magnum.ui.EmptyLine("Nothing found for \"${q.trim()}\". Try a shorter word, another spelling, or \"Ask your books\".") }
        if (busy) item { Text("Searching…", Modifier.padding(horizontal = 16.dp), color = Dim) }
        if (figs.isNotEmpty()) item { Section("Figures (${figs.size})", Gold) { FigureStrip(figs, Gold) } }
        hits.groupBy { it.kind }.forEach { (kind, list) ->
            item { Text(when (kind) { "Rite" -> "Rites"; "Name" -> "Names"; "Text" -> "Full texts"; "Book" -> "Books that mention it"; else -> "Notes from the books" } + " (${list.size})",
                Modifier.padding(16.dp, 14.dp, 16.dp, 4.dp), color = Gold, fontSize = 15.sp) }
            items(list) { h -> ResultRow(h.title, readableDetail(h.detail), kind, h.ref.isNotBlank()) { SuiteNav.library(h.ref) } }
        }
        if (gloss.isNotEmpty()) {
            item { Text("In the Occult Glossary (${gloss.size})", Modifier.padding(16.dp, 14.dp, 16.dp, 4.dp), color = Gold, fontSize = 15.sp) }
            items(gloss) { g -> ResultRow(g.term + if (g.language.isNotBlank()) " · ${g.language}" else "", g.definition.take(140) + " · Purucker p. ${g.page}", "Gloss", true) {
                GlossaryState.query.value = g.term; ArchiveState.room.value = "glossary" } }
        }
        if (rows.isNotEmpty()) {
            item { Text("In the books' tables (${rows.size})", Modifier.padding(16.dp, 14.dp, 16.dp, 4.dp), color = Gold, fontSize = 15.sp) }
            items(rows) { (t, r) -> ResultRow(r.firstOrNull()?.take(80) ?: t.title, r.drop(1).filter { it.isNotBlank() }.joinToString(" · ").take(130) + " — " + t.title.take(60) + " · " + t.book.substringBefore(':').take(40),
                "Table", true) { BookTablesNav.mode.value = 2; BookTablesNav.search.value = q.trim(); ArchiveState.room.value = "tables" } }
        }
        if (meaning.isNotEmpty()) {
            item { Text("Close in meaning (${meaning.size})", Modifier.padding(16.dp, 14.dp, 16.dp, 4.dp), color = Gold, fontSize = 15.sp) }
            items(meaning) { h -> ResultRow(h.doc.title, "${h.doc.detail} · match ${(h.score * 100).toInt()}% by meaning", h.doc.kind, true) {
                    when { h.doc.ref.startsWith("figure:") -> openFig = FigureAtlas.all(ctx).firstOrNull { it.fid == h.doc.ref.removePrefix("figure:") }
                           h.doc.ref.startsWith("pd:") -> SuiteNav.library("arcana://library"); else -> SuiteNav.library(h.doc.ref) } } }
        }
        if (q.trim().length < 2) {
            item { Text("Rooms of the Archive", color = Gold, fontSize = 14.sp, fontFamily = TitleFont, modifier = Modifier.padding(16.dp, 10.dp, 16.dp, 2.dp)) }
            ARCHIVE_ROOMS.chunked(2).forEach { row -> item { androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(horizontal = 7.dp)) {
                row.forEach { t -> EmblemTile(t.title, t.line, t.n, t.mark, Modifier.weight(1f)) { room = t.id } } } } }
            item { AppIconChooser() }
        }
        if (q.trim().length >= 2 && !busy && hits.isEmpty() && figs.isEmpty() && meaning.isEmpty() && gloss.isEmpty() && rows.isEmpty()) item { Column { EmptyEmblem(); Text("Nothing found for \"${q.trim()}\".", Modifier.padding(16.dp), color = Dim) } }
        item { Spacer(Modifier.height(24.dp)) }
    }
    openFig?.let { FigureViewer(it, Gold) { openFig = null } }
}

/** One search result: a small engraved badge naming its kind, the title, and the line that says where it comes from. */
@Composable
fun ResultRow(title: String, detail: String, kind: String, enabled: Boolean, onClick: () -> Unit) {
    val badge = when (kind) { "Rite" -> "RITE"; "Name" -> "NAME"; "Text" -> "TEXT"; "Book" -> "BOOK"; else -> kind.uppercase().take(6) }
    androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().clickable(enabled = enabled, onClick = onClick).padding(horizontal = 14.dp, vertical = 7.dp),
        verticalAlignment = androidx.compose.ui.Alignment.Top) {
        Text(badge, color = Gold, fontSize = 12.sp, letterSpacing = 1.sp, fontFamily = TitleFont,
            modifier = Modifier.padding(top = 3.dp).width(52.dp).border(1.dp, Gold.copy(alpha = 0.5f), androidx.compose.foundation.shape.RoundedCornerShape(4.dp)).padding(vertical = 2.dp),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(title, fontSize = 15.sp, color = Ink); if (detail.isNotBlank()) Text(detail, fontSize = 12.sp, color = Soft, maxLines = 3) }
    }
}

/** The launcher icon choice (moved here from Today). */
@Composable
fun AppIconChooser() {
    val ctx = LocalContext.current
    Folio("App icon", Gold, key = "appicon", summary = "Choose the launcher icon") {
        var cur by remember { mutableStateOf(SuiteIcons.current(ctx)) }
        @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class) androidx.compose.foundation.layout.FlowRow { SuiteIcons.ALL.forEach { (label, alias) -> androidx.compose.material3.FilterChip(cur == alias, { SuiteIcons.choose(ctx, alias); cur = alias }, { Text(label) }, Modifier.padding(end = 6.dp)) } }
        Text("The launcher may take a moment to show the new icon.", fontSize = 12.sp, color = Dim)
    }
}

/** Mined notes sometimes carry a record's raw JSON object; show its values as a sentence instead of braces and keys. */
fun readableDetail(d: String): String {
    val i = d.indexOf('{'); if (i < 0) return d
    val body = d.substring(i)
    val vals = Regex("\"(\\w+)\"\\s*:\\s*\"((?:[^\"\\\\]|\\\\.)*)\"").findAll(body).filter { it.groupValues[1] !in setOf("key", "id") }.map { it.groupValues[2] }.toList()
    return if (vals.isEmpty()) d else (d.substring(0, i).trim().trimEnd('…', '.', ' ') + " " + vals.joinToString(" · ")).trim()
}
