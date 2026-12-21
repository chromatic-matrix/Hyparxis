package net.magnum.suite

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.ui.graphics.toArgb
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/** A ring's text as the app holds it: what it says, whether it runs right to left, and its source line. */
data class RingText(val text: String, val rtl: Boolean, val label: String, val source: String)

/** A ring laid out: the words drawn, the letter size as a fraction of the plate width, its band, and a note when it could not be drawn. */
data class RingOut(val text: String, val sizeFrac: Float, val ok: Boolean, val rtl: Boolean, val band: Int, val note: String)

/** A micrography fill ready to draw: the fill (lines, words placed, size) and the words of the text in order. */
data class MicroOut(val fill: PlateMicrography.Fill, val words: List<String>)

/** What else the plate carries: micrography, a seal traced on the square (cells in order), and the moment line for the lower margin. */
data class PlateExtras(val micro: MicroOut? = null, val trace: List<Pair<Int, Int>> = emptyList(), val caption: String = "")

/**
 * Draws a plate with android.graphics, so the preview (through drawIntoCanvas) and the saved image are the same drawing.
 * Sizes are fractions of the plate width W; the disc is centred in the plate.
 */
object PlateRenderer {
    const val R_DISC = 0.37f
    const val BAND = 0.052f
    const val BEAD = 0.017f
    private const val GAP = 0.04

    data class Colours(val bg: Int, val ink: Int, val accent: Int, val voidFill: Int)

    /** Letter size of the moment line in the lower margin, as a fraction of the plate width. */
    const val CAPTION = 0.0115f
    /** Width of the micrography band round the figure, at most. */
    const val MICRO_BAND = 0.07f

    fun colours(spec: PlateSpec): Colours {
        if (spec.lineOnly) return Colours(0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0xFFFFFFFF.toInt())
        val planet = (net.magnum.ui.PLANET_COLOR[spec.planet] ?: net.magnum.ui.PLANET_COLOR.getValue("Sun")).toArgb()
        return when (spec.colour) {
            "lapis" -> Colours(0xFF20306B.toInt(), 0xFFE0C068.toInt(), planet, 0xFF06070C.toInt())
            "parchment" -> Colours(0xFFEFE4C8.toInt(), 0xFF2B1D10.toInt(), mix(planet, 0xFF2B1D10.toInt(), 0.45f), 0xFF0B0806.toInt())
            else -> Colours(0xFF050407.toInt(), 0xFFD4AF37.toInt(), planet, 0xFF000000.toInt())
        }
    }

