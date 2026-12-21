package net.magnum.ui

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/*
 * Ars Calligraphica Sacra: structures whose lines are made of the words themselves (micrography), never of filler.
 *
 *  - The seven planetary divine names are Liber 777 (1909) column V, "God-Names in Assiah", rows 3-9 (the Sephiroth of the
 *    planets), as stored in the app's 777 table. Row 8 is stored as אלהים בצאות; it is drawn with the spelling צבאות that
 *    the same table gives for row 7 and that the Hebrew Bible uses (the stored form is kept unchanged in the table).
 *  - The Theban lines are the same names transliterated into Latin letters (the Golden Dawn transliteration) and written in
 *    Agrippa's Theban alphabet (Occult Philosophy III.29), which is a cipher for Latin letters. They are a transliteration,
 *    not a translation, and Theban has no letters for J, U or W (I and V serve).
 *  - Letters are never mirrored or stretched: every line of text is drawn upright along its edge (turned through 180°
 *    where the edge runs right to left) and fitted by size only. Hebrew keeps its right-to-left order.
 */
object SacredNames {
    val HEBREW = linkedMapOf("Saturn" to "יהוה אלהים", "Jupiter" to "אל", "Mars" to "אלהים גבור", "Sun" to "יהוה אלוה ודעת",
        "Venus" to "יהוה צבאות", "Mercury" to "אלהים צבאות", "Moon" to "שדי אל חי")
    val LATIN = mapOf("Saturn" to "IHVH ELOHIM", "Jupiter" to "EL", "Mars" to "ELOHIM GIBOR", "Sun" to "IHVH ELOAH VA DAATH",
        "Venus" to "IHVH TZABAOTH", "Mercury" to "ELOHIM TZABAOTH", "Moon" to "SHADDAI EL CHAI")
    val ENGLISH = mapOf("Saturn" to "The Lord God", "Jupiter" to "God", "Mars" to "God the Mighty", "Sun" to "The Lord God of Knowledge",
        "Venus" to "The Lord of Hosts", "Mercury" to "God of Hosts", "Moon" to "The Almighty Living God")
    const val SOURCE = "Liber 777 (1909) col. V rows 3-9; Theban after Agrippa III.29 (transliteration)"
    val PLANETS_ENGLISH get() = ENGLISH.entries.joinToString("; ") { "${it.key}: ${it.value}" }
    /** Agrippa's number of each planet: its magic square and the points of its star (Saturn 3 … Moon 9). */
    val NUMBER = mapOf("Saturn" to 3, "Jupiter" to 4, "Mars" to 5, "Sun" to 6, "Venus" to 7, "Mercury" to 8, "Moon" to 9)
}

/** Paints for the three hands: Hebrew (system serif with Hebrew), Theban (the app's traced font), Latin capitals. */
class CalligraphyPaints(ctx: android.content.Context) {
    private val thebanFace: Typeface? = runCatching { androidx.core.content.res.ResourcesCompat.getFont(ctx, R.font.magus_theban) }.getOrNull()
    fun hebrew(color: Color) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color.toArgb(); textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD) }
    fun theban(color: Color) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color.toArgb(); textAlign = Paint.Align.CENTER; typeface = thebanFace ?: Typeface.SERIF }
    fun latin(color: Color) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color.toArgb(); textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL); letterSpacing = 0.12f }
}

@Composable
fun rememberCalligraphy(): CalligraphyPaints { val ctx = LocalContext.current; return remember { CalligraphyPaints(ctx) } }

/** Turns the segment so the text reads upright: returns (from, to) with from left of to. */
private fun upright(a: Offset, b: Offset): Pair<Offset, Offset> = if (b.x < a.x - 0.5f) b to a else a to b

/**
 * Writes [text] once along the segment [a]-[b], upright and centred, its size fitted so it fills [fill] of the length
 * (never above [maxPx]). The baseline sits on the segment, raised by [lift] (positive = toward the reader's top).
 */
