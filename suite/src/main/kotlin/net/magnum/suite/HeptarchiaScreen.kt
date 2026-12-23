package net.magnum.suite

import net.magnum.ui.FilterChip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.HeptarchiaBook
import net.magnum.core.HeptarchiaBook.Entity
import net.magnum.core.PlanetaryHour
import net.magnum.ui.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private val HP_TABS = listOf("Now", "Kings and Princes", "By goal", "Working", "About")
private val HP_HM = DateTimeFormatter.ofPattern("h:mm a")
private val HP_DAY = DateTimeFormatter.ofPattern("EEE d MMM")

/** The planetary day now (sunrise to sunrise) and its hours, by the app's ephemeris and your place; empty when not computable. */
private data class HpNow(val now: ZonedDateTime, val hours: List<PlanetaryHour>, val hour: PlanetaryHour?) { val dayRuler get() = hours.firstOrNull()?.ruler }

private fun hpNow(eng: AstroEngine, now: ZonedDateTime): HpNow = runCatching {
    val sr = eng.sunEvent(now.toLocalDate(), true)
    val hours = eng.planetaryHours(if (now.isBefore(sr)) now.toLocalDate().minusDays(1) else now.toLocalDate())
    HpNow(now, hours, hours.lastOrNull { !now.isBefore(it.start) && now.isBefore(it.end) })
}.getOrDefault(HpNow(now, emptyList(), null))

/** The next windows in which [e] works by the book's rule (its day, its hour), from [from], up to [max]. */
private fun hpNext(eng: AstroEngine, e: Entity, from: ZonedDateTime, max: Int = 3): List<PlanetaryHour> {
    val out = mutableListOf<PlanetaryHour>()
    for (d in -1..8) { if (out.size >= max) break
        val hours = runCatching { eng.planetaryHours(from.toLocalDate().plusDays(d.toLong())) }.getOrDefault(emptyList())
        out += HeptarchiaBook.windows(hours, e).filter { it.end.isAfter(from) } }
    return out.take(max)
}
private fun hpSpan(h: PlanetaryHour) = "${h.start.format(HP_DAY)}, ${h.start.format(HP_HM)} – ${h.end.format(HP_HM)} (hour ${h.index}, ${h.ruler})"

@Composable
fun HeptarchiaScreen(back: () -> Unit) {
    val ctx = LocalContext.current
    val book by produceState<HeptarchiaBook.Book?>(null) { value = withContext(Dispatchers.IO) { HeptarchiaBook.load(ctx) } }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        TopBar("Heptarchia", "Goldsmith, Easy Enochian: the seven Kings and Princes, their hours, goals and the nine-phase working", Gold, back)
        val b = book
        if (b == null) { BtEmpty("Opening… (if this stays, heptarchia_book.json is not in this build: tools/gen_heptarchia_book.py makes it from the mined record)"); return@Column }
        ScrollableTabRow(tab, edgePadding = 8.dp, containerColor = Color.Transparent) { HP_TABS.forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } }
        when (tab) { 0 -> HpNowTab(b); 1 -> HpEntitiesTab(b); 2 -> HpGoalTab(b); 3 -> HpWorkingTab(b); else -> HpAboutTab(b) }
    }
}

@Composable
private fun HpEntityLines(e: Entity, level: HeptarchiaBook.Level? = null) {
    Text("${if (e.isKing) "King" else "Prince"} ${e.name}" + if (e.pronunciation.isNotBlank()) "  ·  said ${e.pronunciation} (the book's guide)" else "", color = Ink, fontSize = 15.sp)
    Text("${e.office} (p. ${e.officePage})", color = Soft, fontSize = 13.sp)
    Text("Works on ${e.day} in the hour of ${e.hourPlanet}" + if (!e.isKing) " (not the day's planet)" else " (his own planet)" + "", color = Dim, fontSize = 12.sp)
    level?.let { Text(it.label, color = if (it == HeptarchiaBook.Level.BEST) Gold else Soft, fontSize = 12.sp) }
}

