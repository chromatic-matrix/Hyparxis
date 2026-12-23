package net.magnum.core

import io.github.cosinekitty.astronomy.*
import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.math.floor

/**
 * What Clark's book tells how to find and the app used to leave out (owner, 23 Dec 2026): the dekan rising at dusk and the dekan hours of
 * the night (pp. 139-143), the sidereal season with its New and Full Moon (p. 154, checked against the book's own example of January 2002),
 * the heliacal rising of Sopdet at the owner's own place (pp. 124, 150) and eclipses (p. 126).
 *
 * The book's frame: Sirius stands at 19°15' of sidereal Gemini (p. 141) and the 36 dekans run from it in steps of ten degrees (Table 12).
 * So every sidereal place here is counted from Sirius itself, whose true place is computed for the day.
 */
object KemetSky {
    private const val SIRIUS_SIDEREAL = 79.25                    // 19°15' Gemini, p. 141
    /** Sun this far below the horizon as Sirius rises: 9°, the value that gives the book's 3 August 2000 for Egypt (p. 150); 8° and 10° give a day earlier and later. */
    const val ARCUS = 9.0
    private fun norm(x: Double) = ((x % 360) + 360) % 360
    private fun star() = defineStar(Body.Star2, 6.0 + 45.0 / 60 + 8.917 / 3600, -(16.0 + 42.0 / 60 + 58.02 / 3600), 8.6)   // Sirius, J2000

    /** Sirius's tropical longitude of date. */
    fun siriusLon(t: Time): Double { star(); return equatorialToEcliptic(geoVector(Body.Star2, t, Aberration.Corrected)).elon }
    /** The book's sidereal longitude of a tropical one. */
    fun sidereal(tropical: Double, t: Time): Double = norm(tropical - (siriusLon(t) - SIRIUS_SIDEREAL))
    /** Which of the 36 transit dekans (1 = Tepy a Sopdet, at Sirius) holds a tropical longitude. */
    fun dekanOf(tropical: Double, t: Time): Int = floor(norm(tropical - siriusLon(t)) / 10.0).toInt() + 1
    /** The degree of the zodiac on the eastern horizon. */
    fun rising(eng: AstroEngine, z: ZonedDateTime): Double = Houses.frame(eng, z).let { (ramc, eps) -> Houses.asc(ramc, eps, eng.place.lat) }

    data class Dusk(val dekan: Int, val sunset: ZonedDateTime, val since: LocalDate, val next: LocalDate)
    private fun atDusk(eng: AstroEngine, d: LocalDate): Int { val s = eng.sunEvent(d, false); return dekanOf(rising(eng, s), eng.time(s)) }
    /** The dekan rising as the Sun sets on [date], the evening it first did so and the evening the next one takes its place (the ten-day week, p. 140). */
    fun dusk(eng: AstroEngine, date: LocalDate): Dusk { val k = atDusk(eng, date); var a = date; var b = date
        for (i in 1..14) { if (atDusk(eng, date.minusDays(i.toLong())) != k) break; a = date.minusDays(i.toLong()) }
        for (i in 1..14) { b = date.plusDays(i.toLong()); if (atDusk(eng, b) != k) break }
        return Dusk(k, eng.sunEvent(date, false), a, b) }
    /** The dekans that rise between sunset on [date] and the next sunrise, each with the moment it begins to rise (the hours of the night, p. 140). */
    fun night(eng: AstroEngine, date: LocalDate): List<Pair<ZonedDateTime, Int>> { val a = eng.sunEvent(date, false); val b = eng.sunEvent(date.plusDays(1), true); val out = mutableListOf<Pair<ZonedDateTime, Int>>()
        var t = a; var k = dekanOf(rising(eng, t), eng.time(t)); out += a to k
        while (t.isBefore(b)) { val u = t.plusMinutes(2); val n = dekanOf(rising(eng, u), eng.time(u))
            if (n != k) { var lo = t; var hi = u; repeat(7) { val m = lo.plusSeconds(java.time.Duration.between(lo, hi).seconds / 2); if (dekanOf(rising(eng, m), eng.time(m)) == k) lo = m else hi = m }; if (hi.isBefore(b)) out += hi to n; k = n }
            t = u }
        return out }

