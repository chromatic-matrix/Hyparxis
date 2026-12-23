package net.magnum.core

import java.time.Duration
import java.time.ZonedDateTime
import kotlin.math.abs

/**
 * Times in a life that the books say how to find from the birth chart alone.
 *  - Planetary returns: the transiting planet comes back to its natal place (New Dictionary of Astrology p. 55; Astrology and
 *    Shadow Work p. 57 for Saturn's, p. 231 for the Nodes').
 *  - Activation ages: a planet matures at its minor years and at a third, a half and two thirds of them (George, Ancient
 *    Astrology in Theory and Practice, pp. 341-343).
 *  - The age at which a planet retrograde at birth turns direct, a day for a year (George p. 300).
 *  - Monthly profection: one sign a year and 2°30' a month (New Dictionary of Astrology p. 49).
 *  - The Moon's third, seventh and fortieth days (George pp. 402-403), the prenatal lunation (pp. 405-407), and the test for a
 *    birth near an eclipse (pp. 386-390).
 * The node here is the mean node. These are the books' rules worked out; what they are held to mean is each book's own teaching.
 */
object LifeTimes {
    val MINOR = linkedMapOf("Saturn" to 30, "Jupiter" to 12, "Mars" to 15, "Sun" to 19, "Venus" to 8, "Mercury" to 20, "Moon" to 25)
    const val YEAR = 365.2422
    private fun n(x: Double) = ((x % 360) + 360) % 360
    private fun wrap(x: Double) = n(x + 180) - 180

    /** Mean longitude of the Moon's north node (Meeus, Astronomical Algorithms, ch. 47). */
    fun meanNode(eng: AstroEngine, z: ZonedDateTime): Double { val t = eng.time(z).tt / 36525.0; return n(125.0445479 - 1934.1362891 * t + 0.0020754 * t * t + t * t * t / 467441.0) }
    fun lon(eng: AstroEngine, body: String, z: ZonedDateTime) = if (body == "North Node") meanNode(eng, z) else eng.longitude(body, eng.time(z))

    data class Return(val body: String, val at: ZonedDateTime, val age: Double, val pass: Int, val passes: Int)
    /** Every moment from [from] to [to] at which [body] stands on its natal longitude again. Passes that belong to one return (direct, retrograde, direct) are numbered together. */
    fun returns(eng: AstroEngine, birth: ZonedDateTime, body: String, from: ZonedDateTime, to: ZonedDateTime): List<Return> {
        val natal = lon(eng, body, birth); val step = if (body in setOf("Moon")) Duration.ofHours(6) else if (body in setOf("Sun", "Mercury", "Venus", "Mars")) Duration.ofHours(24) else Duration.ofHours(72)
        fun f(z: ZonedDateTime) = wrap(lon(eng, body, z) - natal)
        val hits = ArrayList<ZonedDateTime>(); var a = from; var fa = f(a)
        while (a.isBefore(to)) { val b = a.plus(step); val fb = f(b)
            if (fa * fb <= 0 && abs(fa) < 30 && abs(fb) < 30 && Duration.between(birth, b).toHours() > 24) { var lo = a; var hi = b; var flo = fa
                repeat(24) { val mid = lo.plus(Duration.between(lo, hi).dividedBy(2)); val fm = f(mid); if (flo * fm <= 0) hi = mid else { lo = mid; flo = fm } }; hits += hi }
            a = b; fa = fb }
        val gapDays = when (body) { "Jupiter" -> 400L; "Saturn" -> 500L; "Mars" -> 300L; else -> 150L }
        val groups = ArrayList<MutableList<ZonedDateTime>>(); for (h in hits) { if (groups.isNotEmpty() && Duration.between(groups.last().first(), h).toDays() < gapDays) groups.last() += h else groups += mutableListOf(h) }
        return groups.flatMap { g -> g.mapIndexed { i, h -> Return(body, h, Duration.between(birth, h).toHours() / 24.0 / YEAR, i + 1, g.size) } }
    }

