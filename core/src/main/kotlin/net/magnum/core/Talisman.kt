package net.magnum.core

import io.github.cosinekitty.astronomy.siderealTime
import java.time.ZonedDateTime
import kotlin.math.*

/** Ascendant and Midheaven for a time and place (tropical; mean obliquity; Astronomy Engine apparent sidereal time). */
object Angles {
    private fun norm(x: Double) = ((x % 360) + 360) % 360
    fun julianCenturies(eng: AstroEngine, z: ZonedDateTime) = eng.time(z).tt / 36525.0
    fun obliquity(T: Double) = 23.4392911 - 0.0130042 * T
    fun ascMc(eng: AstroEngine, z: ZonedDateTime, lat: Double = eng.place.lat, lon: Double = eng.place.lon): Pair<Double, Double> {
        val t = eng.time(z); val ramc = Math.toRadians(norm(siderealTime(t) * 15.0 + lon)); val e = Math.toRadians(obliquity(t.tt / 36525.0)); val f = Math.toRadians(lat)
        val mc = norm(Math.toDegrees(atan2(sin(ramc), cos(ramc) * cos(e))))
        val asc = norm(Math.toDegrees(atan2(cos(ramc), -(sin(ramc) * cos(e) + tan(f) * sin(e)))))
        return asc to mc
    }
    /** Mean lunar node (north), degrees. */
    fun meanNode(eng: AstroEngine, z: ZonedDateTime) = norm(125.04452 - 1934.136261 * (eng.time(z).tt / 36525.0))
}

/**
 * Christopher Warnock's basic election for a planetary talisman (Secrets of Planetary Magic, 2012, pdf 32-35; paraphrased):
 * the planet dignified (sign or exaltation best), on the Ascendant or Midheaven within 5° (8° at most), in its hour (its day too if possible);
 * neither the planet nor the Moon combust (8.5°), retrograde, in detriment or fall, applying to a square or opposition of any planet or to any
 * aspect-by-body (conjunction, square, opposition) of Saturn or Mars, nor with the South Node or Algol (26 Taurus). Any one affliction cancels.
 */
object Talisman {
    data class Check(val label: String, val ok: Boolean, val blocking: Boolean, val detail: String)
    data class Result(val planet: String, val at: ZonedDateTime, val checks: List<Check>) { val valid get() = checks.none { it.blocking && !it.ok } }
    private val SIGNS = SkyGeometry.SIGNS
    private val DOM = mapOf("Saturn" to listOf(9, 10), "Jupiter" to listOf(8, 11), "Mars" to listOf(0, 7), "Sun" to listOf(4), "Venus" to listOf(1, 6), "Mercury" to listOf(2, 5), "Moon" to listOf(3))
    private val EXA = mapOf("Saturn" to 6, "Jupiter" to 3, "Mars" to 9, "Sun" to 0, "Venus" to 11, "Mercury" to 5, "Moon" to 1)
    const val ALGOL = 56.0   // 26 Taurus, as Warnock gives it
    private val PL = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
    private fun arc(a: Double, b: Double) = abs(((b - a + 540) % 360) - 180)
    fun sign(l: Double) = (l / 30).toInt() % 12

    /** Triplicity rulers as William Lilly gives them (1647), the scheme printed in Warnock's appendix (pdf 75-102): fire Sun by day, Jupiter by night;
     *  earth Venus by day, Moon by night; air Saturn by day, Mercury by night; water Mars by day and night. */
    fun triplicityRuler(sign: Int, isDay: Boolean): String = when (sign % 4) { 0 -> if (isDay) "Sun" else "Jupiter"; 1 -> if (isDay) "Venus" else "Moon"; 2 -> if (isDay) "Saturn" else "Mercury"; else -> "Mars" }

    /** Essential dignity by sign, exaltation, detriment, fall, then triplicity when [isDay] is given, then Egyptian bound and Chaldean face (Dignities). */
    fun dignity(p: String, lon: Double, isDay: Boolean? = null): String { val s = sign(lon)
        return when { s in DOM.getValue(p) -> "domicile"; s == EXA[p] -> "exaltation"; DOM.getValue(p).any { (it + 6) % 12 == s } -> "detriment"; (EXA.getValue(p) + 6) % 12 == s -> "fall"
            isDay != null && triplicityRuler(s, isDay) == p -> "triplicity"; Dignities.boundLord(lon) == p -> "bound"; Dignities.faceLord(lon) == p -> "face"; else -> "peregrine" } }

    /** Hard applying contacts of [p] at [t]: aspects 90/180 to any planet, 0/90/180 to Saturn or Mars, within 8° and closing over the next hour. */
    fun applyingHard(lon: Map<String, Double>, next: Map<String, Double>, p: String): List<String> = PL.filter { it != p }.flatMap { q ->
        val angles = if (q == "Saturn" || q == "Mars") listOf(0.0, 90.0, 180.0) else listOf(90.0, 180.0)
        angles.filter { a -> val now = abs(arc(lon.getValue(p), lon.getValue(q)) - a); val later = abs(arc(next.getValue(p), next.getValue(q)) - a); now <= 8.0 && later < now }
            .map { a -> "${mapOf(0.0 to "conjunction", 90.0 to "square", 180.0 to "opposition")[a]} of $q" } }

