package net.magnum.arcana

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*

/** Spreads: general, from your books, and your own; app shuffle or physical cards; saved readings and comparisons. */
@Composable
fun SpreadsScreen(core: CoreDb, onBack: () -> Unit, onCard: (String, Boolean) -> Unit, onRite: (String) -> Unit) {
    val ctx = LocalContext.current
    val store = remember { Spreads.Store(ctx) }
    val tarotNames = remember { core.tarot().map { it[0] } }
    val decks = remember { Spreads.Decks(ctx) }
    val kept = remember { store.draft() }                               // the reading on the table, kept until "New reading" (owner, 20 Dec 2026)
    var deckName by rememberSaveable { mutableStateOf(kept?.deck ?: Spreads.TAROT) }
    var makingDeck by rememberSaveable { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    var chosen by remember { mutableStateOf(kept?.spread) }
    var onTable by remember { mutableStateOf(kept) }
    var replacing by remember { mutableStateOf<Spreads.Spread?>(null) }
    fun choose(s: Spreads.Spread) { val d = onTable
        if (d != null && d.cards.isNotEmpty() && !d.saved && d.spread.key != s.key) { replacing = s; return }
        if (d == null || d.spread.key != s.key || d.deck != deckName) { val n = Spreads.Draft(s, deck = deckName); store.saveDraft(n); onTable = n }
        chosen = s }
    replacing?.let { s -> AlertDialog({ replacing = null }, title = { Text("A reading is on the table") }, text = { Text("Lay out ${s.name} instead? The reading on the table is not saved and will be cleared.") },
        confirmButton = { TextButton({ store.clearDraft(); onTable = null; replacing = null; choose(s) }) { Text("New reading") } }, dismissButton = { TextButton({ replacing = null }) { Text("Keep it") } }) }
    var building by rememberSaveable { mutableStateOf(false) }
    // the saved reading open, kept on the phone; Recently opened can ask for one (SpreadsNav.open)
    var openId by net.magnum.ui.rememberKept("spreads:open")
    LaunchedEffect(SpreadsNav.open.value) { SpreadsNav.open.value?.let { openId = it.toString(); chosen = null; SpreadsNav.open.value = null } }
    val open = remember(openId, tick) { openId?.toLongOrNull()?.let { id -> store.readings().firstOrNull { it.id == id } } }
    var comparing by remember { mutableStateOf<Pair<Spreads.Reading, Spreads.Reading>?>(null) }
    var pickN by remember { mutableStateOf<Spreads.SourceSpread?>(null) }

    val deck = remember(deckName, tick) { decks.all().firstOrNull { it.name == deckName } }
    val alts = remember { runCatching { core.tarotAlts() }.getOrDefault(emptyMap()) }
    val thothNames = remember(alts) { tarotNames.map { n -> alts[n]?.thoth?.ifBlank { null } ?: n } }
    val waiteOf = remember(thothNames) { thothNames.zip(tarotNames).toMap() }
    val names = deck?.cards?.map { it.first } ?: if (deckName == Spreads.THOTH) thothNames else tarotNames
    val label = deck?.name ?: deckName
    val toWaite: (String) -> String = { waiteOf[it] ?: it }
    if (makingDeck) { DeckMaker({ decks.save(it); deckName = it.name; makingDeck = false; tick++ }) { makingDeck = false }; return }
    chosen?.let { s -> if (s.size > names.size) { Text("This spread needs ${s.size} cards; the deck has ${names.size}.", Modifier.padding(24.dp)); TextButton({ chosen = null }) { Text("Back") }; return }
        androidx.activity.compose.BackHandler { chosen = null; onTable = store.draft(); tick++ }   // Back leaves the table for the list, not the whole Spreads screen
        key(s.key) { ReadingTable(s, names, store, deck, label, toWaite, { chosen = null; onTable = store.draft(); tick++ }, { store.clearDraft(); onTable = null; chosen = null; tick++ }, onCard, onRite) }; return }
    if (building) { SpreadBuilder({ store.saveCustom(it); building = false; tick++ }) { building = false }; return }
    open?.let { r -> androidx.activity.compose.BackHandler { openId = null; tick++ }
        LaunchedEffect(r.id) { net.magnum.ui.RecentsState.opened(ctx, "reading", "r:${r.id}", r.spread.name + ": " + r.question.ifBlank { r.at.replace('T', ' ') }) }
        SavedReading(r, store, { n, rv -> if (r.deck == Spreads.TAROT || r.deck == Spreads.THOTH) onCard(toWaite(n), rv) }, onRite) { openId = null; tick++ }; return }
    comparing?.let { (a, b) -> androidx.activity.compose.BackHandler { comparing = null }; CompareReadings(a, b) { comparing = null }; return }
    pickN?.let { s -> var n by remember(s) { mutableIntStateOf(s.cards ?: 3) }
        AlertDialog({ pickN = null }, title = { Text(s.title) }, text = { Column {
            Text("Read the procedure first; it says how many cards to deal and how to read them.", fontSize = 13.sp)
            TextButton({ onRite(s.riteId) }) { Text("Open the procedure →") }
            Row(verticalAlignment = Alignment.CenterVertically) { TextButton({ n = (n - 1).coerceAtLeast(1) }) { Text("−") }; Text("$n cards"); TextButton({ n = (n + 1).coerceAtMost(78) }) { Text("+") } } } },
            confirmButton = { TextButton({ pickN = null; choose(Spreads.numbered(s, n)) }) { Text("Lay out") } }, dismissButton = { TextButton({ pickN = null }) { Text("Cancel") } }) }

    val readings = remember(tick) { store.readings() }; val custom = remember(tick) { store.custom() }
    var sel by remember { mutableStateOf(setOf<Long>()) }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Spreads and readings", "Choose a spread, shuffle or enter physical cards, keep and compare", Gold, onBack) }
        item { Section("Deck") {
            @OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
            FlowRow { (listOf(Spreads.TAROT, Spreads.THOTH) + decks.all().map { it.name }).forEach { n -> FilterChip(deckName == n, { deckName = n }, { Text(n) }, Modifier.padding(2.dp)) } }
            Row { TextButton({ makingDeck = true }) { Text("Add an oracle or custom deck") }
                if (deck != null) TextButton({ decks.remove(deck.name); deckName = Spreads.TAROT; tick++ }) { Text("Delete this deck") } } } }
        onTable?.let { d -> item { Section("On the table") {
            Text("${d.spread.name}" + (if (d.question.isNotBlank()) " · ${d.question}" else "") + if (d.cards.isEmpty()) " · not dealt yet" else " · ${d.cards.size} cards" + if (d.saved) " · saved" else "",
                Modifier.fillMaxWidth().clickable { deckName = d.deck; chosen = d.spread }.padding(vertical = 8.dp))
            Row { TextButton({ deckName = d.deck; chosen = d.spread }) { Text("Continue this reading") }; TextButton({ store.clearDraft(); onTable = null }) { Text("New reading") } } } } }
        item { Section("General spreads") { Spreads.general(core).forEach { s ->
            Text("${s.name} · ${s.size} card${if (s.size > 1) "s" else ""}", Modifier.fillMaxWidth().clickable { choose(s) }.padding(vertical = 8.dp))
            Text(s.source, fontSize = 12.sp, color = Dim) } } }
        item { Section("Spreads from your books") { Spreads.SOURCE.forEach { s ->
            Text(s.title + (s.cards?.let { " · $it cards" } ?: ""), Modifier.fillMaxWidth().clickable { pickN = s }.padding(vertical = 7.dp)) } } }
        item { Section("Your own spreads") {
            custom.forEach { s -> Row(verticalAlignment = Alignment.CenterVertically) { Text("${s.name} · ${s.size}", Modifier.weight(1f).clickable { choose(s) }.padding(vertical = 8.dp))
                TextButton({ store.removeCustom(s.key); tick++; net.magnum.ui.UndoState.offer { store.saveCustom(s); tick++ } }) { Text("Delete") } } }
            if (custom.isEmpty()) Text("None yet. Build one below to lay out your own positions.", color = Dim, fontSize = 13.sp)
            TextButton({ building = true }) { Text("Build a new spread") } } }
        item { TextButton({ ArcanaNav.req.value = Screen.DivJournal }, Modifier.padding(horizontal = 12.dp)) { Text("All divination (geomancy, I Ching, runes, scrying too) →") } }
        item { Section("Your readings") {
            if (readings.isEmpty()) Text("Saved readings appear here.", color = Dim, fontSize = 13.sp)
            else Text("Tap to open. Tick two to compare.", color = Dim, fontSize = 12.sp)
            readings.forEach { r -> Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(r.id in sel, { v -> sel = if (v) (sel + r.id).toList().takeLast(2).toSet() else sel - r.id })
                Column(Modifier.weight(1f).clickable { openId = r.id.toString() }.padding(vertical = 6.dp)) { Text("${r.at.replace('T', ' ')} · ${r.spread.name}", fontSize = 13.sp)
                    if (r.question.isNotBlank()) Text(r.question, fontSize = 12.sp, color = Dim) } } }
            if (sel.size == 2) Button({ val (a, b) = readings.filter { it.id in sel }; comparing = a to b }) { Text("Compare the two") } } }
    }
}

