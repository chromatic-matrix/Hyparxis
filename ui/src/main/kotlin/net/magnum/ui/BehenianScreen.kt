package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.*

object BehenianState { val open = mutableStateOf(false) }

private data class Star(val n: Int, val name: String, val star: String, val lon2021: Double, val agrippaPos: String, val nature: String,
                        val stones: String, val plants: String, val jackson: Map<String, String>, val refs: String, val hermes: List<List<String>> = emptyList())

/** The fifteen Behenian stars: live places, planets on them now, the Moon's next passage, and Agrippa beside Jackson. */
@Composable
fun BehenianScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val eng = remember { AstroEngine() }
    val now = remember { ZonedDateTime.now(eng.place.zone) }
    val data = remember { runCatching { org.json.JSONObject(ctx.assets.open("behenian.json").bufferedReader().readText()) }.getOrNull() }
    val stars = remember(data) { data?.getJSONArray("stars")?.let { a -> (0 until a.length()).map { a.getJSONObject(it).let { o ->
        val j = o.getJSONObject("jackson"); Star(o.getInt("n"), o.getString("agrippa_name"), o.getString("star"), o.getDouble("lon2021"), o.getString("agrippa_pos"),
            o.getString("agrippa_nature"), o.getString("stones"), o.getString("plants"), j.keys().asSequence().associateWith { k -> j.getString(k) }, o.getString("refs"),
            o.optJSONArray("hermes")?.let { h -> (0 until h.length()).map { h.getJSONObject(it).let { x -> listOf(x.getString("version"), x.getString("key"), x.getString("value"), x.getString("page")) } } }.orEmpty()) } } }.orEmpty() }
    val planets = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
    val pl = remember { val t = eng.time(now); planets.associateWith { eng.longitude(it, t) } }
    val fmt = DateTimeFormatter.ofPattern("EEE d MMM, HH:mm")
    // the Moon's next passage over each star: computed off the main thread (about 2,000 Moon positions)
    val moonNext by produceState(emptyMap<Int, ZonedDateTime?>(), stars) {
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            stars.associate { s -> s.n to Behenian.nextConjunction({ z -> eng.longitude("Moon", eng.time(z)) }, Behenian.longitude(s.lon2021, now), now, days = 30) } } }
    var orb by remember { mutableStateOf(1.0) }
    CompositionLocalProvider(LocalCornerStyle provides CornerStyle.ZODIACAL) { LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Behenian stars", "15 fixed stars of Hermes and Agrippa · live places", accent, onBack) }
        item { StarWheel(stars.map { it.n to Behenian.longitude(it.lon2021, now) }, pl, accent) }
        item { Row(Modifier.sideways().padding(horizontal = 12.dp)) { listOf(1.0, 2.0, 3.0).forEach { o -> FilterChip(orb == o, { orb = o }, { Text("Orb ${o.toInt()}°") }, Modifier.padding(2.dp)) } } }
        items(stars) { s ->
            val lon = Behenian.longitude(s.lon2021, now)
            val on = pl.filter { (_, l) -> abs(Behenian.arc(lon, l)) <= orb }.keys
            Section("${s.n}. ${s.name} · ${s.star.substringBefore(" (")}", accent) {
                KV("Place now", Behenian.label(lon))
                if (on.isNotEmpty()) Text("On the star now (within ${orb.toInt()}°): ${on.joinToString()}", color = accent, fontSize = 14.sp)
                moonNext[s.n]?.let { z -> KV("Moon next on it", z.format(fmt))
                    val tz = eng.time(z); val m = MansionElection.moon(eng.longitude("Sun", tz), eng.longitude("Moon", tz))
                    Text("Moon then: ${m.verdict}. " + if (m.good) "A fit window to set the stone and engrave the ring." else "The ring books want the Moon increasing and clear of the Sun for this work; consider the passage after.",
                        fontSize = 12.sp, color = if (m.good) Color(0xFF9FD8A0) else Color(0xFFE0A070)) }
                if (s.star.substringBefore(" (").trim() == "Regulus") ExtraPainting("star_regulus", maxHeight = 160.dp)   // art skin: the Regulus medallion
                KV("Agrippa's place (his epoch)", s.agrippaPos)
                KV("Nature (Agrippa)", s.nature)
                s.jackson["planetary nature"]?.let { KV("Nature (Jackson)", it) }
                KV("Stones (Agrippa)", s.stones); KV("Plants (Agrippa)", s.plants)
                s.jackson["talismanic image"]?.let { KV("Image (Jackson)", it) }
                s.jackson["incense"]?.let { KV("Incense (Jackson)", it) }
                s.jackson["uses"]?.let { KV("Uses (Jackson)", it) }
                if (s.star.contains("(")) Text(s.star.substringAfter("(").removeSuffix(")"), fontSize = 12.sp, color = Dim)
                Text(s.refs, fontSize = 12.sp, color = Dim)
                if (s.hermes.isNotEmpty()) { var openH by rememberSaveable { mutableStateOf(false) }
                    TextButton({ openH = !openH }) { Text(if (openH) "Hide the Hermetic versions" else "The Hermetic versions: ${s.hermes.map { it[0] }.distinct().joinToString(" · ")} →") }
                    if (openH) s.hermes.groupBy { it[0] }.forEach { (ver, rs) ->
                        Text(ver, Modifier.padding(top = 6.dp), fontSize = 12.sp, color = accent)
                        rs.forEach { r -> KV(r[1], r[2]) }
                        Text("De Quindecim Stellis (Hess tr., Warnock, 2022), paraphrased; pdf ${rs.map { it[3] }.distinct().take(5).joinToString(", ")}. Versions kept apart; character figures are on those pages of your copy.", fontSize = 12.sp, color = Dim)
                    } }
            }
        }
        item { Text((data?.optString("note") ?: "") + " Live places: the translator's March 2021 positions moved by precession (50.29″ a year); planets from Astra's engine for your place.",
            Modifier.padding(14.dp), fontSize = 12.sp, color = Dim) }
        item { Tailpiece(2, accent) }
    } }
}

