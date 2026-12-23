package net.magnum.arcana

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.horizontalScroll
import net.magnum.core.*
import net.magnum.ui.*

private val Dim3: androidx.compose.ui.graphics.Color get() = Dim
private val Hiero = FontFamily(Font(R.font.noto_egyptian))
private val MOTHERS = setOf('א', 'מ', 'ש'); private val DOUBLES = setOf('ב', 'ג', 'ד', 'כ', 'פ', 'ר', 'ת')

@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun Keys(keys: List<String>, onKey: (String) -> Unit, rtl: Boolean = false) {
    FlowRow(Modifier.fillMaxWidth()) { keys.forEach { k ->
        Box(Modifier.padding(2.dp).size(44.dp).background(Raised, RoundedCornerShape(8.dp)).clickable { onKey(k) }, contentAlignment = Alignment.Center) {
            Text(k, fontSize = 22.sp) } } }
}

@Composable
private fun EqualValues(core: CoreDb, script: String, value: Int, onPick: (String) -> Unit) {
    val words = remember(script, value) { if (value > 0) core.wordsByValue(script, value) else emptyList() }
    val skinnerX1 = remember(script, value) { if (script == "el" && value > 0) core.skinnerFor("Isopsephy $value").map { it[2] } else emptyList() }
    Section("Equal value in your library · $value") {
        if (words.isEmpty()) Text("No other word with this value appears in the app's texts yet.", fontSize = 13.sp, color = Dim3)
        words.forEach { (w, refs, n) -> Row(Modifier.fillMaxWidth().clickable { onPick(w) }.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(w, fontSize = 20.sp, modifier = Modifier.width(150.dp)); Text("×$n · $refs", fontSize = 12.sp, color = Dim3) } }
        if (skinnerX1.isNotEmpty()) { Text("Skinner's isopsephy list (X1) at $value:", Modifier.padding(top = 6.dp), fontSize = 12.sp, color = Gold); skinnerX1.forEach { Text("· $it", fontSize = 14.sp) } }
        Text("Equal number is a link to contemplate, not an identity of meaning.", fontSize = 12.sp, color = Dim3)
    }
}

