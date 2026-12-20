package net.magnum.astra

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*

object ChartReadState { val open = mutableStateOf(false) }

/** " · applying" / " · separating" for a natal aspect, or "" if it cannot be told. Plain try, kept out of list lambdas (see the Tarot VerifyError, 0.21-0.22). */
private fun applyLabel(eng: AstroEngine, a: Natal.Aspect): String {
    var r: Boolean? = null
    try { r = Natal.applying(eng, a) } catch (e: Exception) { }
    return when (r) { true -> " · applying"; false -> " · separating"; else -> "" }
}

/** The natal chart read placement by placement from the mined delineation books (Riske first, then Haydn Paul for the Moon). */
@Composable
fun ChartReadScreen(accent: Color, onBack: () -> Unit) {
    val core = CoreDb.get(LocalContext.current)
    val eng = remember { AstroEngine() }
    val pts = remember { Natal.points(eng) }
    val books = listOf("ARCHIVE-BOOK-AST-0010" to "Riske", "ARCHIVE-BOOK-AST-0006" to "Haydn Paul")
    val rows = remember { books.associate { (id, n) -> n to runCatching { core.minedCorrespondences(id, "") }.getOrDefault(emptyList()).groupBy { it[0] } } }
    fun read(keys: List<String>) = books.flatMap { (_, n) -> keys.mapNotNull { k -> rows[n]?.get(k)?.let { n to it } } }.distinctBy { it.second.first()[0] + it.first }
    val aspects = remember { Natal.natalAspects(pts, 6.0).sortedBy { it.orb } }
    LazyColumn(Modifier.fillMaxSize().background(Base), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("My chart, read", "Whole-sign houses from ${Natal.format(Natal.ASC)} · book readings, paraphrased", accent, onBack = onBack) }
        item {
            val shem = remember { core.skinnerList("shem_ha_mephorash_72", "angel name") }
            val goe = remember { core.goetia().associate { it[0].toIntOrNull() to it[1] } }
            val oly = remember { core.olympic().associate { it[1] to it[0] } }
            Section("Angels and spirits of your chart", accent) {
                (listOf("Ascendant", "Midheaven") + Natal.BODIES).forEach { p -> val lon = pts[p] ?: return@forEach
                    val g = Shem.gd(lon); val a = Shem.fromAries(lon)
                    Text("$p · ${Natal.format(lon)}", Modifier.padding(top = 8.dp), fontSize = 14.sp, color = Gold)
                    KV("Shem angel (Golden Dawn, from 0° Leo)", "$g ${shem[g] ?: ""}")
                    KV("Shem angel (Skinner A24, from 0° Aries)", "$a ${shem[a] ?: ""}")
                    KV("Goetic spirit paired with angel $g", "${goe[g] ?: ""} (same number)")
                    oly[p]?.let { KV("Olympic spirit of $p", it) }
                }
                Text("Correspondence, not identity. Golden Dawn count is your chosen default; Skinner's is shown beside. Pairing of angel and spirit by number follows the Lemegeton tradition (Rudd).", fontSize = 12.sp, color = Dim)
            } }
        Natal.BODIES.forEach { p -> val lon = pts[p] ?: return@forEach; val s = NatalRead.sign(lon); val h = NatalRead.wholeSignHouse(lon, Natal.ASC)
            item { Section("$p in $s · ${NatalRead.ordinal(h)} house", accent) {
                Text(Natal.format(lon), fontSize = 12.sp, color = Gold)
                read(listOf("$p in $s", "$p in ${NatalRead.ordinal(h)} house")).forEach { (book, r) -> r.forEach { KV("${r.first()[0]} · $book", it[2]) } }
            } }
        }
        item { val lots = remember { runCatching { val pos = Natal.positions(eng); Lots.all(Natal.ASC, pos, Hellenistic.isDay(Natal.ASC, pos.getValue("Sun"))) }.getOrDefault(emptyList()) }
            Section("Lots (Brennan, Hellenistic Astrology ch. 16)", accent) {
                lots.forEach { l -> Text("Lot of ${l.name}${if (l.planet.isNotEmpty()) " · " + l.planet else ""}", Modifier.padding(top = 8.dp), fontSize = 14.sp, color = Gold)
                    KV("Position", "${Natal.format(l.lon)} · ${NatalRead.ordinal(NatalRead.wholeSignHouse(l.lon, Natal.ASC))} place · ruler ${Hellenistic.LORD[Hellenistic.sign(l.lon)]}")
                    KV("Signifies", l.signifies); KV("Reckoning", l.formula); Text(l.source, fontSize = 12.sp, color = Dim) }
                Text("The seven Hermetic lots follow Paulus; Valens's older Eros and Necessity are shown beside them, as Brennan does.", fontSize = 12.sp, color = Dim)
            } }
        item { val ov = remember { ChartOverview.of(pts.filterKeys { it in Natal.BODIES }, Natal.ASC) }
            Section("The whole chart", accent) {
                KV("Elements", ov.elements.entries.joinToString(" · ") { "${it.key} ${it.value.size}" }); KV("Modes", ov.modes.entries.joinToString(" · ") { "${it.key} ${it.value.size}" })
                ov.elements.filter { it.value.isEmpty() }.keys.takeIf { it.isNotEmpty() }?.let { KV("Missing element", it.joinToString(", ")) }
                KV("Above / below the horizon", "${ov.above.size} above (${ov.above.joinToString(", ")}) · ${ov.below.size} below")
                KV("East / west", "${ov.east.size} on the rising side · ${ov.west.size} on the setting side")
                ov.stelliums.forEach { (s, b) -> KV("Stellium in $s", b.joinToString(", ")) }
                if (ov.patterns.isEmpty()) Text("No grand trine, T-square, grand cross, yod or kite within orb.", fontSize = 12.sp, color = Dim)
                ov.patterns.forEach { p -> KV(p.name, p.note) }
                Text("Ten bodies, whole-sign places from the Ascendant; pattern orb 7°, yod 3°.", fontSize = 12.sp, color = Dim)
            } }
        item { val w = remember { ChartWeights.of(pts) }
            Section("Weighted balance (Keyes's table of weights)", accent) {
                KV("Elements", w.elements.entries.sortedByDescending { it.value }.joinToString(" · ") { "${it.key} ${it.value}" }); KV("Modes", w.modes.entries.sortedByDescending { it.value }.joinToString(" · ") { "${it.key} ${it.value}" })
                KV("Most and least", "${w.strongest} leads; ${w.weakest} is the one to nourish")
                Text("Sun, Moon and Ascendant count 4 each; Mercury, Venus, Mars 3; Jupiter, Saturn 2; the outer three 1 (28 in all). Keyes, Guide to Natural Health (2002), his own system.", fontSize = 12.sp, color = Dim)
            } }
        item { PastLifeSection(accent) }
        item { Section("The three rulers of your signs (Bailey)", accent) {
                listOf("Sun", "Ascendant", "Moon").forEach { k -> val lon = pts[k] ?: return@forEach; val sign = Hellenistic.sign(lon)
                    EsotericRulers.of(sign)?.let { r -> Text("$k in $sign", Modifier.padding(top = 6.dp), fontSize = 14.sp, color = Gold); Text(EsotericRulers.line(r), fontSize = 13.sp) } }
                Text("Alice Bailey, Esoteric Astrology (1951), Tabulation VI: the teaching of that school. She reads the Sun sign as the present personality, the rising sign as the soul's purpose, the Moon as the past. Where the Sun or Moon is named she says a hidden planet may be meant.", fontSize = 12.sp, color = Dim)
            } }
        item { val minor = remember { Natal.minorAspects(pts, 2.0) }
            Section("Minor aspects (orb 2°), applying or separating at birth", accent) {
                if (minor.isEmpty()) Text("None within 2°.", fontSize = 12.sp, color = Dim)
                minor.forEach { a -> KV("${a.a} ${a.name} ${a.b}", "orb %.1f°".format(a.orb) + applyLabel(eng, a)) }
                Text("Semi-sextile 30°, decile 36°, semi-square 45°, quintile 72°, tredecile 108°, sesquiquadrate 135°, bi-quintile 144°, quincunx 150°. Applying: the orb is closing an hour after birth.", fontSize = 12.sp, color = Dim)
            } }
        item { Section("Aspects (orb 6°, tightest first)", accent) {
            aspects.forEach { a -> val found = read(NatalRead.aspectKeys(a.a, a.b, a.name))
                Text("${a.a} ${a.name} ${a.b} · orb %.1f°".format(a.orb) + applyLabel(eng, a), Modifier.padding(top = 8.dp), fontSize = 14.sp, color = Gold)
                if (found.isEmpty()) Text("No write-up in the mined books for this pair.", fontSize = 12.sp, color = Dim)
                found.forEach { (book, r) -> r.forEach { KV("${r.first()[0]} · $book", it[2]) } }
            }
            Text("Riske groups square with opposition and sextile with trine; her houses may assume another system than whole sign. Positions: the app's engine, checked against your Swiss Ephemeris chart.", fontSize = 12.sp, color = Dim)
        } }
    }
}
