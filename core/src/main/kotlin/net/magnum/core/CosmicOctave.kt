package net.magnum.core

/**
 * Hans Cousto's "cosmic octave" (Die kosmische Oktave, 1984): an orbital period T is turned into an audible tone by
 * octave doubling, f = 2^n / T, with n chosen so f lands in a chosen range. This is a mathematical sonification
 * (a convention), not a sound the planet makes and not a claim of any effect. The "Kepler's ..." tracks in the owner's
 * playlist use these same values, which the tests reproduce. Periods: sidereal for planets, synodic for the Moon.
 */
object CosmicOctave {
    val PERIOD_DAYS = linkedMapOf("Mercury" to 87.969, "Venus" to 224.701, "Mars" to 686.980, "Jupiter" to 4332.589, "Saturn" to 10759.22,
        "Uranus" to 30685.4, "Neptune" to 60189.0, "Pluto" to 90560.0, "Moon" to 29.530589, "Earth year" to 365.24219, "Earth day" to 1.0)

    /** Tone in Hz for a period in days, octave-shifted into [lo, 2*lo). */
    fun hz(periodDays: Double, lo: Double = 120.0): Double { var f = 1.0 / (periodDays * 86400.0); while (f < lo) f *= 2; while (f >= 2 * lo) f /= 2; return f }
    fun forBody(name: String): Double? = PERIOD_DAYS[name]?.let { hz(it) }
}
