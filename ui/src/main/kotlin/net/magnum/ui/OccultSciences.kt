package net.magnum.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb

/** The Encyclopedia of Occult Sciences (anonymous compiler, intro. M. C. Poinsot; record ARCHIVE-BOOK-REF-0009; paraphrased). */
const val OCCULT_SCIENCES_ID = "ARCHIVE-BOOK-REF-0009"
/** J. A. Halloran, Sumerian Lexicon v3.0 (1999; record ARCHIVE-BOOK-REF-0014; headwords as printed, glosses in our words). */
const val SUMERIAN_ID = "ARCHIVE-BOOK-REF-0014"

private fun CoreDb.BookTable.col(vararg names: String): Int = names.firstNotNullOfOrNull { n -> cols.indexOfFirst { it.equals(n, true) }.takeIf { it >= 0 } } ?: -1
private fun List<String>.at(k: Int) = if (k in indices) this[k].trim() else ""

/** One article: headword, the art it belongs to (astrology, chiromancy…), a summary in our words, its key points and page. */
data class OccArticle(val headword: String, val field: String, val summary: String, val points: String, val page: String) {
    val art: String
        get() = this.field.substringBefore(';').trim().replaceFirstChar { it.uppercase() }
    val withheld: Boolean
        get() = summary.contains("withheld per policy", true)
}
/** A rule the book gives as a calculation (weekday from a date, name numbers…): as printed, with the book's own example. */
data class OccRule(val name: String, val inputs: String, val procedure: String, val output: String, val example: String, val page: String)

fun occArticles(t: CoreDb.BookTable): List<OccArticle> {
    val h = t.col("headword", "title"); val f = t.col("field"); val s = t.col("summary"); val k = t.col("key_points"); val p = t.col("page")
    return t.rows.map { r -> OccArticle(r.at(h), r.at(f), r.at(s), r.at(k), r.at(p)) }.filter { it.headword.isNotBlank() }
}
fun occRules(t: CoreDb.BookTable): List<OccRule> {
    val n = t.col("name"); val i = t.col("inputs"); val pr = t.col("procedure"); val o = t.col("output"); val e = t.col("example"); val p = t.col("page")
    return t.rows.map { r -> OccRule(r.at(n), r.at(i), r.at(pr), r.at(o), r.at(e), r.at(p)) }.filter { it.name.isNotBlank() }
}

/**
 * The divinatory arts of the Encyclopedia of Occult Sciences: every article by art (astrology, physiognomy, palmistry,
 * handwriting, cards, dreams, low magic, alchemy, Kabbalah, numbers, tarot…), searchable, and the book's calculation rules
 * with its worked examples, flagged where the examples do not reproduce. Withheld passages show title and page only.
 */
