package net.magnum.core

import org.json.JSONArray
import org.json.JSONObject

/**
 * Hieronomous Goldsmith, Easy Enochian: 7 Planetary Powers (2025; record ARCHIVE-BOOK-ENO-0008; assets/heptarchia_book.json from
 * tools/gen_heptarchia_book.py). A modern beginner's guide to Dee's Heptarchia, kept apart from Dee's own Compendium (ENO-0006,
 * ui Heptarchia.kt). Its hour rule: a King works in the hour of his own planet on his day; a Prince works on the same day in a
 * different planetary hour, given in the book's table (pp. 19-20). The book attributes that table to Dee; the app has not checked it
 * against Dee's manuscripts. The book's fallback ladder (Best, Good, Acceptable, Backup, Emergency) is [level].
 */
object HeptarchiaBook {
    const val DEE_NOTE = "The book attributes this hour table to Dee; not checked against Dee's manuscripts."

    data class Entity(val name: String, val role: String, val day: String, val planet: String, val hourPlanet: String, val hourPage: String,
                      val office: String, val officePage: String, val pronunciation: String, val bestFor: String, val summary: String, val page: String) {
        val isKing: Boolean get() = role == "King"
    }
    data class Executive(val name: String, val summary: String, val page: String)
    data class Goal(val goal: String, val entities: List<String>, val day: String, val type: String, val page: String)
    data class Rung(val level: String, val rule: String)
    data class Spoken(val slot: String, val opening: String, val length: String, val page: String)
    data class Working(val name: String, val category: String, val pages: String, val timing: String, val materials: String, val preparation: String,
                       val steps: List<String>, val texts: List<String>, val names: List<String>, val wordsStatus: String, val spoken: List<Spoken>,
                       val cautions: List<String>, val notes: String)
    data class Practice(val name: String, val steps: List<String>, val page: String)
    data class TimingRule(val rule: String, val appliesTo: String, val page: String)
    data class Book(val title: String, val author: String, val archiveId: String, val rights: String, val summary: String, val entities: List<Entity>,
                    val executives: List<Executive>, val anyTime: String, val anyTimePage: String, val goals: List<Goal>, val ladder: List<Rung>, val ladderPage: String,
                    val timingRules: List<TimingRule>, val hourRule: String, val workings: List<Working>, val licence: Spoken?, val practices: List<Practice>,
                    val omissions: List<String>, val disagreements: List<String>, val safety: List<String>) {
        fun entity(name: String): Entity? = entities.firstOrNull { it.name.equals(name, true) }
        fun king(day: String) = entities.firstOrNull { it.isKing && it.day == day }
        fun prince(day: String) = entities.firstOrNull { !it.isKing && it.day == day }
        val sourceLine: String get() = "$author, $title"
    }

    private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else List(length()) { optString(it) }
    private inline fun <T> JSONArray?.objs(f: (JSONObject) -> T): List<T> = if (this == null) emptyList() else List(length()) { f(getJSONObject(it)) }
    private fun spoken(o: JSONObject) = Spoken(o.optString("slot"), o.optString("opening"), o.optString("length"), o.optString("page"))

    fun parse(text: String): Book {
        val o = JSONObject(text); val s = o.getJSONObject("source")
        return Book(s.optString("title"), s.optString("author"), s.optString("archive_id"), s.optString("rights"), o.optString("summary"),
            o.optJSONArray("entities").objs { Entity(it.optString("name"), it.optString("role"), it.optString("day"), it.optString("planet"), it.optString("hour_planet"),
                it.optString("hour_page"), it.optString("office"), it.optString("office_page"), it.optString("pronunciation"), it.optString("best_for"), it.optString("summary"), it.optString("page")) },
            o.optJSONArray("executives").objs { Executive(it.optString("name"), it.optString("summary"), it.optString("page")) },
            o.optString("any_time"), o.optString("any_time_page"),
            o.optJSONArray("goals").objs { Goal(it.optString("goal"), it.optJSONArray("entities").strings(), it.optString("day"), it.optString("type"), it.optString("page")) },
            o.optJSONArray("ladder").objs { Rung(it.optString("level"), it.optString("rule")) }, o.optString("ladder_page"),
            o.optJSONArray("timing_rules").objs { TimingRule(it.optString("rule"), it.optString("applies_to"), it.optString("page")) }, o.optString("hour_rule"),
            o.optJSONArray("workings").objs { w -> Working(w.optString("name"), w.optString("category"), w.optString("pages"), w.optString("timing"), w.optString("materials"),
                w.optString("preparation"), w.optJSONArray("steps").strings(), w.optJSONArray("texts").strings(), w.optJSONArray("names").strings(), w.optString("words_status"),
                w.optJSONArray("spoken").objs(::spoken), w.optJSONArray("cautions").strings(), w.optString("notes")) },
            o.optJSONObject("licence")?.let(::spoken),
            o.optJSONArray("practices").objs { Practice(it.optString("name"), it.optJSONArray("steps").strings(), it.optString("page")) },
            o.optJSONArray("omissions").strings(), o.optJSONArray("disagreements").strings(), o.optJSONArray("safety").strings())
    }

