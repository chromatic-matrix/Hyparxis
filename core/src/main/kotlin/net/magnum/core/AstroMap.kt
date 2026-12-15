package net.magnum.core

import kotlin.math.*

/**
 * Astrocartography (astrology roadmap, 13 Dec 2026): for the birth moment, where on Earth each planet stood on an angle.
 * MC line: the meridian where the planet culminated (longitude = RA - Greenwich sidereal angle). IC line: opposite it.
 * Rising and setting lines: at each latitude, the longitudes where the planet was on the horizon (in mundo: by its own declination,
 * which is how the published maps are drawn). All inputs in degrees; east longitude positive.
 */
object AstroMap {
    private fun wrap(x: Double): Double { var v = ((x + 180) % 360 + 360) % 360 - 180; if (v == -180.0) v = 180.0; return v }
    fun mcLine(ra: Double, gst: Double) = wrap(ra - gst)
    fun icLine(ra: Double, gst: Double) = wrap(ra - gst + 180)
    /** Longitudes (rising, setting) at [lat], or null where the planet never rises or never sets there. */
    fun horizonLines(ra: Double, dec: Double, gst: Double, lat: Double): Pair<Double, Double>? {
        val c = -tan(Math.toRadians(lat)) * tan(Math.toRadians(dec)); if (abs(c) > 1) return null
        val h = Math.toDegrees(acos(c))                                   // semi-diurnal arc
        return wrap(ra - h - gst) to wrap(ra + h - gst) }
    data class Near(val planet: String, val angle: String, val degrees: Double, val km: Double)
    /** Lines passing within [orb]° of longitude of the place (measured along its parallel), nearest first. */
    fun near(points: Map<String, Pair<Double, Double>>, gst: Double, lat: Double, lon: Double, orb: Double = 6.0): List<Near> = buildList {
        val kmPerDeg = 111.32 * cos(Math.toRadians(lat))
        for ((p, rd) in points) { val (ra, dec) = rd
            val lines = buildList { add("Midheaven" to mcLine(ra, gst)); add("Lower heaven" to icLine(ra, gst))
                horizonLines(ra, dec, gst, lat)?.let { add("Ascendant" to it.first); add("Descendant" to it.second) } }
            for ((a, l) in lines) { val d = abs(wrap(l - lon)); if (d <= orb) add(Near(p, a, d, d * kmPerDeg)) } } }.sortedBy { it.degrees }
}
