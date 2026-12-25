package net.magnum.suite

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.arcana.TarotCast
import net.magnum.arcana.TarotPack
import net.magnum.core.*
import net.magnum.core.OracleDesk.Laid
import net.magnum.ui.*
import org.json.JSONArray
import org.json.JSONObject

/** What lies on the oracle table: the reading itself (kept as the tarot table keeps its own), the cards added to it, and which cards sat out. */
object OracleTable {
    const val DECK = "My oracle deck"
    data class Extra(val kind: String, val about: Int, val card: Tarot.Drawn)
    fun store(ctx: Context) = Spreads.Store(ctx, "oracle_table")
    private fun sp(ctx: Context) = ctx.getSharedPreferences("oracle_table_state", Context.MODE_PRIVATE)
    fun reversals(ctx: Context) = sp(ctx).getBoolean("rev", true)
    fun setReversals(ctx: Context, on: Boolean) = sp(ctx).edit().putBoolean("rev", on).apply()
    fun out(ctx: Context): Set<String> = (sp(ctx).getString("out", "") ?: "").split(',').filter { it.isNotBlank() }.toSet()
    fun setOut(ctx: Context, s: Set<String>) = sp(ctx).edit().putString("out", s.joinToString(",")).apply()
    fun extras(ctx: Context): List<Extra> = runCatching { val a = JSONArray(sp(ctx).getString("extra", "[]")); List(a.length()) { val o = a.getJSONObject(it); Extra(o.getString("k"), o.getInt("a"), Tarot.Drawn(o.getString("c"), o.getBoolean("r"))) } }.getOrDefault(emptyList())
    fun setExtras(ctx: Context, l: List<Extra>) = sp(ctx).edit().putString("extra", JSONArray(l.map { JSONObject().put("k", it.kind).put("a", it.about).put("c", it.card.card).put("r", it.card.reversed) }).toString()).apply()
    fun sig(ctx: Context) = sp(ctx).getString("sig", "") ?: ""
    fun setSig(ctx: Context, id: String) = sp(ctx).edit().putString("sig", id).apply()

    /** Subjects he painted as two separate cards. Both stay in the deck; for each reading one of the pair, chosen by lot, sits out, so no subject has two chances. */
    val PAIRS = listOf("c0479" to "c0621", "c0236" to "c0343", "c0370" to "c0744", "c0095" to "c0622", "c0361" to "c0598", "c0012" to "c0415", "c0010" to "c0577", "c0310" to "c0755", "c0072" to "c0726", "c0501" to "c0723")
    fun sittingOut(mean: FlowDeck.Meanings, families: Set<String>, sig: String, rnd: java.util.Random = java.security.SecureRandom()): Set<String> {
        val s = HashSet(mean.apart.keys); PAIRS.forEach { (a, b) -> if (a !in s && b !in s) s += if (rnd.nextBoolean()) a else b }; if (sig.isNotBlank()) s += sig
        if (families.isNotEmpty()) mean.by.forEach { (id, m) -> if (m.group !in families) s += id }; return s }
    fun laid(d: FlowDeck.Deck, mean: FlowDeck.Meanings, ties: Map<String, OracleDesk.Tie>, c: Tarot.Drawn, place: String): Laid { val x = d.cards.firstOrNull { it.id == c.card }; val m = mean.by[c.card]
        return Laid(c.card, x?.title ?: c.card, m?.group ?: "Other", c.reversed, ties[c.card] ?: OracleDesk.Tie(), place, m?.keys.orEmpty()) }
    /** The key of a card in the evidence file: its title, with its number where two cards share a title. */
    fun key(d: FlowDeck.Deck, id: String): String { val t = d.cards.firstOrNull { it.id == id }?.title ?: return id; return if (d.cards.count { it.title == t } > 1) "$t ($id)" else t }
}

