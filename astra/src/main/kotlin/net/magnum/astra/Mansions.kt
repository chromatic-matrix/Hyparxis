package net.magnum.astra

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import net.magnum.core.MansionTimes
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.*

object MansionState { val open = mutableStateOf(false) }
private val DimM: androidx.compose.ui.graphics.Color get() = Dim
private val SIGN_GLYPHS = listOf("♈\uFE0E", "♉\uFE0E", "♊\uFE0E", "♋\uFE0E", "♌\uFE0E", "♍\uFE0E", "♎\uFE0E", "♏\uFE0E", "♐\uFE0E", "♑\uFE0E", "♒\uFE0E", "♓\uFE0E")

/** Time the Moon next enters a new mansion (12°51′26″ divisions), found by stepping and bisection. */
private fun nextMansionChange(eng: AstroEngine, now: ZonedDateTime, sidereal: Boolean): ZonedDateTime {
    fun idx(z: ZonedDateTime): Int { val t = eng.time(z); val lon = eng.longitude("Moon", t) - if (sidereal) eng.gdAyanamsa(t) else 0.0
        return floor(((lon % 360 + 360) % 360) / (360.0 / 28)).toInt() }
    val i0 = idx(now); var a = now; var b = now.plusHours(2)
    while (idx(b) == i0) { a = b; b = b.plusHours(2) }
    repeat(16) { val mid = a.plusSeconds(java.time.Duration.between(a, b).seconds / 2); if (idx(mid) == i0) a = mid else b = mid }
    return b
}

