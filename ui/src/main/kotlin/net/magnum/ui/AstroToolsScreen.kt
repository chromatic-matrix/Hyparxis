package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import net.magnum.core.AstroEngine
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.AstroToolkit
import net.magnum.core.AstroToolkit.Zodiac
import net.magnum.core.Houses
import net.magnum.core.Natal
import net.magnum.core.Settings
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private val WHEN = DateTimeFormatter.ofPattern("EEE d MMM yyyy, h:mm:ss a z")

/** Astrology toolkit: return charts, horary, synastry and composite. */
@Composable
fun AstroToolsScreen(accent: Color, onBack: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Astrology toolkit", "Returns · horary · synastry · places · parans · transits", accent, onBack)
        ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = Color.Transparent) {
            listOf("Returns", "Horary", "Synastry", "Places", "Parans", "Transits", "Releasing", "Images").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) }
        }
        when (tab) { 0 -> ReturnsTab(accent); 1 -> HoraryTab(accent); 2 -> SynastryTab(accent); 3 -> PlacesTab(accent); 4 -> ParansTab(accent); 5 -> TransitsTab(accent); 6 -> ReleasingTab(accent); else -> ImagesTab(accent) }
    }
}

@Composable
private fun ChartBlock(c: AstroToolkit.Chart, accent: Color) {
    Text(c.at.format(WHEN) + " · " + c.placeName, fontSize = 13.sp, color = accent)
    Text("Ascendant ${Natal.format(c.asc)} · Midheaven ${Natal.format(c.mc)} · houses: ${c.system.label}" + if (c.cusps == null) " (not defined here; whole sign used)" else "", fontSize = 12.sp, color = Dim)
    c.bodies.forEach { (b, l) -> Text("$b  ${Natal.format(l)}  · house ${c.house(l)}", fontSize = 13.sp) }
}

@Composable
private fun ReturnsTab(accent: Color) {
    var year by remember { mutableIntStateOf(java.time.LocalDate.now().year) }
    var atHome by rememberSaveable { mutableStateOf(true) }
    if (!Natal.isSet) { Text("Set your birth data first (Settings, Your birth data). Returns are found from your natal Sun and Moon.", Modifier.padding(16.dp), color = Dim); return }
    val here = Settings.current
    val pl = if (atHome) net.magnum.core.Place(Natal.placeName, Natal.lat, Natal.lon, Natal.BIRTH.zone) else here
    val rs = remember(year, atHome) { runCatching { Zodiac.values().flatMap { z ->
        listOf(AstroToolkit.solarReturn(Natal.BIRTH, year, z, pl.name, pl.lat, pl.lon, pl.zone),
               AstroToolkit.lunarReturn(Natal.BIRTH, ZonedDateTime.now(pl.zone), z, pl.name, pl.lat, pl.lon)) } } }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), state = net.magnum.ui.rememberKeptListState()) {
        item { Row { TextButton({ year-- }) { Text("‹ ${year - 1}") }; Text("$year", Modifier.padding(12.dp), fontSize = 18.sp, color = accent); TextButton({ year++ }) { Text("${year + 1} ›") } }
            Row { FilterChip(atHome, { atHome = true }, { Text("Birth place") }); Spacer(Modifier.width(8.dp)); FilterChip(!atHome, { atHome = false }, { Text("Where I am (${here.name})") }) }
            Text("Tropical and Golden Dawn sidereal returns side by side. The sidereal return falls later each year by the precession since birth (about 50″ a year).", fontSize = 12.sp, color = Dim) }
        rs.getOrNull()?.forEach { r -> item { Section("${r.kind} · ${r.zodiac.label}", accent) { ChartBlock(r.chart, accent) } } }
        rs.exceptionOrNull()?.let { e -> item { Text("Could not compute: ${e.message}", color = Dim) } }
    }
}

