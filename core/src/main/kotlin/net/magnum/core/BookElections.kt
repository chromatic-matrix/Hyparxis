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

    // ---------- two elections for gain (audit #469, #1217) ----------
    private val MALEFIC = listOf("Mars", "Saturn")
    private fun lordOf(houseNo: Int, asc: Double) = Dignities.DOMICILE_LORD[((n(asc) / 30).toInt() + houseNo - 1) % 12]
    /** Whether the aspect between two planets is a trine or sextile within [orb] and closing over the next six hours. */
    private fun closingSoft(eng: AstroEngine, a: String, b: String, z: ZonedDateTime, L: Map<String, Double>, orb: Double = 6.0): String? { if (a == b) return null
        for ((ang, name) in listOf(60.0 to "sextile", 120.0 to "trine")) { val d0 = abs(sep(L.getValue(a), L.getValue(b)) - ang); if (d0 > orb) continue
            val t = eng.time(z.plusHours(6)); if (abs(sep(eng.longitude(a, t), eng.longitude(b, t)) - ang) < d0) return "$name, ${"%.1f".format(d0)}° from exact and closing" }
        return null }
    private fun receivedBy(host: String, guest: String, L: Map<String, Double>) = Dignities.receives(host, L.getValue(guest), true).filter { it == "domicile" || it == "exaltation" }
    /** What stands against a planet, in the app's reading of "fortunate" and "unafflicted": retrograde, within 8°30' of the Sun, or in hard aspect of Mars or Saturn within 6°. */
    private fun against(eng: AstroEngine, p: String, z: ZonedDateTime, L: Map<String, Double>): List<String> = listOfNotNull(if (retro(eng, p, z)) "retrograde" else null, if (p != "Sun" && sep(L.getValue(p), L.getValue("Sun")) <= 8.5) "combust" else null) +
        MALEFIC.filter { it != p }.mapNotNull { m -> hard(L.getValue(p), L.getValue(m))?.let { "$it $m" } }
    private fun houseCheck(eng: AstroEngine, label: String, no: Int, asc: Double, z: ZonedDateTime, L: Map<String, Double>, withLord: Boolean = true): MoonRules.Check { val inIt = MALEFIC.filter { house(L.getValue(it), asc) == no && lordOf(no, asc) != it }; val lord = lordOf(no, asc); val ag = if (withLord) against(eng, lord, z, L) else emptyList()
        return MoonRules.Check(label, inIt.isEmpty() && ag.isEmpty(), (if (inIt.isEmpty()) "No malefic in the house" else inIt.joinToString(" and ") + " in the house") + (if (withLord) "; its lord $lord " + (if (ag.isEmpty()) "is free" else "is ${ag.joinToString(", ")}") else "") + ".") }
    /** The Part of Fortune: Ascendant + Moon - Sun by day, reversed by night. */
    fun fortune(asc: Double, L: Map<String, Double>) = if (Hellenistic.isDay(asc, L.getValue("Sun"))) n(asc + L.getValue("Moon") - L.getValue("Sun")) else n(asc + L.getValue("Sun") - L.getValue("Moon"))
    private fun lordsCheck(eng: AstroEngine, asc: Double, z: ZonedDateTime, L: Map<String, Double>): List<MoonRules.Check> { val l1 = lordOf(1, asc); val l2 = lordOf(2, asc)
        if (l1 == l2) return listOf(MoonRules.Check("Lord of the 2nd applies to the lord of the Ascendant", null, "$l1 rules both houses now, so the test of an aspect between them does not arise."))
        val asp = closingSoft(eng, l2, l1, z, L); val r12 = receivedBy(l1, l2, L); val r21 = receivedBy(l2, l1, L)
        return listOf(MoonRules.Check("Lord of the 2nd ($l2) applies to the lord of the Ascendant ($l1) by trine or sextile", asp != null, asp?.let { "$l2 $it." } ?: "No trine or sextile between them is closing within 6°."),
            MoonRules.Check("They are in reception", r12.isNotEmpty() || r21.isNotEmpty(), listOfNotNull(if (r12.isNotEmpty()) "$l1 receives $l2 by ${r12.joinToString(" and ")}" else null, if (r21.isNotEmpty()) "$l2 receives $l1 by ${r21.joinToString(" and ")}" else null).joinToString("; ").ifBlank { "Neither is in the other's sign or exaltation" } + ".")) }
    /** Barrett, The Magus, p. 155: the election for a talisman of gain. Whole-sign houses from the Ascendant of the moment. */
    fun gain(eng: AstroEngine, z: ZonedDateTime): List<MoonRules.Check> { val L = lonAll(eng, z); val asc = KemetSky.rising(eng, z); val pf = house(fortune(asc, L), asc)
        return lordsCheck(eng, asc, z, L) + listOf(houseCheck(eng, "The 11th and its lord unafflicted", 11, asc, z, L), houseCheck(eng, "The 8th unafflicted", 8, asc, z, L, withLord = false),
            MoonRules.Check("Part of Fortune in the 1st or 2nd (the book's addition, not a condition)", if (pf == 1 || pf == 2) true else null, "Part of Fortune in house $pf.")) }
    /** Thabit ibn Qurra, De Imaginibus, pp. 31-32: the election for a business. Versions I and J differ on the Part of Fortune and J adds the 10th. */
    fun business(eng: AstroEngine, z: ZonedDateTime): List<MoonRules.Check> { val L = lonAll(eng, z); val asc = KemetSky.rising(eng, z); val pf = house(fortune(asc, L), asc); val l1 = lordOf(1, asc); val disp = Dignities.DOMICILE_LORD[(n(L.getValue("Moon")) / 30).toInt()]
        fun planet(label: String, p: String): MoonRules.Check { val ag = against(eng, p, z, L); return MoonRules.Check(label, ag.isEmpty(), if (ag.isEmpty()) "$p is free." else "$p is ${ag.joinToString(", ")}.") }
        val onAsc = MALEFIC.filter { house(L.getValue(it), asc) == 1 && l1 != it } + MALEFIC.mapNotNull { m -> hard(asc, L.getValue(m))?.let { "$it $m" } }.filter { it.startsWith("square") || it.startsWith("opposite") }
        return listOf(MoonRules.Check("The Ascendant fortunate", onAsc.isEmpty(), if (onAsc.isEmpty()) "No malefic in the rising sign or in square or opposition to the degree." else onAsc.joinToString("; ") + "."), planet("The lord of the Ascendant fortunate", l1), planet("The Moon fortunate", "Moon"), planet("The Moon's lord fortunate", disp)) +
            lordsCheck(eng, asc, z, L) + listOf(houseCheck(eng, "The 10th and its lord fortunate (version J)", 10, asc, z, L), houseCheck(eng, "The 11th and its lord fortunate", 11, asc, z, L), houseCheck(eng, "The 8th and its lord fortunate", 8, asc, z, L),
            MoonRules.Check("Part of Fortune in the 1st or 11th (version I), or the 1st or 10th (version J)", pf == 1 || pf == 10 || pf == 11, "Part of Fortune in house $pf" + (when (pf) { 1 -> ": both versions."; 11 -> ": version I."; 10 -> ": version J."; else -> "." }))) }
    private val SIGN = listOf("Aries", "Taurus", "Gemini", "Cancer", "Leo", "Virgo", "Libra", "Scorpio", "Sagittarius", "Capricorn", "Aquarius", "Pisces")
    private fun sign(l: Double) = SIGN[(n(l) / 30).toInt()]
    private fun maleficsOn(L: Map<String, Double>, p: String) = MALEFIC.filter { any(L.getValue(p), L.getValue(it)) }
    /** The Book of the Treasure of Alexander, p. 53: a foundation is laid when the Moon is in trine to Jupiter and no malefic aspects her. */
    fun foundation(eng: AstroEngine, z: ZonedDateTime): List<MoonRules.Check> { val L = lonAll(eng, z); val d = sep(L.getValue("Moon"), L.getValue("Jupiter")); val bad = maleficsOn(L, "Moon")
        return listOf(MoonRules.Check("The Moon in trine to Jupiter", abs(d - 120.0) <= 6.0, "The Moon is %.0f° from Jupiter.".format(d), "53"),
            MoonRules.Check("No malefic aspecting the Moon", bad.isEmpty(), if (bad.isEmpty()) "Neither Mars nor Saturn aspects the Moon." else "${bad.joinToString(" and ")} in aspect to the Moon.", "53")) }
    /** The Book of the Treasure of Alexander, p. 32: the placings of Venus and the Moon that make a marriage harmonious, and the two it names as unfortunate. */
    fun marriage(eng: AstroEngine, z: ZonedDateTime): List<MoonRules.Check> { val L = lonAll(eng, z); val v = L.getValue("Venus"); val m = L.getValue("Moon"); val vs = sign(v); val ms = sign(m); val d = sep(v, m)
        val placed = (vs == "Pisces" && ((ms == "Taurus" && abs(d - 60.0) <= 6.0) || ms == "Cancer")) || (vs == "Taurus" && (ms == "Pisces" || ms == "Cancer")) || ((vs == "Pisces" || vs == "Taurus") && d <= 6.0)
        val bad = (maleficsOn(L, "Venus").map { "$it on Venus" } + maleficsOn(L, "Moon").map { "$it on the Moon" })
        val combust = sep(v, L.getValue("Sun")) <= 8.5 && vs in setOf("Virgo", "Aries", "Scorpio"); val satCon = sep(v, L.getValue("Saturn")) <= 6.0
        return listOf(MoonRules.Check("Venus and the Moon placed as the book names", placed, "Venus in $vs, the Moon in $ms, %.0f° apart.".format(d), "32"),
            MoonRules.Check("No malefic aspecting Venus or the Moon", bad.isEmpty(), if (bad.isEmpty()) "Mars and Saturn aspect neither." else bad.joinToString("; ") + ".", "32"),
            MoonRules.Check("Neither of the book's unfortunate placings", !(combust || satCon), if (combust) "Venus is combust in $vs." else if (satCon) "Saturn is conjunct Venus." else "Venus is not combust in Virgo, Aries or Scorpio, nor conjunct Saturn.", "32")) }
    data class Ring(val make: PlanetaryHour, val friday: PlanetaryHour)
    /** Summa Sacre Magice, pp. 108-110: the first ring is made on a Wednesday in the hour of the Moon, by the eighth hour; then the work rests until Friday at the like hour; then three times three days of prayer. */
    fun firstRing(eng: AstroEngine, from: ZonedDateTime, count: Int = 4): List<Ring> { val out = ArrayList<Ring>(); var d = from.toLocalDate()
        while (out.size < count) { if (d.dayOfWeek == java.time.DayOfWeek.WEDNESDAY) eng.planetaryHours(d).firstOrNull { it.isDay && it.ruler == "Moon" && it.index <= 8 && it.end.isAfter(from) }?.let { h ->
                eng.planetaryHours(d.plusDays(2)).firstOrNull { it.index == h.index }?.let { f -> out += Ring(h, f) } }; d = d.plusDays(1) }
        return out }
    data class Span(val start: ZonedDateTime, val end: ZonedDateTime)
    /** The times in the next [days] when every condition of [test] holds (a test with no verdict does not count against). Stepped by 20 minutes. */
    fun spans(eng: AstroEngine, from: ZonedDateTime, days: Int = 45, most: Int = 5, test: (AstroEngine, ZonedDateTime) -> List<MoonRules.Check>): List<Span> { val out = ArrayList<Span>(); var z = from; var start: ZonedDateTime? = null; val end = from.plusDays(days.toLong())
        while (z.isBefore(end) && out.size < most) { val ok = runCatching { test(eng, z).none { it.pass == false } }.getOrDefault(false)
            if (ok && start == null) start = z; if (!ok && start != null) { out += Span(start!!, z); start = null }; z = z.plusMinutes(20) }
        if (start != null && out.size < most) out += Span(start!!, z); return out }
}
