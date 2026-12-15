package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.*
import org.json.JSONObject

/** The Heptameron day as stored in assets/heptameron.json (all three apps carry it). */
data class HeptDay(val planet: String, val day: String, val angels: String, val king: String, val ministers: String, val wind: String,
                   val perfume: String, val perfumeLatin: String, val latin: String, val english: String)

fun loadHeptameron(ctx: Context): Pair<String, List<HeptDay>> = runCatching {
    val j = JSONObject(ctx.assets.open("heptameron.json").bufferedReader().readText()); val a = j.getJSONArray("days")
    j.optString("source") to List(a.length()) { a.getJSONObject(it).let { d -> HeptDay(d.optString("planet"), d.optString("day"), d.optString("angels"), d.optString("air_king"),
        d.optString("ministers"), d.optString("wind"), d.optString("perfume"), d.optString("perfume_latin"), d.optString("latin"), d.optString("english")) } }
}.getOrDefault("" to emptyList())

/** The planet ruling today (planetary day from sunrise), computed off the main thread. */
@Composable
fun rememberDayRuler(): String? {
    var r by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { r = withContext(Dispatchers.Default) { runCatching { val e = AstroEngine(); e.dayRuler(Daily.planetaryDate(e, java.time.ZonedDateTime.now(e.place.zone))) }.getOrNull() } }
    return r
}

/** Round medallion: the planet's colour as a glowing disc with its glyph (or any text), brass rim. */
@Composable
fun Medallion(text: String, colour: Color, size: Dp = 44.dp, fontSize: Int = 20) {
    Box(Modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val r = this.size.minDimension / 2; val c = Offset(this.size.width / 2, this.size.height / 2)
            drawCircle(Brush.radialGradient(listOf(colour.copy(alpha = 0.85f), colour.copy(alpha = 0.25f), Color(0xFF0E0C22)), c, r), r, c)
            drawCircle(Brush.sweepGradient(listOf(Brass, BrassDark, Color(0xFFE8D08A), Brass), c), r, c, style = Stroke(2.2f))
        }
        Text(text, color = Color.White, fontSize = fontSize.sp, fontFamily = SymbolFont, maxLines = 1)
    }
}

/**
 * The Heptameron's day: angels, king of the air and ministers (as the book lists them), wind, perfume, and the day's
 * conjuration addressed to the angel ruling the day, in the 1559 Latin and Turner's English. Copy button; Latin/English tabs.
 */
@Composable
fun HeptameronCard(planet: String, initiallyOpen: Boolean = false) {
    val pc = PLANET_COLOR[planet] ?: Gold
    Section("Heptameron · day of $planet", pc, Modifier.animateContentSize()) { HeptameronInline(planet, initiallyOpen) }
}

@Composable
fun HeptameronInline(planet: String, initiallyOpen: Boolean = false) {
    val ctx = LocalContext.current
    val (src, days) = remember { loadHeptameron(ctx) }
    val d = days.firstOrNull { it.planet == planet } ?: return
    var open by remember { mutableStateOf(initiallyOpen) }
    var latin by rememberSaveable { mutableStateOf(true) }
    val pc = PLANET_COLOR[planet] ?: Gold
    Column(Modifier.animateContentSize()) {
        Text("Heptameron · ${d.day}", color = pc, fontFamily = TitleFont, fontSize = 13.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Medallion(GLYPH[planet] ?: "✦", pc, 40.dp, 18)
            Column(Modifier.padding(start = 12.dp)) {
                Text("Angel ruling the day: ${d.angels.split(Regex("[,.]")).first().trim()}", color = Gold, fontFamily = TitleFont, fontSize = 15.sp)
                Text("Perfume: ${d.perfume.trimEnd('.')} (${d.perfumeLatin.trimEnd('.')})", fontSize = 12.sp, color = Dim)
            }
        }
        Spacer(Modifier.height(6.dp))
        KV("Angels of the day", d.angels); KV("King of the air", d.king); KV("His ministers", d.ministers); KV("Wind", d.wind)
        TextButton({ open = !open }) { Text(if (open) "Hide the conjuration of the day" else "Conjuration of the day (Latin and English)") }
        if (open) {
            Row { FilterChip(latin, { latin = true }, { Text("Latin 1559") }); Spacer(Modifier.width(8.dp)); FilterChip(!latin, { latin = false }, { Text("English (Turner)") }) }
            Text(if (latin) d.latin else d.english, Modifier.padding(vertical = 8.dp).fillMaxWidth().background(Color(0x22000000), RoundedCornerShape(10.dp)).padding(12.dp),
                fontSize = 15.sp, lineHeight = 23.sp, fontStyle = if (latin) FontStyle.Italic else FontStyle.Normal, fontFamily = BookFont)
            Row {
                TextButton({ copyText(ctx, "Heptameron ${d.day}", if (latin) d.latin else d.english) }) { Text("Copy") }
            }
            Text(src, fontSize = 12.sp, color = Dim)
        }
    }
}

