package net.magnum.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb

/** One book's entry for one Goetic spirit: the book, and its fields in the book's own order (empty and "not stated" left out). */
data class GoetiaEntry(val book: String, val archiveId: String, val name: String, val fields: List<Pair<String, String>>)

/** The spirit number of a row: the "number" or "spirit_number" column. */
private fun CoreDb.BookTable.numberCol(): Int = cols.indexOfFirst { it.equals("number", true) || it.equals("spirit_number", true) }

/** Every book's entry for spirit [n] (1-72), from each record's "Spirits" table, side by side and never merged. */
fun goetiaEntries(tables: List<CoreDb.BookTable>, n: Int): List<GoetiaEntry> = tables.mapNotNull { t ->
    val ni = t.numberCol(); if (ni < 0) return@mapNotNull null
    val row = t.rows.firstOrNull { it.getOrNull(ni)?.trim()?.toDoubleOrNull()?.toInt() == n } ?: return@mapNotNull null
    val nameCol = t.cols.indexOfFirst { it.equals("name", true) || it.equals("demon", true) || it.equals("spirit", true) }
    val fields = t.cols.indices.filter { it != ni && it != nameCol }.mapNotNull { i -> val v = row.getOrNull(i)?.trim().orEmpty()
        if (v.isBlank() || v.equals("not stated", true) || v == "null") null else t.cols[i].replace('_', ' ').replaceFirstChar { it.uppercase() } to v }
    GoetiaEntry(t.book, t.archiveId, row.getOrNull(nameCol)?.trim().orEmpty(), fields)
}

/**
 * The Goetia concordance: choose one of the 72 spirits and see what every book in the library says of it — Spartacus's decan,
 * enn, pathwork and colours, Hargrove's four images and powers, the pendulum book's angel, archangel and expertise — each
 * book in its own card, its own spelling kept. Correspondence is not identity: the books are shown side by side, not merged.
 */
@Composable
fun GoetiaConcordanceScreen(accent: Color = Color(0xFFC9A35A), start: Int = 1, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val tables by produceState<List<CoreDb.BookTable>?>(null) { value = withContext(Dispatchers.IO) { runCatching {
        CoreDb.get(ctx).bookTablesTitled("Spirits").filter { it.numberCol() >= 0 } }.getOrDefault(emptyList()) } }
    var n by rememberSaveable { mutableStateOf(start.coerceIn(1, 72)) }
    val names = remember(tables) { (1..72).associateWith { k -> tables?.let { goetiaEntries(it, k) }?.firstOrNull { it.name.isNotBlank() }?.name.orEmpty() } }
    val entries = remember(tables, n) { tables?.let { goetiaEntries(it, n) } ?: emptyList() }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Goetia concordance", "The 72 spirits · every book side by side · as each book states", onBack = onBack) }
        item {
            LazyRow(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentPadding = PaddingValues(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items((1..72).toList(), key = { it }) { k ->
                    val on = k == n
                    Box(Modifier.size(40.dp).clip(CircleShape).background(Brush.radialGradient(if (on) listOf(accent.copy(alpha = 0.7f), Obsidian) else listOf(Lapis, Obsidian)))
                        .border(1.dp, accent.copy(alpha = if (on) 1f else 0.45f), CircleShape).clickable { n = k }.semantics { role = Role.Button },
                        contentAlignment = Alignment.Center) { Text("$k", color = if (on) Ink else accent, fontFamily = TitleFont, fontSize = 14.sp) }
                }
            }
        }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${n}. ${names[n].orEmpty()}", color = accent, fontFamily = TitleFont, fontSize = 22.sp)
                Text("Seals are shown in your copies at the pages given; they are not redrawn here.", color = Dim, fontSize = 12.sp, fontStyle = FontStyle.Italic)
            }
        }
        val ts = tables
        if (ts == null) { item { Text("Opening the books…", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        if (entries.isEmpty()) { item { EmptyEmblem() }; item { Text("No book in this build's database has a spirit table for this number yet.", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        items(entries, key = { it.archiveId }) { e ->
            val shape = RoundedCornerShape(14.dp)
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp).clip(shape).background(Brush.verticalGradient(listOf(Color(0xFF2A1F12), Panel)))
                .border(1.dp, Brush.verticalGradient(listOf(accent.copy(alpha = 0.7f), accent.copy(alpha = 0.15f))), shape).padding(12.dp)) {
                Text(e.book, color = accent, fontFamily = TitleFont, fontSize = 14.sp)
                if (e.name.isNotBlank()) Text("Spelled here: ${e.name}", color = Soft, fontSize = 12.sp, fontStyle = FontStyle.Italic)
                e.fields.forEach { (k, v) -> KV(k, v) }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}
