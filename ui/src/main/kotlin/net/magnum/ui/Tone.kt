package net.magnum.ui

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import net.magnum.core.CosmicOctave
import kotlin.math.PI
import kotlin.math.sin

/** Plays a soft sine drone (with its octave below) until stopped; fades in and out to avoid clicks. */
private suspend fun drone(hz: Double, volume: Float, running: () -> Boolean) = withContext(Dispatchers.Default) {
    val rate = 44100; val buf = ShortArray(rate / 10)
    val t = AudioTrack.Builder().setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
        .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(rate).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
        .setBufferSizeInBytes(buf.size * 4).setTransferMode(AudioTrack.MODE_STREAM).build()
    var ph1 = 0.0; var ph2 = 0.0; var env = 0.0
    t.play()
    try {
        while (isActive) {
            val target = if (running()) 1.0 else 0.0
            for (i in buf.indices) {
                env += (target - env) * 0.00012
                ph1 += 2 * PI * hz / rate; ph2 += 2 * PI * hz / 2 / rate
                buf[i] = ((0.7 * sin(ph1) + 0.3 * sin(ph2)) * env * volume * 12000).toInt().toShort()
            }
            t.write(buf, 0, buf.size)
            if (target == 0.0 && env < 0.001) break
        }
    } finally { runCatching { t.stop(); t.release() } }
}

/**
 * Planetary tone after Hans Cousto's cosmic octave (core.CosmicOctave): the body's orbital period raised by octaves into
 * hearing range. A mathematical sonification, labelled as such; no claim of effect. The Sun has no orbital period here.
 */
@Composable
fun PlanetTone(body: String) {
    val hz = remember(body) { CosmicOctave.forBody(body) } ?: return
    var on by remember(body) { mutableStateOf(false) }
    var vol by remember { mutableFloatStateOf(0.5f) }
    LaunchedEffect(on, body) { if (on) drone(hz, vol) { on } }
    DisposableEffect(body) { onDispose { on = false } }
    Column(Modifier.padding(vertical = 4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Tone of $body: %.2f Hz".format(hz), color = Gold, fontFamily = TitleFont, fontSize = 13.sp, modifier = Modifier.weight(1f))
            FilledTonalButton({ on = !on }) { Text(if (on) "■ Stop" else "▶ Play") }
        }
        if (on) Slider(vol, { vol = it }, valueRange = 0.1f..1f)
        Text("Cousto's cosmic octave: orbital period doubled into hearing range. A mathematical sonification, not the planet's sound.", fontSize = 12.sp, color = Dim)
    }
}
