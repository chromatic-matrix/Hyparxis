package net.magnum.core

import java.time.ZonedDateTime

/**
 * Geometry for the drawn instruments (the Today astrolabe, planet medallions, workshop emblems).
 * Pure functions, so the drawing code holds no arithmetic and every rule here is unit-tested.
 *
 * Screen angles are in degrees, counter-clockwise from the +x axis, as on a chart; y is flipped by the caller.
 */
object Instrument {
    private fun norm(x: Double) = ((x % 360) + 360) % 360

    /** Agrippa's planetary numbers: the orders of the seven magic squares (Three Books of Occult Philosophy II.22). */
    val ORDER = mapOf("Saturn" to 3, "Jupiter" to 4, "Mars" to 5, "Sun" to 6, "Venus" to 7, "Mercury" to 8, "Moon" to 9)

    /** Step k for the star polygon {n/k} drawn on a planet medallion: a plain polygon for 3 and 4, else the
     *  usual star (pentagram {5/2}, hexagram {6/2}, heptagram {7/3}, octagram {8/3}, enneagram {9/4}). A modern design choice. */
    fun starStep(n: Int): Int = when (n) { 5, 6 -> 2; 7, 8 -> 3; 9 -> 4; else -> 1 }

    private fun gcd(a: Int, b: Int): Int = if (b == 0) a else gcd(b, a % b)

    /** The closed vertex cycles of {n/k}: one cycle for a true star, gcd(n,k) cycles for a compound such as the hexagram. */
    fun starCycles(n: Int, k: Int): List<List<Int>> {
        val g = gcd(n, k); val len = n / g
        val out = ArrayList<List<Int>>()
        for (j in 0 until g) { val c = ArrayList<Int>(); for (i in 0 until len) c.add((j + i * k) % n); out.add(c) }
        return out
    }

    /** Ecliptic longitude to screen angle with the rising degree at the left (east), signs running counter-clockwise, as on a chart. */
    fun eclipticAngle(lon: Double, asc: Double): Double = norm(180.0 + (lon - asc))

    /**
     * Screen angle of a moment on the dial of unequal hours: sunrise at the left horizon, the twelve day hours across the top
     * to sunset at the right, the twelve night hours across the bottom back to the next sunrise.
     * [hours] are the 24 planetary hours from sunrise; returns null outside them.
     */
    fun hourAngle(t: ZonedDateTime, hours: List<PlanetaryHour>): Double? {
        if (hours.size < 24) return null
        val rise = hours[0].start; val set = hours[12].start; val next = hours[23].end
        if (t.isBefore(rise) || !t.isBefore(next)) return null
        return if (t.isBefore(set)) {
            val f = (t.toEpochSecond() - rise.toEpochSecond()).toDouble() / (set.toEpochSecond() - rise.toEpochSecond())
            180.0 - 180.0 * f
        } else {
            val f = (t.toEpochSecond() - set.toEpochSecond()).toDouble() / (next.toEpochSecond() - set.toEpochSecond())
            norm(-180.0 * f)
        }
    }

    /** Start and sweep (degrees, negative = clockwise) of each hour's segment on the dial of unequal hours. */
    fun hourArcs(hours: List<PlanetaryHour>): List<Pair<Double, Double>> {
        if (hours.size < 24) return emptyList()
        return hours.take(24).map { h ->
            val a = hourAngle(h.start, hours) ?: 0.0
            val b = if (h.index == 23 || h === hours[23]) 180.0 else (hourAngle(h.end, hours) ?: 0.0)
            var sweep = b - a; if (sweep > 0) sweep -= 360.0
            a to sweep
        }
    }

    /** Illuminated fraction of the Moon's disc from the Sun-Moon elongation (degrees, 0-360). */
    fun litFraction(elongation: Double): Double = (1.0 - Math.cos(Math.toRadians(elongation))) / 2.0

    /** Spread planets that sit within [minGap] degrees of each other onto inner rings: returns ring index (0 = outer) per name. */
    fun rings(lons: Map<String, Double>, minGap: Double = 7.0): Map<String, Int> {
        val sorted = lons.entries.sortedBy { norm(it.value) }
        val out = LinkedHashMap<String, Int>(); var prevLon = -1000.0; var ring = 0
        for (e in sorted) {
            val l = norm(e.value)
            ring = if (l - prevLon < minGap) (ring + 1) % 3 else 0
            out[e.key] = ring; prevLon = l
        }
        return out
    }

    /** One line that says, in words, everything the instrument shows (for TalkBack and as the plain-text alternative). */
    fun describe(lons: Map<String, Double>, asc: Double, hourRuler: String, phase: String, lit: Int): String {
        fun at(l: Double) = Houses.fmt(l)
        val planets = CHALDEAN.filter { it in lons }.joinToString("; ") { "$it ${at(lons.getValue(it))}" }
        return "Rising degree ${at(asc)}. Hour of $hourRuler. Moon $phase, $lit% lit. $planets."
    }
}
