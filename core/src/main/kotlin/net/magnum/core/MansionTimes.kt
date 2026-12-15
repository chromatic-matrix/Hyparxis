package net.magnum.core

import java.time.Duration
import java.time.ZonedDateTime

/**
 * When the Moon is next in a given lunar mansion, for talisman timing, in both zodiacs (owner's decision, 3 Dec 2026: show tropical
 * and Golden Dawn sidereal side by side, since Picatrix-derived sources such as Ashe's abridgement do not fix the zodiac).
 * Mansions are 28 equal divisions of 12°51′26″ from 0° Aries (tropical) or from 0° Aries sidereal (Regulus at 0° Leo).
 */
object MansionTimes {
    data class Window(val start: ZonedDateTime, val end: ZonedDateTime)
    fun index(eng: AstroEngine, z: ZonedDateTime, sidereal: Boolean): Int { val t = eng.time(z)
        val l = eng.longitude("Moon", t) - if (sidereal) eng.gdAyanamsa(t) else 0.0
        return (((l % 360 + 360) % 360) / (360.0 / 28)).toInt() + 1 }
    private fun edge(eng: AstroEngine, a0: ZonedDateTime, b0: ZonedDateTime, sid: Boolean, inside: (Int) -> Boolean): ZonedDateTime {
        var a = a0; var b = b0; val ia = inside(index(eng, a, sid))
        repeat(16) { val m = a.plusSeconds(Duration.between(a, b).seconds / 2); if (inside(index(eng, m, sid)) == ia) a = m else b = m }
        return b
    }
    /** The window containing [from] if the Moon is already in mansion [n], else the next one; searched up to 30 days ahead in 2-hour steps. */
    fun next(eng: AstroEngine, n: Int, from: ZonedDateTime, sidereal: Boolean): Window? {
        val inN = { i: Int -> i == n }
        var t = from; val limit = from.plusDays(30)
        if (inN(index(eng, t, sidereal))) {                                   // already inside: find where it began and ends
            var back = t; while (inN(index(eng, back.minusHours(2), sidereal))) back = back.minusHours(2)
            var fwd = t; while (inN(index(eng, fwd.plusHours(2), sidereal))) fwd = fwd.plusHours(2)
            return Window(edge(eng, back.minusHours(2), back, sidereal, inN), edge(eng, fwd, fwd.plusHours(2), sidereal, inN))
        }
        while (t.isBefore(limit)) { val u = t.plusHours(2)
            if (inN(index(eng, u, sidereal))) { val s = edge(eng, t, u, sidereal, inN); var e = u; while (inN(index(eng, e.plusHours(2), sidereal))) e = e.plusHours(2)
                return Window(s, edge(eng, e, e.plusHours(2), sidereal, inN)) }
            t = u }
        return null
    }
}
