package net.magnum.core

import java.time.DayOfWeek
import java.time.Duration
import java.time.ZonedDateTime
import kotlin.math.abs

/**
 * Elections stated as tests in single books, each under its own name.
 *  - Liber Noctis pp. 73-75: gathering a herb of a planet.
 *  - Raphael's Ancient Manuscript of Talismanic Magic pp. 102-107: the planet in one of its listed signs, free of the malefics and of the Sun, on its own
 *    weekday from sunrise for one hour.
 *  - The Magus p. 156: the lord of the Ascendant fit for a petition.
 *  - Occult Encyclopedia of Magic Squares pp. 38, 40: the income talisman, the Moon in the eighth degree of Virgo.
 * Where a book gives no orb, 6° is used for the hard aspects and 8°30' for combustion, and each line says so.
 */
object BookElections {
    private fun n(x: Double) = ((x % 360) + 360) % 360
    private fun sep(a: Double, b: Double) = abs(((a - b + 540) % 360) - 180)
    private fun hard(a: Double, b: Double, orb: Double = 6.0) = listOf(0.0 to "conjunct", 90.0 to "square", 180.0 to "opposite").firstOrNull { abs(sep(a, b) - it.first) <= orb }?.second
    private fun any(a: Double, b: Double, orb: Double = 6.0) = listOf(0.0, 60.0, 90.0, 120.0, 180.0).any { abs(sep(a, b) - it) <= orb }
    private fun lonAll(eng: AstroEngine, z: ZonedDateTime) = (Testimony.PLANETS + "Uranus").associateWith { eng.longitude(it, eng.time(z)) }
    private fun retro(eng: AstroEngine, p: String, z: ZonedDateTime) = p !in setOf("Sun", "Moon") && ((eng.longitude(p, eng.time(z.plusHours(12))) - eng.longitude(p, eng.time(z.minusHours(12))) + 540) % 360) - 180 < 0
    private fun house(lon: Double, asc: Double) = ((n(lon) / 30).toInt() - (n(asc) / 30).toInt() + 12) % 12 + 1
    val DAY = mapOf("Sun" to DayOfWeek.SUNDAY, "Moon" to DayOfWeek.MONDAY, "Mars" to DayOfWeek.TUESDAY, "Mercury" to DayOfWeek.WEDNESDAY, "Jupiter" to DayOfWeek.THURSDAY, "Venus" to DayOfWeek.FRIDAY, "Saturn" to DayOfWeek.SATURDAY)

    /** Liber Noctis: may a herb of [planet] be gathered at [z]? */
    fun harvest(eng: AstroEngine, z: ZonedDateTime, planet: String): List<MoonRules.Check> { val L = lonAll(eng, z); val asc = KemetSky.rising(eng, z); val moon = L.getValue("Moon"); val sun = L.getValue("Sun"); val pl = L.getValue(planet)
        val ascLord = Dignities.DOMICILE_LORD[(n(asc) / 30).toInt()]; val tenLord = Dignities.DOMICILE_LORD[((n(asc) / 30).toInt() + 9) % 12]; val day = Hellenistic.isDay(asc, sun); val out = ArrayList<MoonRules.Check>()
        val h = if (ascLord == planet) null else listOf(90.0 to "square", 180.0 to "opposite").firstOrNull { abs(sep(L.getValue(ascLord), pl) - it.first) <= 6 }?.second
        out += MoonRules.Check("Lord of the Ascendant and the herb's planet", h == null, if (h == null) "$ascLord, lord of the rising sign, is not square or opposite $planet (6° used)." else "$ascLord, lord of the rising sign, is $h $planet.")
        val td = Dignities.dignitiesAt(tenLord, L.getValue(tenLord), day); out += MoonRules.Check("Lord of the tenth strong", td.any { it in setOf("domicile", "exaltation", "triplicity") } && !retro(eng, tenLord, z), "$tenLord: " + (td.joinToString(", ").ifBlank { "no dignity" }) + (if (retro(eng, tenLord, z)) ", retrograde" else "") + ". Strong is taken as domicile, exaltation or triplicity, and direct.")
        out += MoonRules.Check("Moon not combust", sep(moon, sun) >= 12, "${"%.1f".format(sep(moon, sun))}° from the Sun; the book asks 12°.")
        out += MoonRules.Check("Moon not at her fall", (moon / 30).toInt() != 7, if ((moon / 30).toInt() == 7) "She is in Scorpio, the sign of her fall (the degree itself is 3° Scorpio)." else "She is not in Scorpio.")
        out += MoonRules.Check("Moon not in detriment", (moon / 30).toInt() != 9, if ((moon / 30).toInt() == 9) "She is in Capricorn." else "She is not in Capricorn.")
        val v = MoonRules.hellenisticVoid(L.filterKeys { it != "Uranus" }); out += MoonRules.Check("Moon not void", !v.void, if (v.void) "She meets no planet in the next 30°." else "She next meets ${v.next}.")
        val mal = listOf("Mars", "Saturn").mapNotNull { m -> hard(moon, L.getValue(m))?.let { "$it $m" } }; out += MoonRules.Check("Moon free of the malefics", mal.isEmpty(), if (mal.isEmpty()) "No conjunction, square or opposition from Mars or Saturn (6° used)." else mal.joinToString("; ") + ".")
        if (planet != "Sun") out += MoonRules.Check("$planet clear of the Sun", sep(pl, sun) > 17 || sep(pl, sun) <= 0.5, "${"%.1f".format(sep(pl, sun))}° from the Sun; the book asks more than 17°, or within half a degree.")
        return out }

