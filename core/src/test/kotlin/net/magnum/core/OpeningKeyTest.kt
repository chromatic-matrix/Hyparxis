package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class OpeningKeyTest {
    @Test fun countValuesFollowBookT() {
        assertEquals(4, OpeningKey.count("Knight of Wands")); assertEquals(4, OpeningKey.count("King of Cups")); assertEquals(4, OpeningKey.count("Queen of Swords"))
        assertEquals(7, OpeningKey.count("Page of Pentacles")); assertEquals(11, OpeningKey.count("Ace of Cups"))
        assertEquals(2, OpeningKey.count("Two of Swords")); assertEquals(10, OpeningKey.count("Ten of Wands"))
        assertEquals(3, OpeningKey.count("The Fool")); assertEquals(3, OpeningKey.count("The Hanged Man")); assertEquals(3, OpeningKey.count("The Last Judgment"))
        assertEquals(9, OpeningKey.count("The World")); assertEquals(9, OpeningKey.count("The Tower"))
        assertEquals(12, OpeningKey.count("The Emperor")); assertEquals(12, OpeningKey.count("Strength (Fortitude)")); assertEquals(12, OpeningKey.count("Death"))
    }
    @Test fun twentyTwoTrumpsSplit3_7_12() {
        val trumps = listOf("The Fool","The Magician","The High Priestess","The Empress","The Emperor","The Hierophant","The Lovers","The Chariot","Strength (Fortitude)","The Hermit",
            "Wheel of Fortune","Justice","The Hanged Man","Death","Temperance","The Devil","The Tower","The Star","The Moon","The Sun","The Last Judgment","The World")
        assertEquals(mapOf(3 to 3, 9 to 7, 12 to 12), trumps.groupingBy { OpeningKey.count(it) }.eachCount())
    }
    @Test fun countingIncludesStartAndStopsOnRepeat() {
        // sig (Knight=4) -> index 3 (Two=2) -> index 4 (Two) -> 5 (Three=3) -> 7 (Ace=11 -> 7+10=17 mod 9 = 8) ...
        val row = listOf("Knight of Wands", "Five of Cups", "Five of Cups", "Two of Wands", "Two of Cups", "Three of Swords", "Five of Cups", "Ace of Cups", "Two of Swords")
        val s = OpeningKey.story(row, 0)
        assertEquals(listOf(0, 3, 4, 5, 7, 8, 0).dropLast(1), s.take(6))
        assertEquals(s.size, s.toSet().size)
    }
    @Test fun pairingRowAndRing() {
        val row = List(7) { "Two of Cups" }
        assertEquals(listOf(2 to 4, 1 to 5, 0 to 6), OpeningKey.pairs(row, 3))
        assertEquals(18, OpeningKey.pairs(List(37) { "x" }, 0, ring = true).size)
    }
    @Test fun dignities() {
        assertEquals("same suit on both sides: greatly strengthened", OpeningKey.dignity("Two of Cups", "Five of Cups", "Ace of Cups"))
        assertEquals("opposed on both sides: greatly weakened", OpeningKey.dignity("Two of Wands", "Five of Cups", "Ace of Wands"))
        assertEquals("between contraries: little affected", OpeningKey.dignity("Two of Swords", "Five of Cups", "Ace of Pentacles"))
    }
    @Test fun operationsKeepEveryCard() {
        val deck = (1..78).map { "c$it" }
        val st = OpeningKey.firstOperation(deck, java.util.Random(7))
        assertEquals(4, st.size); assertEquals(deck.toSet(), st.flatten().toSet()); assertTrue(st.all { it.isNotEmpty() })
        assertEquals(78, OpeningKey.deal(deck, 12).sumOf { it.size }); assertEquals(78, OpeningKey.deal(deck, 10).sumOf { it.size })
        val r = OpeningKey.ring(deck, "c70"); assertEquals(37, r.size); assertEquals("c70", r[0]); assertEquals("c1", r[9])
    }
}
