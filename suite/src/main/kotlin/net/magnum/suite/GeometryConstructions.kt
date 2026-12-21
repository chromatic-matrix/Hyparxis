package net.magnum.suite

import net.magnum.suite.GeoPrim.Arc
import net.magnum.suite.GeoPrim.Circ
import net.magnum.suite.GeoPrim.Dot
import net.magnum.suite.GeoPrim.Poly
import net.magnum.suite.GeoPrim.Seg
import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.ln
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/*
 * Geometry lab: the ARS SACRA constructions (data/geometry_constructions.json, 59 records) as pure Kotlin.
 * Each construction is a list of steps; each step points at one of the data's own step texts (ref) and adds
 * primitives, so the screen can play a figure one step at a time. Maths axes: x right, y up; angles in degrees, CCW.
 * Which records are drawn follows the forensic rating in proj/ARS_SACRA_DATA_FORENSICS_2026-12-21.md section 3
 * (31 rated "yes"); the other 28 are listed with the reason. Pure Kotlin: no Android here, so the maths is unit-tested.
 */

data class GeoPt(val x: Double, val y: Double) {
    operator fun plus(o: GeoPt) = GeoPt(x + o.x, y + o.y)
    operator fun minus(o: GeoPt) = GeoPt(x - o.x, y - o.y)
    operator fun times(k: Double) = GeoPt(x * k, y * k)
    operator fun unaryMinus() = GeoPt(-x, -y)
    fun len(): Double = hypot(x, y)
    fun dist(o: GeoPt): Double = hypot(x - o.x, y - o.y)
    fun unit(): GeoPt { val l = len(); return if (l == 0.0) this else GeoPt(x / l, y / l) }
    fun rot(deg: Double): GeoPt { val a = Math.toRadians(deg); val c = cos(a); val s = sin(a); return GeoPt(x * c - y * s, x * s + y * c) }
    fun angle(): Double = Math.toDegrees(atan2(y, x))
    companion object {
        val O = GeoPt(0.0, 0.0)
        fun polar(r: Double, deg: Double, c: GeoPt = O) = GeoPt(c.x + r * cos(Math.toRadians(deg)), c.y + r * sin(Math.toRadians(deg)))
    }
}

/** Drawing primitives. tone: 0 ink, 1 accent (the step's result), 2 faint construction line, 3+ further colours. width: 0 = hairline, else user units. */
sealed class GeoPrim {
    data class Dot(val p: GeoPt, val label: String = "", val tone: Int = 0) : GeoPrim()
    data class Seg(val a: GeoPt, val b: GeoPt, val tone: Int = 0, val width: Double = 0.0, val dashed: Boolean = false) : GeoPrim()
    data class Circ(val c: GeoPt, val r: Double, val tone: Int = 0, val dashed: Boolean = false) : GeoPrim()
    data class Arc(val c: GeoPt, val r: Double, val startDeg: Double, val sweepDeg: Double, val tone: Int = 0) : GeoPrim() {
        fun start(): GeoPt = GeoPt.polar(r, startDeg, c)
        fun end(): GeoPt = GeoPt.polar(r, startDeg + sweepDeg, c)
    }
    data class Poly(val pts: List<GeoPt>, val closed: Boolean = true, val tone: Int = 0, val width: Double = 0.0, val fill: Boolean = false, val dashed: Boolean = false) : GeoPrim()

    fun rotated(deg: Double): GeoPrim = when (this) {
        is Dot -> copy(p = p.rot(deg))
        is Seg -> copy(a = a.rot(deg), b = b.rot(deg))
        is Circ -> copy(c = c.rot(deg))
        is Arc -> copy(c = c.rot(deg), startDeg = startDeg + deg)
        is Poly -> copy(pts = pts.map { it.rot(deg) })
    }
    fun shifted(d: GeoPt): GeoPrim = when (this) {
        is Dot -> copy(p = p + d)
        is Seg -> copy(a = a + d, b = b + d)
        is Circ -> copy(c = c + d)
        is Arc -> copy(c = c + d)
        is Poly -> copy(pts = pts.map { it + d })
    }
    /** Points that bound the primitive (arcs and circles sampled), for fitting the view. */
    fun extent(): List<GeoPt> = when (this) {
        is Dot -> listOf(p)
        is Seg -> listOf(a, b)
        is Circ -> listOf(GeoPt(c.x - r, c.y - r), GeoPt(c.x + r, c.y + r))
        is Arc -> GeometryConstructions.arcPoints(this, 24)
        is Poly -> pts
    }
}

/** One played step: ref = index of the data's step text it carries out; note = what the app measured or chose (never a claim). */
data class GeoStep(val ref: Int, val prims: List<GeoPrim>, val note: String = "")

/** A built figure. approx: set when the figure is an approximation (with its error); warnings: the data's failure cases met, or parts not drawn. */
data class GeoBuild(val steps: List<GeoStep>, val warnings: List<String> = emptyList(), val approx: String? = null) {
    fun rotated(deg: Double): GeoBuild = if (deg == 0.0) this else copy(steps = steps.map { s -> s.copy(prims = s.prims.map { it.rotated(deg) }) })
    fun allPrims(): List<GeoPrim> = steps.flatMap { it.prims }
}

/** A parameter as the data defines it (type, default, min, max, enum options, unit, description). */
data class GeoParam(val key: String, val kind: String, val def: String, val min: Double = 0.0, val max: Double = 0.0,
                    val options: List<String> = emptyList(), val unit: String = "", val desc: String = "")

/** One record of geometry_constructions.json, plus the forensic rating (yes / partly / no) and what is missing. */
data class GeoConstruction(val id: String, val name: String, val family: String, val status: String, val tag: String, val symmetry: String,
                           val params: List<GeoParam>, val steps: List<String>, val notes: String, val rating: String, val missing: String)

/** Parameter values as text (from sliders, chips or fields), read back with the data's defaults and clamped to its min..max. */
class GeoArgs(private val c: GeoConstruction, private val v: Map<String, String> = emptyMap()) {
    private fun p(k: String) = c.params.firstOrNull { it.key == k }
    private fun raw(k: String): String = v[k] ?: p(k)?.def ?: ""
    fun d(k: String): Double {
        val q = p(k); val x = raw(k).toDoubleOrNull() ?: q?.def?.toDoubleOrNull() ?: 0.0
        return if (q != null && q.max > q.min) x.coerceIn(q.min, q.max) else x
    }
    fun i(k: String): Int = Math.round(d(k)).toInt()
    fun s(k: String): String { val q = p(k); val x = raw(k); return if (q != null && q.options.isNotEmpty() && x !in q.options) q.def else x }
    fun b(k: String): Boolean = raw(k) == "true"
}

object GeometryConstructions {
    val PHI = (1 + sqrt(5.0)) / 2
    val SQ3 = sqrt(3.0)
    private const val EPS = 1e-9

    fun f(x: Double, places: Int = 4): String = "%.${places}f".format(Locale.ROOT, x).let { if (it.contains('.')) it.trimEnd('0').trimEnd('.') else it }.let { if (it == "-0") "0" else it }

    fun byId(id: String): GeoConstruction? = all.firstOrNull { it.id == id }
    fun isDrawn(id: String): Boolean = builders.containsKey(id)
    fun build(c: GeoConstruction, values: Map<String, String> = emptyMap()): GeoBuild? = builders[c.id]?.invoke(GeoArgs(c, values))
    fun build(id: String, values: Map<String, String> = emptyMap()): GeoBuild? = byId(id)?.let { build(it, values) }

    // ------------------------------------------------------------------ shared geometry

    fun arcPoints(a: Arc, minSegs: Int = 2): List<GeoPt> {
        val n = max(minSegs, (abs(a.sweepDeg) / 3.0).toInt() + 1)
        return (0..n).map { GeoPt.polar(a.r, a.startDeg + a.sweepDeg * it / n, a.c) }
    }
    fun cross(a: GeoPt, b: GeoPt) = a.x * b.y - a.y * b.x
    fun dot(a: GeoPt, b: GeoPt) = a.x * b.x + a.y * b.y
    /** p + t r meets q + u s: returns (t, u), or null when parallel. */
    fun lineHit(p: GeoPt, r: GeoPt, q: GeoPt, s: GeoPt): Pair<Double, Double>? {
        val rxs = cross(r, s); if (abs(rxs) < 1e-12) return null
        val qp = q - p; return cross(qp, s) / rxs to cross(qp, r) / rxs
    }
    fun signedArea(poly: List<GeoPt>): Double = poly.indices.sumOf { cross(poly[it], poly[(it + 1) % poly.size]) } / 2
    fun inside(poly: List<GeoPt>, p: GeoPt): Boolean {
        var c = false; var j = poly.size - 1
        for (i in poly.indices) { val a = poly[i]; val b = poly[j]
            if ((a.y > p.y) != (b.y > p.y) && p.x < (b.x - a.x) * (p.y - a.y) / (b.y - a.y) + a.x) c = !c; j = i }
        return c
    }
    fun regular(n: Int, r: Double, startDeg: Double, c: GeoPt = GeoPt.O): List<GeoPt> = (0 until n).map { GeoPt.polar(r, startDeg + 360.0 * it / n, c) }
    fun gcd(a: Int, b: Int): Int = if (b == 0) abs(a) else gcd(b, a % b)

    /** The two arcs bounding the lens where circles (p, rp) and (q, rq) overlap; empty when they do not cross. */
    fun lensArcs(p: GeoPt, rp: Double, q: GeoPt, rq: Double, tone: Int = 1): List<Arc> {
        val d = p.dist(q); if (d < EPS || d >= rp + rq || d <= abs(rp - rq)) return emptyList()
        val a = (rp * rp - rq * rq + d * d) / (2 * d)
        val ap = Math.toDegrees(acos((a / rp).coerceIn(-1.0, 1.0))); val aq = Math.toDegrees(acos(((d - a) / rq).coerceIn(-1.0, 1.0)))
        val t = (q - p).angle()
        return listOf(Arc(p, rp, t - ap, 2 * ap, tone), Arc(q, rq, t + 180 - aq, 2 * aq, tone))
    }
    /** The circular arc from a to b whose midpoint stands h off the chord (left of a->b when left). */
    fun arcThrough(a: GeoPt, b: GeoPt, h: Double, left: Boolean, tone: Int = 1): Arc {
        val half = a.dist(b) / 2; val u = (b - a).unit(); val nrm = GeoPt(-u.y, u.x) * (if (left) 1.0 else -1.0)
        val m = (a + b) * 0.5; val rad = (h * h + half * half) / (2 * h); val c = m - nrm * (rad - h)
        val apex = m + nrm * h
        val sa = (a - c).angle(); val sb = (b - c).angle(); val sp = (apex - c).angle()
        val ccw = ((sb - sa) % 360 + 360) % 360; val toApex = ((sp - sa) % 360 + 360) % 360
        return Arc(c, rad, sa, if (toApex <= ccw) ccw else -(360 - ccw), tone)
    }
    fun bbox(ps: List<GeoPrim>): DoubleArray {
        val pts = ps.flatMap { it.extent() }; if (pts.isEmpty()) return doubleArrayOf(0.0, 0.0, 1.0, 1.0)
        return doubleArrayOf(pts.minOf { it.x }, pts.minOf { it.y }, pts.maxOf { it.x }, pts.maxOf { it.y })
    }
    private fun shift(ps: List<GeoPrim>, d: GeoPt) = ps.map { it.shifted(d) }

    // ------------------------------------------------------------------ Hankin "polygons in contact"

    data class Hankin(val rays: List<Seg>, val straps: List<Seg>, val misses: Int, val stars: List<GeoPt>)

    /** Distance along a ray from p (inside poly) to the boundary, ignoring the edge it starts on. */
    private fun exitT(poly: List<GeoPt>, p: GeoPt, dir: GeoPt): Double {
        var best = Double.MAX_VALUE
        for (i in poly.indices) { val a = poly[i]; val b = poly[(i + 1) % poly.size]
            val h = lineHit(p, dir, a, b - a) ?: continue
            if (h.first > 1e-7 && h.second >= -1e-9 && h.second <= 1 + 1e-9) best = min(best, h.first) }
        return if (best == Double.MAX_VALUE) 0.0 else best
    }

    /** From each edge midpoint two rays at contactDeg to the edge; each meets its partner from the next edge across the shared vertex, trimmed there. */
    fun hankin(polyIn: List<GeoPt>, contactDeg: Double): Hankin {
        val poly = if (signedArea(polyIn) < 0) polyIn.reversed() else polyIn
        val n = poly.size
        val mids = (0 until n).map { (poly[it] + poly[(it + 1) % n]) * 0.5 }
        val e = (0 until n).map { (poly[(it + 1) % n] - poly[it]).unit() }
        val fwd = e.map { it.rot(contactDeg) }; val back = e.map { (-it).rot(-contactDeg) }
        val rays = ArrayList<Seg>(); val straps = ArrayList<Seg>(); val stars = ArrayList<GeoPt>(); var miss = 0
        for (i in 0 until n) {
            rays += Seg(mids[i], mids[i] + fwd[i] * exitT(poly, mids[i], fwd[i]), 2, dashed = true)
            rays += Seg(mids[i], mids[i] + back[i] * exitT(poly, mids[i], back[i]), 2, dashed = true)
            val j = (i + 1) % n
            val h = lineHit(mids[i], fwd[i], mids[j], back[j])
            val tA = exitT(poly, mids[i], fwd[i]); val tB = exitT(poly, mids[j], back[j])
            val tol = 1e-6 * (1 + tA + tB)
            if (h != null && h.first > 1e-9 && h.second > 1e-9 && h.first <= tA + tol && h.second <= tB + tol) {
                val p = mids[i] + fwd[i] * h.first; stars += p; straps += Seg(mids[i], p, 1); straps += Seg(mids[j], p, 1)
            } else if (h == null && abs(cross(mids[j] - mids[i], fwd[i])) < 1e-9 * (1 + mids[i].dist(mids[j])) && dot(fwd[i], mids[j] - mids[i]) > 0) {
                straps += Seg(mids[i], mids[j], 1)      // the two rays lie on one line through both midpoints (e.g. 54 deg at a 72 deg corner)
            } else { miss++; straps += Seg(mids[i], mids[i] + fwd[i] * tA, 1); straps += Seg(mids[j], mids[j] + back[j] * tB, 1) }
        }
        return Hankin(rays, straps, miss, stars)
    }

    /** A tile from its interior angles in order, every edge = a (first edge along +x from start). */
    fun polyFromAngles(angles: List<Double>, a: Double, start: GeoPt = GeoPt.O): List<GeoPt> {
        val out = ArrayList<GeoPt>(); var p = start; var heading = 0.0
        for (i in angles.indices) { out += p; p += GeoPt.polar(a, heading); heading += 180 - angles[(i + 1) % angles.size] }
        return out
    }
    /** Where the last edge of polyFromAngles would end: equals the start when the tile closes. */
    fun closureGap(angles: List<Double>, a: Double): Double {
        var p = GeoPt.O; var heading = 0.0
        for (i in angles.indices) { p += GeoPt.polar(a, heading); heading += 180 - angles[(i + 1) % angles.size] }
        return p.len()
    }

    val GIRIH: List<Pair<String, List<Double>>> = listOf(
        "Decagon (tabl)" to List(10) { 144.0 },
        "Pentagon (pange)" to List(5) { 108.0 },
        "Elongated hexagon (shesh band)" to listOf(72.0, 144.0, 144.0, 72.0, 144.0, 144.0),
        "Bowtie (sormeh dan)" to listOf(72.0, 72.0, 216.0, 72.0, 72.0, 216.0),
        "Rhombus (torange)" to listOf(72.0, 108.0, 72.0, 108.0))

    /** The five girih tiles laid side by side (not a tiling: each tile stands alone), edge a. */
    fun girihRow(a: Double): List<List<GeoPt>> {
        val out = ArrayList<List<GeoPt>>(); var x = 0.0
        for ((_, ang) in GIRIH) { val t = polyFromAngles(ang, a)
            val minX = t.minOf { it.x }; val minY = t.minOf { it.y }; val maxX = t.maxOf { it.x }
            out += t.map { GeoPt(it.x - minX + x, it.y - minY) }; x += maxX - minX + a * 0.6 }
        return out
    }

    /** A patch of a base tiling for the strapwork: lists of polygons (edge a). */
    fun tilingPatch(kind: String, a: Double): List<List<GeoPt>> {
        val out = ArrayList<List<GeoPt>>()
        when (kind) {
            "6.6.6" -> for (i in -2..2) for (j in -2..2) if (abs(i + j) <= 2) {
                val c = GeoPt(i * SQ3 * a + j * SQ3 * a / 2, j * 1.5 * a); out += regular(6, a, 30.0, c) }
            "4.8.8" -> { val l = a * (1 + sqrt(2.0)); val r8 = a / (2 * sin(PI / 8))
                for (i in -1..1) for (j in -1..1) out += regular(8, r8, 22.5, GeoPt(i * l, j * l))
                for (i in -1..0) for (j in -1..0) out += regular(4, a / sqrt(2.0), 0.0, GeoPt((i + 0.5) * l, (j + 0.5) * l)) }
            "3.12.12", "4.6.12" -> {
                val r12in = a * (2 + SQ3) / 2; val r12 = a / (2 * sin(PI / 12))
                val l = if (kind == "3.12.12") 2 * r12in else 2 * r12in + a
                val e1 = GeoPt(l, 0.0); val e2 = GeoPt(l / 2, l * SQ3 / 2)
                val keys = ArrayList<Pair<Int, Int>>()
                for (i in -1..1) for (j in -1..1) if (abs(i + j) <= 1) keys += i to j
                fun at(k: Pair<Int, Int>) = e1 * k.first.toDouble() + e2 * k.second.toDouble()
                keys.forEach { out += regular(12, r12, 15.0, at(it)) }
                val set = keys.toSet()
                for (k in keys) {
                    val up = listOf(k, k.first + 1 to k.second, k.first to k.second + 1)
                    val down = listOf(k.first + 1 to k.second, k.first to k.second + 1, k.first + 1 to k.second + 1)
                    for ((tri, isUp) in listOf(up to true, down to false)) if (tri.all { it in set }) {
                        val c = (at(tri[0]) + at(tri[1]) + at(tri[2])) * (1.0 / 3)
                        out += if (kind == "3.12.12") regular(3, a / SQ3, if (isUp) 30.0 else 90.0, c) else regular(6, a, 0.0, c) }
                    if (kind == "4.6.12") for (nb in listOf(k.first + 1 to k.second, k.first to k.second + 1, k.first - 1 to k.second + 1)) if (nb in set) {
                        val c = (at(k) + at(nb)) * 0.5; val th = (at(nb) - at(k)).angle(); out += regular(4, a / sqrt(2.0), th + 45, c) }
                }
            }
            else -> out += girihRow(a)
        }
        return out
    }

