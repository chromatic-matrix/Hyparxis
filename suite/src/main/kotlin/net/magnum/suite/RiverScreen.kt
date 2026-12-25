package net.magnum.suite

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.CHALDEAN
import net.magnum.core.Natal
import net.magnum.core.Provenance
import net.magnum.core.Temperament
import net.magnum.ui.*
import java.time.ZonedDateTime

/** The provenance river (owner, 24 Dec 2026: "All of them"): when each idea first appears, in order, and who is said to have taken what from whom, each claim with its standing. */
@Composable
fun RiverScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { runCatching { Provenance.load(ctx) }.getOrNull() }
    var theme by rememberSaveable { mutableStateOf("") }; var tab by rememberSaveable { mutableIntStateOf(0) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("The river of astrology", "Where each idea first appears, and who passed it on", Gold, back) }
        if (d == null) { item { Text("The river could not be opened.", Modifier.padding(16.dp), color = Soft) }; return@LazyColumn }
        item { Text("From one book, ${d.book}. Dates and places are as he prints them. A claim that one people took an idea from another is never shown bare: each carries its standing (attested, the author's judgment, disputed, or rejected) as the book gives it.", Modifier.padding(16.dp, 6.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        item { Row(Modifier.padding(horizontal = 12.dp)) { FilterChip(tab == 0, { tab = 0 }, { Text("The river (${d.timeline.size})") }, Modifier.padding(end = 6.dp)); FilterChip(tab == 1, { tab = 1 }, { Text("Who took what (${d.borrowings.size})") }) } }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { FilterChip(theme == "", { theme = "" }, { Text("All streams") }, Modifier.padding(end = 6.dp)); d.themes.forEach { t -> FilterChip(theme == t, { theme = t }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
        if (tab == 0) items(d.timeline.filter { theme == "" || theme in it.themes }) { m -> Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp)) {
            Box(Modifier.width(3.dp).height(IntrinsicSize.Min).defaultMinSize(minHeight = 64.dp).background(Gold.copy(alpha = .55f)))
            Column(Modifier.padding(start = 12.dp, bottom = 12.dp)) { Text(m.whenText, color = Gold, fontSize = 15.sp); if (m.where.isNotBlank()) Text(m.where, color = Soft, fontSize = 13.sp)
                Text(m.what, color = Ink, fontSize = 15.sp, lineHeight = 21.sp)
                Text(listOfNotNull(m.source.takeIf { it.isNotBlank() }?.let { "Named source: $it" }, "Campion, pdf ${m.page}").joinToString(" · "), color = Dim, fontSize = 12.sp, lineHeight = 16.sp) } } }
        else items(d.borrowings.filter { theme == "" || theme in it.themes }) { c -> Section(c.weight.replaceFirstChar { it.uppercase() }, if (c.weight == "attested") Gold else Soft) {
            Text(c.claim, color = Ink, fontSize = 15.sp, lineHeight = 21.sp)
            Text("As the book puts it: ${c.status}", Modifier.padding(top = 4.dp), color = Soft, fontSize = 13.sp, lineHeight = 18.sp)
            Text(listOfNotNull(c.who.takeIf { it.isNotBlank() }, "Campion, pdf ${c.page}").joinToString(" · "), color = Dim, fontSize = 12.sp) } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/** Temperament by Avelar and Ribeiro's count, for the birth chart or this hour. Every testimony is listed so the total can be checked by hand. */
@Composable
fun TemperamentScreen(back: () -> Unit) {
    val ctx = LocalContext.current; var natal by remember { mutableStateOf(true) }
    val res by produceState<Temperament.Result?>(null, natal) { value = null; value = withContext(Dispatchers.Default) { runCatching {
        if (!Natal.isSet) Natal.load(ctx)
        if (natal) { if (!Natal.isSet) null else { val eng = AstroEngine(net.magnum.core.Place(Natal.placeName, Natal.lat, Natal.lon, Natal.BIRTH.zone)); val t = eng.time(Natal.BIRTH); Temperament.of(CHALDEAN.associateWith { eng.longitude(it, t) }, Natal.ASC) } }
        else { val eng = AstroEngine(); val z = ZonedDateTime.now(); val t = eng.time(z); Temperament.of(CHALDEAN.associateWith { eng.longitude(it, t) }, net.magnum.core.Angles.ascMc(eng, z).first) } }.getOrNull() } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Temperament", "The four humours counted from a chart, after Avelar and Ribeiro", Gold, back) }
        item { Row(Modifier.padding(horizontal = 12.dp)) { FilterChip(natal, { natal = true }, { Text("Your chart") }, Modifier.padding(end = 6.dp)); FilterChip(!natal, { natal = false }, { Text("This hour") }) } }
        item { Text("Eight steps from On the Heavenly Spheres (pdf 295-298): the Ascendant, its ruler, planets in the first house, planets aspecting the Ascendant, the Moon's quarter and sign, planets with and aspecting the Moon, and the Sun's season. Each adds one pair of qualities. The app takes aspects by whole sign, which the authors prefer, and leaves out the Moon's nodes. The authors' own totals could not be used to test this, because their full chart positions are not in the record: check the list below against your chart. A temperament is the old books' way of describing a constitution, not a medical finding.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        val r = res
        if (r == null) item { Text(if (natal && !Natal.isSet) "No birth profile is set yet: enter it in Settings, Your birth data." else "Working it out…", Modifier.padding(16.dp), color = Soft, fontSize = 14.sp) }
        else { item { Section("The count", Gold) { val o = r.order; Text(o[0].replaceFirstChar { it.uppercase() } + " leads" + (if (r.count(o[0]) == r.count(o[1])) ", level with ${o[1]}" else ", with ${o[1]} as the undertone") + ".", color = Ink, fontSize = 18.sp, lineHeight = 25.sp)
                listOf("sanguine" to "hot and moist, air", "choleric" to "hot and dry, fire", "melancholic" to "cold and dry, earth", "phlegmatic" to "cold and moist, water").forEach { (n, q) -> Row(Modifier.padding(top = 6.dp)) { Text("${r.count(n)}", Modifier.width(34.dp), color = Gold, fontSize = 18.sp); Column { Text(n.replaceFirstChar { it.uppercase() }, color = Ink, fontSize = 15.sp); Text(q, color = Dim, fontSize = 12.sp) } } }
                Text("Hot ${r.hot} · Cold ${r.cold} · Moist ${r.moist} · Dry ${r.dry}", Modifier.padding(top = 8.dp), color = Soft, fontSize = 14.sp) } }
            item { Section("Every testimony", Gold) { r.entries.forEach { e -> Row(Modifier.padding(vertical = 3.dp)) { Text(e.why, Modifier.weight(1f), color = Ink, fontSize = 14.sp, lineHeight = 19.sp); Text(e.name, color = Soft, fontSize = 13.sp) } } } } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

/** The Moon's nakshatra and the Vimshottari periods, by Dreyer's tables, under four ayanamsas side by side. */
@Composable
fun NakshatraScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { runCatching { net.magnum.core.Nakshatra.load(ctx) }.getOrNull() }; var natal by remember { mutableStateOf(true) }; var sys by rememberSaveable { mutableIntStateOf(-1) }
    data class Sky(val moon: Double, val date: java.time.LocalDate)
    var openP by rememberSaveable { mutableIntStateOf(-1) }; var openB by rememberSaveable { mutableIntStateOf(-1) }
    val sky by produceState<Sky?>(null, natal) { value = null; value = withContext(Dispatchers.Default) { runCatching { if (!Natal.isSet) Natal.load(ctx)
        if (natal) { if (!Natal.isSet) null else { val eng = AstroEngine(net.magnum.core.Place(Natal.placeName, Natal.lat, Natal.lon, Natal.BIRTH.zone)); Sky(eng.longitude("Moon", eng.time(Natal.BIRTH)), Natal.BIRTH.toLocalDate()) } }
        else { val eng = AstroEngine(); val z = ZonedDateTime.now(); Sky(eng.longitude("Moon", eng.time(z)), z.toLocalDate()) } }.getOrNull() } }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Nakshatras", "The Moon's mansion and the Vimshottari periods, from Dreyer", Gold, back) }
        if (d == null) { item { Text("The tables could not be opened.", Modifier.padding(16.dp), color = Soft) }; return@LazyColumn }
        item { Row(Modifier.padding(horizontal = 12.dp)) { FilterChip(natal, { natal = true }, { Text("Your birth") }, Modifier.padding(end = 6.dp)); FilterChip(!natal, { natal = false }, { Text("This hour") }) } }
        item { Text("Your charts in this app are tropical. The nakshatras belong to the sidereal zodiac of India, which stands behind the tropical one by the ayanamsa, and the schools do not agree on its size: about two and a third degrees lie between the four below, and the book notes that one degree moves the periods by about a year. So all four are shown and none is chosen for you. ${d.book} uses Krishnamurti's; its table runs ${d.first}-${d.last} and beyond that the app carries on at the table's own yearly step. Raman's is reckoned by his own rule from his own book (zero year 397, fifty and a third seconds a year). Lahiri's and Fagan-Bradley's are set by their printed 1997 values, a close approximation. That book gives no deities or symbols for the mansions; the ones shown below come from Behari and are marked as his.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        val s = sky
        if (s == null) item { Text(if (natal && !Natal.isSet) "No birth profile is set yet: enter it in Settings, Your birth data." else "Working it out…", Modifier.padding(16.dp), color = Soft, fontSize = 14.sp) }
        else { item { Section("The Moon's mansion, four ways", Gold) { d.systems.forEachIndexed { i, y -> val ay = d.ayanamsa(y, s.date.year); val m = d.sidereal(s.moon, ay); val n = d.of(m)
                Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Show the periods by this ayanamsa") { sys = i }.padding(vertical = 5.dp)) { Text("${n.n}. ${n.name}", color = if (sys == i) Gold else Ink, fontSize = 17.sp)
                    Text("${y.name}: ayanamsa ${ay.toInt()}° ${Math.round((ay - ay.toInt()) * 60)}', Moon at ${(m % 30).toInt()}° ${net.magnum.core.Dignities.SIGNS[(m / 30).toInt() % 12]} sidereal. Lord ${n.lord}, ${n.years} years. Spans ${n.from} to ${n.to}.", color = Soft, fontSize = 13.sp, lineHeight = 18.sp) } }
                Text("Tap one to see its periods. Table 9.1, pdf 244.", color = Dim, fontSize = 12.sp) } }
            item { val n = d.of(d.sidereal(s.moon, d.ayanamsa(d.systems[if (sys >= 0) sys else d.systems.indexOfFirst { it.name.contains("Krishnamurti") }], s.date.year))); if (n.deity.isNotBlank()) Section("${n.name}: its deity and sign", Gold) {
                listOf("Deity" to n.deity, "Symbol" to n.symbol, "Aim" to n.aim, "Primary impulse" to n.impulse, "The evolving side" to n.evolving, "The materialistic side" to n.material, "Animal" to n.animal, "Sex" to n.sex, "Caste" to n.caste, "Temperament" to n.temper, "Kind" to n.kind, "Direction" to n.direction).filter { it.second.isNotBlank() }.forEach { (k, v) -> Row(Modifier.padding(vertical = 3.dp)) { Text(k, Modifier.width(150.dp), color = Gold, fontSize = 13.sp); Text(v, color = Ink, fontSize = 15.sp, lineHeight = 21.sp) } }
                Text("From ${d.second}. Sex, caste, temperament and kind are that book's traditional classes of the mansions, shown as it prints them; they describe the star in the old scheme, not a person's worth. His table uses ditto marks, which were filled in by the reader and not all checked against the page. Shown for the mansion under " + (if (sys >= 0) d.systems[sys].name else "Krishnamurti's ayanamsa, the first book's own") + ".", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            if (sys >= 0) item { val y = d.systems[sys]; val m = d.sidereal(s.moon, d.ayanamsa(y, s.date.year)); Section("Vimshottari periods by ${y.name}", Gold) { val today = java.time.LocalDate.now()
                d.periods(m, s.date).forEachIndexed { pi, p -> val now = !today.isBefore(p.start) && today.isBefore(p.end)
                    Text("${p.lord}${if (p.balance) " (the balance)" else ""}: ${p.start} to ${p.end}" + (if (now) "  ← now" else ""), Modifier.fillMaxWidth().clickable(onClickLabel = "Show the sub-periods") { openP = if (openP == pi) -1 else pi; openB = -1 }.padding(vertical = 4.dp), color = if (now) Gold else Ink, fontSize = 15.sp)
                    if (openP == pi) d.bhuktis(p, s.date).forEachIndexed { bi, b -> val bn = !today.isBefore(b.start) && today.isBefore(b.end); val (mo, dy) = d.monthsDays(p.lord, b.lord)
                        Text("   ${p.lord} / ${b.lord}: ${b.start} to ${b.end}  (whole: $mo m $dy d)" + (if (bn) "  ← now" else ""), Modifier.fillMaxWidth().clickable(onClickLabel = "Show the sub-sub-periods") { openB = if (openB == bi) -1 else bi }.padding(vertical = 3.dp), color = if (bn) Gold else Soft, fontSize = 14.sp)
                        if (openB == bi && !b.balance) d.parts(b.lord, b.start, java.time.temporal.ChronoUnit.DAYS.between(b.start, b.end).toDouble()).forEach { a2 -> val an = !today.isBefore(a2.start) && today.isBefore(a2.end)
                            Text("        ${b.lord} / ${a2.lord}: ${a2.start} to ${a2.end}" + (if (an) "  ← now" else ""), color = if (an) Gold else Dim, fontSize = 13.sp) }
                        if (openB == bi && b.balance) Text("        This sub-period was already running at birth; its inner parts are not reckoned.", color = Dim, fontSize = 12.sp) } }
                Text("Tap a period for its nine sub-periods (bhukti), and a sub-period for its nine parts (antara). Each lord takes the share his years are of 120, beginning with the period's own lord (Raman pdf 31; Dreyer table 9.4, pdf 251). Dates are reckoned from the rule; the printed tables round days down and carry a few slips.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp)
                Text("The first period is the part of its lord's years that the Moon had still to cross in her mansion; the rest follow in fixed order. Years of 365.25 days, as the book reckons (pdf 246-250). Tested on the book's two worked charts. What a period is held to bring is that tradition's teaching.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            item { Section("What the ayanamsa is, and why four", Gold) {
                Text("The tropical zodiac begins where the Sun stands at the March equinox. That point slides backward against the stars by about one degree in seventy-two years. The sidereal zodiac of India is tied to the stars instead, so the two drift apart; the ayanamsa is the size of the gap on a given date. Everyone agrees the gap grows by about fifty seconds of arc a year. They disagree on the year the two zodiacs last coincided, which fixes how large the gap is now.", color = Ink, fontSize = 14.sp, lineHeight = 21.sp)
                d.systems.forEach { y -> Text("${y.name}: ${d.ayanamsa(y, s.date.year).let { "${it.toInt()}° ${Math.round((it - it.toInt()) * 60)}'" }} now" + (if (y.note.isNotBlank()) ". ${y.note.replaceFirstChar { it.uppercase() }}" else "") + (if (y.name.contains("Raman")) "; by his own book, zero year 397 and fifty and a third seconds a year" else ""), Modifier.padding(top = 5.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) }
                Text("What the difference does: a mansion is 13° 20' wide, so the two and a third degrees between the widest pair move the Moon into another mansion about one time in six, and shift every period by up to two years. Where all four name the same mansion above, the choice does not matter for you there; where they differ, that is the place to study. Zero years and rates as printed in Dreyer pdf 59-61 and Raman pdf 144, 149; the explanation of precession is general astronomy.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            item { Section("All twenty-seven", Gold) { d.list.forEach { n -> Column(Modifier.padding(vertical = 3.dp)) { Text("${n.n}. ${n.name}: ${n.from} to ${n.to}. ${n.lord}, ${n.years} y", color = Ink, fontSize = 14.sp); if (n.deity.isNotBlank()) Text("${n.deity} · ${n.symbol}", color = Soft, fontSize = 12.sp, lineHeight = 16.sp) } } } } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
