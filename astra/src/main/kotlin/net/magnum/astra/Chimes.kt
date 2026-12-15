package net.magnum.astra

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import net.magnum.core.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Notifications: planetary-hour chimes, void-of-course start/end, and the 6:00 morning brief.
 * One alarm is kept armed for the next event; when it fires, it posts and re-arms. Survives reboot.
 */
object Chimes {
    private const val CH_HOURS = "hours"; private const val CH_MOON = "moon"; private const val CH_BRIEF = "brief"
    private val HM = DateTimeFormatter.ofPattern("h:mm a")

    fun channels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_HOURS, "Planetary hours", NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(CH_MOON, "Moon: void of course", NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(CH_BRIEF, "Morning brief", NotificationManager.IMPORTANCE_DEFAULT))
    }

    data class Next(val at: ZonedDateTime, val kind: String, val title: String, val text: String, val link: String = "")

    fun nextEvent(ctx: Context, now: ZonedDateTime): Next {
        val eng = AstroEngine()
        val cands = mutableListOf<Next>()
        val h = eng.currentHour(now)
        val hrs = eng.planetaryHours(if (now.isBefore(eng.sunEvent(now.toLocalDate(), true))) now.toLocalDate().minusDays(1) else now.toLocalDate())
        Settings.load(ctx)
        val nxt = hrs.firstOrNull { it.start.isAfter(now) } ?: eng.planetaryHours(now.toLocalDate().plusDays(1)).first()
        if (Settings.chimes && nxt.start != h.start) cands += Next(nxt.start, CH_HOURS, "Hour of ${nxt.ruler}", "${nxt.ruler} hour until ${nxt.end.format(HM)}")
        val v = eng.voidWindow(eng.time(now))
        val vs = if (Settings.modernVoid) v.modernStart else v.start
        if (Settings.voidAlerts && vs.isAfter(now)) cands += Next(vs, CH_MOON, "Moon void of course", "Until ${v.end.format(HM)} (${v.lastAspect ?: "no aspect"}) — no new workings")
        if (Settings.voidAlerts && v.end.isAfter(now)) cands += Next(v.end, CH_MOON, "Moon enters ${v.nextSign}", "Void of course has ended")
        // exact New and Full Moon: open the monthly rite from your books (catalogue RIT-190 / RIT-191)
        val nm = eng.nextPhase(now, 0.0); val fm = eng.nextPhase(now, 180.0)
        if (Settings.phaseAlerts) cands += Next(nm, CH_MOON, "New Moon now", "The exact New Moon. Tap for the New Moon rite from your books.", "astra://ritual/RIT-190")
        if (Settings.phaseAlerts) cands += Next(fm, CH_MOON, "Full Moon now", "The exact Full Moon. Tap for the Full Moon rite from your books.", "astra://ritual/RIT-191")
        var brief = now.toLocalDate().atTime(Settings.briefHour, 0).atZone(now.zone)
        if (!brief.isAfter(now)) brief = brief.plusDays(1)
        cands += Next(brief, CH_BRIEF, "Morning brief", "Open Astra Operandi for today's codex")
        return cands.minBy { it.at }
    }

    fun arm(ctx: Context) {
        Settings.load(ctx)
        val n = nextEvent(ctx, ZonedDateTime.now(Settings.current.zone))
        val i = Intent(ctx, ChimeReceiver::class.java).putExtra("kind", n.kind).putExtra("title", n.title).putExtra("text", n.text).putExtra("link", n.link)
        val pi = PendingIntent.getBroadcast(ctx, 1, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        val am = ctx.getSystemService(AlarmManager::class.java)
        val at = n.at.toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        else am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        LunarWidget.render(ctx); HourWidget.render(ctx)
    }

    fun post(ctx: Context, kind: String, title: String, text: String, link: String = "") {
        val target = if (link.isNotBlank()) Intent(Intent.ACTION_VIEW, android.net.Uri.parse(link)).setPackage(ctx.packageName) else Intent(ctx, MainActivity::class.java)
        val open = PendingIntent.getActivity(ctx, if (link.isNotBlank()) 2 else 0, target, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
        val n = NotificationCompat.Builder(ctx, kind).setSmallIcon(android.R.drawable.star_on).setContentTitle(title).setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text)).setContentIntent(open).setAutoCancel(true).build()
        try { ctx.getSystemService(NotificationManager::class.java).notify(kind.hashCode(), n) } catch (_: SecurityException) {}
    }
}

class ChimeReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val pr: PendingResult? = goAsync()
        Thread {
            try { net.magnum.ui.CrashLog.guard(ctx, "chime or alarm") {
                if (intent.action != null) Chimes.arm(ctx) // boot, clock or time-zone change, alarm permission change: re-arm and refresh the widget
                else {
                    Chimes.post(ctx, intent.getStringExtra("kind") ?: "hours", intent.getStringExtra("title") ?: "", intent.getStringExtra("text") ?: "", intent.getStringExtra("link") ?: "")
                    Chimes.arm(ctx)
                }
            } } finally { pr?.finish() }
        }.start()
    }
}
