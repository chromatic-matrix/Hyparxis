package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.os.VibrationEffect
import android.os.Vibrator
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.LedgerEntry
import net.magnum.core.Recitation
import net.magnum.core.UserDb

/** Daily recitations: your list with counts, a tap counter for each sitting, and the day's progress. */
@Composable
fun RecitationScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current; val store = remember { Recitation.Store(ctx) }
    var tick by remember { mutableIntStateOf(0) }
    var counting by remember { mutableStateOf<Recitation.Item?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }; var browsing by rememberSaveable { mutableStateOf(false) }
    var t by rememberSaveable { mutableStateOf("") }; var x by rememberSaveable { mutableStateOf("") }; var n by rememberSaveable { mutableStateOf("7") }; var src by rememberSaveable { mutableStateOf("") }; var w by remember { mutableStateOf(Recitation.When.ANY) }
    var q by rememberSaveable { mutableStateOf("") }; val books = remember { booksRecitations(ctx) }
    counting?.let { it -> Counter(it, accent, { store.complete(it.id); UserDb(ctx).add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Recitation", it.title, "${it.count}×", "", it.source, "")); counting = null; tick++ }) { counting = null }; return }
    val items = remember(tick) { store.items() }; val streak = remember(tick) { store.streak() }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Daily recitations", "Litanies, psalms, names and calls, with their counts", accent, onBack) }
        item { Text(if (items.isEmpty()) "Add the recitations you keep, with the count your source gives." else "Today: ${items.count { store.done(it.id) >= Recitation.sittings(it) }} of ${items.size} complete · $streak day${if (streak == 1) "" else "s"} in a row",
            Modifier.padding(horizontal = 16.dp), color = accent) }
        items(items.size) { k -> val i = items[k]; val d = store.done(i.id); val need = Recitation.sittings(i)
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).clickable { counting = i }) { Text(i.title, color = if (d >= need) accent else Ink)
                    Text("${i.count}× · ${i.`when`.label}" + (if (need > 1) " · $d of $need sittings" else if (d >= 1) " · done" else "") + (if (i.source.isNotBlank()) " · ${i.source}" else ""), fontSize = 12.sp, color = Dim) }
                TextButton({ counting = i }) { Text("Begin") }; TextButton({ store.remove(i.id); tick++ }) { Text("✕") } } }
        item { TextButton({ adding = !adding }, Modifier.padding(horizontal = 12.dp)) { Text(if (adding) "Cancel" else "Add a recitation") } }
        if (adding) item {
            Column(Modifier.padding(horizontal = 16.dp)) {
                OutlinedTextField(t, { t = it }, Modifier.fillMaxWidth(), label = { Text("Name (e.g. Ayat al-Kursi, Psalm 23, the First Key)") })
                OutlinedTextField(x, { x = it }, Modifier.fillMaxWidth(), label = { Text("Words (optional; shown while counting)") }, minLines = 2)
                Row { OutlinedTextField(n, { n = it.filter(Char::isDigit) }, Modifier.width(110.dp), label = { Text("Times") }); Spacer(Modifier.width(8.dp))
                    OutlinedTextField(src, { src = it }, Modifier.weight(1f), label = { Text("Source and page") }) }
                @OptIn(ExperimentalLayoutApi::class) FlowRow { Recitation.When.values().forEach { v -> FilterChip(w == v, { w = v }, { Text(v.label) }, Modifier.padding(2.dp)) } }
                Button({ if (t.isNotBlank()) { store.add(Recitation.Item(System.currentTimeMillis(), t.trim(), x.trim(), n.toIntOrNull() ?: 1, w, src.trim())); adding = false; t = ""; x = ""; n = "7"; src = ""; w = Recitation.When.ANY; tick++ } }) { Text("Save") } } }
        item { TextButton({ browsing = !browsing }, Modifier.padding(horizontal = 12.dp)) { Text(if (browsing) "Hide the books' recitations" else "From the books (${books.size})") } }
        if (browsing) {
            item { Column(Modifier.padding(horizontal = 16.dp)) { Text("Each count is the one the book states, with the sentence it comes from. Check the page before relying on it.", fontSize = 12.sp, color = Dim)
                OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), label = { Text("Search name, book or words") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) } }
            val shown = books.filter { q.isBlank() || (it.name + " " + it.book + " " + it.context).contains(q.trim(), ignoreCase = true) }.take(150)
            items(shown.size) { k -> val b = shown[k]
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text("${b.name} · ${b.count}×", color = Ink)
                    Text(b.context, fontSize = 12.sp, color = Dim)
                    Text(b.book.take(60) + (if (b.page.isNotBlank()) ", p. ${b.page}" else ""), fontSize = 12.sp, color = Dim)
                    if (b.flag.isNotBlank()) Text(b.flag, fontSize = 12.sp, color = Warn)
                    TextButton({ t = b.name; n = b.count.toString(); w = runCatching { Recitation.When.valueOf(b.`when`) }.getOrDefault(Recitation.When.ANY)
                        src = b.book.substringBefore(":").take(40) + (if (b.page.isNotBlank()) ", p. ${b.page}" else ""); x = ""; adding = true; browsing = false }) { Text("Use this") } } }
        }
    }
}

