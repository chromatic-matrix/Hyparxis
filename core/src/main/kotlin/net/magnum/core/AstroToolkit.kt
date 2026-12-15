package net.magnum.core

import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

/**
 * Astrology toolkit: return charts (solar and lunar, tropical and Golden Dawn sidereal side by side), horary charts with the
 * traditional considerations before judgement, and synastry with a composite (midpoint) chart.
 *
 * Positions come from [AstroEngine] (tropical, true equinox of date); houses from [Houses]. Return moments are found by
 * bracketing and bisection to under one second of time. Nothing here is a reading: these are the chart facts a reader works from.
 */
object AstroToolkit {
    val BODIES = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn", "Uranus", "Neptune", "Pluto")
    val TRADITIONAL = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
    /** Traditional sign rulers (the seven visible planets), Aries first. */
    val SIGN_RULER = listOf("Mars", "Venus", "Mercury", "Moon", "Sun", "Mercury", "Venus", "Mars", "Jupiter", "Saturn", "Saturn", "Jupiter")
    private val ASPECTS = listOf(0.0 to "conjunction", 60.0 to "sextile", 90.0 to "square", 120.0 to "trine", 180.0 to "opposition")

    fun norm(x: Double) = ((x % 360) + 360) % 360
    /** Signed shortest difference a − b in (−180, 180]. */
    fun diff(a: Double, b: Double): Double { val d = norm(a - b); return if (d > 180) d - 360 else d }
    fun sep(a: Double, b: Double) = abs(diff(a, b))
    fun signOf(lon: Double) = SIGNS[(norm(lon) / 30).toInt()]
    fun rulerOf(lon: Double) = SIGN_RULER[(norm(lon) / 30).toInt()]

    // ── Charts ─────────────────────────────────────────────────────────────────────────────────────────────────────────

    data class Chart(val at: ZonedDateTime, val placeName: String, val lat: Double, val lon: Double,
                     val bodies: Map<String, Double>, val asc: Double, val mc: Double, val cusps: List<Double>?, val system: Houses.System) {
        /** House of a longitude: quadrant cusps where the system is defined there, whole sign otherwise. */
        fun house(l: Double): Int = cusps?.let { Houses.houseOf(l, it) } ?: (((norm(l) / 30).toInt() - (norm(asc) / 30).toInt() + 12) % 12 + 1)
        /** Cusp longitude of a house (whole-sign: 0° of the sign). */
        fun cusp(h: Int): Double = cusps?.get(h - 1) ?: (((norm(asc) / 30).toInt() + h - 1) % 12 * 30.0)
        fun lord(h: Int) = rulerOf(cusp(h))
    }

    fun chart(at: ZonedDateTime, placeName: String, lat: Double, lon: Double, system: Houses.System = Houses.System.REGIOMONTANUS): Chart {
        val eng = AstroEngine(Place(placeName, lat, lon, at.zone)); val t = eng.time(at)
        val (asc, mc) = Angles.ascMc(eng, at, lat, lon)
        return Chart(at, placeName, lat, lon, BODIES.associateWith { eng.longitude(it, t) }, asc, mc, Houses.at(system, eng, at, lat, lon), system)
    }

    // ── Returns ────────────────────────────────────────────────────────────────────────────────────────────────────────

    enum class Zodiac(val label: String) { TROPICAL("Tropical"), SIDEREAL_GD("Sidereal (Golden Dawn, Regulus 0° Leo)") }

    private fun lonIn(eng: AstroEngine, body: String, z: ZonedDateTime, zod: Zodiac): Double { val t = eng.time(z)
        return if (zod == Zodiac.TROPICAL) eng.longitude(body, t) else norm(eng.longitude(body, t) - eng.gdAyanamsa(t)) }

