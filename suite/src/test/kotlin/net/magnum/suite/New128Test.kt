package net.magnum.suite

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.core.*
import net.magnum.ui.*
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** 1.28: the Key of Solomon's hours (corrected), the seven letters of the days and casting a number, each tested against the book's own printed examples. */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New128Test {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(600) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "a_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    private fun see(text: String, ms: Long = 60000) = rule.waitUntil(ms) { rule.onAllNodesWithText(text, substring = true).fetchSemanticsNodes().isNotEmpty() }

    @Test fun dayTables() { val d = DayTables.load(rule.activity); assertEquals(24, d.hourNames.size); assertEquals("Yayn", d.hourNames[0])
        assertEquals("Mercury", d.planet("Sunday", 1)); assertEquals("Sun", d.planet("Sunday", 6)); assertEquals("Sun", d.planet("Sunday", 13)); assertEquals("Jupiter", d.planet("Monday", 1)); assertEquals("Mars", d.planet("Saturday", 1))   /* rows of the printed table */
        val sun = d.hours("Sunday"); assertEquals("Raphael", sun[0].angel); assertEquals("Zamael", sun[4].angel); assertEquals("Raphael", sun[4].printed); assertEquals("Zamael", sun[11].angel); assertEquals("", sun[5].printed)   /* rows 5 and 12 corrected, the print kept beside them */
        assertEquals(2, sun.count { it.printed.isNotBlank() }); assertEquals(1, d.hourAt(0)); assertEquals(24, d.hourAt(23))
        val tue = d.letters.first { it.day == "Tuesday" }; assertEquals("ش", tue.letter); assertEquals("al-Shahīd", tue.name); assertEquals(0, tue.differs); assertEquals(listOf("ظ", "ز", "ج", "ث", "خ", "ف", "ش"), tue.square[0]); assertEquals(listOf("ج", "ث", "خ", "ف", "ش", "ظ", "ز"), tue.square[1])   /* the book's printed example */
        d.letters.forEach { l -> assertEquals(l.letter, l.square[0][6]); l.square.forEach { r -> assertEquals(7, r.toSet().size) }; (0..6).forEach { c -> assertEquals(7, l.square.map { it[c] }.toSet().size) } }
        assertEquals(listOf(8, 3, 0, 14, 29, 0, 0), d.letters.map { it.differs })
        val c = d.cast(34); assertEquals("Capricorn", c.sign); assertEquals("Friday", c.day); assertEquals("Venus", c.planet); assertEquals(6, c.mansion); assertEquals("air", c.element); assertEquals("animal", c.incense)   /* 34 by 12 leaves 10, by 7 leaves 6: the book's example */
        assertEquals("Pisces", d.cast(24).sign); assertEquals("Saturday", d.cast(7).day); assertEquals(28, d.cast(28).mansion); assertEquals("al-Mudhhib", d.cast(1).king); assertEquals("Burqān", d.cast(4).king)
        assertEquals(16, d.tides.size); assertEquals("Hagall", d.yearRune(java.time.LocalDate.of(2026, 5, 6)).rune); assertEquals("Hagall", d.yearRune(java.time.LocalDate.of(2026, 5, 28)).rune); assertEquals("Naudh", d.yearRune(java.time.LocalDate.of(2026, 5, 29)).rune)   /* the book's example */
        assertEquals("Fe", d.yearRune(java.time.LocalDate.of(2026, 12, 23)).rune); assertEquals("Fe", d.yearRune(java.time.LocalDate.of(2027, 1, 12)).rune); assertEquals("Yr", d.yearRune(java.time.LocalDate.of(2026, 12, 21)).rune); assertEquals("Oss", d.yearRune(java.time.LocalDate.of(2028, 2, 29)).rune)
        assertEquals("Hagall", d.dayRune(java.time.LocalTime.of(9, 0)).rune); assertEquals("Fe", d.dayRune(java.time.LocalTime.of(1, 29)).rune); assertEquals("Ur", d.dayRune(java.time.LocalTime.of(1, 30)).rune); assertEquals("Yr", d.dayRune(java.time.LocalTime.of(23, 59)).rune)
        screen { DayTablesScreen {} }; see("Yayn"); see("Michael"); shot("key_hours"); rule.onNode(hasText("Sunday", substring = true) and hasClickAction()).performScrollTo().performClick(); see("Corrected. Your copy prints Raphael here.")
        rule.onNodeWithText("Letters of the days").performClick(); rule.onNode(hasText("Tuesday", substring = true) and hasClickAction()).performScrollTo().performClick(); see("al-Shahīd"); see("Your copy prints this square exactly so"); shot("day_letters")
        rule.onNode(hasText("Thursday", substring = true) and hasClickAction()).performScrollTo().performClick(); see("29 of the 49 cells differ"); rule.onNodeWithText("As your copy prints it").assertExists()
        rule.onNodeWithText("Cast a number").performClick(); rule.onNodeWithText("A number: the sum of a square, or of a name").performTextInput("34"); see("Capricorn"); see("Friday, Venus"); shot("cast")
        rule.onNode(hasText("Rune tides") and hasClickAction()).performScrollTo().performClick(); see("The rune of this tide of the year"); shot("rune_tides")
        assertTrue(ALL_TOOLS.any { it.id == "daytables" }); assertTrue(WORKSHOP_GROUPS.any { "daytables" in it.second }) }
}