/** Set by Recently opened: the saved reading to open. */
object SpreadsNav { val open = mutableStateOf<Long?>(null) }

/** Lay out a spread: question, how the cards are chosen, the table, then save. */
@Composable
private fun ReadingTable(s: Spreads.Spread, names: List<String>, store: Spreads.Store, deck: Spreads.Deck?, label: String, toWaite: (String) -> String, done: () -> Unit, newReading: () -> Unit, onTarotCard: (String, Boolean) -> Unit, onRite: (String) -> Unit) {
    val ctx = LocalContext.current
    var shown by remember { mutableStateOf<Tarot.Drawn?>(null) }
    val onCard: (String, Boolean) -> Unit = { n, r -> if (deck == null) onTarotCard(toWaite(n), r) else shown = Tarot.Drawn(n, r) }
    shown?.let { c -> AlertDialog({ shown = null }, title = { Text(c.card + if (c.reversed) " (reversed)" else "") },
        text = { Text(deck?.cards?.firstOrNull { it.first == c.card }?.second?.ifBlank { "No meaning entered for this card." } ?: "") }, confirmButton = { TextButton({ shown = null }) { Text("Close") } }) }
    // Everything on the table is read from, and written back to, the kept draft: leaving, opening a card or closing the app keeps it.
    val d0 = remember { store.draft()?.takeIf { it.spread.key == s.key } ?: Spreads.Draft(s, deck = label) }
    var question by rememberSaveable { mutableStateOf(d0.question) }
    var method by remember { mutableStateOf(d0.method) }
    var cards by remember { mutableStateOf(d0.cards) }
    var receipt by rememberSaveable { mutableStateOf(d0.receipt) }
    var notes by rememberSaveable { mutableStateOf(d0.notes) }
    var saved by rememberSaveable { mutableStateOf(d0.saved) }
    LaunchedEffect(question, method, cards, receipt, notes, saved) { store.saveDraft(Spreads.Draft(s, question, method, receipt, cards, notes, saved, d0.deck)) }
    if (method == Spreads.Method.APP && cards.isEmpty()) {
        TarotCast(names, s.size, s.name, deck = deck?.name ?: if (label == Spreads.THOTH) "thoth" else null, reversalsOverride = deck?.reversals, onDone = { r -> cards = r.cards; receipt = r.receipt }, onCancel = { method = null }); return }
    if (method == Spreads.Method.PHYSICAL && cards.size < s.size) {
        ManualEntry(s.positions[cards.size].label, cards.size + 1, s.size, names.filter { n -> cards.none { it.card == n } }, { cards = cards + it }) { if (cards.isEmpty()) method = null else cards = cards.dropLast(1) }; return }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar(s.name, s.source + " · " + label, Gold, done) }
        s.riteId?.let { id -> item { TextButton({ onRite(id) }, Modifier.padding(horizontal = 12.dp)) { Text("The procedure from your book →") } } }
        if (method == null) {
            item { Column(Modifier.padding(16.dp)) {
                OutlinedTextField(question, { question = it }, Modifier.fillMaxWidth(), label = { Text("Your question (optional)") })
                Spacer(Modifier.height(12.dp)); Text("How will the cards be chosen?", color = Gold)
                Button({ method = Spreads.Method.APP }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("Shuffle in the app") }
                OutlinedButton({ method = Spreads.Method.PHYSICAL }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("I'm using my own cards: enter them") }
                Text("The app's shuffle comes from your touches and the phone's secure random source; nothing steers the result.", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 8.dp))
                Spacer(Modifier.height(12.dp)); SpreadLayout(s, emptyList()) { } } }
        } else {
            item { SpreadLayout(s, cards) { i -> cards.getOrNull(i)?.let { onCard(it.card, it.reversed) } } }
            items(s.size) { i -> val c = cards[i]; val p = s.positions[i]
                Column(Modifier.fillMaxWidth().clickable { onCard(c.card, c.reversed) }.padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text("${i + 1}. ${p.label}: ${c.card}${if (c.reversed) " (reversed)" else ""}", fontSize = 14.sp)
                    if (p.meaning.isNotBlank()) Text(p.meaning, fontSize = 12.sp, color = Dim) } }
            item { GlanceSection(cards) }
            if (deck == null) item { ReadFromBooks { ReaderRequest(question, notes, label, s.name, method!!.label + if (receipt.isNotBlank()) " · $receipt" else "", cards.mapIndexed { i, c -> ReaderCard(toWaite(c.card), c.reversed, s.positions[i].label, s.positions[i].meaning, c.card) }) } }
            item { Column(Modifier.padding(16.dp)) {
                Text(method!!.label + if (receipt.isNotBlank()) " · $receipt" else "", fontSize = 12.sp, color = Dim)
                OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Your notes") }, minLines = 3)
                if (!saved) Button({ val now = java.time.LocalDateTime.now().toString().take(16)
                    val r = Spreads.Reading(System.currentTimeMillis(), now, s, question, method!!, receipt, cards, notes, label); store.save(r)
                    UserDb(ctx).add(LedgerEntry(0, now, if (deck == null) "Tarot" else "Oracle", s.name + (if (label != Spreads.TAROT) " · $label" else ""), question, "", cards.mapIndexed { i, c -> "${i + 1}. ${s.positions[i].label}: ${c.card}${if (c.reversed) " (reversed)" else ""}" }.joinToString("\n") + "\n" + method!!.label + "\n" + notes, ""))
                    saved = true }, Modifier.padding(top = 8.dp)) { Text("Save the reading") } else Text("Saved to your readings and journal.", color = Gold)
                OutlinedButton(newReading, Modifier.padding(top = 8.dp)) { Text("New reading") } } }
        }
    }
}

