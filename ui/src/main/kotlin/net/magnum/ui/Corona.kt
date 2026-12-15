package net.magnum.ui

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.Behenian
import net.magnum.core.Settings
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Corona Stellarum: the fifteen Behenian stars of Hermes and Agrippa set as jewels in a crown, in the order of their
 * places on the zodiac. A jewel lights when a planet stands within [orb] degrees of its star (positions from the app's
 * engine; star places precessed from 2021 values). The jewel's colour is the first planet of Agrippa's nature for the
 * star. Below: which stars are touched now and when the Moon next reaches a star. Tap to open the Behenian stars room.
 */
data class CoronaState(val stars: List<Triple<Int, String, Double>>, val nature: Map<Int, String>, val planets: Map<String, Double>,
                       val touched: List<Triple<Int, String, Double>>, val moonNext: Pair<String, ZonedDateTime?>?)

private val PLANETS7 = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")

fun coronaAt(ctx: android.content.Context, eng: AstroEngine, now: ZonedDateTime, orb: Double = 2.0): CoronaState? = runCatching {
    val a = org.json.JSONObject(ctx.assets.open("behenian.json").bufferedReader().use { it.readText() }).getJSONArray("stars")
    val stars = (0 until a.length()).map { a.getJSONObject(it) }.map { o -> Triple(o.getInt("n"), o.getString("agrippa_name").substringBefore(" (").trim(), Behenian.longitude(o.getDouble("lon2021"), now)) }.sortedBy { it.third }
    val nature = (0 until a.length()).map { a.getJSONObject(it) }.associate { o -> o.getInt("n") to o.optString("agrippa_nature") }
    val t = eng.time(now); val pl = PLANETS7.associateWith { eng.longitude(it, t) }
    val touched = stars.flatMap { s -> pl.mapNotNull { (p, l) -> val d = abs(Behenian.arc(s.third, l)); if (d <= orb) Triple(s.first, "${s.second} with ${GLYPH[p] ?: ""} $p", d) else null } }
    val moon = pl.getValue("Moon")
    val ahead = stars.minByOrNull { ((it.third - moon) % 360 + 360) % 360 }
    val next = ahead?.let { s -> s.second to Behenian.nextConjunction({ z -> eng.longitude("Moon", eng.time(z)) }, s.third, now, days = 3, stepHours = 1) }
    CoronaState(stars, nature, pl, touched, next)
}.getOrNull()

