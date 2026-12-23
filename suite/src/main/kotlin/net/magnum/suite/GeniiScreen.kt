package net.magnum.suite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.Genii
import net.magnum.core.Natal
import net.magnum.core.Place
import net.magnum.core.Shem
import net.magnum.ui.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private val GN_TABS = listOf("Now", "Birth", "Wheel", "List", "About")
private val GN_SIGNS = listOf("♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑", "♒", "♓")
private val GN_HM = DateTimeFormatter.ofPattern("EEE d MMM, h:mm a")

/** What the app computes for one moment: the three genii by the record's rules. Null parts could not be computed. */
private data class GnMoment(val at: ZonedDateTime, val sunLon: Double?, val byDegree: Int?, val byDate: Genii.DateHit, val minute: Int, val bySlot: Int, val bySlotPrinted: Int)

private fun gnMoment(book: Genii.Book, at: ZonedDateTime, eng: AstroEngine): GnMoment {
    val lon = runCatching { eng.longitude("Sun", eng.time(at)) }.getOrNull()
    val m = at.hour * 60 + at.minute
    return GnMoment(at, lon, lon?.let { Genii.byLongitude(it) }, Genii.byDate(book.genii, at.monthValue, at.dayOfMonth), m, Genii.bySlot(m), Genii.bySlotPrinted(m))
}

@Composable
fun GeniiScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val book by produceState<Genii.Book?>(null) { value = withContext(Dispatchers.IO) { Genii.load(ctx) } }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var open by rememberSaveable { mutableIntStateOf(0) }
    androidx.activity.compose.BackHandler(enabled = open != 0) { open = 0 }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("Genii", "Janos, The 72 Genii of the Tetragrammaton: the genius of the moment, your three, the wheel", Gold) { if (open != 0) open = 0 else back() }
        val b = book
        when {
            b == null -> BtEmpty("Opening… (if this stays, genii.json is not in this build: tools/gen_genii.py makes it from the mined record)")
            open != 0 -> GnDetail(b, open) { open = it }
            else -> {
                ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = Color.Transparent) { GN_TABS.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } }
                when (tab) {
                    0 -> GnNowTab(b) { open = it }
                    1 -> GnBirthTab(b) { open = it }
                    2 -> GnWheelTab(b) { open = it }
                    3 -> GnListTab(b) { open = it }
                    else -> GnAboutTab(b)
                }
            }
        }
    }
}

@Composable
private fun GnNowTab(b: Genii.Book, open: (Int) -> Unit) {
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(30_000); now = ZonedDateTime.now() } }
    val mo by produceState<GnMoment?>(null, now.hour, now.minute) { value = withContext(Dispatchers.Default) { gnMoment(b, now, AstroEngine()) } }
    LazyColumn(Modifier.fillMaxSize()) {
        item { Text("Genius of the moment · ${now.format(GN_HM)}", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 13.sp) }
        val m = mo
        if (m == null) { item { BtEmpty("Computing the Sun's place…") }; return@LazyColumn }
        item { GnThree(b, m, open, "now") }
        m.sunLon?.let { lon -> item { Section("Another count of the same 5° (not this book's)") {
            Text("The Golden Dawn count of the Shem ha-Mephorash quinances from 0° Leo, your chosen count for the Shem angels, puts the Sun in quinance ${Shem.gd(lon)}. " +
                "Janos counts from 0° Aries (genius ${Genii.byLongitude(lon)}). Two rules from two traditions; neither is corrected to the other.", color = Soft, fontSize = 13.sp) } } }
        item { GnMethod(b) }
    }
}

