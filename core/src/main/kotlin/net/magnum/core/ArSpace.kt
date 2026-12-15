package net.magnum.core

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Geometry for the AR overlays (owner direction 14 Dec 2026). No Android or ARCore types here, so every rule is unit-tested.
 *
 * ARCore's world: Y up (gravity), X and Z horizontal, right-handed. A "bearing" is an angle in degrees seen from above, clockwise,
 * measured from the world's -Z axis. The world's -Z points wherever the phone happened to look when the session began, so the compass
 * is needed to learn which bearing is north. A node turned by yaw (degrees about +Y, counter-clockwise from above) carries its own
 * -Z axis, and the top edge of a floor picture, to bearing = -yaw. An upright picture's face (+Z) looks towards bearing 180 - yaw.
 */
object ArSpace {
    fun norm(d: Double) = ((d % 360.0) + 360.0) % 360.0
    fun signed(d: Double) = ((d % 360.0) + 540.0) % 360.0 - 180.0
    fun bearing(x: Float, z: Float): Double = norm(Math.toDegrees(atan2(x.toDouble(), -z.toDouble())))
    /** Unit step (x, z) along a bearing. */
    fun dir(bearing: Double): Pair<Float, Float> { val r = Math.toRadians(bearing); return sin(r).toFloat() to (-cos(r)).toFloat() }
    /** Yaw that lays a floor picture with its top edge towards [bearing]. */
    fun floorYaw(bearing: Double) = signed(-bearing).toFloat()
    /** Yaw that stands an upright picture so its face looks towards [bearing] (for example back at the operator). */
    fun faceYaw(bearing: Double) = signed(180.0 - bearing).toFloat()

    data class Heading(val magnetic: Double, val byTopEdge: Boolean)
    /**
     * Magnetic heading from Android's rotation matrix (SensorManager.getRotationMatrixFromVector: nine values, row-major, device axes to
     * East/North/Up). Normally the heading of where the back camera looks (device -Z). When the phone points steeply at the floor or the
     * ceiling that direction has almost no horizontal part, so the phone's top edge (device +Y) is used instead: [Heading.byTopEdge].
     */
    fun heading(r: FloatArray): Heading {
        val le = -r[2]; val ln = -r[5]
        return if (hypot(le, ln) >= 0.5f) Heading(norm(Math.toDegrees(atan2(le.toDouble(), ln.toDouble()))), false)
        else Heading(norm(Math.toDegrees(atan2(r[1].toDouble(), r[4].toDouble()))), true)
    }
    /**
     * The bearing of true north in the AR world. [look] and [top] are the horizontal (x, z) parts of the camera's viewing direction and of
     * its up direction in the AR world; the one matching [h] is compared with the compass. [declination] is east-positive degrees.
     */
    fun northBearing(look: Pair<Float, Float>, top: Pair<Float, Float>, h: Heading, declination: Double): Double {
        val v = if (h.byTopEdge) top else look
        return norm(bearing(v.first, v.second) - (h.magnetic + declination))
    }

    /** A running average of an angle that copes with the 359 to 0 wrap; the compass is noisy and the AR world's north does not move. */
    class Mean(private val keep: Double = 0.97) {
        private var s = 0.0; private var c = 0.0; var count = 0; private set
        fun add(deg: Double) { val r = Math.toRadians(deg); if (count == 0) { s = sin(r); c = cos(r) } else { s = s * keep + sin(r) * (1 - keep); c = c * keep + cos(r) * (1 - keep) }; count++ }
        val value: Double get() = norm(Math.toDegrees(atan2(s, c)))
        /** 0 = readings scattered all round, 1 = perfectly steady. */
        val steadiness: Double get() = hypot(s, c).coerceAtMost(1.0)
        fun reset() { s = 0.0; c = 0.0; count = 0 }
    }

    /** The four quarters in the order the rituals turn: East, South, West, North. */
    val QUARTERS = listOf("East", "South", "West", "North")
    /** Where a quarter's figure stands, [radius] metres from the operator: (x, z) offset and the bearing of that quarter. */
    fun quarter(eastBearing: Double, index: Int, radius: Float): Triple<Float, Float, Double> {
        val b = norm(eastBearing + 90.0 * index); val (dx, dz) = dir(b); return Triple(dx * radius, dz * radius, b)
    }