/** The 28 lunar mansions: a dial with the Moon's place, and each mansion in Picatrix and in Jackson side by side. */
@Composable
fun MansionScreen(core: CoreDb, accent: Color, onBack: () -> Unit) {
    val eng = remember { AstroEngine() }
    var sidereal by rememberSaveable { mutableStateOf(false) }
    val now = remember { ZonedDateTime.now(eng.place.zone) }
    val t = remember { eng.time(now) }
    val moonTrop = remember { eng.longitude("Moon", t) }
    val ayan = remember { eng.gdAyanamsa(t) }
    val moon = if (sidereal) ((moonTrop - ayan) % 360 + 360) % 360 else moonTrop
    val current = floor(moon / (360.0 / 28)).toInt() + 1
    var sel by remember(sidereal) { mutableIntStateOf(current) }
    val change = remember(sidereal) { nextMansionChange(eng, now, sidereal) }
    val rows by produceState(emptyList<List<String>>(), sel) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { core.mansion(sel) }.getOrDefault(emptyList()) } }   // off the main thread (D-13)
    val times = remember(sel) { listOf(false, true).map { sd -> runCatching { MansionTimes.next(eng, sel, now, sd) }.getOrNull() } }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val buni = remember { net.magnum.ui.loadBuniMansions(ctx) }
    // Robson (1923): his Arabic, Hindu and Chinese lists of 28 (audit D-09), lined up by his own rule (the 1st mansion is the 27th of his lists)
    val robson by produceState(emptyList<net.magnum.core.FixedStars.Mansion>()) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
        runCatching { core.fixedStarMansions().filter { it.system.isNotEmpty() } }.getOrDefault(emptyList()) } }                   // al-Buni's letters, natures and incenses; empty if the file is missing
    val pulse by rememberInfiniteTransition(label = "m").animateFloat(0.5f, 1f, infiniteRepeatable(tween(1200), RepeatMode.Reverse), label = "mp")
    val F = DateTimeFormatter.ofPattern("EEE d MMM h:mm a")
    fun v(src: String, k: String) = rows.firstOrNull { it[0] == src && it[1].startsWith(k) }?.get(2) ?: ""
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Lunar mansions", "28 stations of the Moon · al-Būnī, Picatrix, Jackson", accent, onBack = onBack) }
        item { Row(Modifier.padding(horizontal = 8.dp)) {
            FilterChip(!sidereal, { sidereal = false }, { Text("Tropical (as Picatrix prints)") }, Modifier.padding(2.dp))
            FilterChip(sidereal, { sidereal = true }, { Text("GD sidereal (Regulus 0° Leo)") }, Modifier.padding(2.dp)) } }
        item { Section("When to make a talisman of mansion $sel", accent, Modifier.semantics { contentDescription = "Mansion $sel talisman times" }) {
            KV("Tropical", times[0]?.let { "${it.start.format(F)} to ${it.end.format(F)}" } ?: "not within 30 days")
            KV("GD sidereal", times[1]?.let { "${it.start.format(F)} to ${it.end.format(F)}" } ?: "not within 30 days")
            Text("The Moon's next stay in this mansion in each zodiac (or the stay it is in now). The sources do not fix the zodiac, so both are given; the sidereal stay comes about two days later.", fontSize = 12.sp, color = DimM)
        } }
        item { MansionElectionSection(core, eng, now, sidereal, buni, accent) { sel = it } }
        item {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).padding(12.dp)) {
                Canvas(Modifier.fillMaxSize().pointerInput(sidereal) { detectTapGestures { p ->
                    val c = Offset(size.width / 2f, size.height / 2f); val d = p - c
                    if (d.getDistance() > size.width * 0.25f) { val ang = ((Math.toDegrees(atan2(d.y.toDouble(), -d.x.toDouble())) % 360) + 360) % 360   // 0° Aries at the left, counter-clockwise like a chart
                        sel = floor(ang / (360.0 / 28)).toInt() + 1 } } }) {
                    val c = Offset(size.width / 2, size.height / 2); val R = size.minDimension / 2 * 0.97f; val r1 = R * 0.62f; val r0 = R * 0.80f
                    fun pt(lon: Double, rad: Float) = Offset(c.x - rad * cos(Math.toRadians(lon)).toFloat(), c.y + rad * sin(Math.toRadians(lon)).toFloat())  // Aries at left, counter-clockwise
                    for (i in 0 until 28) { val a0 = i * 360.0 / 28
                        val col = when { i + 1 == sel -> accent.copy(alpha = 0.55f + 0.35f * pulse); i + 1 == current -> Color(0xFF5C4A9E); i % 2 == 0 -> Color(0xFF1C1A3A); else -> Color(0xFF24214A) }
                        drawArc(col, (180 - a0 - 360.0 / 28).toFloat(), (360f / 28), true, Offset(c.x - R, c.y - R), Size(2 * R, 2 * R))
                        drawLine(Night, c, pt(a0, R), 2f)
                        val m = pt(a0 + 180.0 / 28, r0 + (R - r0) * 0.68f)
                        drawContext.canvas.nativeCanvas.drawText("${i + 1}", m.x, m.y + 10f, android.graphics.Paint().apply { color = android.graphics.Color.WHITE; textSize = R * 0.07f; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true }) }
                    // al-Buni's letter for each mansion, inside its number (Shams al-Ma'arif; letters read from page images)
                    buni.forEach { b -> val m = pt((b.n - 1) * 360.0 / 28 + 180.0 / 28, r0 + (R - r0) * 0.22f)
                        drawContext.canvas.nativeCanvas.drawText(b.letter, m.x, m.y + 8f, android.graphics.Paint().apply { color = 0xFFE3C26B.toInt(); textSize = R * 0.065f; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true }) }
                    drawCircle(Night, r0 * 0.985f, c)
                    for (s in 0 until 12) { val a0 = s * 30.0; drawLine(Color(0xFF3A3566), pt(a0, r1), pt(a0, r0), 2f)
                        val m = pt(a0 + 15, (r0 + r1) / 2)
                        drawContext.canvas.nativeCanvas.drawText(SIGN_GLYPHS[s], m.x, m.y + 12f, android.graphics.Paint().apply { color = 0xFFE3C26B.toInt(); textSize = R * 0.09f; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true }) }
                    drawCircle(Color(0xFF3A3566), r1, c, style = Stroke(2f))
                    val mp = pt(moon, (r0 + R) / 2)
                    drawCircle(Color.White.copy(alpha = 0.35f * pulse), R * 0.075f, mp); drawCircle(Color(0xFFF5F0E0), R * 0.045f, mp)
                    drawLine(Color(0xFFF5F0E0).copy(alpha = 0.5f), c, pt(moon, r1), 2f)
                    drawContext.canvas.nativeCanvas.drawText("☽ ${"%.1f".format(moon % 30)}° ${SIGN_GLYPHS[(moon / 30).toInt() % 12]}", c.x, c.y + R * 0.04f,
                        android.graphics.Paint().apply { color = android.graphics.Color.WHITE; textSize = R * 0.09f; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true })
                }
            }
        }
        item { Section("Now", accent) {
            KV("Moon", "Mansion $current ${if (sidereal) "(GD sidereal)" else "(tropical)"}")
            KV("Next mansion", change.format(F))
            if (sidereal) KV("Ayanamsa", "%.2f°".format(ayan))
            Text("Tap a mansion on the dial to read it. 0° Aries is at the left, signs run counter-clockwise as on a chart.", fontSize = 12.sp, color = DimM)
        } }
        item { Section("Mansion $sel · ${v("Picatrix", "name").ifBlank { v("Jackson", "Arabic name") }}", accent) {
            KV("Picatrix span", v("Picatrix", "zodiacal span")); KV("Jackson starts", v("Jackson", "starting degree"))
            KV("Jackson names", listOf(v("Jackson", "Arabic name"), v("Jackson", "medieval names")).filter { it.isNotBlank() }.joinToString(" · "))
        } }
        item(key = "paintings:$sel") { net.magnum.ui.MansionPaintings(sel) }   // art skin: the mansion's image in Picatrix, Agrippa and Jackson, side by side with sources
        buni.firstOrNull { it.n == sel }?.let { b -> item { Section("al-Būnī: letter ${b.letter} (${b.letterName}) = ${b.value}", accent) {
            Text(b.name, fontSize = 15.sp)
            KV("Degrees", b.sign); KV("Nature of the mansion", b.nature.ifBlank { "not stated" }); KV("Fortune", b.quality); KV("Works", b.works); KV("Incense", b.incense)
            if (b.angel.isNotBlank()) KV("Angel named", b.angel)
            Text("Shams al-Maʿārif (tr. Inloes), pdf ${b.page}. The book names no angel for a mansion except the first.", fontSize = 12.sp, color = DimM)
            Text("By its letter", Modifier.padding(top = 8.dp), fontSize = 12.sp, color = accent)
            KV("Element of the letter ${b.letter}", b.letterElement.ifBlank { "not given" }); KV("Angel of that element", b.letterAngel.ifBlank { "not given" })
            if (b.letterQualities.isNotBlank()) KV("The letter's qualities", b.letterQualities)
            Text("Uṣūl ʿIlm al-Ḥurūf (tr. Friend), pdf ${b.letterPage}: this is said of the letter, not of the mansion. Where it differs from the mansion's nature above, the two books are simply saying different things; they are not merged here.", fontSize = 12.sp, color = DimM, lineHeight = 15.sp)
        } } }
        item { Section("Picatrix (Attrell & Porreca tr.)", accent) {
            KV("Works", v("Picatrix", "workings (beneficial)"))
            KV("Image", v("Picatrix", "image (Picatrix 4.9")); KV("Purpose", v("Picatrix", "image purpose")); KV("Material", v("Picatrix", "image material"))
            KV("Suffumigation", v("Picatrix", "suffumigation")); KV("Lord", v("Picatrix", "lord of the mansion"))
            val harm = v("Picatrix", "workings (harmful"); if (harm.isNotBlank()) KV("Also listed", "$harm (historical record only)")
            Text("Pages: " + rows.filter { it[0] == "Picatrix" }.map { it[3] }.distinct().joinToString(", "), fontSize = 12.sp, color = DimM)
        } }
        item { Section("Jackson, Celestial Magic", accent) {
            KV("Angel", v("Jackson", "ruling angel")); KV("Ray colour", v("Jackson", "'ray' colour")); KV("Image", v("Jackson", "telesmatic image"))
            KV("Material", v("Jackson", "material")); KV("Incense", v("Jackson", "incense")); KV("Uses", v("Jackson", "beneficial uses"))
            Text("Pages: " + rows.filter { it[0] == "Jackson" }.map { it[3] }.distinct().joinToString(", "), fontSize = 12.sp, color = DimM)
        } }
        net.magnum.core.FixedStars.robsonRows(robson, net.magnum.core.FixedStars.robsonNumber(sel)).takeIf { it.isNotEmpty() }?.let { rs -> item {
            Section("Robson, Fixed Stars and Constellations (1923): his mansion ${net.magnum.core.FixedStars.robsonNumber(sel)}", accent) {
                rs.forEach { m -> val label = when (m.system) { "arabic" -> "Arabic"; "hindu" -> "Hindu"; else -> "Chinese" }
                    KV(label, listOf(m.name, m.star).filter { it.isNotBlank() }.joinToString(" · "))
                    if (m.signification.isNotBlank()) Text(m.signification, fontSize = 13.sp)
                    listOfNotNull(m.ruledBy.takeIf { it.isNotBlank() }?.let { "ruled by $it" }, m.spirit.takeIf { it.isNotBlank() }?.let { "ruling spirit $it" },
                        m.nature.takeIf { it.isNotBlank() }?.let { "weather $it" }, m.starLonText.takeIf { it.isNotBlank() }?.let { "star in 1920: $it" },
                        "pdf p. " + net.magnum.core.FixedStars.pdfPage(m.page)).joinToString(" · ").let { Text(it, fontSize = 12.sp, color = DimM) } }
                Text("Robson numbers his lists from the Pleiades and says the first mansion of the equal division is the 27th of his lists; the three lists share his numbers. " +
                    "His text is public domain (1923) and is given as the scan reads; the Arabic list's limits (equal mansions of 12° 51′) are his rule, the Hindu and Chinese lists are not divided here.",
                    fontSize = 12.sp, color = DimM, lineHeight = 15.sp)
            } } }
        item { Text("Both books are in copyright; entries are paraphrased with page references. The two lists of lords are one series (Jackson regularises them to -iel forms) and some images or purposes differ; both are shown, not merged. " +
            "Workings to harm people are recorded as history only, without instructions. Picatrix 1.4 prints its spans tropically, with small misprints (e.g. mansions 17-18).", Modifier.padding(14.dp), fontSize = 12.sp, color = DimM) }
    }
}

