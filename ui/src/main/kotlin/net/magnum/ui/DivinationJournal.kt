package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.LedgerEntry
import net.magnum.core.UserDb

/** Every divination saved on this phone (Tarot, oracle decks, geomancy, I Ching, runes, scrying) in one place: filter, search, record what came of it, compare two. */
object DivinationJournal {
    val KINDS = listOf("Tarot", "Oracle", "Geomancy", "I Ching", "Runes", "Scrying")
    fun entries(all: List<LedgerEntry>, kind: String?, query: String): List<LedgerEntry> = all.filter { it.kind in KINDS && (kind == null || it.kind == kind) }
        .filter { e -> query.isBlank() || listOf(e.title, e.intent, e.notes, e.outcome).any { it.contains(query.trim(), true) } }
    /** Lines the two entries have in common (cards, runes, figures or hexagram lines named alike). */
    fun shared(a: LedgerEntry, b: LedgerEntry): List<String> { fun items(e: LedgerEntry) = (e.title + "\n" + e.notes).split('\n', '·', ';', ',').map { it.replace(Regex("^\\s*\\d+\\.\\s*[^:]*:\\s*"), "").trim() }.filter { it.length in 3..60 }.toSet()
        return (items(a) intersect items(b)).sorted() }
}

@Composable
fun DivinationJournalScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current; val db = remember { UserDb(ctx) }
    var tick by remember { mutableIntStateOf(0) }
    var kind by remember { mutableStateOf<String?>(null) }; var q by rememberSaveable { mutableStateOf("") }
    var open by remember { mutableStateOf<LedgerEntry?>(null) }; var sel by remember { mutableStateOf(listOf<Long>()) }
    var comparing by rememberSaveable { mutableStateOf(false) }
    val all = remember(tick) { db.list() }
    val list = DivinationJournal.entries(all, kind, q)
    if (comparing && sel.size == 2) { val a = all.first { it.id == sel[0] }; val b = all.first { it.id == sel[1] }
        LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
            item { TopBar("Compare", "${a.at} · ${b.at}", accent) { comparing = false } }
            item { Section("In both", accent) { Text(DivinationJournal.shared(a, b).ifEmpty { listOf("Nothing named alike") }.joinToString("\n"), fontSize = 13.sp) } }
            listOf(a, b).forEach { e -> item { Section("${e.kind} · ${e.at}", accent) { Text(e.title, color = accent); if (e.intent.isNotBlank()) Text(e.intent, fontSize = 12.sp, color = Dim)
                Text(e.notes, fontSize = 13.sp); if (e.outcome.isNotBlank()) Text("What came of it: ${e.outcome}", fontSize = 13.sp, color = accent) } } }
        }; return }
    val audit = remember { net.magnum.core.DivinationAudit.Store(ctx) }
    val marks = remember(tick) { audit.all().associateBy { it.entryId } }
    open?.let { e -> var out by remember(e.id) { mutableStateOf(e.outcome) }
        val m0 = marks[e.id]; var due by remember(e.id) { mutableStateOf(m0?.due) }; var v by remember(e.id) { mutableStateOf(m0?.verdict) }
        val start = remember(e.id) { runCatching { java.time.LocalDate.parse(e.at.take(10)) }.getOrDefault(java.time.LocalDate.now()) }
        AlertDialog({ open = null }, title = { Text("${e.kind} · ${e.at}") }, text = { LazyColumn(state = net.magnum.ui.rememberKeptListState()) { item {
            Text(e.title, color = accent); if (e.intent.isNotBlank()) Text("Question: ${e.intent}", fontSize = 13.sp); Text(e.notes, fontSize = 13.sp, modifier = Modifier.padding(vertical = 8.dp))
            OutlinedTextField(out, { out = it }, Modifier.fillMaxWidth(), label = { Text("What came of it") }, minLines = 3)
            Text("Should have shown itself by: ${due ?: "no window set"}", Modifier.padding(top = 8.dp), fontSize = 12.sp)
            @OptIn(ExperimentalLayoutApi::class) FlowRow { listOf(30L, 60L, 90L).forEach { n -> FilterChip(due == start.plusDays(n), { due = start.plusDays(n) }, { Text("$n days") }, Modifier.padding(2.dp)) }
                FilterChip(due == null, { due = null }, { Text("None") }, Modifier.padding(2.dp)) }
            Text("Verdict", fontSize = 12.sp)
            @OptIn(ExperimentalLayoutApi::class) FlowRow { net.magnum.core.DivinationAudit.Verdict.values().forEach { x -> FilterChip(v == x, { v = if (v == x) null else x }, { Text(x.label) }, Modifier.padding(2.dp)) } }
        } } },
            confirmButton = { TextButton({ db.setOutcome(e.id, out); if (due == null && v == null) audit.remove(e.id) else audit.set(net.magnum.core.DivinationAudit.Mark(e.id, due, v)); open = null; tick++ }) { Text("Save") } },
            dismissButton = { TextButton({ open = null }) { Text("Close") } }) }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Divination journal", "${list.size} of ${all.count { it.kind in DivinationJournal.KINDS }} readings", accent, onBack) }
        item { val today = java.time.LocalDate.now(); val byId = all.associateBy { it.id }
            val dueNow = net.magnum.core.DivinationAudit.due(marks.values.toList(), today)
            val scores = DivinationJournal.KINDS.map { k -> net.magnum.core.DivinationAudit.score(k, marks.values.filter { byId[it.entryId]?.kind == k }) }.filter { it.judged + it.waiting > 0 }
            if (scores.isNotEmpty() || dueNow.isNotEmpty()) Section("How often your readings came true", accent) {
                scores.forEach { s -> Text("${s.kind}: " + (s.accuracy?.let { "%.0f%% right".format(it * 100) } ?: "nothing judged yet") + " · ${s.yes} yes, ${s.partly} partly, ${s.no} no" + (if (s.waiting > 0) " · ${s.waiting} waiting" else ""), fontSize = 13.sp) }
                dueNow.forEach { m -> byId[m.entryId]?.let { e -> Text("Due for a verdict: ${e.kind} · ${e.at} · ${e.title}", Modifier.clickable { open = e }.padding(vertical = 3.dp), fontSize = 12.sp, color = accent) } }
                Text("You judge each reading when its window closes; partly counts as half. Set a window when you save the outcome.", fontSize = 12.sp, color = Dim)
            } }
        item { Column(Modifier.padding(horizontal = 12.dp)) {
            @OptIn(ExperimentalLayoutApi::class) FlowRow { FilterChip(kind == null, { kind = null }, { Text("All") }, Modifier.padding(2.dp))
                DivinationJournal.KINDS.forEach { k -> FilterChip(kind == k, { kind = k }, { Text(k) }, Modifier.padding(2.dp)) } }
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), label = { Text("Search (a card, a rune, a word in your notes)") }, singleLine = true, trailingIcon = { ClearButton(q) { q = "" } })
            RememberSearch("divination", q); SearchHistoryChips("divination", q.isEmpty()) { q = it }
            Text("Tap a reading to add what came of it. Tick two to compare.", fontSize = 12.sp, color = Dim)
            if (sel.size == 2) Button({ comparing = true }) { Text("Compare the two") } } }
        if (list.isEmpty()) item { EmptyLine(if (q.isNotBlank() || kind != null) "No reading matches. Clear the search or choose \"All\"." else "No readings yet. Readings you save in Tarot, Spreads, Geomancy, I Ching, Runes or Scrying appear here.") }
        items(list.size, key = { list[it].id }) { i -> val e = list[i]
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(e.id in sel, { v -> sel = if (v) (sel + e.id).takeLast(2) else sel - e.id })
                Column(Modifier.weight(1f).clickable { open = e }.padding(vertical = 6.dp)) {
                    Text("${e.kind} · ${e.at} · ${e.title}", fontSize = 13.sp, maxLines = 1)
                    if (e.intent.isNotBlank()) Text(e.intent, fontSize = 12.sp, color = Dim, maxLines = 1)
                    if (e.outcome.isNotBlank()) Text("✓ ${e.outcome}", fontSize = 12.sp, color = accent, maxLines = 1) } } }
    }
}