@Composable
private fun HoraryTab(accent: Color) {
    var q by remember { mutableIntStateOf(6) }
    var cast by remember { mutableStateOf<AstroToolkit.Horary?>(null) }
    var system by remember { mutableStateOf(Houses.System.REGIOMONTANUS) }
    val here = Settings.current
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), state = net.magnum.ui.rememberKeptListState()) {
        item { Text("Hold the question clearly in mind, choose what it concerns, then cast. The chart is for this moment and your current place (${here.name}).", fontSize = 12.sp, color = Dim) }
        item { Row { listOf(Houses.System.REGIOMONTANUS, Houses.System.WHOLE).forEach { s -> FilterChip(system == s, { system = s }, { Text(s.label) }); Spacer(Modifier.width(8.dp)) } }
            Button({ cast = AstroToolkit.horary(ZonedDateTime.now(here.zone), here.name, here.lat, here.lon, AstroToolkit.QUESTIONS[q].second, system) }) { Text("Cast the chart now · " + AstroToolkit.ord(AstroToolkit.QUESTIONS[q].second) + " house") } }
        item { AstroToolkit.QUESTIONS.forEachIndexed { i, (label, h) ->
            Text("${AstroToolkit.ord(h)} house · $label", Modifier.fillMaxWidth().clickable { q = i }.padding(vertical = 6.dp), color = if (q == i) accent else Ink, fontSize = 13.sp) } }
        cast?.let { h ->
            item { Section("Considerations before judgement", accent) { h.considerations.forEach { Text("· $it", fontSize = 13.sp) } } }
            item { Section("Significators", accent) { h.testimonies.forEach { Text("· $it", fontSize = 13.sp) }
                Text("Aspect orbs here are the app's default (8°, 12° with the Moon), not one author's table.", fontSize = 12.sp, color = Dim) } }
            item { Section("The chart", accent) { ChartBlock(h.chart, accent) } }
        }
    }
}

@Composable
private fun SynastryTab(accent: Color) {
    val ctx = LocalContext.current; val store = remember { AstroToolkit.People(ctx) }
    var people by remember { mutableStateOf(store.all()) }
    var pick by remember { mutableStateOf<AstroToolkit.Person?>(null) }
    var adding by rememberSaveable { mutableStateOf(false) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), state = net.magnum.ui.rememberKeptListState()) {
        item { Text("People are kept on this phone only. Compare your chart with theirs, and see the composite (midpoint) chart.", fontSize = 12.sp, color = Dim) }
        if (!Natal.isSet) item { Text("Set your own birth data first (Settings, Your birth data).", color = Dim) }
        items(people.size) { i -> val p = people[i]
            Row(Modifier.fillMaxWidth().clickable { pick = p }.padding(vertical = 8.dp)) { Text(p.name, Modifier.weight(1f), color = if (pick == p) accent else Ink)
                TextButton({ store.remove(p.name); people = store.all(); if (pick == p) pick = null }) { Text("Remove") } } }
        item { TextButton({ adding = !adding }) { Text(if (adding) "Cancel" else "Add a person") } }
        if (adding) item { AddPerson { store.save(it); people = store.all(); adding = false; pick = it } }
        val p = pick
        if (p != null && Natal.isSet) {
            val mine = AstroToolkit.points(AstroToolkit.Person("You", Natal.BIRTH, Natal.placeName, Natal.lat, Natal.lon)); val theirs = AstroToolkit.points(p)
            item { Section("Your planets to ${p.name}'s", accent) {
                AstroToolkit.interAspects(mine, theirs).forEach { a -> Text("Your ${a.a} ${a.aspect} their ${a.b} · %.1f°".format(a.orb), fontSize = 13.sp) } } }
            val comp = AstroToolkit.composite(mine, theirs)
            item { Section("Composite chart (midpoints)", accent) {
                comp.forEach { (k, v) -> Text("$k  ${Natal.format(v)}", fontSize = 13.sp) }
                Text("Aspects within the composite", fontSize = 12.sp, color = accent, modifier = Modifier.padding(top = 8.dp))
                AstroToolkit.interAspects(comp, comp, sameSet = true).forEach { a -> Text("${a.a} ${a.aspect} ${a.b} · %.1f°".format(a.orb), fontSize = 13.sp) } } }
            item { Section("Davison relationship chart", accent) {
                val dv = remember(p.name) { runCatching { AstroToolkit.davison(AstroToolkit.Person("You", Natal.BIRTH, Natal.placeName, Natal.lat, Natal.lon), p) }.getOrNull() }
                if (dv == null) Text("Not computable for these two births.", color = Dim) else { ChartBlock(dv, accent)
                    Text("Unlike the composite, this is a real sky: the moment halfway between your two births, at the place halfway between your birthplaces. It can be progressed and transited like any chart.", fontSize = 12.sp, color = Dim) } } }
        }
    }
}