    /**
     * The first moment after [from] when [body] returns to [target] (in the given zodiac). Steps forward (12 h for the Moon,
     * 2 days otherwise), brackets the crossing where the signed difference changes from negative to non-negative, then bisects.
     */
    fun nextReturn(body: String, target: Double, from: ZonedDateTime, zod: Zodiac = Zodiac.TROPICAL): ZonedDateTime {
        val eng = AstroEngine(Place("", 0.0, 0.0, from.zone))
        val stepMin = if (body == "Moon") 12 * 60L else 2 * 24 * 60L
        var a = from; var fa = diff(lonIn(eng, body, a, zod), target)
        repeat(400) {
            val b = a.plusMinutes(stepMin); val fb = diff(lonIn(eng, body, b, zod), target)
            if (fa < 0 && fb >= 0 && fb - fa < 90) {
                var lo = a; var hi = b
                while (java.time.Duration.between(lo, hi).seconds > 1) {
                    val mid = lo.plusSeconds(java.time.Duration.between(lo, hi).seconds / 2)
                    if (diff(lonIn(eng, body, mid, zod), target) < 0) lo = mid else hi = mid
                }
                return hi
            }
            a = b; fa = fb
        }
        error("no $body return found within the search window")
    }

    data class Return(val kind: String, val zodiac: Zodiac, val chart: Chart, val natalLon: Double)

    /** The solar return for the birthday in [year] (searched from 3 days before), for the chosen place. */
    fun solarReturn(birth: ZonedDateTime, year: Int, zod: Zodiac, placeName: String, lat: Double, lon: Double, zone: ZoneId,
                    system: Houses.System = Houses.System.REGIOMONTANUS): Return {
        val eng = AstroEngine(Place("", 0.0, 0.0, birth.zone)); val natal = lonIn(eng, "Sun", birth, zod)
        val start = birth.withYear(year).minusDays(3).withZoneSameInstant(zone)
        return Return("Solar return $year", zod, chart(nextReturn("Sun", natal, start, zod).withZoneSameInstant(zone), placeName, lat, lon, system), natal)
    }

    /** The next lunar return after [from]. */
    fun lunarReturn(birth: ZonedDateTime, from: ZonedDateTime, zod: Zodiac, placeName: String, lat: Double, lon: Double,
                    system: Houses.System = Houses.System.REGIOMONTANUS): Return {
        val eng = AstroEngine(Place("", 0.0, 0.0, birth.zone)); val natal = lonIn(eng, "Moon", birth, zod)
        return Return("Lunar return", zod, chart(nextReturn("Moon", natal, from, zod).withZoneSameInstant(from.zone), placeName, lat, lon, system), natal)
    }

    // ── Aspects between two sets of points ────────────────────────────────────────────────────────────────────────────

    data class InterAspect(val a: String, val b: String, val aspect: String, val orb: Double)

    fun interAspects(x: Map<String, Double>, y: Map<String, Double>, orb: Double = 6.0, sameSet: Boolean = false): List<InterAspect> = buildList {
        val xs = x.entries.toList(); val ys = y.entries.toList()
        for ((i, p) in xs.withIndex()) for ((j, q) in ys.withIndex()) {
            if (sameSet && j <= i) continue
            for ((ang, name) in ASPECTS) { val o = abs(sep(p.value, q.value) - ang); if (o <= orb) add(InterAspect(p.key, q.key, name, o)) }
        }
    }.sortedBy { it.orb }

    // ── Synastry and composite ────────────────────────────────────────────────────────────────────────────────────────

    data class Person(val name: String, val birth: ZonedDateTime, val placeName: String, val lat: Double, val lon: Double)

    /** Points of a person: the ten bodies plus Ascendant and Midheaven. */
    fun points(p: Person): Map<String, Double> { val c = chart(p.birth, p.placeName, p.lat, p.lon); return c.bodies + mapOf("Ascendant" to c.asc, "Midheaven" to c.mc) }

    /** Midpoint on the shorter arc. */
    fun midpoint(a: Double, b: Double) = norm(b + diff(a, b) / 2)

