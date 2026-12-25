package net.magnum.suite

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.ui.*
import org.json.JSONObject

data class Scarab(val n: Int, val name: String, val meaning: String, val by: List<Pair<String, String>>, val who: String, val at: String, val amulet: String, val stone: String, val page: String)
data class ScarabLay(val name: String, val purpose: String, val rules: String, val page: String, val places: List<ScarabPlace>)
data class ScarabPlace(val label: String, val asks: String, val x: Float, val y: Float)
object Scarabs { class Data(val all: List<Scarab>, val lays: List<ScarabLay>); private var kept: Data? = null
    fun load(ctx: android.content.Context): Data = kept ?: JSONObject(ctx.assets.open("scarabs.json").bufferedReader().use { it.readText() }).let { o -> val a = o.getJSONArray("scarabs"); val s = o.getJSONArray("spreads")
        Data(List(a.length()) { a.getJSONObject(it).let { x -> val b = x.getJSONObject("by"); Scarab(x.getInt("n"), x.getString("t"), x.getString("m"), listOf("Love", "Money", "Work", "Family", "Spirit", "Body").map { k -> k to b.optString(k) }, x.optString("who"), x.optString("at"), x.optString("a"), x.optString("mat"), x.optString("pg")) } },
            List(s.length()) { s.getJSONObject(it).let { x -> val c = x.getJSONArray("c"); ScarabLay(x.getString("n"), x.getString("p"), x.optString("r"), x.getString("pg"), List(c.length()) { c.getJSONArray(it).let { p -> ScarabPlace(p.getString(0), p.getString(1), p.getDouble(2).toFloat(), p.getDouble(3).toFloat()) } }) } }) }.also { kept = it }
    fun picture(ctx: android.content.Context, n: Int) = runCatching { ctx.assets.open("scarabs/%02d.webp".format(java.util.Locale.ROOT, n)).use { BitmapFactory.decodeStream(it) } }.getOrNull()
    /** The scarab of a lunar day: the day's number counted from the new moon, the thirtieth taking the last fraction. The book gives the numbers and not where its count begins. */
    fun ofMoon(elongation: Double): Int = (((elongation % 360 + 360) % 360) / 360 * 29.530588).toInt().coerceIn(0, 29) + 1 }

@Composable
private fun ScarabSeal(n: Int, modifier: Modifier) { val ctx = LocalContext.current; val b = remember(n) { Scarabs.picture(ctx, n) }; if (b != null) Image(b.asImageBitmap(), null, modifier, contentScale = ContentScale.Fit) }

