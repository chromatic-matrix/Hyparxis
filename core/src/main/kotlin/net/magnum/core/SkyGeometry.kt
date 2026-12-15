package net.magnum.core

import kotlin.math.abs

/**
 * Calculated sky geometry for the interactive instruments (no symbolism here): major aspects between bodies from their
 * longitudes, with Ptolemaic aspect angles and moiety-free fixed orbs (conjunction/opposition 8°, trine/square 7°,
 * sextile 5°); sign-and-degree formatting; and retrograde from the change in longitude over a time step. Pure, unit-tested.
 */
object SkyGeometry {
    data class Hit(val a: String, val b: String, val aspect: String, val angle: Double, val orb: Double)
    private val ASPECTS = listOf(Triple("conjunct", 0.0, 8.0), Triple("sextile", 60.0, 5.0), Triple("square", 90.0, 7.0), Triple("trine", 120.0, 7.0), Triple("opposite", 180.0, 8.0))
    val SIGNS = net.magnum.core.SIGNS

    fun separation(x: Double, y: Double): Double { val d = abs(((x - y) % 360.0 + 360.0) % 360.0); return if (d > 180.0) 360.0 - d else d }

    fun aspects(lon: Map<String, Double>): List<Hit> {
        val names = lon.keys.toList(); val out = mutableListOf<Hit>()
        for (i in names.indices) for (j in i + 1 until names.size) {
            val s = separation(lon.getValue(names[i]), lon.getValue(names[j]))
            ASPECTS.map { (n, ang, orb) -> Triple(n, ang, abs(s - ang)) to orb }.filter { it.first.third <= it.second }.minByOrNull { it.first.third }
                ?.let { (t, _) -> out += Hit(names[i], names[j], t.first, t.second, t.third) }
        }
        return out.sortedBy { it.orb }
    }

    /** "22°05′ Leo". */
    fun format(lon: Double): String { val l = ((lon % 360.0) + 360.0) % 360.0; val d = (l % 30.0); val deg = d.toInt(); val min = ((d - deg) * 60).toInt()
        return "%d°%02d′ %s".format(deg, min, SIGNS[(l / 30.0).toInt() % 12]) }

    /** Signed daily motion in degrees from two longitudes [hours] apart (handles the 360° wrap). Negative = retrograde. */
    fun dailyMotion(before: Double, after: Double, hours: Double): Double { var d = after - before; if (d > 180) d -= 360; if (d < -180) d += 360; return d * 24.0 / hours }
}
