package net.magnum.suite

import net.magnum.ui.FilterChip
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb
import net.magnum.core.MinedLibrary
import net.magnum.core.RiteFlags
import net.magnum.ui.*

private val ML_TABS = listOf("Books", "By kind", "Disagreements", "Search", "Reviews")
private val MlWarn = Color(0xFFC62828)
private const val ML_PAGE = 200

/**
 * In your books (audit section 2, 21 Dec 2026): every correspondence, name, timing rule, table, materia entry, disagreement and source text
 * the readers recorded, each with its book and page (core/MinedLibrary.kt, table mined_item). Browse by book with counts per kind, by kind,
 * read the recorded disagreements with every side and its source, or search them all. Books are never merged: each item says whose it is.
 * Items the shared harm rule flags follow "Show flagged workings". Not wired into the Workshop here: the main session adds the tile.
 */
@Composable
fun MinedLibraryScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val core = remember { CoreDb.get(ctx) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var book by rememberSaveable { mutableStateOf<String?>(null) }
    var showFlagged by rememberSaveable { mutableStateOf(RiteFlags.showFlagged(ctx)) }
    androidx.activity.compose.BackHandler(enabled = book != null) { book = null }
    val stats by produceState<MinedLibrary.Stats?>(null) { value = withContext(Dispatchers.IO) { runCatching { MinedLibrary.stats(core) }.getOrNull() } }
    val books by produceState<List<MinedLibrary.Book>?>(null) { value = withContext(Dispatchers.IO) { runCatching { MinedLibrary.books(core) }.getOrDefault(emptyList()) } }
    val flagSwitch: @Composable () -> Unit = {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Show flagged workings (harm, binding, compelling)", Modifier.weight(1f), color = Soft, fontSize = 13.sp)
                Switch(showFlagged, { showFlagged = it; RiteFlags.setShowFlagged(ctx, it) }, Modifier.semantics { contentDescription = "Show flagged workings" })
            }
            Text(if (showFlagged) RiteFlags.WARNING else "${stats?.flagged ?: 0} flagged items are hidden. Turn the switch on to see them.",
                color = if (showFlagged) MlWarn else Dim, fontSize = 12.sp)
        }
    }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("In your books", "What every book records, each with its page: correspondences, names, rules, tables, disagreements", Gold) { if (book != null) book = null else back() }
        val st = stats; val bs = books
        val b = book
        when {
            st == null || bs == null -> Text("Opening…", Modifier.padding(16.dp), color = Dim)
            st.items == 0 -> EmptyLine("The items of the books are not in this build of the database (tools/gen_mined_items.py adds them).")
            b != null -> MlBookPage(core, bs.firstOrNull { it.archiveId == b }, b, showFlagged, flagSwitch)
            else -> {
                Text("${"%,d".format(st.items)} items from ${st.books} books · " + MinedLibrary.KINDS.filter { (st.byKind[it] ?: 0) > 0 }
                    .joinToString(" · ") { "${MinedLibrary.kindLabel(it)} ${"%,d".format(st.byKind[it] ?: 0)}" },
                    Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Soft, fontSize = 12.sp)
                ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = Color.Transparent) {
                    ML_TABS.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) }
                }
                when (tab) {
                    0 -> { val out = remember(BookReviews.changed.intValue) { BookReviews.leftOut(ctx) }; MlBooksTab(bs.filter { it.archiveId !in out }) { book = it } }
                    1 -> MlKindTab(core, st, showFlagged, flagSwitch)
                    2 -> MlDisagreementsTab(core, st)
                    3 -> MlSearchTab(core, showFlagged, flagSwitch)
                    else -> MlReviewsTab()
                }
            }
        }
    }
}

