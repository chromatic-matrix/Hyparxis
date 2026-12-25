package net.magnum.suite

import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.magnum.core.BradyStars
import net.magnum.core.DAY_RULER
import net.magnum.core.Folk
import net.magnum.core.Myths
import net.magnum.core.Parans
import net.magnum.ui.*

/**
 * The weave of the day (24 Dec 2026): five threads from five parts of the library laid on one page, so what echoes can be seen:
 * the day's planet and its gods, the day's star parans, the lore of the season, one card of the owner's deck, one story. The card and the story are fixed by the
 * date, so the page is the same all day. "Echoes" are words the threads share; the app notes the likeness and claims nothing by it.
 */
object Weave {
    private val STOP = setOf("their", "there", "which", "about", "would", "these", "those", "other", "where", "after", "before", "being", "under", "while", "through", "between", "against", "speaks", "tradition", "drawn", "given", "books", "great", "first", "known", "called", "years", "three", "seven", "night", "light", "power", "place", "later", "still", "whole", "comes", "gives", "takes", "makes", "shows", "names", "found", "within", "without", "toward", "because", "another", "others")
    fun words(s: String) = Regex("[a-z]{5,}").findAll(s.lowercase()).map { it.value.removeSuffix("s") }.filter { it !in STOP && it.length >= 5 }.toSet()
    /** Words that at least two different threads share, with the threads that share them. */
    fun echoes(threads: Map<String, String>): List<Pair<String, List<String>>> { val w = threads.mapValues { words(it.value) }
        return w.values.flatten().toSet().map { word -> word to w.filter { word in it.value }.keys.toList() }.filter { it.second.size >= 2 }.sortedWith(compareByDescending<Pair<String, List<String>>> { it.second.size }.thenBy { it.first }).take(12) }
}

