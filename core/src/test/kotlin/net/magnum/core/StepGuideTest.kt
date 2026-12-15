package net.magnum.core

import org.junit.Assert.*
import org.junit.Test

class StepGuideTest {
    @Test fun reads() {
        val g = StepGuide.guide("Trace the banishing pentagram of Earth in the East and vibrate YHVH")
        assertEquals(StepGuide.Figure("pentagram", "earth", false), g.figure)
        assertTrue(g.says.any { it.word == "YHVH" }); assertTrue(g.poses.any { it.name.startsWith("Vibrating") })
        val q = StepGuide.guide("Perform the Qabalistic Cross: Ateh, Malkuth, ve-Geburah, ve-Gedulah, le-Olahm, Amen")
        assertTrue(q.poses.any { it.name == "Qabalistic Cross" }); assertEquals(5, q.says.size)
        assertEquals("Jupiter", StepGuide.guide("Trace the invoking hexagram of Jupiter").figure?.which)
        assertNull(StepGuide.guide("Light the candle").figure); assertTrue(StepGuide.guide("Light the candle").says.isEmpty())
        assertFalse(StepGuide.guide("the archangels gathered").says.any { it.word == "Michael" })
    }
}
