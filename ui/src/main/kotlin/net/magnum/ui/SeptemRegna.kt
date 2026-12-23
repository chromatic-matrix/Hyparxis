package net.magnum.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

/**
 * Corona Serpentis (A06): an ouroboros drawn from geometry. The body runs counter-clockwise from a fine tail to the neck,
 * thickening as it goes, with rows of scales; the head at the top of the circle takes the tail in its jaws.
 */
fun DrawScope.ouroboros(c: Offset, r: Float, metal: Color, w0: Float) {
    val dark = Color(metal.red * 0.35f, metal.green * 0.35f, metal.blue * 0.35f, 1f); val light = Color(1f, 1f, 1f, 0.55f)
    val tail = 112.0; val neck = 438.0                       // degrees, counter-clockwise; the head sits at 90° (top)
    fun at(deg: Double, rr: Float) = Offset(c.x + rr * cos(Math.toRadians(deg)).toFloat(), c.y - rr * sin(Math.toRadians(deg)).toFloat())
    fun width(deg: Double) = w0 * (0.2f + 0.8f * ((deg - tail) / (neck - tail)).toFloat())
    // body: outline, then the metal, then a highlight line along the upper side
    var d = tail
    while (d < neck) { val e = d + 2.5; val wm = width(d)
        drawLine(dark, at(d, r), at(e, r), wm + 3f, cap = StrokeCap.Round); d = e }
    d = tail
    while (d < neck) { val e = d + 2.5; val wm = width(d)
        drawLine(metal, at(d, r), at(e, r), wm, cap = StrokeCap.Round)
        drawLine(light.copy(alpha = 0.25f), at(d, r + wm * 0.22f), at(e, r + wm * 0.22f), wm * 0.18f, cap = StrokeCap.Round); d = e }
    // scales: small engraved arcs, three across the body where it is wide enough
    d = tail + 6
    while (d < neck - 4) { val wm = width(d); val rows = if (wm > w0 * 0.55f) 3 else if (wm > w0 * 0.3f) 2 else 1
        for (k in 0 until rows) { val off = (k - (rows - 1) / 2f) * wm * 0.32f; val p = at(d, r + off); val s = wm * 0.2f
            rotate((-(d - 90)).toFloat(), p) { drawArc(dark.copy(alpha = 0.75f), 0f, 180f, false, Offset(p.x - s, p.y - s), Size(2 * s, 2 * s), style = Stroke(1f)) } }
        d += if (wm > w0 * 0.5f) 4.0 else 6.0 }
    // head: a long wedge pointing along the circle toward the tail, jaws open around it
    val hc = at(96.0, r); val hw = w0 * 1.25f; val hl = w0 * 2.3f
    rotate((-(96.0 + 90)).toFloat() + 180f, hc) {
        val p = Path(); p.moveTo(hc.x - hl * 0.55f, hc.y - hw * 0.5f); p.quadraticBezierTo(hc.x + hl * 0.2f, hc.y - hw * 0.75f, hc.x + hl * 0.6f, hc.y - hw * 0.12f)
        p.lineTo(hc.x + hl * 0.25f, hc.y); p.lineTo(hc.x + hl * 0.6f, hc.y + hw * 0.12f)
        p.quadraticBezierTo(hc.x + hl * 0.2f, hc.y + hw * 0.75f, hc.x - hl * 0.55f, hc.y + hw * 0.5f); p.close()
        drawPath(p, metal)
        drawPath(p, dark, style = Stroke(1.5f))
        drawCircle(Color(0xFFE8C04A), hw * 0.13f, Offset(hc.x + hl * 0.05f, hc.y - hw * 0.22f)); drawCircle(Color.Black, hw * 0.06f, Offset(hc.x + hl * 0.05f, hc.y - hw * 0.22f))
        drawLine(dark, Offset(hc.x - hl * 0.3f, hc.y - hw * 0.3f), Offset(hc.x - hl * 0.45f, hc.y - hw * 0.62f), 1.5f)     // crest
    }
}

/** One planet's realm, assembled from the app's sources; every line says where it comes from. */
object SeptemRegna {
    /** Liber 777 columns used for each section (numeral → label). */
    val THRONE = listOf("XXXIV" to "Greek gods", "XXXV" to "Roman gods", "XIX" to "Egyptian gods", "LXXX" to "Olympic spirit", "LXXVIII" to "Intelligence", "CXCIV" to "Intelligence (transliterated)",
        "LXXIX" to "Spirit", "CXCIII" to "Spirit (transliterated)", "XLI" to "Magical weapon", "XLIX" to "Lineal figure")
    val GEMS = listOf("XL" to "Precious stones"); val GARDEN = listOf("XXXIX" to "Plants, real and imaginary"); val BEASTS = listOf("XXXVIII" to "Animals, real and imaginary")
    val METAL = listOf("LXXXI" to "Metal", "XLII" to "Perfumes", "XLIII" to "Vegetable drugs")
}

