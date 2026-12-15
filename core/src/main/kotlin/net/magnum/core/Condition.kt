package net.magnum.core

import java.time.LocalDate
import java.time.ZonedDateTime
import kotlin.math.abs

/**
 * Planetary condition by sect and by solar phase, as Demetra George sets them out in Ancient Astrology in Theory and Practice,
 * vol. 1 (Rubedo 2019; the owner's copy, ARCHIVE-BOOK-PLM-0006): the rules a program can compute, never her letter grades,
 * which she makes by judgment. Each rule names its pages.
 *
 * Sect (pp. 106-140): chart sect by the Sun above or below the horizon; planet sect (Mercury by morning or evening); in sect or
 * contrary; the four benefic/malefic roles; rejoicing by hemisphere, by sign gender (Mars by sect, not gender), by solar phase.
 * Solar phase (pp. 287-326): elongation and side; under the beams (< 15°), combust (Hellenistic 9° or medieval 12°), extreme (3°),
 * in the heart (1° or 17'); acronychal visibility lost within 7.5° of the opposition; the chariot (own domicile, exaltation or bound);
 * phase (hidden, morning star, evening star, acronychal); daily motion against Table 20 (p. 296), a retrograde planet counting as slow
 * (p. 297); a station (dated in the chart's own time zone, to the hour) or a 15° phasis
 * crossing within seven days either side.
 */
object Condition {
    /** Table 20, p. 296: average daily motion, degrees (the book prints decimal arc-minutes). */
    val AVERAGE = mapOf("Moon" to 13 + 10.56 / 60, "Sun" to 59.16 / 60, "Mercury" to 59.0 / 60, "Venus" to 59.0 / 60, "Mars" to 31.444 / 60, "Jupiter" to 4.987 / 60, "Saturn" to 2.009 / 60)
    val PLANETS = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
    private val DIURNAL = setOf("Sun", "Jupiter", "Saturn"); private val SUPERIOR = setOf("Mars", "Jupiter", "Saturn")
    private val MASCULINE = setOf(0, 2, 4, 6, 8, 10)

    data class Station(val date: LocalDate, val turning: String)
    data class Phasis(val date: LocalDate, val kind: String)
    data class Row(
        val planet: String, val lon: Double, val sect: String, val sameAsChart: Boolean, val role: String?,
        val rejoiceHemisphere: Boolean?, val rejoiceSign: Boolean, val rejoicePhase: Boolean?,
        val elongation: Double?, val side: String?, val visibility: String?, val chariot: Boolean?, val phase: String?,
        val motion: Double, val ratio: Double, val swift: Boolean, val retrograde: Boolean, val station: Station?, val phasis: Phasis?)
    data class Chart(val at: ZonedDateTime, val asc: Double, val day: Boolean, val rows: List<Row>, val moonElongation: Double, val moonPhase8: String, val medieval: Boolean)

    private fun norm(x: Double) = ((x % 360) + 360) % 360
    private fun sep(a: Double, b: Double) = abs(((a - b + 540) % 360) - 180)
    /** Above the horizon: the half of the zodiac from the Descendant through the Midheaven to the Ascendant (p. 106). */
    fun above(lon: Double, asc: Double) = norm(lon - asc) >= 180.0
    /** Morning star: the planet is behind the Sun in the zodiac, so it rises before it (p. 109). */
    fun morning(planet: Double, sun: Double) = norm(sun - planet) in 0.0..180.0

