package net.magnum.suite

import net.magnum.ui.FilterChip
import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.Testimonial
import net.magnum.ui.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private val TS_TABS = listOf("This hour", "How it is said", "The 65 spirits", "Letter wheel")
private val TS_WHEN = DateTimeFormatter.ofPattern("EEE d MMM yyyy, h:mm a", java.util.Locale.ENGLISH)

@Composable
fun TestimonialScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val book by produceState<Result<Testimonial.Book>?>(null) { value = withContext(Dispatchers.IO) { runCatching { Testimonial.parse(ctx.assets.open("testimonial.json").bufferedReader().use { it.readText() }) } } }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("Names of this hour", "Ganell, Summa Sacre Magice, 1346: what everything is called at this moment", Gold, back)
        val b = book?.getOrNull()
        if (b == null) { BtEmpty(if (book == null) "Opening…" else "The tables of the Summa are not in this build."); return@Column }
        ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = Color.Transparent) { TS_TABS.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } }
        when (tab) { 0 -> TsNow(b); 1 -> TsHow(b); 2 -> TsSpirits(b); else -> TsWheel(b) }
    }
}

@Composable
private fun TsNow(b: Testimonial.Book) {
    var at by remember { mutableStateOf(ZonedDateTime.now()) }
    var bySun by rememberSaveable { mutableStateOf(false) }
    val r by produceState<Result<Pair<Testimonial.Moment, List<Testimonial.Line>>>?>(null, at, bySun) { value = withContext(Dispatchers.Default) { runCatching { val m = Testimonial.moment(AstroEngine(), at, bySun); m to Testimonial.names(b, m) } } }
    LazyColumn(state = rememberKeptListState()) {
        item { Section("The moment") {
            Text(at.format(TS_WHEN), color = Gold, fontSize = 17.sp)
            r?.getOrNull()?.first?.let { m -> Text("${m.season.label} names · hour ${m.hour} of the ${if (m.isDay) "day" else "night"} · day ${m.lunarDay} of the Moon · mansion ${m.mansion}", color = Soft, fontSize = 14.sp) }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton({ at = at.minusHours(1) }) { Text("Hour −") }; OutlinedButton({ at = at.plusHours(1) }) { Text("Hour +") } }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton({ at = at.minusDays(1) }) { Text("Day −") }; OutlinedButton({ at = at.plusDays(1) }) { Text("Day +") }; TextButton({ at = ZonedDateTime.now() }) { Text("Now") } }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(!bySun, { bySun = false }, { Text("Seasons as printed") }); FilterChip(bySun, { bySun = true }, { Text("Seasons by the Sun") }) }
            Text(if (bySun) "Seasons change when the Sun enters Aries, Cancer, Libra and Capricorn. This is the app's suggestion; the book uses fixed dates." else "Seasons change on the 24th of March, June, September and December, as the book says (p. 64).", color = Dim, fontSize = 13.sp)
        } }
        val lines = r?.getOrNull()?.second
        if (lines == null) item { BtEmpty(if (r == null) "Reading the sky…" else "The hours cannot be worked out for this place and date.") }
        else lines.groupBy { it.group }.forEach { (g, l) -> item(key = g) { Section(g) { SelectionContainer { Column(Modifier.fillMaxWidth()) {
            l.forEach { x -> Column(Modifier.padding(vertical = 4.dp)) { Text(x.name, color = Gold, fontSize = 18.sp); Text("${x.what} · p. ${x.page}", color = Soft, fontSize = 13.sp) } } } } } } }
        item { Text("The unequal hours run from sunrise and sunset at your place. A night keeps the name of the day before it. Planets and mansions are taken in the tropical zodiac, and the Moon's days are counted from the exact New Moon: the book does not say how it reckons them. Spellings are the book's own; it often spells the same name in more than one way.", Modifier.padding(16.dp), color = Dim, fontSize = 13.sp) }
    }
}

@Composable
private fun TsHow(b: Testimonial.Book) = LazyColumn(state = rememberKeptListState()) {
    item { Section("Why the names change") { b.theory.groupBy { it[0] }.forEach { (h, ts) -> Text(h, color = Gold, fontSize = 15.sp); ts.forEach { t -> Text("${t[1]} (p. ${t[2]})", Modifier.padding(bottom = 10.dp), color = Ink, fontSize = 15.sp) } } } }
    items(b.rites) { t -> Section(t.name) {
        Text(t.purpose + " (p. ${t.page})", color = Soft, fontSize = 14.sp)
        if (t.why.isNotBlank() && t.why != "not stated") Text("Why: " + t.why, Modifier.padding(top = 6.dp), color = Soft, fontSize = 14.sp)
        t.steps.forEachIndexed { i, s -> Row(Modifier.padding(vertical = 4.dp)) { Text("${i + 1}", Modifier.width(28.dp), color = Gold, fontSize = 15.sp); Text(s, color = Ink, fontSize = 15.sp) } } } }
    item { Text("The prayer speaks to God, the conjuration to the spirit; both use the same names. The conjuration threatens and compels, so it stays here for study beside the prayer. Steps are restated, not quoted.\n\n${b.source}", Modifier.padding(16.dp), color = Dim, fontSize = 13.sp) }
}

