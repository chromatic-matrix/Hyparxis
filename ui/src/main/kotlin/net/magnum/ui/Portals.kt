package net.magnum.ui

import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlin.math.cos
import kotlin.math.sin

/*
 * Portae: the way from one room of the app into another. Each door is a lancet arch in engraved metal, its own sigil
 * medallion under the keystone, the room's name in the display face and a line saying what is inside. A point of light
 * walks the arch while the screen is open (when full effects are on and the system has not asked for reduced motion);
 * a tap gives a small haptic knock and a flash of gold through the doorway.
 *
 * The star in each medallion is a design, not a traditional seal: the number of points is chosen for the room
 * (for example 15 for the fifteen Behenian stars, 28 ticks for the mansions).
 */

private fun Color.blend(o: Color, t: Float) = Color(red + (o.red - red) * t, green + (o.green - green) * t, blue + (o.blue - blue) * t, alpha)
private fun pol(c: Offset, r: Float, deg: Double) = Offset(c.x + r * cos(Math.toRadians(deg)).toFloat(), c.y - r * sin(Math.toRadians(deg)).toFloat())

/** One doorway: [mark] is drawn at the heart of the medallion, [points] sets its star; [motto] is a small inscription. */
data class Portal(val title: String, val gloss: String, val mark: String, val points: Int = 7, val tint: Color? = null, val motto: String = "", val onClick: () -> Unit)

/** The arch outline: straight jambs, then two arcs meeting in a point (a lancet), springing at [spring] of the width. */
private fun lancet(size: Size, spring: Float = 0.55f): Path {
    val w = size.width; val h = size.height; val a = (w * spring).coerceAtMost(h * 0.45f)
    return Path().apply {
        moveTo(0f, h); lineTo(0f, a)
        cubicTo(0f, a * 0.42f, w * 0.2f, a * 0.07f, w / 2f, 0f)
        cubicTo(w * 0.8f, a * 0.07f, w, a * 0.42f, w, a)
        lineTo(w, h); close()
    }
}
private val LancetShape = GenericShape { s, _ -> addPath(lancet(s)) }

private fun starK(n: Int): Int = if (n <= 9) net.magnum.core.Instrument.starStep(n) else ((n - 1) / 2 downTo 2).firstOrNull { gcdI(n, it) == 1 } ?: 1
private tailrec fun gcdI(a: Int, b: Int): Int = if (b == 0) a else gcdI(b, a % b)

/** A sigil medallion: metal bezel, a star of [n] points turned by [turn] degrees, and [mark] at the heart. */
fun DrawScope.sigilMedallion(n: Int, mark: String, accent: Color, turn: Float = 0f) {
    bezel(accent, Obsidian)
    val r = size.minDimension / 2; val c = center
    rotate(turn, c) {
        val k = starK(n); val pts = (0 until n).map { pol(c, r * 0.62f, 90.0 + it * 360.0 / n) }
        for (cyc in net.magnum.core.Instrument.starCycles(n, k)) { val p = Path(); p.moveTo(pts[cyc[0]].x, pts[cyc[0]].y); for (i in 1 until cyc.size) p.lineTo(pts[cyc[i]].x, pts[cyc[i]].y); p.close()
            drawPath(p, accent.blend(Color.White, 0.35f), style = Stroke((r * 0.035f).coerceAtLeast(1f), join = StrokeJoin.Round)) }
        for (i in 0 until n) drawCircle(accent.blend(Color.White, 0.6f), (r * 0.025f).coerceAtLeast(1f), pts[i])
    }
    if (mark.isNotBlank()) { drawCircle(Obsidian.copy(alpha = 0.92f), r * 0.31f, c); drawCircle(accent.copy(alpha = 0.7f), r * 0.31f, c, style = Stroke(1.2f))
        glyph(mark, c, r * (if (mark.length > 2) 0.24f else 0.4f), accent.blend(Color.White, 0.55f), bold = true) }
}

