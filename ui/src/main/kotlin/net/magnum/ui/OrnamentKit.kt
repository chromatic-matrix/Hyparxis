package net.magnum.ui

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.SpanStyle
import androidx.compose.foundation.text.appendInlineContent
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
 * Every piece is drawn in code from simple geometry (arcs, lozenges, beads, rules, rosettes, interlace): no bitmaps, no copied artwork,
 * no inscriptions and no lettering of any kind (the only character drawn is a planet's own glyph on a planetary disc).
 * v2 (ARS SACRA style bible): gold is never flat. Every line is a modelled stroke on a four-step ramp
 * (#43301C -> #AE8148 -> #E8BD73 -> #F2C758): a dark under-stroke, the body, and a hairline highlight offset toward a fixed
 * light from the upper left. Paths and pens are built once per size in drawWithCache; nothing animates.
 * One switch turns it all off (Archive -> Settings -> Look and feel -> "Decorative touches"); the density dial beside it
 * chooses how many layers are drawn (Minimal, Classic, Rich, Maximal). Text areas stay clear at every level: all ornament
 * keeps inside the cards' padding.
 */

/** How many layers of ornament the kit draws. Minimal: hairline corners only; Classic: the first kit's look; Rich: adds an inner filigree
 *  band, beaded rules and curls; Maximal: adds rosette and guilloche margins, knotwork on plates, denser corners, and the aedicule round full texts. */
enum class OrnamentDensity(val label: String, val note: String) {
    MINIMAL("Minimal", "Hairline corners only."),
    CLASSIC("Classic", "Corner pieces, framed texts, flourishes and tailpieces."),
    RICH("Rich", "Adds an inner filigree band, beaded rules and curls."),
    MAXIMAL("Maximal", "Adds rosette and guilloche margins, knotwork, and a temple frame round full texts.")
}

/** The on/off switch for the kit, and its density, kept in the app's settings file (default on, Rich). */
object Decor {
    const val KEY = "decor_kit"
    const val DENSITY_KEY = "decor_density"
    private val flag = mutableStateOf(true)
    private val level = mutableStateOf(OrnamentDensity.values().last())
    @Volatile private var loaded = false
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE)
    fun load(ctx: Context) { if (!loaded) { loaded = true; val p = prefs(ctx); flag.value = p.getBoolean(KEY, true)
        /* Owner, 24 Dec 2026: "Density settings Maximal ornament everywhere entire app always by default". Set once to the fullest; he can still choose another. */
        val full = OrnamentDensity.values().last()
        if (!p.getBoolean("decor_full_default_1_35", false)) p.edit().putInt(DENSITY_KEY, full.ordinal).putBoolean("decor_full_default_1_35", true).apply()
        level.value = OrnamentDensity.values().getOrElse(p.getInt(DENSITY_KEY, full.ordinal)) { full }
        ReadingMode.on.value = p.getBoolean("reading_mode", false); HeaderScroll.on.value = p.getBoolean("header_scrolls_away", true); net.magnum.core.Elections.via = p.getInt("via_combusta", 0).coerceIn(0, net.magnum.core.Elections.VIA.size - 1); Seal.chosen.value = p.getString("seal", "") ?: ""; net.magnum.core.HourCount.fromMidnight = p.getBoolean("hours_from_midnight", false) } }
    val on: Boolean get() = flag.value
    /** The chosen density (read in composition, so screens redraw when it changes). */
    val density: OrnamentDensity get() = level.value
    fun set(ctx: Context, v: Boolean) { prefs(ctx).edit().putBoolean(KEY, v).apply(); loaded = true; flag.value = v }
    fun setDensity(ctx: Context, v: OrnamentDensity) { load(ctx); prefs(ctx).edit().putInt(DENSITY_KEY, v.ordinal).apply(); level.value = v }
}

/** Reading mode (owner, 24 Dec 2026: "3 Toggelable"): a plain page for long texts. While on, ornament falls to its least, the scene picture and painted titles are put away and the type is set larger. One switch, kept. */
object ReadingMode {
    val on = mutableStateOf(false)
    fun set(ctx: Context, v: Boolean) { on.value = v; ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE).edit().putBoolean("reading_mode", v).apply() }
}

/**
 * The title bar slides away as a page is scrolled up and comes back when it is scrolled down (owner, 24 Dec 2026: "when you scroll only the bottom
 * part of the page moves"). One connection at the app's root hears every scroll; [TopBar] lays itself out shorter by [offset]. Off in tests and
 * wherever the root does not install it, since nothing then moves [offset].
 */
object HeaderScroll {
    val on = mutableStateOf(true); val offset = androidx.compose.runtime.mutableFloatStateOf(0f); @Volatile var height = 0f
    fun set(ctx: Context, v: Boolean) { on.value = v; if (!v) offset.floatValue = 0f; ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE).edit().putBoolean("header_scrolls_away", v).apply() }
    val connection = object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
        override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
            if (!on.value || height <= 0f || available.y == 0f || kotlin.math.abs(available.x) > kotlin.math.abs(available.y)) return androidx.compose.ui.geometry.Offset.Zero
            val old = offset.floatValue; val now = (old + available.y).coerceIn(-height, 0f); offset.floatValue = now
            return androidx.compose.ui.geometry.Offset(0f, now - old)   /* the bar takes the movement first, then the page scrolls */
        }
    }
}

/** True when decorative touches are on. */
@Composable
fun decorOn(): Boolean { val ctx = LocalContext.current; remember { Decor.load(ctx); 0 }; return Decor.on && !ReadingMode.on.value }

/** The chosen ornament density. */
@Composable
fun ornamentDensity(): OrnamentDensity { decorOn(); return if (ReadingMode.on.value) OrnamentDensity.MINIMAL else Decor.density }

/** The ARS SACRA style bible's fixed colours. Parchment is never pure white. */
object StyleBible {
    val GoldShadow = Color(0xFF43301C)
    val GoldBody = Color(0xFFAE8148)
    val GoldLight = Color(0xFFE8BD73)
    val GoldSpecular = Color(0xFFF2C758)
    val LapisBlue = Color(0xFF20306B)
    val VoidBlack = Color(0xFF09090B)
    val Parchment = Color(0xFFE9E4D0)
    /** Enamel red (vermilion_core / vermilion_bright) and lit lapis, for fills; text uses the theme's Rubric and LapisAccent. */
    val Vermilion = Color(0xFF933629)
    val VermilionBright = Color(0xFFC44F3A)
    val LapisBright = Color(0xFF2B3E87)
}

