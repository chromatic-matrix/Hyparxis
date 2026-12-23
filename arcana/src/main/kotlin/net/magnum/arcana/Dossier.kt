package net.magnum.arcana

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*

private val SIGN_G = listOf("Aries","Taurus","Gemini","Cancer","Leo","Virgo","Libra","Scorpio","Sagittarius","Capricorn","Aquarius","Pisces")
    .zip("♈♉♊♋♌♍♎♏♐♑♒♓".map { "$it︎" }).toMap()
private val SEPH_COLOUR = mapOf("Kether" to Color(0xFFF4F1EA), "Chokmah" to Color(0xFF9A9AA6), "Binah" to Color(0xFF3A2D5C), "Daath" to Color(0xFFB9A6D8),
    "Chesed" to Color(0xFF3F6FD8), "Geburah" to Color(0xFFD84343), "Tiphareth" to Color(0xFFF2B636), "Netzach" to Color(0xFF3FBF7F),
    "Hod" to Color(0xFFF08A24), "Yesod" to Color(0xFF8D5BC4), "Malkuth" to Color(0xFF8A7A3C))

/** Liber 777 column XVI (Queen scale, Briah) for a Key Scale row, cached; Sephiroth are rows 1-10, the letters' paths 11-32. */
private val queenCache = java.util.concurrent.ConcurrentHashMap<String, TreeOfLife.Swatch>()
fun queenScale(core: CoreDb, key: String): TreeOfLife.Swatch? = queenCache[key] ?: core.t777Row(key).firstOrNull { it[0] == "XVI" }?.get(2)?.takeIf { it.isNotBlank() }
    ?.let { TreeOfLife.swatch(it.trimEnd('*')) }?.also { queenCache[key] = it }
private val TREE_ORDER = listOf("Kether", "Chokmah", "Binah", "Chesed", "Geburah", "Tiphareth", "Netzach", "Hod", "Yesod", "Malkuth")
private val SIGN_PATH = mapOf("Aries" to 15, "Taurus" to 16, "Gemini" to 17, "Cancer" to 18, "Leo" to 19, "Virgo" to 20, "Libra" to 22, "Scorpio" to 24,
    "Sagittarius" to 25, "Capricorn" to 26, "Aquarius" to 28, "Pisces" to 29)
private const val ALEPH_BET = "אבגדהוזחטיכלמנסעפצקרשת"

/** The emblem drawn for an entry with no printed image: glyph, letter, number or sphere colour in a medallion. */
fun emblemFor(e: Entity, core: CoreDb, planet: String?): Pair<String, Color> {
    val pc = planet?.let { PLANET_COLOR[it] } ?: Gold
    return when (e.kind) {
        "PLA" -> (GLYPH[e.name] ?: "✦") to (PLANET_COLOR[e.name] ?: Gold)
        "ZOD" -> (SIGN_G[e.name] ?: "✦") to Gold
        "DEC" -> (SIGN_G[e.name.substringBefore(' ')] ?: "") + e.name.substringAfter(' ') to pc
        "HEB" -> (core.attrs(e.id).firstOrNull { it.first == "ch" }?.second ?: e.name.take(1)) to Gold
        "SHM", "MAN" -> e.name.substringBefore(' ').trimStart('0') to (if (e.kind == "MAN") Color(0xFFB8C7E0) else Color(0xFFE8D08A))
        "SEP" -> "" to (SEPH_COLOUR[e.name] ?: Gold)
        "QLI" -> "" to Color(0xFF3A1020)
        else -> (planet?.let { GLYPH[it] } ?: "✦") to pc
    }
}