@Composable
private fun AddPerson(save: (AstroToolkit.Person) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }; var whenS by rememberSaveable { mutableStateOf("1990-01-01T12:00") }
    var zone by remember { mutableStateOf(ZoneId.systemDefault().id) }; var place by rememberSaveable { mutableStateOf("") }
    var lat by rememberSaveable { mutableStateOf("") }; var lon by rememberSaveable { mutableStateOf("") }; var err by rememberSaveable { mutableStateOf("") }
    Column {
        OutlinedTextField(name, { name = it }, label = { Text("Name") })
        OutlinedTextField(whenS, { whenS = it }, label = { Text("Birth (yyyy-mm-ddThh:mm, local time)") })
        OutlinedTextField(zone, { zone = it }, label = { Text("Time zone (e.g. America/New_York)") })
        OutlinedTextField(place, { place = it }, label = { Text("Birth place") })
        Row { OutlinedTextField(lat, { lat = it }, Modifier.weight(1f), label = { Text("Latitude (N +)") }); Spacer(Modifier.width(6.dp))
            OutlinedTextField(lon, { lon = it }, Modifier.weight(1f), label = { Text("Longitude (E +)") }) }
        if (err.isNotBlank()) Text(err, color = Color(0xFFE08080), fontSize = 12.sp)
        Button({ runCatching { AstroToolkit.Person(name.trim().ifBlank { error("name") }, LocalDateTime.parse(whenS.trim()).atZone(ZoneId.of(zone.trim())), place.trim(), lat.trim().toDouble(), lon.trim().toDouble()) }
            .onSuccess(save).onFailure { err = "Check the fields: ${it.message}" } }) { Text("Save") }
    }
}

@Composable
private fun ParansTab(accent: Color) {
    if (!Natal.isSet) { Text("Set your birth data first (Settings, Your birth data).", Modifier.padding(16.dp), color = Dim); return }
    var orb by remember { mutableStateOf(4.0) }
    val ps = remember(orb) { runCatching { AstroToolkit.parans(Natal.BIRTH, Natal.lat, orb) } }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), state = net.magnum.ui.rememberKeptListState()) {
        item { Text("Parans of your birth day at your birth latitude (%.2f°): two bodies on the angles at the same moment. Planets and Regulus; more fixed stars will join once a checked star catalogue is added.".format(Natal.lat), fontSize = 12.sp, color = Dim)
            Row { listOf(2.0, 4.0, 8.0).forEach { o -> FilterChip(orb == o, { orb = o }, { Text("within ${o.toInt()} min") }); Spacer(Modifier.width(6.dp)) } } }
        ps.getOrNull()?.let { l -> if (l.isEmpty()) item { Text("None within the orb.", color = Dim) }
            items(l.size) { i -> val p = l[i]; Text("${p.a} ${p.aEvent} while ${p.b} ${p.bEvent} · %.1f min".format(p.minutes), Modifier.padding(vertical = 4.dp), fontSize = 13.sp) } }
        item { Text("The Moon moves about 13° a day, so its parans are approximate.", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(vertical = 8.dp)) }
    }
}

@Composable
private fun TransitsTab(accent: Color) {
    val ctx = LocalContext.current
    if (!Natal.isSet) { Text("Set your birth data first (Settings, Your birth data).", Modifier.padding(16.dp), color = Dim); return }
    var on by remember { mutableStateOf(TransitAlerts.enabled(ctx)) }; var hr by remember { mutableIntStateOf(TransitAlerts.hour(ctx)) }
    val perm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    val xs = remember { runCatching { AstroToolkit.exactTransits(Natal.points(net.magnum.core.AstroEngine()), ZonedDateTime.now(Natal.BIRTH.zone), 30) } }
    val f = DateTimeFormatter.ofPattern("EEE d MMM, h:mm a")
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), state = net.magnum.ui.rememberKeptListState()) {
        item { Section("Daily alert", accent) {
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Text("Notify me each morning of transits exact that day", Modifier.weight(1f), fontSize = 13.sp)
                Switch(on, { v -> on = v; TransitAlerts.set(ctx, v, hr); if (v && android.os.Build.VERSION.SDK_INT >= 33) perm.launch(android.Manifest.permission.POST_NOTIFICATIONS) }) }
            Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Text("At $hr:00", Modifier.weight(1f), fontSize = 13.sp)
                TextButton({ hr = (hr + 23) % 24; TransitAlerts.set(ctx, on, hr) }) { Text("−1 h") }; TextButton({ hr = (hr + 1) % 24; TransitAlerts.set(ctx, on, hr) }) { Text("+1 h") } } } }
        item { Text("Exact in the next 30 days (Sun to Pluto to your natal planets and angles; the Moon is left out)", fontSize = 12.sp, color = accent, modifier = Modifier.padding(vertical = 8.dp)) }
        xs.getOrNull()?.let { l -> items(l.size) { i -> val x = l[i]; Text("${x.at.format(f)} · ${x.transiting} ${x.aspect} natal ${x.natal}", Modifier.padding(vertical = 3.dp), fontSize = 13.sp) } }
    }
}

