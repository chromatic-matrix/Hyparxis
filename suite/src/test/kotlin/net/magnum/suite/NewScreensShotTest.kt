package net.magnum.suite

import android.graphics.Bitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Pictures of the screens added in 0.78 and 0.79, so they are looked at before the owner sees them (private workspace only). */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class NewScreensShotTest {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    @org.junit.Before fun reset() { rule.runOnUiThread { SuiteNav.reset(); SearchState.reset(); TodayState.reset() } }
    private fun shot(name: String) { rule.waitForIdle(); Thread.sleep(900); rule.waitForIdle()
        val dir = File("/home/claude/ship/screens").apply { mkdirs() }
        rule.runOnUiThread { val v = rule.activity.window.decorView
            val b = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File(dir, "n_$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    @org.junit.After fun closeAll() { runCatching { rule.runOnUiThread { SuiteNav.reset(); SearchState.reset(); TodayState.reset(); CandleState.open.value = false; DataDeskState.open.value = false; net.magnum.astra.ExtendedChartState.open.value = false; net.magnum.ui.DailyPracticeState.open.value = false; net.magnum.ui.OrphicState.open.value = false; net.magnum.ui.OrphicState.num.value = null; net.magnum.ui.PsalmsState.open.value = false; net.magnum.ui.PsalmsState.psalm.value = null } } }
    private fun step(name: String, block: () -> Unit) { runCatching(block).onFailure { File("/home/claude/ship/screens/n_$name.ERROR.txt").writeText(it.toString().take(3000)) } }

    @Test fun newScreens() {
        rule.mainClock.autoAdvance = false                       // the candle animates for ever; drive the clock by hand
        step("candle") { rule.runOnUiThread { rule.activity.getSharedPreferences("candle", 0).edit().putLong("lit", System.currentTimeMillis() - 20 * 60_000L).putInt("minutes", 60).putString("carve", "FIAT LUX\n☉ ᚠᚢᚦ").apply(); CandleState.open.value = true }
            rule.mainClock.advanceTimeBy(1200); shot("candle_pillar")
            rule.onNodeWithText("Taper").performClick(); rule.mainClock.advanceTimeBy(600); shot("candle_taper")
            rule.onNodeWithText("Seven knobs").performClick(); rule.mainClock.advanceTimeBy(600); shot("candle_seven")
            rule.runOnUiThread { CandleState.open.value = false }; rule.mainClock.advanceTimeBy(300) }
        rule.mainClock.autoAdvance = true
        step("lore") { rule.runOnUiThread { SuiteNav.area.value = Area.COSMOS; net.magnum.astra.ExtendedChartState.open.value = true }; rule.waitForIdle(); shot("extended")
            rule.onNodeWithText("Placements in depth").performClick(); shot("lore_top")
            rule.onAllNodes(hasScrollAction()).onFirst().performTouchInput { swipeUp() }; shot("lore_scrolled")
            rule.runOnUiThread { net.magnum.astra.ExtendedChartState.open.value = false; SuiteNav.reset() } }

        step("daily") { rule.runOnUiThread { net.magnum.ui.DailyPracticeState.open.value = true }; shot("daily_morning")
            rule.onNodeWithText("Bedtime").performClick(); shot("daily_bedtime"); rule.onNodeWithText("Browse the library").performClick(); shot("daily_browse")
            rule.onNodeWithText("Morning").performClick(); rule.waitForIdle(); shot("daily_morning"); rule.onNodeWithText("Bedtime").performClick(); rule.waitForIdle(); shot("daily_bedtime")
            // one item of the set (if the set is not empty): tongues, favourite star, own-voice section
            runCatching { rule.onNodeWithText("Books").performClick(); rule.waitForIdle(); shot("daily_books"); rule.onNodeWithText("Morning").performClick(); rule.waitForIdle() }
            runCatching { val ctx = rule.activity; val pics = net.magnum.ui.PracticePictures.of(ctx, "ARCHIVE-BOOK-PDG-0010", "64")
                val b = pics.firstOrNull()?.let { net.magnum.ui.PracticePictures.bitmap(ctx, it.file) }
                java.io.File("/home/claude/ship/screens/n_daily_pictures_data.txt").writeText("pics=${pics.size} bitmap=${b?.width}x${b?.height} caption=${pics.firstOrNull()?.caption}") }
            runCatching { rule.onNodeWithText("Browse the library").performClick(); rule.waitForIdle()
                rule.onNodeWithText("Search words, books, traditions").performTextInput("alternate swinging"); rule.waitUntil(12000) { Thread.sleep(250); rule.waitForIdle(); rule.onAllNodesWithText("Exercise No.", substring = true).fetchSemanticsNodes().isNotEmpty() }
                rule.onAllNodesWithText("Exercise No.", substring = true)[0].performClick(); rule.waitForIdle(); Thread.sleep(300); rule.waitForIdle(); shot("daily_pictures")
                rule.runOnUiThread { rule.activity.onBackPressedDispatcher.onBackPressed() }; rule.waitForIdle(); rule.onNodeWithText("Morning").performClick(); rule.waitForIdle() }.onFailure { java.io.File("/home/claude/ship/screens/n_daily_pictures.ERROR.txt").writeText(it.toString().take(1500)) }
            runCatching { rule.onAllNodesWithText("From a book:", substring = true)[0].performClick(); rule.waitForIdle(); shot("daily_item") }
            rule.runOnUiThread { net.magnum.ui.DailyPracticeState.open.value = false } }
        step("psalms") { rule.runOnUiThread { net.magnum.ui.PsalmsState.psalm.value = 91; net.magnum.ui.PsalmsState.open.value = true }; Thread.sleep(700); rule.waitForIdle(); shot("psalm_91")
            rule.runOnUiThread { net.magnum.ui.PsalmsState.open.value = false; net.magnum.ui.PsalmsState.psalm.value = null } }
        step("orphic") { rule.runOnUiThread { net.magnum.ui.OrphicState.num.value = 8; net.magnum.ui.OrphicState.open.value = true }; Thread.sleep(700); rule.waitForIdle(); shot("orphic_8")
            rule.runOnUiThread { net.magnum.ui.OrphicState.open.value = false; net.magnum.ui.OrphicState.num.value = null } }
        step("desk") { rule.runOnUiThread { DataDeskState.open.value = true }; shot("desk") }
    }
}