/** List row for a Grimoire kind: printed seal (as light) or emblem, name, planet line. */
@Composable
fun EntryRow(e: Entity, core: CoreDb, face: Pair<String?, String?>?, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val planet = face?.second ?: if (e.kind == "PLA") e.name else null
    val tint = planet?.let { PLANET_COLOR[it] } ?: Gold
    Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp).clip(RoundedCornerShape(16.dp))
        .background(Brush.horizontalGradient(listOf(tint.copy(alpha = 0.16f), Color(0x14FFFFFF), Color.Transparent)))
        .border(1.dp, Brush.horizontalGradient(listOf(tint.copy(alpha = 0.6f), Color.Transparent)), RoundedCornerShape(16.dp))
        .clickable(onClick = onOpen).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
        val img = face?.first
        val num = e.name.substringBefore(' ').toIntOrNull()
        when {
            // The 144 prints every Shem seal (white pages) and every Goetia seal (black pages); they are the truest face for both lists
            e.kind == "SHM" && num != null -> SealInBezel("the144/s_%02d.webp".format(num), 56.dp, Color(0xFFE8D08A))
            e.kind == "GOE" && img == null && The144.byGoetiaName(ctx, e.name) != null -> SealInBezel("the144/g_%02d.webp".format(The144.byGoetiaName(ctx, e.name)!!.n), 56.dp, Color(0xFFC9A45C), dark = true)
            img != null -> Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) { GlowPlate(ctx, img, tint, true, 54.dp) }
            e.kind == "DEC" -> DecanDial(e.name.substringBefore(' '), when (e.name.substringAfter(' ').trim()) { "II", "2" -> 2; "III", "3" -> 3; else -> 1 }, tint, 54.dp)
            e.kind == "MAN" && num != null -> MansionDial(num, Color(0xFFB8C7E0), 54.dp)
            // Queen Scale (Liber 777 col. XVI): each letter in the colour of its path, each Sephirah in its own enamel
            e.kind == "HEB" -> { val ch = emblemFor(e, core, planet).first; val sw = remember(e.id) { ALEPH_BET.indexOf(ch).takeIf { it >= 0 }?.let { queenScale(core, (it + 11).toString()) } }
                if (sw != null) androidx.compose.foundation.Canvas(Modifier.size(54.dp)) { scaleMedallion(sw, Gold, ch) } else BezelMedallion(54.dp, Gold) { Text(ch, color = Color(0xFFF4E7C0), fontSize = 26.sp) } }
            e.kind == "SEP" && e.name in TREE_ORDER -> { val sw = remember(e.id) { queenScale(core, (TREE_ORDER.indexOf(e.name) + 1).toString()) }
                if (sw != null) androidx.compose.foundation.Canvas(Modifier.size(54.dp)) { scaleMedallion(sw, Gold, "${TREE_ORDER.indexOf(e.name) + 1}") } else { val (_, c) = emblemFor(e, core, planet); BezelMedallion(54.dp, Gold, field = c) { } } }
            // the twelve signs in the Queen scale of their paths (Golden Dawn attribution: Aries 15 … Pisces 29)
            e.kind == "ZOD" && e.name in SIGN_PATH -> { val sw = remember(e.id) { queenScale(core, SIGN_PATH.getValue(e.name).toString()) }
                if (sw != null) androidx.compose.foundation.Canvas(Modifier.size(54.dp)) { scaleMedallion(sw, Gold, (SIGN_G[e.name] ?: "").replace("︎", "")) } else { val (t, c) = emblemFor(e, core, planet); Medallion(t, c, 52.dp, 22) } }
            e.kind in setOf("SEP", "QLI") -> { val (_, c) = emblemFor(e, core, planet); BezelMedallion(54.dp, if (e.kind == "QLI") Color(0xFF8A3A4A) else Gold, field = c) { } }
            planet != null && planet in PLANET_COLOR -> PlanetSeal(planet, 54.dp)
            else -> { val (t, c) = emblemFor(e, core, planet); Medallion(t, c, 52.dp, if (t.length > 2) 14 else 22) }
        }
        Column(Modifier.weight(1f).padding(start = 14.dp)) {
            Text(e.name, fontSize = 17.sp, fontFamily = TitleFont, color = Ink)
            Text(listOfNotNull(planet, e.layer.takeIf { it.isNotBlank() && it != "GD" }, "Queen scale · Liber 777".takeIf { e.kind == "HEB" || (e.kind == "ZOD" && e.name in SIGN_PATH) || (e.kind == "SEP" && e.name in TREE_ORDER) }).joinToString(" · ").ifBlank { "Golden Dawn" }, fontSize = 12.sp, color = Dim)
        }
        Text("›", color = Gold, fontSize = 22.sp)
    }
}