/** Zodiac ring with the fifteen stars (numbered) and the seven planets inside, Aries at the left, counter-clockwise like a chart. */
@Composable
private fun StarWheel(stars: List<Pair<Int, Double>>, planets: Map<String, Double>, accent: Color) {
    val glyph = mapOf("Sun" to "☉", "Moon" to "☽", "Mercury" to "☿", "Venus" to "♀", "Mars" to "♂", "Jupiter" to "♃", "Saturn" to "♄")
    Canvas(Modifier.magnify("Wheel of the Behenian stars", "Star wheel").fillMaxWidth().aspectRatio(1f).padding(16.dp)) {
        val c = Offset(size.width / 2, size.height / 2); val R = size.minDimension / 2 * 0.95f
        fun pt(lon: Double, r: Float) = Offset(c.x - r * cos(Math.toRadians(lon)).toFloat(), c.y + r * sin(Math.toRadians(lon)).toFloat())
        drawCircle(accent.copy(alpha = .5f), R, c, style = Stroke(2f)); drawCircle(accent.copy(alpha = .3f), R * .78f, c, style = Stroke(1.5f))
        for (k in 0 until 12) drawLine(accent.copy(alpha = .3f), pt(k * 30.0, R * .78f), pt(k * 30.0, R), 1.5f)
        val p = android.graphics.Paint().apply { isAntiAlias = true; textAlign = android.graphics.Paint.Align.CENTER; textSize = R * .075f; color = android.graphics.Color.rgb(230, 220, 170) }
        listOf("♈\uFE0E","♉\uFE0E","♊\uFE0E","♋\uFE0E","♌\uFE0E","♍\uFE0E","♎\uFE0E","♏\uFE0E","♐\uFE0E","♑\uFE0E","♒\uFE0E","♓\uFE0E").forEachIndexed { k, g -> val q = pt(k * 30.0 + 15, R * .89f); drawContext.canvas.nativeCanvas.drawText(g, q.x, q.y + p.textSize / 3, p) }
        val sp = android.graphics.Paint(p).apply { textSize = R * .055f; color = android.graphics.Color.WHITE }
        stars.forEach { (n, lon) -> val q = pt(lon, R * .78f); drawCircle(Color.White, R * .018f, q); val l = pt(lon, R * .70f); drawContext.canvas.nativeCanvas.drawText("$n", l.x, l.y + sp.textSize / 3, sp) }
        val gp = android.graphics.Paint(p).apply { textSize = R * .08f; color = android.graphics.Color.rgb(207, 203, 230) }
        planets.forEach { (name, lon) -> val q = pt(lon, R * .52f); drawLine(Color(0x55FFFFFF), pt(lon, R * .58f), pt(lon, R * .76f), 1f)
            drawContext.canvas.nativeCanvas.drawText(glyph[name] ?: name.take(2), q.x, q.y + gp.textSize / 3, gp) }
    }
}
