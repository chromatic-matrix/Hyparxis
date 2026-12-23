package net.magnum.astra

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*
import org.json.JSONArray
import org.json.JSONObject

object ExtendedChartState { val open = mutableStateOf(false) }

private val SIGN = mapOf("Ari" to "Aries", "Tau" to "Taurus", "Gem" to "Gemini", "Can" to "Cancer", "Leo" to "Leo", "Vir" to "Virgo", "Lib" to "Libra", "Sco" to "Scorpio",
    "Sag" to "Sagittarius", "Cap" to "Capricorn", "Aqu" to "Aquarius", "Pis" to "Pisces")

/**
 * Extended natal chart (owner's own chart files, read 30 Nov 2026 into natal_extended.json): asteroids, comets, fixed
 * stars, Arabic/Greek lots, the other printed tables, and where his chart services disagree. Values are as printed;
 * "unreadable" items (lost sign glyphs in the astro-seek exports) are shown as such, never guessed.
 */
@Composable
fun ExtendedChartScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    // the chart files are read off the main thread (audit D-13); (read yet, the file or null)
    val jr by produceState<Pair<Boolean, JSONObject?>>(false to null) { value = true to kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { JSONObject(ctx.assets.open("natal_extended.json").bufferedReader().readText()) }.getOrNull() } }
    val j = jr.second
    val tabs = listOf("reading" to "Reading", "techniques" to "Placements in depth", "robson_stars" to "Fixed stars (Robson)", "asteroids" to "Asteroids", "comets" to "Comets", "fixed_stars" to "Fixed stars (your chart files)", "lots" to "Lots", "parans" to "Parans (Brady)", "other_tables" to "Tables", "disagreements" to "Disagreements")
    var tab by rememberSaveable { mutableStateOf(0) }
    var q by rememberSaveable { mutableStateOf("") }
    fun arr(k: String): List<JSONObject> = j?.optJSONArray(k)?.let { a -> (0 until a.length()).mapNotNull { a.opt(it) as? JSONObject ?: (a.opt(it) as? String)?.let { s -> JSONObject().put("text", s) } } } ?: emptyList()
    val rows = remember(tab, j) { arr(tabs[tab].first) }
    val interp by produceState<JSONObject?>(null) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching { JSONObject(ctx.assets.open("extended_interp.json").bufferedReader().readText()).optJSONObject("entries") }.getOrNull() } }
    Column(Modifier.fillMaxSize()) {
        OrnateWrap(accent, style = CornerStyle.ZODIACAL, radius = 14.dp) { Column {
        TopBar("Extended chart", "From your own chart files · values as printed", accent, onBack)
        ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = Color.Transparent) { tabs.forEachIndexed { i, (k, l) -> Tab(tab == i, { tab = i; q = "" }, text = { Text(if (k == "reading" || k == "techniques" || k == "robson_stars") l else "$l ${arr(k).size}") }) } }
        } }
        if (ornamentDensity() >= OrnamentDensity.RICH) BeadedRule(accent, Modifier.padding(horizontal = 24.dp))
        if (tabs[tab].first == "reading") { NatalReadingTab(accent); return@Column }
        if (tabs[tab].first == "techniques") { PlacementLoreTab(accent); return@Column }
        if (tabs[tab].first == "robson_stars") { FixedStarsTab(accent); return@Column }
        if (!jr.first) { Text("Opening…", Modifier.padding(16.dp), color = Dim); return@Column }
        if (j == null) { Text("Chart data not in this build.", Modifier.padding(16.dp)); return@Column }
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("Search") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } })
        LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
            items(rows.filter { q.isBlank() || it.toString().contains(q, true) }.take(400)) { o -> Section(title(tabs[tab].first, o), accent) {
                o.optString("sign").takeIf { it.isNotBlank() }?.let { sg -> SignMedallion(SIGN[sg] ?: sg, 44.dp) }   // art skin: the sign's medallion heads the entry
                fields(tabs[tab].first, o)
                interpKey(tabs[tab].first, o)?.let { k -> interp?.optJSONObject(k) }?.let { e -> InterpBlock(e, accent) }
                if (tabs[tab].first == "lots") o.optString("name").takeIf { it.isNotBlank() }?.let { LotBooksBlock(it, accent) } } }
            if (tabs[tab].first == "asteroids") item { Text("Asteroid names and signs lost in the astro-seek export are marked unreadable; the astro.com sheets are complete.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
            item { Tailpiece(0, accent) }
        }
    }
}

