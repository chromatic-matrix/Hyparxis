package net.magnum.core

import java.time.DayOfWeek
import java.time.LocalDate
import kotlin.math.ln

/**
 * The daily practice library (OMNI-PRAXIS track, proj/prompts/DAILY_PRACTICE_MINING_PROMPT_2026-12-16.md, phases 1, 2 and 7 in simple form).
 *
 * Items come from table daily_practice (tools/gen_daily_practice.py): things to say, pray, breathe and do, harvested from the owner's mined
 * books and classified by the entry's own words. Every item here is of source kind FROM A BOOK, with book and single pdf page.
 * This layer filters them, and builds a day's Morning set and Bedtime set for a time budget. It writes nothing of its own: the
 * "why this today" lines state only what the data and the sky say (the day's ruler, the Moon's phase, the time the book gives, the
 * owner's own rating), and the length shown for an item the book gives no length for is labelled as the app's estimate.
 *
 * Choice of a set (deterministic for a date, rotating):
 *  - Each item has a fixed parity from its id. Even days draw only from even items, odd days only from odd items, so no item is in the
 *    sets of two days running, whatever else changes.
 *  - Within that half, weighted sampling without replacement (Efraimidis and Spirakis): key = -ln(u) / weight, smallest keys first,
 *    where u is a hash of (item, date, set). The weight is raised when the item is given for the day's planet or weekday, for the Moon's
 *    present phase, or for the set's time of day, lowered when it is given for another planet or phase, and scaled by the owner's ratings.
 *  - Slots are filled in a fixed order of kinds (for the morning: prayer, breath, spoken formula, meditation or chant, body), each with the
 *    best item that still fits the time left, until nothing more fits.
 *  - Left out of sets (still in the browser): items of unclear kind, items with a withheld step, items the safety rules mark demanding,
 *    sexual practices unless the owner's switch is on, spells, psalms by need, and prayers whose family ties them to another hour.
 */
object DailyPractice {
    data class Item(
        val id: String, val kind: String, val family: String, val title: String, val purpose: String = "",
        val steps: List<String> = emptyList(), val words: List<String> = emptyList(), val timeOfDay: Set<String> = emptySet(),
        val lengthMin: Int? = null, val lengthNote: String = "", val count: Int? = null, val posture: String = "", val breath: String = "",
        val planets: Set<String> = emptySet(), val weekdays: Set<String> = emptySet(), val element: String = "", val sign: String = "",
        val sephirah: String = "", val lunarPhases: Set<String> = emptySet(), val archiveId: String = "", val book: String = "",
        val author: String = "", val page: String = "", val pageBasis: String = "pdf", val rights: String = "paraphrase", val tradition: String = "",
        val section: String = "", val flags: Set<String> = emptySet(), val safetyLevel: String = "", val safetyLoads: String = "",
        val safetyNotFor: String = "", val safetyGentler: String = "", val safetyNotes: String = "", val withheldNote: String = "",
        /** Characters of the item's spoken words and steps (for the reading-time estimate when the book gives no length). */
        val textChars: Int = 0) {
        val adult get() = "adult" in flags
        val withheld get() = "withheld" in flags
        /** Physical items show their safety fields before anything else (law 3). */
        val physical get() = kind in PHYSICAL || safetyLevel.isNotBlank() || withheld
        val pageLabel: String get() = if (pageBasis == "printed") "p. $page (printed)" else "pdf p. $page"
        val sourceLine: String get() = listOf(book, author).filter { it.isNotBlank() }.joinToString(", ") + " · " + pageLabel
    }

    /** The time an item takes in a set: the book's length, else an estimate the app makes and says it made. */
    data class Minutes(val minutes: Int, val fromBook: Boolean, val note: String)
    data class Chosen(val item: Item, val minutes: Minutes, val why: List<String>)
    /** The day as the choice sees it: its date, the planet that rules the weekday, and the Moon's phase ("new", "waxing", "full", "waning"). */
    data class Day(val date: LocalDate, val ruler: String, val moon: Set<String>, val moonWords: String)

    const val SOURCE_LABEL = "From a book"
    const val NOTICE = "These are practices from the tradition in your books; nothing here promises a result, and affirmations are not treatment."
    val BUDGETS = listOf(5, 15, 30, 60)
    val TIMES = listOf("morning", "midday", "evening", "bedtime", "night")
    val PLANETS = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
    val PHYSICAL = setOf("breath", "posture", "movement", "energy", "relaxation")
    val KIND_LABEL = linkedMapOf(
        "affirmation" to "Affirmations", "autosuggestion" to "Autosuggestion", "self_talk" to "Self-talk", "mind_method" to "Mind methods",
        "prayer" to "Prayers and hymns", "spell" to "Spoken spells and charms", "chant" to "Chant and vibration", "breath" to "Breath",
        "posture" to "Posture and stillness", "movement" to "Moving forms", "energy" to "Energy practices", "relaxation" to "Relaxation and sleep",
        "routine" to "Whole routines", "meditation" to "Meditation and visualisation", "unclear" to "Kind unclear")
    private val KIND_NOUN = mapOf("affirmation" to "affirmation", "autosuggestion" to "autosuggestion", "prayer" to "prayer", "spell" to "charm",
        "chant" to "chant", "breath" to "breath practice", "posture" to "posture", "movement" to "moving form", "energy" to "practice",
        "relaxation" to "practice", "routine" to "routine", "meditation" to "meditation", "self_talk" to "practice", "mind_method" to "method")
    fun kindLabel(k: String) = KIND_LABEL[k] ?: k.replace('_', ' ')
    fun noun(k: String) = KIND_NOUN[k] ?: "practice"

