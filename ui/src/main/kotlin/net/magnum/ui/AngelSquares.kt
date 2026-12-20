package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.CoreDb

/** One name-valued square drawn as a grid; elements and sizes as chips. */
@Composable
fun SquareGrid(g: List<List<Int>>, accent: Color) {
    val n = g.size; val cell = (300 / n).coerceIn(28, 64)
    Column(Modifier.horizontalScroll(rememberScrollState()).padding(6.dp).border(1.dp, accent.copy(alpha = 0.6f))) {
        g.forEach { row -> Row { row.forEach { v -> Box(Modifier.size(cell.dp).border(0.5.dp, accent.copy(alpha = 0.25f)).background(accent.copy(alpha = 0.06f)), contentAlignment = Alignment.Center) {
            Text(v.toString(), fontSize = (if (n >= 9) 10 else if (n >= 7) 12 else 15).sp, fontFamily = FontFamily.Monospace, color = Ink) } } } }
    }
}

@Composable
fun SquarePicker(sq: List<CoreDb.Square>, accent: Color) {
    if (sq.isEmpty()) return
    val sizes = sq.map { it.n }.distinct(); var n by remember(sq) { mutableIntStateOf(sizes.first()) }
    val els = sq.filter { it.n == n }.map { it.element }.distinct(); var el by remember(sq, n) { mutableStateOf(els.firstOrNull() ?: "") }
    Row(Modifier.horizontalScroll(rememberScrollState())) { sizes.forEach { s -> FilterChip(n == s, { n = s }, { Text("${s}×$s") }, Modifier.padding(2.dp)) } }
    Row { els.forEach { e -> FilterChip(el == e, { el = e }, { Text(e.ifBlank { "—" }) }, Modifier.padding(2.dp)) } }
    sq.firstOrNull { it.n == n && it.element == el }?.let { s ->
        SquareGrid(s.grid, accent)
        Text((if (s.ok) "✓ every row, column and diagonal sums to ${s.sum}" else "✗ does not sum as printed (kept as printed)") + " · pdf ${s.page}", fontSize = 12.sp, color = if (s.ok) accent else Warn)
        if (s.note.isNotBlank()) Text(s.note, fontSize = 12.sp, color = Dim)
    }
}

/** Browser for Nineveh Shadrach's Occult Encyclopedia of Magic Squares (PLM-0024): 183 beings, every size 3–10 in four elemental versions. */
@Composable
fun AngelSquaresScreen(core: CoreDb, accent: Color, onBack: () -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }; var sel by remember { mutableStateOf<String?>(null) }
    val ents = remember { core.squareEntities() }
    val e = sel
    if (e != null) {
        androidx.activity.compose.BackHandler { sel = null }
        val sq = remember(e) { core.squares(e) }
        LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
            item { TopBar(e, "${sq.firstOrNull()?.role ?: ""} · value ${sq.firstOrNull()?.value ?: ""}", accent) { sel = null } }
            item { Section("Squares", accent) { SquarePicker(sq, accent) } }
            item { Text("Numbers as printed in Nineveh Shadrach, Occult Encyclopedia of Magic Squares (data, re-checked by the app). Elements in the book's own order Fire–Earth–Air–Water. The book gives no tracing method; sigils are not drawn here.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
        }
        return
    }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Angel squares", "Shadrach · ${ents.size} beings · name-valued squares", accent, onBack) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), label = { Text("Search a name or role") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
        items(ents.filter { q.isBlank() || it.first.contains(q, true) || it.second.contains(q, true) }) { (name, role, v) ->
            Column(Modifier.fillMaxWidth().clickable { sel = name }.padding(horizontal = 16.dp, vertical = 8.dp)) { Text("$name ($v)", fontSize = 15.sp, color = Ink); Text(role, fontSize = 12.sp, color = Dim) } }
    }
}
