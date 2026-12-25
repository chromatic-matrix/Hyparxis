package net.magnum.ui

import androidx.compose.ui.graphics.drawscope.clipPath
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Instrument
import net.magnum.core.PlanetaryHour
import net.magnum.core.SIGNS
import java.time.ZonedDateTime
import kotlin.math.cos
import androidx.compose.ui.graphics.nativeCanvas
import kotlin.math.sin

/*
 * ARS SACRA: the shared ornament and instrument library of the Suite shell.
 * Roles (A01-A30 of the circle atlas): EngravedDivider / GuillocheBand = reusable decoration (A12),
 * Medallion = bezel (A10, A11), PlanetSeal = modern parametric medallion (A02, A04), CelestialInstrument = the
 * information instrument of the Today hero (A16 Astrolabium, A23 Cosmographia), Folio = illuminated, foldable
 * reading section (A24). Every drawing is original geometry; no historical glyph is redrawn or altered here.
 * All arithmetic lives in core Instrument (unit-tested); these functions only draw.
 */

private fun Color.mix(o: Color, t: Float) = Color(red + (o.red - red) * t, green + (o.green - green) * t, blue + (o.blue - blue) * t, alpha)
private fun polar(c: Offset, r: Float, deg: Double) = Offset(c.x + r * cos(Math.toRadians(deg)).toFloat(), c.y - r * sin(Math.toRadians(deg)).toFloat())

/** Lapis-and-obsidian enamel used behind instruments and medallions (Imperialis flagship surface). */
val Lapis = Color(0xFF182C45)
val Obsidian = Color(0xFF0D141C)

private val glyphPaints = HashMap<Int, Paint>()
private fun glyphPaint(color: Color, px: Float, bold: Boolean = false): Paint {
    val p = glyphPaints.getOrPut(if (bold) 1 else 0) { Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER } }
    p.color = color.toArgb(); p.textSize = px; p.typeface = if (bold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
    return p
}
/** Draws a symbol (planet or sign glyph) centred on [at]. Uses the system symbol fonts; text, so it stays real Unicode. */
fun DrawScope.glyph(text: String, at: Offset, px: Float, color: Color, bold: Boolean = false) = drawIntoCanvas { c ->
    val p = glyphPaint(color, px, bold); val fm = p.fontMetrics
    c.nativeCanvas.drawText(text + "︎", at.x, at.y - (fm.ascent + fm.descent) / 2f, p)
}

// ---------------------------------------------------------------- dividers and bands

/** A guilloché band: four phase-shifted engraved waves crossing in a chain, the classic banknote and watch-dial rule (A12). */
@Composable
fun GuillocheBand(accent: Color, modifier: Modifier = Modifier, height: Dp = 10.dp) {
    Canvas(modifier.fillMaxWidth().height(height)) {
        val mid = size.height / 2; val amp = size.height * 0.42f; val lam = size.height * 2.6f
        for (m in 0 until 4) {
            val p = Path(); var x = 0f; p.moveTo(0f, mid)
            while (x <= size.width) { p.lineTo(x, mid + amp * sin(2 * Math.PI * x / lam + m * Math.PI / 2).toFloat()); x += 2f }
            drawPath(p, accent.copy(alpha = if (m % 2 == 0) 0.55f else 0.3f), style = Stroke(0.9f))
        }
        drawLine(accent.copy(alpha = 0.5f), Offset(0f, 0.5f), Offset(size.width, 0.5f), 0.8f)
        drawLine(accent.copy(alpha = 0.5f), Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f), 0.8f)
    }
}

/** A chapter divider: two fading rules meeting a small eight-rayed rosette. */
@Composable
fun EngravedDivider(accent: Color, modifier: Modifier = Modifier) {
    // the art skin at Rich and Maximal: the area's painted divider bar instead
    if (decorOn() && ornamentDensity() >= OrnamentDensity.RICH && PaintedDivider(LocalArtArea.current, modifier, 20.dp)) return
    Canvas(modifier.fillMaxWidth().height(16.dp)) {
        val c = Offset(size.width / 2, size.height / 2); val r = size.height * 0.42f
        drawLine(Brush.horizontalGradient(listOf(Color.Transparent, accent), 0f, c.x - r * 1.6f), Offset(0f, c.y), Offset(c.x - r * 1.6f, c.y), 1.1f)
        drawLine(Brush.horizontalGradient(listOf(accent, Color.Transparent), c.x + r * 1.6f, size.width), Offset(c.x + r * 1.6f, c.y), Offset(size.width, c.y), 1.1f)
        for (i in 0 until 8) { val a = i * 45.0; drawLine(accent.copy(alpha = if (i % 2 == 0) 0.95f else 0.55f), c, polar(c, if (i % 2 == 0) r else r * 0.6f, a), 1.1f) }
        drawCircle(accent, r * 0.28f, c); drawCircle(Obsidian, r * 0.14f, c)
    }
}

