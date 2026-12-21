package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.CoreDb

/** "In your library": the owner's books that mention [term], with page chips that open his own copy at that page. */
@Composable
fun LibraryMentions(core: CoreDb, term: String, max: Int = 12) {
    val ctx = LocalContext.current
    val list by produceState(emptyList<CoreDb.Mention>(), term) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { core.mentions(term) }.getOrDefault(emptyList()) } }   // off the main thread (D-13)
    if (list.isEmpty()) return
    var all by remember(term) { mutableStateOf(false) }
    var open by remember { mutableStateOf<Triple<android.net.Uri, String, Int>?>(null) }
    Section("In your library · $term") {
        Text("${list.size} of your books mention it (${list.sumOf { it.hits }} pages). Tap a page to open your copy.", fontSize = 12.sp, color = Dim)
        (if (all) list else list.take(max)).forEach { m ->
            Column(Modifier.padding(top = 6.dp)) {
                Text(m.title, fontSize = 13.sp, color = Ink, maxLines = 2)
                val uri = remember(m.archiveId) { MyLibrary.uriFor(ctx, m.archiveId) }
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    m.pages.forEach { p -> AssistChip({ uri?.let { open = Triple(it, m.title, p) } }, { Text("p.$p", fontSize = 12.sp) }, Modifier.padding(end = 4.dp), enabled = uri != null) }
                    if (m.hits > m.pages.size) Text("  +${m.hits - m.pages.size} more", fontSize = 12.sp, color = Dim)
                }
            }
        }
        if (list.size > max) TextButton({ all = !all }) { Text(if (all) "Show fewer" else "Show all ${list.size} books") }
        if (list.none { MyLibrary.uriFor(ctx, it.archiveId) != null }) Text("Choose your books folder in My library to open pages.", fontSize = 12.sp, color = Dim)
    }
    open?.let { (u, t, p) -> BookPageViewer(u, t, p) { open = null } }
}

/** Search any name across the library concordance. */
@Composable
fun ConcordanceScreen(core: CoreDb, onBack: () -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    var pick by remember { mutableStateOf<String?>(null) }
    val terms by produceState(emptyList<String>(), q) { if (q.length < 2) { value = emptyList(); return@produceState }   // debounced, off the main thread (D-13)
        kotlinx.coroutines.delay(250); value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { core.concordTerms(q) }.getOrDefault(emptyList()) } }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Library concordance", "Where your books mention a name · 2,288 names across 1,046 books", onBack = onBack) }
        item { OutlinedTextField(q, { q = it; pick = null }, Modifier.fillMaxWidth().padding(12.dp), label = { Text("Angel, spirit, herb, stone, star, technique…") }, singleLine = true) }
        pick?.let { t -> item { LibraryMentions(core, t, 30) } }
        if (pick == null) items(terms) { t -> Text(t, Modifier.fillMaxWidth().clickable { pick = t }.padding(horizontal = 16.dp, vertical = 10.dp), fontSize = 15.sp) }
        item { Text("Built from the full-text index of your own books; only names and page numbers are stored, no text.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
    }
}
