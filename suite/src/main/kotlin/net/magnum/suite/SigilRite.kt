package net.magnum.suite

import android.content.Context
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.CHALDEAN
import net.magnum.core.Settings
import net.magnum.ui.*
import org.json.JSONObject
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * What the owner's books give for consecrating, charging and activating a sigil (assets/sigil_rite.json, built by tools/gen_sigil_rite.py from
 * the mined records). Public-domain words are given whole; rites from books in copyright are the records' restated steps with their pages.
 * The only words written for the app are the short charge, and it says so. Modern practice unless a line says otherwise; no result is promised.
 */
object SigilRite {
    class Rite(val id: String, val kind: String, val name: String, val source: String, val timing: String, val materials: String, val preparation: String, val steps: List<String>, val words: List<String>, val wordsStatus: String, val safety: String)
    class Planet(val divine: String, val divineEnglish: String, val divineSource: String, val hierarchy: List<Pair<String, String>>, val hierarchySource: String, val incense: String, val psalm: String, val virtueVice: String, val number: String,
                 val works: String, val worksPage: String, val hymnNum: Int, val hymnTitle: String, val hymnText: String, val hymnSource: String, val heptDay: String, val heptAngels: String, val heptLatin: String, val heptEnglish: String, val heptSource: String)
    class Data(val rites: List<Rite>, val planets: Map<String, Planet>, val licence: String, val licenceSource: String)
    @Volatile private var cache: Data? = null
    private fun JSONObject.strs(k: String): List<String> = optJSONArray(k)?.let { a -> List(a.length()) { a.optString(it) } } ?: emptyList()
    fun load(ctx: Context): Data? = cache ?: runCatching { parse(ctx.assets.open("sigil_rite.json").bufferedReader().use { it.readText() }) }.getOrNull()?.also { cache = it }
    fun parse(text: String): Data { val j = JSONObject(text); val ra = j.getJSONArray("rites"); val pj = j.getJSONObject("planets"); val order = listOf("Archangel", "Angel of the day", "Intelligence", "Spirit", "Olympic spirit")
        val rites = List(ra.length()) { ra.getJSONObject(it).let { o -> Rite(o.optString("id"), o.optString("kind"), o.optString("name"), o.optString("source"), o.optString("timing"), o.optString("materials"), o.optString("preparation"), o.strs("steps"), o.strs("words"), o.optString("words_status"), o.optString("safety")) } }
        val planets = pj.keys().asSequence().associateWith { k -> val o = pj.getJSONObject(k); val h = o.optJSONObject("hierarchy") ?: JSONObject(); val hy = o.optJSONObject("hymn"); val he = o.optJSONObject("heptameron")
            Planet(o.optString("divine_name"), o.optString("divine_name_english"), o.optString("divine_name_source"), order.mapNotNull { r -> h.optString(r).takeIf { it.isNotBlank() }?.let { r to it } }, o.optString("hierarchy_source"), o.optString("incense"), o.optString("psalm"),
                o.optString("virtue_vice"), o.optString("number"), o.optString("works"), o.optString("works_page"), hy?.optInt("num") ?: 0, hy?.optString("title") ?: "", hy?.optString("text") ?: "", hy?.optString("source") ?: "",
                he?.optString("day") ?: "", he?.optString("angels") ?: "", he?.optString("latin") ?: "", he?.optString("english") ?: "", he?.optString("source") ?: "") }
        val l = j.optJSONObject("licence"); return Data(rites, planets, l?.optString("text") ?: "", l?.optString("source") ?: "") }
    /** The short charge, written for the app from the names the sources give for [planet] (labelled as the app's wherever it is shown). */
    fun charge(p: Planet, statement: String, binding: String): String { val h = p.hierarchy.toMap()
        return listOfNotNull("In the name of ${p.divine}, ${p.divineEnglish},", h["Archangel"]?.let { "and by the archangel $it," }, h["Angel of the day"]?.let { "the angel $it," },
            h["Intelligence"]?.let { i -> "and the intelligence $i" + (h["Spirit"]?.let { ", who governs the spirit $it," } ?: ",") }, "I charge this sigil.", statement.trim().trimEnd('.') + ".", binding.trim().trimEnd('.') + ".").joinToString(" ") }
}

private val CLOCK = DateTimeFormatter.ofPattern("h:mm a")

