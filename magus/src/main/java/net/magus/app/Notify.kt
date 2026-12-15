package net.magus.app

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.app.Notification
import android.os.Build
import java.time.Instant

object Notify {
    const val CH_HOURS = "hours"
    fun channels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_HOURS, "Planetary hours", NotificationManager.IMPORTANCE_DEFAULT).apply {
            description = "A chime at the start of each planetary hour"
        })
    }

    fun schedule(ctx: Context) {
        val s = Hours.settings(ctx)
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = PendingIntent.getBroadcast(ctx, 1, Intent(ctx, HourReceiver::class.java), PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        am.cancel(pi)
        val at = Hours.nextBoundary(Instant.now(), s).toEpochMilli()
        val exactOk = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
        if (exactOk) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi) else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        updateWidgets(ctx)
    }

    fun fire(ctx: Context) {
        runCatching { net.magnum.core.Settings.load(ctx); net.magnum.ui.LockHour.post(ctx) }   // the pinned lock-screen hour, when chosen
        val s = Hours.settings(ctx)
        val now = Instant.now()
        val (day, i) = Hours.at(now, s)
        val h = day.hours[i]
        if (s.enabled && (!s.freeOnly || Hours.isFree(h.start, s))) {
            val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
            val n = Notification.Builder(ctx, CH_HOURS)
                .setSmallIcon(android.R.drawable.ic_menu_recent_history)
                .setContentTitle("${Hours.GL[h.planet]} ${h.planet} hour until ${Hours.hm(h.end, s.zone)}")
                .setContentText("Good for: ${Hours.USE[h.planet]}. Vibrate ${Hours.NAME[h.planet]}.")
                .setContentIntent(open).setAutoCancel(true).build()
            ctx.getSystemService(NotificationManager::class.java).notify(100, n)
        }
        schedule(ctx)
    }

    fun updateWidgets(ctx: Context) {
        val mgr = AppWidgetManager.getInstance(ctx)
        val ids = mgr.getAppWidgetIds(ComponentName(ctx, HourWidget::class.java))
        if (ids.isNotEmpty()) HourWidget.render(ctx, mgr, ids)
        runCatching { BriefWidget.refresh(ctx) }
    }
}
