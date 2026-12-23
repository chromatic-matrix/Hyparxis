package net.magnum.suite

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) @Config(sdk = [34])
class ReadySigilsTest {
    private val all by lazy { ReadySigils.load(RuntimeEnvironment.getApplication()) }
    @Test fun everyStatementIsHisOwn() { val s = all.flatMap { it.items }; assertEquals(152, s.size); assertEquals(152, s.map { it.file }.toSet().size); assertEquals(152, s.map { it.text }.toSet().size); s.forEach { assertFalse(it.text, SigilBench.targetsAnother(it.text)) } }
    @Test fun exactLetters() { assertEquals(SigilBench.reduce("I am safe wherever I go SO MOTE IT BE AND NO HARM DONE", SigilBench.Rule.VOWELS_AND_REPEATS), ReadySigils.letters("I am safe wherever I go")); all.flatMap { it.items }.forEach { s -> val l = ReadySigils.letters(s.text); assertTrue(l.length >= 5); assertEquals(l.length, l.toSet().size); assertTrue(l.none { it in "AEIOU" }) } }
    @Test fun figures() { val s = all[0].items[0]; assertTrue(ReadySigils.prims(s.text, "Jupiter", true).any { it is SigilFigure.Prim.Fill }); val cut = ReadySigils.prims(s.text, "Jupiter", false); assertTrue(cut.isNotEmpty() && cut.none { it is SigilFigure.Prim.Fill }) }
}