    // ------------------------------------------------------------------ knotwork (plait on a dot grid)

    /** Crossing / bounce nodes are cell-edge midpoints in doubled coordinates: (odd, even) on horizontal edges, (even, odd) on vertical edges. */
    data class Knot(val cols: Int, val rows: Int, val wallsH: Set<Pair<Int, Int>>, val wallsV: Set<Pair<Int, Int>>, val loops: List<List<IntArray>>) {
        val w = 2 * cols; val h = 2 * rows
        fun isWall(x: Int, y: Int): Boolean = if (x % 2 != 0) (y == 0 || y == h || (x to y) in wallsH) else (x == 0 || x == w || (x to y) in wallsV)
        /** At a crossing, the cord running along (1,1)/(-1,-1) is over at horizontal-edge nodes, the other cord at vertical-edge nodes. */
        fun over(x: Int, dx: Int, dy: Int): Boolean = ((dx * dy > 0) == (x % 2 != 0))
        /** Over/under sequence along each loop, counting crossings only (bounces at walls skipped). */
        fun crossings(loop: List<IntArray>): List<Boolean> = loop.mapNotNull { s -> val nx = s[0] + s[2]; val ny = s[1] + s[3]; if (isWall(nx, ny)) null else over(nx, s[2], s[3]) }
        fun alternationFaults(): Int = loops.sumOf { l -> val c = crossings(l); c.indices.count { c[it] == c[(it + 1) % c.size] } }
    }

    fun knot(cols: Int, rows: Int, wallsH: Set<Pair<Int, Int>> = emptySet(), wallsV: Set<Pair<Int, Int>> = emptySet()): Knot {
        val w = 2 * cols; val h = 2 * rows
        val k0 = Knot(cols, rows, wallsH, wallsV, emptyList())
        fun node(x: Int, y: Int) = x in 0..w && y in 0..h && (x + y) % 2 != 0
        val used = HashSet<String>(); val loops = ArrayList<List<IntArray>>()
        for (x0 in 0..w) for (y0 in 0..h) if (node(x0, y0)) for ((dx0, dy0) in listOf(1 to 1, 1 to -1, -1 to 1, -1 to -1)) {
            if (!node(x0 + dx0, y0 + dy0)) continue
            if ("$x0,$y0,${x0 + dx0},${y0 + dy0}" in used) continue
            var x = x0; var y = y0; var dx = dx0; var dy = dy0; val path = ArrayList<IntArray>(); var guard = 0
            while (guard++ < 100000) {
                val key = "$x,$y,${x + dx},${y + dy}"; if (key in used) break
                used += key; used += "${x + dx},${y + dy},$x,$y"; path += intArrayOf(x, y, dx, dy)
                x += dx; y += dy
                if (k0.isWall(x, y)) { if (x % 2 != 0) dy = -dy else dx = -dx }
            }
            if (path.isNotEmpty()) loops += path
        }
        return Knot(cols, rows, wallsH, wallsV, loops)
    }

    private fun knotPt(x: Int, y: Int) = GeoPt(x / 2.0, y / 2.0)

    /** The cords as bands with the under cord cut back at each crossing (gap 0.75 band width). */
    private fun knotBands(k: Knot, band: Double): List<GeoPrim> {
        val out = ArrayList<GeoPrim>(); val gap = band * 0.75
        k.loops.forEachIndexed { li, loop -> for (s in loop) {
            val a = knotPt(s[0], s[1]); val b = knotPt(s[0] + s[2], s[1] + s[3]); val u = (b - a).unit()
            val cutA = !k.isWall(s[0], s[1]) && !k.over(s[0], s[2], s[3])
            val cutB = !k.isWall(s[0] + s[2], s[1] + s[3]) && !k.over(s[0] + s[2], s[2], s[3])
            out += Seg(if (cutA) a + u * gap else a, if (cutB) b - u * gap else b, 3 + li % 5, band)
        } }
        return out
    }

    // ------------------------------------------------------------------ polyhedra

    data class Solid(val v: List<DoubleArray>, val edges: List<Pair<Int, Int>>, val normals: List<DoubleArray>)

    private fun d3(x: Double, y: Double, z: Double) = doubleArrayOf(x, y, z)
    private fun cyc(x: Double, y: Double, z: Double) = listOf(d3(x, y, z), d3(z, x, y), d3(y, z, x))
    private fun signs(vararg base: DoubleArray): List<DoubleArray> = base.flatMap { b ->
        val out = ArrayList<DoubleArray>()
        for (sx in listOf(1.0, -1.0)) for (sy in listOf(1.0, -1.0)) for (sz in listOf(1.0, -1.0)) {
            val p = d3(b[0] * sx, b[1] * sy, b[2] * sz); if (out.none { q -> q.indices.all { abs(q[it] - p[it]) < 1e-12 } }) out += p }
        out }
    private fun icosa() = signs(*cyc(0.0, 1.0, PHI).toTypedArray())
    private fun dodeca() = signs(d3(1.0, 1.0, 1.0)) + signs(*cyc(0.0, 1 / PHI, PHI).toTypedArray())
    private fun cube() = signs(d3(1.0, 1.0, 1.0))
    private fun octa() = signs(d3(1.0, 0.0, 0.0), d3(0.0, 1.0, 0.0), d3(0.0, 0.0, 1.0))
    private fun tetra() = listOf(d3(1.0, 1.0, 1.0), d3(1.0, -1.0, -1.0), d3(-1.0, 1.0, -1.0), d3(-1.0, -1.0, 1.0))

    /** Standard coordinates (phi for the dodecahedron and icosahedron); face normals are the dual's vertices; edges = closest vertex pairs. */
    fun solid(name: String): Solid {
        val (v, nrm) = when (name) {
            "tetrahedron" -> tetra() to tetra().map { p -> d3(-p[0], -p[1], -p[2]) }
            "cube" -> cube() to octa()
            "octahedron" -> octa() to cube()
            "dodecahedron" -> dodeca() to signs(*cyc(0.0, PHI, 1.0).toTypedArray())
            else -> icosa() to (signs(d3(1.0, 1.0, 1.0)) + signs(*cyc(0.0, PHI, 1 / PHI).toTypedArray()))
        }
        fun dd(a: DoubleArray, b: DoubleArray) = sqrt((a[0] - b[0]).pow(2) + (a[1] - b[1]).pow(2) + (a[2] - b[2]).pow(2))
        var m = Double.MAX_VALUE; for (i in v.indices) for (j in i + 1 until v.size) m = min(m, dd(v[i], v[j]))
        val e = ArrayList<Pair<Int, Int>>(); for (i in v.indices) for (j in i + 1 until v.size) if (abs(dd(v[i], v[j]) - m) < 1e-6) e += i to j
        val r = sqrt(v[0].sumOf { it * it })
        return Solid(v.map { p -> d3(p[0] / r, p[1] / r, p[2] / r) }, e, nrm.map { p -> val l = sqrt(p.sumOf { it * it }); d3(p[0] / l, p[1] / l, p[2] / l) })
    }
    private fun dot3(a: DoubleArray, b: DoubleArray) = a[0] * b[0] + a[1] * b[1] + a[2] * b[2]
    /** Faces: for each normal, the vertices on its supporting plane. */
    fun faces(s: Solid): List<List<Int>> = s.normals.map { n -> val top = s.v.maxOf { dot3(it, n) }; s.v.indices.filter { dot3(s.v[it], n) > top - 1e-6 } }

    private fun mat(r: Array<DoubleArray>, p: DoubleArray) = d3(dot3(r[0], p), dot3(r[1], p), dot3(r[2], p))
    private fun mul(a: Array<DoubleArray>, b: Array<DoubleArray>) = Array(3) { i -> DoubleArray(3) { j -> (0..2).sumOf { a[i][it] * b[it][j] } } }
    private fun rotZ(deg: Double): Array<DoubleArray> { val t = Math.toRadians(deg); return arrayOf(d3(cos(t), -sin(t), 0.0), d3(sin(t), cos(t), 0.0), d3(0.0, 0.0, 1.0)) }
    private fun rotX(deg: Double): Array<DoubleArray> { val t = Math.toRadians(deg); return arrayOf(d3(1.0, 0.0, 0.0), d3(0.0, cos(t), -sin(t)), d3(0.0, sin(t), cos(t))) }
    /** Rotation taking unit vector w to +z (Rodrigues). */
    private fun toZ(w: DoubleArray): Array<DoubleArray> {
        val l = sqrt(dot3(w, w)); val a = d3(w[0] / l, w[1] / l, w[2] / l); val c = a[2]
        val k = d3(a[1], -a[0], 0.0); val s = sqrt(k[0] * k[0] + k[1] * k[1])
        if (s < 1e-12) return if (c > 0) arrayOf(d3(1.0, 0.0, 0.0), d3(0.0, 1.0, 0.0), d3(0.0, 0.0, 1.0)) else arrayOf(d3(1.0, 0.0, 0.0), d3(0.0, -1.0, 0.0), d3(0.0, 0.0, -1.0))
        val kx = k[0] / s; val ky = k[1] / s
        val kk = arrayOf(d3(0.0, 0.0, ky), d3(0.0, 0.0, -kx), d3(-ky, kx, 0.0))
        val k2 = mul(kk, kk)
        return Array(3) { i -> DoubleArray(3) { j -> (if (i == j) 1.0 else 0.0) + s * kk[i][j] + (1 - c) * k2[i][j] } }
    }

    // ------------------------------------------------------------------ misc maths

    fun constructible(n: Int): Boolean {
        if (n < 3) return false
        var m = n; while (m % 2 == 0) m /= 2
        for (p in listOf(3, 5, 17, 257, 65537)) if (m % p == 0) { m /= p; if (m % p == 0) return false }
        return m == 1
    }
    /** The data's list of compass-constructible polygons up to 64 (record compass_division_constructible, step 2). */
    val DATA_CONSTRUCTIBLE_TO_64 = listOf(3, 4, 5, 6, 8, 10, 12, 15, 16, 17, 20, 24, 30, 32, 34, 40, 48, 51, 60, 64)

    fun lsystem(axiom: String, rules: String, depth: Int, cap: Int = 200_000): Pair<String, Int> {
        val map = HashMap<Char, String>()
        rules.split(',', ';', '\n', ' ').map { it.trim() }.filter { it.isNotEmpty() }.forEach { r ->
            val sep = if (r.contains("->")) "->" else if (r.contains("=")) "=" else return@forEach
            val (l, rr) = r.split(sep, limit = 2); if (l.trim().length == 1) map[l.trim()[0]] = rr.trim() }
        var s = axiom.ifBlank { "F" }; var reached = 0
        for (d in 1..depth) { val next = StringBuilder()
            for (ch in s) { next.append(map[ch] ?: ch.toString()); if (next.length > cap) return s to reached }
            s = next.toString(); reached = d }
        return s to reached
    }

    fun kochSegments(a: GeoPt, b: GeoPt, depth: Int, left: Boolean): List<GeoPt> {
        var pts = listOf(a, b)
        repeat(depth) { val nx = ArrayList<GeoPt>(); for (i in 0 until pts.size - 1) { val p = pts[i]; val q = pts[i + 1]; val d = (q - p) * (1.0 / 3)
            val p1 = p + d; val p3 = p + d * 2.0; val p2 = p1 + d.rot(if (left) 60.0 else -60.0); nx += p; nx += p1; nx += p2; nx += p3 }
            nx += pts.last(); pts = nx }
        return pts
    }

    fun hypotrochoid(bigR: Double, r: Double, d: Double, t: Double): GeoPt = GeoPt((bigR - r) * cos(t) + d * cos((bigR - r) / r * t), (bigR - r) * sin(t) - d * sin((bigR - r) / r * t))

    /** Fibonacci squares placed right, up, left, down in turn, with a quarter arc in each (continuous chain). */
    fun fibonacciArcs(count: Int): Pair<List<List<GeoPt>>, List<Arc>> {
        var x0 = 0.0; var y0 = 0.0; var x1 = 1.0; var y1 = 1.0
        val sq = ArrayList<List<GeoPt>>(); val arcs = ArrayList<Arc>()
        fun square(x: Double, y: Double, s: Double) = listOf(GeoPt(x, y), GeoPt(x + s, y), GeoPt(x + s, y + s), GeoPt(x, y + s))
        sq += square(0.0, 0.0, 1.0); arcs += Arc(GeoPt(1.0, 1.0), 1.0, 180.0, 90.0, 1)
        for (k in 1 until count) {
            when ((k - 1) % 4) {
                0 -> { val s = y1 - y0; sq += square(x1, y0, s); arcs += Arc(GeoPt(x1, y0 + s), s, -90.0, 90.0, 1); x1 += s }
                1 -> { val s = x1 - x0; sq += square(x0, y1, s); arcs += Arc(GeoPt(x0, y1), s, 0.0, 90.0, 1); y1 += s }
                2 -> { val s = y1 - y0; sq += square(x0 - s, y0, s); arcs += Arc(GeoPt(x0, y0), s, 90.0, 90.0, 1); x0 -= s }
                else -> { val s = x1 - x0; sq += square(x0, y0 - s, s); arcs += Arc(GeoPt(x0 + s, y0), s, 180.0, 90.0, 1); y0 -= s }
            }
        }
        return sq to arcs
    }

    /** Spiral of Theodorus: Q1 = (u, 0), each next vertex one unit along the perpendicular to the last hypotenuse. */
    fun theodorus(n: Int, u: Double): List<GeoPt> {
        val q = ArrayList<GeoPt>(); var p = GeoPt(u, 0.0); q += p
        repeat(n) { val perp = GeoPt(-p.y, p.x).unit(); p += perp * u; q += p }
        return q
    }
    fun theodorusOverlap(): Int { var s = 0.0; for (k in 1..1000) { s += atan(1 / sqrt(k.toDouble())); if (s > 2 * PI) return k }; return -1 }

    /** n-fold rosette petal (arc pair from base to tip on the axis at angle phi). Sagitta h = (chord/2)(1 - sharpness/2): the app's choice, the data leaves the tip curve free. */
    fun petal(phi: Double, outer: Double, centreR: Double, petalR: Double, sharp: Double, tone: Int): List<Arc> {
        val b = GeoPt.polar(centreR - petalR, phi); val t = GeoPt.polar(outer, phi)
        val h = b.dist(t) / 2 * (1 - sharp / 2)
        if (h < EPS) return emptyList()
        return listOf(arcThrough(b, t, h, true, tone), arcThrough(b, t, h, false, tone))
    }

    private fun rosetteArcs(n: Int, outer: Double, rot: Double, tone: Int): List<GeoPrim> =
        (0 until n).flatMap { petal(rot + 360.0 * it / n, outer, 0.55 * outer, 0.45 * outer, 0.5, tone) }

    // ------------------------------------------------------------------ the 31 builders

    private val builders: Map<String, (GeoArgs) -> GeoBuild> = mapOf(
        "equilateral_euclid_i1" to this::equilateral, "vesica_piscis" to this::vesica, "two_centre_pointed_arch" to this::pointedArch,
        "seed_of_life_7" to this::seed, "flower_of_life_19" to this::flower, "fruit_metatron_modern" to this::metatron,
        "hexagon_division_6petal" to this::hexDivision, "n_fold_rosette_petal_arcs" to this::rosette, "star_polygon_n_k" to this::starPolygon,
        "khatam_two_squares" to this::khatam, "regular_pentagon_decagon" to this::pentagon, "approx_heptagon_nonconstructible" to this::heptagon,
        "girih_five_tiles" to this::girih, "girih_strapwork_polygons_in_contact" to this::strapwork, "knotwork_plait_grid" to this::plait,
        "knotwork_breaks" to this::breaks, "archimedean_spiral" to this::archSpiral, "logarithmic_spiral" to this::logSpiral,
        "golden_spiral_vs_fibonacci_arcs" to this::goldenSpiral, "theodorus_spiral" to this::theodorusSpiral, "phyllotaxis_vogel" to this::phyllotaxis,
        "golden_section" to this::goldenSection, "root_rectangles" to this::rootRectangles, "platonic_projection" to this::platonic,
        "fractal_koch_sierpinski" to this::fractal, "l_system_botanical" to this::lSystem, "nested_rosette_recursion" to this::nestedRosette,
        "greek_key_meander" to this::greekKey, "guilloche_hypotrochoid" to this::guilloche, "compass_division_constructible" to this::constructibleCheck,
        "byzantine_interlace_roundel" to this::roundel)

    val drawnIds: List<String> get() = builders.keys.toList()

