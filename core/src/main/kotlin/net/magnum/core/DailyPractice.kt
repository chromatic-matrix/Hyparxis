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
 *    present phase, or for the set's time of day, lowered when it is given for another planet or phase, scaled by the owner's ratings, and
 *    multiplied by FAVOURITE_FACTOR (1.25) when the owner has starred it.
 *  - Slots are filled in a fixed order of kinds (for the morning: prayer, breath, spoken formula, meditation or chant, body), each with the
 *    best item that still fits the time left, until nothing more fits.
 *  - Left out of sets (still in the browser): items of unclear kind, items with a withheld step, items the safety rules mark demanding,
 *    sexual practices unless the owner's switch is on, spells, psalms by need, and prayers whose family ties them to another hour.
 *  - Never in a set, a course or "Continue" (owner's ruling, 16 Dec 2026): flagged workings (harm, binding, compelling: shown in full with
 *    cautions so that they can be recognised) and items the table does not offer as practice (offer = 0: a risk to one's own body).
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
        val textChars: Int = 0,
        /** The words said each time when the item is said [count] times, as the record quotes them ("" when it quotes none). */
        val saying: String = "",
        /** Lines in the original letters, kept whole as the record gives them; lines the record marks as a transliteration; lines it marks as
         *  English (or as the translation of an original). Filled only when one item is opened. */
        val original: List<String> = emptyList(), val translit: List<String> = emptyList(), val english: List<String> = emptyList(),
        /** The tongues of the original and transliterated lines (Hebrew, Arabic, Greek, Latin ...), named by their letters or by the record. */
        val languages: Set<String> = emptySet(),
        /** The app's own English and transliteration for original-tongue words the book leaves untranslated (tools/data/practice_translations.json;
         *  owner's ruling of 15 Dec 2026), never the book's: one line per translated line. [appBasis] says what the English is ("translated for
         *  the app", or "King James Version, Ps 91:1" for an exact verse); [appNote] what was left out and why (also given when nothing could be
         *  translated: names only, or a damaged text). Filled only when one item is opened. */
        val englishApp: List<String> = emptyList(), val translitApp: List<String> = emptyList(), val appBasis: String = "", val appNote: String = "",
        /** Whether the database holds any English for the item (the book's or the app's); known in the browse list, before an item is opened. */
        val englishInDb: Boolean = false,
        /** The row's place in the table (the generator writes each book's items in the record's order): breaks ties within one page. */
        val seq: Int = 0,
        /** A working meant to harm, bind, coerce or compel (the record's ethics flag, or its own words); [flagReason] says which, in plain
         *  words. Shown in full with cautions, never offered (owner's ruling, 16 Dec 2026). */
        val flagged: Boolean = false, val flagReason: String = "",
        /** False when the table does not offer the item as a practice (every flagged item, and items the record marks not to offer). */
        val offer: Boolean = true,
        /** A reprint of another item's words (source_pair "same_text", tools/gen_source_pairs.py): the original's id and the basis. Such an
         *  item is listed once, under the original: left out of browsing and sets, and its page says "same text as". */
        val sameAs: String = "", val sameAsNote: String = "") {
        val hasOriginal get() = languages.isNotEmpty()
        /** English lines from the book or from the app's translation. */
        val hasEnglish get() = englishInDb || english.isNotEmpty() || englishApp.isNotEmpty()
        val adult get() = "adult" in flags
        val withheld get() = "withheld" in flags
        /** Physical items show their safety fields before anything else (law 3). */
        val physical get() = kind in PHYSICAL || safetyLevel.isNotBlank() || withheld
        val pageLabel: String get() = when {
            pageBasis == "txt" || page.startsWith("txt", ignoreCase = true) -> if (page.startsWith("txt", ignoreCase = true)) page else "txt line $page"
            pageBasis == "printed" -> "p. $page (printed)"
            else -> "pdf p. $page" }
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
    /** The shortest time the app counts for one saying of a formula, however short (a breath and the name). */
    const val MIN_SECONDS_PER_SAYING = 2.0

    /** Words in [s]: runs of characters that hold a letter or digit ("..." is not a word). */
    fun wordCount(s: String): Int = s.split(Regex("\\s+")).count { w -> w.any { it.isLetterOrDigit() } }

    /**
     * The time an item takes. The book's own length always wins. When the record gives a count (say it 213 times), the time is one saying
     * times the count: one saying is the phrase the record quotes beside that count ([Item.saying]) or, when it quotes none, the item's whole
     * text, read at [WORDS_PER_MINUTE] and never under [MIN_SECONDS_PER_SAYING] seconds. Otherwise a spoken item takes the time to read
     * its text once, and anything else is counted as [ASSUMED_MINUTES]. Every estimate says it is the app's.
     */
    fun minutesFor(x: Item): Minutes {
        x.lengthMin?.takeIf { it > 0 }?.let { m -> return Minutes(m, true, "$m min (the book)") }
        val reps = x.count?.takeIf { it > 1 }
        if (reps != null && (x.kind in SPOKEN || x.saying.isNotBlank())) {
            val words = if (x.saying.isNotBlank()) wordCount(x.saying).toDouble() else x.textChars / 6.0
            if (words > 0) {
                val secs = maxOf(MIN_SECONDS_PER_SAYING, words * 60.0 / WORDS_PER_MINUTE)
                val m = kotlin.math.ceil(secs * reps / 60.0).toInt().coerceAtLeast(1)
                return Minutes(m, false, "about $m min for $reps times (the app's estimate)")
            }
        }
        if (x.kind in SPOKEN && x.textChars > 0) {
            val m = kotlin.math.ceil(x.textChars / 6.0 / WORDS_PER_MINUTE).toInt().coerceIn(1, 60)
            return Minutes(m, false, "about $m min to say once (the app's estimate from the length of the text)")
        }
        return Minutes(ASSUMED_MINUTES, false, "the book gives no length; counted as $ASSUMED_MINUTES min")
    }

    // ---------------------------------------------------------------------------------------------- tongues
    /** What the item screen shows of the words: English (the record's English and its other lines), the original, or both. */
    enum class Tongue(val label: String) { ENGLISH("English"), ORIGINAL("Original"), BOTH("Both") }
    data class Block(val label: String, val lines: List<String>)
    const val WORDS_LABEL = "Words, as the record gives them"
    const val ENGLISH_LABEL = "English (from the book)"
    const val TRANSLIT_LABEL = "Transliteration (from the book)"
    fun originalLabel(x: Item) = "Original" + (x.languages.takeIf { it.isNotEmpty() }?.joinToString(", ", " (", ")") ?: "")
    const val APP_TRANSLIT_LABEL = "Transliteration (the app's, not from the book)"
    const val APP_NOTE_LABEL = "Note on the app's English"
    const val APP_BASIS_DEFAULT = "translated for the app"
    /** The heading of the app's English: says where it comes from and that it is not the book's. */
    fun appEnglishLabel(basis: String): String = when {
        basis.isBlank() || basis == APP_BASIS_DEFAULT -> "English (translated for the app; not from the book)"
        basis.startsWith("King James Version") -> "English ($basis)"
        else -> "English ($basis; not from the book)"
    }
    /** A stored multi-line column (one line per translated line) as lines. */
    fun appLines(s: String?): List<String> = (s ?: "").split('\n').map { it.trim() }.filter { it.isNotEmpty() }

    /**
     * The labelled blocks of words to show for [t]. Items with no original or transliteration always show their English and other lines.
     * The app's own English and transliteration come beneath the book's blocks, each under a heading that says it is not from the book:
     * English shows the app's English, Original the app's transliteration, Both shows both; the note on them follows whenever one is shown
     * (or, when the app could translate nothing, in place of them).
     */
    fun blocks(x: Item, t: Tongue): List<Block> {
        val orig = Block(originalLabel(x), x.original); val tr = Block(TRANSLIT_LABEL, x.translit)
        val en = Block(ENGLISH_LABEL, x.english); val other = Block(WORDS_LABEL, x.words)
        val appEn = Block(appEnglishLabel(x.appBasis), x.englishApp); val appTr = Block(APP_TRANSLIT_LABEL, x.translitApp)
        val show = when {
            x.original.isEmpty() && x.translit.isEmpty() -> listOf(en, other)
            t == Tongue.ENGLISH -> listOf(en, other, appEn)
            t == Tongue.ORIGINAL -> listOf(orig, tr, appTr)
            else -> listOf(orig, tr, en, other, appEn, appTr)
        }.filter { it.lines.isNotEmpty() }
        val appShown = show.any { it === appEn || it === appTr }
        val noteFits = x.appNote.isNotBlank() && (x.original.isNotEmpty() || x.translit.isNotEmpty()) && (appShown || (x.englishApp.isEmpty() && x.translitApp.isEmpty()))
        return if (noteFits) show + Block(APP_NOTE_LABEL, listOf(x.appNote)) else show
    }

    /** Letters outside the Latin alphabet (Greek, Coptic, Hebrew, Arabic, Syriac, Devanagari, Ethiopic, Chinese): never given to the phone's voice. */
    private val NON_LATIN = Regex("[\\u0370-\\u03FF\\u1F00-\\u1FFF\\u2C80-\\u2CFF\\u0590-\\u05FF\\uFB1D-\\uFB4F\\u0600-\\u06FF\\u0750-\\u077F\\uFB50-\\uFDFF\\uFE70-\\uFEFF\\u0700-\\u074F\\u0900-\\u097F\\u1200-\\u137F\\u4E00-\\u9FFF]+")
    fun withoutOriginalLetters(s: String): String = s.replace(NON_LATIN, " ").replace(Regex("[(\\[]\\s*[)\\]]"), " ").replace(Regex("\\s+"), " ").trim()

    /**
     * What "Read aloud" says: the title, the record's English, the app's English and the record's other lines (or the steps when there are
     * none). With [withTranslit], also the lines marked as transliteration (the book's, then the app's). Original letters are never spoken:
     * the phone's voice would only guess at them, and nothing is said about them.
     */
    fun speakable(x: Item, withTranslit: Boolean = false): String {
        val body = (x.english + x.englishApp + x.words).ifEmpty { x.steps }
        return (listOf(x.title) + body + (if (withTranslit) x.translit + x.translitApp else emptyList())).map(::withoutOriginalLetters).filter { it.isNotBlank() }.joinToString(". ")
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
    /** [tongue]: null for all, [ANY_TONGUE] for items with an original tongue, or one tongue. [favourites]: when given, only these ids. */
    data class Filter(val kind: String? = null, val family: String? = null, val time: String? = null, val planet: String? = null,
                      val maxMinutes: Int? = null, val matchingIds: Set<String>? = null, val showAdult: Boolean = false,
                      val tongue: String? = null, val favourites: Set<String>? = null,
                      /** Only items with English lines, the book's or the app's translation. */
                      val hasEnglish: Boolean = false,
                      /** Flagged workings (harm, binding, compelling) are listed only when the owner's switch is on (off by default). */
                      val showFlagged: Boolean = false)
    const val ANY_TONGUE = "*"
    /** Shown on every flagged working (owner's ruling, 16 Dec 2026). */
    const val FLAGGED_NOTE = "Kept so that you can recognise such a working and understand it. The app never puts it in a set or a course."
    /** Shown on an item the table does not offer as practice (a risk to one's own body). */
    const val NOT_OFFERED_NOTE = "Shown as the source prints it. The app does not offer this as a practice."

    fun filter(items: List<Item>, f: Filter): List<Item> = items.filter { x ->
        x.sameAs.isEmpty() && (f.showAdult || !x.adult) && (f.showFlagged || !x.flagged) && (f.kind == null || x.kind == f.kind) && (f.family == null || x.family == f.family) &&
            (f.time == null || f.time in x.timeOfDay) && (f.planet == null || f.planet in x.planets || planetOfWeekdays(x).contains(f.planet)) &&
            (f.maxMinutes == null || minutesFor(x).minutes <= f.maxMinutes) &&
            (f.matchingIds == null || x.id in f.matchingIds) &&
            (f.tongue == null || (if (f.tongue == ANY_TONGUE) x.hasOriginal else f.tongue in x.languages)) &&
            (f.favourites == null || x.id in f.favourites) &&
            (!f.hasEnglish || x.hasEnglish)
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
        if (x.flagged || !x.offer || x.sameAs.isNotEmpty()) return false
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

    /** A favourite weighs this much more in the choice of a set: a little, so favourites come up more often without crowding out the rest. */
    const val FAVOURITE_FACTOR = 1.25

    fun weight(x: Item, d: Day, set: SetKind, ratings: Map<String, Double>, favourites: Set<String> = emptySet()): Double {
        var w = 1.0
        if (planetMatch(x, d)) w += 2.0 else if (planetMismatch(x, d)) w *= 0.25
        if (moonMatch(x, d)) w += 1.0 else if (x.lunarPhases.isNotEmpty()) w *= 0.5
        if (set.time in x.timeOfDay || (set == SetKind.BEDTIME && x.timeOfDay.any { it == "night" || it == "evening" })) w += 1.0
        return w * ratingFactor(ratings[x.id]) * (if (x.id in favourites) FAVOURITE_FACTOR else 1.0)
    }

    /** 64-bit FNV-1a: stable across devices and runs (String.hashCode is too, but has poor low bits for parity). */
    fun fnv(s: String): Long { var h = -0x340d631b7bdddcdbL; for (c in s) { h = h xor c.code.toLong(); h *= 0x100000001b3L }; return h }
    fun parity(id: String): Int = ((fnv(id) ushr 17) and 1L).toInt()
    private fun unit(s: String): Double = ((fnv(s) ushr 11).toDouble() + 0.5) / (1L shl 53).toDouble()

    /** Why [it] is in today's [set]: only reasons that are true of the data and the day. */
    fun reasons(x: Item, d: Day, set: SetKind, ratings: Map<String, Double>, favourites: Set<String> = emptySet()): List<String> = buildList {
        val wd = weekdayName(d.date.dayOfWeek)
        if (d.ruler in x.planets) add("$wd is ${d.ruler}'s day, and this ${noun(x.kind)} is given for ${d.ruler}.")
        else if (wd in x.weekdays) add("The book gives this ${noun(x.kind)} for $wd.")
        val ph = x.lunarPhases.firstOrNull { it in d.moon }
        if (ph != null) add("The Moon is ${d.moonWords} today, and the book gives this for the ${if (ph == "new") "New" else if (ph == "full") "Full" else ph} Moon.")
        val t = x.timeOfDay.firstOrNull { it == set.time } ?: if (set == SetKind.BEDTIME) x.timeOfDay.firstOrNull { it == "night" || it == "evening" } else null
        if (t != null) add("The book gives this for the $t.")
        ratings[x.id]?.let { r -> if (r >= 4.0) add("You rated it %.1f of 5 before.".format(r)) }
        if (isEmpty()) add("The book names no day, Moon or hour for it; it comes up in turn (no item is in the sets of two days running).")
        if (x.id in favourites) add("It is one of your favourites, so it comes up a little more often.")
    }

    /**
     * The [set] for [d] within [budget] minutes. Deterministic for the same date, items and ratings. [ratings]: average stars by item id.
     */
    fun build(items: List<Item>, d: Day, set: SetKind, budget: Int, ratings: Map<String, Double> = emptyMap(), showAdult: Boolean = false,
              favourites: Set<String> = emptySet()): List<Chosen> {
        val dayParity = (d.date.toEpochDay() and 1L).toInt()
        val pool = items.asSequence().filter { eligible(it, set, showAdult) && parity(it.id) == dayParity }
            .map { it to minutesFor(it) }.filter { (_, m) -> m.minutes <= budget }
            .map { (x, m) -> Triple(x, m, -ln(unit("${x.id}|${d.date}|${set.name}")) / weight(x, d, set, ratings, favourites)) }
            .sortedWith(compareBy({ it.third }, { it.first.id })).toList()
        val chosen = mutableListOf<Chosen>(); var left = budget; val used = HashSet<String>()
        var added = true
        while (added && left > 0) {
            added = false
            for (slot in set.slots) {
                val pick = pool.firstOrNull { (x, m, _) -> x.kind in slot && x.id !in used && m.minutes <= left } ?: continue
                chosen += Chosen(pick.first, pick.second, reasons(pick.first, d, set, ratings, favourites)); used += pick.first.id; left -= pick.second.minutes; added = true
                if (left <= 0) break
            }
        }
        return chosen
    }

    fun total(set: List<Chosen>) = set.sumOf { it.minutes.minutes }
}
