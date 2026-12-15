package net.magnum.core

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test

class RitualCompletenessTest {
    @Test fun evocationWithoutLicenceIsFlagged() {
        val r = JSONObject().put("name", "Conjuration of the spirit Bael").put("objective", "to call forth the spirit for knowledge")
            .put("steps", JSONArray(listOf("prepare the circle", "recite the conjuration", "state the charge"))).put("timing", "hour of the Sun")
        val d = RitualCompleteness.check(r)
        assertEquals(RitualCompleteness.Level.MISSING, d.first { it.name == "Licence to depart" }.level)
        r.put("closing", "Give the licence to depart")
        assertEquals(RitualCompleteness.Level.FULL, RitualCompleteness.check(r).first { it.name == "Licence to depart" }.level)
    }
    @Test fun scoreCountsPartialsAsHalf() {
        val r = JSONObject().put("name", "Candle blessing").put("objective", "to bless a candle for the work").put("steps", JSONArray(listOf("light")))
        val s = RitualCompleteness.score(RitualCompleteness.check(r)); assertTrue(s in 1..60)
    }
}