/** The reading at a glance: element balance, trumps, courts, repeated numbers, reversals, and each card's elemental dignity. */
@Composable
fun GlanceSection(cards: List<Tarot.Drawn>) {
    if (cards.isEmpty()) return
    val g = remember(cards) { Spreads.glance(cards) }
    Section("At a glance") {
        Text(g.elements.entries.joinToString(" · ") { "${it.value} ${it.key}" } + " · ${g.majors} trump${if (g.majors == 1) "" else "s"} · ${g.courts} court${if (g.courts == 1) "" else "s"} · ${g.reversed} reversed", fontSize = 13.sp)
        g.dominant?.let { Text("$it leads the reading.", fontSize = 12.sp, color = Gold) }
        if (g.lacking.isNotEmpty()) Text("No ${g.lacking.joinToString(" or ")} cards.", fontSize = 12.sp, color = Dim)
        if (g.majors * 2 > g.total) Text("More than half are trumps: larger forces than the questioner's own choices are at work (the common reading).", fontSize = 12.sp, color = Dim)
        g.repeatedRanks.forEach { (r, n) -> Text("$n ${r}s", fontSize = 12.sp, color = Gold) }
        Text("Elemental dignity (Book T: by the cards on either side)", Modifier.padding(top = 8.dp), fontSize = 12.sp, color = Gold)
        g.dignities.forEach { d -> Text("${d.index + 1}. ${d.card}: ${d.dignity}", fontSize = 12.sp) }
        Text("Neighbours are taken in the order the spread lays the cards. Fire and Water, Air and Earth weaken each other; the rest support.", fontSize = 12.sp, color = Dim)
        val sky = remember(cards) { skyLines(cards) }
        if (sky.isNotEmpty()) {
            Text("The cards on your chart and today's sky", Modifier.padding(top = 8.dp), fontSize = 12.sp, color = Gold)
            sky.forEach { Text(it, fontSize = 12.sp) }
            Text("Golden Dawn attributions: trumps to signs and planets, small cards to decans, Kings, Queens and Knights to 30° from the 21st degree. Aces and Pages rule an element only.", fontSize = 12.sp, color = Dim)
        }
    }
}