/** The three genii for a moment: by the Sun's degree, by the printed date span, by the 20-minute slot. */
@Composable
private fun GnThree(b: Genii.Book, m: GnMoment, open: (Int) -> Unit, label: String) {
    Column {
        val deg = m.byDegree
        if (deg == null) BtEmpty("The Sun's longitude could not be computed, so the genius by degree is not shown.")
        else b.byNumber(deg)?.let { g -> GnCard(g, "By the Sun's degree ($label: ${net.magnum.core.Natal.format(m.sunLon!!)}; rule n = floor(L/5)+1 from 0° Aries, tropical)", open) }
        m.byDate.numbers.forEach { n -> b.byNumber(n)?.let { g -> GnCard(g, "By the date (${m.byDate.how})", open) } }
        b.byNumber(m.bySlot)?.let { g -> GnCard(g, "By the 20-minute slot (rule n = floor(t/20)+1, t = %02d:%02d)".format(m.minute / 60, m.minute % 60), open) }
        if (m.bySlotPrinted != m.bySlot) BtNote("This is a boundary minute: the printed slot list (\"00:01 - 00:20\" …) puts it in #${m.bySlotPrinted}, the record's rule in #${m.bySlot}.", Dim)
        BtNote("The book does not say whether its degrees are tropical or sidereal, or which clock its times use; its dates (0° Aries on 21 March) fit the tropical zodiac. The app uses the tropical Sun and your phone's local clock.", Dim)
    }
}

