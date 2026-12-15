package net.magnum.core

import java.time.ZoneId
import java.time.ZonedDateTime
import kotlin.math.abs

data class Transit(val transiting: String, val aspect: String, val natal: String, val orb: Double, val applying: Boolean, val transitLon: Double)

/**
 * The owner's natal chart (birth data entered on the phone, never in the code) and transits to it.
 * Planet longitudes are calculated by [AstroEngine] from the birth moment and are unit-tested against the
 * Swiss Ephemeris chart on file. Ascendant and Midheaven are the Swiss Ephemeris values (the engine has no house code yet).
 * Zodiac: tropical. Aspects: the five Ptolemaic aspects.
 */
object Natal {
    /** The owner's birth data is never in the code: it is entered on the phone (Settings, "Your birth data") and kept in
     *  that app's private storage; build-server tests read a Git-ignored file named by the system property "owner.profile".
     *  Until it is set, [BIRTH] is a neutral placeholder (J2000 at Greenwich) and [isSet] is false. */
    @Volatile var BIRTH: ZonedDateTime = ZonedDateTime.of(2000, 1, 1, 12, 0, 0, 0, ZoneId.of("UTC")); private set
    @Volatile var ASC = 0.0; private set
    @Volatile var MC = 0.0; private set
    @Volatile var placeName = ""; private set
    @Volatile var lat = 51.4769; private set
    @Volatile var lon = 0.0; private set
    @Volatile var isSet = false; private set

    /** Set the birth moment and place; Ascendant and Midheaven are computed unless a chart-on-file value is given. */
    fun set(birth: ZonedDateTime, name: String, latitude: Double, longitude: Double, asc: Double? = null, mc: Double? = null) {
        val (a, m) = Angles.ascMc(AstroEngine(Place(name, latitude, longitude, birth.zone)), birth, latitude, longitude)
        BIRTH = birth; placeName = name; lat = latitude; lon = longitude; ASC = asc ?: a; MC = mc ?: m; isSet = true
    }
    fun fromProperties(p: java.util.Properties) {
        val z = ZoneId.of(p.getProperty("zone"))
        set(java.time.LocalDateTime.parse(p.getProperty("birth")).atZone(z), p.getProperty("place", ""), p.getProperty("lat").toDouble(), p.getProperty("lon").toDouble(),
            p.getProperty("asc")?.toDoubleOrNull(), p.getProperty("mc")?.toDoubleOrNull())
    }
    /** Phone storage: the "owner_profile" preferences of the app (private to it, excluded from cloud backup). */
    fun load(ctx: android.content.Context) { val s = ctx.getSharedPreferences("owner_profile", android.content.Context.MODE_PRIVATE)
        val b = s.getString("birth", null) ?: return
        runCatching { fromProperties(java.util.Properties().apply { s.all.forEach { (k, v) -> setProperty(k, v.toString()) }; setProperty("birth", b) }) } }
    fun save(ctx: android.content.Context, birth: java.time.LocalDateTime, zone: ZoneId, name: String, latitude: Double, longitude: Double) {
        ctx.getSharedPreferences("owner_profile", android.content.Context.MODE_PRIVATE).edit().clear().putString("birth", birth.toString()).putString("zone", zone.id)
            .putString("place", name).putString("lat", latitude.toString()).putString("lon", longitude.toString()).apply()
        set(birth.atZone(zone), name, latitude, longitude)
    }
    /**
     * The planetary day and hour of birth at the birth place (sunrise to sunrise; an hour before sunrise belongs to the
     * previous day's night). Returns (day ruler, hour ruler, the hour's start and end), or null when not set or not computable.
     */
    fun birthRulers(): Triple<String, String, PlanetaryHour>? {
        if (!isSet) return null
        return runCatching {
            val eng = AstroEngine(Place(placeName, lat, lon, BIRTH.zone))
            var hours = eng.planetaryHours(BIRTH.toLocalDate())
            if (hours.isNotEmpty() && BIRTH.isBefore(hours[0].start)) hours = eng.planetaryHours(BIRTH.toLocalDate().minusDays(1))
            val h = hours.first { !BIRTH.isBefore(it.start) && BIRTH.isBefore(it.end) }
            Triple(hours[0].ruler, h.ruler, h)
        }.getOrNull()
    }

