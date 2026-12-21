package net.magnum.ui

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/*
 * The ornament kit (owner, 20 Dec 2026: "more art and ornamentation and decorative touches").
 * Every piece is drawn in code from simple geometry (arcs, lozenges, beads, rules): no bitmaps, no copied artwork,
 * no inscriptions. Thin accent lines at low alpha; paths are built once per size in drawWithCache; nothing animates.
 * One switch turns it all off: Archive -> Settings -> Look and feel -> "Decorative touches".
 */

/** The on/off switch for the kit, kept in the app's settings file (default on). */
object Decor {
    const val KEY = "decor_kit"
    private val flag = mutableStateOf(true)
    @Volatile private var loaded = false
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE)
    fun load(ctx: Context) { if (!loaded) { loaded = true; flag.value = prefs(ctx).getBoolean(KEY, true) } }
    val on: Boolean get() = flag.value
    fun set(ctx: Context, v: Boolean) { prefs(ctx).edit().putBoolean(KEY, v).apply(); loaded = true; flag.value = v }
}

/** True when decorative touches are on. */
@Composable
fun decorOn(): Boolean { val ctx = LocalContext.current; remember { Decor.load(ctx); 0 }; return Decor.on }

/** The four corner families. */
enum class CornerStyle { PLANETARY, ZODIACAL, LUNAR, FILIGREE }

/** Which corner pieces cards in this part of the tree carry (null: none). Screens choose by wrapping in a provider. */
val LocalCornerStyle = compositionLocalOf<CornerStyle?> { CornerStyle.FILIGREE }
/** True: the next Section is drawn as a framed plate (for full texts: prayers, hymns, words to say). Not inherited by nested Sections. */
val LocalPlate = compositionLocalOf { false }

private const val LINE_A = 0.42f
private const val FAINT_A = 0.22f

/**
 * Corner pieces drawn over a card's four corners. [radius] is the card's corner radius: each piece is an arc
 * concentric with that corner, two short rules running on along the edges, and a small device at the arc's middle.
 */
