package net.magnum.arcana

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*

/** A hall of the grimoire: a named group of tools with its emblem and an inscription over the door (classical mottoes, all public domain). */
data class Hall(val name: String, val glyph: String, val motto: String, val titles: List<String>)

val HALLS = listOf(
    Hall("The Oracle", "✶", "Fata viam invenient · the fates will find a way", listOf("Tarot", "Spreads and readings", "Geomancy", "I Ching", "Runes", "Dream journal")),
    Hall("The Workshop of Seals", "⛤", "Solve et coagula · dissolve and bind", listOf("Seal gallery", "44 pentacles", "Magic squares", "Angel squares", "Statement sigil", "Figure Atlas")),
    Hall("The Choir of Spirits", "☩", "Vocatus atque non vocatus deus aderit · called or not, the god is present", listOf("Encyclopedia of Spirits", "Goetia", "Olympic spirits", "Orphic hymns", "Orphic hymns: two translations", "The Psalter", "Psalms", "Watch and listen")),
    Hall("The House of the Tree", "✺", "Quod est superius est sicut quod est inferius · as above, so below", listOf("Tree of Life", "The Four Worlds", "Liber 777", "Skinner tables", "Treasure-House", "Symbol atlas", "Languages", "Materia")),
    Hall("The Ancient Temples", "𒀭", "Ina šamê u erṣeti · in heaven and on earth", listOf("Gods of Mesopotamia", "Hekate's lunar month")),
    Hall("The Observatory", "☉", "Astra inclinant, non necessitant · the stars incline, they do not compel", listOf("Orrery in 3D", "Luck and games of chance")),
)

/**
 * Tools whose one home is another area of Hyparxis (the sky in Cosmos, making in the Workshop, records and reading in the
 * Archive). They stay reachable from the Grimoire's finder and by link, but no longer appear twice as tiles.
 */
val ELSEWHERE = setOf("Daniel's almanac", "Talisman election", "Talismans for your chart", "Fifteen stars", "Astrology toolkit",
    "Scrying", "Hebrew amulets", "Telesmatic image", "Heptameron circle", "Cube of Space", "Daily recitations", "Audio studio", "Armillary sphere",
    "Study", "Practice journal", "Divination journal", "My library", "Full texts", "Library concordance", "Both versions", "Settings")

/** The home contents as halls: a finder, the tools lately opened, then each hall under its inscription. Tap a hall's name to fold it away. */
@Composable
fun GrimoireHalls(all: List<Tile>) {
    val tiles = remember(all) { all.filter { it.title !in ELSEWHERE } }
    val ctx = LocalContext.current; val sp = remember { ctx.getSharedPreferences("arcana_halls", android.content.Context.MODE_PRIVATE) }
    var q by rememberSaveable { mutableStateOf("") }
    var closed by remember { mutableStateOf((sp.getStringSet("closed", emptySet()) ?: emptySet()).toSet()) }
    var recent by remember { mutableStateOf((sp.getString("recent", "") ?: "").split('|').filter { it.isNotBlank() }) }
    val byTitle = remember(tiles) { tiles.associateBy { it.title } }
    val track: (Tile) -> Tile = { t -> t.copy(go = { recent = (listOf(t.title) + recent.filter { it != t.title }).take(6); sp.edit().putString("recent", recent.joinToString("|")).apply(); t.go() }) }
    Column {
        OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp), label = { Text("Find a tool, table or book") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } })
        if (q.isNotBlank()) {
            val hits = all.filter { (it.title + " " + it.sub).contains(q.trim(), ignoreCase = true) }
            if (hits.isEmpty()) Text("Nothing by that name. The Library tab searches inside your books.", Modifier.padding(16.dp), fontSize = 13.sp, color = Dim) else GrimoireTiles(hits.map(track))
            return@Column
        }
        val rec = recent.mapNotNull { byTitle[it] }
        if (rec.isNotEmpty()) {
            Text("LATELY OPENED", Modifier.padding(start = 16.dp, top = 10.dp), color = Gold, fontFamily = TitleFont, fontSize = 12.sp, letterSpacing = 2.sp)
            Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                rec.forEach { t -> Row(Modifier.clip(RoundedCornerShape(20.dp)).background(Color(0x22FFFFFF)).border(1.dp, Gold.copy(alpha = 0.5f), RoundedCornerShape(20.dp)).clickable(onClick = track(t).go).padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically) { Text(t.glyph, color = Gold, fontSize = 15.sp); Spacer(Modifier.width(6.dp)); Text(t.title, fontSize = 12.sp, color = Ink) } }
            }
        }
        val placed = HashSet<String>()
        HALLS.forEach { h -> val ts = h.titles.mapNotNull { byTitle[it] }; placed += h.titles
            if (ts.isNotEmpty()) { val shut = h.name in closed
                HallHeader(h, ts.size, shut) { closed = if (shut) closed - h.name else closed + h.name; sp.edit().putStringSet("closed", closed).apply() }
                if (!shut) GrimoireTiles(ts.map(track)) } }
        val rest = tiles.filter { it.title !in placed }
        if (rest.isNotEmpty()) { HallHeader(Hall("Further rooms", "✧", "", emptyList()), rest.size, false) { }; GrimoireTiles(rest.map(track)) }
    }
}