/** Mansion-aware image election: pick a purpose, see which mansions the sources list it under, when the Moon is next there, and how the Moon stands then. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MansionElectionSection(core: CoreDb, eng: AstroEngine, now: ZonedDateTime, sidereal: Boolean, buni: List<BuniMansion>, accent: Color, onPick: (Int) -> Unit) {
    var purpose by rememberSaveable { mutableStateOf<String?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    val works = remember(buni) { (1..28).associateWith { n ->
        val rows = core.mansion(n)
        (rows.filter { r -> listOf("workings", "image purpose", "beneficial uses").any { r[1].startsWith(it) } }.map { it[2] } +
            listOfNotNull(buni.firstOrNull { it.n == n }?.works)).joinToString(" · ") } }
    val words = purpose?.let { MansionElection.PURPOSES[it] } ?: MansionElection.words(query)
    val hits = remember(words, works) { MansionElection.match(works, words) }
    val F = DateTimeFormatter.ofPattern("EEE d MMM h:mm a")
    Section("Elect a mansion for a purpose", accent, Modifier.semantics { contentDescription = "Mansion election" }) {
        FlowRow { MansionElection.PURPOSES.keys.forEach { k -> FilterChip(purpose == k, { purpose = if (purpose == k) null else k; query = "" }, { Text(k, fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
        OutlinedTextField(query, { query = it; purpose = null }, Modifier.fillMaxWidth(), label = { Text("or your own words") }, singleLine = true)
        if (words.isEmpty()) Text("Choose a purpose to see the mansions whose recorded works serve it, soonest first.", fontSize = 12.sp, color = Dim)
        else if (hits.isEmpty()) Text("No mansion lists that work in Picatrix, Jackson or al-Būnī as recorded.", fontSize = 12.sp, color = Dim)
        else {
            val rows = remember(hits, sidereal) { hits.mapNotNull { (n, found) -> runCatching { MansionTimes.next(eng, n, now, sidereal) }.getOrNull()?.let { w ->
                val t = eng.time(w.start.plusMinutes(java.time.Duration.between(w.start, w.end).toMinutes() / 2))
                Triple(n to found, w, MansionElection.moon(eng.longitude("Sun", t), eng.longitude("Moon", t))) } }.sortedBy { it.second.start } }
            rows.forEach { (nf, w, m) -> val (n, found) = nf
                Column(Modifier.fillMaxWidth().clickable { onPick(n) }.padding(vertical = 6.dp)) {
                    Text("Mansion $n · ${w.start.format(F)} to ${w.end.format(F)}", fontSize = 14.sp, color = if (m.good) accent else Color.Unspecified)
                    Text(m.verdict, fontSize = 12.sp, color = if (m.good) Color(0xFF9FD8A0) else Color(0xFFE0A070))
                    Text("Listed for: " + found.joinToString(", "), fontSize = 12.sp, color = Dim)
                    net.magnum.ui.MansionPaintings(n, size = 72.dp, captions = false, heading = false)   // art skin: the mansion's images, small (tap one for its source)
                } }
            Text("Tap one to read the mansion below. Moon judged at the middle of the stay; ${if (sidereal) "GD sidereal" else "tropical"} mansions. A mansion \"for\" a purpose means a source lists that work under it.", fontSize = 12.sp, color = Dim, lineHeight = 15.sp)
            if (purpose?.startsWith("Discord") == true) Text("Workings of harm are shown as the historical record of what the sources list, with no procedure here.", fontSize = 12.sp, color = Color(0xFFE0A070))
        }
    }
}
