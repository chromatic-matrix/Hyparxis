package net.magnum.core

import java.time.DayOfWeek
import java.time.ZonedDateTime

/** One scoring factor. [key] links to the rules from the owner's books that support it (core.sqlite table elect_basis). */
data class Factor(val key: String, val text: String, val points: Int)

data class Election(val hour: PlanetaryHour, val score: Int, val reasons: List<String>, val cautions: List<String>, val factors: List<Factor> = emptyList())

/**
 * Practical planetary election finder (ASTRA-MAGNUM 6.3: "practical modern election", reasons shown, no guarantees).
 * Scores each planetary hour of the chosen planet over the coming days. Every factor carries a key whose
 * supporting rules (book, page, rule) are stored in core.sqlite elect_basis, built from the mined records:
 * Dykes & Gibson, Astrological Magic (PLM-0010); Picatrix I–II and III–IV (GDQ-0422/0423); Agrippa (PLM-0040).
 */
object Elections {
    private val DOMICILE = mapOf("Saturn" to listOf("Capricorn", "Aquarius"), "Jupiter" to listOf("Sagittarius", "Pisces"), "Mars" to listOf("Aries", "Scorpio"),
        "Sun" to listOf("Leo"), "Venus" to listOf("Taurus", "Libra"), "Mercury" to listOf("Gemini", "Virgo"), "Moon" to listOf("Cancer"))
    private val EXALT = mapOf("Saturn" to "Libra", "Jupiter" to "Cancer", "Mars" to "Capricorn", "Sun" to "Aries", "Venus" to "Pisces", "Mercury" to "Virgo", "Moon" to "Taurus")
    private val DAY = mapOf("Sun" to DayOfWeek.SUNDAY, "Moon" to DayOfWeek.MONDAY, "Mars" to DayOfWeek.TUESDAY, "Mercury" to DayOfWeek.WEDNESDAY,
        "Jupiter" to DayOfWeek.THURSDAY, "Venus" to DayOfWeek.FRIDAY, "Saturn" to DayOfWeek.SATURDAY)
    /** Sect (Dykes pp. 27–28): Sun, Jupiter, Saturn diurnal; Moon, Venus, Mars nocturnal; Mercury by whether he rises before the Sun. */
    private val DIURNAL = setOf("Sun", "Jupiter", "Saturn")

    private fun wrap(x: Double) = ((x % 360) + 540) % 360 - 180

    fun dignified(planet: String, sign: String) = sign in (DOMICILE[planet] ?: emptyList()) || sign == EXALT[planet]

    /** Moon within 12° of the Sun (Picatrix I p. 33; Dykes p. 37 allows Cancer or Taurus). */
    fun moonUnderRays(m: MoonState) = (m.elongation < 12 || m.elongation > 348) && m.sign != "Cancer" && m.sign != "Taurus"
    /** Via Combusta, 8° Libra to 3° Scorpio as printed in Picatrix I p. 33. */
    fun viaCombusta(moonLon: Double) = VIA[via].let { (((moonLon % 360) + 360) % 360).let { m -> m >= it.from && m < it.to } }
    /** The bounds the owner's books print for the Via Combusta; he chooses which one the elections use (24 Dec 2026). The first is what the app has always used. */
    data class ViaBound(val label: String, val from: Double, val to: Double, val source: String)
    val VIA = listOf(ViaBound("8° Libra to 3° Scorpio", 188.0, 213.0, "Picatrix I p. 33"), ViaBound("14° Libra to 14° Scorpio", 194.0, 224.0, "The Magus p. 105"),
        ViaBound("15° Libra to 15° Scorpio", 195.0, 225.0, "Lilly pp. 185-187; deVore pdf 339; Papus's translator pdf 58"), ViaBound("18° Gemini to 12° Cancer", 77.0, 102.0, "Papus, Astrology for Initiates pdf 35"))
    @Volatile var via = 0

    /** drawing = true for growth/attraction work (waxing preferred); false for banishing/removal (waning preferred). */
    fun find(eng: AstroEngine, planet: String, drawing: Boolean, from: ZonedDateTime, days: Int = 14,
             free: (PlanetaryHour) -> Boolean = { true }): List<Election> {
        val out = mutableListOf<Election>()
        val voids = VoidCache(eng)
        for (d in 0..days) {
            val date = from.toLocalDate().plusDays(d.toLong())
            for (h in eng.planetaryHours(date).filter { it.ruler == planet && it.start.isAfter(from) }) {
                val mid = h.start.plusMinutes(java.time.Duration.between(h.start, h.end).toMinutes() / 2)
                out += score(eng, planet, drawing, h, mid, free(h), voids)
            }
        }
        return out.sortedWith(compareByDescending<Election> { it.score }.thenBy { it.hour.start }).take(12)
    }