/** For each card with a place in the sky: the natal bodies it holds (if birth data is set) and the bodies there now. Plain code, no Result, outside list lambdas. */
private fun skyLines(cards: List<Tarot.Drawn>): List<String> {
    val out = ArrayList<String>()
    var natal: Map<String, Double> = emptyMap(); var now: Map<String, Double> = emptyMap(); var asc = 0.0
    try {
        val eng = AstroEngine()
        if (Natal.isSet) { natal = Natal.positions(eng); asc = Natal.ASC }
        val t = eng.time(java.time.ZonedDateTime.now()); val m = HashMap<String, Double>()
        for (b in Natal.BODIES) { try { m[b] = eng.longitude(b, t) } catch (e: Exception) { } }
        now = m
    } catch (e: Exception) { System.err.println("Magnum: " + e) }
    for (c in cards) {
        val s = TarotSky.of(c.card) ?: continue
        if (s.label.isEmpty()) continue
        val from = s.from; val planet = s.planet
        val parts = ArrayList<String>()
        val n = TarotSky.touches(s, natal)
        if (n.isNotEmpty()) parts.add("your " + n.joinToString(", ") { b -> if (s.planet != null) "$b in ${Hellenistic.sign(natal.getValue(b))}, place ${Hellenistic.place(natal.getValue(b), asc)}" else b })
        else if (from != null && natal.isNotEmpty()) { val h = Hellenistic.place(from + 1, asc); parts.add("your ${NatalRead.ordinal(h)} place") }
        val t = TarotSky.touches(s, now)
        if (t.isNotEmpty() && s.planet == null) parts.add("now: " + t.joinToString(", "))
        else if (planet != null) { val p = now[planet]; if (p != null) parts.add("$planet now in ${Hellenistic.sign(p)}") }
        out.add("${c.card} · ${s.label}" + if (parts.isEmpty()) "" else " · " + parts.joinToString(" · "))
    }
    return out
}

