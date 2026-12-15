package net.magnum.core

import java.time.ZonedDateTime

/** Runic astrology after Richard Lister, The Book of Runic Astrology (2023), Table 4 (pdf 60-64): the tropical zodiac from 0° Cancer in
 *  24 halves of 15°, Fehu first, in Elder Futhark order with Othala before Dagaz (Gemini). "15 point something" counts as the second half. */
object RunicWheel {
    fun index(lon: Double): Int { val l = ((lon - 90) % 360 + 360) % 360; return (l / 30).toInt() * 2 + if (l % 30 > 15.0) 1 else 0 }
    fun rune(lon: Double): Runes.Rune { val k = index(lon); return Runes.FUTHARK[when (k) { 22 -> 23; 23 -> 22; else -> k }] }
    /** Lister's names for the chart points: Sun = Sunna, Moon = Manni, Ascendant = Jord; the Descendant gives the luck rune. */
    val POINTS = listOf("Sun" to "Sunna (the Sun): who you are", "Moon" to "Manni (the Moon): what you need", "Ascendant" to "Jord (the rising): how you meet the world", "Descendant" to "The luck rune (the setting point)")
}

/** Alice Bailey, Esoteric Astrology (1951), Tabulation VI (pdf 60) and the rays (pdf 393-394). The teaching of that school, not established fact. */
object EsotericRulers {
    data class Rulers(val sign: String, val orthodox: String, val esoteric: String, val hierarchical: String, val signRays: List<Int>)
    val RAY = mapOf("Vulcan" to 1, "Pluto" to 1, "Jupiter" to 2, "Sun" to 2, "Saturn" to 3, "Earth" to 3, "Mercury" to 4, "Moon" to 4, "Venus" to 5, "Neptune" to 6, "Mars" to 6, "Uranus" to 7)
    val TABLE = listOf(
        Rulers("Aries", "Mars", "Mercury", "Uranus", listOf(1, 7)), Rulers("Taurus", "Venus", "Vulcan", "Vulcan", listOf(4)), Rulers("Gemini", "Mercury", "Venus", "Earth", listOf(2)),
        Rulers("Cancer", "Moon", "Neptune", "Neptune", listOf(3, 7)), Rulers("Leo", "Sun", "Sun", "Sun", listOf(1, 5)), Rulers("Virgo", "Mercury", "Moon", "Jupiter", listOf(2, 6)),
        Rulers("Libra", "Venus", "Uranus", "Saturn", listOf(3)), Rulers("Scorpio", "Mars", "Mars", "Mercury", listOf(4)), Rulers("Sagittarius", "Jupiter", "Earth", "Mars", listOf(4, 5, 6)),
        Rulers("Capricorn", "Saturn", "Saturn", "Venus", listOf(1, 3, 7)), Rulers("Aquarius", "Uranus", "Jupiter", "Moon", listOf(5)), Rulers("Pisces", "Jupiter", "Pluto", "Pluto", listOf(2, 6)))
    fun of(sign: String): Rulers? = TABLE.firstOrNull { it.sign == sign }
    fun line(r: Rulers) = "ordinary life: ${r.orthodox} (ray ${RAY[r.orthodox]}) · the disciple: ${r.esoteric} (ray ${RAY[r.esoteric]}) · the Hierarchies: ${r.hierarchical} (ray ${RAY[r.hierarchical]}) · the sign carries ray ${r.signRays.joinToString(", ")}"
}

/** Jonathan Keyes, Guide to Natural Health (2002), table of weights (pdf 47-48, 54): Sun, Moon, Ascendant 4 each; Mercury, Venus, Mars 3;
 *  Jupiter, Saturn 2; Uranus, Neptune, Pluto 1 (28 in all), added to the element and mode of each one's sign. The author's own system. */
object ChartWeights {
    val POINTS = mapOf("Sun" to 4, "Moon" to 4, "Ascendant" to 4, "Mercury" to 3, "Venus" to 3, "Mars" to 3, "Jupiter" to 2, "Saturn" to 2, "Uranus" to 1, "Neptune" to 1, "Pluto" to 1)
    private val EL = listOf("Fire", "Earth", "Air", "Water"); private val MO = listOf("Cardinal", "Fixed", "Mutable")
    data class Weights(val elements: Map<String, Int>, val modes: Map<String, Int>) {
        val strongest: String get() = elements.maxByOrNull { it.value }!!.key
        val weakest: String get() = elements.minByOrNull { it.value }!!.key
    }
    fun of(points: Map<String, Double>): Weights {
        val e = EL.associateWith { 0 }.toMutableMap(); val m = MO.associateWith { 0 }.toMutableMap()
        for ((name, w) in POINTS) { val lon = points[name] ?: continue; val s = ((((lon % 360) + 360) % 360) / 30).toInt()
            e[EL[s % 4]] = e.getValue(EL[s % 4]) + w; m[MO[s % 3]] = m.getValue(MO[s % 3]) + w }
        return Weights(e, m)
    }
}

/** The eight stations of the solar year by the Sun's own place: equinoxes and solstices at 0° of the cardinal signs, the cross-quarters at 15° of the
 *  fixed signs (the astronomical midpoints; the calendar customs of 1 May, 1 August, 31 October and 1-2 February fall a few days earlier). */
object Festivals {
    val STATIONS = listOf(0.0 to "Spring equinox (Ostara)", 45.0 to "Beltane (cross-quarter)", 90.0 to "Summer solstice (Litha, Midsummer)", 135.0 to "Lammas (Lughnasadh)",
        180.0 to "Autumn equinox (Mabon)", 225.0 to "Samhain (cross-quarter)", 270.0 to "Winter solstice (Yule)", 315.0 to "Imbolc (Candlemas)")
    data class Station(val name: String, val at: ZonedDateTime)
    /** The next [n] stations after [from], in order. */
    fun upcoming(from: ZonedDateTime, n: Int = 3): List<Station> {
        val out = ArrayList<Station>(); var t = from
        while (out.size < n) {
            val next = STATIONS.map { (deg, name) -> Station(name, AstroToolkit.nextReturn("Sun", deg, t)) }.minByOrNull { it.at.toEpochSecond() } ?: break
            out.add(next); t = next.at.plusDays(2)
        }
        return out
    }
}
