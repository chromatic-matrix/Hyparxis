package net.magnum.core

import io.github.cosinekitty.astronomy.Aberration
import io.github.cosinekitty.astronomy.Body
import io.github.cosinekitty.astronomy.EquatorEpoch
import io.github.cosinekitty.astronomy.Observer
import io.github.cosinekitty.astronomy.Refraction
import io.github.cosinekitty.astronomy.Spherical
import io.github.cosinekitty.astronomy.Time
import io.github.cosinekitty.astronomy.equator
import io.github.cosinekitty.astronomy.horizon
import io.github.cosinekitty.astronomy.rotationEctEqd
import io.github.cosinekitty.astronomy.rotationEqdHor
import java.time.ZonedDateTime

/**
 * The zodiac as it stands over a place at a moment: where each sign begins and where each planet is, as compass direction
 * (azimuth, degrees clockwise from true north) and height above the horizon (altitude, degrees; below the horizon is negative).
 * Tropical zodiac of date. No refraction is applied, so a body on the horizon line reads about half a degree low.
 * This is astronomy only: it says where things are, and reads nothing into it.
 */
object Sky {
    data class Point(val az: Double, val alt: Double)
    data class Planet(val name: String, val lon: Double, val az: Double, val alt: Double, val retrograde: Boolean)
    /** [cusps] are the beginnings of Aries to Pisces. The four angles are zodiac longitudes; their directions follow from [ecliptic]. */
    data class Angle(val name: String, val lon: Double, val az: Double, val alt: Double)
    data class Ring(val at: ZonedDateTime, val cusps: List<Point>, val planets: List<Planet>, val angles: List<Angle>) { fun angle(n: String) = angles.first { it.name == n } }

    private val BODIES = listOf("Sun" to Body.Sun, "Moon" to Body.Moon, "Mercury" to Body.Mercury, "Venus" to Body.Venus, "Mars" to Body.Mars, "Jupiter" to Body.Jupiter, "Saturn" to Body.Saturn)

    /** Direction and height of the point of the zodiac at longitude [lon] (ecliptic latitude 0). */
    fun ecliptic(lon: Double, t: Time, obs: Observer): Point {
        val v = Spherical(0.0, ((lon % 360.0) + 360.0) % 360.0, 1.0).toVector(t)
        val h = rotationEqdHor(t, obs).rotate(rotationEctEqd(t).rotate(v)).toHorizontal(Refraction.None)
        return Point(h.lon, h.lat)
    }

    /** The longitude between [a] and [b] (b after a, less than a degree apart) where [f] crosses zero, by halving. */
    private fun root(a: Double, b: Double, f: (Double) -> Double): Double { var lo = a; var hi = b; var flo = f(lo)
        repeat(30) { val mid = (lo + hi) / 2; val fm = f(mid); if ((flo < 0) == (fm < 0)) { lo = mid; flo = fm } else hi = mid }
        return (((lo + hi) / 2) % 360.0 + 360.0) % 360.0 }

    fun ring(place: Place, z: ZonedDateTime): Ring {
        val eng = AstroEngine(place); val t = eng.time(z); val obs = Observer(place.lat, place.lon, 0.0)
        val cusps = (0 until 12).map { ecliptic(it * 30.0, t, obs) }
        val planets = BODIES.map { (n, b) -> val eq = equator(b, t, obs, EquatorEpoch.OfDate, Aberration.Corrected); val h = horizon(t, obs, eq.ra, eq.dec, Refraction.None)
            val lon = eng.longitude(n, t); val later = eng.longitude(n, eng.time(z.plusHours(6)))
            Planet(n, lon, h.azimuth, h.altitude, n != "Sun" && n != "Moon" && ((later - lon + 540.0) % 360.0 - 180.0) < 0) }
        // The rising and setting degrees are where the zodiac cuts the horizon (east and west); the culminating degrees are where it cuts the meridian.
        var asc = 0.0; var dsc = 0.0; var mc = 0.0; var ic = 0.0; val step = 0.5
        fun alt(l: Double) = ecliptic(l, t, obs).alt
        fun east(l: Double) = Math.sin(Math.toRadians(ecliptic(l, t, obs).az))            // zero on the meridian, positive to the east
        var l = 0.0
        while (l < 360.0) { val a0 = alt(l); val a1 = alt(l + step)
            if ((a0 < 0) != (a1 < 0)) { val r = root(l, l + step, ::alt); if (east(r) > 0) asc = r else dsc = r }
            val e0 = east(l); val e1 = east(l + step)
            if ((e0 < 0) != (e1 < 0)) { val r = root(l, l + step, ::east); if (alt(r) > 0) mc = r else ic = r }
            l += step }
        return Ring(z, cusps, planets, listOf("ASC" to asc, "MC" to mc, "DSC" to dsc, "IC" to ic).map { (n, lon) -> ecliptic(lon, t, obs).let { Angle(n, lon, it.az, it.alt) } })
    }

    fun signDegree(lon: Double): String { val x = ((lon % 360.0) + 360.0) % 360.0; return "${(x % 30.0).toInt()}° ${SIGNS[(x / 30.0).toInt() % 12]}" }
}
