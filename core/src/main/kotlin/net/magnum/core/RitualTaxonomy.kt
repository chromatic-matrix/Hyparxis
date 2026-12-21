package net.magnum.core

/**
 * RITUAL-NAV-001: one browsing category for every rite, worked out from the record itself (its stored family, name and tradition line).
 * Nothing is renamed or removed in the database: the stored family stays on each row. A rite has ONE primary category for browsing and any
 * number of cross-tags; mapping version below changes when the rules change, so saved positions can be told apart.
 *
 * The categories are the ones the real data fills (2,209 rites on 2 Dec 2026), reconciled with the owner's candidate list; "Other" is a
 * visible, reviewable group rather than a place where rites disappear.
 */
object RitualTaxonomy {
    const val VERSION = 1

    data class Category(val key: String, val label: String, val about: String)

    val CATEGORIES = listOf(
        Category("foundations", "Foundations", "Preparation, temple work and method: what the other rites assume"),
        Category("banishing", "Cleansing & Banishing", "Purifications and banishings"),
        Category("pentagram", "Pentagram & Hexagram", "Pentagram, hexagram, heptagram and Rose Cross rites"),
        Category("invocation", "Invocation", "Invocations, the Bornless rite, Holy Guardian Angel work"),
        Category("evocation", "Evocation", "Calling spirits to appearance, as the grimoires describe it"),
        Category("theurgy", "Theurgy & Angelic", "Theurgic ascent and work with angels"),
        Category("planetary", "Planetary & Elemental", "Rites named for a planet (prayers, invocations, sendings, divinations in a sphere) or filed under an element"),
        Category("devotion", "Prayers & Hymns", "Devotions, prayers, hymns and adorations"),
        Category("psalms", "Psalms", "The Psalms and their traditional uses"),
        Category("consecration", "Consecration & Talismans", "Consecrating tools, talismans and amulets"),
        Category("thaumaturgy", "Practical Workings", "Thaumaturgy: workings for a stated end"),
        Category("divination", "Divination & Scrying", "Divination, scrying and dream oracles"),
        Category("calendar", "Lunar & Seasonal", "Rites of the Moon's phases and the year"),
        Category("historical", "Baneful and coercive", "Full records with cautions and the owner's no-harm binding; poison doses withheld"),
        Category("other", "Other", "Not yet placed: review these"))
    private val BY_KEY = CATEGORIES.associateBy { it.key }
    fun category(key: String): Category = BY_KEY[key] ?: BY_KEY.getValue("other")

    /** The stored family without the "From your books · " prefix. */
    fun baseFamily(family: String): String = family.substringAfter("From your books · ").trim()

    private val PSALM = Regex("\\bpsalms?\\b", RegexOption.IGNORE_CASE)
    private val STAR_RITE = Regex("\\b(pentagram|hexagram|heptagram|rose cross)\\b", RegexOption.IGNORE_CASE)
    /** A rite named for a planet: the seven by name (Sol and Luna as the books write them), "planetary", the Olympic spirits. */
    private val PLANET_NAMED = Regex("\\b(saturn|jupiter|mars|venus|mercury|planetary|planets?|olympic)\\b|\\bof the (sun|moon)\\b|\\b(sol|luna)\\b", RegexOption.IGNORE_CASE)
    /** Families whose planet-named rites are browsed under Planetary; a consecration or a banishing stays where its act puts it and carries the Planetary tag. */
    private val PLANET_FAMILIES = setOf("Theurgy", "Invoking", "Devotion", "Solar devotion", "Evocation", "Angelic", "Thaumaturgy", "Method", "Divination", "HGA")

    fun categoryOf(family: String, name: String): String {
        val f = baseFamily(family)
        if (f.startsWith("Historical") || f.startsWith("Baneful")) return "historical"   // the baneful/coercive flag outranks everything
        if (PSALM.containsMatchIn(name)) return "psalms"
        if (f in PLANET_FAMILIES && !STAR_RITE.containsMatchIn(name) && PLANET_NAMED.containsMatchIn(name)) return "planetary"
        return when (f) {
            "Foundations", "Method", "Temple" -> "foundations"
            "Purification", "Banishing" -> if (STAR_RITE.containsMatchIn(name)) "pentagram" else "banishing"
            "Pentagram", "Hexagram", "Heptagram", "Rose Cross" -> "pentagram"
            "Invoking", "Headless/Bornless", "HGA" -> if (STAR_RITE.containsMatchIn(name)) "pentagram" else "invocation"
            "Evocation" -> "evocation"
            "Theurgy", "Angelic" -> "theurgy"
            "Planetary", "Elemental" -> "planetary"
            "Devotion", "Solar devotion" -> "devotion"
            "Consecration" -> "consecration"
            "Thaumaturgy" -> "thaumaturgy"
            "Divination" -> "divination"
            "Lunar", "Seasonal" -> "calendar"
            else -> "other"
        }
    }
    /** A rite the flag rule marks (tools/gen_flags.py) is filed with the baneful and coercive rites, whatever its family. */
    fun categoryOf(r: Ritual): String = if (r.flagged) "historical" else categoryOf(r.family, r.name)

