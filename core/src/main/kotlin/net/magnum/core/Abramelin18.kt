package net.magnum.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * The eighteen-month operation of The Book of Abramelin (ed. Dehn, tr. Guth, Ibis Press 2006; record ARCHIVE-BOOK-HGA-0004). Pages are those of the owner's
 * scan (printed page = scan page less 36). Three half-years between the feasts: from the morning after Passover to the end of Tabernacles, on to the
 * next Passover, on to the end of the following Tabernacles (pp. 122-132); then three days of the Angel, three of the spirits (pp. 141-149), and
 * eight days of praise from Sabbath to Sabbath (p. 160). Feast dates are computed from the fixed Hebrew calendar.
 */
object Abramelin18 {
    // ---- the fixed Hebrew calendar: days of 1 Tishri from the mean conjunction and the four postponements ----
    private fun elapsed(y: Int): Long { val m = (235L * y - 234) / 19; val p = 12084L + 13753L * m; var d = 29L * m + p / 25920; if (3 * (d + 1) % 7 < 3) d++; return d }
    private fun newYearDay(y: Int): Long { val a = elapsed(y - 1); val b = elapsed(y); val c = elapsed(y + 1); return b + if (c - b == 356L) 2 else if (b - a == 382L) 1 else 0 }
    /** 1 Tishri of the Hebrew year that begins in the autumn of the civil year [g]. */
    fun roshHashanah(g: Int): LocalDate = LocalDate.of(2026, 9, 12).plusDays(newYearDay(g + 3761) - newYearDay(5787))
    /** 15 Nisan, the first day of Passover, in the spring of [g]: always 163 days before the next 1 Tishri. */
    fun passover(g: Int): LocalDate = roshHashanah(g).minusDays(163)
    /** 15 Tishri, the first day of Tabernacles, in the autumn of [g]. */
    fun tabernacles(g: Int): LocalDate = roshHashanah(g).plusDays(14)

    enum class Part(val key: String, val label: String) { BEFORE("prepare", "Before you begin"), H1("h1", "First half-year"), H2("h2", "Second half-year"), H3("h3", "Third half-year"),
        ANGEL("angel", "The days of the Angel"), SPIRITS("spirits", "The days of the spirits"), PRAISE("praise", "Days of praise"), AFTER("after", "After the work") }
    /** [year]: the spring he begins. [afterFeast]: begin after the whole eight days of Passover instead of the morning after its first day. [sunday]: keep Sunday as the Sabbath. */
    data class Choice(val year: Int, val afterFeast: Boolean, val sunday: Boolean)
    data class Span(val part: Part, val from: LocalDate, val to: LocalDate) { val days get() = ChronoUnit.DAYS.between(from, to).toInt() + 1 }
    fun plan(c: Choice): List<Span> { val lead = if (c.afterFeast) 8L else 1L
        val s1 = passover(c.year).plusDays(lead); val e1 = tabernacles(c.year).plusDays(7); val s3 = passover(c.year + 1).plusDays(lead); val e3 = tabernacles(c.year + 1).plusDays(7)
        val angel = e3.plusDays(1); val spirits = angel.plusDays(3); var sab = spirits.plusDays(3); while (sab.dayOfWeek != sabbath(c)) sab = sab.plusDays(1)
        return listOf(Span(Part.H1, s1, e1), Span(Part.H2, e1.plusDays(1), s3.minusDays(1)), Span(Part.H3, s3, e3), Span(Part.ANGEL, angel, angel.plusDays(2)), Span(Part.SPIRITS, spirits, spirits.plusDays(2)), Span(Part.PRAISE, sab, sab.plusDays(7))) }
    fun sabbath(c: Choice): DayOfWeek = if (c.sunday) DayOfWeek.SUNDAY else DayOfWeek.SATURDAY
    fun partOn(c: Choice, d: LocalDate): Part { val p = plan(c); if (d.isBefore(p.first().from)) return Part.BEFORE; if (d.isAfter(p.last().to)) return Part.AFTER
        return p.firstOrNull { !d.isBefore(it.from) && !d.isAfter(it.to) }?.part ?: Part.SPIRITS }   // the days between the oaths and the Sabbath: rest, still in the work
    /** Days of the six on which a call falls on his Sabbath: the book forbids calling spirits on the Sabbath for life (p. 161) and does not say what to do then. */
    fun clash(c: Choice): LocalDate? = plan(c).first { it.part == Part.SPIRITS }.let { s -> (0L..2L).map { s.from.plusDays(it) }.firstOrNull { it.dayOfWeek == sabbath(c) } }

