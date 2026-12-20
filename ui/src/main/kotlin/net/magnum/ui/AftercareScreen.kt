package net.magnum.ui

import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Aftercare
import net.magnum.core.Settings
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** [pending]: plan keys offered for the rite just logged (set by the ritual player before it opens this screen). */
object AftercareState { val open = mutableStateOf(false); val pending = mutableStateOf<List<String>>(emptyList()); val tick = mutableIntStateOf(0) }

/** The rests started, kept on this phone (store "aftercare"). */
object AftercareStore {
    private fun p(ctx: Context) = ctx.getSharedPreferences("aftercare", Context.MODE_PRIVATE)
    fun all(ctx: Context) = p(ctx).all.values.mapNotNull { (it as? String)?.let(Aftercare::decode) }.sortedBy { it.until }
    fun add(ctx: Context, r: Aftercare.Resting) { p(ctx).edit().putString(r.id, Aftercare.encode(r)).apply(); AftercareState.tick.intValue++ }
    fun remove(ctx: Context, id: String) { p(ctx).edit().remove(id).apply(); AftercareState.tick.intValue++ }
}

private val AcWarn = Color(0xFFE0A070)
private fun lengthOf(r: Aftercare.Rest) = when { r.lunarCycles > 0 -> "one lunar cycle"; r.months > 0 -> "${r.months} month${if (r.months > 1) "s" else ""}"
    r.hours % 24 == 0L -> "${r.hours / 24} day${if (r.hours / 24 > 1) "s" else ""}"; else -> "${r.hours} hour${if (r.hours > 1) "s" else ""}" }
private fun left(now: ZonedDateTime, t: ZonedDateTime): String { val d = Duration.between(now, t).coerceAtLeast(Duration.ZERO)
    return if (d.toDays() >= 1) "${d.toDays()} d ${d.toHours() % 24} h left" else "${d.toHours()} h ${d.toMinutes() % 60} min left" }

/** One book's aftercare for a rite: start its rests, read its warning signs (a checklist for this sitting), what to do if they appear. */
@Composable
fun AftercarePlanCard(p: Aftercare.Plan, accent: Color) {
    val ctx = LocalContext.current; var started by remember(p.key) { mutableStateOf("") }
    Section(p.rite, accent, Modifier.semantics { contentDescription = "Aftercare ${p.rite}" }) {
        Text(p.book, fontSize = 12.sp, color = Dim)
        p.rests.forEach { r -> Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text("${r.label}: ${lengthOf(r)}", fontSize = 14.sp); Text("p. ${r.page}", fontSize = 12.sp, color = Dim) }
            TextButton({ val now = ZonedDateTime.now(Settings.current.zone); val x = runCatching { Aftercare.start(p, r, now) }.getOrNull()
                if (x != null) { AftercareStore.add(ctx, x); started = "Resting until ${x.until.format(DateTimeFormatter.ofPattern("EEE d MMM, h:mm a"))}: ${r.label.lowercase()}." } }) { Text("Start") } } }
        if (started.isNotBlank()) Text(started, fontSize = 13.sp, color = accent)
        if (p.signs.isNotEmpty()) { Text("Warning signs (p. ${p.signsPage})", Modifier.padding(top = 8.dp), fontSize = 13.sp, color = accent)
            p.signs.forEach { s -> var c by remember(p.key, s) { mutableStateOf(false) }
                Row(verticalAlignment = Alignment.CenterVertically) { Checkbox(c, { c = it }); Text(s, fontSize = 13.sp) } } }
        if (p.ifSigns.isNotEmpty()) { Text(if (p.signs.isNotEmpty()) "If they appear" else "Afterwards", Modifier.padding(top = 6.dp), fontSize = 13.sp, color = accent)
            p.ifSigns.forEach { Text(it, fontSize = 13.sp, lineHeight = 18.sp) } }
        p.notes.forEach { Text(it, Modifier.padding(top = 4.dp), fontSize = 12.sp, color = if (it.startsWith("Hazard") || it.startsWith("Record's editorial")) AcWarn else Dim, lineHeight = 16.sp) }
        if (p.signs.isEmpty()) Text("The record gives no warning-sign list for this rite.", fontSize = 12.sp, color = Dim)
    }
}

