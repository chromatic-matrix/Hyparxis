package net.magnum.suite

import android.Manifest
import android.app.ActivityManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.BatteryManager
import android.os.Build
import android.os.PowerManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import net.magnum.ui.*

object DataDeskState { val open = mutableStateOf(false) }

/**
 * One tap looks at everything the AR studio and the reminders depend on, and writes it as one report to copy.
 * It reads settings and lists hardware; it opens no camera, starts no AR session and sends nothing.
 */
object TestBench {
    private fun line(ok: Boolean?, what: String, detail: String) = (when (ok) { true -> "OK     "; false -> "CHECK  "; null -> "       " }) + what + ": " + detail

    fun run(ctx: Context): String = buildString {
        val v = runCatching { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName }.getOrNull() ?: "?"
        appendLine("Hyparxis phone check · app $v · ${java.time.ZonedDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm xxx"))}")
        appendLine(line(null, "Phone", "${Build.MANUFACTURER} ${Build.MODEL} · Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}) · " + (if (Build.VERSION.SDK_INT >= 31) Build.SOC_MODEL else Build.HARDWARE)))
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as PowerManager
        appendLine(line(!pm.isPowerSaveMode, "Power saving", if (pm.isPowerSaveMode) "ON. It slows the camera and sensors; turn it off for AR" else "off"))
        if (Build.VERSION.SDK_INT >= 29) pm.currentThermalStatus.let { appendLine(line(it < 3, "Heat", "thermal status $it of 6" + if (it >= 3) ": the phone is hot and will slow itself" else "")) }
        runCatching { (ctx.getSystemService(Context.BATTERY_SERVICE) as BatteryManager).getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) }.getOrNull()?.takeIf { it in 0..100 }?.let { appendLine(line(it > 20, "Battery", "$it%")) }
        val mi = ActivityManager.MemoryInfo().also { (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) }
        appendLine(line(mi.availMem > 900L * 1048576, "Memory", "${mi.availMem / 1048576} MB free of ${mi.totalMem / 1048576}" + if (mi.lowMemory) " · the system reports low memory" else ""))
        appendLine(line(ctx.dataDir.usableSpace > 500L * 1048576, "Storage", "${ctx.dataDir.usableSpace / 1048576} MB free"))
        runCatching { if (Build.VERSION.SDK_INT >= 30) ctx.display else null }.getOrNull()?.let { d -> appendLine(line(null, "Screen", "%.0f Hz now; modes %s".format(d.refreshRate, d.supportedModes.map { "%.0f".format(it.refreshRate) }.distinct().joinToString("/")))) }
        appendLine(line(null, "Graphics", "OpenGL ES " + (ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).deviceConfigurationInfo.glEsVersion))
        // sensors the two AR engines and the step counter read
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as SensorManager
        listOf(Sensor.TYPE_ROTATION_VECTOR to "Rotation (compass AR)", Sensor.TYPE_MAGNETIC_FIELD to "Magnetometer", Sensor.TYPE_GYROSCOPE to "Gyroscope", Sensor.TYPE_ACCELEROMETER to "Accelerometer",
            Sensor.TYPE_STEP_DETECTOR to "Step detector", Sensor.TYPE_LIGHT to "Light sensor").forEach { (t, n) -> val s = sm.getDefaultSensor(t); appendLine(line(s != null, n, s?.name ?: "not present")) }
        // permissions
        fun has(p: String) = ContextCompat.checkSelfPermission(ctx, p) == PackageManager.PERMISSION_GRANTED
        appendLine(line(has(Manifest.permission.CAMERA), "Camera permission", if (has(Manifest.permission.CAMERA)) "granted" else "not granted: AR cannot see the room"))
        if (Build.VERSION.SDK_INT >= 29) appendLine(line(has(Manifest.permission.ACTIVITY_RECOGNITION), "Step counting permission", if (has(Manifest.permission.ACTIVITY_RECOGNITION)) "granted" else "not granted: use the Step button when walking the Tree"))
        if (Build.VERSION.SDK_INT >= 33) appendLine(line(has(Manifest.permission.POST_NOTIFICATIONS), "Notifications", if (has(Manifest.permission.POST_NOTIFICATIONS)) "allowed" else "not allowed: reminders stay silent"))
        if (Build.VERSION.SDK_INT >= 31) runCatching { (ctx.getSystemService(Context.ALARM_SERVICE) as android.app.AlarmManager).canScheduleExactAlarms() }.getOrNull()?.let { appendLine(line(it, "Exact alarms", if (it) "allowed" else "not allowed: hour and adoration reminders may come late")) }
        // cameras
        runCatching { val cm = ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager
            val backs = cm.cameraIdList.filter { cm.getCameraCharacteristics(it).get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK }
            appendLine(line(backs.isNotEmpty(), "Cameras", "${cm.cameraIdList.size} listed, back: ${backs.joinToString(",")}")) }.onFailure { appendLine(line(false, "Cameras", "could not be listed: ${it.message}")) }
        // ARCore
        // the first answer is often "still checking": ask again for up to two seconds
        val av = runCatching { val apk = com.google.ar.core.ArCoreApk.getInstance(); var a = apk.checkAvailability(ctx); var n = 0; while (a.isTransient && n++ < 10) { Thread.sleep(200); a = apk.checkAvailability(ctx) }; a.name }.getOrElse { "could not be asked: ${it.message}" }
        appendLine(line(av == "SUPPORTED_INSTALLED", "ARCore", "$av · ${ArDiag.arcore(ctx)}"))
        val sp = ctx.getSharedPreferences("ar_studio", Context.MODE_PRIVATE)
        appendLine(line(null, "Full AR set-up", "focus ${sp.getString("lab_focus", "device")}, draw ${sp.getInt("lab_rate", 60)} a second, camera ${sp.getString("lab_camera", "default")}, light ${sp.getString("torch", "auto")}"))
        appendLine(line(null, "Fault reports kept", "${CrashLog.history(ctx).size}"))
        append("Lines marked CHECK are worth a look; the rest is as it should be.")
    }
}

