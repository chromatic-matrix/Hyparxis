package net.magnum.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

/** One link from the owner's "Planetary Magick" playlist (assets/media.json). */
data class MediaLink(val kind: String, val id: String, val title: String, val channel: String, val num: Int?)

object MediaIndex {
    @Volatile private var cache: Pair<Map<String, List<MediaLink>>, List<MediaLink>>? = null
    var source = ""; private set
    fun load(ctx: Context): Pair<Map<String, List<MediaLink>>, List<MediaLink>> = cache ?: runCatching {
        val j = JSONObject(ctx.assets.open("media.json").bufferedReader().readText()); source = j.optString("source")
        fun arr(a: org.json.JSONArray) = List(a.length()) { a.getJSONObject(it).let { o -> MediaLink(o.getString("kind"), o.getString("id"), o.getString("title"), o.optString("channel"), if (o.has("num")) o.getInt("num") else null) } }
        val p = j.getJSONObject("planets"); (p.keys().asSequence().associateWith { arr(p.getJSONArray(it)) } to arr(j.getJSONArray("general")))
    }.getOrDefault(emptyMap<String, List<MediaLink>>() to emptyList()).also { cache = it }
    fun open(ctx: Context, id: String) { runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://www.youtube.com/watch?v=$id")).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
}

val MEDIA_KIND = mapOf("prayer" to "Daily archangel prayer", "heptameron" to "Heptameron reading", "hymn" to "Orphic hymn", "tree" to "Tree of Life meditation", "angels" to "Angels of the Sephirah",
    "music" to "Invocation (music)", "ritual" to "Ritual", "olympic" to "Olympic spirit", "hexagram" to "Greater hexagram", "intelligence" to "Intelligence", "seal" to "Seal meditation",
    "archangel" to "Archangel", "square" to "Magic square", "tone" to "Planetary tone (a musician's chosen frequency)", "pentacle" to "Pentacle meditations", "prayer2" to "Prayers")

@Composable
fun MediaRow(m: MediaLink) {
    val ctx = LocalContext.current
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { MediaIndex.open(ctx, m.id) }.padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
        Text("▶", color = Gold, fontSize = 14.sp, modifier = Modifier.width(24.dp))
        Column(Modifier.weight(1f)) { Text(m.title, fontSize = 14.sp, color = Ink); Text(m.channel, fontSize = 12.sp, color = Dim) }
    }
}

/** Videos for a planet from the owner's playlist, grouped by kind; [only] limits the kinds shown. */
@Composable
fun PlanetMedia(planet: String, only: Set<String>? = null, title: String = "Watch and listen · $planet") {
    val ctx = LocalContext.current
    val list = remember(planet) { MediaIndex.load(ctx).first[planet].orEmpty() }.filter { only == null || it.kind in only }
    if (list.isEmpty()) return
    var all by remember(planet) { mutableStateOf(false) }
    Section(title, PLANET_COLOR[planet] ?: Gold) {
        val groups = list.groupBy { it.kind }
        (if (all) groups.entries.toList() else groups.entries.take(5)).forEach { (k, l) ->
            Text(MEDIA_KIND[k] ?: k, color = Gold, fontSize = 12.sp, modifier = Modifier.padding(top = 4.dp)); l.forEach { MediaRow(it) } }
        if (groups.size > 5) TextButton({ all = !all }) { Text(if (all) "Show fewer" else "Show all ${list.size} videos") }
        Text("From your YouTube playlist \"Planetary Magick\"; opens in YouTube.", fontSize = 12.sp, color = Dim)
    }
}

/** Full index screen: general practices, then each planet. */
@Composable
fun MediaScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val (planets, general) = remember { MediaIndex.load(ctx) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Watch and listen", "${planets.values.sumOf { it.size } + general.size} videos from your playlist", onBack = onBack) }
        general.groupBy { it.kind }.forEach { (k, l) -> item { Section(k) { l.forEach { MediaRow(it) } } } }
        listOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn").forEach { p -> item { PlanetMedia(p) } }
        item { Text(MediaIndex.source, Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
    }
}

/** The owner's own daily archangel prayer (assets/archangel_prayers.json), shown in full with its "+" as crosses. */
data class ArchPrayer(val archangel: String, val planet: String, val title: String, val subtitle: String, val paragraphs: List<String>)

fun loadArchPrayers(ctx: Context): List<ArchPrayer> = runCatching {
    val a = JSONObject(ctx.assets.open("archangel_prayers.json").bufferedReader().readText()).getJSONArray("prayers")
    List(a.length()) { a.getJSONObject(it).let { o -> ArchPrayer(o.getString("archangel"), o.getString("planet"), o.getString("title"), o.getString("subtitle"),
        o.getJSONArray("paragraphs").let { p -> List(p.length()) { i -> p.getString(i) } }) } }
}.getOrDefault(emptyList())

@Composable
fun ArchangelPrayerCard(planet: String, startOpen: Boolean = true) {
    Section("Daily archangel prayer", PLANET_COLOR[planet] ?: Gold) { ArchangelPrayerInline(planet, startOpen) }
}

@Composable
fun ArchangelPrayerInline(planet: String, startOpen: Boolean = false) {
    val ctx = LocalContext.current
    val pr = remember(planet) { loadArchPrayers(ctx).firstOrNull { it.planet == planet } } ?: return
    var open by remember(planet) { mutableStateOf(startOpen) }
    val pc = PLANET_COLOR[planet] ?: Gold
    val video = remember(planet) { MediaIndex.load(ctx).first[planet]?.firstOrNull { it.kind == "prayer" } }
    Column(Modifier.padding(bottom = 8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Medallion(GLYPH[planet] ?: "✠", pc, 40.dp, 18)
            Column(Modifier.padding(start = 12.dp).weight(1f)) { Text(pr.title, color = Gold, fontFamily = TitleFont, fontSize = 15.sp); Text(pr.subtitle, fontSize = 12.sp, color = Dim) }
        }
        TextButton({ open = !open }) { Text(if (open) "Hide prayer" else "Pray") }
        if (open) {
            Text("✠", color = pc, fontSize = 22.sp, modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp))
            pr.paragraphs.forEach { Text(it.replace(" +", " ✠"), Modifier.padding(vertical = 5.dp), fontSize = 16.sp, lineHeight = 25.sp, fontFamily = BookFont, color = Ink) }
            Row {
                TextButton({ copyText(ctx, pr.title, pr.paragraphs.joinToString("\n\n")) }) { Text("Copy") }
                video?.let { v -> TextButton({ MediaIndex.open(ctx, v.id) }) { Text("▶ Watch (${v.channel})") } }
            }
            Text("Your own prayer text, kept as you gave it.", fontSize = 12.sp, color = Dim)
        }
    }
}
