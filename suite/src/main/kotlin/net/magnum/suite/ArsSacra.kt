package net.magnum.suite

import net.magnum.ui.FilterChip
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.ArsSacra
import net.magnum.core.CoreDb
import net.magnum.ui.*

private val AS_SIGNS = listOf("Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces")
private val AS_TABS = listOf("Symbols", "Decans", "Tree", "72 triads", "About")
private fun asRoman(n: Int): String = when (n) { 1 -> "I"; 2 -> "II"; 3 -> "III"; else -> n.toString() }
private fun asGrade(g: String): String = g.replace('_', ' ').trim()
private fun asStage(stage: String): String = when (stage) {
    "cleared" -> "Witness check: cleared by the lab"
    "still_owed" -> "Witness check: still owed (the lab has not yet seen a primary witness)"
    else -> "Witness check: not assessed by the lab"
}
private fun asRights(r: String): String = when (r) {
    "unknown_do_not_publish" -> "rights unknown: private study only"
    "" -> ""
    else -> r.replace('_', ' ')
}

/**
 * ARS SACRA: the owner's research-lab data (tables as_*, tools/gen_ars_sacra.py) as a study browser. Symbols with their curated
 * correspondences and every rival value side by side; the decans stream by stream, never blended; the tree with the four colour-scale
 * names; the 72 triads (consonants only); and what was imported and what was left out.
 */
@Composable
fun ArsSacraScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val core = remember { CoreDb.get(ctx) }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var openId by rememberSaveable { mutableStateOf<String?>(null) }
    androidx.activity.compose.BackHandler(enabled = openId != null) { openId = null }
    LaunchedEffect(Unit) { SearchOpen.motif.value?.let { openId = it; SearchOpen.motif.value = null } }   // opened from a search hit
    val available by produceState<Boolean?>(null) { value = withContext(Dispatchers.IO) { runCatching { ArsSacra.available(core) }.getOrDefault(false) } }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("Ars Sacra", "The lab's symbols, decans, tree and triads, each with its source", Gold) { if (openId != null) { openId = null } else { back() } }
        val id = openId
        if (available == null) {
            Text("Opening…", Modifier.padding(16.dp), color = Dim)
        } else if (available == false) {
            EmptyLine("The ARS SACRA tables are not in this build of the database (tools/gen_ars_sacra.py adds them).")
        } else if (id != null) {
            AsMotifPage(core, id) { openId = it }
        } else {
            ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = Color.Transparent) {
                AS_TABS.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) }
            }
            when (tab) {
                0 -> AsSymbolsTab(core) { openId = it }
                1 -> AsDecansTab(core)
                2 -> AsTreeTab(core) { openId = it }
                3 -> AsTriadsTab(core)
                else -> AsAboutTab(core)
            }
        }
    }
}