    private fun equilateral(a: GeoArgs): GeoBuild {
        val s = a.d("side"); val pa = GeoPt.O; val pb = GeoPt(s, 0.0); val pc = GeoPt(s / 2, s * SQ3 / 2)
        return GeoBuild(listOf(
            GeoStep(0, listOf(Dot(pa, "A"), Dot(pb, "B"), Seg(pa, pb, 2))),
            GeoStep(1, listOf(Circ(pa, s), Circ(pb, s))),
            GeoStep(2, listOf(Dot(pc, "C", 1)), "C = (${f(pc.x)}, ${f(pc.y)})"),
            GeoStep(3, listOf(Poly(listOf(pa, pb, pc), true, 1)), "Measured: AB ${f(pa.dist(pb))}, BC ${f(pb.dist(pc))}, CA ${f(pc.dist(pa))}."))).rotated(a.d("rotation_deg"))
    }

    private fun vesica(a: GeoArgs): GeoBuild {
        val r = a.d("radius"); val ratio = a.d("centre_separation_ratio"); val d = ratio * r
        val p = GeoPt(-d / 2, 0.0); val q = GeoPt(d / 2, 0.0); val h = sqrt(max(0.0, r * r - d * d / 4))
        val top = GeoPt(0.0, h); val bot = GeoPt(0.0, -h); val left = GeoPt(d / 2 - r, 0.0); val right = GeoPt(r - d / 2, 0.0)
        val w = 2 * r - d
        return GeoBuild(listOf(
            GeoStep(0, listOf(Dot(p, "P"), Dot(q, "Q"), Seg(p, q, 2)), "d = ${f(d)} (d/r = ${f(ratio)})"),
            GeoStep(1, listOf(Circ(p, r), Circ(q, r))),
            GeoStep(2, lensArcs(p, r, q, r) + listOf(Dot(top, "", 1), Dot(bot, "", 1)),
                "Lens width ${f(w)}, height ${f(2 * h)}, height/width ${f(2 * h / w)}" + (if (abs(ratio - 1) < 1e-9) " (√3 = ${f(SQ3)})." else ".")),
            GeoStep(3, listOf(Poly(listOf(left, top, right, bot), true, 3)), "Inscribed here: the rhombus of the lens's four extremes (the data leaves the inscribed figure open).")))
    }

    private fun pointedArch(a: GeoArgs): GeoBuild {
        val span = a.d("span"); val o = a.d("centre_offset_ratio") * span; val rad = span / 2 + o; val h = sqrt(rad * rad - o * o)
        val l = GeoPt(-span / 2, 0.0); val r = GeoPt(span / 2, 0.0); val apex = GeoPt(0.0, h)
        val aL = Math.toDegrees(atan2(h, -o)); val aR = Math.toDegrees(atan2(h, o))
        return GeoBuild(listOf(
            GeoStep(0, listOf(Dot(l, "L"), Dot(r, "R"), Seg(l, r, 2))),
            GeoStep(1, listOf(Dot(GeoPt(o, 0.0), "c₁", 3), Dot(GeoPt(-o, 0.0), "c₂", 3)), "Offset ${f(o)}, arc radius ${f(rad)}" + (if (o == 0.0) " (offset 0: round arch)." else ".")),
            GeoStep(2, listOf(Arc(GeoPt(o, 0.0), rad, aL, 180 - aL, 1), Arc(GeoPt(-o, 0.0), rad, 0.0, aR, 1))),
            GeoStep(3, listOf(Dot(apex, "apex", 1), Seg(GeoPt.O, apex, 2, dashed = true)), "Apex height ${f(h)} = √(${f(rad)}² − ${f(o)}²); height/span ${f(h / span)}.")))
    }

    private fun seed(a: GeoArgs): GeoBuild {
        val r = a.d("radius"); val clip = a.b("clip_to_central_circle")
        val cs = (0 until 6).map { GeoPt.polar(r, 60.0 * it) }
        return GeoBuild(listOf(
            GeoStep(0, listOf(Dot(GeoPt.O, "O")), "r = ${f(r)}"),
            GeoStep(1, cs.map { Dot(it, "", 3) }),
            GeoStep(2, listOf(Circ(GeoPt.O, r)) + cs.mapIndexed { k, c -> if (clip) Arc(c, r, 60.0 * k + 120, 120.0, 0) else Circ(c, r) },
                "Each outer centre lies ${f(cs[0].len())} from O, so each outer circle passes through O." + (if (clip) " Clipped to the central circle." else "")),
            GeoStep(3, (0 until 6).flatMap { lensArcs(cs[it], r, cs[(it + 1) % 6], r) }, "Six vesica lenses between neighbouring outer circles (centres ${f(cs[0].dist(cs[1]))} apart = r)."))).rotated(a.d("rotation_deg"))
    }

    private fun flower(a: GeoArgs): GeoBuild {
        val r = a.d("radius"); val n = a.i("rings"); val b = a.i("bounding_rings")
        val cs = ArrayList<GeoPt>()
        for (i in -n..n) for (j in -n..n) if (max(abs(i), max(abs(j), abs(i + j))) <= n) cs += GeoPt(i * r + j * r / 2, j * r * SQ3 / 2)
        val big = (n + 1) * r
        val clipped: List<GeoPrim> = if (b == 0) emptyList() else cs.flatMap { c -> if (c.len() + r <= big + 1e-9) listOf<GeoPrim>(Circ(c, r, 1)) else lensArcs(GeoPt.O, big, c, r).drop(1) }
        val warn = ArrayList<String>(); if (b >= 2) warn += "bounding_rings ${b}: the data gives the second bounding circle as \"3r+gap\" without a gap value, so only the first is drawn."
        return GeoBuild(listOf(
            GeoStep(0, cs.map { Dot(it, "", 3) }, "${cs.size} centres within hex distance $n."),
            GeoStep(1, cs.map { Circ(it, r) }, "${cs.size} circles of radius ${f(r)}."),
            GeoStep(2, if (b >= 1) listOf(Circ(GeoPt.O, big, 1)) else emptyList(),
                if (b >= 1) "Bounding circle radius ${f(big)} = ${n + 1}r (the data's 3r at rings = 2; scaled with the ring count)." else "No bounding circle (bounding_rings = 0)."),
            GeoStep(3, clipped, if (b == 0) "Nothing to clip without a bounding circle." else "Partial outer circles clipped to the bounding circle.")), warn)
    }

    private fun metatron(a: GeoArgs): GeoBuild {
        val r = a.d("radius"); val rule = a.s("join_rule")
        val cs = listOf(GeoPt.O) + (0 until 6).map { GeoPt.polar(r, 60.0 * it) } + (0 until 6).map { GeoPt.polar(2 * r, 60.0 * it) }
        val segs = ArrayList<GeoPrim>(); var note = ""
        when (rule) {
            "nearest_neighbours" -> { for (i in cs.indices) for (j in i + 1 until cs.size) if (abs(cs[i].dist(cs[j]) - r) < 1e-9) segs += Seg(cs[i], cs[j], 1); note = "${segs.size} segments join centres exactly r apart." }
            "hexagram_pairs" -> { for (ring in listOf(1, 7)) for (st in 0..1) segs += Poly(listOf(cs[ring + st], cs[ring + st + 2], cs[ring + st + 4]), true, 1)
                note = "Read here as the two triangles through each ring of six (app's reading: the data names the rule without defining it)." }
            else -> { for (i in cs.indices) for (j in i + 1 until cs.size) segs += Seg(cs[i], cs[j], 1); note = "${segs.size} segments (the data: all_pairs = 78)." }
        }
        return GeoBuild(listOf(
            GeoStep(0, cs.map { Dot(it, "", 3) } + cs.map { Circ(it, r / 2, 2) }, "13 centres; drawn with touching circles of radius r/2 so they show (the data gives centres only)."),
            GeoStep(1, segs, note)))
    }

    private fun hexDivision(a: GeoArgs): GeoBuild {
        val r = a.d("radius"); val pr = a.d("petal_arc_radius_ratio") * r
        val cs = (0 until 6).map { GeoPt.polar(r, 60.0 * it) }
        val arcs = cs.flatMap { lensArcs(GeoPt.O, r, it, pr).drop(1) }
        return GeoBuild(listOf(
            GeoStep(0, listOf(Circ(GeoPt.O, r), Dot(GeoPt.O, "O"), Poly(cs, true, 2)) + cs.map { Dot(it, "", 3) }, "Six steps of the unchanged compass close the circle: chord ${f(cs[0].dist(cs[1]))} = radius ${f(r)}."),
            GeoStep(1, arcs, if (arcs.isEmpty()) "Petal arcs of radius ${f(pr)} do not cross the circle." else "Petal arcs radius ${f(pr)}" + (if (abs(pr - r) < 1e-9) " = r: the classic six-petal rosette." else "."))))
    }

    private fun rosette(a: GeoArgs): GeoBuild {
        val n = a.i("n"); val big = a.d("outer_radius"); val ac = a.d("petal_centre_radius_ratio") * big; val rho = a.d("petal_radius_ratio") * big; val sh = a.d("petal_tip_sharpness")
        val warn = ArrayList<String>()
        if (ac - rho < 0) warn += "Petal radius larger than the petal-centre radius: petals swallow the centre (the data's failure case)."
        if (rho < ac * sin(PI / n)) warn += "Petal radius small for n = $n: gaps between petals (the data's failure case)."
        if (abs(ac + rho - big) > 1e-9) warn += "Petal-centre radius + petal radius = ${f((ac + rho) / big)}R, not R: the petal tip is drawn at R as the data says."
        val first = petal(0.0, big, ac, rho, sh, 1)
        val rest = (1 until n).flatMap { petal(360.0 * it / n, big, ac, rho, sh, 0) }
        val dots = (0 until n).map { Dot(GeoPt.polar(ac, 360.0 * it / n + 180.0 / n), "", 3) }
        val ring: List<GeoPrim> = if (ac - rho > 1e-9) listOf<GeoPrim>(Circ(GeoPt.O, ac - rho, 2)) else emptyList()
        return GeoBuild(listOf(
            GeoStep(0, listOf<GeoPrim>(Circ(GeoPt.O, big, 2)) + (0 until n).map { Dot(GeoPt.polar(ac, 360.0 * it / n), "", 3) }, "n = $n petal centres at radius ${f(ac)}."),
            GeoStep(1, first, "Petal from base (radius ${f(ac - rho)}) to tip (radius ${f(big)}); tip curve: circular arcs with bulge (chord/2)(1 − sharpness/2), the app's choice."),
            GeoStep(2, rest + dots + ring, "Repeated by rotation through 360/$n°; seed dots at phase offset 180/$n°.")), warn)
    }

    private fun starPolygon(a: GeoArgs): GeoBuild {
        val n = a.i("n"); val k = a.i("k").coerceIn(1, n - 1); val r = a.d("radius"); val inner = a.d("inner_radius_ratio")
        val v = regular(n, r, 0.0); val g = gcd(n, k); val warn = ArrayList<String>()
        if (a.i("k") > n - 1) warn += "k clamped to ${n - 1}."
        if (2 * k > n) warn += "k > n/2: {$n/$k} is the same figure as {$n/${n - k}}."
        if (2 * k == n) warn += "k = n/2: each component is a single chord (a digon)."
        val loops = (0 until g).map { s -> (0 until n / g).map { v[(s + it * k) % n] } }
        val outline: List<GeoPt> = if (inner > 0) (0 until 2 * n).map { GeoPt.polar(if (it % 2 == 0) r else inner * r, 180.0 * it / n) } else emptyList()
        val steps = ArrayList<GeoStep>()
        steps += GeoStep(0, listOf<GeoPrim>(Circ(GeoPt.O, r, 2)) + v.map { Dot(it, "", 3) }, "$n vertices on radius ${f(r)}.")
        steps += GeoStep(1, loops.map { Poly(it, true, 1) }, if (g > 1) "gcd($n, $k) = $g: the figure splits into $g separate components." else "gcd($n, $k) = 1: one continuous path.")
        steps += GeoStep(2, if (outline.isEmpty()) emptyList() else listOf(Poly(outline, true, 3)), if (outline.isEmpty()) "inner_radius_ratio = 0: chord form only." else "Outline form: radii alternate ${f(r)} and ${f(inner * r)}.")
        if (k >= 2 && 2 * k != n) {
            val a0 = v[0]; val b0 = v[k % n]; val ts = ArrayList<Double>()
            for (j in 1 until n) { val p = v[j]; val q = v[(j + k) % n]; val h = lineHit(a0, b0 - a0, p, q - p) ?: continue
                if (h.first > 1e-9 && h.first < 1 - 1e-9 && h.second > 1e-9 && h.second < 1 - 1e-9) ts += h.first }
            val t = ts.filter { it < 0.5 - 1e-9 }.maxOrNull()
            val ptAngle = Math.toDegrees(acos((dot(v[k % n] - v[0], v[(n - k) % n] - v[0]) / (v[k % n].dist(v[0]) * v[(n - k) % n].dist(v[0]))).coerceIn(-1.0, 1.0)))
            if (t != null) { val p0 = a0 + (b0 - a0) * t; val ring = (0 until n).map { p0.rot(360.0 * it / n) }
                steps += GeoStep(3, listOf(Poly(ring, true, 3, fill = false)) + ring.map { Dot(it, "", 3) }, "Point angle ${f(ptAngle, 3)}°; inner $n-gon radius ${f(p0.len())}.")
            } else steps += GeoStep(3, emptyList(), "Point angle ${f(ptAngle, 3)}°.")
        } else steps += GeoStep(3, emptyList(), "No chord crossings for k = $k.")
        return GeoBuild(steps, warn)
    }

    private fun khatam(a: GeoArgs): GeoBuild {
        val r = a.d("radius"); val s1 = regular(4, r, 45.0); val s2 = regular(4, r, 0.0)
        val cr = ArrayList<GeoPt>()
        for (i in 0..3) for (j in 0..3) { val p = s1[i]; val q = s2[j]; val h = lineHit(p, s1[(i + 1) % 4] - p, q, s2[(j + 1) % 4] - q) ?: continue
            if (h.first in 0.0..1.0 && h.second in 0.0..1.0) cr += p + (s1[(i + 1) % 4] - p) * h.first }
        val cs = cr.sortedBy { (it.angle() + 360) % 360 }
        val outer = (s1 + s2).sortedBy { (it.angle() + 360) % 360 }
        val star = outer.flatMapIndexed { i, o -> listOf(o, cs.minByOrNull { c -> ((c.angle() - o.angle() - 22.5 + 540) % 360 - 180).let { abs(it) } }!!) }
        return GeoBuild(listOf(
            GeoStep(0, listOf(Poly(s1, true, 0), Circ(GeoPt.O, r, 2))),
            GeoStep(1, listOf(Poly(s2, true, 0))),
            GeoStep(2, listOf(Poly(star, true, 1), Poly(cs, true, 3)), "Eight-point star (16 corners) and central octagon; octagon radius ${f(cs.firstOrNull()?.len() ?: 0.0)} = R·${f((cs.firstOrNull()?.len() ?: 0.0) / r)}."))).rotated(a.d("rotation_deg"))
    }

    private fun pentagon(a: GeoArgs): GeoBuild {
        val r = a.d("radius"); val o = GeoPt.O; val pa = GeoPt(r, 0.0); val pb = GeoPt(0.0, r); val m = GeoPt(r / 2, 0.0)
        val hyp = m.dist(pb); val x = GeoPt(r / 2 - hyp, 0.0); val start = (pb - m).angle()
        val pent = regular(5, r, 90.0); val dec = regular(10, r, 90.0); val side = pent[0].dist(pent[1]); val diag = pent[0].dist(pent[2])
        return GeoBuild(listOf(
            GeoStep(0, listOf(Circ(o, r, 2), Seg(GeoPt(-r, 0.0), pa, 2), Seg(o, pb, 2), Dot(m, "M"), Dot(pb, "B"), Seg(m, pb, 0), Arc(m, hyp, start, 180 - start, 1), Dot(x, "X", 1)),
                "Radius bisected at M; MB = √(r² + (r/2)²) = ${f(hyp)}; OX = MB − r/2 = ${f(o.dist(x))}."),
            GeoStep(1, listOf(Seg(pb, x, 1)), "Decagon side R/φ = ${f(r / PHI)} (OX = ${f(o.dist(x))}); pentagon side R√(10 − 2√5)/2 = ${f(r * sqrt(10 - 2 * sqrt(5.0)) / 2)} (BX = ${f(pb.dist(x))})."),
            GeoStep(2, listOf(Poly(dec, true, 2), Poly(pent, true, 1), Poly(listOf(pent[0], pent[2], pent[4], pent[1], pent[3]), true, 3)),
                "Pentagon side ${f(side)}, diagonal ${f(diag)}; diagonal/side = ${f(diag / side, 6)} (φ = ${f(PHI, 6)}).")))
    }

    private fun heptagon(a: GeoArgs): GeoBuild {
        val r = a.d("radius"); val method = a.s("method")
        val exact = regular(7, r, 90.0); val exactSide = 2 * r * sin(PI / 7); val approxSide = r * SQ3 / 2
        val step = Math.toDegrees(2 * kotlin.math.asin(approxSide / (2 * r)))
        val walk = (0..7).map { GeoPt.polar(r, 90 - step * it) }
        val err = (approxSide - exactSide) / exactSide * 100; val gap = walk[7].dist(walk[0])
        val warn: List<String> = if (method == "archimedes_neusis") listOf("Method archimedes_neusis is named in the data without steps; not drawn. Showing the exact and the half-triangle-side figures.") else emptyList()
        return GeoBuild(listOf(
            GeoStep(0, listOf<GeoPrim>(Circ(GeoPt.O, r, 2), Poly(exact, true, if (method == "exact_trig") 1 else 0)) + exact.map { Dot(it, "", 3) }, "Trig placement: exact numerically, not a compass construction. Exact side ${f(exactSide, 6)}."),
            GeoStep(1, listOf(Poly(regular(3, r, 90.0), true, 2), Poly(walk, false, if (method == "half_triangle_side_approx") 1 else 3)), "Half the inscribed triangle's side: ${f(approxSide, 6)}, stepped 7 times round."),
            GeoStep(2, listOf(Seg(walk[0], walk[7], 1, dashed = true)), "Approximation error ${f(err, 3)}% in side (data: ~0.2%); after 7 steps the walk misses its start by ${f(gap, 5)}.")), warn,
            approx = "Approximation: side = half the inscribed equilateral triangle's side, error ${f(err, 3)}% (data states ~0.2%).")
    }

