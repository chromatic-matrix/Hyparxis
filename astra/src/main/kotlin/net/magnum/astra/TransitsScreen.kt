package net.magnum.astra

import net.magnum.ui.FilterChip
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.*
import net.magnum.ui.*
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object TransitsState { val open = mutableStateOf(false) }

private val TDAY = DateTimeFormatter.ofPattern("EEEE d MMMM yyyy")
private val THM = DateTimeFormatter.ofPattern("h:mm a")

/** One day's transits: the moment used, the ranked hits, ingress and station flags, and the Moon's void windows touching the day. */
private class TransitDay(val at: ZonedDateTime, val hits: List<TransitReading.Hit>, val flags: List<TransitReading.Flag>, val voids: List<VoidWindow>)

/** Transiting positions and daily speeds (centred difference over a day; the next day's speed tells a station's turn). */
private fun sky(eng: AstroEngine, at: ZonedDateTime): Map<String, TransitReading.Moving> = Natal.BODIES.associateWith { p ->
    fun lon(z: ZonedDateTime) = eng.longitude(p, eng.time(z))
    fun speed(z: ZonedDateTime) = TransitReading.diff(lon(z.plusHours(12)), lon(z.minusHours(12)))
    TransitReading.Moving(lon(at), speed(at), speed(at.plusDays(1)))
}

private fun computeDay(date: LocalDate, today: Boolean): TransitDay {
    val eng = AstroEngine(); val zone = eng.place.zone
    val at = if (today) ZonedDateTime.now(zone) else date.atTime(12, 0).atZone(zone)
    val s = sky(eng, at); val natal = Natal.points(eng)
    val flags = TransitReading.stations(Natal.ASC, s) + TransitReading.ingresses(Natal.ASC, s)
    val start = date.atStartOfDay(zone); val end = date.plusDays(1).atStartOfDay(zone)
    val voids = listOf(start, at, end.minusMinutes(1)).mapNotNull { z -> runCatching { eng.voidWindow(eng.time(z)) }.getOrNull() }
        .distinctBy { it.end.toEpochSecond() / 60 }.filter { it.start.isBefore(end) && it.end.isAfter(start) && it.start.isBefore(it.end) }
    return TransitDay(at, TransitReading.transits(natal, Natal.ASC, s), flags, voids)
}

/**
 * Transits to your chart for any day: ranked (slower planet, tighter orb, angles and luminaries first), each with orb and motion,
 * a composed reading, the houses involved, a line for practice, and up to three passages from your mined books. Opened from the
 * Today page. All calculation off the main thread.
 */
