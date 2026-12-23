package net.magnum.suite

import net.magnum.arcana.Decks
import net.magnum.core.DeckMapper
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

/** The bundled upgraded deck: every card has a picture that opens, it is shown first once, and a choice of version sticks. */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [34], application = android.app.Application::class)
class UpgradedDeckTest {
    private val c get() = RuntimeEnvironment.getApplication()
    @Test fun everyCardHasItsPictures() { val d = DeckMapper.DECK; assertEquals(78, d.size); assertEquals(78, Decks.upgraded(c).size)
        d.forEach { card -> val v = Decks.versions(c, card); assertTrue(card, v.isNotEmpty()); v.forEach { x -> c.assets.open(x.path).use { s -> assertEquals(card, 'R'.code, s.read()) } } }
        assertEquals(92, d.sumOf { Decks.versions(c, it).size }) }
    @Test fun shownFirstOnceAndLeftAlone() { val p = c.getSharedPreferences("tarot", 0); p.edit().clear().putString("deck", "gs").commit()
        assertEquals(Decks.UPGRADED, Decks.activeId(c)); assertTrue(Decks.image(c, "The Moon")!!.startsWith("tarot/gsu/the_moon"))
        Decks.setActive(c, "gs"); assertEquals("gs", Decks.activeId(c)); assertNull(Decks.image(c, "The Moon")) }
    @Test fun aChoiceSticks() { c.getSharedPreferences("tarot", 0).edit().clear().commit(); Decks.activeId(c)
        Decks.choose(c, "Eight of Swords", 1); assertEquals("tarot/gsu/eight_of_swords~2.webp", Decks.image(c, "Eight of Swords"))
        Decks.choose(c, "Eight of Swords", -1); assertNull(Decks.image(c, "Eight of Swords")); Decks.choose(c, "The Star", 9); assertEquals("tarot/gsu/the_star.webp", Decks.image(c, "The Star")) }
}
