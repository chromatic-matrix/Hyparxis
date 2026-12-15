package net.magnum.core

import io.github.cosinekitty.astronomy.searchMoonPhase
import java.time.Instant
import java.time.ZonedDateTime

/**
 * Two of Christopher Warnock's procedures in The Celestial Way (2022; the owner's copy, ARCHIVE-BOOK-PLM-0036), in paraphrase.
 *
 * 1. The name of the genius or time-lord (pp. 66-68), his English-letter version of the "Arabian" method in Agrippa, Occult
 *    Philosophy III.26: take the five hylegical places in order (Sun, Moon, Ascendant, Lot of Fortune, prenatal syzygy); for each,
 *    its absolute degree d = 30 x sign + whole degrees; the letter is the alphabet's (d mod length)th, counting 0 Aries as the first.
 *    The book's worked example (Henry VIII) gives ALVGS. Other alphabets are offered as variants of the same rule, labelled as such:
 *    the book prints only the English one.
 * 2. The natal test before making a planetary talisman (p. 46): strong if the planet is in its domicile, exaltation or triplicity;
 *    a yellow flag if it is in detriment or fall, peregrine and combust, peregrine and retrograde, or Saturn retrograde at all;
 *    otherwise fine. Houses and aspects are not considered.
 */
object Genius {
    enum class Alphabet(val label: String, val letters: String, val fromBook: Boolean) {
        ENGLISH("English, 26 letters (Warnock's)", "ABCDEFGHIJKLMNOPQRSTUVWXYZ", true),
        LATIN("Classical Latin, 23 letters (variant)", "ABCDEFGHIKLMNOPQRSTVXYZ", false),
        HEBREW("Hebrew, 22 letters (variant)", "אבגדהוזחטיכלמנסעפצקרשת", false)
    }
    val PLACES = listOf("Sun", "Moon", "Ascendant", "Lot of Fortune", "Prenatal syzygy")

    fun absoluteDegree(lon: Double): Int { val l = ((lon % 360) + 360) % 360; val s = (l / 30).toInt(); return 30 * s + (l - 30 * s).toInt() }
    fun letter(lon: Double, a: Alphabet): Char = a.letters[absoluteDegree(lon) % a.letters.length]
    fun name(longitudes: List<Double>, a: Alphabet = Alphabet.ENGLISH): String = longitudes.joinToString("") { letter(it, a).toString() }

    data class Syzygy(val at: ZonedDateTime, val kind: String, val lon: Double)
    /** The last New or Full Moon before [z]; the place is the Moon's at a Full Moon (the luminary above the horizon is another convention, not used here). */
    fun prenatalSyzygy(eng: AstroEngine, z: ZonedDateTime): Syzygy {
        val t = eng.time(z)
        fun last(target: Double): io.github.cosinekitty.astronomy.Time? {        // the latest such phase at or before t, within the last 31 days
            var from = t.addDays(-31.0); var found: io.github.cosinekitty.astronomy.Time? = null
            while (true) { val x = searchMoonPhase(target, from, t.ut - from.ut) ?: break; if (x.ut > t.ut) break; found = x; from = x.addDays(1.0); if (from.ut >= t.ut) break }
            return found
        }
        val cands = listOfNotNull(last(0.0)?.let { it to "New Moon" }, last(180.0)?.let { it to "Full Moon" })
        val (tt, kind) = cands.maxBy { it.first.ut }
        val at = Instant.ofEpochMilli(tt.toMillisecondsSince1970()).atZone(z.zone)
        return Syzygy(at, kind, if (kind == "New Moon") eng.longitude("Sun", tt) else eng.longitude("Moon", tt))
    }

    data class Places(val sun: Double, val moon: Double, val asc: Double, val fortune: Double, val syzygy: Syzygy, val day: Boolean) { val list get() = listOf(sun, moon, asc, fortune, syzygy.lon) }
    /** The five places for a chart. Fortune reverses by night (the usual rule; the book's only example is a day birth). */
    fun places(eng: AstroEngine, z: ZonedDateTime, asc: Double): Places {
        val t = eng.time(z); val sun = eng.longitude("Sun", t); val moon = eng.longitude("Moon", t); val day = Condition.above(sun, asc)
        return Places(sun, moon, asc, Hellenistic.fortune(asc, sun, moon, day), prenatalSyzygy(eng, z), day)
    }

