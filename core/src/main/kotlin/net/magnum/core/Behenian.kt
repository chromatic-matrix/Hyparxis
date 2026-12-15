package net.magnum.core

import java.time.ZonedDateTime

/**
 * Live places of the fifteen Behenian stars. Base: the tropical positions the Purdue translator of Agrippa gives as of March 2021
 * (your copy, pdf p. 835). Moved forward by general precession, 50.29 arcseconds a year; proper motion is ignored (at most a few
 * arcseconds a year), so the result is good to about a minute of arc for decades either side of 2021.
 */
object Behenian {
    const val EPOCH = 2021.2
    const val PRECESSION_DEG_PER_YEAR = 50.29 / 3600.0
    fun decimalYear(z: ZonedDateTime): Double = z.year + (z.dayOfYear - 1) / (if (z.toLocalDate().isLeapYear) 366.0 else 365.0)
    fun longitude(lon2021: Double, z: ZonedDateTime): Double = ((lon2021 + (decimalYear(z) - EPOCH) * PRECESSION_DEG_PER_YEAR) % 360 + 360) % 360
    /** Signed shortest arc from a to b, in degrees (-180..180). */
    fun arc(a: Double, b: Double): Double = ((b - a + 540) % 360) - 180
    /** Next moment after [from] when a body's longitude (given by [lon]) reaches the star, searching [days] ahead; null if none. */
    fun nextConjunction(lon: (ZonedDateTime) -> Double, starLon: Double, from: ZonedDateTime, days: Int = 400, stepHours: Long = 6): ZonedDateTime? {
        var a = from; var da = arc(starLon, lon(a)); val end = from.plusDays(days.toLong())
        while (a.isBefore(end)) {
            val b = a.plusHours(stepHours); val db = arc(starLon, lon(b))
            if (da < 0 && db >= 0 && db - da < 90) {            // crossed the star going forward (not a wrap of the arc)
                var lo = a; var hi = b
                repeat(20) { val mid = lo.plusSeconds(java.time.Duration.between(lo, hi).seconds / 2); if (arc(starLon, lon(mid)) < 0) lo = mid else hi = mid }
                return hi
            }
            a = b; da = db
        }
        return null
    }
    /** "26° Taurus 31'" style label. */
    fun label(lon: Double): String {
        val s = listOf("Aries","Taurus","Gemini","Cancer","Leo","Virgo","Libra","Scorpio","Sagittarius","Capricorn","Aquarius","Pisces")
        val x = (lon % 360 + 360) % 360; val d = (x % 30).toInt(); var m = Math.round(((x % 30) - d) * 60).toInt(); var dd = d
        if (m == 60) { m = 0; dd += 1 }
        return "$dd° ${s[(x / 30).toInt()]} ${"%02d".format(m)}'"
    }
}
