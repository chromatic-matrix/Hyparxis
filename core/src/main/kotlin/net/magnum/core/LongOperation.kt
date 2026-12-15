package net.magnum.core

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.time.temporal.TemporalAdjusters

/**
 * Long operations (DISCOVERED_FEATURES #9-10, #24; update 2026-12-14 #3 and #5): one engine for works that run over many days. A template gives
 * the length and the phases; the tracker counts the day, names the phase, and records which days were kept. Lengths are the sources' own; the
 * daily duties are read in the owner's book (page shown), not restated here. Where a book counts in months, a month is counted as 30 days and
 * the template says so. [backPlan] counts a preparation BACK from the date of the working, from the rules of the mined records.
 */
object LongOperation {
    data class Phase(val name: String, val days: Int)
    data class Template(val key: String, val name: String, val phases: List<Phase>, val source: String, val note: String,
                        val page: String = "", val marks: Map<Int, String> = emptyMap(), val missedRule: String = "", val resetOnMiss: Boolean = false,
                        val hazards: List<String> = emptyList()) { val days get() = phases.sumOf { it.days } }
    val TEMPLATES = listOf(
        Template("abramelin6", "Abramelin, six moons", listOf(Phase("First two moons", 59), Phase("Second two moons", 59), Phase("Third two moons", 59), Phase("Seven days of the Angel and the spirits", 7)),
            "The Book of the Sacred Magic of Abramelin (Mathers), Book II", "Six lunar months counted here as 177 days in three stages, then the seven days. The source begins the day after the Passover/Easter feast."),
        Template("novena", "Novena, nine days", listOf(Phase("Nine days of prayer", 9)), "The Book of Saint Cyprian (tr. polyphanes); general Catholic custom", "Saint Cyprian's novena ends on his feast, 26 September (start 18 September)."),
        Template("cyprian30", "Saint Cyprian, thirty nights (charging by the stars)", listOf(Phase("Thirty nights", 30)), "The Book of Saint Cyprian (tr. polyphanes)",
            "Talismans and amulets charged under the stars from 10 to 11 p.m. for thirty nights: the dish turned at the half-hour, the prayer said four times each night.", "36-38"),
        Template("cyprian48", "Saint Cyprian, forty-eight days (mirror of Azrael)", listOf(Phase("Forty-eight days", 48)), "The Book of Saint Cyprian (tr. polyphanes)",
            "Begin at the new Moon, in the first hour after sunrise; daily for 48 days, ending at the second full Moon. For the whole time: no wrongdoing, no evil thought, many works of piety and mercy.", "38-39"),
        Template("solomon9", "Solomonic preparation, nine days", listOf(Phase("First six days", 6), Phase("Last three days (stricter)", 3)), "Key of Solomon (Mathers), Book II, on fasting and preparation",
            "Nine days of preparation before the operation, the last three kept more strictly; read the duties in your copy."),
        Template("lunar", "One lunar month", listOf(Phase("Waxing", 15), Phase("Waning", 14)), "General practice", "New Moon to New Moon, counted as 29 days."),
        Template("jinn90", "Jinn familiar binding, ninety days", listOf(Phase("Day 1: initiation", 1), Phase("Days 2 to 89: the daily call", 88), Phase("Day 90: the binding", 1)),
            "Mosheh Ely, Jinn Magick", "Daily for 90 consecutive days, 10 to 20 minutes; journal what you see, feel or dream. The release rite, if ever needed: silence for 3 days, then no magick for one lunar cycle.",
            "209-212", mapOf(1 to "Day 1 initiation rite", 45 to "Day 45: Fire-Water Renewal", 90 to "Day 90: the binding"),
            "If a day is missed the current breaks and you must begin again from day 1 (pp. 209-212).", true,
            listOf("Fire, skin, injury (record flags).", "Chili and ginger fire-water: keep from eyes; omit chili for sensitive skin (record's editorial note).",
                "A blood drop needs a sterile single-use lancet (editorial); the source itself allows breath instead of blood on day 90, hair or skin shaving on day 1.")),
        Template("khoiak", "Khoiak corn mummies, one lunar month", listOf(Phase("Khoiak, from the new moon", 30)), "Mogg Morgan, Egyptian Magick: A Spirited Guide",
            "Start on the new moon of the fourth Egyptian lunar month (about October). The 14-part compound: one hin (about 0.46 litre) each in the original; scale by the mould's volume divided by 14.",
            "288-291", mapOf(1 to "New moon: sow Osiris-Vegetans in the planter, keep it in darkness", 12 to "Expose the sprouting corn mummy to sunlight", 15 to "Full moon: measure the 14 parts, cook and knead the Osiris-Sokar egg",
                16 to "Press the egg into the two-part mould", 22 to "The boat festival (growing until today)", 30 to "Move last year's mummy from the upper to the lower tomb; raise a Djed pillar"),
            hazards = listOf("Fire, inhalation, toxic, burn (record flags). The author warns the compound is potentially combustible; fire control needed (p. 289).",
                "Heating bitumen, tar and turpentine gives flammable, irritant fumes: work outdoors (reader's caution in the record).",
                "Reader's substitute in the record: beeswax and resins melted on a water bath; mica or gold leaf for the metals.")),
        Template("bornless", "Bornless One, Liber Samekh schedule", listOf(Phase("Once daily, one month", 30), Phase("Twice daily (dawn and dusk), two months", 60),
            Phase("Three times daily (adding noon), three months", 90), Phase("Four times daily (adding midnight), four months", 120)),
            "Steve Savedow, The Magician's Workbook", "Liber Samekh's schedule as Savedow gives it; months counted here as 30 days. Savedow's own minimum: at least twice monthly, seven days before and seven days after the full moon.", "250-256"),
        Template("ramp5", "Five daily rituals, training months", listOf(Phase("Month 1: Middle Pillar morning and evening", 30), Phase("Month 2: add the LBRP twice daily, before the Middle Pillar", 30),
            Phase("Month 3: add the LBRH in the afternoon", 30), Phase("Then add the Serpent and the Star Ruby: all five at least once daily for a month", 30)),
            "Steve Savedow, The Magician's Workbook", "About an hour a day in all. Months counted here as 30 days; the book gives no separate length for adding the Serpent and the Star Ruby, so the last stage counts only the month in which all five are done.", "36"),
    )
    data class Run(val id: String, val template: String, val title: String, val start: LocalDate, val kept: Set<Int> = emptySet(), val customDays: Int = 0)
    fun template(r: Run): Template = TEMPLATES.firstOrNull { it.key == r.template } ?: Template("custom", r.title, listOf(Phase("The work", r.customDays.coerceAtLeast(1))), "Your own", "")
    data class Status(val day: Int, val total: Int, val phase: String, val phaseDay: Int, val phaseDays: Int, val keptCount: Int, val missed: List<Int>, val state: String, val ends: LocalDate,
                      val mark: String? = null, val nextMark: Pair<Int, String>? = null, val broken: Int? = null)
    fun status(r: Run, today: LocalDate): Status { val t = template(r); val total = t.days
        val day = ChronoUnit.DAYS.between(r.start, today).toInt() + 1
        var acc = 0; var ph = t.phases.last(); var pd = ph.days
        val d = day.coerceIn(1, total)
        for (p in t.phases) { if (d <= acc + p.days) { ph = p; pd = d - acc; break }; acc += p.days }
        val missed = (1 until day.coerceAtMost(total + 1)).filter { it !in r.kept }
        val broken = if (t.resetOnMiss) missed.firstOrNull() else null
        val state = when { day < 1 -> "begins in ${1 - day} day${if (1 - day == 1) "" else "s"}"
            broken != null && day <= total -> "day $day of $total; day $broken was not kept, so by the book's rule the count begins again from day 1"
            day > total -> if (missed.isEmpty()) "complete, every day kept" else if (broken != null) "ended; day $broken was not kept, so by the book's rule the count was broken" else "ended; ${missed.size} day${if (missed.size == 1) "" else "s"} not marked"
            else -> "day $day of $total" }
        val mark = if (day in 1..total) t.marks[day] else null
        val next = t.marks.entries.filter { it.key > day.coerceAtLeast(0) }.minByOrNull { it.key }?.let { it.key to it.value }
        return Status(day, total, ph.name, pd, ph.days, r.kept.count { it in 1..total }, missed, state, r.start.plusDays((total - 1).toLong()), mark, next, broken) }
    fun toggle(r: Run, day: Int) = r.copy(kept = if (day in r.kept) r.kept - day else r.kept + day)
    /** The book's missed-day rule: begin again from day 1 today, with nothing kept. */
    fun restart(r: Run, today: LocalDate) = r.copy(start = today, kept = emptySet())
    fun encode(r: Run) = listOf(r.id, r.template, r.title.replace("|", " "), r.start.toString(), r.kept.sorted().joinToString(","), r.customDays.toString()).joinToString("|")
    fun decode(s: String): Run? = runCatching { val f = s.split("|"); Run(f[0], f[1], f[2], LocalDate.parse(f[3]), f[4].split(",").filter { it.isNotBlank() }.map { it.toInt() }.toSet(), f.getOrNull(5)?.toIntOrNull() ?: 0) }.getOrNull()