    fun chart(eng: AstroEngine, at: ZonedDateTime, asc: Double, medieval: Boolean = false): Chart {
        fun lonAt(b: String, z: ZonedDateTime) = eng.longitude(b, eng.time(z))
        val L = PLANETS.associateWith { lonAt(it, at) }; val sun = L.getValue("Sun"); val day = above(sun, asc)
        fun motion(b: String, z: ZonedDateTime): Double { val a = lonAt(b, z.minusHours(12)); val c = lonAt(b, z.plusHours(12)); return ((c - a + 540) % 360) - 180 }
        val rows = PLANETS.map { p ->
            val lon = L.getValue(p); val s = sign(lon)
            val sect = when { p == "Mercury" -> if (morning(lon, sun)) "day" else "night"; p in DIURNAL -> "day"; else -> "night" }
            val same = (sect == "day") == day
            val role = when (p) { "Jupiter" -> if (day) "benefic of the sect" else "benefic contrary to the sect"; "Venus" -> if (day) "benefic contrary to the sect" else "benefic of the sect"
                "Saturn" -> if (day) "malefic of the sect" else "malefic contrary to the sect"; "Mars" -> if (day) "malefic contrary to the sect" else "malefic of the sect"; else -> null }
            val hem = if (p == "Sun") null else (above(lon, asc) == above(sun, asc)).let { if (sect == "day") it else !it }
            val sg = if (sect == "day") s in MASCULINE else s !in MASCULINE
            val m = motion(p, at); val avg = AVERAGE.getValue(p)
            val solar = p != "Sun" && p != "Moon"
            val e = if (p == "Sun") null else sep(lon, sun); val side = if (p == "Sun") null else if (morning(lon, sun)) "morning" else "evening"
            val phRejoice = when (p) { "Jupiter", "Saturn" -> side == "morning"; "Venus", "Mars" -> side == "evening"
                "Moon" -> norm(lon - sun) < 180.0 == day; else -> null }
            val vis = if (!solar) null else visibility(p, e!!, m < 0, medieval)
            val chariot = if (!solar) null else (Talisman.dignity(p, lon).let { it == "domicile" || it == "exaltation" } || Dignities.boundLord(lon) == p)
            val phase = if (!solar) null else when { e!! < 15.0 -> "lying hidden"; p in SUPERIOR && m < 0 -> "acronychal"; else -> "$side star" }
            Row(p, lon, sect, same, role, hem, sg, phRejoice, e, side, vis, chariot, phase, m, abs(m) / avg, m > avg, m < 0,      // retrograde counts as slow (p. 297)
                if (solar) station(::motion, p, at) else null, if (solar) phasis(eng, p, at) else null)
        }
        val me = norm(L.getValue("Moon") - sun)
        return Chart(at, asc, day, rows, me, PHASES8[(me / 45).toInt() % 8], medieval)
    }
    val PHASES8 = listOf("New", "Crescent", "First quarter", "Gibbous", "Full", "Disseminating", "Last quarter", "Balsamic")
    private fun sign(l: Double) = (norm(l) / 30).toInt() % 12

    /** pp. 309-311 and Figure 40: grades by distance from the Sun. */
    fun visibility(p: String, e: Double, retro: Boolean, medieval: Boolean): String = when {
        e <= (if (medieval) 17.0 / 60 else 1.0) -> "in the heart of the Sun (protected)"
        e <= 3.0 -> "extreme combustion, under the beams, invisible"
        e <= (if (medieval) 12.0 else 9.0) -> "combust, under the beams, invisible"
        e < 15.0 -> "under the beams, invisible"
        p in SUPERIOR && e >= 172.5 -> "invisible at the opposition (curtailed passage)"
        else -> "visible"
    }

    /** The first change of direction within seven days either side, found to the hour (pp. 300-303). */
    private fun station(motion: (String, ZonedDateTime) -> Double, p: String, at: ZonedDateTime): Station? {
        val start = at.minusDays(7); var prev = motion(p, start); var t = start
        while (t.isBefore(at.plusDays(7))) {
            val n = t.plusHours(12); val m = motion(p, n)
            if ((prev < 0) != (m < 0)) {
                var lo = t; var hi = n
                repeat(8) { val mid = lo.plusMinutes(java.time.Duration.between(lo, hi).toMinutes() / 2); if ((motion(p, mid) < 0) == (prev < 0)) lo = mid else hi = mid }
                return Station(hi.toLocalDate(), if (prev > 0) "stations retrograde" else "stations direct")
            }
            prev = m; t = n
        }
        return null
    }
    /** A crossing of 15° from the Sun within seven days either side (pp. 321-326), named as the book names them. */
    fun phasis(eng: AstroEngine, p: String, at: ZonedDateTime): Phasis? {
        fun el(z: ZonedDateTime): Pair<Double, Boolean> { val t = eng.time(z); val l = eng.longitude(p, t); val s = eng.longitude("Sun", t); return sep(l, s) to morning(l, s) }
        val samples = (-14..14).map { k -> at.plusHours(12L * k).let { it to el(it) } }
        var best: Phasis? = null; var bestGap = Long.MAX_VALUE
        samples.zipWithNext().forEach { (a, b) ->
            if ((a.second.first < 15.0) != (b.second.first < 15.0)) {
                val rising = b.second.first > a.second.first; val mor = b.second.second
                val kind = if (p in SUPERIOR) (if (mor && rising) "heliacal rising" else if (!mor && !rising) "heliacal setting" else "crossing 15°")
                    else when { mor && rising -> "heliacal morning rising"; mor && !rising -> "morning setting"; !mor && rising -> "evening rising"; else -> "heliacal evening setting" }
                val gap = abs(java.time.Duration.between(at, b.first).toHours())
                if (gap < bestGap) { bestGap = gap; best = Phasis(b.first.toLocalDate(), kind) }
            }
        }
        return best
    }
}
