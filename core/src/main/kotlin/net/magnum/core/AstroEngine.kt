package net.magnum.core

import io.github.cosinekitty.astronomy.*
import java.time.*
import kotlin.math.*

/** Planets in Chaldean order (slowest to fastest). */
val CHALDEAN = listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon")
/** The twelve sign glyphs in zodiac order (Unicode). */
val SIGN_GLYPHS = listOf("♈", "♉", "♊", "♋", "♌", "♍", "♎", "♏", "♐", "♑", "♒", "♓")
val SIGNS = listOf("Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces")
val MANSIONS = listOf("Alnath", "Allothaim", "Achoamazone", "Aldebaran", "Alchataya", "Alhanna", "Aldimiach", "Alnaza", "Archaam", "Algelioche", "Azobra", "Alzarpha", "Alhayre", "Achureth", "Agrapha", "Azubene", "Alchil", "Alchas", "Allatha", "Abnahaya", "Abeda", "Sadahacha", "Sabadola", "Sadabath", "Sadalabra", "Alpharg", "Alcharya", "Albotham")
/** Ruler of each weekday (Sunday the Sun ... Saturday Saturn). */
val DAY_RULER = mapOf(
    DayOfWeek.SUNDAY to "Sun", DayOfWeek.MONDAY to "Moon", DayOfWeek.TUESDAY to "Mars", DayOfWeek.WEDNESDAY to "Mercury",
    DayOfWeek.THURSDAY to "Jupiter", DayOfWeek.FRIDAY to "Venus", DayOfWeek.SATURDAY to "Saturn")
private val BODY = mapOf("Sun" to Body.Sun, "Moon" to Body.Moon, "Mercury" to Body.Mercury, "Venus" to Body.Venus, "Mars" to Body.Mars,
    "Jupiter" to Body.Jupiter, "Saturn" to Body.Saturn, "Uranus" to Body.Uranus, "Neptune" to Body.Neptune, "Pluto" to Body.Pluto)
