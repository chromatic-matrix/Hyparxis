package net.magnum.suite

import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class) @Config(sdk = [34])
class VisionsTest {
    private val all by lazy { Visions.parse(RuntimeEnvironment.getApplication().assets.open("visions.json").bufferedReader().readText()) }
    @Test fun theList() { val v = all.flatMap { it.items }; assertTrue(v.size > 600); assertEquals(v.size, v.map { it.file }.toSet().size); assertTrue(v.all { it.title.isNotBlank() && it.see.isNotBlank() && it.source.isNotBlank() })
        assertEquals(72, all.first { it.name.startsWith("The 72") }.items.size); assertEquals(72, all.first { it.name == "Goetia: the arrival" }.items.size); Visions.STEPS.forEach { s -> assertTrue(s, all.any { it.name == s }) }; assertFalse(v.any { "View:" in it.see || "Hidden:" in it.see }) }
    @Test fun standIns() { assertEquals("spirit__09", Visions.stand("vis__goetia-09-paimon")); assertEquals("genius__01", Visions.stand("vis__shem-01-vehuiah")); assertEquals("archangel_michael", Visions.stand("vis__lbrp-10-michael")); assertEquals("sephirah_10", Visions.stand("vis__temple-10")); assertEquals("sephirah_9", Visions.stand("vis__temple-09")); assertNull(Visions.stand("vis__pillar-1-crown")) }
    @Test fun finds() { assertTrue(Visions.search(all, "paimon dromedary").isNotEmpty()); assertTrue(Visions.search(all, " ").isEmpty()) }
}