@Composable
private fun AsSymbolsTab(core: CoreDb, open: (String) -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    var list by remember { mutableStateOf<List<ArsSacra.Motif>>(emptyList()) }
    var loaded by remember { mutableStateOf(false) }
    LaunchedEffect(q) {
        delay(200)
        list = withContext(Dispatchers.IO) { runCatching { ArsSacra.search(core, q) }.getOrDefault(emptyList()) }
        loaded = true
    }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item {
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true, label = { Text("Search symbols, names, traditions") },
                trailingIcon = { ClearButton(q) { q = "" } })
        }
        if (q.isBlank()) item { Text("The symbols with the most correspondences. Type to search all of them.", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp) }
        if (loaded && list.isEmpty()) item { EmptyLine("Nothing in the lab's data for \"${q.trim()}\".") }
        items(list, key = { it.id }) { m ->
            Column(Modifier.fillMaxWidth().clickable { open(m.id) }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(m.label, color = Ink, fontSize = 15.sp)
                Text(listOf(m.cls.replace('_', ' '), m.tradition, if (m.edges > 0) "${m.edges} correspondences" else "").filter { it.isNotBlank() }.joinToString(" · "),
                    color = Soft, fontSize = 12.sp, maxLines = 2)
                if (m.stub) Text("stub: description owed", color = Dim, fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun AsMotifPage(core: CoreDb, id: String, open: (String) -> Unit) {
    var motif by remember(id) { mutableStateOf<ArsSacra.Motif?>(null) }
    var edges by remember(id) { mutableStateOf<List<ArsSacra.Edge>>(emptyList()) }
    var rivals by remember(id) { mutableStateOf<List<ArsSacra.Rival>>(emptyList()) }
    var books by remember(id) { mutableStateOf<List<ArsSacra.Passage>?>(null) }
    var missing by remember(id) { mutableStateOf(false) }
    LaunchedEffect(id) {
        val got = withContext(Dispatchers.IO) { runCatching { Triple(ArsSacra.motif(core, id), ArsSacra.edges(core, id), ArsSacra.rivals(core, id)) }.getOrNull() }
        motif = got?.first; edges = got?.second ?: emptyList(); rivals = got?.third ?: emptyList(); missing = got?.first == null
        val term = got?.first?.searchTerm ?: ""
        books = withContext(Dispatchers.IO) { runCatching { ArsSacra.inYourBooks(core, term, 20) }.getOrDefault(emptyList()) }
    }
    val m = motif
    if (m == null) { Text(if (missing) "This symbol is not in the lab's data." else "Opening…", Modifier.padding(16.dp), color = Dim); return }
    val groups = remember(edges) { edges.groupBy { it.predicate }.toList() }
    val rivalGroups = remember(rivals) { rivals.groupBy { it.groupId }.toList() }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "head") {
            OrnateWrap(Gold, Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp)) {
                SelectionContainer { Column(Modifier.padding(12.dp)) {
                    Text(m.label, color = Ink, fontSize = 22.sp, fontFamily = TitleFont)
                    Text(m.cls.replace('_', ' '), color = Soft, fontSize = 13.sp)
                } }
            }
        }
        item(key = "about") {
            Section("About this symbol", Gold) {
                SelectionContainer { Column {
                    if (m.stub) Text("Stub: description owed. The lab recorded this name and its correspondences, but no description yet.", color = Dim, fontSize = 14.sp)
                    else Text(m.description, color = Ink, fontSize = 15.sp, lineHeight = 22.sp)
                    Spacer(Modifier.height(8.dp))
                    KV("Tradition", m.tradition)
                    KV("Kind of claim", m.epistemic.replace('_', ' '))
                    KV("Evidence grade", asGrade(m.grade))
                    KV("Stage", asStage(m.stage))
                    KV("Rights", asRights(m.rights))
                    KV("Lab's source", m.provenance)
                    if (m.labConflict.isNotBlank()) KV("Lab's note", m.labConflict)
                } }
            }
        }
        if (groups.isEmpty()) item(key = "noedges") { EmptyLine("The lab records no curated correspondences for this symbol.") }
        else item(key = "corrhead") { Text("Correspondences, by kind; each with its scheme and source", Modifier.padding(16.dp, 10.dp, 16.dp, 2.dp), color = Gold, fontSize = 15.sp) }
        items(groups, key = { "p:" + it.first }) { (pred, list) ->
            Section(pred.replace('_', ' '), Gold) {
                SelectionContainer { Column {
                    list.forEach { e ->
                        Text(e.value, color = Ink, fontSize = 15.sp, modifier = Modifier.padding(top = 4.dp))
                        Text(listOf(e.scheme, e.source, asGrade(e.grade)).filter { it.isNotBlank() }.joinToString(" · "), color = Dim, fontSize = 12.sp)
                        if (e.predicateOriginal.isNotBlank() && e.predicateOriginal != e.predicate) Text("the lab's word: ${e.predicateOriginal}", color = Dim, fontSize = 11.sp)
                    }
                } }
            }
        }
        if (rivalGroups.isNotEmpty()) item(key = "rivalhead") { Text("Sources differ", Modifier.padding(16.dp, 12.dp, 16.dp, 2.dp), color = Gold, fontSize = 15.sp) }
        items(rivalGroups, key = { "c:" + it.first }) { (_, list) ->
            Section("Sources differ · " + (list.firstOrNull()?.predicate ?: "").replace('_', ' '), Gold) {
                if (list.any { it.trivial }) Text("These differ only in case, spacing or punctuation.", color = Dim, fontSize = 12.sp)
                else Text("Each source's value as it gives it; none is chosen.", color = Dim, fontSize = 12.sp)
                Spacer(Modifier.height(6.dp))
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    list.forEach { r ->
                        SelectionContainer {
                            Column(Modifier.width(190.dp).padding(end = 8.dp).border(1.dp, Gold.copy(alpha = 0.45f), RoundedCornerShape(10.dp)).padding(10.dp)) {
                                Text(r.value, color = Ink, fontSize = 15.sp)
                                if (r.scheme.isNotBlank()) Text(r.scheme, color = Soft, fontSize = 12.sp)
                                if (r.source.isNotBlank()) Text(r.source, color = Dim, fontSize = 11.sp, maxLines = 5)
                            }
                        }
                    }
                }
            }
        }
        item(key = "books") {
            Section("In your books", Gold) {
                val b = books
                when {
                    m.searchTerm.isBlank() -> Text("The name is too short to look for in the books.", color = Dim, fontSize = 13.sp)
                    b == null -> Text("Looking for \"${m.searchTerm}\"…", color = Dim, fontSize = 13.sp)
                    b.isEmpty() -> Text("No text or note in your books names \"${m.searchTerm}\".", color = Dim, fontSize = 13.sp)
                    else -> SelectionContainer { Column {
                        Text("Passages naming \"${m.searchTerm}\" (up to 20): full texts first, then notes mined from the books.", color = Dim, fontSize = 12.sp)
                        b.forEach { p ->
                            Text(p.text, color = Ink, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 8.dp))
                            Text(p.source + if (p.page.isNotBlank()) ", p. ${p.page}" else ", no page given", color = Soft, fontSize = 12.sp)
                        }
                    } }
                }
            }
        }
        item(key = "foot") { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun AsDecansTab(core: CoreDb) {
    var sign by rememberSaveable { mutableStateOf("Aries") }
    var rows by remember { mutableStateOf<List<ArsSacra.DecanStream>>(emptyList()) }
    LaunchedEffect(sign) { rows = withContext(Dispatchers.IO) { runCatching { ArsSacra.decans(core, sign) }.getOrDefault(emptyList()) } }
    val byDecan = remember(rows) { rows.groupBy { it.decanNo }.toList().sortedBy { it.first } }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "signs") {
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                AS_SIGNS.forEach { s -> FilterChip(sign == s, { sign = s }, { Text(s, fontSize = 12.sp) }, Modifier.padding(2.dp)) }
            }
        }
        item(key = "medallion") { Box(Modifier.fillMaxWidth().padding(top = 4.dp), contentAlignment = Alignment.Center) { SignMedallion(sign, 96.dp) } }   // art skin
        item(key = "note") {
            Text("Each stream is its own card: the rulers by scheme, then Picatrix II.11, Agrippa II.37 and the Liber Hermetis. The images are paraphrased by the lab and are never blended.",
                Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Dim, fontSize = 12.sp)
        }
        byDecan.forEach { (no, streams) ->
            item(key = "h$no") {
                Text("$sign ${asRoman(no)} · ${(no - 1) * 10}°–${no * 10}° · decan ${streams.firstOrNull()?.idx ?: 0} of 36",
                    Modifier.padding(16.dp, 14.dp, 16.dp, 2.dp), color = Gold, fontSize = 16.sp, fontFamily = TitleFont)
            }
            item(key = "paint$no") { DecanPaintings(sign, no) }   // art skin: the painted faces, Picatrix and Agrippa side by side
            items(streams, key = { "s:" + it.decanNo + ":" + it.stream }) { d ->
                Section(d.stream, Gold) {
                    SelectionContainer { Column {
                        if (d.ruler.isNotBlank()) KV("Ruler", d.ruler)
                        if (d.name.isNotBlank()) KV("Name", d.name)
                        if (d.image.isNotBlank()) Text(d.image, color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
                        if (d.note.isNotBlank()) Text(d.note, color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                        if (d.source.isNotBlank()) Text("Source: " + d.source, color = Soft, fontSize = 11.sp, modifier = Modifier.padding(top = 4.dp))
                    } }
                }
            }
        }
        if (rows.isEmpty()) item(key = "empty") { EmptyLine("No decan streams for $sign in this build.") }
    }
}

