package net.magnum.suite

import net.magnum.suite.PlateGeometry.P
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Micrography for the plate composer: a real running text laid along lines inside a region, as whole words, in reading order.
 * Pure geometry (no Android types) so the tests can check it. Coordinates: origin at the plate's centre, unit = plate width,
 * y grows downward. A "size" is the letter (em) size as a fraction of the plate width.
 *
 * Algorithms are the ARS SACRA research atlas 02 §10.2 ones that it specifies fully for a Latin (tier 0) text:
 * concentric rings (band inscription, 10), Archimedean spiral (11), scanlines clipped to the shape (silhouette line-fill, 2,
 * ragged edge, no glyph stretching) and radial spokes (radial installation, 8, words reading outward). Every algorithm only
 * ever moves whole words, never splits one, never stretches a glyph, and never goes below the size floor it is given.
 */
object PlateMicrography {

    /** Line spacing as a multiple of the letter size. */
    const val LEADING = 1.3
    /** A line is kept only where every point has this much clearance (times the letter size) from the region's edge. */
    const val CLEAR = 0.55

    /** A region: [clearance] is the signed distance to its edge (positive inside); [outer] bounds it from the centre; [inner] is the radius below which nothing is laid. */
    interface Region { fun clearance(x: Double, y: Double): Double; val outer: Double; val inner: Double; val halfW: Double; val halfH: Double }

    data class Disc(val r: Double) : Region {
        override fun clearance(x: Double, y: Double) = r - hypot(x, y)
        override val outer get() = r; override val inner get() = 0.0; override val halfW get() = r; override val halfH get() = r
    }

    data class Annulus(val r0: Double, val r1: Double) : Region {
        override fun clearance(x: Double, y: Double): Double { val h = hypot(x, y); return min(h - r0, r1 - h) }
        override val outer get() = r1; override val inner get() = r0; override val halfW get() = r1; override val halfH get() = r1
    }

    /** The inside of a closed outline about the centre (a polygon or star), less a central disc of radius [hole]. */
    data class Shape(val outline: List<P>, val hole: Double) : Region {
        override fun clearance(x: Double, y: Double): Double {
            var d = Double.MAX_VALUE
            for (i in outline.indices) { val a = outline[i]; val b = outline[(i + 1) % outline.size]; d = min(d, segDist(x, y, a, b)) }
            val inside = pointInPolygon(x, y, outline)
            return min(if (inside) d else -d, hypot(x, y) - hole)
        }
        override val outer get() = outline.maxOf { hypot(it.x, it.y) }
        override val inner get() = hole
        override val halfW get() = outline.maxOf { abs(it.x) }; override val halfH get() = outline.maxOf { abs(it.y) }
        /** Distance from the centre to the nearest edge (the inradius of the outline). */
        val inradius: Double get() = outline.indices.minOf { i -> segDist(0.0, 0.0, outline[i], outline[(i + 1) % outline.size]) }
    }

    /** A rectangular band: inside the rectangle of half-size (ow, oh), outside the one of half-size (iw, ih). */
    data class Frame(val ow: Double, val oh: Double, val iw: Double, val ih: Double) : Region {
        override fun clearance(x: Double, y: Double): Double {
            val ax = abs(x); val ay = abs(y)
            val dOuter = min(ow - ax, oh - ay)
            val dInner = if (ax <= iw && ay <= ih) -min(iw - ax, ih - ay) else hypot(max(ax - iw, 0.0), max(ay - ih, 0.0))
            return min(dOuter, dInner)
        }
        override val outer get() = hypot(ow, oh); override val inner get() = 0.0; override val halfW get() = ow; override val halfH get() = oh
    }

    /** A region with parts kept clear of text: each function gives the signed distance outside a thing to avoid (positive = clear). */
    class Clipped(val base: Region, val avoid: List<(Double, Double) -> Double>) : Region by base {
        override fun clearance(x: Double, y: Double): Double { var c = base.clearance(x, y); for (f in avoid) c = min(c, f(x, y)); return c }
    }

    fun avoidCircle(cx: Double, cy: Double, r: Double): (Double, Double) -> Double = { x, y -> hypot(x - cx, y - cy) - r }
    fun avoidRing(r: Double, halfWidth: Double): (Double, Double) -> Double = { x, y -> abs(hypot(x, y) - r) - halfWidth }
    fun avoidRect(x0: Double, y0: Double, x1: Double, y1: Double): (Double, Double) -> Double = { x, y ->
        val dx = max(max(x0 - x, x - x1), 0.0); val dy = max(max(y0 - y, y - y1), 0.0)
        if (dx == 0.0 && dy == 0.0) -min(min(x - x0, x1 - x), min(y - y0, y1 - y)) else hypot(dx, dy) }