    /** Composite chart by midpoints of each pair of points (the shorter-arc rule). */
    /** Davison relationship chart: a real sky cast for the moment halfway between two births at the place halfway between the birthplaces (longitude by the shorter way). */
    fun davison(a: Person, b: Person): Chart {
        val at = a.birth.plusSeconds(java.time.Duration.between(a.birth, b.birth).seconds / 2)
        var lon = a.lon + diff(b.lon, a.lon) / 2; if (lon > 180) lon -= 360; if (lon < -180) lon += 360
        return chart(at, "midway between ${a.placeName} and ${b.placeName}", (a.lat + b.lat) / 2, lon) }
    fun composite(a: Map<String, Double>, b: Map<String, Double>): Map<String, Double> = a.keys.intersect(b.keys).associateWith { midpoint(a.getValue(it), b.getValue(it)) }

    /** People kept on this phone only, for synastry (app-private storage). */
    class People(ctx: android.content.Context) {
        private val sp = ctx.getSharedPreferences("synastry_people", android.content.Context.MODE_PRIVATE)
        fun all(): List<Person> = sp.all.keys.sorted().mapNotNull { k -> runCatching { val f = sp.getString(k, "")!!.split('|')
            Person(f[0], ZonedDateTime.parse(f[1]), f[2], f[3].toDouble(), f[4].toDouble()) }.getOrNull() }
        fun save(p: Person) = sp.edit().putString("p:" + p.name.lowercase(), listOf(p.name.replace("|", " "), p.birth.toString(), p.placeName.replace("|", " "), p.lat, p.lon).joinToString("|")).apply()
        fun remove(name: String) = sp.edit().remove("p:" + name.lowercase()).apply()
    }

    // ── Horary ────────────────────────────────────────────────────────────────────────────────────────────────────────

    /** Traditional house of the thing asked about (the quesited). */
    val QUESTIONS = listOf(
        "Money, possessions, a lost object" to 2, "Siblings, neighbours, letters, short trips" to 3, "Home, land, property, a father" to 4,
        "Children, pregnancy, pleasure, gambling" to 5, "Illness, work, servants, small animals" to 6, "Partner, marriage, an open enemy, a thief, a lawsuit" to 7,
        "Death, a partner's money, inheritance, debts" to 8, "Long journeys, religion, study, dreams" to 9, "Career, honour, authority, a mother" to 10,
        "Friends, hopes, patrons" to 11, "Hidden enemies, confinement, large animals" to 12)

    data class Horary(val chart: Chart, val quesited: Int, val querentLord: String, val quesitedLord: String,
                      val considerations: List<String>, val testimonies: List<String>, val hourRuler: String)

    /** Whether [a] is applying to [b] (the separation to the exact aspect is shrinking over the next hour). */
    fun applying(eng: AstroEngine, a: String, b: String, at: ZonedDateTime, angle: Double): Boolean {
        val t0 = eng.time(at); val t1 = eng.time(at.plusHours(1))
        return abs(sep(eng.longitude(a, t1), eng.longitude(b, t1)) - angle) < abs(sep(eng.longitude(a, t0), eng.longitude(b, t0)) - angle)
    }

