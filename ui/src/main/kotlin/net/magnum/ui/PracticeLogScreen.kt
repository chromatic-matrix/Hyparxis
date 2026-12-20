package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.PracticeEntry
import net.magnum.core.PracticeLog
import net.magnum.core.Settings
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object PracticeLogState { val tick = mutableIntStateOf(0); fun reset() { tick.intValue++ } }

/** A 5-week consistency calendar (today last), each practised day lit in the accent. */
@Composable
fun StreakCalendar(days: Set<LocalDate>, accent: Color, today: LocalDate = LocalDate.now(Settings.current.zone)) {
    val start = today.minusDays(34)
    Column(Modifier.semantics { contentDescription = "Practice calendar, ${days.count { !it.isBefore(start) }} of 35 days" }) {
        (0 until 5).forEach { w -> Row { (0 until 7).forEach { d -> val day = start.plusDays((w * 7 + d).toLong())
            Box(Modifier.padding(2.dp).size(26.dp).clip(RoundedCornerShape(6.dp)).background(when { day in days -> accent; day == today -> accent.copy(alpha = 0.25f); else -> Color(0x22FFFFFF) })) } } }
    }
}

/** Mood or energy, 1 to 5 (null = not recorded). */
@Composable
private fun Scale(label: String, v: Int?, set: (Int?) -> Unit) {
    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Text(label, Modifier.width(118.dp), fontSize = 13.sp)
        (1..5).forEach { n -> FilterChip(v == n, { set(if (v == n) null else n) }, { Text("$n") }, Modifier.padding(end = 3.dp)) } }
}

