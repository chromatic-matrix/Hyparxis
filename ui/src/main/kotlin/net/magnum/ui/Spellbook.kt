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
import androidx.compose.material3.AssistChip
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.CoreDb
import net.magnum.core.RitualTiming
import net.magnum.core.Settings
import java.time.ZonedDateTime

/** Judika Illes, Encyclopedia of 5,000 Spells (2009; in copyright): each spell's name, purpose, materials and an own-words summary. */
const val SPELLS_ID = "ARCHIVE-BOOK-REF-0010"

data class Spell(val name: String, val chapter: String, val purpose: String, val tradition: String, val materials: List<String>, val timing: String,
                 val method: String, val summary: String, val page: String, val withheld: Boolean)

fun spells(t: CoreDb.BookTable): List<Spell> {
    fun i(n: String) = t.cols.indexOfFirst { it.equals(n, true) }
    val ix = listOf("name", "chapter", "purpose", "tradition", "materials", "timing", "method", "summary", "page", "withheld").map { i(it) }
    fun c(r: List<String>, k: Int) = if (k in r.indices) r[k].trim() else ""
    return t.rows.map { r -> Spell(c(r, ix[0]), c(r, ix[1]), c(r, ix[2]), c(r, ix[3]).takeUnless { it.startsWith("modern/not", true) } ?: "",
        c(r, ix[4]).split(';').map { it.trim() }.filter { it.isNotBlank() }, c(r, ix[5]).takeUnless { it.equals("not stated", true) } ?: "",
        c(r, ix[6]), c(r, ix[7]), c(r, ix[8]), c(r, ix[9]).isNotBlank()) }.filter { it.name.isNotBlank() }
}

/**
 * Formularium: the spellbook room of the Workshop. Every spell the readers have recorded from Illes' encyclopedia, by
 * chapter, searchable by name, need, material or tradition, each with the timing score for this hour (the same score as
 * the rites). Spells that would harm or coerce someone, or that need a dangerous step, are listed by name and page only.
 */
