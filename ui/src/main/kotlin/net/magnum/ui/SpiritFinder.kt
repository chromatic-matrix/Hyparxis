package net.magnum.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb

/** Judika Illes, The Encyclopedia of Spirits (2009; in copyright): the labelled fields of each entry, mined 8 Dec 2026. */
const val SPIRITS_ID = "ARCHIVE-BOOK-REF-0017"

/** One headword with the entry's labelled fields as the book prints them (short field values; the entries' prose is not reproduced). */
data class SpiritEntry(val name: String, val f: Map<String, String>) {
    operator fun get(k: String) = f[k] ?: ""
    val seeAlso: List<String> get() = (this["see also"] + ";" + this["cross-reference"]).split(';', ',').map { it.trim() }.filter { it.isNotBlank() }.distinct()
}

/** Short keys for the table's columns (matched by their opening words). */
private val SPIRIT_KEYS = listOf("name", "epithets", "also known", "kind", "origin", "pronounced", "specialties", "favored", "planet", "sky", "day", "feasts", "color",
    "number", "element", "metal", "direction", "emblem", "animals", "plants", "offerings", "sacred sites", "consorts", "mantra", "cross-reference", "see also", "page", "summary")

fun spiritEntries(t: CoreDb.BookTable): List<SpiritEntry> {
    val idx = SPIRIT_KEYS.associateWith { k -> t.cols.indexOfFirst { it.trim().startsWith(k, true) } }
    return t.rows.map { r -> val m = idx.mapValues { (_, i) -> if (i in r.indices) r[i].trim() else "" }; SpiritEntry(m["name"] ?: "", m) }.filter { it.name.isNotBlank() }
}

private val WEEKDAY_PLANET = listOf("Monday" to "Moon", "Tuesday" to "Mars", "Wednesday" to "Mercury", "Thursday" to "Jupiter", "Friday" to "Venus", "Saturday" to "Saturn", "Sunday" to "Sun")

/**
 * The Encyclopedia of Spirits as a finder: search any field; filter by the planet, day or element the book states; "of this
 * day" gathers the spirits whose stated day or planet is today's; "by need" opens the book's appendix of specialties.
 * Each card shows the labelled fields and the entry's see-also names as chips that jump to them. Page on every card.
 */