    val RAPHAEL = mapOf("Saturn" to listOf(6, 10, 2), "Jupiter" to listOf(3, 11), "Mars" to listOf(0), "Sun" to listOf(4, 0), "Venus" to listOf(6, 1, 11), "Mercury" to listOf(2, 5), "Moon" to listOf(3, 11, 1))
    data class RaphaelDay(val sunrise: ZonedDateTime, val until: ZonedDateTime, val checks: List<MoonRules.Check>) { val open get() = checks.all { it.pass != false } }
    /** The next [weeks] of the planet's weekday, each tested at sunrise; and the next time the planet enters a listed sign when it is in none. */
    fun raphael(eng: AstroEngine, from: ZonedDateTime, planet: String, weeks: Int = 8): Pair<List<RaphaelDay>, ZonedDateTime?> { var d = from.toLocalDate(); while (d.dayOfWeek != DAY.getValue(planet)) d = d.plusDays(1)
        val signs = RAPHAEL.getValue(planet); val days = (0 until weeks).mapNotNull { w -> runCatching { val sr = eng.sunEvent(d.plusWeeks(w.toLong()), true); val L = lonAll(eng, sr); val pl = L.getValue(planet); val sg = (pl / 30).toInt()
            val bad = listOf("Saturn", "Mars", "Uranus").filter { it != planet }.mapNotNull { m -> hard(pl, L.getValue(m))?.let { "$it $m" } }
            RaphaelDay(sr, sr.plusHours(1), listOfNotNull(MoonRules.Check("In a listed sign", sg in signs, "$planet in ${SIGNS[sg]}; the book lists ${signs.joinToString(", ") { SIGNS[it] }}."),
                MoonRules.Check("Free of Saturn, Mars and Herschel", bad.isEmpty(), if (bad.isEmpty()) "No hard aspect within 6°." else bad.joinToString("; ") + "."),
                if (planet == "Sun") null else MoonRules.Check("Not combust", sep(pl, L.getValue("Sun")) > 8.5, "${"%.1f".format(sep(pl, L.getValue("Sun")))}° from the Sun (8°30' used)."))) }.getOrNull() }
        var next: ZonedDateTime? = null; if ((eng.longitude(planet, eng.time(from)) / 30).toInt() !in signs) { var z = from; val step = if (planet == "Moon") Duration.ofHours(6) else Duration.ofDays(if (planet in setOf("Saturn", "Jupiter")) 10 else 2)
            for (i in 0 until 2400) { z = z.plus(step); if ((eng.longitude(planet, eng.time(z)) / 30).toInt() in signs) { next = z; break } } }
        return days to next }

