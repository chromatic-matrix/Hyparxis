package net.magnum.arcana

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.SquareCheck
import net.magnum.core.Arabic
import net.magnum.core.Coptic
import net.magnum.core.Latin
import net.magnum.core.Lang
import net.magnum.ui.Dim
import net.magnum.ui.Gold
import net.magnum.ui.Ink
import net.magnum.ui.KV
import net.magnum.ui.Section
import net.magnum.ui.loadHeptameron

private val CopticFont = FontFamily(Font(R.font.noto_coptic))

/** Which languages to learn, and in what order, for Western ceremonial work. Guidance to adjust, not a ranking of the languages themselves. */
@Composable
fun LanguagePathCard(onPick: (String) -> Unit) {
    Section("Where to begin") {
        Text("An order of study for ceremonial work. Reading and recognising come before reciting; none of this needs fluency.", fontSize = 12.sp, color = Dim, lineHeight = 17.sp)
        listOf(
            Triple("1", "Hebrew" to "Hebrew", "The letters, their numbers and the divine names: the Tree of Life, the pentagram and hexagram rites and every Qabalistic table rest on them."),
            Triple("1", "Enochian" to "Enochian", "Dee and Kelley's letters, Calls and tablets, as recorded. Learn the letters and the Calls' pronunciation traditions; there is no grammar to become fluent in."),
            Triple("2", "Latin" to "Latin", "The language of the Heptameron, Agrippa, the Lemegeton's sources and most prayers and mottoes. A small vocabulary reads a great many conjurations."),
            Triple("2", "Greek" to "Greek", "The Greek Magical Papyri, the Orphic Hymns, the names of power and isopsephy."),
            Triple("2", "Arabic" to "Arabic", "The Picatrix (Ghāyat al-Ḥakīm), the lunar mansions and the science of letters: script, the abjad numbers and the star vocabulary."),
            Triple("3", "Coptic" to "Coptic", "Egyptian written in Greek letters: the Gnostic books and much of the papyri's Egyptian."),
            Triple("3", "Egyptian" to "Egyptian", "The one-consonant signs, for reading names; vowels are not written and are unknown."),
            Triple("4", "Scripts" to "The cipher scripts", "Celestial, Malachim, Passing the River, Theban, runes: for recognising and engraving. Writing in them is letter substitution, not translation.")
        ).forEach { (tier, tab, why) ->
            Row(Modifier.fillMaxWidth().clickable { onPick(tab.first) }.heightIn(min = 48.dp).padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(26.dp).background(Color(0xFF221F42), RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) { Text(tier, fontSize = 12.sp, color = Gold) }
                Column(Modifier.padding(start = 10.dp)) { Text(tab.second, fontSize = 15.sp, color = Ink); Text(why, fontSize = 12.sp, color = Dim, lineHeight = 16.sp) }
            }
        }
    }
    val day = net.magnum.ui.LocalCosmos.current.day
    Section("$day, today's planet, in four tongues") { net.magnum.ui.PlanetInTongues(day) }
    Section("Not yet here") {
        Text("Still to add here: Aramaic and Syriac, Sanskrit. Languages that cannot be read (undeciphered scripts) are not taught as if they could be.", fontSize = 12.sp, color = Dim)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ArabicTab() {
    var text by rememberSaveable { mutableStateOf("الله") }
    var western by rememberSaveable { mutableStateOf(false) }
    var ta400 by remember { mutableStateOf(false) }
    var hamza by rememberSaveable { mutableStateOf(true) }
    var group by rememberSaveable { mutableStateOf("Planets") }
    var open by remember { mutableStateOf<Char?>(null) }
    val rules = Arabic.Rules(western, ta400, hamza)
    val ctx = LocalContext.current
    val buni = remember { net.magnum.ui.loadBuniMansions(ctx).associateBy { it.letter } }       // what al-Buni's books say of each letter
    val counted = remember(text, rules) { Arabic.count(text, rules) }
    Section("Abjad: the number of a word") {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth(), label = { Text("كلمة · word or name in Arabic letters") }, textStyle = LocalTextStyle.current.copy(fontSize = 24.sp, textDirection = TextDirection.Rtl), trailingIcon = { net.magnum.ui.ClearButton(text) { text = "" } })
        }
        Text("= ${counted.sumOf { it.value }}", fontSize = 26.sp, color = Gold, modifier = Modifier.semantics { contentDescription = "Abjad value ${counted.sumOf { it.value }}" })
        FlowRow { counted.forEach { c -> Column(Modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(c.written.toString(), fontSize = 22.sp); Text(c.value.toString(), fontSize = 12.sp, color = if (c.asLetter == null) net.magnum.ui.Warn else Dim) } } }
        counted.filter { it.note.isNotBlank() }.map { "${it.written}: ${it.note}" }.distinct().forEach { Text(it, fontSize = 12.sp, color = Dim) }
        Arabic.article(text.trim().substringBefore(' '))?.let { Text(it, fontSize = 12.sp, color = Ink) }
        val total = counted.sumOf { it.value }
        if (total > 0) { val pl = Arabic.planetOfName(total)
            Text("Rule of the Name: $pl (value reduced by sevens) · recite it $total times · the daily count for $pl is ${Arabic.DAILY_COUNT[pl]}", fontSize = 12.sp, color = Gold)
            var other by rememberSaveable { mutableStateOf("") }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) { OutlinedTextField(other, { other = it }, Modifier.fillMaxWidth(), label = { Text("A second name, to compare two people") }, singleLine = true) }
            val o = Arabic.abjad(other, rules); if (o > 0) { val (cp, verdict) = Arabic.compatibility(total, o); Text("$total + $o = ${total + o} → $cp: $verdict", fontSize = 12.sp) }
            Text("From The Radiant Jewels (al-Marzūqī, your copy): the book says only to reduce \"according to the number\"; a remainder of 0 is read as 7, Saturn.", fontSize = 12.sp, color = Dim) }
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            FilterChip(!western, { western = false }, { Text("Eastern values") }, Modifier.padding(2.dp)); FilterChip(western, { western = true }, { Text("Western (Maghribi)") }, Modifier.padding(2.dp))
            FilterChip(ta400, { ta400 = !ta400 }, { Text("ة as 400") }, Modifier.padding(2.dp)); FilterChip(hamza, { hamza = !hamza }, { Text("ء counts 1") }, Modifier.padding(2.dp))
        }
        Text("Vowel marks carry no number. The two orders differ in six letters (س ص ش ض ظ غ); books from the Maghrib, and some of al-Būnī's tables, use the western one. Check which your source uses.", fontSize = 12.sp, color = Dim, lineHeight = 15.sp)
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            FlowRow(Modifier.fillMaxWidth()) { Arabic.LETTERS.forEach { l ->
                Box(Modifier.padding(2.dp).size(48.dp).background(Color(0xFF221F42), RoundedCornerShape(8.dp)).clickable { text += l.glyph }.semantics { contentDescription = "Type ${l.name}" }, contentAlignment = Alignment.Center) { Text(l.glyph.toString(), fontSize = 22.sp) } }
                Box(Modifier.padding(2.dp).size(48.dp).background(Color(0xFF3A1F2A), RoundedCornerShape(8.dp)).clickable { text = text.dropLast(1) }.semantics { contentDescription = "Delete last letter" }, contentAlignment = Alignment.Center) { Text("⌫", fontSize = 18.sp) } }
        }
    }
    net.magnum.ui.DanielNameReckoning(net.magnum.ui.Gold)
    net.magnum.ui.BuniSquaresSection(net.magnum.ui.Gold)
    SquareCheckSection()
    Section("The twenty-eight letters") {
        Text("In abjad order. Arabic is written right to left and the letters join, changing shape at the start, middle and end of a word. Touch a letter.", fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
        Arabic.LETTERS.forEach { l ->
            Column(Modifier.fillMaxWidth().clickable { open = if (open == l.glyph) null else l.glyph }.heightIn(min = 48.dp).padding(vertical = 3.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(l.glyph.toString(), fontSize = 26.sp, modifier = Modifier.width(44.dp)); Text("${l.name}  ·  ${l.translit}", Modifier.weight(1f), fontSize = 14.sp)
                    Text(if (l.east == l.west) "${l.east}" else "${l.east} · west ${l.west}", fontSize = 13.sp, color = Gold) }
                if (open == l.glyph) {
                    Text(l.sound, fontSize = 13.sp, color = Ink)
                    val t = "ـ"; Text("alone ${l.glyph}   start ${l.glyph}$t   middle $t${l.glyph}$t   end $t${l.glyph}", fontSize = 20.sp)
                    Text(if (l.sun) "Sun letter: after al- the l is silent and this letter is doubled." else "Moon letter: after al- the l is sounded.", fontSize = 12.sp, color = Dim)
                    buni[l.glyph.toString()]?.let { b ->
                        Text("al-Būnī: element ${b.letterElement.ifBlank { "not given" }}, angel of the element ${b.letterAngel.ifBlank { "not given" }}" + (if (b.letterQualities.isNotBlank()) " (${b.letterQualities})" else ""), fontSize = 12.sp, color = Gold)
                        Text("Mansion ${b.n}: ${b.name}. Uṣūl ʿIlm al-Ḥurūf pdf ${b.letterPage}; Shams al-Maʿārif pdf ${b.page}.", fontSize = 12.sp, color = Dim) }
                }
            }
        }
    }
    Section("Words of the star and letter books") {
        Row(Modifier.horizontalScroll(rememberScrollState())) { listOf("Planets", "Elements", "Days", "Terms", "Mansions").forEach { g -> FilterChip(group == g, { group = g }, { Text(g) }, Modifier.padding(2.dp)) } }
        Arabic.WORDS.filter { it.group == group }.forEach { w ->
            Row(Modifier.fillMaxWidth().clickable { text = w.arabic }.heightIn(min = 48.dp).padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(w.translit, fontSize = 14.sp); Text(w.meaning, fontSize = 12.sp, color = Dim) }
                Column(horizontalAlignment = Alignment.End) { Text(w.arabic, fontSize = 22.sp); Text(Arabic.abjad(w.arabic, rules).toString(), fontSize = 12.sp, color = Gold) } } }
        Text("Standard Arabic spellings; the numbers are counted from the spelling shown, by the rules chosen above. Touch a word to send it to the counter. Each letter above carries its element, its element's angel and its mansion as al-Būnī's books give them.", fontSize = 12.sp, color = Dim, lineHeight = 15.sp)
    }
}

