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
    /** The upgraded cards come by picture pack since 1.27: the pack's files are laid where an installed pack puts them. */
    private fun pack(on: Boolean) { val dst = java.io.File(net.magnum.ui.Packs.root(c), "tarot/gsu"); dst.deleteRecursively()
        if (on) { dst.mkdirs(); java.io.File("/home/claude/magnum/packs_src/tarot-upgraded/tarot/gsu").listFiles()!!.forEach { it.copyTo(java.io.File(dst, it.name)) } }
        net.magnum.ui.Packs.generation.intValue++ }
    @org.junit.Before fun withPack() = pack(true)
    @Test fun withoutThePackTheFirstPaintingsServe() { pack(false); val p = c.getSharedPreferences("tarot", 0); p.edit().clear().commit()
        assertTrue(Decks.upgraded(c).isEmpty()); assertEquals("gs", Decks.activeId(c)); assertNull(Decks.image(c, "The Moon")); assertTrue(Decks.versions(c, "The Moon").isEmpty())
        assertTrue(net.magnum.ui.Packs.accepts("tarot/gsu/the_moon~2.webp")); assertFalse(net.magnum.ui.Packs.accepts("tarot/../x.webp"))
        pack(true); assertEquals(78, Decks.upgraded(c).size) }   /* adding the pack brings them back without a restart */
    @Test fun everyCardHasItsPictures() { val d = DeckMapper.DECK; assertEquals(78, d.size); assertEquals(78, Decks.upgraded(c).size)
        d.forEach { card -> val v = Decks.versions(c, card); assertTrue(card, v.isNotEmpty()); v.forEach { x -> net.magnum.ui.Packs.open(c, x.path).use { s -> assertEquals(card, 'R'.code, s.read()) } } }
        assertEquals(230, d.sumOf { Decks.versions(c, it).size }) }
    @Test fun shownFirstOnceAndLeftAlone() { val p = c.getSharedPreferences("tarot", 0); p.edit().clear().putString("deck", "gs").commit()
        assertEquals(Decks.UPGRADED, Decks.activeId(c)); assertTrue(Decks.image(c, "The Moon")!!.startsWith("tarot/gsu/the_moon"))
        Decks.setActive(c, "gs"); assertEquals("gs", Decks.activeId(c)); assertNull(Decks.image(c, "The Moon")) }
    @Test fun aChoiceSticks() { c.getSharedPreferences("tarot", 0).edit().clear().commit(); Decks.activeId(c)
        Decks.choose(c, "The Moon", 1); assertEquals("tarot/gsu/the_moon~2.webp", Decks.image(c, "The Moon"))
        Decks.choose(c, "Eight of Swords", -1); assertNull(Decks.image(c, "Eight of Swords")); Decks.choose(c, "The Star", 9); assertEquals("tarot/gsu/the_star.webp", Decks.image(c, "The Star")) }
}