@Composable
private fun TsSpirits(b: Testimonial.Book) {
    var q by rememberSaveable { mutableStateOf("") }; var find by rememberSaveable { mutableStateOf("") }
    val quarters = remember(b) { b.spirits.map { it.quarter }.distinct() }
    val shown = remember(q, find) { b.spirits.filter { s -> (q.isEmpty() || s.quarter == q) && (find.isBlank() || listOf(s.name, s.office, s.appearance, s.order).any { it.contains(find.trim(), true) }) } }
    LazyColumn(state = rememberKeptListState()) {
        item { OutlinedTextField(find, { find = it }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), label = { Text("Name, office or appearance") }, singleLine = true)
            LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) { item { FilterChip(q.isEmpty(), { q = "" }, { Text("All") }, Modifier.padding(3.dp)) }; items(quarters) { x -> FilterChip(q == x, { q = x }, { Text(x.replaceFirstChar { it.uppercase() }) }, Modifier.padding(3.dp)) } }
            Text("${shown.size} of ${b.spirits.size}", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 13.sp) }
        items(shown) { s -> Folio(s.name, Gold, key = "ts_" + s.name, summary = s.quarter.replaceFirstChar { it.uppercase() } + " · " + s.appearance) {
            KV("Quarter", s.quarter); KV("Appears as", s.appearance); KV("Office", s.office); KV("Legions", s.legions); KV("Former order", s.order); KV("Page", s.page) } }
        item { Text("The book spells several of these spirits differently in its two lists. What it says about a spirit's powers is the tradition's claim.", Modifier.padding(16.dp), color = Dim, fontSize = 13.sp) }
    }
}

@Composable
private fun TsWheel(b: Testimonial.Book) {
    var letter by rememberSaveable { mutableStateOf("י") }; var n by rememberSaveable { mutableIntStateOf(3) }
    val rings = remember(letter, n) { Testimonial.revolutions(b, letter[0], n) }
    LazyColumn(state = rememberKeptListState()) {
        item { LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) { items(b.letters.keys.toList()) { c -> FilterChip(letter == c.toString(), { letter = c.toString() }, { Text(c.toString(), fontSize = 20.sp) }, Modifier.padding(3.dp)) } }
            Row(Modifier.sideways().padding(horizontal = 12.dp)) { (1..4).forEach { k -> FilterChip(n == k, { n = k }, { Text(if (k == 1) "1 ring" else "$k rings") }, Modifier.padding(3.dp)) } } }
        item { val ink = Gold; val soft = Soft
            Canvas(Modifier.fillMaxWidth().padding(10.dp).aspectRatio(1f)) {
                val c = center; val R = size.minDimension / 2 - 4f; val step = R / (rings.size + 1f)
                fun put(ch: String, x: Float, y: Float, px: Float, deg: Float, col: Int) = drawContext.canvas.nativeCanvas.apply { save(); rotate(deg, x, y)
                    val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER; textSize = px; color = col; typeface = android.graphics.Typeface.SERIF }; drawText(ch, x, y - (p.ascent() + p.descent()) / 2, p); restore() }
                put(letter, c.x, c.y, step * .95f, 0f, ink.toArgb())
                rings.forEachIndexed { i, s -> val r0 = step * (i + 1f); val r = r0 + step / 2; drawCircle(ink, r0, c, style = Stroke(1.5f))
                    val px = minOf(step * .62f, (2 * Math.PI * r / s.length * .95).toFloat())
                    s.forEachIndexed { k, ch -> val a = -k * 360.0 / s.length; val t = Math.toRadians(a - 90)      // right to left, as Hebrew is written
                        put(ch.toString(), c.x + (r * Math.cos(t)).toFloat(), c.y + (r * Math.sin(t)).toFloat(), px, a.toFloat(), (if (i % 2 == 0) soft else ink).toArgb()) } }
                drawCircle(ink, R, c, style = Stroke(3f)); drawCircle(ink, 2f, Offset(c.x, c.y - R + 6f))
            } }
        item { Section("The revolutions of a letter") {
            Text("Each ring replaces every letter of the ring inside it by that letter's own spelled name (pp. 225-232). Letters in the rings: ${rings.joinToString(", ") { it.length.toString() }}.", color = Ink, fontSize = 15.sp)
            rings.take(3).forEachIndexed { i, s -> Text("${i + 1}. $s", Modifier.fillMaxWidth().padding(top = 6.dp), color = Soft, fontSize = 17.sp) }
            Text("Read each ring to the left from the top. The book prints three rings for yod, five for he and three for vav, and rules the elements by them: yod fire, the first he air, vav earth, the second he water.", Modifier.padding(top = 8.dp), color = Dim, fontSize = 13.sp) } }
    }
}