/** Translation and transliteration tools: Hebrew, Greek, English, Enochian, Egyptian. */
@Composable
fun LanguageScreen(core: CoreDb, onBack: () -> Unit, onCard: (String) -> Unit) {
    var tab by rememberSaveable { mutableStateOf("Hebrew") }
    var input by rememberSaveable { mutableStateOf("אגיאל") }
    var greek by rememberSaveable { mutableStateOf("ΑΒΡΑΣΑΞ") }
    var plain by rememberSaveable { mutableStateOf("Abrasax") }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Languages", "Hebrew · Enochian · Latin · Greek · Arabic · Coptic · Egyptian", onBack = onBack) }
        item { Row(Modifier.padding(horizontal = 8.dp).horizontalScroll(rememberScrollState())) { listOf("Start", "Hebrew", "Enochian", "Latin", "Greek", "Arabic", "Coptic", "Egyptian", "Scripts", "English", "Alphabets", "Tools", "Practice").forEach { t ->
            FilterChip(tab == t, { tab = t }, { Text(t) }, Modifier.padding(2.dp)) } } }
        when (tab) {
            "Start" -> item { LanguagePathCard { tab = it } }
            "Tools" -> item { QabalisticTools() }
            "Practice" -> item { PracticeTab() }
            "Latin" -> item { LatinTab() }
            "Arabic" -> item { ArabicTab() }
            "Coptic" -> item { CopticTab() }
            "Hebrew" -> {
                val heb = if (Lang.hebLetters(input).isNotEmpty()) Lang.hebLetters(input) else Lang.latinToHebrew(input)
                val fromLatin = Lang.hebLetters(input).isEmpty() && input.isNotBlank()
                item { Section("Hebrew word") {
                    OutlinedTextField(input, { input = it }, Modifier.fillMaxWidth(), label = { Text("Type Hebrew, or a name in Latin letters") }, singleLine = true)
                    Text(heb, fontSize = 40.sp, style = TextStyle(textDirection = TextDirection.Rtl), modifier = Modifier.fillMaxWidth())
                    if (fromLatin) Text("Approximate spelling from Latin letters (inner vowels dropped, finals applied). Check against your source; edit with the keys.", fontSize = 12.sp, color = Dim3)
                    Text("Transliteration: ${Lang.hebToLatin(heb)}", fontSize = 13.sp, color = Dim3)
                    Keys(Lang.HEBREW.map { it.glyph.toString() } + listOf("ך", "ם", "ן", "ף", "ץ", " ", "⌫"), { k -> input = when (k) { "⌫" -> heb.dropLast(1); else -> heb + k } })
                } }
                item { Section("Values") {
                    Lang.Method.values().forEach { m -> KV(m.label, Lang.gematria(heb, m).toString()) }
                    KV("Digit sum", Lang.reduce(Lang.gematria(heb)).toString())
                } }
                item { Section("Letter by letter") {
                    heb.filter { it != ' ' }.forEach { c -> val base = Lang.HEBREW.firstOrNull { it.glyph == c || it.finalGlyph == c } ?: return@forEach
                        val idx = Lang.HEBREW.indexOf(base); val path = idx + 11
                        val cls = when (base.glyph) { in MOTHERS -> "mother"; in DOUBLES -> "double"; else -> "simple" }
                        Row(Modifier.fillMaxWidth().clickable { onCard(trumpForPath(path)) }.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(c.toString(), fontSize = 26.sp, modifier = Modifier.width(40.dp))
                            Text("${base.name} · ${if (c == base.finalGlyph) "${base.value} (final ${base.finalValue})" else base.value} · $cls · path $path · ${trumpForPath(path)}", fontSize = 13.sp) } }
                    Text("Paths and trumps follow the Golden Dawn attribution; tap a letter to open its trump.", fontSize = 12.sp, color = Dim3)
                } }
                item { EqualValues(core, "he", Lang.gematria(heb)) { input = it } }
            }
            "Scripts" -> {
                item { ScriptsTab(input) { input = it } }
            }
            "Greek" -> {
                item { Section("Greek word") {
                    OutlinedTextField(plain, { plain = it; greek = Lang.latinToGreek(it) }, Modifier.fillMaxWidth(), label = { Text("Latin letters (ee = η, oo = ω)") }, singleLine = true)
                    OutlinedTextField(greek, { greek = it }, Modifier.fillMaxWidth(), label = { Text("Greek (edit directly)") }, singleLine = true)
                    Text(greek, fontSize = 34.sp)
                    Keys(Lang.GREEK.map { it.lower.toString() } + listOf("ς", "⌫"), { k -> greek = if (k == "⌫") greek.dropLast(1) else greek + k })
                    KV("Isopsephy", Lang.isopsephy(greek).toString()); KV("Digit sum", Lang.reduce(Lang.isopsephy(greek)).toString())
                    Text("Barbarous names (voces magicae) are often counted this way: ΑΒΡΑΣΑΞ and ΜΕΙΘΡΑΣ both give 365.", fontSize = 12.sp, color = Dim3)
                } }
                item { EqualValues(core, "el", Lang.isopsephy(greek)) { greek = it } }
            }
            "English" -> item { Section("English") {
                OutlinedTextField(plain, { plain = it }, Modifier.fillMaxWidth(), label = { Text("Word or name") }, singleLine = true)
                KV("Ordinal (A=1 … Z=26)", Lang.englishOrdinal(plain).toString()); KV("Reduced (A=1 … I=9, J=1 …)", Lang.englishReduced(plain).toString())
                KV("As Hebrew", Lang.latinToHebrew(plain) + " = " + Lang.gematria(Lang.latinToHebrew(plain)))
                KV("As Greek", Lang.latinToGreek(plain) + " = " + Lang.isopsephy(Lang.latinToGreek(plain)))
                KV("As Enochian letters", Lang.enochianNames(plain).joinToString(" ") { it.second })
                Text("English letter values are modern conventions, not a historical tradition; Hebrew and Greek spellings here are approximate.", fontSize = 12.sp, color = Dim3)
            } }
            "Enochian" -> {
                item { EnochianTab(plain, { plain = it }, core) }
                item { GreatTable(core) }
                item { Sigillum(core) }
                item { AngelicalLexicon(core) }
            }
            "Egyptian" -> {
                val signs = Lang.englishToUniliterals(plain)
                item { Section("Name in hieroglyphs") {
                    OutlinedTextField(plain, { plain = it }, Modifier.fillMaxWidth(), label = { Text("Name in Latin letters") }, singleLine = true)
                    Text(signs.joinToString("") { Lang.glyph(it) }, fontFamily = Hiero, fontSize = 44.sp)
                    Text(signs.joinToString(" ") { it.translit }, fontSize = 14.sp, color = Dim3)
                    Text("Written with single-consonant signs, the modern convention for names. Egyptian words were spelled differently, with many more signs and determinatives.", fontSize = 12.sp, color = Dim3)
                } }
                item { Section("Uniliteral signs (Gardiner)") { Lang.UNILITERALS.forEach { u ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                        Text(Lang.glyph(u), fontFamily = Hiero, fontSize = 30.sp, modifier = Modifier.width(52.dp))
                        Text("${u.translit} · ${u.gardiner} · ${u.sign}", fontSize = 14.sp) } }
                    Text("Font: Noto Sans Egyptian Hieroglyphs (SIL Open Font License).", fontSize = 12.sp, color = Dim3) } }
            }
            else -> {
                item { Section("Hebrew alphabet") { SelectionContainer { Column { Lang.HEBREW.forEachIndexed { i, l ->
                    Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${l.glyph}${l.finalGlyph?.let { " $it" } ?: ""}", fontSize = 24.sp, modifier = Modifier.width(64.dp))
                        Text("${l.name} · ${l.latin} · ${l.value}${l.finalValue?.let { " (final $it)" } ?: ""} · path ${i + 11}", fontSize = 13.sp) } } } } } }
                item { Section("Greek alphabet") { SelectionContainer { Column { Lang.GREEK.forEach { l ->
                    Row(Modifier.padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${l.upper} ${l.lower}", fontSize = 22.sp, modifier = Modifier.width(64.dp)); Text("${l.name} · ${l.latin} · ${l.value}", fontSize = 13.sp) } } } } } }
            }
        }
        item { Text("Letter values are the standard ones. Gematria methods: standard; finals as 500–900; ordinal; reduced (each letter to its digit, the Aiq Bekar values).", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim3) }
    }
}


private val SCRIPT_NAMES = listOf("celestial" to "Celestial", "malachim" to "Malachim", "passage" to "Passing of the River", "theban" to "Theban (Honorius)")

/** Write a name in Agrippa's magical scripts, letter images cut from the printed plates (III.29-30). */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun ScriptsTab(input: String, onInput: (String) -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val man = remember { runCatching { org.json.JSONObject(ctx.assets.open("scripts/scripts.json").bufferedReader().readText()).getJSONObject("scripts") }.getOrNull() }
    var script by rememberSaveable { mutableStateOf("celestial") }
    var latin by rememberSaveable { mutableStateOf("Agiel") }
    val theban = script == "theban"
    val heb = Lang.hebLetters(input).ifEmpty { Lang.latinToHebrew(input) }
    val letters: List<String> = if (theban) latin.uppercase().filter { it.isLetter() }.map { c -> when (c) { 'J' -> "I"; 'U', 'W' -> "V"; else -> c.toString() } }
        else heb.filter { it != ' ' }.map { c -> (Lang.HEBREW.firstOrNull { it.finalGlyph == c }?.glyph ?: c).toString() }
    Section("Write in a magical script") {
        LazyRow { items(SCRIPT_NAMES) { (k, l) -> FilterChip(script == k, { script = k }, { Text(l, fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
        if (theban) OutlinedTextField(latin, { latin = it }, Modifier.fillMaxWidth(), label = { Text("Latin letters (Theban has no J, U or W: I and V are used)") }, singleLine = true)
        else { OutlinedTextField(input, { onInput(it) }, Modifier.fillMaxWidth(), label = { Text("Hebrew, or a name in Latin letters") }, singleLine = true)
            Text(heb, fontSize = 28.sp, style = TextStyle(textDirection = TextDirection.Rtl), modifier = Modifier.fillMaxWidth()) }
        net.magnum.ui.ScriptFonts.of(script)?.let { face ->
            val txt = if (theban) letters.joinToString("") else heb.filter { it != ' ' }
            SelectionContainer { Text(txt, Modifier.fillMaxWidth().background(Color(0xFFFDFAF2), RoundedCornerShape(10.dp)).padding(horizontal = 12.dp, vertical = 6.dp),
                color = Color(0xFF1A1410), fontSize = 54.sp, fontFamily = face,
                style = TextStyle(textDirection = if (theban) TextDirection.Ltr else TextDirection.Rtl)) }
            Text("Vector letters (sharp at any size), traced from the plate letters below.", fontSize = 12.sp, color = Dim3)
        }
        val m = man?.optJSONObject(script)
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides if (theban) androidx.compose.ui.unit.LayoutDirection.Ltr else androidx.compose.ui.unit.LayoutDirection.Rtl) {
            FlowRow(Modifier.fillMaxWidth().background(Color(0xFFFDFAF2), RoundedCornerShape(10.dp)).padding(8.dp)) {
                letters.forEach { l -> val f = m?.optJSONArray(l)?.optString(0)
                    Column(Modifier.padding(3.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        if (f != null) CardImage(f, false, 56.dp, 1, zoomable = false) else Text("?", color = Color.Black)
                        Text(l, fontSize = 12.sp, color = Color(0xFF444444)) } } }
        }
        Text(if (theban) "Theban is written left to right with Latin letters, as Agrippa gives it." else "Hebrew scripts run right to left; final letters use their ordinary form.", fontSize = 12.sp, color = Dim3)
    }
    Section("The plates as printed") {
        listOf("plate_theban" to "Theban (Honorius of Thebes)", "plate_celestial" to "Celestial writing", "plate_malachim_passage" to "Malachim, and the Passage of the Rivers").forEach { (f, l) ->
            Text(l, color = Gold, fontSize = 13.sp)
            Box(Modifier.fillMaxWidth().background(Color(0xFFFDFAF2), RoundedCornerShape(8.dp)).padding(4.dp)) { CardImage("scripts/$f.webp", false, if (f.contains("malachim")) 420.dp else 150.dp, 1) } }
        Text("Agrippa, Three Books III.29–30, tr. Eric Purdue (2021), pdf pp. 579–582; your copy, private use. Letters were cut from the plates and checked against them; Malachim has two forms of Samech (the first is used).", fontSize = 12.sp, color = Dim3)
    }
}

/** One letter of Dee's table (assets/enochian/alphabet.json, from Sloane MS 3188 fol. 64v). */
private data class EnoGlyph(val name: String, val latin: String, val sound: String, val later: String, val file: String)

/** Enochian: the 21 letters as Dee drew them, and a name written in them (right to left, as Dee's books are written). */
@Composable
private fun EnochianTab(input: String, onInput: (String) -> Unit, core: CoreDb) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val data = remember { runCatching { org.json.JSONObject(ctx.assets.open("enochian/alphabet.json").bufferedReader().readText()) }.getOrNull() }
    val glyphs = remember(data) { data?.getJSONArray("letters")?.let { a -> (0 until a.length()).map { a.getJSONObject(it).let { o ->
        EnoGlyph(o.getString("name"), o.getString("latin"), o.optString("sound"), o.optString("later"), o.getString("file")) } } }.orEmpty() }
    val leitch = remember { runCatching { core.minedCorrespondences("ARCHIVE-BOOK-ENO-0027", "Enochian letter ") + core.minedCorrespondences("ARCHIVE-BOOK-ENO-0002", "Enochian letter ") }.getOrDefault(emptyList()).groupBy { it[0].removePrefix("Enochian letter ") } }
    val rules = remember { runCatching { core.minedCorrespondences("ARCHIVE-BOOK-ENO-0027", "Angelical pronunciation") }.getOrDefault(emptyList()) }
    fun fileFor(name: String) = glyphs.firstOrNull { it.name.equals(name, true) || (name == "Orth" && it.name == "Or") }?.file
    Column {
        run { val eng = remember { net.magnum.core.AstroEngine() }; val now = remember { java.time.ZonedDateTime.now(net.magnum.core.Settings.current.zone) }
            val day = remember { runCatching { eng.currentHour(now).let { h -> eng.dayRuler(if (h.isDay || h.start.toLocalTime().hour >= 12) h.start.toLocalDate() else h.start.toLocalDate().minusDays(1)) } }.getOrDefault("Sun") }
            net.magnum.ui.HeptarchiaCard(day) }
        Section("Name in Enochian letters") {
            OutlinedTextField(input, onInput, Modifier.fillMaxWidth(), label = { Text("Latin letters") }, singleLine = true)
            val seq = Lang.enochianNames(input)
            Text(seq.joinToString("  ") { "${it.first}: ${it.second}" }, fontSize = 14.sp)
            if (seq.isNotEmpty() && glyphs.isNotEmpty()) {
                val latin = seq.map { p -> glyphs.firstOrNull { it.name.equals(p.second, true) || (p.second == "Orth" && it.name == "Or") }?.latin ?: "" }.joinToString("").reversed()
                Text(latin, Modifier.fillMaxWidth().background(Color(0xFFFDFAF2), RoundedCornerShape(8.dp)).padding(horizontal = 12.dp, vertical = 4.dp),
                    color = Color(0xFF1A1410), fontSize = 50.sp, fontFamily = net.magnum.ui.ScriptFonts.enochian, textAlign = androidx.compose.ui.text.style.TextAlign.End)
                Text("Vector letters traced from Dee's table (right to left); the letters as cut from the manuscript follow.", fontSize = 12.sp, color = Dim3) }
            if (seq.isNotEmpty() && glyphs.isNotEmpty()) LazyRow(Modifier.fillMaxWidth().background(Color(0xFFFDFAF2), RoundedCornerShape(8.dp)).padding(8.dp), reverseLayout = true) {
                items(seq.size) { i -> fileFor(seq[i].second)?.let { CardImage(it, false, 48.dp, 1, zoomable = false) } ?: Text("?", fontSize = 28.sp, color = Color.Black) } }
            Text("Written right to left, as in Dee's books. Letters with no equivalent in Dee's table show as ?.", fontSize = 12.sp, color = Dim3)
        }
        Section("The 21 letters, as Dee drew them") {
            if (glyphs.isEmpty()) Lang.ENOCHIAN.forEach { KV(it.name, it.english) }
            glyphs.forEach { g -> Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(64.dp).background(Color(0xFFFDFAF2), RoundedCornerShape(6.dp)).padding(4.dp), contentAlignment = Alignment.Center) { CardImage(g.file, false, 52.dp, 1, zoomable = false) }
                Column(Modifier.padding(start = 10.dp)) {
                    Text("${g.name}  ·  ${g.latin}" + if (g.later.isNotBlank()) "   (later usage: ${g.later})" else "", fontSize = 15.sp)
                    (leitch[g.name] ?: leitch["Orth"]?.takeIf { g.name == "Or" }).orEmpty().firstOrNull { it[1] == "letter-name pronunciation (Leitch)" }?.let { Text("Say: ${it[2]}  (Leitch)", fontSize = 13.sp, color = Gold) }
                    if (g.sound.isNotBlank()) Text("Dee: \"${g.sound}\"", fontSize = 12.sp, color = Dim3)
                    (leitch[g.name] ?: leitch[if (g.name == "Or") "Orth" else g.name]).orEmpty().filter { it[1] == "English value (Leitch)" || it[1].startsWith("variant") || it[1].startsWith("differs") || it[1].startsWith("letter-shape") }
                        .forEach { r -> Text("Leitch · ${r[1].removeSuffix(" (Leitch)")}: ${r[2]}", fontSize = 12.sp, color = Dim3) }
                } } }
            Text(data?.optString("source").orEmpty(), Modifier.padding(top = 6.dp), fontSize = 12.sp, color = Dim3)
        }
        if (rules.isNotEmpty()) Section("Pronouncing Angelical (Leitch)") {
            rules.forEach { r -> KV(r[1], r[2]) }
            Text("Leitch, The Angelical Language I (your copy), pages as noted in the record; paraphrased. His letter-name pronunciations are in Vol. II, not yet mined.", fontSize = 12.sp, color = Dim3)
        }
    }
}

/** Dee's Great Table as reformed 1587, letter by letter from Skinner D17 (cells read from the page image), with the four watchtowers,
 *  the Tablet of Union (D18), directions and colours (D19-D21) and the kings and seniors (D22). Tap a letter for its place. */
@Composable
private fun GreatTable(core: CoreDb) {
    val cells = remember { core.skinnerTable("D17") }
    val side = remember { (core.skinnerTable("D18") + core.skinnerTable("D19") + core.skinnerTable("D20") + core.skinnerTable("D21") + core.skinnerTable("D22")) }
    var pick by rememberSaveable { mutableStateOf(-1) }
    if (cells.size != 624) return
    // Golden Dawn watchtower colours (Skinner D21): East yellow, West green, North black, South red - shown as light tints behind the letters
    val tint = mapOf("East" to Color(0x33E8C547), "West" to Color(0x332E9E5B), "North" to Color(0x33444444), "South" to Color(0x33C8403A))
    fun quarter(i: Int) = when { i / 24 < 13 && i % 24 < 12 -> "East"; i / 24 < 13 -> "West"; i % 24 < 12 -> "North"; else -> "South" }
    Section("The Great Table (Dee, reformed 1587)") {
        Text("Four watchtowers of 12 × 13 letters. Upper left East (Air), upper right West (Water), lower left North (Earth), lower right South (Fire), after Skinner D19. Tap a letter.", fontSize = 12.sp, color = Dim3)
        Column(Modifier.horizontalScroll(androidx.compose.foundation.rememberScrollState()).padding(vertical = 6.dp)) {
            for (r in 0 until 26) {
                if (r == 13) Spacer(Modifier.height(4.dp))
                Row {
                    for (c in 0 until 24) {
                        if (c == 12) Spacer(Modifier.width(4.dp))
                        val i = r * 24 + c
                        Box(Modifier.size(15.dp).background(if (i == pick) Color(0x99D4AF37) else tint.getValue(quarter(i))).clickable { pick = i }, contentAlignment = Alignment.Center) {
                            Text(cells[i][3], fontSize = if (cells[i][3].length > 1) 7.sp else 11.sp, fontFamily = BookFont)
                        }
                    }
                }
            }
        }
        if (pick >= 0) { val c = cells[pick]; val q = quarter(pick)
            Text("Cell ${c[0]} · letter ${c[3]} · $q watchtower, row ${pick / 24 % 13 + 1}, column ${pick % 12 + 1} · Skinner p. ${c[5]} (${c[6]})", fontSize = 12.sp) }
        if (side.isNotEmpty()) {
            Text("Tablet of Union, directions, colours, kings and seniors", Modifier.padding(top = 8.dp), fontSize = 13.sp)
            side.groupBy { it[1] }.forEach { (ent, rows) ->
                Text(ent, Modifier.padding(top = 6.dp), fontSize = 13.sp, color = Gold)
                rows.forEach { KV(it[2].substringAfter(' '), it[3]) }
            }
            Text("Skinner, Complete Magician's Tables D17-D22 (pdf 68-69). D18-D22 read from the page image; D17 letters from cell images.", fontSize = 12.sp, color = Dim3)
        }
    }
}

/** Dee's Sigillum Dei Aemeth: a drawing (ENO-0015, the "Enochian Tablets" PDF in your library; source unstated, private use) and Skinner's D16 tables. */
@Composable
private fun Sigillum(core: CoreDb) {
    val rows = remember { core.skinnerTable("D16") }
    Section("Sigillum Dei Aemeth") {
        AssetFigure("enochian/sigillum.webp", "Drawing from the Enochian Tablets PDF in your library (source not stated; private use). Pinch to zoom.")
        if (rows.isNotEmpty()) {
            Text("Skinner D16: what each ring holds, row by row (^ raised, _ lowered numbers, as printed). Read clockwise from the top; the name round the central cross is Levanael.", Modifier.padding(top = 6.dp), fontSize = 12.sp, color = Dim3)
            rows.groupBy { it[0] }.forEach { (r, cells) ->
                Text("Row $r", Modifier.padding(top = 6.dp), fontSize = 13.sp, color = Gold)
                cells.forEach { KV(it[2].removePrefix("D16 "), it[3]) }
            }
            Text("Skinner, Complete Magician's Tables, book p. ${rows.first()[5]}; read from the page image.", fontSize = 12.sp, color = Dim3)
        }
    }
}

/** Leitch's Angelical lexicon sample (Vol. 2): search by Angelical word or English meaning. Pronunciations marked * carry Dee's own sound note. */
@Composable
private fun AngelicalLexicon(core: CoreDb) {
    val words = remember { runCatching { core.minedCorrespondences("ARCHIVE-BOOK-ENO-0002", "Angelical word ") }.getOrDefault(emptyList()).groupBy { it[0].removePrefix("Angelical word ") } }
    val parts = remember { core.skinnerTable("D5").associate { it[0] to it[3] } }
    val aethyrOf = remember { core.skinnerTable("D6").groupBy { it[3].substringAfter(' ').uppercase() }.mapValues { (_, v) -> v.map { it[0] } } }
    var q by rememberSaveable { mutableStateOf("") }
    if (words.isEmpty()) return
    Section("Angelical words (Leitch, Lexicon)") {
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), label = { Text("Angelical word or English meaning") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } })
        val hits = if (q.length < 2) emptyList() else words.entries.filter { (w, rows) -> w.contains(q, true) || rows.any { it[1].startsWith("meaning") && it[2].contains(q, true) } }.take(25)
        hits.forEach { (w, rows) ->
            Text(w, Modifier.padding(top = 8.dp), fontSize = 16.sp, color = Gold)
            rows.forEach { r -> KV(r[1].removeSuffix(" (Leitch)"), r[2]) }
            aethyrOf[w.uppercase()]?.let { rs -> KV("Parts in Skinner D5", rs.mapNotNull { parts[it] }.joinToString(", ")) }
            Text(rows.map { it[3] }.distinct().joinToString("; "), fontSize = 12.sp, color = Dim3)
        }
        Text("${words.size} words from Leitch's Lexicon (your copy), a sample, not the whole dictionary. * = Dee left a sound note; otherwise the pronunciation is Leitch's reconstruction. Where Leitch and Skinner spell a Part of the Earth differently, both printings were checked on the page images.", Modifier.padding(top = 6.dp), fontSize = 12.sp, color = Dim3)
    }
}

/** Temurah, notariqon, letter-by-letter sums, your own schemes, and speaking a word with an installed voice. */
@Composable
private fun QabalisticTools() {
    val ctx = LocalContext.current
    var w by rememberSaveable { mutableStateOf("אתה גבור לעולם אדני") }
    val heb = if (Lang.hebLetters(w).isNotEmpty()) w.filter { Lang.hebLetters(it.toString()).isNotEmpty() || it == ' ' } else Lang.latinToHebrew(w)
    Column(Modifier.padding(horizontal = 12.dp)) {
        Section("Hebrew word or phrase") {
            OutlinedTextField(w, { w = it }, Modifier.fillMaxWidth(), label = { Text("Hebrew, or Latin letters to transliterate") })
            Text(heb, fontSize = 26.sp, color = Gold); net.magnum.ui.SpeakButton(heb, "he", "Speak (Hebrew voice)")
            Lang.Method.values().forEach { m -> KV(m.label, LangTools.formula(heb, m)) } }
        Section("Notariqon") { val a = LangTools.notariqon(heb); val z = LangTools.notariqon(heb, last = true)
            KV("Initials", "$a  (${Lang.gematria(a)})"); KV("Final letters", "$z  (${Lang.gematria(z)})")
            Text("Read the initials of a phrase as one word, as AGLA (אגלא) is made from Atah Gibor Le-olam Adonai.", fontSize = 12.sp, color = Dim) }
        Section("Temurah (letter exchange)") { LangTools.Temurah.values().forEach { t -> val r = LangTools.temurah(heb, t); KV(t.label, "$r  (${Lang.gematria(r)})") }
            Text("AtBash pairs first with last (א↔ת); AlBam lays the first eleven letters over the last eleven (א↔ל); AvGad moves each letter to the next. The classic AtBash example: Sheshach (ששך) for Babel (בבל), Jeremiah 25:26.", fontSize = 12.sp, color = Dim) }
        val core = remember { CoreDb.get(ctx) }; val heWords = remember { runCatching { core.words("he") }.getOrDefault(emptyList()) }
        var root by rememberSaveable { mutableStateOf("שמר") }
        Section("Roots in your library") { OutlinedTextField(root, { root = it }, Modifier.fillMaxWidth(), label = { Text("Root letters (usually three)") }, singleLine = true)
            val hits = remember(root) { heWords.filter { LangTools.hasRoot(it.first, root) }.take(40) }
            Text("${hits.size} words from the ${heWords.size} indexed Hebrew words contain these letters in order.", fontSize = 12.sp, color = Dim)
            hits.forEach { (wd, refs, n) -> Text("$wd  ·  ${Lang.gematria(wd)}  ·  ×$n  $refs", fontSize = 13.sp, maxLines = 1) }
            Text("Letters in order is a search aid; whether a word truly comes from the root is for a lexicon to say.", fontSize = 12.sp, color = Dim) }
        var pv by rememberSaveable { mutableStateOf("שָׁלוֹם") }
        Section("Vowel points") { OutlinedTextField(pv, { pv = it }, Modifier.fillMaxWidth(), label = { Text("Pointed Hebrew (paste or type)") }, singleLine = true)
            KV("Without points", LangTools.stripPoints(pv)); LangTools.points(pv).forEach { (m, nm) -> Text("◌$m  ${nm.lowercase().replace("hebrew point ", "").replace("hebrew accent ", "accent ")}", fontSize = 13.sp) }
            Text("Points never change the count: gematria uses the letters alone.", fontSize = 12.sp, color = Dim) }
        var c1 by remember { mutableStateOf("אחד") }; var c2 by remember { mutableStateOf("אהבה") }
        Section("Compare two words") { Row { OutlinedTextField(c1, { c1 = it }, Modifier.weight(1f), singleLine = true); Spacer(Modifier.width(6.dp)); OutlinedTextField(c2, { c2 = it }, Modifier.weight(1f), singleLine = true) }
            val cmp = LangTools.compare(c1, c2); Lang.Method.values().forEach { m -> KV(m.label, "${cmp.a[m]}  ·  ${cmp.b[m]}" + if (m in cmp.equalBy) "  =" else "") }
            KV("Letters in common", cmp.sharedLetters.ifBlank { "none" }) }
        var g by rememberSaveable { mutableStateOf("ΑΒΡΑΣΑΞ") }
        Section("Greek isopsephy, letter by letter") { OutlinedTextField(g, { g = it }, Modifier.fillMaxWidth(), singleLine = true)
            Text(LangTools.greekFormula(g), fontSize = 13.sp); net.magnum.ui.SpeakButton(g, "el", "Speak (Greek voice)") }
        val store = remember { LangTools.Schemes(ctx) }; var tick by remember { mutableIntStateOf(0) }
        var name by rememberSaveable { mutableStateOf("") }; var table by rememberSaveable { mutableStateOf("") }; var test by rememberSaveable { mutableStateOf("") }
        Section("Your own schemes") {
            val all = remember(tick) { store.all() }
            OutlinedTextField(test, { test = it }, Modifier.fillMaxWidth(), label = { Text("A word to count") }, singleLine = true)
            all.forEach { sc -> Row(verticalAlignment = Alignment.CenterVertically) { Column(Modifier.weight(1f)) { Text(sc.name, color = Gold, fontSize = 13.sp); Text(sc.formula(test).ifBlank { "—" }, fontSize = 12.sp) }
                TextButton({ store.remove(sc.name); tick++ }) { Text("Delete") } } }
            OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("New scheme name") }, singleLine = true)
            OutlinedTextField(table, { table = it }, Modifier.fillMaxWidth(), label = { Text("Values, e.g. A=1 B=2 C=3 …") }, minLines = 2)
            TextButton({ val sc = LangTools.parseScheme(name, table); if (sc.name.isNotBlank() && sc.values.isNotEmpty()) { store.save(sc); name = ""; table = ""; tick++ } }) { Text("Save scheme") }
            Text("Equal numbers are links to contemplate, not proof that words mean the same.", fontSize = 12.sp, color = Dim) }
    }
}

@Composable
private fun PracticeTab() {
    var s by remember { mutableStateOf(net.magnum.ui.LetterPractice.SCRIPTS.first()) }
    Column(Modifier.padding(horizontal = 12.dp)) {
        Row(Modifier.horizontalScroll(rememberScrollState())) { net.magnum.ui.LetterPractice.SCRIPTS.forEach { x -> FilterChip(s == x, { s = x }, { Text(x.label) }, Modifier.padding(2.dp)) } }
        Text("Trace the letter over its faint form with your finger, then Check. Weakest first puts untraced and low-scoring letters at the front. Letter drills with spaced repetition are in Study.", fontSize = 12.sp, color = Dim)
        net.magnum.ui.LetterTracer(s, Gold)
    }
}
