package net.magnum.ui

import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import net.magnum.core.PracticeVoice
import java.io.File

/** Where the owner's Daily practice recordings live: practice_voice/<item id>.m4a in the app's private files. They never leave the phone. */
object PracticeVoiceFiles {
    /** Changes when a recording is made or deleted, so the sets look again. */
    val tick = mutableIntStateOf(0)
    fun dir(ctx: Context) = File(ctx.filesDir, PracticeVoice.DIR)
    fun file(ctx: Context, itemId: String) = File(dir(ctx), PracticeVoice.fileName(itemId))
    fun has(ctx: Context, itemId: String) = file(ctx, itemId).let { it.isFile && it.length() > 0 }
    fun recorded(ctx: Context, ids: Collection<String>): Set<String> = ids.filter { has(ctx, it) }.toSet()
    @Suppress("DEPRECATION")
    fun recorder(ctx: Context): MediaRecorder = if (Build.VERSION.SDK_INT >= 31) MediaRecorder(ctx) else MediaRecorder()
}

const val VOICE_PRIVACY = "Your recordings stay on this phone; they are never sent anywhere."

/** "Record this in my voice" on an item: record, play, record again, delete. Nothing happens until the owner taps; the microphone is asked
 *  for at the first tap only. */
@Composable
fun MyVoiceSection(itemId: String, accent: Color) {
    val ctx = LocalContext.current
    val file = remember(itemId) { PracticeVoiceFiles.file(ctx, itemId) }
    val part = remember(itemId) { File(file.parentFile, file.name + ".part") }
    var exists by remember(itemId) { mutableStateOf(PracticeVoiceFiles.has(ctx, itemId)) }
    var rec by remember { mutableStateOf<MediaRecorder?>(null) }
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var note by remember { mutableStateOf<String?>(null) }
    var confirmDelete by remember { mutableStateOf(false) }

    fun stopPlaying() { player?.let { runCatching { it.stop() }; it.release() }; player = null }
    fun startRecording() {
        stopPlaying(); note = null
        runCatching {
            file.parentFile?.mkdirs(); part.delete()
            rec = PracticeVoiceFiles.recorder(ctx).apply {
                setAudioSource(MediaRecorder.AudioSource.MIC); setOutputFormat(MediaRecorder.OutputFormat.MPEG_4); setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setAudioSamplingRate(44100); setAudioEncodingBitRate(96000); setOutputFile(part.absolutePath); prepare(); start() }
        }.onFailure { rec?.release(); rec = null; part.delete(); note = "Recording could not start (${it.javaClass.simpleName})." }
    }
    fun stopRecording() {
        val r = rec ?: return; rec = null
        val ok = runCatching { r.stop() }.isSuccess; r.release()
        if (ok && part.length() > 0) { file.delete(); part.renameTo(file); PracticeVoiceFiles.tick.intValue++ }
        else { part.delete(); note = "Too short or nothing heard; the earlier recording, if any, is kept." }
        exists = PracticeVoiceFiles.has(ctx, itemId)
    }
    val ask = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (ok) startRecording() else note = "The microphone was not allowed, so nothing was recorded." }
    DisposableEffect(itemId) { onDispose {
        rec?.let { runCatching { it.stop() }; it.release() }; rec = null; part.delete()
        player?.release(); player = null } }

    Section("Your own voice", accent) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (rec != null) Button({ stopRecording() }, Modifier.padding(2.dp)) { Text("■ Stop recording") }
            else {
                OutlinedButton({
                    if (ctx.checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) startRecording()
                    else ask.launch(android.Manifest.permission.RECORD_AUDIO) }, Modifier.padding(2.dp)) {
                    Text(if (exists) "● Record again" else "● Record this in my voice") }
                if (exists) {
                    if (player == null) OutlinedButton({
                        player = runCatching { MediaPlayer().apply { setDataSource(file.absolutePath)
                            setOnCompletionListener { mp -> mp.release(); if (player === mp) player = null }; prepare(); start() } }
                            .onFailure { note = "This recording could not be played." }.getOrNull() }, Modifier.padding(2.dp)) { Text("▶ Play") }
                    else OutlinedButton({ stopPlaying() }, Modifier.padding(2.dp)) { Text("■ Stop") }
                    TextButton({ stopPlaying(); val bin = java.io.File(file.path + ".undo"); bin.delete(); file.renameTo(bin); exists = false; PracticeVoiceFiles.tick.intValue++
                        UndoState.offer(expire = { bin.delete() }) { if (bin.renameTo(file)) { exists = true; PracticeVoiceFiles.tick.intValue++ } } }, Modifier.padding(2.dp)) { Text("Delete") }
                }
            }
        }
        if (rec != null) Text("Recording… tap Stop when you are done.", color = accent, fontSize = 13.sp)
        note?.let { Text(it, color = Soft, fontSize = 13.sp) }
        Text(VOICE_PRIVACY, color = Dim, fontSize = 12.sp)
    }
    if (confirmDelete) AlertDialog(onDismissRequest = { confirmDelete = false },
        confirmButton = { TextButton({ stopPlaying(); file.delete(); exists = false; confirmDelete = false; PracticeVoiceFiles.tick.intValue++ }) { Text("Delete") } },
        dismissButton = { TextButton({ confirmDelete = false }) { Text("Keep") } },
        title = { Text("Delete your recording?") }, text = { Text("It cannot be brought back.") })
}