    // ---- Back-planner: the preparation counted back from the date of the working ----
    /** One dated step; [to] is the last day of a span, [page] the record's page for the rule. */
    data class Step(val from: LocalDate, val to: LocalDate? = null, val what: String, val page: String, val time: String = "")
    data class BackTemplate(val key: String, val name: String, val source: String, val variants: List<String>, val needsPlanet: Boolean,
                            val notes: List<String>, val hazards: List<String>, val missing: String)
    data class BackPlan(val working: LocalDate, val steps: List<Step>, val moved: String = "")
    val BACK = listOf(
        BackTemplate("rankine", "Conjuration with Claves Spirituum's lead-in", "David Rankine, Claves Spirituum", emptyList(), false,
            listOf("Consecrations: in the lunar month before the conjuration (pp. 207-209); tools and materia two to one weeks before (p. 83). Placed here in the two-to-one-week window.",
                "The consecration table pairs items and requirements from a flattened print; confirm on the page image (pp. 208-209)."),
            listOf("Skin: dilute caustic essential oils before skin use (source); or scent a cloth or diffuser instead (reader's note) (pp. 54-56)."),
            "Not in the record: the purification week's own duties (the record says they are in the companion volume, Claves Intelligentiarum) and the planetary number of Semiphore recitations."),
        BackTemplate("skinner", "Purity and fasting before a rite (papyri and grimoires)", "Stephen Skinner, The Technology of Solomonic Magic", listOf("3 days", "7 days", "9 days", "40 days"), false,
            listOf("Hygromanteia: fast from the 11th day of the Moon to the 14th-and-a-half (pp. 199-201).", "Abramelin's 6 or 18 months (pp. 199-201): use the Abramelin long operation."),
            emptyList(), "Not in the record: which day the baths fall on, or the words of the confession."),
        BackTemplate("sabean", "Sabean planetary fast (Picatrix)", "The Sworn and Secret Grimoire (Night School vol. I), Picatrix rites", emptyList(), true,
            listOf("The fast begins the day after the planet's own day and ends on its day, when the invocation is said."),
            listOf("The printed rite kills an animal on the seventh day and eats its liver (animal harm, ingestion, injury): shown as history only, not as a step.",
                "Reader's substitute in the record (labelled): the planet's incense in place of the victim (pp. 41-46, recommended incenses)."),
            "Not in the record: a non-sacrificial form from the source itself, or how the planet's character is used."),
        BackTemplate("morgan", "Solar ring consecration, fourteen days", "Mogg Morgan, Egyptian Magick: A Spirited Guide", emptyList(), false,
            listOf("Begin when the Moon begins its third quarter; choose a month in which the Moon is rising in Taurus, Virgo, Scorpio or Aquarius (p. 165).",
                "The papyrus itself consecrates at dawn facing the rising Sun (p. 165)."),
            listOf("The original burns a white goose, three roosters and three pigeons (animal harm, fire, inhalation); the author's own version uses frankincense and a cake of light (pp. 162-166)."),
            "Not in the record: how the Moon's 'rising in' a sign is to be judged."),
    )
    /** Not offered, with the reason (shown on screen). */
    const val NOT_OFFERED = "Not offered: the GEMF 15 ring consecration (its petition asks for power to cause suffering to others) and the Great Bear rite (a compulsion aimed at a named person)."
    val SABEAN_ANGEL = mapOf("Saturn" to ("Asbil" to "64-65"), "Jupiter" to ("Rufijail" to "65"), "Mars" to ("(Ru) Bijail" to "65"), "Sun" to ("Ba'il" to "65-66"),
        "Venus" to ("Bitail" to "66"), "Mercury" to ("Harqil" to "66"), "Moon" to ("Saljail" to "66-67"))
    private fun firstIn(from: LocalDate, to: LocalDate, dow: DayOfWeek): LocalDate? = generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.firstOrNull { it.dayOfWeek == dow }