@Composable
private fun ReleasingTab(accent: Color) {
    val ctx = LocalContext.current
    if (!Natal.isSet) { Text("Set your birth data first (Settings, Your birth data).", Modifier.padding(16.dp), color = Dim); return }
    var fromSpirit by rememberSaveable { mutableStateOf(true) }
    val now = ZonedDateTime.now(Natal.BIRTH.zone); val f = DateTimeFormatter.ofPattern("d MMM yyyy")
    val data = remember(fromSpirit) { runCatching {
        val core = net.magnum.core.CoreDb.get(ctx); val pos = Natal.positions(net.magnum.core.AstroEngine()); val sun = pos.getValue("Sun"); val moon = pos.getValue("Moon")
        val day = net.magnum.core.Hellenistic.isDay(Natal.ASC, sun)
        val fort = net.magnum.core.Hellenistic.fortune(Natal.ASC, sun, moon, day); val spi = net.magnum.core.Hellenistic.spirit(Natal.ASC, sun, moon, day)
        val lot = if (fromSpirit) spi else fort
        Triple(net.magnum.core.Hellenistic.sign(fort), net.magnum.core.Hellenistic.sign(lot),
            net.magnum.core.Hellenistic.releasing(net.magnum.core.Hellenistic.sign(lot), Natal.BIRTH, core.zrYears(), now.plusYears(25)).filter { it.first.end.isAfter(now.minusYears(3)) }) } }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), state = net.magnum.ui.rememberKeptListState()) {
        item { Row { FilterChip(fromSpirit, { fromSpirit = true }, { Text("From Spirit (career, action)") }); Spacer(Modifier.width(6.dp)); FilterChip(!fromSpirit, { fromSpirit = false }, { Text("From Fortune (body, health)") }) }
            Text("Zodiacal releasing (Vettius Valens, as set out by Brennan). Level 1 in 360-day years, level 2 in 30-day months. ★ marks peaks: signs angular to Fortune (the 10th from it strongest). ⇄ marks the loosing of the bond.", fontSize = 12.sp, color = Dim) }
        data.exceptionOrNull()?.let { e -> item { Text("Could not calculate: ${e.message}", color = Dim) } }
        data.getOrNull()?.let { (fs, lotSign, periods) ->
            item { Text("Lot sign: $lotSign · Fortune in $fs", fontSize = 12.sp, color = accent) }
            periods.forEach { (l1, l2s) ->
                val cur = !now.isBefore(l1.start) && now.isBefore(l1.end)
                item { Section((if (cur) "Now · " else "") + "${l1.sign}  ${l1.start.format(f)} – ${l1.end.format(f)}" + (net.magnum.core.Hellenistic.angularToFortune(l1.sign, fs)?.let { "  ★ ${AstroToolkit.ord(it)} from Fortune" } ?: ""), accent) {
                    if (cur) l2s.forEach { p -> val here = !now.isBefore(p.start) && now.isBefore(p.end)
                        Text((if (here) "▶ " else "   ") + "${p.sign}  ${p.start.format(f)} – ${p.end.format(f)}" + (if (p.loosing) "  ⇄ loosing of the bond" else "") +
                            (net.magnum.core.Hellenistic.angularToFortune(p.sign, fs)?.let { "  ★" } ?: ""), fontSize = 12.sp, color = if (here) accent else Ink) }
                    else Text("${l2s.size} sub-periods" + (if (l2s.any { it.loosing }) " · loosing of the bond in ${l2s.first { it.loosing }.start.format(f)}" else ""), fontSize = 12.sp, color = Dim) } }
            }
        }
    }
}