/** Physical cards: pick each card in turn and say if it lies reversed. */
@Composable
private fun ManualEntry(position: String, n: Int, of: Int, names: List<String>, pick: (Tarot.Drawn) -> Unit, back: () -> Unit) {
    var q by remember(n) { mutableStateOf("") }; var rev by remember(n) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Card $n of $of", position, Gold, back)
        Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(q, { q = it }, Modifier.weight(1f), label = { Text("Find the card") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } })
            Spacer(Modifier.width(8.dp)); Text("Reversed", fontSize = 12.sp); Switch(rev, { rev = it }) }
        LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) { val f = names.filter { it.contains(q.trim(), true) }
            items(f.size) { i -> Text(f[i], Modifier.fillMaxWidth().clickable { pick(Tarot.Drawn(f[i], rev)) }.padding(horizontal = 16.dp, vertical = 10.dp)) } }
    }
}

/** The spread drawn as its figure; tiles show the card name once dealt. */
@Composable
fun SpreadLayout(s: Spreads.Spread, cards: List<Tarot.Drawn>, tap: (Int) -> Unit) {
    val maxX = (s.positions.maxOfOrNull { it.x } ?: 0f) + 1f; val maxY = (s.positions.maxOfOrNull { it.y } ?: 0f) + 1f
    BoxWithConstraints(Modifier.fillMaxWidth().padding(12.dp)) {
        val cw = (maxWidth / maxX).coerceAtMost(86.dp); val ch = cw * 1.45f
        Box(Modifier.width(cw * maxX).height(ch * maxY).align(Alignment.Center)) {
            s.positions.forEachIndexed { i, p -> val c = cards.getOrNull(i)
                Box(Modifier.offset(cw * p.x, ch * p.y).size(cw * 0.9f, ch * 0.9f).let { if (p.crossed) it.rotate(90f) else it }
                    .background(if (c != null) Raised else Color.Transparent, RoundedCornerShape(6.dp)).border(1.dp, Gold.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                    .clickable { tap(i) }.padding(3.dp), contentAlignment = Alignment.Center) {
                    Text(if (c != null) c.card + if (c.reversed) " ↓" else "" else "${i + 1}", fontSize = if (c != null) 9.sp else 12.sp, textAlign = TextAlign.Center, lineHeight = 10.sp) } }
        }
    }
}

@Composable
private fun SavedReading(r: Spreads.Reading, store: Spreads.Store, onCard: (String, Boolean) -> Unit, onRite: (String) -> Unit, back: () -> Unit) {
    var notes by remember { mutableStateOf(r.notes) }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar(r.spread.name, r.at.replace('T', ' '), Gold, back) }
        if (r.question.isNotBlank()) item { Text(r.question, Modifier.padding(horizontal = 16.dp), color = Gold) }
        r.spread.riteId?.let { id -> item { TextButton({ onRite(id) }, Modifier.padding(horizontal = 12.dp)) { Text("The procedure from your book →") } } }
        item { SpreadLayout(r.spread, r.cards) { i -> r.cards.getOrNull(i)?.let { onCard(it.card, it.reversed) } } }
        items(r.cards.size) { i -> val c = r.cards[i]
            Text("${i + 1}. ${r.spread.positions.getOrNull(i)?.label ?: ""}: ${c.card}${if (c.reversed) " (reversed)" else ""}", Modifier.fillMaxWidth().clickable { onCard(c.card, c.reversed) }.padding(horizontal = 16.dp, vertical = 5.dp)) }
        item { GlanceSection(r.cards) }
        item { Column(Modifier.padding(16.dp)) { Text(r.method.label + if (r.receipt.isNotBlank()) " · ${r.receipt}" else "", fontSize = 12.sp, color = Dim)
            OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Notes, and later what came of it") }, minLines = 3)
            Row { TextButton({ store.save(r.copy(notes = notes)); back() }) { Text("Save notes") }; TextButton({ store.remove(r.id); back(); net.magnum.ui.UndoState.offer { store.save(r); net.magnum.ui.RecentsState.tick.intValue++ } }) { Text("Delete reading") } } } }
    }
}