fun copyText(ctx: Context, label: String, text: String) {
    (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText(label, text))
    android.widget.Toast.makeText(ctx, "Copied", android.widget.Toast.LENGTH_SHORT).show()
}

/**
 * Daily devotions for the planetary day (Astra and Arcana; Magus shows the Heptameron card alone): the angel of the day
 * with the Heptameron conjuration addressed to him, the planet's prayers from the owner's books (Picatrix, Hygromanteia,
 * the planetary archangel invocation), its Orphic hymn and psalm, and the day's practices (meditation, breath, vowel,
 * virtue, altar). Each opens the full text in the app. Nothing here is composed: every item comes from the database.
 */
@Composable
fun DailyDevotions(core: CoreDb, onRitual: (String) -> Unit, onHymn: (Int) -> Unit, planetOverride: String? = null) {
    val ruler = planetOverride ?: rememberDayRuler() ?: return
    var planet by remember(ruler) { mutableStateOf(ruler) }
    val attrs = remember(planet) { core.planetAttrs(planet) }
    val pc = PLANET_COLOR[planet] ?: Gold
    Section("Daily devotions · day of $planet", pc) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            listOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn").forEach { p ->
                Box(Modifier.clip(CircleShape).clickable { planet = p }.then(if (p == planet) Modifier.border(2.dp, Gold, CircleShape) else Modifier)) {
                    Medallion(GLYPH[p] ?: "", PLANET_COLOR[p] ?: Gold, 38.dp, 16) }
            }
        }
        if (planet != ruler) Text("Showing $planet's day; today is ${ruler}'s.", fontSize = 12.sp, color = Dim, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(8.dp))
        ArchangelPrayerInline(planet)
        HeptameronInline(planet)
        val items = remember(planet) { devotionItems(core, planet) }
        Text("Prayers and hymns", color = Gold, fontFamily = TitleFont, fontSize = 13.sp)
        items.forEach { (label, act) ->
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable { when (act) { is Act.R -> onRitual(act.id); is Act.H -> onHymn(act.n) } }.padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(if (act is Act.H) "♫" else "✠", color = pc, fontSize = 16.sp, modifier = Modifier.width(26.dp)); Text(label, fontSize = 14.sp, modifier = Modifier.weight(1f)); Text("›", color = Gold)
            }
        }
        DailyPsalm(attrs["Psalm"], planet)
        PlanetTone(planet)
        Spacer(Modifier.height(6.dp))
        Text("Practices of the day", color = Gold, fontFamily = TitleFont, fontSize = 13.sp)
        listOf("Meditation", "Breathing exercise", "Greek vowel to tone", "Virtue to practise / vice to watch", "Study subjects").forEach { k -> attrs[k]?.let { KV(k.substringBefore(" /").substringBefore(" to "), it) } }
        Text("Altar of the day", Modifier.padding(top = 6.dp), color = Gold, fontFamily = TitleFont, fontSize = 13.sp)
        listOf("Candle", "Incense", "Essential oil / anointing", "Stones", "Metal", "Colours: King scale / Queen scale / common", "Vegetarian foods of the day").forEach { k -> attrs[k]?.let { KV(k.substringBefore(":").substringBefore(" /"), it) } }
        Text("Practices and altar items are the Golden Dawn-style table the apps were seeded with (marked tradition); prayers and hymns open the texts from your books.", fontSize = 12.sp, color = Dim)
    }
    PlanetMedia(planet)
}

private sealed interface Act { data class R(val id: String) : Act; data class H(val n: Int) : Act }

private fun devotionItems(core: CoreDb, planet: String): List<Pair<String, Act>> {
    val out = mutableListOf<Pair<String, Act>>()
    core.hymnForPlanet(planet)?.let { out += "Orphic hymn ${it[0]}: ${it[1]}" to Act.H(it[0].toInt()) }
    val pic = mapOf("Saturn" to "MR-PLM-0027-05", "Jupiter" to "MR-PLM-0027-07", "Mars" to "MR-PLM-0027-11", "Sun" to "MR-PLM-0027-13", "Venus" to "MR-PLM-0027-15", "Mercury" to "MR-PLM-0027-17", "Moon" to "MR-PLM-0027-18")
    val hyg = net.magnum.core.CHALDEAN.withIndex().associate { (i, p) -> p to "MR-SOL-0076-0${i + 1}" }
    val rudd = mapOf("Sun" to "MR-SOL-0065-03", "Jupiter" to "MR-SOL-0065-04", "Venus" to "MR-SOL-0065-05", "Saturn" to "MR-SOL-0065-06")
    listOfNotNull("RIT-182", pic[planet], hyg[planet], rudd[planet], if (planet == "Sun") "RIT-007" else null).forEach { id ->
        core.ritual(id)?.let { r -> out += (if (id == "RIT-182") "Archangel of the planet: invocation (versions from your books)" else r.name) to Act.R(id) } }
    return out
}