// ---------------------------------------------------------------- medallions

/**
 * Metallurgia Sacra: the metal of each planet (Agrippa, Three Books I.24-30: Saturn lead, Jupiter tin, Mars iron,
 * Sun gold, Venus copper, Mercury quicksilver, Moon silver), as colours for the medallion bezels.
 */
val PLANET_METAL = mapOf("Saturn" to Color(0xFF6F757E), "Jupiter" to Color(0xFFAFB9C3), "Mars" to Color(0xFF8A5A48), "Sun" to Color(0xFFD4AF37),
    "Venus" to Color(0xFFB87333), "Mercury" to Color(0xFFCBD0D8), "Moon" to Color(0xFFDADCE6))

/**
 * Draws a hammered-metal bezel with granulation (a ring of tiny beads, each with its own highlight) around a cloisonné
 * enamel field (A10 Galeria Planetarum, A11 Metallum et Gemmae).
 */
fun DrawScope.bezel(accent: Color, field: Color = Lapis) {
    val c = center; val r = size.minDimension / 2
    val light = accent.mix(Color.White, 0.5f); val dark = accent.mix(Color.Black, 0.6f)
    drawCircle(Brush.sweepGradient(listOf(light, dark, accent, light, dark, accent, light, dark, light), c), r, c)
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), c + Offset(-r * 0.35f, -r * 0.35f), r * 0.9f), r, c)  // raking light
    drawCircle(dark, r * 0.86f, c, style = Stroke(r * 0.025f))
    drawCircle(Brush.radialGradient(listOf(field.mix(Color.White, 0.18f), field, field.mix(Obsidian, 0.7f)), c + Offset(-r * 0.12f, -r * 0.15f), r * 0.95f), r * 0.82f, c)
    drawCircle(light.copy(alpha = 0.55f), r * 0.82f, c, style = Stroke(r * 0.018f))                                   // cloisonné wire
    val beads = if (r > 60f) 56 else if (r > 30f) 32 else 20
    for (i in 0 until beads) { val o = polar(c, r * 0.93f, i * 360.0 / beads); val br = r * 0.03f
        drawCircle(dark, br * 1.15f, o + Offset(br * 0.25f, br * 0.25f)); drawCircle(accent, br, o); drawCircle(Color.White.copy(alpha = 0.65f), br * 0.38f, o + Offset(-br * 0.3f, -br * 0.3f)) }
}

/**
 * Damask (Textura Sacra, A21): a quiet woven lattice of ogee cells with a small four-petalled flower in each, drawn once
 * per size at low contrast behind hero bands, never under body text.
 */
fun Modifier.damask(color: Color, alpha: Float = 0.07f, cell: Float = 46f): Modifier = this.drawWithCache {
    val p = Path(); val h = cell * 1.25f
    var y = -h; var row = 0
    while (y < size.height + h) { var x = if (row % 2 == 0) 0f else cell / 2
        while (x < size.width + cell) {
            p.moveTo(x, y); p.cubicTo(x + cell * 0.35f, y + h * 0.25f, x + cell * 0.15f, y + h * 0.5f, x + cell * 0.5f, y + h * 0.5f)
            p.moveTo(x + cell, y); p.cubicTo(x + cell * 0.65f, y + h * 0.25f, x + cell * 0.85f, y + h * 0.5f, x + cell * 0.5f, y + h * 0.5f)
            val fc = Offset(x + cell * 0.5f, y + h * 0.5f + h * 0.5f)
            for (k in 0 until 4) { val a = Math.toRadians(45.0 + k * 90.0); val tip = Offset(fc.x + cell * 0.12f * cos(a).toFloat(), fc.y + cell * 0.12f * sin(a).toFloat())
                p.moveTo(fc.x, fc.y); p.quadraticBezierTo(fc.x + cell * 0.09f * cos(a + 0.6).toFloat(), fc.y + cell * 0.09f * sin(a + 0.6).toFloat(), tip.x, tip.y)
                p.quadraticBezierTo(fc.x + cell * 0.09f * cos(a - 0.6).toFloat(), fc.y + cell * 0.09f * sin(a - 0.6).toFloat(), fc.x, fc.y) }
            x += cell }
        y += h * 0.5f; row++ }
    onDrawBehind { drawPath(p, color.copy(alpha = alpha), style = Stroke(1f)) }
}

