package net.magnum.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import java.time.format.DateTimeFormatter

object GeniusState { val open = mutableStateOf(false); val alphabet = mutableStateOf(Genius.Alphabet.ENGLISH); fun reset() { open.value = false; alphabet.value = Genius.Alphabet.ENGLISH } }

/** From the birth chart: which planetary talismans suit it (Warnock's natal test), and the name of the genius (Agrippa III.26 as Warnock gives it). */
@Composable
fun GeniusScreen(accent: Color, onBack: () -> Unit) {
    var alpha by GeniusState.alphabet
    val eng = remember { AstroEngine() }
    val fit = remember { runCatching { Genius.natalTest(eng, Natal.BIRTH, Natal.ASC) }.getOrNull() }
    val pl = remember { runCatching { Genius.places(eng, Natal.BIRTH, Natal.ASC) }.getOrNull() }
    val F = remember { DateTimeFormatter.ofPattern("d MMM yyyy, HH:mm") }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Talismans for your chart", "Warnock's natal test and the name of the genius", accent, onBack) }
        item { Section("Which planetary talismans suit your chart", accent) {
            if (fit == null) { Text("Not computable.", color = Dim); return@Section }
            fit.forEach { f -> val pc = (PLANET_COLOR[f.planet] ?: accent).legibleOnPanel()
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp).semantics { contentDescription = "${f.planet} talisman: ${f.verdict}" }) {
                    Text("${GLYPH[f.planet] ?: ""} ${f.planet}", Modifier.width(110.dp), color = pc, fontSize = 15.sp)
                    Column { Text(f.verdict.replaceFirstChar { it.uppercase() }, color = when (f.verdict) { "strong" -> accent; "yellow flag" -> Color(0xFFFFC46B); else -> Ink }, fontSize = 14.sp)
                        Text(f.why, fontSize = 12.sp, color = Dim) } } }
            Text("Strong: the planet is in its domicile, exaltation or triplicity, so its talisman serves well. Yellow flag: detriment or fall, peregrine and combust or retrograde, or Saturn retrograde; Warnock advises caution and a divination first. Houses and aspects are not part of this test. The Celestial Way (2022), p. 46, in paraphrase.",
                fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
        } }
        item { Section("The name of the genius", accent) {
            if (pl == null) { Text("Not computable.", color = Dim); return@Section }
            Row(Modifier.horizontalScroll(rememberScrollState())) { Genius.Alphabet.entries.forEach { a -> FilterChip(alpha == a, { alpha = a }, { Text(a.label) }, Modifier.padding(2.dp)) } }
            val nm = Genius.name(pl.list, alpha)
            Text(nm, Modifier.padding(vertical = 8.dp).semantics { contentDescription = "Genius name: $nm" }, color = accent, fontSize = 34.sp, letterSpacing = 6.sp)
            Genius.PLACES.zip(pl.list).forEach { (n, l) -> KV(n, "${Natal.format(l)} → degree ${Genius.absoluteDegree(l)} → ${Genius.letter(l, alpha)}") }
            Text("Prenatal syzygy: ${pl.syzygy.kind}, ${pl.syzygy.at.format(F)}. Lot of Fortune by the ${if (pl.day) "day" else "night"} formula.", fontSize = 12.sp, color = Dim)
            Text((if (alpha.fromBook) "" else "This alphabet is a variant: the book prints only the English one. ") +
                "Each place's absolute degree (0° Aries = the first letter) picks a letter, in the order Sun, Moon, Ascendant, Fortune, syzygy; vowels may be added to say it. " +
                "Warnock's method after Agrippa, Occult Philosophy III.26; his worked example (Henry VIII) gives ALVGS, which this build's tests reproduce. The Celestial Way, pp. 66-68.",
                fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
        } }
        item { Section("Almuten figuris", accent) {
            val br = remember(pl) { Natal.birthRulers() }
            val sc = remember(pl, br) { pl?.let { p -> runCatching { Almuten.scores(p.list, Almuten.PLANETS.associateWith { eng.longitude(it, eng.time(Natal.BIRTH)) }, Natal.ASC, br?.first, br?.second) }.getOrNull() } }
            if (sc == null) { Text("Not computable.", color = Dim); return@Section }
            Text("${GLYPH[sc[0].planet] ?: ""} ${sc[0].planet}", Modifier.semantics { contentDescription = "Almuten figuris: ${sc[0].planet}" }, color = accent, fontSize = 22.sp)
            if (sc[1].total == sc[0].total) Text("Tied with ${sc[1].planet}.", fontSize = 12.sp, color = Dim)
            sc.forEach { r -> KV("${GLYPH[r.planet] ?: ""} ${r.planet}", "${r.total}  (places ${r.essential}" + (if (r.dayHour > 0) ", " + listOfNotNull("day 7".takeIf { r.planet == br?.first }, "hour 6".takeIf { r.planet == br?.second }).joinToString(", ") else "") + ", house ${r.houseNumber}: ${r.house})") }
            br?.let { (d, h, ph) -> KV("Day and hour of birth", "${GLYPH[d] ?: ""} $d day · ${GLYPH[h] ?: ""} $h hour (" + ph.start.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a")) + "–" + ph.end.format(java.time.format.DateTimeFormatter.ofPattern("h:mm a")) + ") at " + "%.4f, %.4f".format(Natal.lat, Natal.lon)) }
            Text("Scored at the five places above: sign 5, exaltation 4, each Dorothean triplicity 3, bound 2, face 1, detriment -5, fall -4; 7 for the ruler of the day of birth and 6 for the ruler of the hour, from the planetary hours at the birth place (sunrise to sunrise); plus whole-sign house points. " +
                (if (br == null) "Day and hour not added: enter the birth place in Settings, Your birth data. " else "") + "Bounds: Egyptian (the book names no system). Ibn Ezra's method after Zoller, The Celestial Way pp. 62-63, paraphrased.",
                fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 6.dp))
        } }
        item { SevenSpheresCard(accent) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
