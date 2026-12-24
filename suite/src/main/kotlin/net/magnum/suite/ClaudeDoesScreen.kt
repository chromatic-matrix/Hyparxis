package net.magnum.suite

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import net.magnum.core.AstroEngine
import net.magnum.core.CHALDEAN
import net.magnum.core.Elections
import net.magnum.core.Myths
import net.magnum.core.RiteForge
import net.magnum.core.Strength
import net.magnum.ui.*
import org.json.JSONArray
import org.json.JSONObject
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** The tools Claude may ask the app to run. Each runs on the phone from the app's own rules; only its result is sent back. None reads the birth profile. */
object ClaudeTools {
    private fun tool(name: String, what: String, props: JSONObject, need: List<String>) = JSONObject().put("name", name).put("description", what)
        .put("input_schema", JSONObject().put("type", "object").put("properties", props).put("required", JSONArray(need)))
    private fun str(d: String) = JSONObject().put("type", "string").put("description", d)
    val planet get() = JSONObject().put("type", "string").put("enum", JSONArray(CHALDEAN)).put("description", "One of the seven planets")
    val LIST: JSONArray get() = JSONArray()
        .put(tool("find_election", "Find the best planetary hours of a planet over the coming days at the owner's place, scored by the app's election rules (day, sect, Moon phase, void of course, Sun's rays, Via Combusta, dignity, retrograde). Returns up to five hours with score, reasons and cautions.",
            JSONObject().put("planet", planet).put("days", JSONObject().put("type", "integer").put("description", "How many days ahead to search, 1 to 21")).put("drawing", JSONObject().put("type", "boolean").put("description", "true for work of growth or attraction, false for banishing or removal")), listOf("planet")))
        .put(tool("draft_rite", "Draft a full rite from the owner's books with the app's Rite Designer: aim, timing, tools, steps and words, each line with its book. Returns the written sheet.",
            JSONObject().put("aim", str("The aim in plain words")).put("planet", planet).put("drawing", JSONObject().put("type", "boolean")).put("methods", JSONObject().put("type", "array").put("items", JSONObject().put("type", "string").put("enum", JSONArray(RiteForge.Method.entries.map { it.name }))).put("description", "Which methods to use; leave out for candle and prayer")), listOf("aim", "planet")))
        .put(tool("planet_strength", "Score a planet in the sky of this hour by three printed point tables (Lilly, Wilson, Papus), every row listed.", JSONObject().put("planet", planet), listOf("planet")))
        .put(tool("draw_oracle_cards", "Draw cards from the owner's own painted oracle deck (775 cards) and return each card's title, group, key words, meaning, light and shadow lines. The draw is random.", JSONObject().put("count", JSONObject().put("type", "integer").put("description", "How many cards, 1 to 5")), listOf("count")))
        .put(tool("star_parans_today", "List today's parans at the owner's place by Brady's method: which fixed star stands on the horizon or meridian at the same moment as which planet, with the star's meaning in Brady's reading.", JSONObject(), emptyList()))
        .put(tool("find_stories", "Search the myths and beings mined from the owner's books. Returns titles, book and a short telling.", JSONObject().put("query", str("A name or theme")), listOf("query")))
    private val FMT = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm")
    suspend fun run(ctx: android.content.Context, name: String, a: JSONObject): String { val eng = AstroEngine(); val now = ZonedDateTime.now()
        return when (name) {
            "find_election" -> Elections.find(eng, a.getString("planet"), a.optBoolean("drawing", true), now, a.optInt("days", 7).coerceIn(1, 21)).take(5).joinToString("\n") { e ->
                "${e.hour.start.format(FMT)} to ${e.hour.end.format(DateTimeFormatter.ofPattern("HH:mm"))}, score ${e.score}. For: ${e.reasons.joinToString("; ")}. Against: ${e.cautions.joinToString("; ").ifBlank { "nothing" }}" }.ifBlank { "No hour of that planet found in the span." }
            "draft_rite" -> { val ms = a.optJSONArray("methods")?.let { arr -> (0 until arr.length()).mapNotNull { i -> RiteForge.Method.entries.firstOrNull { it.name == arr.optString(i) } } }.orEmpty().ifEmpty { listOf(RiteForge.Method.valueOf("CANDLE"), RiteForge.Method.valueOf("PRAYER")) }
                RiteForge.sheet(RiteForge.plan(ctx, eng, a.getString("aim"), a.optBoolean("drawing", true), a.getString("planet"), ms, now)) }
            "planet_strength" -> { val t = eng.time(now); val t0 = eng.time(now.minusHours(12)); val t1 = eng.time(now.plusHours(12))
                val sky = CHALDEAN.associateWith { p -> Strength.Body(eng.longitude(p, t), ((eng.longitude(p, t1) - eng.longitude(p, t0) + 540) % 360) - 180) }; val asc = net.magnum.core.Angles.ascMc(eng, now).first
                Strength.Book.values().joinToString("\n") { b -> val s = Strength.score(b, a.getString("planet"), sky, asc, net.magnum.core.Condition.above(sky.getValue("Sun").lon, asc)); "${b.label} (${b.page}): total ${s.total}. " + s.lines.joinToString("; ") { "${it.points} ${it.what}" } + ". Not counted: ${b.notCounted}." } }
            "find_stories" -> { val d = Myths.load(ctx); val q = a.getString("query")
                (d.find(q).take(6).map { "STORY ${it.title} (${d.source(it)}): ${it.telling.take(500)}" } + d.findBeings(q).take(6).map { "BEING ${it.name}: ${it.domain}" }).joinToString("\n").ifBlank { "Nothing found for that." } }
            "draw_oracle_cards" -> { val deck = FlowDeck.load(ctx) ?: return "The oracle deck's picture pack is not on this phone."; val mean = FlowDeck.meanings(ctx)
                FlowDeck.draw(deck, a.optInt("count", 1).coerceIn(1, 5), apart = mean.apart.keys).joinToString("\n\n") { c -> val m = mean.by[c.id]; "CARD ${c.title}" + (if (c.sub.isNotBlank()) " (${c.sub})" else "") + (if (m == null) "" else ". Group: ${m.group}. Keys: ${m.keys.joinToString(", ")}. Meaning: ${m.text} Light: ${m.light} Shadow: ${m.shadow}") } }
            "star_parans_today" -> { val d = net.magnum.core.BradyStars.load(ctx); val pl = net.magnum.core.Settings.current
                net.magnum.core.Parans.find(now.withZoneSameInstant(pl.zone).toLocalDate().atStartOfDay(pl.zone), pl.lat, pl.lon, d.stars).filter { it.exact }.joinToString("\n") { p -> "${p.star} ${p.starAngle.past} as ${p.planet} ${p.planetAngle.past} (${"%.1f".format(p.apart)} min apart). ${p.star} in Brady: ${d.stars.first { it.name == p.star }.meaning}" }.ifBlank { "No paran within the orb today." } }
            else -> "There is no tool of that name."
        } }
    const val SYSTEM = "You are working inside one practitioner's private study app. Do what is asked by calling the tools; use only what the tools return, and say so plainly when a tool returns nothing. " +
        "Give times exactly as the tools give them. Keep each book's material attributed as the tool attributes it. Do not add rules, correspondences or claims of your own, and do not promise results: an election or a rite is what the books prescribe, not a guarantee. " +
        "If the request is for harm to a person or animal, decline that part. End with a short plain summary of what you did and what the owner might do next in the app."
}