fun DrawScope.textAlong(a0: Offset, b0: Offset, text: String, p: Paint, fill: Float = 0.9f, maxPx: Float = 64f, lift: Float = 0f) = drawIntoCanvas { cv ->
    val (a, b) = upright(a0, b0); val len = hypot(b.x - a.x, b.y - a.y); if (len < 4f || text.isBlank()) return@drawIntoCanvas
    p.textSize = 20f; val w = p.measureText(text).coerceAtLeast(1f); p.textSize = (20f * len * fill / w).coerceAtMost(maxPx)
    val ang = Math.toDegrees(atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())).toFloat()
    val m = Offset((a.x + b.x) / 2, (a.y + b.y) / 2); val fm = p.fontMetrics
    cv.nativeCanvas.save(); cv.nativeCanvas.rotate(ang, m.x, m.y)
    cv.nativeCanvas.drawText(text, m.x, m.y - lift - (fm.ascent + fm.descent) / 2f, p)
    cv.nativeCanvas.restore()
}

/**
 * Micrography: the line from [a] to [b] is made only of [text], repeated with a small separator at a fixed size [px], so the
 * words themselves are the stroke. The run is trimmed to whole repetitions and centred (never squeezed letter by letter).
 */
fun DrawScope.microLine(a0: Offset, b0: Offset, text: String, p: Paint, px: Float, sep: String = " · ") = drawIntoCanvas { cv ->
    val (a, b) = upright(a0, b0); val len = hypot(b.x - a.x, b.y - a.y); if (len < 4f || text.isBlank()) return@drawIntoCanvas
    p.textSize = px; val measured = p.measureText(text + sep); if (measured < 1f) return@drawIntoCanvas   // no font metrics (e.g. a headless test): draw nothing
    val unit = measured
    val n = (len / unit).toInt().coerceIn(1, 60); val run = (List(n) { text }.joinToString(sep)).let { if (p.measureText(it) > len) text else it }
    val ang = Math.toDegrees(atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())).toFloat()
    val m = Offset((a.x + b.x) / 2, (a.y + b.y) / 2); val fm = p.fontMetrics
    cv.nativeCanvas.save(); cv.nativeCanvas.rotate(ang, m.x, m.y)
    cv.nativeCanvas.drawText(run, m.x, m.y - (fm.ascent + fm.descent) / 2f, p)
    cv.nativeCanvas.restore()
}

/** Writes [text] repeated round a circle of radius [r] (upright to the circle, reading clockwise), as a micrographic ring. */
fun DrawScope.microRing(c: Offset, r: Float, text: String, p: Paint, px: Float, sep: String = "  ✦  ") = drawIntoCanvas { cv ->
    p.textSize = px; val unit = p.measureText(text + sep).coerceAtLeast(1f); val circ = (2 * Math.PI * r).toFloat()
    val n = (circ / unit).toInt().coerceAtLeast(1); val run = List(n) { text }.joinToString(sep, postfix = sep)
    val path = android.graphics.Path().apply { addCircle(c.x, c.y, r, android.graphics.Path.Direction.CW) }
    val al = p.textAlign; p.textAlign = Paint.Align.LEFT
    val extra = (circ - p.measureText(run)) / n
    p.letterSpacing = (p.letterSpacing + extra / px / run.length * n).coerceIn(-0.05f, 0.5f)
    cv.nativeCanvas.drawTextOnPath(run, path, 0f, px * 0.35f, p); p.textAlign = al; p.letterSpacing = 0f
}

private fun vtx(c: Offset, r: Float, i: Int, n: Int, rot: Double = 90.0) = Offset(c.x + r * cos(Math.toRadians(rot - i * 360.0 / n)).toFloat(), c.y - r * sin(Math.toRadians(rot - i * 360.0 / n)).toFloat())