    fun score(eng: AstroEngine, planet: String, drawing: Boolean, h: PlanetaryHour, mid: ZonedDateTime, isFree: Boolean = true, voids: VoidCache? = null): Election {
        val t = eng.time(mid); val m = voids?.let { eng.moon(mid, it.at(mid)) } ?: eng.moon(mid); val f = mutableListOf<Factor>()
        f += Factor("HOUR", "Hour of $planet", 3)
        if (dayOf(eng, h) == DAY[planet]) f += Factor("DAY", "Day of $planet", 3)
        if (drawing == m.waxing) f += Factor("PHASE", if (drawing) "Waxing Moon (${m.illuminatedPercent}%)" else "Waning Moon", 2)
        else f += Factor("PHASE", if (drawing) "Moon waning" else "Moon waxing", -2)
        val vStart = m.void?.let { if (Settings.modernVoid) it.modernStart else it.start }
        if (m.void != null && vStart != null && !mid.isBefore(vStart) && mid.isBefore(m.void.end)) f += Factor("VOID", "Moon void of course${if (Settings.modernVoid) " (modern rule)" else ""}", -10)
        if (drawing && moonUnderRays(m)) f += Factor("MOON_RAYS", "Moon under the Sun's rays", -4)
        if (viaCombusta(m.longitude)) f += Factor("VIA_COMBUSTA", "Moon in the Via Combusta", -3)
        if (dignified(planet, m.sign)) f += Factor("MOON_DIGNITY", "Moon in ${m.sign}, a sign of $planet's dignity", 2)
        val sun = eng.longitude("Sun", t)
        if (planet != "Sun" && planet != "Moon") {
            val l = eng.longitude(planet, t); val sign = SIGNS[(l / 30).toInt()]
            val retro = wrap(eng.longitude(planet, t.addDays(1.0)) - l) < 0
            if (dignified(planet, sign)) f += Factor("PLANET_DIGNITY", "$planet dignified in $sign", 3)
            if (retro) f += Factor("RETRO", "$planet retrograde", -3)
            if (kotlin.math.abs(wrap(l - sun)) < 15 && !dignified(planet, sign)) f += Factor("PLANET_BEAMS", "$planet under the Sun's beams", -3)
        }
        val diurnal = if (planet == "Mercury") wrap(eng.longitude("Mercury", t) - sun) < 0 else planet in DIURNAL
        if (diurnal == h.isDay) f += Factor("SECT", "In sect (${if (diurnal) "diurnal" else "nocturnal"} planet, ${if (h.isDay) "day" else "night"} hour)", 1)
        if (!isFree) f += Factor("FREE", "Outside your free time", -4)
        return Election(h, f.sumOf { it.points }, f.filter { it.points > 0 }.map { it.text }, f.filter { it.points < 0 }.map { it.text }, f)
    }

    /** Void-of-course windows computed once per Moon sign and reused (each costs several aspect searches). */
    class VoidCache(private val eng: AstroEngine) {
        private val windows = mutableListOf<VoidWindow>()
        var searches = 0; private set
        /** The window for the Moon's current sign: same sign (checked by longitude, cheap) and before that sign's ingress. */
        fun at(z: ZonedDateTime): VoidWindow {
            val sign = SIGNS[(eng.longitude("Moon", eng.time(z)) / 30).toInt()]
            windows.firstOrNull { w -> SIGNS[(SIGNS.indexOf(w.nextSign) + 11) % 12] == sign && z.isBefore(w.end) && z.isAfter(w.end.minusDays(3)) }?.let { return it }
            searches++
            return eng.voidWindow(eng.time(z)).also { windows += it }
        }
    }

    /** The planetary day an hour belongs to: night hours after midnight still belong to the previous day. */
    private fun dayOf(eng: AstroEngine, h: PlanetaryHour): DayOfWeek {
        val d = h.start.toLocalDate()
        return if (!h.isDay && h.start.isBefore(eng.sunEvent(d, true))) d.minusDays(1).dayOfWeek else d.dayOfWeek
    }
}
