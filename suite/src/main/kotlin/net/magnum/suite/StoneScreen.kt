package net.magnum.suite

import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.StoneCast
import net.magnum.ui.*
import org.json.JSONArray
import org.json.JSONObject

data class Stone(val name: String, val colour: String, val planet: String, val element: String, val sign: String, val deity: String, val casting: String, val use: String, val care: String, val page: String)
object Stones { class Data(val all: List<Stone>, val set: List<Pair<String, String>>); private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: JSONObject(ctx.assets.open("stones.json").bufferedReader().use { it.readText() }).let { o -> val a = o.getJSONArray("stones"); val s = o.getJSONArray("set"); Data(List(a.length()) { a.getJSONObject(it).let { x -> Stone(x.getString("n"), x.optString("c"), x.optString("p"), x.optString("e"), x.optString("z"), x.optString("g"), x.optString("m"), x.optString("u"), x.optString("w"), x.optString("pg")) } }, List(s.length()) { s.getJSONArray(it).let { r -> r.getString(0) to r.getString(1) } }) }.also { kept = it }
    val SAYS = mapOf("Sun" to "strength, leadership, success", "Moon" to "intuition, feeling, imagination", "Mercury" to "messages, ideas, trade, short journeys", "Venus" to "love, harmony, art, partnership", "Mars" to "drive, courage, directed action", "Jupiter" to "growth, luck, generosity, learning, and too much", "Saturn" to "structure, limits, delay for good reason", "Earth" to "yourself, steady and grounded")
    val HOUSES = listOf("the body and how you appear", "money and belongings", "learning, letters and talk", "home, parents and roots", "love, children and play", "work, skill and service", "partners", "the hidden, dreams and spirit", "beliefs and far travel", "standing and career", "friends and hopes", "retreat, endings and new beginnings")
    val TINT = mapOf("Sun" to 0xFFF2B632, "Moon" to 0xFFE8E6F2, "Mercury" to 0xFFBFD9E4, "Venus" to 0xFF62B884, "Mars" to 0xFFC43A2E, "Jupiter" to 0xFF3F63C9, "Saturn" to 0xFF33303B, "Earth" to 0xFF9A6B42, "You" to 0xFFD9B45B, "Yes" to 0xFFF4F1E6, "No" to 0xFF2C2933) }

@Composable
private fun Cloth(falls: List<StoneCast.Fall>, kind: Int) { val names = StoneCast.FEASTS.map { it.first }
    BoxWithConstraints(Modifier.fillMaxWidth().aspectRatio(1f).padding(8.dp)) { val W = maxWidth; val R = W * .5f * .82f
        Canvas(Modifier.matchParentSize()) { val r = size.minDimension / 2 * .82f; val c = center; drawCircle(Brush.radialGradient(listOf(Color(0xFF2A1F45), Color(0xFF120E20)), c, r), r, c); drawCircle(Gold, r, c, style = Stroke(4f)); drawCircle(Gold.copy(alpha = .4f), r * .5f, c, style = Stroke(1.5f)); drawCircle(Gold.copy(alpha = .4f), r * .15f, c, style = Stroke(1.5f))
            val n = if (kind == 0) 12 else if (kind == 2) 8 else 0; for (i in 0 until n) { val a = Math.toRadians(360.0 / n * i); drawLine(Gold.copy(alpha = .45f), c + Offset((r * .15f * Math.sin(a)).toFloat(), (-r * .15f * Math.cos(a)).toFloat()), c + Offset((r * Math.sin(a)).toFloat(), (-r * Math.cos(a)).toFloat()), 1.5f) } }
        val labels = if (kind == 0) List(12) { "${it + 1}" to 255.0 - 30 * it } else if (kind == 2) names.mapIndexed { i, s -> s to 45.0 * i } else emptyList()
        labels.forEach { (t, a) -> val x = W / 2 + R * 1.11f * Math.sin(Math.toRadians(a)).toFloat(); val y = W / 2 - R * 1.11f * Math.cos(Math.toRadians(a)).toFloat(); Box(Modifier.offset(x - 36.dp, y - 9.dp).size(72.dp, 18.dp), contentAlignment = Alignment.Center) { Text(t, color = Gold, fontSize = if (kind == 0) 14.sp else 11.sp, lineHeight = 14.sp) } }
        falls.forEach { f -> val k = f.r.coerceAtMost(1.16).toFloat(); val x = W / 2 + R * k * Math.sin(Math.toRadians(f.at)).toFloat(); val y = W / 2 - R * k * Math.cos(Math.toRadians(f.at)).toFloat(); val tint = Color(Stones.TINT[f.stone] ?: 0xFFD9B45B)
            Box(Modifier.offset(x - 17.dp, y - 17.dp).size(34.dp), contentAlignment = Alignment.Center) { Canvas(Modifier.matchParentSize()) { drawOval(Color(0x99000000), Offset(3f, 7f), size.copy(height = size.height * .9f)); drawOval(Brush.radialGradient(listOf(Color.White.copy(alpha = .85f), tint, tint), Offset(size.width * .35f, size.height * .28f), size.width * .8f), Offset.Zero, size.copy(height = size.height * .9f)); drawOval(Color(0x66FFFFFF), Offset.Zero, size.copy(height = size.height * .9f), style = Stroke(1.5f)) }
                Text(GLYPH[f.stone]?.plus("\uFE0E") ?: if (f.stone == "Earth") "⊕" else f.stone.take(1), color = if (f.stone in setOf("Saturn", "No", "Jupiter", "Mars")) Color.White else Color(0xFF15101F), fontSize = 16.sp, lineHeight = 18.sp) } } } }

