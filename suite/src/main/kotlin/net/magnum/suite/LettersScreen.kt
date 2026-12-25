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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Celtic
import net.magnum.ui.*

/** Draws one Ogham letter on an upright stem that is read from the foot upwards; [y] is its lowest stroke. Returns the height it took. */
private fun DrawScope.fid(m: Celtic.Mark, x: Float, y: Float, u: Float, c: Color): Float { val w = u * .16f; val L = u * 1.5f
    fun ln(a: Offset, b: Offset) = drawLine(c, a, b, w, StrokeCap.Round)
    if (m.group in 1..4) { for (i in 0 until m.n) { val yy = y - i * u * .55f; when (m.group) { 1 -> ln(Offset(x, yy), Offset(x + L, yy)); 2 -> ln(Offset(x - L, yy), Offset(x, yy)); 3 -> ln(Offset(x - L, yy - u * .35f), Offset(x + L, yy + u * .35f)); else -> ln(Offset(x - L * .75f, yy), Offset(x + L * .75f, yy)) } }; return (m.n - 1) * u * .55f }
    val t = u * 1.6f; val mid = y - t / 2
    if (m.group == 6) { ln(Offset(x + u * .6f, y), Offset(x + u * .6f, y - t)); return t }
    when (m.n) { 1 -> { ln(Offset(x - t / 2, y), Offset(x + t / 2, y - t)); ln(Offset(x - t / 2, y - t), Offset(x + t / 2, y)) }
        2 -> { val p = Path().apply { moveTo(x, y); lineTo(x + t / 2, mid); lineTo(x, y - t); lineTo(x - t / 2, mid); close() }; drawPath(p, c, style = Stroke(w)) }
        3 -> { ln(Offset(x, y), Offset(x + u, y)); ln(Offset(x + u, y), Offset(x + u, y - t)); ln(Offset(x + u, y - t), Offset(x + u * .5f, y - t)); ln(Offset(x + u * .5f, y - t), Offset(x + u * .5f, y - t * .45f)) }
        4 -> { for (k in 0..1) { ln(Offset(x + k * u * .45f, y), Offset(x + t * .75f + k * u * .45f, y - t)); ln(Offset(x + k * u * .45f, y - t), Offset(x + t * .75f + k * u * .45f, y)) } }
        else -> { for (k in 0..3) { ln(Offset(x - t, y - k * t / 3), Offset(x, y - k * t / 3)); ln(Offset(x - t + (k + .5f) * t / 4.2f, y + u * .2f), Offset(x - t + (k + .5f) * t / 4.2f, y - t - u * .2f)) } } }
    return t }

@Composable
fun OghamStem(marks: List<Celtic.Mark?>, modifier: Modifier, colour: Color = Gold) { Canvas(modifier) { val need = marks.sumOf { m -> if (m == null) 2.2 else (if (m.group in 1..4) (m.n - 1) * .55 else 1.6) + 1.3 }.toFloat() + 2.5f; val u = minOf(size.height / need, size.width / 4.4f); val x = size.width / 2
    val top = (size.height - need * u) / 2; var y = size.height - top - 1.6f * u; drawLine(colour, Offset(x, size.height - top), Offset(x, top), u * .2f, StrokeCap.Round); drawLine(colour, Offset(x, size.height - top - u * .6f), Offset(x - u * .7f, size.height - top), u * .16f, StrokeCap.Round); drawLine(colour, Offset(x, size.height - top - u * .6f), Offset(x + u * .7f, size.height - top), u * .16f, StrokeCap.Round)
    marks.forEach { m -> if (m == null) y -= 2.2f * u else y -= fid(m, x, y, u, colour) + 1.3f * u } } }

@Composable
fun StaveGlyph(s: Celtic.Stave, modifier: Modifier, colour: Color = Gold) { Canvas(modifier) { val k = minOf(size.width / 105f, size.height / 112f); val wide = s.shape.flatten().maxOf { it.first }; val ox = (size.width - wide * k) / 2; val oy = (size.height - 100 * k) / 2
    s.shape.forEach { l -> l.zipWithNext().forEach { (a, b) -> drawLine(colour, Offset(ox + a.first * k, oy + a.second * k), Offset(ox + b.first * k, oy + b.second * k), 10f * k, StrokeCap.Square) } } } }