@Composable
private fun ImagesTab(accent: Color) {
    val here = Settings.current; val now = remember { ZonedDateTime.now(here.zone) }
    val f = DateTimeFormatter.ofPattern("EEE d MMM, h:mm a"); val h = DateTimeFormatter.ofPattern("h:mm a")
    var rel by remember { mutableIntStateOf(3) }
    val pn = remember { runCatching { net.magnum.core.ImageMagic.perfectNature(now, 3) }.getOrDefault(emptyList()) }
    val mold = remember { runCatching { net.magnum.core.ImageMagic.moldWindows(now, here, 30) }.getOrDefault(emptyMap()) }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), state = net.magnum.ui.rememberKeptListState()) {
        item { Section("Paired images (Thabit, De Imaginibus)", accent) {
            Text("Make the first image under a good horary chart now. The second is made when the sign on the relationship's house of that first chart rises.", fontSize = 12.sp, color = Dim)
            net.magnum.core.ImageMagic.RELATION.forEachIndexed { i, (l, hs) -> Text("$l (house $hs)", Modifier.fillMaxWidth().clickable { rel = i }.padding(vertical = 4.dp), color = if (rel == i) accent else Ink, fontSize = 13.sp) }
            val c = remember { AstroToolkit.chart(now, here.name, here.lat, here.lon, Houses.System.REGIOMONTANUS) }
            val house = net.magnum.core.ImageMagic.RELATION[rel].second; val sg = net.magnum.core.ImageMagic.sign(c.cusp(house))
            val times = remember(rel) { runCatching { net.magnum.core.ImageMagic.nextRisings(sg, now, here, 3) }.getOrDefault(emptyList()) }
            Text("First image now: ${AstroToolkit.signOf(c.asc)} rising (" + (if (net.magnum.core.ImageMagic.commanding(net.magnum.core.ImageMagic.sign(c.asc))) "commanding" else "obeying") + "). Second image: when ${net.magnum.core.SIGNS[sg]} rises (" + (if (net.magnum.core.ImageMagic.commanding(sg)) "commanding" else "obeying") + ").", fontSize = 13.sp)
            times.forEach { Text("· ${it.format(f)}", fontSize = 13.sp) }
            Text("Commanding signs Aries to Virgo, obeying Libra to Pisces, as the commentary corrects the text (pp. 29-30). Houses: Regiomontanus at ${here.name}.", fontSize = 12.sp, color = Dim) } }
        item { Section("Carving the mold, part by part (Thabit)", accent) {
            net.magnum.core.ImageMagic.PARTS.forEach { p -> val w = mold[p.part]
                Text("${p.part}: " + (w?.let { "${it.first.format(f)} – ${it.second.format(h)}" } ?: "no window in the next 30 days"), fontSize = 13.sp)
                Text(p.rule, fontSize = 12.sp, color = Dim) }
            Text("First window for each part in the next 30 days at ${here.name}. Combustion within 9°, aspects within 8°.", fontSize = 12.sp, color = Dim) } }
        item { Section("Perfect Nature (Picatrix, via Warnock)", accent) {
            pn.forEach { (a, b) -> Text("${a.format(f)} – ${b.format(h)}", fontSize = 13.sp) }
            Text("The Moon between 0°01' and 0°59' Aries, when the sages performed the working each year (The Celestial Way).", fontSize = 12.sp, color = Dim) } }
    }
}