    /** The Magus p. 156: the lord of the Ascendant at [z]. */
    fun petition(eng: AstroEngine, z: ZonedDateTime): Pair<String, List<MoonRules.Check>> { val L = lonAll(eng, z); val asc = KemetSky.rising(eng, z); val lord = Dignities.DOMICILE_LORD[(n(asc) / 30).toInt()]; val l = L.getValue(lord); val hs = house(l, asc); val sg = (l / 30).toInt()
        val mal = listOf("Mars", "Saturn").filter { it != lord }.mapNotNull { m -> hard(l, L.getValue(m))?.let { "$it $m" } }
        return lord to listOfNotNull(MoonRules.Check("Direct", !retro(eng, lord, z), if (retro(eng, lord, z)) "$lord is retrograde." else "$lord is direct."), if (lord == "Sun") null else MoonRules.Check("Not combust", sep(l, L.getValue("Sun")) > 8.5, "${"%.1f".format(sep(l, L.getValue("Sun")))}° from the Sun (8°30' used)."),
            MoonRules.Check("Angular, not cadent", hs in setOf(1, 4, 7, 10), "In house $hs by whole signs" + (if (hs in setOf(3, 6, 9, 12)) ": cadent." else if (hs in setOf(1, 4, 7, 10)) ": angular." else ": succedent; the book asks angular.")),
            MoonRules.Check("Not in the seventh from its own house", Dignities.DOMICILE_LORD[(sg + 6) % 12] != lord, "$lord in ${SIGNS[sg]}."), MoonRules.Check("Free of the malefics", mal.isEmpty(), if (mal.isEmpty()) "No hard aspect from Mars or Saturn within 6°." else mal.joinToString("; ") + ".")) }

    data class Income(val start: ZonedDateTime, val end: ZonedDateTime, val against: List<String>)
    /** The Moon in the eighth degree of Virgo (157° to 158°, tropical; the book names no zodiac), with any hard aspect of Mars or Saturn to the Moon, Mercury or Jupiter then. */
    fun income(eng: AstroEngine, from: ZonedDateTime, count: Int = 4): List<Income> { val out = ArrayList<Income>(); var z = from; fun inside(x: ZonedDateTime): Boolean { return n(eng.longitude("Moon", eng.time(x)) - 157.0) < 1.0 }; var was = inside(z); var start: ZonedDateTime? = if (was) z else null
        while (out.size < count && Duration.between(from, z).toDays() < 130) { val b = z.plusMinutes(40); val now = inside(b)
            if (now && !was) start = b
            if (!now && was && start != null) { val mid = start!!.plus(Duration.between(start, b).dividedBy(2)); val L = lonAll(eng, mid)
                out += Income(start!!, b, listOf("Moon", "Mercury", "Jupiter").flatMap { p -> listOf("Mars", "Saturn").mapNotNull { m -> hard(L.getValue(p), L.getValue(m))?.let { "$p $it $m" } } }); start = null }
            was = now; z = b }
        return out }