@Composable
private fun AsTreeTab(core: CoreDb, open: (String) -> Unit) {
    var rows by remember { mutableStateOf<List<ArsSacra.TreeRow>>(emptyList()) }
    LaunchedEffect(Unit) { rows = withContext(Dispatchers.IO) { runCatching { ArsSacra.tree(core) }.getOrDefault(emptyList()) } }
    val anyHex = rows.any { it.hexLab.isNotBlank() }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "note") {
            Section("How to read this", Gold) {
                Text("The colour scales are given as names, exactly as the lab's data gives them (Liber 777, Table I). " +
                    (if (anyHex) "Colour values marked \"lab's rendering\" are the lab's own choice, not from the source." else "The lab's data gives no colour values for them, so none are shown.") +
                    " Where a scale is missing, the lab's data does not give it.", color = Soft, fontSize = 13.sp)
            }
        }
        item(key = "plate") { TreeOfLifePlate(height = 400.dp) }   // art skin: the painted Tree plate with each Sephirah's magical image in its socket
        items(rows, key = { it.kind + it.n }) { r ->
            val title = if (r.kind == "sephirah") "${r.n} · ${r.name}" else "Path ${r.n} · ${r.name}"
            Section(title, Gold) {
                if (r.kind == "sephirah") SephirahPainting(r.n, size = 140.dp)   // art skin: its magical image, painted, with caption and source
                SelectionContainer { Column {
                    if (r.kind == "path") {
                        KV("Letter", listOf(r.letter, r.letterClass).filter { it.isNotBlank() }.joinToString(" · "))
                        KV("Joins", r.joins)
                        KV("Trump", r.trump)
                        KV("Attribution", r.astro)
                    } else KV("Sphere", r.astro)
                    KV("Intelligence", r.intelligence)
                    KV("King scale", r.king.ifBlank { "not given in the lab's data" })
                    KV("Queen scale", r.queen.ifBlank { "not given in the lab's data" })
                    KV("Emperor scale", r.emperor.ifBlank { "not given in the lab's data" })
                    KV("Empress scale", r.empress.ifBlank { "not given in the lab's data" })
                    if (r.hexLab.isNotBlank()) KV("Lab's rendering", r.hexLab + " (not from the source)")
                    if (r.scaleSource.isNotBlank()) Text("Scales: " + r.scaleSource, color = Dim, fontSize = 11.sp)
                    if (r.astroSource.isNotBlank() && r.astroSource != r.scaleSource) Text("Attribution: " + r.astroSource, color = Dim, fontSize = 11.sp)
                } }
                if (r.motifId.isNotBlank()) TextButton({ open(r.motifId) }) { Text("All its correspondences") }
            }
        }
    }
}