private fun title(tab: String, o: JSONObject): String = when (tab) {
    "asteroids", "comets" -> o.optString("name").ifBlank { "No. " + o.optString("number", "?") }
    "fixed_stars" -> o.optString("star") + (o.optString("aspected_point").takeIf { it.isNotBlank() }?.let { " · $it" } ?: "")
    "lots" -> o.optString("name"); "parans" -> o.optString("planet") + " · " + o.optString("star"); "other_tables" -> o.optString("title"); else -> o.optString("topic", o.optString("item", "Item"))
}

@Composable
private fun fields(tab: String, o: JSONObject) {
    if (tab == "other_tables") {
        val cols = o.optJSONArray("columns"); val rows = o.optJSONArray("rows") ?: JSONArray()
        cols?.let { c -> Text((0 until c.length()).joinToString(" · ") { c.getString(it) }, fontSize = 12.sp, color = Dim) }
        for (i in 0 until minOf(rows.length(), 80)) Text(rows.optJSONArray(i)?.let { r -> (0 until r.length()).joinToString("  ") { r.opt(it).toString() } } ?: rows.opt(i).toString(), fontSize = 13.sp)
        KV("Source", o.optString("source_file")); return
    }
    o.keys().asSequence().filter { it !in setOf("name", "star", "title", "sign_glyph_code") }.forEach { k ->
        val v = o.opt(k)?.toString().orEmpty(); if (v.isBlank() || v == "null") return@forEach
        KV(k.replace('_', ' '), if (k == "sign") SIGN[v] ?: v else v)
    }
}

