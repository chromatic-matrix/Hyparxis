package net.magnum.core

import java.time.LocalDate

/**
 * Books and courses in Daily practice (owner's quiz 3, 16 Dec 2026). Pure logic only; the screen keeps progress on the phone.
 *
 *  - [bookStats]: honest counts per source book, computed from the table: total items, items the Morning or Bedtime set may use
 *    ([DailyPractice.eligible]), items by kind, items with an original tongue, items flagged adult, items withheld, and the rights the
 *    table records. Books are sorted by usable items: that number is the book's "rating" here, and it measures how much of the book the
 *    sets can use, not the book's worth.
 *  - [course]: one book's items in the book's own order (pdf or printed page, or the plain-text line where the page field holds
 *    "txt lines a-b"; ties kept in the table's order), divided into days that fit a daily time. Flagged workings, items not offered as
 *    practice, spells, items flagged adult and withheld items are not in a course; they are counted, never dropped silently.
 *  - [review]: every [REVIEW_EVERY]th day begins with a short review of items from earlier days, chosen by a fixed hash (the same every time).
 *  - [streak]: consecutive calendar days with a course day done (any book), up to today, or up to yesterday when today has none yet.
 */
object CourseOfPractice {
    const val REVIEW_EVERY = 5
    const val REVIEW_SIZE = 3
    const val RATING_NOTE = "The number beside each book is how many of its items the Morning and Bedtime sets can use, by the same rules the sets use. " +
        "It shows how much of the book is usable here, not how good the book is."

    // ---------------------------------------------------------------------------------------------- order in the book
    /** Where an item sits in its book: [group] 0 for roman front-matter pages, 1 for page numbers, 2 for plain-text lines, 3 for anything else. */
    data class Locator(val group: Int, val first: Int, val last: Int)

    private val TXT = Regex("^\\s*txt\\s+lines?\\s*(\\d+)(?:\\s*[-\\u2013]\\s*(\\d+))?", RegexOption.IGNORE_CASE)
    private val NUM = Regex("(\\d+)(?:\\s*[-\\u2013]\\s*(\\d+))?")
    private val ROMAN = Regex("^\\s*([ivxlcdm]+)\\b", RegexOption.IGNORE_CASE)

    fun roman(s: String): Int {
        val v = mapOf('i' to 1, 'v' to 5, 'x' to 10, 'l' to 50, 'c' to 100, 'd' to 500, 'm' to 1000)
        var total = 0; var prev = 0
        for (ch in s.lowercase().reversed()) { val n = v[ch] ?: return 0; if (n < prev) total -= n else { total += n; prev = n } }
        return total
    }

    /** Reads a page field: "12", "12-14", "pdf 7", "xii", or "txt lines 494-507" / "txt line 12". */
    fun locator(page: String): Locator {
        TXT.find(page)?.let { m -> val a = m.groupValues[1].toInt(); return Locator(2, a, m.groupValues[2].toIntOrNull() ?: a) }
        ROMAN.find(page)?.let { m -> if (NUM.find(page) == null) roman(m.groupValues[1]).takeIf { it > 0 }?.let { return Locator(0, it, it) } }
        NUM.find(page)?.let { m -> val a = m.groupValues[1].toInt(); return Locator(1, a, m.groupValues[2].toIntOrNull() ?: a) }
        return Locator(3, 0, 0)
    }

    /** Where an item's page basis says the number is a plain-text line (the generator writes "txt" for those). */
    private fun locatorOf(x: DailyPractice.Item): Locator {
        val l = locator(x.page)
        return if (x.pageBasis == "txt" && l.group == 1) l.copy(group = 2) else l
    }

    /** The book's own order: by locator, then the table's order, then id. Stable whatever order the list comes in. */
    fun ordered(items: List<DailyPractice.Item>): List<DailyPractice.Item> =
        items.map { it to locatorOf(it) }.sortedWith(compareBy({ it.second.group }, { it.second.first }, { it.second.last }, { it.first.seq }, { it.first.id })).map { it.first }

    // ---------------------------------------------------------------------------------------------- what a course leaves out
    /** Why an item is not in a course, or null when it is. Each item is counted once, under the first reason that fits. */
    fun outReason(x: DailyPractice.Item): String? = when {
        x.flagged -> OUT_FLAGGED
        !x.offer -> OUT_NOT_OFFERED
        x.withheld -> OUT_WITHHELD
        x.kind == "spell" -> OUT_SPELL
        x.adult -> OUT_ADULT
        else -> null
    }
    const val OUT_FLAGGED = "flagged workings (harm, binding, compelling)"
    const val OUT_NOT_OFFERED = "not offered as a practice"
    const val OUT_WITHHELD = "method withheld"
    const val OUT_SPELL = "spells and charms"
    const val OUT_ADULT = "flagged adult"