fun Modifier.cornerPieces(style: CornerStyle, accent: Color, radius: Dp = 18.dp, inset: Dp = 4.dp): Modifier = drawWithCache {
    val R = radius.toPx(); val i = inset.toPx(); val r = (R - i).coerceAtLeast(2f); val ext = 12.dp.toPx(); val u = 1.dp.toPx()
    val line = accent.copy(alpha = LINE_A); val faint = accent.copy(alpha = FAINT_A)
    val m = R - r * 0.7071f                                   // the arc's middle, on the diagonal
    val stroke = Path(); val fill = Path(); val thin = Path()
    stroke.arcTo(Rect(R - r, R - r, R + r, R + r), 180f, 90f, true)
    stroke.moveTo(R, i); stroke.lineTo(R + ext, i)
    stroke.moveTo(i, R); stroke.lineTo(i, R + ext)
    when (style) {
        CornerStyle.FILIGREE -> {
            val s = 2.4f * u
            fill.moveTo(m, m - s); fill.lineTo(m + s, m); fill.lineTo(m, m + s); fill.lineTo(m - s, m); fill.close()
            // small inward hooks at the ends of the rules
            thin.moveTo(R + ext, i); thin.quadraticBezierTo(R + ext + 3f * u, i, R + ext + 3f * u, i + 3f * u)
            thin.moveTo(i, R + ext); thin.quadraticBezierTo(i, R + ext + 3f * u, i + 3f * u, R + ext + 3f * u)
            thin.moveTo(R + 3f * u, i + 3f * u); thin.quadraticBezierTo(m + 3f * u, m + 3f * u, i + 3f * u, R + 3f * u)
        }
        CornerStyle.PLANETARY -> {
            val c = 3f * u
            thin.addOval(Rect(m - c, m - c, m + c, m + c))
            fill.addOval(Rect(m - 0.8f * u, m - 0.8f * u, m + 0.8f * u, m + 0.8f * u))
            for (k in 1..3) { val d = R + ext * k / 3.6f; val b = (1.2f - k * 0.2f) * u
                fill.addOval(Rect(d - b, i + 2.5f * u - b, d + b, i + 2.5f * u + b)); fill.addOval(Rect(i + 2.5f * u - b, d - b, i + 2.5f * u + b, d + b)) }
        }
        CornerStyle.ZODIACAL -> {   // three ticks on each corner's arc: twelve round the card
            for (k in 1..3) { val a = (180.0 + k * 22.5) * PI / 180; val l = if (k == 2) 3.2f * u else 2f * u
                val ca = cos(a).toFloat(); val sa = sin(a).toFloat()
                thin.moveTo(R + (r - l) * ca, R + (r - l) * sa); thin.lineTo(R + (r + l * 0.6f) * ca, R + (r + l * 0.6f) * sa) }
            fill.addOval(Rect(m + 2f * u - 0.9f * u, m + 2f * u - 0.9f * u, m + 2f * u + 0.9f * u, m + 2f * u + 0.9f * u))
        }
        CornerStyle.LUNAR -> {
            val c = 3f * u
            val disc = Path().apply { addOval(Rect(m - c, m - c, m + c, m + c)) }
            val bite = Path().apply { addOval(Rect(m - c + 1.6f * u, m - c - 0.6f * u, m + c + 1.6f * u, m + c - 0.6f * u)) }
            fill.addPath(Path.combine(PathOperation.Difference, disc, bite))
            for (k in 1..2) { val d = R + ext * k / 2.6f; val b = 0.9f * u
                fill.addOval(Rect(d - b, i + 2.5f * u - b, d + b, i + 2.5f * u + b)); fill.addOval(Rect(i + 2.5f * u - b, d - b, i + 2.5f * u + b, d + b)) }
        }
    }
    val st = Stroke(1.3f); val stThin = Stroke(1f)
    onDrawWithContent {
        drawContent()
        val w = size.width; val h = size.height
        if (w < 3 * (R + ext) || h < 2 * R + 8f) return@onDrawWithContent
        for ((t, s) in listOf(Offset(0f, 0f) to Offset(1f, 1f), Offset(w, 0f) to Offset(-1f, 1f), Offset(0f, h) to Offset(1f, -1f), Offset(w, h) to Offset(-1f, -1f))) {
            translate(t.x, t.y) { scale(s.x, s.y, Offset.Zero) {
                drawPath(stroke, line, style = st); drawPath(thin, faint, style = stThin); drawPath(fill, line)
            } }
        }
    }
}

/** A framed plate for a full text: a double rule inside the card's edge, a knot at each corner and a lozenge at the middle of the top and foot. */
fun Modifier.plateFrame(accent: Color, radius: Dp = 18.dp): Modifier = drawWithCache {
    val u = 1.dp.toPx(); val o = 4f * u; val i2 = 7.5f * u; val R = radius.toPx()
    val line = accent.copy(alpha = LINE_A); val faint = accent.copy(alpha = FAINT_A)
    val knots = Path(); val lozenges = Path()
    val w = size.width; val h = size.height
    val k = 4.2f * u
    for ((cx, cy) in listOf((R * 0.62f) to (R * 0.62f), (w - R * 0.62f) to (R * 0.62f), (R * 0.62f) to (h - R * 0.62f), (w - R * 0.62f) to (h - R * 0.62f))) {
        knots.addOval(Rect(cx - k, cy - k, cx + k, cy + k))                                  // a ring through a square on its point: a simple knot
        knots.moveTo(cx, cy - k * 1.25f); knots.lineTo(cx + k * 1.25f, cy); knots.lineTo(cx, cy + k * 1.25f); knots.lineTo(cx - k * 1.25f, cy); knots.close()
    }
    val s = 3f * u
    for (cy in listOf(o + (i2 - o) / 2, h - o - (i2 - o) / 2)) { val cx = w / 2
        lozenges.moveTo(cx, cy - s); lozenges.lineTo(cx + s * 1.6f, cy); lozenges.lineTo(cx, cy + s); lozenges.lineTo(cx - s * 1.6f, cy); lozenges.close() }
    val cr1 = androidx.compose.ui.geometry.CornerRadius((R - o).coerceAtLeast(0f)); val cr2 = androidx.compose.ui.geometry.CornerRadius((R - i2).coerceAtLeast(0f))
    onDrawWithContent {
        drawContent()
        if (w < 80f * u || h < 50f * u) return@onDrawWithContent
        drawRoundRect(line, Offset(o, o), Size(w - 2 * o, h - 2 * o), cr1, style = Stroke(1.3f))
        drawRoundRect(faint, Offset(i2, i2), Size(w - 2 * i2, h - 2 * i2), cr2, style = Stroke(0.9f))
        drawPath(knots, line, style = Stroke(1.1f)); drawPath(lozenges, line)
    }
}