    private fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(x: Int, s: Int) = (x shr s) and 0xFF
        fun m(s: Int) = (ch(a, s) * (1 - t) + ch(b, s) * t).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (m(16) shl 16) or (m(8) shl 8) or m(0)
    }

    fun textPaint(rtl: Boolean): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL); letterSpacing = if (rtl) 0.02f else 0.14f; textSize = 100f
    }

    /** Lays out the three rings at plate width 1: active rings take bands from the outside in; "cont" takes the words the ring above could not hold. */
    fun layout(spec: PlateSpec, texts: List<RingText?>): List<RingOut?> {
        val out = MutableList<RingOut?>(3) { null }
        var band = 0
        var carry: List<String> = emptyList(); var carryRtl = false
        for (i in 0 until 3) {
            val kind = spec.rings[i].kind
            if (kind == "none") { carry = emptyList(); continue }
            val b = band++
            val words: List<String>; val rtl: Boolean
            if (kind == "cont") {
                if (carry.isEmpty()) { out[i] = RingOut("", 0f, false, false, b, "Nothing to continue: the ring above holds its whole verse, or is not a verse."); continue }
                words = carry; rtl = carryRtl
            } else {
                val t = texts[i]
                if (t == null || t.text.isBlank()) { out[i] = RingOut("", 0f, false, false, b, "That verse is not in the app's psalter."); continue }
                words = t.text.split(Regex("\\s+")).filter { it.isNotEmpty() }; rtl = t.rtl
            }
            carry = emptyList()
            val p = textPaint(rtl)
            val baseR = (R_DISC - (b + 1) * BAND + BAND * 0.16f).toDouble()
            val circ = 2 * PI * baseR
            val maxSize = BAND * 0.74; val minSize = maxSize * (if (spec.small) 0.34 else 0.55)
            val full = words.joinToString(" ")
            val w1 = p.measureText(full) / 100.0
            val fit = PlateGeometry.ringFit(w1, circ, maxSize, minSize, GAP)
            val next = spec.rings.getOrNull(i + 1)?.kind
            when {
                fit != null -> out[i] = RingOut(full, fit.toFloat(), true, rtl, b, "")
                next == "cont" -> {
                    val widths = words.map { p.measureText("$it ") / 100.0 }
                    val n = PlateGeometry.wordsThatFit(widths, circ * (1 - GAP) / minSize * 0.98)
                    val part = words.take(n).joinToString(" ")
                    val s = PlateGeometry.ringFit(p.measureText(part) / 100.0, circ, maxSize, 0.0, GAP) ?: minSize
                    out[i] = RingOut(part, s.toFloat(), true, rtl, b, "")
                    carry = words.drop(n); carryRtl = rtl
                }
                else -> out[i] = RingOut("", 0f, false, rtl, b, "Too long for this ring at a readable size. Allow smaller letters, or set the next ring to \"Continue the ring above\".")
            }
        }
        if (carry.isNotEmpty()) out.indices.lastOrNull { out[it] != null }?.let { j -> out[j] = out[j]!!.copy(note = "The rest of the verse did not fit: add another ring set to Continue.") }
        return out
    }

    /** The radius (fraction of W) left for the armature once the rings and density bands are drawn. */
    fun armatureRadius(rings: List<RingOut?>, density: Int): Float {
        val bands = rings.filterNotNull().maxOfOrNull { it.band + 1 } ?: 0
        return R_DISC - bands * BAND - density * BEAD - 0.012f
    }

    /** The micrography band round the figure (outer, inner radius), when the plate has one; it takes its width from the armature. */
    fun microBand(spec: PlateSpec, rings: List<RingOut?>): Pair<Float, Float>? {
        if (spec.micro != "annulus") return null
        val outer = armatureRadius(rings, spec.density); val w = minOf(MICRO_BAND, outer * 0.35f)
        return outer to outer - w
    }

    /** The armature radius once a micrography band (if any) is taken out. */
    fun armatureRadius(spec: PlateSpec, rings: List<RingOut?>): Float = microBand(spec, rings)?.let { it.second - 0.008f } ?: armatureRadius(rings, spec.density)

    /** Radius of the centre (fraction of W): the square needs more room than the void or the medallion, and so does a micrography centre. */
    fun centreRadius(spec: PlateSpec, rings: List<RingOut?>): Float = armatureRadius(spec, rings) * (if (spec.centre == "kamea" || spec.micro == "centre") 0.46f else 0.3f)

    /** Letter size of the numbers in the square (fraction of W). */
    fun kameaNumeralSize(spec: PlateSpec, rings: List<RingOut?>, n: Int): Float {
        val cell = centreRadius(spec, rings) * sqrt(2.0).toFloat() * 0.97f / n.coerceAtLeast(1)
        return cell * (if (n * n >= 100) 0.36f else 0.46f)
    }

    /** Lower-margin baseline, from the bottom edge, as a fraction of W. */
    private const val CAPTION_UP = 0.057f

    // ---------------- micrography ----------------

    fun microPaint(): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL); letterSpacing = 0.02f; textSize = 100f }

    /** Width of each word and of a space at letter size 1 (fractions of the plate width per unit size), with a hair of slack. */
    fun microWidths(words: List<String>): Pair<List<Double>, Double> {
        val p = microPaint()
        return words.map { p.measureText(it) / 100.0 * 1.02 } to p.measureText(" ") / 100.0 * 1.2
    }

    /**
     * The region the micrography fills, in plate widths about the plate's centre, kept clear of the frame's knots, the serpent,
     * the portrait roundels and the moment line; or null with the reason it cannot be used.
     */
    fun microRegion(spec: PlateSpec, rings: List<RingOut?>, hOverW: Double, caption: Boolean): Pair<PlateMicrography.Region?, String> {
        val ra = armatureRadius(spec, rings).toDouble(); val rc = centreRadius(spec, rings).toDouble()
        return when (spec.micro) {
            "centre" -> if (spec.centre == "kamea") null to "The centre holds the planetary square, so it cannot also hold micrography. Choose another region or another centre."
                else PlateMicrography.Disc(rc - 0.006) to "Inside the centre disc (it replaces the void or medallion)."
            "annulus" -> microBand(spec, rings)?.let { (o, i) -> PlateMicrography.Annulus(i.toDouble() + 0.004, o.toDouble() - 0.004) to "In a band between the rings and the figure." }
                ?: (null to "")
            "figure" -> {
                val hole = rc + 0.008
                val id = spec.armature
                when {
                    id.startsWith("div") -> PlateMicrography.Shape(PlateGeometry.polygon(id.removePrefix("div").toInt(), 0.0, 0.0, ra), hole) to "Inside the polygon (its own lines cross the text)."
                    id.startsWith("star") -> { val (n, k) = id.removePrefix("star").split("_").map { it.toInt() }
                        PlateMicrography.Shape(PlateMicrography.starOutline(n, k, ra), hole) to "Inside the star's outline (its inner lines cross the text)." }
                    else -> PlateMicrography.Shape(PlateGeometry.polygon(96, 0.0, 0.0, ra), hole) to "This armature has no single outline, so its enclosing circle is used (its lines cross the text)."
                }
            }
            "border" -> {
                val m = 0.03 + 0.011 + 0.006; val bw = 0.045
                val ow = 0.5 - m; val oh = hOverW / 2 - m
                val avoid = mutableListOf<(Double, Double) -> Double>()
                if (spec.frame == "knot") { val k = 0.028 * 1.9 + 0.006; val ex = 0.5 - 0.03 - 0.0055; val ey = hOverW / 2 - 0.03 - 0.0055
                    listOf(-1.0, 1.0).forEach { sx -> listOf(-1.0, 1.0).forEach { sy -> avoid += PlateMicrography.avoidCircle(sx * ex, sy * ey, k) } } }
                if (spec.frame == "serpent") avoid += PlateMicrography.avoidRing((R_DISC + 0.045).toDouble(), 0.026 * 0.7 + 0.01)
                if (caption) { val by = hOverW / 2 - CAPTION_UP; avoid += PlateMicrography.avoidRect(-0.36, by - CAPTION * 1.1, 0.36, by + CAPTION * 0.5) }
                PlateMicrography.Clipped(PlateMicrography.Frame(ow, oh, ow - bw, oh - bw), avoid) to "In a band inside the frame" + (if (avoid.isEmpty()) "." else ", kept clear of the frame's ornaments" + (if (caption) " and the moment line." else "."))
            }
            else -> null to ""
        }
    }

    /** Lays the words in the chosen region at the largest size the guard allows (never under its floor). Null with a reason when it cannot. */
    fun microLayout(spec: PlateSpec, rings: List<RingOut?>, words: List<String>, hOverW: Double, caption: Boolean): Pair<MicroOut?, String> {
        if (spec.micro == "none" || words.isEmpty()) return null to ""
        val (region, where) = microRegion(spec, rings, hOverW, caption)
        if (region == null) return null to where
        if (!PlateMicrography.supports(region, spec.microAlgo)) return null to "A spiral or spokes cannot run in a rectangular band: choose rings or lines for the border."
        val g = PlateMicrography.Guard
        val floor = g.sizeFor(if (spec.strict) g.PASS_MM else g.FLOOR_MM, spec.printWidthMm)
        val top = maxOf(floor, g.INSCRIBED * g.REFLOW_CAP)
        val (w, sp) = microWidths(words)
        val fill = PlateMicrography.fit(region, spec.microAlgo, w, sp, floor, top)
        return MicroOut(fill, words) to where
    }

    private fun microText(c: Canvas, cx: Float, cy: Float, u: Float, m: MicroOut, colour: Int) {
        val size = (m.fill.size * u).toFloat()
        val p = microPaint().apply { color = colour; textSize = size }
        val v = size * PlateMicrography.Guard.CAP_LATIN.toFloat() / 2
        m.fill.placed.groupBy { it.track }.forEach { (t, ps) ->
            val tr = m.fill.tracks[t]
            val path = android.graphics.Path()
            tr.pts.forEachIndexed { i, q -> val x = cx + (q.x * u).toFloat(); val y = cy + (q.y * u).toFloat(); if (i == 0) path.moveTo(x, y) else path.lineTo(x, y) }
            ps.forEach { pl -> c.drawTextOnPath(m.words[pl.word], path, (pl.at * u).toFloat(), v, p) }
        }
    }

    fun draw(c: Canvas, w: Float, h: Float, spec: PlateSpec, rings: List<RingOut?>, kamea: List<List<Int>>?, extras: PlateExtras = PlateExtras()) {
        val col = colours(spec)
        val cx = w / 2; val cy = h / 2; val u = w
        val sw = (w * 0.0018f * spec.stroke).coerceAtLeast(0.6f)
        c.drawColor(col.bg)
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = sw; color = col.ink; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND }
        val acc = Paint(ink).apply { color = col.accent }
        // the colouring page has no fills: every "fill" becomes a line
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = if (spec.lineOnly) Paint.Style.STROKE else Paint.Style.FILL; strokeWidth = sw * 0.8f; color = col.ink }

        frame(c, w, h, spec, ink, acc, fill, col, sw)
        if (spec.portrait) { roundel(c, cx, h * 0.085f + w * 0.05f, w * 0.06f, spec, ink, acc); roundel(c, cx, h - h * 0.085f - w * 0.05f, w * 0.06f, spec, ink, acc) }

        // the disc: outer rule, ring bands, bead and rule bands
        val rd = R_DISC * u
        c.drawCircle(cx, cy, rd, Paint(ink).apply { strokeWidth = sw * 1.6f }); c.drawCircle(cx, cy, rd + sw * 3f, ink)
        val bands = rings.filterNotNull().maxOfOrNull { it.band + 1 } ?: 0
        for (b in 1..bands) c.drawCircle(cx, cy, rd - b * BAND * u, ink)
        rings.filterNotNull().filter { it.ok && it.text.isNotEmpty() }.forEach { r -> ringText(c, cx, cy, ((R_DISC - (r.band + 1) * BAND + BAND * 0.16f) * u), r, u, col.ink, fill) }
        var rr = rd - bands * BAND * u
        for (k in 0 until spec.density) {
            val r0 = rr - BEAD * u
            if (k % 2 == 0) { val mid = (rr + r0) / 2; val n = (2 * PI * mid / (BEAD * u * 0.9f)).toInt().coerceAtLeast(12)
                val dot = Paint(fill).apply { color = if (k % 4 == 0) col.ink else col.accent }
                for (i in 0 until n) { val t = 2 * PI * i / n; c.drawCircle(cx + (mid * cos(t)).toFloat(), cy + (mid * sin(t)).toFloat(), BEAD * u * 0.2f, dot) } }
            else { c.drawCircle(cx, cy, (rr + r0) / 2 - sw, ink); c.drawCircle(cx, cy, (rr + r0) / 2 + sw, ink) }
            c.drawCircle(cx, cy, r0, ink); rr = r0
        }

        // micrography band round the figure: its two rules
        microBand(spec, rings)?.let { (o, i) -> c.drawCircle(cx, cy, o * u, ink); c.drawCircle(cx, cy, i * u, ink) }
        val micro = extras.micro?.takeIf { spec.micro != "none" }
        if (micro != null && spec.micro != "centre") microText(c, cx, cy, u, micro, col.ink)

        val ra = armatureRadius(spec, rings) * u
        armature(c, cx, cy, ra, spec.armature, ink, acc, fill)

        // the centre
        val rc = centreRadius(spec, rings) * u
        if (spec.micro == "centre" && spec.centre != "kamea") {
            c.drawCircle(cx, cy, rc, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = col.bg })
            c.drawCircle(cx, cy, rc, Paint(ink).apply { strokeWidth = sw * 1.5f }); c.drawCircle(cx, cy, rc + sw * 3, ink)
            if (micro != null) microText(c, cx, cy, u, micro, col.ink)
        } else when (spec.centre) {
            "void" -> { c.drawCircle(cx, cy, rc, Paint(fill).apply { color = col.voidFill }); c.drawCircle(cx, cy, rc, Paint(ink).apply { strokeWidth = sw * 1.5f }); c.drawCircle(cx, cy, rc + sw * 3, ink) }
            "medallion" -> medallion(c, cx, cy, rc, col, ink, acc, spec.lineOnly)
            "kamea" -> kamea?.let { square(c, cx, cy, rc, it, col, ink, acc, extras.trace) }
        }

        // the moment, in small capitals in the lower margin
        if (extras.caption.isNotBlank()) {
            val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col.ink; textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL); letterSpacing = 0.12f; textSize = CAPTION * u }
            c.drawText(extras.caption.uppercase(java.util.Locale.ROOT), cx, h - CAPTION_UP * u, tp)
        }
    }

    private fun frame(c: Canvas, w: Float, h: Float, spec: PlateSpec, ink: Paint, acc: Paint, fill: Paint, col: Colours, sw: Float) {
        val m = w * 0.03f; val g = w * 0.011f
        c.drawRect(m, m, w - m, h - m, Paint(ink).apply { strokeWidth = sw * 1.8f }); c.drawRect(m + g, m + g, w - m - g, h - m - g, ink)
        when (spec.frame) {
            "knot" -> {
                // quatrefoil knots at the corners: four circles round each corner point, a diamond through their centres, interlaced with a ring
                val k = w * 0.028f
                listOf(m + g / 2 to m + g / 2, w - m - g / 2 to m + g / 2, m + g / 2 to h - m - g / 2, w - m - g / 2 to h - m - g / 2).forEach { (x, y) ->
                    c.drawCircle(x, y, k * 1.9f, Paint(fill).apply { color = col.bg })
                    for (i in 0 until 4) { val t = PI / 2 * i; c.drawCircle(x + (k * cos(t)).toFloat(), y + (k * sin(t)).toFloat(), k * 0.9f, acc) }
                    c.drawCircle(x, y, k * 1.9f, ink); c.drawCircle(x, y, k * 0.35f, ink)
                    val d = android.graphics.Path().apply { moveTo(x, y - k * 1.9f); lineTo(x + k * 1.9f, y); lineTo(x, y + k * 1.9f); lineTo(x - k * 1.9f, y); close() }
                    c.drawPath(d, ink)
                }
            }
            "serpent" -> serpent(c, w / 2, h / 2, (R_DISC + 0.045f) * w, w * 0.026f, ink, acc, fill, col)
        }
    }

    /** A serpent swallowing its tail: a band whose width tapers to the tail, scales as chevrons, the head over the tail at the top. No lettering. */
    private fun serpent(c: Canvas, cx: Float, cy: Float, r: Float, wid: Float, ink: Paint, acc: Paint, fill: Paint, col: Colours) {
        val start = -90.0 + 14.0; val sweep = 338.0; val seg = 120
        val body = Paint(fill).apply { color = col.accent }
        for (i in 0 until seg) {
            val f = i / seg.toDouble(); val t0 = Math.toRadians(start + sweep * f); val t1 = Math.toRadians(start + sweep * (i + 1) / seg)
            val half = wid / 2 * (1.0 - 0.75 * f).toFloat()
            val p = android.graphics.Path().apply {
                moveTo(cx + ((r + half) * cos(t0)).toFloat(), cy + ((r + half) * sin(t0)).toFloat()); lineTo(cx + ((r + half) * cos(t1)).toFloat(), cy + ((r + half) * sin(t1)).toFloat())
                lineTo(cx + ((r - half) * cos(t1)).toFloat(), cy + ((r - half) * sin(t1)).toFloat()); lineTo(cx + ((r - half) * cos(t0)).toFloat(), cy + ((r - half) * sin(t0)).toFloat()); close() }
            c.drawPath(p, body)
            if (i % 2 == 0) { val tm = (t0 + t1) / 2; val back = Math.toRadians(-1.2)
                val chev = android.graphics.Path().apply { moveTo(cx + ((r + half * 0.8f) * cos(tm + back)).toFloat(), cy + ((r + half * 0.8f) * sin(tm + back)).toFloat())
                    lineTo(cx + (r * cos(tm)).toFloat(), cy + (r * sin(tm)).toFloat()); lineTo(cx + ((r - half * 0.8f) * cos(tm + back)).toFloat(), cy + ((r - half * 0.8f) * sin(tm + back)).toFloat()) }
                c.drawPath(chev, Paint(ink).apply { color = col.bg; strokeWidth = ink.strokeWidth * 0.8f }) }
        }
        // the head: an oval at the start, pointing back over the tail, with an eye
        val th = Math.toRadians(start - 4.0); val hx = cx + (r * cos(th)).toFloat(); val hy = cy + (r * sin(th)).toFloat()
        c.save(); c.rotate((start - 4.0 + 90.0).toFloat(), hx, hy)
        c.drawOval(RectF(hx - wid * 1.25f, hy - wid * 0.7f, hx + wid * 1.25f, hy + wid * 0.7f), body)
        c.drawOval(RectF(hx - wid * 1.25f, hy - wid * 0.7f, hx + wid * 1.25f, hy + wid * 0.7f), ink)
        c.drawCircle(hx - wid * 0.55f, hy - wid * 0.22f, wid * 0.13f, Paint(fill).apply { color = col.bg })
        c.restore()
    }

    /** The small roundels of the portrait plate: the circle divided by the planet's number, with its star where one exists. */
    private fun roundel(c: Canvas, x: Float, y: Float, r: Float, spec: PlateSpec, ink: Paint, acc: Paint) {
        val n = PlateGeometry.PLANET_ORDER[spec.planet] ?: 6
        c.drawCircle(x, y, r, ink); c.drawCircle(x, y, r * 0.9f, ink)
        val pts = PlateGeometry.polygon(n, x.toDouble(), y.toDouble(), r * 0.86)
        poly(c, pts, listOf(pts.indices.toList()), acc)
        if (PlateGeometry.starValid(n, 2)) poly(c, pts, PlateGeometry.starLoops(n, 2), ink)
    }

    private fun poly(c: Canvas, pts: List<PlateGeometry.P>, loops: List<List<Int>>, p: Paint) {
        loops.forEach { l -> val path = android.graphics.Path(); l.forEachIndexed { i, k -> val q = pts[k]; if (i == 0) path.moveTo(q.x.toFloat(), q.y.toFloat()) else path.lineTo(q.x.toFloat(), q.y.toFloat()) }; path.close(); c.drawPath(path, p) }
    }

    private fun armature(c: Canvas, cx: Float, cy: Float, ra: Float, id: String, ink: Paint, acc: Paint, fill: Paint) {
        val x = cx.toDouble(); val y = cy.toDouble(); val r = ra.toDouble()
        val dot = Paint(fill)
        when {
            id.startsWith("div") -> { val n = id.removePrefix("div").toInt(); val pts = PlateGeometry.polygon(n, x, y, r)
                c.drawCircle(cx, cy, ra, ink); poly(c, pts, listOf(pts.indices.toList()), acc)
                pts.forEach { q -> c.drawLine(cx, cy, q.x.toFloat(), q.y.toFloat(), ink); c.drawCircle(q.x.toFloat(), q.y.toFloat(), ink.strokeWidth * 2.2f, dot) } }
            id.startsWith("star") -> { val (n, k) = id.removePrefix("star").split("_").map { it.toInt() }; val pts = PlateGeometry.polygon(n, x, y, r)
                c.drawCircle(cx, cy, ra, ink); poly(c, pts, PlateGeometry.starLoops(n, k), acc)
                pts.forEach { q -> c.drawCircle(q.x.toFloat(), q.y.toFloat(), ink.strokeWidth * 2.2f, dot) } }
            id == "vesica" -> { val rv = r / 1.5; val cs = PlateGeometry.vesicaCentres(x, y, rv)
                c.drawCircle(cx, cy, ra, ink); cs.forEach { q -> c.drawCircle(q.x.toFloat(), q.y.toFloat(), rv.toFloat(), acc) }
                val hgt = (rv * sqrt(3.0) / 2).toFloat()
                c.drawLine(cx, cy - hgt, cx, cy + hgt, ink); c.drawLine(cs[0].x.toFloat(), cy, cs[1].x.toFloat(), cy, ink)
                val d = android.graphics.Path().apply { moveTo(cx, cy - hgt); lineTo(cs[1].x.toFloat(), cy); lineTo(cx, cy + hgt); lineTo(cs[0].x.toFloat(), cy); close() }; c.drawPath(d, ink) }
            id == "seed" -> { val rs = r / 2; c.drawCircle(cx, cy, ra, ink); PlateGeometry.seedCentres(x, y, rs).forEach { q -> c.drawCircle(q.x.toFloat(), q.y.toFloat(), rs.toFloat(), acc) } }
            id == "flower" -> { val rf = r / 3; c.drawCircle(cx, cy, ra, ink); c.drawCircle(cx, cy, ra - ink.strokeWidth * 3, ink)
                PlateGeometry.flowerCentres(x, y, rf).forEach { q -> c.drawCircle(q.x.toFloat(), q.y.toFloat(), rf.toFloat(), acc) } }
            id == "metatron" -> { val rm = r / 5; val cs = PlateGeometry.metatronCentres(x, y, rm); c.drawCircle(cx, cy, ra, ink)
                PlateGeometry.allPairs(cs.size).forEach { (i, j) -> c.drawLine(cs[i].x.toFloat(), cs[i].y.toFloat(), cs[j].x.toFloat(), cs[j].y.toFloat(), ink) }
                cs.forEach { q -> c.drawCircle(q.x.toFloat(), q.y.toFloat(), rm.toFloat(), acc) } }
            id == "pentagrams" -> { c.drawCircle(cx, cy, ra, ink)
                PlateGeometry.pentagramSeries(r, 4).forEachIndexed { i, (rp, st) -> val pts = PlateGeometry.polygon(5, x, y, rp, st)
                    poly(c, pts, PlateGeometry.starLoops(5, 2), if (i % 2 == 0) acc else ink); if (i > 0) c.drawCircle(cx, cy, rp.toFloat(), Paint(ink).apply { alpha = 110 }) } }
            id == "squared" -> { val rc = r / (sqrt(PI) / sqrt(2.0)); val side = PlateGeometry.squareOfEqualArea(rc).toFloat()
                c.drawCircle(cx, cy, ra, ink); c.drawCircle(cx, cy, rc.toFloat(), acc); c.drawRect(cx - side / 2, cy - side / 2, cx + side / 2, cy + side / 2, ink)
                c.drawLine(cx - side / 2, cy - side / 2, cx + side / 2, cy + side / 2, Paint(ink).apply { alpha = 110 }); c.drawLine(cx + side / 2, cy - side / 2, cx - side / 2, cy + side / 2, Paint(ink).apply { alpha = 110 }) }
        }
    }

    /** A rosette drawn only with compass work: six circles of half the radius through the centre, rings, and twelve points. */
    private fun medallion(c: Canvas, cx: Float, cy: Float, rc: Float, col: Colours, ink: Paint, acc: Paint, lineOnly: Boolean = false) {
        c.drawCircle(cx, cy, rc, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = col.bg })
        c.drawCircle(cx, cy, rc, Paint(ink).apply { strokeWidth = ink.strokeWidth * 1.5f }); c.drawCircle(cx, cy, rc + ink.strokeWidth * 3, ink)
        val r2 = rc * 0.5; c.save(); c.clipPath(android.graphics.Path().apply { addCircle(cx, cy, rc * 0.999f, android.graphics.Path.Direction.CW) })
        PlateGeometry.polygon(6, cx.toDouble(), cy.toDouble(), r2).forEach { q -> c.drawCircle(q.x.toFloat(), q.y.toFloat(), r2.toFloat(), acc) }
        c.restore()
        c.drawCircle(cx, cy, rc * 0.18f, ink)
        PlateGeometry.polygon(12, cx.toDouble(), cy.toDouble(), rc * 0.92).forEach { q -> c.drawCircle(q.x.toFloat(), q.y.toFloat(), ink.strokeWidth * 1.8f, Paint(acc).apply { style = if (lineOnly) Paint.Style.STROKE else Paint.Style.FILL }) }
    }

    /** The planet's magic square drawn with its numbers, inside a ring. */
    private fun square(c: Canvas, cx: Float, cy: Float, rc: Float, g: List<List<Int>>, col: Colours, ink: Paint, acc: Paint, trace: List<Pair<Int, Int>> = emptyList()) {
        c.drawCircle(cx, cy, rc, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = col.bg })
        c.drawCircle(cx, cy, rc, Paint(ink).apply { strokeWidth = ink.strokeWidth * 1.5f }); c.drawCircle(cx, cy, rc + ink.strokeWidth * 3, ink)
        val n = g.size; val side = rc * sqrt(2.0).toFloat() * 0.97f; val cell = side / n; val x0 = cx - side / 2; val y0 = cy - side / 2
        for (i in 0..n) { val p = if (i == 0 || i == n) Paint(acc).apply { strokeWidth = ink.strokeWidth * 1.4f } else ink
            c.drawLine(x0, y0 + i * cell, x0 + side, y0 + i * cell, p); c.drawLine(x0 + i * cell, y0, x0 + i * cell, y0 + side, p) }
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col.ink; textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL); textSize = cell * (if (n * n >= 100) 0.36f else 0.46f) }
        for (r in 0 until n) for (k in 0 until n) c.drawText(g[r][k].toString(), x0 + (k + 0.5f) * cell, y0 + (r + 0.5f) * cell + tp.textSize * 0.35f, tp)
        // a traced name: a line through the cells in order, a small circle where it begins, a bar across where it ends
        val cells = trace.filter { it.first in 0 until n && it.second in 0 until n }
        if (cells.isNotEmpty()) {
            fun px(p: Pair<Int, Int>) = x0 + (p.second + 0.5f) * cell
            fun py(p: Pair<Int, Int>) = y0 + (p.first + 0.5f) * cell
            val halo = Paint(ink).apply { color = col.bg; strokeWidth = ink.strokeWidth * 4.5f }
            val line = Paint(ink).apply { color = col.accent; strokeWidth = ink.strokeWidth * 2.2f }
            listOf(halo, line).forEach { p -> cells.zipWithNext().forEach { (a, b) -> c.drawLine(px(a), py(a), px(b), py(b), p) } }
            c.drawCircle(px(cells.first()), py(cells.first()), cell * 0.17f, halo); c.drawCircle(px(cells.first()), py(cells.first()), cell * 0.17f, line)
            val a = if (cells.size >= 2) cells[cells.size - 2] else null; val b = cells.last()
            val dx = if (a != null) px(b) - px(a) else 1f; val dy = if (a != null) py(b) - py(a) else 0f
            val l = sqrt(dx * dx + dy * dy).coerceAtLeast(1e-3f); val nx = -dy / l * cell * 0.22f; val ny = dx / l * cell * 0.22f
            c.drawLine(px(b) - nx, py(b) - ny, px(b) + nx, py(b) + ny, halo); c.drawLine(px(b) - nx, py(b) - ny, px(b) + nx, py(b) + ny, line)
        }
    }

    /** One ring of text along a clockwise circle, centred at the top, letters standing outward; a small bead marks where it begins and ends. */
    private fun ringText(c: Canvas, cx: Float, cy: Float, rb: Float, r: RingOut, u: Float, colour: Int, fill: Paint) {
        val p = textPaint(r.rtl).apply { color = colour; textSize = r.sizeFrac * u }
        val tw = p.measureText(r.text); val deg = (tw / (2 * PI * rb) * 360).toFloat()
        val path = android.graphics.Path().apply { addArc(RectF(cx - rb, cy - rb, cx + rb, cy + rb), -90f - deg / 2, 359.9f) }
        c.drawTextOnPath(r.text, path, 0f, 0f, p)
        val seam = Math.toRadians(90.0); val rs = rb + p.textSize * 0.35f
        c.drawCircle(cx + (rs * cos(seam)).toFloat(), cy + (rs * sin(seam)).toFloat(), p.textSize * 0.12f, fill)
    }
}