    data class Talisman(val start: ZonedDateTime, val end: ZonedDateTime, val angle: String, val dignity: List<String>)
    /**
     * Warnock's window for a planet's talisman (The Celestial Way p. 44): the planet strongly dignified (domicile or exaltation, or two of triplicity, bound and
     * face), within 8° of the Ascendant or the Midheaven, in its own planetary hour, and neither it nor the Moon afflicted (a hard aspect of Mars or Saturn
     * within 6°, or combust within 8°30': the book gives no orbs). Returns the first [count] windows in [days], or none: such windows may not come for years.
     */
    fun talisman(eng: AstroEngine, from: ZonedDateTime, planet: String, days: Int = 240, count: Int = 4): List<Talisman> { val out = ArrayList<Talisman>(); var d = from.toLocalDate()
        fun dig(l: Double, day: Boolean): List<String>? { val x = Dignities.dignitiesAt(planet, l, day); return if ("domicile" in x || "exaltation" in x || x.count { it in setOf("triplicity", "bound", "face") } >= 2) x else null }
        for (k in 0 until days) { if (out.size >= count) break; val day = d.plusDays(k.toLong()); val noon = day.atTime(12, 0).atZone(from.zone); val pl0 = eng.longitude(planet, eng.time(noon))
            if (dig(pl0, true) == null && dig(pl0, false) == null) continue
            val L = lonAll(eng, noon); if (listOf("Mars", "Saturn").any { it != planet && (hard(pl0, L.getValue(it)) != null || (planet != "Moon" && hard(L.getValue("Moon"), L.getValue(it), 4.0) != null)) }) continue
            if (planet != "Sun" && sep(pl0, L.getValue("Sun")) <= 8.5) continue
            for (h in runCatching { eng.planetaryHours(day) }.getOrDefault(emptyList()).filter { it.ruler == planet && it.end.isAfter(from) }) { var start: ZonedDateTime? = null; var angle = ""; var dg: List<String> = emptyList(); var z = h.start
                while (!z.isAfter(h.end)) { val (ramc, eps) = Houses.frame(eng, z); val asc = Houses.asc(ramc, eps, eng.place.lat); val mc = Houses.mc(ramc, eps); val pl = eng.longitude(planet, eng.time(z)); val sun = eng.longitude("Sun", eng.time(z))
                    val a = if (sep(pl, asc) <= 8) "rising" else if (sep(pl, mc) <= 8) "culminating" else null; val x = dig(pl, Hellenistic.isDay(asc, sun))
                    val moonBad = planet != "Moon" && listOf("Mars", "Saturn").any { hard(eng.longitude("Moon", eng.time(z)), eng.longitude(it, eng.time(z))) != null }
                    if (a != null && x != null && !moonBad) { if (start == null) { start = z; angle = a; dg = x } } else if (start != null) { out += Talisman(start!!, z, angle, dg); start = null }
                    z = z.plusMinutes(4) }
                if (start != null) out += Talisman(start!!, h.end, angle, dg) } }
        return out.take(count) }

    /** Trithemius, Steganographia III (p. 28): the principal angel of each planet and his three subordinates, in the spellings of the owner's copy. */
    val QUARTERS = mapOf("Saturn" to listOf("Oriffiel (Orifiel)", "Sadael", "Poniel (Pomiel)", "Morisiel"), "Jupiter" to listOf("Zachariel", "Floriel", "Ariel", "Raphael"), "Mars" to listOf("Samael", "Amael", "Asmael", "Nebiel"),
        "Sun" to listOf("Michael", "Laniel", "Pasael", "Vanriel"), "Venus" to listOf("Anael", "Zabdiel", "Sacmiel", "Adoniel"), "Mercury" to listOf("Raphael", "Carmiel", "Nabeyel", "Pathiel"), "Moon" to listOf("Gabriel", "Remafiel", "Tespiel", "Theoriel"))
    data class Quarter(val dayPlanet: String, val night: Boolean, val hour: Int, val quarter: Int, val holder: String, val from: ZonedDateTime, val until: ZonedDateTime, val next: String?)
    /** The planet's day and its night are each cut into four quarters of three unequal hours; the principal angel holds the first, from sunrise (by night from sunset), then his first, second and third subordinate (pp. 30, 38, 40-41). */
    fun quarter(eng: AstroEngine, z: ZonedDateTime): Quarter? { val today = eng.planetaryHours(z.toLocalDate()); val hs = if (z.isBefore(today.first().start)) eng.planetaryHours(z.toLocalDate().minusDays(1)) else today
        val i = hs.indexOfFirst { !it.start.isAfter(z) && it.end.isAfter(z) }; if (i < 0) return null; val planet = hs.first().ruler; val names = QUARTERS[planet] ?: return null
        val h = i % 12 + 1; val q = (h - 1) / 3; val base = i - i % 12
        return Quarter(planet, i >= 12, h, q + 1, names[q], hs[base + q * 3].start, hs[base + q * 3 + 2].end, names.getOrNull(q + 1)) }
}
