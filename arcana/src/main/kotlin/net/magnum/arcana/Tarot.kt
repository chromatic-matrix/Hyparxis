package net.magnum.arcana

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import net.magnum.core.*
import net.magnum.ui.*


private const val NOTE_SOURCES = "Sources. Waite: The Pictorial Key to the Tarot (1911, public domain, verbatim). Golden Dawn: Book T (public domain, verbatim; Hebrew re-lettered from the transcription) " +
    "and Liber 777 titles; this is the text Godfrey Dowson's Hermetic Tarot illustrates. Dowson's own booklet is not in your library. Thoth: Crowley's card titles and numbering only; " +
    "his Book of Thoth is not in your library. Golden Serpent: card art by stalkinghyena from your copy; the card descriptions are the deck author's own words from your copy of the deck and its booklet, with its page numbers, for private use only."

/** Tarot display preferences, kept per device. */
object TarotPrefs {
    val TRADITIONS = listOf("Golden Serpent", "Waite", "Golden Dawn", "Thoth", "Compare")
    private fun p(ctx: Context) = ctx.getSharedPreferences("tarot", Context.MODE_PRIVATE)
    fun first(ctx: Context) = p(ctx).getString("first", "Golden Serpent") ?: "Golden Serpent"
    fun courtsByName(ctx: Context) = p(ctx).getBoolean("courts_by_name", false)
    fun rotateReversed(ctx: Context) = p(ctx).getBoolean("rotate_reversed", true)
    fun put(ctx: Context, k: String, v: Any) = p(ctx).edit().apply { if (v is Boolean) putBoolean(k, v) else putString(k, v.toString()) }.apply()
}

private val bmpCache = java.util.concurrent.ConcurrentHashMap<String, ImageBitmap>()
@Composable
fun rememberAsset(path: String, sample: Int): ImageBitmap? {
    val ctx = LocalContext.current
    val key = "$path@$sample"
    return androidx.compose.runtime.produceState(bmpCache[key], path, sample) {   // decoded off the main thread: the 78-card grid scrolls without stalls
        if (value == null) value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            runCatching { (if (path.startsWith("file:")) java.io.File(path.removePrefix("file:")).inputStream() else ctx.assets.open(path)).use { android.graphics.BitmapFactory.decodeStream(it, null, android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }) }?.asImageBitmap() }
            .getOrNull()?.also { if (sample >= 4) bmpCache[key] = it }
        }
    }.value
}

/** A card image with a gold frame; fades in, turns upside down when reversed (if enabled), tap to open full screen with pinch zoom. */
@Composable
fun CardImage(path: String, reversed: Boolean = false, height: Dp = 420.dp, sample: Int = 1, zoomable: Boolean = true, onClick: (() -> Unit)? = null) {
    val ctx = LocalContext.current
    val bmp = rememberAsset(path, sample)
    var full by rememberSaveable { mutableStateOf(false) }
    var shown by remember(path) { mutableStateOf(false) }
    LaunchedEffect(path) { shown = true }
    val a by animateFloatAsState(if (shown) 1f else 0f, tween(500), label = "fade")
    val turn = reversed && TarotPrefs.rotateReversed(ctx)
    if (bmp == null) { Text("Image not available.", fontSize = 12.sp, color = Dim); return }
    Image(bmp, null, Modifier.height(height).aspectRatio(bmp.width.toFloat() / bmp.height).alpha(a).rotate(if (turn) 180f else 0f)
        .clip(RoundedCornerShape(10.dp)).border(1.dp, Gold.copy(alpha = 0.7f), RoundedCornerShape(10.dp))
        .clickable { if (onClick != null) onClick() else if (zoomable) full = true }, contentScale = ContentScale.Fit)
    if (full) Dialog({ full = false }, DialogProperties(usePlatformDefaultWidth = false)) {
        var scale by remember { mutableFloatStateOf(1f) }; var off by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        val st = rememberTransformableState { z, p, _ -> scale = (scale * z).coerceIn(1f, 5f); off += p }
        Box(Modifier.fillMaxSize().background(Color.Black).clickable { full = false }, contentAlignment = Alignment.Center) {
            Image(bmp, null, Modifier.fillMaxSize().transformable(st).graphicsLayer(scaleX = scale, scaleY = scale, translationX = off.x, translationY = off.y, rotationZ = if (turn) 180f else 0f), contentScale = ContentScale.Fit)
            Text("Pinch to zoom · tap to close", Modifier.align(Alignment.BottomCenter).padding(16.dp), color = Dim, fontSize = 12.sp)
        }
    }
}

private fun firstPara(s: String) = s.substringBefore("\n\n")

/** The app's own attribution for a card, for prompt input: trump letter/path; small card decan and ruler; else Book T sephirah. */
fun promptCard(core: CoreDb, position: String, card: String, reversed: Boolean, alts: Map<String, TarotAlt>, trumpTitles: List<String>): PromptPack.CardIn {
    val row = core.tarotCard(card); val major = row?.getOrNull(1) == "Major Arcana"; val n = row?.getOrNull(2)?.toIntOrNull()
    val title = if (major) trumpTitles.getOrNull(n ?: -1) ?: "" else alts[card]?.gdTitle ?: ""
    val attr = if (major) skinnerEntities(card, "Major Arcana", n).firstOrNull() ?: ""
        else (0 until 36).firstNotNullOfOrNull { i -> core.decan(i)?.takeIf { Tarot.fromDecan(it.tarot) == card }?.let { "${it.name}, decan ruled by ${it.ruler}" } } ?: alts[card]?.gdSephirah ?: ""
    return PromptPack.CardIn(position, card, reversed, title, attr)
}

