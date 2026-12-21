package net.magnum.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** One book of the mining queue (tools/gen_mining_status.py at build time). */
data class QueueBook(val id: String, val title: String, val tier: String, val rank: Int, val pages: Int, val mined: Boolean, val status: String, val tables: Int, val rows: Int, val counts: Map<String, Int>)

object MiningStatus {
    fun load(ctx: android.content.Context): Triple<Int, Int, List<QueueBook>>? = runCatching {
        val j = JSONObject(ctx.assets.open("mining_status.json").bufferedReader().use { it.readText() }); val a = j.getJSONArray("items")
        Triple(j.getInt("queue"), j.getInt("mined"), List(a.length()) { i -> val o = a.getJSONObject(i); val c = o.optJSONObject("counts")
            QueueBook(o.optString("id"), o.optString("title"), o.optString("tier"), o.optInt("rank"), o.optInt("pages"), o.optBoolean("mined"), o.optString("status"), o.optInt("tables"), o.optInt("rows"),
                c?.keys()?.asSequence()?.associateWith { c.optInt(it) } ?: emptyMap()) })
    }.getOrNull()
}

/**
 * The Archive's ledger of the library: how much of the mining plan is done, as an engraved ring, then every book in the
 * queue in its order, marked mined or waiting, with what its record holds and how many of its tables are in the app.
 */
@Composable
fun MiningProgressScreen(accent: Color = Gold, onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val data by produceState<Triple<Int, Int, List<QueueBook>>?>(null) { value = withContext(Dispatchers.IO) { MiningStatus.load(ctx) } }
    var q by rememberSaveable { mutableStateOf("") }
    var show by rememberSaveable { mutableStateOf("all") }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("The Library's Ledger", "How much of your mining plan is done", onBack = onBack) }
        val d = data
        if (d == null) { item { EmptyEmblem() }; item { Text("No ledger in this build.", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        val (total, mined, list) = d
        item { Column(Modifier.fillMaxWidth().padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val f = if (total > 0) mined.toFloat() / total else 0f
            Box(contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(190.dp).semantics { contentDescription = "$mined of $total books mined" }) {
                    val r = size.minDimension / 2; val w = r * 0.13f
                    bezel(accent, Obsidian)
                    drawArc(Lapis, 0f, 360f, false, Offset(center.x - r * 0.62f, center.y - r * 0.62f), Size(r * 1.24f, r * 1.24f), style = Stroke(w))
                    drawArc(Brush.sweepGradient(listOf(accent, accent.copy(alpha = 0.6f), accent)), -90f, 360f * f, false, Offset(center.x - r * 0.62f, center.y - r * 0.62f), Size(r * 1.24f, r * 1.24f), style = Stroke(w, cap = StrokeCap.Round))
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${(f * 100).toInt()}%", color = Ink, fontFamily = TitleFont, fontSize = 30.sp)
                    Text("$mined of $total", color = Soft, fontSize = 13.sp) }
            }
            Text("Books in the plan that a reader has mined into a record. Your separate uploads have records too, outside this count; a book's tables reach the app at the next build.",
                color = Dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.padding(top = 6.dp, start = 16.dp, end = 16.dp))
        } }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), label = { Text("Find a book") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf("all" to "All", "mined" to "Mined", "waiting" to "Waiting", "tables" to "With tables in the app").forEach { (k, l) -> FilterChip(show == k, { show = k }, { Text(l) }) } } }
        val shown = list.filter { b -> (q.isBlank() || b.title.contains(q, true)) && when (show) { "mined" -> b.mined; "waiting" -> !b.mined; "tables" -> b.tables > 0; else -> true } }
        item { Text("${shown.size} BOOKS", Modifier.padding(start = 16.dp, top = 6.dp), color = accent, fontFamily = TitleFont, fontSize = 12.sp, letterSpacing = 2.sp) }
        items(shown.take(400), key = { it.id + it.rank }) { b ->
            val shape = RoundedCornerShape(12.dp)
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 3.dp).clip(shape).background(if (b.mined) Lapis.copy(alpha = 0.55f) else Panel.copy(alpha = 0.6f))
                .border(1.dp, if (b.mined) accent.copy(alpha = 0.5f) else Dim.copy(alpha = 0.25f), shape).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(if (b.mined) "✦" else "·", color = if (b.mined) accent else Dim, fontSize = 18.sp, modifier = Modifier.width(22.dp))
                Column(Modifier.weight(1f)) {
                    Text(b.title, color = if (b.mined) Ink else Soft, fontSize = 14.sp, maxLines = 2)
                    Text(listOfNotNull("#${b.rank}", b.tier.takeIf { it.isNotBlank() }?.let { "tier $it" }, b.pages.takeIf { it > 0 }?.let { "$it pp." },
                        if (b.mined) (b.status.ifBlank { "mined" }) else "waiting",
                        b.counts.filter { it.value > 0 }.entries.joinToString(", ") { "${it.value} ${it.key}" }.takeIf { it.isNotBlank() },
                        b.tables.takeIf { it > 0 }?.let { "$it tables in the app" }).joinToString(" · "), color = Dim, fontSize = 12.sp, maxLines = 2)
                }
            }
        }
        item { Spacer(Modifier.height(32.dp)) }
    }
}