    @Volatile private var cache: Book? = null
    fun load(ctx: android.content.Context): Book? = cache ?: runCatching { parse(ctx.assets.open("heptarchia_book.json").bufferedReader().use { it.readText() }) }.getOrNull()?.also { cache = it }

    val CHALDEAN = listOf("Saturn", "Jupiter", "Mars", "Sun", "Venus", "Mercury", "Moon")
    val DAY_PLANET = mapOf("Sunday" to "Sun", "Monday" to "Moon", "Tuesday" to "Mars", "Wednesday" to "Mercury", "Thursday" to "Jupiter", "Friday" to "Venus", "Saturday" to "Saturn")
    fun dayOf(planet: String): String = DAY_PLANET.entries.first { it.value == planet }.key

    /** The book's hour sequence (p. 18): the first hour belongs to the day's planet, then the Chaldean order; 24 hours from sunrise. */
    fun hourSequence(dayPlanet: String): List<String> { val f = CHALDEAN.indexOf(dayPlanet); require(f >= 0) { dayPlanet }; return List(24) { CHALDEAN[(f + it) % 7] } }

    /** The 1-based hour numbers (1-24 from sunrise) in which [e] works on its own day, by the book's rule. */
    fun hourNumbers(e: Entity): List<Int> = hourSequence(e.planet).withIndex().filter { it.value == e.hourPlanet }.map { it.index + 1 }

    enum class Level(val label: String, val rank: Int) {
        BEST("Best: right day and right hour", 0), GOOD("Good: right day, an hour of the day's planet", 1), ACCEPTABLE("Acceptable: right day, any hour", 2),
        BACKUP("Backup: another day, the right hour", 3), NONE("Not in the book's ladder now (Emergency: Carmara or Hagonel)", 4)
    }

    /** The book's fallback ladder (pp. 19-20) for [e] in a planetary day ruled by [dayRuler] (magical day from sunrise) and an hour ruled by [hourRuler]. */
    fun level(e: Entity, dayRuler: String, hourRuler: String): Level {
        val rightDay = dayRuler == e.planet
        return when {
            rightDay && hourRuler == e.hourPlanet -> Level.BEST
            rightDay && hourRuler == e.planet -> Level.GOOD
            rightDay -> Level.ACCEPTABLE
            hourRuler == e.hourPlanet -> Level.BACKUP
            else -> Level.NONE
        }
    }

    /** Every King and Prince the ladder allows now, best first. */
    fun workable(entities: List<Entity>, dayRuler: String, hourRuler: String): List<Pair<Entity, Level>> =
        entities.map { it to level(it, dayRuler, hourRuler) }.filter { it.second != Level.NONE }.sortedWith(compareBy({ it.second.rank }, { !it.first.isKing }))

    /** The hours of a planetary day (sunrise to sunrise) in which [e] works by the book's rule; empty on another day. */
    fun windows(hours: List<PlanetaryHour>, e: Entity): List<PlanetaryHour> =
        if (hours.isEmpty() || hours.first().ruler != e.planet) emptyList() else hours.filter { it.ruler == e.hourPlanet }

    /** The app's general licence to depart (owner ruling 6 Dec 2026; the same words as tools/build_core.py LICENSE): The Goetia,
     *  Mathers/Crowley 1904, public domain. Offered where a book gives none or the record does not hold the book's own words. */
    const val GENERAL_LICENCE_SOURCE = "The Goetia, Mathers/Crowley 1904 (public domain), as the app adds it to every evocation"
    const val GENERAL_LICENCE = "\u201cO thou Spirit N., because thou hast diligently answered unto my demands, and hast been very ready and willing to come at my call, " +
        "I do here license thee to depart unto thy proper place; without causing harm or danger unto man or beast. Depart, then, I say, and be thou very ready to come at my call, " +
        "being duly exorcised and conjured by the sacred rites of magic. I charge thee to withdraw peaceably and quietly, and the peace of God be ever continued between thee and me! Amen!\u201d"
}
