package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.LedgerEntry
import net.magnum.core.UserDb
import org.json.JSONArray
import org.json.JSONObject

/**
 * Hebrew amulets (kameot), seals and squares as recorded from Jacobus Swart, The Book of Seals & Amulets (owner's copy; in copyright).
 * Everything is the reader's paraphrase with the book's page; Hebrew names and number squares are as printed. Each number square was
 * re-added by tools/gen_amulets.py, and the planetary ones compared there with the squares the apps already hold.
 */
data class Amulet(val id: String, val type: String, val name: String, val purpose: String, val names: String, val hebrew: String, val layout: String, val material: String,
                  val timing: String, val consecration: String, val use: String, val notes: String, val figure: String, val source: String, val pdf: String, val printed: String,
                  val chapter: String, val planet: String, val health: Boolean, val grid: List<List<Int>>?, val sum: Int, val ok: Boolean, val numbers: String, val versus: String)
data class AmuletName(val name: String, val kind: String, val role: String, val hebrew: String, val pdf: String)
class AmuletData(val title: String, val author: String, val edition: String, val rights: String, val summary: String, val safety: List<String>, val items: List<Amulet>, val names: List<AmuletName>)

private fun JSONArray.grid(): List<List<Int>> = (0 until length()).map { i -> getJSONArray(i).let { r -> (0 until r.length()).map { r.getInt(it) } } }

/** Reads assets/amulets.json; a missing or damaged file gives null and the screen says so (it never throws). */
fun loadAmulets(ctx: Context): AmuletData? = runCatching {
    val o = JSONObject(ctx.assets.open("amulets.json").bufferedReader().use { it.readText() })
    val items = o.getJSONArray("items").let { a -> (0 until a.length()).map { a.getJSONObject(it) } }.map { j ->
        Amulet(j.getString("id"), j.getString("type"), j.getString("name"), j.optString("purpose"), j.optString("names"), j.optString("hebrew"), j.optString("layout"), j.optString("material"),
            j.optString("timing"), j.optString("consecration"), j.optString("use"), j.optString("notes"), j.optString("figure"), j.optString("source"), j.optString("pdf"), j.optString("printed"),
            j.optString("chapter"), j.optString("planet"), j.optBoolean("health"), j.optJSONArray("grid")?.let { runCatching { it.grid() }.getOrNull() }, j.optInt("sum"), j.optBoolean("ok"),
            j.optString("numbers"), j.optString("versus"))
    }
    val names = o.optJSONArray("names")?.let { a -> (0 until a.length()).map { a.getJSONObject(it) }.map { AmuletName(it.getString("name"), it.optString("kind"), it.optString("role"), it.optString("hebrew"), it.optString("pdf")) } } ?: emptyList()
    val safety = o.optJSONArray("safety")?.let { a -> (0 until a.length()).map { a.optString(it) } } ?: emptyList()
    AmuletData(o.optString("title"), o.optString("author"), o.optString("edition"), o.optString("rights"), o.optString("summary"), safety, items, names)
}.getOrNull()

private val KINDS = listOf("all" to "All", "amulet" to "Amulets", "seal" to "Seals", "magic_square" to "Number squares", "letter_square" to "Letter squares", "names" to "Names")
private val PLANETS = net.magnum.core.CHALDEAN
private const val HEALTH_NOTE = "A folk remedy, recorded as tradition. Illness, poisoning, seizures and fever need medical care; this is no substitute for it."

@Composable
private fun Field(k: String, v: String) { if (v.isNotBlank()) { Text(k, Modifier.padding(top = 6.dp), fontSize = 12.sp, color = Dim); Text(v, fontSize = 13.sp, color = Ink, lineHeight = 18.sp) } }