/** The four colourways of the style bible. [pull] is how far each line's ramp is drawn toward the bible's gold from the screen's accent. */
enum class Colourway(internal val pull: Float) {
    MAXIMAL_GOLD(0.8f), PAINTERLY_SCENE(0.5f), DIAGRAM_NOIR(0.12f), MINIMAL_DISCS(0.35f);
    /** The enamel ground inside niches and discs. */
    val enamel: Color get() = when (this) {
        MAXIMAL_GOLD -> StyleBible.LapisBlue
        PAINTERLY_SCENE -> lerp(StyleBible.LapisBlue, StyleBible.VoidBlack, 0.35f)
        DIAGRAM_NOIR, MINIMAL_DISCS -> StyleBible.VoidBlack
    }
    companion object {
        /** The default colourway for a theme pack. */
        fun forTheme(key: String = ThemeState.pack.key): Colourway = when (key) {
            "techno", "hud", "crystal", "noir" -> DIAGRAM_NOIR
            "void" -> MINIMAL_DISCS
            "grimoire", "scriptorium", "emerald", "fractal", "hypersigil", "parchment" -> PAINTERLY_SCENE
            else -> MAXIMAL_GOLD
        }
    }
}

/** Overrides the colourway for a part of the tree (null: from the theme). */
val LocalColourway = compositionLocalOf<Colourway?> { null }

/** The colourway in force here. */
@Composable
fun currentColourway(): Colourway = LocalColourway.current ?: Colourway.forTheme()

/** A four-step gold ramp: shadow, body, light, specular. */
class GoldRamp(val shadow: Color, val body: Color, val light: Color, val specular: Color) {
    companion object {
        val BIBLE = GoldRamp(StyleBible.GoldShadow, StyleBible.GoldBody, StyleBible.GoldLight, StyleBible.GoldSpecular)
        /** A ramp from the screen's [accent], drawn toward the bible's gold by the colourway. */
        fun of(accent: Color, colourway: Colourway = Colourway.MAXIMAL_GOLD): GoldRamp {
            val a = accent.copy(alpha = 1f); val t = colourway.pull
            return GoldRamp(lerp(lerp(a, StyleBible.VoidBlack, 0.7f), BIBLE.shadow, t), lerp(a, BIBLE.body, t),
                lerp(lerp(a, StyleBible.Parchment, 0.3f), BIBLE.light, t), lerp(lerp(a, StyleBible.Parchment, 0.55f), BIBLE.specular, t))
        }
    }
}

/**
 * A modelled-gold pen: strokes a path as a dark under-stroke offset away from the light, the body, and a highlight hairline offset toward the light
 * (fixed, from the upper left). Build it in drawWithCache; drawing allocates nothing. [sx]/[sy] are the signs of any mirror the path is drawn under,
 * so the light stays fixed on mirrored corners.
 */