@Composable
private fun GnCard(g: Genii.Genius, why: String, open: (Int) -> Unit) {
    val ctx = LocalContext.current
    Section("#${g.n} ${g.heading}") {
        Text(why, color = Dim, fontSize = 12.sp)
        Text(g.formLabels.joinToString(" · ") { "${it.second} (${it.first})" }, color = Ink, fontSize = 15.sp)
        Text(g.office, color = Soft, fontSize = 13.sp, modifier = Modifier.padding(top = 2.dp))
        Text("${g.sign} ${g.degrees} · ${g.datesPrinted} · ${g.timePrinted} · ${g.planet} · ${g.choir}", color = Dim, fontSize = 12.sp)
        val verse = remember(g.n) { gnVerse(ctx, g) }
        Text("${g.psalmRef}: ${verse ?: "the app's Psalter is not in this build"}", color = Ink, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
        if (g.notes.isNotEmpty() || !g.spanOk) BtNote("Printed errors noted for this genius: open it to see them.")
        TextButton({ open(g.n) }) { Text("Open #${g.n}") }
    }
}

/** The KJV verse(s) from the app's Psalter (public domain), or null when the Psalter is missing. */
private fun gnVerse(ctx: android.content.Context, g: Genii.Genius): String? = Psalter.get(ctx, g.psalm)?.kjv?.let { k ->
    (g.verseFrom..g.verseTo).mapNotNull { k.getOrNull(it - 1) }.joinToString(" ").ifBlank { null } }

@Composable
private fun GnBirthTab(b: Genii.Book, open: (Int) -> Unit) {
    val ctx = LocalContext.current
    val mo by produceState<GnMoment?>(null) { value = withContext(Dispatchers.Default) {
        if (!Natal.isSet) runCatching { Natal.load(ctx) }
        if (!Natal.isSet) null else runCatching { gnMoment(b, Natal.BIRTH, AstroEngine(Place(Natal.placeName, Natal.lat, Natal.lon, Natal.BIRTH.zone))) }.getOrNull() } }
    LazyColumn(Modifier.fillMaxSize()) {
        item { Text("Your three genii, from the birth profile kept on this phone (Settings, Your birth data). The birth data is not shown or stored here.",
            Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 13.sp) }
        val m = mo
        if (m == null) item { BtEmpty(if (Natal.isSet) "The birth genii could not be computed." else "No birth profile is set yet: enter it in Settings, Your birth data.") }
        else item { GnThree(b, m, open, "at birth") }
        item { Section("How the book reads them") { Text("The book lists each genius's office with its helpful side and, after \"(negative)\", what it rules against. " +
            "It gives no further natal method (pp. 15-17).", color = Soft, fontSize = 13.sp) } }
    }
}

@Composable
private fun GnWheelTab(b: Genii.Book, open: (Int) -> Unit) {
    val sun by produceState<Double?>(null) { value = withContext(Dispatchers.Default) { runCatching { AstroEngine().let { it.longitude("Sun", it.time(ZonedDateTime.now())) } }.getOrNull() } }
    var sel by rememberSaveable { mutableIntStateOf(0) }
    val gold = Gold; val ink = Ink; val dim = Dim
    LazyColumn(Modifier.fillMaxSize()) {
        item { Text("72 sectors of 5°, six to a sign, counted from 0° Aries on the left and running anticlockwise. Tap a sector.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 13.sp) }
        item {
            Canvas(Modifier.fillMaxWidth().aspectRatio(1f).padding(8.dp).semantics { contentDescription = "Wheel of the 72 genii; tap a sector to choose it" }
                .pointerInput(Unit) { detectTapGestures { p ->
                    val cx = size.width / 2f; val cy = size.height / 2f
                    val theta = Math.toDegrees(atan2((cy - p.y).toDouble(), (p.x - cx).toDouble()))
                    val r = kotlin.math.hypot((p.x - cx).toDouble(), (p.y - cy).toDouble()); val R = min(cx, cy)
                    if (r > R * 0.35 && r <= R) sel = Genii.byLongitude(180.0 - theta)
                } }) {
                val c = Offset(size.width / 2f, size.height / 2f); val R = min(size.width, size.height) / 2f
                val paint = android.graphics.Paint().apply { isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER }
                fun at(lon: Double, rr: Float) = Offset(c.x + rr * cos(Math.toRadians(180.0 - lon)).toFloat(), c.y - rr * sin(Math.toRadians(180.0 - lon)).toFloat())
                for (k in 0 until 72) {
                    val n = k + 1; val on = n == sel; val now = sun?.let { Genii.byLongitude(it) } == n
                    if (on || now) drawArc(if (on) gold.copy(alpha = 0.55f) else gold.copy(alpha = 0.25f), (5f * k) - 180f, 5f, true, topLeft = Offset(c.x - R, c.y - R), size = Size(2 * R, 2 * R))
                    drawLine(dim.copy(alpha = if (k % 6 == 0) 0.9f else 0.35f), at(5.0 * k, R * (if (k % 6 == 0) 0.35f else 0.62f)), at(5.0 * k, R))
                    paint.color = (if (on) ink else ink.copy(alpha = 0.8f)).toArgb(); paint.textSize = R * 0.045f
                    val t = at(5.0 * k + 2.5, R * 0.86f); drawContext.canvas.nativeCanvas.drawText("$n", t.x, t.y + paint.textSize / 3, paint)
                }
                for (s in 0 until 12) { paint.color = gold.toArgb(); paint.textSize = R * 0.08f
                    val t = at(30.0 * s + 15, R * 0.48f); drawContext.canvas.nativeCanvas.drawText(GN_SIGNS[s], t.x, t.y + paint.textSize / 3, paint) }
                drawCircle(dim, R, c, style = Stroke(1.5f)); drawCircle(dim, R * 0.62f, c, style = Stroke(1f)); drawCircle(dim, R * 0.35f, c, style = Stroke(1f))
                sun?.let { lon -> drawCircle(gold, R * 0.03f, at(lon, R * 0.7f)) }
            }
        }
        item { if (sun != null) Text("The gold dot is the Sun now (sector ${Genii.byLongitude(sun!!)}).", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp) }
        if (sel != 0) item { b.byNumber(sel)?.let { GnCard(it, "Chosen on the wheel", open) } }
    }
}

@Composable
private fun GnListTab(b: Genii.Book, open: (Int) -> Unit) {
    var q by rememberSaveable { mutableStateOf("") }
    val hits = remember(q) { val t = q.trim().lowercase(); if (t.isEmpty()) b.genii else b.genii.filter { g ->
        t.toIntOrNull()?.let { it == g.n } ?: listOf(g.heading, g.pronunciation, g.forms.joinToString(" "), g.office, g.sign, g.planet, g.rudd, g.choir, g.latin).any { it.lowercase().contains(t) } } }
    LazyColumn(Modifier.fillMaxSize()) {
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), singleLine = true, label = { Text("Number, name, office, sign, planet or Rudd") }) }
        item { Text("${hits.size} of 72", Modifier.padding(horizontal = 16.dp), color = Dim, fontSize = 12.sp) }
        items(hits, key = { it.n }) { g ->
            Column(Modifier.fillMaxWidth().clickable { open(g.n) }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("#${g.n} ${g.heading} · ${g.forms.firstOrNull().orEmpty()}", color = Ink, fontSize = 15.sp, modifier = Modifier.weight(1f, fill = false))
                    if (g.notes.isNotEmpty() || !g.spanOk) BtTag("printed error noted", BtWarn.copy(alpha = 0.75f))
                }
                Text("${g.sign} ${g.degrees} · ${g.planet} · ${g.office}", color = Soft, fontSize = 12.sp, maxLines = 2)
            }
        }
    }
}