@Composable
fun CoronaStellarum(accent: Color, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    // short modern names on the ring (Agrippa's names stay in the lines below), staggered so neighbours do not collide
        val short = remember { runCatching { val a = org.json.JSONObject(ctx.assets.open("behenian.json").bufferedReader().use { it.readText() }).getJSONArray("stars")
            (0 until a.length()).associate { a.getJSONObject(it).let { o -> o.getInt("n") to (if (o.getInt("n") == 2) "Pleiades" else o.getString("star").substringBefore(" (").trim()) } } }.getOrDefault(emptyMap()) }
    val st by produceState<CoronaState?>(null) { value = withContext(Dispatchers.Default) { val e = AstroEngine(); coronaAt(ctx, e, ZonedDateTime.now(e.place.zone)) } }
    val still = Settings.effects != "full" || reducedMotion()
    val tw by if (still) remember { mutableFloatStateOf(0.5f) } else rememberInfiniteTransition(label = "corona").animateFloat(0f, 1f, infiniteRepeatable(tween(4200, easing = LinearEasing)), label = "tw")
    val s = st ?: return
    val lit = s.touched.map { it.first }.toSet()
    Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp).clickable(onClick = onOpen).semantics(mergeDescendants = true) {
        role = Role.Button; contentDescription = "Corona Stellarum, the fifteen Behenian stars. " + if (s.touched.isEmpty()) "No star is touched by a planet now." else "Touched now: " + s.touched.joinToString { it.second } }) {
        Canvas(Modifier.fillMaxWidth().height(150.dp)) {
            val w = size.width; val h = size.height; val c = Offset(w / 2, h * 1.02f); val R = minOf(w * 0.47f, h * 0.95f)
            // the crown band: two engraved arcs and the points of the crown between the jewels
            val band = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.35f), accent, Color(0xFFF4E7C0), accent, accent.copy(alpha = 0.35f)))
            drawArc(band, 180f, 180f, false, topLeft = Offset(c.x - R, c.y - R), size = androidx.compose.ui.geometry.Size(R * 2, R * 2), style = Stroke(2.4f))
            val r2 = R * 0.82f
            drawArc(band, 180f, 180f, false, topLeft = Offset(c.x - r2, c.y - r2), size = androidx.compose.ui.geometry.Size(r2 * 2, r2 * 2), style = Stroke(1.2f))
            val n = s.stars.size
            fun ang(i: Int) = Math.toRadians(180.0 - 8 - i * (164.0 / (n - 1)))
            fun at(i: Int, r: Float) = Offset(c.x + r * cos(ang(i)).toFloat(), c.y - r * sin(ang(i)).toFloat())
            for (i in 0 until n - 1) { val a = (ang(i) + ang(i + 1)) / 2; val tip = Offset(c.x + R * 1.07f * cos(a).toFloat(), c.y - R * 1.07f * sin(a).toFloat())
                val l = at(i, R); val r = at(i + 1, R)
                drawPath(Path().apply { moveTo(l.x, l.y); quadraticBezierTo(tip.x, tip.y, r.x, r.y) }, accent.copy(alpha = 0.55f), style = Stroke(1.2f)) }
            val label = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textAlign = android.graphics.Paint.Align.CENTER; textSize = 8.5.dp.toPx(); color = android.graphics.Color.argb(220, 234, 230, 218) }
            s.stars.forEachIndexed { i, (num, name, _) ->
                val p = at(i, (R + r2) / 2); val on = num in lit
                val tint = PLANET_COLOR[s.nature[num]?.split(' ', ',')?.firstOrNull { it in PLANET_COLOR }] ?: accent
                val pulse = 0.6f + 0.4f * sin((tw * 2 * Math.PI + i * 0.7)).toFloat().let { (it + 1) / 2 }
                val jr = if (on) 8.dp.toPx() else 5.dp.toPx()
                if (on) drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.8f), tint.copy(alpha = 0.5f), Color.Transparent), p, jr * 3.2f), jr * 3.2f, p)
                drawCircle(Brush.radialGradient(listOf(Color.White, tint, tint.copy(alpha = 0.6f)), p, jr), jr * (if (on) 1f else pulse * 0.4f + 0.7f), p)
                drawCircle(accent, jr + 1.5f, p, style = Stroke(1.4f))
                // a four-pointed glint
                val g = jr * 1.9f * (if (on) 1.2f else pulse)
                drawLine(Color.White.copy(alpha = 0.7f), Offset(p.x - g, p.y), Offset(p.x + g, p.y), 1f); drawLine(Color.White.copy(alpha = 0.7f), Offset(p.x, p.y - g), Offset(p.x, p.y + g), 1f)
                val lp = at(i, r2 - (if (i % 2 == 0) 13 else 27).dp.toPx())
                drawContext.canvas.nativeCanvas.drawText(short[num] ?: name.substringBefore(' '), lp.x, lp.y, label)
            }
        }
        Text("CORONA STELLARUM · CROWN OF STARS", color = accent, fontFamily = TitleFont, fontSize = 13.sp, letterSpacing = 3.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        val hm = DateTimeFormatter.ofPattern("EEE h:mm a")
        Text(if (s.touched.isEmpty()) "No Behenian star is within 2° of a planet now" else "Touched now: " + s.touched.joinToString(" · ") { "${it.second} (${"%.1f".format(it.third)}°)" },
            color = Ink, fontSize = 13.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp))
        s.moonNext?.let { (name, z) -> Text("The Moon next reaches $name" + (z?.let { " · ${it.format(hm)}" } ?: " in more than three days"), color = Soft, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) }
        Text("Tap for the fifteen stars, their stones, plants and images", color = Dim, fontSize = 12.sp, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp))
    }
}