    data class Activation(val planet: String, val part: String, val age: Double, val at: ZonedDateTime)
    /** The ages at which each planet's minor years, and their third, half and two thirds, are completed, with the repeats of the full period up to [untilAge]. */
    fun activations(birth: ZonedDateTime, untilAge: Double = 90.0): List<Activation> = MINOR.flatMap { (p, y) ->
        val first = listOf("a third" to y / 3.0, "a half" to y / 2.0, "two thirds" to y * 2 / 3.0, "the full $y years" to y.toDouble())
        val more = generateSequence(2) { it + 1 }.map { "the period $it times over" to y * it.toDouble() }.takeWhile { it.second <= untilAge }.toList()
        (first + more).map { (l, a) -> Activation(p, l, a, birth.plusSeconds((a * YEAR * 86400).toLong())) } }.sortedBy { it.age }

    data class Station(val planet: String, val at: ZonedDateTime, val age: Double, val on: ZonedDateTime)
    /** For each planet retrograde at birth: the day after birth on which it stations direct, and the age that day stands for (a day for a year). */
    fun directAges(eng: AstroEngine, birth: ZonedDateTime): List<Station> = listOf("Mercury", "Venus", "Mars", "Jupiter", "Saturn").mapNotNull { p ->
        fun v(z: ZonedDateTime) = wrap(eng.longitude(p, eng.time(z.plusHours(6))) - eng.longitude(p, eng.time(z.minusHours(6))))
        if (v(birth) >= 0) return@mapNotNull null
        var a = birth; var hit: ZonedDateTime? = null
        for (i in 1..160) { val b = birth.plusDays(i.toLong()); if (v(b) >= 0) { var lo = a; var hi = b; repeat(18) { val mid = lo.plus(Duration.between(lo, hi).dividedBy(2)); if (v(mid) >= 0) hi = mid else lo = mid }; hit = hi; break }; a = b }
        hit?.let { val days = Duration.between(birth, it).toMinutes() / 1440.0; Station(p, it, days, birth.plusSeconds((days * YEAR * 86400).toLong())) } }

    data class MonthProfection(val years: Int, val months: Int, val point: Double, val yearSign: Int, val monthSign: Int, val monthStart: ZonedDateTime, val monthEnd: ZonedDateTime)
    /** The Ascendant (or any point) moved on one sign for each year lived and 2°30' for each month of the current year. The month's sign counts on from the year's sign. */
    fun monthly(point: Double, birth: ZonedDateTime, now: ZonedDateTime): MonthProfection {
        var years = now.year - birth.year; if (birth.plusYears(years.toLong()).isAfter(now)) years--
        val yearStart = birth.plusYears(years.toLong()); var months = 0; while (!yearStart.plusMonths(months + 1L).isAfter(now)) months++
        val yearSign = ((n(point) / 30).toInt() + years) % 12
        return MonthProfection(years, months, n(point + years * 30.0 + months * 2.5), yearSign, (yearSign + months) % 12, yearStart.plusMonths(months.toLong()), yearStart.plusMonths(months + 1L))
    }

    data class MoonDay(val day: Int, val place: Double, val about: String)
    /** The Moon's place on the third, seventh and fortieth day as the book gives the first two: the same degree of the next sign, and of the sign square to her own. The fortieth is found from the sky. */
    fun moonDays(eng: AstroEngine, birth: ZonedDateTime): List<MoonDay> { val m = eng.longitude("Moon", eng.time(birth))
        return listOf(MoonDay(3, n(m + 30), "quality of upbringing and general fortune"), MoonDay(7, n(m + 90), "judged the same way; no particular meanings survive"),
            MoonDay(40, eng.longitude("Moon", eng.time(birth.plusDays(39))), "bears on the end of life in the old authors (historical)")) }