/** Phone check, every fault report in one copy, and the way to the backups. */
@Composable
fun DataDeskScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current; val scope = rememberCoroutineScope()
    var bench by remember { mutableStateOf("") }; var busy by remember { mutableStateOf(false) }; var reports by remember { mutableStateOf(CrashLog.history(ctx)) }; var arLast by remember { mutableStateOf(ArDiag.last(ctx)) }
    Column(Modifier.fillMaxSize().background(Night).verticalScroll(net.magnum.ui.rememberKeptScrollState()).padding(16.dp)) {
        Row { Text("Phone check and fault reports", color = Gold, fontSize = 20.sp, modifier = Modifier.weight(1f)); TextButton(onBack) { Text("Close") } }
        Section("Phone check") {
            Text("Looks at what AR and the reminders depend on: power saving, heat, memory, sensors, permissions, cameras and ARCore. It opens no camera and sends nothing.", fontSize = 13.sp, color = Dim)
            Row { Button({ busy = true; scope.launch { bench = withContext(Dispatchers.Default) { runCatching { TestBench.run(ctx) }.getOrElse { "The check itself failed: $it" } }; busy = false } }, enabled = !busy, modifier = Modifier.padding(2.dp)) { Text(if (busy) "Checking" else "Run the check") }
                if (bench.isNotBlank()) OutlinedButton({ copyText(ctx, "Phone check", bench) }, Modifier.padding(2.dp)) { Text("Copy") } }
            if (bench.isNotBlank()) Text(bench, fontSize = 11.sp, lineHeight = 15.sp, fontFamily = FontFamily.Monospace, color = Ink)
        }
        Section("Fault reports") {
            Text(if (reports.isEmpty()) "None kept. From this version on, every report is kept (the last fifteen), so a second fault no longer wipes out the first." else "${reports.size} kept on this phone, oldest first. Copy them all and paste them into our chat in one message.", fontSize = 13.sp, color = Dim)
            Row { if (reports.isNotEmpty()) Button({ copyText(ctx, "Fault reports", reports.joinToString("\n\n==========\n\n")) }, Modifier.padding(2.dp)) { Text("Copy all ${reports.size}") }
                if (arLast.isNotBlank()) OutlinedButton({ copyText(ctx, "AR report", arLast) }, Modifier.padding(2.dp)) { Text("Copy last AR report") }
                if (reports.isNotEmpty()) TextButton({ CrashLog.clearHistory(ctx); reports = emptyList() }) { Text("Clear") } }
            reports.takeLast(4).reversed().forEach { r -> Text(r.lineSequence().filter { it.isNotBlank() }.take(2).joinToString(" · ") { it.take(110) }, fontSize = 11.sp, fontFamily = FontFamily.Monospace, color = Ink, modifier = Modifier.padding(top = 4.dp)) }
        }
        Section("Your data") {
            Text("Backups are in Settings: an encrypted backup locked with a passphrase (journal, settings, birth profile, your files), and a plain zip of the journal and settings. Restore is beside them. Keep a copy off the phone.", fontSize = 13.sp, color = Dim)
            OutlinedButton({ ArchiveState.room.value = "settings"; SuiteNav.area.value = Area.ARCHIVE; onBack() }, Modifier.padding(2.dp)) { Text("Open Settings") }
        }
    }
}