    /**
     * The Tree of Life laid on the floor. Malkuth is at ([mx], [mz]); Kether lies ahead along [bearing]; [scale] is metres per diagram
     * unit of [TreeOfLife.POS] (x: -1 left pillar to 1 right pillar as you face the Tree, y: 0 Kether to 8.2 Malkuth).
     */
    data class Tree(val mx: Float, val mz: Float, val bearing: Double, val scale: Float) {
        private val f = dir(bearing); private val r = dir(bearing + 90.0)
        fun world(x: Float, y: Float): Pair<Float, Float> { val a = (MALKUTH_Y - y) * scale; val b = x * scale
            return (mx + f.first * a + r.first * b) to (mz + f.second * a + r.second * b) }
        fun local(wx: Float, wz: Float): Pair<Float, Float> { val dx = wx - mx; val dz = wz - mz
            val a = dx * f.first + dz * f.second; val b = dx * r.first + dz * r.second; return (b / scale) to (MALKUTH_Y - a / scale) }
        fun sephirah(n: Int): Pair<Float, Float> = TreeOfLife.POS.getValue(n).let { world(it.first, it.second) }
        /** Middle of a path, where its door stands, and the bearing from the higher-numbered Sephirah towards the lower-numbered one (the way up). */
        fun door(path: Int): Triple<Float, Float, Double> { val (a, b) = TreeOfLife.PATHS.getValue(path); val pa = sephirah(a); val pb = sephirah(b)
            return Triple((pa.first + pb.first) / 2, (pa.second + pb.second) / 2, bearing(pa.first - pb.first, pa.second - pb.second)) }
        /** Centre of the floor picture, which covers x -1.9..1.9 and y -0.9..9.1. */
        val centre: Pair<Float, Float> get() = world(0f, FLOOR_TOP + FLOOR_H / 2)
        /** The Sephirah you are standing in (inside its disc), or null. */
        fun sephirahAt(wx: Float, wz: Float): Int? { val (x, y) = local(wx, wz)
            return (1..10).firstOrNull { n -> TreeOfLife.POS.getValue(n).let { hypot(it.first - x, it.second - y) <= DISC } } }
        /** The path whose door you are nearest, if within [within] diagram units of it. */
        fun pathAt(wx: Float, wz: Float, within: Float = 0.3f): Int? = TreeOfLife.PATHS.keys.map { p -> door(p).let { p to hypot(it.first - wx, it.second - wz) / scale } }
            .filter { it.second <= within }.minByOrNull { it.second }?.first
    }
    /** Length in metres of one path when it is walked on its own in a room. */
    const val WALK = 3.2f
    /**
     * One path laid at walking size: the Sephirah [from] sits at ([startX], [startZ]), the other end lies [WALK] metres ahead along
     * [facing], and the door stands half way. The rest of the Tree follows from the same scale, so going on from the far end joins up.
     */
    fun pathWalk(path: Int, from: Int, startX: Float, startZ: Float, facing: Double): Tree {
        val (a, b) = TreeOfLife.PATHS.getValue(path); require(from == a || from == b) { "Path $path does not touch Sephirah $from" }
        val to = if (from == a) b else a; val pf = TreeOfLife.POS.getValue(from); val pt = TreeOfLife.POS.getValue(to)
        val scale = WALK / hypot(pt.first - pf.first, pt.second - pf.second)
        val t0 = Tree(0f, 0f, 0.0, scale); val f0 = t0.sephirah(from); val e0 = t0.sephirah(to)
        val beta = norm(facing - bearing(e0.first - f0.first, e0.second - f0.second))
        val f = Tree(0f, 0f, beta, scale).sephirah(from)
        return Tree(startX - f.first, startZ - f.second, beta, scale)
    }
    const val MALKUTH_Y = 8.2f; const val FLOOR_W = 3.8f; const val FLOOR_H = 10f; const val FLOOR_TOP = -0.9f; const val DISC = 0.42f

    /** The pentagram each quarter takes, in East, South, West, North order (Regardie, The Golden Dawn: the lesser ritual uses the Earth pentagram at every quarter; the supreme ritual gives each quarter its element: East Air, South Fire, West Water, North Earth). */
    fun pentagramElements(rite: String, element: String = "Earth"): List<String> = when (rite) {
        "supreme" -> listOf("Air", "Fire", "Water", "Earth")
        "greater" -> List(4) { element }
        else -> List(4) { "Earth" }
    }
}

