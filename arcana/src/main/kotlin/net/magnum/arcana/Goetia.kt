package net.magnum.arcana

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*

private val DimG: androidx.compose.ui.graphics.Color get() = Dim
private val Paper = Color(0xFFFDFAF2)
/** Verification fields recorded for one printed seal (tools/extract_goetia.py, 2026-11-23). */
private data class SealCheck(val rim: String, val fig: String, val image: Int, val lowres: Boolean, val note: String)
private fun sealChecks(json: String): List<SealCheck> = runCatching { org.json.JSONArray(json).let { a -> (0 until a.length()).map { a.getJSONObject(it).let { o ->
    SealCheck(o.optString("rim"), if (o.isNull("plate_fig")) "not visible" else o.optInt("plate_fig").toString(), o.optInt("image"), o.optBoolean("lowres"), o.optString("note")) } } } }.getOrDefault(emptyList())
private fun sealFiles(json: String): List<Pair<String, Int>> = runCatching { org.json.JSONArray(json).let { a -> (0 until a.length()).map { a.getJSONObject(it).let { o -> o.getString("file") to o.getInt("pdf_page") } } } }.getOrDefault(emptyList())

/** The 72 spirits of the Goetia: a grid of their printed seals. */
@Composable
fun GoetiaScreen(core: CoreDb, onBack: () -> Unit, onSpirit: (Int) -> Unit) {
    val all by produceState(emptyList<List<String>>(), core) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { core.goetia() }.getOrDefault(emptyList()) } }   // off the main thread (D-13)
    var q by rememberSaveable { mutableStateOf("") }
    val shown = all.filter { q.isBlank() || it[1].contains(q, true) || it[0] == q.trim() }
    LazyVerticalGrid(GridCells.Adaptive(104.dp), contentPadding = PaddingValues(8.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) { TopBar("Goetia · the 72 seals", "Mathers and Crowley, 1904 · Skinner's tables", onBack = onBack) }
        item(span = { GridItemSpan(maxLineSpan) }) { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), label = { Text("Name or number") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
        items(shown, key = { it[0] }) { s ->
            Column(Modifier.padding(4.dp).clickable { onSpirit(s[0].toInt()) }, horizontalAlignment = Alignment.CenterHorizontally) {
                sealFiles(s[3]).firstOrNull()?.let { (f, _) -> Box(Modifier.background(Paper, RoundedCornerShape(50)).padding(3.dp)) { CardImage(f, false, 92.dp, 2, onClick = { onSpirit(s[0].toInt()) }) } }
                Text("${s[0]}. ${s[1].substringBefore(",").substringBefore(" or ")}", fontSize = 12.sp, maxLines = 1)
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) { Text("Seals from the 1904 edition (public domain), matched to each spirit by the name read around each rim and checked against the headings on the same page. Seven spirits have two printed seals (A and B in printed order).", Modifier.padding(10.dp), fontSize = 12.sp, color = DimG) }
    }
}

/** One spirit: printed seal(s), Skinner's table entries first (the preferred correspondence source), then Mathers' text as printed. */
@Composable
fun GoetiaSpirit(core: CoreDb, n: Int, onBack: () -> Unit, onEntity: (String) -> Unit = {}) {
    // off the main thread (D-13): the page appears when its rows are read
    val sp by produceState<Pair<List<String>?, List<List<String>>>?>(null, n) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { core.goetia().firstOrNull { it[0] == n.toString() } to core.skinnerGoetia(n) }.getOrNull() } }
    val s = sp?.first ?: return
    val sk = sp?.second ?: emptyList()
    val seals = sealFiles(s[3])
    val checks = remember(n) { sealChecks(s[3]) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("$n. ${s[1].substringBefore(",")}", s[1].substringAfter(", ", "").ifBlank { "Goetia" }, onBack = onBack) }
        item { net.magnum.ui.FlowPicture("vis__goetia-%02d".format(n), height = 420.dp) }
        item { net.magnum.ui.FlowPicture("vis__goetia2-%02d".format(n), height = 420.dp) }
        item { net.magnum.ui.FlowPicture("spirit__%02d".format(n), height = 340.dp) }
        item { LazyRow(Modifier.padding(8.dp)) { items(seals.size) { i -> val (f, pg) = seals[i]
            Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.background(Paper, RoundedCornerShape(50)).padding(6.dp)) { CardImage(f, false, 230.dp, 1) }
                Text(if (seals.size > 1) "Seal ${if (i == 0) "A" else "B"} as printed · pdf p. $pg" else "Seal as printed · pdf p. $pg", fontSize = 12.sp, color = DimG)
                checks.getOrNull(i)?.let { c -> if (c.rim.isNotBlank()) Text("Rim reads ${c.rim} · plate fig. ${c.fig}" + (if (c.lowres) " · low-res in source" else ""), fontSize = 12.sp, color = DimG)
                    if (c.note.isNotBlank()) Text(c.note, Modifier.width(230.dp), fontSize = 12.sp, color = DimG) } } } } }
        item { val ctx = androidx.compose.ui.platform.LocalContext.current
            net.magnum.ui.The144.byNumber(ctx, n)?.let { p -> net.magnum.ui.The144Section(p, false, Color(0xFFC9A45C)) { shemEntityId(core, p.n)?.let(onEntity) } } }
        item { Text("Verified: the rim name matches the spirit's name or a spelling in its text, and the spirit's heading is printed on the same pdf page. Image order alone was not used.", Modifier.padding(horizontal = 12.dp), fontSize = 12.sp, color = DimG) }
        if (sk.isNotEmpty()) item { Section("Skinner, Complete Magician's Tables") {
            SelectionContainer { Column { sk.forEach { c -> Row(Modifier.padding(vertical = 2.dp)) {
                Text(c[1], Modifier.width(140.dp), fontSize = 12.sp, color = DimG)
                Text(c[2] + if (Regex("image|OCR drop|doubt|normalis", RegexOption.IGNORE_CASE).containsMatchIn(c[4])) " ⚠" else "", fontSize = 14.sp) } } } }
            Text("Tables ${sk.map { it[0] }.distinct().joinToString(", ")}, p. ${sk.map { it[3] }.distinct().joinToString(", ")}. ⚠ = read from the page image or corrected from OCR; harmful offices are omitted.", fontSize = 12.sp, color = DimG)
        } }
        item { Section("The Goetia (1904)") {
            SelectionContainer { Text(s[2], fontSize = 15.sp, lineHeight = 22.sp, fontFamily = BookFont) }
            Text("Mathers' translation as printed (public domain). Historical text: descriptions of offices are not instructions.", fontSize = 12.sp, color = DimG)
        } }
    }
}
