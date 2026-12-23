package net.magnum.suite

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.AngelicWords
import net.magnum.ui.*

/** The Angelic word finder: the owner's two dictionaries side by side, either way round, each row with its book and page. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AngelicWordsScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val clip = LocalClipboardManager.current; val d = remember { runCatching { AngelicWords.load(ctx) }.getOrNull() }
    var q by rememberSaveable { mutableStateOf("") }; var toEnglish by rememberSaveable { mutableStateOf(true) }; var book by rememberSaveable { mutableStateOf("") }; var dee by rememberSaveable { mutableStateOf(false) }; var tables by rememberSaveable { mutableStateOf(false) }
    var calls by rememberSaveable { mutableStateOf(false) }; var callN by rememberSaveable { mutableIntStateOf(1) }; var callBook by rememberSaveable { mutableStateOf("E") }; var picked by rememberSaveable { mutableIntStateOf(-1) }; var aethyr by rememberSaveable { mutableIntStateOf(1) }
    if (d == null) { Column(Modifier.fillMaxSize().statusBarsPadding()) { TopBar("Angelic word finder", "", Gold, back); Text("The dictionaries are not in this build.", Modifier.padding(16.dp), color = Dim) }; return }
    val words = remember(q, toEnglish, book, dee) { if (toEnglish) d.findAngelic(q, book, dee) else emptyList() }; val eng = remember(q, toEnglish, book) { if (!toEnglish) d.findEnglish(q, book) else emptyList<AngelicWords.Phrase>() to emptyList() }
    @Composable fun WordRow(w: AngelicWords.Word) { Column(Modifier.fillMaxWidth().clickable { clip.setText(AnnotatedString(w.word)) }.padding(horizontal = 16.dp, vertical = 7.dp)) {
        Text(w.word, color = Ink, fontSize = 19.sp, fontFamily = TitleFont); val m = d.meaningOf(w)
        if (m.isNotBlank()) Text(m + if (w.meaning.isBlank()) "  (the gloss of ${w.variantOf}, of which this is a variant)" else "", color = Soft, fontSize = 15.sp, lineHeight = 21.sp) else if (w.variantOf.isNotBlank()) Text("A variant of ${w.variantOf}.", color = Soft, fontSize = 15.sp)
        if (w.said.isNotBlank()) Text((if (w.book == "E") "Said, by Leitch: " else "Said, as the book prints it: ") + w.said, color = Gold, fontSize = if (w.book == "E") 16.sp else 14.sp)
        Text(listOfNotNull(d.books[w.book], "p. ${w.page}", AngelicWords.sourceName(w.source, w.book).takeIf { it.isNotBlank() }?.let { "form from $it" }, if (w.book == "E") w.source.takeIf { it.isNotBlank() } else null, if (w.word.contains('*')) "the asterisk is the book's mark for a doubtful form" else null).joinToString(" · "), color = Dim, fontSize = 12.sp, lineHeight = 16.sp) } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Angelic word finder", "Dee's Angelic tongue in your dictionaries, side by side", Gold, back) }
        item { Row(Modifier.padding(horizontal = 12.dp)) { FilterChip(!calls, { calls = false }, { Text("Words") }, Modifier.padding(end = 6.dp)); FilterChip(calls, { calls = true }, { Text("The nineteen Calls") }) } }
        if (calls) {
            item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { (1..19).forEach { n -> FilterChip(callN == n, { callN = n; picked = -1 }, { Text(if (n == 19) "Aethyrs" else "$n") }, Modifier.padding(end = 4.dp)) } }
                Row(Modifier.padding(horizontal = 12.dp)) { listOf("E" to "Leitch's text", "L" to "Laycock's", "V" to "Vinci's").forEach { (b, t) -> FilterChip(callBook == b, { callBook = b; picked = -1 }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
            val c = d.call(callBook, callN)
            if (c == null) item { Text("That Call is not in this build.", Modifier.padding(16.dp), color = Dim) } else { val toks = c.tokens; val under = c.under; val at = c.aethyrAt; val ae = d.aethyrs.firstOrNull { it.n == aethyr }
                if (c.n == 19) item { Text("Name the Aethyr (the Call prints LIL, the first):", Modifier.padding(start = 16.dp, top = 6.dp), color = Dim, fontSize = 12.sp)
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { d.aethyrs.forEach { a -> FilterChip(aethyr == a.n, { aethyr = a.n }, { Text("${a.n} ${a.name.uppercase()}") }, Modifier.padding(end = 4.dp)) } } }
                item { Section(c.name, Gold) { Text("Tap a word to look it up in your dictionaries.", color = Dim, fontSize = 12.sp)
                    FlowRow(Modifier.padding(top = 6.dp)) { toks.forEachIndexed { i, t -> val shown = if (i == at && ae != null && ae.n != 1) t.replace(Regex("(?i)lil"), ae.name.uppercase()) else t
                        Column(Modifier.clickable { picked = if (picked == i) -1 else i }.padding(end = 9.dp, bottom = 7.dp)) { Text(shown, color = if (i == picked || (i == at && ae != null && ae.n != 1)) Gold else Ink, fontSize = 19.sp, fontFamily = TitleFont)
                            under.getOrNull(i)?.takeIf { it.isNotBlank() }?.let { Text(it, color = Dim, fontSize = 11.sp) } } } }
                    if (c.n == 19 && ae != null && ae.n != 1) Text("${ae.name.uppercase()} is set where the book prints LIL: Laycock names it the Aethyr numbered ${ae.n} (p. ${ae.page}). The English below is as printed, for the first.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp)
                    Text("${d.books[c.book]}, p. ${c.page}. Dee's Angelic text of 1584 as this edition prints it." + (if (c.book == "E") " Leitch numbers the Call of the Aethyrs Key 30." else ""), color = Dim, fontSize = 12.sp) } }
                if (picked in toks.indices) { val hits = if (picked == at && c.n == 19) emptyList() else d.lookup(toks[picked], c.book)
                    item { Text(if (picked == at && c.n == 19) "This is the place of the Aethyr's name." else if (hits.isEmpty()) "Neither dictionary lists “${toks[picked].trim(',', ';', '.', ':', '!', '?', '(', ')')}” as a headword in this form. It may be a joined or divided form: try its first letters under Words." else "“${toks[picked].trim(',', ';', '.', ':', '!', '?', '(', ')')}” in your dictionaries", Modifier.padding(start = 16.dp, top = 8.dp, end = 16.dp), color = Gold, fontSize = 14.sp) }
                    items(hits) { WordRow(it) } }
                item { Section("In English", Gold) { Text(c.prose, color = Soft, fontSize = 15.sp, lineHeight = 22.sp); Text(when (c.book) { "E" -> "Dee's English as Leitch sets it beside each word."; "L" -> "Dee's own translation, lightly modernised in Laycock's edition."; else -> "Dee's own translation as Vinci prints it." }, color = Dim, fontSize = 12.sp) } } }
        } else {
            item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text(if (toEnglish) "An Angelic word, or its first letters" else "An English word") }, singleLine = true) }
            item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp)) { FilterChip(toEnglish, { toEnglish = true }, { Text("Angelic to English") }, Modifier.padding(end = 6.dp)); FilterChip(!toEnglish, { toEnglish = false }, { Text("English to Angelic") }, Modifier.padding(end = 6.dp))
                FilterChip(book == "", { book = "" }, { Text("All books") }, Modifier.padding(end = 6.dp)); FilterChip(book == "E", { book = "E"; dee = false }, { Text("Leitch") }, Modifier.padding(end = 6.dp)); FilterChip(book == "L", { book = "L" }, { Text("Laycock") }, Modifier.padding(end = 6.dp)); FilterChip(book == "V", { book = "V"; dee = false }, { Text("Vinci") }, Modifier.padding(end = 6.dp))
                if (toEnglish) FilterChip(dee, { dee = !dee; if (dee) book = "L" }, { Text("Dee's forms only") }) } }
            if (q.isBlank()) item { Text("${d.words.size} words and ${d.phrases.size} English entries from three books, Leitch first. Type to search; tap a word to copy it. U and V, I and Y, J and G, K and C are found together, as Laycock files them (p. 78); the word is always shown as its book prints it.", Modifier.padding(16.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
            else if (toEnglish) { if (words.isEmpty()) item { Text("None of the books has a word like that.", Modifier.padding(16.dp), color = Dim) } else items(words) { WordRow(it) } }
            else { if (eng.first.isEmpty() && eng.second.isEmpty()) item { Text("No English index or gloss holds that word.", Modifier.padding(16.dp), color = Dim) }
                if (eng.first.isNotEmpty()) item { Text("In the books' own English indexes", Modifier.padding(start = 16.dp, top = 10.dp), color = Gold, fontSize = 14.sp) }
                items(eng.first) { p -> Column(Modifier.fillMaxWidth().clickable { clip.setText(AnnotatedString(p.angelic)) }.padding(horizontal = 16.dp, vertical = 6.dp)) { Text(p.angelic, color = Ink, fontSize = 18.sp, fontFamily = TitleFont); Text(p.english, color = Soft, fontSize = 15.sp); Text("${d.books[p.book]} · p. ${p.page}", color = Dim, fontSize = 12.sp) } }
                if (eng.second.isNotEmpty()) item { Text("In the glosses", Modifier.padding(start = 16.dp, top = 10.dp), color = Gold, fontSize = 14.sp) }
                items(eng.second) { WordRow(it) } }
        }
        item { Text(if (tables) "Hide the letters and numbers" else "The letters and the numbers", Modifier.clickable { tables = !tables }.padding(16.dp), color = Gold, fontSize = 15.sp) }
        if (tables) { item { Section("The 21 letters, by name", Gold) { Text("Each book's names for the letters, with the English letter. The books differ on five names; Vinci's come from a plate that reads poorly in your copy, so treat his as unconfirmed.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp)
                d.letters.groupBy { it.book }.forEach { (b, l) -> Text(d.books[b].orEmpty() + ", p. ${l.first().page}", Modifier.padding(top = 8.dp), color = Gold, fontSize = 13.sp); Text(l.joinToString("   ") { "${it.name} = ${it.value}" }, color = Ink, fontSize = 14.sp, lineHeight = 22.sp) } } }
            item { Section("Number words", Gold) { d.numbers.forEach { Text("${it.value}: ${it.words}", color = Ink, fontSize = 14.sp) }; Text("Laycock, p. ${d.numbers.firstOrNull()?.page.orEmpty()}. In Call 15 his English reads 6379 while his own list gives darg as 6739 (pp. 55, 272); both are his print.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } } }
        item { Text("Laycock's dictionary was read by machine from a scan and then proofread once against the page images (255 corrections). Leitch's words and pronunciations were checked against his pages; his glosses were cleaned from a scan and not all checked. Check a word against the page before it goes on anything you make. No pronunciation is built here; one is shown only where a book prints it, Leitch's first by your choice, then Laycock's; Vinci gives rules, not readings. Laycock reads z as in zoo with some letters silent; Vinci says zood and sounds every letter (pp. 56, 77; Vinci pp. 81-88).", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