/**
 * Micrographia Geometrica: the planet's own figure built from its divine name. The star of Agrippa's number (triangle for
 * Saturn, square for Jupiter, then {5/2} … {9/4}) is drawn only in the Hebrew name; the enclosing polygon carries the name
 * once per side in larger letters; the outer ring is the Theban transliteration; the planet's glyph sits at the heart.
 */
@Composable
fun MicrographiaStar(planet: String, size: Dp, modifier: Modifier = Modifier) {
    val cal = rememberCalligraphy()
    val pc = PLANET_COLOR[planet] ?: Gold; val metal = PLANET_METAL[planet] ?: Gold
    val heb = SacredNames.HEBREW[planet] ?: return; val lat = SacredNames.LATIN[planet] ?: ""; val n = SacredNames.NUMBER[planet] ?: 7
    Canvas(modifier.magnify("Star of $planet written in the divine name", "Micrography").size(size).semantics { contentDescription = "$planet: its star of $n drawn in the divine name ${SacredNames.LATIN[planet]} (${SacredNames.ENGLISH[planet]}), Theban ring" }) {
        val R = this.size.minDimension / 2; val c = center
        drawCircle(Brush.radialGradient(listOf(pc.copy(alpha = 0.28f), Lapis.copy(alpha = 0.9f), Obsidian), c, R), R, c)
        drawCircle(metal, R * 0.985f, c, style = Stroke(R * 0.012f)); drawCircle(metal.copy(alpha = 0.6f), R * 0.86f, c, style = Stroke(R * 0.006f))
        microRing(c, R * 0.905f, lat, cal.theban(metal.copy(alpha = 0.95f)), R * 0.07f, "   ")
        // the enclosing polygon: one full name per side
        val rp = R * 0.78f; val verts = (0 until n).map { vtx(c, rp, it, n) }
        for (i in 0 until n) textAlong(verts[i], verts[(i + 1) % n], heb, cal.hebrew(Color(0xFFEAD9A8)), 0.72f, R * 0.12f)
        // the star itself, made only of the name in small letters
        val inner = R * 0.66f; val sv = (0 until n).map { vtx(c, inner, it, n) }
        val ink = cal.hebrew(Color(pc.red * 0.6f + 0.4f, pc.green * 0.6f + 0.4f, pc.blue * 0.6f + 0.4f))
        if (n < 5) {   // the triangle and the square are already the polygon: here the name runs as rays from each corner to the heart
            sv.forEach { v -> microLine(v, Offset(c.x + (v.x - c.x) * 0.27f, c.y + (v.y - c.y) * 0.27f), heb, ink, R * 0.052f) }
            val turn = (0 until n).map { vtx(c, inner * 0.62f, it, n, 90.0 + 180.0 / n) }   // and an inner figure turned half a step, also in the name
            for (i in 0 until n) microLine(turn[i], turn[(i + 1) % n], heb, ink, R * 0.045f)
        } else for (cyc in net.magnum.core.Instrument.starCycles(n, net.magnum.core.Instrument.starStep(n))) for (j in cyc.indices) microLine(sv[cyc[j]], sv[cyc[(j + 1) % cyc.size]], heb, ink, R * 0.052f)
        sv.forEach { drawCircle(metal, R * 0.022f, it) }
        drawCircle(Obsidian, R * 0.17f, c); drawCircle(metal, R * 0.17f, c, style = Stroke(R * 0.012f))
        glyph(GLYPH[planet] ?: "", c, R * 0.22f, Color(0xFFF4E7C0), bold = true)
    }
}

/**
 * Rosarium Planetarum: a sevenfold rosette made of the seven divine names. The heptagon's sides carry the names in Chaldean
 * order (each side the name of the planet at its start), the heptagram {7/3} inside is written in the Theban
 * transliterations, and each vertex holds that planet's seal. Tap a vertex to choose the planet.
 */
