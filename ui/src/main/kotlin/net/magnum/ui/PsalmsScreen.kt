package net.magnum.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb
import net.magnum.core.DailyPractice
import net.magnum.core.PsalmFinder

/** Opens the Psalms place from Today and the palette; [psalm] opens it on one psalm. */
object PsalmsState { val open = mutableStateOf(false); val psalm = mutableStateOf<Int?>(null) }

internal val WarnRed = Color(0xFFC62828)

/** Opens a Daily practice item (its page has the counter and read aloud). */
fun openInDailyPractice(id: String) { DailyPracticeState.request.value = id; DailyPracticeState.open.value = true }

/**
 * Psalms: every use of a psalm your books give. By need (type or pick), every psalm any book gives for it, each book's use on its own card;
 * by psalm, every book's uses side by side with a line where they differ, the psalm in full, and the note on the two numberings.
 */
@Composable
fun PsalmsScreen(accent: Color = Gold, startPsalm: Int? = null, onPractice: (String) -> Unit = ::openInDailyPractice, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val core = remember { CoreDb.get(ctx) }
    val all by produceState<List<PsalmFinder.Use>?>(null) { value = withContext(Dispatchers.IO) { runCatching { core.psalmUses() }.getOrDefault(emptyList()) } }
    var tab by rememberSaveable { mutableIntStateOf(if (startPsalm != null) 1 else 0) }
    var psalm by rememberSaveable { mutableIntStateOf(startPsalm ?: 1) }
    LaunchedEffect(startPsalm) { startPsalm?.let { psalm = it; tab = 1 } }
    var showFlagged by rememberSaveable { mutableStateOf(DailyPracticeStore.showFlagged(ctx)) }
    var family by rememberSaveable { mutableStateOf<String?>(null) }
    var q by rememberSaveable { mutableStateOf("") }
    val uses = all
    Column(Modifier.fillMaxSize().then(readingGround())) {
        TopBar("Psalms", uses?.let { u -> "${u.size} uses from ${u.map { it.book }.distinct().size} books" }, accent, onBack)
        if (uses == null) { OuroborosLoader("Opening…"); return@Column }
        if (uses.isEmpty()) { EmptyEmblem(accent); Text("This build has no psalm uses yet. They come with the next build of the app's library.", Modifier.padding(16.dp), color = Dim); return@Column }
        val vis = remember(uses, showFlagged) { PsalmFinder.visible(uses, showFlagged) }
        val hidden = uses.count { it.flagged }
        TabRow(tab) { listOf("By need", "By psalm").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } }
        LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
            item { Row(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                Text("Show flagged workings (harm, binding, compelling)", Modifier.weight(1f).padding(top = 12.dp), fontSize = 13.sp, color = Soft)
                Switch(showFlagged, { showFlagged = it; DailyPracticeStore.setShowFlagged(ctx, it) }, Modifier.semantics { contentDescription = "Show flagged workings" }) }
                Text(if (showFlagged) "$hidden flagged uses are listed, each with a red tag and a warning." else "$hidden flagged uses are hidden.",
                    Modifier.padding(horizontal = 16.dp), fontSize = 12.sp, color = if (showFlagged) WarnRed else Dim) }
            if (tab == 0) {
                item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), label = { Text("Need, e.g. sleep, court, travel") }, singleLine = true,
                    trailingIcon = { ClearButton(q) { q = "" } }) }
                item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) {
                    PsalmFinder.FAMILIES.forEach { f -> FilterChip(family == f, { family = if (family == f) null else f }, { Text(f) }, Modifier.padding(end = 6.dp)) } } }
                val hits = PsalmFinder.byNeed(vis, family, q)
                item { Text(if (family == null && q.isBlank()) "Pick a need or type one." else "${hits.size} psalms · ${hits.sumOf { it.uses.size }} uses. Psalms more books give come first.",
                    Modifier.padding(16.dp, 8.dp), fontSize = 12.sp, color = Dim) }
                items(hits, key = { "h${it.psalm}" }) { h ->
                    Column(Modifier.padding(horizontal = 12.dp, vertical = 6.dp)) {
                        Row(Modifier.fillMaxWidth().clickable { psalm = h.psalm; tab = 1 }.padding(vertical = 4.dp)) {
                            Text("Psalm ${h.psalm}", color = accent, fontFamily = TitleFont, fontSize = 18.sp, modifier = Modifier.weight(1f))
                            Text("${h.books} ${if (h.books == 1) "book" else "books"} · all uses ›", color = Soft, fontSize = 13.sp) }
                        h.uses.forEach { UseCard(it, accent, showBook = true, onPractice = onPractice) }
                    }
                }
            } else {
                item { PsalmPicker(psalm, accent) { psalm = it } }
                item { FlowPicture("psalm__%03d".format(psalm), height = 180.dp) }
                val byBook = PsalmFinder.forPsalm(vis, psalm)
                item { Column(Modifier.padding(horizontal = 16.dp)) {
                    Text(PsalmFinder.numberingNote(psalm), fontSize = 13.sp, color = Soft, modifier = Modifier.padding(vertical = 4.dp))
                    PsalmFinder.disagreement(byBook)?.let { Text(it, fontSize = 13.sp, color = accent, modifier = Modifier.padding(vertical = 4.dp)) }
                    if (byBook.isEmpty()) EmptyEmblem(accent)
                    if (byBook.isEmpty()) Text("No book in the library gives a use for this psalm" + if (!showFlagged && uses.any { it.psalm == psalm && it.flagged }) " (flagged uses are hidden)." else ".", color = Dim, fontSize = 13.sp)
                    var read by remember(psalm) { mutableStateOf(false) }
                    TextButton({ read = !read }) { Text(if (read) "Hide the psalm" else "Read Psalm $psalm in full") }
                    // illuminated reader: the psalm as a manuscript page, its border from the day's planet and the Moon (a psalm carries no planet of its own here)
                    val cz = LocalCosmos.current; val illumP = illuminatedOn()
                    val psPlate = artPlate("grimoire")   // art skin: the psalm laid in a painted plate (the Gothic arch), scrolling inside it
                    if (read && psPlate != null) Psalter.get(ctx, psalm)?.let { ArtPlateFrame(psPlate) { PsalmText(it, showHebrew = false) } }
                    else if (read && illumP) Psalter.get(ctx, psalm)?.let { IlluminatedPage(StoryKeys.moment(cz), accent, tailpiece = 2) { CompositionLocalProvider(LocalIlluminated provides true) { PsalmText(it, showHebrew = false) } } }
                    else if (read) Psalter.get(ctx, psalm)?.let { Column(if (!decorOn()) Modifier else if (ornamentDensity() == OrnamentDensity.MAXIMAL) Modifier.aediculeFrame(accent, 12.dp).padding(AediculePadding) else Modifier.plateFrame(accent, 12.dp).padding(14.dp)) { PsalmText(it, showHebrew = false) } }
                } }
                byBook.forEach { (book, l) -> item(key = "b$psalm$book") {
                    Section(book, accent) {
                        l.map { it.numbering }.filter { it.isNotBlank() }.distinct().forEach { Text("Numbering: $it", fontSize = 12.sp, color = Dim) }
                        l.forEach { UseCard(it, accent, showBook = false, onPractice = onPractice) } } } }
                item { Row(Modifier.padding(12.dp)) { if (psalm > 1) TextButton({ psalm -= 1 }) { Text("‹ Psalm ${psalm - 1}") }; Spacer(Modifier.weight(1f)); if (psalm < 150) TextButton({ psalm += 1 }) { Text("Psalm ${psalm + 1} ›") } } }
            }
            item { Tailpiece(2, accent) }
            item { Text("Each card is one book's use, in that book's words as the reader recorded them (in-copyright books restated), with its page. Books are never merged.",
                Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
            item { Spacer(Modifier.height(40.dp)) }
        }
    }
}