/** A round metal-framed medallion holding any content. */
@Composable
fun BezelMedallion(size: Dp, accent: Color, modifier: Modifier = Modifier, field: Color = Lapis, content: @Composable BoxScope.() -> Unit) {
    Box(modifier.size(size).drawBehind { bezel(accent, field) }, contentAlignment = Alignment.Center, content = content)
}

/** Draws the star polygon of a planet's number inside the current bounds (Saturn 3 ... Moon 9). */
fun DrawScope.planetStar(planet: String, color: Color, radius: Float, rotDeg: Double = 90.0, width: Float = 1.4f) {
    val n = Instrument.ORDER[planet] ?: return; val k = Instrument.starStep(n); val c = center
    val pts = (0 until n).map { polar(c, radius, rotDeg + it * 360.0 / n) }
    for (cyc in Instrument.starCycles(n, k)) {
        val p = Path(); p.moveTo(pts[cyc[0]].x, pts[cyc[0]].y); for (i in 1 until cyc.size) p.lineTo(pts[cyc[i]].x, pts[cyc[i]].y); p.close()
        drawPath(p, color, style = Stroke(width, join = StrokeJoin.Round))
    }
    drawCircle(color.copy(alpha = 0.5f), radius, c, style = Stroke(width * 0.6f))
}

/**
 * A planet medallion: a bezel in the planet's colour, the star polygon of its number from Agrippa's squares
 * (a modern design, labelled as such in its description) and the planet's glyph at the heart (A04 Septem Regna).
 */
@Composable
fun PlanetSeal(planet: String, size: Dp, modifier: Modifier = Modifier, onClick: (() -> Unit)? = null) {
    val pc = PLANET_COLOR[planet] ?: Gold
    val n = Instrument.ORDER[planet] ?: 0
    val stone = if (planet == "Saturn") null else RealStone.of(planet)   // Saturn keeps his dark ground
    val m = modifier.size(size).semantics { contentDescription = "$planet medallion, star of $n points (modern design)" }
        .let { if (onClick != null) it.clip(CircleShape).clickable(onClick = onClick) else it }
    Canvas(m) {
        bezel(PLANET_METAL[planet] ?: pc.mix(Gold, 0.35f), field = pc.mix(Obsidian, 0.55f))
        val r = this.size.minDimension / 2
        if (stone != null) { val q = r * 0.81f; val hole = Path().apply { addOval(androidx.compose.ui.geometry.Rect(center.x - q, center.y - q, center.x + q, center.y + q)) }   // the planet's own stone, domed
            clipPath(hole) { drawImage(stone, dstOffset = androidx.compose.ui.unit.IntOffset((center.x - q).toInt(), (center.y - q).toInt()), dstSize = androidx.compose.ui.unit.IntSize((2 * q).toInt() + 1, (2 * q).toInt() + 1))
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = .30f), Color.Transparent, Color.Black.copy(alpha = .62f)), center + Offset(-q * .35f, -q * .4f), q * 1.7f), q, center) } }
        planetStar(planet, pc.mix(Color.White, 0.35f), r * 0.66f, width = (r * 0.035f).coerceAtLeast(1f))
        drawCircle(Obsidian.copy(alpha = 0.85f), r * 0.3f, center)
        glyph(GLYPH[planet] ?: "?", center, r * 0.42f, pc.mix(Color.White, 0.5f), bold = true)
    }
}

// ---------------------------------------------------------------- folio (illuminated foldable section)

/**
 * An illuminated, foldable reading section: an initial set in a small gilt frame, the title in the display face,
 * an engraved rule, and the body. Folded state survives rotation and process death. Plain surface: no texture under text.
 */