@Composable
private fun MlBooksTab(books: List<MinedLibrary.Book>, open: (String) -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    val shown = remember(books, q) { val t = q.trim(); if (t.isEmpty()) books else books.filter { it.work.contains(t, true) || it.archiveId.contains(t, true) } }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "q") { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true, label = { Text("Find a book") }, trailingIcon = { ClearButton(q) { q = "" } }) }
        item(key = "n") { Text("${shown.size} books, the fullest first", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp) }
        items(shown, key = { it.archiveId }) { b ->
            Column(Modifier.fillMaxWidth().clickable { open(b.archiveId) }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(b.work.ifBlank { b.archiveId }, color = Ink, fontSize = 15.sp, maxLines = 2)
                Text("${"%,d".format(b.total)} items · " + MinedLibrary.KINDS.filter { (b.counts[it] ?: 0) > 0 }.joinToString(" · ") { "${MinedLibrary.kindLabel(it)} ${b.counts[it]}" },
                    color = Dim, fontSize = 12.sp, maxLines = 3)
            }
        }
        item(key = "end") { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun MlBookPage(core: CoreDb, b: MinedLibrary.Book?, aid: String, showFlagged: Boolean, flagSwitch: @Composable () -> Unit) {
    var kind by rememberSaveable(aid) { mutableStateOf(b?.counts?.maxByOrNull { it.value }?.key) }
    var limit by remember(aid, kind, showFlagged) { mutableIntStateOf(ML_PAGE) }
    val list by produceState<List<MinedLibrary.Item>?>(null, aid, kind, limit, showFlagged) {
        value = withContext(Dispatchers.IO) { runCatching { MinedLibrary.byBook(core, aid, kind, limit, 0, showFlagged) }.getOrDefault(emptyList()) } }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "h") { Column(Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
            Text(b?.work ?: aid, color = Gold, fontSize = 16.sp, fontFamily = TitleFont)
            Text("$aid · ${"%,d".format(b?.total ?: 0)} items. As the reader recorded them; in-copyright books in the reader's own words, with pages.", color = Dim, fontSize = 12.sp)
        } }
        item(key = "r") { val c = LocalContext.current; BookReviews.all(c)[aid]?.let { ReviewCard(it, false) } }
        item(key = "k") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MinedLibrary.KINDS.filter { (b?.counts?.get(it) ?: 0) > 0 }.forEach { k ->
                FilterChip(kind == k, { kind = k }, { Text("${MinedLibrary.kindLabel(k)} · ${b?.counts?.get(k) ?: 0}") }) } } }
        item(key = "f") { flagSwitch() }
        val l = list
        if (l == null) item(key = "wait") { Text("Opening…", Modifier.padding(16.dp), color = Dim) }
        else if (l.isEmpty()) item(key = "none") { EmptyLine("Nothing of this kind is shown for this book.") }
        else {
            items(l, key = { "i" + it.id }) { MlItemRow(it, showBook = false) }
            if (l.size >= limit) item(key = "more") { TextButton({ limit += ML_PAGE }, Modifier.padding(horizontal = 8.dp)) { Text("Show more") } }
        }
        item(key = "end") { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun MlKindTab(core: CoreDb, st: MinedLibrary.Stats, showFlagged: Boolean, flagSwitch: @Composable () -> Unit) {
    var kind by rememberSaveable { mutableStateOf("correspondence") }
    var limit by remember(kind, showFlagged) { mutableIntStateOf(ML_PAGE) }
    val list by produceState<List<MinedLibrary.Item>?>(null, kind, limit, showFlagged) {
        value = withContext(Dispatchers.IO) { runCatching { MinedLibrary.byKind(core, kind, limit, 0, showFlagged) }.getOrDefault(emptyList()) } }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "k") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MinedLibrary.KINDS.filter { (st.byKind[it] ?: 0) > 0 }.forEach { k -> FilterChip(kind == k, { kind = k }, { Text("${MinedLibrary.kindLabel(k)} · ${"%,d".format(st.byKind[k] ?: 0)}") }) } } }
        item(key = "f") { flagSwitch() }
        item(key = "n") { Text("Book by book, in each book's own order. Search narrows to a word.", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp) }
        val l = list
        if (l == null) item(key = "wait") { Text("Opening…", Modifier.padding(16.dp), color = Dim) }
        else {
            items(l, key = { "i" + it.id }) { MlItemRow(it) }
            if (l.size >= limit) item(key = "more") { TextButton({ limit += ML_PAGE }, Modifier.padding(horizontal = 8.dp)) { Text("Show more") } }
        }
        item(key = "end") { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun MlDisagreementsTab(core: CoreDb, st: MinedLibrary.Stats) {
    var limit by remember { mutableIntStateOf(ML_PAGE) }
    var q by rememberSaveable { mutableStateOf("") }
    val list by produceState<List<MinedLibrary.Item>?>(null, limit) { value = withContext(Dispatchers.IO) { runCatching { MinedLibrary.disagreements(core, null, limit) }.getOrDefault(emptyList()) } }
    val found by produceState<List<MinedLibrary.Item>?>(null, q) { val t = q.trim(); if (t.length < 2) { value = null; return@produceState }
        delay(250); value = withContext(Dispatchers.IO) { runCatching { MinedLibrary.search(core, t, listOf("disagreement"), 300, showFlagged = true) }.getOrDefault(emptyList()) } }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "about") { Text("${"%,d".format(st.byKind["disagreement"] ?: 0)} places where a reader recorded that sources disagree: every side is shown as recorded, with the source it names, and none is chosen. " +
            "These are the readers' notes, not checked against each other.", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Soft, fontSize = 12.sp) }
        item(key = "q") { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), singleLine = true, label = { Text("A topic, a name, a book") },
            trailingIcon = { ClearButton(q) { q = "" } }) }
        val l = found ?: list
        if (l == null) item(key = "wait") { Text("Opening…", Modifier.padding(16.dp), color = Dim) }
        else if (l.isEmpty()) item(key = "none") { EmptyLine("No recorded disagreement matches.") }
        else {
            items(l, key = { "d" + it.id }) { MlDisagreementCard(it) }
            if (found == null && l.size >= limit) item(key = "more") { TextButton({ limit += ML_PAGE }, Modifier.padding(horizontal = 8.dp)) { Text("Show more") } }
        }
        item(key = "end") { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun MlDisagreementCard(d: MinedLibrary.Item) {
    val shape = RoundedCornerShape(12.dp)
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp).background(Panel, shape).padding(12.dp)) {
        Text(d.name, color = Ink, fontSize = 15.sp)
        Text(listOf(d.work, MinedLibrary.pageLabel(d.page)).filter { it.isNotBlank() }.joinToString(" · "), color = Dim, fontSize = 12.sp)
        val ls = d.lines().filter { it != d.name }
        ls.forEach { line -> Row(Modifier.padding(top = 4.dp)) {
            Text("⇄", color = Gold, fontSize = 13.sp, modifier = Modifier.width(20.dp))
            SelectionContainer { Text(line, color = Soft, fontSize = 13.sp) } } }
    }
}