    // ---------------------------------------------------------------------------------------------- course
    data class Day(val n: Int, val items: List<DailyPractice.Item>, val minutes: Int)
    data class Course(val archiveId: String, val book: String, val budget: Int, val days: List<Day>, val out: Map<String, Int>) {
        val itemCount get() = days.sumOf { it.items.size }
        val outCount get() = out.values.sum()
    }

    /**
     * Fills days in book order: each day takes the next items while their minutes ([DailyPractice.minutesFor]) fit [budget]. An item longer
     * than the budget gets a day of its own, so nothing is skipped. Days are numbered from 1.
     */
    fun divide(items: List<DailyPractice.Item>, budget: Int): List<Day> {
        require(budget > 0)
        val days = mutableListOf<Day>(); var cur = mutableListOf<DailyPractice.Item>(); var used = 0
        for (x in items) {
            val m = DailyPractice.minutesFor(x).minutes
            if (cur.isNotEmpty() && used + m > budget) { days += Day(days.size + 1, cur, used); cur = mutableListOf(); used = 0 }
            cur += x; used += m
        }
        if (cur.isNotEmpty()) days += Day(days.size + 1, cur, used)
        return days
    }

    /** The course of one book ([bookItems] all share an archive id). */
    fun course(bookItems: List<DailyPractice.Item>, budget: Int): Course {
        val first = bookItems.firstOrNull()
        val (inside, outside) = bookItems.partition { outReason(it) == null }
        val out = outside.groupingBy { outReason(it)!! }.eachCount().toSortedMap()
        return Course(first?.archiveId ?: "", first?.book ?: "", budget, divide(ordered(inside), budget), out)
    }

    /** The first day not yet done (1-based), or null when every day is done. */
    fun currentDay(c: Course, done: Set<Int>): Int? = c.days.firstOrNull { it.n !in done }?.n

    fun isReviewDay(n: Int) = n > 1 && n % REVIEW_EVERY == 0

    /** On a review day, up to [REVIEW_SIZE] items from the days before [n], chosen by a fixed hash and shown in book order; else empty. */
    fun review(c: Course, n: Int): List<DailyPractice.Item> {
        if (!isReviewDay(n)) return emptyList()
        val earlier = c.days.filter { it.n < n }.flatMap { it.items }
        val picked = earlier.sortedWith(compareBy({ DailyPractice.fnv("${c.archiveId}|$n|${it.id}") }, { it.id })).take(REVIEW_SIZE).map { it.id }.toSet()
        return earlier.filter { it.id in picked }
    }

    /** Consecutive calendar days in [dates] ending today, or ending yesterday when today has none yet; 0 when neither. */
    fun streak(dates: Collection<LocalDate>, today: LocalDate): Int {
        val set = dates.toHashSet()
        var d = if (today in set) today else today.minusDays(1)
        var n = 0
        while (d in set) { n++; d = d.minusDays(1) }
        return n
    }

    // ---------------------------------------------------------------------------------------------- books
    data class BookStats(val archiveId: String, val book: String, val author: String, val total: Int, val usable: Int,
                         val byKind: List<Pair<String, Int>>, val withOriginal: Int, val adult: Int, val withheld: Int, val rights: List<String>,
                         /** Items a course of this book would hold. */
                         val inCourse: Int,
                         /** Flagged workings (harm, binding, compelling) in this book. */
                         val flagged: Int = 0)

    /** Counts per book, sorted by usable items (most first), then total, then title. */
    fun bookStats(items: List<DailyPractice.Item>, showAdult: Boolean): List<BookStats> =
        items.groupBy { it.archiveId }.map { (aid, xs) ->
            val f = xs.first()
            BookStats(aid, f.book, f.author, xs.size,
                xs.count { DailyPractice.eligible(it, DailyPractice.SetKind.MORNING, showAdult) || DailyPractice.eligible(it, DailyPractice.SetKind.BEDTIME, showAdult) },
                xs.groupingBy { it.kind }.eachCount().entries.sortedWith(compareBy({ -it.value }, { it.key })).map { it.key to it.value },
                xs.count { it.hasOriginal }, xs.count { it.adult }, xs.count { it.withheld },
                xs.map { it.rights.ifBlank { "not recorded" } }.distinct().sorted(), xs.count { outReason(it) == null }, xs.count { it.flagged })
        }.sortedWith(compareBy({ -it.usable }, { -it.total }, { it.book }))

    /** Plain words for the rights the table records. */
    fun rightsWords(r: String): String = when (r) {
        "public domain" -> "public domain"
        "paraphrase" -> "in copyright: restated, short quotations only"
        "quoted public domain" -> "in copyright, quoting an older public-domain text whole"
        "paraphrase; words public domain" -> "in copyright: restated, with the public-domain words as printed"
        else -> r
    }
}