@Composable
private fun CompareReadings(a: Spreads.Reading, b: Spreads.Reading, back: () -> Unit) {
    val c = remember(a, b) { Spreads.compare(a, b) }
    fun p(x: Spreads.Profile) = "${x.total} cards: ${x.majors} Major · " + x.suits.entries.joinToString(" · ") { "${it.value} ${it.key}" } + " · ${x.reversed} reversed"
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Compare readings", "${a.at.replace('T', ' ')}  ·  ${b.at.replace('T', ' ')}", Gold, back) }
        item { Section("Cards in both") { Text(c.shared.ifEmpty { listOf("None") }.joinToString(", ")) } }
        item { Section("Only in the first (${a.spread.name})") { Text(c.onlyA.ifEmpty { listOf("None") }.joinToString(", ")); Text(p(c.a), fontSize = 12.sp, color = Dim) } }
        item { Section("Only in the second (${b.spread.name})") { Text(c.onlyB.ifEmpty { listOf("None") }.joinToString(", ")); Text(p(c.b), fontSize = 12.sp, color = Dim) } }
    }
}

/** Builder: name the spread, add positions, choose columns; positions fill the grid row by row. */
@Composable
private fun SpreadBuilder(save: (Spreads.Spread) -> Unit, cancel: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }; var cols by remember { mutableIntStateOf(3) }
    var label by rememberSaveable { mutableStateOf("") }; var meaning by rememberSaveable { mutableStateOf("") }; var crossed by rememberSaveable { mutableStateOf(false) }
    var pos by remember { mutableStateOf(listOf<Triple<String, String, Boolean>>()) }
    val spread = Spreads.Spread("my:" + name.lowercase().replace(Regex("[^a-z0-9]+"), "-").ifBlank { "spread" }, name.ifBlank { "My spread" }, run {
        var slot = -1; pos.mapIndexed { i, (l, m, x) -> val across = x && i > 0; if (!across) slot++
            Spreads.Pos(l, m, (slot % cols).toFloat(), (slot / cols).toFloat(), across) } }, "Your own", custom = true)
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Build a spread", "Name it, add positions in dealing order", Gold, cancel) }
        item { Column(Modifier.padding(16.dp)) {
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Spread name") })
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Columns: $cols", Modifier.weight(1f)); TextButton({ cols = (cols - 1).coerceAtLeast(1) }) { Text("−") }; TextButton({ cols = (cols + 1).coerceAtMost(8) }) { Text("+") } }
            OutlinedTextField(label, { label = it }, Modifier.fillMaxWidth(), label = { Text("Position ${pos.size + 1} name") })
            OutlinedTextField(meaning, { meaning = it }, Modifier.fillMaxWidth(), label = { Text("What it shows (optional)") })
            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(crossed, { crossed = it }); Text("Lies across the previous card", fontSize = 13.sp) }
            Row { TextButton({ if (label.isNotBlank()) { pos = pos + Triple(label.trim(), meaning.trim(), crossed && pos.isNotEmpty()); label = ""; meaning = ""; crossed = false } }) { Text("Add position") }
                if (pos.isNotEmpty()) TextButton({ pos = pos.dropLast(1) }) { Text("Remove last") } } } }
        item { SpreadLayout(spread, emptyList()) { } }
        items(pos.size) { i -> Text("${i + 1}. ${pos[i].first}${if (pos[i].third) " (across)" else ""}" + if (pos[i].second.isNotBlank()) " · ${pos[i].second}" else "", Modifier.padding(horizontal = 16.dp, vertical = 3.dp), fontSize = 13.sp) }
        item { Button({ if (name.isNotBlank() && pos.isNotEmpty()) save(spread) }, Modifier.padding(16.dp), enabled = name.isNotBlank() && pos.isNotEmpty()) { Text("Save spread") } }
    }
}

