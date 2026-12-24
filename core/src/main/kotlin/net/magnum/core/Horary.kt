package net.magnum.core

import kotlin.math.abs

/**
 * A horary desk: the rules for judging a question from the chart of the moment it is asked, as Anthony Louis's Horary Astrology sets them out with the older
 * authorities he cites (Lilly, Gadbury, Bonatti). Owner, 24 Dec 2026: his example charts are not used; his rules are. Each line names its rule and page.
 * This lays the testimonies side by side as the books weigh them. It does not pronounce an outcome, and it does not judge whether anyone is alive or will die.
 */
object Horary {
    data class Topic(val house: Int, val label: String)
    val TOPICS = listOf(Topic(1, "Myself: body, life, how the matter stands"), Topic(2, "Money, movable goods, a thing of mine that is lost"), Topic(3, "Brothers and sisters, neighbours, short journeys, messages"),
        Topic(4, "Home, land, a parent, hidden or buried things, the end of the matter"), Topic(5, "Children, pleasures, love affairs, games of chance"), Topic(6, "Sickness, daily work, those who work for me, small animals"),
        Topic(7, "Partner, marriage, contracts, the other party, open opponents"), Topic(8, "Others' money, debts, inheritance, fears"), Topic(9, "Long journeys, study, religion, law, dreams"),
        Topic(10, "Work and calling, honour, those in authority"), Topic(11, "Friends, hopes, helpers"), Topic(12, "Hidden enemies, confinement, sorrow, large animals"))
    /** Lilly's moieties as Louis prints them (p. 250). */
    val MOIETY = mapOf("Sun" to 8.5, "Moon" to 6.25, "Mercury" to 3.5, "Venus" to 4.0, "Mars" to 3.75, "Jupiter" to 6.0, "Saturn" to 5.0)
    private val ASPECTS = listOf(0.0 to "conjunction", 60.0 to "sextile", 90.0 to "square", 120.0 to "trine", 180.0 to "opposition")
    private val MODE = listOf("cardinal", "fixed", "mutable")
    data class Chart(val lon: Map<String, Double>, val perDay: Map<String, Double>, val asc: Double, val hourRuler: String, val day: Boolean)
    data class Note(val text: String, val source: String, val caution: Boolean)
    data class Contact(val a: String, val b: String, val aspect: String, val gap: Double, val applying: Boolean, val days: Double?, val perfectsInSign: Boolean)
    private fun norm(x: Double) = ((x % 360) + 360) % 360
    private fun span(days: Double) = if (days < 1.0) "${Math.max(1, Math.round(days * 24).toInt())} hours" else "${"%.1f".format(days)} days"
    private fun sep(a: Double, b: Double) = abs(((a - b + 540) % 360) - 180)
    fun sign(l: Double) = (norm(l) / 30).toInt() % 12
    fun ruler(sign: Int) = Dignities.DOMICILE_LORD[((sign % 12) + 12) % 12]
    fun houseOf(c: Chart, lon: Double) = ((sign(lon) - sign(c.asc) + 12) % 12) + 1
    fun signOfHouse(c: Chart, house: Int) = (sign(c.asc) + house - 1) % 12

    /** The aspect two planets are within orb of (sum of moieties), whether it is closing, and about when it is exact at their present speeds. */
    fun contact(c: Chart, a: String, b: String): Contact? { val la = c.lon[a] ?: return null; val lb = c.lon[b] ?: return null; if (a == b) return null
        val va = c.perDay[a] ?: 0.0; val vb = c.perDay[b] ?: 0.0; val orb = (MOIETY[a] ?: 4.0) + (MOIETY[b] ?: 4.0); val s = sep(la, lb)
        val (angle, name) = ASPECTS.minByOrNull { abs(s - it.first) }!!; val gap = abs(s - angle); if (gap > orb) return null
        val later = abs(sep(la + va / 24, lb + vb / 24) - angle); val applying = later < gap; val rate = (gap - later) * 24
        val days = if (applying && rate > 1e-6) gap / rate else null
        val stays = days != null && sign(la + va * days) == sign(la) && sign(lb + vb * days) == sign(lb)
        return Contact(a, b, name, gap, applying, days, stays) }

