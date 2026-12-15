package net.magnum.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.chrono.HijrahDate
import java.time.temporal.ChronoField
import java.time.temporal.JulianFields

/**
 * Calendar keys and name reckonings for the Daniel almanac (Malhamat Daniyal) as the owner's copy prints it
 * (ARCHIVE-UPLD-2026D-12; pdf pages in the data file). This object only computes the KEYS the book's tables are
 * looked up by; the omen texts are in assets/daniel.json. Where the book does not fix a convention, the choice is
 * a named option here, never a silent default:
 *  - Syriac (Rumi) months are solar months. Today they are the Levant's names for the Gregorian months; the old
 *    reckoning ran on the Julian calendar. Both are offered.
 *  - "Day of the lunar month" is read from the Umm al-Qura civil calendar (java.time HijrahDate). A month begun by
 *    sighting the crescent can differ from it by a day.
 *  - The book does not say which New Year its "day of entry" table means; three are offered.
 */
object Daniel {
    /** Syriac month names in Gregorian month order (index 0 = January). */
    val SYRIAC = listOf("Kanun al-Thani", "Shubat", "Adhar", "Nisan", "Ayyar", "Haziran", "Tammuz", "Ab", "Aylul", "Tishrin al-Awwal", "Tishrin al-Thani", "Kanun al-Awwal")
    val HIJRI = listOf("Muharram", "Safar", "Rabi' al-Awwal", "Rabi' al-Thani", "Jumada al-Ula", "Jumada al-Akhira", "Rajab", "Sha'ban", "Ramadan", "Shawwal", "Dhu al-Qa'da", "Dhu al-Hijja")
    val SIGNS = net.magnum.core.SIGNS
    /** The planet order the book counts names against (pdf 48); the seventh, Saturn, is the reader's inference, flagged in the UI. */
    val PLANET_COUNT = listOf("Sun", "Moon", "Mars", "Mercury", "Jupiter", "Venus", "Saturn")

    /** Year, month, day of [d] in the Julian calendar (the old reckoning of the Syriac months), from the Julian Day Number. */
    fun julian(d: LocalDate): Triple<Int, Int, Int> {
        val jdn = d.getLong(JulianFields.JULIAN_DAY)
        val c = jdn + 32082; val dd = (4 * c + 3) / 1461; val e = c - 1461 * dd / 4; val m = (5 * e + 2) / 153
        return Triple((dd - 4800 + m / 10).toInt(), (m + 3 - 12 * (m / 10)).toInt(), (e - (153 * m + 2) / 5 + 1).toInt())
    }
    /** The Julian-calendar date y-m-d as a (proleptic Gregorian) LocalDate. */
    fun fromJulian(y: Int, m: Int, d: Int): LocalDate {
        val a = (14 - m) / 12; val yy = y + 4800 - a; val mm = m + 12 * a - 3
        val jdn = d + (153 * mm + 2) / 5 + 365L * yy + yy / 4 - 32083
        return LocalDate.MIN.with(JulianFields.JULIAN_DAY, jdn)
    }

    data class SolarDay(val month: Int, val day: Int, val name: String)
    /** The Syriac month and day of [d]: Gregorian months by default, Julian with [old]. */
    fun syriac(d: LocalDate, old: Boolean = false): SolarDay =
        if (old) julian(d).let { SolarDay(it.second, it.third, SYRIAC[it.second - 1]) } else SolarDay(d.monthValue, d.dayOfMonth, SYRIAC[d.monthValue - 1])

    data class LunarDay(val day: Int, val month: Int, val year: Int) { val monthName get() = HIJRI[month - 1] }
    /** Day of the lunar month by the Umm al-Qura civil calendar; null outside the years that calendar's tables cover. */
    fun lunarDay(d: LocalDate): LunarDay? = runCatching { HijrahDate.from(d).let { LunarDay(it.get(ChronoField.DAY_OF_MONTH), it.get(ChronoField.MONTH_OF_YEAR), it.get(ChronoField.YEAR)) } }.getOrNull()

