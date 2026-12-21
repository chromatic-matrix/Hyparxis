package net.magnum.suite

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb
import net.magnum.ui.Dim
import net.magnum.ui.Gold
import net.magnum.ui.Ink
import net.magnum.ui.Night

object PaletteState { val open = mutableStateOf(false) }

/** One thing the palette can do: a place to go or an action, with the words it answers to. */
data class PaletteItem(val title: String, val detail: String, val words: String, val group: String, val go: () -> Unit)

/**
 * The command palette (owner choice 14 Dec 2026): one bar that finds and does. Type a place ("mansions", "circle"), an action
 * ("Mars hour", "elect Venus", "journal") or any name in the archive ("Bael", "LBRP", "Raphael"); the best matches come first.
 */
object Palette {
    private val PLANETS = listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon")
    private fun cosmos(open: MutableState<Boolean>) = { SuiteNav.area.value = Area.COSMOS; open.value = true }
    private fun astra(tab: String) = { SuiteNav.astraRoute.value = tab; SuiteNav.area.value = Area.COSMOS }
    fun actions(ctx: android.content.Context? = null): List<PaletteItem> = buildList {
        Area.entries.forEach { a -> add(PaletteItem(a.label, "Go to ${a.label}", a.label, "Go") { SuiteNav.area.value = a }) }
        add(PaletteItem("How to: the guide", "Every main tool, where it is and how to use it", "help how to guide manual tutorial", "Go") { net.magnum.ui.GuideState.open.value = true })
        add(PaletteItem("Show the welcome tour again", "the first-run tour", "tour welcome start intro onboarding", "Do") { ctx?.let { net.magnum.ui.Tour.reset(it) } })
        add(PaletteItem("Practice journal", "Your log, streak and check-ins due", "journal log diary practice streak", "Go") { SuiteNav.area.value = Area.TODAY; TodayState.journal.value = true })
        add(PaletteItem("Psalms", "Uses of the psalms from your books: by need, or every book's uses of one psalm", "psalm psalms psalter need protection health court travel sleep tehillim", "Go") { net.magnum.ui.PsalmsState.psalm.value = null; net.magnum.ui.PsalmsState.open.value = true })
        add(PaletteItem("Orphic hymns: two translations", "Taylor 1824 in full, Mastros's uses beneath, hymn by hymn", "orphic hymn hymns taylor mastros translation incense", "Go") { net.magnum.ui.OrphicState.num.value = null; net.magnum.ui.OrphicState.open.value = true })
        add(PaletteItem("Sacred plate composer", "Compose an ornate plate: frame, geometry, planetary square, psalm rings; save as an image", "plate composer sacred geometry kamea square psalm ring frame ouroboros serpent hexagram heptagram flower seed metatron vesica image wallpaper", "Go") { WorkshopState.tool.value = "plate"; SuiteNav.area.value = Area.WORKSHOP })
        add(PaletteItem("Daily practice", "Morning and bedtime sets from your books: prayers, affirmations, breath, meditation", "daily practice morning bedtime affirmation prayer breath meditation autosuggestion mantra routine", "Go") { net.magnum.ui.DailyPracticeState.open.value = true })
        listOf(Triple("Lunar mansions", "the 28 stations of the Moon", net.magnum.astra.MansionState.open), Triple("Year ahead", "phases, ingresses, stations, eclipses", net.magnum.astra.YearState.open),
            Triple("Behenian stars", "the fifteen stars", net.magnum.ui.BehenianState.open), Triple("Circle of art", "the 9 ft circle and AR", net.magnum.ui.ArtCircleState.open), Triple("AR studio", "circles, pentagrams, hexagrams, the Tree to walk, talismans and candles in your room", ArCircleState.open),
            Triple("Candle", "a candle that burns for the time you set, any colour, carved with your words, runes and signs", CandleState.open),
            Triple("Phone check and fault reports", "test bench, copy all fault reports, where your backups are", DataDeskState.open), Triple("Liber Resh", "the four sun stations today, their adorations and reminders", net.magnum.ui.LiberReshState.open), Triple("Aftercare and rest", "rest periods and warning signs after a working", net.magnum.ui.AftercareState.open), Triple("Transits in depth", "today or any day: transits to your chart, ranked, with houses, practice and your books", net.magnum.astra.TransitsState.open),
            Triple("Intent studio", "statements of intent, affirmations, sigils", net.magnum.ui.IntentState.open), Triple("Long operations", "novenas, Abramelin, multi-day works", net.magnum.ui.OperationState.open),
            Triple("Words of power", "voces magicae of the papyri", net.magnum.ui.WordsState.open), Triple("Solomon's spirits", "afflictions and their angels", net.magnum.ui.SolomonState.open),
            Triple("Planetary condition", "dignity, sect, petition check", net.magnum.ui.ConditionState.open), Triple("Forecast", "progressions, directions, solar arc", net.magnum.astra.ForecastState.open),
            Triple("Astrology toolkit", "returns, horary, synastry, places", net.magnum.astra.AstroToolsState.open), Triple("Extended chart", "your chart in depth", net.magnum.astra.ExtendedChartState.open),
            Triple("Talisman election", "when to make a talisman", net.magnum.astra.TalismanState.open), Triple("Astrology lexicon", "terms, parts, stars", net.magnum.astra.LexiconState.open))
            .forEach { (t, d, s) -> add(PaletteItem(t, d, "$t $d", "Go", cosmos(s))) }
        listOf("today", "hours", "moon", "elect", "rituals", "ledger").forEach { t -> add(PaletteItem("Cosmos: ${t.replaceFirstChar { it.uppercase() }}", "the $t tab", "$t cosmos sky", "Go", astra(t))) }
        PLANETS.forEach { p ->
            add(PaletteItem("Best $p hours", "Elections for $p over the next 14 days", "$p hour hours elect election when time best", "Do") { net.magnum.astra.ElectState.planet.value = p; SuiteNav.astraRoute.value = "elect"; SuiteNav.area.value = Area.COSMOS }) }
    }
    /** Score: every query word must appear; earlier and whole-word matches score higher. */
    fun rank(q: String, items: List<PaletteItem>): List<PaletteItem> { val ws = q.lowercase().split(Regex("\\s+")).filter { it.isNotBlank() }; if (ws.isEmpty()) return emptyList()
        return items.mapNotNull { it -> val hay = (it.title + " " + it.words).lowercase(); if (!ws.all { w -> hay.contains(w) }) null else it to ws.sumOf { w ->
            (if (it.title.lowercase().startsWith(w)) 5 else 0) + (if (Regex("\\b" + Regex.escape(w)).containsMatchIn(hay)) 2 else 1) } }.sortedByDescending { it.second }.map { it.first } }
}

