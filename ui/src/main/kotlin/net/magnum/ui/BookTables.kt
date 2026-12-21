package net.magnum.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb

/**
 * Tables of the books: every table the readers extracted, book by book, shown cell for cell with page and source,
 * and a comparison that lays one Key Scale row (0-32) of every source side by side, Liber 777 first. Sources are
 * never merged: a correspondence in one book is not an identity, and disagreement is shown, not resolved.
 */
/** Where the tables room opens: other screens set a mode and Key Scale row before opening it (a planet's path, say). */
object BookTablesNav { val mode = mutableStateOf(0); val key = mutableStateOf("11"); val search = mutableStateOf("")
    /** The Key Scale path of each planet in Liber 777 (the planetary paths, not the Sephiroth). */
    val PLANET_PATH = mapOf("Saturn" to "32", "Jupiter" to "21", "Mars" to "27", "Sun" to "30", "Venus" to "14", "Mercury" to "12", "Moon" to "13") }

@Composable
fun BookTablesScreen(core: CoreDb, accent: Color, onBack: () -> Unit) {
    var mode by BookTablesNav.mode            // 0 by book, 1 compare a row, 2 search
    var book by rememberSaveable { mutableStateOf<String?>(null) }
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    if (book != null) {
        BackHandler { if (open != null) open = null else book = null }
        val aid = book!!
        val tables by produceState<List<CoreDb.BookTable>?>(null, aid) { value = withContext(Dispatchers.IO) { core.bookTables(aid) } }
        val ts = tables
        if (ts == null) { Text("Opening…", Modifier.padding(24.dp), color = Dim); return }
        val o = open
        if (o != null && o in ts.indices) { TableView(ts[o], accent) { open = null }; return }
        LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
            item { TopBar(ts.firstOrNull()?.book ?: "Tables", "${ts.size} tables", accent) { book = null } }
            ts.forEachIndexed { i, t -> item { EnamelCard(t.title, "p. ${t.page} · ${t.rows.size} rows · ${t.cols.size} columns", accent,
                emblem = { ToolEmblem(4, accent, 40.dp, "▦") }) { open = i } } }
            item { Spacer(Modifier.height(24.dp)) }
        }
        return
    }
    val books by produceState<List<List<String>>?>(null) { value = withContext(Dispatchers.IO) { core.bookTableBooks() } }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Tables of the books", "Each book's own tables, cell for cell, with page and source", accent, onBack) }
        item { Row(Modifier.padding(horizontal = 12.dp)) {
            listOf("By book", "Compare a row", "Search").forEachIndexed { i, l -> FilterChip(mode == i, { mode = i }, { Text(l) }, Modifier.padding(end = 6.dp)) } } }
        when (mode) {
            0 -> { val bs = books
                if (bs == null) item { Text("Reading the index…", Modifier.padding(16.dp), color = Dim) }
                else if (bs.isEmpty()) item { Column { EmptyEmblem(); Text("No extracted tables in this build.", Modifier.padding(16.dp), color = Dim) } }
                else bs.forEach { b -> item { EnamelCard(b[1], "${b[2]} tables · ${b[3]} rows", accent, emblem = { ToolEmblem(6, accent, 40.dp, "📖") }) { book = b[0]; open = null } } } }
            1 -> item { CompareRow(core, accent) }
            else -> item { TableSearch(core, accent) }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/** A source badge: who said it, where, and on what footing it is shown. */
@Composable
fun SourceBadge(book: String, page: String, rights: String, accent: Color) {
    Row(Modifier.padding(vertical = 4.dp).border(1.dp, accent.copy(alpha = 0.45f), RoundedCornerShape(6.dp)).padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text("SOURCE", color = accent, fontSize = 12.sp, letterSpacing = 1.sp, fontFamily = TitleFont)
        Text("  $book" + (if (page.isNotBlank()) ", p. $page" else "") + (if (rights.isNotBlank()) " · $rights" else ""), color = Soft, fontSize = 12.sp, maxLines = 2)
    }
}

/** One table as printed: column heads, every row, first column held as the row's name. Scrolls sideways for wide tables. */
@Composable
fun TableView(t: CoreDb.BookTable, accent: Color, onBack: () -> Unit) {
    val ncol = maxOf(t.cols.size, t.rows.maxOfOrNull { it.size } ?: 0)
    // a row usually carries its key first, then one cell per printed column
    val heads = if (t.rows.firstOrNull()?.size == t.cols.size + 1) listOf("") + t.cols else t.cols + List((ncol - t.cols.size).coerceAtLeast(0)) { "" }
    val h = rememberScrollState()
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar(t.title, t.book, accent, onBack) }
        item { Box(Modifier.padding(horizontal = 12.dp)) { SourceBadge(t.book, t.page, t.rights, accent) } }
        item { Row(Modifier.horizontalScroll(h).padding(horizontal = 8.dp).background(accent.copy(alpha = 0.16f))) {
            heads.forEachIndexed { i, c -> Text(c, Modifier.width(if (i == 0) 72.dp else 150.dp).padding(6.dp), color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold, fontFamily = TitleFont) } } }
        items(t.rows.size) { r -> val row = t.rows[r]
            Row(Modifier.horizontalScroll(h).padding(horizontal = 8.dp).background(if (r % 2 == 0) Color.Transparent else Ink.copy(alpha = 0.05f))) {
                (0 until heads.size.coerceAtLeast(row.size)).forEach { i -> Text(row.getOrElse(i) { "" }, Modifier.width(if (i == 0) 72.dp else 150.dp).padding(6.dp),
                    color = if (i == 0) accent else Ink, fontSize = 13.sp) } } }
        item { Text("Shown as extracted by the book reader; scroll sideways for more columns. Cells the reader could not read are marked as such.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
    }
}

@Composable
private fun CompareRow(core: CoreDb, accent: Color) {
    var key by BookTablesNav.key
    val rows by produceState(emptyList<Pair<String, String>>(), core) { value = withContext(Dispatchers.IO) { runCatching { core.t777Rows() }.getOrDefault(emptyList()).filter { it.first.toIntOrNull() != null } } }   // off the main thread (D-13)
    val data by produceState<Pair<List<List<String>>, List<Pair<CoreDb.BookTable, List<String>>>>?>(null, key) {
        value = withContext(Dispatchers.IO) { runCatching { core.t777Row(key) }.getOrDefault(emptyList()) to core.bookTableRowsByKey(key) } }
    Column {
        Text("Key Scale row", Modifier.padding(16.dp, 8.dp, 16.dp, 2.dp), color = accent, fontFamily = TitleFont, fontSize = 13.sp)
        LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) { items(rows) { (k, label) ->
            FilterChip(key == k, { key = k }, { Text("$k ${label.take(14)}") }, Modifier.padding(end = 6.dp)) } }
        Text("Each source keeps its own column. A correspondence is not an identity, and where the books differ both readings stand.",
            Modifier.padding(16.dp, 6.dp), fontSize = 12.sp, color = Soft)
        val d = data
        if (d == null) { Text("Comparing…", Modifier.padding(16.dp), color = Dim); return@Column }
        if (d.first.isNotEmpty()) Folio("Liber 777 (1909)", accent, initiallyOpen = true, key = "cmp777-$key", summary = "${d.first.size} columns") {
            SourceBadge("Liber 777, 1909 edition", "", "public domain", accent)
            d.first.take(80).forEach { c -> KV("${c[0]} ${c[1]}".take(40), c[2]) } }
        d.second.forEach { (t, row) ->
            Folio(t.title, accent, initiallyOpen = d.second.size <= 3, key = "cmp-${t.archiveId}-${t.seq}-$key", summary = t.book) {
                SourceBadge(t.book, t.page, t.rights, accent)
                val off = if (row.size == t.cols.size + 1) 1 else 0
                row.drop(off).forEachIndexed { i, v -> if (v.isNotBlank()) KV(t.cols.getOrElse(i) { "col ${i + 1}" }.take(40), v) }
            } }
        if (d.first.isEmpty() && d.second.isEmpty()) Text("No source has this row.", Modifier.padding(16.dp), color = Dim)
    }
}

@Composable
private fun TableSearch(core: CoreDb, accent: Color) {
    var q by BookTablesNav.search
    var open by remember { mutableStateOf<CoreDb.BookTable?>(null) }
    val hits by produceState<List<CoreDb.BookTable>>(emptyList(), q) { value = if (q.trim().length < 2) emptyList() else withContext(Dispatchers.IO) { kotlinx.coroutines.delay(250); core.bookTableSearch(q.trim()) } }
    open?.let { t -> androidx.compose.ui.window.Dialog({ open = null }, androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(Night)) { TableView(t, accent) { open = null } } } }
    Column {
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true, label = { Text("Find in every table (a name, planet, stone, herb…)") }, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } })
        hits.forEach { t -> val n = t.rows.count { r -> r.any { it.contains(q.trim(), true) } }
            EnamelCard(t.title, "${t.book} · p. ${t.page} · $n matching rows", accent, emblem = { ToolEmblem(4, accent, 36.dp, "▦") }) { open = t } }
    }
}