/** The casting cloth: eight planet stones on the twelve houses, a yes or no by distance, a date on the wheel of the year, and the two hundred and fifty stones of the book. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StoneScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { Stones.load(ctx) }; var tab by rememberSaveable { mutableIntStateOf(0) }; var q by rememberSaveable { mutableStateOf("") }; var falls by remember(tab) { mutableStateOf(listOf<StoneCast.Fall>()) }; var find by rememberSaveable { mutableStateOf("") }; var by by rememberSaveable { mutableStateOf("") }; var open by rememberSaveable { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("The casting cloth", "Stones thrown and read where they fall", Gold, back) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("Twelve houses", "Yes or no", "When?", "250 stones").forEachIndexed { i, t -> FilterChip(tab == i, { tab = i }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
        if (tab < 3) { item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 6.dp), label = { Text(if (tab == 0) "What do you ask about?" else if (tab == 1) "A question that yes or no can answer" else "What are you waiting for?") }, minLines = 2) }
            item { Cloth(falls, tab); Button({ falls = StoneCast.cast(when (tab) { 0 -> Stones.SAYS.keys.toList(); 1 -> listOf("You", "Yes", "No"); else -> listOf("You") }) }, Modifier.padding(horizontal = 16.dp)) { Text(if (falls.isEmpty()) (if (tab == 2) "Throw one stone" else "Throw the stones") else "Throw again") } }
            if (falls.isNotEmpty()) { when (tab) {
                0 -> { item { Section("Where they fell", Gold) { falls.sortedBy { it.r }.forEach { f -> val h = StoneCast.houses(f); Text("${f.stone}: ${Stones.SAYS[f.stone]}", Modifier.padding(top = 8.dp), color = Gold, fontSize = 16.sp, lineHeight = 22.sp); Text((if (StoneCast.off(f)) "" else (if (h.size == 2) "On the line of houses ${h[0]} and ${h[1]}: ${Stones.HOUSES[h[0] - 1]}; ${Stones.HOUSES[h[1] - 1]}. " else "House ${h[0]}: ${Stones.HOUSES[h[0] - 1]}. ")) + StoneCast.where(f).replaceFirstChar { it.uppercase() } + ".", color = Ink, fontSize = 15.sp, lineHeight = 22.sp) } } }
                    val p = StoneCast.pairs(falls); if (p.isNotEmpty()) item { Section("Stones that speak to each other", Gold) { p.forEach { (a, b, k) -> Text(if (k == "trine") "$a and $b lie a third of the circle apart and help each other." else "$a and $b lie a quarter apart and strain each other.", Modifier.padding(vertical = 3.dp), color = Ink, fontSize = 15.sp, lineHeight = 22.sp) } } } }
                1 -> item { Section("The answer", Gold) { Text(StoneCast.yesNo(falls[0], falls[1], falls[2]), color = Gold, fontSize = 22.sp, lineHeight = 29.sp); Text("The stone nearer to yours answers (pdf 43-44).", color = Soft, fontSize = 14.sp, lineHeight = 20.sp) } }
                else -> item { Section("The wheel of the year", Gold) { val f = falls[0]; if (!StoneCast.off(f) && f.r >= .2) Text("About " + StoneCast.date(f, java.time.LocalDate.now()).format(java.time.format.DateTimeFormatter.ofPattern("d MMMM yyyy", java.util.Locale.ENGLISH)) + ".", color = Gold, fontSize = 22.sp, lineHeight = 29.sp); Text(StoneCast.chance(f), color = Ink, fontSize = 16.sp, lineHeight = 23.sp); Text("The further ahead, the less certain; the book asks you to confirm it another way (pdf 55-58).", color = Soft, fontSize = 14.sp, lineHeight = 20.sp) } } }
                item { var kept by remember(falls) { mutableStateOf(false) }; Button({ net.magnum.core.UserDb(ctx).add(net.magnum.core.LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Stones", listOf("Twelve houses", "Yes or no", "When")[tab], q, "", when (tab) { 0 -> falls.joinToString("\n") { "${it.stone}: " + if (StoneCast.off(it)) "off the cloth" else "house ${StoneCast.houses(it).joinToString(" and ")}, ${StoneCast.where(it)}" }; 1 -> StoneCast.yesNo(falls[0], falls[1], falls[2]); else -> StoneCast.chance(falls[0]) }, "")); kept = true }, Modifier.padding(16.dp, 8.dp), enabled = !kept) { Text(if (kept) "Kept in your journal" else "Keep this cast") } } }
            item { Section("The stones to use", Gold) { d.set.forEach { (p, s) -> Text("${p}: $s", Modifier.padding(vertical = 3.dp), color = Ink, fontSize = 14.sp, lineHeight = 20.sp) }; Text("For your own cloth and stones. Amber K, Stone Witchery and Divination, pdf 36.", color = Dim, fontSize = 12.sp) } } }
        else { item { OutlinedTextField(find, { find = it }, Modifier.fillMaxWidth().padding(16.dp, 6.dp), label = { Text("A stone, a use, a god or a colour") }, singleLine = true); Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { (listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn") + listOf("Fire", "Water", "Air", "Earth")).forEach { p -> FilterChip(by == p, { by = if (by == p) "" else p }, { Text(p) }, Modifier.padding(end = 6.dp)) } } }
            val w = find.trim(); val l = d.all.filter { s -> (by.isBlank() || s.planet.contains(by) || s.element.contains(by)) && (w.isBlank() || listOf(s.name, s.colour, s.deity, s.use, s.casting, s.sign).any { it.contains(w, true) }) }; item { Text("${l.size} stones", Modifier.padding(16.dp, 4.dp), color = Dim, fontSize = 12.sp) }
            items(l, key = { it.name }) { s -> Column(Modifier.fillMaxWidth().clickable { open = if (open == s.name) "" else s.name }.padding(16.dp, 7.dp)) { Text(s.name.replaceFirstChar { it.uppercase() }, color = if (open == s.name) Gold else Ink, fontSize = 17.sp); if (open == s.name) { listOf("Colour" to s.colour, "Planet" to s.planet, "Element" to s.element, "Sign" to s.sign, "God" to s.deity, "In a cast" to s.casting, "Traditional use" to s.use).filter { it.second.isNotBlank() }.forEach { (k, v) -> Text("$k: $v", Modifier.padding(top = 3.dp), color = Ink, fontSize = 15.sp, lineHeight = 22.sp) }; if (s.care.isNotBlank()) Text("Care: ${s.care}", Modifier.padding(top = 3.dp), color = Warn, fontSize = 15.sp, lineHeight = 22.sp); Text("Pdf ${s.page}", color = Dim, fontSize = 12.sp) } else Text(s.use.ifBlank { s.casting.ifBlank { s.colour } }, color = Soft, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) } }
            item { Text("Traditional uses as the book gathers them, not medical advice. Do not put stones in drinking water: some give off poisons. A line ending in … is cut off in your copy of the book.", Modifier.padding(16.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

// ── what he sees painted on a card ───────────────────────────────────────────────────────────────────────────────────
data class Seen(val name: String, val meaning: String, val origin: String, val ask: String, val page: String)
/** The symbols he marks on his own cards (owner, 25 Dec 2026: no examining of all the pictures now), so the deck learns them from his eye; 154 symbols with their lore from Amberstone. */
object SeenOn { private var kept: List<Seen>? = null; private fun sp(ctx: android.content.Context) = ctx.getSharedPreferences("seen_on_cards", android.content.Context.MODE_PRIVATE); val changed = mutableIntStateOf(0)
    fun all(ctx: android.content.Context): List<Seen> = kept ?: JSONArray(ctx.assets.open("symbols.json").bufferedReader().use { it.readText() }).let { a -> List(a.length()) { a.getJSONObject(it).let { x -> Seen(x.getString("n"), x.getString("m"), x.optString("o"), x.optString("q"), x.getString("pg")) } } }.also { kept = it }
    fun of(ctx: android.content.Context, card: String): Set<String> = sp(ctx).getStringSet(card, emptySet()).orEmpty().toSet()
    fun mark(ctx: android.content.Context, card: String, s: String, on: Boolean) { sp(ctx).edit().putStringSet(card, of(ctx, card).let { if (on) it + s else it - s }).apply(); changed.intValue++ }
    /** Symbols marked on two or more of these cards, most first. */
    fun shared(ctx: android.content.Context, cards: List<String>): List<Pair<String, Int>> = cards.flatMap { of(ctx, it) }.groupingBy { it }.eachCount().filter { it.value > 1 }.toList().sortedByDescending { it.second } }

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeenSection(card: String) { val ctx = LocalContext.current; val all = remember { SeenOn.all(ctx) }; val mine = remember(card, SeenOn.changed.intValue) { SeenOn.of(ctx, card) }; var q by rememberSaveable(card) { mutableStateOf("") }; var more by rememberSaveable(card) { mutableStateOf(false) }
    Section("What do you see in it?", Gold) { Text("Mark what is painted here: a crown, a gate, water, a moon. The meaning comes up, the app remembers it for this card, and a reading tells you when cards share a symbol.", color = Soft, fontSize = 14.sp, lineHeight = 20.sp)
        all.filter { it.name in mine }.forEach { s -> Column(Modifier.padding(top = 8.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { Text(s.name, Modifier.weight(1f), color = Gold, fontSize = 16.sp, lineHeight = 22.sp); TextButton({ SeenOn.mark(ctx, card, s.name, false) }) { Text("Unmark") } }; Text(s.meaning, color = Ink, fontSize = 15.sp, lineHeight = 22.sp); if (s.origin.isNotBlank()) Text(s.origin, color = Soft, fontSize = 14.sp, lineHeight = 20.sp); if (s.ask.isNotBlank()) Text(s.ask, color = Gold, fontSize = 15.sp, lineHeight = 21.sp); Text("Amberstone, The Secret Language of Tarot, pdf ${s.page}", color = Dim, fontSize = 12.sp) } }
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("Find a symbol") }, singleLine = true); val common = listOf("Crown", "Halo", "Pillar", "Path", "Mountain", "Moon", "Sun", "Stars", "Pool", "River", "Castle", "Tower", "Garden", "Angel", "Feather", "Horse", "Lantern", "Cloud", "Ankh", "Cross", "Red rose", "Lily", "Tree of Life", "Lemniscate")
        FlowRow { all.filter { it.name !in mine && (if (q.isBlank()) (more || it.name in common) else it.name.contains(q.trim(), true)) }.take(if (more) 160 else 26).forEach { s -> AssistChip({ SeenOn.mark(ctx, card, s.name, true); q = "" }, { Text(s.name, color = Ink) }, Modifier.padding(end = 6.dp)) } }; TextButton({ more = !more }) { Text(if (more) "Show the common ones" else "Show all ${all.size}") } } }
