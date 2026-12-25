package net.magnum.core

import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.math.roundToInt

/**
 * The casting engine behind every divination in the apps (tarot, runes, I Ching, geomancy).
 * Owner's instruction, 1 Dec 2026: every mechanism "as accurate and close to real divination as possible".
 *
 * 1. Nothing is fixed beforehand. There is no seed and no date-based choice. Every random choice is drawn from a pool that is stirred
 *    by the querent's own acts (the instant of each touch to the nanosecond, where the finger was, how the phone moved in the hand)
 *    and by the operating system's hardware-fed generator.
 * 2. The physical procedure is carried out, not its result sampled: a pack is riffled, packets are turned end for end, it is cut where
 *    the querent cuts and dealt from the top; three coins are thrown; forty-nine stalks are divided and counted off by fours; points
 *    are struck and counted odd or even; staves come out of a bag one at a time.
 * 3. A pack is an object with a state. Its order, and which cards lie reversed, are kept between readings like a pack on a shelf.
 * 4. Every cast can say what was done (the receipt), so the reading can be checked.
 *
 * The pool is a java.util.Random so the existing dealing code can draw from it. It cannot be seeded: [setSeed] does nothing.
 * Mixing is SHA-256: state = H(state, kind, contribution); output blocks = H(state, counter). A fresh contribution discards any
 * unused output, so the very next draw already depends on it. With [system] false the pool holds only what is stirred in, which
 * makes tests repeatable; the apps always use the default.
 */
class EntropyPool(system: Boolean = true) : java.util.Random() {
    private var state: ByteArray? = null            // null only while the superclass constructor runs
    private var block = ByteArray(0)
    private var at = 0
    private var counter = 0L

    /** Contributions that were the querent's own acts (touches, releases, cuts). */
    var acts = 0; private set
    /** Motion-sensor readings stirred in while the phone was in the hand. */
    var motions = 0; private set
    /** Bytes taken from the operating system's generator. */
    var systemBytes = 0; private set

    init { state = ByteArray(32); if (system) stirSystem() }

    override fun setSeed(seed: Long) { /* never seeded: the pool is only ever stirred */ }

    private fun longs(v: LongArray): ByteArray { val b = java.nio.ByteBuffer.allocate(8 * v.size); v.forEach { b.putLong(it) }; return b.array() }

    @Synchronized private fun absorb(kind: Int, data: ByteArray) {
        val md = MessageDigest.getInstance("SHA-256"); md.update(state!!); md.update(kind.toByte()); md.update(data)
        state = md.digest(); at = block.size
    }

    fun stirSystem() { val b = ByteArray(32); SecureRandom().nextBytes(b); absorb(1, b); systemBytes += 32 }
    /** The querent's act, as whatever numbers describe it: when (nanoseconds), where, how long, how hard. */
    fun stir(vararg v: Long) { absorb(2, longs(v)); acts++ }
    /** A reading of the phone's movement in the hand. */
    fun stirMotion(vararg v: Long) { absorb(3, longs(v)); motions++ }

    @Synchronized override fun next(bits: Int): Int {
        if (at + 4 > block.size) {
            val md = MessageDigest.getInstance("SHA-256"); md.update(state!!); md.update(4.toByte())
            md.update(java.nio.ByteBuffer.allocate(8).putLong(counter++).array()); block = md.digest(); at = 0
        }
        val v = ((block[at].toInt() and 0xFF) shl 24) or ((block[at + 1].toInt() and 0xFF) shl 16) or ((block[at + 2].toInt() and 0xFF) shl 8) or (block[at + 3].toInt() and 0xFF)
        at += 4
        return v ushr (32 - bits)
    }
}

/**
 * A tarot pack as a physical object lying face down: position 0 is the top card. Each card is upright or reversed (turned end for end).
 * Only turning a packet changes which way up a card lies; riffling and cutting never do, exactly as with real cards.
 */
class Pack(val names: List<String>, saved: String? = null) {
    private var order = IntArray(names.size) { it }
    private val rev = BooleanArray(names.size)          // by card number
    /** What has been done since the pack was last taken up: for the receipt. */
    var riffles = 0; private set
    var turned = 0; private set
    val cuts = ArrayList<Int>()
    /** True when there was no usable saved state: a new pack in its printed order, every card upright. */
    val fresh: Boolean
    val size get() = order.size

