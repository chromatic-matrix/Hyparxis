package net.magnum.core

import java.time.ZonedDateTime
import kotlin.math.abs

/**
 * Timing for image (talisman) magic from the mined books.
 *
 *  - Thabit ibn Qurra, De Imaginibus (Greer and Warnock tr., record PLM-0009): the paired-image ascendant (the second image is
 *    made when the sign on the relationship's house of the first chart rises), commanding and obeying signs, and the planetary
 *    windows for carving each part of the mold (pp. 26-30, 35-37).
 *  - The "Perfect Nature" working (Picatrix, as Warnock gives it in The Celestial Way, record PLM-0036): the Moon between
 *    0°01' and 0°59' Aries.
 * Tropical zodiac; combustion within 9° (the owner's Hellenistic default); aspects within 8° unless stated.
 */
object ImageMagic {
    private fun n(x: Double) = ((x % 360) + 360) % 360
    private fun sep(a: Double, b: Double) = abs(((b - a + 540) % 360) - 180)
    fun sign(l: Double) = (n(l) / 30).toInt()

    /** Commanding (Aries to Virgo) or obeying (Libra to Pisces), as the commentary corrects the text (pp. 29-30). */
    fun commanding(sign: Int) = sign in 0..5
    /** Northern hemisphere: short ascension Capricorn to Gemini, long ascension Cancer to Sagittarius. */
    fun shortAscension(sign: Int) = sign in listOf(9, 10, 11, 0, 1, 2)

    /** Relationship → house of the first chart whose sign rises for the second image (pp. 26-30, 42, 46-50). */
    val RELATION = listOf("King or employer" to 10, "Father" to 4, "Child" to 5, "Spouse or lover" to 7, "Partner, open enemy or thief" to 7,
        "Friend" to 11, "Sibling or cousin" to 3, "Servant or animal" to 12)

    /** The next moments (after [from]) when [sign] begins to rise at [place], up to [count]. Steps of 4 minutes, refined to the minute. */
    fun nextRisings(sign: Int, from: ZonedDateTime, place: Place, count: Int = 3): List<ZonedDateTime> {
        val eng = AstroEngine(place); val out = mutableListOf<ZonedDateTime>()
        fun ascSign(z: ZonedDateTime) = sign(Angles.ascMc(eng, z, place.lat, place.lon).first)
        var t = from; var prev = ascSign(t); var guard = 0
        while (out.size < count && guard++ < 4000) {
            val nx = t.plusMinutes(4); val s = ascSign(nx)
            if (s == sign && prev != sign) out += (1..4).map { t.plusMinutes(it.toLong()) }.first { ascSign(it) == sign }
            prev = s; t = nx
        }
        return out
    }

    data class Part(val part: String, val rule: String)
    val PARTS = listOf(Part("Head", "the North Node in the rising sign"), Part("Body", "the Moon in the rising sign, waxing, aspecting a benefic"),
        Part("Chest", "Jupiter in the rising sign"), Part("Belly", "Venus in the rising sign"), Part("Loins", "the Sun in the rising sign, dignified"),
        Part("Legs", "Mercury in the rising sign, direct, not combust, dignified"), Part("Feet", "the Moon in the rising sign, aspecting Venus"))

    private val ASPECTS = listOf(0.0, 60.0, 90.0, 120.0, 180.0)
    private fun aspects(a: Double, b: Double, orb: Double = 8.0) = ASPECTS.any { abs(sep(a, b) - it) <= orb }

    /** Whether the carving condition for [part] holds at [z]. */
    fun partHolds(part: String, eng: AstroEngine, z: ZonedDateTime): Boolean {
        val t = eng.time(z); val asc = sign(Angles.ascMc(eng, z, eng.place.lat, eng.place.lon).first)
        fun lon(b: String) = eng.longitude(b, t)
        val moon = lon("Moon"); val sun = lon("Sun")
        return when (part) {
            "Head" -> sign(Angles.meanNode(eng, z)) == asc
            "Body" -> sign(moon) == asc && n(moon - sun) < 180 && (aspects(moon, lon("Jupiter")) || aspects(moon, lon("Venus")))
            "Chest" -> sign(lon("Jupiter")) == asc
            "Belly" -> sign(lon("Venus")) == asc
            "Loins" -> sign(sun) == asc && sign(sun) in listOf(4, 0)                         // Leo (domicile) or Aries (exaltation)
            "Legs" -> { val m = lon("Mercury"); val m2 = eng.longitude("Mercury", eng.time(z.plusHours(6)))
                sign(m) == asc && n(m2 - m) < 180 && sep(m, sun) > 9 && sign(m) in listOf(2, 5) }   // Gemini or Virgo (domicile; Virgo also exaltation)
            "Feet" -> sign(moon) == asc && aspects(moon, lon("Venus"))
            else -> false
        }
    }

    /** First window (start, end) for each part in the next [days] days, in 10-minute steps. */
    fun moldWindows(from: ZonedDateTime, place: Place, days: Int = 30): Map<String, Pair<ZonedDateTime, ZonedDateTime>?> {
        val eng = AstroEngine(place)
        return PARTS.associate { p -> var t = from; val end = from.plusDays(days.toLong()); var found: Pair<ZonedDateTime, ZonedDateTime>? = null
            while (t.isBefore(end) && found == null) { if (partHolds(p.part, eng, t)) { var e = t; while (partHolds(p.part, eng, e.plusMinutes(10)) && e.isBefore(t.plusHours(6))) e = e.plusMinutes(10); found = t to e.plusMinutes(10) }; t = t.plusMinutes(10) }
            p.part to found }
    }

    /** Moon between 0°01' and 0°59' Aries: the next [count] windows from [from] (Perfect Nature, Picatrix via Warnock). */
    fun perfectNature(from: ZonedDateTime, count: Int = 3): List<Pair<ZonedDateTime, ZonedDateTime>> {
        val eng = AstroEngine(Place("", 0.0, 0.0, from.zone)); val out = mutableListOf<Pair<ZonedDateTime, ZonedDateTime>>()
        fun moon(z: ZonedDateTime) = n(eng.longitude("Moon", eng.time(z)))
        fun cross(lo: ZonedDateTime, hi: ZonedDateTime, target: Double): ZonedDateTime { var a = lo; var b = hi
            while (java.time.Duration.between(a, b).seconds > 30) { val m = a.plusSeconds(java.time.Duration.between(a, b).seconds / 2); if (AstroToolkit.diff(moon(m), target) < 0) a = m else b = m }; return b }
        var t = from; var guard = 0
        while (out.size < count && guard++ < 2000) {
            val nx = t.plusHours(6); val a = moon(t); val b = moon(nx)
            if (AstroToolkit.diff(a, 1.0 / 60) < 0 && AstroToolkit.diff(b, 1.0 / 60) >= 0 && abs(AstroToolkit.diff(b, a)) < 30) {
                val s = cross(t, nx, 1.0 / 60); out += s to cross(s, s.plusHours(4), 59.0 / 60) }
            t = nx
        }
        return out
    }
}
