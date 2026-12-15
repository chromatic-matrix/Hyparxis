package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.EntropyPool

/**
 * The querent's side of a cast (see core/Casting.kt). A pool lives for one casting screen. While the screen is open the phone's movement in
 * the hand is stirred into it (accelerometer and gyroscope readings, when the phone has them; the readings are only mixed in, never kept).
 */
@Composable
fun rememberPool(): EntropyPool {
    val ctx = LocalContext.current
    val pool = remember { EntropyPool() }
    DisposableEffect(pool) {
        val sm = runCatching { ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager }.getOrNull()
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val v = e.values
                pool.stirMotion(e.timestamp, (v.getOrNull(0) ?: 0f).toRawBits().toLong(), (v.getOrNull(1) ?: 0f).toRawBits().toLong(), (v.getOrNull(2) ?: 0f).toRawBits().toLong())
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        runCatching { listOfNotNull(sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), sm?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)).forEach { sm?.registerListener(listener, it, SensorManager.SENSOR_DELAY_GAME) } }
        onDispose { runCatching { sm?.unregisterListener(listener) } }
    }
    return pool
}

/** Every touch on this area is stirred into the pool as it happens (when, where, how hard), without taking the touch away from what lies under it. */
fun Modifier.stirTouches(pool: EntropyPool): Modifier = pointerInput(pool) {
    awaitPointerEventScope {
        while (true) {
            val e = awaitPointerEvent(PointerEventPass.Initial)
            e.changes.forEach { c -> pool.stir(System.nanoTime(), c.uptimeMillis, c.position.x.toRawBits().toLong(), c.position.y.toRawBits().toLong(), c.pressure.toRawBits().toLong()) }
        }
    }
}

/**
 * The querent's moment. Press and hold while the question is held in mind; the cast happens at the instant of release, and that instant
 * (to the nanosecond) and the length of the hold are stirred in first. A plain click (or a screen reader's activate) does the same.
 */
@Composable
fun HoldToCast(pool: EntropyPool, label: String, modifier: Modifier = Modifier, accent: Color = Gold, size: Dp = 132.dp, enabled: Boolean = true, onCast: () -> Unit) {
    val haptic = LocalHapticFeedback.current
    var held by rememberSaveable { mutableStateOf(false) }
    var fill by remember { mutableFloatStateOf(0f) }
    val cast by rememberUpdatedState(onCast)
    LaunchedEffect(held) {
        if (!held) { fill = 0f; return@LaunchedEffect }
        val t0 = withFrameNanos { it }
        while (held) { val t = withFrameNanos { it }; fill = (((t - t0) / 1e9f) % 4f) / 4f }
    }
    Box(modifier.size(size)
        .semantics(mergeDescendants = true) { role = Role.Button; contentDescription = label; onClick(label) { if (enabled) { pool.stir(System.nanoTime()); cast() }; true } }
        .pointerInput(enabled) {
            if (enabled) detectTapGestures(onPress = {
                val t0 = System.nanoTime(); pool.stir(t0, it.x.toRawBits().toLong(), it.y.toRawBits().toLong()); held = true
                val released = tryAwaitRelease(); held = false
                if (released) { val t1 = System.nanoTime(); pool.stir(t1, t1 - t0); haptic.performHapticFeedback(HapticFeedbackType.LongPress); cast() }
            })
        }, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = this.size.minDimension * 0.045f; val r = this.size.minDimension / 2 - stroke
            drawCircle(accent.copy(alpha = if (enabled) 0.10f else 0.04f), r)
            drawCircle(accent.copy(alpha = if (enabled) 0.55f else 0.2f), r, style = Stroke(stroke * 0.5f))
            if (held) drawArc(accent, -90f, 360f * fill, false, Offset(center.x - r, center.y - r), Size(r * 2, r * 2), style = Stroke(stroke, cap = StrokeCap.Round))
        }
        Text(label, Modifier.padding(18.dp), color = if (enabled) Ink else Dim, fontSize = 13.sp, textAlign = TextAlign.Center, lineHeight = 17.sp)
    }
}

/** What the pool has taken in so far, in plain words: shown on casting screens so the querent can see their own part in it. */
@Composable
fun PoolLine(pool: EntropyPool, tick: Int) {
    Text(tick.let { "Stirred in so far: ${pool.acts} of your touches" + (if (pool.motions > 0) ", ${pool.motions} movements of the phone" else "") + ", and the phone's own generator." },
        fontSize = 12.sp, color = Dim)
}
