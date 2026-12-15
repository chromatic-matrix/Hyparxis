package net.magnum.suite

import android.graphics.Bitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Real rendered screenshots (Robolectric native graphics, S24-like window) of the main screens, written to
 * /home/claude/ship/screens for visual review (UI-RUNTIME evidence on the JVM renderer, not the phone).
 * They use the private test profile, so they stay in the private workspace and are never published.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class DoorsScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    @Before fun reset() { rule.runOnUiThread { SuiteNav.reset(); SearchState.reset(); TodayState.reset() } }
    private fun shot(name: String) {
        rule.waitForIdle()
        val dir = File(System.getProperty("magnum.screens") ?: "/home/claude/ship/screens").apply { mkdirs() }
        rule.runOnUiThread {
            val v = rule.activity.window.decorView
            val b = Bitmap.createBitmap(v.width.coerceAtLeast(1), v.height.coerceAtLeast(1), Bitmap.Config.ARGB_8888)
            v.draw(android.graphics.Canvas(b))
            File(dir, "$name.png").outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    private fun waitFor(t: String) = rule.waitUntil(60_000) { rule.onAllNodes(hasText(t, substring = true, ignoreCase = true), useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty() }

    /** The doorways, chips and true emblems that replaced plain links and generic icons (Cosmos, Grimoire). */
    @Test fun doorsAndEmblems() {
        waitFor("Rising degree at the left"); Thread.sleep(400); shot("20_today_observatory")
        rule.onNodeWithContentDescription("Cosmos").performClick(); waitFor("Workings for your chart")
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Workings for your chart", ignoreCase = true)); rule.waitForIdle(); shot("21_cosmos_chart_doors")
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Natal positions")); rule.waitForIdle(); shot("22_cosmos_chips")
        rule.onAllNodes(hasText("Moon") and hasClickAction()).onLast().performClick(); waitFor("Rooms of the Moon")
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Behenian stars")); rule.waitForIdle(); shot("23_moon_doors")
        rule.runOnUiThread { SuiteNav.library("arcana://today") }; rule.waitForIdle(); Thread.sleep(600)
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Angels of the days")); rule.waitForIdle(); shot("24_book_of_correspondences")
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Lunar mansions")); rule.waitForIdle(); shot("25_book_b")
        listOf("SHM", "DEC", "MAN", "GOE", "HEB").forEach { k -> rule.runOnUiThread { SuiteNav.library("arcana://kind/$k") }; rule.waitForIdle(); Thread.sleep(700); rule.waitForIdle(); shot("26_kind_$k") }
    }

    /** The Mesopotamian room, the crown of the Behenian stars, and the Workshop and Archive as doorways. */
    @Test fun templesCrownAndWorkshopDoors() {
        waitFor("Rising degree at the left")
        rule.onNodeWithContentDescription("Cosmos").performClick(); waitFor("Corona Stellarum"); Thread.sleep(400); shot("30_cosmos_corona")
        rule.runOnUiThread { SuiteNav.library("arcana://mesopotamia") }; waitFor("Tabulae Mesopotamiae"); Thread.sleep(500); shot("31_mesopotamia")
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("pdf p.", substring = true)); rule.waitForIdle(); shot("32_mesopotamia_rows")
        rule.onNodeWithContentDescription("Workshop").performClick(); waitFor("Counter"); Thread.sleep(300); shot("33_workshop_doors")
        rule.runOnUiThread { WorkshopState.tool.value = "praesidium" }; waitFor("PRAESIDIUM"); Thread.sleep(800); shot("35_praesidium")
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("METHODS", substring = true)); rule.waitForIdle(); Thread.sleep(800); shot("36_praesidium_methods")
        rule.runOnUiThread { WorkshopState.tool.value = null }
        rule.onNodeWithContentDescription("Archive").performClick(); waitFor("Rooms of the Archive"); rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Tables of the books")); rule.waitForIdle(); shot("34_archive_doors")
        rule.runOnUiThread { ArchiveState.room.value = "glossary" }; waitFor("Purucker"); Thread.sleep(800); shot("37_glossary")
        rule.runOnUiThread { ArchiveState.room.value = null }
    }

    /** Queen Scale enamels, the Florilegium as doorways with timing badges, and search reaching the glossary and the tables. */
    @Test fun queenScaleFlorilegiumAndSearch() {
        waitFor("Rising degree at the left")
        listOf("HEB", "SEP").forEach { k -> rule.runOnUiThread { SuiteNav.library("arcana://kind/$k") }; rule.waitForIdle(); Thread.sleep(700); rule.waitForIdle(); shot("40_queen_$k") }
        rule.runOnUiThread { WorkshopState.tool.value = "florilegium"; SuiteNav.area.value = Area.WORKSHOP }; waitFor("Consecratio"); Thread.sleep(500); shot("41_florilegium")
        rule.onNodeWithText("Protectio").performClick(); waitFor("Gathered by"); repeat(20) { Thread.sleep(1000); rule.waitForIdle() }; shot("42_protectio")
        rule.runOnUiThread { WorkshopState.tool.value = null; SearchState.query.value = "Venus"; SuiteNav.area.value = Area.ARCHIVE }; waitFor("Rites ("); Thread.sleep(1500); rule.waitForIdle()
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("In the books' tables", substring = true)); rule.waitForIdle(); shot("43_search_tables")
        rule.runOnUiThread { SearchState.query.value = "karma" }; waitFor("Occult Glossary"); Thread.sleep(500); shot("44_search_glossary")
    }

    @Test fun spiritFinder() {
        waitFor("Rising degree at the left"); rule.runOnUiThread { SuiteNav.library("arcana://spirits") }; waitFor("SPIRITS"); Thread.sleep(600); shot("45_spirits")
        rule.onNodeWithText("Venus", substring = true).performClick(); rule.waitForIdle(); Thread.sleep(400)
        rule.onAllNodes(hasText("p.", substring = true)).onFirst().performClick(); rule.waitForIdle(); Thread.sleep(400); shot("46_spirits_venus")
    }

    /** Sacred calligraphy: the realm star in its divine name, the Rosarium of the seven names, the Hebrew-Theban bands. */
    @Test fun calligraphy() {
        waitFor("Rising degree at the left"); Thread.sleep(300); shot("50_today_band")
        listOf("Saturn", "Venus", "Moon").forEach { p -> rule.runOnUiThread { WorkshopState.planet.value = p; WorkshopState.tool.value = "regna"; SuiteNav.area.value = Area.WORKSHOP }
            waitFor("Throni"); Thread.sleep(600); shot("51_realm_$p"); rule.runOnUiThread { WorkshopState.tool.value = null } }
        rule.runOnUiThread { SuiteNav.library("arcana://kind/NAME") }; rule.waitForIdle(); Thread.sleep(900); shot("52_rosarium")
    }

    @Test fun coronaHymnorum() {
        waitFor("Rising degree at the left"); rule.runOnUiThread { WorkshopState.planet.value = "Venus"; WorkshopState.tool.value = "regna"; SuiteNav.area.value = Area.WORKSHOP }; waitFor("Throni")
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Corona Hymnorum", substring = true)); rule.onNodeWithText("Corona Hymnorum", substring = true).performClick()
        rule.waitForIdle(); Thread.sleep(800); shot("53_corona_a")
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("II · The Hymn", substring = true)); rule.waitForIdle(); shot("54_corona_b")
    }

    /** Every decorative inscription carries its English nearby. */
    @Test fun inscriptionsInEnglish() {
        waitFor("Rising degree at the left"); Thread.sleep(300); shot("60_today_gloss")
        rule.runOnUiThread { SuiteNav.library("arcana://today") }; rule.waitForIdle(); Thread.sleep(700)
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Archangels")); rule.waitForIdle(); shot("61_kinds_gloss")
        rule.runOnUiThread { SuiteNav.library("arcana://kind/ZOD") }; rule.waitForIdle(); Thread.sleep(700); shot("62_zodiac_queen")
        rule.runOnUiThread { SuiteNav.library("arcana://kind/NAME") }; rule.waitForIdle(); Thread.sleep(700)
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("What it says", substring = true)); rule.waitForIdle(); shot("63_rosarium_gloss")
        rule.runOnUiThread { WorkshopState.planet.value = "Mars"; WorkshopState.tool.value = "regna"; SuiteNav.area.value = Area.WORKSHOP }; waitFor("Throni"); Thread.sleep(500)
        rule.onAllNodes(hasScrollAction()).onFirst().performScrollToNode(hasText("Throni", substring = true)); rule.waitForIdle(); shot("64_realm_gloss")
    }

    @Test fun dragon() {
        waitFor("Rising degree at the left")
        listOf("Mars", "Sun").forEach { p -> rule.runOnUiThread { WorkshopState.planet.value = p; WorkshopState.tool.value = "regna"; SuiteNav.area.value = Area.WORKSHOP }
            waitFor("Throni"); Thread.sleep(600); shot("70_dragon_$p"); rule.runOnUiThread { WorkshopState.tool.value = null } }
        rule.runOnUiThread { SuiteNav.library("arcana://kind/NAME") }; rule.waitForIdle(); Thread.sleep(900); shot("71_dragon_seven")
    }
}