    /** The preparation for a working on [working], counted back. [variant] indexes the template's variants; [planet] serves the Sabean fast. */
    fun backPlan(key: String, working: LocalDate, today: LocalDate, variant: Int = 0, planet: String = "Sun"): BackPlan = when (key) {
        "rankine" -> { val d = working; val circle = d.minusDays(14).with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY))
            val lo = d.minusDays(14); val hi = d.minusDays(7)
            val s = mutableListOf(Step(minOf(today, d.minusDays(1)), d.minusDays(1), "Build momentum every day until the conjuration: a few drops of the planet's or element's oil (and in each bath), a clean garment in the planetary colour each day, the planet's crystal anointed while tracing its sigil, right action; for planetary spirits the planet's Semiphore daily, and/or the planetary number of times in that planet's hours.", "54-56"),
                Step(circle, null, "Make the permanent circle in the day and hours of the Sun, at least two weeks before.", "83"))
            firstIn(lo, hi, DayOfWeek.SUNDAY)?.let { s += Step(it, null, "Consecrate, in the same circle (storage items and spectacles first; several per session allowed): glasses, bottles, holy oil, holy water, matches, candles, pestle and mortar, incense, censer, charcoal, silk cloths, paper, small table and white cloth, ink, seal and lamen, shoes, crystal or mirror, ring, jewellery, other items.", "83, 207-209") }
            firstIn(lo, hi, DayOfWeek.WEDNESDAY)?.let { s += Step(it, null, "Consecrate the pen, the wand or staff and any musical instrument (waxing Moon for the instrument).", "208-209", "hour of Mercury") }
            firstIn(lo, hi, DayOfWeek.THURSDAY)?.let { s += Step(it, null, "Consecrate the sword and the black-handled knife (hour of Jupiter); the burin or needle.", "209", "hour of Jupiter") }
            firstIn(lo, hi, d.dayOfWeek)?.let { s += Step(it, null, "On the conjuration's weekday: consecrate the robe, other clothing and the circle setting stones.", "208") }
            firstIn(lo, hi, DayOfWeek.FRIDAY)?.let { s += Step(it, null, "Begin consecrating the book: seven days, \"Friday to Saturday\" as printed.", "209") }
            s += Step(d.minusDays(7), d.minusDays(1), "Seven days of purification. At the start make holy water and incense fresh (holy or Shekinah oil may be reused).", "114-137, 140-143")
            s += Step(d, null, "The conjuration: begin within the spirit's planetary hour (the hour outranks the day); waxing Moon only, save real emergency; solar spirits with the Sun up, lunar spirits at night with the Moon up.", "142")
            s += Step(d.plusMonths(1), d.plusMonths(2), "After a first success, wait at least one to two months before the next conjuration.", "139")
            BackPlan(d, s.sortedBy { it.from }) }
        "skinner" -> { val n = listOf(3, 7, 9, 40).getOrElse(variant) { 3 }; val d = working; val a = d.minusDays(n.toLong()); val b = d.minusDays(1)
            val s = mutableListOf(Step(a, b, "Sexual abstinence, $n days before the rite (PGM: 3, 7 or 9 days; Clavicula: a week to nine days, or 40 days).", if (n == 40) "199-201" else "197-201"),
                Step(a, b, "No fish; no garlic.", "197-201"),
                Step(a, b, "Purificatory baths; confession in the Christian-era texts.", "197-198"))
            if (n == 3 || n == 9) s += Step(a, b, "Fast, or bread and water, $n days: four ounces of bread a day; some texts fast by daylight only.", "199-201")
            if (n == 3) s += Step(d, null, "For direct vision (PGM III 291-306): kept pure three days; on the day clean white garments and a laurel crown.", "198")
            s += Step(d, null, "The rite.", "")
            BackPlan(d, s.sortedBy { it.from }) }
        "sabean" -> { val day = DAY_RULER.entries.first { it.value == planet }.key
            val d = working.with(TemporalAdjusters.nextOrSame(day)); val (angel, page) = SABEAN_ANGEL.getValue(planet)
            BackPlan(d, listOf(Step(d.minusDays(6), d, "Seven-day fast, from the day after $planet's day to $planet's day.", page),
                Step(d, null, "Seventh day ($planet's day): the invocation of $angel, the angel set over $planet, \"by the Lords of the Highest Houses\"; then the character of $planet is used.", page)),
                if (d != working) "$working is not $planet's day (${day.name.lowercase().replaceFirstChar { it.uppercase() }}); planned for the next one, $d." else "") }
        "morgan" -> { val d = working; val first = d.minusDays(13)
            BackPlan(d, listOf(Step(first, null, "Day 1 of 14: the book begins when the Moon begins its third quarter.", "165"),
                Step(first, d, "Three sessions a day at about the 3rd, 6th and 9th Egyptian hours, standardised by the author as 9:00, 12:00 and 15:00; the ring may stay in place the whole time.", "165", "9:00, 12:00, 15:00"),
                Step(d.plusDays(1), null, "Afterwards wear the ring \"when you are pure\" (priestly or theurgic work).", "162-166"))) }
        else -> BackPlan(working, emptyList())
    }
}
