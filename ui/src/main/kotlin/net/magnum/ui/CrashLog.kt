package net.magnum.ui

import android.app.Application
import android.content.Context
import android.os.Build
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.sp
import java.io.File

/**
 * Keeps the last crash on the phone (added 1 Dec 2026 after the owner reported Magus closing and there was no way to see why).
 * Any uncaught error is written to files/last_crash.txt with the app version and Android version, then the system handles the crash as usual.
 * On the next start the home screen shows the report with Copy and Dismiss. Nothing is sent anywhere.
 */
object CrashLog {
    private const val FILE = "last_crash.txt"

    internal class Handler(private val app: Context, private val prev: Thread.UncaughtExceptionHandler?) : Thread.UncaughtExceptionHandler {
        override fun uncaughtException(t: Thread, e: Throwable) {
            if (survivable(t === android.os.Looper.getMainLooper().thread, e)) { note(app, e, "camera closing on a background thread (${t.name})"); return }
            runCatching { save(app, e, t.name) }
            System.err.println("CrashLog: uncaught on thread ${t.name}: " + e.stackTraceToString().take(6000))
            // On Android the system's own handler is always there and ends the process as usual. With none (plain JVM tests) the thread just ends.
            prev?.uncaughtException(t, e)
        }
    }

    /** A fault the app can outlive: the AR library stopping a camera session that the system has already closed, on one of its own background threads (seen 18 Dec 2026, two minutes after leaving Full AR). The thread ends; nothing of the app's own state is involved. Never true on the main thread. */
    fun survivable(onMainThread: Boolean, e: Throwable): Boolean = !onMainThread && e is IllegalStateException &&
        (e.message ?: "").contains("Session has been closed") && e.stackTrace.any { it.className.contains("CameraCaptureSessionImpl") }

    fun install(ctx: Context) {
        val prev = Thread.getDefaultUncaughtExceptionHandler()
        if (prev !is Handler) Thread.setDefaultUncaughtExceptionHandler(Handler(ctx.applicationContext, prev))
    }

    fun save(ctx: Context, e: Throwable, thread: String = "main") {
        val v = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?"
        val head = "${ctx.packageName} $v · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · ${Build.MANUFACTURER} ${Build.MODEL}\n" +
            "${java.time.ZonedDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm xxx"))} · thread $thread\n\n"
        val text = head + e.stackTraceToString().take(14000)
        File(ctx.filesDir, FILE).writeText(text); keep(ctx, text)
    }

    /** For widget, alarm and other background work: the fault is kept for the owner to see, and the app keeps running. */
    fun note(ctx: Context, e: Throwable, where: String) { runCatching { save(ctx, e, "background task, app kept running: $where") }; System.err.println("CrashLog: $where failed: $e") }
    inline fun guard(ctx: Context, where: String, block: () -> Unit) { try { block() } catch (e: Throwable) { note(ctx, e, where) } }

    fun read(ctx: Context): String? = runCatching { File(ctx.filesDir, FILE).takeIf { it.exists() && it.length() > 0 }?.readText() }.getOrNull()
    fun clear(ctx: Context) { runCatching { File(ctx.filesDir, FILE).delete() } }

    // Every report is also kept in a short history, so a second fault no longer wipes out the first (the last fifteen are kept).
    private const val HIST = "fault_history.txt"
    private const val SEP = "\n=====8<===== next report =====\n"
    private fun keep(ctx: Context, text: String) { runCatching { val f = File(ctx.filesDir, HIST); f.writeText((history(ctx) + text).takeLast(15).joinToString(SEP)) } }
    fun history(ctx: Context): List<String> = runCatching { File(ctx.filesDir, HIST).takeIf { it.exists() }?.readText()?.split(SEP)?.filter { it.isNotBlank() } }.getOrNull() ?: emptyList()
    fun clearHistory(ctx: Context) { runCatching { File(ctx.filesDir, HIST).delete() } }
}

/** Application class of all three apps: installs the crash log before any screen, widget or alarm runs. */
class MagnumApp : Application() {
    override fun onCreate() { super.onCreate(); CrashLog.install(this)
        AppInfo.version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: "" }
}

/** The installed app's version name (read at runtime, so library code shared by several apps reports the right one). */
object AppInfo { @Volatile var version: String = "" }

/** Shown at the top of each app's home when the previous run ended in a crash. */
@Composable
fun CrashNotice() {
    val ctx = LocalContext.current
    var report by remember { mutableStateOf(CrashLog.read(ctx)) }
    report?.let { r ->
        Section(if ("background task, app kept running" in r.lineSequence().take(2).joinToString()) "A background task failed (the app kept running)" else "The app closed unexpectedly last time", Warn) {
            Text("The report below stays on your phone. Copy it and paste it to Claude so the exact fault can be fixed.", fontSize = 12.sp, color = Dim)
            Text(r.lineSequence().filter { it.isNotBlank() }.take(5).joinToString("\n") { it.take(160) }, fontSize = 12.sp, fontFamily = FontFamily.Monospace, color = Ink)
            Row { TextButton({ copyText(ctx, "Crash report", r) }) { Text("Copy report") }; TextButton({ CrashLog.clear(ctx); report = null }) { Text("Dismiss") }
                CrashLog.history(ctx).let { h -> if (h.size > 1) TextButton({ copyText(ctx, "Fault reports", h.joinToString("\n\n==========\n\n")) }) { Text("Copy all ${h.size}") } } }
        }
    }
}
