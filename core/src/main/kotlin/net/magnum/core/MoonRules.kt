package net.magnum.core

import java.time.DayOfWeek
import java.time.Duration
import java.time.ZonedDateTime
import kotlin.math.abs

/**
 * Tests of the Moon and of the hour that the books state as rules, each kept under its own book so that differing rules stand
 * side by side.
 *  - Barrett, The Magus, pp. 132-133 (and Talismanic Magic p. 91, the same list): the Moon fit for a work.
 *  - Via Combusta as three books print it: The Magus p. 105 (14° Libra to 14° Scorpio), Picatrix I p. 33 (8° Libra to 3° Scorpio),
 *    and 15° Libra to 15° Scorpio as the horary screen has used.
 *  - The Book of the Treasure of Alexander p. 94: no talisman with the Moon within 12° of either node.
 *  - Liber Terribilis p. 16: conjure on the even days of a waxing Moon, 2 to 14.
 *  - Summa Sacre Magice p. 155 (Solomon's sixth book): good and bad days of the Moon; p. 157: which spirits may be called today.
 *  - George, Ancient Astrology, pp. 373-375 (the Moon under the bond) and pp. 355-357 (the Hellenistic void Moon).
 *  - PGM VII.284-99 as given in Cyprian's Offices of Spirits p. 41: the work suited to the Moon's sign.
 *  - Tuba Veneris (pdf pp. 82, 125): the third and tenth hours of Friday night.
 *  - The Book of the Treasure of Alexander pp. 93-101: the seven seals, each made while its planet holds one named degree.
 * The Moon's age is counted from the moment of New Moon: day 1 is the first twenty-four hours.
 */
object MoonRules {
    private fun n(x: Double) = ((x % 360) + 360) % 360
    private fun wrap(x: Double) = n(x + 180) - 180
    private fun sep(a: Double, b: Double) = abs(wrap(a - b))

    data class Check(val label: String, val pass: Boolean?, val detail: String, val page: String = "")
    data class Via(val book: String, val from: Double, val to: Double, val inside: Boolean, val page: String)
    fun via(moon: Double) = listOf(Via("The Magus", 194.0, 224.0, moon >= 194.0 && moon < 224.0, "p. 105"), Via("Picatrix", 188.0, 213.0, moon >= 188.0 && moon < 213.0, "I p. 33"),
        Via("Horary custom (15° Libra to 15° Scorpio)", 195.0, 225.0, moon >= 195.0 && moon < 225.0, ""))

    /** The Moon's age in days, 1 to 30, and the moment of the New Moon it is counted from. */
    fun age(eng: AstroEngine, now: ZonedDateTime): Pair<Int, ZonedDateTime> { var nm = eng.nextPhase(now.minusDays(31), 0.0); val nx = eng.nextPhase(nm.plusDays(2), 0.0); if (!nx.isAfter(now)) nm = nx
        return (Duration.between(nm, now).toHours() / 24).toInt() + 1 to nm }
    /** Liber Terribilis p. 16. */
    fun mayConjure(age: Int, waxing: Boolean) = waxing && age in setOf(2, 4, 6, 8, 10, 12, 14)
    /** Summa Sacre Magice p. 155. */
    fun solomonGood(age: Int) = if (age <= 15) age !in setOf(8, 11, 14, 15) else age in 19..23
    /** Summa Sacre Magice p. 157: on the days of the Sun, Mars and Jupiter only that planet's spirits, and on Sunday and Tuesday only in the fourth hour of the night. */
    fun mayCall(day: DayOfWeek, spiritPlanet: String, nightHour: Int?): Check { val own = mapOf(DayOfWeek.SUNDAY to "Sun", DayOfWeek.TUESDAY to "Mars", DayOfWeek.THURSDAY to "Jupiter")[day]
        return when { own == null -> Check("Call a spirit of $spiritPlanet", true, "On ${day.name.lowercase().replaceFirstChar { it.uppercase() }} any spirit may be called at any hour.", "p. 157")
            own != spiritPlanet -> Check("Call a spirit of $spiritPlanet", false, "Today only spirits of $own are called.", "p. 157")
            day != DayOfWeek.THURSDAY && nightHour != 4 -> Check("Call a spirit of $spiritPlanet", false, "Today its spirits are called only in the fourth hour of the night.", "p. 157")
            else -> Check("Call a spirit of $spiritPlanet", true, if (day == DayOfWeek.THURSDAY) "Today is its day." else "This is the fourth hour of the night on its day.", "p. 157") } }

