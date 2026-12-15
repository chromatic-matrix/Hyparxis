package net.magnum.core

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Sound made on the phone, no recordings needed: a struck bell for practice cues, and layered soundscapes
 * (drone, rain, surf, wind) mixed live. Plain synthesis: sines with decay for the bell, filtered noise for the weather.
 */
object AudioSynth {
    const val RATE = 44100

    /** Partials of a struck bell (ratios to the strike note) with their weights; a common inharmonic bell model. */
    private val BELL = listOf(0.5 to 0.5, 1.0 to 1.0, 1.183 to 0.6, 1.506 to 0.45, 2.0 to 0.35, 2.514 to 0.25, 2.662 to 0.2, 3.011 to 0.15)

    /** One bell stroke: [seconds] long, fundamental [hz], peak [volume] (0..1). Higher partials die away faster. */
    fun bell(hz: Double, seconds: Double = 6.0, volume: Double = 0.8, rate: Int = RATE): ShortArray {
        val n = (seconds * rate).toInt(); val out = DoubleArray(n); val wsum = BELL.sumOf { it.second }
        for ((r, w) in BELL) { val f = hz * r; if (f >= rate / 2.0) continue; val tau = 1.6 * seconds / (1 + 2 * r)
            for (i in 0 until n) { val t = i.toDouble() / rate; out[i] += w / wsum * sin(2 * PI * f * t) * exp(-t / tau) * minOf(1.0, t * 400) } }
        val tail = (n * 0.25).toInt().coerceAtLeast(1)                // gentle release so the stroke ends in silence, no click
        for (i in n - tail until n) out[i] *= ((n - i).toDouble() / tail).let { it * it }
        return ShortArray(n) { (out[it] * volume * 32000).toInt().coerceIn(-32767, 32767).toShort() }
    }

    /** Layer levels 0..1. */
    data class Mix(val drone: Float = 0f, val rain: Float = 0f, val surf: Float = 0f, val wind: Float = 0f, val droneHz: Double = 110.0)

    /** A running soundscape: call [fill] repeatedly for consecutive blocks. Deterministic for a given seed (for tests). */
    class Scape(seed: Long = System.nanoTime()) {
        private val rnd = java.util.Random(seed)
        private var ph1 = 0.0; private var ph2 = 0.0; private var ph3 = 0.0; private var t = 0L
        private var lpRain = 0.0; private var hpRain = 0.0; private var lpSurf = 0.0; private var bpWind1 = 0.0; private var bpWind2 = 0.0
        private val lv = DoubleArray(4)                              // smoothed levels (no clicks when sliders move)

        fun fill(buf: ShortArray, mix: Mix) {
            val target = doubleArrayOf(mix.drone.toDouble(), mix.rain.toDouble(), mix.surf.toDouble(), mix.wind.toDouble())
            for (i in buf.indices) {
                for (k in 0..3) lv[k] += (target[k] - lv[k]) * 0.0005
                val sec = t++.toDouble() / RATE; val w = rnd.nextGaussian() * 0.3
                ph1 += 2 * PI * mix.droneHz / RATE; ph2 += 2 * PI * mix.droneHz * 1.5 / RATE; ph3 += 2 * PI * mix.droneHz * 0.5 / RATE
                val drone = (0.5 * sin(ph1) + 0.25 * sin(ph2) + 0.35 * sin(ph3)) * (0.85 + 0.15 * sin(2 * PI * 0.07 * sec))
                lpRain += (w - lpRain) * 0.35; hpRain = w - lpRain                     // bright hiss
                val rain = hpRain * (0.8 + 0.2 * sin(2 * PI * 0.3 * sec)) + (if (rnd.nextDouble() < 0.0006) rnd.nextGaussian() * 0.8 else 0.0)
                lpSurf += (w - lpSurf) * 0.02                                           // deep rumble, swelling every ~9 s
                val swell = 0.5 + 0.5 * sin(2 * PI * sec / 9.0); val surf = lpSurf * 4 * swell * swell
                val cut = 0.01 + 0.03 * (0.5 + 0.5 * sin(2 * PI * sec / 13.0))         // wind: slowly sweeping band
                bpWind1 += (w - bpWind1) * cut; bpWind2 += (bpWind1 - bpWind2) * cut; val wind = (bpWind1 - bpWind2) * 6
                val s = lv[0] * drone * 0.5 + lv[1] * rain + lv[2] * surf + lv[3] * wind
                buf[i] = (kotlin.math.tanh(s) * 26000).toInt().toShort()
            }
        }
    }

    /** Practice plan: bells at start, every [everyMin] minutes, and at the end ([minutes] total). Returns the seconds from start of each bell. */
    fun bellTimes(minutes: Int, everyMin: Int): List<Int> = buildList { add(0); if (everyMin > 0) { var m = everyMin; while (m < minutes) { add(m * 60); m += everyMin } }; add(minutes * 60) }
}
