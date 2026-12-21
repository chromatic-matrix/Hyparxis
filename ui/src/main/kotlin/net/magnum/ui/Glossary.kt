package net.magnum.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb

/** Purucker's Occult Glossary (record ARCHIVE-BOOK-REF-0013; 1996 revised edition, in copyright: definitions paraphrased). */
const val GLOSSARY_ID = "ARCHIVE-BOOK-REF-0013"

/** The glossary's search text, so other screens (the Archive search) can open it on a term. */
object GlossaryState { val query = mutableStateOf("") }

/** One headword: its language as the book states it, a paraphrased definition, see-also terms and page. */
data class GlossEntry(val term: String, val redirect: Boolean, val language: String, val definition: String, val seeAlso: List<String>, val page: String)

fun glossEntries(t: CoreDb.BookTable): List<GlossEntry> {
    fun i(n: String) = t.cols.indexOfFirst { it.equals(n, true) }
    val iT = i("term"); val iK = i("kind"); val iL = i("language_origin"); val iD = i("definition"); val iS = i("see_also"); val iP = i("page")
    fun c(r: List<String>, k: Int) = if (k in r.indices) r[k].trim() else ""
    return t.rows.map { r -> GlossEntry(c(r, iT), c(r, iK).contains("redirect", true) || c(r, iK).contains("see", true), c(r, iL).takeUnless { it.equals("not stated", true) } ?: "",
        c(r, iD), c(r, iS).split(';').map { it.trim().trim('[', ']', '\'', '"') }.filter { it.isNotBlank() }, c(r, iP)) }
        .filter { it.term.isNotBlank() }.sortedBy { it.term.lowercase() }
}

/**
 * The glossary room of the Archive: an illuminated alphabet to jump by letter, a search over terms and definitions, and each
 * entry as a card with its language, the definition (paraphrased), the page, and its see-also terms as chips that jump to them.
 */
@Composable
fun GlossaryScreen(accent: Color = Gold, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val all by produceState<List<GlossEntry>?>(null) { value = withContext(Dispatchers.IO) { runCatching {
        CoreDb.get(ctx).bookTables(GLOSSARY_ID).firstOrNull { it.title.contains("Glossary", true) }?.let { glossEntries(it) } ?: emptyList() }.getOrDefault(emptyList()) } }
    var q by GlossaryState.query
    val list = net.magnum.ui.rememberKeptListState(); val scope = rememberCoroutineScope()
    val es = all
    val shown = remember(es, q) { es?.filter { q.isBlank() || it.term.contains(q, true) || it.definition.contains(q, true) || it.language.contains(q, true) } ?: emptyList() }
    val head = 4  // items before the entries
    LazyColumn(Modifier.fillMaxSize(), state = list) {
        item { TopBar("Occult Glossary", "Purucker · Oriental and Theosophical terms · paraphrased", onBack = onBack) }
        item { SourceBadge("G. de Purucker, Occult Glossary (2nd rev. ed., Theosophical University Press 1996)", "", "extracted facts, private study", accent) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), label = { Text("Find a term or a word in a definition") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
        item {
            val letters = shown.map { it.term.first().uppercaseChar() }.distinct()
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                letters.forEach { L -> Box(Modifier.size(34.dp).clip(CircleShape).background(Brush.radialGradient(listOf(Lapis, Obsidian))).border(1.dp, accent.copy(alpha = 0.7f), CircleShape)
                    .clickable { val k = shown.indexOfFirst { it.term.first().uppercaseChar() == L }; if (k >= 0) scope.launch { list.animateScrollToItem(head + k) } }
                    .semantics { role = Role.Button }, contentAlignment = Alignment.Center) { Text("$L", color = accent, fontFamily = TitleFont, fontSize = 16.sp) } }
            }
        }
        if (es == null) { item { Text("Opening the glossary…", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        if (es.isEmpty()) { item { EmptyEmblem() }; item { Text("The glossary is not in this build's database yet.", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        items(shown, key = { it.term + it.page }) { e ->
            val shape = RoundedCornerShape(14.dp)
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(shape).background(Brush.horizontalGradient(listOf(Lapis.copy(alpha = 0.55f), Panel)))
                .border(1.dp, Brush.horizontalGradient(listOf(accent.copy(alpha = 0.55f), Color.Transparent)), shape).padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(e.term, Modifier.weight(1f), color = Ink, fontFamily = TitleFont, fontSize = 17.sp)
                    if (e.language.isNotBlank()) Text(e.language, color = accent, fontSize = 12.sp, fontStyle = FontStyle.Italic, modifier = Modifier.padding(start = 6.dp))
                    Text("p. ${e.page}", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(start = 8.dp))
                }
                if (e.definition.isNotBlank()) Text(e.definition, color = Ink, fontSize = 14.sp, fontFamily = BookFont, modifier = Modifier.padding(top = 4.dp))
                if (e.seeAlso.isNotEmpty()) SigilChips(e.seeAlso.map { s -> Triple(s, "→") { q = s } }, accent)
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}
