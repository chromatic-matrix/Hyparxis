package net.magnum.suite

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*
import org.json.JSONObject

/**
 * The owner's own oracle deck, painted by him in Flow (24 Dec 2026: "the full oracle deck is 300+ cards"). It comes in a pack: data/flowdeck.cards.json and art_hi/flowdeck_NNNN.webp.
 * A card's title and line are what is written on the card itself, read from it and never completed; where he made a card more than once every version is kept and he chooses which shows.
 */
object FlowDeck {
    data class Card(val id: String, val title: String, val sub: String, val pics: List<String>, val unsure: Boolean)
    class Deck(val cards: List<Card>, val untitled: List<String>)
    private var kept: Pair<Int, Deck?>? = null
    fun load(ctx: Context): Deck? { val g = Packs.generation.intValue; kept?.let { if (it.first == g) return it.second }; val dropped = gone(ctx)
        val d = runCatching { Packs.data(ctx, "flowdeck").firstOrNull()?.let { f -> val o = JSONObject(f.readText()); val a = o.getJSONArray("cards")
            Deck(List(a.length()) { i -> a.getJSONObject(i).let { c -> Card(c.getString("id"), c.getString("title"), c.optString("sub"), c.getJSONArray("pics").let { p -> List(p.length()) { p.getString(it) } }.filter { Packs.file(ctx, "art_hi/$it.webp") != null }.let { l -> l.filter { it !in dropped }.ifEmpty { l.take(1) } }, c.optBoolean("unsure")) } }.filter { it.pics.isNotEmpty() },   /* only cards whose picture is on the phone */
                o.optJSONArray("untitled")?.let { u -> List(u.length()) { u.getString(it) } }.orEmpty()) } }.getOrNull()
        kept = g to d; return d }
    /** A card's reading, composed from the owner's mined books (24 Dec 2026: "create the meanings from all the research"). [basis] says how much of it rests on his books. */
    data class Meaning(val group: String, val sub: String, val keys: List<String>, val text: String, val light: String, val shadow: String, val ask: String, val sources: List<Pair<String, String>>, val basis: String)
    /** [apart]: cards kept out of readings: "title" = the deck's own title cards, still shown; "tarot" = tarot-titled pictures taken out of the deck (owner, 24 Dec 2026). */
    class Meanings(val by: Map<String, Meaning>, val books: Map<String, String>, private val fixed: Map<String, String> = emptyMap(), var takenOut: Set<String> = emptySet()) {
        /** With the cards he took out himself ("If there are duplicates I will remove them", 25 Dec 2026): never drawn, never counted, and put back with one tap. */
        val apart: Map<String, String> get() = if (takenOut.isEmpty()) fixed else fixed + takenOut.associateWith { "out" }
        val groups: List<Pair<String, Int>> get() = by.filterKeys { it !in apart }.values.groupingBy { it.group }.eachCount().toList().sortedByDescending { it.second } }
    private var meant: Meanings? = null
    fun meanings(ctx: Context): Meanings = meant ?: runCatching { val o = JSONObject(ctx.assets.open("flowdeck_meanings.json").bufferedReader().use { it.readText() }); val c = o.getJSONObject("cards"); val b = o.getJSONObject("books")
        fun strs(a: org.json.JSONArray?) = if (a == null) emptyList() else List(a.length()) { a.getString(it) }
        Meanings(c.keys().asSequence().associateWith { id -> c.getJSONObject(id).let { m -> Meaning(m.optString("group"), m.optString("sub"), strs(m.optJSONArray("keys")), m.optString("meaning"), m.optString("light"), m.optString("shadow"), m.optString("ask"),
            m.optJSONArray("sources")?.let { a -> List(a.length()) { a.getJSONObject(it).let { x -> x.optString("book") to x.optString("page") } } }.orEmpty(), m.optString("basis")) } },
            b.keys().asSequence().associateWith { b.getString(it) }, o.optJSONObject("apart")?.let { ap -> ap.keys().asSequence().associateWith { ap.getString(it) } }.orEmpty()) }.getOrElse { Meanings(emptyMap(), emptyMap()) }.also { it.takenOut = prefs(ctx).getStringSet("out", emptySet()).orEmpty().toSet(); meant = it }
    val changed = mutableIntStateOf(0)
    fun isOut(ctx: Context, id: String) = id in meanings(ctx).takenOut
    fun takeOut(ctx: Context, id: String, out: Boolean) { val m = meanings(ctx); m.takenOut = if (out) m.takenOut + id else m.takenOut - id; prefs(ctx).edit().putStringSet("out", m.takenOut).apply(); changed.intValue++ }
    /** A second painting of a card that he no longer wants shown; the picture stays in the pack. */
    fun gone(ctx: Context): Set<String> = prefs(ctx).getStringSet("gone", emptySet()).orEmpty()
    fun dropVersion(ctx: Context, c: Card, i: Int) { prefs(ctx).edit().putStringSet("gone", gone(ctx) + c.pics[i]).putInt("pick_" + c.id, 0).apply(); kept = null; changed.intValue++ }
    fun allVersions(ctx: Context) { prefs(ctx).edit().remove("gone").apply(); kept = null; changed.intValue++ }
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("flowdeck", Context.MODE_PRIVATE)
    fun chosen(ctx: Context, c: Card) = prefs(ctx).getInt("pick_" + c.id, 0).coerceIn(0, c.pics.size - 1)
    fun choose(ctx: Context, c: Card, i: Int) = prefs(ctx).edit().putInt("pick_" + c.id, i).apply()
    fun bitmap(ctx: Context, pic: String, small: Boolean): Bitmap? = Packs.file(ctx, "art_hi/$pic.webp")?.let { f -> runCatching { BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = if (small) 4 else 1 }) }.getOrNull() }
    /** A draw of [n] different cards; [seed] makes a draw repeatable for a test. */
    fun draw(d: Deck, n: Int, seed: Long = System.nanoTime(), apart: Set<String> = emptySet()): List<Card> = d.cards.filter { it.id !in apart }.shuffled(java.util.Random(seed)).take(n)
    fun find(d: Deck, q: String): List<Card> = q.trim().lowercase().let { w -> if (w.isBlank()) d.cards else d.cards.filter { it.title.lowercase().contains(w) || it.sub.lowercase().contains(w) } }
}