@Composable
fun SpellbookScreen(accent: Color = Color(0xFFD9B45A), onBack: () -> Unit) {
    BackHandler(onBack = onBack)
    val ctx = LocalContext.current
    val all by produceState<List<Spell>?>(null) { value = withContext(Dispatchers.IO) { runCatching {
        CoreDb.get(ctx).bookTables(SPELLS_ID).firstOrNull { it.title == "Spells" }?.let { spells(it) } ?: emptyList() }.getOrDefault(emptyList()) } }
    /** Material (lower case) -> the caution the book or our reader recorded for it ("none stated" left out). */
    val cautions by produceState<Map<String, String>>(emptyMap()) { value = withContext(Dispatchers.IO) { runCatching {
        val t = CoreDb.get(ctx).bookTables(SPELLS_ID).firstOrNull { it.title == "Materials index" } ?: return@runCatching emptyMap()
        val im = t.cols.indexOfFirst { it.equals("material", true) }; val ic = t.cols.indexOfFirst { it.equals("cautions", true) }
        if (im < 0 || ic < 0) emptyMap() else t.rows.mapNotNull { r -> val m = r.getOrNull(im)?.trim()?.lowercase(); val c = r.getOrNull(ic)?.trim()
            if (m.isNullOrBlank() || c.isNullOrBlank() || c.equals("none stated", true) || c.equals("none", true)) null else m to c }.toMap()
    }.getOrDefault(emptyMap()) } }
    // flagged workings (harm, binding, compelling; tools/gen_flags.py, audit D-03): listed only while the shared switch is on, with the warning
    val flags by produceState<Map<String, String>>(emptyMap()) { value = withContext(Dispatchers.IO) { runCatching { CoreDb.get(ctx).flaggedItems("spell") }.getOrDefault(emptyMap()) } }
    var showFlagged by remember { mutableStateOf(net.magnum.core.RiteFlags.showFlagged(ctx)) }
    fun flagOf(s: Spell): String? = flags[net.magnum.core.RiteFlags.spellKey(s.name, s.page)]
    val sky by produceState<RitualTiming.Sky?>(null) { value = withContext(Dispatchers.Default) { runCatching { RitualTiming.skyAt(AstroEngine(), ZonedDateTime.now(Settings.current.zone)) }.getOrNull() } }
    var q by rememberSaveable { mutableStateOf("") }
    var chapter by rememberSaveable { mutableStateOf<String?>(null) }
    var best by rememberSaveable { mutableStateOf(false) }
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var hideLeftOut by rememberSaveable { mutableStateOf(false) }
    val chapters = remember(all) { all?.groupingBy { it.chapter }?.eachCount()?.toList() ?: emptyList() }
    val hiddenFlagged = remember(all, flags, showFlagged) { if (showFlagged) 0 else all?.count { flagOf(it) != null } ?: 0 }
    val shown = remember(all, q, chapter, hideLeftOut, flags, showFlagged) { all?.filter { s -> (chapter == null || s.chapter == chapter) && !(hideLeftOut && s.withheld) && (showFlagged || flagOf(s) == null) &&
        (q.isBlank() || s.name.contains(q, true) || s.purpose.contains(q, true) || s.tradition.contains(q, true) || s.materials.any { it.contains(q, true) }) } ?: emptyList() }
    val scores = remember(shown, sky) { val s = sky ?: return@remember emptyMap<String, RitualTiming.Score>()
        shown.take(400).associate { sp -> (sp.name + sp.page) to RitualTiming.score(sp.name, sp.chapter, sp.timing, sp.purpose, s) } }
    val ordered = if (best) shown.sortedByDescending { if (flagOf(it) != null) Int.MIN_VALUE else scores[it.name + it.page]?.total ?: 0 } else shown   // a flagged spell is never ranked first
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Formularium", "The spellbook · Illes, 5,000 Spells · ${all?.size ?: "…"} spells in ${chapters.size} chapters", onBack = onBack) }
        item {
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp).clip(RoundedCornerShape(topStart = 70.dp, topEnd = 70.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                .background(Brush.verticalGradient(listOf(Color(0xFF3A2A12), Obsidian))).damask(accent, 0.07f, 30f)
                .border(1.5.dp, Brush.verticalGradient(listOf(accent, accent.copy(alpha = 0.2f))), RoundedCornerShape(topStart = 70.dp, topEnd = 70.dp, bottomStart = 10.dp, bottomEnd = 10.dp))
                .padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Canvas(Modifier.size(80.dp)) { sigilMedallion(8, "✶", accent) }
                Text("FORMULARIUM · THE SPELLBOOK", Modifier.padding(top = 8.dp), color = accent, fontFamily = TitleFont, fontSize = 15.sp, letterSpacing = 3.sp)
                Text("Each spell's purpose, materials, tradition and timing as the book gives them, and a one-line summary in our words. Read the full spell in your copy at the page given.",
                    color = Soft, fontSize = 12.sp, fontFamily = BookFont, textAlign = TextAlign.Center)
            }
        }
        item { SourceBadge("J. Illes, Encyclopedia of 5,000 Spells (2009)", "", "extracted facts, private study", accent) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), label = { Text("A need, a material or a tradition (rosemary, protection, Hoodoo…)") }, singleLine = true) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FilterChip(best, { best = !best }, { Text("✦ Best now first") })
            FilterChip(hideLeftOut, { hideLeftOut = !hideLeftOut }, { Text("Hide left-out") }) } }
        item { Column { Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Show flagged workings (harm, binding, compelling)", Modifier.weight(1f), color = Soft, fontSize = 13.sp)
            androidx.compose.material3.Switch(showFlagged, { showFlagged = it; net.magnum.core.RiteFlags.setShowFlagged(ctx, it) }) }
            Text(if (showFlagged) net.magnum.core.RiteFlags.WARNING else "$hiddenFlagged flagged workings are hidden. Turn the switch on to see them.",
                Modifier.padding(horizontal = 16.dp), color = if (showFlagged) WarnRed else Dim, fontSize = 12.sp) } }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            chapters.forEach { (c, n) -> FilterChip(chapter == c, { chapter = if (chapter == c) null else c }, { Text("${c.removeSuffix(" Spells")} · $n") }) } } }
        val a = all
        if (a == null) { item { Text("Opening the spellbook…", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        if (a.isEmpty()) { item { EmptyEmblem() }; item { Text("The spellbook is not in this build's database yet.", Modifier.padding(16.dp), color = Dim) }; return@LazyColumn }
        item { Text("${shown.size} SPELLS", Modifier.padding(start = 16.dp, top = 6.dp), color = accent, fontFamily = TitleFont, fontSize = 12.sp, letterSpacing = 2.sp) }
        items(ordered.take(400), key = { it.name + it.page + it.chapter }) { s ->
            val id = s.name + s.page; val isOpen = open == id; val shape = RoundedCornerShape(14.dp)
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(shape).background(Brush.horizontalGradient(listOf(Color(0xFF2A1F12).copy(alpha = 0.8f), Panel)))
                .border(1.dp, Brush.horizontalGradient(listOf(accent.copy(alpha = if (s.withheld) 0.2f else 0.55f), Color.Transparent)), shape)
                .clickable { open = if (isOpen) null else id }.padding(12.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(s.name, color = if (s.withheld) Soft else Ink, fontFamily = TitleFont, fontSize = 15.sp)
                        Text(listOf(s.chapter.removeSuffix(" Spells"), s.tradition).filter { it.isNotBlank() }.joinToString(" · "), color = Dim, fontSize = 12.sp, fontStyle = FontStyle.Italic)
                    }
                    if (!s.withheld) scores[id]?.let { ScoreBadge(it) }
                    Text("p. ${s.page}", color = Dim, fontSize = 12.sp)
                }
                flagOf(s)?.let { why -> Text("Flagged working: $why.", color = WarnRed, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)) }
                if (s.withheld) Text("Left out here: it would harm or coerce someone, or needs a dangerous step. See your copy if you study it.", color = Dim, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp))
                else {
                    if (s.purpose.isNotBlank()) Text("For: " + s.purpose, color = Ink, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
                    if (isOpen) {
                        if (s.summary.isNotBlank()) Text(s.summary, color = Ink, fontSize = 14.sp, fontFamily = BookFont, modifier = Modifier.padding(top = 4.dp))
                        if (s.materials.isNotEmpty()) {
                            Text("MATERIALS · tap one to find every spell that uses it", Modifier.padding(top = 6.dp), color = accent, fontSize = 12.sp, letterSpacing = 1.sp)
                            Row(Modifier.horizontalScroll(rememberScrollState()).padding(top = 2.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                s.materials.forEach { m -> val warn = cautions[m.trim().lowercase()] != null
                                    AssistChip({ q = m.trim(); chapter = null; open = null }, { Text((if (warn) "⚠ " else "") + m.trim(), fontSize = 12.sp) }) } }
                            s.materials.mapNotNull { m -> cautions[m.trim().lowercase()]?.let { m.trim() to it } }.forEach { (m, c) ->
                                Text("⚠ $m: $c", color = Color(0xFFE0A060), fontSize = 12.sp) }
                        }
                        if (s.timing.isNotBlank()) KV("Timing", s.timing)
                        if (s.method.isNotBlank()) KV("Method", s.method)
                        scores[id]?.let { sc -> sc.reasons.take(3).forEach { r -> Text((if (r.good == true) "+ " else if (r.good == false) "− " else "· ") + r.text, fontSize = 12.sp, color = Dim) } }
                    }
                }
            }
        }
        if (shown.size > 400) item { Text("Showing 400 of ${shown.size}; narrow the search.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp) }
        item { Spacer(Modifier.height(32.dp)) }
    }
}
