package net.magnum.core

/**
 * The Golden Dawn "Opening of the Key" (Book T, "A Method of Divination by the Tarot"; also Crowley, Liber 78, Equinox I:8, 1912).
 * Pure arithmetic: shuffling, cutting, dealing, counting and pairing. Interpretation is the reader's.
 * Card names are the app's Waite names (Waite King = Golden Dawn Prince; Page = Princess).
 */
object OpeningKey {
    private val ELEMENTAL = setOf("The Fool", "The Hanged Man", "The Last Judgment")                 // Aleph, Mem, Shin
    private val PLANETARY = setOf("The Magician", "The High Priestess", "The Empress", "Wheel of Fortune", "The Tower", "The Sun", "The World")
    private val SMALL = listOf("Two", "Three", "Four", "Five", "Six", "Seven", "Eight", "Nine", "Ten")

    /** Book T counting value: Knights, Queens and Princes 4; Princesses 7; Aces 11; small cards their number; trumps 3 / 9 / 12. */
    fun count(card: String): Int {
        val rank = card.substringBefore(" of ", "")
        return when {
            rank in listOf("Knight", "Queen", "King") -> 4
            rank == "Page" -> 7
            rank == "Ace" -> 11
            rank in SMALL -> SMALL.indexOf(rank) + 2
            card in ELEMENTAL -> 3
            card in PLANETARY -> 9
            else -> 12                                  // the twelve zodiacal trumps
        }
    }

    fun suit(card: String): String? = card.substringAfter(" of ", "").ifBlank { null }?.takeIf { it in listOf("Wands", "Cups", "Swords", "Pentacles") }

    /** Liber 78, "Of the dignities". Swords are inimical to Pentacles, Wands to Cups; other suit pairs are friendly. */
    fun relation(a: String, b: String): Int {
        val x = suit(a) ?: return 0; val y = suit(b) ?: return 0
        if (x == y) return 2
        val enemies = setOf(setOf("Swords", "Pentacles"), setOf("Wands", "Cups"))
        return if (setOf(x, y) in enemies) -1 else 1
    }

    /** Dignity of a card from its two neighbours (either may be null at the end of a row). */
    fun dignity(left: String?, card: String, right: String?): String {
        if (left == null || right == null) return "one neighbour only"
        if (relation(left, right) == -1) return "between contraries: little affected"
        val l = relation(left, card); val r = relation(right, card)
        return when {
            l == 2 && r == 2 -> "same suit on both sides: greatly strengthened"
            l == -1 && r == -1 -> "opposed on both sides: greatly weakened"
            l == -1 || r == -1 -> "partly weakened"
            l >= 1 && r >= 1 -> "well dignified"
            else -> "neutral"
        }
    }

    /**
     * Count from the significator: the starting card counts as one. Each card reached gives the next count.
     * Stops on the first card already reached (the usual reading of the rule; Book T does not spell out the stop).
     * [ring] makes the row circular (it is always treated as circular when the count runs past the end, as is usual practice).
     */
    fun story(row: List<String>, sig: Int, forward: Boolean = true): List<Int> {
        val n = row.size; if (n == 0) return emptyList()
        val seen = LinkedHashSet<Int>(); var i = sig
        while (i !in seen) {
            seen.add(i)
            val step = count(row[i]) - 1
            i = Math.floorMod(if (forward) i + step else i - step, n)
            if (seen.size > n) break
        }
        return seen.toList()
    }

    /** Pairs outward from the significator: (sig-1, sig+1), (sig-2, sig+2)… In a ring, until the two sides meet. */
    fun pairs(row: List<String>, sig: Int, ring: Boolean = false): List<Pair<Int, Int>> = buildList {
        val n = row.size
        if (ring) { var k = 1; while (2 * k < n) { add(Math.floorMod(sig - k, n) to Math.floorMod(sig + k, n)); k++ } }
        else { var k = 1; while (sig - k >= 0 && sig + k < n) { add(sig - k to sig + k); k++ } }
    }

    data class Drawn(val card: String, val reversed: Boolean = false)

    /** First operation: cut, top half to the left, cut each again to the left. Returns the four stacks right to left: Yod, Heh, Vau, Heh final. */
    fun firstOperation(deck: List<String>, rnd: java.util.Random): List<List<String>> {
        fun cutPoint(n: Int) = if (n < 4) n / 2 else n / 4 + rnd.nextInt(n / 2 + 1)
        val k = cutPoint(deck.size); val top = deck.subList(0, k); val bottom = deck.subList(k, deck.size)
        val kt = cutPoint(top.size); val kb = cutPoint(bottom.size)
        // left to right on the table: top-of-top, rest-of-top, top-of-bottom, rest-of-bottom
        val leftToRight = listOf(top.subList(0, kt), top.subList(kt, top.size), bottom.subList(0, kb), bottom.subList(kb, bottom.size))
        return leftToRight.reversed().map { it.toList() }
    }
    val STACK_NAMES = listOf("Yod (Fire): work, business", "Heh (Water): love, marriage, pleasure", "Vau (Air): trouble, loss, scandal, quarrelling", "Heh final (Earth): money, goods, material matters")

    /** Deal round-robin into [n] packs (12 houses, 12 signs, 10 Sephiroth). */
    fun deal(deck: List<String>, n: Int): List<List<String>> = List(n) { p -> deck.filterIndexed { i, _ -> i % n == p } }

    /** Fourth operation: the significator and the 36 cards following it in the pack, as a ring with the significator at 0. */
    fun ring(deck: List<String>, significator: String): List<String> {
        val s = deck.indexOf(significator); require(s >= 0)
        return (0..36).map { deck[(s + it) % deck.size] }
    }

    val HOUSES = listOf("1 Life, self", "2 Money, goods", "3 Siblings, short journeys, letters", "4 Home, parents, endings", "5 Children, pleasure", "6 Illness, work, servants",
        "7 Marriage, partners, open enemies", "8 Death, others' money", "9 Long journeys, religion, learning", "10 Career, honour", "11 Friends, hopes", "12 Secret enemies, sorrow, confinement")
    val SIGNS = net.magnum.core.SIGNS
    val SEPHIROTH = listOf("1 Kether", "2 Chokmah", "3 Binah", "4 Chesed", "5 Geburah", "6 Tiphareth", "7 Netzach", "8 Hod", "9 Yesod", "10 Malkuth")
}