@Composable
fun AmuletsScreen(accent: Color, onBack: () -> Unit, startPlanet: String = "") {
    val ctx = LocalContext.current
    val data = remember { loadAmulets(ctx) }
    val udb = remember { UserDb(ctx) }
    val fromPlanet = startPlanet.takeIf { it in PLANETS } ?: ""               // opened from a planet's hour or day: its number squares first
    var kind by remember { mutableStateOf(if (fromPlanet.isEmpty()) "all" else "magic_square") }
    var planet by remember { mutableStateOf(fromPlanet) }
    var q by rememberSaveable { mutableStateOf("") }
    var open by remember { mutableStateOf<String?>(null) }
    var about by rememberSaveable { mutableStateOf(false) }
    var cautions by rememberSaveable { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    val made = remember(tick) { runCatching { udb.list().filter { it.kind == "Amulet" } }.getOrDefault(emptyList()) }

    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Hebrew amulets", "Swart, The Book of Seals & Amulets", accent, onBack) }
        item { ScarabHeader() }   // art skin: the winged scarab, or the seal stone chosen below it (decoration only)
        if (data == null) { item { Section("Not available", accent) { Text("The amulet records could not be read in this build.", fontSize = 13.sp) } }; return@LazyColumn }
        val n = data.items.groupingBy { it.type }.eachCount()
        item {
            Section("The book", accent) {
                Text("${data.items.size} amulets, seals and squares and ${data.names.size} names, each with its page. Paraphrased from your copy; Hebrew and the number squares are as printed.", fontSize = 13.sp, lineHeight = 18.sp)
                TextButton({ about = !about }) { Text(if (about) "Hide the summary" else "About the book and what the scan lacks") }
                if (about) { Text(data.summary, fontSize = 13.sp, lineHeight = 18.sp); Text(data.edition, Modifier.padding(top = 4.dp), fontSize = 12.sp, color = Dim); Text(data.rights, fontSize = 12.sp, color = Dim) }
                TextButton({ cautions = !cautions }) { Text(if (cautions) "Hide the cautions" else "Cautions the book gives (${data.safety.size})") }
                if (cautions) data.safety.forEach { Text("• $it", Modifier.padding(vertical = 2.dp), fontSize = 12.sp, lineHeight = 17.sp) }
            }
        }
        item {
            Column(Modifier.padding(horizontal = 12.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState())) { KINDS.forEach { (k, label) ->
                    val c = when (k) { "all" -> data.items.size; "names" -> data.names.size; else -> n[k] ?: 0 }
                    FilterChip(kind == k, { kind = k; open = null; if (k != "magic_square") planet = "" }, { Text("$label $c") }, Modifier.padding(2.dp)) } }
                if (kind == "magic_square") Row(Modifier.horizontalScroll(rememberScrollState())) { PLANETS.forEach { p ->
                    FilterChip(planet == p, { planet = if (planet == p) "" else p; open = null }, { Text(p) }, Modifier.padding(2.dp)) } }
                OutlinedTextField(q, { q = it; open = null }, Modifier.fillMaxWidth().padding(vertical = 4.dp), singleLine = true, label = { Text("Search name, purpose, Name or angel") })
            }
        }
        val needle = q.trim().lowercase()
        if (kind == "names") {
            val names = data.names.filter { needle.isEmpty() || it.name.lowercase().contains(needle) || it.role.lowercase().contains(needle) || it.kind.lowercase().contains(needle) || it.hebrew.contains(q.trim()) }
            item { Text("${names.size} names", Modifier.padding(start = 16.dp, top = 4.dp), fontSize = 12.sp, color = Dim) }
            items(names) { nm ->
                Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                    Text(nm.name + if (nm.kind.isNotBlank()) "  ·  ${nm.kind}" else "", fontSize = 15.sp, color = Ink)
                    if (nm.hebrew.isNotBlank()) Text(nm.hebrew, fontSize = 14.sp, color = accent)
                    if (nm.role.isNotBlank()) Text(nm.role, fontSize = 13.sp, color = Ink, lineHeight = 18.sp)
                    Text("pdf ${nm.pdf}", fontSize = 12.sp, color = Dim)
                }
            }
        } else {
            val list = data.items.filter { (kind == "all" || it.type == kind) && (planet.isEmpty() || it.planet == planet) &&
                (needle.isEmpty() || it.name.lowercase().contains(needle) || it.purpose.lowercase().contains(needle) || it.names.lowercase().contains(needle) || it.hebrew.contains(q.trim())) }
            item { Text("${list.size} shown", Modifier.padding(start = 16.dp, top = 4.dp), fontSize = 12.sp, color = Dim) }
            items(list, key = { it.id }) { a ->
                Column(Modifier.fillMaxWidth().clickable { open = if (open == a.id) null else a.id }.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    Text(a.name, fontSize = 15.sp, color = Ink)
                    if (a.purpose.isNotBlank()) Text(a.purpose, fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
                    if (open == a.id) {
                        if (a.health) Text(HEALTH_NOTE, Modifier.padding(top = 6.dp), fontSize = 12.sp, fontStyle = FontStyle.Italic, color = Color(0xFFE5C07B), lineHeight = 17.sp)
                        a.grid?.let { g ->
                            SquareGrid(g, accent)
                            Text(if (a.ok) "✓ every row, column and both diagonals add to ${a.sum}" else "✗ does not add up as printed (kept as printed; see notes)", fontSize = 12.sp, color = if (a.ok) accent else Warn)
                            if (a.numbers.isNotBlank()) Text("Numbers: ${a.numbers}", fontSize = 12.sp, color = Dim)
                            if (a.versus.isNotBlank()) Text(a.versus, Modifier.padding(top = 2.dp), fontSize = 12.sp, color = Ink, lineHeight = 17.sp)
                        }
                        Field("Names and words on it", a.names); Field("Hebrew", a.hebrew); Field("How it is laid out", a.layout); Field("Material", a.material)
                        Field("When", a.timing); Field("Consecration", a.consecration); Field("How it is used", a.use); Field("Notes", a.notes)
                        Field("The figure in this scan", a.figure); Field("Source Swart gives", a.source)
                        Text((if (a.chapter.isNotBlank()) a.chapter + " · " else "") + "printed p. ${a.printed} (pdf ${a.pdf})", Modifier.padding(top = 6.dp), fontSize = 12.sp, color = Dim)
                        val count = made.count { it.title == a.name }
                        Row { TextButton({
                                val m = momentNow()
                                udb.add(LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Amulet", a.name, a.purpose, m.line, "Swart, Seals & Amulets, printed p. ${a.printed}", "")); tick++
                            }) { Text("Record that I made or used this") }
                            if (count > 0) Text("  recorded $count×", Modifier.padding(top = 14.dp), fontSize = 12.sp, color = Dim) }
                    }
                }
            }
        }
        if (made.isNotEmpty()) item {
            Section("Your record", accent) { made.take(12).forEach { e -> Text("${e.at.replace('T', ' ')} · ${e.title}", fontSize = 13.sp); if (e.sky.isNotBlank()) Text(e.sky, fontSize = 12.sp, color = Dim) } }
        }
    }
}

/** How many forms of a planet's number square the amulet records hold (0 when the file is missing). */
fun amuletSquareCount(ctx: Context, planet: String): Int = loadAmulets(ctx)?.items?.count { it.type == "magic_square" && it.planet == planet } ?: 0