@Composable
fun RosariumPlanetarum(size: Dp, selected: String? = null, modifier: Modifier = Modifier, onPlanet: (String) -> Unit = {}) {
    val cal = rememberCalligraphy(); val order = SacredNames.HEBREW.keys.toList()
    val spots = remember { mutableListOf<Pair<Offset, String>>() }
    Canvas(modifier.size(size).pointerInput(Unit) { detectTapGestures { t -> spots.minByOrNull { (o, _) -> hypot(o.x - t.x, o.y - t.y) }?.let { (o, p) -> if (hypot(o.x - t.x, o.y - t.y) < 80f) onPlanet(p) } } }
        .semantics { contentDescription = "Rosarium Planetarum: the seven planetary divine names of Liber 777 as a heptagon and heptagram; tap a planet" }) {
        val R = this.size.minDimension / 2; val c = center; spots.clear()
        drawCircle(Brush.radialGradient(listOf(Lapis, Obsidian), c, R), R, c)
        drawCircle(Gold, R * 0.99f, c, style = Stroke(R * 0.01f))
        microRing(c, R * 0.93f, "ASTRA INCLINANT NON NECESSITANT", cal.theban(Gold.copy(alpha = 0.85f)), R * 0.055f, "   ")
        val hv = order.indices.map { vtx(c, R * 0.8f, it, 7) }
        for (i in 0 until 7) textAlong(hv[i], hv[(i + 1) % 7], SacredNames.HEBREW.getValue(order[i]), cal.hebrew((PLANET_COLOR[order[i]] ?: Gold).let { Color(it.red * 0.5f + 0.5f, it.green * 0.5f + 0.5f, it.blue * 0.5f + 0.5f) }), 0.7f, R * 0.11f, lift = R * 0.012f)
        val sv = order.indices.map { vtx(c, R * 0.62f, it, 7) }
        val cyc = net.magnum.core.Instrument.starCycles(7, 3).first()
        for (j in cyc.indices) { val a = cyc[j]; val b = cyc[(j + 1) % cyc.size]; microLine(sv[a], sv[b], SacredNames.LATIN.getValue(order[a]), cal.theban(Color(0xFFC2CBD7)), R * 0.045f, "  ") }
        drawCircle(Obsidian, R * 0.2f, c); drawCircle(Gold, R * 0.2f, c, style = Stroke(R * 0.01f))
        textAlong(Offset(c.x - R * 0.16f, c.y), Offset(c.x + R * 0.16f, c.y), "יהוה", cal.hebrew(Color(0xFFF4E7C0)), 0.9f, R * 0.12f)
        hv.forEachIndexed { i, o -> val p = order[i]; spots += o to p
            val rr = R * (if (p == selected) 0.095f else 0.075f)
            drawCircle(PLANET_METAL[p] ?: Gold, rr * 1.18f, o); drawCircle((PLANET_COLOR[p] ?: Gold).copy(alpha = 0.9f), rr, o)
            if (p == selected) drawCircle(Color.White.copy(alpha = 0.8f), rr * 1.35f, o, style = Stroke(R * 0.008f))
            glyph(GLYPH[p] ?: "", o, rr * 1.2f, Color.White, bold = true) }
    }
}

/**
 * Intertextura Sacra: an engraved band in which the Hebrew divine name and its Theban transliteration alternate on one
 * baseline, between two fine rules, repeated at an even rhythm across the width.
 */
@Composable
fun InscriptionBand(planet: String, modifier: Modifier = Modifier, height: Dp = 22.dp, gloss: Boolean = true) {
    Column(modifier) {
        InscriptionBandOnly(planet, Modifier, height)
        // what the band says, in English, right under it
        if (gloss) androidx.compose.material3.Text("${SacredNames.LATIN[planet]?.lowercase()?.split(' ')?.joinToString(" ") { it.replaceFirstChar(Char::uppercase) }}, “${SacredNames.ENGLISH[planet]}” · Hebrew and Theban letters, the divine name of $planet",
            color = Soft, fontSize = 10.5.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 2.dp))
    }
}

