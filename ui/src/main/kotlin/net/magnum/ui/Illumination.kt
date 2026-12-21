package net.magnum.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Illuminated reader, story borders and background fields (owner, 21 Dec 2026: "sacred art ... sacred storytelling through art, symbols,
 * correspondences"). Manuscript grammar from the ARS SACRA atlas (06 DESIGN section 2: rubrication and initial rank are the pre-print
 * heading system; 12 MYTH & STORY section 5: a frieze/border can carry the story of the page). Everything is original geometry drawn in
 * code, built once per size in drawWithCache; nothing animates. No lettering is drawn anywhere except the text's own first letter
 * (which is the string's real first character, enlarged in place) and the planets' and signs' own Unicode glyphs in the medallions.
 * The strings shown are never changed: decoration is drawn round and behind them, so search and tests see the same text.
 */

/** The reader settings, kept in the app's settings file beside the ornament kit's. */
object ReaderArt {
    const val ILLUMINATED_KEY = "illuminated_pages"      // absent: follow the ornament density (on at Rich and Maximal)
    const val FIELD_KEY = "background_field"
    const val REDUCE_KEY = "reduce_reading_decor"
    /** The background fields: key to label. "stars" is the existing backdrop, unchanged. */
    val FIELDS = listOf("stars" to "Stars", "lattice" to "Lattice", "guilloche" to "Guilloche", "plain" to "Plain")
    val FIELD_NOTE = mapOf(
        "stars" to "The backdrop as before: the nebula and its star field when Nebula glass is on.",
        "lattice" to "A sacred-geometry lattice in the theme's gold, very faint under a scrim: six-fold (the Flower of Life's circles) or eight-fold (stars and crosses), by theme.",
        "guilloche" to "Concentric engraved guilloche rings in the theme's gold, very faint under a scrim.",
        "plain" to "The theme's ground colour only: no backdrop at all (the calmest and cheapest).")
    private val explicit = mutableStateOf<Boolean?>(null)
    private val fieldSt = mutableStateOf("stars")
    private val reduce = mutableStateOf(false)
    @Volatile private var loaded = false
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("magnum_settings", Context.MODE_PRIVATE)
    fun load(ctx: Context) { if (!loaded) { loaded = true; val p = prefs(ctx)
        explicit.value = if (p.contains(ILLUMINATED_KEY)) p.getBoolean(ILLUMINATED_KEY, true) else null
        fieldSt.value = p.getString(FIELD_KEY, "stars")?.takeIf { k -> FIELDS.any { it.first == k } } ?: "stars"
        reduce.value = p.getBoolean(REDUCE_KEY, false) } }
    /** The owner's explicit choice for illuminated pages, or null to follow the density. */
    val illuminatedChoice: Boolean? get() = explicit.value
    val fieldStyle: String get() = fieldSt.value
    val reduceForReading: Boolean get() = reduce.value
    fun setIlluminated(ctx: Context, v: Boolean) { load(ctx); prefs(ctx).edit().putBoolean(ILLUMINATED_KEY, v).apply(); explicit.value = v }
    fun followDensity(ctx: Context) { load(ctx); prefs(ctx).edit().remove(ILLUMINATED_KEY).apply(); explicit.value = null }
    fun setField(ctx: Context, v: String) { load(ctx); if (FIELDS.none { it.first == v }) return; prefs(ctx).edit().putString(FIELD_KEY, v).apply(); fieldSt.value = v }
    fun setReduce(ctx: Context, v: Boolean) { load(ctx); prefs(ctx).edit().putBoolean(REDUCE_KEY, v).apply(); reduce.value = v }
}

/** The "Illuminated pages" setting as it stands (the owner's choice, else on at Rich and Maximal density). */
@Composable
fun illuminatedPages(): Boolean { val ctx = LocalContext.current; remember { ReaderArt.load(ctx); 0 }; return ReaderArt.illuminatedChoice ?: (ornamentDensity() >= OrnamentDensity.RICH) }

/** The "Reduce decoration for reading" switch. */
@Composable
fun reduceForReading(): Boolean { val ctx = LocalContext.current; remember { ReaderArt.load(ctx); 0 }; return ReaderArt.reduceForReading }

/** True when text pages are drawn as illuminated manuscript pages: decorative touches on, illuminated pages on, reading not reduced. */
@Composable
fun illuminatedOn(): Boolean = decorOn() && !reduceForReading() && illuminatedPages()

/** The chosen background field: stars, lattice, guilloche or plain. */
@Composable
fun backgroundField(): String { val ctx = LocalContext.current; remember { ReaderArt.load(ctx); 0 }; return ReaderArt.fieldStyle }

/** For the root of a text page: with "Reduce decoration for reading" on, the page lies on the plain ground (no lattice or guilloche under it). */
@Composable
fun readingGround(): Modifier { val f = backgroundField(); return if (reduceForReading() && (f == "lattice" || f == "guilloche")) Modifier.background(Night) else Modifier }

/** True inside an illuminated page: shared text composables (the psalm text) draw rubric verse numbers, the initial and line-fillers. */
val LocalIlluminated = compositionLocalOf { false }

// ---------------------------------------------------------------- correspondences that a border can tell

/** The kinds of symbol a story border can carry. */
enum class StoryKind { PLANET, SIGN, ELEMENT, MOON, SEPHIRAH }

/** One symbol of a page's correspondence chain; [note] says where it came from when it is not the text's own (e.g. "planet of the day"). */
data class StoryKey(val kind: StoryKind, val value: String, val note: String = "")

/** Reads correspondence fields into story keys, and writes the plain-English legend. Nothing is guessed: a field that does not name a symbol gives none. */
object StoryKeys {
    val SEPHIROT = listOf("Kether", "Chokmah", "Binah", "Chesed", "Geburah", "Tiphareth", "Netzach", "Hod", "Yesod", "Malkuth")
    val ELEMENTS = listOf("Fire", "Water", "Air", "Earth")
    private const val SIGN_GLYPHS = "♈♉♊♋♌♍♎♏♐♑♒♓"
    /** Element colours for a border's accent: a common modern convention (Fire red, Water blue, Air yellow, Earth green), not a source's claim. */
    private val ELEMENT_COLOR = mapOf("Fire" to Color(0xFFD84343), "Water" to Color(0xFF3F6FD8), "Air" to Color(0xFFF2B636), "Earth" to Color(0xFF3FBF7F))
    private fun word(s: String?, w: String) = s != null && Regex("\\b" + Regex.escape(w) + "\\b", RegexOption.IGNORE_CASE).containsMatchIn(s)

    fun planet(s: String?, note: String = ""): StoryKey? = net.magnum.core.CHALDEAN.firstOrNull { word(s, it) }?.let { StoryKey(StoryKind.PLANET, it, note) }
    fun sign(s: String?, note: String = ""): StoryKey? = net.magnum.core.SIGNS.firstOrNull { word(s, it) }?.let { StoryKey(StoryKind.SIGN, it, note) }
    fun element(s: String?, note: String = ""): StoryKey? = ELEMENTS.firstOrNull { word(s, it) }?.let { StoryKey(StoryKind.ELEMENT, it, note) }
    fun moon(s: String?, note: String = ""): StoryKey? { val t = s?.lowercase() ?: return null
        val v = when { "wax" in t -> "waxing"; "wan" in t -> "waning"; "full" in t -> "full"; Regex("\\bnew\\b|\\bdark\\b").containsMatchIn(t) -> "new"; else -> null }
        return v?.let { StoryKey(StoryKind.MOON, it, note) } }
    fun sephirah(s: String?, note: String = ""): StoryKey? { if (s.isNullOrBlank()) return null
        val n = Regex("\\b(10|[1-9])\\b").find(s)?.value?.toIntOrNull() ?: SEPHIROT.indexOfFirst { s.contains(it.take(4), ignoreCase = true) }.takeIf { it >= 0 }?.plus(1)
        return n?.takeIf { it in 1..10 }?.let { StoryKey(StoryKind.SEPHIRAH, it.toString(), note) } }

    /** The chain in order: planet(s), sign, element, Moon phase, sephirah (at most six). */
    fun of(planets: Collection<String> = emptyList(), sign: String? = null, element: String? = null, moonPhases: Collection<String> = emptyList(), sephirah: String? = null): List<StoryKey> =
        (planets.mapNotNull { planet(it) }.distinctBy { it.value }.take(2) + listOfNotNull(sign(sign), element(element)) +
            moonPhases.mapNotNull { moon(it) }.take(1) + listOfNotNull(sephirah(sephirah))).take(6)

    /** The moment's chain from the moment emblem's own data: the day's planet and the Moon's phase now. */
    fun moment(c: Cosmos): List<StoryKey> = listOf(StoryKey(StoryKind.PLANET, c.day, "planet of the day"),
        StoryKey(StoryKind.MOON, when { c.moonLit >= 0.97f -> "full"; c.moonLit <= 0.03f -> "new"; c.moonWaxing -> "waxing"; else -> "waning" }, "today"))

    fun label(k: StoryKey): String = when (k.kind) {
        StoryKind.MOON -> "${k.value} Moon"
        StoryKind.SEPHIRAH -> k.value.toIntOrNull()?.let { "${SEPHIROT[it - 1]} (sephirah $it)" } ?: k.value
        else -> k.value } + if (k.note.isNotBlank()) " (${k.note})" else ""

    /** "Border: Sun, Leo, Fire, waxing Moon". */
    fun legend(keys: List<StoryKey>): String = "Border: " + keys.joinToString(", ") { label(it) }

    /** The border's accent: the first planet's colour, else the sign's element colour, else the element's; null when nothing says. */
    fun accentOf(keys: List<StoryKey>): Color? = keys.firstOrNull { it.kind == StoryKind.PLANET }?.let { PLANET_COLOR[it.value] }
        ?: keys.firstOrNull { it.kind == StoryKind.SIGN }?.let { k -> ELEMENT_COLOR[ELEMENTS[listOf(0, 3, 2, 1)[net.magnum.core.SIGNS.indexOf(k.value).coerceAtLeast(0) % 4]]] }
        ?: keys.firstOrNull { it.kind == StoryKind.ELEMENT }?.let { ELEMENT_COLOR[it.value] }

    /** The Unicode glyph drawn for a planet or sign (the app's own font characters), or null for the drawn kinds. */
    fun glyph(k: StoryKey): String? = when (k.kind) {
        StoryKind.PLANET -> GLYPH[k.value]
        StoryKind.SIGN -> net.magnum.core.SIGNS.indexOf(k.value).takeIf { it >= 0 }?.let { SIGN_GLYPHS[it].toString() }
        else -> null }

    /** Adds the drawn symbol of [k] (element triangle, Moon phase, sephirah beads) centred at [c] within radius [r]: lines to [marks], solids to [fills]. */
    fun addSymbol(k: StoryKey, c: Offset, r: Float, marks: Path, fills: Path) {
        when (k.kind) {
            StoryKind.ELEMENT -> { val up = k.value == "Fire" || k.value == "Air"; val s = r * 0.62f; val dir = if (up) -1f else 1f
                val tip = Offset(c.x, c.y + dir * s); val b1 = Offset(c.x - s * 0.87f, c.y - dir * s * 0.5f); val b2 = Offset(c.x + s * 0.87f, c.y - dir * s * 0.5f)
                marks.moveTo(tip.x, tip.y); marks.lineTo(b1.x, b1.y); marks.lineTo(b2.x, b2.y); marks.close()
                if (k.value == "Air" || k.value == "Earth") { val y = c.y + dir * s * 0.1f; marks.moveTo(c.x - s * 0.62f, y); marks.lineTo(c.x + s * 0.62f, y) } }
            StoryKind.MOON -> { val m = r * 0.5f; val box = Rect(c, m); marks.addOval(box)
                when (k.value) { "full" -> fills.addOval(box)
                    "waxing" -> { fills.arcTo(box, -90f, 180f, true); fills.close() }
                    "waning" -> { fills.arcTo(box, 90f, 180f, true); fills.close() } } }
            StoryKind.SEPHIRAH -> { val n = k.value.toIntOrNull() ?: 1; val b = r * 0.1f
                if (n == 1) fills.addOval(Rect(c, b * 1.6f))
                else for (j in 0 until n) { val a = -PI / 2 + j * 2 * PI / n; fills.addOval(Rect(Offset(c.x + r * 0.5f * cos(a).toFloat(), c.y + r * 0.5f * sin(a).toFloat()), b)) } }
            else -> {}
        }
    }
}

// ---------------------------------------------------------------- story border

/**
 * A story border: the page's correspondence chain as a band of small medallions, in order, joined by a vine with leaves, so the border reads
 * left to right as the chain (sacred storytelling as a frieze). Planets and signs show their own glyphs; elements, Moon phases and sephiroth are drawn.
 */
@Composable
fun StoryBand(keys: List<StoryKey>, accent: Color = Gold, modifier: Modifier = Modifier, height: Dp = 30.dp) {
    if (keys.isEmpty() || !decorOn()) return
    val way = currentColourway()
    Spacer(modifier.fillMaxWidth().height(height).drawWithCache {
        val u = 1.dp.toPx(); val w = size.width; val cy = size.height / 2; val r = (size.height / 2 - 1.5f * u).coerceAtLeast(4f)
        val n = keys.size; val step = w / n
        val centres = List(n) { Offset(step * (it + 0.5f), cy) }
        val vine = Path(); val leaves = Path(); val rings = Path(); val discs = Path(); val marks = Path(); val fills = Path()
        val ends = listOf(2f * u) + centres.flatMap { listOf(it.x - r * 1.05f, it.x + r * 1.05f) } + listOf(w - 2f * u)
        for (s in 0 until ends.size / 2) { val a = ends[2 * s]; val b = ends[2 * s + 1]; if (b - a < 6f * u) continue
            val amp = (r * 0.32f).coerceAtMost((b - a) / 5f); val sign = if (s % 2 == 0) -1f else 1f
            for (j in 0..18) { val x = a + (b - a) * j / 18f; val y = cy + sign * amp * sin(PI * j / 18.0).toFloat(); if (j == 0) vine.moveTo(x, y) else vine.lineTo(x, y) }
            // a leaf at the crest of each span, turned away from the vine (a lens of two arcs)
            if (b - a > 16f * u) { val mx = (a + b) / 2; val my = cy + sign * amp; val lx = 3.2f * u; val ly = 2.6f * u * sign
                leaves.moveTo(mx - lx, my); leaves.quadraticBezierTo(mx, my + ly * 2.2f, mx + lx, my); leaves.quadraticBezierTo(mx, my + ly * 0.6f, mx - lx, my); leaves.close() } }
        centres.forEachIndexed { i, c -> rings.addOval(Rect(c, r)); rings.addOval(Rect(c, r * 0.8f)); discs.addOval(Rect(c, r * 0.8f)); StoryKeys.addSymbol(keys[i], c, r * 0.8f, marks, fills) }
        val ramp = GoldRamp.of(accent, way); val pen = GoldPen(ramp, 0.9f * u, 0.9f); val penThin = GoldPen(ramp, 0.6f * u, 0.7f)
        val enamel = way.enamel; val light = StyleBible.GoldLight; val markStroke = Stroke(1.05f * u)
        val tints = keys.map { k -> (if (k.kind == StoryKind.PLANET) PLANET_COLOR[k.value] else null)?.copy(alpha = 0.26f) }
        val glyphs = keys.map { StoryKeys.glyph(it) }
        onDrawBehind {
            penThin.stroke(this, vine); penThin.fill(this, leaves)
            drawPath(discs, enamel)
            for (i in centres.indices) tints[i]?.let { drawCircle(it, r * 0.8f, centres[i]) }
            pen.stroke(this, rings)
            drawPath(marks, light, style = markStroke); drawPath(fills, light)
            for (i in centres.indices) glyphs[i]?.let { glyph(it, centres[i], r * 1.02f, light) }
        }
    })
}

/** The legend under a story border, in plain English. */
@Composable
fun StoryLegend(keys: List<StoryKey>, modifier: Modifier = Modifier) {
    if (keys.isEmpty()) return
    Text(StoryKeys.legend(keys), modifier.fillMaxWidth(), fontSize = 12.sp, color = Dim, textAlign = TextAlign.Center)
}

/**
 * A manuscript page border: a modelled-gold outer rule, an inner hairline in the correspondence's colour [tone], a medallion with the
 * correspondence's symbol at each corner, and a lozenge at the middle of each side. Give the content about 18 dp padding.
 */
fun Modifier.illuminatedBorder(accent: Color, tone: Color, corner: StoryKey?, colourway: Colourway = Colourway.forTheme()): Modifier = drawWithCache {
    val u = 1.dp.toPx(); val w = size.width; val h = size.height; val o = 3f * u; val i2 = 6.5f * u; val mr = 6.5f * u
    val outer = Path(); val inner = Path(); val rings = Path(); val discs = Path(); val marks = Path(); val fills = Path(); val loz = Path()
    if (w > 60f * u && h > 40f * u) {
        outer.addRect(Rect(o, o, w - o, h - o)); inner.addRect(Rect(i2, i2, w - i2, h - i2))
        val cs = listOf(Offset(o + mr * 0.6f, o + mr * 0.6f), Offset(w - o - mr * 0.6f, o + mr * 0.6f), Offset(o + mr * 0.6f, h - o - mr * 0.6f), Offset(w - o - mr * 0.6f, h - o - mr * 0.6f))
        cs.forEach { c -> rings.addOval(Rect(c, mr)); discs.addOval(Rect(c, mr * 0.78f)); if (corner != null) StoryKeys.addSymbol(corner, c, mr * 0.78f, marks, fills) }
        val s = 2.6f * u; val mid = (o + i2) / 2
        for ((x, y) in listOf(w / 2 to mid, w / 2 to h - mid, mid to h / 2, w - mid to h / 2)) { loz.moveTo(x, y - s); loz.lineTo(x + s, y); loz.lineTo(x, y + s); loz.lineTo(x - s, y); loz.close() }
    }
    val ramp = GoldRamp.of(accent, colourway); val pen = GoldPen(ramp, 0.95f * u, 0.85f)
    val hair = Stroke(0.7f * u); val toneLine = tone.copy(alpha = 0.75f); val enamel = colourway.enamel
    val g = corner?.let { StoryKeys.glyph(it) }; val light = StyleBible.GoldLight; val markStroke = Stroke(0.9f * u)
    val tint = corner?.takeIf { it.kind == StoryKind.PLANET }?.let { PLANET_COLOR[it.value]?.copy(alpha = 0.28f) }
    val centres = if (w > 60f * u && h > 40f * u) listOf(Offset(o + mr * 0.6f, o + mr * 0.6f), Offset(w - o - mr * 0.6f, o + mr * 0.6f), Offset(o + mr * 0.6f, h - o - mr * 0.6f), Offset(w - o - mr * 0.6f, h - o - mr * 0.6f)) else emptyList()
    onDrawWithContent {
        drawPath(inner, toneLine, style = hair)
        drawContent()
        pen.stroke(this, outer); drawPath(loz, tone)
        drawPath(discs, enamel); if (tint != null) for (c in centres) drawCircle(tint, mr * 0.78f, c)
        pen.stroke(this, rings); drawPath(marks, light, style = markStroke); drawPath(fills, light)
        if (g != null) for (c in centres) glyph(g, c, mr * 1.0f, light)
    }
}

/**
 * An illuminated page round a long text: the story border band above, a manuscript border whose corner medallions and inner rule take the
 * text's own correspondence (or, when the screen knows none, the day's planet and the Moon from the moment emblem), the text, a tailpiece,
 * and the legend line. With illumination off it is a plain Column.
 */
@Composable
fun IlluminatedPage(story: List<StoryKey>, accent: Color = Gold, modifier: Modifier = Modifier, tailpiece: Int = 1, content: @Composable ColumnScope.() -> Unit) {
    if (!illuminatedOn()) { Column(modifier) { content() }; return }
    val cz = LocalCosmos.current
    val keys = story.ifEmpty { StoryKeys.moment(cz) }
    val tone = StoryKeys.accentOf(keys)?.let { legibleOnTheme(it) } ?: Rubric
    val way = currentColourway()
    Column(modifier.fillMaxWidth()) {
        StoryBand(keys, accent, Modifier.padding(horizontal = 2.dp, vertical = 4.dp))
        Column(Modifier.fillMaxWidth().illuminatedBorder(accent, tone, keys.first(), way).padding(horizontal = 18.dp, vertical = 20.dp)) { content() }
        Tailpiece(tailpiece, accent)
        StoryLegend(keys, Modifier.padding(horizontal = 4.dp))
    }
}

/** True when [text] begins (at its first letter) in the Latin script: the initial and line-fillers are drawn only there (never on Hebrew, Greek or Arabic lines). */
private fun latinStart(text: String): Boolean = text.firstOrNull { it.isLetter() }?.let { Character.UnicodeScript.of(it.code) == Character.UnicodeScript.LATIN } ?: false

/** [text] with a leading number ("3. ", "12) ") in the rubric colour. The string is unchanged. */
fun rubricPrefix(text: String, rubric: Color): AnnotatedString {
    val m = Regex("^\\s*\\d+[.):]?\\s*").find(text)
    return buildAnnotatedString { if (m == null) append(text) else { withStyle(SpanStyle(color = rubric)) { append(text.substring(0, m.range.last + 1)) }; append(text.substring(m.range.last + 1)) } }
}

/**
 * Long text set as a manuscript page: the first letter enlarged in place inside a small decorated square (lapis enamel, modelled-gold frame,
 * corner leaves and beads: geometry and foliage only), and line-fillers (small bars and lozenges in rubric and lapis) after the last line of
 * each paragraph where the line stops short. The string is the same string: the initial is its own first character.
 * [initial] false draws fillers only. Hebrew, Greek and other scripts are left plain.
 */
@Composable
fun IlluminatedText(text: String, modifier: Modifier = Modifier, accent: Color = Gold, fontSize: TextUnit = 16.sp, lineHeight: TextUnit = TextUnit.Unspecified,
                    fontFamily: FontFamily? = BookFont, color: Color = Ink, initial: Boolean = true, fillers: Boolean = true) {
    val latin = remember(text) { latinStart(text) }
    val painted = initial && paintedInitialOn(text)      // the art skin: an A-Z initial is the painted capital, laid inline
    val cap = initial && latin && text.length >= 40 && text[0].isLetter() && !painted
    val title = TitleFont
    val styled = remember(text, fontSize, cap, title, painted) { buildAnnotatedString {
        if (painted) { appendInlineContent(PAINTED_INITIAL, text.substring(0, 1)); append(text.substring(1)) }
        else if (cap) { withStyle(SpanStyle(color = StyleBible.GoldLight, fontSize = fontSize * 2.1f, fontFamily = title, letterSpacing = 0.32.em)) { append(text.substring(0, 1)) }; append(text.substring(1)) }
        else append(text) } }
    var layout by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    val way = currentColourway(); val rubric = Rubric; val lapis = LapisAccent; val enamel = StyleBible.LapisBlue
    val ends: List<Int> = remember(text, fillers) { if (!fillers || !latin) emptyList<Int>() else buildList<Int> {
        var k = 0; while (k < text.length && size < 40) { val j = text.indexOf("\n\n", k); if (j < 0) break; if (j > 0) add(j - 1); k = j + 2 }
        if (text.isNotBlank()) add(text.trimEnd().length - 1) } }
    Text(styled, modifier.fillMaxWidth().padding(start = if (cap) 5.dp else 0.dp, top = if (cap) 8.dp else 0.dp).drawWithCache {
        val l = layout; val u = 1.dp.toPx(); val w = size.width
        val frame = Path(); val ground = Path(); val leaves = Path(); val beads = Path(); val barsR = Path(); val barsL = Path(); val rules = Path()
        if (l != null && l.layoutInput.text.text == text) {
            if (cap && text.isNotEmpty()) { val bb = l.getBoundingBox(0); val p = 3f * u
                // the square is fitted to the glyph, not the line box (a fixed line height leaves the large initial taller than its line)
                val big = if (fontSize.isSp) (fontSize * 2.1f).toPx() else bb.height; val base = l.firstBaseline
                val sq = Rect(bb.left - p, base - big * 0.86f, (bb.right - big * 0.32f + p).coerceAtLeast(bb.left + big * 0.5f), base + big * 0.12f)
                ground.addRect(sq); frame.addRect(sq); frame.addRect(Rect(sq.left + 2.2f * u, sq.top + 2.2f * u, sq.right - 2.2f * u, sq.bottom - 2.2f * u))
                // corner leaves turned outward on the diagonals, a bead at each corner, a curl at the middle of each side
                for ((cx, cy, sx, sy) in listOf(Quad(sq.left, sq.top, -1f, -1f), Quad(sq.right, sq.top, 1f, -1f), Quad(sq.left, sq.bottom, -1f, 1f), Quad(sq.right, sq.bottom, 1f, 1f))) {
                    val lx = 3.6f * u; val tip = Offset(cx + sx * lx, cy + sy * lx)
                    leaves.moveTo(cx, cy); leaves.quadraticBezierTo(cx + sx * lx * 0.9f, cy + sy * lx * 0.1f, tip.x, tip.y); leaves.quadraticBezierTo(cx + sx * lx * 0.1f, cy + sy * lx * 0.9f, cx, cy); leaves.close()
                    beads.addOval(Rect(Offset(cx, cy), 1.1f * u)) }
                val my = (sq.top + sq.bottom) / 2; val mx = (sq.left + sq.right) / 2; val c = 2.4f * u
                frame.moveTo(sq.left, my - c); frame.quadraticBezierTo(sq.left - c * 1.3f, my, sq.left, my + c)
                frame.moveTo(mx - c, sq.bottom); frame.quadraticBezierTo(mx, sq.bottom + c * 1.3f, mx + c, sq.bottom)
            }
            // line-fillers: a hairline and alternating rubric bars and lapis lozenges from the end of a short last line to the right edge
            for ((n, e) in ends.withIndex()) { if (e < 0 || e >= l.layoutInput.text.length) continue
                val line = l.getLineForOffset(e); val x0 = l.getLineRight(line) + 5f * u; val x1 = w - 2f * u
                if (x1 - x0 < 22f * u) continue
                val top = l.getLineTop(line); val cy = top + (l.getLineBottom(line) - top) * 0.58f   // about the middle of the x-height
                rules.moveTo(x0, cy); rules.lineTo(x1, cy)
                var x = x0 + 2f * u; var k = n
                while (x + 7f * u <= x1) { if (k % 2 == 0) barsR.addRect(Rect(x, cy - 1.3f * u, x + 6f * u, cy + 1.3f * u))
                    else { val s = 2.2f * u; val xc = x + 3f * u; barsL.moveTo(xc, cy - s); barsL.lineTo(xc + s * 1.4f, cy); barsL.lineTo(xc, cy + s); barsL.lineTo(xc - s * 1.4f, cy); barsL.close() }
                    x += 9f * u; k++ }
            }
        }
        val pen = GoldPen(GoldRamp.of(accent, way), 0.85f * u, 0.95f); val hair = Stroke(0.6f * u)
        val ruleCol = rubric.copy(alpha = 0.5f); val rubricCol = rubric.copy(alpha = 0.85f); val lapisCol = lapis.copy(alpha = 0.85f)
        onDrawBehind {
            drawPath(ground, enamel); pen.stroke(this, frame); pen.fill(this, leaves); pen.fill(this, beads)
            drawPath(rules, ruleCol, style = hair); drawPath(barsR, rubricCol); drawPath(barsL, lapisCol)
        }
    }, color = color, fontSize = fontSize, lineHeight = lineHeight, fontFamily = fontFamily, onTextLayout = { layout = it },
        inlineContent = if (painted) paintedInitialContent(if (fontSize.isSp) fontSize * 2.6f else 40.sp) else emptyMap())
}

private data class Quad(val a: Float, val b: Float, val c: Float, val d: Float)

// ---------------------------------------------------------------- background fields

/** Lattice symmetry by theme: eight-fold stars and crosses for the gold and lapis themes and the parchment page, six-fold circles otherwise. */
private fun eightFold(key: String) = key in setOf("maxgold", "lapis", "parchment", "kemet", "aurum", "deco", "grimoire")

/** The six-fold lattice: circles of radius [s] on a triangular grid of spacing [s] (the Flower of Life's construction), covering [sz]. */
private fun hexLattice(p: Path, sz: Size, s: Float) {
    val dy = s * sqrt(3f) / 2f; var j = 0; var y = 0f
    while (y <= sz.height + s) { var x = if (j % 2 == 0) 0f else s / 2f; while (x <= sz.width + s) { p.addOval(Rect(Offset(x, y), s)); x += s }; y += dy; j++ }
}

/** The eight-fold lattice: an eight-pointed star (two squares) at every node of a square grid of spacing [s]; neighbouring points touch, leaving crosses between. */
private fun octLattice(p: Path, sz: Size, s: Float) {
    val r = s / 2f; var y = 0f
    while (y <= sz.height + s) { var x = 0f
        while (x <= sz.width + s) { for (rot in listOf(0.0, PI / 4)) { for (k in 0..3) { val a = rot + k * PI / 2; val px = x + r * cos(a).toFloat(); val py = y + r * sin(a).toFloat(); if (k == 0) p.moveTo(px, py) else p.lineTo(px, py) }; p.close() }
            x += s }
        y += s }
}

/** Concentric guilloché: [rings] rings round a centre, each two phase-shifted sine-modulated circles crossing in a chain. */
private fun guillocheField(p: Path, sz: Size, rings: Int = 9) {
    val c = Offset(sz.width / 2f, sz.height * 0.38f); val maxR = hypot(sz.width, sz.height) * 0.62f
    for (j in 1..rings) { val R = maxR * j / rings; val a = (maxR / rings) * 0.28f; val k = 10 + 4 * j
        for (ph in listOf(0.0, PI / k)) { for (t in 0..720) { val th = t * 2 * PI / 720; val rr = R + a * sin(k * th + ph).toFloat()
            val x = c.x + rr * cos(th).toFloat(); val y = c.y + rr * sin(th).toFloat(); if (t == 0) p.moveTo(x, y) else p.lineTo(x, y) } } }
}

/**
 * The generated background field behind every screen: a lattice or guilloché in the theme's gold at 0.16 alpha, under a scrim of the ground at
 * 0.55, so a line reaches at most 0.072 of the gold over the ground. Body text keeps 7:1 where a line crosses (SacredThemes.audit checks it).
 * Built once per screen size; still. "stars" and "plain" draw nothing here (stars are the existing backdrop).
 */
@Composable
fun BackgroundField(style: String, modifier: Modifier = Modifier) {
    if (style != "lattice" && style != "guilloche") return
    val key = ThemeState.pack.key; val line = ThemeState.pack.gold.c(); val ground = Night
    Spacer(modifier.fillMaxSize().drawWithCache {
        val u = 1.dp.toPx(); val p = Path()
        if (style == "lattice") { if (eightFold(key)) octLattice(p, size, 34f * u) else hexLattice(p, size, 30f * u) } else guillocheField(p, size)
        val stroke = Stroke(0.7f * u); val col = line.copy(alpha = 0.16f); val scrim = ground.copy(alpha = 0.55f)
        onDrawBehind { drawPath(p, col, style = stroke); drawRect(scrim) }
    })
}