@Composable
fun portalMotion(): State<Float> {
    val still = net.magnum.core.Settings.effects != "full" || reducedMotion()
    return if (still) remember { mutableFloatStateOf(-1f) }
    else rememberInfiniteTransition(label = "portae").animateFloat(0f, 1f, infiniteRepeatable(tween(7000, easing = LinearEasing)), label = "walk")
}

/**
 * A gallery of doorways, two to a row, under an engraved heading. Replaces lists of plain text links.
 * [title] is set in small capitals with a guilloché band beneath; [motto] is optional.
 */
@Composable
fun PortalGallery(title: String, portals: List<Portal>, accent: Color = Gold, motto: String = "", modifier: Modifier = Modifier) {
    val walk by portalMotion()
    Column(modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 8.dp)) {
        if (title.isNotBlank()) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text("✦", color = accent, fontSize = 12.sp)
                Text(title.uppercase(), Modifier.padding(horizontal = 8.dp), color = accent, fontFamily = TitleFont, fontSize = 13.sp, letterSpacing = 2.5.sp)
                Box(Modifier.weight(1f)) { GuillocheBand(accent, Modifier.fillMaxWidth(), 8.dp) }
            }
            if (motto.isNotBlank()) Text(motto, Modifier.padding(start = 26.dp, top = 2.dp), color = Soft, fontSize = 12.sp, fontFamily = BookFont)
            Spacer(Modifier.height(8.dp))
        }
        portals.chunked(2).forEachIndexed { row, pair ->
            Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max).padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                pair.forEachIndexed { i, p -> PortalDoor(p, accent, walk, (row * 2 + i) * 0.137f, Modifier.weight(1f).fillMaxHeight()) }
                if (pair.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

/** One lancet doorway (see [PortalGallery]). [phase] offsets the walking light so neighbouring doors do not move in step. */
@Composable
fun PortalDoor(p: Portal, accent: Color, walk: Float, phase: Float, modifier: Modifier = Modifier) {
    val tint = p.tint ?: accent
    val slab = DoorStones.of(p.title)
    val src = remember { MutableInteractionSource() }
    val pressed by src.collectIsPressedAsState()
    val sc by animateFloatAsState(if (pressed) 0.955f else 1f, spring(dampingRatio = 0.55f, stiffness = 600f), label = "press")
    val flash = remember { Animatable(0f) }
    val scope = rememberCoroutineScope(); val haptic = LocalHapticFeedback.current
    Box(modifier.heightIn(min = 196.dp).scale(sc).clip(LancetShape)
        .then(if (slab == null) Modifier.background(Brush.verticalGradient(listOf(tint.blend(Lapis, 0.55f).copy(alpha = 0.95f), Lapis.blend(Obsidian, 0.55f), Obsidian))).damask(tint, 0.08f, 34f) else Modifier.stoneDoor(slab))
        .clickable(src, null) { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            scope.launch { flash.snapTo(1f); flash.animateTo(0f, tween(420, easing = FastOutSlowInEasing)) }; p.onClick() }
        .semantics(mergeDescendants = true) { role = Role.Button; contentDescription = p.title }
        .drawWithContent {
            drawContent()
            val outline = lancet(size)
            val metal = Brush.sweepGradient(listOf(tint.blend(Color.White, 0.55f), tint.blend(Color.Black, 0.5f), tint, tint.blend(Color.White, 0.4f), tint.blend(Color.Black, 0.5f), tint.blend(Color.White, 0.55f)), Offset(size.width / 2, size.height * 0.35f))
            drawPath(outline, metal, style = Stroke(3.2.dp.toPx()))
            val ins = 6.dp.toPx()
            translateInset(ins) { drawPath(lancet(Size(size.width - 2 * ins, size.height - 2 * ins)), tint.copy(alpha = 0.45f), style = Stroke(1f)) }
            // keystone and springing beads
            val a = (size.width * 0.55f).coerceAtMost(size.height * 0.45f)
            val ks = Offset(size.width / 2, 9.dp.toPx()); val d = 4.dp.toPx()
            drawPath(Path().apply { moveTo(ks.x, ks.y - d); lineTo(ks.x + d, ks.y); lineTo(ks.x, ks.y + d); lineTo(ks.x - d, ks.y); close() }, tint.blend(Color.White, 0.5f))
            for (x in listOf(ins + 2f, size.width - ins - 2f)) { drawCircle(tint.blend(Color.Black, 0.4f), 3.4.dp.toPx(), Offset(x, a)); drawCircle(tint.blend(Color.White, 0.55f), 2.4.dp.toPx(), Offset(x, a)) }
            // the walking light
            if (walk >= 0f) { val pm = PathMeasure().apply { setPath(outline, true) }; val L = pm.length
                val pos = pm.getPosition(((walk + phase) % 1f) * L)
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.85f), tint.copy(alpha = 0.35f), Color.Transparent), pos, 16.dp.toPx()), 16.dp.toPx(), pos) }
            if (flash.value > 0f) drawRect(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.55f * flash.value), tint.copy(alpha = 0.35f * flash.value), Color.Transparent),
                Offset(size.width / 2, size.height * 0.36f), size.maxDimension * (0.4f + 0.6f * (1f - flash.value))))
        }) {
        Column(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 26.dp, bottom = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            val turn = if (walk >= 0f) ((walk + phase) % 1f) * 360f / p.points.coerceAtLeast(1) else 0f
            Canvas(Modifier.size(62.dp)) { sigilMedallion(p.points, p.mark, tint, turn) }
            Spacer(Modifier.height(8.dp))
            Text(p.title, color = Ink, fontFamily = TitleFont, fontSize = 15.sp, lineHeight = 18.sp, textAlign = TextAlign.Center, maxLines = 3)
            Box(Modifier.padding(vertical = 5.dp).width(46.dp).height(1.dp).background(Brush.horizontalGradient(listOf(Color.Transparent, tint, Color.Transparent))))
            Text(p.gloss, color = Soft, fontSize = 11.5.sp, lineHeight = 14.sp, textAlign = TextAlign.Center, maxLines = 4, fontFamily = BookFont)
            if (p.motto.isNotBlank()) Text(p.motto.uppercase(), Modifier.padding(top = 4.dp), color = tint.copy(alpha = 0.8f), fontSize = 8.5.sp, letterSpacing = 1.6.sp, textAlign = TextAlign.Center, maxLines = 2)
        }
    }
}

