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
@Composable
fun AngelicWordsScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val clip = LocalClipboardManager.current; val d = remember { runCatching { AngelicWords.load(ctx) }.getOrNull() }
    var q by rememberSaveable { mutableStateOf("") }; var toEnglish by rememberSaveable { mutableStateOf(true) }; var book by rememberSaveable { mutableStateOf("") }; var dee by rememberSaveable { mutableStateOf(false) }; var tables by rememberSaveable { mutableStateOf(false) }
    if (d == null) { Column(Modifier.fillMaxSize().statusBarsPadding()) { TopBar("Angelic word finder", "", Gold, back); Text("The dictionaries are not in this build.", Modifier.padding(16.dp), color = Dim) }; return }
    val words = remember(q, toEnglish, book, dee) { if (toEnglish) d.findAngelic(q, book, dee) else emptyList() }; val eng = remember(q, toEnglish, book) { if (!toEnglish) d.findEnglish(q, book) else emptyList<AngelicWords.Phrase>() to emptyList() }
    @Composable fun WordRow(w: AngelicWords.Word) { Column(Modifier.fillMaxWidth().clickable { clip.setText(AnnotatedString(w.word)) }.padding(horizontal = 16.dp, vertical = 7.dp)) {
        Text(w.word, color = Ink, fontSize = 19.sp, fontFamily = TitleFont); val m = d.meaningOf(w)
        if (m.isNotBlank()) Text(m + if (w.meaning.isBlank()) "  (the gloss of ${w.variantOf}, of which this is a variant)" else "", color = Soft, fontSize = 15.sp, lineHeight = 21.sp) else if (w.variantOf.isNotBlank()) Text("A variant of ${w.variantOf}.", color = Soft, fontSize = 15.sp)
        if (w.said.isNotBlank()) Text("Said, as the book prints it: ${w.said}", color = Gold, fontSize = 14.sp)
        Text(listOfNotNull(d.books[w.book], "p. ${w.page}", AngelicWords.sourceName(w.source, w.book).takeIf { it.isNotBlank() }?.let { "form from $it" }, if (w.word.contains('*')) "the asterisk is the book's mark for a doubtful form" else null).joinToString(" · "), color = Dim, fontSize = 12.sp, lineHeight = 16.sp) } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Angelic word finder", "Dee's Angelic tongue in your two dictionaries, side by side", Gold, back) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text(if (toEnglish) "An Angelic word, or its first letters" else "An English word") }, singleLine = true) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp)) { FilterChip(toEnglish, { toEnglish = true }, { Text("Angelic to English") }, Modifier.padding(end = 6.dp)); FilterChip(!toEnglish, { toEnglish = false }, { Text("English to Angelic") }, Modifier.padding(end = 6.dp))
            FilterChip(book == "", { book = "" }, { Text("Both books") }, Modifier.padding(end = 6.dp)); FilterChip(book == "L", { book = "L" }, { Text("Laycock") }, Modifier.padding(end = 6.dp)); FilterChip(book == "V", { book = "V"; dee = false }, { Text("Vinci") }, Modifier.padding(end = 6.dp))
            if (toEnglish) FilterChip(dee, { dee = !dee; if (dee) book = "L" }, { Text("Dee's forms only") }) } }
        if (q.isBlank()) item { Text("${d.words.size} words and ${d.phrases.size} English entries from two books. Type to search; tap a word to copy it. U and V, I and Y, J and G, K and C are found together, as Laycock files them (p. 78); the word is always shown as its book prints it.", Modifier.padding(16.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        else if (toEnglish) { if (words.isEmpty()) item { Text("Neither book has a word like that.", Modifier.padding(16.dp), color = Dim) } else items(words) { WordRow(it) } }
        else { if (eng.first.isEmpty() && eng.second.isEmpty()) item { Text("Neither book's English index or glosses hold that word.", Modifier.padding(16.dp), color = Dim) }
            if (eng.first.isNotEmpty()) item { Text("In the books' own English indexes", Modifier.padding(start = 16.dp, top = 10.dp), color = Gold, fontSize = 14.sp) }
            items(eng.first) { p -> Column(Modifier.fillMaxWidth().clickable { clip.setText(AnnotatedString(p.angelic)) }.padding(horizontal = 16.dp, vertical = 6.dp)) { Text(p.angelic, color = Ink, fontSize = 18.sp, fontFamily = TitleFont); Text(p.english, color = Soft, fontSize = 15.sp); Text("${d.books[p.book]} · p. ${p.page}", color = Dim, fontSize = 12.sp) } }
            if (eng.second.isNotEmpty()) item { Text("In the glosses", Modifier.padding(start = 16.dp, top = 10.dp), color = Gold, fontSize = 14.sp) }
            items(eng.second) { WordRow(it) } }
        item { Text(if (tables) "Hide the letters and numbers" else "The letters and the numbers", Modifier.clickable { tables = !tables }.padding(16.dp), color = Gold, fontSize = 15.sp) }
        if (tables) { item { Section("The 21 letters, by name", Gold) { Text("Each book's names for the letters, with the English letter. The books differ on five names; Vinci's come from a plate that reads poorly in your copy, so treat his as unconfirmed.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp)
                d.letters.groupBy { it.book }.forEach { (b, l) -> Text(d.books[b].orEmpty() + ", p. ${l.first().page}", Modifier.padding(top = 8.dp), color = Gold, fontSize = 13.sp); Text(l.joinToString("   ") { "${it.name} = ${it.value}" }, color = Ink, fontSize = 14.sp, lineHeight = 22.sp) } } }
            item { Section("Number words", Gold) { d.numbers.forEach { Text("${it.value}: ${it.words}", color = Ink, fontSize = 14.sp) }; Text("Laycock, p. ${d.numbers.firstOrNull()?.page.orEmpty()}. In Call 15 his English reads 6379 while his own list gives darg as 6739 (pp. 55, 272); both are his print.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } } }
        item { Text("The glosses of Laycock's book were read by machine from a scan and have not been proofread row by row: check a word against the page before it goes on anything you make. No pronunciation is built here; one is shown only where the book prints it. Laycock reads z as in zoo with some letters silent; Vinci says zood and sounds every letter (pp. 56, 77; Vinci pp. 81-88).", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