    data class Fitness(val planet: String, val verdict: String, val why: String)
    /** p. 46: the natal test for each planet's talisman. */
    fun natalTest(eng: AstroEngine, z: ZonedDateTime, asc: Double): List<Fitness> {
        val t = eng.time(z); val t1 = eng.time(z.plusHours(12)); val t0 = eng.time(z.minusHours(12))
        val sun = eng.longitude("Sun", t); val day = Condition.above(sun, asc)
        return net.magnum.core.CHALDEAN.map { p ->
            val lon = eng.longitude(p, t); val d = Talisman.dignity(p, lon, day)
            val retro = p != "Sun" && p != "Moon" && (((eng.longitude(p, t1) - eng.longitude(p, t0) + 540) % 360) - 180) < 0
            val combust = p != "Sun" && Math.abs(((lon - sun + 540) % 360) - 180) <= 8.5
            val peregrine = d !in setOf("domicile", "exaltation", "triplicity", "bound", "face")
            val (v, why) = when {
                p == "Saturn" && retro -> "yellow flag" to "Saturn retrograde, whatever its dignity"
                d in setOf("domicile", "exaltation", "triplicity") -> "strong" to "in its $d"
                d == "detriment" || d == "fall" -> "yellow flag" to "in its $d"
                peregrine && combust -> "yellow flag" to "peregrine and combust"
                peregrine && retro -> "yellow flag" to "peregrine and retrograde"
                else -> "fine" to (if (peregrine) "peregrine, direct, not combust" else "only a minor dignity ($d)")
            }
            Fitness(p, v, why + (if (retro && p != "Saturn") ", retrograde" else "") + (if (combust && v != "yellow flag") ", combust" else ""))
        }
    }
}

/**
 * Almuten figuris, Ibn Ezra's method as Warnock explains it after Zoller (The Celestial Way, pp. 62-63, paraphrased): at each of the
 * five hylegical places a planet scores 5 for the sign, 4 for exaltation, 3 for each Dorothean triplicity rulership, 2 for the bound,
 * 1 for the face, minus 5 for detriment and 4 for fall; then 7 if it rules the day of birth and 6 if it rules the hour; then points
 * for the whole-sign house it occupies (1st 12, 2nd 6, 3rd 3, 4th 9, 5th 7, 6th 1, 7th 10, 8th 4, 9th 5, 10th 11, 11th 8, 12th 2).
 * The book does not name a system of bounds: the Egyptian bounds are used (the only system two of the owner's books print alike).
 * Day and hour rulers need the birth place's sunrise; when they are not given those points are left out and the screen says so.
 */
object Almuten {
    val PLANETS = net.magnum.core.CHALDEAN
    private val DOM = mapOf(0 to "Mars", 1 to "Venus", 2 to "Mercury", 3 to "Moon", 4 to "Sun", 5 to "Mercury", 6 to "Venus", 7 to "Mars", 8 to "Jupiter", 9 to "Saturn", 10 to "Saturn", 11 to "Jupiter")
    private val EXA = mapOf(0 to "Sun", 1 to "Moon", 3 to "Jupiter", 5 to "Mercury", 6 to "Saturn", 9 to "Mars", 11 to "Venus")
    /** Dorothean triplicity rulers: day, night, participating. */
    val DOROTHEAN = listOf(listOf("Sun", "Jupiter", "Saturn"), listOf("Venus", "Moon", "Mars"), listOf("Saturn", "Mercury", "Jupiter"), listOf("Venus", "Mars", "Moon"))
    val HOUSE_POINTS = listOf(12, 6, 3, 9, 7, 1, 10, 4, 5, 11, 8, 2)
    private fun sign(l: Double) = ((((l % 360) + 360) % 360) / 30).toInt()

    /** Essential points of [p] at the place [lon]. */
    fun pointsAt(p: String, lon: Double): Int { val s = sign(lon); var n = 0
        if (DOM[s] == p) n += 5; if (EXA[s] == p) n += 4; n += 3 * DOROTHEAN[s % 4].count { it == p }
        if (Dignities.boundLord(lon) == p) n += 2; if (Dignities.faceLord(lon) == p) n += 1
        if (DOM[(s + 6) % 12] == p) n -= 5; if (EXA[(s + 6) % 12] == p) n -= 4
        return n }

    data class Score(val planet: String, val essential: Int, val dayHour: Int, val house: Int, val houseNumber: Int) { val total get() = essential + dayHour + house }
    fun scores(places: List<Double>, planetLongitudes: Map<String, Double>, asc: Double, dayRuler: String?, hourRuler: String?): List<Score> = PLANETS.map { p ->
        val h = ((sign(planetLongitudes.getValue(p)) - sign(asc) + 12) % 12)
        Score(p, places.sumOf { pointsAt(p, it) }, (if (p == dayRuler) 7 else 0) + (if (p == hourRuler) 6 else 0), HOUSE_POINTS[h], h + 1)
    }.sortedByDescending { it.total }
}