private inline fun DrawScope.translateInset(px: Float, block: DrawScope.() -> Unit) { drawContext.transform.translate(px, px); block(); drawContext.transform.translate(-px, -px) }

/** A compact engraved action seal for rows of related actions (wraps to new lines instead of squeezing text). */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun SigilChips(items: List<Triple<String, String, () -> Unit>>, accent: Color = Gold, modifier: Modifier = Modifier) {
    FlowRow(modifier.fillMaxWidth().padding(vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items.forEach { (label, mark, go) ->
            val shape = RoundedCornerShape(22.dp)
            Row(Modifier.clip(shape).background(Brush.horizontalGradient(listOf(Lapis.blend(accent, 0.18f), Obsidian.copy(alpha = 0.85f))))
                .drawBehind { val st = 1.2.dp.toPx(); drawRoundRect(Brush.horizontalGradient(listOf(accent, accent.copy(alpha = 0.25f), accent)), cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.height / 2), style = Stroke(st)) }
                .clickable(onClick = go).semantics(mergeDescendants = true) { role = Role.Button }.padding(start = 4.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Canvas(Modifier.size(30.dp)) { sigilMedallion(6, mark, accent) }
                Text(label, Modifier.padding(start = 8.dp), color = Ink, fontSize = 13.5.sp, fontFamily = TitleFont, maxLines = 1)
            }
        }
    }
}

// ---------------------------------------------------------------- emblems for the Book of Correspondences

/**
 * The drawn emblem for each kind of entry in the Book of Correspondences. Every mark is a real symbol of the class:
 * the seven planetary glyphs round the angels of the days, the Hebrew word El (the ending of the archangels' names),
 * thirty-six decans on the zodiac ring, the triangle and circle of the Goetia, Sekhel ("intelligence") for the
 * intelligences, the twenty-eight mansions on the lunar ring, the Tetragrammaton for the divine names, Shem for the
 * Shem ha-Mephorash, the Tree of ten spheres for the Sephiroth and the Tree inverted for the Qliphoth.
 */
@Composable
fun KindEmblem(kind: String, size: Dp = 46.dp, accent: Color = Gold) {
    Canvas(Modifier.size(size).semantics { contentDescription = "Emblem: $kind" }) { kindEmblem(kind, accent) }
}

private val CHALDEAN7 = listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon")
private val SIGN_GLYPHS = "♈♉♊♋♌♍♎♏♐♑♒♓".map { "$it" }

fun DrawScope.kindEmblem(kind: String, accent: Color) {
    val r = size.minDimension / 2; val c = center
    val line = accent.blend(Color.White, 0.35f); val w = (r * 0.04f).coerceAtLeast(1f)
    fun ringOf(n: Int, rr: Float, tick: Float, every: Int = 1) { for (i in 0 until n) { val a = 90.0 - i * 360.0 / n; drawLine(line.copy(alpha = if (i % every == 0) 0.95f else 0.5f), pol(c, rr, a), pol(c, rr - (if (i % every == 0) tick else tick * 0.55f), a), w * 0.8f) } }
    fun heb(t: String, px: Float) = glyph(t, c, px, line, bold = true)
    when (kind) {
        "PLA" -> { bezel(accent, Obsidian); CHALDEAN7.forEachIndexed { i, p -> glyph(GLYPH[p] ?: "", pol(c, r * 0.56f, 90.0 - i * 360.0 / 7), r * 0.24f, PLANET_COLOR[p] ?: line) }; drawCircle(line, r * 0.12f, c) }
        "ANG" -> { bezel(accent, Lapis); CHALDEAN7.forEachIndexed { i, p -> glyph(GLYPH[p] ?: "", pol(c, r * 0.58f, 90.0 - i * 360.0 / 7), r * 0.2f, PLANET_COLOR[p] ?: line) }
            drawLine(line, Offset(c.x, c.y - r * 0.3f), Offset(c.x, c.y + r * 0.3f), w * 1.6f); drawLine(line, Offset(c.x - r * 0.2f, c.y - r * 0.08f), Offset(c.x + r * 0.2f, c.y - r * 0.08f), w * 1.6f) }
        "ARC" -> { bezel(accent, Lapis); for (s in listOf(-1f, 1f)) for (k in 0 until 4) { val y = c.y - r * 0.32f + k * r * 0.09f
                drawLine(line.copy(alpha = 0.7f), Offset(c.x + s * r * 0.14f, y), Offset(c.x + s * r * (0.62f - k * 0.08f), y - r * 0.18f + k * r * 0.03f), w) }
            heb("אל", r * 0.6f) }
        "DEC" -> { bezel(accent, Obsidian); ringOf(36, r * 0.8f, r * 0.12f, 3); SIGN_GLYPHS.forEachIndexed { i, g -> glyph(g, pol(c, r * 0.52f, 75.0 - i * 30.0), r * 0.15f, line) }; glyph("36", c, r * 0.26f, line, true) }
        "GOE" -> { bezel(accent, Color(0xFF1A0E10)); val t = (0..2).map { pol(c, r * 0.66f, 90.0 + it * 120.0) }
            drawPath(Path().apply { moveTo(t[0].x, t[0].y); lineTo(t[1].x, t[1].y); lineTo(t[2].x, t[2].y); close() }, line, style = Stroke(w * 1.4f))
            drawCircle(line, r * 0.3f, c, style = Stroke(w * 1.2f)); drawCircle(Color(0xFF6B1A1A), r * 0.26f, c); glyph("72", c, r * 0.24f, line, true) }
        "HEB" -> { bezel(accent, Lapis); ringOf(22, r * 0.8f, r * 0.08f); heb("א", r * 0.95f) }
        "INT" -> { bezel(accent, Lapis); CHALDEAN7.forEachIndexed { i, _ -> drawCircle(line, w * 1.3f, pol(c, r * 0.66f, 90.0 - i * 360.0 / 7)) }; heb("שכל", r * 0.5f) }
        "SPI" -> { bezel(accent, Color(0xFF231024)); CHALDEAN7.forEachIndexed { i, _ -> drawCircle(line, w * 1.3f, pol(c, r * 0.66f, 90.0 - i * 360.0 / 7)) }; heb("רוח", r * 0.5f) }
        "OLY" -> { bezel(accent, Lapis); val pts = (0 until 7).map { pol(c, r * 0.62f, 90.0 + it * 360.0 / 7) }
            for (cyc in net.magnum.core.Instrument.starCycles(7, 3)) { val p = Path(); p.moveTo(pts[cyc[0]].x, pts[cyc[0]].y); cyc.drop(1).forEach { p.lineTo(pts[it].x, pts[it].y) }; p.close(); drawPath(p, line, style = Stroke(w)) }
            drawCircle(Obsidian, r * 0.25f, c); glyph("☉", c, r * 0.32f, line, true) }
        "NAME" -> { bezel(accent, Lapis); ringOf(4, r * 0.8f, r * 0.16f); heb("יהוה", r * 0.42f) }
        "SHM" -> { bezel(accent, Lapis); ringOf(72, r * 0.8f, r * 0.1f, 6); heb("שם", r * 0.66f) }
        "MAN" -> { bezel(accent, Obsidian); ringOf(28, r * 0.8f, r * 0.12f, 7)
            val moon = Path().apply { addOval(androidx.compose.ui.geometry.Rect(c, r * 0.36f)) }
            val bite = Path().apply { addOval(androidx.compose.ui.geometry.Rect(Offset(c.x + r * 0.17f, c.y - r * 0.05f), r * 0.32f)) }
            drawPath(Path.combine(PathOperation.Difference, moon, bite), line) }
        "ZOD" -> { bezel(accent, Obsidian); ringOf(12, r * 0.8f, r * 0.14f); SIGN_GLYPHS.forEachIndexed { i, g -> glyph(g, pol(c, r * 0.55f, 75.0 - i * 30.0), r * 0.17f, line) } }
        "SEP", "QLI" -> { bezel(accent, if (kind == "QLI") Color(0xFF1A0A12) else Lapis); treeGlyph(c, r * 0.72f, line, w, inverted = kind == "QLI") }
        else -> sigilMedallion(7, "✦", accent)
    }
}

/** The Tree of Life (ten spheres and the paths between them, Kircher's arrangement), drawn small; inverted for the Qliphoth. */
fun DrawScope.treeGlyph(c: Offset, h: Float, color: Color, w: Float, inverted: Boolean = false) {
    // unit grid: x in {-1,0,1}, y from 0 (Kether) to 4 (Malkuth)
    val nodes = listOf(0f to 0f, 1f to 0.5f, -1f to 0.5f, 1f to 1.5f, -1f to 1.5f, 0f to 2f, 1f to 2.75f, -1f to 2.75f, 0f to 3.25f, 0f to 4f)
    val paths = listOf(0 to 1, 0 to 2, 0 to 5, 1 to 2, 1 to 3, 1 to 5, 2 to 4, 2 to 5, 3 to 4, 3 to 5, 3 to 6, 4 to 5, 4 to 7, 5 to 6, 5 to 7, 5 to 8, 6 to 7, 6 to 8, 6 to 9, 7 to 8, 7 to 9, 8 to 9)
    val sx = h * 0.38f; val sy = h * 0.46f
    fun at(i: Int): Offset { val (x, y) = nodes[i]; val yy = if (inverted) 4f - y else y; return Offset(c.x + x * sx, c.y - h + yy * sy * 0.5f + h * 0.08f) }
    paths.forEach { (a, b) -> drawLine(color.copy(alpha = 0.6f), at(a), at(b), w * 0.8f) }
    for (i in nodes.indices) { drawCircle(Obsidian, h * 0.1f, at(i)); drawCircle(color, h * 0.1f, at(i), style = Stroke(w)) }
}

/** A decan dial: the sign's glyph at the heart and its three decans as arcs, the [n]th (1-3) lit in [lit]. */
@Composable
fun DecanDial(sign: String, n: Int, lit: Color, size: Dp = 52.dp) {
    Canvas(Modifier.size(size).semantics { contentDescription = "$sign, decan $n" }) {
        bezel(lit.blend(Gold, 0.4f), Obsidian); val r = this.size.minDimension / 2
        for (i in 0 until 3) drawArc(if (i + 1 == n) lit else lit.copy(alpha = 0.22f), -90f + i * 120f + 4f, 112f, false,
            topLeft = Offset(center.x - r * 0.64f, center.y - r * 0.64f), size = Size(r * 1.28f, r * 1.28f), style = Stroke(r * 0.14f, cap = StrokeCap.Round))
        val g = SIGN_GLYPHS.getOrNull(listOf("Aries","Taurus","Gemini","Cancer","Leo","Virgo","Libra","Scorpio","Sagittarius","Capricorn","Aquarius","Pisces").indexOf(sign)) ?: "✦"
        glyph(g, center, r * 0.5f, Color.White.copy(alpha = 0.92f), true)
    }
}

/** A lunar-mansion dial: twenty-eight stations round the ring, the [n]th lit, its number at the heart. */
@Composable
fun MansionDial(n: Int, lit: Color, size: Dp = 52.dp) {
    Canvas(Modifier.size(size).semantics { contentDescription = "Mansion $n" }) {
        bezel(lit.blend(Gold, 0.3f), Obsidian); val r = this.size.minDimension / 2; val c = center
        for (i in 0 until 28) { val p = pol(c, r * 0.66f, 90.0 - i * 360.0 / 28); val on = i + 1 == n
            drawCircle(if (on) lit else lit.copy(alpha = 0.25f), if (on) r * 0.085f else r * 0.04f, p) }
        // the Moon's light grows round the ring (waxing towards 14, waning after)
        val f = 1f - kotlin.math.abs(n - 14.5f) / 14.5f
        drawCircle(Color(0xFFE8E4D8).copy(alpha = 0.25f + 0.55f * f), r * 0.3f, c)
        glyph("$n", c, r * 0.34f, Color.White, true)
    }
}

/** A seal image from the app's assets set in a metal bezel (for printed seals such as The 144's). */
@Composable
fun SealInBezel(path: String, size: Dp, accent: Color, dark: Boolean = false) {
    BezelMedallion(size, accent, field = if (dark) Color.Black else Color(0xFFF4EEDC)) { AssetSeal(path, size * 0.78f, dark) }
}

// ---------------------------------------------------------------- Queen Scale medallions (Chromatica Regina)

/**
 * A medallion whose enamel field is a Liber 777 colour as the book names it (Queen scale = column XVI, Briah), drawn by the
 * pattern the name implies: solid, quartered (Malkuth's citrine, olive, russet and black), flecked, rayed or in bands.
 * The colour words come from the 1909 text; the exact shades are the app's rendering of those words.
 */
fun DrawScope.scaleMedallion(sw: net.magnum.core.TreeOfLife.Swatch, metal: Color, mark: String = "", markColor: Color? = null) {
    bezel(metal, Obsidian)
    val r = size.minDimension / 2 * 0.8f; val c = center
    val cols = sw.colors.map { Color(it) }.ifEmpty { listOf(Color.Gray) }
    when (sw.pattern) {
        net.magnum.core.TreeOfLife.Pattern.QUARTERED -> cols.take(4).forEachIndexed { i, col ->
            drawArc(col, -90f + i * 90f, 90f, true, topLeft = Offset(c.x - r, c.y - r), size = Size(2 * r, 2 * r)) }
        net.magnum.core.TreeOfLife.Pattern.BANDS -> cols.forEachIndexed { i, col -> drawCircle(col, r * (1f - i.toFloat() / cols.size), c) }
        net.magnum.core.TreeOfLife.Pattern.RAYED -> { drawCircle(cols[0], r, c); cols.getOrNull(1)?.let { ray -> for (i in 0 until 12) drawLine(ray, c, pol(c, r, i * 30.0), r * 0.08f) } }
        net.magnum.core.TreeOfLife.Pattern.FLECKED -> { drawCircle(cols[0], r, c); cols.getOrNull(1)?.let { f -> val rnd = java.util.Random(7)
            repeat(26) { val a = rnd.nextDouble() * 360; val d = r * kotlin.math.sqrt(rnd.nextFloat()); drawCircle(f, r * 0.06f, pol(c, d, a)) } } }
        else -> drawCircle(Brush.radialGradient(listOf(cols[0].blend(Color.White, 0.18f), cols[0], cols[0].blend(Color.Black, 0.35f)), c + Offset(-r * 0.2f, -r * 0.25f), r * 1.2f), r, c)
    }
    drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.22f), Color.Transparent), c + Offset(-r * 0.35f, -r * 0.4f), r * 0.8f), r, c)   // glaze
    if (mark.isNotBlank()) { val lum = cols[0].red * 0.3f + cols[0].green * 0.59f + cols[0].blue * 0.11f
        glyph(mark, c, r * 0.95f, markColor ?: if (lum > 0.55f) Obsidian else Color(0xFFF4E7C0), bold = true) }
}