    data class Season(val sign: Int, val start: ZonedDateTime, val end: ZonedDateTime, val newMoons: List<ZonedDateTime>, val fullMoons: List<ZonedDateTime>)
    private fun sunSid(eng: AstroEngine, z: ZonedDateTime): Double { val t = eng.time(z); return sidereal(eng.longitude("Sun", t), t) }
    private fun ingress(eng: AstroEngine, from: ZonedDateTime, forward: Boolean): ZonedDateTime { val sign = floor(sunSid(eng, from) / 30).toInt(); var a = from
        val step = if (forward) 1L else -1L
        repeat(40) { val b = a.plusDays(step); if (floor(sunSid(eng, b) / 30).toInt() != sign) { var lo = if (forward) a else b; var hi = if (forward) b else a
                repeat(18) { val m = lo.plusSeconds(java.time.Duration.between(lo, hi).seconds / 2); val inSign = floor(sunSid(eng, m) / 30).toInt() == sign; if (inSign == forward) lo = m else hi = m }; return hi }
            a = b }
        return a }
    /** The season of the sidereal sign the Sun is in, with every New and Full Moon that falls inside it (p. 154). */
    fun season(eng: AstroEngine, now: ZonedDateTime): Season { val s = ingress(eng, now, false); val e = ingress(eng, now, true)
        fun inside(phase: Double): List<ZonedDateTime> { val out = mutableListOf<ZonedDateTime>(); var t = s.minusHours(1); repeat(3) { val p = eng.nextPhase(t, phase); if (!p.isBefore(s) && p.isBefore(e)) out += p; t = p.plusDays(2) }; return out }
        return Season(floor(sunSid(eng, now) / 30).toInt().coerceIn(0, 11), s, e, inside(0.0), inside(180.0)) }
    /** The season that follows [s]. */
    fun after(eng: AstroEngine, s: Season): Season = season(eng, s.end.plusDays(2))

    /** The first morning of [year] on which Sirius rises with the Sun at least [arcus] degrees below the horizon; null where that never happens. */
    fun heliacal(place: Place, year: Int, arcus: Double = ARCUS): ZonedDateTime? { star(); val o = Observer(place.lat, place.lon, 0.0); val eng = AstroEngine(place)
        var day = LocalDate.of(year, if (place.lat >= 0) 6 else 12, 1); if (place.lat < 0) day = day.minusYears(1)
        repeat(200) { val r = searchAltitude(Body.Star2, o, Direction.Rise, eng.time(day.atStartOfDay(place.zone)), 1.0, 0.0)
            if (r != null) { val q = equator(Body.Sun, r, o, EquatorEpoch.OfDate, Aberration.Corrected); if (horizon(r, o, q.ra, q.dec, Refraction.None).altitude <= -arcus) return eng.zoned(r) }
            day = day.plusDays(1) }
        return null }

    data class Eclipse(val solar: Boolean, val kind: String, val peak: ZonedDateTime, val part: Double, val seenHere: Boolean, val altitude: Double)
    private fun alt(body: Body, t: Time, o: Observer): Double { val q = equator(body, t, o, EquatorEpoch.OfDate, Aberration.Corrected); return horizon(t, o, q.ra, q.dec, Refraction.Normal).altitude }
    /** The next eclipses of Moon and Sun after [now]: the next lunar ones, the next solar one seen from this place, and the next solar one anywhere. */
    fun eclipses(eng: AstroEngine, now: ZonedDateTime, lunar: Int = 2): List<Eclipse> { val o = Observer(eng.place.lat, eng.place.lon, 0.0); val out = mutableListOf<Eclipse>()
        var l = searchLunarEclipse(eng.time(now)); repeat(lunar) { val a = alt(Body.Moon, l.peak, o); out += Eclipse(false, l.kind.name.lowercase(), eng.zoned(l.peak), l.obscuration, a > 0, a); l = nextLunarEclipse(l.peak) }
        val g = searchGlobalSolarEclipse(eng.time(now)); val here = searchLocalSolarEclipse(eng.time(now), o)
        val ga = alt(Body.Sun, g.peak, o); val sameAsHere = kotlin.math.abs(here.peak.time.ut - g.peak.ut) < 0.5
        out += Eclipse(true, g.kind.name.lowercase(), eng.zoned(g.peak), g.obscuration, sameAsHere && here.peak.altitude > 0, ga)
        if (!sameAsHere) out += Eclipse(true, here.kind.name.lowercase(), eng.zoned(here.peak.time), here.obscuration, here.peak.altitude > 0, here.peak.altitude)
        return out.sortedBy { it.peak } }
    /** True while an eclipse is under way within [hours] of its greatest moment. */
    fun eclipseNow(list: List<Eclipse>, now: ZonedDateTime, hours: Long = 3): Eclipse? = list.firstOrNull { kotlin.math.abs(java.time.Duration.between(it.peak, now).toMinutes()) <= hours * 60 }
}
