package net.magnum.suite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.*
import net.magnum.ui.*
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val SIGN_GLYPH = listOf("♈︎", "♉︎", "♊︎", "♋︎", "♌︎", "♍︎", "♎︎", "♏︎", "♐︎", "♑︎", "♒︎", "♓︎")
private val TREE_AT = listOf(0f to 0f, 1f to 1f, -1f to 1f, 1f to 3f, -1f to 3f, 0f to 4f, 1f to 6f, -1f to 6f, 0f to 7f, 0f to 9f)
private val TREE_PATH = mapOf(11 to (1 to 2), 12 to (1 to 3), 13 to (1 to 6), 14 to (2 to 3), 15 to (2 to 6), 16 to (2 to 4), 17 to (3 to 6), 18 to (3 to 5), 19 to (4 to 5), 20 to (4 to 6), 21 to (4 to 7), 22 to (5 to 6), 23 to (5 to 8), 24 to (6 to 7), 25 to (6 to 9),
    26 to (6 to 8), 27 to (7 to 8), 28 to (7 to 9), 29 to (7 to 10), 30 to (8 to 9), 31 to (8 to 10), 32 to (9 to 10))
private val DECK_TINT = mapOf("keys" to Color(0xFFE2B857), "names" to Color(0xFF7FA6FF), "faces" to Color(0xFFE08A4A), "mansions" to Color(0xFFBFD0E8), "tree" to Color(0xFF9FD8A0), "figures" to Color(0xFFC9A26B), "stones" to Color(0xFF8FD6D0), "runes" to Color(0xFFB9C2CC))

/** What kind of card of the Deck of All Keys this is: a Gate, a Planet, an Element or a Sphere. */
private fun keysKind(c: Oracle.Card) = when { c.deck != "keys" -> c.deck; c.n <= 72 -> "gate"; c.n <= 79 -> "planet"; c.n <= 84 -> "element"; else -> "sphere" }

private fun DrawScope.wheel(parts: Int, lit: Int, tint: Color, c: Offset, r: Float) {
    drawCircle(tint.copy(alpha = .35f), r, c, style = Stroke(r * .02f)); drawCircle(tint.copy(alpha = .35f), r * .78f, c, style = Stroke(r * .012f))
    for (i in 0 until parts) { val a = -PI / 2 - 2 * PI * i / parts; val d = Offset(cos(a).toFloat(), sin(a).toFloat()); drawLine(tint.copy(alpha = if (parts > 40 && i % 6 != 0) .18f else .45f), c + d * (r * .78f), c + d * r, r * .008f) }
    val sweep = 360f / parts; drawArc(tint, -90f - sweep * (lit + 1), sweep, false, Offset(c.x - r * .89f, c.y - r * .89f), Size(r * 1.78f, r * 1.78f), style = Stroke(r * .22f))
}
private fun DrawScope.tree(lit: Int, tint: Color, c: Offset, h: Float) { val u = h / 9.6f; fun at(i: Int) = Offset(c.x + TREE_AT[i - 1].first * u * 1.9f, c.y - h / 2 + u * .3f + TREE_AT[i - 1].second * u)
    TREE_PATH.forEach { (k, ab) -> drawLine(if (k == lit) tint else tint.copy(alpha = .22f), at(ab.first), at(ab.second), if (k == lit) u * .26f else u * .07f) }
    for (i in 1..10) { drawCircle(Color(0xFF0C0A14), u * .52f, at(i)); drawCircle(if (i == lit) tint else tint.copy(alpha = .4f), u * .52f, at(i), style = Stroke(u * .09f)); if (i == lit) drawCircle(tint, u * .36f, at(i)) } }

