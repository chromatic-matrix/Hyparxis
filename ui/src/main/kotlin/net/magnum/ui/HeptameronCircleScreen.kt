package net.magnum.ui

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.AstroEngine
import net.magnum.core.HeptameronCircle
import net.magnum.core.Settings
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** What the owner chose on the circle screen; kept while other screens are open over it. null = follow the clock. */
object CircleState {
    val open = mutableStateOf(false)
    val planet = mutableStateOf<String?>(null); val hour = mutableStateOf<Int?>(null)
    val rule = mutableStateOf(HeptameronCircle.SeasonRule.SUN_SIGN)
    fun reset() { open.value = false; planet.value = null; hour.value = null; rule.value = HeptameronCircle.SeasonRule.SUN_SIGN }
}

fun loadCircleTables(ctx: android.content.Context): HeptameronCircle.Tables? =
    runCatching { HeptameronCircle.parse(ctx.assets.open("hept_circle.json").bufferedReader().use { it.readText() }) }.getOrNull()

/** The circle itself: three rings with the names written round them, pentagons at the four angles, Alpha (east, at the top) and Omega. */
@Composable
fun HeptameronCircleDrawing(c: HeptameronCircle.Inscription, accent: Color, modifier: Modifier = Modifier) {
    val ink = Ink.toArgb(); val gold = accent.toArgb(); val dim = Dim.toArgb()
    Canvas(modifier.magnify("The Heptameron circle of this hour", "Ritual circle").semantics { contentDescription = "Heptameron circle for the ${c.hourNumber}${if (c.isDay) "" else " night"} hour of ${c.dayName}: middle ring ${c.middle.joinToString(", ")}; outer ring ${c.outer.joinToString(", ")}" }) {
        drawHeptameronCircle(c, accent, ink, dim)
    }
}