/** Shown after a rite is logged: the book's aftercare for it, when its source is one of the books that give one. */
@Composable
fun AftercareOffer(riteId: String?, title: String, accent: Color, compact: Boolean = false, onOpen: () -> Unit = {}) {
    val plans = remember(riteId, title) { Aftercare.plansFor(listOfNotNull(Aftercare.archiveOf(riteId)), title) }
    if (plans.isEmpty()) return
    if (compact) TextButton({ AftercareState.pending.value = plans.map { it.key }; AftercareState.open.value = true; onOpen() }) {
        Text("Aftercare from ${plans.first().book}: rest periods and warning signs") }
    else plans.forEach { AftercarePlanCard(it, accent) }
}

/** Resting until: every rest under way, when it ends, and the books' aftercare to start a new one. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AftercareScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current; val tick by AftercareState.tick
    val now = remember(tick) { ZonedDateTime.now(Settings.current.zone) }
    val all = remember(tick) { AftercareStore.all(ctx) }; val active = Aftercare.active(all, now); val ended = all.filter { !it.until.isAfter(now) }.sortedByDescending { it.until }
    val F = remember { DateTimeFormatter.ofPattern("EEE d MMM, h:mm a") }
    var book by rememberSaveable { mutableStateOf(Aftercare.BOOKS.first()) }; var pick by rememberSaveable { mutableStateOf("") }
    val pending = AftercareState.pending.value.mapNotNull(Aftercare::plan)
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Resting until", "Rest periods and warning signs after a rite, from the books", accent, onBack) }
        if (pending.isNotEmpty()) { item { Text("For the rite just logged", Modifier.padding(horizontal = 14.dp, vertical = 4.dp), color = accent, fontSize = 14.sp) }
            items(pending, key = { "p" + it.key }) { AftercarePlanCard(it, accent) }
            item { TextButton({ AftercareState.pending.value = emptyList() }, Modifier.padding(horizontal = 8.dp)) { Text("Done with these") } } }
        item { Section("Resting now (${active.size})", accent) {
            if (active.isEmpty()) Text("No rest under way.", fontSize = 13.sp, color = Dim)
            active.forEach { r -> val p = Aftercare.plan(r.plan)
                Column(Modifier.padding(vertical = 4.dp)) {
                    Text(r.label, fontSize = 15.sp, color = accent)
                    Text("until ${r.until.format(F)} · ${left(now, r.until)}", fontSize = 13.sp)
                    Text((p?.let { "${it.rite} · ${it.book} · " } ?: "") + "p. ${r.page}", fontSize = 12.sp, color = Dim)
                    var sure by remember(r.id) { mutableStateOf(false) }
                    TextButton({ if (sure) AftercareStore.remove(ctx, r.id) else sure = true }) { Text(if (sure) "Tap again to end this rest now" else "End early", color = if (sure) AcWarn else Dim) } } } } }
        if (ended.isNotEmpty()) item { Section("Ended", accent) { ended.take(6).forEach { r -> Row(verticalAlignment = Alignment.CenterVertically) {
            Text("${r.label} · ended ${r.until.format(F)}", Modifier.weight(1f), fontSize = 12.sp, color = Dim); TextButton({ AftercareStore.remove(ctx, r.id) }) { Text("Clear") } } } } }
        item { Column(Modifier.padding(horizontal = 14.dp)) {
            Text("Start from a book", color = accent, fontSize = 14.sp)
            FlowRow { Aftercare.BOOKS.forEach { b -> FilterChip(book == b, { book = b; pick = "" }, { Text(b, fontSize = 12.sp) }, Modifier.padding(2.dp)) } }
            FlowRow { Aftercare.PLANS.filter { it.book == book }.forEach { p -> FilterChip(pick == p.key, { pick = if (pick == p.key) "" else p.key }, { Text(p.rite, fontSize = 12.sp) }, Modifier.padding(2.dp)) } } } }
        Aftercare.plan(pick)?.let { p -> item { AftercarePlanCard(p, accent) } }
        item { Text("Only the books' own rest periods and signs, with their pages; rites the records flag as baneful are left out. Kept on this phone only.", Modifier.padding(14.dp), fontSize = 12.sp, color = Dim, lineHeight = 16.sp) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
