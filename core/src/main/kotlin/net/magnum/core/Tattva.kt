package net.magnum.core

import java.time.Duration
import java.time.ZonedDateTime

/**
 * The five tattvas as the owner's copy of Regardie's Golden Dawn (7th edition) gives them, and which one is "in course".
 * Names, elements, symbols and colours: pdf p. 767. The book makes two statements about the course and they are kept apart here:
 *  - p. 767 (Regardie's text): Akasa is strongest at sunrise and lasts two hours, then Vayu, Tejas, Apas and Prithivi for two hours
 *    each, after which the cycle begins again with Akasa;
 *  - p. 792 (note by V.H. Soror Vestigia Nulla Retrorsum): "Akasa always begins with sunrise and lasts twenty-four minutes", followed by
 *    Vayu, Tejas, Apas and Prithivi for twenty-four minutes each (the note stops there; the same order is repeated here through the day,
 *    which fits p. 767's fivefold division of each tattva but is not stated in the note).
 * Nothing is merged: [now] returns both readings.
 */
object Tattva {
    data class T(val name: String, val element: String, val shape: String, val colour: String)
    val ALL = listOf(T("Akasa", "Ether or Spirit", "egg", "black or indigo"), T("Vayu", "Air", "circle", "sky-blue"),
        T("Tejas", "Fire", "triangle", "red"), T("Apas", "Water", "crescent", "silver"), T("Prithivi", "Earth", "square", "yellow"))
    fun of(name: String) = ALL.firstOrNull { it.name == name }

    data class Course(val tattva: T, val since: ZonedDateTime, val until: ZonedDateTime, val minutesEach: Long)

    /** The tattva in course at [now], counting [minutesEach] for each from [sunrise] in the order Akasa, Vayu, Tejas, Apas, Prithivi, repeating. */
    fun inCourse(sunrise: ZonedDateTime, now: ZonedDateTime, minutesEach: Long): Course {
        val secs = Duration.between(sunrise, now).seconds; val each = minutesEach * 60
        val slot = Math.floorDiv(secs, each); val start = sunrise.plusSeconds(slot * each)
        return Course(ALL[Math.floorMod(slot, 5L).toInt()], start, start.plusSeconds(each), minutesEach)
    }

    /** Both readings at [z], from the last sunrise at the engine's place: first by the note on p. 792 (24 minutes each), then by p. 767 (two hours each). */
    fun now(eng: AstroEngine, z: ZonedDateTime): Pair<Course, Course> {
        val today = eng.sunEvent(z.toLocalDate(), true)
        val rise = if (z.isBefore(today)) eng.sunEvent(z.toLocalDate().minusDays(1), true) else today
        return inCourse(rise, z, 24) to inCourse(rise, z, 120)
    }
}
