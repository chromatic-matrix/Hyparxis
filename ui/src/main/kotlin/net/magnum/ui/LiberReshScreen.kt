package net.magnum.ui

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import net.magnum.core.AstroEngine
import net.magnum.core.LiberResh
import net.magnum.core.Settings
import java.time.Duration
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

object LiberReshState { val open = mutableStateOf(false) }

/** Liber Resh: the four stations of the Sun today with times, a countdown to the next, the words and the god-form of each, and the reminders. */
@Composable
fun LiberReshScreen(accent: Color, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var now by remember { mutableStateOf(ZonedDateTime.now(Settings.current.zone)) }
    var stations by remember { mutableStateOf<List<LiberResh.Station>?>(null) }; var next by remember { mutableStateOf<LiberResh.Station?>(null) }
    var err by remember { mutableStateOf("") }
    LaunchedEffect(Unit) { val eng = AstroEngine()
        while (true) { now = ZonedDateTime.now(Settings.current.zone)
            if (stations == null || stations!!.first().at.toLocalDate() != now.toLocalDate() || next?.at?.isAfter(now) != true)
                runCatching { withContext(Dispatchers.Default) { LiberResh.stations(eng, now.toLocalDate()) to LiberResh.next(eng, now) } }
                    .onSuccess { stations = it.first; next = it.second; err = "" }.onFailure { err = "The Sun's stations could not be found for this place and date (${it.message})." }
            delay(1000) } }
    var on by remember { mutableStateOf(ReshAlerts.enabled(ctx)) }
    val perm = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { }
    val hm = remember { DateTimeFormatter.ofPattern("h:mm a") }
    LazyColumn(Modifier.fillMaxSize(), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Liber Resh", "The four adorations of the Sun · ${Settings.current.name}", accent, onBack) }
        if (err.isNotBlank()) item { Text(err, Modifier.padding(14.dp), color = Warn, fontSize = 13.sp) }
        next?.let { n -> item { Section("Next: ${n.name}, facing ${n.facing}", accent, Modifier.semantics { contentDescription = "Next station ${n.name}" }) {
            val left = Duration.between(now, n.at).coerceAtLeast(Duration.ZERO)
            Text("%d h %02d min %02d s".format(left.seconds / 3600, left.seconds % 3600 / 60, left.seconds % 60), fontSize = 28.sp, color = accent)
            Text("at ${n.at.format(hm)}${if (n.at.toLocalDate() != now.toLocalDate()) " (" + n.at.format(DateTimeFormatter.ofPattern("EEE d MMM")) + ")" else ""} · adore ${n.adored} · god-form of ${n.godForm}", fontSize = 13.sp, color = Dim)
        } } }
        item { Section("Reminders", accent) {
            Row(verticalAlignment = Alignment.CenterVertically) { Text("Remind me at all four stations each day", Modifier.weight(1f), fontSize = 13.sp)
                Switch(on, { v -> on = v; ReshAlerts.set(ctx, v); if (v && android.os.Build.VERSION.SDK_INT >= 33) perm.launch(android.Manifest.permission.POST_NOTIFICATIONS) },
                    Modifier.semantics { contentDescription = "Liber Resh reminders" }) }
            Text(if (!on) "Off. When on, a notification comes at sunrise, noon, sunset and midnight with the direction to face."
                else if (ReshAlerts.exactAllowed(ctx)) "On: the next reminder is set for the exact moment." else "On. Exact alarms are not allowed for this app, so Android may deliver the reminders a few minutes late.", fontSize = 12.sp, color = Dim)
        } }
        stations?.let { list -> items(list, key = { it.key }) { s -> Section("${s.name} · ${s.at.format(hm)} · face ${s.facing}", if (next?.key == s.key && next?.at == s.at) accent else Soft) {
            KV("Adore", s.adored)
            Text(s.words, fontSize = 15.sp, lineHeight = 22.sp)
            KV("God-form", "${s.godForm} (Savedow)"); KV("Sign", s.sign)
            Text(s.godFormLook, fontSize = 13.sp, color = Dim, lineHeight = 18.sp)
            if (s.note.isNotBlank()) Text(s.note, fontSize = 12.sp, color = Dim)
        } } }
        item { Section("After each station", accent) {
            Text(LiberResh.AFTER, fontSize = 14.sp, lineHeight = 20.sp)
            KV("Sign of Silence", "Harpocrates"); Text(LiberResh.HARPOCRATES, fontSize = 13.sp, color = Dim, lineHeight = 18.sp)
        } }
        item { Column(Modifier.padding(14.dp)) {
            Text("Words: ${LiberResh.SOURCE}. God-forms: Savedow's footnotes; their appearance, his Appendix B, pp. 242-246.", fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
            Text(LiberResh.NOT_GIVEN, fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
            Text("Sunrise and sunset are the Sun's centre with refraction; noon and midnight are the Sun on the meridian, above and below. Place from Settings.", fontSize = 12.sp, color = Dim, lineHeight = 16.sp)
        } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** Four daily reminders (off by default). One alarm is kept for the next station; when it fires it posts and arms the following one. Survives reboot. */
object ReshAlerts {
    private const val CH = "liber_resh"; private const val PREFS = "liber_resh"
    fun enabled(ctx: Context) = ctx.getSharedPreferences(PREFS, 0).getBoolean("on", false)
    fun set(ctx: Context, on: Boolean) { ctx.getSharedPreferences(PREFS, 0).edit().putBoolean("on", on).apply(); ensure(ctx) }
    fun exactAllowed(ctx: Context) = android.os.Build.VERSION.SDK_INT < 31 || ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
    private fun pi(ctx: Context, key: String = "") = PendingIntent.getBroadcast(ctx, 7311, Intent(ctx, ReshAlertReceiver::class.java).putExtra("key", key),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Arm (or cancel) the alarm for the next station after [after]. Exact when the app may; otherwise inexact, as the other alarms of the apps. */
    fun ensure(ctx: Context, after: ZonedDateTime? = null) {
        val am = ctx.getSystemService(AlarmManager::class.java); am.cancel(pi(ctx)); if (!enabled(ctx)) return
        runCatching { Settings.load(ctx); val from = after ?: ZonedDateTime.now(Settings.current.zone)
            val n = LiberResh.next(AstroEngine(), from); val at = n.at.toInstant().toEpochMilli()
            if (exactAllowed(ctx)) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(ctx, n.key)) else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi(ctx, n.key)) }
    }

    fun fire(ctx: Context, key: String) {
        runCatching { Settings.load(ctx)
            if (enabled(ctx)) { val now = ZonedDateTime.now(Settings.current.zone)
                val s = (-1L..0L).flatMap { LiberResh.stations(AstroEngine(), now.toLocalDate().plusDays(it)) }.filter { it.key == key }.minByOrNull { Duration.between(it.at, now).abs() }
                if (s != null) {
                    val nm = ctx.getSystemService(NotificationManager::class.java)
                    nm.createNotificationChannel(NotificationChannel(CH, "Liber Resh", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "The four daily adorations of the Sun" })
                    val open = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.let { PendingIntent.getActivity(ctx, 7311, it, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT) }
                    val first = s.words.substringAfter("loud voice: ").substringBefore(",")
                    val b = Notification.Builder(ctx, CH).setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("Liber Resh · ${s.name}: face ${s.facing}")
                        .setContentText(first).setStyle(Notification.BigTextStyle().bigText("$first …\nGod-form of ${s.godForm}; ${s.sign}.")).setAutoCancel(true)
                    open?.let { b.setContentIntent(it) }
                    if (android.os.Build.VERSION.SDK_INT < 33 || ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) nm.notify(7311, b.build())
                } } }
        ensure(ctx, ZonedDateTime.now(Settings.current.zone).plusMinutes(1))
    }
}

class ReshAlertReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val r = goAsync(); Thread { try { CrashLog.guard(ctx, "Liber Resh reminder") {
            if (intent.action != null) ReshAlerts.ensure(ctx) else ReshAlerts.fire(ctx, intent.getStringExtra("key") ?: "") } } finally { r.finish() } }.start()
    }
}