@Composable
fun CommandPalette() {
    if (!PaletteState.open.value) return
    val ctx = LocalContext.current; val core = remember { CoreDb.get(ctx) }
    val actions = remember { Palette.actions(ctx) }
    var q by remember { mutableStateOf("") }
    val fr = remember { FocusRequester() }
    val found by produceState(emptyList<PaletteItem>(), q) { delay(180); value = if (q.trim().length < 2) emptyList() else withContext(Dispatchers.IO) { runCatching {
        core.searchAll(q.trim(), 8).map { h -> PaletteItem(h.title, h.kind + hitLine(h).takeIf { it.isNotBlank() }?.let { " · " + it.take(80) }.orEmpty(), h.title, "Find") { if (h.ref.isNotBlank()) openSearchHit(ctx, h.ref) else SuiteNav.search(h.title) } } }.getOrDefault(emptyList()) } }
    val close = { PaletteState.open.value = false }
    Dialog(close, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Night.copy(alpha = 0.97f)).statusBarsPadding().padding(12.dp)) {
            OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().focusRequester(fr).semantics { contentDescription = "Command palette" }, singleLine = true,
                label = { Text("Go to, do, or find: mansions · Mars hour · Bael · LBRP") }, trailingIcon = { TextButton(close) { Text("Close") } })
            LaunchedEffect(Unit) { fr.requestFocus() }
            val ranked = remember(q) { if (q.isBlank()) actions.take(12) else Palette.rank(q, actions) }
            LazyColumn(Modifier.fillMaxSize().padding(top = 6.dp), state = net.magnum.ui.rememberKeptListState()) {
                if (ranked.isNotEmpty()) item { Text(if (q.isBlank()) "Places and actions" else "Go and do", Modifier.padding(top = 8.dp), color = Gold, fontSize = 13.sp) }
                items(ranked.take(14)) { it -> PaletteRow(it) { close(); it.go() } }
                if (found.isNotEmpty()) item { Text("In the archive", Modifier.padding(top = 12.dp), color = Gold, fontSize = 13.sp) }
                items(found) { it -> PaletteRow(it) { close(); it.go() } }
                if (q.trim().length >= 2) item { PaletteRow(PaletteItem("Search everything for \"${q.trim()}\"", "the full archive search", "", "Find") { SuiteNav.search(q.trim()) }) { close(); SuiteNav.search(q.trim()) } }
            }
        }
    }
}

@Composable
private fun PaletteRow(it: PaletteItem, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).heightIn(min = 52.dp).padding(vertical = 8.dp)) {
        Text(when (it.group) { "Do" -> "⚡"; "Find" -> "⌕"; else -> "→" }, Modifier.width(28.dp), color = Gold, fontSize = 18.sp)
        Column { Text(it.title, color = Ink, fontSize = 16.sp); if (it.detail.isNotBlank()) Text(it.detail, color = Dim, fontSize = 12.sp, maxLines = 2) }
    }
}
