package net.magnum.core

import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.geoMoonState
import io.github.cosinekitty.astronomy.rotationEqjEct
import kotlin.math.atan2

/**
 * The three points the owner's chart exports all call "Lilith" (owner's decision, 3 Dec 2026: show all three, each by its full name).
 *  - Mean Black Moon: the mean lunar apogee, Meeus, Astronomical Algorithms ch. 47 (mean perigee + 180°). The Swiss Ephemeris, which
 *    many chart sites use, applies its own correction to the mean apogee; the two differ by up to about 0.2°.
 *  - True (osculating) Black Moon: the apogee of the osculating ellipse of the Moon's geocentric orbit at the moment, from the
 *    Moon's position and velocity (Astronomy Engine) in the true ecliptic of date. It swings up to about 30° either side of the mean.
 *  - Asteroid 1181 Lilith: not computed here; it needs an asteroid ephemeris this app does not carry.
 */
object Lilith {
    private fun norm(x: Double) = ((x % 360) + 360) % 360
    /** Mean Black Moon longitude for a Time (TT centuries from J2000). */
    fun mean(t: Time): Double { val T = t.tt / 36525.0
        return norm(83.3532465 + 4069.0137287 * T - 0.0103200 * T * T - T * T * T / 80053.0 + T * T * T * T / 18999000.0 + 180.0) }

    /** Earth + Moon gravitational parameter in AU^3/day^2. */
    private val MU = 403503.2357 * 86400.0 * 86400.0 / Math.pow(149597870.7, 3.0)

    /** True (osculating) Black Moon longitude. */
    fun osculating(t: Time): Double {
        val s = rotationEqjEct(t).rotate(geoMoonState(t))
        val r = doubleArrayOf(s.x, s.y, s.z); val v = doubleArrayOf(s.vx, s.vy, s.vz)
        val rn = Math.sqrt(r.sumOf { it * it }); val v2 = v.sumOf { it * it }; val rv = r.indices.sumOf { r[it] * v[it] }
        val e = DoubleArray(3) { ((v2 - MU / rn) * r[it] - rv * v[it]) / MU }      // eccentricity vector: points to perigee
        return norm(Math.toDegrees(atan2(-e[1], -e[0])))                              // apogee, projected on the ecliptic
    }
}
