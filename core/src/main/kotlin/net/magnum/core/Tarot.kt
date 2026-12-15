package net.magnum.core


/** Tarot helpers. Card names follow Waite (Pentacles, not Disks). */
object Tarot {
    private val NUM = mapOf("1" to "Ace", "2" to "Two", "3" to "Three", "4" to "Four", "5" to "Five", "6" to "Six", "7" to "Seven", "8" to "Eight", "9" to "Nine", "10" to "Ten")
    /** "8 of Wands: Swiftness" (Golden Dawn decan card) -> "Eight of Wands". Null when it doesn't parse. */
    fun fromDecan(gd: String): String? {
        val m = Regex("""^(\d+) of (Wands|Cups|Swords|Pentacles|Disks|Coins)""").find(gd.trim()) ?: return null
        val suit = when (m.groupValues[2]) { "Disks", "Coins" -> "Pentacles"; else -> m.groupValues[2] }
        return NUM[m.groupValues[1]]?.let { "$it of $suit" }
    }
    data class Drawn(val card: String, val reversed: Boolean)
    /**
     * A reading's cards from a new pack, shuffled and cut as Waite directs and dealt from the top (see Casting.kt). Until 0.84.0 this was
     * a list shuffle with one coin per card for "reversed"; fair, but not how a pack behaves. The apps keep the owner's pack between
     * readings and use [Pack] directly; this stays for callers and tests that need a one-off deal.
     */
    fun deal(deck: List<String>, n: Int, rnd: java.util.Random = EntropyPool(), reversals: Boolean = true): List<Drawn> {
        val pack = Pack(deck); Casting.waite(pack, rnd, reversals); return pack.top(n)
    }
}