class GoldPen(ramp: GoldRamp, val width: Float, alpha: Float = 1f) {
    private val under = Stroke(width * 1.9f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val body = Stroke(width, cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val hair = Stroke((width * 0.38f).coerceAtLeast(0.6f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    private val cUnder = ramp.shadow.copy(alpha = (0.85f * alpha).coerceIn(0f, 1f))
    private val cBody = ramp.body.copy(alpha = alpha.coerceIn(0f, 1f))
    private val cLight = ramp.light.copy(alpha = (0.95f * alpha).coerceIn(0f, 1f))
    private val cSpec = ramp.specular.copy(alpha = alpha.coerceIn(0f, 1f))
    private val d = (width * 0.32f).coerceAtLeast(0.45f)
    fun stroke(s: DrawScope, p: Path, sx: Float = 1f, sy: Float = 1f) {
        s.translate(d * sx, d * sy) { drawPath(p, cUnder, style = under) }
        s.drawPath(p, cBody, style = body)
        s.translate(-d * sx, -d * sy) { drawPath(p, cLight, style = hair) }
    }
    fun fill(s: DrawScope, p: Path, sx: Float = 1f, sy: Float = 1f) {
        s.translate(d * sx, d * sy) { drawPath(p, cUnder) }
        s.drawPath(p, cBody)
        s.translate(-d * 0.5f * sx, -d * 0.5f * sy) { drawPath(p, cSpec, style = hair) }
    }
}

/** The four corner families. */
enum class CornerStyle { PLANETARY, ZODIACAL, LUNAR, FILIGREE }

/** Which corner pieces cards in this part of the tree carry (null: none). Screens choose by wrapping in a provider. */
val LocalCornerStyle = compositionLocalOf<CornerStyle?> { CornerStyle.FILIGREE }
/** True: the next Section is drawn as a framed plate (for full texts: prayers, hymns, words to say). Not inherited by nested Sections. */
val LocalPlate = compositionLocalOf { false }

private const val LINE_A = 0.85f
private const val FAINT_A = 0.55f

/** An n-fold rosette: [petals] lens petals from an inner disc to [radius], with [rings] concentric rings outside. Added to [into]. */
fun rosettePath(center: Offset, radius: Float, petals: Int = 8, rings: Int = 1, inner: Float = 0.38f, into: Path = Path()): Path {
    val n = petals.coerceAtLeast(3); val ri = radius * inner; val half = PI / n; val cr = radius * 0.78f
    for (k in 0 until n) {
        val a = k * 2 * PI / n - PI / 2
        val b0 = a - half * 0.85; val b1 = a + half * 0.85
        into.moveTo(center.x + ri * cos(b0).toFloat(), center.y + ri * sin(b0).toFloat())
        into.quadraticBezierTo(center.x + cr * cos(a - half * 0.7).toFloat(), center.y + cr * sin(a - half * 0.7).toFloat(),
            center.x + radius * cos(a).toFloat(), center.y + radius * sin(a).toFloat())
        into.quadraticBezierTo(center.x + cr * cos(a + half * 0.7).toFloat(), center.y + cr * sin(a + half * 0.7).toFloat(),
            center.x + ri * cos(b1).toFloat(), center.y + ri * sin(b1).toFloat())
    }
    into.addOval(Rect(center, ri * 0.7f))
    for (j in 1..rings) into.addOval(Rect(center, radius * (1f + 0.16f * j)))
    return into
}

/**
 * A closed two-strand interlace between [x0] and [x1] about [cy]: strands ±[amp]·cos, crossing every period with strict over-under alternation,
 * closed at each end by a half loop (an even number of crossings, so the alternation holds all the way round). The under strand is broken by
 * [gap] either side of each crossing. Added to [into].
 */
fun knotworkPath(x0: Float, x1: Float, cy: Float, amp: Float, gap: Float, into: Path = Path()): Path {
    if (amp <= 0f) return into
    val h = amp * 2.4f
    var n = ((x1 - x0 - 2f * amp) / h).toInt(); if (n % 2 == 1) n -= 1
    if (n < 2) return into
    val xa = (x0 + x1) / 2f - n * h / 2f; val xb = xa + n * h
    val steps = 12
    for (j in 0 until n) {
        val p0 = xa + j * h; val p1 = p0 + h; val xc = p0 + h / 2f
        val over = j % 2
        for (strand in 0..1) {
            val sign = if (strand == 0) 1f else -1f
            val spans = if (strand == over) listOf(p0 to p1) else listOf(p0 to (xc - gap), (xc + gap) to p1)
            for ((from, to) in spans) { if (to <= from) continue
                for (s in 0..steps) { val x = from + (to - from) * s / steps; val y = cy + sign * amp * cos(PI * (x - xa) / h).toFloat()
                    if (s == 0) into.moveTo(x, y) else into.lineTo(x, y) } }
        }
    }
    into.arcTo(Rect(xa - amp, cy - amp, xa + amp, cy + amp), 90f, 180f, true)
    into.arcTo(Rect(xb - amp, cy - amp, xb + amp, cy + amp), -90f, 180f, true)
    return into
}

/** A guilloché band: [waves] phase-shifted sine waves crossing in a chain between [x0] and [x1] about [cy]. Added to [into]. */
fun guillochePath(x0: Float, x1: Float, cy: Float, amp: Float, waves: Int = 3, into: Path = Path()): Path {
    if (amp <= 0f || x1 - x0 < amp * 4f) return into
    val lam = amp * 6f; val step = lam / 18f
    for (m in 0 until waves.coerceAtLeast(1)) { val ph = m * 2 * PI / waves.coerceAtLeast(1)
        var x = x0; var first = true
        while (x <= x1) { val y = cy + amp * sin(2 * PI * (x - x0) / lam + ph).toFloat()
            if (first) { into.moveTo(x, y); first = false } else into.lineTo(x, y); x += step } }
    return into
}

/** A shrine niche: base centre ([cx],[cy]), opening along ([dx],[dy]) for [depth], half-width [a], with a round head; a sill and a bead inside. */
private fun shrine(out: Path, ground: Path, beads: Path, cx: Float, cy: Float, dx: Float, dy: Float, a: Float, depth: Float, u: Float) {
    val px = -dy; val py = dx; val side = (depth - a).coerceAtLeast(0f)
    fun pt(along: Float, across: Float) = Offset(cx + dx * along + px * across, cy + dy * along + py * across)
    val q = Path()
    val s0 = pt(0f, -a); q.moveTo(s0.x, s0.y); val s1 = pt(side, -a); q.lineTo(s1.x, s1.y)
    for (k in 1..10) { val t = PI * k / 10; val p = pt(side + a * sin(t).toFloat(), -a * cos(t).toFloat()); q.lineTo(p.x, p.y) }
    val s2 = pt(0f, a); q.lineTo(s2.x, s2.y); q.close()
    out.addPath(q); ground.addPath(q)
    val l0 = pt(0f, -a - 1.4f * u); val l1 = pt(0f, a + 1.4f * u); out.moveTo(l0.x, l0.y); out.lineTo(l1.x, l1.y)
    val b = pt(depth * 0.45f, 0f); beads.addOval(Rect(b, (a * 0.32f).coerceAtLeast(0.8f * u)))
}

/**
 * Corner pieces drawn over a card's four corners. [radius] is the card's corner radius: each piece is an arc
 * concentric with that corner, two short rules running on along the edges, and a small device at the arc's middle.
 * [level] adds layers (see [OrnamentDensity]); at Maximal a large card also gets rosette and guilloché fields in its margins.
 */
fun Modifier.cornerPieces(style: CornerStyle, accent: Color, radius: Dp = 18.dp, inset: Dp = 4.dp,
                          level: OrnamentDensity = Decor.density, colourway: Colourway = Colourway.forTheme()): Modifier = drawWithCache {
    val R = radius.toPx(); val i = inset.toPx(); val r = (R - i).coerceAtLeast(2f); val ext = 12.dp.toPx(); val u = 1.dp.toPx()
    val ramp = GoldRamp.of(accent, colourway)
    val m = R - r * 0.7071f                                   // the arc's middle, on the diagonal
    val stroke = Path(); val fill = Path(); val thin = Path(); val rich = Path(); val field = Path()
    stroke.arcTo(Rect(R - r, R - r, R + r, R + r), 180f, 90f, true)
    stroke.moveTo(R, i); stroke.lineTo(R + ext, i)
    stroke.moveTo(i, R); stroke.lineTo(i, R + ext)
    if (level != OrnamentDensity.MINIMAL) when (style) {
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
    if (level >= OrnamentDensity.RICH) {
        // inner filigree band: a shorter arc inside the first, with a small scroll turning in at each end
        val r2 = (r - 3.2f * u).coerceAtLeast(1f)
        rich.arcTo(Rect(R - r2, R - r2, R + r2, R + r2), 200f, 50f, true)
        for (deg in listOf(200.0, 250.0)) { val a = deg * PI / 180; val ex = R + r2 * cos(a).toFloat(); val ey = R + r2 * sin(a).toFloat()
            rich.moveTo(ex, ey); rich.quadraticBezierTo(ex + 1.8f * u, ey + 1.8f * u, ex + 0.6f * u, ey + 2.6f * u) }
        // a curl at the end of each rule (the filigree corner has its own hooks)
        if (style != CornerStyle.FILIGREE) {
            rich.moveTo(R + ext, i); rich.quadraticBezierTo(R + ext + 4f * u, i, R + ext + 4f * u, i + 2.5f * u); rich.quadraticBezierTo(R + ext + 4f * u, i + 4.2f * u, R + ext + 2.2f * u, i + 3.8f * u)
            rich.moveTo(i, R + ext); rich.quadraticBezierTo(i, R + ext + 4f * u, i + 2.5f * u, R + ext + 4f * u); rich.quadraticBezierTo(i + 4.2f * u, R + ext + 4f * u, i + 3.8f * u, R + ext + 2.2f * u)
        }
        // a beaded rule running on past each rule, the beads diminishing
        for (k in 0..2) { val d = R + ext + 7.5f * u + k * 3.4f * u; val b = (1.15f - k * 0.25f) * u
            fill.addOval(Rect(Offset(d, i), b)); fill.addOval(Rect(Offset(i, d), b)) }
    }
    if (level == OrnamentDensity.MAXIMAL) {
        // denser architecture: inner parallel returns along both edges and a small rosette in the corner itself
        rich.moveTo(R + 2f * u, i + 2.4f * u); rich.lineTo(R + ext * 0.75f, i + 2.4f * u)
        rich.moveTo(i + 2.4f * u, R + 2f * u); rich.lineTo(i + 2.4f * u, R + ext * 0.75f)
        val cc = i + 2.2f * u + (R - i) * 0.12f
        rosettePath(Offset(cc, cc), 1.6f * u, 6, 0, into = rich)
        // margin fields on a large card: guilloché along the top and foot, a lattice of rosettes down each side (all inside the padding)
        val w = size.width; val h = size.height
        if (w >= 160f * u && h >= 110f * u) {
            val x0 = R + ext + 20f * u; val x1 = w - x0
            if (x1 - x0 > 30f * u) { guillochePath(x0, x1, i + 1.6f * u, 1.4f * u, 3, field); guillochePath(x0, x1, h - i - 1.6f * u, 1.4f * u, 3, field) }
            val y0 = R + ext + 20f * u; val y1 = h - y0
            var y = y0
            while (y <= y1) { rosettePath(Offset(i + 3f * u, y), 2.1f * u, 8, 1, into = field); rosettePath(Offset(w - i - 3f * u, y), 2.1f * u, 8, 1, into = field); y += 24f * u }
        }
    }
    val minimal = level == OrnamentDensity.MINIMAL
    val pen = GoldPen(ramp, if (minimal) 0.55f * u else 0.95f * u, if (minimal) 0.6f else LINE_A)
    val penThin = GoldPen(ramp, 0.6f * u, FAINT_A)
    val penField = GoldPen(ramp, 0.45f * u, 0.45f)
    onDrawWithContent {
        drawContent()
        val w = size.width; val h = size.height
        if (w < 3 * (R + ext) || h < 2 * R + 8f) return@onDrawWithContent
        for ((t, s) in CORNERS) {
            translate(t.x * w, t.y * h) { scale(s.x, s.y, Offset.Zero) {
                pen.stroke(this, stroke, s.x, s.y); penThin.stroke(this, thin, s.x, s.y); penThin.stroke(this, rich, s.x, s.y); pen.fill(this, fill, s.x, s.y)
            } }
        }
        penField.stroke(this, field)
    }
}

/** The four corners: unit position and mirror. */
private val CORNERS = listOf(Offset(0f, 0f) to Offset(1f, 1f), Offset(1f, 0f) to Offset(-1f, 1f), Offset(0f, 1f) to Offset(1f, -1f), Offset(1f, 1f) to Offset(-1f, -1f))

/** A framed plate for a full text: a double rule inside the card's edge, a knot at each corner and a lozenge at the middle of the top and foot.
 *  Rich adds beaded rules between the two lines; Maximal a knotwork band there and the cardinal shrines (N, E, S, W). */
fun Modifier.plateFrame(accent: Color, radius: Dp = 18.dp, level: OrnamentDensity = Decor.density, colourway: Colourway = Colourway.forTheme()): Modifier = drawWithCache {
    val u = 1.dp.toPx(); val o = 4f * u; val maximal = level == OrnamentDensity.MAXIMAL; val i2 = if (maximal) 11f * u else 7.5f * u; val R = radius.toPx()
    val ramp = GoldRamp.of(accent, colourway)
    val knots = Path(); val lozenges = Path(); val band = Path(); val beads = Path(); val shrines = Path(); val ground = Path()
    val w = size.width; val h = size.height
    val outer = Path().apply { addRoundRect(RoundRect(o, o, w - o, h - o, CornerRadius((R - o).coerceAtLeast(0f)))) }
    val inner = Path().apply { addRoundRect(RoundRect(i2, i2, w - i2, h - i2, CornerRadius((R - i2).coerceAtLeast(0f)))) }
    val k = 4.2f * u
    if (level != OrnamentDensity.MINIMAL) for ((cx, cy) in listOf((R * 0.62f) to (R * 0.62f), (w - R * 0.62f) to (R * 0.62f), (R * 0.62f) to (h - R * 0.62f), (w - R * 0.62f) to (h - R * 0.62f))) {
        knots.addOval(Rect(cx - k, cy - k, cx + k, cy + k))                                  // a ring through a square on its point: a simple knot
        knots.moveTo(cx, cy - k * 1.25f); knots.lineTo(cx + k * 1.25f, cy); knots.lineTo(cx, cy + k * 1.25f); knots.lineTo(cx - k * 1.25f, cy); knots.close()
    }
    val s = 3f * u; val mid = (o + i2) / 2
    if (level == OrnamentDensity.CLASSIC || level == OrnamentDensity.RICH) for (cy in listOf(mid, h - mid)) { val cx = w / 2
        lozenges.moveTo(cx, cy - s); lozenges.lineTo(cx + s * 1.6f, cy); lozenges.lineTo(cx, cy + s); lozenges.lineTo(cx - s * 1.6f, cy); lozenges.close() }
    val xs0 = R + 6f * u; val xs1 = w - R - 6f * u
    if (level == OrnamentDensity.RICH) for (cy in listOf(mid, h - mid)) {
        var x = xs0; while (x <= xs1) { if (abs(x - w / 2) > 8f * u) beads.addOval(Rect(Offset(x, cy), 0.85f * u)); x += 5f * u } }
    if (maximal) {
        val amp = (i2 - o) / 2 - 1.3f * u
        for (cy in listOf(mid, h - mid)) { knotworkPath(xs0, w / 2 - 9f * u, cy, amp, 1.5f * u, band); knotworkPath(w / 2 + 9f * u, xs1, cy, amp, 1.5f * u, band) }
        val a = 2.8f * u; val dep = i2 - o
        shrine(shrines, ground, beads, w / 2, i2, 0f, -1f, a, dep, u); shrine(shrines, ground, beads, w / 2, h - i2, 0f, 1f, a, dep, u)
        if (h > 120f * u) { shrine(shrines, ground, beads, i2, h / 2, -1f, 0f, a, dep, u); shrine(shrines, ground, beads, w - i2, h / 2, 1f, 0f, a, dep, u) }
    }
    val pen = GoldPen(ramp, if (level == OrnamentDensity.MINIMAL) 0.55f * u else 0.9f * u, LINE_A)
    val penThin = GoldPen(ramp, 0.6f * u, FAINT_A)
    val enamel = colourway.enamel.copy(alpha = 0.9f)
    onDrawWithContent {
        drawContent()
        if (w < 80f * u || h < 50f * u) return@onDrawWithContent
        pen.stroke(this, outer)
        if (level != OrnamentDensity.MINIMAL) penThin.stroke(this, inner)
        penThin.stroke(this, band); pen.stroke(this, knots); pen.fill(this, lozenges)
        drawPath(ground, enamel); pen.stroke(this, shrines); pen.fill(this, beads)
    }
}


/** The padding to give content inside [aediculeFrame], so the columns, entablature and plinth stay clear of the text. */
val AediculePadding = PaddingValues(start = 22.dp, top = 40.dp, end = 22.dp, bottom = 26.dp)

/**
 * A miniature temple (aedicule) round a full text: a pediment with a rosette in its tympanum, an entablature with a beaded frieze,
 * two fluted columns with capitals and bases, and a stepped plinth. Architecture is strictly symmetric. Give the content [AediculePadding].
 */
fun Modifier.aediculeFrame(accent: Color, radius: Dp = 18.dp, colourway: Colourway = Colourway.forTheme()): Modifier = drawWithCache {
    val u = 1.dp.toPx(); val w = size.width; val h = size.height
    val ramp = GoldRamp.of(accent, colourway)
    val main = Path(); val fine = Path(); val beads = Path(); val ground = Path()
    if (w >= 120f * u && h >= 100f * u) {
        // pediment: raking cornice, tympanum, rosette, acroteria
        main.moveTo(3f * u, 24f * u); main.lineTo(w / 2, 5f * u); main.lineTo(w - 3f * u, 24f * u); main.close()
        fine.moveTo(10f * u, 22f * u); fine.lineTo(w / 2, 8.6f * u); fine.lineTo(w - 10f * u, 22f * u); fine.close()
        ground.moveTo(10f * u, 22f * u); ground.lineTo(w / 2, 8.6f * u); ground.lineTo(w - 10f * u, 22f * u); ground.close()
        rosettePath(Offset(w / 2, 16.2f * u), 3.6f * u, 8, 1, into = fine)
        beads.addOval(Rect(Offset(w / 2, 3.2f * u), 1.4f * u)); beads.addOval(Rect(Offset(3f * u, 24f * u), 1.2f * u)); beads.addOval(Rect(Offset(w - 3f * u, 24f * u), 1.2f * u))
        // entablature: frieze between two rules, beaded; architrave below
        main.moveTo(5f * u, 26.5f * u); main.lineTo(w - 5f * u, 26.5f * u)
        main.moveTo(5f * u, 31f * u); main.lineTo(w - 5f * u, 31f * u)
        fine.moveTo(6f * u, 33f * u); fine.lineTo(w - 6f * u, 33f * u)
        run { val n = ((w - 14f * u) / (4.5f * u)).toInt(); val x0 = w / 2 - n * 4.5f * u / 2
            for (j in 0..n) beads.addOval(Rect(Offset(x0 + j * 4.5f * u, 28.75f * u), if (j % 2 == 0) 0.95f * u else 0.6f * u)) }
        // two columns, each symmetric about its own axis
        val top = 33f * u; val baseTop = h - 19f * u
        for (cx in listOf(11f * u, w - 11f * u)) {
            main.addRect(Rect(cx - 6f * u, top, cx + 6f * u, top + 2.5f * u))                                   // abacus
            fine.moveTo(cx - 4.5f * u, top + 2.5f * u); fine.quadraticBezierTo(cx - 4.5f * u, top + 5f * u, cx - 3f * u, top + 5.2f * u)   // echinus
            fine.moveTo(cx + 4.5f * u, top + 2.5f * u); fine.quadraticBezierTo(cx + 4.5f * u, top + 5f * u, cx + 3f * u, top + 5.2f * u)
            main.moveTo(cx - 3f * u, top + 5.2f * u); main.lineTo(cx - 3.5f * u, baseTop)                        // shaft with a slight swell
            main.moveTo(cx + 3f * u, top + 5.2f * u); main.lineTo(cx + 3.5f * u, baseTop)
            fine.moveTo(cx - 1.1f * u, top + 6.5f * u); fine.lineTo(cx - 1.2f * u, baseTop - 1.2f * u)           // flutes
            fine.moveTo(cx + 1.1f * u, top + 6.5f * u); fine.lineTo(cx + 1.2f * u, baseTop - 1.2f * u)
            main.addRoundRect(RoundRect(cx - 4.6f * u, baseTop, cx + 4.6f * u, baseTop + 2.5f * u, CornerRadius(1.2f * u)))   // torus
            main.addRect(Rect(cx - 5.2f * u, baseTop + 2.5f * u, cx + 5.2f * u, h - 14f * u))                    // column plinth
        }
        // stepped plinth (crepidoma), widening downward, with a lozenge at its centre
        for ((y, x) in listOf((h - 14f * u) to (5f * u), (h - 10f * u) to (3.5f * u), (h - 6f * u) to (2f * u))) { main.moveTo(x, y); main.lineTo(w - x, y) }
        for ((x, y0) in listOf((5f * u) to (h - 14f * u), (3.5f * u) to (h - 10f * u))) { main.moveTo(x, y0); main.lineTo(x, y0 + 4f * u); main.moveTo(w - x, y0); main.lineTo(w - x, y0 + 4f * u) }
        val ly = h - 12f * u; val ls = 1.6f * u
        beads.moveTo(w / 2, ly - ls); beads.lineTo(w / 2 + ls * 1.7f, ly); beads.lineTo(w / 2, ly + ls); beads.lineTo(w / 2 - ls * 1.7f, ly); beads.close()
    }
    val pen = GoldPen(ramp, 1f * u, LINE_A); val penThin = GoldPen(ramp, 0.6f * u, FAINT_A)
    val enamel = colourway.enamel.copy(alpha = 0.55f)
    onDrawWithContent {
        drawContent()
        drawPath(ground, enamel); pen.stroke(this, main); penThin.stroke(this, fine); pen.fill(this, beads)
    }
}

/** Wraps any block (a list row, a header) in the kit's corner pieces at the chosen density, with a little room so nothing touches the text. */
@Composable
fun OrnateWrap(accent: Color = Gold, modifier: Modifier = Modifier, style: CornerStyle? = LocalCornerStyle.current ?: CornerStyle.FILIGREE, radius: Dp = 12.dp,
               content: @Composable () -> Unit) {
    if (!decorOn() || style == null) { Box(modifier) { content() }; return }
    Box(modifier.padding(horizontal = 6.dp, vertical = 3.dp).cornerPieces(style, accent, radius, 3.dp, ornamentDensity(), currentColourway()).padding(vertical = 3.dp)) { content() }
}

/** Section heading flourish: a centre device (two squares making an eight-pointed star, a bead at its heart) between two tapering rules. */
@Composable
fun SectionFlourish(accent: Color, modifier: Modifier = Modifier) {
    val level = ornamentDensity(); val way = currentColourway()
    Spacer(modifier.height(14.dp).drawWithCache {
        val u = 1.dp.toPx(); val cx = size.width / 2; val cy = size.height / 2; val r = 4.6f * u; val gap = r * 2.1f
        val strong = accent.copy(alpha = 0.8f)
        val star = Path()
        for (rot in listOf(0.0, PI / 4)) { for (k in 0..3) { val a = rot + k * PI / 2; val x = cx + r * cos(a).toFloat(); val y = cy + r * sin(a).toFloat(); if (k == 0) star.moveTo(x, y) else star.lineTo(x, y) }; star.close() }
        val wedges = Path()
        if (cx - gap > 4f) { wedges.moveTo(cx - gap, cy - 1.1f * u); wedges.lineTo(cx - gap, cy + 1.1f * u); wedges.lineTo(0f, cy); wedges.close()
            wedges.moveTo(cx + gap, cy - 1.1f * u); wedges.lineTo(cx + gap, cy + 1.1f * u); wedges.lineTo(size.width, cy); wedges.close() }
        val beads = Path()
        beads.addOval(Rect(Offset(cx, cy), 1.3f * u)); beads.addOval(Rect(Offset(cx - gap - 2.6f * u, cy), 1f * u)); beads.addOval(Rect(Offset(cx + gap + 2.6f * u, cy), 1f * u))
        if (level >= OrnamentDensity.RICH) for (k in 1..3) { val d = gap + 2.6f * u + k * 6f * u; val b = (0.9f - k * 0.15f) * u
            if (cx - d > 4f * u) { beads.addOval(Rect(Offset(cx - d, cy), b)); beads.addOval(Rect(Offset(cx + d, cy), b)) } }
        val roses = Path()
        if (level == OrnamentDensity.MAXIMAL && cx > 60f * u) { rosettePath(Offset(cx - cx * 0.62f, cy), 3f * u, 8, 0, into = roses); rosettePath(Offset(cx + cx * 0.62f, cy), 3f * u, 8, 0, into = roses) }
        val fade = Brush.horizontalGradient(listOf(Color.Transparent, strong, Color.Transparent))
        val ramp = GoldRamp.of(accent, way); val pen = GoldPen(ramp, 0.85f * u, 0.95f); val penThin = GoldPen(ramp, 0.55f * u, 0.7f)
        onDrawBehind {
            drawPath(wedges, fade); pen.stroke(this, star); pen.fill(this, beads); penThin.stroke(this, roses)
        }
    })
}

/** A small emblem of the moment: seven beads for the planetary days (the day's bead lit in its colour) round the Moon drawn at its phase. */
@Composable
fun SeasonEmblem(accent: Color = Gold, size: Dp = 26.dp, modifier: Modifier = Modifier) {
    val cz = LocalCosmos.current
    val day = cz.day; val lit = cz.moonLit.coerceIn(0f, 1f); val waxing = cz.moonWaxing
    val dayCol = PLANET_COLOR[day] ?: accent
    val way = currentColourway()
    Spacer(modifier.size(size).drawWithCache {
        val R = this.size.minDimension / 2; val c = Offset(this.size.width / 2, this.size.height / 2); val mr = R * 0.42f
        val litPath = moonLitPath(c, mr, lit)
        val order = net.magnum.core.CHALDEAN
        val ring = Path().apply { addOval(Rect(c, R * 0.95f)) }
        val pen = GoldPen(GoldRamp.of(accent, way), (R * 0.07f).coerceAtLeast(0.6f), 0.6f)
        onDrawBehind {
            pen.stroke(this, ring)
            order.forEachIndexed { k, p -> val a = -PI / 2 + k * 2 * PI / order.size; val pt = Offset(c.x + R * 0.8f * cos(a).toFloat(), c.y + R * 0.8f * sin(a).toFloat())
                if (p == day) drawCircle(dayCol, R * 0.12f, pt) else drawCircle(accent.copy(alpha = 0.45f), R * 0.055f, pt) }
            drawCircle(accent.copy(alpha = 0.18f), mr, c); drawCircle(accent.copy(alpha = 0.4f), mr, c, style = Stroke(0.8f))
            if (waxing) drawPath(litPath, StyleBible.Parchment.copy(alpha = 0.9f))
            else scale(-1f, 1f, c) { drawPath(litPath, StyleBible.Parchment.copy(alpha = 0.9f)) }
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

/** End-of-text tailpiece. [variant] 0: diminishing lozenges (a cul-de-lampe); 1: a rosette between short rules; 2: a four-pointed star over a crescent bowl.
 *  Hidden at Minimal; Rich adds a pair of beads, Maximal a pair of rosettes. */
@Composable
fun Tailpiece(variant: Int = 0, accent: Color = Gold, modifier: Modifier = Modifier) {
    if (!decorOn()) return
    val level = ornamentDensity(); if (level == OrnamentDensity.MINIMAL) return
    val way = currentColourway()
    Spacer(modifier.fillMaxWidth().padding(vertical = 10.dp).height(30.dp).drawWithCache {
        val u = 1.dp.toPx(); val cx = size.width / 2; val cy = size.height / 2
        val solid = Path(); val outline = Path(); val ring = Path()
        fun lozenge(p: Path, x: Float, y: Float, w: Float, h: Float) { p.moveTo(x, y - h); p.lineTo(x + w, y); p.lineTo(x, y + h); p.lineTo(x - w, y); p.close() }
        val v = ((variant % 3) + 3) % 3
        when (v) {
            0 -> { val s = 3.2f * u
                listOf(-2, 0, 2).forEach { k -> lozenge(outline, cx + k * s * 1.5f, cy - 2.6f * s, s * 0.9f, s * 1.1f) }
                listOf(-1, 1).forEach { k -> lozenge(outline, cx + k * s * 1.5f, cy - 0.6f * s, s * 0.8f, s) }
                lozenge(solid, cx, cy + 1.4f * s, s * 0.7f, s * 0.9f)
                solid.addOval(Rect(cx - 0.9f * u, cy + 3.4f * s - 0.9f * u, cx + 0.9f * u, cy + 3.4f * s + 0.9f * u))
                ring.addOval(Rect(Offset(cx, cy), 11f * u)) }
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
        val side = (size.width * 0.16f).coerceAtMost(80f * u) + 18f * u
        if (level >= OrnamentDensity.RICH && cx > side + 8f * u) { solid.addOval(Rect(Offset(cx - side + 9f * u, cy), 1.1f * u)); solid.addOval(Rect(Offset(cx + side - 9f * u, cy), 1.1f * u)) }
        if (level == OrnamentDensity.MAXIMAL && cx > side + 8f * u) { rosettePath(Offset(cx - side, cy), 3.6f * u, 8, 1, into = ring); rosettePath(Offset(cx + side, cy), 3.6f * u, 8, 1, into = ring) }
        val ramp = GoldRamp.of(accent, way); val pen = GoldPen(ramp, 0.9f * u, 0.8f); val penThin = GoldPen(ramp, 0.55f * u, 0.5f)
        onDrawBehind { pen.stroke(this, outline); pen.fill(this, solid); penThin.stroke(this, ring) }
    })
}

/** A small emblem over an empty state: a ring of twelve ticks round a four-pointed star, waiting to be filled. Hidden at Minimal. */
@Composable
fun EmptyEmblem(accent: Color = Gold, modifier: Modifier = Modifier) {
    if (!decorOn()) return
    val level = ornamentDensity(); if (level == OrnamentDensity.MINIMAL) return
    // art skin: the area's medallion (a museum roundel) waits in the empty place instead of the drawn star
    val med = if (artSkinOn()) ArtSkin.manifest?.areaMedallions?.get(LocalArtArea.current) else null
    if (med != null && hasMedallion(med)) { Box(modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.Center) { Medallion(med, 64.dp, alpha = 0.85f) }; return }
    val way = currentColourway()
    Box(modifier.fillMaxWidth().padding(top = 14.dp), contentAlignment = Alignment.Center) {
        Spacer(Modifier.size(44.dp).drawWithCache {
            val R = size.minDimension / 2; val c = Offset(size.width / 2, size.height / 2)
            val ticks = Path(); for (k in 0 until 12) { val a = k * PI / 6; val l = if (k % 3 == 0) 0.78f else 0.85f
                ticks.moveTo(c.x + R * l * cos(a).toFloat(), c.y + R * l * sin(a).toFloat()); ticks.lineTo(c.x + R * 0.93f * cos(a).toFloat(), c.y + R * 0.93f * sin(a).toFloat()) }
            val star = Path(); val o = R * 0.42f; val n = R * 0.1f
            star.moveTo(c.x, c.y - o); star.lineTo(c.x + n, c.y - n); star.lineTo(c.x + o, c.y); star.lineTo(c.x + n, c.y + n)
            star.lineTo(c.x, c.y + o); star.lineTo(c.x - n, c.y + n); star.lineTo(c.x - o, c.y); star.lineTo(c.x - n, c.y - n); star.close()
            val rings = Path().apply { addOval(Rect(c, R * 0.95f)); if (level == OrnamentDensity.MAXIMAL) addOval(Rect(c, R * 0.62f)) }
            val ramp = GoldRamp.of(accent, way); val u = 1.dp.toPx()
            val pen = GoldPen(ramp, 0.85f * u, 0.7f); val penThin = GoldPen(ramp, 0.55f * u, 0.5f)
            onDrawBehind { penThin.stroke(this, rings); penThin.stroke(this, ticks); pen.stroke(this, star) }
        })
    }
}

/** A rosette: [petals]-fold, with [rings] rings, in modelled gold. Nothing when decoration is off. */
@Composable
fun Rosette(accent: Color = Gold, modifier: Modifier = Modifier, size: Dp = 28.dp, petals: Int = 12, rings: Int = 2, colourway: Colourway = currentColourway()) {
    if (!decorOn()) return
    Spacer(modifier.size(size).drawWithCache {
        val u = 1.dp.toPx(); val c = Offset(this.size.width / 2, this.size.height / 2)
        val rad = this.size.minDimension / 2 / (1f + 0.16f * rings.coerceAtLeast(0)) * 0.94f
        val p = rosettePath(c, rad, petals, rings.coerceAtLeast(0))
        val pen = GoldPen(GoldRamp.of(accent, colourway), 0.75f * u, 0.85f)
        onDrawBehind { pen.stroke(this, p) }
    })
}

/** A closed over-under knotwork band across the width. Nothing when decoration is off. */
@Composable
fun KnotworkBand(accent: Color = Gold, modifier: Modifier = Modifier, height: Dp = 12.dp, colourway: Colourway = currentColourway()) {
    if (!decorOn()) return
    Spacer(modifier.fillMaxWidth().height(height).drawWithCache {
        val u = 1.dp.toPx(); val amp = this.size.height * 0.34f
        val p = knotworkPath(2f * u, this.size.width - 2f * u, this.size.height / 2, amp, 1.7f * u)
        val pen = GoldPen(GoldRamp.of(accent, colourway), 0.9f * u, 0.85f)
        onDrawBehind { pen.stroke(this, p) }
    })
}

/** A beaded rule: alternating large and small beads between two hairlines, diminishing toward the ends. Nothing when decoration is off. */
@Composable
fun BeadedRule(accent: Color = Gold, modifier: Modifier = Modifier, colourway: Colourway = currentColourway()) {
    if (!decorOn()) return
    Spacer(modifier.fillMaxWidth().height(8.dp).drawWithCache {
        val u = 1.dp.toPx(); val w = this.size.width; val cy = this.size.height / 2
        val beads = Path(); val rule = Path()
        val step = 5f * u; val n = ((w * 0.8f) / step).toInt()
        if (n >= 2) {
            val x0 = w / 2 - n * step / 2
            for (k in 0..n) { val t = abs(k - n / 2f) / (n / 2f); val b = (if (k % 2 == 0) 1.25f else 0.75f) * u * (1f - 0.45f * t)
                beads.addOval(Rect(Offset(x0 + k * step, cy), b)) }
            rule.moveTo(x0, cy - 2.7f * u); rule.lineTo(x0 + n * step, cy - 2.7f * u); rule.moveTo(x0, cy + 2.7f * u); rule.lineTo(x0 + n * step, cy + 2.7f * u)
        }
        val ramp = GoldRamp.of(accent, colourway); val pen = GoldPen(ramp, 0.8f * u, 0.85f); val penThin = GoldPen(ramp, 0.45f * u, 0.45f)
        onDrawBehind { penThin.stroke(this, rule); pen.fill(this, beads) }
    })
}

/** The order of each planet's traditional magic square (kamea): Saturn 3 to the Moon 9. */
private val KAMEA_ORDER = mapOf("Saturn" to 3, "Jupiter" to 4, "Mars" to 5, "Sun" to 6, "Venus" to 7, "Mercury" to 8, "Moon" to 9)

/**
 * A planetary disc medallion: an enamel disc in two modelled rings, the planet's own glyph at the centre, and as many beads round it as
 * the order of the planet's kamea (Saturn 3 ... Moon 9). No lettering.
 */
@Composable
fun PlanetDisc(planet: String, modifier: Modifier = Modifier, size: Dp = 40.dp, accent: Color = Gold, colourway: Colourway = currentColourway()) {
    val pc = PLANET_COLOR[planet] ?: accent
    if (hasMedallion(planet)) {   // art skin: the painted medallion of the planet, its glyph kept in a small enamel badge
        val bs = with(LocalDensity.current) { (size * 0.2f).toSp() }
        Box(modifier.size(size)) {
            Medallion(planet, size)
            GLYPH[planet]?.let { Box(Modifier.align(Alignment.BottomEnd).size(size * 0.36f).background(colourway.enamel, androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center) { Text(it, color = lerp(pc, StyleBible.Parchment, 0.3f), fontSize = bs) } }
        }
        return
    }
    val dots = KAMEA_ORDER[planet] ?: 0
    val gs = with(LocalDensity.current) { (size * 0.40f).toSp() }
    Box(modifier.size(size).drawWithCache {
        val u = 1.dp.toPx(); val R = this.size.minDimension / 2; val c = Offset(this.size.width / 2, this.size.height / 2)
        val rings = Path().apply { addOval(Rect(c, R * 0.93f)); addOval(Rect(c, R * 0.62f)) }
        val beads = Path()
        for (k in 0 until dots) { val a = -PI / 2 + k * 2 * PI / dots
            beads.addOval(Rect(Offset(c.x + R * 0.78f * cos(a).toFloat(), c.y + R * 0.78f * sin(a).toFloat()), R * 0.065f)) }
        val pen = GoldPen(GoldRamp.of(accent, colourway), (R * 0.06f).coerceIn(0.6f * u, 1.4f * u), 0.95f)
        val enamel = colourway.enamel; val tint = pc.copy(alpha = 0.22f)
        onDrawBehind { drawCircle(enamel, R * 0.93f, c); drawCircle(tint, R * 0.62f, c); pen.stroke(this, rings); pen.fill(this, beads) }
    }, contentAlignment = Alignment.Center) {
        GLYPH[planet]?.let { Text(it, color = lerp(pc, StyleBible.Parchment, 0.3f), fontSize = gs) }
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
    // the art skin: an A-Z initial is the painted illuminated capital (inline; the text keeps its first letter as the alternate text)
    val painted = paintedInitialOn(text)
    val styled = remember(text, accent, fontSize, painted) { buildAnnotatedString {
        if (painted) appendInlineContent(PAINTED_INITIAL, text.substring(0, 1))
        else withStyle(SpanStyle(color = accent, fontSize = fontSize * 1.9f, fontFamily = TitleFont)) { append(text.substring(0, 1)) }
        append(text.substring(1)) } }
    Text(styled, modifier, color = color, fontSize = fontSize, lineHeight = lineHeight, fontFamily = fontFamily,
        inlineContent = if (painted) paintedInitialContent(if (fontSize.isSp) fontSize * 2.4f else 36.sp) else emptyMap())
}