/** Tarot: today's card, the Sun's decan card, the Celtic method, the gallery and display settings. */
@Composable
fun TarotHome(core: CoreDb, onBack: () -> Unit, onGallery: () -> Unit, onKey: () -> Unit, onCard: (String, Boolean) -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("tarot", Context.MODE_PRIVATE) }
    val udb = remember { UserDb(ctx) }
    val deck = remember { core.tarot() }
    val alts = remember { core.tarotAlts() }
    var byName by remember { mutableStateOf(TarotPrefs.courtsByName(ctx)) }
    var rot by remember { mutableStateOf(TarotPrefs.rotateReversed(ctx)) }
    var first by remember { mutableStateOf(TarotPrefs.first(ctx)) }
    val eng = remember { AstroEngine() }
    val today = remember { Daily.planetaryDate(eng, java.time.ZonedDateTime.now(eng.place.zone)).toString() }
    var daily by remember { mutableStateOf(prefs.getString("day:$today", null)) }
    val decanCard = remember { runCatching { core.decan(eng.decanIndex(eng.time(java.time.ZonedDateTime.now(eng.place.zone)))) }.getOrNull()?.let { d -> Tarot.fromDecan(d.tarot)?.let { d to it } } }
    remember { TarotSession.load(ctx); 0 }                              // the reading on the table outlives this screen (TarotSession)
    var question by TarotSession::question
    var spread by TarotSession::spread
    var spreadHow by TarotSession::how
    var saved by TarotSession::saved
    var peek by remember { mutableStateOf<Int?>(null) }                 // a card of the reading opened over it
    val positions = remember { core.spread("Celtic") }
    val names = remember { deck.map { it[0] } }
    var casting by remember { mutableStateOf<String?>(null) }           // "daily" or "celtic": the shuffle screen is open
    var sig by TarotSession::sig                                        // Celtic method: the Significator, taken out of the pack first
    LaunchedEffect(spread, spreadHow, question, sig, saved) { TarotSession.save(ctx) }
    var reversals by remember { mutableStateOf(TarotPack.reversals(ctx)) }
    var packTick by remember { mutableIntStateOf(0) }
    var dailyHow by remember { mutableStateOf(prefs.getString("how:$today", "") ?: "") }
    casting?.let { what ->
        TarotCast(names, if (what == "daily") 1 else 10, if (what == "daily") "Today's card" else "Celtic method", if (what == "celtic") setOfNotNull(sig) else emptySet(),
            onDone = { r -> packTick++
                if (what == "daily") { val c = r.cards.first(); val v = "${c.card}|${c.reversed}"
                    prefs.edit().putString("day:$today", v).putString("how:$today", r.receipt).apply(); daily = v; dailyHow = r.receipt
                    udb.add(LedgerEntry(0, today, "Tarot", "Card of the day: ${c.card} (${if (c.reversed) "reversed" else "upright"})", "", "", r.receipt, ""))
                } else { spread = r.cards; spreadHow = r.receipt; saved = false; TarotSession.dealtAt = java.time.LocalDateTime.now().toString().take(16) }
                casting = null },
            onCancel = { casting = null })
    }
    var deckTick by remember { mutableIntStateOf(0) }
    fun img(card: String) = deckTick.let { Decks.image(ctx, card) ?: gsFor(card, alts, byName)?.image ?: "" }
    fun gist(card: String, rev: Boolean): String { val c = deck.firstOrNull { it[0] == card } ?: return ""
        return firstPara(if (rev) c[5].ifBlank { c[4] } else c[4]) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Tarot", "78 cards · Golden Serpent · Waite · Golden Dawn · Thoth", onBack = onBack) }
        item {
            Section("Today's card") {
                val d = daily
                if (d == null) Button(onClick = { casting = "daily" }) { Text("Shuffle and draw today's card") }
                else { val (n, r) = d.split("|"); val rev = r.toBoolean()
                    Row(verticalAlignment = Alignment.Top) {
                        CardImage(img(n), rev, 190.dp, 2, onClick = { onCard(n, rev) })
                        Column(Modifier.padding(start = 12.dp)) {
                            Text("$n · ${if (rev) "reversed" else "upright"}", fontSize = 18.sp, color = Gold)
                            alts[n]?.let { a -> val sub = GsText.card(ctx, a.card)?.subtitle?.ifBlank { null } ?: a.gsSubtitle
                                if (sub.isNotBlank()) Text("“$sub”", fontStyle = FontStyle.Italic, fontSize = 13.sp)
                                Text("Golden Dawn: ${a.gdMeaning.take(140)}${if (a.gdMeaning.length > 140) "…" else ""}", fontSize = 12.sp, color = Dim) }
                            Text(gist(n, rev).take(200), fontSize = 13.sp)
                            TextButton(onClick = { onCard(n, rev) }) { Text("Read the card") }
                        }
                    } }
                if (d != null && dailyHow.isNotBlank()) Text(dailyHow, fontSize = 12.sp, color = Dim)
                Text("Drawn once per planetary day from your own shuffled pack and kept; it is also saved in your journal." +
                    packTick.let { TarotPack.dailyTally(ctx).let { (u, r) -> if (u + r > 0) " Daily cards kept on this phone so far: $u upright, $r reversed." else "" } }, fontSize = 12.sp, color = Dim)
                daily?.let { d -> val (n, r) = d.split("|"); val tt = remember { core.gdTrumpTitles() }
                    TarotPromptPanel(core, "Card of the day: what does it ask of me today?", listOf(promptCard(core, "Card of the day", n, r.toBoolean(), alts, tt)),
                        Decks.active(ctx)?.name ?: "Tarot of the Golden Serpent (in-app images)", appVersion(LocalContext.current)) }
            }
        }
        decanCard?.let { (d, n) -> item {
            Section("The Sun's decan card") {
                Row {
                    CardImage(img(n), false, 150.dp, 2, onClick = { onCard(n, false) })
                    Column(Modifier.padding(start = 12.dp)) {
                        Text("${d.name}: $n", fontSize = 16.sp, color = Gold)
                        alts[n]?.let { Text(it.gdTitle, fontSize = 13.sp, fontStyle = FontStyle.Italic) }
                        Text("Golden Dawn attribution: ${d.tarot} (decan ruled by ${d.ruler})", fontSize = 12.sp, color = Dim)
                        TextButton(onClick = { onCard(n, false) }) { Text("Read the card") }
                    }
                }
            }
        } }
        item {
            Section("Gallery") {
                Text("All 78 cards of the Tarot of the Golden Serpent, filed under their Waite names.", fontSize = 13.sp)
                LazyRow { items(listOf("The Fool", "The Magician", "The High Priestess", "The Star", "The World", "Ace of Cups", "Queen of Swords")) { c ->
                    Box(Modifier.padding(4.dp)) { CardImage(img(c), false, 120.dp, 4, onClick = { onCard(c, false) }) } } }
                Button(onClick = onGallery) { Text("Open the gallery") }
            }
        }
        item {
            Section("Opening of the Key") {
                Text("The Golden Dawn's own method: five operations with counting and pairing, from Book T and Liber 78. Your kept pack is riffled ten times and cut for each operation, with no reversed cards (Book T reads by dignity); the app deals and counts; you read.", fontSize = 13.sp)
                Button(onClick = onKey) { Text("Open the Key") }
            }
        }
        item { TextButton({ ArcanaNav.req.value = Screen.Spreads }, Modifier.padding(horizontal = 12.dp)) { Text("More spreads: your books, your own, physical cards, compare readings →") } }
        item { val sky = remember { runCatching { val e = AstroEngine(); val t = e.time(java.time.ZonedDateTime.now()); e.longitude("Sun", t) }.getOrNull() }
            val natal = remember { if (Natal.isSet) runCatching { val p = Natal.positions(AstroEngine()); listOf("Your Sun" to p.getValue("Sun"), "Your Ascendant" to Natal.ASC) }.getOrNull() else null }
            Section("Cards of the zodiac") {
                (listOfNotNull(sky?.let { "The Sun today" to it }) + (natal ?: emptyList())).forEach { (lab, l) ->
                    val (th, w) = ThothCourts.forLongitude(l); val d = decanCard(core, l)
                    Row(verticalAlignment = Alignment.CenterVertically) { Text("$lab (${Natal.format(l)})", Modifier.weight(1f), fontSize = 12.sp, color = Dim)
                        TextButton({ onCard(w, false) }) { Text(th, fontSize = 13.sp) }; d?.let { dn -> TextButton({ onCard(dn, false) }) { Text((alts[dn]?.thoth ?: dn).substringBefore(" —"), fontSize = 13.sp) } } } }
                Text("Court card: the Knight, Queen or Prince ruling that degree (21st of one sign to the 20th of the next; Book of Thoth, table pdf 283). Small card: the decan's card.", fontSize = 12.sp, color = Dim) } }
        item {
            Section("Celtic method (Waite, pp. ${positions.firstOrNull()?.third ?: ""})") {
                OutlinedTextField(question, { question = it; saved = false }, Modifier.fillMaxWidth(), label = { Text("Your question (Waite: for a definite question)") })
                Text("Choose your Significator first, as Waite describes; it is taken out of the pack, and the other 77 cards are shuffled, cut and dealt.", fontSize = 12.sp, color = Dim)
                LazyRow { item { FilterChip(sig == null, { sig = null }, { Text("No Significator") }, Modifier.padding(2.dp)) }
                    items(names.filter { it.substringBefore(" of ", "") in listOf("King", "Queen", "Knight", "Page") }) { c -> FilterChip(sig == c, { sig = c }, { Text(c) }, Modifier.padding(2.dp)) } }
                Row {
                    TextButton(onClick = { casting = "celtic" }) { Text(if (spread == null) "Shuffle and deal ten cards" else "Shuffle and deal again") }
                    if (spread != null && !saved) TextButton(onClick = {
                        udb.add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Tarot", "Celtic method", question, "",
                            (sig?.let { "Significator: $it\n" } ?: "") + spread!!.mapIndexed { i, c -> "${i + 1}. ${positions.getOrNull(i)?.first}: ${c.card} (${if (c.reversed) "reversed" else "upright"})" }.joinToString("\n") + "\n" + spreadHow, ""))
                        saved = true }) { Text("Save to journal") }
                    if (saved) Text("Saved", Modifier.padding(12.dp), color = Gold)
                }
            }
        }
        spread?.let { sp -> item {
            Section("The cards as they lie") {
                if (TarotSession.dealtAt.isNotBlank()) Text("Dealt ${TarotSession.dealtAt.replace('T', ' ')}. This reading stays here until you deal again or take the cards up.", fontSize = 12.sp, color = Dim)
                Text("Touch a card to look at it; you stay in the reading.", fontSize = 12.sp, color = Dim)
                CelticCross(sp, positions.map { it.first }, ::img) { peek = it }
                sp.forEachIndexed { i, c -> Row(Modifier.fillMaxWidth().clickable { peek = i }.padding(vertical = 3.dp)) {
                    Text("${i + 1}", Modifier.width(22.dp), fontSize = 12.sp, color = Gold)
                    Text("${positions.getOrNull(i)?.first ?: ""}: ", fontSize = 12.sp, color = Dim)
                    Text(c.card + if (c.reversed) " (reversed)" else "", fontSize = 13.sp) } }
                if (spreadHow.isNotBlank()) Text(spreadHow, Modifier.padding(top = 4.dp), fontSize = 12.sp, color = Dim)
                TextButton({ TarotSession.clear(ctx); peek = null }) { Text("Take the cards up (end this reading)") }
            }
            peek?.let { at -> if (at in sp.indices) CardPeek(sp, at, positions.map { it.first to it.second }, ::img, ::gist, { peek = it.coerceIn(0, sp.lastIndex) }, { c -> peek = null; onCard(c.card, c.reversed) }) { peek = null } }
        } }
        spread?.let { sp -> item {
            val tt = remember { core.gdTrumpTitles() }
            TarotPromptPanel(core, question, sp.mapIndexed { i, c -> promptCard(core, positions.getOrNull(i)?.first ?: "Position ${i + 1}", c.card, c.reversed, alts, tt) },
                Decks.active(ctx)?.name ?: "Tarot of the Golden Serpent (in-app images)", appVersion(LocalContext.current)) } }
        spread?.let { sp -> items(sp.size) { i ->
            val c = sp[i]; val pos = positions.getOrNull(i)
            Column(Modifier.fillMaxWidth().clickable { peek = i }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text("${i + 1}. ${pos?.first ?: ""}", fontSize = 12.sp, color = Gold)
                Text("${c.card} · ${if (c.reversed) "reversed" else "upright"}", fontSize = 16.sp)
                pos?.second?.let { Text(it, fontSize = 12.sp, color = Dim) }
                Text(gist(c.card, c.reversed), fontSize = 13.sp)
            }
        } }
        item {
            Section("Display") {
                Text("Show first on each card", fontSize = 13.sp)
                LazyRow { items(TarotPrefs.TRADITIONS) { t -> FilterChip(first == t, { first = t; TarotPrefs.put(ctx, "first", t) }, { Text(t) }, Modifier.padding(2.dp)) } }
                Text("Court cards", fontSize = 13.sp)
                Row { FilterChip(!byName, { byName = false; TarotPrefs.put(ctx, "courts_by_name", false) }, { Text("Book T (Knight = King)") }, Modifier.padding(2.dp))
                    FilterChip(byName, { byName = true; TarotPrefs.put(ctx, "courts_by_name", true) }, { Text("By name (King = King)") }, Modifier.padding(2.dp)) }
                Text("Book T makes the Golden Dawn King, the mounted figure, the Waite Knight; the Prince becomes the Waite King and the Princess the Page. Decks and readers differ.", fontSize = 12.sp, color = Dim)
                Row(verticalAlignment = Alignment.CenterVertically) { Switch(rot, { rot = it; TarotPrefs.put(ctx, "rotate_reversed", it) }); Text("  Turn reversed cards upside down", fontSize = 13.sp) }
            }
        }
        item {
            Section("Your pack and reversed cards") {
                Text("Reversed cards", fontSize = 13.sp)
                Row { FilterChip(reversals, { reversals = true; TarotPack.setReversals(ctx, true) }, { Text("In use (Waite)") }, Modifier.padding(2.dp))
                    FilterChip(!reversals, { reversals = false; TarotPack.setReversals(ctx, false) }, { Text("Not used (Golden Dawn, Thoth)") }, Modifier.padding(2.dp)) }
                Text(if (reversals) "Some cards are turned round in each shuffle (Waite, p. 121), so about half of what you draw over time lies reversed. Book T and the Thoth tradition read by dignity instead and keep every card upright."
                    else "Every card is kept upright; nothing you draw will be reversed. Book T reads a card as well or ill dignified by its neighbours instead.", fontSize = 12.sp, color = Dim)
                val pk = remember(packTick, reversals) { TarotPack.load(ctx, names) }
                KV("The pack now", if (pk.fresh) "new: printed order, every card upright" else "as you left it · ${pk.reversedCount()} of ${pk.size} cards lie reversed")
                Row { TextButton({ val q = TarotPack.load(ctx, names); q.allUpright(); TarotPack.save(ctx, q); packTick++ }) { Text("Set every card upright") }
                    TextButton({ TarotPack.forget(ctx); packTick++ }) { Text("Open a new pack") } }
                Text("One pack is kept on this phone between readings, in the order and with the reversed cards you left. Until 0.84.0 each draw was a fresh list shuffle with a coin toss per card for \"reversed\".", fontSize = 12.sp, color = Dim)
            }
        }
        item { DeckManagerSection { deckTick++ } }
        item { Text(NOTE_SOURCES, Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}

/** All 78 cards as a picture grid, filterable by suit. */
@Composable
fun TarotGallery(core: CoreDb, onBack: () -> Unit, onCard: (String) -> Unit) {
    val ctx = LocalContext.current
    val deck = remember { core.tarot() }
    val alts = remember { core.tarotAlts() }
    val byName = remember { TarotPrefs.courtsByName(ctx) }
    var suit by rememberSaveable { mutableStateOf("All") }
    val suits = listOf("All", "Major Arcana", "Wands", "Cups", "Swords", "Pentacles")
    val shown = deck.filter { suit == "All" || it[1] == suit }
    LazyVerticalGrid(GridCells.Adaptive(110.dp), contentPadding = PaddingValues(8.dp)) {
        item(span = { GridItemSpan(maxLineSpan) }) { TopBar("Gallery", "Tarot of the Golden Serpent · ${shown.size} cards", onBack = onBack) }
        item(span = { GridItemSpan(maxLineSpan) }) { LazyRow { items(suits) { s -> FilterChip(suit == s, { suit = s }, { Text(s) }, Modifier.padding(2.dp)) } } }
        items(shown, key = { it[0] }) { c ->
            val a = gsFor(c[0], alts, byName)
            Column(Modifier.padding(4.dp).clickable { onCard(c[0]) }, horizontalAlignment = Alignment.CenterHorizontally) {
                (Decks.image(ctx, c[0]) ?: a?.image)?.let { CardImage(it, false, 160.dp, 4, onClick = { onCard(c[0]) }) }
                Text(c[0], fontSize = 12.sp, maxLines = 2, lineHeight = 13.sp)
                if (a != null && a.gsName.substringAfter(' ') != c[0].removePrefix("The ")) Text(a.gsName, fontSize = 12.sp, color = Dim, maxLines = 1)
            }
        }
    }
}

/** One card in four traditions, with the picture, the booklet page and a comparison view. */
@Composable
fun CardPage(core: CoreDb, name: String, reversed: Boolean, onBack: () -> Unit, onBooklet: (Int) -> Unit) {
    val ctx = LocalContext.current
    val c = remember(name) { core.tarotCard(name) } ?: return
    val alts = remember { core.tarotAlts() }
    val alt = alts[name]
    val gs = remember(name) { gsFor(name, alts, TarotPrefs.courtsByName(ctx)) }
    val gsText = remember(name, gs) { gs?.let { GsText.card(ctx, it.card) } }
    val gsSub = gsText?.subtitle?.ifBlank { null } ?: gs?.gsSubtitle ?: ""
    val trumpTitles = remember { core.gdTrumpTitles() }
    val gdTitle = if (c[1] == "Major Arcana") trumpTitles.getOrNull(c[2].toIntOrNull() ?: -1) ?: "" else alt?.gdTitle ?: ""
    var tab by remember(name) { mutableStateOf(TarotPrefs.first(ctx)) }
    val gdj = remember(name) { runCatching { core.minedCorrespondences("ARCHIVE-BOOK-GDQ-0418", gdJournalEntity(c[0], c[1])).filter { it[0] == gdJournalEntity(c[0], c[1]) } }.getOrDefault(emptyList()) }
    val mcc = remember(name) { runCatching { core.minedCorrespondences("ARCHIVE-BOOK-DIV-0033", mcCarthyEntity(c[0])).filter { it[0] == mcCarthyEntity(c[0]) } }.getOrDefault(emptyList()) }
    val case = remember(name) { if (c[1] != "Major Arcana") emptyList() else runCatching { core.minedCorrespondences("ARCHIVE-BOOK-DIV-0014", caseEntity(c[0])).filter { it[0] == caseEntity(c[0]) } }.getOrDefault(emptyList()) }
    val skinner = remember(name) { skinnerEntities(c[0], c[1], c[2].toIntOrNull()).flatMap { core.skinnerFor(it) } }
    var fullGd by remember(name) { mutableStateOf(false) }
    val udb = remember { UserDb(ctx) }
    var note by remember(name) { mutableStateOf("") }
    var noted by remember(name) { mutableStateOf(false) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar(c[0] + if (reversed) " · reversed" else "", listOfNotNull(c[1], alt?.thoth?.let { "Thoth: $it" }).joinToString(" · "), onBack = onBack) }
        item { Box(Modifier.fillMaxWidth().padding(8.dp), contentAlignment = Alignment.Center) { (Decks.image(ctx, name) ?: gs?.image)?.let { CardImage(it, reversed, 440.dp) } } }
        gs?.let { g -> item { Text("Tarot of the Golden Serpent: ${g.gsName}${if (gsSub.isNotBlank()) " — “$gsSub”" else ""}", Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            color = Gold, fontSize = 13.sp, fontStyle = FontStyle.Italic) } }
        if (mcc.isNotEmpty()) item { Section("Josephine McCarthy (Tarot Skills)") {
            mcc.forEach { r -> KV(r[1].removeSuffix(" (McCarthy)"), r[2]) }
            Text("McCarthy reads without reversals and sometimes departs from Golden Dawn attributions (her own system); paraphrased, pp. ${mcc.map { it[3] }.distinct().take(4).joinToString(", ")}.", fontSize = 12.sp, color = Dim) } }
        if (case.isNotEmpty()) item { Section("Paul Foster Case (B.O.T.A.)") {
            val (text, tab) = case.partition { !it[1].endsWith("(tableau)") }
            text.filterNot { it[1].startsWith("symbol:") }.forEach { r -> KV(r[1].removeSuffix(" (Case)"), r[2]) }
            val sym = text.filter { it[1].startsWith("symbol:") }
            if (sym.isNotEmpty()) { Text("Symbols", Modifier.padding(top = 6.dp), fontSize = 13.sp, color = Gold); sym.forEach { r -> KV(r[1].removePrefix("symbol: ").removeSuffix(" (Case)"), r[2]) } }
            if (tab.isNotEmpty()) { Text("Tableau page (2009 edition; may differ from Case's text)", Modifier.padding(top = 6.dp), fontSize = 13.sp, color = Gold); tab.forEach { r -> KV(r[1].removeSuffix(" (tableau)"), r[2]) } }
            Text("Case, Learning Tarot Essentials (your copy), paraphrased; ${case.map { it[3] }.distinct().take(3).joinToString("; ")}.", fontSize = 12.sp, color = Dim) } }
        if (gdj.isNotEmpty()) item { Section("Golden Dawn Journal I (Monnastre, Parrott)") {
            gdj.forEach { r -> KV(r[1], r[2]) }
            Text("Cicero (ed.), The Golden Dawn Journal I: Divination (your copy), ${gdj.map { it[3] }.distinct().joinToString("; ")}. Paraphrased.", fontSize = 12.sp, color = Dim) } }
        if (skinner.isNotEmpty()) item { Section("Skinner's tables") {
            skinner.forEach { r -> KV(r[1].substringAfter(' ').removeSuffix(".").replace(Regex(" \\(Golden Dawn\\)$"), ""), r[2]) }
            Text("Skinner, Complete Magician's Tables, book p. ${skinner.map { it[3] }.distinct().joinToString(", ")}" + if (c[0].startsWith("Knight") || c[0].startsWith("King") || c[0].startsWith("Page")) " · courts matched as in Book T (Waite Knight = GD King, Waite King = GD Prince, Page = Princess)" else "", fontSize = 12.sp, color = Dim) } }
        item { LazyRow(Modifier.padding(8.dp)) { items(TarotPrefs.TRADITIONS) { t -> FilterChip(tab == t, { tab = t }, { Text(t) }, Modifier.padding(2.dp)) } } }
        when (tab) {
            "Golden Serpent" -> item { CompositionLocalProvider(net.magnum.ui.LocalArtPlate provides true) {   // art skin: a gilded text plate
                Section("Golden Serpent · the image") {
                    if (gsText != null) GsCardBody(gsText, onBooklet)
                    else {
                        Text(gs?.gsNote ?: "", fontSize = 15.sp, lineHeight = 22.sp)
                        Text("Summary of the artist's booklet, p. ${gs?.gsPage}; the full text was not bundled in this build. The artist leaves divinatory meaning to the reader; the other tabs give three.", fontSize = 12.sp, color = Dim)
                        gs?.let { TextButton(onClick = { onBooklet(it.gsPage) }) { Text("Open booklet page ${it.gsPage}") } }
                    }
                }
            } }
            "Waite" -> {
                if (c[3].isNotBlank()) item { Section("The design (Waite)") { Text(c[3], fontSize = 15.sp, lineHeight = 22.sp) } }
                item { Section(if (reversed) "Upright (for reference)" else "Divinatory meaning · upright") { Text(c[4].ifBlank { "Not given in the text." }, fontSize = 15.sp, lineHeight = 22.sp) } }
                item { Section(if (reversed) "Divinatory meaning · reversed" else "Reversed") { Text(c[5].ifBlank { "Waite gives no reversed meaning for this card." }, fontSize = 15.sp, lineHeight = 22.sp) } }
                if (c[6].isNotBlank() || c[7].isNotBlank()) item { Section("Additional meanings") { if (c[6].isNotBlank()) KV("Upright", c[6]); if (c[7].isNotBlank()) KV("Reversed", c[7]) } }
                item { Text("Waite, Pictorial Key, pp. ${c[8]}", Modifier.padding(horizontal = 16.dp), fontSize = 12.sp, color = Dim) }
            }
            "Golden Dawn" -> item {
                Section("Golden Dawn · Book T") {
                    if (gdTitle.isNotBlank()) Text(gdTitle, color = Gold, fontSize = 16.sp, fontStyle = FontStyle.Italic)
                    Text(alt?.gdMeaning ?: "", fontSize = 15.sp, lineHeight = 22.sp)
                    if (!alt?.gdSephirah.isNullOrBlank()) KV("Sephirah", alt!!.gdSephirah)
                    if (!alt?.gdAngels.isNullOrBlank()) KV("Shem angels", alt!!.gdAngels)
                    Text("Book T reads cards by dignity, the neighbouring cards on either side, rather than by reversal.", fontSize = 12.sp, color = Dim)
                    if (!alt?.gdText.isNullOrBlank()) { TextButton(onClick = { fullGd = !fullGd }) { Text(if (fullGd) "Hide the full Book T text" else "Full Book T text (design and meaning)") }
                        if (fullGd) Text(alt!!.gdText, fontSize = 14.sp, lineHeight = 20.sp) }
                    Text("Book T, pp. ${alt?.gdPage}${if (c[1] == "Major Arcana") " · title from Liber 777, col. CLXXX" else ""}. Godfrey Dowson's Hermetic Tarot is drawn from these descriptions.", fontSize = 12.sp, color = Dim)
                }
            }
            "Thoth" -> item {
                Section("Thoth") {
                    Text(alt?.thoth ?: "", color = Gold, fontSize = 18.sp)
                    Text(thothNote(c[0], c[1]), fontSize = 14.sp, lineHeight = 21.sp)
                    val srcs = remember(name) { core.tarotSources(name) }
                    srcs.forEach { t -> Column(Modifier.padding(top = 10.dp)) {
                        Text(t.source, color = Gold, fontSize = 13.sp)
                        listOf("Letter" to t.letter, "Attribution" to t.attribution, "Dates" to t.dates).forEach { (k, v) -> if (v.isNotBlank()) KV(k, v) }
                        if (t.design.isNotBlank()) { Text("The design", fontSize = 12.sp, color = Dim); Text(t.design, fontSize = 14.sp, lineHeight = 20.sp) }
                        if (t.meaning.isNotBlank()) { Text("Meaning", fontSize = 12.sp, color = Dim); Text(t.meaning, fontSize = 14.sp, lineHeight = 20.sp) }
                        if (t.divinatory.isNotBlank()) KV("In divination", t.divinatory)
                        if (t.yesNo.isNotBlank()) KV("Yes or no", t.yesNo)
                        Text("Restated from your copy, pdf p. ${t.page}.", fontSize = 12.sp, color = Dim) } }
                    if (srcs.isEmpty()) Text("Card titles and numbering of the Crowley–Harris deck. Crowley's commentary (The Book of Thoth) is not in your library, so no Thoth meanings are given here; add the book and they can be summarised.", fontSize = 12.sp, color = Dim)
                }
            }
            else -> item {
                Section("Compare") {
                    KV("Golden Serpent", (gsSub.ifBlank { null }?.let { "“$it” — " } ?: "") + (gsText?.paragraphs?.firstOrNull() ?: gs?.gsNote ?: "").substringBefore(". ") + ".")
                    KV("Waite", firstPara(if (reversed) c[5].ifBlank { c[4] } else c[4]))
                    KV("Golden Dawn", (if (gdTitle.isNotBlank()) "$gdTitle. " else "") + (alt?.gdMeaning ?: ""))
                    KV("Thoth", alt?.thoth ?: "")
                }
            }
        }
        item {
            Section("Your reflection") {
                OutlinedTextField(note, { note = it; noted = false }, Modifier.fillMaxWidth(), label = { Text("What do you see in this card today?") }, minLines = 2)
                Row { TextButton(enabled = note.isNotBlank() && !noted, onClick = {
                    udb.add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Tarot", "Study: ${c[0]}${if (reversed) " (reversed)" else ""}", note, "", "", "")); noted = true }) { Text("Save to journal") }
                    if (noted) Text("Saved", Modifier.padding(12.dp), color = Gold) }
            }
        }
        item { Text(NOTE_SOURCES, Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}

/** Facts about the Thoth naming, no interpretation. */
fun thothNote(card: String, suit: String): String = when (card) {
    "Strength (Fortitude)" -> "Crowley calls this trump Lust and numbers it XI, keeping Leo and Teth; Justice becomes Adjustment, VIII."
    "Justice" -> "Crowley calls this trump Adjustment and numbers it VIII, keeping Libra and Lamed; Strength becomes Lust, XI."
    "The Emperor" -> "In the Thoth attribution the Emperor takes the letter Tzaddi and the Star takes Heh (the exchange Crowley made after Liber AL); the sign stays Aries."
    "The Star" -> "In the Thoth attribution the Star takes the letter Heh and the Emperor takes Tzaddi; the sign stays Aquarius."
    "Temperance" -> "Called Art in the Thoth deck."
    "Wheel of Fortune" -> "Called Fortune in the Thoth deck."
    "The Last Judgment" -> "Called the Aeon in the Thoth deck."
    "The World" -> "Called the Universe in the Thoth deck, as in the Golden Serpent."
    "The Magician" -> "Called the Magus in the Thoth deck, as in the Golden Serpent."
    else -> when {
        suit == "Pentacles" -> "Pentacles are Disks in the Thoth deck. The small cards keep the Golden Dawn decan attributions; the title is Crowley's one-word name for the card."
        card.startsWith("Ace") -> "The Ace is the root of its element, as in Book T."
        card.startsWith("Page") -> "The Waite Page is the Thoth Princess."
        card.startsWith("King") -> "Following Book T, the Waite King is the Thoth Prince, the seated or chariot-borne Air of the suit."
        card.startsWith("Knight") -> "Following Book T, the Waite Knight is the Thoth Knight, the mounted Fire of the suit."
        suit == "Major Arcana" -> "Same title and attribution as the Golden Dawn."
        else -> "The small cards keep the Golden Dawn decan attributions; the title is Crowley's one-word name for the card."
    }
}

/** A page of the Golden Serpent booklet (your copy), rendered from the bundled PDF. */
@Composable
fun BookletPage(start: Int, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var page by remember { mutableIntStateOf(start) }
    val file = remember {
        java.io.File(ctx.cacheDir, "gs_booklet.pdf").also { f -> if (!f.exists() || f.length() == 0L) ctx.assets.open("tarot/gs_booklet.pdf").use { i -> f.outputStream().use { i.copyTo(it) } } }
    }
    val renderer = remember { runCatching { android.graphics.pdf.PdfRenderer(android.os.ParcelFileDescriptor.open(file, android.os.ParcelFileDescriptor.MODE_READ_ONLY)) }.getOrNull() }
    DisposableEffect(Unit) { onDispose { runCatching { renderer?.close() } } }
    val count = renderer?.pageCount ?: 0
    val bmp = remember(page) {
        renderer?.let { r -> runCatching { r.openPage((page - 1).coerceIn(0, count - 1)).use { p ->
            val b = android.graphics.Bitmap.createBitmap(p.width * 2, p.height * 2, android.graphics.Bitmap.Config.ARGB_8888)
            b.eraseColor(android.graphics.Color.WHITE); p.render(b, null, null, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); b.asImageBitmap() } }.getOrNull() }
    }
    Column(Modifier.fillMaxSize()) {
        TopBar("Golden Serpent booklet", "Page $page of $count · your copy", onBack = onBack)
        Row(Modifier.padding(horizontal = 8.dp)) {
            TextButton(enabled = page > 1, onClick = { page-- }) { Text("‹ Previous") }
            Spacer(Modifier.weight(1f))
            TextButton(enabled = page < count, onClick = { page++ }) { Text("Next ›") }
        }
        var scale by remember { mutableFloatStateOf(1f) }; var off by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
        val st = rememberTransformableState { z, p, _ -> scale = (scale * z).coerceIn(1f, 4f); off += p }
        if (bmp != null) Image(bmp, null, Modifier.fillMaxSize().transformable(st).graphicsLayer(scaleX = scale, scaleY = scale, translationX = off.x, translationY = off.y), contentScale = ContentScale.Fit)
        else Text("The booklet could not be opened.", Modifier.padding(16.dp), color = Dim)
    }
}

private const val INVOCATION = "I invoke thee, I A O, that thou wilt send H R U, the great Angel that is set over the operations of this Secret Wisdom, to lay his hand invisibly upon these consecrated cards of art, that thereby we may obtain true knowledge of hidden things, to the glory of thine ineffable Name. Amen."
private val OK_STEPS = listOf(
    "First operation · the situation now" to "Cut, top half to the left; cut each half again to the left. The four stacks, right to left, are Yod, Heh, Vau and Heh final. The stack holding the Significator names the subject. If that is wrong, Book T says to abandon the reading.",
    "Second operation · development" to "Deal into twelve stacks for the houses. Decide which house should hold the Significator (e.g. the 7th for marriage). If he is not there, try a related house; on a second failure, abandon.",
    "Third operation · further development" to "Deal into twelve stacks for the signs and choose the sign where the Significator belongs.",
    "Fourth operation · penultimate aspects" to "The Significator and the thirty-six cards following him form a ring. Count and pair around it.",
    "Fifth operation · final result" to "Deal into ten packs in the form of the Tree of Life and choose the Sephirah. Here a miss does not necessarily mean the reading has gone astray.")

/** The Golden Dawn Opening of the Key, five operations, counting and pairing done by the app (Book T; Liber 78). */
@Composable
fun OpeningKeyScreen(core: CoreDb, onBack: () -> Unit, onCard: (String) -> Unit) {
    val ctx = LocalContext.current
    val udb = remember { UserDb(ctx) }
    val alts = remember { core.tarotAlts() }
    val deck = remember { core.tarot().map { it[0] } }
    val byName = remember { TarotPrefs.courtsByName(ctx) }
    val courts = remember { deck.filter { it.substringBefore(" of ", "") in listOf("King", "Queen", "Knight", "Page") } }
    val rnd = rememberPool()
    // the operation in progress outlives this screen: opening a card's page and coming back finds the same packs and stage (KeySession)
    var question by KeySession::question
    var sig by KeySession::sig
    var forward by KeySession::forward
    var op by KeySession::op
    var packs by KeySession::packs
    var chosen by KeySession::chosen
    val log = KeySession.log
    var saved by KeySession::saved
    /** Book T: "Shuffle, invoke suitably, and let Querent cut". The owner's kept pack, ten riffles and a cut, no reversed cards (Casting.goldenDawn). */
    fun shuffled(): List<String> { rnd.stir(System.nanoTime()); val pack = TarotPack.load(ctx, deck); pack.takeUp(); Casting.goldenDawn(pack, rnd); TarotPack.save(ctx, pack); return pack.inOrder() }
    fun start(o: Int) {
        op = o; chosen = -1
        val d = shuffled()
        packs = when (o) { 0 -> OpeningKey.firstOperation(d, rnd); 1 -> OpeningKey.deal(d, 12); 2 -> OpeningKey.deal(d, 12); 3 -> listOf(OpeningKey.ring(d, sig!!)); else -> OpeningKey.deal(d, 10) }
        if (o == 0 || o == 3) chosen = if (o == 3) 0 else packs.indexOfFirst { sig in it }
    }
    val labels = when (op) { 0 -> OpeningKey.STACK_NAMES; 1 -> OpeningKey.HOUSES; 2 -> OpeningKey.SIGNS; 4 -> OpeningKey.SEPHIROTH; else -> listOf("Ring of 37") }
    LazyColumn(Modifier.stirTouches(rnd), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Opening of the Key", "Golden Dawn method · Book T and Liber 78", onBack = onBack) }
        item {
            Section("Before you begin") {
                OutlinedTextField(question, { question = it }, Modifier.fillMaxWidth(), label = { Text("The question") })
                Text("Choose the Significator by the Querent's character rather than looks (Book T).", fontSize = 12.sp, color = Dim)
                LazyRow { items(courts) { c -> Column(Modifier.padding(3.dp).width(64.dp).clickable { sig = c }, horizontalAlignment = Alignment.CenterHorizontally) {
                    (Decks.image(ctx, c) ?: gsFor(c, alts, byName)?.image)?.let { CardImage(it, false, 92.dp, 8, onClick = { sig = c }) }
                    Text(c.replace(" of ", "\n"), fontSize = 12.sp, lineHeight = 10.sp, color = if (sig == c) Gold else Color.Unspecified) } } }
                sig?.let { Text("Significator: $it", color = Gold) }
                Text("Count in the direction the Significator faces:", fontSize = 13.sp)
                Row { FilterChip(forward, { forward = true }, { Text("To the right") }, Modifier.padding(2.dp)); FilterChip(!forward, { forward = false }, { Text("To the left") }, Modifier.padding(2.dp)) }
                Text("Holding the wand over the cards (Book T):", fontSize = 12.sp, color = Dim)
                Text(INVOCATION, fontSize = 13.sp, fontStyle = FontStyle.Italic, lineHeight = 19.sp)
                Button(enabled = sig != null, onClick = { log.clear(); saved = false; start(0) }) { Text(if (op < 0) "Begin: first operation" else "Start again") }
            }
        }
        if (op >= 0) {
            item { Section(OK_STEPS[op].first) { Text(OK_STEPS[op].second, fontSize = 13.sp, lineHeight = 19.sp) } }
            if (op == 1 || op == 2 || op == 4) item {
                Text("Where should the Significator be?", Modifier.padding(horizontal = 16.dp), fontSize = 13.sp)
                LazyRow(Modifier.padding(horizontal = 8.dp)) { items(labels.size) { i -> FilterChip(chosen == i, { chosen = i }, { Text(labels[i], fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
            }
            if (chosen >= 0) item {
                val pack = packs[chosen]; val s = pack.indexOf(sig)
                val ring = op == 3
                Section(labels.getOrElse(chosen) { "" }) {
                    if (s < 0) {
                        Text("The Significator is not in this stack (${pack.size} cards). ${if (op == 4) "In the fifth operation this need not mean failure." else "Try a related one; on a second failure Book T says to abandon."}", color = Color(0xFFE08A8A))
                        if (op == 0) Text("(Not possible in the first operation.)", fontSize = 12.sp, color = Dim)
                    } else {
                        if (op == 0) Text("Subject: ${OpeningKey.STACK_NAMES[chosen]}. If this is not what the Querent came for, abandon.", color = Gold, fontSize = 14.sp)
                        val story = OpeningKey.story(pack, s, forward)
                        val prs = OpeningKey.pairs(pack, s, ring)
                        LazyRow { items(pack.size) { i -> val c = pack[i]; val k = story.indexOf(i)
                            Column(Modifier.padding(2.dp).width(58.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                (Decks.image(ctx, c) ?: gsFor(c, alts, byName)?.image)?.let { CardImage(it, false, 84.dp, 8, onClick = { onCard(c) }) }
                                Text(if (i == s) "SIG" else if (k >= 0) "${k + 1}" else "·", fontSize = 12.sp, color = if (i == s || k >= 0) Gold else Dim) } } }
                        Text("Counted story", color = Gold, fontSize = 14.sp)
                        story.forEachIndexed { n, i -> val c = pack[i]
                            val l = if (ring || i > 0) pack[Math.floorMod(i - 1, pack.size)] else null; val r = if (ring || i < pack.size - 1) pack[(i + 1) % pack.size] else null
                            Text("${n + 1}. $c (count ${OpeningKey.count(c)}) — ${alts[c]?.gdMeaning?.substringBefore(". ")?.take(110) ?: ""}", fontSize = 13.sp, modifier = Modifier.clickable { onCard(c) })
                            Text("    dignity: ${OpeningKey.dignity(l, c, r)}", fontSize = 12.sp, color = Dim) }
                        if (prs.isNotEmpty()) { Text("Pairs, working outward", color = Gold, fontSize = 14.sp)
                            prs.forEachIndexed { n, (a, b) -> Text("${n + 1}. ${pack[a]} + ${pack[b]}", fontSize = 13.sp) } }
                        LaunchedEffect(op, chosen) { log.add("${OK_STEPS[op].first}: ${labels.getOrElse(chosen) { "" }}\n  story: ${story.joinToString(", ") { pack[it] }}\n  pairs: ${prs.joinToString("; ") { "${pack[it.first]} + ${pack[it.second]}" }}") }
                    }
                }
            }
            item {
                Row(Modifier.padding(horizontal = 12.dp)) {
                    if (op < 4) Button(onClick = { start(op + 1) }) { Text("Next operation") }
                    Spacer(Modifier.width(8.dp))
                    if (log.isNotEmpty() && !saved) OutlinedButton(onClick = {
                        udb.add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Tarot", "Opening of the Key · Significator $sig", question, "", log.joinToString("\n\n"), "")); saved = true }) { Text("Save to journal") }
                    if (saved) Text("Saved", Modifier.padding(12.dp), color = Gold)
                }
            }
        }
        item { Text("Method: Book T, \"A Method of Divination by the Tarot\" (pp. 25-26) and Crowley, Liber 78 (Equinox I:8, 1912; public domain), with Liber 78's rules of dignity. Book T reads no reversals. " +
            "The counting stops when it reaches a card already counted; Book T leaves the stop implicit, and this is the usual reading. Shuffling uses a secure random generator.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
    }
}


/** The Opening of the Key in progress: kept while a card's page is opened, until "Start again" or the app is closed. */
object KeySession {
    var question by mutableStateOf("")
    var sig by mutableStateOf<String?>(null)
    var forward by mutableStateOf(true)
    var op by mutableIntStateOf(-1)
    var packs by mutableStateOf<List<List<String>>>(emptyList())
    var chosen by mutableIntStateOf(-1)
    val log = mutableStateListOf<String>()
    var saved by mutableStateOf(false)
    fun reset() { question = ""; sig = null; forward = true; op = -1; packs = emptyList(); chosen = -1; log.clear(); saved = false }
}

/** The small card of the decan holding an ecliptic longitude, or null.
 *  In Suite 0.21 and 0.22 the release shrinker reused a register that held a Double as the result of the catch path, and
 *  Android's verifier refused the class ("check-cast on non-reference"), crashing Tarot. The longitude is turned into the
 *  decan index first (no floating point beside the try), and the lookup cannot throw past here. */
private fun decanCard(core: CoreDb, l: Double): String? = decanCardAt(core, Math.floorMod(Math.floor(l).toInt(), 360) / 10)

private fun decanCardAt(core: CoreDb, index: Int): String? {
    var info: DecanInfo? = null
    try { info = core.decan(index) } catch (e: Exception) { }
    val d = info ?: return null
    return Tarot.fromDecan(d.tarot)
}
