package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

/** The flagged-workings rule for rites (audit D-02 / D-03) over invented rows: hidden unless the switch is on, never suggested. */
class RiteFlagsTest {
    private fun rite(id: String, name: String, family: String = "From your books · Thaumaturgy", flagged: Boolean = false, why: String = "") =
        Ritual(id, name, family, "", "", "", null, flagged, why)

    private val all = listOf(
        rite("MR-A-01", "Vengeance sigil on a thief", flagged = true, why = "its own words aim at harming or compelling a person: vengeance"),
        rite("MR-A-02", "A quiet blessing", family = "From your books · Devotion"),
        rite("MR-A-03", "Old binding", family = "Baneful / coercive (cautions)"),
        rite("RIT-001", "Qabalistic Cross", family = "Foundations"))

    @Test fun hiddenUnlessSwitchOn() {
        assertEquals(listOf("MR-A-02", "RIT-001"), RiteFlags.visible(all, showFlagged = false).map { it.id })
        assertEquals(all.map { it.id }, RiteFlags.visible(all, showFlagged = true).map { it.id })
        assertEquals(2, RiteFlags.hiddenCount(all, false)); assertEquals(0, RiteFlags.hiddenCount(all, true))
    }

    @Test fun neverSuggested() {
        assertEquals(listOf("MR-A-02", "RIT-001"), RiteFlags.suggestible(all).map { it.id })
    }

    @Test fun flaggedRitesAreFiledWithTheBaneful() {
        assertEquals("historical", RitualTaxonomy.categoryOf(all[0]))
        assertEquals("historical", RitualTaxonomy.categoryOf(all[2]))
        assertNotEquals("historical", RitualTaxonomy.categoryOf(all[1]))
    }

    @Test fun reasonsInPlainWords() {
        assertTrue(RiteFlags.reason(all[0]).contains("vengeance"))
        assertEquals("the record marks it baneful or coercive", RiteFlags.reason(all[2]))
        assertEquals("", RiteFlags.reason(all[1]))
        assertEquals("Make him return|12", RiteFlags.spellKey(" Make  him return ", "12"))
    }
}
