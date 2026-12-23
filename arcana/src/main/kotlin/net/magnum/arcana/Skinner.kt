package net.magnum.arcana

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*

private val Dim4: androidx.compose.ui.graphics.Color get() = Dim
private val Warn = Color(0xFFE0B05A)
private val SECTIONS = linkedMapOf("All" to "", "A" to "Angels", "H" to "Heavens & astrology", "K" to "Kabbalah", "L" to "Alphabets & scripts",
    "M" to "Magic: planets & spirits", "T" to "Tarot", "N" to "Paths (N)", "R" to "Paths (R)", "S" to "Olympic spirits (S)", "W" to "Hours (W)")
fun agreeMark(a: String) = when (a) { "same" -> "✓ same"; "close" -> "≈ close"; else -> "≠ differs" }
fun agreeColor(a: String) = when (a) { "same" -> Color(0xFF7FC98A); "close" -> Color(0xFFE0C35A); else -> Color(0xFFE07A6A) }
private fun doubtful(status: String) = Regex("verify|doubt|normalised|misread|garbled|low resolution|check", RegexOption.IGNORE_CASE).containsMatchIn(status)

/** Skinner, The Complete Magician's Tables: table list with section filter and search across every cell. */
@Composable
fun SkinnerScreen(core: CoreDb, onBack: () -> Unit, onTable: (String) -> Unit, onDiffs: () -> Unit) {
    val tables = remember { core.skinnerTables() }
    var sec by rememberSaveable { mutableStateOf("All") }
    var query by rememberSaveable { mutableStateOf("") }
    val hits = remember(query) { if (query.length >= 3) core.skinnerSearch(query) else emptyList() }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Complete Magician's Tables", "Skinner 2006 · ${tables.size} tables · ${tables.sumOf { it.third }} cells", onBack = onBack) }
        item { OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("Search every cell (3+ letters)") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(query) { query = "" } }) }
        item { TextButton(onClick = onDiffs, Modifier.padding(horizontal = 8.dp)) { Text("Where Skinner and Liber 777 differ →") } }
        if (query.length >= 3) {
            item { Text("${hits.size}${if (hits.size == 300) "+" else ""} cells", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Dim4, fontSize = 12.sp) }
            items(hits) { h -> Column(Modifier.fillMaxWidth().clickable { onTable(h[0]) }.padding(horizontal = 16.dp, vertical = 6.dp)) {
                Text("${h[0]} · ${h[1]}", color = Gold, fontSize = 12.sp)
                Text("${h[3].ifBlank { "row " + h[2] }} — ${h[4]}", fontSize = 12.sp, color = Dim4)
                Text(h[5], fontSize = 15.sp); Text("p. ${h[6]}", fontSize = 12.sp, color = Dim4) } }
        } else {
            item { LazyRow(Modifier.padding(horizontal = 8.dp)) { items(SECTIONS.keys.toList()) { k ->
                FilterChip(sec == k, { sec = k }, { Text(if (k == "All") "All" else "$k ${SECTIONS[k]}", fontSize = 12.sp) }, Modifier.padding(2.dp)) } } }
            items(tables.filter { sec == "All" || it.first.startsWith(sec) }) { (code, title, n) ->
                Row(Modifier.fillMaxWidth().clickable { onTable(code) }.padding(horizontal = 16.dp, vertical = 9.dp)) {
                    Text(code, Modifier.width(64.dp), color = Gold, fontSize = 14.sp)
                    Column(Modifier.weight(1f)) { Text(title, fontSize = 14.sp); Text("$n cells", fontSize = 12.sp, color = Dim4) }
                }
            }
        }
        item { Text("Skinner, The Complete Magician's Tables (Golden Hoard, 2006; in copyright). Table facts are recorded cell by cell with book pages; long prose cells are shortened or paraphrased; " +
            "harmful workings are omitted. Cells marked ⚠ were corrected from OCR or read from the page image: check against your copy.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim4) }
    }
}

/** One table, one card per row (wide tables read better this way on a phone). */
@Composable
fun SkinnerTableScreen(core: CoreDb, code: String, onBack: () -> Unit) {
    val cells = remember(code) { core.skinnerTable(code) }
    val title = remember(code) { core.skinnerTables().firstOrNull { it.first == code }?.second ?: code }
    val rows = remember(cells) { cells.groupBy { it[0] to it[1] }.toList() }
    val pages = cells.map { it[5] }.filter { it.isNotBlank() }.distinct()
    val cmp = remember(code) { core.xsourceForTable(code).associateBy { it[1] } }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("$code · $title", "${rows.size} rows · book p. ${pages.joinToString(", ")}", onBack = onBack) }
        items(rows) { (k, cs) ->
            Section(k.second.ifBlank { "Row ${k.first}" }) {
                SelectionContainer {
                    Column {
                        cs.forEach { c ->
                            Row(Modifier.padding(vertical = 2.dp)) {
                                Text(c[2], Modifier.width(130.dp), fontSize = 12.sp, color = Dim4)
                                Text(c[3] + if (doubtful(c[6])) " ⚠" else "", fontSize = 14.sp, color = if (c[3].startsWith("(omitted")) Dim4 else Color.Unspecified)
                            }
                        }
                        cmp[k.first]?.let { x ->
                            Row(Modifier.padding(vertical = 2.dp)) {
                                Text("Liber 777 ${x[2]}", Modifier.width(130.dp), fontSize = 12.sp, color = Dim4)
                                Column { Text(x[6], fontSize = 14.sp); Text(agreeMark(x[8]) + " · 777 p. ${x[7]}", fontSize = 12.sp, color = agreeColor(x[8])) }
                            }
                        }
                    }
                }
            }
        }
        item { Text("⚠ marks cells whose reading needed correction or was taken from the page image; the reader's note is kept in the data.", Modifier.padding(14.dp), fontSize = 12.sp, color = Warn) }
    }
}


/** Every Skinner cell whose wording differs from the matching Liber 777 cell: both shown, nothing merged. */
@Composable
fun SourceDiffScreen(core: CoreDb, onBack: () -> Unit, onTable: (String) -> Unit) {
    var which by rememberSaveable { mutableStateOf("differs") }
    val rows = remember(which) { core.xsourceByAgreement(which) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Skinner and Liber 777", "Same column, same row: ${rows.size} ${which} cells", onBack = onBack) }
        item { LazyRow(Modifier.padding(horizontal = 8.dp)) { items(listOf("differs", "close", "same")) { a -> FilterChip(which == a, { which = a }, { Text(agreeMark(a)) }, Modifier.padding(2.dp)) } } }
        items(rows) { x -> Column(Modifier.fillMaxWidth().clickable { onTable(x[0]) }.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text("${x[0]} · row ${x[1]} · 777 col. ${x[2]} ${x[3]}", color = Gold, fontSize = 12.sp)
            Row { Text("Skinner", Modifier.width(70.dp), fontSize = 12.sp, color = Dim4); Text(x[4], fontSize = 14.sp) }
            Row { Text("777", Modifier.width(70.dp), fontSize = 12.sp, color = Dim4); Text(x[6], fontSize = 14.sp) }
            Text("${agreeMark(x[8])} · Skinner p. ${x[5]} · 777 p. ${x[7]}", fontSize = 12.sp, color = agreeColor(x[8])) } }
        item { Text("Skinner is shown first, as your default reference. Agreement is judged on the words only (spelling of abbreviations, ordinals and word order ignored); 'differs' often means a different translation or a different attribution, which is worth reading, not an error by itself.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim4) }
    }
}