/** Hero for an entry page: every printed image (seal, sigil, character, pentacles) as glowing plates, or the emblem large. */
@Composable
fun EntryHero(e: Entity, core: CoreDb, rows: List<CoreDb.DossierRow>) {
    val ctx = LocalContext.current
    val planet = rows.firstOrNull { it.section == "Planet" }?.value ?: if (e.kind == "PLA") e.name else null
    val tint = planet?.let { PLANET_COLOR[it] } ?: Gold
    val imgs = rows.filter { it.kind == "image" }
    val still = Settings.effects != "full" || reducedMotion()
    val pulse by if (still) remember { mutableFloatStateOf(1f) } else rememberInfiniteTransition(label = "hero").animateFloat(0.7f, 1f, infiniteRepeatable(tween(2400), RepeatMode.Reverse), label = "p")
    var glow by rememberSaveable { mutableStateOf(true) }
    if (imgs.isEmpty()) { val (t, c) = emblemFor(e, core, planet); Box(Modifier.fillMaxWidth().padding(12.dp), contentAlignment = Alignment.Center) { Medallion(t, c, 132.dp, if (t.length > 2) 34 else 60) }; return }
    Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        imgs.forEach { r ->
            Column(Modifier.width(220.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                GlowPlate(ctx, r.value, tint, glow, 200.dp, pulse)
                Text(r.label, fontSize = 12.sp, color = Ink, textAlign = TextAlign.Center); Text(r.source, fontSize = 12.sp, color = Dim, textAlign = TextAlign.Center, maxLines = 2)
            }
        }
    }
    Row(Modifier.padding(horizontal = 16.dp)) { FilterChip(glow, { glow = true }, { Text("Glow") }); Spacer(Modifier.width(8.dp)); FilterChip(!glow, { glow = false }, { Text("Ink (as printed)") }) }
}

/** All text correspondences, grouped by source section, with prayers and hymns as buttons. Long sections fold. */
@Composable
fun DossierSections(rows: List<CoreDb.DossierRow>, onRitual: (String) -> Unit, onHymn: (Int) -> Unit) {
    rows.filter { it.kind != "image" }.groupBy { it.section }.forEach { (sec, list) ->
        var all by remember(sec) { mutableStateOf(false) }
        val accent = PLANET_COLOR[rows.firstOrNull { it.section == "Planet" }?.value] ?: Gold
        Section(sec, accent) {
            (if (all) list else list.take(12)).forEach { r ->
                when (r.kind) {
                    "ritual" -> TextButton({ onRitual(r.value.substringBefore('|')) }) { Text("✠ ${r.label}: ${r.value.substringAfter('|')}", fontSize = 14.sp) }
                    "hymn" -> TextButton({ r.value.substringBefore('|').toIntOrNull()?.let(onHymn) }) { Text("♫ ${r.label} ${r.value.replace('|', ' ')}", fontSize = 14.sp) }
                    else -> Column(Modifier.padding(vertical = 3.dp)) {
                        Text(r.label, fontSize = 12.sp, color = Dim); Text(r.value, fontSize = 14.sp, color = Ink)
                        if (r.source.isNotBlank() && r.source != sec) Text(r.source, fontSize = 12.sp, color = Dim.copy(alpha = 0.7f))
                    }
                }
            }
            if (list.size > 12) TextButton({ all = !all }) { Text(if (all) "Show fewer" else "Show all ${list.size}") }
        }
    }
}
