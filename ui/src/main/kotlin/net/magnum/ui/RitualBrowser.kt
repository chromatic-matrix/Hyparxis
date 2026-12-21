package net.magnum.ui

import androidx.compose.foundation.border

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.launch
import net.magnum.core.CoreDb
import net.magnum.core.Ritual
import net.magnum.core.RitualTaxonomy

/**
 * RITUAL-NAV-001. Where the reader is in the ritual library: search, filters, the section in view and the scroll position.
 * Held outside the screen (and written to prefs "rituals") so that opening a rite and coming back, changing tab, or the app being
 * closed and reopened all return to the same place. Favourites and recently opened rites live here too; nothing leaves the phone.
 */
object RitualBrowserState {
    var query by mutableStateOf(RitualTaxonomy.Query())
    var index by mutableIntStateOf(0)
    var offset by mutableIntStateOf(0)
    var compact by mutableStateOf(false)
    var favourites by mutableStateOf(setOf<String>())
    var recent by mutableStateOf(listOf<String>())
    private var loaded = false

    fun load(ctx: Context) {
        if (loaded) return; loaded = true
        val p = ctx.getSharedPreferences("rituals", Context.MODE_PRIVATE)
        favourites = p.getStringSet("fav", emptySet())!!.toSet()
        recent = p.getString("recent", "")!!.split('|').filter { it.isNotBlank() }
        compact = p.getBoolean("compact", false)
        if (p.getInt("v", 0) == RitualTaxonomy.VERSION) {                        // a saved place is only valid for the mapping it was saved under
            query = RitualTaxonomy.Query(p.getString("q", "")!!, p.getString("trad", "")!!, p.getStringSet("tags", emptySet())!!.toSet(),
                p.getBoolean("full", false), p.getBoolean("favOnly", false), p.getBoolean("recentOnly", false))
            index = p.getInt("index", 0); offset = p.getInt("offset", 0)
        }
    }
    fun save(ctx: Context) {
        ctx.getSharedPreferences("rituals", Context.MODE_PRIVATE).edit().putInt("v", RitualTaxonomy.VERSION).putString("q", query.text).putString("trad", query.tradition)
            .putStringSet("tags", query.tags).putBoolean("full", query.fullOnly).putBoolean("favOnly", query.favouritesOnly).putBoolean("recentOnly", query.recentOnly)
            .putInt("index", index).putInt("offset", offset).putBoolean("compact", compact).putStringSet("fav", favourites).putString("recent", recent.joinToString("|")).apply()
    }
    fun toggleFavourite(ctx: Context, id: String) { favourites = if (id in favourites) favourites - id else favourites + id; save(ctx) }
    fun opened(ctx: Context, id: String) { recent = (listOf(id) + recent.filter { it != id }).take(30); save(ctx) }
    /** Tests and "forget my place": memory is dropped and the next load reads the phone's copy. */
    fun forgetMemory() { query = RitualTaxonomy.Query(); index = 0; offset = 0; compact = false; favourites = emptySet(); recent = emptyList(); loaded = false }
}

@Composable
private fun SectionRule(accent: Color) {
    val edge = LocalCosmos.current.let { if (it.on) it.glass.edge.map { c -> c.c() } else listOf(accent, accent.copy(alpha = 0.2f)) }
    Canvas(Modifier.fillMaxWidth().height(2.dp)) { drawLine(Brush.horizontalGradient(edge + Color.Transparent), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), strokeWidth = size.height) }
}

