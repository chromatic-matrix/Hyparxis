package net.magnum.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb

/** Hanegraaff (ed.), Dictionary of Gnosis and Western Esotericism (Brill 2006; in copyright: summaries are paraphrases). */
const val ESOTERICA_ID = "ARCHIVE-BOOK-REF-0006"

data class EsoArticle(val headword: String, val type: String, val dates: String, val field: String, val summary: String, val refs: List<String>, val author: String, val page: String, val printed: String,
    val longSummary: String = "", val keyPoints: List<String> = emptyList(), val depth: String = "")

fun esoArticles(t: CoreDb.BookTable): List<EsoArticle> {
    fun i(n: String) = t.cols.indexOfFirst { it.equals(n, true) }
    val ix = listOf("headword", "type", "dates", "field", "summary", "cross_references", "author", "page", "printed_page", "long_summary", "key_points", "read_depth").map { i(it) }
    fun c(r: List<String>, k: Int) = if (k in r.indices) r[k].trim() else ""
    return t.rows.map { r -> EsoArticle(c(r, ix[0]), c(r, ix[1]), c(r, ix[2]), c(r, ix[3]), c(r, ix[4]), c(r, ix[5]).split(';').map { it.trim() }.filter { it.isNotBlank() }, c(r, ix[6]), c(r, ix[7]), c(r, ix[8]),
        c(r, ix[9]), c(r, ix[10]).split(';').map { it.trim() }.filter { it.isNotBlank() }, c(r, ix[11])) }
        .filter { it.headword.isNotBlank() }.sortedBy { it.headword.lowercase() }
}

/**
 * The scholars' room: every article of the Dictionary of Gnosis and Western Esotericism as a card (who or what, dates,
 * field, a paraphrased summary, the article's author and page), filtered by kind, searchable, with the article's own
 * cross-references as chips. Scholarship sits beside the practitioners' books in the Archive, clearly marked as such.
 */
@Composable
fun EsotericaDictionaryScreen(accent: Color = Color(0xFFC2CBD7), onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val all by produceState<List<EsoArticle>?>(null) { value = withContext(Dispatchers.IO) { runCatching {
        CoreDb.get(ctx).bookTables(ESOTERICA_ID).firstOrNull { it.title == "Articles" }?.let { esoArticles(it) } ?: emptyList() }.getOrDefault(emptyList()) } }
    var q by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableStateOf<String?>(null) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val shown = remember(all, q, kind) { all?.filter { a -> (kind == null || (if (kind == "full") a.depth.startsWith("full") else a.type.equals(kind, true))) &&
        (q.isBlank() || a.headword.contains(q, true) || a.field.contains(q, true) || a.summary.contains(q, true)) } ?: emptyList() }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Dictionary of Esotericism", "Hanegraaff (ed.), Brill 2006 · the scholars' view · paraphrased", onBack = onBack) }
        item { SourceBadge("W. J. Hanegraaff (ed.), Dictionary of Gnosis and Western Esotericism (Brill 2006)", "", "extracted facts, private study", accent) }
        item { Text("Historians' summaries of people, currents and ideas: useful beside the practitioners' books, and sometimes in disagreement with them.",
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Soft, fontSize = 12.sp, fontFamily = BookFont) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), label = { Text("A person, current or idea") }, singleLine = true) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("full" to "Read in full", "person" to "People", "movement" to "Currents", "concept" to "Ideas", "text" to "Texts").forEach { (k, l) -> FilterChip(kind == k, { kind = if (kind == k) null else k }, { Text(l) }) } } }
        val a = all
        if (a == null) { item { Text("Opening the dictionary…", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        if (a.isEmpty()) { item { EmptyEmblem() }; item { Text("The dictionary is not in this build's database yet.", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        item { Text("${shown.size} ARTICLES", Modifier.padding(start = 16.dp, top = 6.dp), color = accent, fontFamily = TitleFont, fontSize = 12.sp, letterSpacing = 2.sp) }
        items(shown, key = { it.headword + it.page }) { e ->
            val isOpen = open == e.headword; val shape = RoundedCornerShape(14.dp)
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(shape).background(Brush.horizontalGradient(listOf(Lapis.copy(alpha = 0.5f), Panel)))
                .border(1.dp, Brush.horizontalGradient(listOf(accent.copy(alpha = 0.5f), Color.Transparent)), shape).clickable { open = if (isOpen) null else e.headword }.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.headword, Modifier.weight(1f), color = Ink, fontFamily = TitleFont, fontSize = 16.sp)
                    if (e.depth.startsWith("full")) Text("read in full · ", color = Gold, fontSize = 12.sp)
                    Text(e.type, color = accent, fontSize = 12.sp, fontStyle = FontStyle.Italic)
                }
                if (e.dates.isNotBlank()) Text(e.dates, color = Soft, fontSize = 12.sp)
                if (e.field.isNotBlank()) Text(e.field, color = Dim, fontSize = 12.sp, fontStyle = FontStyle.Italic)
                if (e.summary.isNotBlank()) Text(e.summary, color = Ink, fontSize = 14.sp, fontFamily = BookFont, modifier = Modifier.padding(top = 4.dp), maxLines = if (isOpen) 30 else 3)
                if (isOpen) {
                    if (e.longSummary.isNotBlank()) Text(e.longSummary, color = Ink, fontSize = 14.sp, fontFamily = BookFont, modifier = Modifier.padding(top = 6.dp))
                    e.keyPoints.forEach { k -> Text("✦ $k", color = Soft, fontSize = 13.sp, modifier = Modifier.padding(top = 3.dp)) }
                    Text("Article by ${e.author.ifBlank { "an unnamed contributor" }} · p. ${e.printed.ifBlank { e.page }}", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    if (e.refs.isNotEmpty()) SigilChips(e.refs.map { r -> Triple(r, "→") { q = r.substringBefore(',').trim(); kind = null; open = null } }, accent)
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}
