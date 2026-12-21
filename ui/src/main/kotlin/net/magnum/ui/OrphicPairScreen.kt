package net.magnum.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb
import net.magnum.core.DailyPractice
import net.magnum.core.SourcePairs

/** Opens the two-translation Orphic hymns from the palette; [num] opens one hymn. */
object OrphicState { val open = mutableStateOf(false); val num = mutableStateOf<Int?>(null) }

const val ORPHIC_SET = "orphic-hymns"

/**
 * The Orphic hymns in two books, side by side (pair set "orphic-hymns"): Thomas Taylor's 1824 translation in full with its incense, and
 * Sara L. Mastros's Orphic Hymns Grimoire for the same hymn (restated, with her workings). Joined by hymn number; the basis is shown on
 * every hymn, and a hymn only one book has is left unpaired. [onPray] opens a rite in the ritual player; [onPractice] a Daily practice item.
 */
@Composable
fun OrphicPairScreen(accent: Color = Gold, start: Int? = null, onPray: (String) -> Unit, onPractice: (String) -> Unit = ::openInDailyPractice, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val core = remember { CoreDb.get(ctx) }
    val data by produceState<Pair<SourcePairs.SetInfo, List<SourcePairs.Row>>?>(null) { value = withContext(Dispatchers.IO) { runCatching {
        core.pairSet(ORPHIC_SET)?.let { s -> s to SourcePairs.rows(s, core.pairedItems(ORPHIC_SET), core.sourcePairs(ORPHIC_SET)) } }.getOrNull() } }
    var open by rememberSaveable { mutableStateOf(start) }
    LaunchedEffect(start) { if (start != null) open = start }
    var q by rememberSaveable { mutableStateOf("") }
    val d = data
    if (d == null) { Column(Modifier.fillMaxSize()) { TopBar("Orphic Hymns: two translations", null, accent, onBack); OuroborosLoader("Opening…") }; return }
    val (set, rows) = d
    open?.let { n -> rows.firstOrNull { it.number == n }?.let { r ->
        androidx.activity.compose.BackHandler { open = null }
        HymnPair(set, r, accent, onPray, onPractice, onPrev = rows.getOrNull(rows.indexOf(r) - 1)?.number?.let { p -> { open = p } },
            onNext = rows.getOrNull(rows.indexOf(r) + 1)?.number?.let { p -> { open = p } }) { open = null }
        return } }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { TopBar("Orphic Hymns: two translations", "${rows.count { it.paired }} paired · ${rows.count { !it.paired }} in one book only", accent, onBack) }
        item { Column(Modifier.padding(horizontal = 16.dp)) {
            Text("A: ${set.aLabel}", fontSize = 13.sp, color = Soft); Text("B: ${set.bLabel}", fontSize = 13.sp, color = Soft)
            Text(set.note, fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 4.dp)) } }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), label = { Text("Number, god or incense") }, singleLine = true, trailingIcon = { ClearButton(q) { q = "" } }) }
        items(SourcePairs.search(rows, q), key = { "${it.number}-${it.a?.key}-${it.b?.key}" }) { r ->
            Column(Modifier.fillMaxWidth().clickable(enabled = r.number != null) { open = r.number }.padding(horizontal = 16.dp, vertical = 9.dp)) {
                Row { Text("${r.number ?: "–"}. ${r.a?.deity?.lowercase()?.split(' ')?.joinToString(" ") { it.replaceFirstChar { c -> c.uppercase() } } ?: "—"}", color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
                    r.a?.planet?.takeIf { it.isNotBlank() }?.let { Text(it, color = PLANET_COLOR[it] ?: accent, fontSize = 12.sp) } }
                Text("Mastros: ${r.b?.deity ?: "not in this book"}", fontSize = 12.sp, color = Soft)
                Text("Incense (Taylor): ${r.a?.incense?.ifBlank { "none printed" } ?: "—"}" + if (!r.paired) "  ·  unpaired" else "", fontSize = 12.sp, color = Dim)
            }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun HymnPair(set: SourcePairs.SetInfo, r: SourcePairs.Row, accent: Color, onPray: (String) -> Unit, onPractice: (String) -> Unit,
                     onPrev: (() -> Unit)?, onNext: (() -> Unit)?, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var showFlagged by remember { mutableStateOf(DailyPracticeStore.showFlagged(ctx)) }
    val illum = illuminatedOn()
    LazyColumn(Modifier.fillMaxSize().then(readingGround()), state = rememberKeptListState()) {
        item { TopBar("Hymn ${r.number}", r.label.lowercase().replaceFirstChar { it.uppercase() }, accent, onBack) }
        item { OrphicHymnPainting(r.number) }   // art skin: the shrine painted from this hymn's epithets (Taylor), with its source
        item { Text(r.basis?.let { "Joined by $it." } ?: "Only one book has this hymn: it is not paired with anything.", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), fontSize = 12.sp, color = Dim) }
        r.a?.let { a -> item { val orPlate = artPlate("today")   // art skin: Taylor's hymn laid in a painted plate, scrolling inside it
            CompositionLocalProvider(LocalPlate provides (!illum && orPlate == null)) { Section("Thomas Taylor, 1824 · ${a.page}", accent) {
            Text(a.title, color = if (illum) Rubric else accent, fontFamily = TitleFont, fontSize = 16.sp)
            if (illum) Flourish(Rubric, Modifier.fillMaxWidth(0.5f).padding(top = 2.dp, bottom = 4.dp), centered = false)
            if (a.incense.isNotBlank()) KV("Incense", a.incense)
            if (a.planet.isNotBlank()) KV("Planet", a.planet + if (a.planetBasis.isNotBlank()) " (${a.planetBasis})" else "")
            if (a.text.isBlank()) { EmptyEmblem(accent); Text("No text was captured for this hymn.", fontSize = 13.sp, color = Dim) }
            else if (orPlate != null) ArtPlateFrame(orPlate, Modifier.padding(top = 6.dp)) { SelectionContainer { DropCapText(a.text, Modifier, accent, 15.sp, 22.sp, BookFont, Ink) } }
            else if (illum) IlluminatedPage(StoryKeys.of(planets = listOf(a.planet)), accent, Modifier.padding(top = 6.dp), tailpiece = 0) {
                SelectionContainer { IlluminatedText(a.text, Modifier, accent, 16.sp, 24.sp, BookFont, Ink) } }   // border: the hymn's planet as recorded (basis shown above), else the day's
            else SelectionContainer { DropCapText(a.text, Modifier.padding(top = 6.dp), accent, 16.sp, 24.sp, BookFont, Ink) }
            Row { if (a.ritId.isNotBlank()) TextButton({ onPray(a.ritId) }) { Text("Pray this", color = accent) }
                if (a.dpId.isNotBlank()) TextButton({ onPractice(a.dpId) }) { Text("Open in Daily practice", color = accent) } }
            Text("Public domain; Taylor's words as printed.", fontSize = 12.sp, color = Dim)
        } } } }
        r.b?.let { b -> item { CompositionLocalProvider(LocalCornerStyle provides CornerStyle.LUNAR) { Section("Sara L. Mastros, Orphic Hymns Grimoire · pp. ${b.page}", accent) {
            Text(b.title, color = accent, fontFamily = TitleFont, fontSize = 16.sp)
            Text("Her English text is in copyright and not in the app; read it in your copy at pp. ${b.page}. Below: her uses and directions, restated.", fontSize = 12.sp, color = Dim)
            PairDetails(b)
        } } } }
        if (r.workings.isNotEmpty()) item { Section("Workings Mastros builds on this hymn", accent) {
            r.workings.forEach { w -> if (w.flagged && !showFlagged) Text("A flagged working is hidden (\"${w.title}\"). Turn on \"Show flagged workings\" in Daily practice or Psalms to see it.", fontSize = 12.sp, color = WarnRed)
                else WorkingCard(w, accent) } } }
        item { Row(Modifier.padding(12.dp)) { onPrev?.let { TextButton(it) { Text("‹ Previous") } }; Spacer(Modifier.weight(1f)); onNext?.let { TextButton(it) { Text("Next ›") } } } }
        item { Tailpiece(0, accent) }
        item { Text("Two books, each on its own: nothing is merged. A: ${set.aLabel}. B: ${set.bLabel}.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

private val DETAIL_LABELS = listOf("purpose" to "Use", "timing" to "Timing", "materials" to "Materials", "preparation" to "Preparation", "words" to "Words", "spoken" to "Spoken",
    "cautions" to "Cautions", "hazard" to "Hazards", "substitute" to "Substitute", "withheld" to "Left out by the record", "notes" to "Notes", "working_built_on_hymn" to "Working built on it")

@Composable
private fun PairDetails(it: SourcePairs.Item) {
    DETAIL_LABELS.forEach { (k, l) -> it.detail(k).takeIf { v -> v.isNotBlank() }?.let { v -> KV(l, v) } }
    it.details["steps"]?.forEachIndexed { i, s -> Text("${i + 1}. $s", fontSize = 14.sp, color = Ink, modifier = Modifier.padding(top = 3.dp)) }
}

@Composable
private fun WorkingCard(w: SourcePairs.Item, accent: Color) {
    var open by rememberSaveable(w.key) { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(vertical = 4.dp).background(Ink.copy(alpha = 0.05f), RoundedCornerShape(8.dp)).clickable { open = !open }.padding(10.dp)) {
        Row { Text(w.title, color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f))
            if (w.flagged) Text("flagged", color = Color.White, fontSize = 11.sp, modifier = Modifier.background(WarnRed, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp)) }
        Text("pp. ${w.page} · restated", fontSize = 12.sp, color = Dim)
        if (!open) return@Column
        if (w.flagged) { Text("Warning: a flagged working. What the source says it does: ${w.flagReason}.", color = WarnRed, fontSize = 13.sp); Text(DailyPractice.FLAGGED_NOTE, fontSize = 12.sp, color = Soft) }
        PairDetails(w)
        w.detail("attached_basis").takeIf { it.isNotBlank() }?.let { Text("Shown here because it is $it.", fontSize = 12.sp, color = Dim) }
    }
}