@Composable
fun TransitsScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current; val core = remember { CoreDb.get(ctx) }
    var offset by rememberSaveable { mutableIntStateOf(0) }
    var tightOnly by rememberSaveable { mutableStateOf(false) }
    val date = LocalDate.now(Settings.current.zone).plusDays(offset.toLong())
    val data by produceState<TransitDay?>(null, offset, Natal.isSet) { value = null
        if (Natal.isSet) value = withContext(Dispatchers.Default) { runCatching { computeDay(date, offset == 0) }.getOrNull() } }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Transits to your chart", "Ranked by weight · whole-sign houses from your Ascendant · tropical", accent, onBack) }
        if (!Natal.isSet) {
            item { Section("Your chart is not set", accent) {
                Text("Transits are read against your natal chart. Enter your birth date, time and place in Settings, under Your birth data; it stays in this app's private storage on the phone.", fontSize = 14.sp, lineHeight = 20.sp)
                TextButton({ SettingsState.open.value = true }) { Text("Open Settings →") } } }
            return@LazyColumn
        }
        item { Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            TextButton({ offset-- }) { Text("‹ Previous day", fontSize = 13.sp) }
            Text(if (offset == 0) "Today" else date.format(DateTimeFormatter.ofPattern("EEE d MMM")), Modifier.weight(1f), textAlign = TextAlign.Center, color = accent, fontFamily = TitleFont, fontSize = 15.sp)
            TextButton({ offset++ }) { Text("Next day ›", fontSize = 13.sp) } } }
        item { Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            FilterChip(tightOnly, { tightOnly = true }, { Text("Tight only (≤ 1°)", fontSize = 13.sp) })
            FilterChip(!tightOnly, { tightOnly = false }, { Text("All in orb", fontSize = 13.sp) })
            if (offset != 0) TextButton({ offset = 0 }) { Text("Back to today", fontSize = 13.sp) } } }
        val d = data
        if (d == null) { item { OuroborosLoader("Reading the sky against your chart…") }; return@LazyColumn }
        item { Text(date.format(TDAY) + " · positions at " + d.at.format(THM) + (if (offset == 0) " (now)" else " (noon)"),
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp), fontSize = 12.sp, color = Dim) }
        item { Section("The sky this day", accent) {
            d.voids.forEach { v -> Text("☽ Moon void of course ${v.start.format(THM)}${if (v.start.toLocalDate() != date) " (${v.start.format(DateTimeFormatter.ofPattern("d MMM"))})" else ""} to ${v.end.format(THM)}" +
                "${if (v.end.toLocalDate() != date) " (${v.end.format(DateTimeFormatter.ofPattern("d MMM"))})" else ""}, after ${v.lastAspect ?: "no aspect in this sign"}; then into ${v.nextSign}. The tradition holds that what is begun while the Moon is void comes to little.",
                fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(bottom = 6.dp)) }
            d.flags.filter { it.kind == "station" }.forEach { Text("⏸ " + it.text, fontSize = 14.sp, lineHeight = 20.sp, color = accent, modifier = Modifier.padding(bottom = 6.dp)) }
            d.flags.filter { it.kind == "ingress" }.forEach { Text("→ " + it.text, fontSize = 14.sp, lineHeight = 20.sp, modifier = Modifier.padding(bottom = 6.dp)) }
            if (d.voids.isEmpty() && d.flags.isEmpty()) Text("No station, no sign change within three days, and no void Moon this day.", fontSize = 14.sp)
            Text("Void of course by the traditional rule (last Ptolemaic aspect to Sun–Saturn before the Moon leaves its sign). With whole-sign houses a change of sign is also a change of your house.", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
        } }
        val shown = d.hits.filter { !tightOnly || it.tight }
        item { Text("${d.hits.size} transit${if (d.hits.size == 1) "" else "s"} in orb, ${d.hits.count { it.tight }} within 1°. Tap one to read it.",
            Modifier.padding(horizontal = 16.dp, vertical = 6.dp), fontSize = 13.sp, color = Soft) }
        if (shown.isEmpty()) item { Text(if (tightOnly) "No transit within 1° this day; show all to see the wider ones." else "No transit in orb this day.", Modifier.padding(16.dp), fontSize = 14.sp) }
        items(shown, key = { "${it.transiting}-${it.aspect}-${it.natal}" }) { h -> TransitCard(h, core, date, accent) }
        item { Text("Orbs by transiting body: Moon, Mercury, Venus 1.5° (the Moon also when exact within twelve hours); Sun and Mars 2°; Jupiter and Saturn 3°; Uranus, Neptune, Pluto 2°. " +
            "Weight: slower planet, tighter orb, conjunction and hard aspects, applying, and the Sun, Moon, Ascendant and Midheaven as natal points count for more. " +
            "Days to exact are a straight-line estimate from today's speed. Readings are composed from the traditional natures of planets, aspects and houses; book passages are your books' own, from the mined records.",
            Modifier.padding(16.dp), fontSize = 12.sp, color = Dim, lineHeight = 17.sp) }
        item { Spacer(Modifier.height(32.dp)) }
    }
}

