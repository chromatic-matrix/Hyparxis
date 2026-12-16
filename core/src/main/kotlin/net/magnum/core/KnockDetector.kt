package net.magnum.core

import kotlin.math.abs
import kotlin.math.sqrt

/**
 * Tells a knock on the table beside a resting phone from the phone being handled: a short jolt that follows a still spell.
 * Pure arithmetic over accelerometer readings (metres per second squared), so it can be tested without a phone.
 * [jolt] is how far the reading must jump from rest; [still] is the wobble still counted as rest; [stillMs] is how long the
 * phone must have lain still first; [gapMs] is the least time between two knocks.
 */
class KnockDetector(private val jolt: Float = 1.4f, private val still: Float = 0.35f, private val stillMs: Long = 350, private val gapMs: Long = 900) {
    private var rest = 0f; private var quietSince = -1L; private var last = Long.MIN_VALUE / 2; private var started = false

    /** Feed one reading; true when this reading is a knock. */
    fun feed(tMs: Long, x: Float, y: Float, z: Float): Boolean {
        val mag = sqrt(x * x + y * y + z * z)
        if (!started) { started = true; rest = mag; quietSince = tMs; return false }
        val d = abs(mag - rest)
        if (d < still) { if (quietSince < 0) quietSince = tMs; rest += (mag - rest) * 0.05f; return false }
        val wasStill = quietSince >= 0 && tMs - quietSince >= stillMs
        quietSince = -1
        val knock = d >= jolt && wasStill && tMs - last >= gapMs
        if (knock) last = tMs
        return knock
    }
}