/** Make a deck: name it and paste one card a line, "Name — meaning". */
@Composable
private fun DeckMaker(save: (Spreads.Deck) -> Unit, cancel: () -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }; var text by rememberSaveable { mutableStateOf("") }; var rev by rememberSaveable { mutableStateOf(false) }
    val d = Spreads.parseDeck(name, text, rev)
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("New deck", "An oracle deck you own, or one you design", Gold, cancel) }
        item { Column(Modifier.padding(16.dp)) {
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("Deck name") })
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().padding(top = 8.dp), minLines = 8, label = { Text("Cards, one a line: Name — meaning") }, trailingIcon = { net.magnum.ui.ClearButton(text) { text = "" } })
            Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(rev, { rev = it }); Text("Use reversals with this deck", fontSize = 13.sp) }
            Text("${d.cards.size} cards read from the text.", color = Dim, fontSize = 12.sp)
            Button({ save(d) }, enabled = d.name.isNotBlank() && d.name != Spreads.TAROT && d.cards.size >= 2, modifier = Modifier.padding(top = 8.dp)) { Text("Save deck") } } }
        items(d.cards.size) { i -> Text("${d.cards[i].first}" + if (d.cards[i].second.isNotBlank()) " · ${d.cards[i].second}" else "", Modifier.padding(horizontal = 16.dp, vertical = 2.dp), fontSize = 12.sp) }
    }
}