private val TRADITIONAL = listOf("Sun", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
private val MODERN_EXTRA = listOf("Uranus", "Neptune", "Pluto")
private val PTOLEMAIC = listOf(0.0, 60.0, 90.0, 120.0, 180.0)

data class Place(val name: String, val lat: Double, val lon: Double, val zone: ZoneId)
/**
 * The owner's own place. It is not written in the source: it is read from a private file packed into the app when it is built
 * (core/src/main/resources/home_place.properties, kept out of Git). Without that file the default is Greenwich.
 */
val HOME: Place = runCatching { java.util.Properties().apply { Place::class.java.getResourceAsStream("/home_place.properties")!!.use { load(it) } }
    .let { p -> Place(p.getProperty("name"), p.getProperty("lat").toDouble(), p.getProperty("lon").toDouble(), ZoneId.of(p.getProperty("zone"))) } }
    .getOrDefault(Place("Greenwich", 51.4769, 0.0, ZoneId.of("Europe/London")))

data class PlanetaryHour(val index: Int, val ruler: String, val start: ZonedDateTime, val end: ZonedDateTime, val isDay: Boolean)
data class VoidWindow(val start: ZonedDateTime, val modernStart: ZonedDateTime, val end: ZonedDateTime, val lastAspect: String?, val nextSign: String)
data class MoonState(
    val longitude: Double, val sign: String, val degreeInSign: Double, val elongation: Double, val illuminatedPercent: Int,
    val phaseName: String, val phaseMode: String, val waxing: Boolean, val mansion: Int, val mansionName: String,
    val mansionGD: Int, val nextIngress: ZonedDateTime, val voidNow: Boolean, val void: VoidWindow?)

/**
 * Astronomy for the apps. Pure Kotlin (Astronomy Engine, MIT licence), offline.
 * Validated against the Python/Swiss Ephemeris almanac by unit tests (vectors.json).
 */
/** How the planetary hours are counted. False: from sunrise, the usual way and the default. True: from midnight, after Wilson. */
object HourCount { @Volatile var fromMidnight = false }

class AstroEngine(val place: Place = Settings.current) {
    private val observer = Observer(place.lat, place.lon, 0.0)

    init { defineStar(Body.Star1, 10.0 + 8.0 / 60 + 22.311 / 3600, 11.0 + 58.0 / 60 + 1.95 / 3600, 79.0) } // Regulus, J2000

    fun time(z: ZonedDateTime): Time = Time.fromMillisecondsSince1970(z.toInstant().toEpochMilli())
    fun zoned(t: Time): ZonedDateTime = Instant.ofEpochMilli(t.toMillisecondsSince1970()).atZone(place.zone)

    /** Geocentric ecliptic longitude, true equinox of date (tropical). */
    fun longitude(name: String, t: Time): Double = when (name) {
        "Sun" -> sunPosition(t).elon
        "Moon" -> eclipticGeoMoon(t).lon
        else -> equatorialToEcliptic(geoVector(BODY.getValue(name), t, Aberration.Corrected)).elon
    }

    /** Golden Dawn sidereal ayanamsa: Regulus = 0° Leo. */
    fun gdAyanamsa(t: Time): Double = equatorialToEcliptic(geoVector(Body.Star1, t, Aberration.Corrected)).elon - 120.0

    /** Sunrise / sunset of the Sun's centre with standard refraction (matches the almanac's disc-centre convention). */
    fun sunEvent(date: LocalDate, rise: Boolean): ZonedDateTime {
        val start = time(date.atStartOfDay(place.zone))
        val t = searchAltitude(Body.Sun, observer, if (rise) Direction.Rise else Direction.Set, start, 1.0, -0.5667)
            ?: error("no sun event on $date")
        return zoned(t)
    }

    /** The Sun on the meridian: [upper] = local apparent noon of [date] (hour angle 0); otherwise the lower transit (local apparent
     *  midnight, hour angle 12) that follows that noon, i.e. the midnight of the night after [date]. */
    fun sunTransit(date: LocalDate, upper: Boolean = true): ZonedDateTime {
        val noon = searchHourAngle(Body.Sun, observer, 0.0, time(date.atStartOfDay(place.zone)), +1).time
        return zoned(if (upper) noon else searchHourAngle(Body.Sun, observer, 12.0, noon, +1).time)
    }

    fun dayRuler(date: LocalDate) = DAY_RULER.getValue(date.dayOfWeek)

    /** 24 unequal planetary hours from sunrise to next sunrise, Chaldean sequence from the day ruler. */
    /**
     * Wilson's count (Dictionary of Astrology, 1819, pdf 308-309): the day's planet takes the first hour from midnight, not from sunrise. Six night hours run from
     * midnight to sunrise, twelve day hours to sunset, six night hours to the next midnight. Midnight here is the middle of the night between sunset and sunrise,
     * which is where the unequal hours put it. A variant the owner may choose; the count from sunrise stays the default (24 Dec 2026).
     */
    private fun hoursFromMidnight(date: LocalDate): List<PlanetaryHour> {
        val pss = sunEvent(date.minusDays(1), false); val sr = sunEvent(date, true); val ss = sunEvent(date, false); val nsr = sunEvent(date.plusDays(1), true)
        val n0 = Duration.between(pss, sr).toMillis() / 12.0; val dl = Duration.between(sr, ss).toMillis() / 12.0; val n1 = Duration.between(ss, nsr).toMillis() / 12.0; val first = CHALDEAN.indexOf(dayRuler(date))
        fun at(base: ZonedDateTime, len: Double, k: Int) = base.plusNanos((len * k * 1e6).toLong())
        return (0 until 24).map { i -> val (st, en, day) = when { i < 6 -> Triple(at(pss, n0, 6 + i), at(pss, n0, 7 + i), false); i < 18 -> Triple(at(sr, dl, i - 6), at(sr, dl, i - 5), true); else -> Triple(at(ss, n1, i - 18), at(ss, n1, i - 17), false) }
            PlanetaryHour(i + 1, CHALDEAN[(first + i) % 7], st, en, day) } }

    fun planetaryHours(date: LocalDate): List<PlanetaryHour> {
        if (HourCount.fromMidnight) return hoursFromMidnight(date)
        val sr = sunEvent(date, true); val ss = sunEvent(date, false); val nsr = sunEvent(date.plusDays(1), true)
        val dayLen = Duration.between(sr, ss).toMillis() / 12.0
        val nightLen = Duration.between(ss, nsr).toMillis() / 12.0
        val first = CHALDEAN.indexOf(dayRuler(date))
        return (0 until 24).map { i ->
            val isDay = i < 12
            val start = if (isDay) sr.plusNanos((dayLen * i * 1e6).toLong()) else ss.plusNanos((nightLen * (i - 12) * 1e6).toLong())
            val end = if (isDay) sr.plusNanos((dayLen * (i + 1) * 1e6).toLong()) else ss.plusNanos((nightLen * (i - 11) * 1e6).toLong())
            PlanetaryHour(i + 1, CHALDEAN[(first + i) % 7], start, end, isDay)
        }
    }

    fun currentHour(now: ZonedDateTime): PlanetaryHour {
        val d = now.toLocalDate()
        val today = planetaryHours(d)
        if (now.isBefore(today.first().start)) return planetaryHours(d.minusDays(1)).last { !now.isBefore(it.start) }
        return today.last { !now.isBefore(it.start) }
    }

    private fun norm(x: Double) = ((x % 360) + 360) % 360
    private fun wrap(x: Double) = norm(x + 180) - 180

    private fun bisect(a0: Time, b0: Time, f: (Time) -> Double): Time {
        var a = a0; var b = b0; var fa = f(a)
        repeat(40) {
            val m = Time(a.ut + (b.ut - a.ut) / 2); val fm = f(m)
            if ((fa < 0) == (fm < 0)) { a = m; fa = fm } else b = m
        }
        return Time(a.ut + (b.ut - a.ut) / 2)
    }

    /** Next time the Moon changes sign after t. */
    fun nextMoonIngress(t: Time): Time {
        val s0 = floor(longitude("Moon", t) / 30).toInt()
        var a = t
        while (true) {
            val b = a.addDays(2.0 / 24)
            if (floor(longitude("Moon", b) / 30).toInt() != s0) {
                val target = ((s0 + 1) % 12) * 30.0
                return bisect(a, b) { wrap(longitude("Moon", it) - target) }
            }
            a = b
        }
    }

    private fun prevMoonIngress(t: Time): Time {
        val s0 = floor(longitude("Moon", t) / 30).toInt()
        var b = t
        while (true) {
            val a = b.addDays(-2.0 / 24)
            if (floor(longitude("Moon", a) / 30).toInt() != s0) return bisect(a, b) { wrap(longitude("Moon", it) - s0 * 30.0) }
            b = a
        }
    }

    /** Exact Ptolemaic aspects of the Moon to the given planets between a and b. */
    private fun moonAspects(a: Time, b: Time, planets: List<String>): List<Pair<Time, String>> {
        val out = mutableListOf<Pair<Time, String>>()
        val step = 1.0 / 24
        for (p in planets) for (asp in PTOLEMAIC) for (sgn in if (asp == 0.0 || asp == 180.0) listOf(1.0) else listOf(1.0, -1.0)) {
            val f: (Time) -> Double = { wrap(longitude("Moon", it) - longitude(p, it) - sgn * asp) }
            var t0 = a; var f0 = f(t0)
            while (t0.ut < b.ut) {
                val t1 = Time(min(t0.ut + step, b.ut)); val f1 = f(t1)
                if ((f0 < 0) != (f1 < 0) && abs(f0 - f1) < 90) out += bisect(t0, t1, f) to "Moon ${aspectName(asp)} $p"
                t0 = t1; f0 = f1
            }
        }
        return out.sortedBy { it.first.ut }
    }

    private fun aspectName(a: Double) = when (a) { 0.0 -> "conjunct"; 60.0 -> "sextile"; 90.0 -> "square"; 120.0 -> "trine"; else -> "opposite" }

    /** Void-of-course window for the sign the Moon is in at t (traditional = Sun–Saturn; modern adds Uranus–Pluto). */
    fun voidWindow(t: Time): VoidWindow {
        val a = prevMoonIngress(t); val b = nextMoonIngress(t)
        val trad = moonAspects(a, b, TRADITIONAL)
        val modern = (trad + moonAspects(a, b, MODERN_EXTRA)).sortedBy { it.first.ut }
        val start = trad.lastOrNull()?.first ?: a
        val mstart = modern.lastOrNull()?.first ?: a
        val nextSign = SIGNS[(floor(longitude("Moon", t) / 30).toInt() + 1) % 12]
        return VoidWindow(zoned(start), zoned(mstart), zoned(b), trad.lastOrNull()?.second, nextSign)
    }

    /** Moon state using a void window already computed for this sign (the expensive part). */
    fun moon(now: ZonedDateTime, vw: VoidWindow): MoonState = moonWith(now, vw)
    fun moon(now: ZonedDateTime): MoonState = moonWith(now, null)
    private fun moonWith(now: ZonedDateTime, given: VoidWindow?): MoonState {
        val t = time(now)
        val m = longitude("Moon", t); val el = norm(m - longitude("Sun", t))
        val illum = ((1 - cos(Math.toRadians(el))) / 2 * 100).roundToInt()
        val (name, mode) = when {
            el >= 315 -> "Balsamic (dark)" to "Rest"
            el < 30 -> "New" to "Begin"
            el < 90 -> "Waxing crescent" to "Grow"
            el < 165 -> if (el < 135) "First quarter to gibbous" to "Grow" else "Waxing gibbous" to "Grow"
            el < 195 -> "Full" to "Charge"
            el < 270 -> "Waning gibbous / disseminating" to "Release"
            else -> "Last quarter / waning crescent" to "Release"
        }
        val mansion = floor(m / (360.0 / 28)).toInt()
        val mansionGD = floor(norm(m - gdAyanamsa(t)) / (360.0 / 28)).toInt()
        val vw = given ?: voidWindow(t)
        val voidNow = !now.isBefore(vw.start) && now.isBefore(vw.end)
        return MoonState(m, SIGNS[floor(m / 30).toInt()], m % 30, el, illum, name, mode, el < 180, mansion + 1, MANSIONS[mansion],
            mansionGD + 1, vw.end, voidNow, vw)
    }

    /** Next exact lunar phase (0 new, 90, 180 full, 270) after t. */
    fun nextPhase(after: ZonedDateTime, targetLon: Double): ZonedDateTime = zoned(searchMoonPhase(targetLon, time(after), 40.0)!!)

    /** Sun's decan (0..35, Chaldean ruler) and Shem quinance (1..72, modern GD: counted from 0° Leo, tropical). */
    fun decanIndex(t: Time) = floor(longitude("Sun", t) / 10).toInt()
    fun decanRuler(index: Int) = CHALDEAN[(index + 2) % 7] // Aries I = Mars (index 2 in Chaldean list)
    fun shemOfDay(t: Time) = floor(norm(longitude("Sun", t) - 120.0) / 5).toInt() + 1
}