    fun segDist(x: Double, y: Double, a: P, b: P): Double {
        val vx = b.x - a.x; val vy = b.y - a.y; val l2 = vx * vx + vy * vy
        val t = if (l2 == 0.0) 0.0 else (((x - a.x) * vx + (y - a.y) * vy) / l2).coerceIn(0.0, 1.0)
        return hypot(x - (a.x + t * vx), y - (a.y + t * vy))
    }

    fun pointInPolygon(x: Double, y: Double, poly: List<P>): Boolean {
        var inside = false; var j = poly.size - 1
        for (i in poly.indices) {
            val a = poly[i]; val b = poly[j]
            if ((a.y > y) != (b.y > y) && x < (b.x - a.x) * (y - a.y) / (b.y - a.y) + a.x) inside = !inside
            j = i
        }
        return inside
    }

    /**
     * The outline of the star {n/k} (2n corners: its n points and the n corners between them), circumradius [r], first point up.
     * The inner corners lie at r cos(pi k / n) / cos(pi (k - 1) / n) (the pentagram's is r / phi^2).
     */
    fun starOutline(n: Int, k: Int, r: Double): List<P> {
        require(PlateGeometry.starValid(n, k)) { "{$n/$k} is not a star polygon" }
        val ri = r * cos(PI * k / n) / cos(PI * (k - 1) / n)
        return List(2 * n) { i -> val t = Math.toRadians(-90.0) + PI * i / n; val rr = if (i % 2 == 0) r else ri; P(rr * cos(t), rr * sin(t)) }
    }

    // ---------------- tracks ----------------

    /** One line of text: a polyline, in reading direction, with a label for the transcript. */
    class Track(val pts: List<P>, val label: String) {
        val cum: DoubleArray = DoubleArray(pts.size).also { c -> for (i in 1 until pts.size) c[i] = c[i - 1] + hypot(pts[i].x - pts[i - 1].x, pts[i].y - pts[i - 1].y) }
        val length: Double get() = if (cum.isEmpty()) 0.0 else cum.last()
    }

    /** Keeps the parts of a finely sampled line where every point has [need] clearance; parts shorter than [minLen] are dropped. */
    fun clip(raw: List<P>, region: Region, need: Double, minLen: Double, label: (Int) -> String, startIndex: Int = 0): List<Track> {
        val out = mutableListOf<Track>(); var run = mutableListOf<P>()
        fun flush() { if (run.size >= 2) { val t = Track(run, label(startIndex + out.size)); if (t.length >= minLen) out += t }; run = mutableListOf() }
        for (p in raw) if (region.clearance(p.x, p.y) >= need) run += p else flush()
        flush()
        return out
    }

    private fun circle(r: Double, step: Double): List<P> {
        val n = max(24, ceil(2 * PI * r / step).toInt())
        return List(n + 1) { i -> val t = -PI / 2 + 2 * PI * i / n; P(r * cos(t), r * sin(t)) }
    }

    private fun densify(corners: List<P>, step: Double): List<P> {
        val out = mutableListOf<P>()
        for (i in 0 until corners.size - 1) {
            val a = corners[i]; val b = corners[i + 1]; val n = max(1, ceil(hypot(b.x - a.x, b.y - a.y) / step).toInt())
            for (j in 0 until n) out += P(a.x + (b.x - a.x) * j / n, a.y + (b.y - a.y) * j / n)
        }
        out += corners.last(); return out
    }

    /** True when the algorithm can be used in the region (spirals and spokes have no meaning in a rectangular border band). */
    fun supports(region: Region, algo: String): Boolean = !(region is Frame || (region is Clipped && region.base is Frame)) || algo == "rings" || algo == "scan"

    private fun baseOf(r: Region): Region = if (r is Clipped) baseOf(r.base) else r