    enum class NewYear(val label: String, val about: String) {
        TISHRIN("1 Tishrin al-Awwal (October)", "The Syriac year. The translator's own gloss on pdf 55 points here."),
        JANUARY("1 Kanun al-Thani (January)", "The civil year."),
        MUHARRAM("1 Muharram", "The Hijri year (Umm al-Qura civil calendar). The damaged rule on pdf 55 also mentions Muharram.")
    }
    /** The most recent New Year of the chosen kind on or before [today]; its weekday is the key of the "day of entry" table. null if not computable. */
    fun yearEntry(kind: NewYear, today: LocalDate, old: Boolean = false): LocalDate? = when (kind) {
        NewYear.MUHARRAM -> runCatching { HijrahDate.from(today).with(ChronoField.DAY_OF_YEAR, 1).let { LocalDate.from(it) } }.getOrNull()
        else -> {
            val m = if (kind == NewYear.TISHRIN) 10 else 1
            val y = if (old) julian(today).first else today.year
            fun at(yr: Int) = if (old) fromJulian(yr, m, 1) else LocalDate.of(yr, m, 1)
            at(y).let { if (it.isAfter(today)) at(y - 1) else it }
        }
    }
    fun weekdayName(d: DayOfWeek): String = d.name.lowercase().replaceFirstChar { it.uppercase() }

    data class Reckoning(val sum: Int, val divisor: Int, val remainder: Int, val result: String?, val note: String)
    /** pdf 17: the name's abjad sum cast out by twelves points to a sign counted from Aries. The book does not say what no remainder means. */
    fun birthSign(name: String, rules: Arabic.Rules = Arabic.Rules()): Reckoning? {
        val s = Arabic.abjad(name, rules); if (s <= 0) return null; val r = s % 12
        return Reckoning(s, 12, r, if (r == 0) null else SIGNS[r - 1],
            if (r == 0) "No remainder: the book does not say which sign this means. The usual convention in this kind of reckoning is the twelfth sign (Pisces); that is not from this book."
            else "Remainder $r: the ${ordinal(r)} sign counted from Aries.")
    }
    /** pdf 48: the name and the father's name summed and counted off against Sun, Moon, Mars, Mercury, Jupiter, Venus, then "seven". */
    fun rulingPlanet(name: String, father: String, rules: Arabic.Rules = Arabic.Rules()): Reckoning? {
        val a = Arabic.abjad(name, rules); val b = Arabic.abjad(father, rules); if (a <= 0 || b <= 0) return null
        val s = a + b; val r = s % 7
        return Reckoning(s, 7, r, PLANET_COUNT[if (r == 0) 6 else r - 1],
            if (r == 0) "No remainder, read as the seventh. The book numbers six planets and then says \"seven\" without naming Saturn; Saturn is the reader's inference."
            else "Remainder $r: the ${ordinal(r)} in the book's order Sun, Moon, Mars, Mercury, Jupiter, Venus.")
    }
    /** Arabic weekday names, Sunday first, written with the article (the book does not print the spellings or say whether the article counts). */
    val WEEKDAYS_AR = listOf("الأحد", "الاثنين", "الثلاثاء", "الأربعاء", "الخميس", "الجمعة", "السبت")
    /** pdf 12: the traveller's name and the weekday's name summed and cast out by threes. The printed "remainder three" cannot occur. */
    fun travel(name: String, weekday: DayOfWeek, rules: Arabic.Rules = Arabic.Rules()): Reckoning? {
        val a = Arabic.abjad(name, rules); if (a <= 0) return null
        val s = a + Arabic.abjad(WEEKDAYS_AR[weekday.value % 7], rules); val r = s % 3
        return Reckoning(s, 3, r, when (r) { 1 -> "His objective will be achieved"; 2 -> "He should not travel"; else -> "He should not travel, for there is harm in it" },
            "Remainder $r. The weekday is counted as ${WEEKDAYS_AR[weekday.value % 7]}; the book gives no spelling, so this is the reader's choice. The book also lists a \"remainder three\" (outcome uncertain), which division by three cannot give.")
    }
    /** pdf 13: the course of an illness by the weekday it began on (a historical omen, not medical guidance). */
    val ILLNESS = mapOf(DayOfWeek.SUNDAY to "Mild; if prolonged it may become severe; if it continues three days the person recovers.",
        DayOfWeek.MONDAY to "If the illness is in the belly, recovery in six or seven days.", DayOfWeek.TUESDAY to "Dangerous; fever and chills; if it lasts until the eighth day the person recovers.",
        DayOfWeek.WEDNESDAY to "Danger of fever for twelve days.", DayOfWeek.THURSDAY to "Mild; recovery hoped for within thirteen days.",
        DayOfWeek.FRIDAY to "Mild on Friday (the sentence is damaged in the book).", DayOfWeek.SATURDAY to "A lengthy sickness (the sentence is damaged in the book).")
    private fun ordinal(n: Int) = listOf("first", "second", "third", "fourth", "fifth", "sixth", "seventh", "eighth", "ninth", "tenth", "eleventh", "twelfth")[n - 1]
}