@Composable
private fun AsTriadsTab(core: CoreDb) {
    var rows by remember { mutableStateOf<List<ArsSacra.Triad>>(emptyList()) }
    var statement by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val got = withContext(Dispatchers.IO) { runCatching { ArsSacra.triads(core) to (ArsSacra.meta(core).firstOrNull { it.first == "triad_source" }?.second ?: "") }.getOrNull() }
        rows = got?.first ?: emptyList(); statement = got?.second ?: ""
    }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "note") {
            Section("The 72 names of three letters", Gold) {
                SelectionContainer { Column {
                    Text("Each name is three Hebrew letters read from Exodus 14:19-21, the three verses of 72 letters each: verse 19 forward, verse 20 backward, " +
                        "verse 21 forward, one letter from each verse in turn. Only the consonants are given: the source gives no vowels, so nothing here says how a name " +
                        "is pronounced. The angel names beside them are the lab's records of the 72 Shem angels; the lab's mechanically built \"-iah\" and \"-el\" spellings " +
                        "were left out.", color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
                    if (statement.isNotBlank()) Text("The lab's source statement: $statement", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                    Text("Three names repeat (1 and 49, 11 and 17, 14 and 55); so does the traditional list.", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                } }
            }
        }
        items(rows, key = { it.n }) { t ->
            SelectionContainer {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text("${t.n}", Modifier.width(36.dp), color = Gold, fontSize = 15.sp)
                    Text(t.normalized, Modifier.width(86.dp), color = Ink, fontSize = 28.sp, fontFamily = FontFamily.Serif, style = TextStyle(textDirection = TextDirection.Rtl))
                    Column(Modifier.weight(1f)) {
                        Text(listOf(t.translit, t.angel).filter { it.isNotBlank() }.joinToString(" · "), color = Ink, fontSize = 14.sp)
                        if (t.hebrew != t.normalized) Text("as the verse columns give it: ${t.hebrew}", color = Dim, fontSize = 12.sp, fontFamily = FontFamily.Serif)
                        Text(t.positions, color = Dim, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

private val AS_COUNT_LABELS = linkedMapOf(
    "count.as_motif" to "Symbols (motifs)", "count.motif_stubs" to "of which stubs, description owed", "count.motif_witness_owed" to "of which the lab still owes a witness",
    "count.as_edge" to "Curated correspondences", "count.edge_personal_scheme" to "of which under \"owner's personal scheme\"",
    "count.as_conflict_groups" to "Places where sources differ", "count.as_conflict" to "Rival values in them", "count.as_conflict_trivial_groups" to "of which differ only in case or punctuation",
    "count.as_decan" to "Decan stream cards (36 decans)", "count.as_tree" to "Sephiroth and paths", "count.as_triad" to "Triads", "count.as_style" to "Style tokens (palette, gold ramp, planet fields)",
    "count.source_motifs" to "Motifs in the lab's file", "count.source_edges" to "Edges in the lab's file")

@Composable
private fun AsAboutTab(core: CoreDb) {
    var meta by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }
    LaunchedEffect(Unit) { meta = withContext(Dispatchers.IO) { runCatching { ArsSacra.meta(core) }.getOrDefault(emptyList()) } }
    val map = remember(meta) { meta.toMap() }
    val dropped = remember(meta) { meta.filter { it.first.startsWith("dropped.") } }
    LazyColumn(Modifier.fillMaxSize(), state = rememberLazyListState()) {
        item(key = "what") {
            Section("What this is", Gold) {
                Text("The ARS SACRA lab's research data, brought in as study notes for this app alone. Every value keeps its scheme and source; " +
                    "where sources disagree, all of them are kept and shown side by side. The labels say what kind of claim each is (historical, symbolic, ritual practice…) " +
                    "and how well the lab could witness it.", color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
            }
        }
        item(key = "kept") {
            Section("Imported", Gold) {
                SelectionContainer { Column { AS_COUNT_LABELS.forEach { (k, label) -> map[k]?.let { KV(label, it) } } } }
            }
        }
        item(key = "dropped") {
            Section("Left out, and why", Gold) {
                SelectionContainer { Column {
                    dropped.forEach { (k, v) ->
                        val parts = k.removePrefix("dropped.").split('.', limit = 2)
                        KV(parts.getOrElse(0) { "" }.removePrefix("as_").replace('_', ' '), "$v: ${parts.getOrElse(1) { "" }}")
                    }
                    map["withheld"]?.let { Text("Not brought in at all: $it", color = Soft, fontSize = 13.sp, lineHeight = 19.sp, modifier = Modifier.padding(top = 8.dp)) }
                } }
            }
        }
        item(key = "tail") { Tailpiece(0, Gold, Modifier.fillMaxWidth().padding(vertical = 16.dp)) }
    }
}