/** The real stones behind the doorways, loaded once; a door always has the same stone. None when the art skin is off or the page is light. */
internal object DoorStones {
    private var kept: List<androidx.compose.ui.graphics.ImageBitmap>? = null
    @Composable fun of(title: String): androidx.compose.ui.graphics.ImageBitmap? { val ctx = androidx.compose.ui.platform.LocalContext.current; if (!artSkinOn() || LightPage) return null
        val l = kept ?: listOf("Moon", "Venus", "Jupiter", "Mars").mapNotNull { n -> runCatching { ctx.assets.open("cube/$n.webp").use { android.graphics.BitmapFactory.decodeStream(it) }.asImageBitmap() }.getOrNull() }.also { kept = it }
        return if (l.isEmpty()) null else l[Math.floorMod(title.hashCode(), l.size)] } }

/** A door cut from a slab: the stone, lit from the upper left, hollowed and darker where the words stand, with a bevelled gold edge. */
private fun Modifier.stoneDoor(b: androidx.compose.ui.graphics.ImageBitmap): Modifier = drawWithCache {
    val u = 1.dp.toPx(); val o = lancet(size); val side = maxOf(size.width, size.height).toInt() + 1
    val light = Brush.linearGradient(listOf(Color.White.copy(alpha = .16f), Color.Transparent, Color.Black.copy(alpha = .35f)), Offset.Zero, Offset(size.width, size.height))
    val dark = Brush.verticalGradient(0f to Color.Black.copy(alpha = .22f), .34f to Color.Black.copy(alpha = .58f), 1f to Color.Black.copy(alpha = .78f))
    val gold = Brush.linearGradient(listOf(Color(0xFFFFE9B0), Color(0xFFC4923F), Color(0xFF4A2F10)), Offset.Zero, Offset(size.width, size.height))
    onDrawBehind { drawImage(b, dstSize = androidx.compose.ui.unit.IntSize(side, side)); drawRect(light); drawRect(dark)
        drawPath(o, Color.Black.copy(alpha = .75f), style = Stroke(16 * u)); drawPath(o, gold, style = Stroke(10 * u)); drawPath(o, Color(0xFF1C1006), style = Stroke(5 * u)) } }