    /** The Moon's next application to any planet before she leaves her sign; null when she is void of course by that reckoning (Louis p. 254, the modern rule). */
    fun moonNext(c: Chart): Contact? { val m = c.lon.getValue("Moon"); val v = c.perDay["Moon"] ?: 13.2; val left = (30 - norm(m) % 30) / v
        return CHALDEAN.filter { it != "Moon" }.mapNotNull { p -> val lp = c.lon[p] ?: return@mapNotNull null; val vp = c.perDay[p] ?: 0.0
            ASPECTS.mapNotNull { (angle, name) -> listOf(angle, -angle).distinct().mapNotNull { off -> val target = norm(lp + off); val ahead = norm(target - m); val rel = v - vp
                if (rel <= 0 || ahead > 40) null else { val d = ahead / rel; if (d <= left) Contact("Moon", p, name, ahead, true, d, true) else null } }.minByOrNull { it.days!! } }.minByOrNull { it.days!! } }.minByOrNull { it.days!! } }

    fun considerations(c: Chart): List<Note> { val out = ArrayList<Note>(); val deg = norm(c.asc) % 30; val l1 = ruler(sign(c.asc)); val moon = c.lon.getValue("Moon"); val sun = c.lon.getValue("Sun")
        if (deg < 3) out += Note("The Ascendant is in the first three degrees of its sign (${"%.1f".format(deg)}°): the old rule calls the question premature, unless the degree itself describes the matter.", "Louis p. 48; Gadbury's second consideration, p. 118", true)
        if (deg >= 27) out += Note("The Ascendant is in the last three degrees of its sign (${"%.1f".format(deg)}°): the old rule says it is too late, or the matter is already settled, unless the degree itself describes it.", "Louis p. 48; Gadbury, p. 118", true)
        val tri = Dignities.TRIPLICITY.getValue(Dignities.element(sign(c.asc)))
        if (c.hourRuler == l1 || c.hourRuler in listOf(tri.first, tri.second, tri.third)) out += Note("The lord of the hour (${c.hourRuler}) agrees with the Ascendant: it is its ruler or a ruler of its triplicity. The old test of a radical question is met.", "Louis p. 46 (Lilly counts the day and night rulers; Louis adds the third)", false)
        else out += Note("The lord of the hour (${c.hourRuler}) is neither the Ascendant's ruler ($l1) nor a ruler of its triplicity. By the old test the question is not shown radical this way; Louis also allows a likeness of nature, which the app does not judge.", "Louis p. 46", true)
        val next = moonNext(c)
        if (next == null) { val soft = Dignities.SIGNS[sign(moon)] in setOf("Cancer", "Taurus", "Sagittarius", "Pisces")
            out += Note("The Moon makes no further aspect before she leaves ${Dignities.SIGNS[sign(moon)]}: void of course. The old writers read it as the matter coming to little" + (if (soft) "; Lilly says she is not much hindered in this sign." else ".") + " For a lost thing one modern writer reads it the other way, as the thing turning up.", "Louis p. 254", true) }
        else out += Note("The Moon next applies by ${next.aspect} to ${next.b}, exact in about ${span(next.days!!)} at her present speed: she is not void of course.", "Louis p. 254", false)
        if (Elections.viaCombusta(moon)) out += Note("The Moon is in the Via Combusta as you have it set (${Elections.VIA[Elections.via].label}): Gadbury's third consideration, that the matter goes unluckily.", "Louis p. 118", true)
        c.lon["Saturn"]?.let { s -> val h = houseOf(c, s); if (h == 1) out += Note("Saturn is in the first place: Gadbury's sixth consideration, that the matter may be false or past hope, when Saturn is also in poor condition.", "Louis p. 118", true)
            if (h == 7) out += Note("Saturn is in the seventh place, which the old rule reads as a warning for the judgment of the one who reads the chart.", "Louis p. 118 (Gadbury)", true) }
        val l7 = ruler(signOfHouse(c, 7)); c.lon[l7]?.let { p -> val retro = (c.perDay[l7] ?: 1.0) < 0 && l7 !in setOf("Sun", "Moon"); val comb = l7 != "Sun" && sep(p, sun) <= 8.5
            if (retro || comb) out += Note("The ruler of the seventh ($l7) is ${listOfNotNull(if (retro) "retrograde" else null, if (comb) "combust" else null).joinToString(" and ")}: Gadbury's fifth consideration, that the reader should be slow to judge.", "Louis p. 118", true) }
        return out }

