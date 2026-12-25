package net.magnum.suite

import androidx.test.core.app.ApplicationProvider
import net.magnum.arcana.Decks
import net.magnum.core.DeckMapper
import net.magnum.ui.Packs
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

/** 1.55: the owner's stone tablets as a deck: the import file names every card, and the pack puts the deck in front once and lets go of it when removed. */
@RunWith(androidx.test.ext.junit.runners.AndroidJUnit4::class) @Config(sdk = [34])
class StoneDeckTest {
    private val c: android.content.Context = ApplicationProvider.getApplicationContext()
    @Test fun allSeventyEight() { val n = java.util.zip.ZipFile("/home/claude/ship/Golden_Serpent_in_Stone_Tarot_Deck.zip").use { z -> z.entries().toList().map { it.name } }
        val r = DeckMapper.map(n, DeckMapper.guessCourts(n), true); assertTrue("missing " + r.missing, r.complete); assertTrue(r.duplicates.isEmpty() && r.unmatched.isEmpty())
        val p = java.util.zip.ZipFile("/home/claude/ship/Hyparxis-pack-stone-tarot-1.zip").use { z -> z.entries().toList().map { it.name } }; assertEquals("pack.json", p[0])
        r.mapped.forEach { (card, f) -> assertEquals(Decks.stonePath(card), "tarot/gss/$f"); assertTrue(Decks.stonePath(card) in p); assertTrue(Packs.accepts(Decks.stonePath(card))) }
        val d = java.io.File(Packs.root(c), "tarot/gss"); d.mkdirs(); r.mapped.values.forEach { java.io.File(d, it).writeText("x") }; Packs.generation.intValue++
        assertEquals(Decks.STONE, Decks.activeId(c)); r.mapped.keys.forEach { assertEquals(Decks.stonePath(it), Decks.image(c, it)) }; Decks.setActive(c, "gs"); assertEquals("gs", Decks.activeId(c))
        Decks.setActive(c, Decks.STONE); d.deleteRecursively(); Packs.generation.intValue++; assertEquals("gs", Decks.activeId(c)) }
}