/** Letters of the Celts: write and hide a word in Ogham, the twenty-five trees, the Coelbren staves cast and read by their place, and a Welsh name's number and sigil. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CelticScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { Celtic.load(ctx) }; val scope = rememberCoroutineScope(); var tab by rememberSaveable { mutableIntStateOf(0) }; var word by rememberSaveable { mutableStateOf("") }; var cipher by rememberSaveable { mutableIntStateOf(0) }; var open by rememberSaveable { mutableIntStateOf(-1) }
    var q by rememberSaveable { mutableStateOf("") }; var cast by rememberSaveable { mutableStateOf(listOf<Int>()) }; var way by rememberSaveable { mutableIntStateOf(1) }; var welsh by rememberSaveable { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Letters of the Celts", "The tree letters of Ireland and the staves of the bards", Gold, back) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("Write in Ogham", "The 25 trees", "Cast the staves", "The 24 staves", "A Welsh name").forEachIndexed { i, t -> FilterChip(tab == i, { tab = i; open = -1 }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
        when (tab) {
            0 -> { val c = Celtic.Cipher.entries[cipher]; val m = Celtic.write(word.take(24), c)
                item { OutlinedTextField(word, { word = it }, Modifier.fillMaxWidth().padding(16.dp, 6.dp), label = { Text("A name or a word") }, singleLine = true) }
                item { FlowRow(Modifier.padding(horizontal = 12.dp)) { Celtic.Cipher.entries.forEachIndexed { i, x -> FilterChip(cipher == i, { cipher = i }, { Text(x.label) }, Modifier.padding(end = 6.dp)) } }; Text(c.how.replaceFirstChar { it.uppercase() } + ".", Modifier.padding(16.dp, 4.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
                if (m.isNotEmpty()) { item { Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) { OghamStem(m, Modifier.width(190.dp).height((130 + m.sumOf { (it?.n ?: 2) * 9 + 26 }).coerceAtMost(1100).dp).padding(8.dp)); Text("Read it from the foot upwards: " + m.joinToString(" ") { it?.letter ?: "·" }, Modifier.padding(horizontal = 16.dp), color = Ink, fontSize = 15.sp, lineHeight = 21.sp)
                    OutlinedButton({ kotlin.concurrent.thread { runCatching { FigureTools.share(ctx, FigureTools.outFile(ctx, "ogham.png").also { f -> f.outputStream().use { o -> oghamBitmap(m).compress(android.graphics.Bitmap.CompressFormat.PNG, 100, o) } }, "image/png", "Ogham") } } }, Modifier.padding(8.dp)) { Text("Share as a picture") } } } }
                item { Text("Ogham has no J, K, V, W, X, Y or Z. The app writes them as I, C, F, U, CS, I and St; that choice is the app's. P uses the late sign the book prints.", Modifier.padding(16.dp, 8.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            1 -> { item { Text("Pennick's meanings. That every letter is a tree is a later reading of Ogham, as he says himself; only some of the names are certainly trees.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
                items(d.ogham.size) { i -> val f = d.ogham[i]; Row(Modifier.fillMaxWidth().clickable { open = if (open == i) -1 else i }.padding(16.dp, 6.dp)) { OghamStem(listOf(Celtic.mark(f.key)), Modifier.size(58.dp, 74.dp)); Column(Modifier.padding(start = 12.dp).weight(1f)) { Text("${f.name}  ·  ${f.sound}", color = if (open == i) Gold else Ink, fontSize = 17.sp, lineHeight = 23.sp); Text(f.tree.replaceFirstChar { it.uppercase() }, color = Soft, fontSize = 14.sp, lineHeight = 19.sp); Text(f.meaning.replaceFirstChar { it.uppercase() } + ".", color = Ink, fontSize = 15.sp, lineHeight = 21.sp)
                    if (open == i) { listOf("Colour" to listOf(f.colourWord, f.colour).filter { it.isNotBlank() }.joinToString(", "), "Bird" to f.bird, "Lore" to f.story, "Season" to f.season).filter { it.second.isNotBlank() }.forEach { (k, v) -> Text("$k: $v", Modifier.padding(top = 4.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }; Text("Pennick, pdf ${f.page}", color = Dim, fontSize = 12.sp) } } } } }
            2 -> { item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 6.dp), label = { Text("What you most want to know") }, minLines = 2) }
                item { FlowRow(Modifier.padding(horizontal = 12.dp)) { COEL_WAYS.forEachIndexed { i, w -> FilterChip(way == i, { way = i; cast = emptyList() }, { Text(w.name) }, Modifier.padding(end = 6.dp)) } }; Text(COEL_WAYS[way].about, Modifier.padding(16.dp, 4.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp)
                    Button({ val r = java.security.SecureRandom(); val bag = (0 until 24).toMutableList(); cast = List(COEL_WAYS[way].places.size) { bag.removeAt(r.nextInt(bag.size)) } }, Modifier.padding(16.dp, 4.dp)) { Text(if (cast.isEmpty()) "Draw the staves" else "Draw again") } }
                if (cast.size == COEL_WAYS[way].places.size) { item { Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(12.dp), horizontalArrangement = Arrangement.Center) { cast.forEach { StaveGlyph(d.coelbren[it], Modifier.size(64.dp, 92.dp)) } } }
                    items(cast.size) { i -> val s = d.coelbren[cast[i]]; val (n, a) = COEL_WAYS[way].places[i]; Section("$n: ${s.key}", Gold) { Text(a, color = Soft, fontSize = 14.sp, lineHeight = 20.sp); Text(s.meaning.replaceFirstChar { it.uppercase() } + ".", Modifier.padding(top = 4.dp), color = Gold, fontSize = 15.sp, lineHeight = 21.sp); Text(s.reading, Modifier.padding(top = 4.dp), color = Ink, fontSize = 16.sp, lineHeight = 24.sp); Text("Greer, pdf ${s.page}" + if (s.old) "" else ". One of the eight letters whose meaning Greer supplied himself", color = Dim, fontSize = 12.sp) } }
                    item { Column(Modifier.padding(16.dp)) { Text("In your own place read a stave as advice; in another's as what they will do; for the whole matter as its weather (pdf 48-63). A plain no is not to be argued into a yes (pdf 65-66). Staves have no reversed sense: turned over, one letter becomes another (pdf 70).", color = Soft, fontSize = 14.sp, lineHeight = 20.sp)
                        var kept by remember(cast) { mutableStateOf(false) }; Button({ net.magnum.core.UserDb(ctx).add(net.magnum.core.LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Coelbren", COEL_WAYS[way].name, q, "", cast.mapIndexed { i, x -> "${COEL_WAYS[way].places[i].first}: ${d.coelbren[x].key}, ${d.coelbren[x].meaning}" }.joinToString("\n"), "")); kept = true }, Modifier.padding(top = 8.dp), enabled = !kept) { Text(if (kept) "Kept in your journal" else "Keep this reading") } } } } }
            3 -> { item { Text("The alphabet Iolo Morganwg made known about 1800 as the ancient letters of the bards. Scholars hold that he devised it. The sound meanings of sixteen letters are from Williams ab Ithel, 1856; Greer supplied the other eight.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
                items(d.coelbren.size) { i -> val s = d.coelbren[i]; Row(Modifier.fillMaxWidth().clickable { open = if (open == i) -1 else i }.padding(16.dp, 6.dp)) { StaveGlyph(s, Modifier.size(46.dp, 62.dp)); Column(Modifier.padding(start = 14.dp).weight(1f)) { Text("${s.key}  ·  ${s.value}", color = if (open == i) Gold else Ink, fontSize = 17.sp); Text(s.meaning.replaceFirstChar { it.uppercase() } + ".", color = Ink, fontSize = 15.sp, lineHeight = 21.sp); if (open == i) { Text(s.reading, Modifier.padding(top = 4.dp), color = Soft, fontSize = 15.sp, lineHeight = 22.sp); Text("Sound: ${s.sound}. Welsh word: ${s.word}. Colour: ${s.colour}. Pdf ${s.page}" + if (s.old) "" else ". Meaning by Greer", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } } } } }
            else -> { val st = Celtic.staves(welsh); val v = if (st.isEmpty()) 0 else Celtic.value(d, welsh)
                item { OutlinedTextField(welsh, { welsh = it }, Modifier.fillMaxWidth().padding(16.dp, 6.dp), label = { Text("A Welsh name or word: Pryderi, Awen, Ceridwen") }, singleLine = true) }
                if (st.isNotEmpty()) { item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(12.dp)) { st.forEach { k -> d.coelbren.first { it.key == k }.let { s -> Column(horizontalAlignment = Alignment.CenterHorizontally) { StaveGlyph(s, Modifier.size(50.dp, 70.dp)); Text("${s.value}", color = Soft, fontSize = 13.sp) } } } } }
                    item { Section("Its number is $v", Gold) { val same = d.words.filter { it.value == v && !it.welsh.equals(welsh.trim(), true) }; Text(if (same.isEmpty()) "No word in Greer's list has the same number." else "Words with the same number: " + same.joinToString(", ") { it.welsh + if (it.gloss.isNotBlank()) " (${it.gloss.trim('(', ')')})" else "" } + ".", color = Ink, fontSize = 16.sp, lineHeight = 23.sp); Text("Counted from the letters. In the book's own list 24 of 160 printed sums do not match its letter values, so the app uses the letters.", Modifier.padding(top = 4.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
                    item { Section("Its sigil on the square of staves", Gold) { val p = Celtic.sigil(d, welsh); Canvas(Modifier.fillMaxWidth().aspectRatio(1f).padding(8.dp)) { val g = size.width / 5; val at = { q: Pair<Int, Int> -> Offset(q.first * g + g / 2, q.second * g + g / 2) }; for (r in 0..4) for (c in 0..4) drawCircle(Color(0x44D9B45B), g * .06f, at(c to r)); p.zipWithNext().forEach { (a, b) -> if (a != b) drawLine(Gold, at(a), at(b), g * .05f, StrokeCap.Round) }; p.firstOrNull()?.let { drawCircle(Gold, g * .11f, at(it), style = Stroke(g * .04f)) }; p.lastOrNull()?.let { drawCircle(Gold, g * .07f, at(it)) } }
                        Text("Begins at the ring, ends at the dot. Greer pdf 120-122.", color = Dim, fontSize = 12.sp) } } } }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

class CoelWay(val name: String, val about: String, val places: List<Pair<String, String>>)
val COEL_WAYS = listOf(CoelWay("One stave", "A plain hint (pdf 73).", listOf("The answer" to "What is going on, or what you need to understand")),
    CoelWay("Three rays of light", "The three rays of the Awen: knowledge, power, peace (pdf 74-77).", listOf("Knowledge" to "The situation and what you need to know", "Power" to "Your best way of dealing with it", "Peace" to "What comes of following it")),
    CoelWay("Cauldron of Annwn", "The whole course of a matter (pdf 77-80).", listOf("Beginning" to "How the thing began", "Shaping" to "What shaped it before it reached you", "You" to "How it touches you", "Growing" to "How it will unfold", "End" to "Where it comes to rest")),
    CoelWay("Gwydion and the pigs", "What a choice would bring (pdf 80-83).", listOf("The choice" to "The decision or the event", "Good, soon" to "What helps, near", "Good, later" to "What helps, further on", "Hard, soon" to "What is unwelcome, near", "Hard, later" to "What is unwelcome, further on", "The sum" to "What it all comes to")))

private fun oghamBitmap(m: List<Celtic.Mark?>): android.graphics.Bitmap { val units = m.sumOf { x -> if (x == null) 2.2 else (if (x.group in 1..4) (x.n - 1) * .55 else 1.6) + 1.3 } + 2.5; val h = (units * 46).toInt().coerceIn(400, 5000); val b = android.graphics.Bitmap.createBitmap(420, h, android.graphics.Bitmap.Config.ARGB_8888); b.eraseColor(android.graphics.Color.WHITE)
    androidx.compose.ui.graphics.drawscope.CanvasDrawScope().draw(androidx.compose.ui.unit.Density(1f), androidx.compose.ui.unit.LayoutDirection.Ltr, androidx.compose.ui.graphics.Canvas(android.graphics.Canvas(b)), androidx.compose.ui.geometry.Size(420f, h.toFloat())) { val u = h / units.toFloat(); val x = 210f; var y = h - 1.6f * u; drawLine(Color.Black, Offset(x, h.toFloat()), Offset(x, 0f), u * .2f); m.forEach { k -> if (k == null) y -= 2.2f * u else y -= fid(k, x, y, u, Color.Black) + 1.3f * u } }; return b }