/** Reading with the oracle deck: ask, choose a layout, shuffle and cut the real pack, read card by card, see the pattern, add cards, weave, keep. */
@Composable
fun OracleReadTab(deck: FlowDeck.Deck, open: (String) -> Unit) {
    val ctx = LocalContext.current; val store = remember { OracleTable.store(ctx) }; val lib = remember { OracleDesk.library(ctx) }; val mean = remember { FlowDeck.meanings(ctx) }; val ties = remember { OracleDesk.ties(ctx) }
    var draft by remember { mutableStateOf(store.draft()) }; var extras by remember { mutableStateOf(OracleTable.extras(ctx)) }; var question by rememberSaveable { mutableStateOf(draft?.question ?: "") }
    var families by rememberSaveable { mutableStateOf(listOf<String>()) }; var rev by remember { mutableStateOf(OracleTable.reversals(ctx)) }; var casting by remember { mutableStateOf<Spreads.Spread?>(null) }
    var q by rememberSaveable { mutableStateOf("") }; var size by rememberSaveable { mutableIntStateOf(0) }; var show by rememberSaveable { mutableStateOf("") }; var sig by remember { mutableStateOf(OracleTable.sig(ctx)) }; var sigFind by rememberSaveable { mutableStateOf("") }; var more by rememberSaveable { mutableStateOf(false) }
    fun put(d: Spreads.Draft?) { draft = d; if (d == null) store.clearDraft() else store.saveDraft(d) }
    casting?.let { s -> val ids = remember { deck.cards.map { it.id } }; val out = remember(s.key) { OracleTable.sittingOut(mean, families.toSet(), sig).also { OracleTable.setOut(ctx, it) } }
        if (deck.cards.count { it.id !in out } < s.size + 4) { AlertDialog({ casting = null }, title = { Text("Too few cards") }, text = { Text("The families you chose hold too few cards for this layout. Choose more families or a smaller layout.") }, confirmButton = { TextButton({ casting = null }) { Text("Close") } }) }
        else TarotCast(ids, s.size, s.name, out, deck = "flow", reversalsOverride = rev, onDone = { r -> extras = emptyList(); OracleTable.setExtras(ctx, emptyList()); put(Spreads.Draft(s, question, Spreads.Method.APP, r.receipt, r.cards, deck = OracleTable.DECK)); casting = null }, onCancel = { casting = null }) }
    val d = draft
    if (d != null && d.cards.isNotEmpty()) { OracleReading(deck, d, extras, { put(it) }, { extras = it; OracleTable.setExtras(ctx, it) }, open) { put(null); extras = emptyList(); OracleTable.setExtras(ctx, emptyList()) }; return }
    LazyColumn(Modifier.fillMaxSize()) {
        item { Column(Modifier.padding(16.dp, 6.dp)) { OutlinedTextField(question, { question = it }, Modifier.fillMaxWidth(), label = { Text("Your question, or leave it empty") }, minLines = 2) } }
        if (OracleDesk.hurting(question)) { item { HelpFirst() }; return@LazyColumn }
        if (question.isNotBlank()) item { val k = OracleDesk.kindOf(question); val adv = remember(question) { OracleDesk.adviceFor(question, lib.advice) }
            if (adv.isNotEmpty()) Section("On asking: this sounds like \"${k.label.lowercase()}\"", Gold) { adv.forEach { a -> Text(a.say, Modifier.padding(top = 4.dp), color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
                if (a.after.isNotBlank()) Text((if (a.before.isNotBlank()) "Not \"${a.before}\" but " else "For example ") + "\"${a.after}\"", color = Gold, fontSize = 14.sp, lineHeight = 20.sp); Text(a.book + ", pdf ${a.page}" + (if (a.source.isNotBlank()) " (${a.source})" else ""), color = Dim, fontSize = 12.sp) } } }
        item { Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) { Switch(rev, { rev = it; OracleTable.setReversals(ctx, it) }); Spacer(Modifier.width(12.dp)); Text("Cards may fall reversed, and then speak from their shadow", Modifier.weight(1f), color = Ink, fontSize = 14.sp, lineHeight = 19.sp) } }
        item { TextButton({ more = !more }, Modifier.padding(horizontal = 8.dp)) { Text(if (more) "Hide the other choices" else "Draw from some families only, or choose a card for yourself") } }
        if (more) { item { Section("Draw from", Gold) { Text(if (families.isEmpty()) "The whole deck. Tap families to draw from those only." else "${families.size} families: ${mean.by.count { it.value.group in families && it.key !in mean.apart }} cards.", color = Soft, fontSize = 13.sp)
                @OptIn(ExperimentalLayoutApi::class) FlowRow { mean.groups.forEach { (g, n) -> FilterChip(g in families, { families = if (g in families) families - g else families + g }, { Text("$g  $n") }, Modifier.padding(end = 6.dp)) } } } }
            item { Section("A card for yourself", Gold) { val mine = deck.cards.firstOrNull { it.id == sig }
                Text(if (mine == null) "Choose one card to stand for you. It lies beside the reading and is not drawn. It is your choice, so it says what you see in yourself; the drawn cards say the rest (Moore, Tarot Spreads, pdf 111-115)." else "${mine.title} stands for you.", color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
                if (mine != null) TextButton({ sig = ""; OracleTable.setSig(ctx, "") }) { Text("Take it back into the pack") } else { OutlinedTextField(sigFind, { sigFind = it }, Modifier.fillMaxWidth(), label = { Text("Find a card") }, singleLine = true)
                    if (sigFind.length > 1) FlowDeck.find(deck, sigFind).filter { it.id !in mean.apart }.take(8).forEach { c -> Text(c.title, Modifier.fillMaxWidth().clickable { sig = c.id; OracleTable.setSig(ctx, c.id); sigFind = "" }.padding(vertical = 8.dp), color = Gold, fontSize = 15.sp) } } } } }
        @Composable fun Choice(s: Spreads.Spread, b: OracleDesk.BookSpread?) { val on = show == s.key
            Column(Modifier.fillMaxWidth().clickable(onClickLabel = "See this layout") { show = if (on) "" else s.key }.padding(16.dp, 8.dp)) { Text("${s.name}  ·  ${s.size} card${if (s.size == 1) "" else "s"}", color = if (on) Gold else Ink, fontSize = 16.sp, lineHeight = 22.sp)
                if (b != null && b.purpose.isNotBlank()) Text(b.purpose, color = Soft, fontSize = 13.sp, lineHeight = 18.sp, maxLines = if (on) 8 else 2, overflow = TextOverflow.Ellipsis); Text(s.source, color = Dim, fontSize = 12.sp)
                if (on) { OracleLayout(deck, s, emptyList(), emptyList()) { }; s.positions.forEachIndexed { i, p -> Text("${i + 1}. ${p.label}" + (if (p.meaning.isNotBlank() && !p.meaning.equals(p.label, true)) ": ${p.meaning}" else ""), color = Ink, fontSize = 14.sp, lineHeight = 20.sp) }
                    b?.rules?.takeIf { it.isNotBlank() }?.let { Text("How the book reads it: $it", Modifier.padding(top = 6.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) }; if (b != null && !b.drawn) Text("The book prints no figure for this one; the app deals it in rows.", color = Dim, fontSize = 12.sp)
                    Button({ casting = s }, Modifier.padding(top = 8.dp)) { Text("Shuffle and lay it") } } } }
        val quick = listOf(Spreads.ONE.copy(key = "o:day", name = "Card of the day", positions = listOf(Spreads.Pos("Today", "what to carry through the day", 0f, 0f)), source = "Daily practice"), Spreads.ONE, Spreads.THREE)
        val today = OracleDesk.ofDay(lib.spreads, java.time.LocalDate.now()); if (today != null) { item { Text("TODAY'S LAYOUT", Modifier.padding(16.dp, 10.dp, 16.dp, 0.dp), color = Gold, fontSize = 12.sp, letterSpacing = 2.sp) }; item { Choice(today.spread.copy(key = today.spread.key), today); if (today.occasion.isNotBlank()) Text("The book on this date: ${today.occasion}. It names no source.", Modifier.padding(horizontal = 16.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } }
        item { Text("QUICK", Modifier.padding(16.dp, 10.dp, 16.dp, 0.dp), color = Gold, fontSize = 12.sp, letterSpacing = 2.sp) }; items(quick, key = { it.key }) { Choice(it, null) }
        if (question.isNotBlank()) { val fit = OracleDesk.spreadsFor(question, lib.spreads); if (fit.isNotEmpty()) { item { Text("LAYOUTS THAT SUIT THE QUESTION", Modifier.padding(16.dp, 10.dp, 16.dp, 0.dp), color = Gold, fontSize = 12.sp, letterSpacing = 2.sp) }; items(fit, key = { "f" + it.spread.key }) { Choice(it.spread, it) } } }
        item { Text("ALL LAYOUTS: ${lib.spreads.size} FROM YOUR BOOKS", Modifier.padding(16.dp, 14.dp, 16.dp, 0.dp), color = Gold, fontSize = 12.sp, letterSpacing = 2.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("Any size", "1-3", "4-6", "7-10", "11 or more").forEachIndexed { i, t -> FilterChip(size == i, { size = i }, { Text(t) }, Modifier.padding(end = 6.dp)) } }
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 2.dp), label = { Text("Find a layout: love, choice, year, a date like 03-21…") }, singleLine = true) }
        val custom = Spreads.Store(ctx).custom(); if (custom.isNotEmpty() && q.isBlank()) items(custom, key = { "c" + it.key }) { Choice(it, null) }
        val general = listOf(Spreads.TREE, Spreads.HOUSES); if (q.isBlank() && size == 0) items(general, key = { it.key }) { Choice(it, null) }
        items(lib.spreads.filter { b -> val n = b.spread.size; b !== today && (size == 0 || size == 1 && n <= 3 || size == 2 && n in 4..6 || size == 3 && n in 7..10 || size == 4 && n > 10) && (q.isBlank() || (b.spread.name + " " + b.purpose + " " + b.whenToUse + " " + b.day + " " + b.occasion).contains(q.trim(), true)) }, key = { it.spread.key }) { Choice(it.spread, it) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** Shown in place of the cards when the question speaks of ending or harming oneself. A reading is not the right help for that. */
@Composable
private fun HelpFirst() { Section("Before any card", Gold) {
    Text("What you wrote sounds as if you may be in real pain, or thinking of hurting yourself. I would rather you spoke to a person now than to a deck of cards.", color = Ink, fontSize = 17.sp, lineHeight = 25.sp)
    Text("In the United States you can call or text 988, day or night. Elsewhere, call your local emergency number or a crisis line near you. If you can, tell someone you trust where you are and how you are.", Modifier.padding(top = 8.dp), color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
    Text("If this is not what you meant, change the wording and the table opens again.", Modifier.padding(top = 8.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } }

/** The figure of a layout with the painted cards in it. */
@Composable
fun OracleLayout(deck: FlowDeck.Deck, s: Spreads.Spread, cards: List<Tarot.Drawn>, titles: List<String>, tap: (Int) -> Unit) {
    val ctx = LocalContext.current; val maxX = (s.positions.maxOfOrNull { it.x } ?: 0f) + 1f; val maxY = (s.positions.maxOfOrNull { it.y } ?: 0f) + 1f; val ratio = 1.79f
    BoxWithConstraints(Modifier.fillMaxWidth().padding(vertical = 8.dp)) { val cap = if (cards.isEmpty()) 46.dp else if (s.size == 1) 230.dp else 128.dp; val cw = (maxWidth / maxX).coerceAtMost(cap); val ch = cw * ratio
        Box(Modifier.width(cw * maxX).height(ch * maxY).align(Alignment.Center)) { s.positions.forEachIndexed { i, p -> val c = cards.getOrNull(i)
            val bmp = if (c == null) null else remember(c.card) { deck.cards.firstOrNull { it.id == c.card }?.let { x -> FlowDeck.bitmap(ctx, x.pics[FlowDeck.chosen(ctx, x)], cw < 200.dp) } }
            Box(Modifier.offset(cw * p.x, ch * p.y).size(cw * .94f, ch * .94f).let { if (p.crossed) it.rotate(90f) else it }.clip(RoundedCornerShape(5.dp)).background(Color(0xFF14121F)).border(1.dp, Gold.copy(alpha = .6f), RoundedCornerShape(5.dp))
                .clickable(onClickLabel = if (c != null) "Open card ${i + 1}: ${titles.getOrElse(i) { "" }}" else "Place ${i + 1}") { tap(i) }, contentAlignment = Alignment.Center) {
                if (bmp != null) Image(bmp.asImageBitmap(), "Card ${i + 1}: ${titles.getOrElse(i) { "" }}" + (if (c!!.reversed) ", reversed" else ""), Modifier.fillMaxSize().let { if (c.reversed) it.rotate(180f) else it }, contentScale = ContentScale.Crop)
                Box(Modifier.align(Alignment.TopStart).padding(2.dp).size(19.dp).background(Color(0xE6101018), CircleShape), contentAlignment = Alignment.Center) { Text("${i + 1}", color = Gold, fontSize = 11.sp, lineHeight = 12.sp) } } } } }
}

@Composable
private fun OracleReading(deck: FlowDeck.Deck, d: Spreads.Draft, extras: List<OracleTable.Extra>, put: (Spreads.Draft) -> Unit, putExtras: (List<OracleTable.Extra>) -> Unit, open: (String) -> Unit, clear: () -> Unit) {
    val ctx = LocalContext.current; val mean = remember { FlowDeck.meanings(ctx) }; val ties = remember { OracleDesk.ties(ctx) }; val s = d.spread; var peek by rememberSaveable { mutableIntStateOf(-1) }; var ending by remember { mutableStateOf(false) }; var rules by rememberSaveable { mutableStateOf(false) }
    val laid = remember(d.cards) { d.cards.mapIndexed { i, c -> OracleTable.laid(deck, mean, ties, c, s.positions.getOrNull(i)?.label ?: "Card ${i + 1}") } }
    val out = remember(d.cards) { OracleTable.out(ctx) }; val inPlay = remember(out) { mean.by.filterKeys { it !in out }.values.groupingBy { it.group }.eachCount() }
    val pat = remember(laid) { OracleDesk.pattern(laid, inPlay) }; val said = remember(pat) { OracleDesk.say(pat, laid) }; val book = remember(s.key) { OracleDesk.library(ctx).spreads.firstOrNull { it.spread.key == s.key } }
    val sky by produceState<Map<String, String>>(emptyMap(), d.receipt) { value = withContext(Dispatchers.Default) { runCatching { val eng = AstroEngine(); val z = java.time.ZonedDateTime.now(); val t = eng.time(z); val hour = eng.currentHour(z).ruler; val dayR = DAY_RULER.getValue(z.dayOfWeek)
        CHALDEAN.associateWith { p -> "$p is now in ${Dignities.SIGNS[(eng.longitude(p, t) / 30).toInt() % 12]}" + (if (p == dayR) ", and rules today" else "") + (if (p == hour) ", and rules this hour" else "") } }.getOrDefault(emptyMap()) } }
    /** The next card of the same pack, as it lies after the deal: nothing is shuffled again. */
    fun next(bottom: Boolean): Tarot.Drawn? { val used = (d.cards.map { it.card } + extras.map { it.card.card }).toSet(); val pack = TarotPack.load(ctx, deck.cards.map { it.id }, "flow"); val all = pack.top(pack.size, out).filter { it.card !in used }; return if (bottom) all.lastOrNull() else all.firstOrNull() }
    fun add(kind: String, about: Int, bottom: Boolean = false) { next(bottom)?.let { putExtras(extras + OracleTable.Extra(kind, about, it)) } }
    fun title(id: String) = deck.cards.firstOrNull { it.id == id }?.title ?: id
    if (peek in d.cards.indices) CardOver(deck, mean, d.cards[peek], s.positions.getOrNull(peek), peek, d.cards.size, { peek = it }, { val id = d.cards[peek].card; peek = -1; open(id) }) { peek = -1 }
    if (ending) AlertDialog({ ending = false }, title = { Text("Take up the cards?") }, text = { Text(if (d.saved) "This reading is saved. The table will be cleared." else "This reading is not saved. The table will be cleared and it will be gone.") }, confirmButton = { TextButton({ ending = false; clear() }) { Text("Clear the table") } }, dismissButton = { TextButton({ ending = false }) { Text("Keep it") } })
    LazyColumn(Modifier.fillMaxSize()) {
        item { Column(Modifier.padding(horizontal = 16.dp)) { Text(s.name, color = Gold, fontSize = 20.sp); if (d.question.isNotBlank()) Text(d.question, color = Ink, fontSize = 16.sp, lineHeight = 23.sp); val me = OracleTable.sig(ctx); if (me.isNotBlank()) Text("Standing for you: ${title(me)}", Modifier.clickable { open(me) }.padding(vertical = 4.dp), color = Soft, fontSize = 14.sp) } }
        item { Box(Modifier.padding(horizontal = 12.dp)) { OracleLayout(deck, s, d.cards, laid.map { it.title }) { peek = it } } }
        item { Text("Look at the pictures first. What catches your eye? Which way do the figures look, at one another or away? What single story do the cards tell in a row? (Lipp pdf 25-34 and 126-129; Place pdf 97.)", Modifier.padding(16.dp, 4.dp), color = Soft, fontSize = 14.sp, lineHeight = 21.sp) }
        items(d.cards.size, key = { "r$it" }) { i -> val c = d.cards[i]; val l = laid[i]; val m = mean.by[c.card]; val p = s.positions.getOrNull(i)
            Section("${i + 1}. ${p?.label ?: ""}", Gold) { if (!p?.meaning.isNullOrBlank() && !p!!.meaning.equals(p.label, true)) Text(p.meaning, color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
                Text(l.title + (if (c.reversed) " (reversed)" else ""), Modifier.fillMaxWidth().clickable(onClickLabel = "Open this card") { peek = i }.padding(vertical = 4.dp), color = Ink, fontSize = 19.sp, lineHeight = 25.sp)
                if (m != null) { if (m.keys.isNotEmpty()) Text(m.keys.joinToString("  ·  "), color = Gold, fontSize = 14.sp, lineHeight = 20.sp); Text(if (c.reversed) "From its shadow: ${m.shadow}" else "In its light: ${m.light}", Modifier.padding(top = 4.dp), color = Ink, fontSize = 16.sp, lineHeight = 24.sp); if (m.ask.isNotBlank()) Text(m.ask, Modifier.padding(top = 6.dp), color = Gold, fontSize = 15.sp, lineHeight = 22.sp) }
                l.tie.planets.mapNotNull { sky[it] }.forEach { Text("$it.", Modifier.padding(top = 4.dp), color = Soft, fontSize = 13.sp) }
                extras.filter { it.about == i }.forEach { e -> Text("Clarifier: ${title(e.card.card)}" + (if (e.card.reversed) " (reversed)" else ""), Modifier.clickable { open(e.card.card) }.padding(top = 6.dp), color = Gold, fontSize = 15.sp); mean.by[e.card.card]?.let { Text(if (e.card.reversed) it.shadow else it.light, color = Ink, fontSize = 14.sp, lineHeight = 21.sp) } }
                if (extras.none { it.about == i }) TextButton({ add("clarifier", i) }) { Text("Draw one card to explain this one") } } }
        if (OracleDesk.kindOf(d.question) == OracleDesk.Ask.YES_NO && d.question.isNotBlank() && OracleTable.reversals(ctx) && d.cards.size >= 3) item { Section("Yes or no", Gold) { Text(OracleDesk.yesNo(laid), color = Ink, fontSize = 16.sp, lineHeight = 24.sp); Text("By counting upright and reversed: Lipp pdf 97-99; Moore pdf 137-141. A leaning, not a verdict.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        val shared = SeenOn.changed.intValue.let { SeenOn.shared(ctx, d.cards.map { it.card }) }; if (shared.isNotEmpty()) item { Section("Symbols you marked on more than one card", Gold) { shared.take(5).forEach { (n, k) -> val m = SeenOn.all(ctx).first { it.name == n }; Text("$n, on $k cards", color = Gold, fontSize = 16.sp); Text(m.meaning, Modifier.padding(bottom = 6.dp), color = Ink, fontSize = 15.sp, lineHeight = 22.sp) }; Text("The symbol that repeats is the theme of the reading (Amberstone, pdf 18).", color = Dim, fontSize = 12.sp) } }
        if (d.cards.size > 1) { item { Section("The pattern of the table", Gold) { said.forEach { Text(it, Modifier.padding(vertical = 3.dp), color = Ink, fontSize = 15.sp, lineHeight = 22.sp) }
                TextButton({ rules = !rules }) { Text(if (rules) "Hide where these rules come from" else "Where do these rules come from?") }; if (rules) OracleDesk.RULES.forEach { (r, by) -> Text("$r: $by.", Modifier.padding(vertical = 3.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } } }
            item { Section("The row as one story", Gold) { Text(OracleDesk.story(laid), color = Ink, fontSize = 16.sp, lineHeight = 25.sp); Text("The joining words follow Lipp (pdf 84-85, 123): \"and therefore\" when the next card agrees, \"but now\" when it turns. A scaffold for your own telling.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } } }
        book?.rules?.takeIf { it.isNotBlank() }?.let { r -> item { Section("How the book reads this layout", Gold) { Text(r, color = Ink, fontSize = 15.sp, lineHeight = 22.sp); Text(book.cite, color = Dim, fontSize = 12.sp) } } }
        item { Section("More from the same pack", Gold) { Text("The pack lies as it was after your cut. These are its next cards; nothing is shuffled again.", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
            listOf(Triple("bottom", "The card on the bottom: what lies under all of it", true), Triple("advice", "One card of advice, laid on the whole", false), Triple("last", "The last card, when all has been said", false)).forEach { (k, label, b) -> val e = extras.firstOrNull { it.kind == k }
                if (e == null) OutlinedButton({ add(k, -1, b) }, Modifier.fillMaxWidth().padding(top = 6.dp)) { Text(label, textAlign = TextAlign.Center) } else Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Open this card") { open(e.card.card) }.padding(vertical = 6.dp)) { Text(label, color = Soft, fontSize = 13.sp); Text(title(e.card.card) + (if (e.card.reversed) " (reversed)" else ""), color = Gold, fontSize = 17.sp); mean.by[e.card.card]?.let { Text(if (e.card.reversed) it.shadow else it.light, color = Ink, fontSize = 15.sp, lineHeight = 22.sp) } } } } }
        item { var want by rememberSaveable { mutableStateOf("") }; var at by rememberSaveable { mutableStateOf("") }; Section("Where is a card hiding?", Gold) { Text("Think of the card you expected and did not see. Find it in the pack as it lies; the cards on either side of it say what stands around the matter (after Pollack, Tarot Wisdom, pdf 192).", color = Soft, fontSize = 14.sp, lineHeight = 20.sp)
            OutlinedTextField(want, { want = it; at = "" }, Modifier.fillMaxWidth().padding(top = 6.dp), label = { Text("The missing card") }, singleLine = true); val dealt = (d.cards.map { it.card } + extras.map { it.card.card }).toSet()
            if (want.length > 1 && at.isBlank()) FlowDeck.find(deck, want).filter { it.id !in out && it.id !in dealt }.take(6).forEach { c -> Text(c.title, Modifier.fillMaxWidth().clickable { at = c.id }.padding(vertical = 7.dp), color = Gold, fontSize = 15.sp) }
            if (at.isNotBlank()) { val all = remember(at) { TarotPack.load(ctx, deck.cards.map { it.id }, "flow").let { p -> p.top(p.size, out) }.filter { it.card !in dealt } }; val i = all.indexOfFirst { it.card == at }; if (i >= 0) { Text("${title(at)} lies ${i + 1} deep in the pack.", Modifier.padding(top = 8.dp), color = Ink, fontSize = 16.sp, lineHeight = 23.sp); listOfNotNull(all.getOrNull(i - 1)?.let { "Above it" to it }, all.getOrNull(i + 1)?.let { "Below it" to it }).forEach { (w, c) -> Column(Modifier.fillMaxWidth().clickable { open(c.card) }.padding(vertical = 5.dp)) { Text("$w: ${title(c.card)}" + if (c.reversed) " (reversed)" else "", color = Gold, fontSize = 16.sp, lineHeight = 22.sp); mean.by[c.card]?.let { m -> Text(if (c.reversed) m.shadow else m.light, color = Ink, fontSize = 15.sp, lineHeight = 22.sp) } } } } } } }
        item { ReadFromBooks { ReaderRequest(d.question, d.notes, "his own painted oracle deck", s.name, (d.method?.label ?: "") + " · " + d.receipt, d.cards.mapIndexed { i, c -> ReaderCard(OracleTable.key(deck, c.card), c.reversed, s.positions.getOrNull(i)?.label ?: "Card ${i + 1}", s.positions.getOrNull(i)?.meaning ?: "") }, kind = "oracle", pattern = said) } }
        item { Column(Modifier.padding(16.dp)) { Text("Read an answer as a riddle: test the comfortable reading before you trust it (Johnston, Ancient Greek Divination, pdf 63-68).", color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
            OutlinedTextField(d.notes, { put(d.copy(notes = it)) }, Modifier.fillMaxWidth().padding(top = 8.dp), label = { Text("What you see in it") }, minLines = 3)
            if (!d.saved) Button({ val now = java.time.LocalDateTime.now().toString().take(16); OracleTable.store(ctx).save(Spreads.Reading(System.currentTimeMillis(), now, s, d.question, d.method ?: Spreads.Method.APP, d.receipt, d.cards, d.notes, OracleTable.DECK))
                val lines = laid.mapIndexed { i, l -> "${i + 1}. ${l.place}: ${l.title}${if (l.reversed) " (reversed)" else ""}" } + extras.map { "${it.kind}${if (it.about >= 0) " for ${it.about + 1}" else ""}: ${title(it.card.card)}${if (it.card.reversed) " (reversed)" else ""}" }
                UserDb(ctx).add(LedgerEntry(0, now, "Oracle", "${s.name} · ${OracleTable.DECK}", d.question, "", (lines + listOf("") + said + (if (d.notes.isNotBlank()) listOf("", d.notes) else emptyList())).joinToString("\n"), "")); put(d.copy(saved = true)) }, Modifier.padding(top = 8.dp)) { Text("Keep this reading") } else Text("Kept in your readings and your divination journal, where you can write what came of it.", Modifier.padding(top = 8.dp), color = Gold, fontSize = 14.sp, lineHeight = 20.sp)
            OutlinedButton({ ending = true }, Modifier.padding(top = 8.dp)) { Text("New reading") }; Text(d.receipt, Modifier.padding(top = 8.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** One card opened over the table, with its place, both sides and the way to the next. */
@Composable
private fun CardOver(deck: FlowDeck.Deck, mean: FlowDeck.Meanings, c: Tarot.Drawn, p: Spreads.Pos?, at: Int, of: Int, move: (Int) -> Unit, full: () -> Unit, close: () -> Unit) {
    val ctx = LocalContext.current; val x = deck.cards.firstOrNull { it.id == c.card }; val m = mean.by[c.card]
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false)) { Surface(Modifier.fillMaxWidth(.95f).fillMaxHeight(.94f), shape = RoundedCornerShape(16.dp), color = Color(0xFF14121F)) { Column(Modifier.verticalScroll(rememberScrollState()).padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text("${at + 1} of $of: ${p?.label ?: ""}", color = Gold, fontSize = 14.sp); if (!p?.meaning.isNullOrBlank()) Text(p!!.meaning, color = Soft, fontSize = 13.sp, textAlign = TextAlign.Center)
        val b = remember(c.card) { x?.let { FlowDeck.bitmap(ctx, it.pics[FlowDeck.chosen(ctx, it)], false) } }; if (b != null) Image(b.asImageBitmap(), x?.title, Modifier.padding(vertical = 8.dp).fillMaxWidth(.8f).let { if (c.reversed) it.rotate(180f) else it }, contentScale = ContentScale.FillWidth)
        Text((x?.title ?: c.card) + (if (c.reversed) " (reversed)" else ""), color = Ink, fontSize = 21.sp, lineHeight = 27.sp, textAlign = TextAlign.Center); if (m != null) { Text(m.text, Modifier.padding(top = 8.dp), color = Ink, fontSize = 16.sp, lineHeight = 24.sp); Text("Light: ${m.light}", Modifier.padding(top = 8.dp).fillMaxWidth(), color = if (c.reversed) Soft else Gold, fontSize = 15.sp, lineHeight = 22.sp); Text("Shadow: ${m.shadow}", Modifier.padding(top = 6.dp).fillMaxWidth(), color = if (c.reversed) Gold else Soft, fontSize = 15.sp, lineHeight = 22.sp) }
        Row(Modifier.padding(top = 10.dp)) { OutlinedButton({ move(at - 1) }, enabled = at > 0) { Text("Before") }; Spacer(Modifier.width(8.dp)); OutlinedButton({ move(at + 1) }, enabled = at < of - 1) { Text("Next") }; Spacer(Modifier.width(8.dp)); Button(close) { Text("Close") } }
        TextButton(full) { Text("The card's own page, with its books") } } } }
}

/** The kept readings, and the cards that keep coming back. */
@Composable
fun OracleKeptTab(deck: FlowDeck.Deck, open: (String) -> Unit) {
    val ctx = LocalContext.current; val store = remember { OracleTable.store(ctx) }; var tick by remember { mutableIntStateOf(0) }; val all = remember(tick) { store.readings() }; var on by rememberSaveable { mutableStateOf(0L) }; fun title(id: String) = deck.cards.firstOrNull { it.id == id }?.title ?: id
    val back = remember(tick) { OracleDesk.returning(all, deck.cards.size) }
    LazyColumn(Modifier.fillMaxSize()) {
        if (all.isEmpty()) item { Text("No reading kept yet. When you keep one it is listed here, and in your divination journal, where you can write what came of it.", Modifier.padding(16.dp), color = Soft, fontSize = 15.sp, lineHeight = 22.sp) }
        if (back.isNotEmpty()) item { Section("Cards that keep coming back", Gold) { back.take(12).forEach { v -> Text("${title(v.card)}: ${v.times} of ${v.readings} readings, last on ${v.last}", Modifier.fillMaxWidth().clickable { open(v.card) }.padding(vertical = 5.dp), color = Ink, fontSize = 15.sp, lineHeight = 21.sp); Text("For any one card, chance alone would do this about once in ${Math.round(1 / v.chance.coerceAtLeast(1e-9))} times.", color = Dim, fontSize = 12.sp) }
            Text("The odds are for one card named beforehand. In a deck of ${deck.cards.size} some card or other will repeat sooner than that.", Modifier.padding(top = 6.dp), color = Soft, fontSize = 12.sp, lineHeight = 17.sp) } }
        items(all, key = { it.id }) { r -> Column(Modifier.fillMaxWidth().clickable { on = if (on == r.id) 0L else r.id }.padding(16.dp, 8.dp)) { Text("${r.at.replace('T', ' ')} · ${r.spread.name}", color = Gold, fontSize = 14.sp); if (r.question.isNotBlank()) Text(r.question, color = Ink, fontSize = 15.sp, lineHeight = 21.sp)
            if (on == r.id) { OracleLayout(deck, r.spread, r.cards, r.cards.map { title(it.card) }) { open(r.cards[it].card) }; r.cards.forEachIndexed { i, c -> Text("${i + 1}. ${r.spread.positions.getOrNull(i)?.label ?: ""}: ${title(c.card)}${if (c.reversed) " (reversed)" else ""}", Modifier.clickable { open(c.card) }.padding(vertical = 3.dp), color = Ink, fontSize = 15.sp, lineHeight = 21.sp) }; if (r.notes.isNotBlank()) Text(r.notes, Modifier.padding(top = 6.dp), color = Soft, fontSize = 14.sp, lineHeight = 21.sp)
                TextButton({ store.remove(r.id); tick++ }) { Text("Remove from this list") }; Text("The journal keeps its own copy.", color = Dim, fontSize = 12.sp) } else Text(r.cards.joinToString(", ") { title(it.card) }, color = Soft, fontSize = 13.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
