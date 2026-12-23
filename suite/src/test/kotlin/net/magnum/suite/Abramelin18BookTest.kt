package net.magnum.suite

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class) @Config(sdk = [34])
class Abramelin18BookTest {
    private val ctx = RuntimeEnvironment.getApplication()
    private val b by lazy { Abramelin18Book.parse(ctx.assets.open("abramelin18.json").bufferedReader().readText()) }
    @Test fun theBook() { assertEquals(255, b.squares.size); assertEquals(1, b.squares.count { it.rows.isEmpty() }); assertTrue(b.squares.filter { it.ch in setOf(13, 20, 22, 23) }.all { it.flag }); assertTrue(b.rites.isNotEmpty() && b.rites.all { it.steps.isNotEmpty() })
        val moreh = b.squares.first { it.id == "1/1" }; assertEquals(listOf("MOREH", "ORIRE", "RINIR", "ERIRO", "HEROM"), moreh.rows); assertEquals(setOf(0 to 0, 4 to 4), Abramelin18Book.differ(moreh.rows, moreh.m)) }
    @Test fun sameLetters() { assertTrue(Abramelin18Book.differ(listOf("IUG"), listOf("JVQ")).isEmpty()); assertEquals(1, Abramelin18Book.differ(listOf("AB"), listOf(".C")).size) }
    @Test fun daysAreKept() { val d = LocalDate.of(2027, 5, 1); assertEquals(setOf("pray1"), Abramelin18Book.toggle(ctx, d, "pray1")); assertEquals(setOf("pray1"), Abramelin18Book.done(ctx, d)); assertTrue(Abramelin18Book.toggle(ctx, d, "pray1").isEmpty())
        val c = Abramelin18Book.choice(ctx, LocalDate.of(2026, 12, 23)); assertEquals(2027, c.year); assertEquals(10, Regex("BEGIN:VEVENT").findAll(Abramelin18Book.ics(c)).count()) }
}
