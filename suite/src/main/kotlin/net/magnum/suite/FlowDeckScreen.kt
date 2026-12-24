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
    fun load(ctx: Context): Deck? { val g = Packs.generation.intValue; kept?.let { if (it.first == g) return it.second }
        val d = runCatching { Packs.data(ctx, "flowdeck").firstOrNull()?.let { f -> val o = JSONObject(f.readText()); val a = o.getJSONArray("cards")
            Deck(List(a.length()) { i -> a.getJSONObject(i).let { c -> Card(c.getString("id"), c.getString("title"), c.optString("sub"), c.getJSONArray("pics").let { p -> List(p.length()) { p.getString(it) } }.filter { Packs.file(ctx, "art_hi/$it.webp") != null }, c.optBoolean("unsure")) } }.filter { it.pics.isNotEmpty() },   /* only cards whose picture is on the phone */
                o.optJSONArray("untitled")?.let { u -> List(u.length()) { u.getString(it) } }.orEmpty()) } }.getOrNull()
        kept = g to d; return d }
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("flowdeck", Context.MODE_PRIVATE)
    fun chosen(ctx: Context, c: Card) = prefs(ctx).getInt("pick_" + c.id, 0).coerceIn(0, c.pics.size - 1)
    fun choose(ctx: Context, c: Card, i: Int) = prefs(ctx).edit().putInt("pick_" + c.id, i).apply()
    fun bitmap(ctx: Context, pic: String, small: Boolean): Bitmap? = Packs.file(ctx, "art_hi/$pic.webp")?.let { f -> runCatching { BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = if (small) 4 else 1 }) }.getOrNull() }
    /** A draw of [n] different cards; [seed] makes a draw repeatable for a test. */
    fun draw(d: Deck, n: Int, seed: Long = System.nanoTime()): List<Card> = d.cards.shuffled(java.util.Random(seed)).take(n)
    fun find(d: Deck, q: String): List<Card> = q.trim().lowercase().let { w -> if (w.isBlank()) d.cards else d.cards.filter { it.title.lowercase().contains(w) || it.sub.lowercase().contains(w) } }
}

@Composable
fun FlowDeckScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val deck = remember(Packs.generation.intValue) { FlowDeck.load(ctx) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }; var drawn by rememberSaveable { mutableStateOf(listOf<String>()) }; var q by rememberSaveable { mutableStateOf("") }; var tab by rememberSaveable { mutableIntStateOf(0) }
    androidx.activity.compose.BackHandler(enabled = open != null) { open = null }
    val card = open?.let { id -> deck?.cards?.firstOrNull { it.id == id } }
    if (card != null) { FlowCardPage(card) { open = null }; return }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Your oracle deck", if (deck == null) "Painted by you in Flow" else "${deck.cards.size} cards painted by you in Flow", Gold, back) }
        if (deck == null) { item { Text("The deck comes as a picture pack. Add the pack \"Your oracle deck\" in Settings, Picture packs, and it opens here.", Modifier.padding(16.dp), color = Soft, fontSize = 15.sp, lineHeight = 22.sp) }; return@LazyColumn }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("Draw", "All cards").forEachIndexed { i, t -> FilterChip(tab == i, { tab = i }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
        if (tab == 0) {
            item { Row(Modifier.padding(16.dp, 8.dp)) { Button({ drawn = FlowDeck.draw(deck, 1).map { it.id } }) { Text("Draw one") }; Spacer(Modifier.width(8.dp)); OutlinedButton({ drawn = FlowDeck.draw(deck, 3).map { it.id } }) { Text("Draw three") } } }
            if (drawn.isEmpty()) item { Text("Each title and line is what you wrote on the card. Where you painted a card more than once, every version is kept and you choose which one shows.", Modifier.padding(16.dp, 4.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
            items(drawn.mapNotNull { id -> deck.cards.firstOrNull { it.id == id } }, key = { "d" + it.id }) { c -> val bmp = remember(c.id, FlowDeck.chosen(ctx, c)) { FlowDeck.bitmap(ctx, c.pics[FlowDeck.chosen(ctx, c)], false) }
                Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Open this card") { open = c.id }.padding(16.dp, 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    if (bmp != null) Image(bmp.asImageBitmap(), c.title, Modifier.fillMaxWidth(if (drawn.size == 1) 0.92f else 0.7f), contentScale = ContentScale.FillWidth)
                    Text(c.title, Modifier.padding(top = 6.dp), color = Gold, fontSize = 17.sp); if (c.sub.isNotBlank()) Text(c.sub, color = Soft, fontSize = 13.sp) } }
        } else {
            item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 4.dp), label = { Text("Find a card") }, singleLine = true) }
            val found = FlowDeck.find(deck, q)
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
private fun FlowCardPage(c: FlowDeck.Card, back: () -> Unit) {
    val ctx = LocalContext.current; var pick by remember(c.id) { mutableIntStateOf(FlowDeck.chosen(ctx, c)) }
    val bmp = remember(c.id, pick) { FlowDeck.bitmap(ctx, c.pics[pick], false) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar(c.title, c.sub.ifBlank { "Your oracle deck" }, Gold, back) }
        if (c.pics.size > 1) item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { c.pics.indices.forEach { i -> FilterChip(pick == i, { pick = i; FlowDeck.choose(ctx, c, i) }, { Text("Version ${i + 1}") }, Modifier.padding(end = 6.dp)) } } }
        item { if (bmp != null) Image(bmp.asImageBitmap(), c.title, Modifier.fillMaxWidth().padding(12.dp).clickable(onClickLabel = "Open the picture large") { SacredView.show(SeeItem("flowdeck_${c.id}_$pick", c.title, "Your oracle deck", credit = "Painted by you in Flow.", load = { bmp })) }, contentScale = ContentScale.FillWidth) }
        if (c.pics.size > 1) item { Text("The version you choose here is the one drawn and listed. None is removed.", Modifier.padding(16.dp, 4.dp), color = Dim, fontSize = 12.sp) }
        if (c.unsure) item { Text("Part of this card's title could not be read with certainty from the picture; it is shown as far as it could be read.", Modifier.padding(16.dp, 4.dp), color = Dim, fontSize = 12.sp) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
