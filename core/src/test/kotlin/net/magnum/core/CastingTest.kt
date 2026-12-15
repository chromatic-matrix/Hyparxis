package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

/** The casting engine (Casting.kt). Pools here are built without the system generator, so every run of the tests is the same run. */
class CastingTest {
    private fun pool(vararg seed: Long) = EntropyPool(system = false).apply { stir(*seed) }
    private val deck = (1..78).map { "card $it" }

    @Test fun poolFollowsOnlyWhatIsStirredIn() {
        val a = pool(1, 2, 3); val b = pool(1, 2, 3); val c = pool(1, 2, 4)
        val sa = List(40) { a.nextInt(1000) }; val sb = List(40) { b.nextInt(1000) }; val sc = List(40) { c.nextInt(1000) }
        assertEquals(sa, sb); assertNotEquals(sa, sc)
        a.setSeed(5); b.setSeed(99)                                   // seeding is ignored
        assertEquals(List(10) { a.nextInt() }, List(10) { b.nextInt() })
        val d = pool(7); val first = d.nextInt(); val e = pool(7); e.stir(System.nanoTime()); assertNotEquals(first, e.nextInt())   // a fresh touch changes the very next draw
        assertEquals(2, e.acts); assertEquals(0, e.systemBytes); assertEquals(32, EntropyPool().systemBytes)
    }

    @Test fun poolIsEvenHanded() {
        val p = pool(11); var heads = 0; val n = 200_000
        repeat(n) { if (p.nextBoolean()) heads++ }
        assertEquals(0.5, heads.toDouble() / n, 0.005)
        val cells = IntArray(78); repeat(78 * 1000) { cells[p.nextInt(78)]++ }
        val chi = cells.sumOf { (it - 1000.0) * (it - 1000.0) / 1000.0 }
        assertTrue("chi-square $chi", chi < 130.0)                    // 77 degrees of freedom: 124.8 is the 1-in-1000 point
    }

    @Test fun packKeepsEveryCardOnce() {
        val p = pool(3); val pack = Pack(deck)
        repeat(300) { when (p.nextInt(4)) { 0 -> pack.riffle(p, p.nextBoolean()); 1 -> pack.cut(p.nextInt(100)); 2 -> pack.turnPacket(p.nextInt(78), p.nextInt(40)); else -> pack.cut(pack.handCut(p)) } }
        assertEquals(deck.toSet(), pack.inOrder().toSet()); assertEquals(78, pack.inOrder().size)
        assertEquals(78, pack.top(78).size); assertEquals(77, pack.top(78, setOf("card 5")).size)
    }

    @Test fun onlyTurningAPacketReversesCards() {
        val p = pool(4); val pack = Pack(deck)
        repeat(60) { pack.riffle(p); pack.cut(pack.handCut(p)) }
        assertEquals(0, pack.reversedCount())                          // riffles and cuts never turn a card
        pack.turnPacket(0, 20); assertEquals(20, pack.reversedCount()); assertTrue(pack.top(20).all { it.reversed }); assertFalse(pack.top(21).last().reversed)
        pack.turnPacket(0, 20); assertEquals(0, pack.reversedCount())
        pack.riffle(p, turnOneHalf = true); assertTrue(pack.reversedCount() in 25..53)   // about half the pack
        pack.allUpright(); assertEquals(0, pack.reversedCount())
    }

    @Test fun cutPutsTheTopUnderTheRest() {
        val pack = Pack(deck); pack.cut(30)
        assertEquals("card 31", pack.top(1).first().card); assertEquals("card 30", pack.inOrder().last()); assertEquals(listOf(30), pack.cuts)
    }

    @Test fun packIsKeptAsItWasLeft() {
        val p = pool(5); val pack = Pack(deck); Casting.waite(pack, p, reversals = true)
        val again = Pack(deck, pack.save())
        assertFalse(again.fresh); assertEquals(pack.inOrder(), again.inOrder()); assertEquals(pack.top(78), again.top(78))
        assertTrue(Pack(deck).fresh)
        for (bad in listOf("", "1,2,3", "nonsense", (1..78).joinToString(",") { "1" }, (1..79).joinToString(","))) {
            val n = Pack(deck, bad); assertTrue(bad, n.fresh); assertEquals(deck, n.inOrder()); assertEquals(0, n.reversedCount())
        }
    }

    /** After Waite's three shuffles and cuts, any card is as likely as any other to be on top, whatever order the pack started in. */
    @Test fun topCardIsEvenlySpreadAfterWaitesShuffle() {
        val p = pool(6); val counts = IntArray(78); val per = 300
        repeat(78 * per) { val pack = Pack(deck); Casting.waite(pack, p, reversals = false); counts[deck.indexOf(pack.top(1).first().card)]++ }
        val chi = counts.sumOf { (it - per.toDouble()) * (it - per) / per }
        assertTrue("chi-square $chi, counts ${counts.toList()}", chi < 130.0)
    }

