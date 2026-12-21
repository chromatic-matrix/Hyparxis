package net.magnum.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb

/**
 * Florilegium Divinum: the prayers, hymns and rites of the library gathered by devotional purpose (the owner's
 * twenty divisions plus the hymns). Grouping is by the words in each rite's own name and record, an index made by the
 * app, not a classification any source makes; each rite opens in full with its sources.
 */
object Florilegium {
    data class Division(val latin: String, val english: String, val words: List<String>, val n: Int)
    val DIVISIONS = listOf(
        Division("Consecratio", "Consecration of the circle and the instruments", listOf("consecrat", "hallow", "blessing of"), 7),
        Division("Purificatio", "Purification of the operator and the place", listOf("purif", "cleans", "lustra", "ablution", "aspers", "exorcism of water"), 6),
        Division("Protectio", "Protective prayers and traditional boundaries", listOf("protect", "banish", "defen", "ward off"), 5),
        Division("Fortitudo", "Courage, resilience and discipline", listOf("courage", "fortitude", "strength", "victory"), 5),
        Division("Sanatio", "Healing petitions and restoration", listOf("heal", "health", "sickness", "disease", "cure"), 6),
        Division("Prosperitas", "Provision, work and prosperity", listOf("prosper", "wealth", "money", "fortune", "riches", "business"), 4),
        Division("Sapientia", "Wisdom, knowledge and study", listOf("wisdom", "knowledge", "understanding"), 8),
        Division("Discretio", "Discernment and sound judgement", listOf("discern", "counsel", "truth"), 8),
        Division("Memoria", "Memory, learning and comprehension", listOf("memory", "remember", "notoria", "learning"), 8),
        Division("Concentratio", "Attention, focus and meditation", listOf("meditat", "concentrat", "contemplat", "attention"), 9),
        Division("Illuminatio", "Insight and contemplation", listOf("illumin", "enlighten", "vision"), 6),
        Division("Invocatio", "Divine and angelic invocations", listOf("invocat", "invoke", "adoration"), 7),
        Division("Hymni", "Hymns: Orphic, Hermetic, planetary, the Psalms", listOf("hymn", "psalm", "orphic"), 7),
        Division("Gratia", "Gratitude and blessing", listOf("thanks", "gratitude", "praise"), 6),
        Division("Pax", "Peace, harmony and equilibrium", listOf("peace", "harmony", "concord"), 7),
        Division("Libertas", "Liberation from harmful habits", listOf("deliver", "liberat", "free from", "release"), 5),
        Division("Justitia", "Justice and ethical responsibility", listOf("justice", "lawsuit", "court", "judgment"), 4),
        Division("Reconciliatio", "Forgiveness and reconciliation", listOf("reconcil", "forgiv", "pardon", "enmit"), 6),
        Division("Custodia", "Guardians and protective devotion", listOf("guardian", "holy guardian", "keeper"), 4),
        Division("Clausura", "Safe completion and closing", listOf("license to depart", "licence to depart", "closing", "dismiss"), 3),
    )
}

@Composable
fun FlorilegiumScreen(core: CoreDb, accent: Color, onBack: () -> Unit, onPraesidium: () -> Unit = {}) {
    var div by rememberSaveable { mutableStateOf<String?>(null) }
    var rite by rememberSaveable { mutableStateOf<String?>(null) }
    rite?.let { id -> BackHandler { rite = null }; RitualDetail(core, id, { rite = null }) { rite = it }; return }
    val d = Florilegium.DIVISIONS.firstOrNull { it.latin == div }
    if (d != null) {
        BackHandler { div = null }
        val flagCtx = androidx.compose.ui.platform.LocalContext.current   // flagged workings follow the shared switch (audit D-03)
        val list by produceState<List<net.magnum.core.Ritual>?>(null, d) { value = withContext(Dispatchers.IO) { runCatching {
            net.magnum.core.RiteFlags.visible(core.ritualsMatching(d.words), net.magnum.core.RiteFlags.showFlagged(flagCtx)) }.getOrDefault(emptyList()) } }
        // the timing score for this hour, the same as the rites list (planet of hour and day, the Moon, void of course, transits)
        val scores by produceState<Map<String, net.magnum.core.RitualTiming.Score>>(emptyMap(), list) { val l = list ?: return@produceState
            value = withContext(Dispatchers.Default) { runCatching { val sky = net.magnum.core.RitualTiming.skyAt(net.magnum.core.AstroEngine(), java.time.ZonedDateTime.now(net.magnum.core.Settings.current.zone))
                l.associate { r -> r.id to net.magnum.core.RitualTiming.score(r.name, r.family, r.record?.optString("timing")?.ifBlank { null } ?: r.timing, r.record?.optString("objective") ?: "", sky) } }.getOrDefault(emptyMap()) } }
        val praes by produceState<List<String>>(emptyList(), d) { value = if (d.latin != "Protectio") emptyList() else withContext(Dispatchers.IO) {
            runCatching { core.bookTables(PRAESIDIUM_ID).firstOrNull { it.title.contains("method", true) }?.rows?.mapNotNull { it.firstOrNull() } }.getOrNull() ?: emptyList() } }
        LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
            item { TopBar(d.latin, d.english, accent) { div = null } }
            item { Text("Gathered by the words ${d.words.joinToString(", ") { "“$it”" }} in each rite's name and record (the app's index, not a source's own grouping).",
                Modifier.padding(horizontal = 16.dp), fontSize = 12.sp, color = Soft) }
            val l = list
            if (l == null) item { Text("Gathering…", Modifier.padding(16.dp), color = Dim) }
            else if (l.isEmpty()) item { Column { EmptyEmblem(); Text("Nothing in the library matches yet.", Modifier.padding(16.dp), color = Dim) } }
            else items(l, key = { it.id }) { r -> Row(Modifier.fillMaxWidth().clickable { rite = r.id }.padding(horizontal = 16.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) { Text(r.name, color = Ink, fontSize = 15.sp); Text(RitualTaxonomyLabel(r.family), color = Soft, fontSize = 12.sp, maxLines = 1) }
                scores[r.id]?.let { ScoreBadge(it) } } }
            if (praes.isNotEmpty()) item { PortalGallery("From the Praesidium handbook", listOf(
                Portal("Praesidium", "${praes.size} protective methods with their materials, names, timing and pages: " + praes.take(4).joinToString(", ") + "…", "✠", 5, onClick = onPraesidium)), accent) }
            item { Spacer(Modifier.height(24.dp)) }
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Florilegium", "Prayers, hymns and rites gathered by devotional purpose", accent, onBack) }
        item { Text("Twenty divisions and the hymns. Each opens the rites of your library that name that purpose; every rite keeps its sources.",
            Modifier.padding(horizontal = 16.dp, vertical = 4.dp), fontSize = 13.sp, color = Soft) }
        // each division is a doorway (Portals.kt) with its initial at the heart of its star
        item { PortalGallery("", Florilegium.DIVISIONS.map { x -> Portal(x.latin, x.english, x.latin.take(1), x.n.coerceAtLeast(3)) { div = x.latin } }, accent) }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

private fun RitualTaxonomyLabel(family: String): String = net.magnum.core.RitualTaxonomy.baseFamily(family)