@Composable
private fun HallHeader(h: Hall, count: Int, shut: Boolean, toggle: () -> Unit) {
    Column(Modifier.fillMaxWidth().clickable(onClick = toggle).padding(start = 14.dp, end = 14.dp, top = 16.dp, bottom = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            net.magnum.ui.ToolEmblem(3 + (HALLS.indexOf(h).coerceAtLeast(0) % 7), Gold, 44.dp, h.glyph)
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(h.name.uppercase(), color = Gold, fontFamily = TitleFont, fontSize = 15.sp, letterSpacing = 2.sp)
                if (h.motto.isNotEmpty()) Text(h.motto, fontSize = 12.sp, color = Dim, fontStyle = FontStyle.Italic, maxLines = 2)
            }
            Text(if (shut) "$count  ▸" else "▾", color = Gold, fontSize = 13.sp)
        }
        net.magnum.ui.GuillocheBand(Gold, Modifier.padding(top = 8.dp), height = 6.dp)
    }
}

/** The next three stations of the Sun's year, with the days still to run. */
@Composable
fun WheelOfYearCard() {
    val next = remember { wheelStations() }
    if (next.isEmpty()) return
    Section("The wheel of the year") {
        next.forEach { (name, date, days) -> KV(name, "$date · " + if (days <= 0L) "today" else if (days == 1L) "tomorrow" else "in $days days") }
        Text("By the Sun's own place: equinoxes and solstices at 0° of the cardinal signs, cross-quarters at 15° of the fixed signs.", fontSize = 12.sp, color = Dim)
    }
}

private fun wheelStations(): List<Triple<String, String, Long>> {
    val out = ArrayList<Triple<String, String, Long>>()
    try {
        val now = java.time.ZonedDateTime.now(Settings.current.zone); val f = java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy")
        for (s in Festivals.upcoming(now, 3)) { val local = s.at.withZoneSameInstant(now.zone)
            out.add(Triple(s.name, local.format(f), java.time.temporal.ChronoUnit.DAYS.between(now.toLocalDate(), local.toLocalDate()))) }
    } catch (e: Exception) { System.err.println("Magnum: " + e) }
    return out
}

/** Sun, Moon and rising runes by Lister's runic astrology, and the rune the Sun stands in today. */
@Composable
fun RunicAstrologySection() {
    val rows = remember { runicRows() }
    if (rows.isEmpty()) return
    Section("Your runes by the sky") {
        rows.forEach { (label, rune, where) -> Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(rune.glyph, color = Gold, fontSize = 26.sp, modifier = Modifier.width(40.dp)); Column { Text("${rune.name} · $label", fontSize = 13.sp); Text(where, fontSize = 12.sp, color = Dim) } } }
        Text("Lister, The Book of Runic Astrology (2023), Table 4: the tropical zodiac from 0° Cancer in 24 halves of 15°, Fehu first. His two lists of ruling gods disagree for nine runes, so none is shown here.", fontSize = 12.sp, color = Dim)
    }
}

private fun runicRows(): List<Triple<String, Runes.Rune, String>> {
    val out = ArrayList<Triple<String, Runes.Rune, String>>()
    try {
        val eng = AstroEngine(); val sun = eng.longitude("Sun", eng.time(java.time.ZonedDateTime.now()))
        out.add(Triple("the Sun today", RunicWheel.rune(sun), Natal.format(sun)))
        if (Natal.isSet) { val p = Natal.positions(eng)
            val pts = mapOf("Sun" to p.getValue("Sun"), "Moon" to p.getValue("Moon"), "Ascendant" to Natal.ASC, "Descendant" to (Natal.ASC + 180.0) % 360.0)
            for ((k, label) in RunicWheel.POINTS) { val l = pts[k] ?: continue; out.add(Triple(label, RunicWheel.rune(l), Natal.format(l))) } }
    } catch (e: Exception) { System.err.println("Magnum: " + e) }
    return out
}

/** "Today": the day's practice, hymn, devotions, emblem and the wheel of the year, under one heading that folds away (remembered). */
@Composable
fun TodayFold(content: @Composable () -> Unit) {
    val ctx = LocalContext.current; val sp = remember { ctx.getSharedPreferences("arcana_halls", android.content.Context.MODE_PRIVATE) }
    var shut by remember { mutableStateOf(sp.getBoolean("today_shut", false)) }
    Column {
        HallHeader(Hall("Today", "☽", java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("EEEE d MMMM")), emptyList()), 5, shut) {
            shut = !shut; sp.edit().putBoolean("today_shut", shut).apply() }
        if (!shut) content()
    }
}
