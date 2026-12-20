package net.magnum.astra

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.CoreDb
import net.magnum.ui.*

object LexiconState { val open = mutableStateOf(false) }

/** Astrology lexicon: Devore's Encyclopedia of Astrology (AST-0011, paraphrased, 736 headwords) searchable, with its tables. */
@Composable
fun LexiconScreen(accent: Color, onBack: () -> Unit) {
    val core = CoreDb.get(LocalContext.current)
    val all = remember { runCatching { core.minedCorrespondences("ARCHIVE-BOOK-AST-0011", "") }.getOrDefault(emptyList()) }
    val heads = remember(all) { all.groupBy { it[0] } }
    var q by rememberSaveable { mutableStateOf("") }; var open by remember { mutableStateOf<String?>(null) }
    val shown = remember(q, heads) { heads.keys.filter { q.isBlank() || it.contains(q, true) || heads.getValue(it).any { r -> r[2].contains(q, true) } }.sorted() }
    LazyColumn(Modifier.fillMaxSize().background(Base), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Astrology lexicon", "Devore, Encyclopedia of Astrology · ${heads.size} headwords", accent, onBack = onBack) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), label = { Text("Search: term, star, part, aspect…") }, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
        open?.let { h -> item { Section(h, accent) {
            heads[h].orEmpty().forEach { KV(it[1], it[2]) }
            Text("Devore 1947 (retyped edition), paraphrased; pdf pp. ${heads[h].orEmpty().map { it[3] }.distinct().take(5).joinToString(", ")}. Devore's usage can differ from Hellenistic practice (e.g. Fortuna without day/night reversal).", fontSize = 12.sp, color = Dim)
            TextButton({ open = null }) { Text("Close") } } } }
        items(shown.take(300)) { h -> Text(h, Modifier.fillMaxWidth().clickable { open = h }.padding(horizontal = 16.dp, vertical = 10.dp), fontSize = 15.sp) }
        if (shown.size > 300) item { Text("…${shown.size - 300} more: refine the search.", Modifier.padding(16.dp), color = Dim) }
    }
}
