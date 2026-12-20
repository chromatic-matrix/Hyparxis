package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.MediaPlayer
import android.media.MediaRecorder
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.magnum.core.AudioSynth
import java.io.File

private fun track(bytes: Int, stream: Boolean) = AudioTrack.Builder()
    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build())
    .setAudioFormat(AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT).setSampleRate(AudioSynth.RATE).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build())
    .setBufferSizeInBytes(bytes).setTransferMode(if (stream) AudioTrack.MODE_STREAM else AudioTrack.MODE_STATIC).build()

/** Strike the bell once (plays to the end in the background). */
suspend fun strikeBell(hz: Double, volume: Double) = withContext(Dispatchers.Default) {
    val s = AudioSynth.bell(hz, 6.0, volume); val t = track(s.size * 2, false); t.write(s, 0, s.size); t.play()
    delay(6200); runCatching { t.release() }
}

/** Audio studio: practice timer with bells, live soundscapes, and your own pronunciation recordings. Everything is made or kept on the phone. */
@Composable
fun AudioStudioScreen(accent: Color, onBack: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    Column(Modifier.fillMaxSize()) {
        TopBar("Audio studio", "Practice bells · soundscapes · your recordings", accent, onBack)
        TabRow(tab, containerColor = Color.Transparent) { listOf("Practice timer", "Soundscapes", "Recordings").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t, fontSize = 12.sp) }) } }
        when (tab) { 0 -> PracticeTimer(accent); 1 -> Soundscapes(accent); else -> Recordings(accent) }
    }
}

private val BELL_NOTES = listOf("Low (C3)" to 130.81, "Middle (G3)" to 196.0, "High (C4)" to 261.63)

@Composable
private fun PracticeTimer(accent: Color) {
    var minutes by remember { mutableIntStateOf(20) }; var every by remember { mutableIntStateOf(5) }; var note by remember { mutableIntStateOf(1) }
    var vol by remember { mutableFloatStateOf(0.7f) }; var running by rememberSaveable { mutableStateOf(false) }; var left by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope(); val view = LocalView.current
    DisposableEffect(running) { view.keepScreenOn = running; onDispose { view.keepScreenOn = false } }
    LaunchedEffect(running) { if (!running) return@LaunchedEffect
        val plan = AudioSynth.bellTimes(minutes, every); val start = System.currentTimeMillis(); var next = 0
        while (isActive && next < plan.size) { val el = ((System.currentTimeMillis() - start) / 1000).toInt(); left = minutes * 60 - el
            if (el >= plan[next]) { val last = next == plan.size - 1; scope.launch { strikeBell(BELL_NOTES[note].second, vol.toDouble()); if (last) { delay(1500); strikeBell(BELL_NOTES[note].second, vol.toDouble()) } }; next++ }
            delay(250) }
        running = false }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), state = net.magnum.ui.rememberKeptListState()) {
        item { Text(if (running) "%d:%02d".format(left / 60, left % 60) else "$minutes minutes", fontSize = 44.sp, color = accent, modifier = Modifier.padding(vertical = 12.dp)) }
        if (!running) item {
            Text("Length: $minutes min"); Slider(minutes.toFloat(), { minutes = it.toInt() }, valueRange = 1f..90f)
            Text(if (every == 0) "No interval bells" else "A bell every $every min"); Slider(every.toFloat(), { every = it.toInt() }, valueRange = 0f..30f)
            Row { BELL_NOTES.forEachIndexed { i, (l, _) -> FilterChip(note == i, { note = i }, { Text(l) }, Modifier.padding(2.dp)) } }
            Text("Volume"); Slider(vol, { vol = it })
            Row { TextButton({ scope.launch { strikeBell(BELL_NOTES[note].second, vol.toDouble()) } }) { Text("Hear the bell") } } }
        item { Button({ running = !running }, Modifier.padding(vertical = 8.dp)) { Text(if (running) "Stop" else "Begin") }
            Text("One bell to begin, one at each interval, two to end. The screen stays on while the timer runs.", fontSize = 12.sp, color = Dim) }
    }
}