    /**
     * The lines of text for [algo] at letter size [size]. Reading order: rings outermost first, clockwise from the top;
     * the spiral from outside inward, clockwise; lines top to bottom, left to right; spokes clockwise from the top, each read outward.
     * In a border band the rings are nested rectangles, each side its own line, so a word never bends round a corner.
     */
    fun tracks(region: Region, algo: String, size: Double): List<Track> {
        val pitch = size * LEADING; val step = size * 0.25; val need = size * CLEAR; val minLen = size * 1.2
        val base = baseOf(region)
        val out = mutableListOf<Track>()
        when (algo) {
            "rings" -> when (base) {
                is Frame -> {
                    var i = 0
                    while (true) {
                        val hw = base.ow - pitch * (i + 0.5); val hh = base.oh - pitch * (i + 0.5)
                        if (hw < base.iw + pitch * 0.5 - 1e-12 || hh < base.ih + pitch * 0.5 - 1e-12) break
                        val sides = listOf(
                            listOf(P(-hw, -hh), P(hw, -hh)) to "top", listOf(P(hw, -hh), P(hw, hh)) to "right",
                            listOf(P(hw, hh), P(-hw, hh)) to "bottom", listOf(P(-hw, hh), P(-hw, -hh)) to "left")
                        sides.forEach { (c, side) -> out += clip(densify(c, step), region, need, minLen, { k -> "Band line ${i + 1}, $side" + (if (k > 0) " (part ${k + 1})" else "") }) }
                        i++
                    }
                }
                is Shape -> {
                    val inr = base.inradius; var i = 0
                    while (true) {
                        val f = (inr - pitch * (i + 0.5)) / inr
                        if (f <= 0 || f * inr < base.hole + pitch * 0.5) break
                        val loop = (base.outline + base.outline.first()).map { P(it.x * f, it.y * f) }
                        val n = i + 1
                        out += clip(densify(loop, step), region, need, minLen, { k -> "Ring $n" + (if (k > 0) ", part ${k + 1}" else "") })
                        i++
                    }
                }
                else -> {
                    var i = 0
                    while (true) {
                        val r = base.outer - pitch * (i + 0.5)
                        if (r < max(base.inner + pitch * 0.5, pitch)) break
                        val n = i + 1
                        out += clip(circle(r, step), region, need, minLen, { k -> "Ring $n" + (if (k > 0) ", part ${k + 1}" else "") })
                        i++
                    }
                }
            }
            "spiral" -> if (supports(region, algo)) {
                val r0 = base.outer - pitch * 0.5; val stop = max(base.inner + pitch * 0.5, pitch)
                val raw = mutableListOf<P>(); var phi = 0.0
                while (true) {
                    val r = r0 - pitch * phi / (2 * PI); if (r < stop) break
                    val t = -PI / 2 + phi; raw += P(r * cos(t), r * sin(t)); phi += step / r
                }
                out += clip(raw, region, need, minLen, { k -> if (k == 0) "Spiral" else "Spiral, part ${k + 1}" })
            }
            "scan" -> {
                var y = -base.halfH + pitch * 0.5; var line = 0
                while (y <= base.halfH - pitch * 0.5 + 1e-12) {
                    line++
                    val n = max(2, ceil(2 * base.halfW / step).toInt())
                    val raw = List(n + 1) { i -> P(-base.halfW + 2 * base.halfW * i / n, y) }
                    val ln = line
                    out += clip(raw, region, need, minLen, { k -> "Line $ln" + (if (k > 0) ", part ${k + 1}" else "") })
                    y += pitch
                }
            }
            "spokes" -> if (supports(region, algo)) {
                val start = max(base.inner + need, max(base.outer * 0.2, pitch * 3))
                val count = max(3, floor(2 * PI * start / pitch).toInt())
                for (i in 0 until count) {
                    val t = -PI / 2 + 2 * PI * i / count; val n = max(2, ceil((base.outer - start) / step).toInt())
                    val raw = List(n + 1) { j -> val r = start + (base.outer - start) * j / n; P(r * cos(t), r * sin(t)) }
                    val sp = i + 1
                    out += clip(raw, region, need, minLen, { k -> "Spoke $sp" + (if (k > 0) ", part ${k + 1}" else "") })
                }
            }
        }
        return out
    }

    // ---------------- placing words ----------------

    /** A word laid on a track: its index in the text, the track, where it starts along the track and its width (both in plate widths). */
    data class Placed(val word: Int, val track: Int, val at: Double, val width: Double)

    /**
     * Lays whole words in order: each word goes on the current line if it fits in what is left, otherwise on the next line.
     * A word is never split or skipped, so the placement simply stops when the lines run out. [widths] and [space] are at size 1.
     */
    fun place(widths: List<Double>, space: Double, tracks: List<Track>, size: Double): List<Placed> {
        val out = mutableListOf<Placed>(); var t = 0; var at = 0.0; var w = 0
        while (w < widths.size && t < tracks.size) {
            val ww = widths[w] * size
            if (at + ww <= tracks[t].length + 1e-12) { out += Placed(w, t, at, ww); at += ww + space * size; w++ }
            else { t++; at = 0.0 }
        }
        return out
    }

    /** The result of a fill: the size used, the lines, the words placed, and whether the whole text went in. */
    data class Fill(val size: Double, val tracks: List<Track>, val placed: List<Placed>, val total: Int) {
        val whole: Boolean get() = placed.size == total
    }