    /** The testimonies for and against, between the querent's ruler and the ruler of the house asked about. */
    fun testimonies(c: Chart, house: Int): List<Note> { val out = ArrayList<Note>(); val l1 = ruler(sign(c.asc)); val lq = ruler(signOfHouse(c, house))
        out += Note("You are shown by $l1, ruler of the rising sign" + (if (l1 == "Moon") "." else ", and by the Moon.") + " The matter is shown by $lq, ruler of place $house (whole sign), and by any planet in that place.", "Louis p. 54", false)
        if (l1 == lq) { out += Note("One planet rules both you and the matter. The rules of perfection between two rulers do not apply as they stand; look to the Moon's application and to the planet's own condition.", "Louis p. 54", true) }
        else { val k = contact(c, l1, lq)
            if (k == null) out += Note("$l1 and $lq are not within orb of any aspect. Without an aspect the old rules look for a third planet to carry or gather their light.", "Louis pp. 94-95", true)
            else if (!k.applying) out += Note("$l1 and $lq are separating from a ${k.aspect} (${"%.1f".format(k.gap)}° past). A separating aspect shows what has been, not what will be.", "Louis p. 54, 93", true)
            else { val soft = k.aspect in setOf("conjunction", "sextile", "trine")
                out += Note("$l1 and $lq apply to a ${k.aspect}, ${"%.1f".format(k.gap)}° from exact" + (if (k.perfectsInSign) ", and reach it before either leaves its sign." else ", but one of them leaves its sign first, which the old rule counts as the aspect failing.") +
                    (if (soft) " The books count an applying ${k.aspect} as a testimony that the matter can come about, when no other planet comes between first." else " The books allow a ${k.aspect} to perfect only when each planet has dignity where it stands, or there is reception between them, and say the result is hard won."), "Louis pp. 93-94", !(soft && k.perfectsInSign))
                val unit = when (MODE[sign(c.lon.getValue(l1)) % 3]) { "cardinal" -> "days (Lilly) or weeks (Gadbury)"; "mutable" -> "weeks (Lilly) or months (Gadbury)"; else -> "months (Lilly) or years (Gadbury)" }
                out += Note("Timing, as the books reckon it: ${"%.0f".format(Math.ceil(k.gap))} degrees to exact, read as $unit because $l1 is in a ${MODE[sign(c.lon.getValue(l1)) % 3]} sign. Louis says to scale the unit to what is likely for the matter.", "Louis pp. 124, 270, 359", false) }
            // translation of light by the Moon or a swifter planet
            CHALDEAN.filter { it != l1 && it != lq }.forEach { t -> val a = contact(c, t, l1); val b = contact(c, t, lq)
                if (a != null && b != null && a.applying != b.applying && abs(c.perDay[t] ?: 0.0) > maxOf(abs(c.perDay[l1] ?: 0.0), abs(c.perDay[lq] ?: 0.0)))
                    out += Note("$t is separating from ${if (!a.applying) l1 else lq} and applying to ${if (a.applying) l1 else lq}: a swifter planet carrying light from one to the other (translation). Bonatti and Sahl ask for reception as well; Lilly does not.", "Louis p. 94", false) }
            CHALDEAN.filter { it != l1 && it != lq }.forEach { t -> val a = contact(c, l1, t); val b = contact(c, lq, t)
                if (a != null && b != null && a.applying && b.applying && abs(c.perDay[t] ?: 0.0) < minOf(abs(c.perDay[l1] ?: 9.0), abs(c.perDay[lq] ?: 9.0)))
                    out += Note("Both $l1 and $lq apply to $t, a slower planet: it may gather their light (collection), which the books read as the matter brought about through a third party, when $t receives them both.", "Louis p. 95", false) } }
        CHALDEAN.filter { p -> c.lon[p]?.let { houseOf(c, it) == house } == true }.takeIf { it.isNotEmpty() }?.let { out += Note("In place $house: ${it.joinToString(", ")}. A planet in the place of the matter speaks for it alongside the ruler.", "Louis p. 54", false) }
        if (house == 8 || house == 6 || house == 1) out += Note("The old books also carry rules for judging sickness and whether a person is alive. The app keeps those as lore to read and does not apply them here.", "Louis p. 269", true)
        return out }
}