@Composable
fun ClaudeDoesScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var q by rememberSaveable { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var answer by rememberSaveable { mutableStateOf("") }; var steps by rememberSaveable { mutableStateOf(listOf<String>()) }
    val has = remember { Assistant.key(ctx, Assistant.Engine.CLAUDE).isNotBlank() }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Ask Claude to do it", "Claude works the app's own tools for you", Gold, back) }
        item { Text("Say what you want, for example: Find the best Jupiter hour in the next week and draft a rite for steady income. Claude chooses which of the app's tools to run; each runs on your phone from your books' rules, and only its result is sent to Claude. These tools do not read your birth data. Each step is listed so you can check it.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        if (!has) item { Text("Add your Claude key in Settings first.", Modifier.padding(16.dp), color = Gold, fontSize = 14.sp) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 4.dp), label = { Text("What should be done") }, minLines = 3) }
        item { Button({ busy = true; answer = ""; steps = emptyList()
            scope.launch { answer = runCatching { Assistant.act(ctx, q.trim(), ClaudeTools.SYSTEM, ClaudeTools.LIST, step = { s -> steps = steps + s }) { n, a -> ClaudeTools.run(ctx, n, a) } }.getOrElse { "Could not finish: " + (it.message ?: it.javaClass.simpleName) }; busy = false } },
            Modifier.padding(16.dp, 4.dp), enabled = has && !busy && q.isNotBlank()) { Text(if (busy) "Working…" else "Do it") } }
        if (steps.isNotEmpty()) item { Section("Steps taken", Gold) { steps.forEachIndexed { i, s -> Text("${i + 1}. $s", color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } } }
        if (answer.isNotBlank()) item { Section("What was done", Gold) { Text(answer, color = Ink, fontSize = 15.sp, lineHeight = 23.sp) } }
        if (has) item { val sp = remember(answer) { Assistant.spent(ctx) }; val u = remember(answer) { Assistant.usage(ctx) }
            Text("Claude this month through the app: about $" + "%.2f".format(sp.first) + " by list prices, ${u.third} calls. A task with tools makes several calls. Your Console's Cost page is the true figure.", Modifier.padding(16.dp, 8.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}
