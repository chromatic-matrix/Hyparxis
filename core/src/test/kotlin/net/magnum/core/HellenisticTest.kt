package net.magnum.core
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.ZonedDateTime
class HellenisticTest {
    private val Y = mapOf("Aries" to 15, "Taurus" to 8, "Gemini" to 20, "Cancer" to 25, "Leo" to 19, "Virgo" to 20, "Libra" to 8, "Scorpio" to 15,
        "Sagittarius" to 12, "Capricorn" to 27, "Aquarius" to 30, "Pisces" to 12)   // Brennan p. 582
    private val eng = AstroEngine(); private val pos = Natal.positions(eng)
    @Test fun natalSectAndLots() {
        val day = Hellenistic.isDay(Natal.ASC, pos.getValue("Sun"))
        assertTrue("the owner chart is a day chart (Sun above the horizon)", day)
        val f = Hellenistic.fortune(Natal.ASC, pos.getValue("Sun"), pos.getValue("Moon"), day)
        val s = Hellenistic.spirit(Natal.ASC, pos.getValue("Sun"), pos.getValue("Moon"), day)
        assertEquals("Leo", Hellenistic.sign(f)); assertEquals("Virgo", Hellenistic.sign(s))
        assertEquals(6, Hellenistic.place(f, Natal.ASC)); assertEquals(7, Hellenistic.place(s, Natal.ASC))
        assertEquals(12, Hellenistic.place(pos.getValue("Sun"), Natal.ASC))
        println("Fortune ${Natal.format(f)} place ${Hellenistic.place(f, Natal.ASC)}; Spirit ${Natal.format(s)} place ${Hellenistic.place(s, Natal.ASC)}")
    }
    @Test fun profections() {
        val p = Hellenistic.profection(Natal.ASC, Natal.BIRTH.toLocalDate(), LocalDate.of(2026, 11, 22))
        assertEquals(32, p.age); assertEquals("Scorpio", p.sign); assertEquals(9, p.place); assertEquals("Mars", p.lord)
        assertEquals("Pisces", Hellenistic.profection(Natal.ASC, Natal.BIRTH.toLocalDate(), LocalDate.of(2030, 1, 26)).sign)  // age 36 returns to the rising sign
    }
    @Test fun releasingAndLoosingOfTheBond() {
        val birth = Natal.BIRTH; val zr = Hellenistic.releasing("Cancer", birth, Y, birth.plusYears(60))
        assertEquals(listOf("Cancer", "Leo", "Virgo"), zr.take(3).map { it.first.sign })
        assertEquals(25 * 360L, java.time.Duration.between(zr[0].first.start, zr[0].first.end).toDays())
        val l2 = zr[0].second
        // Cancer (25 years = 300 months): 12 signs use 211 months, then the return to Cancer jumps to Capricorn
        val lb = l2.indexOfFirst { it.loosing }
        assertEquals(12, lb); assertEquals("Capricorn", l2[lb].sign)
        assertEquals(l2.last().end, zr[0].first.end)
        val libra = Hellenistic.subPeriods(Hellenistic.Period(1, "Libra", birth, birth.plusDays(8 * 360), false), Y, 30.0)
        assertTrue("no loosing in an 8-year period", libra.none { it.loosing })
        assertEquals(10, Hellenistic.angularToFortune("Taurus", "Leo")); assertNull(Hellenistic.angularToFortune("Virgo", "Leo"))
    }
}