/** The rite, as items of the bench's list. [hold]: fill the screen with the still sigil. */
fun LazyListScope.SigilRiteItems(planet: String, onPlanet: (String) -> Unit, statement: String, binding: String, hold: () -> Unit) {
    item(key = "rite-head") { val ctx = LocalContext.current; val d = remember { SigilRite.load(ctx) }
        if (d == null) { EmptyLine("The words and rites are not in this build."); return@item }
        val p = d.planets[planet]
        var tts by remember { mutableStateOf<TextToSpeech?>(null) }; var ready by remember { mutableStateOf(false) }
        DisposableEffect(Unit) { val t = TextToSpeech(ctx) { ready = it == TextToSpeech.SUCCESS }; tts = t; onDispose { t.stop(); t.shutdown() } }
        @Composable fun Say(text: String) { if (ready) Row { TextButton({ text.chunked(3500).forEachIndexed { i, c -> tts?.speak(c, if (i == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD, null, "rite$i") } }) { Text("Read it aloud") }; TextButton({ tts?.stop() }) { Text("Stop") } } }
        @Composable fun Body(t: String) = SelectionContainer { Text(t, color = Ink, fontSize = 17.sp, lineHeight = 25.sp) }
        @Composable fun Src(t: String) { if (t.isNotBlank()) Text(t, color = Dim, fontSize = 13.sp, lineHeight = 17.sp, modifier = Modifier.padding(top = 2.dp, bottom = 6.dp)) }
        Column {
            Text("CONSECRATE, CHARGE, ACTIVATE", Modifier.padding(start = 16.dp, top = 18.dp), color = Gold, fontFamily = TitleFont, fontSize = 15.sp, letterSpacing = 2.sp)
            Text("From your books, each with its page. Statement sigils are modern practice; the planetary words are older and are named with their sources. Nothing here promises a result.", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Soft, fontSize = 14.sp, lineHeight = 19.sp)
            Section("The planet of the work", Gold) {
                Text("Choose the planet whose matters your statement belongs to. It sets the names, hymn, psalm and hour below (and the kamea above).", color = Soft, fontSize = 14.sp)
                @OptIn(ExperimentalLayoutApi::class) FlowRow { CHALDEAN.forEach { c -> FilterChip(c == planet, { onPlanet(c) }, { Text("${GLYPH[c] ?: ""} $c") }, Modifier.padding(2.dp)) } }
                if (p != null) { if (p.works.isNotBlank()) { KV("Its works in Agrippa", p.works); Src("Agrippa, Three Books II.22" + if (p.worksPage.isNotBlank()) ", p. ${p.worksPage}" else "") }
                    if (p.virtueVice.isNotBlank()) KV("Virtue to practise / vice to watch", p.virtueVice); if (p.incense.isNotBlank()) KV("Incense", p.incense) }
                val hours by produceState<Pair<String, List<String>>?>(null, planet) { value = withContext(Dispatchers.Default) { runCatching { val e = AstroEngine(); val now = ZonedDateTime.now(Settings.current.zone)
                    val cur = e.currentHour(now); val next = (e.planetaryHours(now.toLocalDate()) + e.planetaryHours(now.toLocalDate().plusDays(1))).filter { it.ruler == planet && it.end.isAfter(now) }.take(3)
                    "Now: the hour of ${cur.ruler}, until ${cur.end.format(CLOCK)}" to next.map { (if (it.start.isBefore(now)) "now" else it.start.format(DateTimeFormatter.ofPattern("EEE h:mm a"))) + " to " + it.end.format(CLOCK) } }.getOrNull() } }
                hours?.let { (now, next) -> KV("Planetary hour", now); if (next.isNotEmpty()) KV("Next hours of $planet", next.joinToString("; ")) }
                Src("The planet's day and hour is the timing your talisman books agree on (Lippman and Colin; Gonzalez-Wippler; Zalewski; Warnock). The sigil books set no hour.")
            }
            if (p != null) Section("Words to speak for $planet", Gold) {
                KV("Divine name", "${p.divine}: ${p.divineEnglish}"); Src(p.divineSource)
                p.hierarchy.forEach { (r, n) -> KV(r, n) }; Src(p.hierarchySource)
                if (p.number.isNotBlank()) { Text("Intone the name, archangel, intelligence and spirit ${p.number} times, the planet's number.", color = Ink, fontSize = 16.sp); Src("Rankine and d'Este, Practical Planetary Magick, pp. 119-125 (restated)") }
                Folio("A charge for this sigil", Gold, initiallyOpen = true, key = "rite-charge") { val c = SigilRite.charge(p, statement, binding); Body(c); Src("Written for this app from the names above and your own statement and binding. Not from a book."); Say(c) }
                if (p.hymnText.isNotBlank()) Folio("Orphic hymn ${p.hymnNum}: ${p.hymnTitle}", Gold, key = "rite-hymn-$planet", summary = "Whole, to be spoken") { Body(p.hymnText.trim()); Src(p.hymnSource); Say(p.hymnText) }
                Psalter.numbersIn(p.psalm).firstOrNull()?.let { n -> Psalter.get(ctx, n)?.let { ps -> Folio("Psalm $n", Gold, key = "rite-psalm-$planet", summary = p.psalm.substringAfter("(", "").trimEnd(')')) { PsalmText(ps, showHebrew = false); Say(ps.kjv.joinToString(" ")) } } }
                if (p.heptEnglish.isNotBlank()) Folio("Heptameron: conjuration of ${p.heptDay}", Gold, key = "rite-hept-$planet", summary = "Angels: ${p.heptAngels}") { Body(p.heptEnglish); if (p.heptLatin.isNotBlank()) { Text("Latin", Modifier.padding(top = 8.dp), color = Gold, fontSize = 14.sp); Body(p.heptLatin) }
                    Src(p.heptSource); Text("This calls the angels of the day by name. Close with the licence to depart below.", color = Soft, fontSize = 14.sp); Say(p.heptEnglish) }
                if (d.licence.isNotBlank()) Folio("Licence to depart", Gold, initiallyOpen = true, key = "rite-licence") { Body(d.licence); Src(d.licenceSource)
                    Text("Say it at the end whenever you have called an angel, intelligence or spirit by name, whether or not anything was felt.", color = Soft, fontSize = 14.sp); Say(d.licence) }
            }
            Text("WAYS TO ACTIVATE IT", Modifier.padding(start = 16.dp, top = 16.dp), color = Gold, fontFamily = TitleFont, fontSize = 15.sp, letterSpacing = 2.sp)
            Text("Your books disagree, so each is given as its own way. Sigils for Magic says burn and forget; Digital Sigil Magic says keep the sigil and come back to it on three days; Sigils of Power says once a day for three days. Choose one and keep to it.", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Soft, fontSize = 14.sp, lineHeight = 19.sp)
            d.rites.forEach { r -> if (r.kind == "consecrate" && r == d.rites.first { it.kind == "consecrate" }) { Text("WAYS TO CONSECRATE IT", Modifier.padding(start = 16.dp, top = 16.dp), color = Gold, fontFamily = TitleFont, fontSize = 15.sp, letterSpacing = 2.sp)
                    Text("These are your books' rites for a talisman or pentacle, for when the sigil is put on paper, metal or wax and kept.", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Soft, fontSize = 14.sp, lineHeight = 19.sp) }
                Box(Modifier.padding(horizontal = 8.dp, vertical = 3.dp)) { Folio(r.name, Gold, key = "rite-${r.id}", summary = r.source.substringBefore(",").take(48)) {
                    Src(r.source); if (r.timing.isNotBlank() && r.timing != "none") KV("When", r.timing); if (r.materials.isNotBlank()) KV("You need", r.materials); if (r.preparation.isNotBlank()) KV("Before", r.preparation)
                    r.steps.forEachIndexed { i, st -> Row(Modifier.padding(vertical = 4.dp)) { Text("${i + 1}", Modifier.width(28.dp), color = Gold, fontSize = 17.sp); SelectionContainer { Text(st, color = Ink, fontSize = 17.sp, lineHeight = 25.sp) } } }
                    if (r.words.isNotEmpty()) { Text("Words", Modifier.padding(top = 8.dp), color = Gold, fontSize = 15.sp); r.words.forEach { Body(it) }
                        Src(if (r.wordsStatus.startsWith("verbatim")) "Given whole: public domain." else "Names and set phrases only; the book's own wording stays in your copy."); if (r.wordsStatus.startsWith("verbatim")) Say(r.words.joinToString(" ")) }
                    if (r.safety.isNotBlank()) KV("The book's caution", r.safety)
                    if (r.steps.any { it.contains("burn", true) || it.contains("flame", true) }) Text("Fire: a fireproof dish, tongs in place of fingers, nothing left burning.", color = Warn, fontSize = 14.sp)
                    if (r.steps.any { it.contains("blood", true) }) Text("The step with blood is the book's own suggestion and is not needed; leave it out.", color = Warn, fontSize = 14.sp)
                    if (r.kind == "activate") Button(hold, Modifier.padding(top = 6.dp)) { Text("Begin: hold the sigil still") }
                } } }
        }
    }
}
