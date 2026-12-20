package net.magnum.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

data class SourceVariant(val book: String, val claim: String, val verified: String, val pages: String, val a: String, val b: String, val witness: String, val note: String)
fun loadVariants(ctx: android.content.Context): List<SourceVariant> = runCatching {
    val a = JSONObject(ctx.assets.open("source_variants.json").bufferedReader().use { it.readText() }).getJSONArray("variants")
    (0 until a.length()).map { a.getJSONObject(it) }.map { SourceVariant(it.optString("book"), it.optString("claim"), it.optString("verified"), it.optString("pages"),
        it.optString("version_a"), it.optString("version_b"), it.optString("witness"), it.optString("recommendation")) }
}.getOrDefault(emptyList())

/** Verified disagreements inside or between sources, shown both ways (neither silently chosen). */
@Composable
fun VariantsScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val v = remember { loadVariants(ctx) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Both versions", "Verified disagreements in your books, shown side by side", accent, onBack) }
        if (v.isEmpty()) item { Section("None yet", accent) { Text("No verified disagreements in this build.") } }
        items(v) { x -> Section(x.claim.removePrefix("(").substringAfter(") ").ifBlank { x.claim }, accent) {
            KV("Version A", x.a); KV("Version B", x.b); KV("Pages", x.pages); KV("Verified", x.verified)
            if (x.witness.isNotBlank()) KV("Witness checked", x.witness.take(300))
            Text("Book: ${x.book}", fontSize = 12.sp, color = Dim)
        } }
        item { Text("Each disagreement was checked against the book's own pages and, where a copy exists locally, an older witness. Neither version is chosen for you.", Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
