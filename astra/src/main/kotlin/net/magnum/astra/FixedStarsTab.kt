package net.magnum.astra

import net.magnum.ui.FilterChip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.FixedStars
import net.magnum.core.Natal
import net.magnum.ui.*
import java.time.ZonedDateTime

private const val ROBSON = "Robson, The Fixed Stars and Constellations in Astrology (1923)"

private class StarData(val stars: List<FixedStars.Star>, val texts: List<FixedStars.WithPoint>, val mansions: List<FixedStars.Mansion>, val rules: List<FixedStars.Rule>, val magOrbs: List<FixedStars.MagOrb>,
                       val today: Map<Int, Pair<Double, Double>>, val natal: Map<String, Double>?, val now: Map<String, Double>, val moonNow: Double, val nowPlace: String)

/**
 * Fixed stars by Robson: conjunctions of the natal chart's points and of the sky now with his stars (by longitude only, within his orb or
 * the app's 1° default), each with his nature, influence and his text for that planet, with the page; the Moon's mansion now by his limits
 * when the record has them; and a list of every star with today's longitude. Empty, saying "no source yet", until his record is mined.
 */
@Composable
internal fun FixedStarsTab(accent: Color) {
    val ctx = LocalContext.current
    val prefs = remember { ctx.getSharedPreferences("fixed_stars", android.content.Context.MODE_PRIVATE) }
    var custom by remember { mutableStateOf(prefs.getFloat("orb", -1f).takeIf { it > 0 }?.toDouble()) }
    var byMag by rememberSaveable { mutableStateOf(prefs.getBoolean("orb_by_mag", false)) }
    val data by produceState<StarData?>(null) { value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { runCatching {
        val core = net.magnum.core.CoreDb.get(ctx)
        val stars = core.fixedStars(); val now = ZonedDateTime.now(net.magnum.core.Settings.current.zone)
        val today = stars.mapNotNull { s -> s.lon1920?.let { s.id to FixedStars.precess(it, s.lat, now) } }.toMap()
        fun withLots(pts: Map<String, Double>, asc: Double): Map<String, Double> {
            val seven = pts.filterKeys { it in setOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn") }
            if (seven.size < 7) return pts
            val day = net.magnum.core.Hellenistic.isDay(asc, seven.getValue("Sun"))
            return pts + net.magnum.core.Lots.all(asc, seven, day).associate { "Lot of ${it.name}" to it.lon }
        }
        val natal = if (Natal.isSet) { val eng = net.magnum.core.AstroEngine(net.magnum.core.Place(Natal.placeName, Natal.lat, Natal.lon, Natal.BIRTH.zone)); withLots(Natal.points(eng), Natal.ASC) } else null
        val pl = net.magnum.core.Settings.current
        val c = net.magnum.core.AstroToolkit.chart(now, pl.name, pl.lat, pl.lon)
        StarData(stars, core.fixedStarTexts(), core.fixedStarMansions(), core.fixedStarRules(), core.fixedStarMagOrbs(), today, natal,
            withLots(c.bodies + mapOf("Ascendant" to c.asc, "Midheaven" to c.mc), c.asc), c.bodies.getValue("Moon"), pl.name) }.getOrNull() } }
    val d = data
    var q by rememberSaveable { mutableStateOf("") }
    LazyColumn(state = rememberKeptListState()) {
        item { Text("From $ROBSON: his star list, his natures and influences, with the page. Positions for today are computed by the app.",
            Modifier.padding(start = 14.dp, end = 14.dp, top = 12.dp), fontSize = 13.sp, color = Soft, lineHeight = 18.sp) }
        if (d == null) { item { OuroborosLoader("Placing the stars…") }; return@LazyColumn }
        if (d.stars.isEmpty()) { item { Text("No source yet: Robson's star list has not been read into this build. When it is, this tab shows which stars touch your chart and the sky now.",
            Modifier.padding(14.dp), fontSize = 14.sp, color = Dim, lineHeight = 19.sp) }; return@LazyColumn }
        val magMode = byMag && d.magOrbs.isNotEmpty()
        val orb = FixedStars.orb(d.rules, if (magMode) null else custom)
        // Robson's orb by magnitude per star, when chosen; a star outside his rule keeps the default and says so
        val starOrb: Map<Int, FixedStars.StarOrb>? = if (magMode) d.stars.associate { it.id to FixedStars.orbByMagnitude(it, d.magOrbs, orb) } else null
        val magSummary = d.magOrbs.joinToString(", ") { "mag. ${it.magnitude} ${FixedStars.dm(it.degrees)}" }
        val withinText = if (starOrb != null) "his orb for its magnitude" else "${orb.degrees}°"
        item { Column(Modifier.padding(horizontal = 14.dp, vertical = 6.dp)) {
            var how by rememberSaveable { mutableStateOf(false) }
            Text(if (magMode) "Orb: Robson's by magnitude ($magSummary); other stars ${orb.label}." else "Orb: ${orb.label}.", fontSize = 13.sp, color = Dim)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                FilterChip(!magMode && custom == null, { custom = null; byMag = false; prefs.edit().remove("orb").putBoolean("orb_by_mag", false).apply() }, label = { Text("Default", fontSize = 12.sp) })
                if (d.magOrbs.isNotEmpty()) FilterChip(magMode, { custom = null; byMag = true; prefs.edit().remove("orb").putBoolean("orb_by_mag", true).apply() }, label = { Text("Robson (by magnitude)", fontSize = 12.sp) })
                listOf(0.5, 1.0, 1.5, 2.0, 3.0).forEach { o -> FilterChip(!magMode && custom == o, { custom = o; byMag = false; prefs.edit().putFloat("orb", o.toFloat()).putBoolean("orb_by_mag", false).apply() }, label = { Text("$o°", fontSize = 12.sp) }) }
            }
            TextButton({ how = !how }) { Text(if (how) "Hide how this is worked out" else "How this is worked out") }
            if (how) {
            Text(FixedStars.PRECESSION_NOTE + " His 1920 places are taken as 1 Jan 1920.", fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
            FixedStars.hisPrecession(d.rules)?.let { r -> Text("Robson's own rate, for comparison (not used): ${r.text}" + (if (r.page.isNotBlank()) " (p. ${r.page})" else ""), fontSize = 12.sp, color = Dim, lineHeight = 16.sp) }
            Text("Conjunctions by longitude only (the star's latitude is shown).", Modifier.padding(top = 4.dp), fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
            d.rules.filter { it.kind == "orb" }.forEach { r -> Text("Robson on orbs: ${r.text}" + (if (r.page.isNotBlank()) " (p. ${r.page})" else ""), fontSize = 12.sp, color = Dim, lineHeight = 16.sp) }
            if (d.magOrbs.isNotEmpty()) Text("\"Robson (by magnitude)\" uses his orb for conjunction and opposition by the star's printed magnitude: $magSummary (" +
                d.magOrbs.map { it.page }.filter { it.isNotBlank() }.distinct().joinToString("; ").ifBlank { "no page in the record" } +
                "). Only conjunctions are shown here. A star of a half magnitude (2½), 5th or fainter, or with no printed magnitude is not in his rule and keeps the app's default; its line says so.",
                Modifier.padding(top = 4.dp), fontSize = 12.sp, color = Dim, lineHeight = 16.sp) }
        } }
        val starLons = d.stars.mapNotNull { s -> d.today[s.id]?.let { s to it.first } }
        if (d.natal != null) {
            // natal: the stars where they stood at birth
            val atBirth = d.stars.mapNotNull { s -> s.lon1920?.let { s to FixedStars.precess(it, s.lat, Natal.BIRTH).first } }
            val hits = if (starOrb != null) FixedStars.conjunctionsEach(d.natal, atBirth) { s -> starOrb[s.id]?.degrees ?: orb.degrees } else FixedStars.conjunctions(d.natal, atBirth, orb.degrees)
            item { Heading("YOUR NATAL CHART", accent) }
            if (hits.isEmpty()) item { Text("No star of Robson's list within $withinText of a natal point.", Modifier.padding(horizontal = 14.dp), fontSize = 13.sp, color = Dim) }
            items(hits, key = { "n|${it.point}|${it.star.id}" }) { h -> OrnateWrap(accent, style = CornerStyle.ZODIACAL) { HitRow(h, d.texts, accent, starOrb?.get(h.star.id)?.label ?: orb.label) } }
        } else item { Text("Set your birth data (Settings, Your birth data) to see the stars on your natal chart.", Modifier.padding(14.dp), fontSize = 13.sp, color = Dim) }
        val nowHits = if (starOrb != null) FixedStars.conjunctionsEach(d.now, starLons) { s -> starOrb[s.id]?.degrees ?: orb.degrees } else FixedStars.conjunctions(d.now, starLons, orb.degrees)
        item { Heading("THE SKY NOW · ${d.nowPlace}", accent) }
        if (nowHits.isEmpty()) item { Text("No star of Robson's list within $withinText of a planet or angle now.", Modifier.padding(horizontal = 14.dp), fontSize = 13.sp, color = Dim) }
        items(nowHits, key = { "s|${it.point}|${it.star.id}" }) { h -> OrnateWrap(accent, style = CornerStyle.ZODIACAL) { HitRow(h, d.texts, accent, starOrb?.get(h.star.id)?.label ?: orb.label) } }
        if (d.mansions.isNotEmpty()) {
            val m = FixedStars.mansionAt(d.moonNow, d.mansions)
            item { Heading("THE MOON'S MANSION NOW (ROBSON'S LIMITS)", accent) }
            item { OrnateWrap(accent, style = CornerStyle.LUNAR) { Column(Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                Text("Moon at ${Natal.format(d.moonNow)}.", fontSize = 13.sp, color = Soft)
                if (m == null) Text("No source yet: the record's mansions carry no limits the app can read.", fontSize = 13.sp, color = Dim)
                else { Text(listOfNotNull(m.n?.toString(), m.name.ifBlank { null }).joinToString(". "), color = accent, fontSize = 15.sp, fontFamily = TitleFont)
                    if (m.fromText.isNotBlank()) Text("Begins: ${m.fromText}", fontSize = 12.sp, color = Dim)
                    Text(m.signification.ifBlank { "No source yet for its signification." }, fontSize = 14.sp, lineHeight = 20.sp, fontFamily = BookFont)
                    Text("$ROBSON" + (if (m.page.isNotBlank()) " · p. ${m.page}" else ""), fontSize = 11.sp, color = Dim)
                    if (m.unsure.isNotBlank()) Unsure(m.unsure) }
            } } }
            // art skin: the painted images of the Moon's mansion by the equal division from 0° Aries (tropical), the app's mansion elsewhere
            val eq = (((d.moonNow % 360.0) + 360.0) % 360.0 / (360.0 / 28)).toInt().coerceIn(0, 27) + 1
            item(key = "mansion-paint") { Column { if (net.magnum.ui.MansionPaintings(eq, size = 120.dp))
                Text("These are the images of mansion $eq by the equal division from 0° Aries (tropical); Robson's limits above may place the Moon in another.",
                    Modifier.padding(horizontal = 16.dp), fontSize = 11.sp, color = Dim) } }
        }
        item { Heading("ALL STARS (${d.stars.size})", accent) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("Find a star or constellation") }, singleLine = true,
            trailingIcon = { ClearButton(q) { q = "" } }) }
        val list = d.stars.filter { q.isBlank() || "${it.name} ${it.otherNames} ${it.constellation} ${it.bayer}".contains(q, true) }
            .sortedBy { d.today[it.id]?.first ?: 999.0 }
        items(list, key = { "all|${it.id}" }) { s -> StarRow(s, d.today[s.id], d.texts, accent, starOrb?.get(s.id)?.label) }
        item { Tailpiece(1, accent); Spacer(Modifier.height(40.dp)) }
    }
}