    /** One thing to do. [at]: "dawn" half an hour before sunrise, "noon", "dusk" after sunset, "" at any time of the day. */
    data class Task(val id: String, val at: String, val what: String, val page: String)
    fun tasks(c: Choice, d: LocalDate): List<Task> { val out = mutableListOf<Task>(); val sab = sabbath(c); val eve = d.dayOfWeek == sab.minus(1); val isSab = d.dayOfWeek == sab
        fun t(id: String, at: String, w: String, p: String) { out += Task(id, at, w, p) }
        val plan = plan(c)
        when (partOn(c, d)) {
            Part.H1, Part.H2 -> { val h2 = partOn(c, d) == Part.H2
                if (d == plan[0].from) t("first", "dawn", "The first morning: wash the whole body and put on new clothes.", "126")
                if (h2) t("wash", "dawn", "Wash hands and face with clean water before each prayer.", "130")
                t("pray1", "dawn", "Prayer room, eastern window open, kneeling before the altar: thanks, confession, and the asking for grace and for the holy Angel, in your own words.", "126-127")
                t("sweep", "", if (isSab) "Sweep and clean the prayer room: it is the Sabbath." else "Sweep the prayer room after the morning prayer.", "163")
                t("study1", "", "An hour with Scripture in the morning.", "129"); t("study2", "", "An hour with Scripture in the afternoon.", "129")
                t("live", "", "Eat and drink little, no sleep by day, few words, no anger, a kindness done in silence.", "128-130")
                t("pray2", "dusk", "The evening prayer, as in the morning.", "126")
                if (isSab) { t("sabbath", "", "Keep the Sabbath. Change your clothes.", "127-130"); t("inc", "", "Incense morning and evening.", "137") }
                if (eve) { t("bed", "", "Fresh bed linen, smoke the room and the clothes for tomorrow.", "127-130"); t("mix", "", "Make this week's incense and put it under the altar.", "137"); if (h2) t("bath", "", "Wash yourself before the Sabbath.", "131") } }
            Part.H3 -> { if (d == plan[2].from) t("cons", "dawn", "This morning: consecrate yourself, the room and the tools with the holy oil. From now on enter barefoot, and carry nothing consecrated out.", "139-141")
                t("wash", "dawn", "Wash hands, face and feet before every prayer.", "131")
                t("pray1", "dawn", "Morning prayer with incense and the white robe. At the end ask the holy angels to carry your prayer up.", "131-132")
                t("pray2", "noon", "The second prayer, before the midday meal.", "132"); t("pray3", "dusk", "The night prayer.", "131")
                t("sweep", "", "Sweep the prayer room after noon, at night and in the morning.", "163"); t("study", "", "One to three hours with the holy books. Leave worldly things alone.", "132-134")
                t("eat", "", if (eve) "Fast today, the eve of the Sabbath." else "Vegetables and water, like Daniel.", "132")
                if (d.dayOfWeek in setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)) t("body", "", "Wash the whole body.", "132")
                if (isSab) t("sabbath", "", "Keep the Sabbath. Change your clothes.", "127-132")
                if (eve) { t("bed", "", "Fresh bed linen and smoked clothes.", "127-130"); t("mix", "", "Make this week's incense.", "137") } }
            Part.ANGEL -> when (ChronoUnit.DAYS.between(plan[3].from, d).toInt()) {
                0 -> { t("a1", "dawn", "First day: do not wash. Mourning clothes, barefoot, ashes on the head. Light lamp and incense, open the windows, and pray at the door until sunset.", "141-142"); t("a2", "", "Fast all day. Keep lamp and incense burning. Let no one need you.", "141-142"); t("a3", "dusk", "Leave the windows open and the lamp lit. Bread and water. Sleep alone.", "142") }
                1 -> { t("b1", "dawn", "Second day: the same clothes, incense and lamp. Pray in the morning.", "142"); t("b2", "noon", "Pray at noon.", "142"); t("b3", "dusk", "Pray at night for an hour. Eat as yesterday.", "142") }
                else -> { t("c1", "dawn", "Third day: wash the whole body. Barefoot, then the white robe. Thank Adonai, the angels and the good spirits.", "142"); t("c2", "", "Turn your prayer to your Holy Guardian Angel, and stay with him all day. From here he is your teacher.", "142-143"); t("c3", "dusk", "Evening prayer with incense. Leave the lamp lit and lock the door.", "143") } }
            Part.SPIRITS -> { val n = ChronoUnit.DAYS.between(plan[4].from, d).toInt()
                if (n in 0..2) { t("s1", "dawn", "Before sunrise: wash the whole body, both robes, belt and headband. Pray to Adonai and to your Angel.", "144-148")
                    t("s2", "", listOf("The four kings are called, as the Angel has taught you.", "The eight dukes, and the choice of servants with the Angel's advice.", "The servant spirits and their oaths on the squares.")[n] + " Read the chapter first; the app holds no calls, because the book gives none.", "144-149")
                    t("s3", "", "Vegetables and water only.", "164"); t("s4", "dusk", "Let them go in peace, then smoke the arbour and give thanks.", "151-154") }
                else t("rest", "", "Rest and give thanks until the Sabbath begins the days of praise.", "160") }
            Part.PRAISE -> t("p1", "", "Praise and thanks to Adonai. No labour, and no calling of spirits.", "160-161")
            Part.AFTER -> { if (isSab) t("sweep", "", "Sweep the prayer room.", "163"); t("psalms", "", "The Psalms of David, all of them twice in the week.", "165") }
            Part.BEFORE -> t("read", "", "Read Books One and Three daily and weigh every word. The book asks for half a year of this before you begin.", "77-78")
        }
        return out }
    /** The rules that run on after the work: date, what ends or returns. */
    fun later(c: Choice): List<Pair<LocalDate, String>> { val end = plan(c).last().to; val g = c.year + 1
        return listOf(end.plusYears(1) to "Until now: touch nothing dead, kill nothing, eat no blood or meat (pp. 163-164).", end.plusYears(3) to "Until now: no bloodletting (p. 163).",
            passover(g + 1) to "Every year: bread and water on the day before the Sabbath after Passover, and after Tabernacles (p. 164).", plan(c).first { it.part == Part.ANGEL }.from.plusYears(1) to "Keep the anniversary every year (p. 164).").sortedBy { it.first } }
    val INVENTORY = listOf("A quiet room with windows to the east and west, beside a door or opening" to "134-135", "An open arbour or covered place outside it, floor covered with clean sand two or three fingers deep" to "135", "Altar with a cupboard: uncut stone, elder or pine" to "135",
        "Lamp for olive oil" to "135", "Incense burner of bronze or silver, and a tray for coals" to "132-135", "White robe of unwashed wool or linen" to "135", "Silk robe, white, yellow or rose, to the knee, with a tie" to "135-136", "Headband of golden silk with the names of Adonai" to "136",
        "Almond wand, finger thick, as long as fingertip to elbow" to "137", "Holy oil (choose the recipe first: see Two editions)" to "136-137", "Incense: balm, galbanum and storax in equal parts" to "137", "Two sets of clothes, worn in turn" to "129-130", "Mourning clothes for the first day of the Angel" to "141")
}