    private fun girih(a: GeoArgs): GeoBuild {
        val e = a.d("edge_length"); val tiles = girihRow(e)
        val fan = (0 until 10).map { Seg(GeoPt(0.0, -2.2 * e), GeoPt.polar(e * 0.8, 36.0 * it, GeoPt(0.0, -2.2 * e)), 2) } + listOf(Seg(GeoPt(1.2 * e, -2.2 * e), GeoPt(2.2 * e, -2.2 * e), 1))
        val hk = tiles.map { hankin(it, 54.0) }
        val gaps = GIRIH.map { closureGap(it.second, e) }
        return GeoBuild(listOf(
            GeoStep(0, fan, "Angles in steps of 36°; one edge a = ${f(e)}."),
            GeoStep(1, tiles.map { Poly(it, true, 0) }, GIRIH.joinToString("; ") { "${it.first}: ${it.second.joinToString(",") { d -> f(d, 0) }}" } + ". Closure gaps: " + gaps.joinToString(", ") { f(it, 9) } + "."),
            GeoStep(2, hk.flatMap { it.straps }, "Strap lines cross each edge midpoint at 54°, trimmed where partner lines meet (Hankin rule, record girih_strapwork_polygons_in_contact). Tiles are shown apart, not laid edge to edge. At 72° corners the two 54° lines fall on one line joining the two edge midpoints (54 + 54 + 72 = 180).")),
            if (hk.sumOf { it.misses } > 0) listOf("${hk.sumOf { it.misses }} strap pairs diverge at reflex (216°) corners and do not meet inside their tile; those lines run to the tile edge.") else emptyList())
    }

    private fun strapwork(a: GeoArgs): GeoBuild {
        var base = a.s("base_tiling"); val ang = a.d("contact_angle_deg"); val sw = a.d("strap_width_ratio"); val warn = ArrayList<String>()
        if (base == "custom") { warn += "base_tiling custom has no polygons in the data; showing 4.8.8."; base = "4.8.8" }
        if (base == "girih_decagonal") warn += "girih_decagonal: the five girih tiles shown apart, not as a laid tiling."
        val e = 1.0; val polys = tilingPatch(base, e); val hk = polys.map { hankin(it, ang) }
        val miss = hk.sumOf { it.misses }; if (miss > 0) warn += "$miss ray pairs miss or misclose at ${f(ang)}° (the data's failure case); those rays run to the polygon edge."
        return GeoBuild(listOf(
            GeoStep(0, polys.map { Poly(it, true, 2) }, "Base tiling $base, ${polys.size} polygons, edge 1."),
            GeoStep(1, hk.flatMap { it.rays }, "Two rays from every edge midpoint at ${f(ang)}° to the edge."),
            GeoStep(2, hk.flatMap { it.straps }, "Rays trimmed where each meets its partner: the stars."),
            GeoStep(3, hk.flatMap { h -> h.straps.map { it.copy(width = sw * e) } }, "Straps ${f(sw)} × edge wide (centre-lines thickened; over/under weave not drawn).")), warn)
    }

    private fun plait(a: GeoArgs): GeoBuild {
        val c = a.i("cols"); val r = a.i("rows"); val band = a.d("band_width_ratio") * sqrt(0.5)
        val k = knot(c, r)
        val dots = ArrayList<GeoPrim>(); for (i in 0..c) for (j in 0..r) dots += Dot(GeoPt(i.toDouble(), j.toDouble()), "", 2)
        val cords = k.loops.flatMap { l -> l.map { s -> Seg(knotPt(s[0], s[1]), knotPt(s[0] + s[2], s[1] + s[3]), 2) } }
        val strands = k.loops.flatMapIndexed { li, l -> l.map { s -> Seg(knotPt(s[0], s[1]), knotPt(s[0] + s[2], s[1] + s[3]), 3 + li % 5) } }
        return GeoBuild(listOf(
            GeoStep(0, dots + listOf(Poly(listOf(GeoPt.O, GeoPt(c.toDouble(), 0.0), GeoPt(c.toDouble(), r.toDouble()), GeoPt(0.0, r.toDouble())), true, 2)) + cords, "$c × $r dot grid; cords at 45° crossing at cell-edge midpoints, turning back at the border."),
            GeoStep(1, strands, "Strands traced: ${k.loops.size}; gcd($c, $r) = ${gcd(c, r)}."),
            GeoStep(2, knotBands(k, band), "Over/under by crossing parity; faults in alternation along every strand: ${k.alternationFaults()}.")))
    }

    private fun breaks(a: GeoArgs): GeoBuild {
        val c = 6; val r = 6; val dens = a.d("break_density"); val sym = a.s("break_symmetry"); val rng = kotlin.random.Random(a.i("seed"))
        val w = 2 * c; val h = 2 * r
        val interior = ArrayList<Pair<Int, Int>>()
        for (i in 0 until c) for (j in 1 until r) interior += (2 * i + 1) to (2 * j)
        for (i in 1 until c) for (j in 0 until r) interior += (2 * i) to (2 * j + 1)
        fun orbit(p: Pair<Int, Int>): Set<Pair<Int, Int>> {
            val (x, y) = p; val vm = (w - x) to y; val hm = x to (h - y); val ht = (w - x) to (h - y)
            return when (sym) { "vertical" -> setOf(p, vm); "horizontal" -> setOf(p, hm); "both_mirrors" -> setOf(p, vm, hm, ht); "half_turn" -> setOf(p, ht)
                "four_way" -> setOf(p, y to (w - x), (w - x) to (h - y), (h - y) to x); else -> setOf(p) }
        }
        val decided = HashSet<Pair<Int, Int>>(); val walls = HashSet<Pair<Int, Int>>()
        for (p in interior) if (p !in decided) { val o = orbit(p); decided += o; if (rng.nextDouble() < dens) walls += o }
        val wh = walls.filter { it.first % 2 != 0 }.toSet(); val wv = walls.filter { it.first % 2 == 0 }.toSet()
        val k = knot(c, r, wh, wv)
        val wallSegs = walls.map { (x, y) -> if (x % 2 != 0) Seg(knotPt(x - 1, y), knotPt(x + 1, y), 1, 0.08) else Seg(knotPt(x, y - 1), knotPt(x, y + 1), 1, 0.08) }
        val dots = ArrayList<GeoPrim>(); for (i in 0..c) for (j in 0..r) dots += Dot(GeoPt(i.toDouble(), j.toDouble()), "", 2)
        val tiny = k.loops.count { k.crossings(it).size <= 2 }
        val border = walls.count { (x, y) -> if (x % 2 != 0) (y == 2 || y == h - 2) else (x == 2 || x == w - 2) }
        val warn = ArrayList<String>()
        if (tiny > 0) warn += "$tiny tiny loops (two crossings or fewer): the data's isolated-loop failure."
        if (k.alternationFaults() > 0) warn += "Over/under alternation broken ${k.alternationFaults()} times (the data's odd-cycle failure)."
        return GeoBuild(listOf(
            GeoStep(0, dots + wallSegs, "${walls.size} break walls on grid edges, symmetry $sym, density ${f(dens)}, seed ${a.i("seed")}, on the 6 × 6 plait grid (the record gives no grid size; this is construction knotwork_plait_grid's default). Walls one cell from the border: $border."),
            GeoStep(1, k.loops.flatMap { l -> l.map { s -> Seg(knotPt(s[0], s[1]), knotPt(s[0] + s[2], s[1] + s[3]), 2) } }, "At a wall node the cord turns back instead of crossing."),
            GeoStep(2, knotBands(k, 0.3) + wallSegs, "Strands: ${k.loops.size}; alternation faults: ${k.alternationFaults()}; tiny loops: $tiny.")), warn)
    }

    private fun archSpiral(a: GeoArgs): GeoBuild {
        val a0 = a.d("a"); val b = a.d("b"); val turns = a.d("turns"); val n = max(200, (turns * 180).toInt())
        val pts = (0..n).map { val t = 2 * PI * turns * it / n; GeoPt.polar(a0 + b * t, Math.toDegrees(t)) }
        val ks = (0..floor(turns).toInt()).map { a0 + b * 2 * PI * it }
        return GeoBuild(listOf(
            GeoStep(0, listOf(Poly(pts, false, 1)), "r = ${f(a0)} + ${f(b)}θ over ${f(turns)} turns."),
            GeoStep(1, listOf<GeoPrim>(Seg(GeoPt.O, GeoPt(ks.last() + 2 * PI * b, 0.0), 2)) + ks.map { Dot(GeoPt(it, 0.0), "", 3) },
                "Spacing between turns along θ = 0: " + ks.zipWithNext { p, q -> f(q - p) }.distinct().joinToString(", ") + " = 2πb = ${f(2 * PI * b)}.")))
    }

    private fun logSpiral(a: GeoArgs): GeoBuild {
        val a0 = a.d("a"); val b = a.d("b"); val turns = a.d("turns"); val n = max(200, (turns * 180).toInt())
        fun pt(t: Double) = GeoPt.polar(a0 * exp(b * t), Math.toDegrees(t))
        val pts = (0..n).map { pt(2 * PI * turns * it / n) }
        val t0 = 2 * PI * turns * 0.6; val p = pt(t0); val rr = p.len()
        val tan = GeoPt(b * rr * cos(t0) - rr * sin(t0), b * rr * sin(t0) + rr * cos(t0)).unit()
        val alpha = Math.toDegrees(acos(abs(dot(tan, p.unit()))))
        val scale = exp(b * PI / 2)
        val copy = pts.map { it.rot(90.0) * scale }
        var dev = 0.0; for (i in 0..n step max(1, n / 50)) { val t = 2 * PI * turns * i / n; dev = max(dev, (pt(t).rot(90.0) * scale).dist(pt(t + PI / 2))) }
        return GeoBuild(listOf(
            GeoStep(0, listOf(Poly(pts, false, 1)), "r = ${f(a0)}·e^(${f(b)}θ) over ${f(turns)} turns."),
            GeoStep(1, listOf(Seg(GeoPt.O, p, 2), Seg(p - tan * (rr * 0.4), p + tan * (rr * 0.4), 3), Dot(p, "", 3)), "Angle between radius and tangent: ${f(alpha, 3)}° = atan(1/b) = ${f(Math.toDegrees(atan(1 / b)), 3)}°."),
            GeoStep(2, listOf(Poly(copy, false, 3, dashed = true)), "Rotated 90° and scaled by e^(bπ/2) = ${f(scale)}: lies on the spiral (largest deviation ${"%.1e".format(Locale.ROOT, dev)}).")))
    }

    private fun goldenSpiral(a: GeoArgs): GeoBuild {
        val turns = a.d("turns"); val mode = a.s("mode"); val n = max(200, (turns * 180).toInt())
        val spiral = (0..n).map { val t = 2 * PI * turns * it / n; GeoPt.polar(PHI.pow(2 * t / PI), Math.toDegrees(t)) }
        val count = max(2, (turns * 4).toInt() + 1)
        val (sq, arcs) = fibonacciArcs(count)
        val p1 = listOf<GeoPrim>(Poly(spiral, false, if (mode == "true_log") 1 else 0))
        val b1 = bbox(p1)
        var p2: List<GeoPrim> = sq.map { Poly(it, true, 2) } + arcs.map { it.copy(tone = if (mode == "fibonacci_arcs") 1 else 0) }
        val b2 = bbox(p2); p2 = shift(p2, GeoPt(b1[2] - b2[0] + (b1[2] - b1[0]) * 0.15, (b1[1] + b1[3]) / 2 - (b2[1] + b2[3]) / 2))
        // golden rectangle, whirling squares: cut a square off each successive similar rectangle, turning each time
        val big = (b2[2] - b2[0]); var ox = 0.0; var oy = 0.0; var w = big; var hh = big / PHI
        val p3 = ArrayList<GeoPrim>(); p3 += Poly(listOf(GeoPt(0.0, 0.0), GeoPt(w, 0.0), GeoPt(w, hh), GeoPt(0.0, hh)), true, if (mode == "whirling_squares") 1 else 0)
        for (i in 0 until count) {
            when (i % 4) {
                0 -> { p3 += Seg(GeoPt(ox + hh, oy), GeoPt(ox + hh, oy + hh), 3); ox += hh; w -= hh }
                1 -> { p3 += Seg(GeoPt(ox, oy + hh - w), GeoPt(ox + w, oy + hh - w), 3); hh -= w }
                2 -> { p3 += Seg(GeoPt(ox + w - hh, oy), GeoPt(ox + w - hh, oy + hh), 3); w -= hh }
                else -> { p3 += Seg(GeoPt(ox, oy + w), GeoPt(ox + w, oy + w), 3); oy += w; hh -= w }
            }
            if (w <= 0 || hh <= 0) break
        }
        val all12 = bbox(p1 + p2); val b3 = bbox(p3)
        val p3s = shift(p3, GeoPt(all12[0] - b3[0], all12[1] - b3[3] - (all12[3] - all12[1]) * 0.1))
        return GeoBuild(listOf(
            GeoStep(0, p1, "True golden spiral r = φ^(2θ/π): grows by φ = ${f(PHI, 6)} every quarter turn."),
            GeoStep(1, p2, "Fibonacci arcs in squares " + sq.take(8).joinToString(", ") { f(it[0].dist(it[1]), 0) } + (if (sq.size > 8) ", …" else "") + ". An approximation: curvature jumps at every join."),
            GeoStep(2, p3s, "Golden rectangle (sides ratio φ) cut into whirling squares.")),
            approx = "Fibonacci-arc drawing: an approximation of the golden spiral, never the spiral itself (record note).")
    }

    private fun theodorusSpiral(a: GeoArgs): GeoBuild {
        val n = a.i("triangles"); val u = a.d("unit"); val q = theodorus(n, u); val ov = theodorusOverlap()
        val tris = (1 until n).map { Poly(listOf(GeoPt.O, q[it], q[it + 1]), true, if (it + 1 == ov) 1 else if (it % 2 == 0) 0 else 3) }
        return GeoBuild(listOf(
            GeoStep(0, listOf(Poly(listOf(GeoPt.O, q[0], q[1]), true, 1)), "Legs ${f(u)}, ${f(u)}; hypotenuse ${f(q[1].len())} = √2·u."),
            GeoStep(1, tris, "Triangle $n: hypotenuse ${f(q[n].len())} = √${n + 1}·u = ${f(sqrt(n + 1.0) * u)}."),
            GeoStep(2, emptyList(), "Angles add Σ atan(1/√n); the running total first passes 360° at triangle $ov (data: overlaps after ~17)" + (if (n >= ov) ", drawn in the accent colour." else "; add triangles to see it."))))
    }

    private fun phyllotaxis(a: GeoArgs): GeoBuild {
        val count = a.i("count"); val div = a.d("divergence_deg"); val sc = a.d("scale")
        val pts = (1..count).map { GeoPt.polar(sc * sqrt(it.toDouble()), it * div) }
        val golden = 360 / (PHI * PHI)
        return GeoBuild(listOf(
            GeoStep(0, pts.map { Dot(it, "", 0) }, "$count points, divergence ${f(div, 6)}°, r = ${f(sc)}√n."),
            GeoStep(1, (0 until min(5, count)).flatMap { listOf(Seg(GeoPt.O, pts[it], 2), Dot(pts[it], "${it + 1}", 1)) },
                "Golden angle 360/φ² = ${f(golden, 6)}°; chosen divergence differs by ${f(div - golden, 6)}°." + (if (abs(div - golden) > 0.01) " Rational-looking divergences give spokes." else "")),
            GeoStep(2, pts.mapIndexed { i, p -> Dot(p, "", 3 + ((i + 1) % 21) % 5) }, "Coloured by n mod 21 (a Fibonacci modulus: the app's choice of parastichy family).")))
    }

    private fun goldenSection(a: GeoArgs): GeoBuild {
        val l = a.d("length"); val g = l / PHI; val pa = GeoPt.O; val pb = GeoPt(l, 0.0); val pg = GeoPt(g, 0.0)
        val y = l * 0.25; val h = l / PHI
        return GeoBuild(listOf(
            GeoStep(0, listOf(Seg(pa, pb, 0), Dot(pa, "A"), Dot(pb, "B"), Dot(pg, "G", 1)), "AG = L/φ = ${f(g)}, GB = L/φ² = ${f(l - g)}; AB/AG = AG/GB = ${f(l / g, 6)}."),
            GeoStep(1, listOf(Seg(GeoPt(0.0, -l * 0.06), GeoPt(g, -l * 0.06), 1, l * 0.01), Seg(GeoPt(g, -l * 0.06), GeoPt(l, -l * 0.06), 3, l * 0.01)),
                "φ = ${f(PHI, 10)}; φ² = ${f(PHI * PHI, 10)} = φ + 1 = ${f(PHI + 1, 10)}."),
            GeoStep(2, listOf(Poly(listOf(GeoPt(0.0, y), GeoPt(l, y), GeoPt(l, y + h), GeoPt(0.0, y + h)), true, 0), Seg(GeoPt(h, y), GeoPt(h, y + h), 1)),
                "Rectangle L × L/φ: a square ${f(h)} and a rectangle ${f(l - h)} × ${f(h)}, ratio ${f(h / (l - h), 6)} = φ (similar to the whole).")))
    }

