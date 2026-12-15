package net.magnum.core

import io.github.cosinekitty.astronomy.moonPhase
import java.time.ZonedDateTime

/**
 * Aftercare and rest timers (DISCOVERED_FEATURES_UPDATE 2026-12-14, build-next #7; records ARCHIVE-BOOK-SOL-0036 app_features#6, timing_rules,
 * safety and rituals#14-49; ARCHIVE-BOOK-SOL-0077 app_features#1 and #12, timing_rules#3, #6, #14; ARCHIVE-BOOK-SOL-0015 timing_rules#15).
 * After a rite from one of these books is logged, the book's rest periods can be started and its warning signs read. Only what the records
 * give; pages are the records' own. Zawba'ah and the other rites flagged baneful/coercive in the record are left out.
 */
object Aftercare {
    /** A rest: [hours], calendar [months], or [lunarCycles] (the Moon back at the same phase), counted from the end of the rite. */
    data class Rest(val label: String, val page: String, val hours: Long = 0, val months: Long = 0, val lunarCycles: Int = 0)
    data class Plan(val key: String, val rite: String, val book: String, val archiveId: String, val match: List<String>, val rests: List<Rest>,
                    val signs: List<String> = emptyList(), val signsPage: String = "", val ifSigns: List<String> = emptyList(), val notes: List<String> = emptyList())
    private const val ELY = "Mosheh Ely, Jinn Magick"; private const val ELY_ID = "ARCHIVE-BOOK-SOL-0036"
    private const val SAV = "Steve Savedow, The Magician's Workbook"; private const val SAV_ID = "ARCHIVE-BOOK-SOL-0077"
    val PLANS = listOf(
        Plan("ely_any", "Any working from this book", ELY, ELY_ID, emptyList(),
            listOf(Rest("Speak nothing of the ritual", "148-150", hours = 24), Rest("No sexual release", "148-150", hours = 12)),
            listOf("Dreams, irritability or disrupted sleep after a working", "Shadows at the edge of sight", "Sleep disturbance and drained energy (signs of over-working, p. 14)"), "14-15",
            listOf("Residual reset: a white candle and incense, the dissolving formula, a salt bath, bay leaf or frankincense burned, journaling (pp. 14-15).",
                "If nightmares persist more than 5 nights in a row, pause all new workings for 3 days (pp. 217-218)."),
            listOf("No more than one or two workings per lunar week; space them so results can settle (p. 14).",
                "Record's editorial note: persistent nightmares, paranoia or dissociation after a rite are reasons to stop and seek ordinary professional support (pp. 14-16).")),
        Plan("ely_edge", "Signs of having gone too far: Return from the Edge", ELY, ELY_ID, listOf("return from the edge"),
            listOf(Rest("Stop all ritual (Return from the Edge)", "227-229", hours = 21 * 24), Rest("After misuse of a pact: no magick (three nights)", "239", hours = 3 * 24)),
            listOf("Recurring nightmares with fire, wind or unknown languages", "Uncontrollable swings of rage, desire or despair", "Sleep paralysis with visitations",
                "Constant buzzing in the ears or third-eye pain", "Seeing sigils or flame-shapes while awake", "Thoughts not entirely your own"), "228",
            listOf("For the 21 days: clear the altar, burn cleansing herbs only, sleep with a bowl of salt water near the head, no occult books, sigils or invocation; walk barefoot daily, grounding food, heavy sleep, no stimulants; the nightly closing formula (pp. 227-229)."),
            listOf("Record's editorial note: these signs overlap with medical and psychiatric conditions; persistent symptoms need medical help.")),
        Plan("ely_mirror", "Mirror Closing Ritual", ELY, ELY_ID, listOf("mirror closing"),
            listOf(Rest("No magick, heavy ritual or speaking of the jinn", "235, 237", hours = 7 * 24), Rest("Earliest repeat, if still influenced (once more only)", "235, 237", hours = 3 * 24)),
            ifSigns = listOf("Three nights with a small piece of iron under the pillow; record resolving dreams without acting on them (pp. 235-237).", "Drink more water; sleep deeper (pp. 235-237)."),
            notes = listOf("Hazards in the record: fire, inhalation, skin. Rue is toxic if ingested and can burn skin in sunlight; burn only with good ventilation (editorial).")),
        Plan("ely_release", "Releasing the 90-day bond", ELY, ELY_ID, listOf("releasing the bond", "release rite"),
            listOf(Rest("Say nothing", "209-212", hours = 3 * 24), Rest("No magick for one full lunar cycle", "209-212", lunarCycles = 1))),
        Plan("ely_ahmar", "Al-Ahmar, Ritual of the Inner Flame", ELY, ELY_ID, listOf("inner flame"),
            listOf(Rest("Do not reuse the sigil", "131, 138, 124 (as recorded)", hours = 7 * 24), Rest("If discomfort: no ritual", "131-132", hours = 72)),
            listOf("Headaches or dizziness", "Emotional confusion", "Existential questioning", "Sudden disdain for held beliefs", "Writing or study obsession", "Difficulty relating to others"), "131-132",
            listOf("Rebalance: a cool bath with rosemary or sea salt, full sleep without screens, no ritual for 72 hours, slow handwriting or reading (pp. 131-132)."),
            listOf("Record's editorial note: stop and seek help if distress persists.")),
        Plan("ely_zahur", "Ifrit Al-Zahur, Ritual of Sight Without Mercy", ELY, ELY_ID, listOf("sight without mercy"),
            listOf(Rest("If the rite ended early: no magick", "131, 138, 124 (as recorded)", hours = 72), Rest("No recreational drugs", "138", hours = 72)),
            notes = listOf("After the rite: avoid crowds, overstimulation and ungrounded spirit work; screens no more than 15 minutes at a time (p. 138).",
                "Hazards in the record: fire, inhalation. Editorial: camphor fumes are irritant; skip if prone to psychosis, seizures or severe anxiety.")),
        Plan("ely_maymunah", "Maymunah, Ritual of the Black Veil", ELY, ELY_ID, listOf("black veil"),
            listOf(Rest("If the rite ended early: no magick", "131, 138, 124 (as recorded)", hours = 72)),
            listOf("Temporary illness or exhaustion", "Emotional purging", "Breaking of patterns or relationships"), "124",
            notes = listOf("The source reads these as her 'cleaning' of a practitioner. Record's editorial note: persistent illness or exhaustion needs ordinary medical attention.")),
        Plan("ely_dahish", "Dahish, Ritual of Immediate Impact", ELY, ELY_ID, listOf("dahish"),
            listOf(Rest("If interrupted: no magick", "142", hours = 48), Rest("If no results: wait, then repeat", "142", hours = 72)),
            notes = listOf("Hazards in the record: fire, burn.")),
        Plan("ely_cloak", "Maymunah's Cloak of Hiddenness", ELY, ELY_ID, listOf("cloak of hiddenness"),
            listOf(Rest("Repeat no sooner than", "179, 182", hours = 21 * 24)),
            listOf("Insomnia or emotional numbness (overuse)", "A sense of being ignored by people who love you", "Disconnection from your own emotions (cloak held too long)", "Dreams of invisibility without voice"), "181",
            listOf("Overuse: cleanse with warm water and light (p. 181)."), listOf("Record's editorial note: withdrawal and numbness are also signs of low mood; seek support if persistent.")),
        Plan("ely_spiral", "Ifrit Al-Zahur's Spiral Flame Rite", ELY, ELY_ID, listOf("spiral flame"),
            listOf(Rest("Repeat after", "183, 187", hours = 21 * 24)),
            listOf("Headaches or dizziness for more than 3 days", "Emotional detachment", "Fear, panic or insomnia from visual stimuli", "Invasive shadowy visions while awake", "Obsession with mirrors or darkness"), "186",
            listOf("Burn sandalwood or frankincense, wash face and forehead in salted water, say the gate line, sleep (p. 186)."),
            listOf("Record's editorial note: persistent hallucination-like symptoms, panic or insomnia call for medical care.")),
        Plan("ely_scroll", "Al-Ahmar's Scroll of Shadows", ELY, ELY_ID, listOf("scroll of shadows"),
            listOf(Rest("No dream-sharing", "188-191", hours = 72)),
            listOf("Insomnia or agitation", "Overactive dream cycles", "Skull or third-eye pressure", "Dissociation (forgetting your name mid-sentence)", "Obsession with symbols", "Feeling watched in sleep", "Rare bleeding or pain from nose or ears"), "191",
            listOf("If overwhelmed: remove the sigil, wash the face in cold salted water, say the closing line, rest 24 hours, ground with activity (p. 191)."),
            listOf("Once per season (pp. 188-191).", "Hazards in the record: injury, ingestion, fire, skin.")),
        Plan("sav_any", "Any rite from this book", SAV, SAV_ID, emptyList(),
            listOf(Rest("Stay out of the circle, then return, clear and banish again", "27", hours = 1)),
            notes = listOf("Review the results the next day, a week later and a month later (p. 147): the practice journal's check-ins do this.")),
        Plan("sav_weapon", "A newly consecrated magical weapon", SAV, SAV_ID, listOf("magical weapons"),
            listOf(Rest("Wrapped in black silk, hidden, untouched", "136", hours = 30 * 24)),
            notes = listOf("Acquire and consecrate on a Wednesday; the black-handled banishing dagger on a Saturday (p. 136).")),
        Plan("sav_talisman", "A newly made talisman or amulet", SAV, SAV_ID, listOf("constructing the eleven", "amulets:"),
            listOf(Rest("Wrapped in black silk and concealed before charging", "154-158, 163, 166", hours = 30 * 24)),
            notes = listOf("Recharge each talisman four times a year; if any speck of the wax seal comes loose, clean and recharge (p. 175).")),
        Plan("rankine_conj", "A conjuration with Claves Spirituum's sequence", "David Rankine, Claves Spirituum", "ARCHIVE-BOOK-SOL-0015", listOf("conjuration", "conjuring"),
            listOf(Rest("After a first success: no new conjuration (one to two months)", "139", months = 1))),
    )
    val BOOKS get() = PLANS.map { it.book }.distinct()