    data class Lunation(val full: Boolean, val at: ZonedDateTime, val place: Double, val house: Int, val lord: String, val lordHouse: Int, val fortunate: Boolean)
    /** The New Moon before a waxing birth or the Full Moon before a waning one; fortunate (Valens) when its sign or its lord is in the 1st or 10th house. */
    fun prenatal(eng: AstroEngine, birth: ZonedDateTime, asc: Double): Lunation {
        val t = eng.time(birth); val e = n(eng.longitude("Moon", t) - eng.longitude("Sun", t)); val full = e > 180
        var at = eng.nextPhase(birth.minusDays(31), if (full) 180.0 else 0.0); val nx = eng.nextPhase(at.plusDays(2), if (full) 180.0 else 0.0); if (nx.isBefore(birth)) at = nx
        val place = eng.longitude("Moon", eng.time(at)); val ascSign = (n(asc) / 30).toInt(); val s = (n(place) / 30).toInt(); val house = (s - ascSign + 12) % 12 + 1
        val lord = Dignities.DOMICILE_LORD[s]; val lordHouse = ((n(eng.longitude(lord, t)) / 30).toInt() - ascSign + 12) % 12 + 1
        return Lunation(full, at, place, house, lord, lordHouse, house in setOf(1, 10) || lordHouse in setOf(1, 10))
    }

    data class EclipseBirth(val kind: String?, val sunFromNode: Double, val moonFromNode: Double, val intensified: List<String>)
    /** Born near an eclipse: a New Moon with the Sun within 12° of a node, or a Full Moon with the lights on opposite nodes within 12°. Bodies within 3° of a node (the Moon 13°) are marked. */
    fun eclipseBirth(eng: AstroEngine, birth: ZonedDateTime): EclipseBirth { val t = eng.time(birth); val node = meanNode(eng, birth)
        fun toNode(l: Double) = minOf(abs(wrap(l - node)), abs(wrap(l - node - 180)))
        val sun = eng.longitude("Sun", t); val moon = eng.longitude("Moon", t); val e = n(moon - sun); val new = minOf(e, 360 - e) <= 12; val full = abs(e - 180) <= 12
        val kind = when { new && toNode(sun) <= 12 -> "solar"; full && toNode(sun) <= 12 && toNode(moon) <= 12 -> "lunar"; else -> null }
        val near = Testimony.PLANETS.filter { toNode(eng.longitude(it, t)) <= (if (it == "Moon") 13.0 else 3.0) }
        return EclipseBirth(kind, toNode(sun), toNode(moon), near)
    }
}

/** Critical and favourable days of an undertaking or illness, counted from its start (New Dictionary of Astrology p. 9): the Moon at each 45° from her place then is a crisis, at each 60° a favourable turn. */
object CriticalDays {
    data class Day(val at: ZonedDateTime, val angle: Int, val critical: Boolean, val favourable: Boolean)
    fun from(eng: AstroEngine, start: ZonedDateTime): List<Day> { val m0 = eng.longitude("Moon", eng.time(start)); val angles = ((1..8).map { it * 45 } + (1..6).map { it * 60 }).distinct().sorted()
        fun gone(z: ZonedDateTime, prev: Double): Double { val d = ((eng.longitude("Moon", eng.time(z)) - m0) % 360 + 360) % 360; return if (d + 1e-6 < prev - 180) d + 360 else d }
        val out = ArrayList<Day>(); var z = start; var prev = 0.0
        for (a in angles) { var lo = z; var cur = prev; var hi = lo
            while (cur < a && java.time.Duration.between(start, hi).toDays() < 32) { lo = hi; hi = hi.plusHours(3); prev = cur; cur = gone(hi, cur) }
            repeat(12) { val mid = lo.plus(java.time.Duration.between(lo, hi).dividedBy(2)); if (gone(mid, prev) < a) lo = mid else hi = mid }
            out += Day(hi, a, a % 45 == 0, a % 60 == 0); z = lo; prev = gone(lo, prev - 1.0).coerceAtMost(a.toDouble()) }
        return out }
}
