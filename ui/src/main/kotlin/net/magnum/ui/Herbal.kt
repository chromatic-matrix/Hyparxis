package net.magnum.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.FilterChip
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.CHALDEAN
import net.magnum.core.CoreDb

/**
 * The herbal (A13 Hortus Planetarum): Cunningham's Encyclopedia of Magical Herbs as the book reader extracted it, one
 * entry per plant, filtered by planet, element, gender and power, with the book's toxicity marks decoded from its own
 * health-code table. Attributions are Cunningham's (not corrected to other systems); uses are the reader's own summary.
 */
object Herbal {
    const val BOOK = "ARCHIVE-BOOK-REF-0005"
    data class Plant(val name: String, val folk: String, val botanical: String, val gender: String, val planet: String, val element: String,
                     val deities: String, val powers: String, val uses: String, val toxicity: String, val page: String)
    fun plants(t: CoreDb.BookTable?): List<Plant> = t?.rows?.filter { it.size >= 11 }?.map { r -> Plant(r[0], r[1], r[2], r[3], r[4], r[5], r[6], r[7], r[8], r[9], r[10]) } ?: emptyList()
    /** The most frequent powers, for quick filters. */
    fun topPowers(ps: List<Plant>, n: Int = 14): List<String> = ps.flatMap { p -> p.powers.split(',', ';').map { it.trim().lowercase() } }
        .filter { it.isNotBlank() }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(n).map { it.key }
    /** 2 = poison or "not for internal use" (X), 1 = another caution code, 0 = safe (G) or nothing printed. */
    fun level(mark: String): Int { val m = mark.substringBefore('|').trim()
        if (m.isBlank() || m.equals("none printed", true)) return 0
        if (m.contains("poison", true) || Regex("\\bX\\b").containsMatchIn(m)) return 2
        val codes = m.split(Regex("[^A-Za-z+\\-]+")).filter { it.isNotBlank() && it.first().isUpperCase() && it.length <= 3 }
        return if (codes.all { it == "G" }) 0 else 1 }
    /** Decodes the leading health code letters of a toxicity mark with the book's own code table. */
    fun decode(mark: String, codes: Map<String, String>): String {
        if (mark.isBlank()) return ""
        val code = mark.substringBefore('|').trim()
        val meaning = code.split(',', ' ').map { it.trim() }.filter { it.isNotBlank() }.mapNotNull { c -> codes[c]?.let { "$c = $it" } }
        return (if (meaning.isNotEmpty()) meaning.joinToString("; ") + ". " else "") + mark.substringAfter('|', "").trim()
    }
}

@Composable
fun HerbalScreen(core: CoreDb, accent: Color, onBack: () -> Unit) {
    val tables by produceState<List<CoreDb.BookTable>?>(null) { value = withContext(Dispatchers.IO) { core.bookTables(Herbal.BOOK) } }
    val ts = tables
    val plants = remember(ts) { Herbal.plants(ts?.firstOrNull { it.title.startsWith("Plant entries") }) }
    val codes = remember(ts) { ts?.firstOrNull { it.title.startsWith("Health codes") }?.rows?.filter { it.size >= 2 }?.associate { it[0].trim() to it[1] } ?: emptyMap() }
    val powers = remember(plants) { Herbal.topPowers(plants) }
    var q by rememberSaveable { mutableStateOf("") }
    var planet by rememberSaveable { mutableStateOf("") }
    var element by rememberSaveable { mutableStateOf("") }
    var power by rememberSaveable { mutableStateOf("") }
    var open by rememberSaveable { mutableStateOf("") }
    val shown = plants.filter { p -> (planet.isEmpty() || p.planet.contains(planet, true)) && (element.isEmpty() || p.element.contains(element, true)) &&
        (power.isEmpty() || p.powers.contains(power, true)) && (q.isBlank() || listOf(p.name, p.folk, p.botanical, p.powers, p.deities).any { it.contains(q.trim(), true) }) }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Herbal", "Cunningham's Encyclopedia of Magical Herbs · ${plants.size} entries", accent, onBack) }
        if (ts == null) { item { Text("Opening the herbal…", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        if (plants.isEmpty()) { item { Text("The herbal is not in this build's database.", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), singleLine = true, label = { Text("Plant, folk name, Latin name, power, deity") }, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
        item { LazyRow(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
            item { FilterChip(planet.isEmpty(), { planet = "" }, { Text("All planets") }, Modifier.padding(end = 4.dp)) }
            items(CHALDEAN) { p -> FilterChip(planet == p, { planet = if (planet == p) "" else p }, { Text((GLYPH[p] ?: "") + " " + p) }, Modifier.padding(end = 4.dp)) } } }
        item { LazyRow(contentPadding = PaddingValues(horizontal = 12.dp)) {
            items(listOf("Fire", "Water", "Air", "Earth")) { e -> FilterChip(element == e, { element = if (element == e) "" else e }, { Text(e) }, Modifier.padding(end = 4.dp)) } } }
        item { LazyRow(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
            items(powers) { pw -> FilterChip(power == pw, { power = if (power == pw) "" else pw }, { Text(pw) }, Modifier.padding(end = 4.dp)) } } }
        item { Text("${shown.size} plants", Modifier.padding(horizontal = 16.dp), fontSize = 12.sp, color = Soft) }
        items(shown, key = { it.name + it.page }) { p ->
            val pc = CHALDEAN.firstOrNull { p.planet.contains(it, true) }?.let { PLANET_COLOR[it] } ?: accent
            Column(Modifier.fillMaxWidth().clickable { open = if (open == p.name) "" else p.name }.padding(horizontal = 16.dp, vertical = 7.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(CHALDEAN.firstOrNull { p.planet.contains(it, true) }?.let { GLYPH[it] } ?: "✿", color = pc, fontSize = 18.sp, modifier = Modifier.width(28.dp))
                    Column(Modifier.weight(1f)) {
                        Text(p.name, color = Ink, fontSize = 15.sp, fontFamily = TitleFont)
                        Text(listOf(p.botanical, p.powers).filter { it.isNotBlank() }.joinToString(" · "), color = Soft, fontSize = 12.sp, maxLines = 2, fontStyle = FontStyle.Italic) }
                    when (Herbal.level(p.toxicity)) { 2 -> Text("⚠", color = Warn, fontSize = 16.sp); 1 -> Text("!", color = Color(0xFFE0A040), fontSize = 16.sp); else -> {} }
                }
                if (open == p.name) Column(Modifier.padding(start = 28.dp, top = 6.dp)) {
                    if (p.toxicity.isNotBlank() && !p.toxicity.startsWith("none printed")) Text((if (Herbal.level(p.toxicity) == 0) "Health code (as printed): " else "Caution (as the book marks it): ") + Herbal.decode(p.toxicity, codes),
                        color = if (Herbal.level(p.toxicity) == 0) Soft else Warn, fontSize = 13.sp)
                    KV("Folk names", p.folk); KV("Gender", p.gender); KV("Planet", p.planet); KV("Element", p.element); KV("Deities", p.deities); KV("Powers", p.powers)
                    KV("Uses", p.uses)
                    SourceBadge("Cunningham, Encyclopedia of Magical Herbs", p.page, "planet and element as Cunningham gives them; uses summarised", accent)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