/** Section heading flourish: a centre device (two squares making an eight-pointed star, a bead at its heart) between two tapering rules. */
@Composable
fun SectionFlourish(accent: Color, modifier: Modifier = Modifier) {
    Spacer(modifier.height(14.dp).drawWithCache {
        val u = 1.dp.toPx(); val cx = size.width / 2; val cy = size.height / 2; val r = 4.6f * u; val gap = r * 2.1f
        val strong = accent.copy(alpha = 0.8f)
        val star = Path()
        for (rot in listOf(0.0, PI / 4)) { for (k in 0..3) { val a = rot + k * PI / 2; val x = cx + r * cos(a).toFloat(); val y = cy + r * sin(a).toFloat(); if (k == 0) star.moveTo(x, y) else star.lineTo(x, y) }; star.close() }
        val wedges = Path()
        if (cx - gap > 4f) { wedges.moveTo(cx - gap, cy - 1.1f * u); wedges.lineTo(cx - gap, cy + 1.1f * u); wedges.lineTo(0f, cy); wedges.close()
            wedges.moveTo(cx + gap, cy - 1.1f * u); wedges.lineTo(cx + gap, cy + 1.1f * u); wedges.lineTo(size.width, cy); wedges.close() }
        val fade = Brush.horizontalGradient(listOf(Color.Transparent, strong, Color.Transparent))
        onDrawBehind {
            drawPath(wedges, fade); drawPath(star, strong, style = Stroke(1.2f)); drawCircle(strong, 1.3f * u, Offset(cx, cy))
            drawCircle(strong, 1f * u, Offset(cx - gap - 2.6f * u, cy)); drawCircle(strong, 1f * u, Offset(cx + gap + 2.6f * u, cy))
        }
    })
}

/** A small emblem of the moment: seven beads for the planetary days (the day's bead lit in its colour) round the Moon drawn at its phase. */
@Composable
fun SeasonEmblem(accent: Color = Gold, size: Dp = 26.dp, modifier: Modifier = Modifier) {
    val cz = LocalCosmos.current
    val day = cz.day; val lit = cz.moonLit.coerceIn(0f, 1f); val waxing = cz.moonWaxing
    val dayCol = PLANET_COLOR[day] ?: accent
    Spacer(modifier.size(size).drawWithCache {
        val R = this.size.minDimension / 2; val c = Offset(this.size.width / 2, this.size.height / 2); val mr = R * 0.42f
        val litPath = moonLitPath(c, mr, lit)
        val order = net.magnum.core.CHALDEAN
        onDrawBehind {
            drawCircle(accent.copy(alpha = 0.35f), R * 0.98f, c, style = Stroke(1f))
            order.forEachIndexed { k, p -> val a = -PI / 2 + k * 2 * PI / order.size; val pt = Offset(c.x + R * 0.8f * cos(a).toFloat(), c.y + R * 0.8f * sin(a).toFloat())
                if (p == day) drawCircle(dayCol, R * 0.12f, pt) else drawCircle(accent.copy(alpha = 0.45f), R * 0.055f, pt) }
            drawCircle(accent.copy(alpha = 0.18f), mr, c); drawCircle(accent.copy(alpha = 0.4f), mr, c, style = Stroke(0.8f))
            if (waxing) drawPath(litPath, Color(0xFFE9E4D0).copy(alpha = 0.9f))
            else scale(-1f, 1f, c) { drawPath(litPath, Color(0xFFE9E4D0).copy(alpha = 0.9f)) }
        }
    })
}