/**
 * The ritual library with a category bar. The list always holds every rite that passes the search and filters, in sections; a tab does
 * not filter, it JUMPS to its section's heading, and the tab in step with the list changes as you scroll. Opening a rite keeps your place.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RitualBrowser(core: CoreDb, accent: Color = Gold, onOpen: (String) -> Unit) {
    // read once, off the main thread (audit D-13: 10,000 rites with their records); scrolling and jumping touch no database
    val loaded by produceState<List<Ritual>?>(null, core) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { core.rituals() }.getOrDefault(emptyList()) } }
    val everything = loaded
    if (everything == null) { Text("Opening the rituals…", Modifier.padding(16.dp), color = Dim); return }
    RitualBrowserLoaded(everything, accent, onOpen)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RitualBrowserLoaded(everything: List<Ritual>, accent: Color, onOpen: (String) -> Unit) {
    val ctx = LocalContext.current
    val st = RitualBrowserState
    remember { st.load(ctx); 0 }
    // flagged workings (harm, binding, compelling; audit D-02/D-03): listed only while the shared switch is on, with the warning; never in Best now
    var showFlagged by remember { mutableStateOf(net.magnum.core.RiteFlags.showFlagged(ctx)) }
    val all = remember(everything, showFlagged) { net.magnum.core.RiteFlags.visible(everything, showFlagged) }
    val hiddenFlagged = remember(everything, showFlagged) { net.magnum.core.RiteFlags.hiddenCount(everything, showFlagged) }
    val sections = remember(all, st.query, st.favourites, st.recent) { RitualTaxonomy.sections(all, st.query, st.favourites, st.recent) }
    val headers = remember(sections) { RitualTaxonomy.headerIndices(sections) }
    val shown = remember(sections) { sections.sumOf { it.rites.size } }
    val total = remember(sections) { shown + sections.size }
    val list = rememberLazyListState(st.index.coerceIn(0, (total - 1).coerceAtLeast(0)), st.offset)
    val scope = rememberCoroutineScope()
    var jumpingTo by remember { mutableStateOf<Int?>(null) }                     // while a tab's jump is under way the tab stays lit: no flicker, no loop
    val inView by remember(headers) { derivedStateOf { RitualTaxonomy.sectionAt(headers, list.firstVisibleItemIndex) } }
    val selected = (jumpingTo ?: inView).coerceIn(0, (sections.size - 1).coerceAtLeast(0))
    var filtersOpen by remember { mutableStateOf(st.query.tradition.isNotEmpty() || st.query.tags.isNotEmpty()) }
    var indexOpen by rememberSaveable { mutableStateOf(false) }
    var bestOpen by rememberSaveable { mutableStateOf(false) }
    // 0.40 timing advisor: every rite scored for this hour (recomputed every 10 minutes), shown as a badge; "Best now" lists the top
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) { while (true) { kotlinx.coroutines.delay(600_000); tick++ } }
    val scores by produceState<Map<String, net.magnum.core.RitualTiming.Score>>(emptyMap(), all, tick) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { runCatching {
            val sky = net.magnum.core.RitualTiming.skyAt(net.magnum.core.AstroEngine(), java.time.ZonedDateTime.now(net.magnum.core.Settings.current.zone))
            all.associate { r -> r.id to net.magnum.core.RitualTiming.score(r.name, r.family, r.record?.optString("timing")?.ifBlank { null } ?: r.timing, r.record?.optString("objective") ?: "", sky) } }.getOrDefault(emptyMap()) } }

    fun jump(i: Int) { if (i !in sections.indices) return; jumpingTo = i; scope.launch { try { list.scrollToItem(headers[i]) } finally { jumpingTo = null } } }
    fun setQuery(q: RitualTaxonomy.Query) { st.query = q; st.index = 0; st.offset = 0; scope.launch { list.scrollToItem(0) }; st.save(ctx) }

    // the place is written down when the list comes to rest, not on every frame
    LaunchedEffect(list) {
        snapshotFlow { list.isScrollInProgress }.distinctUntilChanged().filter { !it }.collect { st.index = list.firstVisibleItemIndex; st.offset = list.firstVisibleItemScrollOffset; st.save(ctx) }
    }
    DisposableEffect(Unit) { onDispose { st.index = list.firstVisibleItemIndex; st.offset = list.firstVisibleItemScrollOffset; st.save(ctx) } }

    Column {
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 4.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(st.query.text, { setQuery(st.query.copy(text = it)) }, Modifier.weight(1f), label = { Text("Search rituals") }, singleLine = true,
                trailingIcon = { ClearButton(st.query.text) { setQuery(st.query.copy(text = "")) } })
            TextButton({ filtersOpen = !filtersOpen }, Modifier.heightIn(min = 48.dp)) { Text(if (filtersOpen) "Hide filters" else "Filters") }
        }
        RememberSearch("rituals", st.query.text); SearchHistoryChips("rituals", st.query.text.isEmpty()) { setQuery(st.query.copy(text = it)) }
        if (filtersOpen) Column(Modifier.padding(horizontal = 8.dp)) {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                FilterChip(st.query.fullOnly, { setQuery(st.query.copy(fullOnly = !st.query.fullOnly)) }, { Text("Full text") }, Modifier.padding(2.dp))
                FilterChip(st.query.favouritesOnly, { setQuery(st.query.copy(favouritesOnly = !st.query.favouritesOnly)) }, { Text("★ Favourites ${st.favourites.size}") }, Modifier.padding(2.dp))
                FilterChip(st.query.recentOnly, { setQuery(st.query.copy(recentOnly = !st.query.recentOnly)) }, { Text("Recently opened") }, Modifier.padding(2.dp))
                FilterChip(st.compact, { st.compact = !st.compact; st.save(ctx) }, { Text("Compact rows") }, Modifier.padding(2.dp))
            }
            Row(Modifier.horizontalScroll(rememberScrollState())) { RitualTaxonomy.TRADITIONS.forEach { t ->
                FilterChip(st.query.tradition == t, { setQuery(st.query.copy(tradition = if (st.query.tradition == t) "" else t)) }, { Text(t) }, Modifier.padding(2.dp)) } }
            Row(Modifier.horizontalScroll(rememberScrollState())) { RitualTaxonomy.TAGS.forEach { t ->
                FilterChip(t in st.query.tags, { setQuery(st.query.copy(tags = if (t in st.query.tags) st.query.tags - t else st.query.tags + t)) }, { Text(t) }, Modifier.padding(2.dp)) } }

            Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("Show flagged workings (harm, binding, compelling)", Modifier.weight(1f), fontSize = 13.sp, color = Soft)
                Switch(showFlagged, { showFlagged = it; net.magnum.core.RiteFlags.setShowFlagged(ctx, it) }, Modifier.semantics { contentDescription = "Show flagged workings" }) }
            if (!showFlagged && hiddenFlagged > 0) Text("$hiddenFlagged flagged workings are hidden. Turn the switch on to see them.", Modifier.padding(horizontal = 8.dp), fontSize = 12.sp, color = Dim)
        }
        if (showFlagged) Text(net.magnum.core.RiteFlags.WARNING, Modifier.padding(horizontal = 16.dp, vertical = 2.dp), fontSize = 12.sp, color = WarnRed)
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(if (st.query.active) "$shown of ${all.size} rites" else "${all.size} rites in ${sections.size} sections", Modifier.weight(1f), fontSize = 12.sp, color = Dim)
            if (st.query.active) TextButton({ setQuery(RitualTaxonomy.Query()) }) { Text("Clear all") }
            TextButton({ bestOpen = true }, Modifier.heightIn(min = 48.dp), enabled = scores.isNotEmpty()) { Text("✦ Best now") }
            TextButton({ indexOpen = true }, Modifier.heightIn(min = 48.dp)) { Text("Sections ☰") }
        }
        if (sections.isEmpty()) {
            Section("No rites match", accent) {
                Text("Nothing in the library passes this search and these filters together.", fontSize = 13.sp)
                TextButton({ setQuery(RitualTaxonomy.Query()) }) { Text("Clear search and filters") }
            }
            return@Column
        }
        // the category bar: fixed above the list, scrolls sideways, keeps the lit tab in view
        ScrollableTabRow(selected, containerColor = Color.Transparent, contentColor = accent, edgePadding = 8.dp, divider = {}) {
            sections.forEachIndexed { i, s ->
                Tab(selected == i, { jump(i) }, Modifier.heightIn(min = 48.dp).semantics { contentDescription = "${s.category.label}, ${s.rites.size} rites. Jump to this section" },
                    selectedContentColor = accent, unselectedContentColor = Dim) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(s.category.label, fontSize = 14.sp, fontWeight = if (selected == i) FontWeight.Bold else FontWeight.Normal, maxLines = 1)
                        Text("  ${s.rites.size}", fontSize = 12.sp, color = Dim, maxLines = 1)
                    }
                }
            }
        }
        SectionRule(accent)
        LazyColumn(Modifier.fillMaxSize(), state = list) {
            sections.forEach { s ->
                item(key = "h:" + s.category.key, contentType = "header") {
                    Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 4.dp).semantics { heading() }) {
                        Row(verticalAlignment = Alignment.Bottom) {
                            Text(s.category.label.uppercase(), color = accent, fontSize = 13.sp, letterSpacing = 2.sp, fontWeight = FontWeight.Bold)
                            Text("   ${s.rites.size}", color = Dim, fontSize = 12.sp)
                        }
                        Text(s.category.about, color = Dim, fontSize = 12.sp, lineHeight = 14.sp)
                    }
                }
                items(s.rites, key = { it.id }, contentType = { "rite" }) { r -> RiteRow(r, st.compact, r.id in st.favourites, accent, { st.toggleFavourite(ctx, r.id) }, scores[r.id]) { st.opened(ctx, r.id); onOpen(r.id) } }
            }
            item(key = "end") { Spacer(Modifier.height(48.dp)) }
        }
    }
    if (bestOpen) Dialog(onDismissRequest = { bestOpen = false }) {
        Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp), color = Color(0xFF14121F)) {
            val top = remember(scores) { net.magnum.core.RiteFlags.suggestible(all).filter { net.magnum.core.RitualTaxonomy.categoryOf(it) != "historical" }.sortedByDescending { scores[it.id]?.total ?: 0 }.take(40) }
            LazyColumn(Modifier.padding(vertical = 10.dp), state = net.magnum.ui.rememberKeptListState()) {
                item { Text("Best aligned now", Modifier.padding(horizontal = 18.dp, vertical = 6.dp), color = accent, fontSize = 17.sp, fontFamily = TitleFont)
                    Text("Scored for this hour: the rite's planet and its day and hour, its own timing line, the Moon's phase and void, and transits to your chart. Baneful rites are left out of this list.",
                        Modifier.padding(horizontal = 18.dp), fontSize = 12.sp, color = Dim) }
                items(top, key = { "best:" + it.id }) { r -> val sc = scores[r.id]
                    Row(Modifier.fillMaxWidth().clickable { bestOpen = false; st.opened(ctx, r.id); onOpen(r.id) }.heightIn(min = 48.dp).padding(horizontal = 18.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        sc?.let { ScoreBadge(it) }
                        Column(Modifier.weight(1f).padding(start = 10.dp)) { Text(r.name, fontSize = 14.sp, color = Ink, maxLines = 2)
                            Text(sc?.reasons?.filter { it.good == true }?.take(2)?.joinToString(" · ") { it.text } ?: "", fontSize = 12.sp, color = Dim, maxLines = 2) } } }
            }
        }
    }
    if (indexOpen) Dialog(onDismissRequest = { indexOpen = false }) {
        Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp), color = Color(0xFF14121F)) {
            LazyColumn(Modifier.padding(vertical = 10.dp), state = net.magnum.ui.rememberKeptListState()) {
                item { Text("Jump to a section", Modifier.padding(horizontal = 18.dp, vertical = 8.dp), color = accent, fontSize = 16.sp) }
                items(sections.size) { i -> val s = sections[i]
                    Column(Modifier.fillMaxWidth().clickable { indexOpen = false; jump(i) }.heightIn(min = 48.dp).padding(horizontal = 18.dp, vertical = 8.dp)) {
                        Text("${s.category.label}  ·  ${s.rites.size}", fontSize = 15.sp, color = if (i == selected) accent else Ink)
                        Text(s.category.about, fontSize = 12.sp, color = Dim, lineHeight = 14.sp) } }
            }
        }
    }
}

@Composable
private fun RiteRow(r: Ritual, compact: Boolean, fav: Boolean, accent: Color, onFav: () -> Unit, score: net.magnum.core.RitualTiming.Score? = null, onOpen: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onOpen).heightIn(min = 48.dp).padding(start = 16.dp, end = 4.dp, top = if (compact) 2.dp else 8.dp, bottom = if (compact) 2.dp else 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(r.name, fontSize = 15.sp, maxLines = if (compact) 1 else 3, overflow = TextOverflow.Ellipsis)
            if (!compact) Text("${RitualTaxonomy.baseFamily(r.family)} · ${r.layer} · ${r.textStatus}", color = Dim, fontSize = 12.sp, lineHeight = 14.sp)
        }
        score?.let { ScoreBadge(it) }
        if (r.record != null) Text("FULL", Modifier.padding(horizontal = 6.dp), color = accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Box(Modifier.size(48.dp).toggleable(fav, role = Role.Checkbox, onValueChange = { onFav() }).semantics { contentDescription = "Favourite: ${r.name}"; stateDescription = if (fav) "in favourites" else "not in favourites" },
            contentAlignment = Alignment.Center) { Text(if (fav) "★" else "☆", fontSize = 20.sp, color = if (fav) accent else Dim) }
    }
}

/** The timing score as a small pill: number and a colour for Excellent / Good / Fair / Wait (with the word for TalkBack). */
@Composable
fun ScoreBadge(sc: net.magnum.core.RitualTiming.Score) {
    val c = when (sc.label) { "Excellent" -> Gold; "Good" -> Color(0xFF6FBF9F); "Fair" -> Soft; else -> Dim }
    Box(Modifier.padding(horizontal = 4.dp).border(1.dp, c, androidx.compose.foundation.shape.RoundedCornerShape(10.dp)).padding(horizontal = 6.dp, vertical = 1.dp)
        .semantics { contentDescription = "Timing ${sc.label}, ${sc.total} of 100" }) { Text("${sc.total}", color = c, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
}