@Composable
fun WeaveScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope(); val today = remember { java.time.LocalDate.now() }; val seed = today.toEpochDay()
    val myths = remember { runCatching { Myths.load(ctx) }.getOrNull() }; val folk = remember { runCatching { Folk.load(ctx) }.getOrNull() }; val stars = remember { runCatching { BradyStars.load(ctx) }.getOrNull() }
    val deck = remember(Packs.generation.intValue) { FlowDeck.load(ctx) }; val mean = remember { FlowDeck.meanings(ctx) }
    val planet = DAY_RULER.getValue(today.dayOfWeek)
    val gods = remember { myths?.godsOf(planet).orEmpty() }
    val story = remember { myths?.let { m -> gods.flatMap { g -> m.storiesOf(g.name, g.book) }.ifEmpty { m.stories }.let { it[(seed % it.size).toInt()] } } }
    val card = remember(deck) { deck?.let { FlowDeck.draw(it, 1, seed, mean.apart.keys).firstOrNull() } }
    val lore = remember { folk?.onDay(today).orEmpty().let { l -> if (l.isEmpty()) emptyList() else List(minOf(3, l.size)) { l[((seed + it * 7919L) % l.size).toInt()] }.distinct() } }
    val parans by produceState<List<Parans.Paran>?>(null) { value = withContext(Dispatchers.Default) { runCatching { val pl = net.magnum.core.Settings.current; Parans.find(today.atStartOfDay(pl.zone), pl.lat, pl.lon, stars?.stars.orEmpty()).filter { it.exact } }.getOrNull() } }
    var open by rememberSaveable { mutableStateOf(false) }; var reading by rememberSaveable { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }
    val threads = LinkedHashMap<String, String>().apply {
        put("the day's planet", planet + " " + gods.joinToString(" ") { g -> g.name + " " + g.why + " " + (myths?.being(g.name, g.book)?.domain ?: "") })
        parans?.let { ps -> put("the stars", ps.joinToString(" ") { p -> p.star + " " + (stars?.stars?.firstOrNull { it.name == p.star }?.meaning ?: "") }) }
        if (lore.isNotEmpty()) put("the season's lore", lore.joinToString(" ") { it.title + " " + it.text })
        card?.let { c -> put("your card", c.title + " " + c.sub + " " + (mean.by[c.id]?.let { it.keys.joinToString(" ") + " " + it.text } ?: "")) }
        story?.let { put("the story", it.title + " " + it.telling) } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("The weave of the day", today.format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM")), Gold, back) }
        item { Seal.chosen.value.takeIf { it.isNotBlank() }?.let { id -> Seal.bitmap(ctx, id, false)?.let { Image(it.asImageBitmap(), "Your seal", Modifier.fillMaxWidth().height(150.dp).padding(top = 4.dp), contentScale = ContentScale.Fit) } } }
        item { val mine = remember(Seal.chosen.value) { Seal.forPlanet(ctx, planet) }
            if (mine.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(16.dp, 4.dp), verticalAlignment = Alignment.CenterVertically) { Text("Your seals of $planet:  ", color = Soft, fontSize = 13.sp)
                mine.take(4).forEach { s0 -> Seal.bitmap(ctx, s0.id, true)?.let { b -> Image(b.asImageBitmap(), s0.what, Modifier.size(46.dp).clickable(onClickLabel = "Wear this seal today") { Seal.choose(ctx, s0.id) }.padding(2.dp)) } } } }
        item { Text("Five threads from five parts of your library, laid side by side. Nothing here says they are connected; the page lets you see where they echo, and what you make of it is yours.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) }
        item { Section("The day's planet: $planet", Gold) { if (gods.isEmpty()) Text("No god is set behind this planet in your books yet.", color = Soft) else gods.take(4).forEach { g -> Text("• ${g.name}: ${g.why}", color = Ink, fontSize = 14.sp, lineHeight = 20.sp) } } }
        item { Section("The stars on the angles today", Gold) { val ps = parans
            if (ps == null) Text("Turning the sky through the day…", color = Soft) else if (ps.isEmpty()) Text("No star stands with a planet within the orb today.", color = Soft)
            else ps.take(5).forEach { p -> Text("${p.star} ${p.starAngle.past} as ${p.planet} ${p.planetAngle.past}", color = Ink, fontSize = 14.sp); stars?.stars?.firstOrNull { it.name == p.star }?.let { Text(it.meaning, Modifier.padding(start = 10.dp, bottom = 4.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } }
            Text("Parans by Brady's method, at your place.", color = Dim, fontSize = 11.sp) } }
        item { Section("The season's lore", Gold) { if (lore.isEmpty()) Text("No feast that Grimm's lore names falls today.", color = Soft) else lore.forEach { r -> Text("• " + (if (r.kind == "superstition") r.text else r.title + ": " + r.text), color = Ink, fontSize = 14.sp, lineHeight = 20.sp) }
            Text("Lore as Grimm reports it: what was believed, not advice.", color = Dim, fontSize = 11.sp) } }
        item { Section("Your card for today", Gold) { val c = card
            if (c == null) Text("Add the pack \"Your oracle deck\" to have a card of your own deck here.", color = Soft)
            else { val bmp = remember(c.id) { FlowDeck.bitmap(ctx, c.pics[FlowDeck.chosen(ctx, c)], false) }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { if (bmp != null) Image(bmp.asImageBitmap(), c.title, Modifier.fillMaxWidth(0.6f), contentScale = ContentScale.FillWidth); Text(c.title, Modifier.padding(top = 6.dp), color = Gold, fontSize = 16.sp) }
                mean.by[c.id]?.let { m -> Text(m.keys.joinToString("  ·  "), color = Ink, fontSize = 14.sp); Text(m.light, color = Soft, fontSize = 14.sp, lineHeight = 20.sp) } }
            Text("Fixed by the date: the same card all day.", color = Dim, fontSize = 11.sp) } }
        item { Section("A story", Gold) { val s = story
            if (s == null || myths == null) Text("No story found.", color = Soft) else { Text(s.title, color = Gold, fontSize = 16.sp); Text(if (open) s.telling else s.telling.take(360) + (if (s.telling.length > 360) "…" else ""), Modifier.clickable(onClickLabel = "Show the whole story") { open = !open }.padding(top = 4.dp), color = Ink, fontSize = 14.sp, lineHeight = 21.sp); Text(myths.source(s), color = Dim, fontSize = 11.sp) } } }
        item { Section("Echoes", Gold) { val e = Weave.echoes(threads)
            if (e.isEmpty()) Text("No word is shared between today's threads.", color = Soft) else e.forEach { (w, who) -> Text("“$w”  in ${who.joinToString(" and ")}", color = Ink, fontSize = 14.sp, lineHeight = 20.sp) }
            Text("Words that two or more threads share. A shared word is a likeness the app notes. With this much text some will always turn up by chance.", Modifier.padding(top = 4.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        if (Assistant.key(ctx, Assistant.Engine.CLAUDE).isNotBlank()) item { Section("Read as one", Gold) {
            OutlinedButton({ busy = true; scope.launch { reading = runCatching { Assistant.ask(ctx, Assistant.Engine.CLAUDE, threads.entries.joinToString("\n\n") { it.key.uppercase() + ": " + it.value.take(900) }, longest = 900,
                system = "You write for one practitioner's private study app. You are given five threads drawn today from his library. In about 220 words, in the second person, say what themes they share and where they pull apart, using ONLY what is given. Keep each tradition's figures apart; add no facts, no correspondences and no predictions. End with one question for him to carry through the day.") }.getOrElse { "Could not get an answer: " + (it.message ?: it.javaClass.simpleName) }; busy = false } }, enabled = !busy) { Text(if (busy) "Writing…" else "Have Claude read the weave") }
            if (reading.isNotBlank()) Text(reading, Modifier.padding(top = 8.dp), color = Ink, fontSize = 15.sp, lineHeight = 23.sp)
            Text("Sends only the five threads on this page, not your birth data.", color = Dim, fontSize = 11.sp) } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** Choose a seal of your own to wear in the title bar and on the weave. */
@Composable
fun SealScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val all = remember(Packs.generation.intValue) { Seal.all(ctx) }
    var picked by remember { mutableStateOf<Seal.One?>(null) }; var given by remember(picked) { mutableStateOf(picked?.let { Seal.planetOf(ctx, it.id) } ?: "") }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Your seal", if (all.isEmpty()) "Medallions and rings you painted" else "${all.size} medallions, scarabs and rings you painted", Gold, back) }
        if (all.isEmpty()) { item { Text("The seals come as a picture pack. Add the pack \"Your seals and rings\" in Settings, Picture packs, and they open here.", Modifier.padding(16.dp), color = Soft, fontSize = 15.sp, lineHeight = 22.sp) }; return@LazyColumn }
        if (picked != null) item { val s0 = picked!!; Section("This seal", Gold) { Text(s0.what, color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
            Row(Modifier.padding(top = 6.dp)) { Button({ Seal.choose(ctx, s0.id) }) { Text(if (Seal.chosen.value == s0.id) "Worn" else "Wear it") }; Spacer(Modifier.width(8.dp)); OutlinedButton({ picked = null }) { Text("Close") } }
            Text("Its planet, by your own choice:", Modifier.padding(top = 8.dp), color = Soft, fontSize = 13.sp)
            Row(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState())) { (listOf("") + net.magnum.core.CHALDEAN).forEach { p -> FilterChip(given == p, { given = p; Seal.give(ctx, s0.id, p) }, { Text(if (p == "") "None" else p) }, Modifier.padding(end = 6.dp)) } }
            Text("When a seal has a planet, the weave of the day offers it on that planet's day. The pairing is yours; no book is behind it.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        item { Text("These are pieces you painted on a magenta ground, cut out so they sit on any page. Tap one to wear it beside the title of every page and at the head of the weave of the day, and to give it a planet.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) }
        item { OutlinedButton({ Seal.choose(ctx, "") }, Modifier.padding(16.dp, 2.dp), enabled = Seal.chosen.value.isNotBlank()) { Text("Wear no seal") } }
        all.chunked(3).forEach { row -> item { Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp)) { row.forEach { s -> val bmp = remember(s.id) { Seal.bitmap(ctx, s.id, true) }
            Column(Modifier.weight(1f).clickable(onClickLabel = "Open this seal") { picked = s }.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (bmp != null) Image(bmp.asImageBitmap(), s.what, Modifier.fillMaxWidth().aspectRatio(1f), contentScale = ContentScale.Fit)
                Text(listOfNotNull(if (Seal.chosen.value == s.id) "Worn" else null, Seal.planetOf(ctx, s.id).ifBlank { null }).joinToString(" · "), color = Gold, fontSize = 12.sp) } }
            repeat(3 - row.size) { Spacer(Modifier.weight(1f)) } } } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