    private fun rootRectangles(a: GeoArgs): GeoBuild {
        val root = a.s("root"); val s = a.d("short_side"); val subs = a.i("subdivisions")
        val target = when (root) { "sqrt3" -> 3; "sqrt4" -> 4; "sqrt5" -> 5; "phi" -> 0; else -> 2 }
        fun rect(w: Double, tone: Int) = Poly(listOf(GeoPt.O, GeoPt(w, 0.0), GeoPt(w, s), GeoPt(0.0, s)), true, tone)
        val s0 = listOf(rect(s, 0), Seg(GeoPt.O, GeoPt(s, s), 2), Arc(GeoPt.O, s * sqrt(2.0), 0.0, 45.0, 1), rect(s * sqrt(2.0), 1))
        val s1 = ArrayList<GeoPrim>(); var note1: String
        if (target >= 3) { for (k in 2 until target) { val w = s * sqrt(k.toDouble()); val d = s * sqrt(k + 1.0)
                s1 += Seg(GeoPt.O, GeoPt(w, s), 2); s1 += Arc(GeoPt.O, d, 0.0, Math.toDegrees(atan2(s, w)), 1); s1 += rect(d, if (k + 1 == target) 1 else 0) }
            note1 = "Diagonals give √3, … up to √$target: width ${f(s * sqrt(target.toDouble()))}."
        } else if (target == 0) { s1 += rect(s * PHI, 1); note1 = "1 : φ rectangle drawn from the golden section (construction golden_section); not a diagonal swing." }
        else note1 = "√2 reached in the first step."
        val ratio = if (target == 0) PHI else sqrt(target.toDouble())
        val arm = ArrayList<GeoPrim>(); var p = GeoPt.O; var u = GeoPt(s * ratio, 0.0); var v = GeoPt(0.0, s)
        for (i in 0..subs) {
            arm += Seg(p, p + u + v, 3)
            if (i == subs) break
            val k = dot(v, v) / dot(u, u); val cutP = p + u - u * k
            arm += Seg(p + u, cutP + v, 3); arm += Seg(cutP, cutP + v, 1)
            val np = cutP; val nu = v; val nv = u * k; p = np; u = nu; v = nv
        }
        return GeoBuild(listOf(
            GeoStep(0, s0, "Square ${f(s)}; diagonal ${f(s * sqrt(2.0))} swung down: 1 : √2 = 1 : ${f(sqrt(2.0), 6)}."),
            GeoStep(1, s1, note1),
            GeoStep(2, arm, "1 : ${f(ratio, 6)}: diagonal, perpendicular from the far corner, and $subs reciprocal rectangle(s), each similar to the whole.")))
    }

    private fun platonic(a: GeoArgs): GeoBuild {
        val name = a.s("solid"); val view = a.s("view"); val s = solid(name); val fs = faces(s)
        val align = when (view) { "face" -> toZ(s.normals[0])
            "edge" -> { val (i, j) = s.edges[0]; toZ(d3(s.v[i][0] + s.v[j][0], s.v[i][1] + s.v[j][1], s.v[i][2] + s.v[j][2])) }
            "vertex" -> toZ(s.v[0])
            else -> arrayOf(d3(1.0, 0.0, 0.0), d3(0.0, 1.0, 0.0), d3(0.0, 0.0, 1.0)) }
        val m = mul(rotX(a.d("elevation_deg")), mul(rotZ(a.d("azimuth_deg")), align))
        val pv = s.v.map { mat(m, it) }; val pn = s.normals.map { mat(m, it) }
        fun xy(i: Int) = GeoPt(pv[i][0], pv[i][1])
        val visible = s.edges.map { (i, j) -> fs.indices.any { f -> i in fs[f] && j in fs[f] && pn[f][2] > 1e-9 } }
        val vN = s.v.size; val eN = s.edges.size; val fN = fs.size
        return GeoBuild(listOf(
            GeoStep(0, pv.indices.map { Dot(xy(it), "", 3) }, "$name: $vN vertices from standard coordinates, circumradius 1."),
            GeoStep(1, s.edges.map { (i, j) -> Seg(xy(i), xy(j), 0) }, "View $view, azimuth ${f(a.d("azimuth_deg"))}°, elevation ${f(a.d("elevation_deg"))}°; orthographic projection, $eN edges."),
            GeoStep(2, s.edges.mapIndexed { k, (i, j) -> if (visible[k]) Seg(xy(i), xy(j), 1, 0.012) else Seg(xy(i), xy(j), 2, dashed = true) },
                "Hidden edges dashed. V − E + F = $vN − $eN + $fN = ${vN - eN + fN}.")))
    }

    private fun fractal(a: GeoArgs): GeoBuild {
        val type = a.s("type"); val want = a.i("depth")
        val cap = when (type) { "koch_curve" -> 8; "koch_snowflake" -> 7; "sierpinski_triangle" -> 8; "sierpinski_carpet" -> 5; else -> 6 }
        val depth = min(want, cap); val warn: List<String> = if (want > cap) listOf("Depth $want capped at $cap on the phone (figure size).") else emptyList()
        fun figure(d: Int, tone: Int): List<GeoPrim> = when (type) {
            "koch_curve" -> listOf(Poly(kochSegments(GeoPt.O, GeoPt(1.0, 0.0), d, true), false, tone))
            "koch_snowflake" -> { val t = regular(3, 1 / SQ3, 90.0); val pts = (0..2).flatMap { kochSegments(t[it], t[(it + 1) % 3], d, false).dropLast(1) }; listOf(Poly(pts, true, tone)) }
            "sierpinski_triangle" -> { var tris = listOf(regular(3, 1 / SQ3, 90.0))
                repeat(d) { tris = tris.flatMap { t -> val m01 = (t[0] + t[1]) * 0.5; val m12 = (t[1] + t[2]) * 0.5; val m20 = (t[2] + t[0]) * 0.5
                    listOf(listOf(t[0], m01, m20), listOf(m01, t[1], m12), listOf(m20, m12, t[2])) } }
                tris.map { Poly(it, true, tone, fill = true) } }
            else -> { var sq = listOf(GeoPt.O to 1.0); val carpet = type == "sierpinski_carpet"
                repeat(d) { sq = sq.flatMap { (o, s) -> val t = s / 3; val out = ArrayList<Pair<GeoPt, Double>>()
                    for (i in 0..2) for (j in 0..2) { if (carpet && i == 1 && j == 1) continue; if (!carpet && (i == 1 || j == 1)) continue; out += GeoPt(o.x + i * t, o.y + j * t) to t }
                    out } }
                sq.map { (o, s) -> Poly(listOf(o, GeoPt(o.x + s, o.y), GeoPt(o.x + s, o.y + s), GeoPt(o.x, o.y + s)), true, tone, fill = true) } }
        }
        val koch = type.startsWith("koch"); val ref = if (koch) 0 else 1
        val dim = when (type) { "koch_curve", "koch_snowflake" -> "log 4 / log 3 = ${f(ln(4.0) / ln(3.0), 3)} (data: 1.262)"
            "sierpinski_triangle" -> "log 3 / log 2 = ${f(ln(3.0) / ln(2.0), 3)} (data: 1.585)"
            "sierpinski_carpet" -> "log 8 / log 3 = ${f(ln(8.0) / ln(3.0), 3)} (computed by the app; the data gives no value)"
            else -> "log 4 / log 3 = ${f(ln(4.0) / ln(3.0), 3)} for the plane Cantor dust (computed by the app; the data gives no value)" }
        val extra = if (type == "cantor_dust") " Cantor dust keeps the four corner squares of side 1/3 (the data names the type without a step)." else ""
        val fig = figure(depth, 1)
        return GeoBuild(listOf(
            GeoStep(ref, figure(0, 2), "Depth 0.$extra"),
            GeoStep(ref, fig, "Depth $depth: ${fig.map { if (it is Poly) (if (it.fill) 1 else if (it.closed) it.pts.size else it.pts.size - 1) else 1 }.sum()} ${if (koch) "segments" else "pieces"}."),
            GeoStep(2, emptyList(), "Similarity dimension $dim.")), warn)
    }

    private fun lSystem(a: GeoArgs): GeoBuild {
        val axiom = a.s("axiom"); val rules = a.s("rules"); val ang = a.d("angle_deg"); val want = a.i("depth"); val taper = a.d("taper")
        val (str, reached) = lsystem(axiom, rules, want)
        fun turtle(s: String, widths: Boolean): Pair<List<GeoPrim>, List<GeoPt>> {
            val segs = ArrayList<GeoPrim>(); val tips = ArrayList<GeoPt>(); var p = GeoPt.O; var hd = 90.0; var nest = 0
            val stack = ArrayList<Triple<GeoPt, Double, Int>>()
            for (ch in s) when (ch) {
                'F', 'G' -> { val q = p + GeoPt.polar(1.0, hd); segs += Seg(p, q, 1, if (widths) 0.35 * taper.pow(nest) else 0.0); p = q }
                '+' -> hd += ang; '-' -> hd -= ang
                '[' -> { stack += Triple(p, hd, nest); nest++ }
                ']' -> { tips += p; if (stack.isNotEmpty()) { val t = stack.removeAt(stack.size - 1); p = t.first; hd = t.second; nest = t.third } }
                else -> {}
            }
            tips += p; return segs to tips
        }
        val (d0, _) = turtle(axiom.ifBlank { "F" }, false); val (thin, _) = turtle(str, false); val (thick, tips) = turtle(str, true)
        val warn: List<String> = if (reached < want) listOf("Rewriting stopped at depth $reached: the string passed 200,000 symbols.") else emptyList()
        return GeoBuild(listOf(
            GeoStep(0, d0.map { (it as Seg).copy(tone = 2) }, "Axiom ${axiom.ifBlank { "F" }}, rules $rules: after $reached rewrites the string has ${str.length} symbols."),
            GeoStep(1, thin, "Turtle: F draws one unit, +/− turn ${f(ang)}°, [ ] push/pop; ${thin.size} segments."),
            GeoStep(2, thick + tips.map { Dot(it, "", 3) }, "Width × ${f(taper)} per branch level (length kept); a dot at every branch end.")), warn)
    }

    private fun nestedRosette(a: GeoArgs): GeoBuild {
        val levels = a.i("levels"); val ratio = a.d("scale_ratio"); val n = a.i("n"); val step = a.d("rotation_step_deg"); val minR = 0.02
        val inner = ArrayList<GeoPrim>(); val parity = ArrayList<GeoPrim>(); var drawn = 1
        for (l in 1 until levels) { val rr = ratio.pow(l); if (rr < minR) break; drawn++
            val arcs = rosetteArcs(n, rr, step * l, 0); inner += arcs; if (l % 2 == 1) parity += arcs.map { (it as Arc).copy(tone = 3) } }
        return GeoBuild(listOf(
            GeoStep(0, rosetteArcs(n, 1.0, 0.0, 1), "Rosette of $n petals (construction n_fold_rosette_petal_arcs at its defaults)."),
            GeoStep(1, inner, "Copies nested at the ring positions (the app's reading), scaled by ${f(ratio)} and turned ${f(step)}° per level; $drawn of $levels levels drawn" + (if (drawn < levels) " (stopped below radius ${f(minR)})." else ".")),
            GeoStep(2, parity, "Odd levels in a second colour (level parity).")))
    }

    private fun greekKey(a: GeoArgs): GeoBuild {
        val unit = a.d("unit"); val sr = a.d("stroke_ratio"); val variant = a.s("variant"); val g = unit / 2
        val key = listOf(0 to 0, 0 to 2, 2 to 2, 2 to 1, 1 to 1, 1 to 0, 3 to 0).map { GeoPt(it.first * g, it.second * g) }
        val reps = 6; val path = ArrayList<GeoPt>(); for (r in 0 until reps) key.forEachIndexed { i, p -> if (r == 0 || i > 0) path += GeoPt(p.x + r * 3 * g, p.y) }
        val dots = ArrayList<GeoPrim>(); for (i in 0..3) for (j in 0..2) dots += Dot(GeoPt(i * g, j * g), "", 2)
        val stroke = sr * unit; val counter = g - stroke
        val warn = ArrayList<String>(); if (variant != "single") warn += "Variant $variant is named in the data without a path; the single key is drawn." + (if (variant == "swastika_meander_historical") " The record also asks for contextual care with hooked-cross meanders." else "")
        return GeoBuild(listOf(
            GeoStep(0, dots + listOf(Poly(key, false, 1)), "One unit: an orthogonal hook on a grid of ${f(g)} (unit/2), period ${f(3 * g)}."),
            GeoStep(1, listOf(Poly(path, false, 0)), "Repeated by translation (p1), $reps units. Corner mitres (unit turned 90°) are not drawn."),
            GeoStep(2, listOf(Poly(path, false, 1, stroke)), "Stroke ${f(stroke)}; counter ${f(counter)}" + (if (abs(counter - stroke) < 1e-9) ": equal to the stroke." else ": not equal to the stroke (equal at stroke_ratio 0.25)."))), warn)
    }

    private fun guilloche(a: GeoArgs): GeoBuild {
        val bigR = a.d("R_outer"); val r = a.d("r_rolling"); val d = a.d("d_pen"); val turns = a.i("turns"); val n = max(720, 360 * turns)
        val tMax = 2 * PI * turns
        val pts = (0..n).map { hypotrochoid(bigR, r, d, tMax * it / n) }
        val ints = abs(bigR - Math.round(bigR)) < 1e-9 && abs(r - Math.round(r)) < 1e-9
        val g = if (ints) gcd(Math.round(bigR).toInt(), Math.round(r).toInt()) else 0
        val note = if (ints && g > 0) { val need = Math.round(r).toInt() / g; val lobes = Math.round(bigR).toInt() / g
            "Integer radii: closes at t = 2π·r/gcd(R, r) = 2π·$need; lobes R/gcd = $lobes. With $turns turns the end is ${f(pts.last().dist(pts.first()), 6)} from the start." }
            else "Non-integer radii: the data's closure rule needs integers; end-to-start gap ${f(pts.last().dist(pts.first()))}."
        val lobes = if (g > 0) Math.round(bigR).toInt() / g else 8
        val copies = (1..3).flatMap { k -> listOf(Poly(pts.map { it.rot(360.0 / (lobes * 4) * k) }, false, 3)) }
        return GeoBuild(listOf(
            GeoStep(0, listOf(Poly(pts, false, 1)), "Hypotrochoid R ${f(bigR)}, r ${f(r)}, d ${f(d)}, t from 0 to 2π·$turns."),
            GeoStep(1, listOf(Dot(pts.first(), "start", 3)), note),
            GeoStep(2, copies, "Three copies turned by 1/4 lobe each: a guilloche braid (copy count is the app's choice).")))
    }

    private fun constructibleCheck(a: GeoArgs): GeoBuild {
        val n = a.i("n"); var m = n; var twos = 0; while (m % 2 == 0) { m /= 2; twos++ }
        val list = (3..64).filter { constructible(it) }
        val ok = constructible(n); val poly = regular(n, 1.0, 90.0)
        return GeoBuild(listOf(
            GeoStep(0, listOf(Circ(GeoPt.O, 1.0, 2)), "$n = 2^$twos × $m: " + (if (ok) "a power of two times distinct Fermat primes, so compass-constructible." else "not of that form, so not compass-constructible.")),
            GeoStep(1, emptyList(), "Computed to 64: ${list.joinToString(",")}. " + (if (list == DATA_CONSTRUCTIBLE_TO_64) "Same as the data's list." else "Differs from the data's list.")),
            GeoStep(2, listOf<GeoPrim>(Poly(poly, true, 1)) + poly.map { Dot(it, "", 3) }, "Trig placement, exact numerically" + (if (ok) "; a compass construction also exists." else "; label: not a Euclidean construction."))),
            approx = if (ok) null else "The $n-gon is placed by trigonometry; compass methods for it are approximations (record compass_division_constructible).")
    }

    private fun roundel(a: GeoArgs): GeoBuild {
        val n = a.i("n"); val big = a.d("radius"); val w = a.d("band_width_ratio") * big
        val ro = big; val ri = big * 0.56; val rm = (ro + ri) / 2
        val va = (0 until 2 * n).map { GeoPt.polar(if (it % 2 == 0) ro else ri, 180.0 * it / n) }
        val vb = (0 until 2 * n).map { GeoPt.polar(if (it % 2 == 0) ri else ro, 180.0 * it / n) }
        val thin = ArrayList<GeoPrim>(); thin += Poly(va, true, 3); thin += Poly(vb, true, 4)
        val bands = ArrayList<GeoPrim>(); val gap = w * 0.75
        for (j in 0 until 2 * n) {
            for ((verts, tone, overWhenEven) in listOf(Triple(va, 3, true), Triple(vb, 4, false))) {
                val p = verts[j]; val q = verts[(j + 1) % (2 * n)]; val mid = (p + q) * 0.5; val u = (q - p).unit()
                val over = (j % 2 == 0) == overWhenEven
                if (over) bands += Seg(p, q, tone, w) else { bands += Seg(p, mid - u * gap, tone, w); bands += Seg(mid + u * gap, q, tone, w) }
            }
        }
        val beads = (0 until 4 * n).map { Circ(GeoPt.polar(big + w * 1.2, 90.0 * it / n), w * 0.3, 1) }
        return GeoBuild(listOf(
            GeoStep(0, listOf<GeoPrim>(Circ(GeoPt.O, ro, 2), Circ(GeoPt.O, rm, 2), Circ(GeoPt.O, ri, 2)) + thin,
                "Circles at R, ${f(rm / big)}R and ${f(ri / big)}R (radii the app's choice; the data gives none); two strands zig-zag $n times, crossing on the middle circle."),
            GeoStep(1, bands + beads, "Bands ${f(w)} wide, over and under in turn at all ${2 * n} crossings; a bead ring outside.")))
    }