/**
 * "Play my recordings" on the Morning and Bedtime sets: shown only when an item of the set has a recording; plays them in set order.
 * Bedtime adds a sleep timer (5, 10, 20, 30 min) whose last 30 s fade out, and an optional loop until the timer ends. The player is
 * stopped and released at the end, on Stop, and when the screen closes.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MyVoiceSetPlayer(setIds: List<String>, bedtime: Boolean, accent: Color) {
    val ctx = LocalContext.current
    val tick by PracticeVoiceFiles.tick
    val queue = remember(setIds, tick) { PracticeVoice.queue(setIds, PracticeVoiceFiles.recorded(ctx, setIds)) }
    if (queue.isEmpty()) return
    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var index by remember { mutableIntStateOf(-1) }
    var timerMin by rememberSaveable { mutableStateOf<Int?>(null) }
    var loop by rememberSaveable { mutableStateOf(false) }
    var timer by remember { mutableStateOf<PracticeVoice.SleepTimer?>(null) }
    var left by remember { mutableLongStateOf(0L) }
    var note by remember { mutableStateOf<String?>(null) }

    fun stop() { player?.let { runCatching { it.stop() }; it.release() }; player = null; index = -1; timer = null }
    fun playAt(i: Int) {
        player?.release(); player = null
        val mp = runCatching { MediaPlayer().apply { setDataSource(PracticeVoiceFiles.file(ctx, queue[i]).absolutePath); prepare() } }.getOrNull()
        if (mp == null) { note = "A recording could not be played; stopped."; stop(); return }
        val v = timer?.volume(SystemClock.elapsedRealtime()) ?: 1f; mp.setVolume(v, v)
        mp.setOnCompletionListener { done ->
            if (player !== done) return@setOnCompletionListener
            val n = PracticeVoice.next(i, queue.size, loop, timer != null)
            if (n == null) stop() else playAt(n) }
        mp.start(); player = mp; index = i
    }
    LaunchedEffect(timer) {
        val t = timer ?: return@LaunchedEffect
        while (true) {
            val now = SystemClock.elapsedRealtime(); left = t.remainingMs(now)
            if (t.expired(now)) { stop(); break }
            val v = t.volume(now); player?.setVolume(v, v)
            delay(250)
        }
    }
    DisposableEffect(Unit) { onDispose { player?.let { runCatching { it.stop() }; it.release() }; player = null } }
    LaunchedEffect(queue) { if (index >= queue.size) stop() }

    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
        Text("Your recordings: ${queue.size} of the ${setIds.size} items in this set", color = Soft, fontSize = 13.sp)
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (index < 0) Button({ note = null; timer = timerMin?.let { PracticeVoice.SleepTimer(it, SystemClock.elapsedRealtime()) }; playAt(0) }, Modifier.padding(2.dp)) { Text("▶ Play my recordings") }
            else Button({ stop() }, Modifier.padding(2.dp)) { Text("■ Stop") }
            if (index >= 0) Text("Playing ${index + 1} of ${queue.size}" + (if (timer != null) " · ${PracticeVoice.clock(left)} left" else ""), color = accent, fontSize = 13.sp,
                modifier = Modifier.padding(start = 8.dp))
        }
        if (bedtime) {
            Text("Sleep timer (the sound fades over the last 30 seconds, then stops)", color = Soft, fontSize = 13.sp, modifier = Modifier.padding(top = 4.dp))
            FlowRow {
                FilterChip(timerMin == null, { timerMin = null; if (index >= 0) timer = null }, { Text("Off") }, Modifier.padding(2.dp))
                PracticeVoice.TIMER_MINUTES.forEach { m -> FilterChip(timerMin == m, { timerMin = m; if (index >= 0) timer = PracticeVoice.SleepTimer(m, SystemClock.elapsedRealtime()) },
                    { Text("$m min") }, Modifier.padding(2.dp)) }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Play again from the start until the timer ends", color = Soft, fontSize = 13.sp, modifier = Modifier.weight(1f))
                Switch(loop, { loop = it }, enabled = timerMin != null)
            }
        }
        note?.let { Text(it, color = Soft, fontSize = 13.sp) }
        Text(VOICE_PRIVACY, color = Dim, fontSize = 12.sp)
    }
}