/** The thirty Egyptian scarabs of deTraci: the scarab of the lunar day, a cast in five layouts, and each scarab by the matter asked about. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScarabScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { Scarabs.load(ctx) }; var tab by rememberSaveable { mutableIntStateOf(0) }; var lay by rememberSaveable { mutableIntStateOf(1) }; var cast by rememberSaveable { mutableStateOf(listOf<Int>()) }; var matter by rememberSaveable { mutableStateOf("") }; var q by rememberSaveable { mutableStateOf("") }; var open by rememberSaveable { mutableIntStateOf(0) }
    val day by produceState(0) { value = withContext(Dispatchers.Default) { runCatching { Scarabs.ofMoon(AstroEngine().moon(java.time.ZonedDateTime.now()).elongation) }.getOrDefault(0) } }
    @Composable fun About(s: Scarab, only: String) { Text(s.meaning.replaceFirstChar { it.uppercase() } + ".", color = Ink, fontSize = 16.sp, lineHeight = 24.sp); s.by.filter { it.second.isNotBlank() && (only.isBlank() || it.first == only) }.forEach { (k, v) -> Text((if (k == "Body") "Body (the book's claim, not medical advice): " else "$k: ") + v + ".", Modifier.padding(top = 5.dp), color = if (only.isNotBlank()) Gold else Soft, fontSize = 15.sp, lineHeight = 22.sp) }
        if (only.isBlank()) { listOf("People" to s.who, "Places" to s.at, "As an amulet" to s.amulet, "Stone" to s.stone).filter { it.second.isNotBlank() }.forEach { (k, v) -> Text("$k: $v.", Modifier.padding(top = 5.dp), color = Soft, fontSize = 15.sp, lineHeight = 22.sp) } }; Text("deTraci, Sacred Scarabs, pdf ${s.page}", Modifier.padding(top = 4.dp), color = Dim, fontSize = 12.sp) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("The thirty scarabs", "An Egyptian oracle of seals", Gold, back) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("Today", "Cast", "All thirty").forEachIndexed { i, t -> FilterChip(tab == i, { tab = i }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
        when (tab) {
            0 -> if (day > 0) { val s = d.all[day - 1]; item { Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) { ScarabSeal(day, Modifier.size(230.dp)); Text(s.name, Modifier.padding(top = 8.dp), color = Gold, fontSize = 23.sp, lineHeight = 29.sp, textAlign = TextAlign.Center); Text("Day $day of the Moon", color = Soft, fontSize = 14.sp) } }; item { Section("Its counsel", Gold) { About(s, "") } }
                item { Text("The book gives each scarab a day of the lunar cycle. It does not say where the cycle begins; the app counts from the new moon.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } }
            1 -> { val l = d.lays[lay]; item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 6.dp), label = { Text("Your question") }, minLines = 2) }
                item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { d.lays.forEachIndexed { i, x -> FilterChip(lay == i, { lay = i; cast = emptyList() }, { Text("${x.name.replace(" (becoming)", "")}  ${x.places.size}") }, Modifier.padding(end = 6.dp)) } }; Text(l.purpose.replaceFirstChar { it.uppercase() } + ". Pdf ${l.page}.", Modifier.padding(16.dp, 4.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp)
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("" to "Everything", "Love" to "Love", "Money" to "Money", "Work" to "Work", "Family" to "Family", "Spirit" to "Spirit").forEach { (k, t) -> FilterChip(matter == k, { matter = k }, { Text(t) }, Modifier.padding(end = 6.dp)) } }
                    Button({ val r = java.security.SecureRandom(); val bag = (1..30).toMutableList(); cast = List(l.places.size) { bag.removeAt(r.nextInt(bag.size)) } }, Modifier.padding(16.dp, 4.dp)) { Text(if (cast.isEmpty()) "Draw from the pouch" else "Draw again") } }
                if (cast.size == l.places.size) { item { val mx = l.places.maxOf { it.x } + 1; val my = l.places.maxOf { it.y } + 1; BoxWithConstraints(Modifier.fillMaxWidth().padding(10.dp)) { val w = (maxWidth / mx).coerceAtMost(130.dp); Box(Modifier.width(w * mx).height(w * my).align(Alignment.Center)) { l.places.forEachIndexed { i, p -> ScarabSeal(cast[i], Modifier.offset(w * p.x, w * p.y).size(w).padding(3.dp)) } } } }
                    items(cast.size) { i -> val s = d.all[cast[i] - 1]; val p = l.places[i]; Section("${i + 1}. ${p.label}: ${s.name}", Gold) { Text(p.asks.replaceFirstChar { it.uppercase() } + ".", color = Soft, fontSize = 14.sp, lineHeight = 20.sp); About(s, matter) } }
                    if (l.rules.isNotBlank()) item { Section("How the book reads it", Gold) { Text(l.rules.replaceFirstChar { it.uppercase() } + ".", color = Ink, fontSize = 15.sp, lineHeight = 22.sp) } }
                    item { var kept by remember(cast) { mutableStateOf(false) }; Button({ net.magnum.core.UserDb(ctx).add(net.magnum.core.LedgerEntry(0, java.time.LocalDateTime.now().toString().take(16), "Scarabs", l.name, q, "", cast.mapIndexed { i, n -> "${l.places[i].label}: ${d.all[n - 1].name}" }.joinToString("\n"), "")); kept = true }, Modifier.padding(16.dp, 8.dp), enabled = !kept) { Text(if (kept) "Kept in your journal" else "Keep this reading") } } } }
            else -> items(d.all, key = { it.n }) { s -> Column(Modifier.fillMaxWidth().clickable { open = if (open == s.n) 0 else s.n }.padding(16.dp, 6.dp)) { Row(verticalAlignment = Alignment.CenterVertically) { ScarabSeal(s.n, Modifier.size(76.dp)); Column(Modifier.padding(start = 14.dp)) { Text("${s.n}. ${s.name}", color = if (open == s.n) Gold else Ink, fontSize = 17.sp, lineHeight = 23.sp); if (open != s.n) Text(s.meaning, color = Soft, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) } }; if (open == s.n) About(s, "") } }
        }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