@Composable
private fun GnDetail(b: Genii.Book, n: Int, open: (Int) -> Unit) {
    val ctx = LocalContext.current
    val g = b.byNumber(n) ?: run { BtEmpty("No genius #$n."); return }
    val pair = remember(n) { runCatching { The144.byNumber(ctx, n) }.getOrNull() }
    LazyColumn(Modifier.fillMaxSize()) {
        item { net.magnum.ui.FlowPicture("vis__shem-%02d".format(n), height = 420.dp) }
        item { VisionWords("vis__shem-%02d-".format(n)) }
        item { net.magnum.ui.FlowPicture("genius__%02d".format(n), height = 340.dp) }
        item { Section("#${g.n} ${g.heading}  ·  p. ${g.page}") {
            BtField("Name as printed (Roman-letter heading)", g.heading)
            BtField("Pronunciation as printed", g.pronunciation)
            g.formLabels.forEach { (who, f) -> BtField("Form: $who", f) }
            BtField("Hebrew letters", "", g.hebrew)
            BtField("Seal", "", g.seal)
            BtField("Latin title", g.latin)
            BtField("Office (helpful, then \"(negative)\")", g.office)
            BtField("Sign and degrees", "${g.sign} ${g.degrees}" + if (g.signAlt.isNotBlank() && g.signAlt != "None") " (alternate sign as printed: ${g.signAlt})" else "")
            BtField("Dates as printed", g.datesPrinted)
            if (!g.spanOk) BtNote("Printed error: \"${g.datesPrinted}\" ends before it starts. Shown as printed; the date finder takes this genius from its printed start to the next genius's printed start.")
            BtField("Time slot as printed", g.timePrinted)
            BtField("Planet", g.planet)
            BtField("Choir (by position: n−1 over 8)", g.choir)
            BtField("Order notes as printed", g.orderNotes)
            BtField("Corresponding Rudd (Goetic spirit), as the book pairs it; for study only (p. 10)", g.rudd)
        } }
        item { Section("Psalm verse (invocation)") {
            Text("Printed: ${g.psalmPrinted}" + if (!g.psalmPrinted.startsWith("Psalm")) "  (printed without the word Psalms)" else "", color = Dim, fontSize = 12.sp)
            SelectionContainer { Text("${g.psalmRef} (King James Version, from the app's Psalter): ${gnVerse(ctx, g) ?: "the Psalter is not in this build"}", color = Ink, fontSize = 15.sp) }
            if (g.kjvMatchesApp == false) BtNote("The book's quotation differs from the KJV text in spelling or wording: \u201c${g.kjvQuoted}\u201d", Dim)
        } }
        if (g.notes.isNotEmpty()) item { Section("Printed errors and oddities (as the record notes them)") { g.notes.forEach { BtNote(it) } } }
        item { Section("Compare with The 144") {
            Text("Moone's The 144 pairs Shem angel n with Goetia spirit n. Two books, kept apart: a match of names is a correspondence, not an identity.", color = Dim, fontSize = 12.sp)
            if (pair == null) BtEmpty("The 144 is not in this build (its pairs come from your own copy; tools/gen_the144.py).")
            else {
                Row(Modifier.fillMaxWidth().padding(top = 6.dp)) {
                    Column(Modifier.weight(1f).padding(end = 6.dp)) {
                        Text("Janos, Genii (THE-0022)", color = Gold, fontSize = 12.sp)
                        BtField("Angel", g.forms.joinToString(", ")); BtField("Goetic counterpart", g.rudd); BtField("Psalm", g.psalmRef); BtField("Page", g.page)
                    }
                    Column(Modifier.weight(1f).padding(start = 6.dp)) {
                        Text(The144.SOURCE, color = Gold, fontSize = 12.sp)
                        BtField("Angel", pair.shem); BtField("Goetic counterpart", pair.goetia); BtField("Psalm (author's transliteration)", pair.psalm)
                        BtField("Pages", "Shem p. ${pair.shemPage}, Goetia p. ${pair.goetiaPage}")
                    }
                }
                val angelAgrees = g.forms.any { Genii.nameKey(it) == Genii.nameKey(pair.shem) }
                val k1 = Genii.nameKey(g.rudd); val k2 = Genii.nameKey(pair.goetia)
                val spiritAgrees = k1 == k2 || (k1.length >= 4 && k2.length >= 4 && k1.take(4) == k2.take(4))
                BtNote(if (angelAgrees) "Angel names: The 144's spelling matches one of Janos's forms." else "Angel names differ in spelling between the two books.", if (angelAgrees) Dim else BtWarn)
                BtNote(if (spiritAgrees) "Goetic counterpart: both books give the same spirit for #$n." else "Goetic counterpart differs: Janos gives ${g.rudd}, The 144 gives ${pair.goetia}.", if (spiritAgrees) Dim else BtWarn)
                BtNote("The 144 gives its psalm in transliteration, not as a reference; compare the two by eye.", Dim)
            }
        } }
        item { Row(Modifier.padding(8.dp)) {
            if (n > 1) TextButton({ open(n - 1) }) { Text("← #${n - 1}") }
            Spacer(Modifier.weight(1f))
            if (n < 72) TextButton({ open(n + 1) }) { Text("#${n + 1} →") }
        } }
    }
}

