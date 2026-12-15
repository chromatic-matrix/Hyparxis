package net.magnum.core

import org.junit.Assert.assertEquals
import org.junit.Test

class TarotSkinnerTest {
    @Test fun trumpsOnPaths() {
        assertEquals(listOf("Hebrew letter Aleph (path 11)"), skinnerEntities("The Fool", "Major Arcana", 0))
        assertEquals(listOf("Hebrew letter Teth (path 19)"), skinnerEntities("Strength", "Major Arcana", 8))
        assertEquals(listOf("Hebrew letter Lamed (path 22)"), skinnerEntities("Justice", "Major Arcana", 11))
        assertEquals(listOf("Hebrew letter Tau (path 32)"), skinnerEntities("The World", "Major Arcana", 21))
    }
    @Test fun courtsAsBookT() {
        assertEquals(listOf("King of Wands (Fire (path 31))"), skinnerEntities("Knight of Wands", "Wands", null))
        assertEquals(listOf("Prince of Coins (Air (path 11))"), skinnerEntities("King of Pentacles", "Pentacles", null))
        assertEquals(listOf("Princess of Cups (Earth (path 32b))"), skinnerEntities("Page of Cups", "Cups", null))
    }
    @Test fun smallCards() {
        assertEquals(listOf("Ace of Swords"), skinnerEntities("Ace of Swords", "Swords", null))
        assertEquals(listOf("5 of Coins"), skinnerEntities("Five of Pentacles", "Pentacles", null))
    }
    @Test fun gdJournalNames() {
        assertEquals("Tarot King of Wands", gdJournalEntity("Knight of Wands", "Wands"))
        assertEquals("Tarot 3 of Pentacles", gdJournalEntity("Three of Pentacles", "Pentacles"))
        assertEquals("Tarot The Fool", gdJournalEntity("The Fool", "Major Arcana"))
    }
    @Test fun caseAndJournalTrumpNames() {
        assertEquals("Tarot Strength", gdJournalEntity("Strength (Fortitude)", "Major Arcana"))
        assertEquals("Tarot Judgment", gdJournalEntity("The Last Judgment", "Major Arcana"))
        assertEquals("Tarot Judgement", caseEntity("The Last Judgment"))
    }
    @Test fun mcCarthyNames() {
        assertEquals("Tarot Fool", mcCarthyEntity("The Fool")); assertEquals("Tarot Judgement", mcCarthyEntity("The Last Judgment"))
        assertEquals("Tarot Ace of Coins", mcCarthyEntity("Ace of Pentacles")); assertEquals("Tarot Wheel of Fortune", mcCarthyEntity("Wheel of Fortune"))
    }
}