@Composable private fun Heading(t: String, accent: Color) = Column {
    Text(t, Modifier.padding(start = 14.dp, top = 16.dp, bottom = 2.dp), color = accent, fontSize = 13.sp, fontFamily = TitleFont, letterSpacing = 2.sp)
    if (decorOn() && ornamentDensity() != OrnamentDensity.MINIMAL) SectionFlourish(accent, Modifier.fillMaxWidth(0.6f).padding(start = 14.dp))
}

@Composable private fun Unsure(what: String) =
    Text("A figure here was hard to read in the scan" + (if (what != "yes") " ($what)" else "") + "; check the page.", fontSize = 12.sp, color = Color(0xFFE0A050))

@Composable
private fun HitRow(h: FixedStars.Hit, texts: List<FixedStars.WithPoint>, accent: Color, orbLabel: String) {
    val s = h.star
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp)) {
        Text("${h.point} with ${s.name}", color = accent, fontSize = 15.sp, fontFamily = TitleFont)
        Text("${h.point} ${Natal.format(h.pointLon)} · star ${Natal.format(h.starLon)} · ${"%.2f".format(h.separation)}° apart in longitude" +
            (if (s.latText.isNotBlank() || s.lat != null) " · star's latitude ${s.latText.ifBlank { "%.2f°".format(s.lat) }}" else ""), fontSize = 12.sp, color = Soft, lineHeight = 16.sp)
        Text("Orb used: $orbLabel" + (if (s.magnitude.isNotBlank()) " · mag. ${s.magnitude}" else ""), fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
        if (s.nature.isNotBlank()) Text("Nature: ${s.nature}", fontSize = 13.sp)
        if (s.influence.isNotBlank()) Text(s.influence, fontSize = 14.sp, lineHeight = 20.sp, fontFamily = BookFont)
        val t = FixedStars.textFor(h.point, s.id, texts)
        if (t != null) { Text("With ${t.asPrinted.ifBlank { t.point }}:", Modifier.padding(top = 4.dp), fontSize = 12.sp, color = accent); Text(t.text, fontSize = 14.sp, lineHeight = 20.sp, fontFamily = BookFont)
            Text("$ROBSON" + (if (t.page.isNotBlank()) " · p. ${t.page}" else ""), fontSize = 11.sp, color = Dim) }
        else Text("Robson gives no text for ${s.name} with ${h.point} (no source yet).", fontSize = 12.sp, color = Dim)
        Text("$ROBSON" + (if (s.page.isNotBlank()) " · p. ${s.page}" else " · no page in the record"), fontSize = 11.sp, color = Dim)
        if (s.unsure.isNotBlank()) Unsure(s.unsure)
        HorizontalDivider(Modifier.padding(top = 4.dp), color = Dim.copy(alpha = 0.25f))
    }
}

