package net.magnum.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.CHALDEAN
import net.magnum.core.CoreDb
import kotlin.math.cos
import kotlin.math.sin

/**
 * The correspondence graph (native successor of the web pages' 3D memory graph and 2D mind map).
 * Seven planets on a ring in Chaldean order; for the chosen category a line joins two planets when their entries share a
 * word (rose, silver, frankincense…), so overlaps between the planetary tables become visible. Below, the chosen planet's
 * entries with the planets each word is shared with. Values are the app's planet table (layer shown); a shared word is a
 * shared word, not an identity. The whole planet can be copied as a Markdown outline or a Mermaid mind map.
 */
object CorrGraph {
    val CATEGORIES = listOf("Metal", "Stones", "Incense", "Essential oil / anointing", "Colours: King scale / Queen scale / common", "Candle",
        "Orphic hymn", "Psalm", "Greek vowel to tone", "Hebrew double letter / path / trump", "Body / organs", "Virtue to practise / vice to watch", "Study subjects")
    private val STOP = setOf("the", "and", "of", "a", "an", "or", "with", "to", "in", "on", "for", "plus", "set", "scale", "common", "s")
    /** Lower-case words of a value, without numbers and filler words. */
    fun tokens(v: String): Set<String> = v.lowercase().split(Regex("[^a-zà-ÿ]+")).filter { it.length > 2 && it !in STOP }.toSet()
    /** Pairs of planets sharing at least one word in [cat], with the shared words. */
    fun edges(data: Map<String, Map<String, String>>, cat: String): List<Triple<String, String, Set<String>>> {
        val out = ArrayList<Triple<String, String, Set<String>>>()
        for (i in CHALDEAN.indices) for (j in i + 1 until CHALDEAN.size) {
            val a = tokens(data[CHALDEAN[i]]?.get(cat) ?: ""); val b = tokens(data[CHALDEAN[j]]?.get(cat) ?: "")
            val s = a intersect b; if (s.isNotEmpty()) out += Triple(CHALDEAN[i], CHALDEAN[j], s)
        }
        return out
    }
    fun markdown(planet: String, m: Map<String, String>): String = "# $planet\n" + m.entries.filter { !it.key.startsWith("agrippa_") }.joinToString("\n") { "- **${it.key}**: ${it.value}" }
    fun mermaid(planet: String, m: Map<String, String>): String = "mindmap\n  root(($planet))\n" + m.entries.filter { !it.key.startsWith("agrippa_") }
        .joinToString("\n") { (k, v) -> "    ${k.substringBefore(':').substringBefore('/').trim().replace(Regex("[()\\[\\]]"), "")}\n" +
            v.split(Regex("[,;]")).map { it.trim().replace(Regex("[()\\[\\]]"), "") }.filter { it.isNotBlank() }.joinToString("\n") { "      $it" } }
}

@Composable
fun CorrespondenceGraphScreen(core: CoreDb, accent: Color, onBack: () -> Unit) {
    val data = remember { CHALDEAN.associateWith { p -> runCatching { core.planetAttrs(p) }.getOrDefault(emptyMap()) } }
    var cat by rememberSaveable { mutableStateOf(CorrGraph.CATEGORIES[0]) }
    var planet by rememberSaveable { mutableStateOf("Venus") }
    val edges = remember(cat) { CorrGraph.edges(data, cat) }
    val clip = LocalClipboardManager.current
    var copied by remember { mutableStateOf("") }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Correspondence graph", "Where the planets' tables share a word", accent, onBack) }
        item { LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) { items(CorrGraph.CATEGORIES) { c ->
            FilterChip(c == cat, { cat = c }, { Text(c.substringBefore(':').substringBefore(" /")) }, Modifier.padding(end = 6.dp)) } } }
        item {
            Box(Modifier.fillMaxWidth().aspectRatio(1f).padding(12.dp)
                .semantics { contentDescription = "Seven planets; ${edges.size} shared words in $cat. " + edges.joinToString("; ") { "${it.first} and ${it.second}: ${it.third.joinToString()}" } }
                .pointerInput(Unit) { detectTapGestures { t -> val c = Offset(size.width / 2f, size.height / 2f); val r = minOf(size.width, size.height) * 0.38f
                    CHALDEAN.forEachIndexed { i, p -> val a = Math.toRadians(-90.0 + i * 360.0 / 7)
                        if ((Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat()) - t).getDistance() < r * 0.3f) planet = p } } }) {
                Canvas(Modifier.fillMaxSize()) {
                    val c = center; val r = size.minDimension * 0.38f
                    val pos = CHALDEAN.mapIndexed { i, p -> val a = Math.toRadians(-90.0 + i * 360.0 / 7); p to Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat()) }.toMap()
                    drawCircle(accent.copy(alpha = 0.15f), r, c, style = Stroke(1f))
                    planetStar("Venus", accent.copy(alpha = 0.12f), r)   // the heptagram behind the seven, as decoration
                    edges.forEach { (a, b, s) -> val on = a == planet || b == planet
                        drawLine((if (on) PLANET_COLOR[planet] ?: accent else accent).copy(alpha = if (on) 0.9f else 0.35f), pos.getValue(a), pos.getValue(b), if (on) 2.5f + s.size else 1f + s.size * 0.5f) }
                    pos.forEach { (p, o) -> val sel = p == planet; val pr = r * (if (sel) 0.2f else 0.15f)
                        drawCircle(Obsidian, pr, o); drawCircle(PLANET_COLOR[p] ?: accent, pr, o, style = Stroke(if (sel) 4f else 2f))
                        glyph(GLYPH[p] ?: "", o, pr * 1.15f, PLANET_COLOR[p] ?: accent, bold = true) }
                }
            }
        }
        item { Text("A line joins two planets whose $cat entries share a word; thicker means more words. Tap a planet.", Modifier.padding(horizontal = 16.dp), fontSize = 12.sp, color = Soft) }
        item { Section(planet, PLANET_COLOR[planet] ?: accent) {
            SourceBadge("Planet table of the app (GD layer) and Agrippa's table of the squares", "", "layer shown per line", accent)
            val m = data[planet] ?: emptyMap()
            CorrGraph.CATEGORIES.forEach { k -> m[k]?.let { v ->
                val shared = CHALDEAN.filter { it != planet && (CorrGraph.tokens(v) intersect CorrGraph.tokens(data[it]?.get(k) ?: "")).isNotEmpty() }
                KV(k.substringBefore(':').substringBefore(" /"), v + if (shared.isNotEmpty()) "  ↔ " + shared.joinToString(", ") else "") } }
            listOf("agrippa_table_square" to "Agrippa: order of the square", "agrippa_table_total" to "Agrippa: total", "agrippa_table_material" to "Agrippa: material",
                "agrippa_table_fortunate" to "Agrippa: when fortunate", "agrippa_table_unfortunate" to "Agrippa: when unfortunate").forEach { (k, l) -> m[k]?.let { KV(l, it) } }
            Row { TextButton({ clip.setText(AnnotatedString(CorrGraph.markdown(planet, m))); copied = "Copied as a Markdown outline." }) { Text("Copy as outline") }
                TextButton({ clip.setText(AnnotatedString(CorrGraph.mermaid(planet, m))); copied = "Copied as a Mermaid mind map." }) { Text("Copy as mind map") } }
            if (copied.isNotBlank()) Text(copied, fontSize = 12.sp, color = Dim)
        } }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
