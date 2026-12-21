package net.magnum.ui

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import kotlin.math.cos
import kotlin.math.sin
import net.magnum.core.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object ConditionState {
    val open = mutableStateOf(false); val natal = mutableStateOf(false); val medieval = mutableStateOf(false)
    fun reset() { open.value = false; natal.value = false; medieval.value = false }
}

/** Planetary condition by sect and solar phase (Demetra George), for the sky now or the owner's birth chart. */
@Composable
fun ConditionScreen(accent: Color, onBack: () -> Unit, now: ZonedDateTime = ZonedDateTime.now(Settings.current.zone)) {
    var natal by ConditionState.natal; var medieval by ConditionState.medieval
    val eng = remember { AstroEngine() }
    val chart = remember(natal, medieval) { runCatching {
        if (natal) Condition.chart(eng, Natal.BIRTH, Natal.ASC, medieval) else Condition.chart(eng, now, Angles.ascMc(eng, now).first, medieval) }.getOrNull() }
    val F = remember { DateTimeFormatter.ofPattern("d MMM yyyy") }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Planetary condition", "Sect and solar phase, after Demetra George", accent, onBack) }
        item { Section(if (natal) "Your birth chart" else "The sky now", accent) {
            Row(Modifier.horizontalScroll(rememberScrollState())) {
                FilterChip(!natal, { natal = false }, { Text("Now") }, Modifier.padding(2.dp)); FilterChip(natal, { natal = true }, { Text("Your birth chart") }, Modifier.padding(2.dp))
                FilterChip(!medieval, { medieval = false }, { Text("Hellenistic limits") }, Modifier.padding(2.dp)); FilterChip(medieval, { medieval = true }, { Text("Medieval limits") }, Modifier.padding(2.dp)) }
            if (chart == null) { Text("Not computable for this moment.", color = Dim); return@Section }
            KV("Sect", if (chart.day) "a day chart: the Sun is above the horizon; Jupiter is the benefic of the sect, Saturn its malefic" else "a night chart: the Sun is below the horizon; Venus is the benefic of the sect, Mars its malefic")
            KV("Moon", "${chart.moonPhase8}, ${"%.0f".format(chart.moonElongation)}° from the Sun" + if ((chart.moonElongation < 180) == chart.day) "; rejoices by phase (waxing by day, waning by night)" else "")
            SolarPhaseDial(chart, accent, Modifier.fillMaxWidth().aspectRatio(1f).padding(vertical = 6.dp))
            Text("Combust within ${if (medieval) "12°" else "9°"}, in the heart within ${if (medieval) "17′" else "1°"}, under the beams within 15°. Her letter grades are judgments and are not imitated here; these are the conditions she grades from.", fontSize = 12.sp, color = Dim)
        } }
        if (chart != null) items(chart.rows) { r ->
            val pc = (PLANET_COLOR[r.planet] ?: accent).legibleOnPanel()
            Section("${GLYPH[r.planet] ?: ""} ${r.planet} · ${Natal.format(r.lon)}${if (r.retrograde) " ℞" else ""}", pc, Modifier.semantics { contentDescription = "Condition of ${r.planet}" }) {
                fun yn(b: Boolean?) = when (b) { true -> "yes"; false -> "no"; null -> "n/a" }
                KV("Sect", "${r.sect} planet, ${if (r.sameAsChart) "in sect" else "contrary to the sect"}" + (r.role?.let { "; $it" } ?: ""))
                KV("Rejoices", "by hemisphere ${yn(r.rejoiceHemisphere)} · by sign ${yn(r.rejoiceSign)} · by phase ${yn(r.rejoicePhase)}")
                KV("Motion", "${"%.3f".format(r.motion)}° a day, ${"%.0f".format(r.ratio * 100)}% of the average (Table 20): " + if (r.retrograde) "retrograde, counted slow" else if (r.swift) "faster than average" else "slower than average")
                if (r.elongation != null && r.planet != "Moon") {
                    KV("From the Sun", "${"%.1f".format(r.elongation)}°, ${r.side} side · ${r.visibility}" + if (r.chariot == true && r.elongation!! < 15) " · in its chariot (own domicile, exaltation or bound): protected" else "")
                    KV("Phase", r.phase ?: "")
                }
                r.station?.let { KV("Station", "${it.turning} on ${it.date.format(F)} (within seven days)") }
                r.phasis?.let { KV("Phasis", "${it.kind} on ${it.date.format(F)} (within seven days)") }
                val dayChart = chart.day
                net.magnum.core.Dignities.dignitiesAt(r.planet, r.lon, dayChart).takeIf { it.isNotEmpty() }?.let { KV("Essential dignity", it.joinToString(", ")) }
                val recs = chart.rows.filter { it.planet != r.planet }.mapNotNull { o -> val rc = net.magnum.core.Dignities.reception(r.planet, r.lon, o.planet, o.lon, dayChart)
                    when { rc.mutualByMajor -> "${o.planet} (mutual, by domicile or exaltation)"; rc.mutual -> "${o.planet} (mutual, minor dignities)"; rc.bReceivesA.any { it == "domicile" || it == "exaltation" } -> "received by ${o.planet} (${rc.bReceivesA.first()})"; else -> null } }
                if (recs.isNotEmpty()) KV("Reception", recs.joinToString(" · "))
                val ant = chart.rows.filter { it.planet != r.planet }.mapNotNull { o -> net.magnum.core.Dignities.antisciaContact(r.lon, o.lon)?.let { "$it of ${o.planet}" } }
                if (ant.isNotEmpty()) KV("Antiscia", ant.joinToString(" · ") + " (within 1°)")
                val sunL = chart.rows.firstOrNull { it.planet == "Sun" }?.lon; val moonL = chart.rows.firstOrNull { it.planet == "Moon" }?.lon
                if (!natal && sunL != null && moonL != null) { val p = Petition.check(r.planet, r.lon, r.retrograde, sunL, moonL, dayChart)
                    Text("May ${r.planet} be petitioned now? ${p.passed} of 5", Modifier.padding(top = 8.dp), fontSize = 13.sp, color = pc)
                    p.checks.forEach { c -> Text("${if (c.pass) "✓" else "✗"} ${c.name}: ${c.note}", fontSize = 12.sp, color = if (c.pass) Color(0xFF9FD8A0) else Color(0xFFE0A070)) }
                    Text(p.verdict, fontSize = 12.sp, color = Dim) }
            }
        }
        item { Text("Rules from Ancient Astrology in Theory and Practice vol. 1 (2019), pp. 106-140, 287-326, 366-370, in paraphrase; checked against her two worked charts in this build's tests. Dignities, receptions and antiscia: Ptolemy, Dorotheus, Abu Ma'shar and Lilly (Egyptian bounds, Chaldean faces, Dorothean triplicities).",
            Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/**
 * The Sun's court: each planet placed by its distance from the Sun, morning side to the left, evening to the right, the Sun at the top
 * and the opposition at the bottom. Shaded: under the beams (15 degrees), combustion (9 or 12), and the 7.5 degrees around the opposition
 * where an outer planet is lost in the Sun's glare at night. One ring per planet, Mercury innermost.
 */
@Composable
fun SolarPhaseDial(chart: Condition.Chart, accent: Color, modifier: Modifier = Modifier) {
    val rows = chart.rows.filter { it.planet != "Sun" && it.planet != "Moon" }
    val order = listOf("Mercury", "Venus", "Mars", "Jupiter", "Saturn")
    val ink = Ink.toArgb()
    Canvas(modifier.magnify("Solar phase dial", "Dial").semantics { contentDescription = "Solar phase dial: " + rows.joinToString { "${it.planet} ${"%.0f".format(it.elongation)} degrees, ${it.side}" } }) {
        val cx = size.width / 2; val cy = size.height / 2; val R = minOf(cx, cy) * 0.92f
        fun arc(fromDeg: Float, sweep: Float, r: Float, color: Color) = drawArc(color, -90f + fromDeg, sweep, true, Offset(cx - r, cy - r), Size(2 * r, 2 * r))
        val comb = if (chart.medieval) 12f else 9f
        arc(-15f, 30f, R, Color(0x33FFB347)); arc(-comb, 2 * comb, R, Color(0x55FF7043)); arc(180f - 7.5f, 15f, R, Color(0x335C6BC0))
        drawCircle(accent.copy(alpha = 0.6f), R, Offset(cx, cy), style = Stroke(1.5f))
        drawCircle(Color(0xFFFFD54F), R * 0.09f, Offset(cx, cy - R))
        drawIntoCanvas { cv -> val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = Dim.toArgb(); textSize = R * 0.075f; textAlign = android.graphics.Paint.Align.CENTER }
            cv.nativeCanvas.drawText("morning", cx - R * 0.72f, cy, p); cv.nativeCanvas.drawText("evening", cx + R * 0.72f, cy, p); cv.nativeCanvas.drawText("opposition", cx, cy + R * 0.86f, p) }
        rows.sortedBy { order.indexOf(it.planet) }.forEachIndexed { i, r ->
            val rr = R * (0.30f + 0.13f * i); drawCircle(Color.White.copy(alpha = 0.08f), rr, Offset(cx, cy), style = Stroke(1f))
            val a = Math.toRadians(-90.0 + (if (r.side == "morning") -1 else 1) * (r.elongation ?: 0.0))
            val pos = Offset(cx + rr * cos(a).toFloat(), cy + rr * sin(a).toFloat())
            val pc = (PLANET_COLOR[r.planet] ?: accent).legibleOnPanel()
            drawCircle(pc, R * 0.05f, pos); if (r.retrograde) drawCircle(pc, R * 0.075f, pos, style = Stroke(1.5f))
            drawIntoCanvas { cv -> val p = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { color = ink; textSize = R * 0.09f; textAlign = android.graphics.Paint.Align.CENTER }
                cv.nativeCanvas.drawText(GLYPH[r.planet] ?: r.planet.take(2), pos.x, pos.y - R * 0.07f, p) }
        }
    }
}