    /**
     * The largest letter size between [minSize] and [maxSize] at which the whole text fits (by bisection; every answer returned
     * was laid out and checked). When even [minSize] is too large, the text is laid at [minSize] as far as it goes and the
     * fill says it is not whole: the size never drops under the floor to force a fit.
     */
    fun fit(region: Region, algo: String, widths: List<Double>, space: Double, minSize: Double, maxSize: Double): Fill {
        fun at(s: Double): Fill { val tr = tracks(region, algo, s); return Fill(s, tr, place(widths, space, tr, s), widths.size) }
        val hi0 = max(minSize, maxSize)
        val top = at(hi0); if (top.whole) return top
        val bottom = at(minSize); if (!bottom.whole || hi0 <= minSize) return bottom
        var lo = minSize; var hi = hi0; var best = bottom
        repeat(16) {
            val mid = (lo + hi) / 2; val f = at(mid)
            if (f.whole) { lo = mid; best = f } else hi = mid
        }
        return best
    }

    // ---------------- text and transcript ----------------

    /** The words of a text given verse by verse, each with its verse number (1-based). */
    fun words(verses: List<String>): List<Pair<String, Int>> = verses.flatMapIndexed { i, v -> v.split(Regex("\\s+")).filter { it.isNotEmpty() }.map { it to i + 1 } }

    /** One transcript line per track that holds words: its label, the word numbers and the text exactly as drawn. */
    data class Line(val label: String, val first: Int, val last: Int, val text: String)

    fun transcript(fill: Fill, words: List<String>): List<Line> =
        fill.placed.groupBy { it.track }.toSortedMap().map { (t, ps) ->
            Line(fill.tracks[t].label, ps.first().word + 1, ps.last().word + 1, ps.joinToString(" ") { words[it.word] }) }

    /** Point and direction (radians) at distance [s] along a track. */
    fun pointAt(t: Track, s: Double): Pair<P, Double> {
        val pts = t.pts; if (pts.size < 2) return (pts.firstOrNull() ?: P(0.0, 0.0)) to 0.0
        var i = 1; while (i < pts.size - 1 && t.cum[i] < s) i++
        val a = pts[i - 1]; val b = pts[i]; val seg = t.cum[i] - t.cum[i - 1]
        val f = if (seg <= 0) 0.0 else ((s - t.cum[i - 1]) / seg).coerceIn(0.0, 1.0)
        return P(a.x + (b.x - a.x) * f, a.y + (b.y - a.y) * f) to Math.atan2(b.y - a.y, b.x - a.x)
    }

    // ---------------- legibility guard ----------------

    /**
     * The ARS SACRA lab's legibility guard (ideas forensics S14 and AR-19): cap height at the stated print width of 1.6 mm or more
     * passes, 1.0 to 1.6 mm warns, under 1.0 mm blocks export. Cap height is taken as 0.70 of the letter size for Latin capitals
     * (0.66 for Hebrew), ratios the lab discloses as approximations that need a physical print test.
     */
    object Guard {
        const val PASS_MM = 1.6
        const val FLOOR_MM = 1.0
        const val CAP_LATIN = 0.70
        const val CAP_HEBREW = 0.66
        /** The lab's "Inscribed" micrography size (24.5 px on a 2400 px plate) and its reflow cap of 1.7 times. */
        const val INSCRIBED = 24.5 / 2400.0
        const val REFLOW_CAP = 1.7
        const val RULE = "The ARS SACRA lab's legibility guard: capital height at the stated print width of 1.6 mm or more passes, 1.0 to 1.6 mm warns, " +
            "under 1.0 mm blocks export (its rules S14 and AR-19). Capital height is taken as 0.70 of the letter size, an approximation the lab says needs a test print."
        enum class Level { PASS, WARN, BLOCK }
        fun capMm(size: Double, printWidthMm: Double, capRatio: Double = CAP_LATIN) = size * printWidthMm * capRatio
        fun level(capMm: Double): Level = when { capMm + 1e-9 >= PASS_MM -> Level.PASS; capMm + 1e-9 >= FLOOR_MM -> Level.WARN; else -> Level.BLOCK }
        /** The letter size (fraction of plate width) whose capitals are [mm] tall at [printWidthMm]. */
        fun sizeFor(mm: Double, printWidthMm: Double, capRatio: Double = CAP_LATIN) = mm / (printWidthMm * capRatio)
        /** Capital height in pixels on an image [px] wide. */
        fun capPx(size: Double, px: Int, capRatio: Double = CAP_LATIN) = size * px * capRatio
        fun words(l: Level) = when (l) { Level.PASS -> "passes"; Level.WARN -> "warning: under 1.6 mm"; Level.BLOCK -> "blocked: under 1.0 mm" }
    }

    /** Why the app does not lay Hebrew micrography. */
    const val HEBREW_WITHHELD = "Hebrew micrography is withheld. Laying Hebrew word by word along curves and clipped lines needs a check that the words run " +
        "right to left in the right order, and a reader's proof of the vowel points at the final size (the lab's rules for Hebrew, research atlas 02, sections 8 and 10.3). " +
        "The app cannot make that proof, so only the King James English is offered here."
}