@Composable
private fun HpNowTab(b: HeptarchiaBook.Book) {
    var now by remember { mutableStateOf(ZonedDateTime.now()) }
    LaunchedEffect(Unit) { while (true) { delay(60_000); now = ZonedDateTime.now() } }
    val eng = remember { AstroEngine() }
    val st by produceState<HpNow?>(null, now.hour, now.minute / 5) { value = withContext(Dispatchers.Default) { hpNow(eng, now) } }
    LazyColumn(Modifier.fillMaxSize()) {
        val s = st
        if (s == null) { item { BtEmpty("Computing the planetary hours…") }; return@LazyColumn }
        val dr = s.dayRuler; val h = s.hour
        if (dr == null || h == null) { item { BtEmpty("The planetary hours could not be computed for your place (sunrise and sunset are needed).") }; return@LazyColumn }
        item { Section("Who rules now") {
            Text("Planetary day of ${dr} (${HeptarchiaBook.dayOf(dr)}, from sunrise); hour ${h.index} of ${h.ruler}, ${h.start.format(HP_HM)} – ${h.end.format(HP_HM)}.", color = Soft, fontSize = 13.sp)
            val day = HeptarchiaBook.dayOf(dr)
            listOfNotNull(b.king(day), b.prince(day)).forEach { e ->
                Column(Modifier.padding(top = 8.dp)) {
                    HpEntityLines(e, HeptarchiaBook.level(e, dr, h.ruler))
                    val w = HeptarchiaBook.windows(s.hours, e)
                    Text("Today's hours for ${e.name}: " + w.joinToString("; ") { "${it.start.format(HP_HM)} – ${it.end.format(HP_HM)}" }, color = Ink, fontSize = 13.sp)
                }
            }
            BtNote(HeptarchiaBook.DEE_NOTE, Dim)
        } }
        item { Section("Who the book's ladder allows in this hour") {
            val ok = HeptarchiaBook.workable(b.entities, dr, h.ruler)
            ok.forEach { (e, lv) -> Text("${e.name} (${e.role}, ${e.day}): ${lv.label}", color = if (lv == HeptarchiaBook.Level.BEST) Gold else Ink, fontSize = 13.sp, modifier = Modifier.padding(vertical = 2.dp)) }
            Text("Emergency, any day and hour: ${b.executives.joinToString(" or ") { it.name }} (${b.anyTime}, p. ${b.anyTimePage}).", color = Soft, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            Text("The book: the conjuration itself must fall inside the hour; setup and closing may run over.", color = Dim, fontSize = 12.sp)
        } }
        item { Section("Today's hours") { s.hours.forEach { x ->
            val mark = if (x == h) "▸ " else "   "
            Text("$mark${x.index}. ${x.ruler}  ${x.start.format(HP_HM)} – ${x.end.format(HP_HM)}" + b.entities.filter { HeptarchiaBook.windows(s.hours, it).contains(x) }.joinToString("") { "  · ${it.name}" },
                color = if (x == h) Gold else Soft, fontSize = 12.sp) } } }
    }
}

@Composable
private fun HpEntitiesTab(b: HeptarchiaBook.Book) {
    LazyColumn(Modifier.fillMaxSize()) {
        item { Text("Names as the book prints them. Under each day, Dee's own Compendium (ENO-0006) as the app already holds it, kept apart.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 13.sp) }
        HeptarchiaBook.DAY_PLANET.forEach { (day, planet) ->
            item(key = day) { Section("$day · $planet") {
                listOfNotNull(b.king(day), b.prince(day)).forEach { e -> Column(Modifier.padding(vertical = 4.dp)) {
                    HpEntityLines(e)
                    if (e.bestFor.isNotBlank()) Text("The book suggests him for: ${e.bestFor} (pp. ${e.page})", color = Soft, fontSize = 12.sp)
                    Text("Hours on his day: " + HeptarchiaBook.hourNumbers(e).joinToString(", ") + " from sunrise (p. ${e.hourPage})", color = Dim, fontSize = 12.sp)
                } }
                BtNote(HeptarchiaBook.DEE_NOTE, Dim)
                Text("Seal, ministers and a full conjuration for this King and Prince: not given in the book (it sends readers to the author's website).", color = Dim, fontSize = 12.sp)
                Text("Dee's Compendium (ENO-0006):", color = Gold, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                HeptarchiaCard(planet)
            } }
        }
        item { Section("Carmara and Hagonel") { b.executives.forEach { x -> Text("${x.name}: ${x.summary} (p. ${x.page})", color = Ink, fontSize = 13.sp, modifier = Modifier.padding(vertical = 3.dp)) } } }
    }
}

@Composable
private fun HpGoalTab(b: HeptarchiaBook.Book) {
    var sel by rememberSaveable { mutableStateOf<String?>(null) }
    val eng = remember { AstroEngine() }
    LazyColumn(Modifier.fillMaxSize()) {
        item { Text("Pick a goal. The book's table (pp. 46, 55) names the King, the Prince or both; the next times come from the book's hour rule and your place.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 13.sp) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
            b.goals.forEach { g -> FilterChip(sel == g.goal, { sel = if (sel == g.goal) null else g.goal }, { Text(g.goal, fontSize = 12.sp) }, Modifier.padding(2.dp)) } } }
        val g = b.goals.firstOrNull { it.goal == sel }
        if (g != null) item(key = g.goal) {
            val next by produceState<Map<String, List<PlanetaryHour>>?>(null, g.goal) { value = withContext(Dispatchers.Default) {
                val now = ZonedDateTime.now(); g.entities.mapNotNull { b.entity(it) }.associate { it.name to hpNext(eng, it, now) } } }
            Section("${g.goal}: ${g.entities.joinToString(" + ")} · ${g.day} · ${g.type} (p. ${g.page})") {
                g.entities.forEach { n -> val e = b.entity(n)
                    if (e == null) Text("$n: works any day and any hour (p. ${b.anyTimePage}).", color = Ink, fontSize = 13.sp)
                    else Column(Modifier.padding(vertical = 4.dp)) {
                        HpEntityLines(e)
                        val w = next?.get(e.name)
                        Text(when { w == null -> "Finding the next hours…"; w.isEmpty() -> "No window found in the next eight days (the hours could not be computed)."
                            else -> "Best (right day, right hour): " + w.joinToString("; ") { hpSpan(it) } }, color = Ink, fontSize = 13.sp)
                    } }
                Text("If the best time cannot be met, the book's ladder (p. ${b.ladderPage}):", color = Gold, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
                b.ladder.forEach { r -> Text("${r.level}: ${r.rule}", color = Soft, fontSize = 13.sp) }
                BtNote(HeptarchiaBook.DEE_NOTE, Dim)
                Text("The book's own rule for every Charge: include its safety clause, never name another person without their permission, never override another's will.", color = Dim, fontSize = 12.sp)
            }
        }
    }
}

/** One step of the player: its words (restated or verbatim), the source texts it calls for, and notes. */
private data class HpStep(val title: String, val body: String, val texts: List<Pair<String, String>> = emptyList(), val notes: List<String> = emptyList())

private fun hpSteps(b: HeptarchiaBook.Book, w: HeptarchiaBook.Working): List<HpStep> {
    fun texts(prefix: String) = b.workings.firstOrNull { it.name.startsWith(prefix) }?.texts.orEmpty()
    val oration = texts("Oration to God"); val key1 = texts("First Angelic Key"); val key2 = texts("Second Angelic Key")
    val carmara = texts("Conjuration of CARMARA"); val hagonel = texts("Conjuration of HAGONEL")
    val dee = "Dee, Heptarchia Mystica (public domain), as the book reproduces it"
    val out = mutableListOf<HpStep>()
    if (w.preparation.isNotBlank() && w.preparation != "none" && !w.preparation.startsWith("See step")) out += HpStep("Preparation", w.preparation)
    w.steps.forEachIndexed { i, s ->
        val t = mutableListOf<Pair<String, String>>(); val n = mutableListOf<String>()
        val low = s.lowercase()
        when {
            low.contains("prayer of enoch") -> n += "The Prayer of Enoch is not printed in the book (p. 24); the record holds only its outline."
            low.startsWith("4 oration") || low.contains("read the oration") -> oration.forEach { t += "Oration to God — $dee" to it }
            low.startsWith("5 first key") || low.contains("first key (evocation)") -> key1.forEach { t += "First Key — Dee and Kelley (public domain)" to it }
            low.contains("second key") -> key2.forEach { t += "Second Key — Dee and Kelley (public domain)" to it }
            low.startsWith("7 conjuration") -> { n += "The book does not print a conjuration for each King and Prince (pp. 28-29: on the author's website). Below: the pattern it gives, then Dee's conjurations of Carmara and Hagonel, the only ones the record holds."
                b.workings.firstOrNull { it.name.startsWith("Conjuration pattern") }?.steps?.take(2)?.forEach { t += "The pattern (restated, pp. 28-29)" to it }
                carmara.getOrNull(1)?.let { t += "Gloria Patri (traditional)" to it }; hagonel.getOrNull(1)?.let { t += "Lord's Prayer (traditional)" to it } }
        }
        if (low.contains("conjuration of carmara")) { carmara.getOrNull(0)?.let { t += "Conjuration of Carmara — $dee" to it }; carmara.getOrNull(1)?.let { t += "Gloria Patri (traditional)" to it } }
        if (low.contains("conjuration of hagonel")) { hagonel.getOrNull(0)?.let { t += "Conjuration of Hagonel — $dee" to it }; hagonel.getOrNull(1)?.let { t += "Lord's Prayer (traditional)" to it } }
        if (low.contains("tuning") || low.contains("greater invoking")) n += "The planetary divine names, archangels and intelligences for this tuning are not printed in the book."
        if (low.contains("charge")) n += "The book's Charge has five parts: what, when, where, how, and a safety clause (\"without harm to me or my loved ones\"). Its own template text is on p. 8."
        out += HpStep("Step ${i + 1} of ${w.steps.size}", s, t, n)
    }
    if (w.texts.isNotEmpty() && out.none { it.texts.isNotEmpty() }) out += HpStep("The words", "As the record holds them (${w.wordsStatus}).", w.texts.map { w.name to it })
    return out
}

@Composable
private fun HpLicenceStep(b: HeptarchiaBook.Book) {
    Section("Licence to depart") {
        val l = b.licence
        if (l != null) {
            Text("The book's licence to depart (pp. ${l.page}, ${l.length}) begins \u201c${l.opening}\u201d. The record holds only its opening words: read the rest in your copy of the book.", color = Ink, fontSize = 14.sp)
            Text("The book: the licence is not a banishing; pause after it, then close MADRIAX and AOEVEAE, knock once and declare the temple closed.", color = Soft, fontSize = 13.sp)
        } else Text("The book gives no licence to depart for this working.", color = Ink, fontSize = 14.sp)
        Text("The app's general licence (${HeptarchiaBook.GENERAL_LICENCE_SOURCE}), if you want words in full:", color = Gold, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        SelectionContainer { Text(HeptarchiaBook.GENERAL_LICENCE, color = Soft, fontSize = 13.sp) }
    }
}

@Composable
private fun HpWorkingTab(b: HeptarchiaBook.Book) {
    var which by rememberSaveable { mutableIntStateOf(b.workings.indexOfFirst { it.name.startsWith("Full nine-phase") }.coerceAtLeast(0)) }
    var at by rememberSaveable(which) { mutableIntStateOf(0) }
    val w = b.workings.getOrNull(which) ?: return
    val steps = remember(which) { hpSteps(b, w) }
    val last = steps.size   // the licence is the last page of every working
    LazyColumn(Modifier.fillMaxSize()) {
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
            b.workings.forEachIndexed { i, x -> FilterChip(which == i, { which = i }, { Text(x.name.substringBefore(" (").take(40), fontSize = 12.sp) }, Modifier.padding(2.dp)) } } }
        item { Section(w.name) {
            Text("pp. ${w.pages} · ${w.wordsStatus}", color = Dim, fontSize = 12.sp)
            if (w.timing.isNotBlank()) Text("When: ${w.timing}", color = Soft, fontSize = 13.sp)
            if (w.materials.isNotBlank()) Text("You need: ${w.materials}", color = Soft, fontSize = 13.sp)
            w.cautions.forEach { BtNote(it) }
            if (w.notes.isNotBlank()) Text(w.notes, color = Dim, fontSize = 12.sp)
            Text("Steps restated from the book with its pages; Dee's texts, the Keys and the prayers verbatim (public domain). Traditional practice as the book gives it; the app makes no claim about results.", color = Dim, fontSize = 11.sp)
        } }
        item { Row(Modifier.padding(horizontal = 8.dp)) {
            TextButton({ if (at > 0) at-- }, enabled = at > 0) { Text("← Back") }
            Text("${minOf(at + 1, last + 1)} / ${last + 1}", Modifier.weight(1f).padding(top = 12.dp), color = Dim, fontSize = 12.sp)
            TextButton({ if (at < last) at++ }, enabled = at < last) { Text("Next →") }
        } }
        if (at < last) item(key = "s$which-$at") { val s = steps[at]
            Section(s.title) {
                Text(s.body, color = Ink, fontSize = 16.sp)
                s.notes.forEach { BtNote(it, Dim) }
                s.texts.forEach { (label, text) -> Text(label, color = Gold, fontSize = 12.sp, modifier = Modifier.padding(top = 8.dp)); SelectionContainer { Text(text, color = Ink, fontSize = 15.sp) } }
            } }
        else item(key = "lic$which") { HpLicenceStep(b) }
    }
}

@Composable
private fun HpAboutTab(b: HeptarchiaBook.Book) {
    LazyColumn(Modifier.fillMaxSize()) {
        item { Section("Source") { Text("${b.sourceLine} (${b.archiveId}). ${b.rights}.", color = Soft, fontSize = 13.sp); Text(b.summary, color = Dim, fontSize = 12.sp) } }
        item { Section("The hour rule") { Text(b.hourRule, color = Ink, fontSize = 13.sp); BtNote(HeptarchiaBook.DEE_NOTE, Dim)
            b.timingRules.forEach { Text("· ${it.rule} (${it.appliesTo}, p. ${it.page})", color = Soft, fontSize = 12.sp) } } }
        item { Section("What the book leaves out") { b.omissions.forEach { Text("· $it", color = Soft, fontSize = 13.sp) }
            Text("· Seals of the Kings and Princes, the names of the 42 ministers, and a conjuration for each King and Prince: not given in the book.", color = Soft, fontSize = 13.sp) } }
        item { Section("Where the book departs from Dee, or disagrees") { b.disagreements.forEach { BtNote(it, Soft) } } }
        item { Section("Cautions (the book's own)") { b.safety.forEach { BtNote(it) } } }
        item { Section("Practices") { b.practices.forEach { p -> Text("${p.name} (p. ${p.page})", color = Gold, fontSize = 13.sp); p.steps.forEach { Text("· $it", color = Soft, fontSize = 12.sp) } } } }
    }
}