    fun summary(): String = if (!isSet) "Birth data not set (Settings, Your birth data)"
        else BIRTH.format(java.time.format.DateTimeFormatter.ofPattern("d MMM yyyy h:mm a")) + " " + placeName

    init { System.getProperty("owner.profile")?.let { f -> runCatching { java.io.File(f).takeIf { it.exists() }?.inputStream()?.use { fromProperties(java.util.Properties().apply { load(it) }) } } } }

    val BODIES = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn", "Uranus", "Neptune", "Pluto")
    private val ASPECTS = listOf(0.0 to "conjunct", 60.0 to "sextile", 90.0 to "square", 120.0 to "trine", 180.0 to "opposite")

    /** Minor aspects (Kepler's and the later tradition): with a tighter default orb than the Ptolemaic ones. */
    val MINOR = listOf(30.0 to "semi-sextile", 36.0 to "decile", 45.0 to "semi-square", 72.0 to "quintile", 108.0 to "tredecile", 135.0 to "sesquiquadrate", 144.0 to "bi-quintile", 150.0 to "quincunx")
    fun minorAspects(points: Map<String, Double>, orb: Double = 2.0): List<Aspect> {
        val k = points.keys.toList()
        return buildList { for (i in k.indices) for (j in i + 1 until k.size) for ((ang, name) in MINOR) {
            val o = abs(sep(points.getValue(k[i]), points.getValue(k[j])) - ang); if (o <= orb) add(Aspect(k[i], k[j], name, ang, o)) } }.sortedBy { it.orb }
    }
    /** Applying or separating at birth: compares the orb now with the orb an hour later (positions from the engine). Angles do not move here. */
    fun applying(eng: AstroEngine, a: Aspect): Boolean? {
        val later = eng.time(BIRTH.plusHours(1)); fun at(p: String) = when (p) { "Ascendant", "Midheaven" -> points(eng)[p]; else -> runCatching { eng.longitude(p, later) }.getOrNull() }
        val pa = at(a.a) ?: return null; val pb = at(a.b) ?: return null
        return abs(sep(pa, pb) - a.angle) < a.orb
    }
    fun positions(eng: AstroEngine): Map<String, Double> = eng.time(BIRTH).let { t -> BODIES.associateWith { eng.longitude(it, t) } }
    fun points(eng: AstroEngine): Map<String, Double> = positions(eng) + mapOf("Ascendant" to ASC, "Midheaven" to MC)

    fun format(lon: Double): String { val d = ((lon % 360) + 360) % 360; val m = ((d % 30) * 60).toInt(); return "%d°%02d′ %s".format(m / 60, m % 60, SIGNS[(d / 30).toInt()]) }
    private fun sep(a: Double, b: Double) = abs(((a - b + 540) % 360) - 180)

    data class Aspect(val a: String, val b: String, val name: String, val angle: Double, val orb: Double)
    /** Ptolemaic aspects between natal points within [orb] degrees (Moon and Sun get the same orb here; a simple, stated convention). */
    fun natalAspects(points: Map<String, Double>, orb: Double = 6.0): List<Aspect> {
        val k = points.keys.toList()
        return buildList {
            for (i in k.indices) for (j in i + 1 until k.size) for ((ang, name) in ASPECTS) {
                val o = abs(sep(points.getValue(k[i]), points.getValue(k[j])) - ang)
                if (o <= orb) add(Aspect(k[i], k[j], name, ang, o))
            }
        }.sortedBy { it.orb }
    }

    /** Transits within [orb] degrees, tightest first. Applying = the orb is shrinking over the next six hours. */
    fun transits(eng: AstroEngine, now: ZonedDateTime, orb: Double = 3.0, natal: Map<String, Double> = points(eng)): List<Transit> {
        val t = eng.time(now); val t2 = eng.time(now.plusHours(6))
        return buildList {
            for (p in BODIES) {
                val l = eng.longitude(p, t); val l2 = eng.longitude(p, t2)
                for ((n, nl) in natal) for ((ang, name) in ASPECTS) {
                    val o = abs(sep(l, nl) - ang)
                    if (o <= (if (p == "Moon") orb.coerceAtMost(2.0) else orb)) add(Transit(p, name, n, o, abs(sep(l2, nl) - ang) < o, l))
                }
            }
        }.sortedBy { it.orb }
    }
}