@Composable
fun FlowDeckScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val deck = remember(Packs.generation.intValue, FlowDeck.changed.intValue) { FlowDeck.load(ctx) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }; var q by rememberSaveable { mutableStateOf("") }; var tab by rememberSaveable { mutableIntStateOf(0) }
    val mean = remember { FlowDeck.meanings(ctx) }; var group by rememberSaveable { mutableStateOf("") }
    androidx.activity.compose.BackHandler(enabled = open != null) { open = null }
    val card = open?.let { id -> deck?.cards?.firstOrNull { it.id == id } }
    if (card != null) { FlowCardPage(card, { open = it }) { open = null }; return }
    if (deck != null && tab != 2) { Column(Modifier.fillMaxSize().statusBarsPadding()) { TopBar("Your oracle deck", "${deck.cards.count { it.id !in mean.apart }} cards painted by you in Flow", Gold, back); DeckTabs(tab) { tab = it }
        Box(Modifier.weight(1f)) { if (tab == 0) OracleReadTab(deck) { open = it } else OracleKeptTab(deck) { open = it } } }; return }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Your oracle deck", if (deck == null) "Painted by you in Flow" else "${deck.cards.count { it.id !in mean.apart }} cards painted by you in Flow", Gold, back) }
        if (deck == null) { item { Text("The deck comes as a picture pack. Add the pack \"Your oracle deck\" in Settings, Picture packs, and it opens here.", Modifier.padding(16.dp), color = Soft, fontSize = 15.sp, lineHeight = 22.sp) }; return@LazyColumn }
        item { DeckTabs(tab) { tab = it } }
        run {
            val doubles = OracleTable.PAIRS.mapNotNull { (a, b) -> val x = deck.cards.firstOrNull { it.id == a }; val y = deck.cards.firstOrNull { it.id == b }; if (x == null || y == null || FlowDeck.isOut(ctx, a) || FlowDeck.isOut(ctx, b)) null else x to y }
            item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 4.dp), label = { Text("Find a card") }, singleLine = true) }
            if (mean.by.isNotEmpty()) item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { FilterChip(group == "", { group = "" }, { Text("All") }, Modifier.padding(end = 6.dp))
                mean.groups.forEach { (g, n) -> FilterChip(group == g, { group = if (group == g) "" else g }, { Text("$g  $n") }, Modifier.padding(end = 6.dp)) }
                if (doubles.isNotEmpty()) FilterChip(group == "#two", { group = if (group == "#two") "" else "#two" }, { Text("Painted twice  ${doubles.size}") }, Modifier.padding(end = 6.dp))
                listOf("out" to "Taken out", "title" to "Title cards", "tarot" to "Set aside: tarot titles").forEach { (k, label) -> val n = deck.cards.count { mean.apart[it.id] == k }; if (n > 0) FilterChip(group == "#$k", { group = if (group == "#$k") "" else "#$k" }, { Text("$label  $n") }, Modifier.padding(end = 6.dp)) } } }
            if (group == "#title") item { Text("The deck's own title and signature cards. They are shown here and are never drawn in a reading.", Modifier.padding(16.dp, 2.dp), color = Soft, fontSize = 13.sp) }
            if (group == "#tarot") item { Text("Pictures of card size whose title is a tarot card's name. They are not part of the oracle deck and are never drawn; they are kept here so nothing is lost.", Modifier.padding(16.dp, 2.dp), color = Soft, fontSize = 13.sp) }
            if (group == "#out") item { Text("Cards you took out. They are never drawn. Open one to put it back.", Modifier.padding(16.dp, 2.dp), color = Soft, fontSize = 13.sp) }
            if (group == "#two") { item { Text("Subjects painted as two cards. Take out the one you do not want. Until you choose, only one of each two can come in a reading.", Modifier.padding(16.dp, 2.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
                items(doubles, key = { it.first.id }) { (x, y) -> Row(Modifier.fillMaxWidth().padding(10.dp, 8.dp)) { listOf(x, y).forEach { c -> Column(Modifier.weight(1f).padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    val b = remember(c.id) { FlowDeck.bitmap(ctx, c.pics[FlowDeck.chosen(ctx, c)], true) }; if (b != null) Image(b.asImageBitmap(), c.title, Modifier.fillMaxWidth().clickable(onClickLabel = "Open this card") { open = c.id }, contentScale = ContentScale.FillWidth)
                    Text(c.title, Modifier.padding(top = 4.dp), color = Ink, fontSize = 14.sp, lineHeight = 19.sp); OutlinedButton({ FlowDeck.takeOut(ctx, c.id, true) }) { Text("Take this out") } } } } }; return@run }
            val found = FlowDeck.find(deck, q).filter { c -> val ap = mean.apart[c.id]; if (group.startsWith("#")) ap == group.drop(1) else ap == null && (group == "" || mean.by[c.id]?.group == group) }
            item { Text("${found.size} cards", Modifier.padding(16.dp, 2.dp), color = Dim, fontSize = 12.sp) }
            items(found, key = { it.id }) { c -> val bmp = remember(c.id, FlowDeck.chosen(ctx, c)) { FlowDeck.bitmap(ctx, c.pics[FlowDeck.chosen(ctx, c)], true) }
                Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Open this card") { open = c.id }.padding(16.dp, 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    if (bmp != null) Image(bmp.asImageBitmap(), null, Modifier.width(64.dp), contentScale = ContentScale.FillWidth)
                    Column(Modifier.padding(start = 12.dp)) { Text(c.title, color = Ink, fontSize = 16.sp); if (c.sub.isNotBlank()) Text(c.sub, color = Soft, fontSize = 13.sp)
                        if (c.pics.size > 1) Text("${c.pics.size} versions", color = Dim, fontSize = 12.sp) } } }
            if (deck.untitled.isNotEmpty() && q.isBlank()) item { Text("${deck.untitled.size} more pictures of the same size have no title that could be read with certainty; they are kept in the pack and are not counted as cards.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun FlowCardPage(c: FlowDeck.Card, open: (String) -> Unit, back: () -> Unit) {
    val ctx = LocalContext.current; val out = remember(c.id, FlowDeck.changed.intValue) { FlowDeck.isOut(ctx, c.id) }; var pick by remember(c.id) { mutableIntStateOf(FlowDeck.chosen(ctx, c)) }
    val bmp = remember(c.id, pick) { FlowDeck.bitmap(ctx, c.pics[pick], false) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar(c.title, c.sub.ifBlank { "Your oracle deck" }, Gold, back) }
        if (c.pics.size > 1) item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { c.pics.indices.forEach { i -> FilterChip(pick == i, { pick = i; FlowDeck.choose(ctx, c, i) }, { Text("Version ${i + 1}") }, Modifier.padding(end = 6.dp)) } } }
        item { if (bmp != null) Image(bmp.asImageBitmap(), c.title, Modifier.fillMaxWidth().padding(12.dp).clickable(onClickLabel = "Open the picture large") { SacredView.show(SeeItem("flowdeck_${c.id}_$pick", c.title, "Your oracle deck", credit = "Painted by you in Flow.", load = { bmp })) }, contentScale = ContentScale.FillWidth) }
        if (c.pics.size > 1) item { Column(Modifier.padding(16.dp, 4.dp)) { Text("The version you choose here is the one drawn and listed.", color = Dim, fontSize = 12.sp); TextButton({ FlowDeck.dropVersion(ctx, c, pick); pick = 0 }) { Text("Remove version ${pick + 1}") } } }
        item { Row(Modifier.padding(horizontal = 16.dp)) { if (out) Button({ FlowDeck.takeOut(ctx, c.id, false) }) { Text("Put it back in the deck") } else OutlinedButton({ FlowDeck.takeOut(ctx, c.id, true) }) { Text("Take this card out of the deck") } } }
        FlowDeck.meanings(ctx).apart[c.id]?.let { k -> item { Text(if (k == "out") "You took this card out of the deck. It is never drawn." else if (k == "title") "A title card of the deck: shown, never drawn in a reading." else "Set aside: its title is a tarot card's name, so it is not part of the oracle deck and is never drawn.", Modifier.padding(16.dp, 4.dp), color = Gold, fontSize = 13.sp, lineHeight = 19.sp) } }
        FlowDeck.meanings(ctx).let { all -> all.by[c.id]?.takeIf { all.apart[c.id] != "tarot" }?.let { m ->
            item { Section(listOf(m.group, m.sub).filter { it.isNotBlank() }.joinToString(", "), Gold) { if (m.keys.isNotEmpty()) Text(m.keys.joinToString("  ·  "), color = Gold, fontSize = 14.sp); Text(m.text, Modifier.padding(top = 6.dp), color = Ink, fontSize = 16.sp, lineHeight = 24.sp) } }
            item { Section("Light and shadow", Gold) { Text("Light: ${m.light}", color = Ink, fontSize = 15.sp, lineHeight = 22.sp); Text("Shadow: ${m.shadow}", Modifier.padding(top = 6.dp), color = Ink, fontSize = 15.sp, lineHeight = 22.sp)
                if (m.ask.isNotBlank()) Text(m.ask, Modifier.padding(top = 8.dp), color = Gold, fontSize = 15.sp, lineHeight = 22.sp) } }
            item { Section("Where this reading comes from", Gold) {
                Text(when (m.basis) { "books" -> "Composed from what your books say of this, restated in the app's words."; "mixed" -> "Composed partly from your books and partly from widely known lore."; else -> "Your books gave nothing under this name; composed from the words on the card and widely known lore." }, color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
                m.sources.forEach { (b, pg) -> Text("• ${all.books[b] ?: b}, $pg", color = Ink, fontSize = 13.sp, lineHeight = 19.sp) }
                Text("A reading is a tradition's symbol offered for reflection, to be weighed against your own experience of the card you painted.", Modifier.padding(top = 4.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } } } }
        item { SeenSection(c.id) }
        if (c.unsure) item { Text("Part of this card's title could not be read with certainty from the picture; it is shown as far as it could be read.", Modifier.padding(16.dp, 4.dp), color = Dim, fontSize = 12.sp) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun DeckTabs(tab: Int, go: (Int) -> Unit) { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("Read", "Kept readings", "All cards").forEachIndexed { i, t -> FilterChip(tab == i, { go(i) }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