/** One of the six real stones by its planet (Mercury golden jasper, Moon lapis, Venus malachite, Jupiter amethyst, Mars red jasper, Sun carnelian); null when the art skin is off. */
object RealStone {
    private val kept = mutableMapOf<String, androidx.compose.ui.graphics.ImageBitmap?>()
    @Composable fun of(planet: String): androidx.compose.ui.graphics.ImageBitmap? { val ctx = androidx.compose.ui.platform.LocalContext.current; if (!artSkinOn()) return null
        return kept.getOrPut(planet) { runCatching { ctx.assets.open("cube/$planet.webp").use { android.graphics.BitmapFactory.decodeStream(it) }.asImageBitmap() }.getOrNull() } }
}

/** A long polished slab for a heading or a hall's head: the stone tiled at its own scale, lit along the top, [shade] darkened for words, with a bevelled gold edge when [edged]. */
fun Modifier.slab(b: androidx.compose.ui.graphics.ImageBitmap, shade: Float, edged: Boolean): Modifier = drawWithCache {
    val u = 1.dp.toPx(); val side = if (edged) size.width.coerceAtMost(220 * u) else size.width; val gold = Brush.verticalGradient(listOf(Color(0xFFFFE9B0), Color(0xFFC4923F), Color(0xFF6B4518)))
    onDrawBehind { drawContext.canvas.save(); drawContext.canvas.clipRect(0f, 0f, size.width, size.height); var x = 0f; var f = false
        while (x < size.width) { var y = 0f; var g = false; while (y < size.height) { val n = androidx.compose.ui.unit.IntSize(side.toInt() + 1, side.toInt() + 1)
            scale(if (f) -1f else 1f, if (g) -1f else 1f, Offset(x + side / 2, y + side / 2)) { drawImage(b, dstOffset = androidx.compose.ui.unit.IntOffset(x.toInt(), y.toInt()), dstSize = n) }; y += side; g = !g }; x += side; f = !f }
        drawContext.canvas.restore(); drawRect(Color.Black.copy(alpha = shade)); drawRect(Brush.verticalGradient(0f to Color.White.copy(alpha = .20f), .25f to Color.Transparent, 1f to Color.Black.copy(alpha = .35f)))
        if (edged) { drawRect(Color.Black.copy(alpha = .6f), style = Stroke(7 * u)); drawRect(gold, Offset(1.5f * u, 1.5f * u), androidx.compose.ui.geometry.Size(size.width - 3 * u, size.height - 3 * u), style = Stroke(2.4f * u))
            drawRect(Color(0xFF1C1006), Offset(3.4f * u, 3.4f * u), androidx.compose.ui.geometry.Size(size.width - 6.8f * u, size.height - 6.8f * u), style = Stroke(.8f * u)) } } }

