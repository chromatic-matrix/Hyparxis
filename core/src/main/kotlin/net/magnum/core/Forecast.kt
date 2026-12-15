package net.magnum.core

import java.time.Duration
import java.time.ZonedDateTime

/**
 * Forecast events for the owner's chart, computed (not read from any book), then matched to the mined interpretation
 * entries of Rushman (AST-0005) and Teal (PLM-0003) by the entity text those readers wrote:
 *  - transits of Mars..Pluto to natal points (orb 3°, Rushman's windows are 3-6°),
 *  - the whole-sign natal house and sign each slow planet is passing through,
 *  - the secondarily progressed Moon (a day per year): sign, house, aspects to natal points within 1°,
 *  - the next New and Full Moon by natal house.
 * Matching is by words, so every match shows the entry's own heading and page; nothing is merged.
 */
object Forecast {
    data class Event(val group: String, val title: String, val detail: String, val match: List<List<String>>)
    private val SIGNS = net.magnum.core.SIGNS
    private val ORD = listOf("1st", "2nd", "3rd", "4th", "5th", "6th", "7th", "8th", "9th", "10th", "11th", "12th")
    fun house(lon: Double, asc: Double): Int = ((((lon / 30).toInt() - (asc / 30).toInt()) % 12 + 12) % 12) + 1
    fun sign(lon: Double) = SIGNS[((((lon % 360) + 360) % 360) / 30).toInt()]

    /** Progressed date: one day after birth for each year of life (secondary progression). */
    fun progressedDate(birth: ZonedDateTime, now: ZonedDateTime): ZonedDateTime {
        val years = Duration.between(birth, now).seconds / (365.2422 * 86400.0)
        return birth.plusSeconds((years * 86400).toLong())
    }

    fun events(eng: AstroEngine, now: ZonedDateTime): List<Event> {
        val natal = Natal.points(eng); val asc = Natal.ASC; val out = mutableListOf<Event>()
        Natal.transits(eng, now, 3.0, natal).filter { it.transiting in setOf("Mars", "Jupiter", "Saturn", "Uranus", "Neptune", "Pluto") }.sortedBy { it.orb }.forEach { t ->
            val good = t.aspect in setOf("trine", "sextile"); val hard = t.aspect in setOf("square", "opposite")
            out += Event("Transits to your chart", "${t.transiting} ${t.aspect} natal ${t.natal}", "orb %.1f°, %s".format(t.orb, if (t.applying) "applying" else "separating"),
                listOf(listOf("Transit", t.transiting, "aspecting ${t.natal}"), listOf("Transit (Smith)", t.transiting, t.natal, if (good) "good" else if (hard) "evil" else "conjunct"),
                    listOf(t.transiting, "aspecting", t.natal)))
        }
        val tt = eng.time(now)
        listOf("Jupiter", "Saturn", "Uranus", "Neptune", "Pluto").forEach { p ->
            val lon = eng.longitude(p, tt); val h = house(lon, asc); val s = sign(lon)
            out += Event("Slow planets through your houses", "$p in your ${ORD[h - 1]} house ($s)", Natal.format(lon),
                listOf(listOf("Transit: $p through house $h /"), listOf("Transit: $p through", "sign $s"), listOf("$p through", "${ORD[h - 1]}")))
        }
        val pd = progressedDate(Natal.BIRTH, now); val pm = eng.longitude("Moon", eng.time(pd)); val ph = house(pm, asc); val ps = sign(pm)
        out += Event("Progressed Moon", "Progressed Moon in ${ps}, your ${ORD[ph - 1]} house", Natal.format(pm) + " (progressed date ${pd.toLocalDate()})",
            listOf(listOf("Progressed Moon", ORD[ph - 1]), listOf("Progressed Moon", ps), listOf("Progressed Moon", "house $ph")))
        natal.forEach { (n, lon) -> val d = Math.abs(((pm - lon + 540) % 360) - 180)
            listOf(0.0 to "conjunct", 60.0 to "sextile", 90.0 to "square", 120.0 to "trine", 180.0 to "opposition").firstOrNull { Math.abs(d - it.first) <= 1.0 }?.let { (_, a) ->
                out += Event("Progressed Moon", "Progressed Moon $a natal $n", "orb %.2f°".format(Math.abs(d - (if (a == "conjunct") 0.0 else if (a == "sextile") 60.0 else if (a == "square") 90.0 else if (a == "trine") 120.0 else 180.0))),
                    listOf(listOf("Progressed Moon", n), listOf("Progressed Moon", if (a == "conjunct") "conjunction" else a))) } }
        listOf(0.0 to "New Moon", 180.0 to "Full Moon").forEach { (lon, name) ->
            val at = eng.nextPhase(now, lon); val ml = eng.longitude("Moon", eng.time(at)); val h = house(ml, asc)
            out += Event("Coming lunations", "$name in your ${ORD[h - 1]} house", "${at.toLocalDate()} · Moon ${Natal.format(ml)}", listOf(listOf(name, "house $h")))
        }
        return out
    }

    /** Entries whose entity text contains every word of one of the event's match lists (case-insensitive, whole words for "house N"). */
    fun match(entries: List<List<String>>, e: Event): List<List<String>> = entries.filter { en ->
        val ent = en[0].lowercase()
        e.match.any { words -> words.all { w -> val x = w.lowercase(); if (x.matches(Regex("house \\d+( /)?"))) Regex("\\b" + Regex.escape(x.removeSuffix(" /")) + "\\b(?!\\d)").containsMatchIn(ent) else ent.contains(x) } }
    }.distinctBy { it[0] + it[2] }
}
