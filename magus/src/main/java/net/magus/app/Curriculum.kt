package net.magus.app

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/** Time in grade against the book's recommended minimum (Cicero, Self-Initiation, p. 40). The book's guidance; the arithmetic is the app's. */
object Curriculum {
    data class Progress(val monthsDone: Int, val daysDone: Long, val minimumMonths: Int?, val eligibleOn: LocalDate?, val ready: Boolean)
    fun progress(start: LocalDate, today: LocalDate, minimumMonths: Int?): Progress {
        val days = ChronoUnit.DAYS.between(start, today).coerceAtLeast(0)
        val months = ChronoUnit.MONTHS.between(start, today).toInt().coerceAtLeast(0)
        val eligible = minimumMonths?.let { start.plusMonths(it.toLong()) }
        return Progress(months, days, minimumMonths, eligible, eligible != null && !today.isBefore(eligible))
    }
}