/** The lit part of a Moon disc lit from the right, [k] the fraction lit (0 new, 1 full). */
private fun moonLitPath(c: Offset, r: Float, k: Float): Path {
    val p = Path()
    if (k <= 0.01f) return p
    if (k >= 0.99f) { p.addOval(Rect(c.x - r, c.y - r, c.x + r, c.y + r)); return p }
    val ex = r * abs(1f - 2f * k)
    p.moveTo(c.x, c.y - r)
    p.arcTo(Rect(c.x - r, c.y - r, c.x + r, c.y + r), -90f, 180f, false)          // the right limb, top to foot
    p.arcTo(Rect(c.x - ex, c.y - r, c.x + ex, c.y + r), 90f, if (k > 0.5f) 180f else -180f, false)   // the terminator back to the top
    p.close(); return p
}

/** End-of-text tailpiece. [variant] 0: diminishing lozenges (a cul-de-lampe); 1: a rosette between short rules; 2: a four-pointed star over a crescent bowl. */
@Composable
fun Tailpiece(variant: Int = 0, accent: Color = Gold, modifier: Modifier = Modifier) {
    if (!decorOn()) return
    Spacer(modifier.fillMaxWidth().padding(vertical = 10.dp).height(30.dp).drawWithCache {
        val u = 1.dp.toPx(); val cx = size.width / 2; val cy = size.height / 2
        val line = accent.copy(alpha = 0.5f); val faint = accent.copy(alpha = 0.28f)
        val solid = Path(); val outline = Path()
        fun lozenge(p: Path, x: Float, y: Float, w: Float, h: Float) { p.moveTo(x, y - h); p.lineTo(x + w, y); p.lineTo(x, y + h); p.lineTo(x - w, y); p.close() }
        when (((variant % 3) + 3) % 3) {
            0 -> { val s = 3.2f * u
                listOf(-2, 0, 2).forEach { k -> lozenge(outline, cx + k * s * 1.5f, cy - 2.6f * s, s * 0.9f, s * 1.1f) }
                listOf(-1, 1).forEach { k -> lozenge(outline, cx + k * s * 1.5f, cy - 0.6f * s, s * 0.8f, s) }
                lozenge(solid, cx, cy + 1.4f * s, s * 0.7f, s * 0.9f)
                solid.addOval(Rect(cx - 0.9f * u, cy + 3.4f * s - 0.9f * u, cx + 0.9f * u, cy + 3.4f * s + 0.9f * u)) }
            1 -> { val pr = 3.4f * u
                for (k in 0 until 6) { val a = k * PI / 3; val x = cx + pr * cos(a).toFloat(); val y = cy + pr * sin(a).toFloat(); outline.addOval(Rect(x - pr, y - pr, x + pr, y + pr)) }
                solid.addOval(Rect(cx - 1.4f * u, cy - 1.4f * u, cx + 1.4f * u, cy + 1.4f * u))
                val g = pr * 2.6f; val L = (size.width * 0.16f).coerceAtMost(80f * u)
                solid.moveTo(cx - g, cy - 0.9f * u); solid.lineTo(cx - g, cy + 0.9f * u); solid.lineTo(cx - g - L, cy); solid.close()
                solid.moveTo(cx + g, cy - 0.9f * u); solid.lineTo(cx + g, cy + 0.9f * u); solid.lineTo(cx + g + L, cy); solid.close() }
            else -> { val s = 5f * u; val sy = cy - 3f * u
                solid.moveTo(cx, sy - s); solid.quadraticBezierTo(cx, sy, cx + s * 0.7f, sy); solid.quadraticBezierTo(cx, sy, cx, sy + s * 0.9f)
                solid.quadraticBezierTo(cx, sy, cx - s * 0.7f, sy); solid.quadraticBezierTo(cx, sy, cx, sy - s); solid.close()
                outline.arcTo(Rect(cx - 9f * u, cy - 6f * u, cx + 9f * u, cy + 12f * u), 20f, 140f, true)
                outline.moveTo(cx - 20f * u, cy + 9f * u); outline.lineTo(cx - 12f * u, cy + 9f * u); outline.moveTo(cx + 12f * u, cy + 9f * u); outline.lineTo(cx + 20f * u, cy + 9f * u) }
        }
        onDrawBehind { drawPath(outline, line, style = Stroke(1.2f)); drawPath(solid, line); if (variant % 3 == 0) drawCircle(faint, 11f * u, Offset(cx, cy), style = Stroke(0.8f)) }
    })
}