/** One recitation a mined book prescribes, with the count it states (assets/recitations_books.json, made by tools/gen_recitations.py). */
data class BookRecitation(val book: String, val name: String, val count: Int, val `when`: String, val context: String, val page: String, val flag: String)

/** Reads assets/recitations_books.json; a missing or damaged file gives an empty list. */
fun booksRecitations(ctx: android.content.Context): List<BookRecitation> = runCatching {
    val a = org.json.JSONObject(ctx.assets.open("recitations_books.json").bufferedReader().use { it.readText() }).getJSONArray("items")
    (0 until a.length()).map { val o = a.getJSONObject(it); BookRecitation(o.optString("book"), o.optString("name"), o.optInt("count", 1), o.optString("when", "ANY"), o.optString("context"), o.optString("page"), o.optString("flag")) }
}.getOrDefault(emptyList()) + The144.all(ctx).flatMap { p -> listOf(
    BookRecitation(The144.SOURCE, "Psalm verse of ${p.shem}: ${p.psalm}", 3, "ANY", "Chanted three times before gazing into the angel's seal (pair ${p.n})", p.shemPage.toString(), ""),
    BookRecitation(The144.SOURCE, "Enn of ${p.goetia}: ${p.enn}", 3, "ANY", "Chanted three times before gazing into the spirit's seal (pair ${p.n})", p.goetiaPage.toString(), "")) }

@Composable
private fun Counter(i: Recitation.Item, accent: Color, done: () -> Unit, back: () -> Unit) {
    val ctx = LocalContext.current; var c by remember { mutableIntStateOf(0) }
    val vib = remember { ctx.getSystemService(Vibrator::class.java) }
    fun buzz(ms: Long) = runCatching { vib?.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE)) }
    Column(Modifier.fillMaxSize()) {
        TopBar(i.title, "${i.count}× · tap anywhere below", accent, back)
        if (i.text.isNotBlank()) Text(i.text, Modifier.padding(16.dp), fontSize = 18.sp, textAlign = TextAlign.Center, lineHeight = 26.sp)
        Box(Modifier.fillMaxWidth().weight(1f).clickable { if (c < i.count) { c++; if (c == i.count) { buzz(400); done() } else buzz(if (c % 33 == 0) 120 else 20) } }, contentAlignment = Alignment.Center) {
            Box(Modifier.size(220.dp).background(accent.copy(alpha = 0.15f), CircleShape), contentAlignment = Alignment.Center) {
                Text("$c", fontSize = 72.sp, color = accent); Text("of ${i.count}", Modifier.align(Alignment.BottomCenter).padding(bottom = 30.dp), fontSize = 14.sp, color = Dim) } }
        Row(Modifier.padding(12.dp)) { TextButton({ if (c > 0) c-- }) { Text("Undo one") }; TextButton({ c = 0 }) { Text("Restart") } }
    }
}