@Composable
fun Folio(title: String, accent: Color = Gold, initiallyOpen: Boolean = false, key: String = title, summary: String = "", content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable(key) { mutableStateOf(initiallyOpen) }
    val shape = RoundedCornerShape(14.dp)
    val corners = if (decorOn()) LocalCornerStyle.current else null
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp).clip(shape)
        .background(Brush.verticalGradient(listOf(Panel, Panel.mix(Night, 0.35f))))
        .border(1.dp, Brush.verticalGradient(listOf(accent.copy(alpha = 0.7f), accent.copy(alpha = 0.15f))), shape)
        .then(if (corners != null) Modifier.cornerPieces(corners, accent, 14.dp) else Modifier)) {
        Row(Modifier.fillMaxWidth().clickable { open = !open }.semantics { role = Role.Button; stateDescription = if (open) "Open" else "Folded" }
            .padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            val initial = title.firstOrNull { it.isLetter() }?.uppercase() ?: "✦"
            Box(Modifier.size(34.dp).drawBehind {
                drawRoundRect(Brush.linearGradient(listOf(accent.mix(Color.White, 0.3f), accent.mix(Color.Black, 0.45f))), cornerRadius = androidx.compose.ui.geometry.CornerRadius(6f), style = Stroke(2.2f))
                drawRoundRect(Lapis, topLeft = Offset(3f, 3f), size = Size(size.width - 6f, size.height - 6f), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4f))
                for (corner in listOf(Offset(5f, 5f), Offset(size.width - 5f, 5f), Offset(5f, size.height - 5f), Offset(size.width - 5f, size.height - 5f))) drawCircle(accent, 1.6f, corner)
            }, contentAlignment = Alignment.Center) { Text(initial, color = accent, fontSize = 19.sp, fontFamily = TitleFont, fontWeight = FontWeight.Bold) }
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(title, color = Ink, fontSize = 16.sp, fontFamily = TitleFont)
                if (summary.isNotBlank()) Text(summary, color = Soft, fontSize = 12.sp, maxLines = 2)
            }
            Text(if (open) "▴" else "▾", color = accent, fontSize = 18.sp)
        }
        if (open) Column(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 14.dp)) {
            Flourish(accent, Modifier.fillMaxWidth().padding(bottom = 8.dp), centered = true); content()
        }
    }
}

/** An enamel action card: emblem on the left, a title, a line of status, and the whole card is one button. */
@Composable
fun EnamelCard(title: String, line: String, accent: Color = Gold, modifier: Modifier = Modifier, emblem: @Composable () -> Unit, onClick: () -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val corners = if (decorOn()) LocalCornerStyle.current else null
    Row(modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 5.dp).clip(shape)
        .background(Brush.horizontalGradient(listOf(Lapis.mix(Panel, 0.4f), Panel)))
        .border(1.dp, accent.copy(alpha = 0.45f), shape)
        .then(if (corners != null) Modifier.cornerPieces(corners, accent, 16.dp) else Modifier).clickable(onClick = onClick).semantics(mergeDescendants = true) { role = Role.Button }
        .padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        emblem()
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(title, color = Ink, fontSize = 16.sp, fontFamily = TitleFont, maxLines = 2)
            if (line.isNotBlank()) Text(line, color = Soft, fontSize = 13.sp, maxLines = 3)
        }
        Text("›", color = accent, fontSize = 24.sp)
    }
}

/** A parametric emblem for tool tiles: a ring and the star {n/k}, optionally with a glyph or letter at the heart. */
@Composable
fun ToolEmblem(n: Int, accent: Color, size: Dp = 44.dp, mark: String = "") {
    Canvas(Modifier.size(size)) {
        bezel(accent, Obsidian)
        val r = this.size.minDimension / 2; val k = Instrument.starStep(n); val c = center
        val pts = (0 until n).map { polar(c, r * 0.6f, 90.0 + it * 360.0 / n) }
        for (cyc in Instrument.starCycles(n, k)) { val p = Path(); p.moveTo(pts[cyc[0]].x, pts[cyc[0]].y); for (i in 1 until cyc.size) p.lineTo(pts[cyc[i]].x, pts[cyc[i]].y); p.close()
            drawPath(p, accent.mix(Color.White, 0.3f), style = Stroke((r * 0.05f).coerceAtLeast(1f))) }
        if (mark.isNotBlank()) { drawCircle(Obsidian, r * 0.28f, c); glyph(mark, c, r * 0.38f, accent.mix(Color.White, 0.4f), bold = true) }
    }
}

// ---------------------------------------------------------------- the celestial instrument (Today hero)

