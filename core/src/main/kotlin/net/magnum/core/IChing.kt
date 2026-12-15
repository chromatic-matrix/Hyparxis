package net.magnum.core


/**
 * I Ching casting and lookup. Lines are numbered bottom (index 0) to top. Three-coin method: heads = 3, tails = 2; or the yarrow stalks;
 * 6 old yin (changing), 7 young yang, 8 young yin, 9 old yang (changing). Trigram names follow Skinner Y1
 * (Heaven, Lake, Fire, Thunder, Wind, Water, Mountain, Earth); their line forms are the standard ones (1 = yang, bottom first).
 * Hexagram numbers come from Skinner's table at run time (upper and lower trigram -> King Wen number), not from this file.
 */
object IChing {
    val TRIGRAM_LINES = mapOf("Heaven" to listOf(1, 1, 1), "Lake" to listOf(1, 1, 0), "Fire" to listOf(1, 0, 1), "Thunder" to listOf(1, 0, 0),
        "Wind" to listOf(0, 1, 1), "Water" to listOf(0, 1, 0), "Mountain" to listOf(0, 0, 1), "Earth" to listOf(0, 0, 0))
    fun trigramOf(lines: List<Int>): String = TRIGRAM_LINES.entries.first { it.value == lines }.key
    fun yang(v: Int) = if (v == 7 || v == 9) 1 else 0
    /** Six values (6-9), bottom first, by three coins thrown six times. */
    fun cast(rnd: java.util.Random = EntropyPool()): List<Int> = List(6) { Casting.coinLine(rnd).value }
    /** Six values by the yarrow stalks (eighteen divisions counted out: see Casting.yarrowLine). */
    fun castYarrow(rnd: java.util.Random = EntropyPool()): List<Int> = List(6) { Casting.yarrowLine(rnd).value }
    /** (upper, lower) trigram names of the primary hexagram and of the relating hexagram after changing lines turn. */
    fun primary(v: List<Int>): Pair<String, String> { val b = v.map(::yang); return trigramOf(b.subList(3, 6)) to trigramOf(b.subList(0, 3)) }
    fun relating(v: List<Int>): Pair<String, String> { val b = v.map { when (it) { 6 -> 1; 9 -> 0; else -> yang(it) } }; return trigramOf(b.subList(3, 6)) to trigramOf(b.subList(0, 3)) }
    fun changing(v: List<Int>): List<Int> = v.indices.filter { v[it] == 6 || v[it] == 9 }.map { it + 1 }
    /** Unicode hexagram symbol (U+4DC0 block, which is in King Wen order). */
    fun glyph(kingWen: Int): String = String(Character.toChars(0x4DC0 + kingWen - 1))
}
