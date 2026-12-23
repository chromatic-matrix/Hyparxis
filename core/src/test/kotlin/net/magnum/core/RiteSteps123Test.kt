package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.io.File

/** 1.23: a rite cut into steps for the player, prayers and angels by need. */
class RiteSteps123Test {
    private val sheet = """## The aim
- steady work for my household
- This draws toward you: the growing Moon is sought. [The Picatrix, p. 59]

## When
- Best hour: Thu 24 Dec 2026 14:07 to 14:53, hour of Jupiter. [worked out for your place]

## The words
- Orphic hymn 15, To Zeus. The full text is under Recitation. [Dunn, The Orphic Hymns, pp. 61]
- Your own words: a statement of the aim. [joined by the app]

## Method: Cord and knots
- Tie the knots while speaking the aim. [joined by the app]
- Cord reuse: Never use a cord more than once. [Cord Magic, p. 10]
- A whole working of this kind in your books: Nine knot money cord, for steady income. [Cord Magic, p. 60]
-    1. Cut the cord to length.
-    2. Tie nine knots, one line of the chant at each.
-    3. Keep the cord where you work.
- The record names these hazards: none of flame. (caution)

## Method: Spoken prayer
- Speak it aloud. [joined by the app]

## The order of the rite
- Make ready: the place clean. [joined by the app]
- Open: light the lamp and the incense of Jupiter in its hour. [joined by the app]
- State the aim aloud, once, plainly. [joined by the app]
- Call the power by the names and the hymn above. [joined by the app]
- The act: cord and knots. [joined by the app]
- The act: spoken prayer. [joined by the app]
- Close: put out the lamp. [joined by the app]
- Your books on building a rite: order of a rite: Compose in order. [Ritual Magic, p. 30]
"""
    @Test fun fromASheet() { val s = RiteSteps.of(sheet); assertTrue(RiteSteps.isSheet(sheet))
        assertEquals(10, s.size); assertEquals("Make ready: the place clean.", s[0]); assertTrue(s[1].contains("14:07")); assertTrue(s[2].contains("“steady work for my household”")); assertTrue(s[3].contains("Orphic hymn 15")); assertFalse(s[3].contains("Your own words"))
        assertTrue(s[4].startsWith("The act: cord and knots.")); assertTrue(s[4].contains("Nine knot money cord")); assertTrue(s[4].contains("hazards")); assertTrue(s[5].startsWith("Cord and knots, 1 of 3")); assertTrue(s[6].contains("Tie nine knots")); assertTrue(s[7].contains("3 of 3"))
        assertTrue(s[8].startsWith("The act: spoken prayer.")); assertTrue(s[8].contains("Speak it aloud.")); assertEquals("Close: put out the lamp.", s[9]); assertTrue(s.none { it.contains("[joined by the app]") }); assertTrue(s[4].contains("[Cord Magic, p. 60]")); assertTrue(s.none { it.contains("Compose in order") })   // every step a line of the sheet with its book; the rules of building stay on the sheet
        assertEquals(9, StepCues123.nine(s[6])) }
    @Test fun fromWrittenProse() { val t = "## 1. The working\n\nA rite of Jupiter for steady work, with cord and candle.\n\n## 2. Have ready\n\n- a blue cord\n- a candle\n\n## 5. The rite\n\n1. Light the candle and say: \"I open this hour.\"\n2. Tie the first knot.\n   Say the first line.\n3. Close.\n\n**Closing**\n\nPut out the lamp and thank the power named.\n\n## 9. Sources\n\n[1] Cord Magic p. 60"
        val s = RiteSteps.of(t); assertFalse(RiteSteps.isSheet(t)); assertEquals(6, s.size); assertTrue(s[0].startsWith("1. The working\n\nA rite of Jupiter")); assertTrue(s[1].contains("a blue cord") && s[1].contains("a candle"))
        assertTrue(s[2].startsWith("5. The rite\n\n1. Light the candle")); assertTrue(s[3].contains("Say the first line.")); assertTrue(s[5].startsWith("Closing")); assertTrue(s.none { it.contains("Cord Magic p. 60") || it.contains("**") || it.contains("#") })
        assertEquals(listOf("One line only, and long enough to stand alone."), RiteSteps.of("One line only, and long enough to stand alone.")); assertTrue(RiteSteps.of("").isEmpty()) }
    @Test fun prayersAndAngelsByNeed() { val d = RiteRules.parse(File("build-assets/rite_rules.json").readText())
        val pr = d.worksFor("PRAYER", listOf("healing", "protection", "enemies")); assertTrue(pr.isNotEmpty()); assertTrue(pr.size <= 3); assertTrue(pr.none { it.flagged }); assertEquals(pr.size, pr.map { it.name }.distinct().size)
        assertTrue(d.worksFor("PRAYER", listOf("zzzz")).isEmpty())
        val an = d.purpose.filter { it.kind == "Angel" }; assertTrue("angels ${an.size}", an.size >= 30); assertTrue(an.all { it.name.isNotBlank() && it.use.isNotBlank() && it.page.isNotBlank() })
        assertTrue(d.things(listOf("abundance", "wealth")).any { it.kind == "Angel" }) }
    /** Steganographia III: the book's own examples are Saturn, hour 5 -> Sadael; hour 8 -> Poniel/Pomiel; hour 11 -> Morisiel. */
    @Test fun trithemiusQuarters() { val utc = java.time.ZoneId.of("UTC"); val eng = AstroEngine(Place("Greenwich", 51.4769, 0.0, utc)); val sat = java.time.LocalDate.of(2026, 12, 26); val hs = eng.planetaryHours(sat); assertEquals("Saturn", hs.first().ruler)
        fun at(i: Int) = BookElections.quarter(eng, hs[i].start.plusMinutes(5))!!
        assertEquals("Oriffiel (Orifiel)", at(0).holder); assertEquals("Sadael", at(4).holder); assertEquals(5, at(4).hour); assertEquals("Poniel (Pomiel)", at(7).holder); assertEquals("Morisiel", at(10).holder); assertNull(at(10).next)
        val n = at(12); assertTrue(n.night); assertEquals(1, n.hour); assertEquals("Oriffiel (Orifiel)", n.holder); assertEquals(hs[12].start, n.from); assertEquals(hs[14].end, n.until); assertEquals("Morisiel", at(23).holder)
        val before = BookElections.quarter(eng, hs[0].start.minusMinutes(30))!!; assertEquals("Venus", before.dayPlanet); assertTrue(before.night); assertEquals(4, before.quarter)   // before sunrise it is still Friday's night
        assertEquals(7, BookElections.QUARTERS.size); assertTrue(BookElections.QUARTERS.values.all { it.size == 4 }) }    @Test fun angelicWords() { val d = AngelicWords.parse(File("build-assets/angelic_words.json").readText()); assertTrue(d.words.size > 3500); assertEquals(3, d.books.size); assertEquals(listOf("E", "L", "V"), d.findAngelic("zong").filter { AngelicWords.key(it.word) == "zong" }.map { it.book }.distinct())   // Leitch first, then Laycock, then Vinci; assertEquals(42, d.letters.size)
        val abai = d.findAngelic("abai").first { it.book == "L" }; assertEquals("abai", abai.word); assertEquals("stooping.", abai.meaning); assertEquals("a-bai", abai.said); assertEquals("L", abai.book); assertEquals("Dee", AngelicWords.sourceName(abai.source, "L"))
        assertEquals(AngelicWords.key("Vau"), AngelicWords.key("uau")); assertEquals("iadcgu", AngelicWords.key("Yad-K J*v")); assertTrue(d.findAngelic("").isEmpty())
        val v = d.words.first { it.word == "adohi*" && it.variantOf.isNotBlank() }; assertEquals("loadohi", v.variantOf); assertEquals("", v.meaning); assertEquals(d.words.first { it.book == "L" && it.word == "loadohi" }.meaning, d.meaningOf(v)); assertEquals("Golden Dawn", AngelicWords.sourceName(v.source, "L"))
        assertTrue(d.words.any { it.book == "E" && it.said.isNotBlank() }); assertTrue(d.findAngelic("a", deeOnly = true).all { it.book == "L" && it.source.isBlank() }); assertTrue(d.findAngelic("babalond").map { it.book }.toSet().containsAll(listOf("L", "V")))   // both books, side by side
        val (ph, ws) = d.findEnglish("harlot"); assertTrue(ph.any { it.angelic == "BABALOND" && it.book == "V" }); assertTrue(ws.isNotEmpty()); assertTrue(d.findEnglish("harlot", "V").first.all { it.book == "V" }); assertTrue(d.findEnglish("x").first.isEmpty())
        assertTrue(d.words.none { it.said.isNotBlank() && it.book == "V" })   // a pronunciation only where a book prints one
        assertEquals("Crowley's Calls, Crowley's Goetia", AngelicWords.sourceName("AC:C, G", "L")); assertEquals("", AngelicWords.sourceName("GD", "V")) }
}

/** The player reads a count from a step's own words; kept here so the core test does not need the screen module. */
object StepCues123 { fun nine(step: String) = if (Regex("""\bnine\b""").containsMatchIn(step.lowercase())) 9 else 0 }