/** The share of the instrument's radius used by the dial; the rest holds the ring of sacred names. */
private const val INNER = 0.86f
/** The seven planets' Hebrew names as Liber 777 and the Golden Dawn spell them. */
val HEBREW_PLANET = mapOf("Saturn" to "שבתאי", "Jupiter" to "צדק", "Mars" to "מאדים", "Sun" to "שמש", "Venus" to "נגה", "Mercury" to "כוכב", "Moon" to "לבנה")

/** What the instrument shows: computed by the engine off the main thread, never estimated here. */
data class SkyNow(val now: ZonedDateTime, val lons: Map<String, Double>, val asc: Double, val hours: List<PlanetaryHour>,
                  val hourRuler: String, val moonElongation: Double, val moonPhase: String, val moonLit: Int, val retro: Set<String> = emptySet())

private fun stars(seed: Int, n: Int): List<Triple<Float, Float, Float>> { val r = java.util.Random(seed.toLong()); return List(n) { Triple(r.nextFloat(), r.nextFloat(), 0.3f + r.nextFloat() * 0.7f) } }

/** Where each planet is drawn (for drawing and for tap hit-tests alike). */
fun planetSpots(sky: SkyNow, c: Offset, R: Float): Map<String, Offset> {
    val rings = Instrument.rings(sky.lons)
    return sky.lons.mapValues { (p, lon) -> polar(c, R * (0.70f - 0.075f * (rings[p] ?: 0)), Instrument.eclipticAngle(lon, sky.asc)) }
}

/**
 * The Today hero: an astrolabe of the present moment.
 * Outer band: the ecliptic, signs and degree scale, turned so the rising degree is at the left (east) as on a chart.
 * Middle: the seven planets at their computed longitudes. Inner: the dial of the 24 unequal planetary hours, day across
 * the top and night across the bottom, with the present hour lit and a needle at the present moment. Heart: the Moon's
 * phase from its elongation, in a guilloché rosette. Tap a planet to open it; tap anywhere else to open the Cosmos.
 */