@Composable
private fun MlSearchTab(core: CoreDb, showFlagged: Boolean, flagSwitch: @Composable () -> Unit) {
    val ctx = LocalContext.current
    var q by rememberSaveable { mutableStateOf("") }
    var kinds by rememberSaveable { mutableStateOf("") }   // chosen kinds, comma-separated ("" = all)
    val chosen = remember(kinds) { kinds.split(',').filter { it.isNotBlank() }.toSet() }
    val hits by produceState<List<MinedLibrary.Item>?>(null, q, kinds, showFlagged) { val t = q.trim(); if (t.length < 2) { value = null; return@produceState }
        delay(250); value = withContext(Dispatchers.IO) { runCatching { MinedLibrary.search(core, t, chosen, 300, showFlagged).let { l -> val out = BookReviews.leftOut(ctx); if (out.isEmpty()) l else l.filter { it.archiveId !in out } } }.getOrDefault(emptyList()) } }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "q") { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true, label = { Text("Any word: a planet, a spirit, an herb, a stone") },
            trailingIcon = { ClearButton(q) { q = "" } }) }
        item(key = "k") { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            MinedLibrary.KINDS.forEach { k -> FilterChip(k in chosen, { kinds = (if (k in chosen) chosen - k else chosen + k).joinToString(",") }, { Text(MinedLibrary.kindLabel(k)) }) } } }
        item(key = "f") { flagSwitch() }
        val h = hits
        when {
            q.trim().length < 2 -> item(key = "hint") { Text("Type two letters or more. Every word must appear; each is matched as the start of a word.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp) }
            h == null -> item(key = "wait") { Text("Searching…", Modifier.padding(16.dp), color = Dim) }
            h.isEmpty() -> item(key = "none") { EmptyLine("Nothing in the books matches \"${q.trim()}\".") }
            else -> {
                item(key = "n") { Text(if (h.size >= 300) "The first 300 matches; add a word to narrow them." else "${h.size} matches", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp) }
                items(h, key = { "s" + it.id }) { MlItemRow(it) }
            }
        }
        item(key = "end") { Spacer(Modifier.height(32.dp)) }
    }
}

/** One item: its subject, its kind, book and page, and its text (folded to six lines until tapped). */
@Composable
private fun MlItemRow(it: MinedLibrary.Item, showBook: Boolean = true) {
    var open by remember(it.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().clickable { open = !open }.padding(horizontal = 16.dp, vertical = 7.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(it.name, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f, fill = false), maxLines = if (open) Int.MAX_VALUE else 2)
            if (it.flagged) Text(RiteFlags.BADGE, color = Color.White, fontSize = 11.sp,
                modifier = Modifier.padding(start = 6.dp).background(MlWarn, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
        }
        Text(listOf(MinedLibrary.kindLabel(it.kind), if (showBook) it.work else "", MinedLibrary.pageLabel(it.page), if (it.publicDomain) "public domain" else "",
            if (it.unsure) "reader unsure" else "").filter { s -> s.isNotBlank() }.joinToString(" · "), color = Dim, fontSize = 12.sp, maxLines = 2)
        if (it.flagged && open) Text("Flagged: ${it.flagReason.ifBlank { "the record marks it baneful or coercive" }}.", color = MlWarn, fontSize = 12.sp)
        if (it.text.isNotBlank()) {
            if (open) SelectionContainer { Text(it.text, color = Soft, fontSize = 13.sp) }
            else Text(it.text, color = Soft, fontSize = 13.sp, maxLines = 6)
        }
    }
}
