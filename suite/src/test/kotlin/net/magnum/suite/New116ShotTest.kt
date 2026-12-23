package net.magnum.suite

import android.graphics.Bitmap
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Surface
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import net.magnum.arcana.*
import net.magnum.ui.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Pictures of the 1.16 screens, to be looked at before the owner sees them (private workspace only). */
@RunWith(AndroidJUnit4::class) @GraphicsMode(GraphicsMode.Mode.NATIVE) @Config(sdk = [34], qualifiers = "w411dp-h891dp-xhdpi")
class New116ShotTest {
    @get:Rule val rule = createAndroidComposeRule<SuiteActivity>()
    private fun shot(name: String) { repeat(3) { rule.waitForIdle(); Thread.sleep(700) }; rule.waitForIdle()
        rule.runOnUiThread { val v = rule.activity.window.decorView; val b = Bitmap.createBitmap(v.width, v.height, Bitmap.Config.ARGB_8888); v.draw(android.graphics.Canvas(b))
            File("/home/claude/ship/screens").apply { mkdirs() }.let { File(it, "z_$name.png") }.outputStream().use { b.compress(Bitmap.CompressFormat.PNG, 100, it) } } }
    private fun screen(c: @Composable () -> Unit) = rule.runOnUiThread { rule.activity.setContent { Surface(color = Night) { c() } } }
    @Test fun names() { screen { TestimonialScreen {} }; shot("names")
        rule.onNodeWithText("The 65 spirits").performClick(); shot("spirits"); rule.onNodeWithText("Letter wheel").performClick(); shot("wheel"); rule.onNodeWithText("How it is said").performClick(); shot("how") }
    @Test fun deck() { val c = rule.activity; Decks.activeId(c)
        screen { LazyColumn { item { CardImage(Decks.image(c, "Eight of Swords")!!, false, androidx.compose.ui.unit.Dp(440f)) }; item { CardVersions("Eight of Swords", "tarot/gs/eight_of_swords.webp") {} } } }; shot("deck") }
    @Test fun forms() { GodForm.left(rule.activity); screen { GodFormScreen {} }; shot("god_choose")
        GodForm.enter(rule.activity, "Djehuti", "long"); screen { androidx.compose.runtime.key(2) { GodFormScreen {} } }; shot("god_leave")
        rule.onNodeWithText("I have left the form").performClick(); shot("god_banish"); assert(GodForm.worn(rule.activity) == null) }
    @Test fun reviews() { screen { MinedLibraryScreen {} }; shot("books"); rule.onNodeWithText("Reviews").performScrollTo().performClick(); shot("reviews")
        rule.onAllNodesWithText("You: Not decided", substring = true).onFirst().performClick(); shot("review_open") }
    @Test fun abramelin() { val c = rule.activity; Abramelin18Book.sp(c).edit().clear().commit(); screen { Abramelin18Screen {} }; shot("abr_road"); rule.onNodeWithText("The day").performClick(); shot("abr_before")
        rule.onNodeWithText("See the first day").performClick(); shot("abr_day"); rule.onNodeWithText("The steps").performClick(); shot("abr_steps"); rule.onNodeWithText("Two editions").performScrollTo().performClick(); shot("abr_two")
        rule.onNodeWithText("Squares").performScrollTo().performClick(); shot("abr_sq") }
    @Test fun visions() { screen { VisionsScreen {} }; shot("vis_list"); rule.onNodeWithText("Lesser pentagram, step by step").performClick(); shot("vis_group"); rule.onNodeWithText("Begin with the first").performClick(); shot("vis_one")
        repeat(7) { rule.onNodeWithText("Next").performClick() }; shot("vis_raphael") }
    @Test fun temple() { screen { TempleScreen {} }; shot("temple_choose"); rule.onAllNodesWithText("Begin").onFirst().performClick(); shot("temple_1")
        rule.onAllNodesWithContentDescription("candle").onFirst().performClick(); rule.onNodeWithContentDescription("censer").performClick(); rule.onNodeWithContentDescription("bell").performClick(); shot("temple_cross")
        repeat(5) { rule.onNodeWithContentDescription("Figure for the cross").performSemanticsAction(androidx.compose.ui.semantics.SemanticsActions.OnClick) }; rule.waitUntil(20000) { rule.onAllNodesWithContentDescription("Star to trace").fetchSemanticsNodes().isNotEmpty() }; shot("temple_trace")
        rule.onNodeWithContentDescription("Star to trace").performTouchInput { val side = minOf(width, height) * .82f; val ox = (width - side) / 2; val oy = (height - side) / 2; val t = net.magnum.core.WorkingTemple.Tracer(net.magnum.core.Pentagram.path("Earth", false)); fun p(i: Int) = t.at(i).let { androidx.compose.ui.geometry.Offset(ox + it.first * side, oy + it.second * side) }
            down(p(0)); for (i in 1..3) moveTo(p(i)) }; shot("temple_half")
        rule.onNodeWithContentDescription("Star to trace").performTouchInput { val side = minOf(width, height) * .82f; val ox = (width - side) / 2; val oy = (height - side) / 2; val t = net.magnum.core.WorkingTemple.Tracer(net.magnum.core.Pentagram.path("Earth", false)); fun p(i: Int) = t.at(i).let { androidx.compose.ui.geometry.Offset(ox + it.first * side, oy + it.second * side) }
            moveTo(p(4)); moveTo(p(5)); up() }; shot("temple_vibrate"); rule.onNodeWithText("Hold for the whole breath").assertExists() }
    @Test fun readySigils() { screen { ReadySigilsScreen {} }; shot("ready") }
}