@Composable
fun CelestialInstrument(sky: SkyNow, accent: Color, modifier: Modifier = Modifier, onPlanet: (String) -> Unit = {}, onOpen: () -> Unit = {}) {
    val desc = remember(sky) { Instrument.describe(sky.lons, sky.asc, sky.hourRuler, sky.moonPhase, sky.moonLit) }
    val starField = remember { stars(7, 150) }
    Box(modifier.fillMaxWidth().aspectRatio(1f).padding(10.dp)
        .semantics { contentDescription = "Celestial instrument. $desc Around it, the Hebrew names of the seven planets. Double tap to open the Cosmos."; role = Role.Button }
        .pointerInput(sky) { detectTapGestures { tap ->
            val c = Offset(size.width / 2f, size.height / 2f); val R = minOf(size.width, size.height) / 2f * INNER
            val hit = planetSpots(sky, c, R).minByOrNull { (it.value - tap).getDistance() }
            if (hit != null && (hit.value - tap).getDistance() < R * 0.09f) onPlanet(hit.key) else onOpen()
        } }
        .drawWithCache {
            val c = Offset(size.width / 2, size.height / 2); val R = size.minDimension / 2 * INNER
            val ticks = Path()
            for (d in 0 until 360) { val len = when { d % 30 == 0 -> 0.12f; d % 5 == 0 -> 0.045f; else -> 0.022f }
                val a = Instrument.eclipticAngle(d.toDouble(), sky.asc); val p1 = polar(c, R * 0.955f, a); val p2 = polar(c, R * (0.955f - len), a)
                ticks.moveTo(p1.x, p1.y); ticks.lineTo(p2.x, p2.y) }
            val rosette = Path(); val rr = R * 0.30f
            // hypotrochoid rosette (engraved centre, A12): 9 lobes, drawn once
            var t = 0.0; val k = 9; val first = Offset(c.x + rr, c.y); rosette.moveTo(first.x, first.y)
            while (t <= 2 * Math.PI + 0.01) { val x = rr * (0.62 * cos(t) + 0.38 * cos(k * t)); val y = rr * (0.62 * sin(t) - 0.38 * sin(k * t)); rosette.lineTo(c.x + x.toFloat(), c.y + y.toFloat()); t += 0.01 }
            val arcs = Instrument.hourArcs(sky.hours)
            onDrawBehind {
                // Micrographia Divina: the Hebrew names of the seven planets (Liber 777, the planets' Hebrew names, Golden Dawn
                // spelling), in Chaldean order around the instrument, each word whole and upright to its arc (no letters reversed)
                drawCircle(accent.copy(alpha = 0.55f), R * 1.13f, c, style = Stroke(1.2f)); drawCircle(accent.copy(alpha = 0.35f), R * 1.005f, c, style = Stroke(1f))
                net.magnum.core.CHALDEAN.forEachIndexed { i, p -> val a = 90.0 - i * 360.0 / 7; val at = polar(c, R * 1.067f, a)
                    drawIntoCanvas { cv -> val nc = cv.nativeCanvas; nc.save(); nc.rotate((if (sin(Math.toRadians(a)) < -0.01) 270 - a else 90 - a).toFloat(), at.x, at.y)
                        val pt = glyphPaint((PLANET_COLOR[p] ?: accent).mix(accent, 0.5f), R * 0.072f, bold = true); val fm = pt.fontMetrics
                        nc.drawText(HEBREW_PLANET[p] ?: "", at.x, at.y - (fm.ascent + fm.descent) / 2f, pt); nc.restore() }
                    val mid = polar(c, R * 1.067f, a - 360.0 / 14)
                    drawCircle(accent.copy(alpha = 0.7f), R * 0.012f, mid) }
                // field and stars (atmosphere, static: no animation on the dashboard)
                drawCircle(Brush.radialGradient(listOf(Lapis.mix(Color.White, 0.06f), Lapis, Obsidian), c, R), R, c)
                starField.forEach { (x, y, b) -> val p = Offset(c.x + (x - 0.5f) * 2 * R, c.y + (y - 0.5f) * 2 * R)
                    if ((p - c).getDistance() < R * 0.95f) drawCircle(Color.White.copy(alpha = 0.18f * b), 0.6f + b, p) }
                // outer metal ring and the ecliptic band
                drawCircle(Brush.sweepGradient(listOf(accent.mix(Color.White, 0.4f), accent.mix(Color.Black, 0.5f), accent, accent.mix(Color.Black, 0.5f), accent.mix(Color.White, 0.4f)), c), R, c, style = Stroke(R * 0.035f))
                drawCircle(accent.copy(alpha = 0.12f), R * 0.86f, c, style = Stroke(R * 0.17f))
                drawPath(ticks, accent.copy(alpha = 0.85f), style = Stroke(1f))
                drawCircle(accent.copy(alpha = 0.6f), R * 0.775f, c, style = Stroke(1f))
                for (i in 0 until 12) glyph(net.magnum.core.SIGN_GLYPHS[i], polar(c, R * 0.835f, Instrument.eclipticAngle(i * 30.0 + 15.0, sky.asc)), R * 0.075f, accent.mix(Color.White, 0.25f))
                // horizon line (rising degree left, setting right) with labels
                drawLine(accent.copy(alpha = 0.35f), polar(c, R * 0.95f, 180.0), polar(c, R * 0.95f, 0.0), 1f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(6f, 6f)))
                // the 24 unequal hours
                arcs.forEachIndexed { i, (start, sweep) ->
                    val h = sky.hours[i]; val pc = PLANET_COLOR[h.ruler] ?: accent; val lit = !sky.now.isBefore(h.start) && sky.now.isBefore(h.end)
                    drawArc(pc.copy(alpha = if (lit) 0.85f else if (h.isDay) 0.28f else 0.16f), -start.toFloat(), -sweep.toFloat(), false,
                        topLeft = Offset(c.x - R * 0.5f, c.y - R * 0.5f), size = Size(R, R), style = Stroke(R * (if (lit) 0.12f else 0.09f)))
                    if (lit) glyph(GLYPH[h.ruler] ?: "", polar(c, R * 0.5f, start + sweep / 2), R * 0.07f, Obsidian, bold = true)
                }
                drawCircle(accent.copy(alpha = 0.5f), R * 0.555f, c, style = Stroke(1f)); drawCircle(accent.copy(alpha = 0.5f), R * 0.445f, c, style = Stroke(1f))
                Instrument.hourAngle(sky.now, sky.hours)?.let { a -> drawLine(accent, polar(c, R * 0.36f, a), polar(c, R * 0.62f, a), 2.2f, cap = StrokeCap.Round); drawCircle(accent, R * 0.018f, polar(c, R * 0.62f, a)) }
                // rosette and Moon
                drawPath(rosette, accent.copy(alpha = 0.32f), style = Stroke(0.9f))
                val mr = R * 0.13f
                drawCircle(Color(0xFF1C2230), mr, c)
                val f = Instrument.litFraction(sky.moonElongation).toFloat(); val waxing = sky.moonElongation < 180.0
                val litCol = Color(0xFFE9E4D2)
                val half = Path().apply { addArc(androidx.compose.ui.geometry.Rect(c, mr), if (waxing) -90f else 90f, 180f) }
                drawPath(half, litCol)
                val ex = mr * kotlin.math.abs(1f - 2f * f)
                drawOval(if (f < 0.5f) Color(0xFF1C2230) else litCol, Offset(c.x - ex, c.y - mr), Size(ex * 2, mr * 2))
                drawCircle(accent.copy(alpha = 0.7f), mr, c, style = Stroke(1.2f))
                // planets
                planetSpots(sky, c, R).forEach { (p, at) ->
                    val pc = PLANET_COLOR[p] ?: accent; val big = p == "Sun" || p == "Moon"; val pr = R * (if (big) 0.06f else 0.048f)
                    drawLine(pc.copy(alpha = 0.5f), polar(c, R * 0.775f, Instrument.eclipticAngle(sky.lons.getValue(p), sky.asc)), at, 0.8f)
                    drawCircle(Obsidian, pr, at); drawCircle(pc, pr, at, style = Stroke(1.6f))
                    glyph(GLYPH[p] ?: "", at, pr * 1.3f, pc.mix(Color.White, 0.35f), bold = true)
                    if (p in sky.retro) glyph("R", at + Offset(pr * 1.05f, -pr * 0.95f), pr * 0.85f, Warn, bold = true)
                }
                // east / west keys
                glyph("E", polar(c, R * 0.995f, 180.0) + Offset(R * 0.035f, 0f), R * 0.045f, accent.copy(alpha = 0.8f), bold = true)
                glyph("W", polar(c, R * 0.995f, 0.0) - Offset(R * 0.04f, 0f), R * 0.045f, accent.copy(alpha = 0.8f), bold = true)
            }
        })
}