/** Type a square from a book (rows on lines, "?" for an unreadable cell) and, optionally, the name it is built on: every line's sum is shown
 *  and the lines that miss are named. Al-Buni's name squares should give the name's abjad value in every line. */
@Composable
fun SquareCheckSection() {
    var grid by rememberSaveable { mutableStateOf("") }; var name by rememberSaveable { mutableStateOf("") }
    Section("Check a square from a book") {
        OutlinedTextField(grid, { grid = it }, Modifier.fillMaxWidth(), label = { Text("The square, a row per line (use ? for an unreadable cell)") }, minLines = 3)
        OutlinedTextField(name, { name = it }, Modifier.fillMaxWidth(), label = { Text("The name it is built on (Arabic, optional)") }, singleLine = true)
        val target = if (name.isBlank()) null else Arabic.abjad(name).toLong().takeIf { it > 0 }
        val res = remember(grid, target) { if (grid.isBlank()) null else runCatching { SquareCheck.check(SquareCheck.parse(grid), target) } }
        target?.let { Text("Abjad of the name: $it", fontSize = 12.sp, color = Gold) }
        res?.getOrNull()?.let { r ->
            Text(if (r.magic && (target == null || r.constant == target)) "Every line sums to ${r.lines.first().sum}: the square is whole." else "Expected ${r.constant} in every line.", fontSize = 13.sp, color = Gold)
            r.lines.forEach { l -> Text("${l.label}: ${l.sum}${if (l in r.odd) "  ← off by ${l.sum - (r.constant ?: 0)}" else ""}", fontSize = 12.sp) }
            if (r.repeats.isNotEmpty()) Text("Numbers that appear twice: ${r.repeats.joinToString(", ")} (a square of distinct numbers should have none).", fontSize = 12.sp, color = Dim)
            Text("Where one row and one column are both off by the same amount, the cell where they cross is the likely misprint.", fontSize = 12.sp, color = Dim)
        }
        res?.exceptionOrNull()?.let { Text("Not a square yet: ${it.message}", fontSize = 12.sp, color = Dim) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LatinTab() {
    val ctx = LocalContext.current
    var word by rememberSaveable { mutableStateOf("Iohannes") }
    var number by rememberSaveable { mutableStateOf("MDLIX") }
    val days = remember { loadHeptameron(ctx).second.filter { it.latin.isNotBlank() } }
    var day by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf<String?>(null) }
    val counted = remember(word) { Latin.agrippa(word) }
    Section("Reading the conjurations") {
        if (days.isEmpty()) Text("The Heptameron's Latin is not in this build.", fontSize = 13.sp) else {
            Text("The Heptameron's conjuration of each day in the Latin of the 1559 edition. Touch a word for its meaning.", fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
            Row(Modifier.horizontalScroll(rememberScrollState())) { days.forEachIndexed { i, d -> FilterChip(day == i, { day = i; picked = null }, { Text(d.day.ifBlank { d.planet }) }, Modifier.padding(2.dp)) } }
            val d = days[day.coerceIn(0, days.lastIndex)]; val ws = remember(d) { Latin.words(d.latin) }
            val known = remember(ws) { ws.count { Latin.gloss(it) != null } }
            FlowRow { ws.forEach { w -> val g = Latin.gloss(w)
                Text("$w ", Modifier.clickable { picked = w }.padding(vertical = 3.dp), fontSize = 16.sp, color = if (picked == w) Gold else if (g != null) Ink else Dim) } }
            picked?.let { w -> val g = Latin.gloss(w); Text(if (g != null) "$w: ${g.meaning}" else "$w: a name, or a word not in the glossary yet", Modifier.padding(top = 4.dp), fontSize = 14.sp, color = Gold) }
            Text("$known of ${ws.size} words here are in the glossary; the rest are mostly names of God and of angels.", fontSize = 12.sp, color = Dim)
            val freq = remember(days) { Latin.frequency(days.joinToString(" ") { it.latin }, 40) }
            Text("Commonest words across the seven conjurations", Modifier.padding(top = 8.dp), fontSize = 12.sp, color = Gold)
            FlowRow { freq.forEach { (w, n, g) -> Text("$w ×$n" + (g?.let { " (${it.meaning.substringBefore(';').substringBefore(',')})" } ?: "") + "   ", fontSize = 12.sp, color = if (g != null) Ink else Dim) } }
        }
    }
    Section("How it is said") {
        Text("Two ways you will hear. The Classical is a scholarly restoration of the sound of Cicero's day; the Ecclesiastical is the Italian church use in which the grimoires were read aloud.", fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
        Latin.SOUNDS.forEach { s -> Column(Modifier.padding(vertical = 3.dp)) { Text(s.written, fontSize = 15.sp, color = Gold); Text("Classical: ${s.classical}", fontSize = 13.sp); Text("Church: ${s.church}", fontSize = 13.sp) } }
    }
    Section("The numbers of the Latin letters (Agrippa)") {
        OutlinedTextField(word, { word = it }, Modifier.fillMaxWidth(), label = { Text("Name in Latin letters") }, singleLine = true)
        val sum = counted.sumOf { it.value }
        Text("= $sum", fontSize = 26.sp, color = Gold, modifier = Modifier.semantics { contentDescription = "Agrippa value $sum" })
        FlowRow { counted.forEach { c -> Column(Modifier.padding(4.dp), horizontalAlignment = Alignment.CenterHorizontally) { Text(c.written, fontSize = 18.sp); Text(c.value.toString(), fontSize = 12.sp, color = Dim) } } }
        counted.filter { it.note.isNotBlank() }.map { "${it.written}: ${it.note}" }.distinct().forEach { Text(it, fontSize = 12.sp, color = Dim) }
        if (sum > 0) KV("Remainder by nine", "${((sum - 1) % 9) + 1}: ${Latin.rulingPlanet(sum)}")
        FlowRow { Latin.AGRIPPA.forEach { (l, v) -> Text("$l $v    ", fontSize = 12.sp, color = Dim) } }
        Text("Three Books of Occult Philosophy II.20 (your copy, pdf p. 326). His remainder rule names a ruling planet from a name; it is his arithmancy, shown as he gives it.", fontSize = 12.sp, color = Dim, lineHeight = 15.sp)
    }
    Section("Roman numerals") {
        OutlinedTextField(number, { number = it }, Modifier.fillMaxWidth(), label = { Text("Roman numeral or a number 1-3999") }, singleLine = true)
        val n = number.trim().toIntOrNull()
        Text(when { n != null -> Latin.toRoman(n) ?: "Outside 1-3999"; else -> Latin.fromRoman(number)?.toString() ?: "Not a standard Roman numeral" }, fontSize = 22.sp, color = Gold)
    }
    Section("Glossary") {
        Latin.GLOSSARY.forEach { g -> Row(Modifier.padding(vertical = 2.dp)) { Text(g.forms.substringBefore(' '), Modifier.width(120.dp), fontSize = 14.sp, color = Ink); Text(g.meaning, fontSize = 13.sp, color = Dim) } }
    }
}

@Composable
fun CopticTab() {
    Section("The Coptic letters") {
        Text("Twenty-five letters taken from Greek, with the Greek numbers, and seven from Egyptian Demotic for sounds Greek lacked. Names differ between the Sahidic and Bohairic dialects.", fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
        Coptic.LETTERS.forEach { l ->
            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(l.glyph + " " + l.glyph.lowercase(), fontFamily = CopticFont, fontSize = 22.sp, modifier = Modifier.width(72.dp))
                Column(Modifier.weight(1f)) { Text(l.name, fontSize = 14.sp); Text("${l.sound} · from ${l.origin}", fontSize = 12.sp, color = Dim) }
                if (l.value > 0) Text(l.value.toString(), fontSize = 13.sp, color = Gold) } }
        val iao = "ⲒⲀⲰ"; KV("Example", "$iao = ${Coptic.value(iao)} (the same as Greek ΙΑΩ = ${Lang.isopsephy("ΙΑΩ")})")
    }
}
