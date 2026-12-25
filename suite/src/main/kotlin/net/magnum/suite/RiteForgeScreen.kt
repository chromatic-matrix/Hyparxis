package net.magnum.suite

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.*
import net.magnum.ui.*

/** The rite designer: the aim, the planet and the methods go in; one working comes out, each line with its book, timed to the sky and the owner's chart; Claude then writes it in full from the books. */
@Composable
fun RiteForgeScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val clip = LocalClipboardManager.current; val core = remember { CoreDb.get(ctx) }
    var intent by rememberSaveable { mutableStateOf("") }; var drawing by rememberSaveable { mutableStateOf(true) }; var planet by rememberSaveable { mutableStateOf("") }
    var chosen by rememberSaveable { mutableStateOf(listOf("CANDLE", "PRAYER")) }; var go by rememberSaveable { mutableIntStateOf(0) }; var openRite by rememberSaveable { mutableStateOf<Int?>(null) }
    val ranks by produceState<List<RiteForge.Match>>(emptyList(), intent) { kotlinx.coroutines.delay(350); value = withContext(Dispatchers.IO) { runCatching { RiteForge.rank(core, intent) }.getOrDefault(emptyList()) } }
    val methods = chosen.mapNotNull { n -> RiteForge.Method.entries.firstOrNull { it.name == n } }
    val plan by produceState<RiteForge.Plan?>(null, go) { value = null; if (go > 0 && planet.isNotBlank()) value = withContext(Dispatchers.Default) { runCatching { RiteForge.plan(ctx, AstroEngine(), intent, drawing, planet, methods, java.time.ZonedDateTime.now(Settings.current.zone)) }.getOrNull() } }
    RiteStore.changed.intValue; val kept = remember(RiteStore.changed.intValue) { RiteStore.all(ctx) }
    var perform by remember { mutableStateOf<Pair<String, List<String>>?>(null) }   // a rite open in the step-by-step player
    perform?.let { (name, steps) -> RitualPlayer(name, "forge:$name", steps, Gold) { perform = null } }
    androidx.activity.compose.BackHandler(enabled = openRite != null) { openRite = null }
    openRite?.let { i -> kept.getOrNull(i)?.let { r -> var sheet by rememberSaveable { mutableStateOf(false) }
        LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) { item { TopBar(r.title, "Kept on ${r.on}", Gold) { openRite = null } }
            item { Section("The rite", Gold) { SelectionContainer { Text(r.text, color = Ink, fontSize = 16.sp, lineHeight = 24.sp) }; Button({ perform = r.title to RiteSteps.of(r.text) }, Modifier.fillMaxWidth()) { Text("Perform it step by step", fontSize = 16.sp) }; Row { TextButton({ clip.setText(AnnotatedString(r.text)) }) { Text("Copy") }; TextButton({ sheet = !sheet }) { Text(if (sheet) "Hide the design sheet" else "The design sheet") }; TextButton({ RiteStore.remove(ctx, i); openRite = null }) { Text("Remove", color = Warn) } } } }
            if (sheet) item { Section("The design sheet", Gold) { SelectionContainer { Text(r.sheet, color = Soft, fontSize = 14.sp, lineHeight = 20.sp) } } }
            item { Spacer(Modifier.height(24.dp)) } }; return } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), state = rememberKeptListState()) {
        item { TopBar("Rite designer", "One working from all your books, timed to the sky and your chart", Gold, back) }
        item { OutlinedTextField(intent, { intent = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("The aim, in your own words") }, minLines = 2) }
        item { Row(Modifier.padding(horizontal = 12.dp, vertical = 4.dp)) { FilterChip(drawing, { drawing = true }, { Text("Draw toward me") }, Modifier.padding(end = 6.dp)); FilterChip(!drawing, { drawing = false }, { Text("Send away") }) } }
        item { Text("The power", Modifier.padding(start = 16.dp, top = 8.dp), color = Gold, fontSize = 14.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { (ranks.map { it.planet }.ifEmpty { RiteForge.PLANETS }).forEach { p -> val s = ranks.firstOrNull { it.planet == p }?.score ?: 0
                FilterChip(planet == p, { planet = p }, { Text("${GLYPH[p] ?: ""} $p" + if (s > 0) " · $s" else "", fontSize = 13.sp) }, Modifier.padding(end = 6.dp)) } }
            val top = ranks.firstOrNull { it.planet == planet } ?: ranks.firstOrNull()?.takeIf { it.score > 0 }
            Column(Modifier.padding(horizontal = 16.dp)) { if (ranks.none { it.score > 0 } && intent.isNotBlank()) Text("No planet's table uses the words of your aim. Choose the planet yourself; say the aim in other words to see matches.", color = Dim, fontSize = 12.sp)
                else if (top != null && top.hits.isNotEmpty()) { Text("${top.planet}'s own tables, where they touch your words (the number on a chip counts the matches):", color = Dim, fontSize = 12.sp); top.hits.take(3).forEach { Text("• ${it.text}  (${it.source})", color = Soft, fontSize = 13.sp, lineHeight = 18.sp) } } } }
        item { Text("The methods (choose any; they are joined into one rite)", Modifier.padding(start = 16.dp, top = 10.dp), color = Gold, fontSize = 14.sp)
            Column(Modifier.padding(horizontal = 12.dp)) { RiteForge.Method.entries.chunked(3).forEach { row -> Row { row.forEach { m -> FilterChip(m.name in chosen, { chosen = if (m.name in chosen) chosen - m.name else chosen + m.name }, { Text(m.label, fontSize = 13.sp) }, Modifier.padding(end = 6.dp)) } } } } }
        item { Button({ go++ }, Modifier.fillMaxWidth().padding(12.dp), enabled = planet.isNotBlank() && intent.isNotBlank()) { Text(if (plan == null) "Design the working" else "Design it again", fontSize = 17.sp) }
            if (planet.isBlank() || intent.isBlank()) Text("Write the aim and choose a planet first.", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp) }
        val p = plan
        if (go > 0 && p == null && planet.isNotBlank()) item { Text("Gathering the books and searching three weeks of sky…", Modifier.padding(16.dp), color = Dim) }
        if (p != null) {
            item { Column(Modifier.padding(horizontal = 12.dp)) {
                Button({ AskDesk.open.value = AskAbout("${p.planet}: ${p.intent.take(60)}", RiteForge.sheet(p), "Compose this working in full from the design sheet and my books: ${p.methods.joinToString(", ") { it.label.lowercase() }}, for this aim: ${p.intent.trim()}",
                    system = RiteForge.SYSTEM, form = RiteForge.FORM, longest = 9000, search = p.intent + " " + p.planet + " " + p.methods.joinToString(" ") { it.label }, keepAs = "${p.planet}: ${p.intent.trim().take(50)}") }, Modifier.fillMaxWidth()) { Text("✦  Compose the rite in full with Claude", fontSize = 16.sp) }
                p.windows.firstOrNull()?.let { w -> OutlinedButton({ runCatching { ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_INSERT, android.provider.CalendarContract.Events.CONTENT_URI)
                    .putExtra(android.provider.CalendarContract.EXTRA_EVENT_BEGIN_TIME, w.e.hour.start.toInstant().toEpochMilli()).putExtra(android.provider.CalendarContract.EXTRA_EVENT_END_TIME, w.e.hour.end.toInstant().toEpochMilli())
                    .putExtra(android.provider.CalendarContract.Events.TITLE, "Rite of ${p.planet}").putExtra(android.provider.CalendarContract.Events.DESCRIPTION, "Hour of ${p.planet}. The design sheet is in Hyparxis, Rite designer.").addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)) } }, Modifier.fillMaxWidth()) { Text("Put the best hour in my calendar") } }
                OutlinedButton({ perform = "${p.planet}: ${p.intent.trim().take(50)}" to RiteSteps.fromSheet(RiteForge.sheet(p)) }, Modifier.fillMaxWidth()) { Text("Perform it step by step") }
                Row { TextButton({ clip.setText(AnnotatedString(RiteForge.sheet(p))) }) { Text("Copy the sheet") }; TextButton({ RiteStore.add(ctx, "${p.planet}: ${p.intent.trim().take(50)}", RiteForge.sheet(p), RiteForge.sheet(p)); RiteStore.changed.intValue++ }) { Text("Keep the sheet") } }
                Text("The composer is sent this sheet and the passages of your books that bear on it, and must cite them. The sheet alone is already a whole working.", color = Dim, fontSize = 12.sp) } }
            itemsIndexed(p.parts) { _, part -> Section(part.title, Gold) { SelectionContainer { Column { part.lines.forEach { l -> Column(Modifier.padding(vertical = 3.dp)) {
                Text(l.text, color = if (l.warn) Warn else Ink, fontSize = 15.sp, lineHeight = 21.sp); if (l.source.isNotBlank()) Text(l.source, color = Dim, fontSize = 12.sp) else if (l.own) Text("joined by the app", color = Color(0xFF8E86A6), fontSize = 12.sp) } } } } } }
        }
        if (kept.isNotEmpty()) { item { Text("My rites", Modifier.padding(start = 16.dp, top = 14.dp), color = Gold, fontSize = 16.sp, fontFamily = TitleFont) }
            itemsIndexed(kept) { i, r -> Column(Modifier.fillMaxWidth().clickable { openRite = i }.padding(horizontal = 16.dp, vertical = 8.dp)) { Text(r.title, color = Ink, fontSize = 15.sp); Text(r.on, color = Dim, fontSize = 12.sp) } } }
        item { Text("The designer lays out what your books teach and joins it; lines it joins itself are marked. What a working means and does is the teaching of its tradition and your own practice.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/** Squares for any number by the books' own rules, and the angel and jinn of a number. */
@Composable
fun SquareMakerScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val clip = LocalClipboardManager.current; val pats = remember { runCatching { Wafq.patterns(ctx) }.getOrDefault(emptyMap()) }
    var text by rememberSaveable { mutableStateOf("") }; var element by rememberSaveable { mutableStateOf("Fire") }; var order by rememberSaveable { mutableIntStateOf(0) }; var way by rememberSaveable { mutableStateOf("Hebrew") }
    val number = text.trim().toIntOrNull() ?: when (way) { "Hebrew" -> Lang.gematria(text); "Greek" -> Lang.isopsephy(text); "Arabic (abjad)" -> net.magnum.core.Arabic.abjad(text); else -> Lang.englishOrdinal(text) }
    val fits = remember(number, element) { Wafq.fits(pats, number, element) }; val n = order.takeIf { o -> fits.any { it.first == o && it.second == null } } ?: fits.firstOrNull { it.second == null }?.first ?: 0
    val sq = remember(number, element, n) { if (n > 0) Wafq.forSum(pats, number, n, element) else null }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), state = rememberKeptListState()) {
        item { TopBar("Square maker", "A square for any name or number, by the rules of your books", Gold, back) }
        item { OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("A number, or a name in Hebrew, Greek, Arabic or English letters") }, singleLine = true) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 4.dp)) { listOf("Hebrew", "Greek", "Arabic (abjad)", "English A=1").forEach { w -> FilterChip(way == w, { way = w }, { Text(w, fontSize = 13.sp) }, Modifier.padding(end = 6.dp)) } }
            Text(if (text.isBlank()) "Type a number or a name." else if (text.trim().toIntOrNull() != null) "The number $number." else "By $way letter values the name comes to $number." + (if (number == 0) " None of its letters are $way letters." else ""), Modifier.padding(horizontal = 16.dp), color = Soft, fontSize = 14.sp) }
        if (number > 0) {
            item { Text("Element (the book gives each order four forms)", Modifier.padding(start = 16.dp, top = 8.dp), color = Gold, fontSize = 14.sp)
                Row(Modifier.sideways().padding(horizontal = 12.dp)) { Wafq.ELEMENTS.forEach { e -> FilterChip(element == e, { element = e }, { Text(e, fontSize = 13.sp) }, Modifier.padding(end = 6.dp)) } }
                Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { fits.forEach { (o, why) -> FilterChip(n == o, { order = o }, { Text("$o × $o", fontSize = 13.sp) }, Modifier.padding(end = 6.dp), enabled = why == null) } }
                fits.filter { it.second != null }.take(3).forEach { Text("${it.first} × ${it.first}: ${it.second}", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp) } }
            if (sq != null) item { Section("$n × $n in $element, every line $number", Gold) {
                val wide = sq.greatest.toString().length; Column { sq.grid.forEach { r -> Row { r.forEach { v -> Text(v.toString().padStart(wide), Modifier.weight(1f).padding(2.dp), color = Ink, fontSize = if (n > 7) 12.sp else if (n > 5) 15.sp else 19.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace) } } } }
                Text(sq.note + " Least cell ${sq.least}, greatest ${sq.greatest}. All ${2 * n + 2} lines were added up and agree.", color = Soft, fontSize = 13.sp, lineHeight = 18.sp)
                Text("Occult Encyclopedia of Magic Squares, pp. 10-11, 14, 19-20, 41: the book's own $element pattern of this order, each cell raised alike and the $n largest by the remainder.", color = Dim, fontSize = 12.sp)
                TextButton({ clip.setText(AnnotatedString(sq.grid.joinToString("\n") { it.joinToString("\t") })) }) { Text("Copy the square") }
                Text("Print at true size (the side of the square, on an A4 page):", color = Gold, fontSize = 13.sp)
                Row(Modifier.horizontalScroll(rememberScrollState())) { listOf(40, 60, 90, 120, 160).forEach { mm -> TextButton({ runCatching { net.magnum.ui.FigureTools.share(ctx, SquarePrint.pdf(ctx, sq, mm, "$n × $n in $element, every line $number. Occult Encyclopedia of Magic Squares, pp. 10-11, 14, 19-20, 41."), "application/pdf", "Square of $number") } }) { Text("$mm mm") } } } } }
            else item { Text("No order from 3 to 10 can carry $number in $element.", Modifier.padding(16.dp), color = Warn) }
            item { Section("Other rules for the same number", Gold) {
                Text("First number by Manbaʿ Uṣūl al-Ḥikma (pp. 56-58, 64), rising by one:", color = Gold, fontSize = 13.sp)
                Text((3..9).joinToString("   ") { o -> "$o×$o: " + (Wafq.first(number, o)?.toString() ?: "not whole") }, color = Ink, fontSize = 14.sp, lineHeight = 20.sp); Text("\"Only whole results are allowed.\" Where the first number is whole, the square above begins with it.", color = Dim, fontSize = 12.sp)
                Wafq.shams(pats, number)?.let { s -> Spacer(Modifier.height(8.dp)); Text("Four-square by Shams al-Maʿārif (p. 725): ${s.note}", color = Gold, fontSize = 13.sp); s.grid.forEach { r -> Text(r.joinToString("   ") { it.toString().padStart(4) }, color = Ink, fontSize = 15.sp, fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace) } }
                Wafq.keySquare(number)?.let { k -> Spacer(Modifier.height(8.dp)); Text("Verse square by the key (Red Magick, pp. 96, 100-101): ($number - 30) / 4 gives the key ${k.key}" + (if (k.remainder == 0) ", nothing left over." else ", ${k.remainder} left over."), color = Gold, fontSize = 13.sp)
                    listOf("Upper left quarter" to 0, "Upper right quarter" to 1, "Lower left quarter" to 2, "Lower right quarter" to 3).forEach { (nm, i) -> val q = k.quarters[i]; Text(nm, Modifier.padding(top = 4.dp), color = Soft, fontSize = 13.sp)
                        Text("top ${q[0]} · left ${q[1]} · right ${q[2]} · bottom ${q[3]}", color = Ink, fontSize = 15.sp) }
                    Text(if (k.remainder == 0) "The book draws the square as four quarters, each cut by its diagonals into four triangles with one number in each. Each quarter adds up to ${k.quarterSum}, your number. Its own worked case, 14,294 with key 3,566, comes out cell for cell as printed on p. 100."
                        else "Each quarter adds up to ${k.quarterSum}, which is ${k.remainder} short of $number. The book names a remainder in its own case (16,787: key 4,189, 1 left over, p. 96) and does not say where to add it, so it is not placed here. The Shams al-Maʿārif four-square above does place it.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } } }
            item { Section("The angel and the jinn of $number", Gold) { Wafq.names(number).forEach { nm -> Text("${nm.kind}: ${nm.hebrew}", color = Ink, fontSize = 20.sp); Text("${nm.latin}  ·  ${nm.residual} and the ending" + (if (nm.added360) " (360 was added first, as the rule says when nothing would be left)" else ""), color = Soft, fontSize = 13.sp) }
                Text("Made by the rule of the Occult Encyclopedia of Magic Squares, pp. 29-31: take away the ending's value, spell the rest in letters, add the ending (AL for an angel, Takesh for a jinn). These are names the rule makes, not names found in an old book; the book says to supply the vowels freely. Check a name against a source before it is engraved.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}


/** A square on an A4 page at its true size: the grid ruled, the numbers centred, a line under it saying what it is. Opened or printed from any PDF app. */
object SquarePrint {
    fun pdf(ctx: android.content.Context, sq: Wafq.Square, sideMm: Int, caption: String): java.io.File { val doc = android.graphics.pdf.PdfDocument(); val page = doc.startPage(android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create()); draw(page.canvas, sq, sideMm, caption)
        doc.finishPage(page); val f = java.io.File(java.io.File(ctx.cacheDir, "figure_exports").apply { mkdirs() }, "square_${sq.sum}_${sq.n}_$sideMm.pdf"); f.outputStream().use { doc.writeTo(it) }; doc.close(); return f }
    /** The page itself, in points (1/72 inch) on A4, so the same drawing serves the PDF and any other canvas. */
    fun draw(c: android.graphics.Canvas, sq: Wafq.Square, sideMm: Int, caption: String) { val pt = 72f / 25.4f
        val side = sideMm * pt; val x0 = (595 - side) / 2; val y0 = 120f; val n = sq.n; val cell = side / n
        val line = android.graphics.Paint().apply { style = android.graphics.Paint.Style.STROKE; strokeWidth = 0.9f; color = android.graphics.Color.BLACK; isAntiAlias = true }
        for (i in 0..n) { c.drawLine(x0 + i * cell, y0, x0 + i * cell, y0 + side, line); c.drawLine(x0, y0 + i * cell, x0 + side, y0 + i * cell, line) }
        c.drawRect(x0 - 2, y0 - 2, x0 + side + 2, y0 + side + 2, line)
        val digits = sq.greatest.toString().length; val text = android.graphics.Paint().apply { color = android.graphics.Color.BLACK; isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER; textSize = minOf(cell * 0.5f, cell * 1.5f / digits); typeface = android.graphics.Typeface.SERIF }
        for (r in 0 until n) for (k in 0 until n) c.drawText(sq.grid[r][k].toString(), x0 + (k + 0.5f) * cell, y0 + (r + 0.5f) * cell + text.textSize * 0.35f, text)
        val cap = android.graphics.Paint().apply { color = android.graphics.Color.DKGRAY; isAntiAlias = true; textSize = 9f; textAlign = android.graphics.Paint.Align.CENTER }
        c.drawText(caption, 297.5f, y0 + side + 24, cap); c.drawText("Side $sideMm mm. Print at 100 per cent (no fit to page) and check with a ruler.", 297.5f, y0 + side + 38, cap)
    }
}
