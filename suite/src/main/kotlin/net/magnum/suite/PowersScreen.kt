package net.magnum.suite

import android.graphics.BitmapFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Makes
import net.magnum.core.Powers
import net.magnum.core.RiteFlags
import net.magnum.ui.*
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Who answers this need: the rites of the angel, spirit and word books, found by what each is for; and the three-of-nine rule of Secret Angel Magick. */
@Composable
fun PowersScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { runCatching { Powers.load(ctx) }.getOrNull() }; val clip = LocalClipboardManager.current
    var q by rememberSaveable { mutableStateOf("") }; var need by rememberSaveable { mutableStateOf("") }; var book by rememberSaveable { mutableStateOf("") }; var tab by rememberSaveable { mutableIntStateOf(0) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }; var three by rememberSaveable { mutableStateOf("") }; var sign by rememberSaveable { mutableIntStateOf(0) }; var deg by rememberSaveable { mutableIntStateOf(1) }; var flagged by remember { mutableStateOf(RiteFlags.showFlagged(ctx)) }
    val chart by produceState<List<Pair<String, Double>>?>(null) { value = withContext(Dispatchers.Default) { runCatching { if (!net.magnum.core.Natal.isSet) net.magnum.core.Natal.load(ctx)
        if (!net.magnum.core.Natal.isSet) null else { val eng = net.magnum.core.AstroEngine(net.magnum.core.Place(net.magnum.core.Natal.placeName, net.magnum.core.Natal.lat, net.magnum.core.Natal.lon, net.magnum.core.Natal.BIRTH.zone))
            net.magnum.core.Natal.points(eng).toList().let { p -> p.filter { it.first == "Ascendant" || it.first == "Midheaven" } + p.filter { it.first != "Ascendant" && it.first != "Midheaven" } } } }.getOrNull() } }
    val sky by produceState<List<Pair<String, Double>>?>(null) { value = withContext(Dispatchers.Default) { runCatching { val eng = net.magnum.core.AstroEngine(); val t = eng.time(java.time.ZonedDateTime.now()); listOf("Sun", "Moon").map { it to eng.longitude(it, t) } }.getOrNull() } }
    if (d == null) { Column(Modifier.fillMaxSize().statusBarsPadding()) { TopBar("Who answers this need", "", Gold, back); Text("This part is not in this build.", Modifier.padding(16.dp), color = Dim) }; return }
    androidx.activity.compose.BackHandler(enabled = open != null) { open = null }
    open?.let { id -> d.row(id)?.let { r -> PowerPage(d, r, clip) { open = null }; return } }
    val hits = remember(q, need, book, flagged) { d.find(q, need, book, flagged) }; val asking = q.isNotBlank() || need.isNotBlank()
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), state = rememberKeptListState()) {
        item { TopBar("Who answers this need", "${d.rows.size} rites from ${d.books.size} of your books, by what each is for", Gold, back) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOfNotNull("By need" to 0, if (d.degrees != null) "Angel and head of a degree" to 2 else null, if (d.triad != null) "Three of nine" to 1 else null).forEach { (t, i) -> FilterChip(tab == i, { tab = i }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
        val dgs = d.degrees
        if (tab == 2 && dgs != null) {
            item { Text("The 360 Angels of Power gives one angel to each degree of each sign, counted 1 to 30 (pp. ${dgs.page}). Choose the sign and the degree.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp)
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { dgs.signs.forEachIndexed { i, s -> FilterChip(sign == i, { sign = i }, { Text(s, fontSize = 13.sp) }, Modifier.padding(end = 6.dp)) } }
                Column(Modifier.padding(horizontal = 12.dp)) { (1..30).chunked(10).forEach { row -> Row { row.forEach { n -> Text(n.toString(), Modifier.weight(1f).clickable(onClickLabel = "Degree $n") { deg = n }.padding(vertical = 10.dp), color = if (deg == n) Gold else Soft, fontSize = if (deg == n) 19.sp else 16.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center) } } } } }
            dgs.id(sign, deg)?.let { d.row(it) }?.let { r -> item { Section("${dgs.signs[sign]} $deg", Gold) { Text((if (r.flagged) "⚠ " else "") + r.who, color = Ink, fontSize = 22.sp); r.words.firstOrNull()?.let { Text(it, color = Soft, fontSize = 14.sp) }
                r.powers.forEach { Text("• $it", color = Ink, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 2.dp)) }
                OutlinedButton({ open = r.id }, Modifier.padding(top = 6.dp)) { Text("Open the rite and sigil") }
                Text("Its own worked call is Aries 1, Biel (pp. 38, 42).", color = Dim, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 6.dp)) } } }
            d.heads?.id(sign, deg)?.let { d.row(it) }?.let { r -> item { Section("The head of the Earth Zone for ${dgs.signs[sign]} $deg", Gold) { Text((if (r.flagged) "⚠ " else "") + r.who, color = Ink, fontSize = 22.sp)
                r.powers.take(6).forEach { Text("• $it", color = Ink, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 2.dp)) }
                OutlinedButton({ open = r.id }, Modifier.padding(top = 6.dp)) { Text("Open its page and seal") }
                Text("From Talerman's four volumes on the 360 heads (rule: one head to a degree, vol. 1 p. 14; its example is 19 Gemini, Debam). By the same book the heads of the degrees before and after your Sun's are your other two birth guardians (vol. 1 pp. 206-207).", color = Dim, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 6.dp)) } } }
            item { Section("The angels of your chart", Gold) {
                if (chart == null) Text(if (net.magnum.core.Natal.isSet) "Working out your chart…" else "No birth profile is set yet: enter it in Settings, Your birth data.", color = Soft, fontSize = 14.sp)
                else chart!!.forEach { (name, lon) -> val (s, g) = dgs.at(lon); val r = dgs.id(s, g)?.let { d.row(it) }
                    Row(Modifier.fillMaxWidth().clickable(enabled = r != null, onClickLabel = "Open the angel of your $name") { sign = s; deg = g; r?.let { open = it.id } }.padding(vertical = 6.dp)) {
                        Text(name, Modifier.weight(1f), color = Soft, fontSize = 14.sp); Text("${dgs.signs[s]} $g", Modifier.weight(1f), color = Ink, fontSize = 14.sp); Text((if (r?.flagged == true) "⚠ " else "") + (r?.who ?: ""), Modifier.weight(1f), color = Gold, fontSize = 15.sp) }
                    d.heads?.id(s, g)?.let { d.row(it) }?.let { h -> Text("Head of the Earth Zone: " + (if (h.flagged) "⚠ " else "") + h.who + (if (name == "Sun") ", your birth guardian" else ""), Modifier.fillMaxWidth().clickable(onClickLabel = "Open the head of your $name's degree") { sign = s; deg = g; open = h.id }.padding(bottom = 6.dp), color = Soft, fontSize = 13.sp) } }
                Text("Tropical zodiac, as in your settings; houses play no part, since the angel belongs to the degree. The book numbers the degrees 1 to 30 and gives no rule for turning a position into a degree, so the first degree is taken here as 0°00′ up to 1°00′, the usual way such lists are counted. A planet at 14°25′ is in the 15th degree.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 6.dp)) } }
            item { Section("The sky now", Gold) { sky?.forEach { (name, lon) -> val (s, g) = dgs.at(lon); val r = dgs.id(s, g)?.let { d.row(it) }
                    Row(Modifier.fillMaxWidth().clickable(enabled = r != null, onClickLabel = "Open the angel of the $name's degree") { sign = s; deg = g; r?.let { open = it.id } }.padding(vertical = 6.dp)) {
                        Text(name, Modifier.weight(1f), color = Soft, fontSize = 14.sp); Text("${dgs.signs[s]} $g", Modifier.weight(1f), color = Ink, fontSize = 14.sp); Text((if (r?.flagged == true) "⚠ " else "") + (r?.who ?: ""), Modifier.weight(1f), color = Gold, fontSize = 15.sp) }
                    d.heads?.id(s, g)?.let { d.row(it) }?.let { h -> Text("Head of the Earth Zone: " + (if (h.flagged) "⚠ " else "") + h.who, Modifier.fillMaxWidth().clickable(onClickLabel = "Open the head of the $name's degree") { sign = s; deg = g; open = h.id }.padding(bottom = 6.dp), color = Soft, fontSize = 13.sp) } }
                Text("The degrees the Sun and Moon stand in at this minute. The book sets no timing for its rite; this is offered as a way to choose, not as its rule.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        }
        val tri = d.triad
        if (tab == 2 && dgs != null) Unit else if (tab == 1 && tri != null) { val t: Powers.Triad = tri; val chosen = three.split('|').filter { it.isNotBlank() }
            item { Text("Secret Angel Magick names nine Angels. Any three of them, taken in the book's order, make one of 84 Collectives, each with its own power and sigil (pp. ${t.page}). Choose three.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp)
                Column(Modifier.padding(horizontal = 12.dp)) { t.angels.chunked(3).forEach { row -> Row { row.forEach { a -> FilterChip(a in chosen, { three = (if (a in chosen) chosen - a else if (chosen.size < 3) chosen + a else chosen).joinToString("|") }, { Text(a) }, Modifier.padding(end = 6.dp)) } } } }
                if (chosen.isNotEmpty()) TextButton({ three = "" }, Modifier.padding(horizontal = 8.dp)) { Text("Clear") } }
            val n = t.number(chosen)
            if (n != null) d.row(t.ids[n - 1])?.let { r -> item { Section("Collective $n", Gold) { Text(t.names(n)!!.joinToString(", ") + " (the book's order)", color = Soft, fontSize = 13.sp)
                Text(r.title.substringAfter(": ").substringBefore(" ("), color = Ink, fontSize = 18.sp, modifier = Modifier.padding(top = 4.dp)); r.powers.take(3).forEach { Text(it, color = Soft, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(top = 2.dp)) }
                if (r.flagged) Text("Marked: part of what this Collective is for is to sway or compel others. Shown for knowledge.", color = Warn, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                OutlinedButton({ open = r.id }, Modifier.padding(top = 6.dp)) { Text("Open the rite") }
                Text("The number is the triad's place among the 84 in dictionary order. The rule was checked against all 84 triads the book prints, and its own example: Elubatel, Ebuhuel, Atuesuel are Collective 1.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 6.dp)) } } }
            else item { Text(if (chosen.size < 3) "${3 - chosen.size} more to choose." else "", Modifier.padding(16.dp), color = Dim) }
        } else {
            item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("What do you need? Plain words") }, singleLine = true) }
            item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 2.dp)) { Powers.NEEDS.forEach { n -> FilterChip(need == n.label, { need = if (need == n.label) "" else n.label }, { Text(n.label, fontSize = 13.sp) }, Modifier.padding(end = 6.dp)) } } }
            item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { d.books.forEach { b -> FilterChip(book == b.id, { book = if (book == b.id) "" else b.id }, { Text(b.title.substringBefore(':').take(34) + " · ${b.n}", fontSize = 12.sp) }, Modifier.padding(end = 6.dp)) } } }
            item { Row(Modifier.padding(horizontal = 16.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Text((if (asking) "${hits.size} found" else "${hits.size} rites") + (if (flagged) ", marked workings included" else ", marked workings left out"), Modifier.weight(1f), color = Dim, fontSize = 12.sp)
                Switch(flagged, { flagged = it; RiteFlags.setShowFlagged(ctx, it) }) }
                if (asking) Text("Ranked by your words in what each book says the rite is for. The need buttons are this app's own word lists, so \"money\" also finds \"prosperity\"; the books' wording is what is shown.", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
            if (hits.isEmpty()) item { Text("Nothing in these books names that. Try another word, or a need button.", Modifier.padding(16.dp), color = Soft) }
            items(hits.take(300), key = { it.row.id }) { h -> val r = h.row
                Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Open ${r.head}") { open = r.id }.padding(horizontal = 16.dp, vertical = 9.dp)) {
                    Text((if (r.flagged) "⚠ " else "") + r.head, color = if (r.flagged) Warn else Ink, fontSize = 17.sp)
                    if (r.who.isNotBlank() && r.who != r.title) Text(r.title, color = Soft, fontSize = 13.sp)
                    (r.powers.filter { p -> h.found.any { p.contains(Powers.stem(it), true) } }.ifEmpty { r.powers }).take(2).forEach { Text(it.take(220) + (if (it.length > 220) "…" else ""), color = Soft, fontSize = 14.sp, lineHeight = 19.sp) }
                    Text(d.source(r), color = Dim, fontSize = 12.sp) } }
            if (hits.size > 300) item { Text("The first 300 of ${hits.size}. Add a word or choose a book to narrow.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp) }
        }
        item { Spacer(Modifier.height(24.dp)) } }
}

@Composable
private fun PowerPage(d: Powers.Data, r: Powers.Row, clip: androidx.compose.ui.platform.ClipboardManager, back: () -> Unit) {
    val ctx = LocalContext.current; val make = remember(r.make) { if (r.make.isBlank()) null else runCatching { Makes.load(ctx).makes.firstOrNull { it.id == r.make } }.getOrNull() }
    val picPath = make?.pic?.takeIf { it.isNotBlank() } ?: r.pic; val figName = make?.thing ?: "Sigil of ${r.who.ifBlank { r.title }}"
    val fig = remember(picPath, Packs.generation.intValue) { picPath.takeIf { it.isNotBlank() }?.let { Packs.file(ctx, it) } }
    var perform by remember(r.id) { mutableStateOf(false) }; val cards = remember(r.id) { d.playerSteps(r) }
    if (perform && cards.isNotEmpty()) { RitualPlayer(r.head, "power:${r.id}", cards, Gold, stepExtra = { step ->
            /* the figure this step has you look at, on the screen while you do it (owner, 24 Dec 2026) */
            r.figs.firstOrNull { f -> Regex("\\bpdf\\s*(?:pp?\\.?\\s*)?${f.page}\\b").containsMatchIn(step) }?.let { f ->
                val bmp = remember(f.pic, Packs.generation.intValue) { Packs.file(ctx, f.pic)?.let { file -> runCatching { file.inputStream().use { BitmapFactory.decodeStream(it) } }.getOrNull() } }
                if (bmp != null) androidx.compose.foundation.Image(bmp.asImageBitmap(), "${f.caption}, page ${f.page} of your copy", Modifier.fillMaxWidth().padding(vertical = 8.dp).clickable(onClickLabel = "Open the figure large") {
                    SacredView.show(SeeItem("power_${r.id}_fig${f.page}", "${f.caption}, p. ${f.page}", "From your own copy", credit = "${d.source(r)}. The book's own page, from your copy, for your own use.", load = { bmp })) }, contentScale = androidx.compose.ui.layout.ContentScale.FillWidth)
                else Text("This step uses the figure on p. ${f.page}. Add the picture pack \"The books' own figures\" to have it here.", color = Dim, fontSize = 12.sp) } }) { perform = false }; return }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar(r.head, d.source(r), Gold, back) }
        if (r.who.isNotBlank() && r.who != r.title) item { Text(r.title, Modifier.padding(horizontal = 16.dp), color = Soft, fontSize = 15.sp) }
        if (r.flagged) item { Text("Marked working, kept apart: ${r.flag}. It is shown in full so that you know it; it is not offered in the rite player, a course or the designer.", Modifier.padding(16.dp, 6.dp), color = Warn, fontSize = 14.sp, lineHeight = 20.sp) }
        if (r.powers.isNotEmpty()) item { Section("What the book says it is for", Gold) { r.powers.forEach { Text("• $it", color = Ink, fontSize = 15.sp, lineHeight = 22.sp) } } }
        if (r.cautions.isNotBlank()) item { Section("Cautions", Warn) { Text(r.cautions, color = Ink, fontSize = 14.sp, lineHeight = 21.sp) } }
        if (listOf(r.whenDone, r.need, r.prep, r.substitute).any { it.isNotBlank() }) item { Section("Before you begin", Gold) { listOf("When" to r.whenDone, "Have ready" to r.need, "Preparation" to r.prep, "In place of what cannot be had" to r.substitute).forEach { (k, v) -> if (v.isNotBlank()) Text("$k: $v", Modifier.padding(top = 3.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) } } }
        if (r.figs.isNotEmpty()) item { Section("What this rite has you look at", Gold) { r.figs.forEach { f ->
            val file = remember(f.pic, Packs.generation.intValue) { Packs.file(ctx, f.pic) }
            Text("${f.caption} (p. ${f.page})", Modifier.padding(top = 4.dp), color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
            if (file != null) OutlinedButton({ SacredView.show(SeeItem("power_${r.id}_fig${f.page}", "${f.caption}, p. ${f.page}", "From your own copy", credit = "${d.source(r)}. The book's own page, from your copy, for your own use.", load = { runCatching { file.inputStream().use { BitmapFactory.decodeStream(it) } }.getOrNull() })) }, Modifier.padding(top = 4.dp, bottom = 4.dp)) { Text("Open the figure, p. ${f.page}") }
            else Text("Add the picture pack \"The books' own figures\" to see it here.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } } }
        if (picPath.isNotBlank()) item { Section("The sigil or figure", Gold) { Text(figName, color = Ink, fontSize = 14.sp)
            if (fig != null) OutlinedButton({ SacredView.show(SeeItem("power_${r.id}", figName, "From your own copy", credit = "${d.source(r)}. The book's own drawing, from your copy, for your own use.", load = { runCatching { fig.inputStream().use { BitmapFactory.decodeStream(it) } }.getOrNull() })) }, Modifier.padding(top = 6.dp)) { Text("See the book's own drawing") }
            else Text("The book prints this. Add the picture pack \"The books' own figures\" to see it here.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp)
            if (r.altNote.isNotBlank()) { Text("This page disagrees with itself. ${r.altNote}", Modifier.padding(top = 8.dp), color = Warn, fontSize = 13.sp, lineHeight = 19.sp)
                val alt = remember(r.altPic, Packs.generation.intValue) { r.altPic.takeIf { it.isNotBlank() }?.let { Packs.file(ctx, it) } }
                if (alt != null) TextButton({ SacredView.show(SeeItem("power_${r.id}_alt", "$figName, with the name bar agreeing with the figure", "From your own copy", credit = "${d.source(r)}. The figure is the page's own; the name bar is from another page of the same book whose name the figure traces.", load = { runCatching { alt.inputStream().use { BitmapFactory.decodeStream(it) } }.getOrNull() })) }) { Text("See it with the bar agreeing with the figure") } }
            if (r.correction.isNotBlank()) { Text("Corrected: ${r.correction}", Modifier.padding(top = 8.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
                val printed = remember(r.printedPic, Packs.generation.intValue) { r.printedPic.takeIf { it.isNotBlank() }?.let { Packs.file(ctx, it) } }
                if (printed != null) TextButton({ SacredView.show(SeeItem("power_${r.id}_printed", "$figName, as printed", "From your own copy", credit = "${d.source(r)}. The page as the book prints it, with the misprint.", load = { runCatching { printed.inputStream().use { BitmapFactory.decodeStream(it) } }.getOrNull() })) }) { Text("See the page as printed") } } } }
        if (r.note.isNotBlank()) item { Text(r.note, Modifier.padding(16.dp, 4.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        if (cards.isNotEmpty()) item { Button({ perform = true }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) { Text("Begin, step by step", fontSize = 16.sp) } }
        if (r.namedOnly) item { Section("The working", Warn) { Text("This working aims to injure. It is named here with its aim, its cautions and its page so that you can recognise it; its preparation is not written out as steps.", color = Ink, fontSize = 14.sp, lineHeight = 21.sp) } }
        else if (r.steps.isNotEmpty()) item { Section("The steps, as the book orders them", Gold) { r.steps.forEachIndexed { i, s -> Text("${i + 1}. $s", Modifier.padding(top = 4.dp), color = Ink, fontSize = 15.sp, lineHeight = 22.sp) } } }
        if (r.words.isNotEmpty()) item { Section("The names and words, as printed", Gold) { r.words.forEach { Text(it, Modifier.padding(top = 3.dp), color = Ink, fontSize = 17.sp, lineHeight = 24.sp) }
            TextButton({ clip.setText(AnnotatedString(r.words.joinToString("\n"))) }) { Text("Copy the words") } } }
        if (r.spoken.isNotBlank() && !r.namedOnly) item { Section("What is said", Gold) { Text(r.spoken, color = Ink, fontSize = 15.sp, lineHeight = 22.sp) } }
        if (r.closing.isNotBlank()) item { Section("Closing", Gold) { Text(r.closing, color = Ink, fontSize = 14.sp, lineHeight = 21.sp) } }
        if (r.why.isNotBlank()) item { Section("Why, in the book's account", Gold) { Text(r.why, color = Soft, fontSize = 14.sp, lineHeight = 21.sp) } }
        if (r.held.isNotBlank()) item { Text("Not in this record: ${r.held}", Modifier.padding(16.dp, 4.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        item { Text("${d.source(r)}. The steps are restated from the book; names and words are as printed. What a rite does is the book's claim.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        item { Spacer(Modifier.height(24.dp)) } }
}