@Composable
private fun Soundscapes(accent: Color) {
    var mix by remember { mutableStateOf(AudioSynth.Mix(drone = 0.4f, rain = 0.5f)) }; var on by rememberSaveable { mutableStateOf(false) }
    val cur = rememberUpdatedState(mix)
    LaunchedEffect(on) { if (!on) return@LaunchedEffect
        withContext(Dispatchers.Default) { val buf = ShortArray(AudioSynth.RATE / 10); val t = track(buf.size * 4, true); val sc = AudioSynth.Scape(); t.play()
            try { while (isActive) { sc.fill(buf, cur.value); t.write(buf, 0, buf.size) } } finally { runCatching { t.stop(); t.release() } } } }
    DisposableEffect(Unit) { onDispose { on = false } }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), state = net.magnum.ui.rememberKeptListState()) {
        item { Button({ on = !on }, Modifier.padding(vertical = 10.dp)) { Text(if (on) "■ Stop" else "▶ Play") } }
        item {
            Text("Temple drone"); Slider(mix.drone, { mix = mix.copy(drone = it) })
            Text("Drone pitch %.0f Hz".format(mix.droneHz), fontSize = 12.sp, color = Dim); Slider(mix.droneHz.toFloat(), { mix = mix.copy(droneHz = it.toDouble()) }, valueRange = 55f..220f)
            Text("Rain"); Slider(mix.rain, { mix = mix.copy(rain = it) })
            Text("Surf"); Slider(mix.surf, { mix = mix.copy(surf = it) })
            Text("Wind"); Slider(mix.wind, { mix = mix.copy(wind = it) })
            Text("Made live on the phone from tones and filtered noise; move the sliders while it plays.", fontSize = 12.sp, color = Dim) }
    }
}

/** Your own voice: record a word or a call to compare with later, kept in the app's private storage. */
@Composable
private fun Recordings(accent: Color) {
    val ctx = LocalContext.current; val dir = remember { File(ctx.filesDir, "recordings").apply { mkdirs() } }
    var files by remember { mutableStateOf(dir.listFiles()?.filter { !it.name.endsWith(".undo") }?.sortedByDescending { it.lastModified() } ?: emptyList()) }
    var label by rememberSaveable { mutableStateOf("") }; var rec by remember { mutableStateOf<MediaRecorder?>(null) }; var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var granted by remember { mutableStateOf(ctx.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == android.content.pm.PackageManager.PERMISSION_GRANTED) }
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { granted = it }
    DisposableEffect(Unit) { onDispose { runCatching { rec?.stop() }; rec?.release(); player?.release() } }
    fun refresh() { files = dir.listFiles()?.filter { !it.name.endsWith(".undo") }?.sortedByDescending { it.lastModified() } ?: emptyList() }
    LazyColumn(Modifier.fillMaxSize().padding(horizontal = 16.dp), state = net.magnum.ui.rememberKeptListState()) {
        item { OutlinedTextField(label, { label = it }, Modifier.fillMaxWidth(), label = { Text("What you will say (e.g. a divine name, a call)") }, singleLine = true)
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (!granted) Button({ ask.launch(android.Manifest.permission.RECORD_AUDIO) }) { Text("Allow the microphone") }
                else if (rec == null) Button({ val name = (label.ifBlank { "Recording" }).replace(Regex("[^\\p{L}\\p{N} _-]"), "").take(40) + " " + java.time.LocalDateTime.now().toString().take(16).replace(':', '-') + ".m4a"
                    val r = MediaRecorder(ctx).apply { setAudioSource(MediaRecorder.AudioSource.MIC); setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                        setAudioSamplingRate(44100); setAudioEncodingBitRate(96000); setOutputFile(File(dir, name).absolutePath); prepare(); start() }; rec = r }) { Text("● Record") }
                else Button({ runCatching { rec?.stop() }; rec?.release(); rec = null; refresh() }) { Text("■ Stop") } }
            Text("Recordings stay in the app's private storage on this phone.", fontSize = 12.sp, color = Dim) }
        if (files.isEmpty()) item { EmptyLine("No recordings yet. Tap Record above to make one.") }
        items(files.size) { i -> val f = files[i]
            Row(verticalAlignment = Alignment.CenterVertically) { Text(f.nameWithoutExtension, Modifier.weight(1f), fontSize = 13.sp)
                TextButton({ player?.release(); player = MediaPlayer().apply { setDataSource(f.absolutePath); prepare(); start() } }) { Text("▶") }
                TextButton({ val bin = java.io.File(f.path + ".undo"); bin.delete(); f.renameTo(bin); refresh(); UndoState.offer(expire = { bin.delete() }) { bin.renameTo(f); refresh() } }) { Text("Delete") } } }
    }
}