/**
 * Compass AR: overlays drawn over the plain camera picture from the phone's own compass and tilt, with no ARCore. The phone's rotation
 * matrix (device axes to East/North/Up, as Android's rotation vector gives it) says where the camera looks; the operator's place is
 * known only by where they say they stand (and by counted steps), so things keep their compass direction and distance but do not
 * stick to real surfaces. World coordinates here are metres East, North and Up from the spot the operator started on.
 */
object ArLens {
    data class P(val e: Float, val n: Float, val u: Float)
    private fun dir(bearing: Double): Pair<Float, Float> { val r = Math.toRadians(bearing); return sin(r).toFloat() to cos(r).toFloat() }   // (east, north)
    /**
     * Where a world point falls on a portrait screen: null if it is behind the camera. [r] is the nine-value rotation matrix, the camera
     * is at ([camE], [camN], [eye]), [f] is the focal length in pixels and ([cx], [cy]) the middle of the screen.
     */
    fun project(p: P, r: FloatArray, camE: Float, camN: Float, eye: Float, f: Float, cx: Float, cy: Float): Pair<Float, Float>? {
        val e = p.e - camE; val n = p.n - camN; val u = p.u - eye
        val x = r[0] * e + r[3] * n + r[6] * u; val y = r[1] * e + r[4] * n + r[7] * u; val z = r[2] * e + r[5] * n + r[8] * u
        if (z > -0.08f) return null
        return (cx + f * x / -z) to (cy - f * y / -z)
    }
    /** A picture lying on the floor, centred at ([e], [n]), its top edge towards [topBearing]: corners in the order top-left, top-right, bottom-right, bottom-left. */
    fun floor(e: Float, n: Float, w: Float, h: Float, topBearing: Double): List<P> { val t = dir(topBearing); val r = dir(topBearing + 90.0)
        fun at(a: Float, b: Float) = P(e + t.first * a * h / 2 + r.first * b * w / 2, n + t.second * a * h / 2 + r.second * b * w / 2, 0.01f)
        return listOf(at(1f, -1f), at(1f, 1f), at(-1f, 1f), at(-1f, -1f)) }
    /** A picture standing upright, centred at ([e], [n]) and [up] metres high, its face looking towards [faceBearing]. Same corner order, as someone in front of it sees it. */
    fun upright(e: Float, n: Float, up: Float, w: Float, h: Float, faceBearing: Double): List<P> { val r = dir(faceBearing - 90.0)
        fun at(a: Float, b: Float) = P(e + r.first * b * w / 2, n + r.second * b * w / 2, up + a * h / 2)
        return listOf(at(1f, -1f), at(1f, 1f), at(-1f, 1f), at(-1f, -1f)) }
    /** The corners of one tile of a picture: [u0]..[u1] across and [v0]..[v1] down, each 0 to 1. Tiles let the part of a floor behind the camera be left out. */
    fun tile(c: List<P>, u0: Float, v0: Float, u1: Float, v1: Float): List<P> {
        fun at(u: Float, v: Float): P { fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
            val te = mix(c[0].e, c[1].e, u); val tn = mix(c[0].n, c[1].n, u); val tu = mix(c[0].u, c[1].u, u); val be = mix(c[3].e, c[2].e, u); val bn = mix(c[3].n, c[2].n, u); val bu = mix(c[3].u, c[2].u, u)
            return P(mix(te, be, v), mix(tn, bn, v), mix(tu, bu, v)) }
        return listOf(at(u0, v0), at(u1, v0), at(u1, v1), at(u0, v1)) }
    /** Focal length in screen pixels for a camera whose sensor's long side ([sensorLongMm]) fills the screen's height ([screenHeightPx]). */
    fun focalPx(focalMm: Float, sensorLongMm: Float, screenHeightPx: Float) = screenHeightPx * focalMm / sensorLongMm
    /** One step of walking, [stride] metres along compass bearing [heading]: the new (east, north). */
    fun step(e: Float, n: Float, heading: Double, stride: Float): Pair<Float, Float> { val d = dir(heading); return (e + d.first * stride) to (n + d.second * stride) }
}