@Composable
private fun InscriptionBandOnly(planet: String, modifier: Modifier = Modifier, height: Dp = 22.dp) {
    val cal = rememberCalligraphy(); val metal = PLANET_METAL[planet] ?: Gold
    val heb = SacredNames.HEBREW[planet] ?: return; val lat = SacredNames.LATIN[planet] ?: ""
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = "Band: ${SacredNames.LATIN[planet]} in Hebrew and Theban" }) {
        val h = this.size.height; val w = this.size.width
        drawLine(metal.copy(alpha = 0.8f), Offset(0f, 1f), Offset(w, 1f), 1f); drawLine(metal.copy(alpha = 0.8f), Offset(0f, h - 1f), Offset(w, h - 1f), 1f)
        drawIntoCanvas { cv ->
            val ph = cal.hebrew(Color(0xFFEAD9A8)).apply { textSize = h * 0.62f }; val pt = cal.theban(metal).apply { textSize = h * 0.58f }
            val gap = h * 0.9f; val wh = ph.measureText(heb); val wt = pt.measureText(lat); val unit = wh + wt + 2 * gap
            val n = (w / unit).toInt().coerceAtLeast(1); var x = (w - n * unit + gap) / 2f
            val base = h * 0.5f - (ph.fontMetrics.ascent + ph.fontMetrics.descent) / 2f
            repeat(n) {
                cv.nativeCanvas.drawText(heb, x + wh / 2, base, ph); x += wh + gap / 2
                drawCircle(metal, h * 0.06f, Offset(x, h / 2)); x += gap / 2
                cv.nativeCanvas.drawText(lat, x + wt / 2, base, pt); x += wt + gap / 2
                drawCircle(metal, h * 0.06f, Offset(x, h / 2)); x += gap / 2
            }
        }
    }
}

/**
 * Corona Hymnorum: one planet's devotions gathered in a single order instead of scattered excerpts. I. the divine name
 * (Hebrew, Theban, English); II. the Orphic hymn in full (Taylor 1792, public domain) with its fumigation; III. the
 * Heptameron's conjuration of the day (1559 Latin and Turner's English); IV. the planet's psalm in full (Hebrew of the
 * Leningrad Codex and the KJV). Each part names its source; the order follows the Heptameron's own sequence of name,
 * praise and call, and is the app's arrangement, not a rite from any one book.
 */