    /** The mined book of a library rite: "MR-SOL-0036-45" is from ARCHIVE-BOOK-SOL-0036. Catalogue rites (RIT-...) draw on many books: null. */
    fun archiveOf(riteId: String?): String? = riteId?.let { Regex("^MR-(.+)-\\d+$").find(it)?.groupValues?.get(1) }?.let { "ARCHIVE-BOOK-$it" }

    /** Plans for a logged rite: those of its source books whose rite names match the title, else the books' general plan. */
    fun plansFor(archiveIds: Collection<String>, title: String): List<Plan> {
        val t = title.lowercase(); val mine = PLANS.filter { it.archiveId in archiveIds }
        val named = mine.filter { p -> p.match.any { t.contains(it) } }
        return named.ifEmpty { mine.filter { it.match.isEmpty() } }
    }

    /** The end of a rest begun at [from]. A lunar cycle ends when the Moon is next at the same phase angle as at [from]. */
    fun until(from: ZonedDateTime, r: Rest, eng: AstroEngine? = null): ZonedDateTime = when {
        r.lunarCycles > 0 -> { val e = eng ?: AstroEngine(); var t = from
            repeat(r.lunarCycles) { t = e.nextPhase(t.plusDays(2), moonPhase(e.time(t))).withZoneSameInstant(from.zone) }; t }
        r.months > 0 -> from.plusMonths(r.months)
        else -> from.plusHours(r.hours)
    }

    data class Resting(val id: String, val plan: String, val label: String, val page: String, val from: ZonedDateTime, val until: ZonedDateTime)
    fun start(plan: Plan, rest: Rest, from: ZonedDateTime, eng: AstroEngine? = null) =
        Resting(from.toInstant().toEpochMilli().toString(36) + plan.rests.indexOf(rest), plan.key, rest.label, rest.page, from, until(from, rest, eng))
    fun active(list: List<Resting>, now: ZonedDateTime) = list.filter { it.until.isAfter(now) }.sortedBy { it.until }
    fun plan(key: String) = PLANS.firstOrNull { it.key == key }
    fun encode(r: Resting) = listOf(r.id, r.plan, r.label.replace("|", " "), r.page.replace("|", " "), r.from.toString(), r.until.toString()).joinToString("|")
    fun decode(s: String): Resting? = runCatching { val f = s.split("|"); Resting(f[0], f[1], f[2], f[3], ZonedDateTime.parse(f[4]), ZonedDateTime.parse(f[5])) }.getOrNull()
}