    /**
     * A horary chart for the moment the question is understood. The considerations are the standard cautions of the
     * medieval and 17th-century horary texts (for example Lilly, Christian Astrology, 1647): Ascendant too early or too late,
     * Moon void of course, Moon in the via combusta, Saturn in the 1st or 7th, and whether the hour ruler agrees with the
     * Ascendant. Aspects use an app-default orb (8°, 12° for the Moon), not any one author's orb table.
     */
    fun horary(at: ZonedDateTime, placeName: String, lat: Double, lon: Double, quesited: Int,
               system: Houses.System = Houses.System.REGIOMONTANUS): Horary {
        val c = chart(at, placeName, lat, lon, system); val eng = AstroEngine(Place(placeName, lat, lon, at.zone))
        val cons = mutableListOf<String>(); val ascDeg = norm(c.asc) % 30
        if (ascDeg < 3) cons += "Ascendant in the first 3° of its sign (%.1f°): too early to judge; the matter may not be ripe.".format(ascDeg)
        if (ascDeg > 27) cons += "Ascendant in the last 3° of its sign (%.1f°): too late; the matter may already be decided.".format(ascDeg)
        val moon = c.bodies.getValue("Moon"); val m = eng.moon(at)
        if (m.voidNow) cons += "Moon void of course: traditionally, nothing comes of the matter."
        if (moon >= 195.0 && moon < 225.0) cons += "Moon in the via combusta (15° Libra to 15° Scorpio)."
        val sat = c.house(c.bodies.getValue("Saturn"))
        if (sat == 1) cons += "Saturn in the 1st house: the question may be clouded or the querent troubled."
        if (sat == 7) cons += "Saturn in the 7th house: the judgement may be in error."
        val hr = eng.currentHour(at).ruler; val ascLord = c.lord(1)
        val trip = { l: Double -> (norm(l) / 30).toInt() % 4 }
        val radical = hr == ascLord || TRADITIONAL.contains(hr) && trip(c.asc) == trip(c.bodies[hr] ?: -1.0)
        cons += if (radical) "Radical: the hour ruler ($hr) agrees with the Ascendant." else "Hour ruler ($hr) does not agree with the Ascendant's lord ($ascLord): the chart may not be radical."

        val qLord = c.lord(quesited); val tests = mutableListOf<String>()
        fun aspectBetween(a: String, b: String): String? { if (a == b) return "The same planet rules both houses: the matter is in the querent's own hands."
            val la = c.bodies.getValue(a); val lb = c.bodies.getValue(b); val orb = if (a == "Moon" || b == "Moon") 12.0 else 8.0
            for ((ang, name) in ASPECTS) { val o = abs(sep(la, lb) - ang); if (o <= orb)
                return "$a and $b in $name, %.1f° %s.".format(o, if (applying(eng, a, b, at, ang)) "applying: perfection, the matter can come to pass" else "separating: the matter has passed or will not perfect") }
            return null }
        tests += "Querent: lord of the 1st, $ascLord in ${signOf(c.bodies.getValue(ascLord))} (house ${c.house(c.bodies.getValue(ascLord))})."
        tests += "Quesited: lord of the ${ord(quesited)}, $qLord in ${signOf(c.bodies.getValue(qLord))} (house ${c.house(c.bodies.getValue(qLord))})."
        tests += aspectBetween(ascLord, qLord) ?: "No aspect between $ascLord and $qLord within orb."
        if ("Moon" != ascLord && "Moon" != qLord) aspectBetween("Moon", qLord)?.let { tests += "Moon (co-significator of the querent): $it" }
        return Horary(c, quesited, ascLord, qLord, cons, tests, hr)
    }

    // ── Parans ───────────────────────────────────────────────────────────────────────────────────────────────────────

    /** Bodies for parans: the ten planets and Regulus (the one star the engine carries, J2000 Hipparcos place). */
    private val PARAN_BODY = mapOf("Sun" to io.github.cosinekitty.astronomy.Body.Sun, "Moon" to io.github.cosinekitty.astronomy.Body.Moon,
        "Mercury" to io.github.cosinekitty.astronomy.Body.Mercury, "Venus" to io.github.cosinekitty.astronomy.Body.Venus, "Mars" to io.github.cosinekitty.astronomy.Body.Mars,
        "Jupiter" to io.github.cosinekitty.astronomy.Body.Jupiter, "Saturn" to io.github.cosinekitty.astronomy.Body.Saturn, "Uranus" to io.github.cosinekitty.astronomy.Body.Uranus,
        "Neptune" to io.github.cosinekitty.astronomy.Body.Neptune, "Pluto" to io.github.cosinekitty.astronomy.Body.Pluto, "Regulus" to io.github.cosinekitty.astronomy.Body.Star1)

    /** Geocentric right ascension and declination of date, degrees. */
    fun raDec(eng: AstroEngine, name: String, at: ZonedDateTime): Pair<Double, Double> {
        val t = eng.time(at); val b = PARAN_BODY.getValue(name)
        val e = io.github.cosinekitty.astronomy.rotationEqjEqd(t).rotate(io.github.cosinekitty.astronomy.geoVector(b, t, io.github.cosinekitty.astronomy.Aberration.Corrected)).toEquatorial()
        return norm(e.ra * 15.0) to e.dec
    }

    data class Paran(val a: String, val aEvent: String, val b: String, val bEvent: String, val minutes: Double)

