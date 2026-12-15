package net.magnum.core

/**
 * Mansion-aware image election (DISCOVERED_FEATURES #1): find the lunar mansions whose recorded works serve a purpose, and judge the Moon
 * at the moment of a window by the conditions the image books repeat (Picatrix 4.9 and the Thabit/Agrippa line): the Moon increasing in
 * light and free of the Sun's beams. Correspondence is not identity: a mansion "for" a purpose means a source lists that work under it.
 */
object MansionElection {
    /** Purpose words and the words the sources use for them (all lower case; matched as substrings of the works text). */
    val PURPOSES: Map<String, List<String>> = linkedMapOf(
        "Love and friendship" to listOf("love", "friend", "affection", "marriage", "concord", "reconcil", "union"),
        "Wealth and trade" to listOf("wealth", "gain", "profit", "merchan", "money", "trade", "commerce", "prosper"),
        "Travel" to listOf("travel", "journey", "voyage", "sail", "road"),
        "Health and healing" to listOf("health", "heal", "sick", "cure", "medicine", "illness"),
        "Harvest, building and land" to listOf("harvest", "crop", "plant", "sow", "build", "land", "tree", "field"),
        "Protection and release" to listOf("protect", "safe", "captiv", "prison", "release", "escape", "free"),
        "Power, favour and success" to listOf("favour", "favor", "honour", "honor", "success", "victory", "king", "lord", "dignit"),
        "Learning and knowledge" to listOf("learn", "knowledge", "wisdom", "study", "science"),
        "Discord and harm (record only)" to listOf("discord", "enmity", "destr", "harm", "separat", "hatred", "ruin", "enem"),
    )

    /** Mansions (1-28) whose works text contains any of [words]; each with the words found, best match first. */
    fun match(works: Map<Int, String>, words: List<String>): List<Pair<Int, List<String>>> {
        val ws = words.map { it.trim().lowercase() }.filter { it.length >= 3 }
        if (ws.isEmpty()) return emptyList()
        return works.mapNotNull { (n, txt) -> val t = txt.lowercase(); val hit = ws.filter { t.contains(it) }; if (hit.isEmpty()) null else n to hit }
            .sortedWith(compareByDescending<Pair<Int, List<String>>> { it.second.size }.thenBy { it.first })
    }

    /** Free text: the words of a query of the person's own. */
    fun words(query: String): List<String> = query.lowercase().split(Regex("[^\\p{L}]+")).filter { it.length >= 3 }

    data class MoonState(val elongation: Double, val waxing: Boolean, val combust: Boolean, val underBeams: Boolean, val verdict: String, val good: Boolean)

    /** The Moon's condition from the Sun's and Moon's longitudes: increasing in light, combust (within 8.5°), under the beams (within 15°). */
    fun moon(sunLon: Double, moonLon: Double): MoonState {
        val e = ((moonLon - sunLon) % 360 + 360) % 360
        val sep = if (e > 180) 360 - e else e
        val waxing = e in 0.0..180.0
        val combust = sep <= 8.5; val beams = sep < 15.0
        val verdict = when {
            combust -> "Moon combust (${"%.1f".format(sep)}° from the Sun): the image books avoid this"
            beams -> "Moon under the Sun's beams (${"%.1f".format(sep)}°): weak"
            waxing -> "Moon increasing in light (${"%.0f".format(e)}° past the Sun): favoured for images of increase"
            else -> "Moon decreasing in light: the books keep this for works of diminishing or ending"
        }
        return MoonState(e, waxing, combust, beams, verdict, waxing && !beams)
    }
}
