package net.magus.app

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * The Abramelin preparation as a daily schedule (Mathers, Sacred Magic of Abramelin, pp. 28–44, public domain).
 * A "Moon" is a lunar month of 29.530588 days, counted from the chosen start (the book: the first morning after Passover/Easter,
 * ending about Tabernacles, i.e. six lunar months). The tasks are the book's; the arithmetic of dates is the app's.
 */
object Regimen {
    const val MOON = 29.530588
    data class Task(val key: String, val text: String, val page: String)
    data class Day(val dayNumber: Int, val moon: Int?, val phase: Int?, val ceremonialDay: Int?, val praiseDay: Int?, val title: String, val tasks: List<Task>)

    /** Day 1 is the start date. Before the start, or after the week of praise, returns a day with no tasks. */
    fun day(start: LocalDate, date: LocalDate): Day {
        val n = ChronoUnit.DAYS.between(start, date).toInt() + 1
        if (n < 1) return Day(n, null, null, null, null, "Not begun: starts ${start}", emptyList())
        val prepDays = Math.round(6 * MOON).toInt()            // 177 days
        val sat = date.dayOfWeek == DayOfWeek.SATURDAY
        if (n <= prepDays) {
            val moon = minOf(6, ((n - 1) / MOON).toInt() + 1); val phase = (moon + 1) / 2
            val t = mutableListOf<Task>()
            val firstDayOfPhase3 = moon == 5 && ((n - 1) / MOON).toInt() == 4 && (n - 1 - (4 * MOON)) < 1
            if (firstDayOfPhase3) t += Task("consecration", "Consecrate the Oratory, vestments and yourself with the Sacred Oil, this morning", "35")
            t += Task("morning", "Morning prayer in the Oratory, a quarter of an hour before sunrise", "30")
            if (phase == 3) t += Task("noon", "Midday prayer, before dining", "32")
            t += Task("evening", "Evening prayer, after sunset", "30")
            if (phase == 3) t += Task("perfume", "Perfume on the altar with every prayer", "35")
            if (phase >= 2) t += Task("wash", "Wash hands and face before entering the Oratory", "31")
            if (phase == 1) t += Task("study", "Study of Scripture, about two hours after dinner", "30")
            if (sat) {
                t += Task("linen", "Sabbath eve: change bed linen and clothes, wash, perfume the chamber", "30-31")
                if (phase < 3) t += Task("satperfume", "Burn perfume with the morning and evening prayers", "35")
                if (phase == 2) t += Task("fast", "Qabalistic fast and full wash (Sabbath eve)", "31")
            }
            return Day(n, moon, phase, null, null, "Moon $moon of 6 · Phase $phase", t)
        }
        val c = n - prepDays
        if (c <= 6) {
            val t = if (c <= 3) listOf(Task("angel$c", when (c) {
                1 -> "Day 1: in the mourning robe, with the child, invoke the Angel"
                2 -> "Day 2: prolonged prayer two to three hours; again at noon and evening"
                else -> "Day 3: in the white vestment give thanks; the Angel appears and instructs"
            }, "21, 36"))
            else listOf(Task("spirits$c", when (c) {
                4 -> "Day 4 (before dawn, fasting): convocation of the Four Superior Princes"
                5 -> "Day 5: convocation of the Eight Sub-Princes"
                else -> "Day 6: the servient spirits; oaths on the wand and the symbols"
            }, "37-38, 44"), Task("license$c", "License to depart; cense the terrace", "39, 41"))
            return Day(n, null, null, c, null, "Ceremonial day $c", t)
        }
        val p = c - 6
        if (p <= 7) return Day(n, null, null, null, p, "Week of praise, day $p",
            listOf(Task("praise$p", "Praise God; no servile work and no convocations", "44")))
        return Day(n, null, null, null, null, "Operation complete", listOf(Task("commemorate", "Commemorate the grace yearly", "44")).filter { date.dayOfYear == start.plusDays((prepDays + 13).toLong()).dayOfYear })
    }
}
