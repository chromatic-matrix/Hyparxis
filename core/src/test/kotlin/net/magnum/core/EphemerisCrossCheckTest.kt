package net.magnum.core

import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.math.abs

/**
 * The engine against an independent ephemeris: Astrodienst's printed 2026 tables (Swiss Ephemeris, JPL DE441, tropical, geocentric,
 * 00:00 UT), as structured from the owner's export in the private chart store. The tables are public astronomical data; the file lives
 * in the private store only because the owner downloaded it with his charts. The test is skipped where that store is absent (any other
 * machine), and it reads nothing personal.
 */
class EphemerisCrossCheckTest {
    private val path = "/home/claude/archive/mining/personal/chart_struct/ARCHIVE-PER-CHART-0050.json"
    private fun arc(a: Double, b: Double) = abs(((a - b + 540) % 360) - 180)

    @Test fun sevenPlanetsAndThreeModernsAgreeWithAstrodienstAcross2026() {
        assumeTrue("private chart store not present", File(path).exists())
        val t = JSONObject(File(path).readText()).getJSONArray("tables").getJSONObject(0)
        val cols = t.getJSONArray("columns").let { a -> (0 until a.length()).map { a.getString(it) } }
        val rows = t.getJSONArray("rows"); assertEquals(365, rows.length())
        val eng = AstroEngine()
        // The tables print whole arc-seconds for the Sun and whole arc-minutes for the others: tolerances allow that rounding plus model differences.
        val tol = mapOf("Sun" to 0.003, "Moon" to 0.02, "Mercury" to 0.02, "Venus" to 0.02, "Mars" to 0.02, "Jupiter" to 0.02, "Saturn" to 0.02, "Uranus" to 0.02, "Neptune" to 0.02, "Pluto" to 0.02)
        val worst = HashMap<String, Double>(); var n = 0
        for (i in 0 until rows.length()) {
            val r = rows.getJSONArray(i); val d = LocalDate.parse(r.getString(0)); val z = d.atStartOfDay(ZoneOffset.UTC); val tt = eng.time(z)
            for ((body, lim) in tol) {
                val c = cols.indexOf("$body longitude_dec"); if (c < 0 || r.isNull(c)) continue
                val e = arc(eng.longitude(body, tt), r.getDouble(c)); worst[body] = maxOf(worst[body] ?: 0.0, e); n++
                assertTrue("$body on $d: engine ${"%.4f".format(eng.longitude(body, tt))}, Astrodienst ${r.getDouble(c)}, differ by ${"%.4f".format(e)}°", e <= lim)
            }
        }
        assertTrue("too few comparisons: $n", n >= 3600)
        println("EPHEMERIS CROSS-CHECK 2026, $n comparisons; worst difference per body (arc-seconds): " + worst.entries.joinToString { "${it.key} ${"%.0f".format(it.value * 3600)}" })
    }
}