@Composable
private fun TransitCard(h: TransitReading.Hit, core: CoreDb, date: LocalDate, accent: Color) {
    val pc = PLANET_COLOR[h.transiting] ?: accent
    val motion = (if (h.applying) "applying" else "separating") + (h.days?.let { if (h.applying) ", ${TransitReading.span(it)} to exact" else ", exact ${TransitReading.span(it)} ago" } ?: if (h.stationary) ", at a station" else "")
    Folio("${GLYPH[h.transiting]?.let { "$it " } ?: ""}${h.transiting} ${h.aspect} ${GLYPH[h.natal]?.let { "$it " } ?: ""}${h.natal}", pc, key = "tr-$date-${h.transiting}-${h.aspect}-${h.natal}",
        summary = "orb ${"%.2f".format(h.orb)}° · $motion${if (h.retrograde) " · retrograde" else ""}") {
        Text(h.reading, fontFamily = BookFont, fontSize = 16.sp, lineHeight = 23.sp, color = Ink)
        Spacer(Modifier.height(6.dp))
        KV("Orb", "${"%.2f".format(h.orb)}° · $motion")
        KV("Transiting", "${h.transiting} at ${Natal.format(h.transitLon)}${if (h.retrograde) " (retrograde)" else ""}, your ${TransitReading.ord(h.transitHouse)} house")
        KV("Natal point", "${h.natal} at ${Natal.format(h.natalLon)}, your ${TransitReading.ord(h.natalHouse)} house" +
            if (h.ruledHouses.isNotEmpty()) "; rules your ${h.ruledHouses.joinToString(" and ") { TransitReading.ord(it) }}" else "")
        Text("For practice", Modifier.padding(top = 8.dp), color = pc, fontSize = 13.sp, fontFamily = TitleFont)
        Text(h.practice, fontSize = 14.sp, lineHeight = 20.sp, color = when (h.tone) { 1 -> Color(0xFF9FD8A0); -1 -> Color(0xFFE0A070); else -> Ink })
        val extra by produceState<Pair<List<Pair<String, List<String>>>, Map<String, String>>?>(null, h.transiting, h.aspect, h.natal) {
            value = withContext(Dispatchers.IO) { runCatching { books(core, h) to (if (h.transiting in TransitReading.SEVEN) core.planetAttrs(h.transiting) else emptyMap()) }.getOrDefault(emptyList<Pair<String, List<String>>>() to emptyMap()) } }
        val ex = extra
        if (ex == null) { Text("Looking in your books…", fontSize = 12.sp, color = Dim); return@Folio }
        if (ex.second.isNotEmpty()) {
            Text("${h.transiting} in magic", Modifier.padding(top = 8.dp), color = pc, fontSize = 13.sp, fontFamily = TitleFont)
            listOf("Incense", "Metal", "Colours: King scale / Queen scale / common", "Virtue to practise / vice to watch").forEach { k -> ex.second[k]?.let { KV(k.substringBefore(":"), it) } }
        }
        Text("From your books", Modifier.padding(top = 8.dp), color = pc, fontSize = 13.sp, fontFamily = TitleFont)
        if (ex.first.isEmpty()) Text("Your mined books hold no passage on this aspect, on ${h.transiting} in ${NatalReading.signOf(h.transitLon)}, or on your ${h.natal} in ${NatalReading.signOf(h.natalLon)} yet.", fontSize = 13.sp, color = Dim)
        ex.first.forEach { (on, r) -> Column(Modifier.padding(top = 6.dp)) {
            Text(on + (r[1].takeIf { it.isNotBlank() }?.let { " · ${it.replace('_', ' ')}" } ?: ""), fontSize = 12.sp, color = pc)
            Text(r[2], fontSize = 14.sp, lineHeight = 20.sp)
            Text(r[0] + (r[3].takeIf { it.isNotBlank() }?.let { ", p. $it" } ?: ""), fontSize = 12.sp, color = Dim) } }
        Text("The reading and practice line are composed from the tradition, not quoted; book passages are shown as mined, with their source.", Modifier.padding(top = 8.dp), fontSize = 12.sp, color = Dim)
    }
}

/** Up to three passages from the mined books: on the aspect itself, on the transiting planet in its sign, on the natal point in its sign (taken in turn). */
private fun books(core: CoreDb, h: TransitReading.Hit): List<Pair<String, List<String>>> {
    val onAspect = NatalReading.aspectEntities(h.transiting, h.aspect, h.natal).flatMap { e -> core.minedReadings(e) }.distinct().map { "${h.transiting} ${h.aspect} ${h.natal}" to it }
    val tSign = "${h.transiting} in ${NatalReading.signOf(h.transitLon)}"; val nSign = "${h.natal} in ${NatalReading.signOf(h.natalLon)}"
    val onT = core.minedReadings(tSign).map { tSign to it }; val onN = core.minedReadings(nSign).map { "Your $nSign" to it }
    val lists = listOf(onAspect, onT, onN); val out = mutableListOf<Pair<String, List<String>>>()
    var i = 0
    while (out.size < 3 && lists.any { it.size > i }) { lists.forEach { l -> if (out.size < 3 && l.size > i && out.none { it.second == l[i].second }) out += l[i] }; i++ }
    return out
}
