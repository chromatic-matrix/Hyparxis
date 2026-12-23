package net.magnum.astra

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.*
import net.magnum.ui.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private val GOOD = Color(0xFF8FD19E)
private val DMY = DateTimeFormatter.ofPattern("d MMM yyyy"); private val DMH = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm"); private val MY = DateTimeFormatter.ofPattern("MMM yyyy"); private val HMM = DateTimeFormatter.ofPattern("HH:mm")
private fun deg(l: Double) = Natal.format(l)

@Composable
private fun Mark(ok: Boolean?, label: String, detail: String, page: String = "") {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(when (ok) { true -> "✓"; false -> "✗"; null -> "·" }, Modifier.width(22.dp), color = when (ok) { true -> GOOD; false -> Warn; null -> Dim }, fontSize = 16.sp)
        Column { Text(label, color = Ink, fontSize = 15.sp); Text(detail + if (page.isNotBlank()) "  ($page)" else "", color = Soft, fontSize = 13.sp, lineHeight = 18.sp) } }
}

/** The Moon judged by each book's own rule, side by side: The Magus, Picatrix, the Treasure of Alexander, Liber Terribilis, the Summa, George and the papyri. */
@Composable
fun MoonByBooksSection(now: ZonedDateTime, accent: Color) {
    var sig by rememberSaveable { mutableStateOf("") }
    data class M(val fit: MoonRules.Fitness, val lon: Map<String, Double>, val age: Int, val newMoon: ZonedDateTime, val node: Double, val hour: PlanetaryHour?)
    val m by produceState<M?>(null, now.toLocalDate(), now.hour, sig) { value = withContext(Dispatchers.Default) { runCatching { val eng = AstroEngine(); val t = eng.time(now)
        val (a, nm) = MoonRules.age(eng, now); M(MoonRules.fit(eng, now, sig.ifBlank { null }), Testimony.PLANETS.associateWith { eng.longitude(it, t) }, a, nm, LifeTimes.meanNode(eng, now), runCatching { eng.currentHour(now) }.getOrNull()) }.getOrNull() } }
    Section("The Moon by the books", accent) {
        val x = m; if (x == null) { Text("Judging the Moon…", color = Dim); return@Section }
        val moon = x.lon.getValue("Moon"); val sun = x.lon.getValue("Sun"); val e = ((moon - sun) % 360 + 360) % 360; val waxing = e < 180
        Text(if (x.fit.fit) "Fit for a work, by The Magus" else "Not fit by The Magus: ${x.fit.checks.count { it.pass == false }} of ${x.fit.checks.size} tests fail", color = if (x.fit.fit) GOOD else Warn, fontSize = 17.sp)
        Text("Barrett, The Magus, pp. 132-133: every test must pass. Choose the planet of your work to add its test.", color = Dim, fontSize = 12.sp)
        Row(Modifier.horizontalScroll(rememberScrollState())) { (listOf("") + Testimony.PLANETS.filter { it != "Moon" }).forEach { p -> FilterChip(sig == p, { sig = p }, { Text(p.ifBlank { "No planet" }, fontSize = 12.sp) }, Modifier.padding(end = 4.dp)) } }
        x.fit.checks.forEach { Mark(it.pass, it.label, it.detail, it.page) }
        run { val ctx = androidx.compose.ui.platform.LocalContext.current; val dh = remember { runCatching { MansionDhikr.load(ctx) }.getOrNull() }; val ms = remember(now.toLocalDate(), now.hour) { runCatching { AstroEngine().moon(now) }.getOrNull() }
            if (dh != null && ms != null) { Spacer(Modifier.height(10.dp)); Text("The practice of this mansion, by al-Kattānī", color = accent, fontSize = 14.sp); val r = dh.of(ms.mansion)
                if (r == null) Text("The Moon is in mansion ${ms.mansion} (${ms.mansionName}). The book gives no practice for it: its list has 26 mansions, without the 2nd and the 28th.", color = Soft, fontSize = 14.sp)
                else if (r.flagged && !RiteFlags.showFlagged(ctx)) Text("The Moon is in mansion ${ms.mansion} (${ms.mansionName}; the book's ${r.name}). The book's entry for it includes a working aimed against a person. It is kept in full and shown when Show flagged workings is on.", color = Soft, fontSize = 14.sp, lineHeight = 20.sp)
                else { Text("Mansion ${ms.mansion} (${ms.mansionName}; the book's ${r.name})", color = Ink, fontSize = 14.sp)
                    if (r.flagged) Text("Caution: this entry includes a working the book aims against a person. Shown as history; the app does not propose it.", color = Warn, fontSize = 13.sp)
                    if (r.verse.isNotBlank()) Text("Verse: ${r.verse}", color = Soft, fontSize = 14.sp); Text("Names and counts: ${r.names}", color = Soft, fontSize = 14.sp, lineHeight = 20.sp); Text("For: ${r.aim}", color = Soft, fontSize = 14.sp) }
                Text("${dh.book}, pp. 658-671: when the Moon enters the mansion, two rakʿas with al-Fātiḥa and the verse, then the Names by their counts. The mansion is the app's reckoning of the Moon's place; the Names are in the book's own spelling.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
        Spacer(Modifier.height(10.dp)); Text("Via Combusta, as three sources bound it", color = accent, fontSize = 14.sp)
        MoonRules.via(moon).forEach { v -> Mark(!v.inside, v.book, (if (v.inside) "She is inside: " else "Outside: ") + "${deg(v.from)} to ${deg(v.to)}", v.page) }
        Spacer(Modifier.height(10.dp)); Text("Day ${x.age} of the Moon", color = accent, fontSize = 14.sp)
        Text("Counted from the New Moon of ${x.newMoon.format(DMH)}: day 1 is the first twenty-four hours.", color = Dim, fontSize = 12.sp)
        Mark(MoonRules.mayConjure(x.age, waxing), "Conjuration (Liber Terribilis)", "Allowed on the even days of a waxing Moon, 2 to 14.", "p. 16")
        Mark(MoonRules.solomonGood(x.age), "Solomon's days (Summa Sacre Magice)", if (x.age <= 15) "Waxing: good except days 8, 11, 14 and 15." else "Waning: good only on days 19 to 23.", "p. 155")
        val nd = minOf(kotlin.math.abs(((moon - x.node + 540) % 360) - 180), kotlin.math.abs(((moon - x.node - 180 + 540) % 360) - 180))
        Mark(nd > 12, "Her nodes (Treasure of Alexander)", "${"%.1f".format(nd)}° from the nearer node (mean node). No talisman within 12°.", "p. 94")
        val b = MoonRules.bond(moon, sun); Mark(!b.under, "The bond (George)", if (b.under) "Under the bond of ${b.which}; released at ${deg(b.release!!)}." else "Free of the bond: more than 15° from New and Full.", "pp. 373-375")
        val v = MoonRules.hellenisticVoid(x.lon); Mark(!v.void, "Void, the Hellenistic way (George)", if (v.void) "She meets no planet's ray in the next 30°." else "Next she reaches ${v.next} by ${v.aspect}, ${"%.1f".format(v.gap)}° ahead.", "pp. 355-357")
        Mark(null, "Her sign in the papyri", "Moon in ${SIGNS[(moon / 30).toInt()]}: ${MoonRules.PGM_SIGN[(moon / 30).toInt()]}. PGM VII.284-99, as given in Cyprian's Offices of Spirits.", "p. 41")
        x.hour?.let { h -> val nh = if (!h.isDay) h.index - 12 else null; val c = MoonRules.mayCall(now.dayOfWeek, h.ruler, nh)
            Mark(c.pass, "Calling a spirit of ${h.ruler}, the hour's planet (Summa Sacre Magice)", c.detail, c.page) }
        AskBooks("The Moon now, by the rules of my books") { buildString { append("Moon at ${deg(moon)}, ${if (waxing) "waxing" else "waning"}, day ${x.age} of the lunation.\n")
            x.fit.checks.forEach { append("${it.label}: ${if (it.pass == false) "FAILS" else "passes"}. ${it.detail}\n") }; append("Magus verdict: ${if (x.fit.fit) "fit" else "not fit"}.\n")
            MoonRules.via(moon).forEach { append("Via Combusta per ${it.book}: ${if (it.inside) "inside" else "outside"}.\n") }
            append("Liber Terribilis conjuration day: ${MoonRules.mayConjure(x.age, waxing)}. Solomon's lunar day (Summa): ${if (MoonRules.solomonGood(x.age)) "good" else "bad"}. Distance from node: ${"%.1f".format(nd)}°. Under the bond: ${b.under}. Hellenistic void: ${v.void}. PGM work for the sign: ${MoonRules.PGM_SIGN[(moon / 30).toInt()]}.") } }
    }
}

/** The seven seals of the Treasure of Alexander: when each planet next holds the one degree the book names. */
@Composable
fun SealWindowsSection(now: ZonedDateTime, accent: Color) {
    var open by rememberSaveable { mutableStateOf(false) }
    Section("Seals of the Treasure of Alexander", accent) {
        Text("Each of the seven seals is made while its planet holds one named degree. Some come yearly, Saturn's once in a generation.", color = Soft, fontSize = 14.sp)
        if (!open) { Text("Find the next windows (searches thirty years; a few seconds)", Modifier.clickable { open = true }.padding(vertical = 10.dp), color = accent, fontSize = 15.sp); return@Section }
        val w by produceState<List<MoonRules.Window>?>(null) { value = withContext(Dispatchers.Default) { runCatching { MoonRules.sealWindows(AstroEngine(), now) }.getOrDefault(emptyList()) } }
        val l = w; if (l == null) { Text("Searching thirty years of sky…", color = Dim); return@Section }
        l.forEach { x -> val s = x.seal; Column(Modifier.padding(vertical = 6.dp)) {
            Text("${GLYPH[s.planet] ?: ""} Seal of ${if (s.planet == "Sun" || s.planet == "Moon") "the " else ""}${s.planet}: ${s.degree}${if (s.degree == 3) "rd" else if (s.degree == 21) "st" else "th"} degree of ${SIGNS[s.sign]}", color = PLANET_COLOR[s.planet] ?: accent, fontSize = 15.sp)
            Text("${x.start.format(DMH)}  to  ${x.end.format(DMH)}", color = Ink, fontSize = 15.sp)
            Text("Moon then in ${SIGNS[x.moonSign]}. ${s.rule} (${s.page})", color = Soft, fontSize = 13.sp, lineHeight = 18.sp)
            x.notes.forEach { Text("✗ $it", color = Warn, fontSize = 13.sp) } } }
        val v by produceState<List<MoonRules.VenusNight>?>(null) { value = withContext(Dispatchers.Default) { runCatching { MoonRules.venusNights(AstroEngine(), now) }.getOrDefault(emptyList()) } }
        v?.takeIf { it.isNotEmpty() }?.let { nights -> Spacer(Modifier.height(8.dp)); Text("Tuba Veneris: the third and tenth hours of Friday night", color = accent, fontSize = 14.sp)
            Text("Both are hours of Venus. The book asks for the New Moon without saying how near; the Moon's day is shown so you can choose. That the hours are the unequal planetary hours is the app's reading. (pdf pp. 82, 125)", color = Dim, fontSize = 12.sp)
            nights.forEach { n -> Text("${n.third.start.format(DateTimeFormatter.ofPattern("EEE d MMM"))}: ${n.third.start.format(HMM)}-${n.third.end.format(HMM)} and ${n.tenth.start.format(HMM)}-${n.tenth.end.format(HMM)} · Moon day ${n.moonAge}", color = if (n.moonAge <= 3 || n.moonAge >= 28) GOOD else Ink, fontSize = 14.sp) } }
        AskBooks("The seals of the Treasure of Alexander and when I can make them", "Which of these seals is nearest for me, what does my book say each is for, and how is it made and consecrated?") { l.joinToString("\n") { "Seal of ${it.seal.planet}: ${it.start.format(DMH)} to ${it.end.format(DMH)}; Moon in ${SIGNS[it.moonSign]}; rule: ${it.seal.rule}; problems: ${it.notes.joinToString(", ").ifBlank { "none found" }}" } }
    }
}

/** Times in the owner's life the books tell how to find from his chart. */
@Composable
fun LifeTimesSection(now: ZonedDateTime, accent: Color) {
    if (!Natal.isSet) return
    data class L(val next: List<LifeTimes.Return>, val saturn: List<LifeTimes.Return>, val jupiter: List<LifeTimes.Return>, val node: List<LifeTimes.Return>, val act: List<LifeTimes.Activation>, val dir: List<LifeTimes.Station>,
                 val prof: LifeTimes.MonthProfection, val days: List<LifeTimes.MoonDay>, val pre: LifeTimes.Lunation, val ecl: LifeTimes.EclipseBirth, val age: Double)
    val d by produceState<L?>(null, now.toLocalDate()) { value = withContext(Dispatchers.Default) { runCatching { val n = Natal; val eng = AstroEngine(Place(n.placeName, n.lat, n.lon, n.BIRTH.zone)); val b = n.BIRTH; val end = b.plusYears(90)
        L(listOf("Mercury", "Venus", "Mars").mapNotNull { p -> LifeTimes.returns(eng, b, p, now, now.plusYears(3)).firstOrNull() }, LifeTimes.returns(eng, b, "Saturn", b.plusYears(20), end), LifeTimes.returns(eng, b, "Jupiter", b.plusYears(5), end),
            LifeTimes.returns(eng, b, "North Node", b.plusYears(10), end), LifeTimes.activations(b), LifeTimes.directAges(eng, b), LifeTimes.monthly(n.ASC, b, now), LifeTimes.moonDays(eng, b), LifeTimes.prenatal(eng, b, n.ASC), LifeTimes.eclipseBirth(eng, b),
            java.time.Duration.between(b, now).toHours() / 24.0 / LifeTimes.YEAR) }.getOrNull() } }
    var all by rememberSaveable { mutableStateOf(false) }
    Section("Times in your life, by the books", accent) {
        val x = d; if (x == null) { Text("Working through ninety years…", color = Dim); return@Section }
        fun age(a: Double) = "%.1f".format(a)
        Text("The month by profection", color = accent, fontSize = 14.sp)
        Text("${SIGNS[x.prof.monthSign]} month (lord ${Dignities.DOMICILE_LORD[x.prof.monthSign]}) within a ${SIGNS[x.prof.yearSign]} year, ${x.prof.monthStart.format(DMY)} to ${x.prof.monthEnd.format(DMY)}. The profected Ascendant stands at ${deg(x.prof.point)}.", color = Ink, fontSize = 15.sp)
        Text("One sign a year and 2°30' a month. New Dictionary of Astrology p. 49.", color = Dim, fontSize = 12.sp)
        Spacer(Modifier.height(8.dp)); Text("Returns", color = accent, fontSize = 14.sp)
        fun line(r: LifeTimes.Return) = "${r.at.format(DMY)} (age ${age(r.age)})" + if (r.passes > 1) ", pass ${r.pass} of ${r.passes}" else ""
        fun group(name: String, l: List<LifeTimes.Return>, note: String) { }
        listOf(Triple("Saturn", x.saturn, "Astrology and Shadow Work p. 57: a threshold of some two years around each."), Triple("Jupiter", x.jupiter, "New Dictionary of Astrology p. 55."), Triple("The Moon's nodes", x.node, "Astrology and Shadow Work p. 231; mean node.")).forEach { (name, l, note) ->
            val future = l.filter { it.at.isAfter(now.minusMonths(6)) }; val show = if (all) l else future.take(3)
            Text("$name: " + show.joinToString("; ") { line(it) }.ifBlank { "none left before ninety" }, color = Ink, fontSize = 14.sp, lineHeight = 20.sp); Text(note, color = Dim, fontSize = 12.sp) }
        x.next.forEach { r -> Text("${r.body}: next on ${line(r)}", color = Ink, fontSize = 14.sp) }
        Spacer(Modifier.height(8.dp)); Text("Planets coming of age", color = accent, fontSize = 14.sp)
        Text("A planet matures at its minor years and at a third, a half and two thirds of them. George, pp. 341-343.", color = Dim, fontSize = 12.sp)
        (if (all) x.act else x.act.filter { it.age >= x.age - 1 }.take(6)).forEach { a -> Text("Age ${age(a.age)} (${a.at.format(MY)}): ${a.planet}, ${a.part}", color = if (a.age < x.age) Soft else Ink, fontSize = 14.sp) }
        if (x.dir.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Text("Retrograde at birth, turning direct", color = accent, fontSize = 14.sp)
            x.dir.forEach { s -> Text("${s.planet} stationed direct ${age(s.age)} days after birth: age ${age(s.age)}, ${s.on.format(MY)}. A day for a year, George p. 300.", color = Ink, fontSize = 14.sp) } }
        Spacer(Modifier.height(8.dp)); Text("The lunation before birth", color = accent, fontSize = 14.sp)
        Text("The ${if (x.pre.full) "Full" else "New"} Moon at ${deg(x.pre.place)}, house ${x.pre.house}; its lord ${x.pre.lord} in house ${x.pre.lordHouse}. " + (if (x.pre.fortunate) "Valens's mark of fortune holds: the sign or its lord is in the 1st or 10th." else "Valens's mark (sign or lord in the 1st or 10th) is not met.") + " George pp. 405-407.", color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
        Text(x.ecl.kind?.let { "Born within reach of a $it eclipse: the Sun ${"%.1f".format(x.ecl.sunFromNode)}° from a node." } ?: "Not an eclipse birth: the Sun was ${"%.0f".format(x.ecl.sunFromNode)}° from the nearer node (the rule asks 12° at a New or Full Moon)." + (if (x.ecl.intensified.isNotEmpty()) " Close to a node: ${x.ecl.intensified.joinToString(", ")}." else "") + " George pp. 386-390.", color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
        Spacer(Modifier.height(8.dp)); Text("The Moon's third, seventh and fortieth days", color = accent, fontSize = 14.sp)
        x.days.forEach { m -> Text("Day ${m.day}: ${deg(m.place)}, house ${Hellenistic.place(m.place, Natal.ASC)}. ${m.about.replaceFirstChar { it.uppercase() }}.", color = Ink, fontSize = 14.sp) }
        Text("George pp. 402-403.", color = Dim, fontSize = 12.sp)
        Text(if (all) "Show only what lies ahead" else "Show the whole life", Modifier.clickable { all = !all }.padding(vertical = 10.dp), color = accent, fontSize = 15.sp)
        AskBooks("The timing of my life by profection, returns and planetary periods", "Which of these times matter most in the next three years, what do my books say each one is, and how should I prepare for and work with them?") { buildString {
            append("Present age ${age(x.age)}. Monthly profection: ${SIGNS[x.prof.monthSign]} month in a ${SIGNS[x.prof.yearSign]} year.\n")
            append("Saturn returns at ages ${x.saturn.joinToString(", ") { age(it.age) }}. Jupiter returns at ages ${x.jupiter.joinToString(", ") { age(it.age) }}. Nodal returns at ages ${x.node.joinToString(", ") { age(it.age) }}.\n")
            append("Planetary activations ahead: ${x.act.filter { it.age >= x.age }.take(8).joinToString("; ") { "${it.planet} ${it.part} at age ${age(it.age)}" }}.\n")
            if (x.dir.isNotEmpty()) append("Natal retrograde planets turn direct by progression at ages ${x.dir.joinToString(", ") { "${it.planet} ${age(it.age)}" }}.\n")
            append("Prenatal lunation: ${if (x.pre.full) "Full" else "New"} Moon in ${SIGNS[(x.pre.place / 30).toInt()]}, house ${x.pre.house}, lord ${x.pre.lord} in house ${x.pre.lordHouse}; fortunate by Valens: ${x.pre.fortunate}. Eclipse birth: ${x.ecl.kind ?: "no"}.") } }
    }
}

/** How the planets of the birth chart help and harm one another, by George's Hellenistic rules. */
@Composable
fun TestimonySection(accent: Color) {
    if (!Natal.isSet) return
    val rows by produceState<List<Testimony.Row>?>(null) { value = withContext(Dispatchers.Default) { runCatching { val n = Natal; val eng = AstroEngine(Place(n.placeName, n.lat, n.lon, n.BIRTH.zone)); val t = eng.time(n.BIRTH)
        val lon = Testimony.PLANETS.associateWith { eng.longitude(it, t) }; val mo = Testimony.PLANETS.associateWith { ((eng.longitude(it, eng.time(n.BIRTH.plusHours(12))) - eng.longitude(it, eng.time(n.BIRTH.minusHours(12))) + 540) % 360) - 180 }
        Testimony.chart(lon, mo, n.ASC, Hellenistic.isDay(n.ASC, lon.getValue("Sun"))) }.getOrNull() } }
    var open by rememberSaveable { mutableStateOf("") }
    Section("Help and harm among your planets", accent) {
        val l = rows; if (l == null) { Text("Weighing the chart…", color = Dim); return@Section }
        Text("Maltreatment comes from Mars and Saturn, bonification from Venus and Jupiter; signs count, not orbs. George, Ancient Astrology in Theory and Practice, pp. 235-539. The counts are findings, not a verdict: the book weighs them by judgment.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp)
        l.forEach { r -> Column(Modifier.fillMaxWidth().clickable { open = if (open == r.planet) "" else r.planet }.padding(vertical = 6.dp)) {
            Row { Text("${GLYPH[r.planet] ?: ""} ${r.planet}", Modifier.weight(1f), color = PLANET_COLOR[r.planet] ?: accent, fontSize = 16.sp); Text("helped ${r.helped}", color = if (r.helped > 0) GOOD else Dim, fontSize = 14.sp); Text("   harmed ${r.harmed}", color = if (r.harmed > 0) Warn else Dim, fontSize = 14.sp) }
            Text("${SIGNS[r.sign]}, house ${r.house}" + (if (r.joy) " · in its joy (p. 235)" else "") + (if (r.own.isNotEmpty()) " · its own ${r.own.joinToString(", ")}" + (if (r.chariot) ": in its chariot (pp. 261-263)" else "") else "") + (if (r.detriment) " · in detriment" else "") + (if (r.fall) " · in fall" else ""), color = Soft, fontSize = 13.sp)
            Text("Testimony: " + (if (r.plus.isEmpty()) "no benefic" else r.plus.joinToString(" and ")) + " for it; " + (if (r.minus.isEmpty()) "no malefic" else r.minus.joinToString(" and ")) + " against it (pp. 440-442)", color = Soft, fontSize = 13.sp)
            if (open == r.planet) { if (r.findings.isEmpty()) Text("None of the special conditions is found.", color = Dim, fontSize = 13.sp)
                r.findings.forEach { f -> Mark(if (f.cancelled != null) null else f.good, (if (f.good) "Bonified" else "Maltreated") + " by ${f.by}" + (if (f.weak) " (weakly)" else "") + (if (f.cancelled != null) ": cancelled" else ""), f.how.replaceFirstChar { it.uppercase() } + (f.cancelled?.let { ". $it" } ?: "") + ".", f.page) } } } }
        Text("Tap a planet for each finding and its page.", color = Dim, fontSize = 12.sp)
        AskBooks("The condition of my natal planets: maltreatment, bonification and bodyguards", "Which of my planets is best placed and which most burdened by these rules, what do my books say that means, and which planetary works would the books suggest to strengthen the burdened ones?") {
            l.joinToString("\n") { r -> "${r.planet} in ${SIGNS[r.sign]}, house ${r.house}${if (r.joy) ", in its joy" else ""}${if (r.chariot) ", in its chariot" else ""}; benefic testimony ${r.plus.size}, malefic ${r.minus.size}; " + r.findings.filter { it.cancelled == null }.joinToString("; ") { (if (it.good) "bonified" else "maltreated") + " by ${it.by} (${it.how})" }.ifBlank { "no special condition" } } }
    }
}


/** Four more elections, each one book's own test: gathering a herb, Raphael's planet day, the lord of the Ascendant for a petition, and the income talisman. */
@Composable
fun BookElectionsSection(now: ZonedDateTime, planet: String, accent: Color) {
    data class B(val herb: List<MoonRules.Check>, val raph: Pair<List<BookElections.RaphaelDay>, ZonedDateTime?>, val pet: Pair<String, List<MoonRules.Check>>, val inc: List<BookElections.Income>)
    val b by produceState<B?>(null, planet, now.toLocalDate(), now.hour) { value = withContext(Dispatchers.Default) { runCatching { val eng = AstroEngine(); B(BookElections.harvest(eng, now, planet), BookElections.raphael(eng, now, planet), BookElections.petition(eng, now), BookElections.income(eng, now)) }.getOrNull() } }
    Section("More elections, book by book ($planet)", accent) {
        val x = b; if (x == null) { Text("Testing the hour…", color = Dim); return@Section }
        Text("Gathering a herb of $planet now", color = accent, fontSize = 14.sp); Text(if (x.herb.all { it.pass != false }) "Every test passes." else "${x.herb.count { it.pass == false }} of ${x.herb.size} tests fail.", color = if (x.herb.all { it.pass != false }) GOOD else Warn, fontSize = 15.sp)
        x.herb.forEach { Mark(it.pass, it.label, it.detail) }; Text("Liber Noctis, pp. 73-75.", color = Dim, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp)); Text("Raphael's day of $planet: from sunrise, one hour", color = accent, fontSize = 14.sp)
        x.raph.first.forEach { d -> Text("${d.sunrise.format(DMH)} to ${d.until.format(HMM)}: " + (if (d.open) "open" else d.checks.filter { it.pass == false }.joinToString("; ") { it.detail }), color = if (d.open) GOOD else Soft, fontSize = 14.sp, lineHeight = 19.sp) }
        x.raph.second?.let { Text("$planet next enters a listed sign about ${it.format(DMY)}.", color = Ink, fontSize = 14.sp) }
        Text("Raphael's Ancient Manuscript of Talismanic Magic, pp. 102-107: stop an hour after sunrise and take the work up again on the same weekday.", color = Dim, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp)); Text("The talisman of $planet: dignified, on an angle, in its hour", color = accent, fontSize = 14.sp)
        var tal by rememberSaveable(planet) { mutableStateOf(false) }
        if (!tal) Text("Search the next eight months (a few seconds)", Modifier.clickable { tal = true }.padding(vertical = 6.dp), color = accent, fontSize = 15.sp)
        else { val tw by produceState<List<BookElections.Talisman>?>(null, planet) { value = withContext(Dispatchers.Default) { runCatching { BookElections.talisman(AstroEngine(), now, planet) }.getOrDefault(emptyList()) } }
            val l = tw; if (l == null) Text("Searching…", color = Dim) else if (l.isEmpty()) Text("No such window in eight months. The book says they may not come for years.", color = Soft, fontSize = 14.sp)
            else l.forEach { Text("${it.start.format(DMH)} to ${it.end.format(HMM)}: $planet ${it.angle}, in its ${it.dignity.joinToString(", ")}", color = GOOD, fontSize = 14.sp) } }
        Text("Warnock, The Celestial Way, p. 44. Unlike the general list above, this refuses a planet without dignity. Orbs are the app's: 8° to the angle as the book says, 6° for Mars and Saturn.", color = Dim, fontSize = 12.sp)
        Spacer(Modifier.height(10.dp)); Text("A petition now: ${x.pet.first}, lord of the Ascendant", color = accent, fontSize = 14.sp); x.pet.second.forEach { Mark(it.pass, it.label, it.detail) }; Text("Barrett, The Magus, p. 156.", color = Dim, fontSize = 12.sp)
        remember(now.toLocalDate(), now.hour, now.minute / 10) { runCatching { BookElections.quarter(AstroEngine(), now) }.getOrNull() }?.let { q -> Spacer(Modifier.height(10.dp)); Text("The quarter of the ${if (q.night) "night" else "day"} now, by Trithemius", color = accent, fontSize = 14.sp)
            Text("${q.dayPlanet}'s ${if (q.night) "night" else "day"}, unequal hour ${q.hour}: quarter ${q.quarter} of four, held by ${q.holder} until ${q.until.format(HMM)}" + (q.next?.let { ", then $it" } ?: "") + ".", color = Ink, fontSize = 14.sp, lineHeight = 20.sp)
            Text("Steganographia, Book III, pp. 28, 30, 38, 40-41: the planet's principal angel has the first three hours from sunrise (by night from sunset), then his three subordinates in turn. Names as your copy spells them. The book calls on them for its own operations; here it is shown as the book's reckoning of the hour.", color = Dim, fontSize = 12.sp) }
        remember(now.toLocalDate(), now.hour, now.minute / 10) { runCatching { val eng = AstroEngine(); BookElections.gain(eng, now) to BookElections.business(eng, now) }.getOrNull() }?.let { (g, bz) ->
            Spacer(Modifier.height(10.dp)); Text("A talisman for gain now", color = accent, fontSize = 14.sp); g.forEach { Mark(it.pass, it.label, it.detail) }
            var sg by rememberSaveable { mutableStateOf(false) }
            if (!sg) Text("Search the next 45 days for an hour that passes (some seconds)", Modifier.clickable { sg = true }.padding(vertical = 6.dp), color = accent, fontSize = 15.sp)
            else { val sp by produceState<List<BookElections.Span>?>(null, now.toLocalDate()) { value = withContext(Dispatchers.Default) { runCatching { BookElections.spans(AstroEngine(), now) { e, z -> BookElections.gain(e, z) } }.getOrDefault(emptyList()) } }
                val l = sp; if (l == null) Text("Searching…", color = Dim) else if (l.isEmpty()) Text("No hour in 45 days passes every condition.", color = Soft, fontSize = 14.sp) else l.forEach { Text("${it.start.format(DMH)} to ${it.end.format(HMM)}", color = GOOD, fontSize = 14.sp) } }
            Text("Barrett, The Magus, p. 155. Houses are whole signs from the Ascendant of the moment. \"Unafflicted\" is read here as: no Mars or Saturn in the house, and its lord direct, not within 8°30' of the Sun, and free of their conjunction, square or opposition within 6°.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(10.dp)); Text("A business begun now", color = accent, fontSize = 14.sp); bz.forEach { Mark(it.pass, it.label, it.detail) }
            Text("Thābit ibn Qurra, De Imaginibus, pp. 31-32, in both versions. \"Fortunate\" is read as above. The book would have this judged from your own chart or a question's; here it is the chart of the moment.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        remember(now.toLocalDate(), now.hour, now.minute / 10) { runCatching { val eng = AstroEngine(); Triple(BookElections.foundation(eng, now), BookElections.marriage(eng, now), BookElections.firstRing(eng, now)) }.getOrNull() }?.let { (fo, ma, ring) ->
            Spacer(Modifier.height(10.dp)); Text("Laying a foundation now", color = accent, fontSize = 14.sp); fo.forEach { Mark(it.pass, it.label, it.detail) }
            var sf by rememberSaveable { mutableStateOf(false) }
            if (!sf) Text("Search the next 90 days for a time that passes", Modifier.clickable { sf = true }.padding(vertical = 6.dp), color = accent, fontSize = 15.sp)
            else { val sp by produceState<List<BookElections.Span>?>(null, now.toLocalDate()) { value = withContext(Dispatchers.Default) { runCatching { BookElections.spans(AstroEngine(), now, days = 90) { e, z -> BookElections.foundation(e, z) } }.getOrDefault(emptyList()) } }
                val l = sp; if (l == null) Text("Searching…", color = Dim) else if (l.isEmpty()) Text("No time in 90 days passes both conditions.", color = Soft, fontSize = 14.sp) else l.forEach { Text("${it.start.format(DMH)} to ${it.end.format(DMH)}", color = GOOD, fontSize = 14.sp) } }
            Spacer(Modifier.height(10.dp)); Text("A marriage made now", color = accent, fontSize = 14.sp); ma.forEach { Mark(it.pass, it.label, it.detail) }
            var sm by rememberSaveable { mutableStateOf(false) }
            if (!sm) Text("Search the next 400 days for a time that passes (up to a minute)", Modifier.clickable { sm = true }.padding(vertical = 6.dp), color = accent, fontSize = 15.sp)
            else { val sp by produceState<List<BookElections.Span>?>(null, now.toLocalDate()) { value = withContext(Dispatchers.Default) { runCatching { BookElections.spans(AstroEngine(), now, days = 400) { e, z -> BookElections.marriage(e, z) } }.getOrDefault(emptyList()) } }
                val l = sp; if (l == null) Text("Searching…", color = Dim) else if (l.isEmpty()) Text("No time in 400 days passes every condition.", color = Soft, fontSize = 14.sp) else l.forEach { Text("${it.start.format(DMH)} to ${it.end.format(DMH)}", color = GOOD, fontSize = 14.sp) } }
            Text("The Book of the Treasure of Alexander, pp. 32 and 53. The placings it names for marriage: Venus in Pisces with the Moon in Taurus in sextile to her, or in Cancer; Venus in Taurus with the Moon in Pisces or Cancer; or the two conjunct in those signs. Aspects are taken within 6° and the tropical zodiac is used: the book names neither.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp)
            Spacer(Modifier.height(10.dp)); Text("Making the first ring", color = accent, fontSize = 14.sp)
            ring.forEach { r -> Text("${r.make.start.format(DMH)} to ${r.make.end.format(HMM)}: Wednesday, hour ${r.make.index}, the Moon's. Then rest until ${r.friday.start.format(DMH)} to ${r.friday.end.format(HMM)}, the like hour of Friday.", color = Ink, fontSize = 14.sp, lineHeight = 20.sp) }
            Text("Summa Sacre Magice, pp. 108-110: on a Wednesday, in the hour of the Moon and by the eighth hour; then the work pauses to Friday at the like hour; then three times three days of prayer. On a Wednesday the Moon's hour by day is the second.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        Spacer(Modifier.height(10.dp)); Text("The income talisman: Moon in the eighth degree of Virgo", color = accent, fontSize = 14.sp)
        x.inc.forEach { w -> Text("${w.start.format(DMH)} to ${w.end.format(HMM)}" + (if (w.against.isEmpty()) ": nothing against it" else ": " + w.against.joinToString("; ")), color = if (w.against.isEmpty()) GOOD else Soft, fontSize = 14.sp) }
        Text("Occult Encyclopedia of Magic Squares, pp. 38, 40. The book names no zodiac or orb: the tropical zodiac and 6° are used.", color = Dim, fontSize = 12.sp)
    }
}