/** The full natal reading: each planet with its place, condition, aspects, what your books say of it, its magic and how to work with it. */
@Composable
private fun NatalReadingTab(accent: Color) {
    if (!net.magnum.core.Natal.isSet) { Text("Set your birth data first (Settings, Your birth data).", Modifier.padding(16.dp), color = Dim); return }
    val ctx = LocalContext.current; val core = remember { net.magnum.core.CoreDb.get(ctx) }
    val data by produceState<List<Pair<net.magnum.core.NatalReading.Planet, List<List<String>>>>?>(null) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching {
        val n = net.magnum.core.Natal; val eng = net.magnum.core.AstroEngine(net.magnum.core.Place(n.placeName, n.lat, n.lon, n.BIRTH.zone))
        val pos = n.positions(eng); val sunUp = net.magnum.core.Hellenistic.isDay(n.ASC, pos.getValue("Sun"))   // by the horizon itself, as the Lots on this screen take it
        net.magnum.core.NatalReading.planets(pos, n.ASC, sunUp).map { p -> p to (core.minedReadings("${p.name} in ${p.sign}") +
            p.pairs.flatMap { (asp, other) -> net.magnum.core.NatalReading.aspectEntities(p.name, asp, other).flatMap { e -> core.minedReadings(e).map { r -> listOf(r[0], "$asp $other", r[2], r[3]) } } }.distinct()) } }.getOrDefault(emptyList()) } }
    val more by produceState<NatalExtras?>(null) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { runCatching { natalExtras() }.getOrNull() } }
    val d = data
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { Text("Each planet as it stands in your chart: its place and condition, what each of your books says of it in that sign (kept apart, with page), its correspondences in magic, and how to work with it. Whole-sign houses from your Ascendant; day or night chart by the Sun.", Modifier.padding(14.dp), fontSize = 13.sp, color = Dim, lineHeight = 18.sp) }
        if (d == null) item { net.magnum.ui.OuroborosLoader("Reading your chart…") }
        else items(d) { (p, books) -> val pc = (net.magnum.ui.PLANET_COLOR[p.name] ?: accent)
            Section("${net.magnum.ui.GLYPH[p.name] ?: ""} ${p.name} in ${p.sign} · %.0f° · house ${p.house}".format(p.degree), pc) {
                KV("Condition", p.dignities.ifEmpty { listOf("peregrine (no essential dignity)") }.joinToString(", "))
                KV("House ${p.house}", net.magnum.core.NatalReading.HOUSE_TOPICS[p.house - 1])
                if (p.aspects.isNotEmpty()) KV("Aspects", p.aspects.joinToString(" · "))
                if (books.isEmpty()) Text("Your mined books hold no reading of ${p.name} in ${p.sign} yet.", fontSize = 13.sp, color = Dim)
                books.groupBy { it[0] }.forEach { (book, rows) -> Text(book, Modifier.padding(top = 8.dp), color = pc, fontSize = 13.sp)
                    rows.forEach { r -> if (r[1].startsWith("conjunct") || r[1].startsWith("trine") || r[1].startsWith("square") || r[1].startsWith("sextile") || r[1].startsWith("opposite"))
                        Text("${p.name} ${r[1]}: ", fontSize = 13.sp, color = pc); Text(r[2], fontSize = 14.sp, lineHeight = 20.sp) }
                    Text("p. " + rows.map { it[3] }.filter { it.isNotBlank() }.distinct().joinToString(", "), fontSize = 12.sp, color = Dim) }
                val attrs = remember(p.name) { core.planetAttrs(p.name) }
                Text("In magic", Modifier.padding(top = 8.dp), color = pc, fontSize = 13.sp)
                listOf("Incense", "Metal", "Stones", "Colours: King scale / Queen scale / common", "Orphic hymn", "Virtue to practise / vice to watch").forEach { k -> attrs[k]?.let { KV(k.substringBefore(":"), it) } }
                Text("How to work with it", Modifier.padding(top = 8.dp), color = pc, fontSize = 13.sp)
                p.guidance.forEach { Text("• $it", fontSize = 14.sp, lineHeight = 20.sp) }
                Text("Working rules composed from traditional practice (dignity, house), not quoted from one book.", fontSize = 12.sp, color = Dim)
            } }
        more?.let { m -> item { NatalExtrasSections(m, accent) } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** The angles, the two chief Lots and the aspects between natal points, each with a composed reading. */
private class NatalExtras(val asc: Double, val mc: Double, val ascText: String, val mcText: String, val day: Boolean, val lots: List<net.magnum.core.NatalReading.Lot>,
                          val aspects: List<Pair<net.magnum.core.Natal.Aspect, String>>)

private fun natalExtras(): NatalExtras {
    val n = net.magnum.core.Natal; val nr = net.magnum.core.NatalReading
    val pos = n.positions(net.magnum.core.AstroEngine(net.magnum.core.Place(n.placeName, n.lat, n.lon, n.BIRTH.zone)))
    val (day, lots) = nr.lots(n.ASC, pos.getValue("Sun"), pos.getValue("Moon"))
    val asp = n.natalAspects(pos + mapOf("Ascendant" to n.ASC, "Midheaven" to n.MC), 6.0).filterNot { setOf(it.a, it.b) == setOf("Ascendant", "Midheaven") }
    return NatalExtras(n.ASC, n.MC, nr.ascendantReading(n.ASC, pos), nr.midheavenReading(n.MC, n.ASC, pos), day, lots, asp.map { it to nr.aspectReading(it.a, it.name, it.b) })
}

@Composable
private fun NatalExtrasSections(m: NatalExtras, accent: Color) {
    val nr = net.magnum.core.NatalReading
    Section("The angles", accent) {
        KV("Ascendant", net.magnum.core.Natal.format(m.asc)); Text(m.ascText, fontFamily = BookFont, fontSize = 16.sp, lineHeight = 23.sp)
        Spacer(Modifier.height(8.dp))
        KV("Midheaven", net.magnum.core.Natal.format(m.mc)); Text(m.mcText, fontFamily = BookFont, fontSize = 16.sp, lineHeight = 23.sp)
        Text("Composed from the signs' traditional natures and their lords; whole-sign houses.", Modifier.padding(top = 6.dp), fontSize = 12.sp, color = Dim)
    }
    Section("Lots of Fortune and Spirit", accent) {
        Text("A ${if (m.day) "day" else "night"} chart (the Sun ${if (m.day) "above" else "below"} the horizon). By day Fortune = Ascendant + Moon − Sun and Spirit = Ascendant + Sun − Moon; by night the two are reversed (Fortune = Ascendant + Sun − Moon, Spirit = Ascendant + Moon − Sun).",
            fontSize = 13.sp, color = Soft, lineHeight = 18.sp)
        m.lots.forEach { l -> Text(l.name, Modifier.padding(top = 8.dp), color = accent, fontSize = 13.sp, fontFamily = TitleFont)
            KV("Place", "${net.magnum.core.Natal.format(l.lon)} · your ${net.magnum.core.TransitReading.ord(l.house)} house")
            KV("Formula used", l.formula); KV("Lord", "${GLYPH[l.lord] ?: ""} ${l.lord}")
            Text("The tradition reads ${l.name.removePrefix("Lot of ")} as ${l.meaning}. Here it falls in ${l.sign} (${nr.SIGN_KEYS[l.sign]}), in the house of ${nr.HOUSE_TOPICS[l.house - 1]}, so those matters carry it; its lord ${l.lord} shows how it is delivered.",
                fontFamily = BookFont, fontSize = 16.sp, lineHeight = 23.sp) }
    }
    Section("Aspects between your planets (orb ≤ 6°)", accent) {
        if (m.aspects.isEmpty()) Text("No Ptolemaic aspect within 6°.", fontSize = 14.sp)
        m.aspects.forEach { (a, text) -> Text("${GLYPH[a.a] ?: ""} ${a.a} ${a.name} ${GLYPH[a.b] ?: ""} ${a.b} · orb %.1f°".format(a.orb), Modifier.padding(top = 8.dp), color = PLANET_COLOR[a.a] ?: accent, fontSize = 13.sp)
            Text(text, fontSize = 14.sp, lineHeight = 20.sp) }
        Text("Readings composed from the planets' natures and the aspects' traditional meaning; your books' readings of each aspect are under the planet above.", Modifier.padding(top = 6.dp), fontSize = 12.sp, color = Dim)
    }
}

private fun interpKey(tab: String, o: JSONObject): String? = when (tab) {
    "asteroids", "comets", "lots" -> o.optString("name"); "fixed_stars", "parans" -> o.optString("star"); else -> null }?.takeIf { it.isNotBlank() }

/** The interpretation of an extended placement: what it is, its myth, its meaning, its magic, how to use it, and your books' rows. */
@Composable
private fun InterpBlock(e: JSONObject, accent: Color) {
    var open by rememberSaveable(e.optString("what")) { mutableStateOf(false) }
    TextButton({ open = !open }) { Text(if (open) "Hide the meaning" else "What it means, its magic, how to use it →") }
    if (!open) return
    listOf("what" to "What it is", "myth" to "Myth and name", "meaning" to "Meaning", "in_magic" to "In magic", "how_to_use" to "How to use it").forEach { (k, l) ->
        e.optString(k).takeIf { it.isNotBlank() }?.let { Text(l, Modifier.padding(top = 6.dp), color = accent, fontSize = 13.sp); Text(it, fontSize = 14.sp, lineHeight = 20.sp) } }
    e.optJSONArray("books")?.takeIf { it.length() > 0 }?.let { b -> Text("In your books", Modifier.padding(top = 6.dp), color = accent, fontSize = 13.sp)
        for (i in 0 until b.length()) { val r = b.optJSONObject(i) ?: continue; Text(r.optString("text"), fontSize = 14.sp, lineHeight = 20.sp); Text(r.optString("title") + (r.optString("page").takeIf { it.isNotBlank() }?.let { ", p. $it" } ?: ""), fontSize = 12.sp, color = Dim) } }
    e.optJSONArray("sources")?.let { s -> Text("Tradition: " + (0 until s.length()).joinToString("; ") { s.optString(it) }, Modifier.padding(top = 4.dp), fontSize = 12.sp, color = Dim) }
    if (e.optString("status") == "composed") Text("Written for the app from the tradition (composed), with your books' rows where they exist.", fontSize = 12.sp, color = Dim)
}
