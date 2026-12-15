package net.magnum.core

import org.junit.Assert.*
import org.junit.Test
import java.time.ZonedDateTime

class RitualTimingTest {
    private fun sky(day: String, hour: String, waxing: Boolean, void: Boolean = false, illum: Int = 50, sign: String = "Taurus", retro: Set<String> = emptySet()) =
        RitualTiming.Sky(ZonedDateTime.parse("2026-12-11T10:00Z"), day, hour, null, waxing, illum, "", sign, void, retro)

    @Test fun planetAndIntentFromTheRite() {
        assertEquals("Venus", RitualTiming.planetOf("Venus talisman of love", "", ""))
        assertEquals("Moon", RitualTiming.planetOf("Rite of Hekate at the crossroads", "", ""))
        assertNull(RitualTiming.planetOf("Lesser Banishing Ritual", "any day; best in the hour of the planet/element concerned", ""))
        assertEquals(RitualTiming.Intent.DECREASE, RitualTiming.intentOf("Banishing of the pentagram", "", ""))
        assertEquals(RitualTiming.Intent.INCREASE, RitualTiming.intentOf("Jupiter money charm", "", ""))
    }

    @Test fun theRightHourAndMoonScoreHigher() {
        val best = RitualTiming.score("Venus talisman of love", "Talismans", "hour of Venus; waxing Moon", "", sky("Venus", "Venus", waxing = true))
        val worst = RitualTiming.score("Venus talisman of love", "Talismans", "hour of Venus; waxing Moon", "", sky("Saturn", "Saturn", waxing = false, void = true, retro = setOf("Venus")))
        assertTrue("${best.total} ${best.reasons}", best.total >= 75 && best.label == "Excellent")
        assertTrue("${worst.total}", worst.total <= 20 && worst.label == "Wait")
        assertTrue(worst.reasons.any { it.text.contains("void") && it.good == false })
        val banish = RitualTiming.score("Banishing of Saturn", "Banishing", "waning Moon", "", sky("Saturn", "Saturn", waxing = false))
        assertTrue(banish.total >= 75)
        assertTrue(RitualTiming.score("Moon in Taurus working", "", "Moon in Taurus", "", sky("Sun", "Mars", true)).reasons.any { it.good == true && it.text == "Moon in Taurus" })
    }

    @Test fun bestHoursComeFromTheEngine() {
        val eng = AstroEngine(); val from = ZonedDateTime.now(Settings.current.zone)
        val b = RitualTiming.bestHours(eng, from, 3, "Jupiter rite of increase", "", "hour of Jupiter", "")
        assertEquals(3, b.size); assertTrue(b.all { it.first.ruler == "Jupiter" }); assertTrue(b[0].second.total >= b[2].second.total)
    }
}