    private val SPOKEN = setOf("prayer", "affirmation", "autosuggestion", "chant", "spell", "self_talk")
    /** Prayer families a book ties to an hour or occasion that is neither morning nor bedtime: never put in a set by default. */
    private val OTHER_HOUR = setOf("noon", "sunset", "midnight", "before food", "before work", "before study", "psalm by need", "for the dead and ancestors", "unclear")
    const val ASSUMED_MINUTES = 5
    const val WORDS_PER_MINUTE = 130

    fun minutesFor(x: Item): Minutes {
        x.lengthMin?.let { m -> return Minutes(m, true, "$m min (the book)") }
        if (x.kind in SPOKEN && x.textChars > 0) {
            val reps = (x.count ?: 1).coerceIn(1, 108)
            val m = kotlin.math.ceil(x.textChars / 6.0 * reps / WORDS_PER_MINUTE).toInt().coerceIn(1, 60)
            return Minutes(m, false, "about $m min to say (the app's estimate from the length of the text" + (if (reps > 1) " and the $reps repetitions" else "") + ")")
        }
        return Minutes(ASSUMED_MINUTES, false, "the book gives no length; counted as $ASSUMED_MINUTES min")
    }

    /** The Moon's phase words used by the items, from the engine's phase name. */
    fun moonPhases(phaseName: String, waxing: Boolean): Set<String> = when {
        phaseName.startsWith("New") -> setOf("new", "waxing")
        phaseName.startsWith("Balsamic") -> setOf("new", "waning")
        phaseName.startsWith("Full") -> setOf("full")
        waxing -> setOf("waxing")
        else -> setOf("waning")
    }
    fun day(date: LocalDate, phaseName: String, waxing: Boolean): Day =
        Day(date, DAY_RULER.getValue(date.dayOfWeek), moonPhases(phaseName, waxing), phaseName.lowercase().substringBefore(" /").substringBefore(" ("))

    fun weekdayName(d: DayOfWeek) = d.name.lowercase().replaceFirstChar { it.uppercase() }

    // ---------------------------------------------------------------------------------------------- browsing
    data class Filter(val kind: String? = null, val family: String? = null, val time: String? = null, val planet: String? = null,
                      val maxMinutes: Int? = null, val matchingIds: Set<String>? = null, val showAdult: Boolean = false)

    fun filter(items: List<Item>, f: Filter): List<Item> = items.filter { x ->
        (f.showAdult || !x.adult) && (f.kind == null || x.kind == f.kind) && (f.family == null || x.family == f.family) &&
            (f.time == null || f.time in x.timeOfDay) && (f.planet == null || f.planet in x.planets || planetOfWeekdays(x).contains(f.planet)) &&
            (f.maxMinutes == null || minutesFor(x).minutes <= f.maxMinutes) &&
            (f.matchingIds == null || x.id in f.matchingIds)
    }

    private fun planetOfWeekdays(x: Item): Set<String> = x.weekdays.mapNotNull { w -> runCatching { DAY_RULER[DayOfWeek.valueOf(w.uppercase())] }.getOrNull() }.toSet()

    // ---------------------------------------------------------------------------------------------- sets
    enum class SetKind(val label: String, val time: String, val slots: List<Set<String>>) {
        MORNING("Morning", "morning", listOf(setOf("prayer"), setOf("breath"), setOf("affirmation", "autosuggestion", "self_talk"),
            setOf("meditation", "chant", "mind_method"), setOf("posture", "movement", "energy"))),
        BEDTIME("Bedtime", "bedtime", listOf(setOf("routine"), setOf("relaxation"), setOf("autosuggestion", "affirmation", "self_talk"),
            setOf("prayer"), setOf("meditation", "breath", "chant")))
    }

    /** Whether [it] may go into [set] at all (before weighing). */
    fun eligible(x: Item, set: SetKind, showAdult: Boolean): Boolean {
        if (x.kind == "unclear" || x.kind == "spell" || x.withheld || x.safetyLevel == "demanding" || (x.adult && !showAdult)) return false
        if (set.slots.none { s -> x.kind in s }) return false
        val t = x.timeOfDay
        return when (set) {
            SetKind.MORNING -> when {
                "morning" in t -> true
                t.isNotEmpty() -> false
                x.kind == "relaxation" -> false
                x.kind == "prayer" -> x.family !in OTHER_HOUR && x.family != "before sleep"
                x.kind == "routine" -> x.family == "morning set"
                else -> true }
            SetKind.BEDTIME -> when {
                t.any { it == "bedtime" || it == "night" || it == "evening" } -> true
                t.isNotEmpty() -> false
                x.kind == "prayer" -> x.family !in OTHER_HOUR && x.family !in setOf("on waking", "sunrise")
                x.kind == "routine" -> x.family == "evening review" || x.family == "bedtime set"
                x.kind == "movement" -> false
                else -> true }
        }
    }