@Composable
fun SeptemRegnaScreen(core: CoreDb, accent: Color, start: String = "Sun", onBack: () -> Unit) {
    var planet by rememberSaveable(start) { mutableStateOf(start) }
    val path = BookTablesNav.PLANET_PATH[planet] ?: "30"
    val naturalMagic = remember { mutableStateOf<List<List<String>>>(emptyList()) }
    val data by produceState<Triple<Map<String, String>, Map<String, String>, List<Herbal.Plant>>?>(null, planet) {
        value = withContext(Dispatchers.IO) {
            val t777 = runCatching { core.t777Row(path).filter { it[2].isNotBlank() }.associate { it[0] to tidy777(it[2]) } }.getOrDefault(emptyMap())
            val attrs = runCatching { core.planetAttrs(planet) }.getOrDefault(emptyMap())
            val herbs = Herbal.plants(runCatching { core.bookTables(Herbal.BOOK).firstOrNull { it.title.startsWith("Plant entries") } }.getOrNull()).filter { it.planet.contains(planet, true) }
            val greer = runCatching { core.bookTables("ARCHIVE-BOOK-REF-0008").firstOrNull { it.title == "Entries" }?.rows?.filter { it.size >= 8 && it[3].contains(planet, true) } }.getOrNull() ?: emptyList()
            naturalMagic.value = greer
            Triple(t777, attrs, herbs) } }
    val pc = PLANET_COLOR[planet] ?: accent; val metal = PLANET_METAL[planet] ?: accent
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Septem Regna", "The seven planetary realms, from your sources", accent, onBack) }
        item { LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) { items(CHALDEAN) { p -> FilterChip(p == planet, { planet = p }, { Text((GLYPH[p] ?: "") + " " + p) }, Modifier.padding(end = 4.dp)) } } }
        item { Box(Modifier.fillMaxWidth().height(372.dp).background(Brush.radialGradient(listOf(pc.copy(alpha = 0.35f), Lapis, Obsidian))).damask(metal, 0.09f)
            .semantics { contentDescription = "The realm of $planet: its medallion in ${planetMetalName(planet)} within a serpent ring" }, contentAlignment = Alignment.Center) {
            val cal = rememberCalligraphy(); val th = remember(planet) { cal.theban(Color.White) }
            val ring = rememberRingDragon(planet)
            Canvas(Modifier.size(364.dp)) { if (!paintedDragon(ring, center, size.minDimension * 0.4f)) dracoOuroboros(center, size.minDimension * 0.4f, size.minDimension * 0.08f, planet, th) }
            // Micrographia Geometrica: the realm's star of its number, drawn in its divine name (SacredCalligraphy.kt)
            MicrographiaStar(planet, 228.dp)
        } }
        item { Column(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(planet, color = Ink, fontSize = 28.sp, fontFamily = TitleFont)
            Text("${HEBREW_PLANET[planet] ?: ""} · ${planetMetalName(planet)} · day of ${dayOf(planet)} · square of ${Instrument.ORDER[planet] ?: ""}", color = Soft, fontSize = 13.sp, textAlign = TextAlign.Center)
            InscriptionBand(planet, Modifier.padding(horizontal = 16.dp, vertical = 8.dp))
            Text((if (rememberRingDragon(planet) != null) "The dragon round it wears the metal, stones and creatures of $planet. " else "The dragon round it bears $planet's glyph and its Latin name, ${Draco.LATIN[planet]}, in Theban letters along its back. ") +
                "The medallion's star and sides are written in ${SacredNames.HEBREW[planet]}, ${SacredNames.LATIN[planet]}: “${SacredNames.ENGLISH[planet]}”; its outer ring is the same name in Theban letters. ${SacredNames.SOURCE}", color = Dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(horizontal = 20.dp))
        } }
        item(key = "dragon:$planet") { FlowPicture("dragon__realm-${planet.lowercase()}", height = 420.dp) }
        item(key = "paintings:$planet") { PlanetPaintings(planet, Modifier.padding(top = 4.dp)) }   // Agrippa's images of the planet, painted (art skin)
        val d = data
        if (d == null) { item { Text("Opening the realm…", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        val (t, a, herbs) = d
        item { Folio("Throni: the throne and its powers", pc, initiallyOpen = true, key = "throne-$planet", summary = "Gods, Olympic spirit, intelligence and spirit") {
            SourceBadge("Liber 777 (1909), path $path", "", "public domain", accent); regnaLines(t, SeptemRegna.THRONE).forEach { (l, v) -> KV(l, v) } } }
        item { Folio("Gemmarium: stones", pc, key = "gems-$planet", summary = listOfNotNull(t["XL"], a["Stones"]).joinToString(" · ").take(100)) {
            SourceBadge("Liber 777 col. XL; the app's planet table", "", "", accent); regnaLines(t, SeptemRegna.GEMS).forEach { (l, v) -> KV(l, v) }; a["Stones"]?.let { KV("Stones (app table)", it) } } }
        item { Folio("Hortus: the garden", pc, key = "garden-$planet", summary = "${herbs.size} plants in Cunningham under $planet") {
            SourceBadge("Liber 777 col. XXXIX; Cunningham's Encyclopedia of Magical Herbs", "", "attributions as each book gives them", accent)
            regnaLines(t, SeptemRegna.GARDEN).forEach { (l, v) -> KV(l, v) }
            if (herbs.isNotEmpty()) KV("Cunningham (${herbs.size})", herbs.joinToString(", ") { it.name }) } }
        if (naturalMagic.value.isNotEmpty()) item { val g = naturalMagic.value.groupBy { it[1] }
            Folio("Natural magic: materials of $planet", pc, key = "greer-$planet", summary = g.entries.joinToString(" · ") { "${it.value.size} ${it.key}" }) {
                SourceBadge("Greer, The Encyclopedia of Natural Magic", "", "attributions as the book gives them; uses summarised", accent)
                g.forEach { (kind, rows) -> KV(kind.replaceFirstChar { it.uppercase() }, rows.joinToString(", ") { it[0] }) }
                naturalMagic.value.take(30).forEach { r -> KV(r[0], r[7].take(220) + (if (r.size > 9) "  (p. ${r[9]})" else "")) }
            } }
        item { Folio("Bestiarium: creatures", pc, key = "beasts-$planet", summary = t["XXXVIII"]?.take(100) ?: "") {
            SourceBadge("Liber 777 col. XXXVIII", "", "public domain", accent); regnaLines(t, SeptemRegna.BEASTS).forEach { (l, v) -> KV(l, v) } } }
        item { Folio("Metallurgia and perfumes", pc, key = "metal-$planet", summary = listOfNotNull(t["LXXXI"], t["XLII"]).joinToString(" · ").take(100)) {
            SourceBadge("Liber 777; Agrippa I.24-30 for the metal; the app's planet table", "", "", accent)
            regnaLines(t, SeptemRegna.METAL).forEach { (l, v) -> KV(l, v) }
            listOf("Incense", "Essential oil / anointing", "Candle", "Colours: King scale / Queen scale / common").forEach { k -> a[k]?.let { KV(k.substringBefore(':'), it) } } } }
        item { CoronaHymnorum(core, planet, pc) }
        item { Folio("Musica Sphaerarum and the word", pc, key = "music-$planet", summary = listOfNotNull(a["Greek vowel to tone"], a["Orphic hymn"]).joinToString(" · ").take(100)) {
            listOf("Greek vowel to tone" to "Vowel and tone", "Orphic hymn" to "Orphic hymn", "Psalm" to "Psalm", "Hebrew double letter / path / trump" to "Letter, path, trump",
                "Virtue to practise / vice to watch" to "Virtue and vice").forEach { (k, l) -> a[k]?.let { KV(l, it) } }
            PlanetTone(planet) } }
        item { val hours by produceState<List<PlanetaryHour>>(emptyList(), planet) { value = withContext(Dispatchers.Default) { runCatching {
                val eng = AstroEngine(); val now = ZonedDateTime.now(Settings.current.zone)
                (0..7).flatMap { eng.planetaryHours(now.toLocalDate().plusDays(it.toLong())) }.filter { it.ruler == planet && it.end.isAfter(now) }.take(6) }.getOrDefault(emptyList()) } }
            Folio("Chronographia: its hours", pc, key = "hours-$planet", summary = hours.firstOrNull()?.let { "Next: " + it.start.format(DateTimeFormatter.ofPattern("EEE h:mm a")) } ?: "") {
                hours.forEach { h -> KV(h.start.format(DateTimeFormatter.ofPattern("EEE d MMM")), h.start.format(DateTimeFormatter.ofPattern("h:mm a")) + " – " + h.end.format(DateTimeFormatter.ofPattern("h:mm a"))) } } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

private fun planetMetalName(p: String) = mapOf("Saturn" to "lead", "Jupiter" to "tin", "Mars" to "iron", "Sun" to "gold", "Venus" to "copper", "Mercury" to "quicksilver", "Moon" to "silver")[p] ?: ""
private fun dayOf(p: String) = mapOf("Saturn" to "Saturday", "Jupiter" to "Thursday", "Mars" to "Tuesday", "Sun" to "Sunday", "Venus" to "Friday", "Mercury" to "Wednesday", "Moon" to "Monday")[p] ?: ""

private fun regnaLines(t: Map<String, String>, cols: List<Pair<String, String>>): List<Pair<String, String>> = cols.mapNotNull { (c, l) -> t[c]?.let { l to it } }

/**
 * Typesetting of Liber 777 cells for reading (the stored text is unchanged): the reader's double brackets become the book's
 * single editorial brackets, words broken at a printed line end ("Volup- tuous") are joined, and spaced parentheses closed up.
 */
fun tidy777(v: String): String = v.replace("[[", "[").replace("]]", "]")
    .replace(Regex("(\\p{Ll})- (\\p{Ll})"), "$1$2").replace(Regex("\\(\\s+"), "(").replace(Regex("\\s+\\)"), ")")