/** The Septem Regna strip: the seven planet medallions in Chaldean order, the ruler of the day lifted and haloed. Decorative (no action). */
@Composable
fun SevenRealmsStrip(dayRuler: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(horizontal = 6.dp).semantics(mergeDescendants = true) { contentDescription = "The seven planets; $dayRuler rules today" },
        horizontalArrangement = Arrangement.SpaceEvenly, verticalAlignment = Alignment.Bottom) {
        net.magnum.core.CHALDEAN.forEach { p -> val today = p == dayRuler
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(bottom = if (today) 8.dp else 0.dp)) {
                if (today) Canvas(Modifier.size(58.dp)) { drawCircle(Brush.radialGradient(listOf((PLANET_COLOR[p] ?: Gold).copy(alpha = 0.55f), Color.Transparent)), size.minDimension / 2) }
                PlanetSeal(p, if (today) 48.dp else 38.dp)
            }
        }
    }
}

/** A chapter hero for a top-level hall: lapis field, title in the display face, motto, the seven realms, a guilloche band. */
@Composable
fun ChapterHero(title: String, subtitle: String, motto: String, dayRuler: String) {
    val wall = if (LightPage) null else RealStone.of("Moon")
    Column(Modifier.fillMaxWidth().then(if (wall != null) Modifier.slab(wall, .68f, false) else Modifier.background(Brush.verticalGradient(listOf(Lapis, Lapis.mix(Night, 0.5f), Night))).damask(Gold)).statusBarsPadding().padding(top = 14.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, color = Ink, fontSize = 28.sp, fontFamily = TitleFont)
        Text(subtitle, color = Soft, fontSize = 13.sp)
        if (motto.isNotBlank()) Text(motto, color = Gold.copy(alpha = 0.85f), fontSize = 12.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.padding(horizontal = 24.dp, vertical = 4.dp))
        SevenRealmsStrip(dayRuler, Modifier.padding(vertical = 8.dp))
        // Intertextura Sacra: the day's divine name in Hebrew and Theban, on one baseline between engraved rules
        InscriptionBand(dayRuler, Modifier.padding(horizontal = 14.dp), height = 20.dp)
    }
}