    /** The owner's ratings: average of 1..5 per item id. Unrated items weigh 1; 1 star weighs 0.4, 3 stars 1.0, 5 stars 1.6. */
    fun ratingFactor(avg: Double?): Double = if (avg == null) 1.0 else (0.4 + 0.3 * (avg.coerceIn(1.0, 5.0) - 1.0))

    private fun planetMatch(x: Item, d: Day) = d.ruler in x.planets || weekdayName(d.date.dayOfWeek) in x.weekdays
    private fun planetMismatch(x: Item, d: Day) = (x.planets.isNotEmpty() || x.weekdays.isNotEmpty()) && !planetMatch(x, d)
    private fun moonMatch(x: Item, d: Day) = x.lunarPhases.any { it in d.moon }

    fun weight(x: Item, d: Day, set: SetKind, ratings: Map<String, Double>): Double {
        var w = 1.0
        if (planetMatch(x, d)) w += 2.0 else if (planetMismatch(x, d)) w *= 0.25
        if (moonMatch(x, d)) w += 1.0 else if (x.lunarPhases.isNotEmpty()) w *= 0.5
        if (set.time in x.timeOfDay || (set == SetKind.BEDTIME && x.timeOfDay.any { it == "night" || it == "evening" })) w += 1.0
        return w * ratingFactor(ratings[x.id])
    }

    /** 64-bit FNV-1a: stable across devices and runs (String.hashCode is too, but has poor low bits for parity). */
    fun fnv(s: String): Long { var h = -0x340d631b7bdddcdbL; for (c in s) { h = h xor c.code.toLong(); h *= 0x100000001b3L }; return h }
    fun parity(id: String): Int = ((fnv(id) ushr 17) and 1L).toInt()
    private fun unit(s: String): Double = ((fnv(s) ushr 11).toDouble() + 0.5) / (1L shl 53).toDouble()

    /** Why [it] is in today's [set]: only reasons that are true of the data and the day. */
    fun reasons(x: Item, d: Day, set: SetKind, ratings: Map<String, Double>): List<String> = buildList {
        val wd = weekdayName(d.date.dayOfWeek)
        if (d.ruler in x.planets) add("$wd is ${d.ruler}'s day, and this ${noun(x.kind)} is given for ${d.ruler}.")
        else if (wd in x.weekdays) add("The book gives this ${noun(x.kind)} for $wd.")
        val ph = x.lunarPhases.firstOrNull { it in d.moon }
        if (ph != null) add("The Moon is ${d.moonWords} today, and the book gives this for the ${if (ph == "new") "New" else if (ph == "full") "Full" else ph} Moon.")
        val t = x.timeOfDay.firstOrNull { it == set.time } ?: if (set == SetKind.BEDTIME) x.timeOfDay.firstOrNull { it == "night" || it == "evening" } else null
        if (t != null) add("The book gives this for the $t.")
        ratings[x.id]?.let { r -> if (r >= 4.0) add("You rated it %.1f of 5 before.".format(r)) }
        if (isEmpty()) add("The book names no day, Moon or hour for it; it comes up in turn (no item is in the sets of two days running).")
    }

    /**
     * The [set] for [d] within [budget] minutes. Deterministic for the same date, items and ratings. [ratings]: average stars by item id.
     */
    fun build(items: List<Item>, d: Day, set: SetKind, budget: Int, ratings: Map<String, Double> = emptyMap(), showAdult: Boolean = false): List<Chosen> {
        val dayParity = (d.date.toEpochDay() and 1L).toInt()
        val pool = items.asSequence().filter { eligible(it, set, showAdult) && parity(it.id) == dayParity }
            .map { it to minutesFor(it) }.filter { (_, m) -> m.minutes <= budget }
            .map { (x, m) -> Triple(x, m, -ln(unit("${x.id}|${d.date}|${set.name}")) / weight(x, d, set, ratings)) }
            .sortedWith(compareBy({ it.third }, { it.first.id })).toList()
        val chosen = mutableListOf<Chosen>(); var left = budget; val used = HashSet<String>()
        var added = true
        while (added && left > 0) {
            added = false
            for (slot in set.slots) {
                val pick = pool.firstOrNull { (x, m, _) -> x.kind in slot && x.id !in used && m.minutes <= left } ?: continue
                chosen += Chosen(pick.first, pick.second, reasons(pick.first, d, set, ratings)); used += pick.first.id; left -= pick.second.minutes; added = true
                if (left <= 0) break
            }
        }
        return chosen
    }

    fun total(set: List<Chosen>) = set.sumOf { it.minutes.minutes }
}
