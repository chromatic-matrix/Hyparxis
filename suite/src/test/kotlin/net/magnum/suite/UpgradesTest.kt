package net.magnum.suite

import net.magnum.ui.*
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.io.File

/** Better pictures stand in for the app's own art only, never for museum works, seals or printed figures; the switch brings the first ones back. */
@RunWith(RobolectricTestRunner::class) @Config(sdk = [34], application = android.app.Application::class)
class UpgradesTest {
    private val c get() = RuntimeEnvironment.getApplication()
    @Test fun names() { assertEquals("up__decan_leo_1_picatrix", Upgrades.key("art/painted2/decans/decan_leo_1_picatrix.webp")); assertEquals("up__pieces_letter_a", Upgrades.key("art/pieces/letter_A.webp")); assertEquals("up__plates_today", Upgrades.key("art/plates/today.webp"))
        listOf("art/gallery/A_met189531.webp", "art/frames/louis.webp", "goetia/01.webp", "pentacles/jupiter_1.webp", "seals/x.webp", "art/bands/iznik.webp", "art/tiles/A.webp").forEach { assertNull(it, Upgrades.key(it)) } }
    @Test fun standsInAndSteppsBack() { val old = "art/pieces/ankh.webp"; assertEquals(old, Upgrades.path(c, old))
        File(Packs.root(c), "art/flow").mkdirs(); File(Packs.root(c), "art/flow/up__pieces_ankh.webp").writeBytes(ByteArray(8)); assertEquals("art/flow/up__pieces_ankh.webp", Upgrades.path(c, old)); assertEquals(1, Upgrades.count(c))
        val i = Upgrades.item(c, SeeItem("ankh", "Ankh", path = old, hi = "ankh")); assertEquals("up__pieces_ankh", i!!.hi); assertEquals("ankh", i.first!!.hi); assertNull(Upgrades.item(c, SeeItem("x", "X", path = "seals/x.webp")))
        Upgrades.set(c, false); assertEquals(old, Upgrades.path(c, old)); Upgrades.set(c, true) }
}
