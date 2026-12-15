package net.magnum.core

import kotlin.math.abs

/**
 * Solar arc directions (astrology roadmap, 13 Dec 2026): every natal point is moved forward by the arc the secondary-progressed Sun has
 * travelled since birth (a day for a year), and the directed points are compared with the natal ones. Orb 1°, about a year either side.
 */
object SolarArc {
    data class Hit(val directed: String, val aspect: String, val natal: String, val orb: Double, val applying: Boolean)
    private val ASPECTS = listOf(0.0 to "conjunct", 45.0 to "semi-square", 90.0 to "square", 135.0 to "sesquiquadrate", 180.0 to "opposite", 60.0 to "sextile", 120.0 to "trine")
    private fun norm(x: Double) = ((x % 360) + 360) % 360
    private fun sep(a: Double, b: Double) = abs(((a - b + 540) % 360) - 180)
    /** Arc = progressed Sun minus natal Sun; [progressedSun] is the Sun's longitude at birth + age-in-years days. */
    fun arc(natalSun: Double, progressedSun: Double) = norm(progressedSun - natalSun)
    fun directed(natal: Map<String, Double>, arc: Double) = natal.mapValues { norm(it.value + arc) }
    /** Directed-to-natal aspects within [orb]; applying when the directed point has not yet reached exactness (arc grows about 1° a year). */
    fun hits(natal: Map<String, Double>, arc: Double, orb: Double = 1.0): List<Hit> = buildList {
        for ((d, dl0) in natal) { val dl = norm(dl0 + arc)
            for ((n, nl) in natal) { if (n == d) continue
                for ((ang, name) in ASPECTS) { val o = abs(sep(dl, nl) - ang)
                    if (o <= orb) add(Hit(d, name, n, o, abs(sep(norm(dl + 0.1), nl) - ang) < o)) } } } }.sortedBy { it.orb }
}