/** Astrocartography and relocation: your planetary lines on a world grid, the lines near a place, and your chart relocated there. */
@Composable
private fun PlacesTab(accent: Color) {
    if (!Natal.isSet) { Text("Set your birth data first (Settings, Your birth data).", Modifier.padding(16.dp), color = Dim); return }
    val here = Settings.current
    var latS by rememberSaveable { mutableStateOf("%.2f".format(java.util.Locale.US, here.lat)) }; var lonS by rememberSaveable { mutableStateOf("%.2f".format(java.util.Locale.US, here.lon)) }
    val lat = latS.toDoubleOrNull()?.coerceIn(-66.0, 66.0) ?: here.lat; val lon = lonS.toDoubleOrNull()?.coerceIn(-180.0, 180.0) ?: here.lon
    val bodies = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
    val data = remember { runCatching { val eng = AstroEngine(net.magnum.core.Place(Natal.placeName, Natal.lat, Natal.lon, Natal.BIRTH.zone))
        val gst = net.magnum.core.Houses.frame(eng, Natal.BIRTH, 0.0).first                     // sidereal angle at Greenwich
        gst to bodies.associateWith { AstroToolkit.raDec(eng, it, Natal.BIRTH) } }.getOrNull() }
    if (data == null) { Text("Not computable.", Modifier.padding(16.dp), color = Dim); return }
    val (gst, pts) = data
    val near = remember(lat, lon) { net.magnum.core.AstroMap.near(pts, gst, lat, lon) }
    val reloc = remember(lat, lon) { runCatching { AstroToolkit.chart(Natal.BIRTH, "relocated", lat, lon) }.getOrNull() }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp), state = net.magnum.ui.rememberKeptListState()) {
        item { Text("Where on Earth each of your planets stood on an angle at your birth. A planet's line through a place brings that planet to the fore there.", fontSize = 12.sp, color = Dim) }
        item { Canvas(Modifier.magnify("World map of your planetary lines", "Astrocartography").fillMaxWidth().aspectRatio(2f).padding(vertical = 8.dp).semantics { contentDescription = "World map of your planetary lines" }) {
            val w = size.width; val h = size.height
            fun x(l: Double) = ((l + 180) / 360 * w).toFloat()
            fun y(p: Double) = ((90 - p) / 180 * h).toFloat()
            drawRect(Color(0xFF12122A))
            for (m in -150..150 step 30) drawLine(Color(0xFF2A2850), Offset(x(m.toDouble()), 0f), Offset(x(m.toDouble()), h), 1f)
            for (p in -60..60 step 30) drawLine(if (p == 0) Color(0xFF4A4680) else Color(0xFF2A2850), Offset(0f, y(p.toDouble())), Offset(w, y(p.toDouble())), 1f)
            bodies.forEach { b -> val (ra, dec) = pts.getValue(b); val col = PLANET_COLOR[b] ?: accent
                val mc = net.magnum.core.AstroMap.mcLine(ra, gst); val ic = net.magnum.core.AstroMap.icLine(ra, gst)
                drawLine(col, Offset(x(mc), 0f), Offset(x(mc), h), 3f); drawLine(col.copy(alpha = 0.45f), Offset(x(ic), 0f), Offset(x(ic), h), 2f)
                var prev: Pair<Double, Double>? = null
                for (la in -66..66 step 2) { val hl = net.magnum.core.AstroMap.horizonLines(ra, dec, gst, la.toDouble())
                    if (hl != null && prev != null) { val pv = prev!!
                        if (kotlin.math.abs(hl.first - pv.first) < 60) drawLine(col, Offset(x(pv.first), y(la - 2.0)), Offset(x(hl.first), y(la.toDouble())), 2f)
                        if (kotlin.math.abs(hl.second - pv.second) < 60) drawLine(col.copy(alpha = 0.6f), Offset(x(pv.second), y(la - 2.0)), Offset(x(hl.second), y(la.toDouble())), 2f) }
                    prev = hl }
                drawContext.canvas.nativeCanvas.drawText(GLYPH[b] ?: b.take(2), x(mc), 16f * density, android.graphics.Paint().apply { color = col.toArgb(); textSize = 13f * density; textAlign = android.graphics.Paint.Align.CENTER; isAntiAlias = true }) }
            drawCircle(Color.White, 5f * density, Offset(x(lon), y(lat))); drawCircle(accent, 9f * density, Offset(x(lon), y(lat)), style = Stroke(2f))
        } }
        item { Text("Upright lines: bright = Midheaven, faint = Lower heaven. Curves: bright = rising, fainter = setting. Grid every 30°; the ring is the place below. The map has no coastlines yet: read it by longitude and latitude.", fontSize = 12.sp, color = Dim) }
        item { Row { OutlinedTextField(latS, { latS = it }, Modifier.weight(1f).padding(end = 4.dp), label = { Text("Latitude (north +)") }, singleLine = true)
            OutlinedTextField(lonS, { lonS = it }, Modifier.weight(1f), label = { Text("Longitude (east +)") }, singleLine = true) } }
        item { Section("Lines near %.2f°, %.2f°".format(lat, lon), accent) {
            if (near.isEmpty()) Text("No line of the seven planets passes within 6° of longitude here.", fontSize = 13.sp)
            near.forEach { n -> Text("${GLYPH[n.planet] ?: ""} ${n.planet} on the ${n.angle} · %.1f° away (about %.0f km)".format(n.degrees, n.km), fontSize = 13.sp, color = if (n.degrees <= 2) accent else Ink) }
            Text("Within about 2° a line is strong; by 6° it is faint. Distance is measured east-west along the parallel.", fontSize = 12.sp, color = Dim) } }
        if (reloc != null) item { Section("Your chart relocated here", accent) { ChartBlock(reloc, accent)
            Text("The same birth moment seen from this place: the planets keep their signs, the angles and houses change.", fontSize = 12.sp, color = Dim) } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