@Composable
fun HeptameronCircleScreen(accent: Color, onBack: () -> Unit, now: ZonedDateTime = ZonedDateTime.now(Settings.current.zone)) {
    val ctx = LocalContext.current
    val t = remember { loadCircleTables(ctx) }
    val eng = remember { AstroEngine() }
    var planet by CircleState.planet; var hour by CircleState.hour; var rule by CircleState.rule
    val cur = remember(now) { runCatching { eng.currentHour(now) }.getOrNull() }
    val dayRuler = remember(cur) { cur?.let { h -> eng.dayRuler(if (h.isDay || h.start.toLocalTime().hour >= 12) h.start.toLocalDate() else h.start.toLocalDate().minusDays(1)) } }
    val sunLon = remember(now) { eng.longitude("Sun", eng.time(now)) }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Heptameron circle", "The circle for the hour, from Barrett's Magus (1801)", accent, onBack) }
        if (t == null) { item { Section("Not available", accent) { Text("The circle tables are missing from this build.") } }; return@LazyColumn }
        val p = planet ?: (dayRuler ?: "Sun"); val h = hour ?: (cur?.index ?: 1)
        val season = HeptameronCircle.seasonIndex(rule, sunLon, now.monthValue)
        val c = HeptameronCircle.compose(t, p, h, season)
        item { Section(if (planet == null && hour == null) "Now: ${c.dayName}, ${if (c.isDay) "day" else "night"} hour ${c.hourNumber}" else "${c.dayName}, ${if (c.isDay) "day" else "night"} hour ${c.hourNumber}", accent) {
            HeptameronCircleDrawing(c, accent, Modifier.fillMaxWidth().aspectRatio(1f))
            Text("East is at the top. The seals of the angels and the four divine names are drawn on Barrett's plate (p. 102) and are not transcribed here: the plate is too coarse to read them reliably.", fontSize = 12.sp, color = Dim)
        } }
        item { Section("The middle circle, in the book's order", accent) {
            KV("1. Name of the hour", c.hourName); KV("2. Angel of the hour", c.hourAngel); KV("3. His seal", "drawn on the plate, not transcribed")
            KV("4. Angel of the day, and ministers", c.dayAngels.joinToString(", ")); KV("5. Name of the season", "${c.season.name} (${c.season.season.lowercase()})")
            KV("6. Angels of the season", c.season.angels.joinToString(", ")); KV("7. Head of the sign", c.season.headOfSign); KV("8. Name of the earth", c.season.earth)
            KV("9. Names of the sun and moon", "${c.season.sun}, ${c.season.moon}")
        } }
        item { Section("The outer circle and the day", accent) {
            KV("King of the air", c.king); KV("His ministers", c.ministers.joinToString(", ")); KV("Wind", c.wind); KV("Perfume", c.perfume)
            Text("Three circles nine feet across, a hand's breadth apart; pentagons outside at the four angles. Barrett, The Magus II, pp. 100-118 (public domain).", fontSize = 12.sp, color = Dim)
        } }
        item { Section("Choose another hour", accent) {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                FilterChip(planet == null && hour == null, { planet = null; hour = null }, { Text("Now") }, Modifier.padding(2.dp))
                t.days.forEach { d -> FilterChip(planet == d.planet, { planet = d.planet; if (hour == null) hour = 1 }, { Text(d.day) }, Modifier.padding(2.dp)) } }
            Row(Modifier.horizontalScroll(rememberScrollState())) { (1..24).forEach { k ->
                FilterChip(h == k && hour != null, { hour = k; if (planet == null) planet = p }, { Text(if (k <= 12) "D$k" else "N${k - 12}") }, Modifier.padding(2.dp)
                    .semantics { contentDescription = (if (k <= 12) "Day hour $k" else "Night hour ${k - 12}") }) } }
            Row(Modifier.horizontalScroll(rememberScrollState())) { HeptameronCircle.SeasonRule.entries.forEach { r -> FilterChip(rule == r, { rule = r }, { Text(r.label) }, Modifier.padding(2.dp)) } }
            Text("The book does not say where the seasons begin, so both readings are offered. Hours are unequal planetary hours from sunrise at your location.", fontSize = 12.sp, color = Dim)
            cur?.let { Text("The hour now runs to ${it.end.format(DateTimeFormatter.ofPattern("HH:mm"))}.", fontSize = 12.sp, color = Dim) }
        } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** The Heptameron circle drawn into any canvas (screen, bitmap for AR). */
fun androidx.compose.ui.graphics.drawscope.DrawScope.drawHeptameronCircle(c: HeptameronCircle.Inscription, accent: Color, ink: Int, dim: Int) {
    val gold = accent.toArgb()
        val cx = size.width / 2; val cy = size.height / 2; val R = min(cx, cy) * 0.82f
        val rings = listOf(R, R * 0.84f, R * 0.50f, R * 0.36f)
        rings.forEach { drawCircle(accent.copy(alpha = 0.8f), it, Offset(cx, cy), style = Stroke(width = 1.6f)) }
        // 0.39: names are set whole and upright along their band, one slot each going clockwise from the top (east), each
        // shrunk to fit its slot and centred between the two ring lines (was drawTextOnPath, which crowded and clipped them).
        fun ring(names: List<String>, rOut: Float, rIn: Float, color: Int, sizePx: Float) = drawIntoCanvas { cv ->
            val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color; typeface = Typeface.SERIF; textAlign = Paint.Align.CENTER }
            val r = (rOut + rIn) / 2; val n = names.size.coerceAtLeast(1); val slot = (2 * Math.PI * r / n).toFloat() * 0.9f
            val band = (rOut - rIn) * 0.62f
            names.forEachIndexed { i, name ->
                p.textSize = sizePx; val w = p.measureText(name); if (w > slot) p.textSize = sizePx * slot / w
                p.textSize = minOf(p.textSize, band)
                val a = 90.0 - (i + 0.5) * 360.0 / n
                val x = cx + r * cos(Math.toRadians(a)).toFloat(); val y = cy - r * sin(Math.toRadians(a)).toFloat()
                val bottom = sin(Math.toRadians(a)) < -0.01
                val nc = cv.nativeCanvas; nc.save(); nc.rotate((if (bottom) 270 - a else 90 - a).toFloat(), x, y)
                val fm = p.fontMetrics; nc.drawText(name, x, y - (fm.ascent + fm.descent) / 2f, p); nc.restore()
            }
        }
        // outer ring: king of the air and his three ministers at the four angles (east at the top)
        ring(c.outer, rings[0], rings[1], gold, R * 0.075f)
        // the middle circle holds up to about twenty names: in two rows (outer half, inner half) when there are more than ten
        val mid = c.middle
        if (mid.size > 10) { val half = (mid.size + 1) / 2; val m = (rings[1] + rings[2]) / 2
            ring(mid.take(half), rings[1], m, ink, R * 0.06f); ring(mid.drop(half), m, rings[2], ink, R * 0.06f)
            drawCircle(accent.copy(alpha = 0.25f), m, Offset(cx, cy), style = Stroke(width = 0.8f)) }
        else ring(mid, rings[1], rings[2], ink, R * 0.06f)
        ring(listOf("✠ divine name ✠", "✠ divine name ✠", "✠ divine name ✠", "✠ divine name ✠"), rings[2], rings[3], dim, R * 0.055f)
        drawLine(accent, Offset(cx, cy - rings[3] * 0.85f), Offset(cx, cy + rings[3] * 0.85f), 1.4f); drawLine(accent, Offset(cx - rings[3] * 0.85f, cy), Offset(cx + rings[3] * 0.85f, cy), 1.4f)
        drawIntoCanvas { cv -> val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold; textSize = R * 0.13f; typeface = Typeface.SERIF; textAlign = Paint.Align.CENTER }
            cv.nativeCanvas.drawText("Α", cx, cy - rings[3] * 0.45f, p); cv.nativeCanvas.drawText("Ω", cx, cy + rings[3] * 0.62f, p) }
        // pentagons outside the circle at the four angles
        val pr = R * 0.11f
        listOf(-1f to -1f, 1f to -1f, -1f to 1f, 1f to 1f).forEach { (sx, sy) -> val px = cx + sx * (R + pr * 0.2f) * 0.93f; val py = cy + sy * (R + pr * 0.2f) * 0.93f
            val pts = (0 until 5).map { k -> val a = Math.toRadians(-90.0 + k * 72.0); Offset(px + pr * cos(a).toFloat(), py + pr * sin(a).toFloat()) }
            (0 until 5).forEach { k -> drawLine(accent, pts[k], pts[(k + 2) % 5], 1.3f) } }
}