    /**
     * Parans for a latitude: pairs of bodies on two of the four angles (rising, culminating, setting, anti-culminating) at the same
     * moment of the day. Each event is the right ascension of the meridian (RAMC) at which it happens: culminating RAMC = α,
     * anti-culminating α + 180°, rising α − H, setting α + H, where cos H = −tan φ · tan δ (H the semi-diurnal arc; none for bodies
     * that never rise or never set there). Two events within [orbMin] minutes of sidereal time form a paran. Positions are taken at
     * [at] and held for the day (the Moon moves about 13° a day, so its parans are approximate).
     */
    fun parans(at: ZonedDateTime, lat: Double, orbMin: Double = 4.0): List<Paran> {
        val eng = AstroEngine(Place("", lat, 0.0, at.zone)); val phi = Math.toRadians(lat)
        val ev = PARAN_BODY.keys.flatMap { n -> val (ra, dec) = raDec(eng, n, at); val x = -Math.tan(phi) * Math.tan(Math.toRadians(dec))
            buildList { add(Triple(n, "culminating", ra)); add(Triple(n, "anti-culminating", norm(ra + 180)))
                if (abs(x) <= 1) { val h = Math.toDegrees(Math.acos(x)); add(Triple(n, "rising", norm(ra - h))); add(Triple(n, "setting", norm(ra + h))) } } }
        val out = mutableListOf<Paran>()
        for (i in ev.indices) for (j in i + 1 until ev.size) { val (a, ae, ra) = ev[i]; val (b, be, rb) = ev[j]
            if (a == b) continue; val m = sep(ra, rb) * 3.989; if (m <= orbMin) out += Paran(a, ae, b, be, m) }
        return out.sortedBy { it.minutes }
    }

    // ── Exact transits ───────────────────────────────────────────────────────────────────────────────────────────────

    data class ExactTransit(val at: ZonedDateTime, val transiting: String, val aspect: String, val natal: String)

    /**
     * Moments in the window when a transiting planet (Sun to Pluto; the Moon is left out, it makes several a day) is exact in a
     * Ptolemaic aspect to a natal point. Steps of 6 hours for the Sun, Mercury, Venus and Mars, a day for the rest; each sign change
     * of the signed distance (retrograde passes included) is bisected to under a minute.
     */
    fun exactTransits(natal: Map<String, Double>, from: ZonedDateTime, days: Int): List<ExactTransit> {
        val eng = AstroEngine(Place("", 0.0, 0.0, from.zone)); val end = from.plusDays(days.toLong()); val out = mutableListOf<ExactTransit>()
        val targets = natal.flatMap { (n, l) -> ASPECTS.flatMap { (a, name) -> (if (a == 0.0 || a == 180.0) listOf(l + a) else listOf(l + a, l - a)).map { Triple(n, name, norm(it)) } } }
        for (p in BODIES.filter { it != "Moon" }) {
            val step = if (p in listOf("Sun", "Mercury", "Venus", "Mars")) 360L else 1440L
            fun lon(z: ZonedDateTime) = eng.longitude(p, eng.time(z))
            var a = from; var la = lon(a)
            while (a.isBefore(end)) {
                val b = a.plusMinutes(step); val lb = lon(b)
                for ((n, name, tg) in targets) { val fa = diff(la, tg); val fb = diff(lb, tg)
                    if (fa != 0.0 && (fa < 0) != (fb < 0) && abs(fb - fa) < 90) {
                        var lo = a; var hi = b; var flo = fa
                        while (java.time.Duration.between(lo, hi).seconds > 60) { val mid = lo.plusSeconds(java.time.Duration.between(lo, hi).seconds / 2)
                            val fm = diff(lon(mid), tg); if ((fm < 0) == (flo < 0)) { lo = mid; flo = fm } else hi = mid }
                        out += ExactTransit(hi, p, name, n) } }
                a = b; la = lb
            }
        }
        return out.sortedBy { it.at }
    }

    fun ord(n: Int) = n.toString() + when { n in 11..13 -> "th"; n % 10 == 1 -> "st"; n % 10 == 2 -> "nd"; n % 10 == 3 -> "rd"; else -> "th" }
}