    init { fresh = !(saved != null && restore(saved)) }

    fun takeUp() { riffles = 0; turned = 0; cuts.clear() }

    /**
     * One riffle shuffle, by the Gilbert-Shannon-Reeds model of how hands riffle: the pack is cut near the middle (as many heads as fall
     * in one fair coin per card), then cards drop from either half with odds in proportion to what each half still holds.
     * With [turnOneHalf], one of the two halves is first turned end for end, which is how reversed cards come about (Waite, §8:
     * "turn some of the cards round, so as to invert their tops").
     */
    fun riffle(rnd: java.util.Random, turnOneHalf: Boolean = false) {
        val n = order.size; var k = 0; repeat(n) { if (rnd.nextBoolean()) k++ }
        if (turnOneHalf) { val r = if (rnd.nextBoolean()) 0 until k else k until n; for (i in r) rev[order[i]] = !rev[order[i]]; turned++ }
        val out = IntArray(n); var a = 0; var b = k
        for (i in 0 until n) { val left = k - a; val right = n - b; out[i] = if (rnd.nextInt(left + right) < left) order[a++] else order[b++] }
        order = out; riffles++
    }

    /** Turn [count] cards starting at position [from] end for end as one packet: their order stays, each card's top and bottom change places. */
    fun turnPacket(from: Int, count: Int) { for (i in from.coerceAtLeast(0) until (from + count).coerceAtMost(size)) rev[order[i]] = !rev[order[i]]; turned++ }

    /** Complete the cut: the top [at] cards go under the rest. */
    fun cut(at: Int) { val k = at.coerceIn(1, size - 1); order = IntArray(size) { order[(it + k) % size] }; cuts += k }

    /** Where a hand cuts when it is not told where: near the middle, straying about a sixth of the pack either way. */
    fun handCut(rnd: java.util.Random): Int = (size / 2.0 + Casting.gauss(rnd) * size / 6.0).roundToInt().coerceIn(1, size - 1)

    /** Every card set upright again, as a reader does who does not use reversed cards. */
    fun allUpright() { rev.fill(false) }
    fun reversedCount() = rev.count { it }

    /** The top [n] cards as they lie, leaving out [without] (a Significator taken out of the pack beforehand). */
    fun top(n: Int, without: Set<String> = emptySet()): List<Tarot.Drawn> =
        order.asSequence().filter { names[it] !in without }.take(n).map { Tarot.Drawn(names[it], rev[it]) }.toList()

    fun inOrder(): List<String> = order.map { names[it] }

    /** Card numbers from the top, 1-based, a minus sign for a card lying reversed. */
    fun save(): String = order.joinToString(",") { if (rev[it]) "-${it + 1}" else "${it + 1}" }

    private fun restore(s: String): Boolean {
        val v = s.split(",").map { it.trim().toIntOrNull() ?: return false }
        if (v.size != names.size || v.map { kotlin.math.abs(it) }.sorted() != (1..names.size).toList()) return false
        order = IntArray(names.size) { kotlin.math.abs(v[it]) - 1 }; rev.fill(false); v.forEach { if (it < 0) rev[-it - 1] = true }
        return true
    }

    /** What was done to the pack for this reading, in plain words. */
    fun receipt(pool: EntropyPool?, reversals: Boolean, byHand: Boolean): String = buildString {
        append(if (byHand) "Shuffled by your own hand" else "Shuffled and cut for you")
        append(": $riffles riffle${if (riffles == 1) "" else "s"}")
        if (turned > 0) append(", $turned packet${if (turned == 1) "" else "s"} turned round")
        if (cuts.isNotEmpty()) append(", cut at ${cuts.joinToString(", ")} of $size")
        append(". ")
        append(if (reversals) "Reversed cards in use." else "Reversed cards not used: every card kept upright.")
        pool?.let { append(" Stirred in: ${it.acts} of your touches" + (if (it.motions > 0) ", ${it.motions} movements of the phone" else "") + (if (it.systemBytes > 0) ", and the phone's own generator" else "") + ".") }
    }
}

