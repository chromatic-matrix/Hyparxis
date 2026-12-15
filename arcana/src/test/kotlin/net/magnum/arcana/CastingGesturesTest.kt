package net.magnum.arcana

import android.content.ComponentName
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import net.magnum.core.EntropyPool
import net.magnum.core.Pack
import net.magnum.ui.HoldToCast
import net.magnum.ui.MagnumTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The querent's gestures themselves, with real injected touches: strokes on the sand tray, the hold and release, the swipe that riffles, the touch that cuts. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class CastingGesturesTest {
    @get:Rule(order = 0) val host = object : org.junit.rules.TestWatcher() {
        override fun starting(d: org.junit.runner.Description?) { val app = ApplicationProvider.getApplicationContext<android.app.Application>()
            org.robolectric.Shadows.shadowOf(app.packageManager).addActivityIfNotPresent(ComponentName(app.packageName, androidx.activity.ComponentActivity::class.java.name)) } }
    @get:Rule(order = 1) val rule = createComposeRule()

    @Test fun sixteenStrokesOnTheSandTrayAreCounted() {
        val pool = EntropyPool(system = false); val done = mutableStateOf(listOf<Int>())
        rule.setContent { MagnumTheme { Column { SandTray(pool, done.value) { done.value = it } } } }
        val tray = rule.onNode(hasContentDescription("Sand tray", substring = true))
        repeat(16) { i -> tray.performTouchInput { swipe(Offset(width * 0.08f, height * 0.5f), Offset(width * (0.45f + 0.03f * i), height * 0.5f), 220) } }
        rule.waitForIdle()
        assertEquals(16, done.value.size); assertTrue("points per line ${done.value}", done.value.all { it >= 3 })
        assertTrue("longer strokes leave more points: ${done.value}", done.value.last() > done.value.first())
        assertTrue("touches were not stirred in: ${pool.acts}", pool.acts > 48)
        rule.onNodeWithText("Sixteen lines made", substring = true).assertExists()
        tray.performTouchInput { swipe(Offset(width * 0.1f, height * 0.5f), Offset(width * 0.9f, height * 0.5f), 200) }   // a seventeenth stroke adds nothing
        rule.waitForIdle(); assertEquals(16, done.value.size)
    }

    @Test fun holdAndReleaseCastsOnceAtTheRelease() {
        val pool = EntropyPool(system = false); var casts = 0
        rule.mainClock.autoAdvance = false                                       // the ring is drawn frame by frame while the finger is down, so the clock is stepped by hand
        rule.setContent { MagnumTheme { Column { HoldToCast(pool, "Hold and release") { casts++ } } } }
        rule.mainClock.advanceTimeBy(100)
        val b = rule.onNode(hasContentDescription("Hold and release"))
        b.performTouchInput { down(center) }; rule.mainClock.advanceTimeBy(900)
        assertEquals("cast before release", 0, casts)
        b.performTouchInput { up() }; rule.mainClock.advanceTimeBy(200)
        assertEquals(1, casts); assertTrue(pool.acts >= 2)                       // the press and the release were both stirred in
        b.performTouchInput { down(center) }; rule.mainClock.advanceTimeBy(300)
        b.performTouchInput { cancel() }; rule.mainClock.advanceTimeBy(200)
        assertEquals("a cancelled touch must not cast", 1, casts)
    }

    @Test fun swipeRifflesAndATouchCutsThePack() {
        val names = (1..78).map { "card $it" }; var result: CastResult? = null
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        TarotPack.forget(ctx); TarotPack.setReversals(ctx, true)
        rule.setContent { MagnumTheme { TarotCast(names, 3, "Test", onDone = { result = it }, onCancel = {}) } }
        val pack = rule.onNode(hasContentDescription("The pack, face down", substring = true))
        pack.performScrollTo()
        repeat(5) { pack.performTouchInput { swipeRight(durationMillis = 180) }; rule.waitForIdle() }
        rule.onNodeWithText("Riffles 5 · packets turned round 0 · cuts 0").assertExists()
        rule.onNode(hasText("Cut") and hasClickAction()).performScrollTo().performClick(); rule.waitForIdle()
        val side = rule.onNode(hasContentDescription("The pack from the side", substring = true)); side.performScrollTo()
        side.performTouchInput { click(Offset(width * 0.5f, height * 0.5f)) }; rule.waitForIdle()
        rule.onNodeWithText("Riffles 5 · packets turned round 0 · cuts 1").assertExists()
        rule.onNode(hasText("Deal the first 3 cards") and hasClickAction()).performScrollTo().performClick(); rule.waitForIdle()
        val r = result!!; assertEquals(3, r.cards.size); assertEquals(3, r.cards.map { it.card }.toSet().size)
        assertTrue(r.receipt, r.receipt.startsWith("Shuffled by your own hand: 5 riffles, cut at 39 of 78.")); assertTrue(r.receipt, "of your touches" in r.receipt)
        assertTrue("no packet was turned, so no card may be reversed", r.cards.none { it.reversed })
        val kept = Pack(names, ctx.getSharedPreferences("tarot", 0).getString("pack_v1", null)); assertFalse(kept.fresh); assertEquals(r.cards, kept.top(3))
    }
}
