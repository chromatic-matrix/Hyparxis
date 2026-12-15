package net.magnum.core

/**
 * Maps the image files of a user-owned Tarot deck to the 78 standard cards (Waite names, as used everywhere in the app).
 * Pure functions so the mapping can be tested; the importer copies files only after the user confirms the result.
 */
object DeckMapper {
    val MAJORS = listOf("The Fool", "The Magician", "The High Priestess", "The Empress", "The Emperor", "The Hierophant", "The Lovers", "The Chariot",
        "Strength (Fortitude)", "The Hermit", "Wheel of Fortune", "Justice", "The Hanged Man", "Death", "Temperance", "The Devil", "The Tower",
        "The Star", "The Moon", "The Sun", "The Last Judgment", "The World")
    val SUITS = listOf("Wands", "Cups", "Swords", "Pentacles")
    val RANKS = listOf("Ace", "Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten", "Page", "Knight", "Queen", "King")
    val DECK: List<String> = MAJORS + SUITS.flatMap { s -> RANKS.map { "$it of $s" } }

    /** Court naming used by the deck's files. WAITE: Page/Knight/Queen/King. GOLDEN_DAWN: Princess/Prince/Queen/King, where the
     *  mounted King is the Waite Knight and the Prince the Waite King (Book T; also Hermetic decks). THOTH: Princess/Prince/Queen/Knight. */
    enum class Courts { WAITE, GOLDEN_DAWN, THOTH }

    private val majorWords: List<Pair<Regex, Int>> = listOf(
        "fool" to 0, "magician|magus|juggler|bateleur" to 1, "high ?priestess|priestess|papess" to 2, "empress" to 3, "emperor" to 4,
        "hierophant|pope" to 5, "lovers?" to 6, "chariot" to 7, "strength|fortitude|lust|force" to 8, "hermit" to 9,
        "wheel|fortune" to 10, "justice|adjustment" to 11, "hanged|hanging" to 12, "death" to 13, "temperance|art" to 14, "devil" to 15,
        "tower" to 16, "star" to 17, "moon" to 18, "sun" to 19, "judge?ment|aeon|aeon" to 20, "world|universe" to 21)
        .map { (w, i) -> Regex("(^|[^a-z])($w)([^a-z]|$)") to i }
    private val suitWords = listOf("wands?|rods?|staves|staffs?|batons?|clubs?|sceptres?" to "Wands", "cups?|chalices?|goblets?" to "Cups",
        "swords?|blades?" to "Swords", "pentacles?|coins?|disks?|discs?|deniers?|pents?|pentacoli" to "Pentacles")
        .map { (w, s) -> Regex("(^|[^a-z])($w)([^a-z]|$|\\d)") to s }
    private val courtWords = listOf("page|knave|princess|daughter" to "PAGE", "prince|son" to "PRINCE", "knight|cavalier" to "KNIGHT", "queen" to "QUEEN", "king" to "KING")

    private fun clean(name: String) = name.substringAfterLast('/').substringBeforeLast('.').lowercase()
        .replace(Regex("[_\\-.+]+"), " ").replace(Regex("(?<=[a-z])(?=\\d)|(?<=\\d)(?=[a-z])"), " ")

    /** The card a file name refers to, or null. [strengthIs8] decides bare numbers 8/11 when a major has no name. */
    fun cardFor(fileName: String, courts: Courts = Courts.WAITE, strengthIs8: Boolean = true): String? {
        val n = " " + clean(fileName) + " "
        val suit = suitWords.firstOrNull { it.first.containsMatchIn(n) }?.second
        if (suit != null) {
            val court = courtWords.firstOrNull { Regex("(^|[^a-z])(${it.first})([^a-z]|$)").containsMatchIn(n) }?.second
            if (court != null) {
                val waite = when (courts) {
                    Courts.WAITE -> mapOf("PAGE" to "Page", "KNIGHT" to "Knight", "QUEEN" to "Queen", "KING" to "King", "PRINCE" to "King")
                    Courts.GOLDEN_DAWN -> mapOf("PAGE" to "Page", "PRINCE" to "King", "QUEEN" to "Queen", "KING" to "Knight", "KNIGHT" to "Knight")
                    Courts.THOTH -> mapOf("PAGE" to "Page", "PRINCE" to "King", "QUEEN" to "Queen", "KNIGHT" to "Knight", "KING" to "Knight")
                }[court] ?: return null
                return "$waite of $suit"
            }
            val words = listOf("ace|one", "two", "three", "four", "five", "six", "seven", "eight", "nine", "ten")
            words.forEachIndexed { i, w -> if (Regex("(^|[^a-z])($w)([^a-z]|$)").containsMatchIn(n)) return "${RANKS[i]} of $suit" }
            val k = Regex("(?<![a-z\\d])(\\d{1,2})(?!\\d)").findAll(n).map { it.value.toInt() }.lastOrNull { it in 1..14 } ?: return null
            return if (k <= 10) "${RANKS[k - 1]} of $suit" else "${listOf("Page", "Knight", "Queen", "King")[k - 11]} of $suit"
        }
        majorWords.firstOrNull { it.first.containsMatchIn(n) }?.let { return MAJORS[it.second] }
        val m = Regex("(major|maj|trump|atu|arcana|ar|m)\\s*(\\d{1,2})|^\\s*(\\d{1,2})\\s*$").find(n.trim()) ?: return null
        val k = (m.groupValues[2].ifBlank { m.groupValues[3] }).toInt()
        if (k !in 0..21) return null
        val idx = if (!strengthIs8 && (k == 8 || k == 11)) (if (k == 8) 11 else 8) else k
        return MAJORS[idx]
    }

    data class Result(val mapped: Map<String, String>, val unmatched: List<String>, val duplicates: Map<String, List<String>>, val missing: List<String>) {
        val complete get() = missing.isEmpty() && duplicates.isEmpty()
    }

    /** Map a list of image file names; reports missing cards, duplicates and unmatched files for the user to review. */
    fun map(files: List<String>, courts: Courts = Courts.WAITE, strengthIs8: Boolean = true): Result {
        val byCard = files.filter { it.substringAfterLast('.').lowercase() in setOf("jpg", "jpeg", "png", "webp") }
            .groupBy { cardFor(it, courts, strengthIs8) }
        val dup = byCard.filterKeys { it != null }.filterValues { it.size > 1 }.mapKeys { it.key!! }
        return Result(byCard.filterKeys { it != null }.mapKeys { it.key!! }.mapValues { it.value.first() },
            byCard[null].orEmpty(), dup, DECK.filter { it !in byCard.keys })
    }

    /** Suggests the deck's court naming from its file names: Princes and Knights together = Thoth; Princes with Kings = Golden Dawn;
     *  otherwise Waite. The user can still change it before importing. */
    fun guessCourts(files: List<String>): Courts {
        fun has(w: String) = files.any { Regex("(^|[^a-z])($w)([^a-z]|$)").containsMatchIn(" " + clean(it) + " ") }
        val princes = has("prince|princess")
        return when { princes && has("knight") -> Courts.THOTH; princes -> Courts.GOLDEN_DAWN; else -> Courts.WAITE }
    }

    /** Safe zip entry name: no absolute paths, no "..", image files only. */
    fun safeEntry(name: String): Boolean = !name.startsWith("/") && ".." !in name.split('/', '\\') && name.substringAfterLast('.').lowercase() in setOf("jpg", "jpeg", "png", "webp")
}