/** A black-on-white figure from a book cut into gold: the paper vanishes into the metal, the ink becomes the cut, with its far wall lit. */
@Composable fun EngravedFigure(b: androidx.compose.ui.graphics.ImageBitmap, modifier: Modifier = Modifier) {
    val inv = androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(floatArrayOf(-.33f, -.33f, -.33f, 0f, 255f, -.33f, -.33f, -.33f, 0f, 235f, -.33f, -.33f, -.33f, 0f, 175f, 0f, 0f, 0f, 1f, 0f)))
    val grey = androidx.compose.ui.graphics.ColorFilter.colorMatrix(androidx.compose.ui.graphics.ColorMatrix(floatArrayOf(.3f, .59f, .11f, 0f, 30f, .3f, .59f, .11f, 0f, 14f, .3f, .59f, .11f, 0f, 0f, 0f, 0f, 0f, 1f, 0f)))
    androidx.compose.foundation.Canvas(modifier) { val k = minOf(size.width / b.width, size.height / b.height); val n = androidx.compose.ui.unit.IntSize((b.width * k).toInt(), (b.height * k).toInt()); val o = androidx.compose.ui.unit.IntOffset(((size.width - n.width) / 2).toInt(), ((size.height - n.height) / 2).toInt()); val d = 1.2f.dp.toPx().toInt().coerceAtLeast(1)
        drawImage(b, dstOffset = o + androidx.compose.ui.unit.IntOffset(d, d), dstSize = n, colorFilter = inv, alpha = .55f, blendMode = androidx.compose.ui.graphics.BlendMode.Screen, filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium)
        drawImage(b, dstOffset = o, dstSize = n, colorFilter = grey, blendMode = androidx.compose.ui.graphics.BlendMode.Multiply, filterQuality = androidx.compose.ui.graphics.FilterQuality.Medium) } }
