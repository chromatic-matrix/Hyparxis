package net.magnum.suite

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Folk
import net.magnum.ui.*

/** Old lore from Grimm: what was believed and done, by season and by kind. Lore only (owner, 24 Dec 2026). */
@Composable
fun FolkScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { runCatching { Folk.load(ctx) }.getOrNull() }; var tab by rememberSaveable { mutableIntStateOf(0) }; var q by rememberSaveable { mutableStateOf("") }
    val today = remember { java.time.LocalDate.now() }; val kinds = listOf("", "superstition", "charm", "custom", "herb")
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Old lore", if (d == null) "Grimm, Teutonic Mythology" else "${d.rows.size} beliefs, charms and customs from Grimm", Gold, back) }
        if (d == null) { item { Text("The lore file could not be opened.", Modifier.padding(16.dp), color = Soft) }; return@LazyColumn }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("Of this season", "Superstitions", "Charms and rites", "Customs", "Herbs and stones").forEachIndexed { i, t -> FilterChip(tab == i, { tab = i }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
        item { Text("This is lore: what Jacob Grimm gathered of what people in German and northern lands once believed and did, from sermons, law books, manuscripts and country custom. It is shown as he reports it, the dark with the light. It is not a reading about anyone, not a remedy, and none of it is built into your rites. Old words come from a scan and are not letter-checked unless a line says so.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) }
        val rows = if (tab == 0) d.onDay(today) else d.find(kinds[tab], q)
        if (tab == 0) item { val s = d.seasonsOn(today); Text(if (s.isEmpty()) "No feast that the lore names falls on today. The seasons it knows: " + d.seasons.joinToString(", ") { it.label } + "." else "Today falls in: " + s.joinToString(", ") { d.seasons[it].label } + ". ${rows.size} pieces of lore name this season.", Modifier.padding(16.dp, 4.dp), color = Gold, fontSize = 14.sp, lineHeight = 20.sp) }
        else item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 4.dp), label = { Text("Find in this list") }, singleLine = true); Text("${rows.size} found", Modifier.padding(16.dp, 2.dp), color = Dim, fontSize = 12.sp) }
        items(rows.take(400), key = { it.kind + it.book + it.title + it.page + it.text.hashCode() }) { r -> FolkRow(d, r) }
        if (rows.size > 400) item { Text("Showing the first 400 of ${rows.size}; narrow the search to see the rest.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun FolkRow(d: Folk.Data, r: Folk.Row) { Column(Modifier.fillMaxWidth().padding(16.dp, 7.dp)) {
    Text(if (r.kind == "superstition") r.text else r.title, color = Ink, fontSize = 15.sp, lineHeight = 22.sp)
    if (r.kind != "superstition" && r.text.isNotBlank()) Text(r.text, Modifier.padding(top = 2.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp)
    r.steps.forEach { Text("• $it", color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
    r.words.forEach { Text(it, Modifier.padding(top = 3.dp, start = 10.dp), color = Gold, fontSize = 14.sp, lineHeight = 21.sp) }
    if (r.words.isNotEmpty()) Text(if (r.wordsChecked) "Words checked against the page image." else "Words as the scan gives them; not letter-checked against the page.", color = Dim, fontSize = 11.sp)
    if (r.flags.isNotBlank()) Text("Marked: ${r.flags}. Kept as the book reports it; not to be done.", color = Gold, fontSize = 12.sp, lineHeight = 17.sp)
    Text(listOf(if (r.kind == "superstition") r.title else "", r.source, d.source(r)).filter { it.isNotBlank() }.joinToString("  ·  "), Modifier.padding(top = 2.dp), color = Dim, fontSize = 11.sp, lineHeight = 16.sp) } }