/** A card's face. When a painted card of this code is in a pack it is shown, with the true name set on it by the app; until then the app draws the card itself. */
@Composable
fun OracleFace(c: Oracle.Card, width: Dp, modifier: Modifier = Modifier) {
    val tint = DECK_TINT[c.deck] ?: Gold; val painted = paintedIndex()?.pictures?.get("oracle_${c.code.lowercase()}")
    Box(modifier.width(width).aspectRatio(9f / 16f).clip(RoundedCornerShape(width * .05f)).background(Brush.verticalGradient(listOf(Color(0xFF15122A), Color(0xFF07060D))))) {
        if (painted != null) PaintedPictureCard(painted, width, captions = false)
        else Canvas(Modifier.matchParentSize()) { val w = size.width; val hgt = size.height; engravedNight(c.id.hashCode(), 90); gildedFrame(w * .045f, tint)
            val mid = Offset(w / 2, hgt * .47f); val r = w * .34f
            when (keysKind(c)) {
                "gate" -> wheel(72, c.n - 1, tint, mid, r); "names" -> wheel(72, c.n - 1, tint, mid, r); "faces" -> wheel(36, c.n - 1, tint, mid, r); "mansions" -> wheel(28, c.n - 1, tint, mid, r)
                "tree" -> tree(c.n, tint, mid, hgt * .5f); "sphere" -> tree(c.n - 84, tint, mid, hgt * .5f)
                "figures" -> { val rows = c.field("Points").substringBefore(" (").split(" / "); rows.forEachIndexed { i, s -> val y = mid.y + (i - 1.5f) * r * .5f; if (s.trim() == "one") drawCircle(tint, r * .13f, Offset(mid.x, y)) else { drawCircle(tint, r * .13f, Offset(mid.x - r * .3f, y)); drawCircle(tint, r * .13f, Offset(mid.x + r * .3f, y)) } } }
                else -> { drawCircle(tint.copy(alpha = .3f), r, mid, style = Stroke(r * .03f)); drawCircle(tint.copy(alpha = .12f), r * .8f, mid) } } }
        val glyph = when (keysKind(c)) { "gate" -> SIGN_GLYPH[(c.n - 1) / 6]; "names" -> SIGN_GLYPH[(c.n - 1) / 6]; "faces" -> SIGN_GLYPH[(c.n - 1) / 3]; "mansions" -> "☽"; "runes" -> c.field("Stave"); "stones" -> "◆"; "planet" -> GLYPH[c.title] ?: ""; "element" -> mapOf("Fire" to "🜂", "Water" to "🜄", "Air" to "🜁", "Earth" to "🜃", "Spirit" to "☉")[c.title] ?: ""; else -> "" }
        if (painted == null && glyph.isNotBlank()) Text(glyph, Modifier.align(Alignment.Center).offset(y = -width * .05f), color = tint, fontSize = (width.value * .2f).sp)
        Column(Modifier.align(Alignment.TopCenter).padding(top = width * .09f, start = width * .09f, end = width * .09f).background(Color(0xB0000000), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(c.title, color = Color(0xFFFFF4D6), fontSize = (width.value * .095f).coerceIn(11f, 26f).sp, fontFamily = TitleFont, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis) }
        Column(Modifier.align(Alignment.BottomCenter).padding(bottom = width * .09f, start = width * .09f, end = width * .09f).background(Color(0xB0000000), RoundedCornerShape(6.dp)).padding(horizontal = 6.dp, vertical = 2.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            if (c.sub.isNotBlank()) Text(c.sub, color = tint, fontSize = (width.value * .062f).coerceIn(9f, 16f).sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text("${c.code} · ${Oracle.SHORT[c.deck].orEmpty()}", color = Color(0xFFB9B2CC), fontSize = (width.value * .05f).coerceIn(8f, 12f).sp) }
    }
}

@Composable
fun OracleScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val decks by produceState<Oracle.Decks?>(null) { value = withContext(Dispatchers.IO) { runCatching { Oracle.load(ctx) }.getOrNull() } }
    var deck by rememberSaveable { mutableStateOf("keys") }; var spread by rememberSaveable { mutableIntStateOf(1) }; var question by rememberSaveable { mutableStateOf("") }
    var drawn by rememberSaveable { mutableStateOf(listOf<String>()) }; var places by rememberSaveable { mutableStateOf(listOf<String>()) }; var open by rememberSaveable { mutableStateOf<String?>(null) }; var all by rememberSaveable { mutableStateOf(false) }; var note by rememberSaveable { mutableStateOf("") }
    val d = decks
    var mine by rememberSaveable { mutableStateOf(false) }
    if (mine) { androidx.activity.compose.BackHandler { mine = false }; FlowDeckScreen { mine = false }; return }
    androidx.activity.compose.BackHandler(enabled = open != null) { open = null }
    val opened = open?.let { d?.card(it) }
    if (d != null && opened != null) { OracleCardScreen(opened, places.getOrNull(drawn.indexOf(opened.id))) { open = null }; return }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), state = rememberKeptListState()) {
        item { TopBar("Oracle", "${d?.titles?.size ?: 8} decks drawn from the tables of your books", Gold, back) }
        item { val n = remember(Packs.generation.intValue) { val ap = FlowDeck.meanings(ctx).apart; FlowDeck.load(ctx)?.cards?.count { it.id !in ap } }
            OutlinedButton({ mine = true }, Modifier.padding(16.dp, 4.dp)) { Text(if (n == null) "Your own oracle deck" else "Your own oracle deck: $n cards") } }
        if (d == null) { item { Text("Opening the decks…", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { (Oracle.ORDER + "all").forEach { k -> FilterChip(deck == k, { deck = k }, { Text(if (k == "all") "All together" else d.titles[k].orEmpty().removePrefix("The "), fontSize = 13.sp) }, Modifier.padding(end = 6.dp)) } } }
        item { Text(if (deck == "all") "Every card of every deck in one pile: ${d.cards.size} cards." else "${Oracle.ABOUT[deck]} ${d.of(deck).size} cards.", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        item { OutlinedTextField(question, { question = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("Your question (you may leave it empty)") }, minLines = 1) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp)) { Oracle.SPREADS.forEachIndexed { i, s -> FilterChip(spread == i, { spread = i }, { Text("${s.name} (${s.places.size})", fontSize = 13.sp) }, Modifier.padding(end = 6.dp)) } } }
        item { Column(Modifier.padding(horizontal = 12.dp)) {
            Button({ val pool = if (deck == "all") d.cards else d.of(deck); val s = Oracle.SPREADS[spread]; drawn = Oracle.draw(pool, s.places.size).map { it.id }; places = s.places.map { "${it.first}: ${it.second}" }; note = "Drawn by the phone's secure random source. The layout is the app's own." }, Modifier.fillMaxWidth()) { Text("Draw", fontSize = 17.sp) }
            Row { OutlinedButton({ val eng = AstroEngine(); val now = java.time.ZonedDateTime.now(Settings.current.zone); val t = eng.time(now); val k = if (deck in setOf("names", "faces", "mansions")) deck else "keys"
                    val pts = listOf("The Sun now" to eng.longitude("Sun", t), "The Moon now" to eng.longitude("Moon", t), "Rising now" to KemetSky.rising(eng, now)); val cs = pts.mapNotNull { (l, lon) -> Oracle.at(d, k, lon)?.let { l to it } }
                    drawn = cs.map { it.second.id }.distinct(); places = cs.distinctBy { it.second.id }.map { it.first + ": the card that holds its degree" }; note = "Not drawn by chance: these are the cards whose degrees the Sun, the Moon and the eastern horizon hold at this moment." }, Modifier.weight(1f).padding(end = 4.dp)) { Text("Cards of the sky now") }
                if (Natal.isSet) OutlinedButton({ val n = Natal; val eng = AstroEngine(Place(n.placeName, n.lat, n.lon, n.BIRTH.zone)); val pos = n.positions(eng); val k = if (deck in setOf("names", "faces", "mansions")) deck else "keys"
                    val cs = listOf("Your Sun" to pos.getValue("Sun"), "Your Moon" to pos.getValue("Moon"), "Your Ascendant" to n.ASC).mapNotNull { (l, lon) -> Oracle.at(d, k, lon)?.let { l to it } }
                    drawn = cs.map { it.second.id }.distinct(); places = cs.distinctBy { it.second.id }.map { it.first + ": the card that holds its degree" }; note = "Your birth cards: the cards whose degrees your Sun, Moon and Ascendant hold." }, Modifier.weight(1f).padding(start = 4.dp)) { Text("My birth cards") } } } }
        val cards = drawn.mapNotNull { d.card(it) }
        if (cards.isNotEmpty()) {
            item { if (note.isNotBlank()) Text(note, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Dim, fontSize = 12.sp) }
            item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp)) { cards.forEachIndexed { i, c -> Column(Modifier.padding(horizontal = 5.dp).width(if (cards.size == 1) 250.dp else 170.dp).clickable { open = c.id }, horizontalAlignment = Alignment.CenterHorizontally) {
                Text(places.getOrNull(i).orEmpty().substringBefore(":"), color = Gold, fontSize = 14.sp, fontFamily = TitleFont); OracleFace(c, if (cards.size == 1) 250.dp else 170.dp)
                Text(places.getOrNull(i).orEmpty().substringAfter(": ", ""), color = Dim, fontSize = 12.sp, textAlign = TextAlign.Center) } } } }
            item { Text("Tap a card to see everything on it.", Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Dim, fontSize = 12.sp) }
            item { Column(Modifier.padding(horizontal = 12.dp)) { AskBooks("An oracle draw: " + cards.joinToString(", ") { it.title }, if (question.isBlank()) "Read these cards together from my books: what each says in its place, where their correspondences meet or pull apart, and one practice for today." else question.trim() + " Read these cards for that question from my books: each in its place, where their correspondences meet or pull apart, and what to do.",
                "Read this draw from my books", search = cards.joinToString(" ") { it.title + " " + it.sub }) { buildString { if (question.isNotBlank()) append("Question: ${question.trim()}\n"); append("$note\n\n")
                    cards.forEachIndexed { i, c -> append("PLACE ${i + 1}, ${places.getOrNull(i).orEmpty()}\n" + Oracle.text(c) + "\n") } } } } }
        }
        item { Text(if (all) "Hide the cards of this deck" else "See every card of this deck", Modifier.clickable { all = !all }.padding(16.dp), color = Gold, fontSize = 15.sp) }
        if (all) items((if (deck == "all") d.cards else d.of(deck)).chunked(3)) { row -> Row(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) { row.forEach { c -> Box(Modifier.weight(1f).padding(3.dp).clickable { open = c.id }) { OracleFace(c, 118.dp) } }; repeat(3 - row.size) { Spacer(Modifier.weight(1f)) } } }
        item { Text("Every line on a card comes from a table in your books and names it. Where two traditions place a thing differently the card shows both. The Deck of All Keys and the layouts are the app's own arrangement. Paintings from the oracle prompt files replace the drawn faces when their pack is opened.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun OracleCardScreen(c: Oracle.Card, place: String?, back: () -> Unit) {
    var paint by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar(c.title, listOfNotNull(place?.substringBefore(":"), c.sub.takeIf { it.isNotBlank() }).joinToString(" · "), DECK_TINT[c.deck] ?: Gold, back) }
        item { Box(Modifier.fillMaxWidth().padding(vertical = 8.dp), contentAlignment = Alignment.Center) { OracleFace(c, 280.dp) } }
        item { Section("What this card holds", DECK_TINT[c.deck] ?: Gold) { SelectionContainer { Column { c.fields.forEach { f -> Column(Modifier.padding(vertical = 4.dp)) { Text(f.name, color = Gold, fontSize = 13.sp); Text(f.value, color = Ink, fontSize = 16.sp, lineHeight = 22.sp)
            if (f.source.isNotBlank()) Text(f.source, color = Dim, fontSize = 12.sp) } } } }
            AskBooks("The oracle card ${c.title}", "What do my books say about everything on this card, how do its correspondences fit together, and how would I work with it in meditation and ritual?", search = c.title + " " + c.sub) { Oracle.text(c) } } }
        if (c.deck == "names") item { NameSpellings(c.n) }
        item { Section("The painting asked for", Gold) { Text(if (paint) "Hide" else "Show what the painter is asked to paint for ${c.code}", Modifier.clickable { paint = !paint }.padding(vertical = 4.dp), color = Gold, fontSize = 14.sp)
            if (paint) SelectionContainer { Text(c.scene + (if (c.below.isNotBlank()) "\n\nLower panel: ${c.below}" else ""), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) } } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}


/** How each of the owner's books spells one of the seventy-two (owner, 24 Dec 2026: "there are variations in the names just research them, show the variations?"). Keyed by number, never by sound. */
private object NameVariants { class One(val app: String, val root: String, val sp: List<Triple<String, List<String>, Int>>)
    private var kept: Pair<Map<Int, One>, List<String>>? = null
    fun load(ctx: android.content.Context) = kept ?: runCatching { val o = org.json.JSONObject(ctx.assets.open("names72_variants.json").bufferedReader().use { it.readText() }); val a = o.getJSONArray("angels")
        val m = (0 until a.length()).associate { i -> val x = a.getJSONObject(i); val s = x.getJSONArray("sp"); x.getInt("n") to One(x.getString("app"), x.optString("root"), List(s.length()) { j -> val y = s.getJSONObject(j); val w = y.getJSONArray("in"); Triple(y.getString("s"), List(w.length()) { w.getString(it) }, y.optInt("more")) }) }
        val n = o.getJSONArray("notes"); m to List(n.length()) { n.getString(it) } }.getOrDefault(emptyMap<Int, One>() to emptyList()).also { kept = it } }

@Composable
private fun NameSpellings(n: Int) { val ctx = androidx.compose.ui.platform.LocalContext.current; val all = remember { NameVariants.load(ctx) }; val one = all.first[n] ?: return; var why by remember { mutableStateOf(false) }
    Section("How your books spell this name", Gold) {
        Text("Angel $n" + (if (one.root.isNotBlank()) ", from the three letters ${one.root}" else "") + ". ${one.sp.size} spellings in your library; all are the same angel, matched by number, order or root and never by sound.", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
        one.sp.forEach { (s, where, more) -> Column(Modifier.padding(vertical = 4.dp)) { Text(s, color = Ink, fontSize = 17.sp); Text(where.joinToString("; ") + (if (more > 0) "; and $more more" else ""), color = Dim, fontSize = 12.sp, lineHeight = 16.sp) } }
        Text(if (why) "Hide the notes" else "Notes on the lists", Modifier.clickable { why = !why }.padding(vertical = 6.dp), color = Gold, fontSize = 14.sp)
        if (why) { Text("Spellings are as the mined records of each book have them; they were not all checked against the page, and a few odd forms may be scanning errors. Many of these books copy one another, so a count of books is not a count of witnesses.", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
            all.second.forEach { Text("• $it", Modifier.padding(top = 4.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } } }
}
