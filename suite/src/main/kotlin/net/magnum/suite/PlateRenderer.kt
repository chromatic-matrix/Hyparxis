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

    fun colours(spec: PlateSpec): Colours {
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

    fun draw(c: Canvas, w: Float, h: Float, spec: PlateSpec, rings: List<RingOut?>, kamea: List<List<Int>>?) {
        val col = colours(spec)
        val cx = w / 2; val cy = h / 2; val u = w
        val sw = (w * 0.0018f * spec.stroke).coerceAtLeast(0.6f)
        c.drawColor(col.bg)
        val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = sw; color = col.ink; strokeJoin = Paint.Join.ROUND; strokeCap = Paint.Cap.ROUND }
        val acc = Paint(ink).apply { color = col.accent }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = col.ink }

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

        val ra = armatureRadius(rings, spec.density) * u
        armature(c, cx, cy, ra, spec.armature, ink, acc, fill)

        // the centre
        val rc = ra * (if (spec.centre == "kamea") 0.46f else 0.3f)
        when (spec.centre) {
            "void" -> { c.drawCircle(cx, cy, rc, Paint(fill).apply { color = col.voidFill }); c.drawCircle(cx, cy, rc, Paint(ink).apply { strokeWidth = sw * 1.5f }); c.drawCircle(cx, cy, rc + sw * 3, ink) }
            "medallion" -> medallion(c, cx, cy, rc, col, ink, acc)
            "kamea" -> kamea?.let { square(c, cx, cy, rc, it, col, ink, acc) }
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
    private fun medallion(c: Canvas, cx: Float, cy: Float, rc: Float, col: Colours, ink: Paint, acc: Paint) {
        c.drawCircle(cx, cy, rc, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = col.bg })
        c.drawCircle(cx, cy, rc, Paint(ink).apply { strokeWidth = ink.strokeWidth * 1.5f }); c.drawCircle(cx, cy, rc + ink.strokeWidth * 3, ink)
        val r2 = rc * 0.5; c.save(); c.clipPath(android.graphics.Path().apply { addCircle(cx, cy, rc * 0.999f, android.graphics.Path.Direction.CW) })
        PlateGeometry.polygon(6, cx.toDouble(), cy.toDouble(), r2).forEach { q -> c.drawCircle(q.x.toFloat(), q.y.toFloat(), r2.toFloat(), acc) }
        c.restore()
        c.drawCircle(cx, cy, rc * 0.18f, ink)
        PlateGeometry.polygon(12, cx.toDouble(), cy.toDouble(), rc * 0.92).forEach { q -> c.drawCircle(q.x.toFloat(), q.y.toFloat(), ink.strokeWidth * 1.8f, Paint(acc).apply { style = Paint.Style.FILL }) }
    }

    /** The planet's magic square drawn with its numbers, inside a ring. */
    private fun square(c: Canvas, cx: Float, cy: Float, rc: Float, g: List<List<Int>>, col: Colours, ink: Paint, acc: Paint) {
        c.drawCircle(cx, cy, rc, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = col.bg })
        c.drawCircle(cx, cy, rc, Paint(ink).apply { strokeWidth = ink.strokeWidth * 1.5f }); c.drawCircle(cx, cy, rc + ink.strokeWidth * 3, ink)
        val n = g.size; val side = rc * sqrt(2.0).toFloat() * 0.97f; val cell = side / n; val x0 = cx - side / 2; val y0 = cy - side / 2
        for (i in 0..n) { val p = if (i == 0 || i == n) Paint(acc).apply { strokeWidth = ink.strokeWidth * 1.4f } else ink
            c.drawLine(x0, y0 + i * cell, x0 + side, y0 + i * cell, p); c.drawLine(x0 + i * cell, y0, x0 + i * cell, y0 + side, p) }
        val tp = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = col.ink; textAlign = Paint.Align.CENTER; typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL); textSize = cell * (if (n * n >= 100) 0.36f else 0.46f) }
        for (r in 0 until n) for (k in 0 until n) c.drawText(g[r][k].toString(), x0 + (k + 0.5f) * cell, y0 + (r + 0.5f) * cell + tp.textSize * 0.35f, tp)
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
