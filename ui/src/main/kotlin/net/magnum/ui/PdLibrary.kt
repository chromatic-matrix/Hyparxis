package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.CoreDb

/** Full texts in the public domain (Barrett, Mathers' Abramelin, Mead), complete and unaltered, with search, text size and copy. */
interface PdSource {
    fun works(): List<CoreDb.PdWork>; fun sections(work: String): List<Pair<Int, String>>
    fun text(work: String, seq: Int): Pair<String, Int>?; fun search(term: String): List<Triple<String, Int, String>>
}
class CorePd(private val core: CoreDb) : PdSource {
    override fun works() = core.pdWorks(); override fun sections(work: String) = core.pdSections(work)
    override fun text(work: String, seq: Int) = core.pdText(work, seq); override fun search(term: String) = core.pdSearch(term)
}
/** Same texts from a JSON asset {works:[{work,title,author,year,sections:[{s,p,t}]}]} (Magus, which ships no core.sqlite). */
class JsonPd(ctx: android.content.Context, asset: String) : PdSource {
    private val ws = runCatching { org.json.JSONObject(ctx.assets.open(asset).bufferedReader().readText()).getJSONArray("works") }.getOrNull()
    private fun w(id: String) = ws?.let { a -> (0 until a.length()).map { a.getJSONObject(it) }.firstOrNull { it.getString("work") == id } }
    override fun works() = ws?.let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { CoreDb.PdWork(it.getString("work"), it.getString("title"), it.getString("author"), it.getString("year"), it.getJSONArray("sections").length()) } } ?: emptyList()
    override fun sections(work: String) = w(work)?.getJSONArray("sections")?.let { a -> (0 until a.length()).map { it to a.getJSONObject(it).getString("s") } } ?: emptyList()
    override fun text(work: String, seq: Int) = w(work)?.getJSONArray("sections")?.optJSONObject(seq)?.let { it.getString("t") to it.optInt("p") }
    override fun search(term: String) = works().flatMap { wk -> val a = w(wk.work)!!.getJSONArray("sections")
        (0 until a.length()).filter { a.getJSONObject(it).getString("t").contains(term, true) }.map { Triple(wk.work, it, a.getJSONObject(it).getString("s")) } }.take(80)
}

@Composable
fun PdLibraryScreen(core: CoreDb, onBack: () -> Unit) = PdLibraryScreen(remember { CorePd(core) } as PdSource, onBack)

@Composable
fun PdLibraryScreen(core: PdSource, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var work by remember { mutableStateOf<CoreDb.PdWork?>(null) }
    var seq by remember { mutableStateOf<Int?>(null) }
    var q by rememberSaveable { mutableStateOf("") }
    var size by remember { mutableFloatStateOf(17f) }
    // reads run off the main thread (audit D-13); the search waits for a pause in typing
    val works by produceState(emptyList<CoreDb.PdWork>(), core) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { core.works() }.getOrDefault(emptyList()) } }
    val w = work; val sq = seq
    if (w != null && sq != null) {
        androidx.activity.compose.BackHandler { seq = null }
        val tp by produceState<Pair<String, Int>?>(null, w.work, sq) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { core.text(w.work, sq) }.getOrNull() } }
        val (text, page) = tp ?: ("" to 0)
        val secs by produceState(emptyList<Pair<Int, String>>(), w.work) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { core.sections(w.work) }.getOrDefault(emptyList()) } }
        val title = secs.firstOrNull { it.first == sq }?.second ?: ""
        LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
            item { TopBar(title, "${w.title} · ${w.author}, ${w.year} · public domain, full text", onBack = { seq = null }) }
            item { Row(Modifier.padding(horizontal = 12.dp)) { TextButton({ size = (size - 1).coerceAtLeast(12f) }) { Text("A−") }; TextButton({ size = (size + 1).coerceAtMost(26f) }) { Text("A+") }
                TextButton({ copyText(ctx, title, text) }) { Text("Copy") }; OpenMyCopy(w.work, w.title, page.coerceAtLeast(1)) } }
            text.split("\n\n").forEach { para -> item { Text(para, Modifier.padding(horizontal = 18.dp, vertical = 5.dp), fontSize = size.sp, lineHeight = (size * 1.5f).sp, fontFamily = BookFont, color = Ink) } }
            item { Row(Modifier.padding(12.dp)) {
                val i = secs.indexOfFirst { it.first == sq }
                if (i > 0) TextButton({ seq = secs[i - 1].first }) { Text("‹ ${secs[i - 1].second.take(28)}") }
                Spacer(Modifier.weight(1f)); if (i in 0 until secs.size - 1) TextButton({ seq = secs[i + 1].first }) { Text("${secs[i + 1].second.take(28)} ›") } } }
        }
        return
    }
    if (w != null) {
        androidx.activity.compose.BackHandler { work = null }
        val secs by produceState(emptyList<Pair<Int, String>>(), w.work) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { core.sections(w.work) }.getOrDefault(emptyList()) } }
        LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
            item { TopBar(w.title, "${w.author}, ${w.year} · ${secs.size} sections", onBack = { work = null }) }
            items(secs) { (n, t) -> Text(t, Modifier.fillMaxWidth().clickable { seq = n }.padding(horizontal = 16.dp, vertical = 10.dp), fontSize = 15.sp, color = Ink) }
        }
        return
    }
    val hits by produceState(emptyList<Triple<String, Int, String>>(), q) { if (q.length < 3) { value = emptyList(); return@produceState }
        kotlinx.coroutines.delay(300); value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { core.search(q) }.getOrDefault(emptyList()) } }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Full texts", "Public-domain books, complete and unaltered", onBack = onBack) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), label = { Text("Search all full texts") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
        if (hits.isNotEmpty()) items(hits) { (wk, n, t) -> val ww = works.firstOrNull { it.work == wk }
            Column(Modifier.fillMaxWidth().clickable { work = ww; seq = n }.padding(horizontal = 16.dp, vertical = 8.dp)) { Text(t, fontSize = 14.sp, color = Ink); Text(ww?.title ?: wk, fontSize = 12.sp, color = Dim) } }
        else items(works) { wk -> Section(wk.title) { Text("${wk.author}, ${wk.year} · ${wk.sections} sections", fontSize = 12.sp, color = Dim); TextButton({ work = wk }) { Text("Open") } } }
        item { Text("Text taken unaltered from your copies. Only works out of copyright are given in full here; others open in your own copy at the page.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
    }
}