    fun check(eng: AstroEngine, planet: String, z: ZonedDateTime): Result {
        val t = eng.time(z); val t1 = eng.time(z.plusHours(1))
        val lon = PL.associateWith { eng.longitude(it, t) }; val nxt = PL.associateWith { eng.longitude(it, t1) }
        val (asc, mc) = Angles.ascMc(eng, z); val sn = (Angles.meanNode(eng, z) + 180) % 360
        val hour = eng.currentHour(z); val day = eng.dayRuler(hour.start.toLocalDate())
        val out = mutableListOf<Check>()
        val p = lon.getValue(planet); val dig = dignity(planet, p, hour.isDay)
        out += Check("Dignity", dig == "domicile" || dig == "exaltation" || dig == "triplicity", false, "$planet in ${SIGNS[sign(p)]}: " + when (dig) {
            "triplicity" -> "triplicity ruler by ${if (hour.isDay) "day" else "night"} (Lilly's rulers): still a good talisman, sign or exaltation is better"
            "bound" -> "in its own Egyptian bound (${Dignities.bound(p).second}°-${Dignities.bound(p).third}°): a minor dignity; alone it gives a weak talisman"
            "face" -> "in its own face (decan): the least dignity; alone it gives a weak talisman"
            "peregrine" -> "peregrine: no dignity by sign, exaltation, triplicity, bound or face (bound lord ${Dignities.boundLord(p)}, face lord ${Dignities.faceLord(p)})"
            else -> "$dig (sign or exaltation is best)" })
        val dA = arc(p, asc); val dM = arc(p, mc)
        out += Check("On an angle", min(dA, dM) <= 5.0, true, "%.1f° from the Ascendant, %.1f° from the Midheaven (within 5°, 8° at most)".format(dA, dM))
        out += Check("Hour", hour.ruler == planet, true, "Hour of ${hour.ruler}; day of $day" + if (day == planet) " (its day too)" else "")
        for (b in listOf(planet, "Moon").distinct()) {
            val l = lon.getValue(b)
            if (b != "Sun") out += Check("$b not combust", arc(l, lon.getValue("Sun")) > 8.5, true, "%.1f° from the Sun (combust within 8.5°)".format(arc(l, lon.getValue("Sun"))))
            if (b != "Sun" && b != "Moon") { val m = SkyGeometry.dailyMotion(l, nxt.getValue(b), 1.0); out += Check("$b direct", m > 0, true, "daily motion %.2f°".format(m)) }
            val d = dignity(b, l); out += Check("$b not in detriment or fall", d != "detriment" && d != "fall", true, "$b in ${SIGNS[sign(l)]}: $d")
            val hard = applyingHard(lon, nxt, b); out += Check("$b free of applying hard aspects", hard.isEmpty(), true, if (hard.isEmpty()) "none within 8°" else "applying to " + hard.joinToString())
            out += Check("$b clear of South Node and Algol", arc(l, sn) > 5 && arc(l, ALGOL) > 5, true, "%.1f° from the South Node (mean), %.1f° from Algol".format(arc(l, sn), arc(l, ALGOL)))
        }
        return Result(planet, z, out)
    }

    /** First windows in the next [days] days when every blocking condition holds (10-minute steps). */
    fun windows(eng: AstroEngine, planet: String, from: ZonedDateTime, days: Int = 30, max: Int = 5): List<Pair<ZonedDateTime, ZonedDateTime>> {
        val res = mutableListOf<Pair<ZonedDateTime, ZonedDateTime>>(); var z = from; var start: ZonedDateTime? = null
        val end = from.plusDays(days.toLong())
        while (z.isBefore(end) && res.size < max) {
            // quick prefilter: planet within 8° of an angle
            val (asc, mc) = Angles.ascMc(eng, z); val p = eng.longitude(planet, eng.time(z))
            val ok = min(arc(p, asc), arc(p, mc)) <= 5.0 && eng.currentHour(z).ruler == planet && check(eng, planet, z).valid
            if (ok && start == null) start = z
            if (!ok && start != null) { res += start to z; start = null }
            z = z.plusMinutes(10)
        }
        start?.let { res += it to z }
        return res
    }
}

/** Crowhurst, Stellas Daemonum (pdf 87-88): the day's four quarters by the Sun's place (dawn-noon East/Oriens Fire, noon-dusk South/Amaymon Earth,
 *  sunset-midnight West/Paymon Air, midnight-dawn North/Egin Water). Noon and midnight taken as the midpoints of the Sun's rising and setting. */
object KingsQuarter {
    data class Q(val king: String, val quarter: String, val element: String, val until: ZonedDateTime)
    fun at(eng: AstroEngine, z: ZonedDateTime): Q {
        val d = z.toLocalDate()
        fun mid(a: ZonedDateTime, b: ZonedDateTime) = a.plusSeconds(java.time.Duration.between(a, b).seconds / 2)
        val rise = eng.sunEvent(d, true); val set = eng.sunEvent(d, false); val noon = mid(rise, set)
        val prevSet = eng.sunEvent(d.minusDays(1), false); val nextRise = eng.sunEvent(d.plusDays(1), true)
        val midnightBefore = mid(prevSet, rise); val midnightAfter = mid(set, nextRise)
        return when {
            z.isBefore(midnightBefore) -> Q("Paymon", "West", "Air", midnightBefore)
            z.isBefore(rise) -> Q("Egin", "North", "Water", rise)
            z.isBefore(noon) -> Q("Oriens", "East", "Fire", noon)
            z.isBefore(set) -> Q("Amaymon", "South", "Earth", set)
            z.isBefore(midnightAfter) -> Q("Paymon", "West", "Air", midnightAfter)
            else -> Q("Egin", "North", "Water", nextRise)
        }
    }
}