    // ------------------------------------------------------------------ the 59 records (generated from data/geometry_constructions.json and the forensic table)

    val all: List<GeoConstruction> by lazy { part1() + part2() + part3() }

    private fun part1(): List<GeoConstruction> = listOf(
        GeoConstruction("equilateral_euclid_i1", "Equilateral triangle (Euclid I.1)", "compass_straightedge", "historically_witnessed", "mathematical", "D3 (*333 finite analogue)",
            listOf(GeoParam("side", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("rotation_deg", "number", "0", min = -360.0, max = 360.0)),
            listOf("Place A=(0,0), B=(s,0).", "Draw circle centre A radius s and circle centre B radius s.", "Take upper intersection C=(s/2, s*sqrt(3)/2).", "Join A-B-C-A."),
            "Exact. Foundation of triangular lattice; do not attach symbolic meaning as historical fact.", "yes", "closed-form / fully stated"),
        GeoConstruction("vesica_piscis", "Vesica piscis / mandorla lens", "compass_straightedge", "historically_witnessed", "mathematical", "D2",
            listOf(GeoParam("radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("centre_separation_ratio", "number", "1.0", min = 0.1, max = 1.99, desc = "d/r; classic vesica =1")),
            listOf("Centres at (-d/2,0),(d/2,0), d=r for classic form.", "Draw two circles radius r.", "Lens = intersection; vertices at (0, +/- r*sqrt(3)/2) when d=r; width r, height r*sqrt(3).", "Optional: inscribe figure in lens (mandorla)."),
            "Symbolic readings (Christian mandorla etc.) are tradition-specific, tag separately from geometry. d>=2r gives no lens.", "yes", "closed-form / fully stated"),
        GeoConstruction("two_centre_pointed_arch", "Two-centre pointed arch", "compass_straightedge", "historically_witnessed", "mathematical", "D1 mirror (vertical)",
            listOf(GeoParam("span", "number", "2.0", min = 0.1, max = 1000.0), GeoParam("centre_offset_ratio", "number", "0.25", min = 0.0, max = 0.49, desc = "offset/span from midpoint; 0=round arch")),
            listOf("Springing points at (-span/2,0),(span/2,0).", "Arc centres at (+offset,0) for left arc and (-offset,0) for right arc (crossed centres), radius=span/2+offset.", "Draw arcs to apex intersection on x=0.", "Apex height = sqrt((span/2+offset)^2-offset^2)."),
            "Gothic/Islamic variants differ in offset; record chosen ratio, do not claim universal canon.", "yes", "closed-form / fully stated"),
        GeoConstruction("seed_of_life_7", "Seven-circle rosette ('Seed of Life')", "circle_grid", "historically_witnessed_pattern_name_modern", "mathematical", "D6 (*632 finite)",
            listOf(GeoParam("radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("rotation_deg", "number", "0", min = -360.0, max = 360.0), GeoParam("clip_to_central_circle", "boolean", "false")),
            listOf("Centre O, radius r.", "Six centres at r*(cos k*60deg, sin k*60deg), k=0..5.", "Draw 7 circles radius r; each outer passes through O.", "Petals are vesica lenses between adjacent circles."),
            "Pattern ancient (Assyrian/Roman/Islamic examples); name 'Seed of Life' is late-20th-c. Label name_modern in UI.", "yes", "closed-form / fully stated"),
        GeoConstruction("flower_of_life_19", "Nineteen-circle triangular lattice ('Flower of Life')", "circle_grid", "historically_witnessed_pattern_name_modern", "mathematical", "D6",
            listOf(GeoParam("radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("rings", "integer", "2", min = 1.0, max = 10.0, desc = "hexagonal rings; 2 gives 19 centres"), GeoParam("bounding_rings", "integer", "2", min = 0.0, max = 3.0)),
            listOf("Centres on triangular lattice generated by r*(1,0) and r*(1/2,sqrt3/2), hex distance <=rings.", "Draw circle radius r at each centre (19 for rings=2).", "Optional bounding circles radius 3r (and 3r+gap) centred O.", "Clip or fade partial outer petals per style."),
            "Abydos Osirion ochre marks are NOT securely pharaonic (likely Greek/Roman-era graffiti); oldest secure examples Assyrian 7th c BCE etc. Name modern (Melchizedek 1999-2000). Never market as proven Egyptian priestly diagram.", "yes", "closed-form / fully stated"),
        GeoConstruction("fruit_metatron_modern", "13-circle 'Fruit of Life' / 'Metatron's Cube' line join", "circle_grid", "modern_devised", "symbolic", "D6",
            listOf(GeoParam("radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("join_rule", "enum", "all_pairs", options = listOf("all_pairs", "nearest_neighbours", "hexagram_pairs"))),
            listOf("Take 13 centres: O + 6 at r + 6 at 2r on hex axes (subset of flower lattice).", "Join centres per join_rule (all_pairs = 78 segments)."),
            "Terminology/system from modern esoteric literature, not an ancient attested diagram. Offer only labelled modern_devised.", "yes", "closed-form / fully stated"),
        GeoConstruction("hexagon_division_6petal", "Circle division into 6 / six-petal rosette", "rosette", "historically_witnessed", "mathematical", "D6",
            listOf(GeoParam("radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("petal_arc_radius_ratio", "number", "1.0", min = 0.2, max = 2.0)),
            listOf("Set compass = r (radius). Step around circumference: exactly 6 steps.", "Centres at the 6 division points; arcs radius petal_ratio*r through centre make petals."),
            "Compass setting unchanged is the diagnostic of the classic construction.", "yes", "closed-form / fully stated"),
        GeoConstruction("n_fold_rosette_petal_arcs", "n-fold rosette, petal arcs", "rosette", "historically_witnessed_family_parameters_modern", "mathematical", "Dn (Cyclic Cn if chiral swirl)",
            listOf(GeoParam("n", "integer", "12", min = 3.0, max = 72.0), GeoParam("outer_radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("petal_centre_radius_ratio", "number", "0.55", min = 0.05, max = 1.5), GeoParam("petal_radius_ratio", "number", "0.45", min = 0.05, max = 1.5), GeoParam("petal_tip_sharpness", "number", "0.5", min = 0.0, max = 1.0)),
            listOf("Place n petal centres at radius a=petal_centre_ratio*R, angles 2pi k/n.", "Each petal: two arcs (or arc+bezier) from base points to tip at radius R on petal axis; mirror across axis.", "Repeat by rotation; add inner ring circles / seed dots at phase offset pi/n."),
            "Failure: petal_radius too large -> petals swallow centre; too small -> gaps. Check tip/base closure numerically.", "yes", "petal tip curve (arc vs Bezier) is a free design choice; params given"),
        GeoConstruction("gothic_trefoil_quatrefoil", "Trefoil / quatrefoil (Gothic tracery lobe)", "rosette", "historically_witnessed", "mathematical", "Dn",
            listOf(GeoParam("lobes", "integer", "4", min = 3.0, max = 8.0), GeoParam("outer_radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("lobe_radius_ratio", "number", "0.4142", min = 0.1, max = 0.9)),
            listOf("For quatrefoil in circle R: lobe centres on axes at distance d, lobe radius rho with d+rho=R and adjacent lobes tangent: solve d=rho*(sqrt2) approx for 4 lobes giving rho=R/(1+sqrt2).", "Draw lobe arcs, trim inside outer circle, add cusps at tangencies.", "General n: solve tangency numerically."),
            "Tracery also uses bar/plate logic; lobe geometry alone is not a window design.", "partly", "lobe tangency/cusp geometry not stated"),
        GeoConstruction("star_polygon_n_k", "Star polygon {n/k}", "star_polygon", "historically_witnessed_family", "mathematical", "Dn",
            listOf(GeoParam("n", "integer", "8", min = 5.0, max = 64.0), GeoParam("k", "integer", "3", min = 1.0, max = 31.0, desc = "step; require gcd(n,k)=1 for single path"), GeoParam("radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("inner_radius_ratio", "number", "0.0", min = 0.0, max = 0.99, desc = ">0 gives outline star (alternating radii) instead of chord star")),
            listOf("Vertices V_j=R*(cos(2pi j/n),sin(...)).", "Chord form: join V_j to V_{j+k mod n} sequentially.", "Outline form: alternate R and inner_ratio*R at half-step angles, join in angular order.", "Point angle and inner polygon emerge from intersections."),
            "If gcd(n,k)=d>1 figure splits into d components (e.g. {6/2}=two triangles) - expose, don't hide. {5/2} pentagram, {8/3} etc.", "yes", "closed-form / fully stated"),
        GeoConstruction("khatam_two_squares", "Eight-point star from two squares (khatam)", "star_polygon", "historically_witnessed", "mathematical", "D8",
            listOf(GeoParam("radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("rotation_deg", "number", "0", min = -45.0, max = 45.0)),
            listOf("Square 1 vertices at angles 45,135,225,315 deg radius R (or 0,90..).", "Square 2 rotated 45deg relative.", "Union/intersection outlines give 8-point star and central octagon."),
            "Widespread in Islamic, and other, ornament; specific symbolic readings vary by context - do not assign one universal meaning.", "yes", "closed-form / fully stated"),
        GeoConstruction("regular_pentagon_decagon", "Exact pentagon/decagon, golden section", "compass_straightedge", "historically_witnessed", "mathematical", "D5 / D10",
            listOf(GeoParam("radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units")),
            listOf("Construct golden section of radius (Euclid II.11 / VI.30 method) or: bisect radius, hypotenuse sqrt(r^2+(r/2)^2), subtract r/2.", "Side of decagon = R/phi; side of pentagon = R*sqrt(10-2sqrt5)/2.", "Step side around circle; join every vertex (pentagon) / every 2nd for pentagram."),
            "Diagonal/side of pentagon = phi exactly (mathematical).", "yes", "closed-form / fully stated"),
        GeoConstruction("approx_heptagon_nonconstructible", "Heptagon (approximate; not compass-constructible)", "compass_straightedge", "historically_witnessed_approximations", "mathematical", "D7",
            listOf(GeoParam("radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("method", "enum", "exact_trig", options = listOf("exact_trig", "half_triangle_side_approx", "archimedes_neusis"))),
            listOf("Exact generator: vertices at 2pi k/7 (trig, not Euclidean construction).", "Historical approx: side approx half side of inscribed equilateral triangle = R*sqrt3/2 (error ~0.2%).", "Label approximation error in output."),
            "Regular heptagon, 9-gon (nonagon as 3x3? actually 9 not constructible), 11-gon etc. not constructible with unmarked straightedge+compass (Wantzel 1837; Gauss constructible n=2^a * distinct Fermat primes).", "yes", "closed-form / fully stated"),
        GeoConstruction("girih_five_tiles", "Girih five-tile set", "girih_strapwork", "historically_witnessed_reconstructed_system", "mathematical", "Local D5/D10 motifs; global group depends on layout",
            listOf(GeoParam("edge_length", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("tile_set", "enum", "lu_steinhardt_five", options = listOf("lu_steinhardt_five"))),
            listOf("All edges length a, all angles multiples of 36deg.", "Decagon tabl 10x144; pentagon pange 5x108; elongated hexagon shesh band 72,144,144,72,144,144; bowtie sormeh dan 72,72,216,72,72,216; rhombus torange 72,108,72,108.", "Place edge-to-edge; strap lines cross each edge midpoint at 54deg to edge, continuing across tiles."),
            "Lu & Steinhardt, Science 2007: tile reconception by c.1200 CE. Tiles are a reconstruction/model supported by scrolls+patterns, present as such.", "yes", "closed-form / fully stated"),
        GeoConstruction("girih_strapwork_polygons_in_contact", "Strapwork by polygons-in-contact / Hankin method", "girih_strapwork", "historically_witnessed_family_method_reconstructed", "mathematical", "Wallpaper group of base tiling (often p4m/p6m)",
            listOf(GeoParam("base_tiling", "enum", "4.8.8", options = listOf("4.8.8", "6.6.6", "4.6.12", "3.12.12", "girih_decagonal", "custom")), GeoParam("contact_angle_deg", "number", "54", min = 5.0, max = 85.0), GeoParam("strap_width_ratio", "number", "0.08", min = 0.0, max = 0.4)),
            listOf("Tile plane with regular polygons in contact.", "From each edge midpoint draw two rays into polygon at contact_angle to edge (Hankin 'polygons in contact').", "Rays intersect inside polygon forming star; trim at intersections.", "Thicken centre-lines to straps with over/under alternation at crossings if desired."),
            "Contact angle is the master parameter: small=pointy stars, large=blunt. Failure: rays miss/misclose if angle incompatible with polygon.", "yes", "closed-form / fully stated"),
        GeoConstruction("decagonal_quasicrystal_subdivision", "Decagonal quasiperiodic subdivision (Darb-i Imam type)", "girih_strapwork", "historically_witnessed_pattern_modern_analysis", "mathematical", "No translation group; local D10, diffraction-like order",
            listOf(GeoParam("scale_factor", "number", "2.618", min = 1.1, max = 5.0, desc = "approx phi^2 for girih subdivision"), GeoParam("levels", "integer", "2", min = 1.0, max = 5.0)),
            listOf("Start with large girih tiles (decagon/bowtie/hexagon).", "Subdivide each into small tiles of same family scaled by 1/scale_factor per published subdivision rules.", "Draw strap lines at smallest level only, or show hierarchy."),
            "Darb-i Imam, Isfahan, 1453 pattern analysed as near-perfect quasi-crystalline (Lu-Steinhardt). Finite wall != infinite proof; say 'nearly perfect / finite patch'.", "no", "\"published subdivision rules\" referenced but not included"),
        GeoConstruction("islimi_spine_scroll", "Islimi/eslimi scrolling vine (spine-first)", "arabesque", "historically_witnessed", "historical", "Chosen mirror/radial or none",
            listOf(GeoParam("panel_w", "number", "4", min = 0.1, max = 100.0), GeoParam("panel_h", "number", "3", min = 0.1, max = 100.0), GeoParam("spiral_turns", "number", "1.5", min = 0.25, max = 4.0), GeoParam("branch_depth", "integer", "3", min = 1.0, max = 6.0), GeoParam("mirror", "enum", "none", options = listOf("none", "vertical", "both", "radial4"))),
            listOf("Lay 1+ spiral/S-curve spines filling panel with even curvature (skeleton first).", "Plant split-leaf/palmette motifs along spine at measured intervals, alternating sides, growing from stem (nothing floats).", "Branch secondary tendrils into gaps, decreasing scale; terminate in split leaf or bud.", "Mirror whole system if required; check stems connect across mirror seam."),
            "Persian eslimi / Ottoman rumi related but not identical terms. Failure mode: motifs floating, stems ending nowhere, unequal density (dead corners vs crowding).", "partly", "artistic skeleton rules only; no curve formulas or spacing numbers"),
        GeoConstruction("rumi_split_leaf", "Rumi split-leaf palmette motif", "arabesque", "historically_witnessed", "historical", "Local mirror pair",
            listOf(GeoParam("length", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("lobe_asymmetry", "number", "0.65", min = 0.3, max = 0.95), GeoParam("curl", "number", "0.6", min = 0.0, max = 1.0)),
            listOf("Stem enters at base; leaf splits into two unequal lobes.", "Larger lobe curls outward/inward with taut contour; smaller lobe answers it.", "Mirror pair forms compartment; repeat interlocking."),
            "Ottoman/Seljuk Anatolian signature; related to eslimi, keep regional label.", "partly", "artistic skeleton rules only; no curve formulas or spacing numbers"),
        GeoConstruction("hatayi_blossom_layer", "Hatayi/khata'i blossom layer", "arabesque", "historically_witnessed", "historical", "Follows host scroll symmetry",
            listOf(GeoParam("blossom_radius", "number", "0.3", min = 0.01, max = 10.0), GeoParam("petals", "integer", "8", min = 5.0, max = 24.0), GeoParam("layer_offset", "number", "0.5", min = 0.0, max = 2.0)),
            listOf("Draw separate vine layer from islimi spine (different colour/weight in court work).", "Place stylised lotus/peony/bud heads half-profile along vine at intervals.", "Layered feathered petals: concentric petal rings rotated half-step."),
            "Name from Cathay; entered Persianate design with Mongol-era Chinese contact. Keep layers distinct, never merge into generic 'floral'.", "partly", "artistic skeleton rules only; no curve formulas or spacing numbers"),
        GeoConstruction("wallpaper_group_engine", "Wallpaper group engine (all 17)", "tessellation", "mathematical_theorem_historically_exemplified", "mathematical", "Chosen group; orbifold symbol per table in MD",
            listOf(GeoParam("group", "enum", "p6m", options = listOf("p1", "p2", "pm", "pg", "cm", "pmm", "pmg", "pgg", "cmm", "p4", "p4m", "p4g", "p3", "p3m1", "p31m", "p6", "p6m")), GeoParam("cell_w", "number", "1", min = 0.01, max = 100.0), GeoParam("cell_h", "number", "1", min = 0.01, max = 100.0), GeoParam("motif_seed", "integer", "1", min = 0.0, max = 999999.0)),
            listOf("Define lattice (oblique/rectangular/centred-rect/square/hex) + fundamental domain.", "Apply group generators (translations, rotations 2/3/4/6 only, mirrors, glides) to motif in fundamental domain.", "Tile by lattice translations; clip to panel; check seams."),
            "Crystallographic restriction: no 5/7-fold rotation in periodic pattern. Fedorov 1891, Polya 1924. Historical cultures exemplified many/all groups (debated per corpus) - do not claim a culture 'knew group theory'.", "partly", "17 group generator tables / lattice choice per group not in file; implementable from standard crystallography tables")
    )

    private fun part2(): List<GeoConstruction> = listOf(
        GeoConstruction("archimedean_tilings_8", "Semiregular (Archimedean) tilings, 8 types", "tessellation", "mathematical_classification_historically_exemplified", "mathematical", "p4m/p6m etc per type",
            listOf(GeoParam("tiling", "enum", "4.8.8", options = listOf("3.12.12", "4.6.12", "4.8.8", "3.6.3.6", "3.4.6.4", "3.3.3.4.4", "3.3.3.3.6", "3.3.4.3.4")), GeoParam("edge", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units")),
            listOf("Vertex configuration gives polygons around each vertex in order.", "Generate by reflection/Wythoff or known unit cell; all edges equal, vertices equivalent.", "Colour by polygon type or strapwork overlay."),
            "Plus 3 regular tilings 3^6,4^4,6^3. Demiregular (2 vertex types) is open-ended family for ornament.", "partly", "vertex configs listed, but no coordinates/unit cells; needs Wythoff or tables"),
        GeoConstruction("penrose_aperiodic", "Penrose / aperiodic tiling (modern)", "tessellation", "modern_devised", "mathematical", "Local D5/D10, no translations",
            listOf(GeoParam("variant", "enum", "P3_rhombus", options = listOf("P2_kite_dart", "P3_rhombus")), GeoParam("levels", "integer", "4", min = 1.0, max = 8.0)),
            listOf("Start with wheel/decagon seed; apply inflation/substitution rules (phi scaling) per level.", "Match rules (arc/colour) enforce aperiodicity; plain rhombus shapes alone can tile periodically."),
            "Penrose 1970s. Related in order to girih quasiperiodic patterns, not identical history.", "partly", "inflation/matching rules not given (standard algorithms exist externally)"),
        GeoConstruction("knotwork_plait_grid", "Insular knotwork: diagonal plait on grid", "knotwork", "historically_witnessed_pattern_method_reconstructed", "mathematical", "Panel symmetry imposed by break placement",
            listOf(GeoParam("cols", "integer", "6", min = 2.0, max = 64.0), GeoParam("rows", "integer", "6", min = 2.0, max = 64.0), GeoParam("band_width_ratio", "number", "0.45", min = 0.1, max = 0.9)),
            listOf("Dot grid cols x rows; cords run at 45deg between dots, crossing at cell-edge midpoints.", "No breaks = plain plait; strand count for a x b rectangle (closed) relates to gcd(a,b).", "Alternate over/under by parity of crossing (checkerboard)."),
            "Insular 7th-9th c. (Durham, Lindisfarne c.700, Kells c.800). Grid method reconstructed by Allen 1904 / Bain 1951 - no surviving scribe manual.", "yes", "closed-form / fully stated"),
        GeoConstruction("knotwork_breaks", "Knotwork breaks (walls) and strand tracing", "knotwork", "historically_witnessed_pattern_method_reconstructed", "mathematical", "Chosen break symmetry",
            listOf(GeoParam("break_density", "number", "0.25", min = 0.0, max = 1.0), GeoParam("break_symmetry", "enum", "both_mirrors", options = listOf("none", "vertical", "horizontal", "both_mirrors", "half_turn", "four_way")), GeoParam("seed", "integer", "1", min = 0.0, max = 999999.0)),
            listOf("Place break walls on grid edges (never diagonal, never crossing); symmetrise by chosen group orbit.", "At broken/boundary node cords turn back (bounce) instead of crossing.", "Trace strands; each break joins or splits loops; verify over-under alternation along every strand; widen to band, cut under-strand."),
            "Failure: odd cycle forcing over-over; isolated tiny loop; break touching boundary creating dead end. Validate alternation programmatically.", "yes", "break-wall rules and strand tracing stated; needs careful parity code"),
        GeoConstruction("celtic_spiral_triskele", "Triskele / triple spiral", "knotwork", "historically_witnessed_motif_construction_modern", "historical", "C3 (chiral, no mirror)",
            listOf(GeoParam("arms", "integer", "3", min = 2.0, max = 6.0), GeoParam("turns", "number", "2", min = 0.5, max = 5.0), GeoParam("radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units")),
            listOf("Place arm centres on circle; draw Archimedean/log spiral arm, rotate by 2pi/arms.", "Join arms to central triangle/curvilinear hub; taper band."),
            "Motif attested from Neolithic (e.g. Newgrange) through Insular art; continuous meaning across that span is NOT attested - do not assert unbroken symbolism.", "partly", "2 steps only; spiral law not stated"),
        GeoConstruction("archimedean_spiral", "Archimedean spiral r=a+b*theta", "spiral", "historically_witnessed", "mathematical", "Chiral; no mirror",
            listOf(GeoParam("a", "number", "0", min = 0.0, max = 10.0), GeoParam("b", "number", "0.16", min = 0.001, max = 10.0, desc = "turn spacing=2pi b"), GeoParam("turns", "number", "4", min = 0.1, max = 50.0)),
            listOf("Sample theta 0..2pi*turns; r=a+b theta; x=r cos theta, y=r sin theta.", "Constant spacing between turns = 2pi b."),
            "Archimedes, On Spirals (3rd c BCE). Coiled rope / rolled textile naturally approximates it.", "yes", "closed-form / fully stated"),
        GeoConstruction("logarithmic_spiral", "Logarithmic (equiangular) spiral r=a e^(b theta)", "spiral", "historically_witnessed", "mathematical", "Chiral; scale symmetry",
            listOf(GeoParam("a", "number", "0.1", min = 0.001, max = 10.0), GeoParam("b", "number", "0.18", min = 0.001, max = 2.0), GeoParam("turns", "number", "3", min = 0.1, max = 20.0)),
            listOf("Sample theta; r=a*exp(b theta).", "Tangent makes constant angle alpha with radius, tan alpha=1/b (convention-dependent).", "Self-similar: rotation = scaling."),
            "Descartes/Bernoulli 17th c. Shells approximate log spirals with species-specific b, not universally golden.", "yes", "closed-form / fully stated"),
        GeoConstruction("golden_spiral_vs_fibonacci_arcs", "Golden spiral (true) vs Fibonacci arc approximation", "spiral", "mathematical_modern_popularisation", "mathematical", "Chiral",
            listOf(GeoParam("turns", "number", "3", min = 0.25, max = 10.0), GeoParam("mode", "enum", "true_log", options = listOf("true_log", "fibonacci_arcs", "whirling_squares"))),
            listOf("True: r=a*phi^(2 theta/pi) (grows by phi per quarter turn).", "Fibonacci arcs: quarter-circles in squares 1,1,2,3,5,8...; curvature jumps at joins, only approximates true spiral.", "Whirling squares: golden rectangle subdivided by squares."),
            "Never label Fibonacci-arc drawing 'the golden spiral' without 'approximation'.", "yes", "closed-form / fully stated"),
        GeoConstruction("theodorus_spiral", "Spiral of Theodorus (root spiral)", "spiral", "historically_witnessed_attribution", "mathematical", "Chiral",
            listOf(GeoParam("triangles", "integer", "16", min = 1.0, max = 200.0), GeoParam("unit", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units")),
            listOf("Start right triangle legs 1,1 hypotenuse sqrt2.", "Each next: leg 1 perpendicular to previous hypotenuse sqrt(n), new hypotenuse sqrt(n+1).", "Angles accumulate sum atan(1/sqrt(n)); overlaps itself after ~17 triangles."),
            "Attributed to Theodorus of Cyrene (5th c BCE, via Plato Theaetetus). Approximates Archimedean spiral asymptotically.", "yes", "closed-form / fully stated"),
        GeoConstruction("phyllotaxis_vogel", "Phyllotaxis / Vogel model, golden angle", "spiral", "empirical_model_modern", "empirical", "Approximate rotational, Fibonacci parastichies",
            listOf(GeoParam("count", "integer", "500", min = 1.0, max = 20000.0), GeoParam("divergence_deg", "number", "137.507764", min = 0.0, max = 360.0), GeoParam("scale", "number", "0.05", min = 0.001, max = 10.0)),
            listOf("Point n: theta=n*divergence, r=scale*sqrt(n).", "Golden angle=360/phi^2=137.507764...deg gives even packing; rational approximations give spokes.", "Size/colour points by n or parastichy family."),
            "Measured in many plants (mechanism: auxin / primordia spacing); not every plant, not a cosmic law. Vogel 1979.", "yes", "closed-form / fully stated"),
        GeoConstruction("golden_section", "Golden section division", "proportion", "historically_witnessed", "mathematical", "n/a",
            listOf(GeoParam("length", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units")),
            listOf("Euclid II.11 construction or algebra: longer part = L/phi, shorter=L/phi^2.", "phi=(1+sqrt5)/2=1.6180339887; phi^2=phi+1.", "Rectangle L x L/phi subdivides into square + similar rectangle."),
            "Euclid 'extreme and mean ratio'; 'divine proportion' Pacioli 1509; 'golden' name 1830s (Ohm). Parthenon/pyramid/Mona Lisa claims unsupported (Markowsky 1992). Use as chosen proportion, not discovered secret.", "yes", "closed-form / fully stated"),
        GeoConstruction("root_rectangles", "Root rectangles sqrt2, sqrt3, sqrt5 and dynamic symmetry", "proportion", "historically_witnessed_family_system_modern", "mathematical", "D2",
            listOf(GeoParam("root", "enum", "sqrt2", options = listOf("sqrt2", "sqrt3", "sqrt4", "sqrt5", "phi")), GeoParam("short_side", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("subdivisions", "integer", "3", min = 0.0, max = 10.0)),
            listOf("Diagonal of unit square=sqrt2; swing down to extend side -> 1:sqrt2 rectangle (halves similar to whole; A-series paper).", "Iterate: diagonal of 1:sqrt(n) gives sqrt(n+1).", "Draw diagonals/reciprocals for armature (Hambidge dynamic symmetry, early 20th c systematisation)."),
            "sqrt2 in architecture/paper well attested; Hambidge's claims for Greek vases/temples are contested - preserve rival readings.", "yes", "closed-form / fully stated"),
        GeoConstruction("vitruvian_modular", "Vitruvian / modular proportion (rival canons)", "proportion", "historically_witnessed_text", "historical", "Bilateral mirror",
            listOf(GeoParam("canon", "enum", "vitruvius_10_faces", options = listOf("vitruvius_10_faces", "polykleitos_kanon_reconstructed", "leonardo_vitruvian", "le_corbusier_modulor_modern", "egyptian_grid_18_19")), GeoParam("height", "number", "10", min = 0.1, max = 1000.0)),
            listOf("Apply chosen canon's module fractions to height; draw figure armature / building grid.", "Vitruvius: face=1/10 height, head chin-to-crown=1/8, foot=1/6, cubit=1/4, span=1/4 (textual, internally not perfectly consistent).", "Keep canons as separate presets, never average them."),
            "Vitruvius De architectura 1st c BCE; Leonardo drawing c.1490 is interpretation. Modulor 1948 modern. Egyptian grid: 18 squares to hairline (later 19/21 variants).", "partly", "only Vitruvius fractions given; other canons absent"),
        GeoConstruction("icon_canon_dionysius", "Icon figure proportion (Dionysius of Fourna tradition)", "proportion", "historically_witnessed_manual_postbyzantine", "historical", "Bilateral (frontal) typical",
            listOf(GeoParam("head_units", "number", "9", min = 6.0, max = 12.0, desc = "total height in head-lengths; workshop variants exist"), GeoParam("face_division", "enum", "three_part", options = listOf("three_part", "nose_module"))),
            listOf("Divide height into head_units; face into thirds (hairline-brow, brow-nose, nose-chin) in common workshop teaching.", "Lay features on module grid; elongate per figure type (standing saint vs Christ vs Theotokos).", "Record preset source; manuals present norms as one possibility among many."),
            "Hermeneia compiled c.1701-1733 on Athos from older material; not a Byzantine-era rigid canon, councils did not legislate proportions. Do not present one ratio as 'the' icon canon.", "partly", "head_units/face thirds only; no per-figure tables"),
        GeoConstruction("thangka_thig_tse", "Thangka iconometry (thig-tse, sor grid)", "proportion", "historically_witnessed", "ritual", "Bilateral / D4 palace",
            listOf(GeoParam("sor_total_height", "number", "120", min = 10.0, max = 1000.0, desc = "varies by deity class; preset required"), GeoParam("deity_class", "enum", "peaceful", options = listOf("peaceful", "wrathful", "buddha", "bodhisattva"))),
            listOf("Establish vertical/horizontal axes, unit sor (finger-width).", "Place head/torso/limb/halo/throne measures from lineage preset table.", "Mandala palace grid snapped by cord from centre."),
            "Measures are lineage/text specific; generator must ship named presets with provenance, not invented universal sor table.", "no", "sor preset tables deliberately absent (\"lineage specific\")"),
        GeoConstruction("platonic_projection", "Platonic solids: orthogonal projection", "polyhedra", "historically_witnessed", "mathematical", "Polyhedral (T/O/I)",
            listOf(GeoParam("solid", "enum", "icosahedron", options = listOf("tetrahedron", "cube", "octahedron", "dodecahedron", "icosahedron")), GeoParam("view", "enum", "face", options = listOf("face", "edge", "vertex", "custom")), GeoParam("azimuth_deg", "number", "0", min = -180.0, max = 180.0), GeoParam("elevation_deg", "number", "0", min = -90.0, max = 90.0)),
            listOf("Vertices from standard coordinates (phi for dodeca/icosa).", "Rotate, orthographically project, draw edges; hidden-line optional.", "Face/edge/vertex views give D_n projective symmetry (Coxeter plane)."),
            "Five solids; Euclid XIII. Element associations (Plato Timaeus) are symbolic/historical, tag separately.", "yes", "standard coordinates (phi) - well known, not listed in file"),
        GeoConstruction("archimedean_truncation", "Archimedean solids by truncation/expansion/snub", "polyhedra", "historically_witnessed_family", "mathematical", "O or I; snub chiral",
            listOf(GeoParam("solid", "enum", "truncated_icosahedron", options = listOf("truncated_tetrahedron", "cuboctahedron", "truncated_cube", "truncated_octahedron", "rhombicuboctahedron", "truncated_cuboctahedron", "snub_cube", "icosidodecahedron", "truncated_dodecahedron", "truncated_icosahedron", "rhombicosidodecahedron", "truncated_icosidodecahedron", "snub_dodecahedron")), GeoParam("truncation_t", "number", "0.5", min = 0.01, max = 0.99)),
            listOf("Start Platonic solid; cut vertices at fraction t along edges (rectify t=0.5 gives cubocta/icosidodeca).", "Adjust t so new faces regular (solve / use known coordinates).", "Snub: expand + twist, chiral pair."),
            "13 Archimedean (excl prisms/antiprisms). Archimedes list lost, transmitted via Pappus.", "partly", "truncation t solving / snub coordinates not given"),
        GeoConstruction("stellation_kepler_poinsot", "Stellation and Kepler-Poinsot star polyhedra", "polyhedra", "historically_witnessed", "mathematical", "O / I",
            listOf(GeoParam("form", "enum", "small_stellated_dodecahedron", options = listOf("stella_octangula_compound", "small_stellated_dodecahedron", "great_dodecahedron", "great_stellated_dodecahedron", "great_icosahedron"))),
            listOf("Extend face planes of dodecahedron/icosahedron until they re-intersect.", "Stella octangula = compound of two tetrahedra (not a stellation of one solid in strict sense; also octahedron stellation).", "Draw visible facets / wireframe with depth sorting."),
            "Kepler 1619, Poinsot 1809. 'Merkaba' reading of stella octangula is modern esoteric overlay, label as such.", "partly", "needs face-plane intersection code + depth sort; no data"),
        GeoConstruction("schlegel_stereographic_net", "Schlegel diagram, stereographic projection, net", "polyhedra", "mathematical_modern_methods", "mathematical", "Face symmetry D_n in Schlegel view",
            listOf(GeoParam("solid", "enum", "dodecahedron", options = listOf("tetrahedron", "cube", "octahedron", "dodecahedron", "icosahedron", "archimedean_custom")), GeoParam("mode", "enum", "schlegel", options = listOf("schlegel", "stereographic", "net", "dual"))),
            listOf("Schlegel: perspective project from just outside a face onto its plane; outer polygon = that face.", "Stereographic: project spherical polyhedron from pole; circles stay circles, angles preserved.", "Net: spanning tree of dual graph, unfold faces flat with tabs; check overlap.", "Dual: vertices<->faces."),
            "Net counts huge (dodecahedron 43,380 nets). Failure: overlapping net, distorted Schlegel if viewpoint too close.", "partly", "net unfolding algorithm sketched only"),
        GeoConstruction("fractal_koch_sierpinski", "Self-similar ornament: Koch, Sierpinski, Cantor", "fractal_recursion", "modern_devised", "mathematical", "D3/D6 Koch snowflake; D3 Sierpinski",
            listOf(GeoParam("type", "enum", "koch_snowflake", options = listOf("koch_curve", "koch_snowflake", "sierpinski_triangle", "sierpinski_carpet", "cantor_dust")), GeoParam("depth", "integer", "4", min = 0.0, max = 9.0)),
            listOf("Koch: replace middle third of each segment with two sides of equilateral triangle; iterate.", "Sierpinski: remove central inverted triangle (or centre square) recursively.", "Dimension: Koch log4/log3=1.262; Sierpinski triangle log3/log2=1.585."),
            "Early-20th-c mathematics (Koch 1904, Sierpinski 1915/16). Resemblance to older ornament is analogy, not lineage, unless specific evidence.", "yes", "closed-form / fully stated")
    )

    private fun part3(): List<GeoConstruction> = listOf(
        GeoConstruction("l_system_botanical", "L-system branching (arabesque/knot plant)", "fractal_recursion", "modern_devised", "mathematical", "Optional mirror pair",
            listOf(GeoParam("axiom", "string", "F"), GeoParam("rules", "string", "F->F[+F]F[-F]F"), GeoParam("angle_deg", "number", "25", min = 1.0, max = 90.0), GeoParam("depth", "integer", "4", min = 0.0, max = 10.0), GeoParam("taper", "number", "0.8", min = 0.1, max = 1.0)),
            listOf("Rewrite axiom in parallel depth times.", "Turtle-interpret: F draw, + / - turn, [ push state, ] pop.", "Taper width/length per depth; place leaf/blossom glyphs at terminals."),
            "Lindenmayer 1968. Powerful for islimi-like scrolls but historical arabesque was not generated this way - label modern generator.", "yes", "closed-form / fully stated"),
        GeoConstruction("nested_rosette_recursion", "Nested/recursive rosette and guilloche rings", "fractal_recursion", "newly_devised_from_historical_motifs", "mathematical", "Dn if placements symmetric",
            listOf(GeoParam("levels", "integer", "4", min = 1.0, max = 10.0), GeoParam("scale_ratio", "number", "0.62", min = 0.1, max = 0.95), GeoParam("n", "integer", "12", min = 3.0, max = 36.0), GeoParam("rotation_step_deg", "number", "15", min = -180.0, max = 180.0)),
            listOf("Draw rosette; place scaled copies at petal tips / ring positions, rotate by step.", "Recurse to levels; stop when feature < min stroke/print size.", "Alternate colour/weight by level parity."),
            "Newly devised composition; historical nested medallions exist but this recursion rule is ours.", "yes", "closed-form / fully stated"),
        GeoConstruction("orbifold_kaleidoscope_fold", "Orbifold kaleidoscope / fold-realizability checker", "symmetry_orbifold", "mathematical_theorem", "mathematical", "As specified",
            listOf(GeoParam("orbifold", "enum", "*632", options = listOf("o", "2222", "**", "xx", "*x", "*2222", "22*", "22x", "2*22", "442", "*442", "4*2", "333", "*333", "3*3", "632", "*632", "*n", "n", "*nn")), GeoParam("n", "integer", "8", min = 2.0, max = 36.0)),
            listOf("Parse Conway orbifold symbol: digit before * = cone (rotation, no mirror), * = mirror boundary, digits after * = corners, x = glide/cross-cap, o = translations/handle.", "Cost: o=2, x=1, *=1, cone n=(n-1)/n, corner n=(n-1)/2n. Total 2 = Euclidean wallpaper; <2 spherical; >2 hyperbolic.", "Fold-realizability: mirrors only (*...) can be literal cloth folds; rotations without mirrors need pinwheel/accordion+rotation, glides/translations cannot be obtained from a single finite folded wedge."),
            "Key ARS SACRA / tie-dye bridge: a pattern is fold-realizable iff its symmetry is generated by the fold mirrors (dihedral wedge) or accordion translations+mirrors; chiral Cn rosettes need twist-fold, not flat mirror fold.", "partly", "Conway cost formula usable; fold-realizability rule qualitative"),
        GeoConstruction("tiedye_wedge_accordion", "Tie-dye fold symmetry: wedge, accordion, mirrored garment", "symmetry_orbifold", "historically_witnessed_craft", "empirical", "Dn / frieze / D1 respectively; spiral=Cn chiral approx",
            listOf(GeoParam("fold", "enum", "wedge_dihedral", options = listOf("wedge_dihedral", "accordion_strip", "mirrored_front_back", "spiral_twist", "scrunch_random")), GeoParam("wedges", "integer", "8", min = 2.0, max = 32.0), GeoParam("layers", "integer", "6", min = 1.0, max = 32.0)),
            listOf("Wedge: fold cloth into sector angle pi/wedges (mirror both edges) -> D_wedges pattern on unfolding.", "Accordion: parallel folds -> frieze p1m1/p2mm-like repeat along strip.", "Mirrored garment: front/back centre folds -> bilateral symmetry per panel (the owner's method).", "Dye penetration, sinew resist and layer count break ideal symmetry - simulate attenuation per layer."),
            "Physical realizability check for every ARS SACRA textile design: state fold, layer count, resist lines before claiming symmetry.", "partly", "geometry yes; dye attenuation model unspecified"),
        GeoConstruction("muqarnas_plan_tiers", "Muqarnas plan-to-tier construction", "muqarnas", "historically_witnessed", "mathematical", "Dn (often D4/D8/D16)",
            listOf(GeoParam("tiers", "integer", "5", min = 1.0, max = 16.0), GeoParam("symmetry_n", "integer", "8", min = 4.0, max = 16.0), GeoParam("module", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("profile", "enum", "al_kashi", options = listOf("al_kashi", "flat_step", "curved_cell"))),
            listOf("Draw 2D plan: cell polygons (square, 45/135 rhombus, almond, biped, barley-kernel) tiling quarter/half vault.", "Assign each cell a tier height by ring distance from centre/edge.", "Raise: vertical facets + inclined/curved cell roofs; intermediate elements join neighbours.", "Mirror plan by symmetry_n to full vault; check tier closure at seams."),
            "Al-Kashi Miftah al-Hisab 1427 gives elements/formulas; Topkapi Scroll (15th c) plan drawings. 2D plan alone underdetermines profile - state profile rule.", "partly", "profile rule underdetermined (file says so); regional kits not given"),
        GeoConstruction("muqarnas_cell_kit", "Muqarnas cell kit (al-Kashi elements)", "muqarnas", "historically_witnessed_text", "mathematical", "Local",
            listOf(GeoParam("module", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("cell_type", "enum", "square", options = listOf("square", "rhombus45", "rhombus135", "almond", "biped_small", "biped_large", "barley_kernel", "half_square"))),
            listOf("Base polygon side = module (largest facet base).", "Facet angles multiples of 45deg in square/rhombus system (other systems use 30/60).", "Cell = two facets + roof (plane(s) or curved)."),
            "Regional systems differ (Persian, Mamluk, Maghrebi/Andalusi, Ottoman). Do not merge into one kit without label.", "partly", "profile rule underdetermined (file says so); regional kits not given"),
        GeoConstruction("shamsa_medallion", "Shamsa / shamseh sunburst medallion", "medallion_mandala", "historically_witnessed", "historical", "Dn (often 8/12/16)",
            listOf(GeoParam("n", "integer", "16", min = 8.0, max = 32.0), GeoParam("outer_radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("centre_cartouche_ratio", "number", "0.35", min = 0.05, max = 0.8), GeoParam("pendants", "integer", "2", min = 0.0, max = 4.0)),
            listOf("Central cartouche (circle/polylobed) optionally for patron name/dedication - real text only, never pseudo-script.", "Radiating petal/star rings, lobed outline, outer finials/pendants on axes.", "Islimi/hatayi fill between rings; gold/lapis-type colour classing by congruent region."),
            "Timurid Herat/Shiraz 15th c characteristic frontispiece; earlier polylobed medallions 14th c. UNESCO tazhib listing 2023 (shared practice).", "partly", "layout recipe; ratios are parameters, no exact drawing procedure"),
        GeoConstruction("medallion_corner_carpet", "Medallion-and-corner (lachak) field layout", "medallion_mandala", "historically_witnessed", "historical", "D2 (both mirrors) typical",
            listOf(GeoParam("field_w", "number", "3", min = 0.1, max = 100.0), GeoParam("field_h", "number", "4", min = 0.1, max = 100.0), GeoParam("medallion_ratio", "number", "0.45", min = 0.1, max = 0.9)),
            listOf("Central medallion (lobed/star) + quarter-medallions in corners (lachak).", "All-over islimi/hatayi vine connects centre and corners; border system frames field.", "Check quarter medallion = exact quarter of central motif rotated."),
            "Safavid carpet layout e.g. Ardabil 1539-40. Failure: corner motif not matching centre scale.", "partly", "layout recipe; ratios are parameters, no exact drawing procedure"),
        GeoConstruction("mandala_square_circle_gates", "Mandala armature: circle-square-gates", "medallion_mandala", "historically_witnessed", "ritual", "D4 (*442) dominant",
            listOf(GeoParam("outer_radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("palace_ratio", "number", "0.72", min = 0.3, max = 0.98, desc = "square half-side / outer radius"), GeoParam("gate_width_ratio", "number", "0.18", min = 0.02, max = 0.5), GeoParam("rings", "integer", "4", min = 1.0, max = 12.0)),
            listOf("Centre bindu, cardinal axes (cord-snapped).", "Outer protective rings (flame/vajra/lotus conventions per tradition).", "Square palace inside circle, T-gate centred on each side, nested square courts, inner circle/lotus, centre deity seat.", "Sub-symmetries 8/12/16 in rings within dominant D4."),
            "Buddhist (Tibetan/Newar/Shingon) and Hindu forms differ; specific deity grids are lineage-prescribed. Generic armature != consecrated mandala; label study/reproduction status.", "partly", "layout recipe; ratios are parameters, no exact drawing procedure"),
        GeoConstruction("sri_yantra_solver", "Sri Yantra (Sri Chakra) numeric construction", "yantra", "historically_witnessed_diagram_construction_hard", "ritual", "D1 vertical mirror only (top-bottom asymmetric)",
            listOf(GeoParam("outer_radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("solver_tolerance", "number", "1e-09", min = 1e-12, max = 0.001), GeoParam("variant", "enum", "standard_4up_5down", options = listOf("standard_4up_5down"))),
            listOf("4 upward + 5 downward isosceles triangles, common vertical axis, inside circle; 8- and 16-petal lotus rings, triple circle, bhupura square with 4 gates.", "Constraints: apexes on bases of others, 12+ triple-concurrency points (counts vary by formulation: 28/33 cited), 43 small triangles (1+8+10+10+14).", "Solve nonlinear system numerically (free parameters ~4, Huet) by optimisation/root-finding; report residual error.", "Verify 43 regions by planar subdivision count."),
            "Traditional recipes and golden-ratio constructions are approximate; exact concurrency is overdetermined and hard (Kulaichev, Rao 1998, Huet 2002, Chiodo). Generator must show error metric, never claim hand recipe exact.", "partly", "constraints listed, no equations; needs numeric solver design"),
        GeoConstruction("generic_yantra_lotus_bhupura", "Yantra frame: bindu, triangles, lotus rings, bhupura", "yantra", "historically_witnessed_family", "ritual", "D1 or D4 depending triangles",
            listOf(GeoParam("up_triangles", "integer", "1", min = 0.0, max = 9.0), GeoParam("down_triangles", "integer", "1", min = 0.0, max = 9.0), GeoParam("petal_rings", "string", "8,16"), GeoParam("bhupura_lines", "integer", "3", min = 1.0, max = 5.0)),
            listOf("Bindu centre; interlocking up/down triangles sized to circle.", "Lotus petal rings (8/16 typical), concentric circles.", "Bhupura: square (often triple line) with T-gate each side."),
            "Deity-specific yantras have prescribed geometry/mantra; generic frame is a layout study, not a substitute.", "partly", "layout recipe; ratios are parameters, no exact drawing procedure"),
        GeoConstruction("frieze_group_engine", "Frieze / border group engine (all 7)", "border_frieze", "mathematical_theorem_historically_exemplified", "mathematical", "Chosen frieze group; orbifold infinity symbols",
            listOf(GeoParam("group", "enum", "p2mm", options = listOf("p1_hop", "p11g_step", "p1m1_sidle", "p2_spinning_hop", "p2mg_spinning_sidle", "p11m_jump", "p2mm_spinning_jump")), GeoParam("repeat_length", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("border_height", "number", "0.5", min = 0.01, max = 100.0)),
            listOf("Motif in fundamental domain; apply group ops: translation always; optional vertical mirror, horizontal mirror, glide, half-turn per group.", "Repeat along strip; design corner resolution separately (mitre, corner block, turn motif)."),
            "Exactly 7. Corner turning breaks pure frieze symmetry - plan corners explicitly, classic failure in borders.", "partly", "7 groups named, per-group op table not enumerated; corner rule left to designer"),
        GeoConstruction("greek_key_meander", "Greek key / meander border", "border_frieze", "historically_witnessed", "historical", "p1 / p2mg variants",
            listOf(GeoParam("unit", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("stroke_ratio", "number", "0.25", min = 0.05, max = 0.5), GeoParam("variant", "enum", "single", options = listOf("single", "double", "swastika_meander_historical"))),
            listOf("Orthogonal spiral unit on square grid (e.g. 4x4 module path).", "Repeat by translation (p1) or glide/mirror variant; mitre corners by rotating unit 90deg.", "Keep stroke width constant; inner counters equal stroke."),
            "Ancient Mediterranean/Chinese leiwen parallels are separate traditions. Note: hooked-cross meander variants need contextual care in modern public use.", "yes", "closed-form / fully stated"),
        GeoConstruction("square_kufic_grid", "Geometric / square Kufic grid (calligraphic, text-bearing)", "border_frieze", "historically_witnessed", "historical", "Often p4m/p2mm in tile panels",
            listOf(GeoParam("grid_cols", "integer", "16", min = 4.0, max = 128.0), GeoParam("grid_rows", "integer", "16", min = 4.0, max = 128.0), GeoParam("stroke_cells", "integer", "1", min = 1.0, max = 4.0)),
            listOf("Orthogonal letterforms on square grid, strokes 1 cell, counters 1 cell, continuous baseline logic per historical examples.", "ONLY render real, verified Arabic text supplied/checked by competent reader; otherwise render abstract grid study labelled non-text.", "Check readability at distance and tile seams."),
            "Sacred text: never generate pseudo-Kufic as inscription. Abstract maze-like pattern must not be passed off as writing.", "no", "needs verified Arabic text + square-Kufic glyph grid data (not provided)"),
        GeoConstruction("zellige_eightfold_tile", "Zellige / eightfold star-and-cross tile field", "tessellation", "historically_witnessed", "historical", "p4m (*442)",
            listOf(GeoParam("tile_module", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("glaze_classes", "integer", "4", min = 2.0, max = 12.0)),
            listOf("4.8.8 base: octagons + squares; eight-point star inscribed in octagon, cross in square gaps.", "Cut-piece logic: each colour region is a physical piece; grout lines = strap network.", "Colour congruent pieces alike (or controlled variation)."),
            "Maghrebi/Andalusi zellige; piece-count and cutting angles are part of design, not just image.", "partly", "4.8.8 base given; piece cutting/colouring rules vague"),
        GeoConstruction("guilloche_hypotrochoid", "Guilloche / hypotrochoid (engine-turned, spirograph)", "fractal_recursion", "historically_witnessed_mechanical_modern_popular", "mathematical", "Dn, n=R/gcd(R,r)",
            listOf(GeoParam("R_outer", "number", "5", min = 0.1, max = 100.0), GeoParam("r_rolling", "number", "3", min = 0.1, max = 100.0), GeoParam("d_pen", "number", "2", min = 0.0, max = 100.0), GeoParam("turns", "integer", "3", min = 1.0, max = 50.0)),
            listOf("Hypotrochoid: x=(R-r)cos t + d cos((R-r)/r t); y=(R-r)sin t - d sin((R-r)/r t).", "Closure when t reaches 2pi * r/gcd(R,r) (integer case); lobes = R/gcd.", "Layer phase-shifted copies for guilloche braid."),
            "Rose-engine guilloche 18th-19th c watch/security printing; Spirograph 1965 popularisation. Not ancient sacred geometry.", "yes", "closed-form / fully stated"),
        GeoConstruction("compass_division_constructible", "Constructible polygon division check", "compass_straightedge", "mathematical_theorem", "mathematical", "Dn",
            listOf(GeoParam("n", "integer", "12", min = 3.0, max = 64.0)),
            listOf("n constructible iff n=2^a * product distinct Fermat primes (3,5,17,257,65537).", "Constructible to 64: 3,4,5,6,8,10,12,15,16,17,20,24,30,32,34,40,48,51,60,64 (etc).", "Otherwise use trig placement and label non-Euclidean / approximate historical method."),
            "Gauss 1796 (17-gon), Wantzel 1837 necessity. Generator honesty: trig placement is exact numerically, just not compass construction.", "yes", "closed-form / fully stated"),
        GeoConstruction("vesica_grid_gothic_tracery", "Gothic tracery window armature", "rosette", "historically_witnessed", "historical", "D1 vertical mirror",
            listOf(GeoParam("width", "number", "2", min = 0.1, max = 100.0), GeoParam("height", "number", "4", min = 0.1, max = 200.0), GeoParam("lights", "integer", "2", min = 1.0, max = 6.0)),
            listOf("Pointed arch outer; sub-arches over lights; circle/oculus in head tangent to arch and sub-arches (solve tangencies).", "Trefoil/quatrefoil cusping in lights and spandrels.", "Bar width constant offset inward."),
            "Medieval lodge geometry (Villard de Honnecourt album c.1230s drawings); regional styles differ.", "partly", "tangency solve not specified"),
        GeoConstruction("byzantine_interlace_roundel", "Interlace roundel / guilloche border (late antique-Byzantine)", "knotwork", "historically_witnessed", "historical", "Dn",
            listOf(GeoParam("n", "integer", "12", min = 4.0, max = 36.0), GeoParam("radius", "number", "1.0", min = 0.01, max = 10000.0, unit = "user units"), GeoParam("band_width_ratio", "number", "0.18", min = 0.02, max = 0.5)),
            listOf("Two/three concentric circles; diagonal bands crossing between them form plait ring.", "Alternate over/under; add bead-and-reel / dentil ring."),
            "Roman/Byzantine/Islamic shared late-antique vocabulary; attribute by specific example, not generic origin claim.", "yes", "closed-form / fully stated")
    )
}
