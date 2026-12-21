package net.magnum.suite

import net.magnum.core.StatementSigil
import org.junit.Assert.*
import org.junit.Test

/** The statement sigil bench's reduction rules, binding rule and safeguards (pure JVM; no Android classes). */
class SigilBenchTest {
    private val b = SigilBench.DEFAULT_BINDING

    @Test fun defaultBindingIsTheOwnersExactWords() = assertEquals("SO MOTE IT BE AND NO HARM DONE", b)

    @Test fun bindingRuleRefusesEmptyBindingOrStatement() {
        assertNull(SigilBench.withBinding("I am calm", ""))
        assertNull(SigilBench.withBinding("I am calm", "   "))
        assertNull(SigilBench.withBinding("  ", b))
        assertEquals("I am calm SO MOTE IT BE AND NO HARM DONE", SigilBench.withBinding("  I am calm ", " $b "))
    }

    @Test fun ruleOneIsTheAppsOwnReducer() {
        val t = SigilBench.withBinding("It is my will to learn Hebrew", b)!!
        assertEquals(StatementSigil.reduce(t), SigilBench.reduce(t, SigilBench.Rule.VOWELS_AND_REPEATS))
        // Y is not a vowel in this method (A E I O U only)
        assertEquals("MYWLL", SigilBench.reduce("my will", SigilBench.Rule.VOWELS_ONLY))
        assertEquals("MYWL", SigilBench.reduce("my will", SigilBench.Rule.VOWELS_AND_REPEATS))
    }

    @Test fun eachRuleWorkedByHand() {
        val s = "Bébé abba"   // accents dropped: BEBE ABBA
        assertEquals("BEBEABBA", SigilBench.clean(s))
        assertEquals("B", SigilBench.reduce(s, SigilBench.Rule.VOWELS_AND_REPEATS))
        assertEquals("BEA", SigilBench.reduce(s, SigilBench.Rule.REPEATS_ONLY))
        assertEquals("BBBB", SigilBench.reduce(s, SigilBench.Rule.VOWELS_ONLY))
        // first versus last occurrence: S T R S -> first keeps S T R, last keeps T R S
        assertEquals("STR", SigilBench.reduce("stars", SigilBench.Rule.VOWELS_AND_REPEATS))
        assertEquals("TRS", SigilBench.reduce("stars", SigilBench.Rule.VOWELS_REPEATS_LAST))
        assertEquals("STAR", SigilBench.reduce("stars", SigilBench.Rule.REPEATS_ONLY))
    }

    @Test fun stepsEndWithTheResultAndStartWithTheFullText() {
        SigilBench.Rule.values().forEach { r ->
            val st = SigilBench.steps("I have peace SO MOTE IT BE", r)
            assertEquals("I have peace SO MOTE IT BE", st.first().text)
            assertEquals(SigilBench.reduce("I have peace SO MOTE IT BE", r), st.last().text)
        }
    }

    @Test fun selfBindingIsNotedNotBlocked() {
        assertEquals(listOf("vow", "forever"), SigilBench.selfBindingWords("I vow to practise daily forever"))
        assertTrue(SigilBench.selfBindingWords("I bind myself to my practice").contains("bind myself"))
        assertTrue(SigilBench.selfBindingWords("I am calm and steady").isEmpty())
        assertNotNull(SigilBench.withBinding("I vow to practise daily forever", b))
        assertTrue(SigilBench.failsafes(java.time.LocalDate.of(2027, 3, 21)).contains("until I review it on 2027-03-21"))
    }

    @Test fun statementsAimedAtAnotherPersonAreFlagged() {
        listOf("Make him love me", "She will suffer for this", "Curse my boss", "I bind them to silence", "Make Sarah obey me", "John will love me", "May my ex regret leaving and come back to me")
            .forEach { assertTrue(it, SigilBench.targetsAnother(it)) }
        listOf("I am protected from harm", "My shop thrives and customers are glad", "It is my will to learn Hebrew", "I bind myself to my daily practice",
            "I make money from my art", "I keep my home safe for my family", "I have deep, restful sleep")
            .forEach { assertFalse(it, SigilBench.targetsAnother(it)) }
    }
}
