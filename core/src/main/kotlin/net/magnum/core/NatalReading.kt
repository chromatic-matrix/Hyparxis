package net.magnum.core

/**
 * The natal reading (owner request 14 Dec 2026): for each of the seven planets, where it stands (sign, degree, whole-sign house),
 * its condition (essential dignity), its aspects, what the owner's books say of it in that sign (each book separately, with page),
 * its correspondences in magic, and how to work with it. Book readings are the books' own (paraphrased in the mined records);
 * the "how to work with it" lines are composed rules from traditional practice, labelled as such.
 */
object NatalReading {
    val SIGNS = Dignities.SIGNS
    val HOUSE_TOPICS = listOf("self, body, life direction", "money, possessions, livelihood", "siblings, short journeys, study, speech", "home, family, roots, the end of matters",
        "children, pleasure, creativity, love affairs", "illness, work, service, servants and small animals", "partners, marriage, open enemies, contracts",
        "death, other people's money, inheritance, the occult", "long journeys, religion, philosophy, higher learning, dreams", "career, honour, public standing, the mother (or father)",
        "friends, allies, hopes, patrons", "hidden enemies, confinement, self-undoing, secret work, retreat")
    data class Planet(val name: String, val lon: Double, val sign: String, val degree: Double, val house: Int, val dignities: List<String>, val aspects: List<String>, val guidance: List<String>,
                      val pairs: List<Pair<String, String>> = emptyList())
    /** The names a book may use for an aspect between [a] and [b] ("Moon trine Sun", "Sun trine Moon", "Moon conjunction Sun" …). */
    fun aspectEntities(a: String, name: String, b: String): List<String> { val forms = when (name) { "conjunct" -> listOf("conjunct", "conjunction"); "opposite" -> listOf("opposite", "opposition"); else -> listOf(name) }
        return forms.flatMap { f -> listOf("$a $f $b", "$b $f $a") } }
    fun signOf(lon: Double) = SIGNS[((lon % 360 + 360) % 360 / 30).toInt()]
    fun houseOf(lon: Double, asc: Double) = (((lon % 360 + 360) % 360 / 30).toInt() - ((asc % 360 + 360) % 360 / 30).toInt() + 12) % 12 + 1
    /** Composed working rules from the planet's condition and house (tradition-based guidance, not a quotation). */
    fun guidance(p: String, dig: List<String>, house: Int): List<String> = buildList {
        val strong = dig.any { it.startsWith("domicile") || it.startsWith("exaltation") }; val weak = dig.any { it.contains("debility") }
        if (strong) add("$p is strong by sign: an ally. Its rites, hours and talismans work with the grain of your chart; begin planetary work here.")
        if (weak) add("$p is debilitated (${dig.filter { it.contains("debility") }.joinToString { it.substringBefore(" (") }}): its matters ask for care. Traditional remedy: strengthen it by a talisman or invocation made when it is well placed in the sky (see Talisman election), and by its virtue practised.")
        if (!strong && !weak) add("$p is peregrine or in minor dignity: it takes its colour from the planets that rule its sign; work through its sign's ruler as well.")
        add("It works through house $house: ${HOUSE_TOPICS[house - 1]}. Rites of $p bear on these matters for you first.")
    }
    /** Each sign's manner in a few keywords, with its quadruplicity, element and domicile lord (common delineation keywords; composed). */
    val SIGN_KEYS = mapOf("Aries" to "bold, direct, quick to begin", "Taurus" to "steady, sensual, patient, attached to what is tangible",
        "Gemini" to "curious, quick-witted, talkative, many-sided", "Cancer" to "protective, feeling, tenacious, home-loving",
        "Leo" to "proud, warm, generous, wishing to shine", "Virgo" to "discerning, exact, useful, given to analysis and service",
        "Libra" to "courteous, fair-minded, relating, seeking balance", "Scorpio" to "intense, private, penetrating, enduring",
        "Sagittarius" to "free, generous, philosophical, ranging far", "Capricorn" to "ambitious, disciplined, practical, patient",
        "Aquarius" to "independent, principled, detached, thinking for the many", "Pisces" to "receptive, compassionate, imaginative, devotional")
    fun signFrame(i: Int) = "${listOf("cardinal", "fixed", "mutable")[i % 3]} ${listOf("fire", "earth", "air", "water")[i % 4]}, ruled by ${Dignities.DOMICILE_LORD[i]}"
    private fun idx(lon: Double) = ((lon % 360 + 360) % 360 / 30).toInt() % 12
    private fun ord(n: Int) = TransitReading.ord(n)

    /** The Ascendant by sign, and its lord (the chart ruler) by sign and house. [pos]: natal planet longitudes. */
    fun ascendantReading(asc: Double, pos: Map<String, Double>): String { val i = idx(asc); val lord = Dignities.DOMICILE_LORD[i]
        return "Ascendant in ${SIGNS[i]} (${signFrame(i)}): the tradition reads the rising sign as the body, temperament and the manner in which you meet the world, " +
            "here ${SIGN_KEYS[SIGNS[i]]}. Its lord, $lord, is the ruler of the chart" + (pos[lord]?.let { l -> val h = houseOf(l, asc)
            ", standing in ${signOf(l)} in your ${ord(h)} house (${HOUSE_TOPICS[h - 1]}): the life is steered toward those matters." } ?: ".") }

    /** The Midheaven by sign and whole-sign house, and its lord. */
    fun midheavenReading(mc: Double, asc: Double, pos: Map<String, Double>): String { val i = idx(mc); val lord = Dignities.DOMICILE_LORD[i]; val h = houseOf(mc, asc)
        return "Midheaven in ${SIGNS[i]} (${signFrame(i)}), in your ${ord(h)} whole-sign house: the summit of the chart, read for career, honour and public standing, " +
            "here taking the manner ${SIGN_KEYS[SIGNS[i]]}." + (if (h != 10) " With whole-sign houses the Midheaven need not fall in the 10th; the tradition then reads both the 10th sign and the Midheaven's own sign for the work in the world." else "") +
            (pos[lord]?.let { l -> val hl = houseOf(l, asc); " Its lord, $lord, stands in ${signOf(l)} in your ${ord(hl)} (${HOUSE_TOPICS[hl - 1]})." } ?: "") }

    /** A composed reading of a natal aspect between [a] and [b] (planets or angles). */
    fun aspectReading(a: String, aspect: String, b: String): String {
        val na = TransitReading.NATURE[a] ?: a.lowercase(); val nb = TransitReading.NATURE[b] ?: b.lowercase()
        val ben = setOf("Venus", "Jupiter"); val mal = setOf("Mars", "Saturn")
        val tone = when { aspect == "trine" || aspect == "sextile" -> "The tradition counts it a harmony: the two work together with little friction."
            aspect == "square" || aspect == "opposite" -> if (a in ben || b in ben) "A hard aspect softened by a benefic: tension that can be turned to good."
                else "A hard aspect: the two pull against each other, a lifelong tension that becomes strength when worked consciously."
            else -> when { a in mal || b in mal -> "Joined to a malefic, the other planet's matters are tested and toughened."; a in ben || b in ben -> "Joined to a benefic, the other planet's matters are eased and blessed."
                else -> "The two natures are fused: neither acts without the other." } }
        return "$a ($na) $aspect $b ($nb). ${TransitReading.ASPECT_NATURE[aspect] ?: ""} $tone"
    }

    data class Lot(val name: String, val lon: Double, val sign: String, val house: Int, val lord: String, val formula: String, val meaning: String)
    /** The Lots of Fortune and Spirit (Hellenistic formulas, reversed by night), with sign, whole-sign house and lord. Returns (day chart?, lots). */
    fun lots(asc: Double, sun: Double, moon: Double): Pair<Boolean, List<Lot>> {
        val day = Hellenistic.isDay(asc, sun)
        val f = Hellenistic.fortune(asc, sun, moon, day); val s = Hellenistic.spirit(asc, sun, moon, day)
        fun lot(name: String, lon: Double, formula: String, what: String) = Lot(name, lon, signOf(lon), houseOf(lon, asc), Dignities.DOMICILE_LORD[idx(lon)], formula, what)
        return day to listOf(
            lot("Lot of Fortune", f, if (day) "day chart: Ascendant + Moon − Sun" else "night chart: Ascendant + Sun − Moon",
                "the Moon's lot: the body, health, livelihood and what comes to you by fortune"),
            lot("Lot of Spirit", s, if (day) "day chart: Ascendant + Sun − Moon" else "night chart: Ascendant + Moon − Sun",
                "the Sun's lot: the mind, intention, action and career, what you do by choice"))
    }

    fun planets(pos: Map<String, Double>, asc: Double, day: Boolean): List<Planet> {
        val seven = listOf("Sun", "Moon", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")
        val asp = Natal.natalAspects(pos.filterKeys { it in seven } + mapOf("Ascendant" to asc), 6.0)
        return seven.filter { it in pos }.map { p -> val l = pos.getValue(p); val d = Dignities.dignitiesAt(p, l, day); val h = houseOf(l, asc)
            Planet(p, l, signOf(l), (l % 30 + 30) % 30, h, d, asp.filter { it.a == p || it.b == p }.map { a -> "${if (a.a == p) a.b else a.a}: ${a.name}, orb %.1f°".format(a.orb) }, guidance(p, d, h),
                asp.filter { it.a == p || it.b == p }.map { a -> a.name to (if (a.a == p) a.b else a.a) }) }
    }
}