/** A small emblem over an empty state: a ring of twelve ticks round a four-pointed star, waiting to be filled. */
@Composable
fun EmptyEmblem(accent: Color = Gold, modifier: Modifier = Modifier) {
    if (!decorOn()) return
    Box(modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.Center) {
        Spacer(Modifier.size(44.dp).drawWithCache {
            val R = size.minDimension / 2; val c = Offset(size.width / 2, size.height / 2)
            val ticks = Path(); for (k in 0 until 12) { val a = k * PI / 6; val l = if (k % 3 == 0) 0.78f else 0.85f
                ticks.moveTo(c.x + R * l * cos(a).toFloat(), c.y + R * l * sin(a).toFloat()); ticks.lineTo(c.x + R * 0.93f * cos(a).toFloat(), c.y + R * 0.93f * sin(a).toFloat()) }
            val star = Path(); val o = R * 0.42f; val n = R * 0.1f
            star.moveTo(c.x, c.y - o); star.lineTo(c.x + n, c.y - n); star.lineTo(c.x + o, c.y); star.lineTo(c.x + n, c.y + n)
            star.lineTo(c.x, c.y + o); star.lineTo(c.x - n, c.y + n); star.lineTo(c.x - o, c.y); star.lineTo(c.x - n, c.y - n); star.close()
            onDrawBehind {
                drawCircle(accent.copy(alpha = 0.3f), R * 0.97f, c, style = Stroke(1f)); drawCircle(accent.copy(alpha = 0.18f), R * 0.62f, c, style = Stroke(0.8f))
                drawPath(ticks, accent.copy(alpha = 0.4f), style = Stroke(1f)); drawPath(star, accent.copy(alpha = 0.55f), style = Stroke(1.2f))
            }
        })
    }
}

/**
 * Long text with an illuminated initial: the first letter larger, in the title face and the accent colour.
 * The string itself is unchanged (search and tests see the same text). Plain text when decoration is off or the text does not start with a letter.
 */
@Composable
fun DropCapText(text: String, modifier: Modifier = Modifier, accent: Color = Gold, fontSize: TextUnit = 15.sp, lineHeight: TextUnit = TextUnit.Unspecified,
                fontFamily: FontFamily? = BookFont, color: Color = Ink) {
    val deco = decorOn()
    if (!deco || text.length < 40 || !text[0].isLetter()) { Text(text, modifier, color = color, fontSize = fontSize, lineHeight = lineHeight, fontFamily = fontFamily); return }
    val styled = remember(text, accent, fontSize) { buildAnnotatedString {
        withStyle(SpanStyle(color = accent, fontSize = fontSize * 1.9f, fontFamily = TitleFont)) { append(text.substring(0, 1)) }
        append(text.substring(1)) } }
    Text(styled, modifier, color = color, fontSize = fontSize, lineHeight = lineHeight, fontFamily = fontFamily)
}