@Composable
private fun StarRow(s: FixedStars.Star, today: Pair<Double, Double>?, texts: List<FixedStars.WithPoint>, accent: Color, orbLabel: String? = null) {
    val ctx = LocalContext.current
    var open by rememberSaveable("star|${s.id}") { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp)) {
        Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {   // art skin: the medallion of the sign the star stands in today
            today?.let { t -> PaintedPiece(ArtSkin.zodiacKeyAt(t.first), 30.dp, modifier = Modifier.padding(end = 8.dp)) }
            Text(s.name + (if (s.bayer.isNotBlank()) " · ${s.bayer}" else ""), color = accent, fontSize = 15.sp, fontFamily = TitleFont) }
        Text(listOfNotNull(today?.let { "today ${Natal.format(it.first)}" } ?: "no 1920 longitude in the record", s.lon1920Text.takeIf { it.isNotBlank() }?.let { "1920: $it" },
            s.magnitude.takeIf { it.isNotBlank() }?.let { "mag. $it" }, s.nature.takeIf { it.isNotBlank() }?.let { "nature $it" }).joinToString(" · "), fontSize = 12.sp, color = Soft)
        if (orbLabel != null) Text("Orb: $orbLabel", fontSize = 12.sp, color = Dim)
        TextButton({ open = !open }, contentPadding = PaddingValues(0.dp)) { Text(if (open) "Hide" else "Robson on this star →", fontSize = 13.sp) }
        if (open) {
            if (s.otherNames.isNotBlank()) KV("Other names", s.otherNames)
            if (s.constellation.isNotBlank()) KV("Constellation", s.constellation)
            if (s.latText.isNotBlank() || s.lat != null) KV("Latitude", s.latText.ifBlank { "%.2f°".format(s.lat) })
            if (s.ra.isNotBlank()) KV("Right ascension", s.ra); if (s.decl.isNotBlank()) KV("Declination", s.decl)
            if (s.name.equals("Regulus", true)) net.magnum.ui.ExtraPainting("star_regulus", maxHeight = 160.dp)   // art skin: the Regulus medallion
            if (s.influence.isNotBlank()) Text(s.influence, fontSize = 14.sp, lineHeight = 20.sp, fontFamily = BookFont)
            texts.filter { it.starId == s.id }.forEach { t -> Text("With ${t.asPrinted.ifBlank { t.point }}:", Modifier.padding(top = 4.dp), fontSize = 12.sp, color = accent)
                Text(t.text, fontSize = 14.sp, lineHeight = 20.sp, fontFamily = BookFont) }
            if (s.notes.isNotBlank()) Text(s.notes, Modifier.padding(top = 4.dp), fontSize = 13.sp, color = Soft)
            val con = remember(s.constellation) { runCatching { net.magnum.core.CoreDb.get(ctx).fixedStarConstellation(s.constellation) }.getOrNull() }
            con?.let { c -> Text("The constellation ${s.constellation}: " + listOf(c[0], c[1]).filter { it.isNotBlank() }.joinToString(". ") + (if (c[2].isNotBlank()) " (p. ${c[2]})" else ""),
                Modifier.padding(top = 4.dp), fontSize = 13.sp, color = Soft) }
            Text("$ROBSON" + (if (s.page.isNotBlank()) " · p. ${s.page}" else " · no page in the record"), fontSize = 11.sp, color = Dim)
            if (s.unsure.isNotBlank()) Unsure(s.unsure)
        }
        HorizontalDivider(Modifier.padding(top = 2.dp), color = Dim.copy(alpha = 0.2f))
    }
}