/** Log a session (sky stamped automatically), see streaks, and close follow-ups with their results. */
@Composable
fun PracticeLogScreen(accent: Color, prefillTitle: String = "", riteId: String? = null, onBack: (() -> Unit)?) {
    val ctx = LocalContext.current
    LockedGate("Your practice journal") {
        var tick by PracticeLogState.tick
        val list = remember(tick) { PracticeLog.all(ctx) }
        val today = LocalDate.now(Settings.current.zone)
        var title by remember { mutableStateOf(prefillTitle) }; var minutes by rememberSaveable { mutableStateOf("") }; var notes by rememberKeptText("draft:journal")   // the entry's notes are a kept draft until logged
        var mb by remember { mutableStateOf<Int?>(null) }; var ma by remember { mutableStateOf<Int?>(null) }; var eb by remember { mutableStateOf<Int?>(null) }; var ea by remember { mutableStateOf<Int?>(null) }
        var follow by remember { mutableStateOf<Int?>(null) }; var saved by rememberSaveable { mutableStateOf("") }; var loggedTitle by rememberSaveable { mutableStateOf("") }
        val fmt = DateTimeFormatter.ofPattern("EEE d MMM h:mm a")
        LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
            item { TopBar("Practice journal", "${list.size} sessions · streak ${PracticeLog.streak(PracticeLog.days(list), today)} days", accent, onBack) }
            item { Section("Consistency, last 5 weeks", accent) { StreakCalendar(PracticeLog.days(list), accent, today) } }
            val due = PracticeLog.followUpsDue(list, today)
            if (due.isNotEmpty()) item { Section("Check-ins due (${due.size})", accent) { due.forEach { e -> var out by remember(e.at, e.checks.size) { mutableStateOf("") }
                val stage = e.nextDueStage(today)
                Text("${e.title} · ${e.at.format(fmt)}" + (stage?.let { " · ${PracticeLog.STAGE_LABEL[it]}" } ?: ""), fontSize = 14.sp)
                e.checks.forEach { (k, v) -> Text("${PracticeLog.STAGE_LABEL[k] ?: k}: $v", fontSize = 12.sp, color = Dim) }
                Row { OutlinedTextField(out, { out = it }, Modifier.weight(1f), label = { Text(if (stage != null) "What have you noticed so far? (signs, dreams, events, changes in yourself)" else "What came of it?") }, singleLine = false)
                    TextButton({ if (out.isNotBlank()) { if (stage != null) { PracticeLog.setCheck(ctx, e.at, stage, out.trim()); if (stage == "30d") PracticeLog.setOutcome(ctx, e.at, out.trim()) } else PracticeLog.setOutcome(ctx, e.at, out.trim()); tick++ } }) { Text("Save") } } } } }
            if (list.size >= 3) item { Section("Patterns", accent) {
                fun summary(groups: Map<String, List<PracticeEntry>>) = (groups.entries.sortedByDescending { it.value.size }.joinToString(" · ") { (k, v) ->
                    val lift = v.mapNotNull { e -> e.moodAfter?.let { a -> e.moodBefore?.let { a - it } } }.takeIf { it.isNotEmpty() }?.average()
                    "$k ${v.size}" + (lift?.let { " (mood %+.1f)".format(it) } ?: "") })
                KV("By day ruler", summary(list.groupBy { it.dayRuler })); KV("By hour", summary(list.groupBy { it.hourRuler })); KV("By Moon phase", summary(list.groupBy { it.moonPhase }))
                KV("By weekday", summary(list.groupBy { it.at.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.ENGLISH) }))
                val res = list.filter { it.outcome.isNotBlank() }; if (res.isNotEmpty()) KV("Results recorded", "${res.size} of ${list.count { it.followUp != null }} followed-up workings")
            } }
            item { Section("Log a session", accent) {
                OutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("Practice or rite") }, singleLine = true)
                OutlinedTextField(minutes, { minutes = it.filter(Char::isDigit).take(3) }, Modifier.fillMaxWidth(), label = { Text("Minutes (optional)") }, singleLine = true)
                Scale("Mood before", mb) { mb = it }; Scale("Mood after", ma) { ma = it }; Scale("Energy before", eb) { eb = it }; Scale("Energy after", ea) { ea = it }
                OutlinedTextField(notes, { notes = it }, Modifier.fillMaxWidth(), label = { Text("Notes, impressions, results") }, minLines = 2)
                Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) { Text("Check in after", fontSize = 13.sp)
                    FilterChip(follow != null, { follow = if (follow == null) 30 else null }, { Text("a day, 3 days, a week and a month") }, Modifier.padding(start = 4.dp)) }
                Button({ if (title.isNotBlank()) { val e = PracticeLog.log(ctx, title.trim(), riteId, minutes.toIntOrNull() ?: 0, mb, ma, eb, ea, notes.trim(), follow)
                    saved = "Logged: hour of ${e.hourRuler}, Moon in ${e.moonSign}."; loggedTitle = e.title; notes = ""; minutes = ""; mb = null; ma = null; eb = null; ea = null; follow = null; tick++ } }) { Text("Log with today's sky") }
                if (saved.isNotBlank()) Text(saved, color = accent, fontSize = 13.sp)
                if (saved.isNotBlank()) AftercareOffer(riteId, loggedTitle, accent, compact = true)
            } }
            items(list, key = { it.at.toString() }) { e -> Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) {
                Text(e.title, color = accent, fontSize = 15.sp)
                Text("${e.at.format(fmt)} · day of ${e.dayRuler}, hour of ${e.hourRuler} · Moon ${e.moonSign}, ${e.moonPhase}, mansion ${e.mansion}" + (if (e.minutes > 0) " · ${e.minutes} min" else ""), fontSize = 12.sp, color = Dim)
                listOfNotNull(e.moodBefore?.let { "mood $it→${e.moodAfter ?: "?"}" }, e.energyBefore?.let { "energy $it→${e.energyAfter ?: "?"}" }).takeIf { it.isNotEmpty() }?.let { Text(it.joinToString(" · "), fontSize = 12.sp) }
                if (e.notes.isNotBlank()) Text(e.notes, fontSize = 13.sp)
                e.checks.toSortedMap(compareBy { k -> PracticeLog.STAGES.indexOfFirst { it.first == k } }).forEach { (k, v) -> Text("${PracticeLog.STAGE_LABEL[k] ?: k}: $v", fontSize = 12.sp) }
                if (e.outcome.isNotBlank()) Text("Result: ${e.outcome}", fontSize = 13.sp, color = accent)
                else e.followUp?.let { Text("Follow up ${it.format(DateTimeFormatter.ofPattern("d MMM"))}", fontSize = 12.sp, color = Dim) }
                TextButton({ PracticeLog.delete(ctx, e.at); tick++; UndoState.offer { PracticeLog.restore(ctx, e); PracticeLogState.tick.intValue++ } }) { Text("Delete", color = Dim, fontSize = 12.sp) }
            } }
            if (list.isEmpty()) item { EmptyLine("No sessions logged yet. Fill in the form above and tap \"Log with today's sky\".") }
            item { Spacer(Modifier.height(32.dp)) }
        }
    }
}