@Composable
fun OccultSciencesScreen(accent: Color = Color(0xFFB9A3E0), onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val data by produceState<Pair<List<OccArticle>, List<OccRule>>?>(null) { value = withContext(Dispatchers.IO) { runCatching {
        val ts = CoreDb.get(ctx).bookTables(OCCULT_SCIENCES_ID)
        (ts.firstOrNull { it.title == "Articles" }?.let { occArticles(it) } ?: emptyList()) to (ts.firstOrNull { it.title == "Computable rules" }?.let { occRules(it) } ?: emptyList())
    }.getOrDefault(emptyList<OccArticle>() to emptyList()) } }
    var q by rememberSaveable { mutableStateOf("") }
    var art by rememberSaveable { mutableStateOf<String?>(null) }
    var rules by rememberSaveable { mutableStateOf(false) }
    val arts = remember(data) { data?.first?.groupingBy { it.art }?.eachCount()?.toList()?.sortedByDescending { it.second } ?: emptyList() }
    val shown = remember(data, q, art) { data?.first?.filter { a -> (art == null || a.art == art) &&
        (q.isBlank() || a.headword.contains(q, true) || a.summary.contains(q, true) || a.points.contains(q, true)) } ?: emptyList() }
    val shownRules = remember(data, q) { data?.second?.filter { q.isBlank() || it.name.contains(q, true) || it.procedure.contains(q, true) } ?: emptyList() }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Occult Sciences", "The arts of divination · the book's account · paraphrased", onBack = onBack) }
        item { SourceBadge("The Encyclopedia of Occult Sciences (anonymous compiler, intro. M. C. Poinsot)", "", "extracted facts, private study", accent) }
        item { Text("What the book teaches, as its own historical claims; where its tables or worked examples do not add up, the rule says so.",
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Soft, fontSize = 12.sp, fontFamily = BookFont) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), label = { Text("Find an art, a sign, a planet, a line of the hand…") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(rules, { rules = !rules }, { Text("∑ Calculation rules") })
            arts.forEach { (a, n) -> FilterChip(art == a && !rules, { rules = false; art = if (art == a) null else a }, { Text("$a · $n") }) } } }
        val d = data
        if (d == null) { item { Text("Opening the encyclopedia…", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        if (d.first.isEmpty()) { item { Text("The encyclopedia is not in this build's database yet.", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        val shape = RoundedCornerShape(14.dp)
        if (rules) {
            item { Text("${shownRules.size} RULES", Modifier.padding(start = 16.dp, top = 6.dp), color = accent, fontFamily = TitleFont, fontSize = 12.sp, letterSpacing = 2.sp) }
            items(shownRules, key = { "r" + it.name + it.page }) { r ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(shape).background(Brush.horizontalGradient(listOf(Lapis.copy(alpha = 0.55f), Panel)))
                    .border(1.dp, Brush.horizontalGradient(listOf(accent.copy(alpha = 0.55f), Color.Transparent)), shape).padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(r.name, Modifier.weight(1f), color = Ink, fontFamily = TitleFont, fontSize = 15.sp)
                        Text("p. ${r.page}", color = Dim, fontSize = 12.sp) }
                    if (r.inputs.isNotBlank()) KV("From", r.inputs)
                    if (r.procedure.isNotBlank()) Text(r.procedure, color = Ink, fontSize = 13.sp, fontFamily = BookFont, modifier = Modifier.padding(top = 4.dp))
                    if (r.output.isNotBlank()) KV("Gives", r.output)
                    if (r.example.isNotBlank()) KV("Book's example", r.example)
                }
            }
        } else {
            item { Text("${shown.size} ARTICLES", Modifier.padding(start = 16.dp, top = 6.dp), color = accent, fontFamily = TitleFont, fontSize = 12.sp, letterSpacing = 2.sp) }
            items(shown, key = { "a" + it.headword + it.page }) { a ->
                var open by rememberSaveable(a.headword + a.page) { mutableStateOf(false) }
                Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(shape).background(Brush.horizontalGradient(listOf(Lapis.copy(alpha = 0.55f), Panel)))
                    .border(1.dp, Brush.horizontalGradient(listOf(accent.copy(alpha = if (a.withheld) 0.2f else 0.55f), Color.Transparent)), shape)
                    .clickable(enabled = !a.withheld) { open = !open }.padding(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(a.headword, color = if (a.withheld) Soft else Ink, fontFamily = TitleFont, fontSize = 15.sp)
                            Text(a.field, color = Dim, fontSize = 12.sp, fontStyle = FontStyle.Italic) }
                        Text("p. ${a.page}", color = Dim, fontSize = 12.sp) }
                    if (a.withheld) Text("Left out here (violence, poisons, sexual matter or claims about peoples). See your copy at the page given.", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                    else {
                        Text(a.summary, color = Ink, fontSize = 13.sp, fontFamily = BookFont, maxLines = if (open) Int.MAX_VALUE else 3, modifier = Modifier.padding(top = 4.dp))
                        if (open && a.points.isNotBlank()) a.points.split("; ").filter { it.isNotBlank() }.forEach { Text("· $it", color = Soft, fontSize = 12.sp) }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}

/** One lexicon entry: the Sumerian headword as printed, the book's reading notes, a short gloss in our words, the page. */
data class SumerianWord(val headword: String, val notes: String, val gloss: String, val page: String)

fun sumerianWords(t: CoreDb.BookTable): List<SumerianWord> {
    val h = t.col("headword"); val n = t.col("transliteration notes"); val g = t.col("short gloss (own words)", "gloss"); val p = t.col("pdf page", "page")
    return t.rows.map { r -> SumerianWord(r.at(h), r.at(n), r.at(g), r.at(p)) }.filter { it.headword.isNotBlank() }
}

/**
 * The Sumerian word-hoard: Halloran's lexicon (a selection weighted to gods, temples, cult, stars, numbers and the calendar),
 * searchable both ways, Sumerian or English, so the names on the Mesopotamian tablets can be read word by word.
 */
@Composable
fun SumerianLexiconScreen(accent: Color = Color(0xFFE6CA90), onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val all by produceState<List<SumerianWord>?>(null) { value = withContext(Dispatchers.IO) { runCatching {
        CoreDb.get(ctx).bookTables(SUMERIAN_ID).firstOrNull { t -> t.cols.any { it.equals("headword", true) } }?.let { sumerianWords(it) } ?: emptyList() }.getOrDefault(emptyList()) } }
    var q by rememberSaveable { mutableStateOf("") }
    val shown = remember(all, q) { all?.filter { q.isBlank() || it.headword.contains(q, true) || it.gloss.contains(q, true) } ?: emptyList() }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Sumerian lexicon", "Halloran · v3.0 · headwords as printed, glosses in our words", onBack = onBack) }
        item { SourceBadge("J. A. Halloran, Sumerian Lexicon, version 3.0 (1999)", "", "extracted facts, private study", accent) }
        item { Text("ñ is g-tilde (the ng sound) and þ is h with underline, as the lexicon prints them. A selection of the entries: gods, temples, cult, stars, numbers and months first.",
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Soft, fontSize = 12.sp, fontFamily = BookFont) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), label = { Text("A Sumerian word or an English meaning (dingir, temple, star…)") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
        val a = all
        if (a == null) { item { Text("Opening the lexicon…", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        if (a.isEmpty()) { item { Text("The lexicon is not in this build's database yet.", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        item { Text("${shown.size} WORDS", Modifier.padding(start = 16.dp, top = 6.dp), color = accent, fontFamily = TitleFont, fontSize = 12.sp, letterSpacing = 2.sp) }
        items(shown.take(500), key = { it.headword + it.page + it.gloss.take(12) }) { w ->
            val shape = RoundedCornerShape(12.dp)
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp).clip(shape).background(Brush.horizontalGradient(listOf(Color(0xFF2E2614), Panel)))
                .border(1.dp, Brush.horizontalGradient(listOf(accent.copy(alpha = 0.5f), Color.Transparent)), shape).padding(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(w.headword, Modifier.weight(1f), color = accent, fontFamily = TitleFont, fontSize = 16.sp)
                    Text("p. ${w.page}", color = Dim, fontSize = 12.sp) }
                if (w.gloss.isNotBlank()) Text(w.gloss, color = Ink, fontSize = 13.sp, fontFamily = BookFont)
                if (w.notes.isNotBlank()) Text(w.notes, color = Dim, fontSize = 12.sp, fontStyle = FontStyle.Italic)
            }
        }
        if (shown.size > 500) item { Text("Showing 500 of ${shown.size}; narrow the search.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp) }
        item { Spacer(Modifier.height(32.dp)) }
    }
}