/** Pick a psalm by its Hebrew / King James number, or by a Greek / Latin number (converted). */
@Composable
private fun PsalmPicker(psalm: Int, accent: Color, onPick: (Int) -> Unit) {
    var txt by remember(psalm) { mutableStateOf(psalm.toString()) }
    var greek by rememberSaveable { mutableStateOf(false) }
    Column(Modifier.padding(horizontal = 12.dp)) {
        Row {
            OutlinedTextField(txt, { v -> txt = v.filter { it.isDigit() }.take(3)
                txt.toIntOrNull()?.takeIf { it in 1..150 }?.let { n -> onPick(if (greek) PsalmFinder.hebrewOf(n).first() else n) } },
                Modifier.width(140.dp).padding(top = 8.dp), label = { Text(if (greek) "Greek/Latin no." else "Psalm 1 to 150") }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
            Spacer(Modifier.width(8.dp))
            FilterChip(greek, { greek = !greek }, { Text("I have a Greek or Latin number") }, Modifier.padding(top = 16.dp))
        }
        if (greek) txt.toIntOrNull()?.takeIf { it in 1..150 }?.let { n -> val h = PsalmFinder.hebrewOf(n)
            Text("Greek/Latin $n is Hebrew/KJV ${h.joinToString(" and ")}" + if (h.size > 1) " (shown: ${h.first()})" else "", fontSize = 12.sp, color = accent) }
        val illum = illuminatedOn()
        Text("Psalm $psalm", color = if (illum) Rubric else accent, fontFamily = TitleFont, fontSize = 22.sp, modifier = Modifier.padding(top = 8.dp))
        if (illum) Flourish(Rubric, Modifier.fillMaxWidth(0.5f).padding(top = 2.dp), centered = false)
    }
}

/** One book's use of a psalm: the need in the book's words, tap to open the steps, materials, timing, names to say and the page. */
@Composable
fun UseCard(u: PsalmFinder.Use, accent: Color, showBook: Boolean, onPractice: (String) -> Unit) {
    var open by rememberSaveable(u.id) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).background(Ink.copy(alpha = 0.05f), RoundedCornerShape(8.dp)).clickable { open = !open }.padding(10.dp)) {
        Row {
            Text((if (u.verses.isNotBlank()) "(${u.verses}) " else "") + u.need, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (u.flagged) Text("flagged", color = Color.White, fontSize = 11.sp, modifier = Modifier.background(WarnRed, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
        }
        Text((if (showBook) u.sourceLine else u.pageLabel) + "  ·  " + u.families.joinToString(", "), fontSize = 12.sp, color = Dim)
        if (!open) return@Column
        if (u.flagged) Column(Modifier.padding(top = 6.dp)) {
            Text("Warning: a flagged working. What the source says it does: ${u.flagReason.ifBlank { "it is aimed at harming, binding or compelling" }}.", color = WarnRed, fontSize = 13.sp)
            Text(DailyPractice.FLAGGED_NOTE, fontSize = 12.sp, color = Soft)
        }
        if (u.withheldNote.isNotBlank()) Text(u.withheldNote, color = Color(0xFFE0A030), fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        u.steps.forEachIndexed { i, s -> Text("${i + 1}. $s", fontSize = 14.sp, color = Ink, modifier = Modifier.padding(top = 3.dp)) }
        if (u.materials.isNotBlank()) KV("Materials", u.materials)
        if (u.timing.isNotBlank()) KV("Timing", u.timing)
        if (u.names.isNotEmpty()) KV("Names to say", u.names.joinToString(" · "))
        if (u.sourceCited.isNotBlank()) KV("The book cites", u.sourceCited)
        if (u.notes.isNotBlank()) Text(u.notes, fontSize = 12.sp, color = Soft, modifier = Modifier.padding(top = 4.dp))
        Text(u.sourceLine + if (u.rights == "paraphrase") " · restated" else "", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
        if (u.dpId.isNotBlank()) TextButton({ onPractice(u.dpId) }) { Text(if (u.flagged) "Open in Daily practice (read only)" else "Open in Daily practice (counter, read aloud)", color = accent) }
    }
}
