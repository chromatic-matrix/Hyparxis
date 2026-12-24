package net.magnum.core

import io.github.cosinekitty.astronomy.*
import java.time.ZonedDateTime
import kotlin.math.*

/**
 * Parans as Brady's Book of Fixed Stars defines them (pdf 41-46, 59-61, 66-79): through the whole day of birth at the birth place, a star and a planet are in
 * paran when each stands on one of the four angles (rising, culminating, setting, nadir) at the same moment; they need not be on the same angle. Sun to Saturn only.
 * Her orb is 30 minutes of arc; the book does not say how it is measured. The app takes it as 30' of the sky's turning, which is two minutes of time, and lists
 * contacts out to four minutes separately as near ones.
 * The app's own choices, each stated on the screen: the day is the calendar day at the birth place, midnight to midnight; the horizon is the true horizon with no
 * refraction, taken at the centre of the body; planets are placed as seen from the birth place; a star's place is its J2000 catalogue place turned to the date
 * with its proper motion applied. A star that never rises or never sets at the latitude has only its two meridian angles (the book leaves its rising and setting undefined).
 * Tested against her own lists for three charts (ParansTest), and checked against a second reckoning made with a different astronomy library and method
 * (tools/stars/check_parans.py): the two agree to a tenth of a minute at five places from the Arctic to the equator and the south.
 * The true horizon is not a guess: with a refracted horizon only 7 of her 29 printed contacts fall within her orb; with the true horizon 24 do.
 */
object Parans {
    enum class Angle(val of: String, val past: String) { RISE("rising", "rose"), CULM("culminating", "culminated"), SET("setting", "set"), NADIR("on the nadir", "was on the nadir") }
    data class Event(val angle: Angle, val minute: Double)
    data class Paran(val star: String, val starAngle: Angle, val planet: String, val planetAngle: Angle, val apart: Double, val minute: Double) { val exact get() = apart <= ORB_MINUTES }
    const val ORB_MINUTES = 2.0
    const val NEAR_MINUTES = 4.0
    private fun wrap(h: Double) = ((h + 12.0) % 24.0 + 24.0) % 24.0 - 12.0   // hour angle in -12..12 hours

    /** Crossings of the horizon and the meridian from samples one minute apart. [sample] gives hour angle (hours, -12..12) and altitude (degrees). */
    private fun events(sample: (Int) -> Pair<Double, Double>): List<Event> { val out = ArrayList<Event>(); var prev = sample(0)
        for (m in 1..1440) { val cur = sample(m); val (pH, pA) = prev; val (h, a) = cur
            if ((pA < 0) != (a < 0)) out += Event(if (a > pA) Angle.RISE else Angle.SET, m - 1 + pA / (pA - a))
            if (pH < 0 && h >= 0 && h - pH < 6) out += Event(Angle.CULM, m - 1 + (-pH) / (h - pH))
            if (pH - h > 12) out += Event(Angle.NADIR, m - 1 + (12.0 - pH) / ((h + 24.0) - pH))
            prev = cur }
        return out }
    private fun altitude(latDeg: Double, decDeg: Double, hourAngle: Double): Double { val la = Math.toRadians(latDeg); val de = Math.toRadians(decDeg); val h = Math.toRadians(hourAngle * 15)
        return Math.toDegrees(asin(sin(la) * sin(de) + cos(la) * cos(de) * cos(h))) }

    private class Day(dayStart: ZonedDateTime, val lat: Double, val lon: Double) {
        val obs = Observer(lat, lon, 0.0); val t0 = dayStart.toInstant().toEpochMilli()
        fun time(m: Int) = Time.fromMillisecondsSince1970(t0 + m * 60_000L)
        val lst = DoubleArray(1441) { siderealTime(time(it)) + lon / 15.0 }
        val rot = rotationEqjEqd(time(720)); val years = time(720).ut / 365.25   // years since J2000, for proper motion
        /** The star's four crossings in the day: its J2000 place carried forward by its proper motion and turned to the equator of the date. */
        fun star(s: BradyStars.Star): List<Event>? { val ra0 = s.ra2000 ?: return null; val dec0 = s.dec2000 ?: return null
            val dec = dec0 + s.pmDec / 3_600_000.0 * years; val ra = ra0 + s.pmRa / 3_600_000.0 / 15.0 / cos(Math.toRadians(dec0)) * years
            val r = Math.toRadians(ra * 15); val d = Math.toRadians(dec); val v = rot.rotate(Vector(cos(d) * cos(r), cos(d) * sin(r), sin(d), time(720)))
            val raD = ((Math.toDegrees(atan2(v.y, v.x)) / 15.0) % 24.0 + 24.0) % 24.0; val decD = Math.toDegrees(asin(v.z / sqrt(v.x * v.x + v.y * v.y + v.z * v.z)))
            return events { m -> val h = wrap(lst[m] - raD); h to altitude(lat, decD, h) } }
        fun planet(b: Body) = events { m -> val e = equator(b, time(m), obs, EquatorEpoch.OfDate, Aberration.Corrected); val h = wrap(lst[m] - e.ra); h to altitude(lat, e.dec, h) }
    }
    private val BODIES = listOf("Sun" to Body.Sun, "Moon" to Body.Moon, "Mercury" to Body.Mercury, "Venus" to Body.Venus, "Mars" to Body.Mars, "Jupiter" to Body.Jupiter, "Saturn" to Body.Saturn)

    /** Every paran of the calendar day that begins at [dayStart] (local midnight at the place), within [NEAR_MINUTES]. */
    fun find(dayStart: ZonedDateTime, lat: Double, lon: Double, stars: List<BradyStars.Star>): List<Paran> { val day = Day(dayStart, lat, lon)
        val planetEvents = BODIES.map { (name, b) -> name to day.planet(b) }; val out = ArrayList<Paran>()
        for (s in stars) { val se = day.star(s) ?: continue
            for (e in se) for ((p, pe) in planetEvents) for (q in pe) { val apart = abs(e.minute - q.minute); if (apart <= NEAR_MINUTES) out += Paran(s.name, e.angle, p, q.angle, apart, q.minute) } }
        return out.sortedWith(compareBy<Paran> { it.starAngle.ordinal }.thenBy { it.apart })
    }
    /** Stars standing on an angle at one moment, [minute] of the day, within the orb: the book flags a star on an angle at the birth moment as active through the whole life (pdf 59-60, 66). */
    fun onAngles(dayStart: ZonedDateTime, lat: Double, lon: Double, stars: List<BradyStars.Star>, minute: Double): List<Triple<String, Angle, Double>> { val day = Day(dayStart, lat, lon)
        return stars.flatMap { s -> day.star(s).orEmpty().filter { abs(it.minute - minute) <= ORB_MINUTES }.map { Triple(s.name, it.angle, abs(it.minute - minute)) } }.sortedBy { it.third } }
    /** How the book times a star's part in a life by the STAR's angle (pdf 65-71, 78). */
    fun season(a: Angle) = when (a) { Angle.RISE -> "the early years, and it can last the whole life"; Angle.CULM -> "the middle years: career and public standing"; Angle.SET -> "the later years"; Angle.NADIR -> "old age, the life's work and what is remembered" }
}