    /** Tradition for the filter, from the free-text tradition line; the first rule that matches wins, the line itself is still shown. */
    val TRADITIONS = listOf("Golden Dawn", "Solomonic", "Greek Magical Papyri", "Picatrix", "Agrippa", "Abramelin", "Thelemic", "Hellenistic", "Bardon", "Arbatel", "Orphic", "Folk", "Modern", "Other")
    fun traditionOf(layer: String): String {
        val l = layer.lowercase()
        return when {
            Regex("\\bgd\\b").containsMatchIn(l) || "golden dawn" in l -> "Golden Dawn"
            "solomon" in l -> "Solomonic"
            "pgm" in l -> "Greek Magical Papyri"
            "picatrix" in l -> "Picatrix"
            "agripp" in l -> "Agrippa"
            "abramelin" in l -> "Abramelin"
            "thelem" in l -> "Thelemic"
            "hellenistic" in l -> "Hellenistic"
            "bardon" in l -> "Bardon"
            "arbatel" in l -> "Arbatel"
            "orphic" in l -> "Orphic"
            "folk" in l || "hoodoo" in l || "traditional" in l -> "Folk"
            "modern" in l || "own design" in l -> "Modern"
            else -> "Other"
        }
    }

    /** Cross-tags read from the rite's name. They narrow a search; they never move a rite to another category. */
    private val TAG_RULES = listOf(
        "Planetary" to Regex("\\b(saturn|jupiter|mars|venus|mercury|planetary|planets?|sol|luna|olympic)\\b|\\bthe sun\\b|\\bof the sun\\b", RegexOption.IGNORE_CASE),
        "Lunar" to Regex("\\b(moon|lunar|lunation|mansions?)\\b", RegexOption.IGNORE_CASE),
        "Solar" to Regex("\\b(sun|solar|helios|resh)\\b", RegexOption.IGNORE_CASE),
        "Elemental" to Regex("\\b(elemental|elements?|fire|water|air|earth|tattva)\\b", RegexOption.IGNORE_CASE),
        "Zodiacal" to Regex("\\b(zodiac|zodiacal|decans?|aries|taurus|gemini|cancer|leo|virgo|libra|scorpio|sagittarius|capricorn|aquarius|pisces|fixed stars?|behenian)\\b", RegexOption.IGNORE_CASE),
        "Qabalistic" to Regex("\\b(qabal\\w*|kabbal\\w*|cabal\\w*|middle pillar|sephir\\w*|tree of life|pathworking|path of)\\b", RegexOption.IGNORE_CASE),
        "Enochian" to Regex("\\b(enochian|watchtowers?|aethyrs?|heptarch\\w*|angelical)\\b", RegexOption.IGNORE_CASE),
        "Angelic" to Regex("\\b(angels?|archangels?|michael|gabriel|raphael|uriel|auriel)\\b", RegexOption.IGNORE_CASE),
        "Dream" to Regex("\\b(dreams?|sleep|incubation)\\b", RegexOption.IGNORE_CASE),
        "Protection" to Regex("\\b(protect\\w*|ward\\w*|shield\\w*|guard\\w*|defen[cs]e)\\b", RegexOption.IGNORE_CASE))
    val TAGS: List<String> = TAG_RULES.map { it.first }
    fun tagsOf(name: String): Set<String> = TAG_RULES.filter { it.second.containsMatchIn(name) }.map { it.first }.toSet()

    data class Query(val text: String = "", val tradition: String = "", val tags: Set<String> = emptySet(), val fullOnly: Boolean = false,
                     val favouritesOnly: Boolean = false, val recentOnly: Boolean = false) {
        val active: Boolean get() = text.isNotBlank() || tradition.isNotEmpty() || tags.isNotEmpty() || fullOnly || favouritesOnly || recentOnly
    }

    data class Section(val category: Category, val rites: List<Ritual>)

    /** The rites that pass the query, in their categories, in the fixed category order; empty categories are left out. All conditions must hold. */
    fun sections(all: List<Ritual>, q: Query = Query(), favourites: Set<String> = emptySet(), recent: List<String> = emptyList()): List<Section> {
        val t = q.text.trim()
        val kept = all.filter { r ->
            (t.isEmpty() || r.name.contains(t, true) || r.family.contains(t, true) || r.layer.contains(t, true) || r.id.contains(t, true)) &&
            (q.tradition.isEmpty() || traditionOf(r.layer) == q.tradition) &&
            (q.tags.isEmpty() || tagsOf(r.name).containsAll(q.tags)) &&
            (!q.fullOnly || r.record != null) && (!q.favouritesOnly || r.id in favourites) && (!q.recentOnly || r.id in recent)
        }
        val by = kept.groupBy { categoryOf(it) }
        return CATEGORIES.mapNotNull { c -> by[c.key]?.let { Section(c, it) } }
    }

    /** Where each section's header sits in the flat list (header, then its rites), for jumping and for knowing which section is on screen. */
    fun headerIndices(sections: List<Section>): List<Int> { var i = 0; return sections.map { s -> i.also { i += 1 + s.rites.size } } }
    fun sectionAt(headers: List<Int>, firstVisible: Int): Int { var at = 0; for ((n, h) in headers.withIndex()) if (h <= firstVisible) at = n else break; return at }
}