    val PGM_SIGN = listOf("fire divination or a love charm", "an incantation to a lamp", "a spell for winning favour", "phylacteries", "rings or binding spells", "anything: all is rendered obtainable",
        "necromancy", "anything inflicting evil", "an invocation or incantations to the Sun and Moon", "say whatever you wish, for best results", "a love charm", "foreknowledge")

    data class Bond(val under: Boolean, val which: String, val release: Double?, val elongation: Double)
    /** George pp. 373-375: under the bond within 15° either side of the New or the Full Moon; she is released 15° past it. */
    fun bond(moon: Double, sun: Double): Bond { val e = n(moon - sun)
        return when { e <= 15 || e >= 345 -> Bond(true, "the New Moon", n(sun + 15), e); e in 165.0..195.0 -> Bond(true, "the Full Moon", n(sun + 195), e); else -> Bond(false, "", null, e) } }

    data class Void(val void: Boolean, val next: String?, val gap: Double?, val aspect: String?)
    /** George pp. 355-357: over the next 30 degrees, does the Moon reach the degree of any planet in a sign configured to the one she is then in? */
    fun hellenisticVoid(lon: Map<String, Double>): Void { val moon = lon.getValue("Moon"); var best: Triple<String, Double, String>? = null
        for (p in listOf("Sun", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")) { val pl = lon.getValue(p); val pd = pl % 30; val ps = (pl / 30).toInt()
            for (k in 0..1) { val s = ((moon / 30).toInt() + k) % 12; val target = n(s * 30 + pd); val gap = n(target - moon); if (gap <= 0 || gap > 30) continue
                val d = (ps - s + 12) % 12; val asp = mapOf(0 to "conjunction", 2 to "sextile", 10 to "sextile", 3 to "square", 9 to "square", 4 to "trine", 8 to "trine", 6 to "opposition")[d] ?: continue
                if (best == null || gap < best!!.second) best = Triple(p, gap, asp) } }
        return Void(best == null, best?.first, best?.second, best?.third) }

    data class Fitness(val fit: Boolean, val checks: List<Check>)
    /** The Magus pp. 132-133: every test must pass. Where the book gives no figure the one used is named in the line itself. */
    fun fit(eng: AstroEngine, now: ZonedDateTime, significator: String? = null): Fitness { val t = eng.time(now)
        val L = (Testimony.PLANETS).associateWith { eng.longitude(it, t) }; val moon = L.getValue("Moon"); val sun = L.getValue("Sun"); val asc = KemetSky.rising(eng, now)
        val day = Hellenistic.isDay(asc, sun); val e = n(moon - sun); val el = minOf(e, 360 - e); val waxing = e < 180
        val dig = Dignities.dignitiesAt("Moon", moon, day); val speed = wrap(eng.longitude("Moon", eng.time(now.plusHours(12))) - eng.longitude("Moon", eng.time(now.minusHours(12))))
        val lat = io.github.cosinekitty.astronomy.eclipticGeoMoon(t).lat; val latNext = io.github.cosinekitty.astronomy.eclipticGeoMoon(eng.time(now.plusHours(6))).lat
        val ecl = runCatching { KemetSky.eclipseNow(KemetSky.eclipses(eng, now.minusDays(1)), now) }.getOrNull()
        fun hard(p: String): String? { val s = sep(moon, L.getValue(p)); return listOf(0.0 to "conjunct", 90.0 to "square", 180.0 to "opposite").firstOrNull { abs(s - it.first) <= 6.0 }?.let { "${it.second} $p, ${"%.1f".format(abs(s - it.first))}° from exact" } }
        val c = ArrayList<Check>()
        c += Check("Dignity", dig.any { it in setOf("domicile", "exaltation", "triplicity", "face") } , if (dig.isEmpty()) "No dignity of her own in ${SIGNS[(moon / 30).toInt()]}. The book also allows a degree or mansion suited to the work: see the mansion." else "In her ${dig.joinToString(", ")}.")
        val v = via(moon)[0]; c += Check("Via Combusta", !v.inside, if (v.inside) "Between 14° Libra and 14° Scorpio." else "Outside 14° Libra to 14° Scorpio.", "p. 105")
        c += Check("Speed", speed >= Condition.AVERAGE.getValue("Moon"), "${"%.2f".format(speed)}° a day; her mean is 13.18°.")
        c += Check("Eclipse", ecl == null, if (ecl == null) "No eclipse now." else "An eclipse is under way.")
        c += Check("Combustion", el > 8.5 || el < 0.3, "${"%.1f".format(el)}° from the Sun. The book names no distance; 8°30' is used, and exact union is excepted.")
        c += Check("Leaving combustion southward", !(waxing && el <= 17 && lat < 0 && latNext < lat), "Latitude ${"%.2f".format(lat)}°, ${if (latNext < lat) "descending" else "ascending"}.")
        c += Check("Opposite the Sun", abs(e - 180) > 8.5, "${"%.1f".format(abs(e - 180))}° from the Full Moon (8°30' used).")
        c += Check("Void of light", el > 15, if (el > 15) "She shows light." else "Within 15° of the Sun, under his beams. This is the app's reading of the book's phrase.")
        val bad = listOfNotNull(hard("Mars"), hard("Saturn")); c += Check("Mars and Saturn", bad.isEmpty(), if (bad.isEmpty()) "No conjunction, square or opposition within 6°." else bad.joinToString("; ") + " (6° used).")
        if (significator != null && significator != "Moon") { val s = sep(moon, L.getValue(significator)); val a = listOf(0.0, 60.0, 90.0, 120.0, 180.0).minByOrNull { abs(s - it) }!!
            c += Check("Aspect to $significator", abs(s - a) <= 6.0, if (abs(s - a) <= 6.0) "Within ${"%.1f".format(abs(s - a))}° of a ${a.toInt()}° aspect." else "No aspect within 6°.") }
        return Fitness(c.all { it.pass != false }, c)
    }

    data class Seal(val planet: String, val sign: Int, val degree: Int, val rule: String, val page: String)
    /** The seven seals: the planet must stand in the named degree (the 19th degree runs from 18°00' to 19°00'). */
    val SEALS = listOf(
        Seal("Sun", 0, 19, "Finish the mounting before the Sun leaves the degree. Better with the Moon in Leo in aspect with the Sun.", "p. 93"),
        Seal("Moon", 1, 3, "Moon conjunct Venus, more than 60° from the Sun, not within 12° of a node; finish before she leaves Taurus.", "p. 94"),
        Seal("Saturn", 6, 21, "Or the 10th degree of Aquarius. The Moon aspects Saturn from Libra or Aquarius; Mars cadent from Saturn.", "pp. 95-96"),
        Seal("Saturn", 10, 10, "Or the 21st degree of Libra. The Moon aspects Saturn from Libra or Aquarius; Mars cadent from Saturn.", "pp. 95-96"),
        Seal("Mars", 9, 21, "Hermes: Mars in Capricorn with the Moon aspecting him from Scorpio. The ring (Appendix B) names the 21st degree.", "pp. 97, 148"),
        Seal("Jupiter", 3, 15, "The Moon aspects him from Pisces; better conjunct him in Cancer near the degree.", "p. 98"),
        Seal("Mercury", 5, 15, "Mercury direct and free of the malefics. Engrave with the Moon in Gemini aspecting him, or conjunct him in Virgo.", "p. 99"),
        Seal("Venus", 11, 28, "Venus sextile the Moon in Taurus, Mars in Scorpio. The Moon must not aspect Saturn.", "p. 101"))
    data class Window(val seal: Seal, val start: ZonedDateTime, val end: ZonedDateTime, val moonSign: Int, val notes: List<String>)
    /** The next times, within [years], each seal's planet holds its degree, with the Moon's sign then and what else the book asks. */
    fun sealWindows(eng: AstroEngine, from: ZonedDateTime, years: Int = 30, each: Int = 2): List<Window> = SEALS.flatMap { s ->
        val lo = s.sign * 30.0 + s.degree - 1; fun inside(z: ZonedDateTime) = n(eng.longitude(s.planet, eng.time(z)) - lo) < 1.0
        val step = when (s.planet) { "Moon" -> Duration.ofMinutes(50); "Sun", "Mercury", "Venus" -> Duration.ofHours(8); "Mars" -> Duration.ofHours(12); else -> Duration.ofHours(36) }
        val limit = if (s.planet == "Moon") from.plusDays(120) else from.plusYears(years.toLong()); val out = ArrayList<Window>(); var a = from; var was = inside(a)
        fun edge(x: ZonedDateTime, y: ZonedDateTime, want: Boolean): ZonedDateTime { var l = x; var h = y; repeat(16) { val m = l.plus(Duration.between(l, h).dividedBy(2)); if (inside(m) == want) h = m else l = m }; return h }
        var start: ZonedDateTime? = if (was) a else null
        while (a.isBefore(limit) && out.size < each) { val b = a.plus(step); val now = inside(b)
            if (now && !was) start = edge(a, b, true)
            if (!now && was && start != null) { val end = edge(a, b, false); val mid = start!!.plus(Duration.between(start, end).dividedBy(2)); val t = eng.time(mid)
                val moon = eng.longitude("Moon", t); val notes = ArrayList<String>(); val node = LifeTimes.meanNode(eng, mid)
                if (minOf(sep(moon, node), sep(moon, node + 180)) <= 12) notes += "Moon within 12° of a node at mid-window (forbidden for talismans, p. 94)"
                if (s.planet == "Mercury" && wrap(eng.longitude("Mercury", eng.time(mid.plusHours(6))) - eng.longitude("Mercury", eng.time(mid.minusHours(6)))) < 0) notes += "Mercury is retrograde in this pass (the book asks direct)"
                if (s.planet == "Venus") { if ((eng.longitude("Mars", t) / 30).toInt() != 7) notes += "Mars is not in Scorpio" }
                if (s.planet == "Moon") { if (sep(moon, eng.longitude("Venus", t)) > 8) notes += "Venus is not with her"; val e = n(moon - eng.longitude("Sun", t)); if (minOf(e, 360 - e) <= 60) notes += "within 60° of the Sun" }
                if (s.planet == "Saturn") { val d = (((eng.longitude("Mars", t) / 30).toInt() - s.sign + 12) % 12) + 1; if (d !in setOf(3, 6, 9, 12)) notes += "Mars is not cadent from Saturn" }
                out += Window(s, start!!, end, (moon / 30).toInt(), notes); start = null }
            was = now; a = b }
        out }.sortedBy { it.start }

    /** Tuba Veneris: the third and tenth hours of the night of Friday (both hours of Venus), for the next [count] Fridays, with the Moon's distance from New Moon. */
    data class VenusNight(val third: PlanetaryHour, val tenth: PlanetaryHour, val moonAge: Int)
    fun venusNights(eng: AstroEngine, from: ZonedDateTime, count: Int = 8): List<VenusNight> { var d = from.toLocalDate(); while (d.dayOfWeek != DayOfWeek.FRIDAY) d = d.plusDays(1)
        return (0 until count).mapNotNull { i -> val day = d.plusWeeks(i.toLong()); runCatching { val h = eng.planetaryHours(day); VenusNight(h[14], h[21], age(eng, h[14].start).first) }.getOrNull() } }
}