@Composable
fun CoronaHymnorum(core: net.magnum.core.CoreDb, planet: String, accent: Color) {
    val ctx = LocalContext.current
    val hymn = remember(planet) { runCatching { core.hymns().firstOrNull { it[9].equals(planet, true) } }.getOrNull() }
    val psalmN = remember(planet) { runCatching { core.planetAttrs(planet)["Psalm"]?.let { Psalter.numbersIn(it).firstOrNull() } }.getOrNull() }
    val psalm = remember(psalmN) { psalmN?.let { Psalter.get(ctx, it) } }
    Folio("The devotions of $planet (Corona Hymnorum, the crown of hymns)", accent, key = "corona-$planet", summary = "Name · Orphic hymn · Heptameron conjuration · Psalm ${psalmN ?: ""}, in one order") {
        InscriptionBand(planet, Modifier.padding(vertical = 6.dp))
        androidx.compose.material3.Text("I · The Name (Nomen)", color = accent, fontFamily = TitleFont, fontSize = 13.sp, letterSpacing = 2.sp)
        androidx.compose.material3.Text(SacredNames.HEBREW[planet] ?: "", color = Ink, fontSize = 26.sp, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        androidx.compose.material3.Text(SacredNames.LATIN[planet] ?: "", color = PLANET_METAL[planet] ?: accent, fontSize = 20.sp, fontFamily = ScriptFonts.theban, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        androidx.compose.material3.Text("${SacredNames.LATIN[planet]} · “${SacredNames.ENGLISH[planet]}”", color = Soft, fontSize = 13.sp, modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        EngravedDivider(accent, Modifier.padding(vertical = 8.dp))
        hymn?.let { h ->
            androidx.compose.material3.Text("II · The Hymn (Hymnus) — ${h[5].ifBlank { h[1] }}", color = accent, fontFamily = TitleFont, fontSize = 13.sp, letterSpacing = 2.sp)
            if (h[4].isNotBlank() && !h[4].equals("none stated", true)) androidx.compose.material3.Text("Fumigation: ${h[4]}", color = Soft, fontSize = 12.sp, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic)
            androidx.compose.material3.Text(h[6], color = Ink, fontSize = 15.sp, fontFamily = BookFont, lineHeight = 22.sp, modifier = Modifier.padding(top = 4.dp))
            androidx.compose.material3.Text("Thomas Taylor, The Hymns of Orpheus (1792), hymn ${h[0]}; public domain.", color = Dim, fontSize = 12.sp)
            EngravedDivider(accent, Modifier.padding(vertical = 8.dp))
        }
        androidx.compose.material3.Text("III · The Conjuration (Coniuratio) — the Heptameron's day of $planet", color = accent, fontFamily = TitleFont, fontSize = 13.sp, letterSpacing = 2.sp)
        HeptameronInline(planet)
        psalm?.let { p ->
            EngravedDivider(accent, Modifier.padding(vertical = 8.dp))
            androidx.compose.material3.Text("IV · The Psalm (Psalmus) ${p.n}", color = accent, fontFamily = TitleFont, fontSize = 13.sp, letterSpacing = 2.sp)
            PsalmText(p)
        }
    }
}

/**
 * Calligraphic arch (UI audit option 1): a gateway arch whose two curves are written, not drawn. The outer curve is the day ruler's
 * divine name in Hebrew, the inner one its Latin transliteration in Theban; the planet's glyph is the keystone. Decoration only:
 * the screen's English title sits plainly below it.
 */
@Composable
fun CalligraphicArch(planet: String, modifier: Modifier = Modifier, height: Dp = 64.dp) {
    val cal = rememberCalligraphy()
    val heb = SacredNames.HEBREW[planet] ?: return; val lat = SacredNames.LATIN[planet] ?: ""
    val metal = PLANET_METAL[planet] ?: Gold; val pc = PLANET_COLOR[planet] ?: Gold
    Canvas(modifier.fillMaxWidth().height(height).semantics { contentDescription = "Arch written in the divine name $lat (${SacredNames.ENGLISH[planet]})" }) {
        val w = size.width; val h = size.height; val cx = w / 2
        fun arc(rx: Float, ry: Float, base: Float, steps: Int): List<Offset> = (0..steps).map { k -> val t = Math.PI * k / steps
            Offset(cx - rx * cos(t).toFloat(), base - ry * sin(t).toFloat()) }
        val outer = arc(w * 0.46f, h * 0.86f, h * 0.98f, 14); val inner = arc(w * 0.38f, h * 0.62f, h * 0.98f, 12)
        val hp = cal.hebrew(Color(0xFFEAD9A8).copy(alpha = 0.85f)); val tp = cal.theban(metal.copy(alpha = 0.8f))
        outer.zipWithNext().forEach { (a, b) -> microLine(a, b, heb, hp, h * 0.13f) }
        inner.zipWithNext().forEach { (a, b) -> microLine(a, b, lat, tp, h * 0.10f) }
        drawLine(metal.copy(alpha = 0.5f), Offset(cx - w * 0.47f, h * 0.985f), Offset(cx + w * 0.47f, h * 0.985f), h * 0.02f)
        val ks = Offset(cx, h * 0.98f - h * 0.86f); drawCircle(Obsidian, h * 0.12f, ks); drawCircle(pc, h * 0.12f, ks, style = Stroke(h * 0.02f))
        glyph(GLYPH[planet] ?: "", ks, h * 0.15f, Color(0xFFF4E7C0), bold = true)
    }
}