object Casting {
    /** A bell-shaped number around 0 with spread 1 (twelve uniforms summed), drawn only through nextInt so every platform gives the same. */
    fun gauss(rnd: java.util.Random): Double { var s = 0.0; repeat(12) { s += rnd.nextInt(1 shl 24) / 16777216.0 }; return s - 6.0 }

    /**
     * Waite's own wording for the Celtic method (Pictorial Key, §7): "shuffle and cut the rest of the pack three times, keeping the faces of
     * the cards downwards". Each shuffle here is [riffles] riffles and the cut follows it. With [reversals] one half is turned round in
     * each shuffle (§8). Twelve riffles in all: a pack of 78 is thoroughly mixed after about ten (Bayer and Diaconis: 3/2 log2 n).
     * Without reversals every card is first set upright. The pack's own tally of what was done (for the receipt) is not reset here:
     * call [Pack.takeUp] when the pack is picked up for a new reading.
     */
    /** Riffles that mix a pack of [n] thoroughly: three halves of log2 n (Bayer and Diaconis). */
    fun enough(n: Int): Int = Math.ceil(1.5 * Math.log(n.toDouble().coerceAtLeast(2.0)) / Math.log(2.0)).toInt()
    fun waite(pack: Pack, rnd: java.util.Random, reversals: Boolean, times: Int = 3, riffles: Int = 4) {
        if (!reversals) pack.allUpright()
        repeat(times) { repeat(riffles) { i -> pack.riffle(rnd, reversals && i == 0) }; pack.cut(pack.handCut(rnd)) }
    }

    /** The Golden Dawn way (Book T: "Shuffle, invoke suitably, and let Querent cut"): no reversed cards; the reading goes by dignity. */
    fun goldenDawn(pack: Pack, rnd: java.util.Random, riffles: Int = 10) {
        pack.allUpright(); repeat(riffles) { pack.riffle(rnd) }; pack.cut(pack.handCut(rnd))
    }

    /** Three coins thrown once: heads count 3, tails 2. Faces are returned so the throw can be shown. */
    data class CoinLine(val value: Int, val heads: List<Boolean>)
    fun coinLine(rnd: java.util.Random): CoinLine { val h = List(3) { rnd.nextBoolean() }; return CoinLine(h.count { it } * 3 + h.count { !it } * 2, h) }

    /**
     * One line by the yarrow stalks, counted out as the rite is done (the traditional method as standardised by Zhu Xi; it is not taken
     * from a book in the owner's library). Forty-nine stalks. Three times over: divide the bundle in two; take one stalk from the right
     * heap; count each heap off by fours and take what is left over (a full four counts as four); lay those aside. First time 5 or 9
     * stalks go aside, afterwards 4 or 8. What remains, counted in fours, is the line: 6, 7, 8 or 9.
     * The odds that follow from the counting are 1, 5, 7 and 3 in 16, unlike the coins' 1, 3, 3 and 1 in 8.
     * [split] says where the querent divided a bundle of that many stalks; without it a hand's division is used (near the middle).
     */
    data class YarrowLine(val value: Int, val aside: List<Int>, val left: List<Int>)
    fun yarrowLine(rnd: java.util.Random, split: ((Int) -> Int)? = null): YarrowLine {
        var stalks = 49; val aside = ArrayList<Int>(); val lefts = ArrayList<Int>()
        repeat(3) {
            val left = (split?.invoke(stalks) ?: handSplit(stalks, rnd)).coerceIn(1, stalks - 2)
            val right = stalks - left - 1                         // one stalk from the right heap goes between the fingers
            val a = 1 + (if (left % 4 == 0) 4 else left % 4) + (if (right % 4 == 0) 4 else right % 4)
            aside += a; lefts += left; stalks -= a
        }
        return YarrowLine(stalks / 4, aside, lefts)
    }
    fun handSplit(stalks: Int, rnd: java.util.Random): Int = (stalks / 2.0 + gauss(rnd) * stalks / 8.0).roundToInt()

    /** Sixteen lines of points struck quickly without counting, as a geomancer marks sand or paper: how many points a hurried hand leaves in each line. */
    fun strikeLines(rnd: java.util.Random): List<Int> = List(16) { 9 + rnd.nextInt(12) }
}