@Composable
private fun GnMethod(b: Genii.Book) {
    val m = b.method ?: return
    Section("The book's method (pp. ${m.pages})") {
        Text("The book gives only this short method, restated: no opening, closing or seal. Traditional practice as the book states it.", color = Dim, fontSize = 12.sp)
        m.steps.forEachIndexed { i, s -> Text("${i + 1}. $s", color = Ink, fontSize = 14.sp, modifier = Modifier.padding(vertical = 2.dp)) }
        if (m.preparation.isNotBlank()) Text(m.preparation, color = Soft, fontSize = 13.sp)
        m.cautions.forEach { BtNote(it) }
    }
}

@Composable
private fun GnAboutTab(b: Genii.Book) {
    LazyColumn(Modifier.fillMaxSize()) {
        item { Section("Source") {
            Text("${b.sourceLine} (${b.archiveId}). ${b.rights}.", color = Soft, fontSize = 13.sp)
            Text("The book prints no Hebrew letters and no seals; every genius is headed by a Roman-letter transliteration.", color = Dim, fontSize = 12.sp)
        } }
        item { Section("The rules the app computes (from the record)") { b.rules.forEach { r ->
            Text(r.name + " (p. ${r.page})", color = Gold, fontSize = 13.sp); Text(r.procedure, color = Ink, fontSize = 13.sp); Text("Example: " + r.example, color = Dim, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp)) } } }
        item { Section("Where the printed dates leave gaps or overlap") {
            Text("No readable printed span holds: ${b.gaps.joinToString(", ").ifBlank { "none" }} (month-day). Two printed spans hold: ${b.overlaps.joinToString(", ").ifBlank { "none" }}.", color = Soft, fontSize = 13.sp) } }
        item { GnMethod(b) }
        item { Section("Printed errors and disagreements") { b.disagreements.forEach { BtNote(it, Soft) } } }
        item { Section("Cautions (the book's own)") { b.safety.forEach { BtNote(it) } } }
        item { Section("Open questions") { b.openQuestions.forEach { Text("· $it", color = Soft, fontSize = 13.sp) } } }
    }
}