@Composable
fun SpiritFinderScreen(accent: Color = Color(0xFFC9B6E8), onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val data by produceState<Pair<List<SpiritEntry>, List<List<String>>>?>(null) { value = withContext(Dispatchers.IO) { runCatching {
        val ts = CoreDb.get(ctx).bookTables(SPIRITS_ID)
        (ts.firstOrNull { it.title.startsWith("Spirits", true) }?.let { spiritEntries(it) } ?: emptyList()) to (ts.firstOrNull { it.title.contains("Specialties", true) }?.rows ?: emptyList()) }
        .getOrDefault(emptyList<SpiritEntry>() to emptyList()) } }
    var q by rememberSaveable { mutableStateOf("") }
    var planet by rememberSaveable { mutableStateOf<String?>(null) }
    var element by rememberSaveable { mutableStateOf<String?>(null) }
    var today by rememberSaveable { mutableStateOf(false) }
    var needs by rememberSaveable { mutableStateOf(false) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    val dow = remember { java.time.LocalDate.now().dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.ENGLISH) }
    val dayPlanet = WEEKDAY_PLANET.first { it.first == dow }.second
    val all = data?.first
    val shown = remember(all, q, planet, element, today) { all?.filter { s ->
        (q.isBlank() || listOf("name", "epithets", "also known", "origin", "specialties", "kind", "summary").any { s[it].contains(q, true) }) &&
        (planet == null || s["planet"].contains(planet!!, true)) && (element == null || s["element"].contains(element!!, true)) &&
        (!today || s["day"].contains(dow, true) || s["planet"].contains(dayPlanet, true)) } ?: emptyList() }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Encyclopedia of Spirits", "Illes · ${all?.size ?: "…"} spirits, deities, angels and saints · the book's own fields", onBack = onBack) }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).clip(RoundedCornerShape(topStart = 70.dp, topEnd = 70.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF2A1F45), Obsidian))).damask(accent, 0.07f, 30f)
                .border(1.5.dp, Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.2f))), RoundedCornerShape(topStart = 70.dp, topEnd = 70.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                .padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.size(80.dp)) { sigilMedallion(9, "✶", accent) }
                Text("SPIRITUS MUNDI · SPIRITS OF THE WORLD", Modifier.padding(top = 8.dp), color = accent, fontFamily = TitleFont, fontSize = 17.sp, letterSpacing = 4.sp)
                Text("Find a spirit by name, need, planet, day or element. Every field is the book's own; read the full entry in your copy at the page given.",
                    color = Soft, fontSize = 12.sp, fontFamily = BookFont, textAlign = TextAlign.Center)
            }
        }
        item { SourceBadge("J. Illes, The Encyclopedia of Spirits (2009)", "", "extracted facts, private study", accent) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), label = { Text("Name, origin, kind or need (healing, travel, love…)") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(today, { today = !today }, { Text("Of this day: $dow · $dayPlanet") })
            FilterChip(needs, { needs = !needs }, { Text("By need (the book's appendix)") })
            listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn").forEach { p -> FilterChip(planet == p, { planet = if (planet == p) null else p }, { Text("${GLYPH[p] ?: ""} $p") }) }
            listOf("Fire", "Water", "Air", "Earth").forEach { e -> FilterChip(element == e, { element = if (element == e) null else e }, { Text(e) }) } } }
        if (all == null) { item { Text("Opening the encyclopedia…", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        if (all.isEmpty()) { item { Text("The encyclopedia is not in this build's database yet.", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        if (needs) {
            val topics = data?.second ?: emptyList()
            items(topics.filter { q.isBlank() || it.joinToString(" ").contains(q, true) }) { r ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(r.getOrElse(1) { "" }, color = Ink, fontFamily = TitleFont, fontSize = 15.sp)
                    if (r.getOrElse(2) { "" }.isNotBlank()) Text(r[2], color = Dim, fontSize = 12.sp)
                    SigilChips(r.getOrElse(3) { "" }.split(';').map { it.trim() }.filter { it.isNotBlank() }.map { n -> Triple(n, "✶") { needs = false; q = n.substringBefore(" (") } }, accent)
                }
            }
            return@LazyColumn
        }
        item { Text("${shown.size} SPIRITS", Modifier.padding(start = 16.dp, top = 6.dp), color = accent, fontFamily = TitleFont, fontSize = 12.sp, letterSpacing = 2.sp) }
        if (shown.isEmpty()) item { EmptyLine("No spirit matches. Clear the search or the filters above.") }
        items(shown.take(300), key = { it.name + it["page"] }) { s ->
            val isOpen = open == s.name + s["page"]
            val tint = PLANET_COLOR[listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn").firstOrNull { s["planet"].contains(it, true) }] ?: accent
            val shape = RoundedCornerShape(14.dp)
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(shape).background(Brush.horizontalGradient(listOf(tint.copy(alpha = 0.16f), Panel)))
                .border(1.dp, Brush.horizontalGradient(listOf(tint.copy(alpha = 0.6f), Color.Transparent)), shape)
                .clickable { open = if (isOpen) null else s.name + s["page"] }.semantics { role = Role.Button }.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Canvas(Modifier.size(40.dp)) { sigilMedallion(listOf(5, 6, 7, 8, 9)[(s.name.hashCode() and 0x7fff) % 5], s.name.take(1), tint) }
                    Column(Modifier.weight(1f).padding(start = 10.dp)) {
                        Text(s.name, color = Ink, fontFamily = TitleFont, fontSize = 16.sp)
                        Text(listOf(s["epithets"], s["kind"], s["origin"]).filter { it.isNotBlank() }.joinToString(" · ").take(120), color = Soft, fontSize = 12.sp, fontStyle = FontStyle.Italic, maxLines = 2)
                    }
                    Text("p. ${s["page"]}", color = Dim, fontSize = 12.sp)
                }
                if (s["summary"].isNotBlank()) Text(s["summary"], color = Ink, fontSize = 14.sp, fontFamily = BookFont, modifier = Modifier.padding(top = 6.dp), maxLines = if (isOpen) 12 else 3)
                if (s["specialties"].isNotBlank()) Text("For: " + s["specialties"], color = Soft, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp), maxLines = if (isOpen) 20 else 2)
                if (isOpen) {
                    listOf("Also known as" to "also known", "Planet" to "planet", "Sky" to "sky", "Day" to "day", "Feasts and times" to "feasts", "Colour" to "color", "Number" to "number",
                        "Element" to "element", "Metal and stone" to "metal", "Direction" to "direction", "Emblems" to "emblem", "Animals" to "animals", "Plants" to "plants",
                        "Offerings" to "offerings", "Sacred places" to "sacred sites", "Consorts and allies" to "consorts", "Mantra" to "mantra", "Favoured people" to "favored")
                        .forEach { (l, k) -> s[k].takeIf { it.isNotBlank() }?.let { KV(l, it) } }
                    if (s.seeAlso.isNotEmpty()) SigilChips(s.seeAlso.take(12).map { n -> Triple(n, "→") { q = n; open = null; planet = null; element = null; today = false } }, accent)
                }
            }
        }
        if (shown.size > 300) item { Text("Showing 300 of ${shown.size}; narrow the search.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp) }
        item { Spacer(Modifier.height(32.dp)) }
    }
}
