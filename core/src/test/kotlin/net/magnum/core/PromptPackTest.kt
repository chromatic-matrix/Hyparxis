package net.magnum.core

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class PromptPackTest {
    private val cards = listOf(PromptPack.CardIn("Present", "The Moon", true, "Ruler of Flux and Reflux", "Hebrew letter Qoph (path 29)"),
        PromptPack.CardIn("Crossing", "Two of Cups", false, "Lord of Love", "Venus in Cancer"))

    @Test fun inputFollowsThePromptsInputFormat() {
        val s = PromptPack.tarotInput("Will the work go well?", "Strict Hermetic", cards, "Golden Serpent")
        for (k in listOf("Question:", "Reading mode:", "Spread:", "Optional:")) assertTrue(k, s.contains(k))
        assertTrue(s.contains("[1. Present = The Moon, reversed]"))
        assertTrue(s.contains("[2. Crossing = Two of Cups]  (Lord of Love; Venus in Cancer)"))
        assertTrue(s.contains("do not assume any"))   // natal off: the prompt's own no-fabrication rule
    }

    @Test fun natalOnlyWhenAsked() {
        val eng = AstroEngine(); val now = ZonedDateTime.of(2026, 11, 29, 12, 0, 0, 0, ZoneId.of("America/New_York"))
        val on = PromptPack.tarotInput("", "Study", cards, "d", natal = PromptPack.natalLines(eng, now))
        assertTrue(on.contains("natal Ascendant:")); assertFalse(on.contains("do not assume any"))
        val sky = PromptPack.skyLines(eng, now)
        assertTrue(sky.any { it.startsWith("planetary day of Sun") })   // 29 Nov 2026 is a Sunday, noon is after sunrise
        assertTrue(sky.any { it.startsWith("Moon: ") })
    }

    @Test fun composeKeepsTemplateFirst() {
        val c = PromptPack.compose("TEMPLATE TEXT", "INPUT", "HEAD")
        assertTrue(c.startsWith("TEMPLATE TEXT") && c.indexOf("HEAD") < c.indexOf("INPUT"))
    }
    @Test fun dreamInputUsesThePromptsFields() {
        val d = PromptPack.dreamInput("I walk a stair of glass.\n\nAssociations: school", "lucid; woke feeling: calm", "Glass stair", "Moon 3°00′ Leo, Waxing Gibbous", "Sleep: woke at 4\nRecent events: ")
        assertTrue(d.startsWith("Dream:\nGlass stair")); assertTrue(d.contains("- emotion on waking: calm")); assertTrue(d.contains("- dream type as I logged it: lucid"))
        assertTrue(d.contains("- Sleep: woke at 4")); assertFalse(d.contains("Recent events:"))
    }
}