    /**
     * Owner's report, 1 Dec 2026: "every single time it pulls a card in reverse". The pack is kept between days as the app keeps it.
     * With reversed cards in use about half the daily cards lie reversed and neither way ever runs on and on; with them not in use, none.
     */
    @Test fun dailyCardIsNotAlwaysReversed() {
        val p = pool(8); var saved: String? = null; var rev = 0; var run = 0; var longest = 0; var last: Boolean? = null; val days = 1200
        repeat(days) {
            val pack = Pack(deck, saved); Casting.waite(pack, p, reversals = true); val c = pack.top(1).first(); saved = pack.save()
            if (c.reversed) rev++
            run = if (c.reversed == last) run + 1 else 1; last = c.reversed; longest = maxOf(longest, run)
        }
        assertEquals(0.5, rev.toDouble() / days, 0.06); assertTrue("longest run $longest", longest < 20)
        var upright = Pack(deck, saved)
        repeat(300) { Casting.waite(upright, p, reversals = false); assertFalse(upright.top(1).first().reversed); assertEquals(0, upright.reversedCount()); upright = Pack(deck, upright.save()) }
        repeat(100) { val g = Pack(deck, saved); Casting.goldenDawn(g, p); assertTrue(g.top(78).none { it.reversed }) }
        assertTrue(Tarot.deal(deck, 78, p, reversals = false).none { it.reversed }); assertEquals(78, Tarot.deal(deck, 78, p).map { it.card }.toSet().size)
    }

    @Test fun receiptSaysWhatWasDone() {
        val p = pool(9); val pack = Pack(deck); Casting.waite(pack, p, reversals = true)
        assertEquals(12, pack.riffles); assertEquals(3, pack.turned); assertEquals(3, pack.cuts.size)
        val r = pack.receipt(p, reversals = true, byHand = false)
        assertTrue(r, r.startsWith("Shuffled and cut for you: 12 riffles, 3 packets turned round, cut at ")); assertTrue(r, "Reversed cards in use." in r); assertTrue(r, "1 of your touches" in r)
        Casting.waite(pack, p, reversals = false)
        assertTrue("every card kept upright" in pack.receipt(null, reversals = false, byHand = true))
    }

    @Test fun coinsAndStalksGiveTheirOwnOdds() {
        val p = pool(10); val n = 64_000
        val coin = IntArray(10); repeat(n) { val c = Casting.coinLine(p); assertEquals(c.value, c.heads.count { it } * 3 + c.heads.count { !it } * 2); coin[c.value]++ }
        listOf(6 to 1 / 8.0, 7 to 3 / 8.0, 8 to 3 / 8.0, 9 to 1 / 8.0).forEach { (v, odds) -> assertEquals("coins $v", odds, coin[v].toDouble() / n, 0.01) }
        val stalk = IntArray(10); repeat(n) { val y = Casting.yarrowLine(p); assertTrue(y.aside[0] == 5 || y.aside[0] == 9); assertTrue(y.aside.drop(1).all { it == 4 || it == 8 }); stalk[y.value]++ }
        listOf(6 to 1 / 16.0, 7 to 5 / 16.0, 8 to 7 / 16.0, 9 to 3 / 16.0).forEach { (v, odds) -> assertEquals("stalks $v", odds, stalk[v].toDouble() / n, 0.01) }
    }

    /** Counted by hand: 49 divided 24|25 gives 9 aside; 40 divided 20|20 gives 8; 32 divided 18|14 gives 4; 28 stalks remain, seven fours. */
    @Test fun stalksAreCountedAsTheRiteCountsThem() {
        val splits = ArrayDeque(listOf(24, 20, 18))
        val y = Casting.yarrowLine(pool(1)) { splits.removeFirst() }
        assertEquals(listOf(9, 8, 4), y.aside); assertEquals(7, y.value); assertEquals(listOf(24, 20, 18), y.left)
        val edge = Casting.yarrowLine(pool(1)) { 1000 }                 // an impossible division is brought back inside the bundle
        assertTrue(edge.value in 6..9)
        assertEquals(6, IChing.castYarrow(pool(2)).size); assertTrue(IChing.cast(pool(2)).all { it in 6..9 })
    }

    @Test fun stavesThatLookTheSameEitherWayAreNeverReversed() {
        val p = pool(12); var same = 0; var others = 0; var othersRev = 0
        repeat(2000) { Runes.draw(24, true, p).forEach { d -> if (d.rune.name in Runes.SAME_EITHER_WAY) { same++; assertFalse(d.rune.name, d.reversed) } else { others++; if (d.reversed) othersRev++ } } }
        assertEquals(9 * 2000, same); assertEquals(0.5, othersRev.toDouble() / others, 0.02)
        assertEquals(24, Runes.draw(24, true, p).map { it.rune.n }.toSet().size)
    }

    @Test fun struckLinesAreSixteenHandfulsOfPoints() {
        val l = Casting.strikeLines(pool(13)); assertEquals(16, l.size); assertTrue(l.all { it in 9..20 })
        val odd = (1..4000).sumOf { Casting.strikeLines(pool(it.toLong())).count { v -> v % 2 == 1 } }
        assertEquals(0.5, odd / 64000.0, 0.02)
        assertEquals(0, Geomancy.points(Geomancy.cast(l).judge) % 2)
    }
}
