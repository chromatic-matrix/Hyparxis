package net.magnum.ui

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import net.magnum.core.AstroEngine
import net.magnum.core.AstroToolkit
import net.magnum.core.Natal
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** A daily notification (at the chosen hour) listing the transits that become exact to your natal chart in the next 24 hours. */
object TransitAlerts {
    private const val CH = "transits"; private const val PREFS = "astro_tools"
    fun enabled(ctx: Context) = ctx.getSharedPreferences(PREFS, 0).getBoolean("alerts", false)
    fun hour(ctx: Context) = ctx.getSharedPreferences(PREFS, 0).getInt("alert_hour", 8)
    fun set(ctx: Context, on: Boolean, hour: Int = hour(ctx)) { ctx.getSharedPreferences(PREFS, 0).edit().putBoolean("alerts", on).putInt("alert_hour", hour).apply(); ensure(ctx) }

    private fun pi(ctx: Context) = PendingIntent.getBroadcast(ctx, 7301, Intent(ctx, TransitAlertReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Schedule (or cancel) the next alert. Inexact: Android may deliver it a few minutes late to save battery. */
    fun ensure(ctx: Context) {
        val am = ctx.getSystemService(AlarmManager::class.java); am.cancel(pi(ctx)); if (!enabled(ctx)) return
        val now = ZonedDateTime.now(); var t = now.withHour(hour(ctx)).withMinute(0).withSecond(0).withNano(0); if (!t.isAfter(now)) t = t.plusDays(1)
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.toInstant().toEpochMilli(), pi(ctx))
    }

    /** The lines of today's alert (also shown in the toolkit). */
    fun lines(from: ZonedDateTime): List<String> {
        if (!Natal.isSet) return emptyList()
        val f = DateTimeFormatter.ofPattern("EEE h:mm a")
        return AstroToolkit.exactTransits(Natal.points(AstroEngine()), from, 1).map { "${it.at.format(f)}  ${it.transiting} ${it.aspect} natal ${it.natal}" }
    }

    fun fire(ctx: Context) {
        runCatching { net.magnum.core.Settings.load(ctx)
            val ls = lines(ZonedDateTime.now())
            if (ls.isNotEmpty()) {
                val nm = ctx.getSystemService(NotificationManager::class.java)
                nm.createNotificationChannel(NotificationChannel(CH, "Transit alerts", NotificationManager.IMPORTANCE_DEFAULT).apply { description = "Transits exact to your natal chart in the next day" })
                val n = Notification.Builder(ctx, CH).setSmallIcon(android.R.drawable.ic_popup_reminder).setContentTitle("${ls.size} exact transit${if (ls.size > 1) "s" else ""} today")
                    .setContentText(ls.first()).setStyle(Notification.BigTextStyle().bigText(ls.joinToString("\n"))).setAutoCancel(true).build()
                if (android.os.Build.VERSION.SDK_INT < 33 || ctx.checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) == android.content.pm.PackageManager.PERMISSION_GRANTED) nm.notify(7301, n)
            } }
        ensure(ctx)
    }
}

class TransitAlertReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) { TransitAlerts.ensure(ctx); return }
        val r = goAsync(); Thread { try { TransitAlerts.fire(ctx) } finally { r.finish() } }.start()
    }
}
