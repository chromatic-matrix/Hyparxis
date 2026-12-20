package net.magnum.arcana

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*
import org.json.JSONArray

/** Swart's magical uses of a psalm (Book of Magical Psalms I-III, mined record; paraphrased, with pages). Hidden until the record exists. */
@Composable
fun PsalmUses(n: Int) {
    val ctx = LocalContext.current
    val all = remember(n) { runCatching { val a = org.json.JSONObject(ctx.assets.open("swart_psalm_uses.json").bufferedReader().readText()).getJSONArray("psalms")
        (0 until a.length()).map { a.getJSONObject(it) }.filter { it.optInt("psalm") == n } }.getOrDefault(emptyList()) }
    all.forEach { uses -> UsesSection(uses) }
    BaalShemUses(n)
}

data class BsUse(val psalm: Int, val purpose: String, val holyName: String, val letters: String, val procedure: String, val historical: Boolean, val page: String)
fun loadBaalShem(ctx: android.content.Context): List<BsUse> = runCatching {
    val a = org.json.JSONObject(ctx.assets.open("baalshem_psalm_uses.json").bufferedReader().readText()).getJSONArray("uses")
    (0 until a.length()).map { a.getJSONObject(it) }.map { BsUse(it.getInt("psalm"), it.getString("purpose"), it.optString("holy_name"), it.optString("name_letters_from"), it.optString("procedure"), it.optBoolean("historical_only"), it.optString("page")) }
}.getOrDefault(emptyList())

/** Salomo Baal-Shem's uses of a psalm, with the holy name drawn from its verses (paraphrased; methods aimed at others withheld). */
@Composable
fun BaalShemUses(n: Int) {
    val ctx = LocalContext.current
    val u = remember(n) { loadBaalShem(ctx).filter { it.psalm == n } }
    if (u.isEmpty()) return
    Section("Magical uses (Baal-Shem, Qabalistic Magic)") {
        u.forEach { x ->
            Text(x.purpose + if (x.historical) "  (historical only: method withheld)" else "", color = Gold, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp))
            if (x.holyName.isNotBlank()) KV("Holy name", x.holyName + if (x.letters.isNotBlank()) " (letters from ${x.letters})" else "")
            if (x.procedure.isNotBlank()) Text(x.procedure, fontSize = 14.sp, color = Ink, modifier = Modifier.padding(start = 8.dp, top = 2.dp))
            KV("Page", x.page)
        }
        Text("Paraphrased from Baal-Shem (2011, in copyright).", fontSize = 12.sp, color = Dim)
    }
}

/** Find psalms by purpose across Swart and Baal-Shem. */
@Composable
fun PsalmFinder(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val bs = remember { loadBaalShem(ctx) }
    val sw = remember { runCatching { val a = org.json.JSONObject(ctx.assets.open("swart_psalm_uses.json").bufferedReader().readText()).getJSONArray("psalms")
        (0 until a.length()).map { a.getJSONObject(it) }.flatMap { p -> val l = p.optJSONArray("uses") ?: JSONArray(); (0 until l.length()).map { Triple(p.optInt("psalm"), l.getJSONObject(it).optString("purpose"), l.getJSONObject(it).optBoolean("historical_only")) } } }.getOrDefault(emptyList()) }
    var q by rememberSaveable { mutableStateOf("") }
    val hits = remember(q) { if (q.length < 3) emptyList() else (bs.map { Triple(it.psalm, it.purpose, "Baal-Shem p. ${it.page}" + if (it.historical) " · historical only" else "") } +
        sw.map { Triple(it.first, it.second, "Swart" + if (it.third) " · historical only" else "") }).filter { it.second.contains(q, true) }.sortedBy { it.first } }
    androidx.compose.foundation.lazy.LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Psalm finder", "Search ${bs.size + sw.size} uses by purpose (Swart, Baal-Shem)", Gold, onBack) }
        item { androidx.compose.material3.OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(12.dp), label = { Text("Purpose, e.g. travel, sleep, protection") }, singleLine = true) }
        item { Text(if (q.length < 3) "Type at least three letters." else "${hits.size} uses in ${hits.map { it.first }.toSet().size} psalms", Modifier.padding(horizontal = 16.dp), fontSize = 12.sp, color = Dim) }
        items(hits.size) { i -> val h = hits[i]; Column(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
            Text("Psalm ${h.first}: ${h.second}", fontSize = 14.sp); Text(h.third, fontSize = 12.sp, color = Dim) } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun UsesSection(uses: org.json.JSONObject) {
    Section("Magical uses (Swart" + (uses.optString("section").takeIf { it.isNotBlank() }?.let { ", $it" } ?: "") + ")") {
        val list = uses.optJSONArray("uses") ?: JSONArray()
        for (i in 0 until list.length()) { val u = list.getJSONObject(i)
            Text(u.optString("purpose") + if (u.optBoolean("historical_only")) "  (historical only: method withheld)" else "", color = Gold, fontSize = 15.sp, modifier = Modifier.padding(top = 8.dp))
            u.optJSONArray("verses")?.takeIf { it.length() > 0 }?.let { v -> KV("Verses", (0 until v.length()).joinToString(", ") { v.get(it).toString() }) }
            u.optJSONArray("method")?.let { m -> for (k in 0 until m.length()) Text("${k + 1}. ${m.getString(k)}", fontSize = 14.sp, color = Ink, modifier = Modifier.padding(start = 8.dp, top = 2.dp)) }
            listOf("divine_name" to "Divine name", "timing" to "Timing", "source_cited" to "Source cited", "page" to "Page").forEach { (k, l) -> u.opt(k)?.toString()?.takeIf { it.isNotBlank() && it != "null" }?.let { KV(l, it) } }
            Regex("pdf\\D*(\\d+)").find(u.optString("page"))?.groupValues?.get(1)?.toIntOrNull()?.let { pg -> val part = uses.optString("record").ifBlank { "ARCHIVE-UPLD-2026C-0" + (u.optString("part").ifBlank { "1" }) }
                OpenMyCopy(part, "Swart, Book of Magical Psalms", pg) }
            u.optJSONArray("angels")?.takeIf { it.length() > 0 }?.let { a -> KV("Angels", (0 until a.length()).joinToString(", ") { a.getString(it) }) }
        }
        uses.optJSONArray("index_topics")?.takeIf { it.length() > 0 }?.let { t -> KV("Swart's index", (0 until t.length()).joinToString(" · ") { t.getString(it) }) }
        uses.optString("notes").takeIf { it.isNotBlank() }?.let { Text(it, fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 6.dp)) }
        Text("Paraphrased from Swart (in copyright); his verse numbers follow the Hebrew and can be one ahead of the KJV. Open your own copy at the page for his full text.", fontSize = 12.sp, color = Dim)
    }
}
