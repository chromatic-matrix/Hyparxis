package net.magnum.ui

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import net.magnum.core.AstroEngine
import net.magnum.core.Settings
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** The current planetary hour on the lock screen and always-on display (owner choice P1): a silent, pinned notification,
 *  refreshed at every hour by the Magus hour alarm. Off unless chosen in Settings. */
object LockHour {
    private const val CH = "lock_hour"; private const val ID = 4242
    private val GL = mapOf("Sun" to "☉", "Moon" to "☽", "Mercury" to "☿", "Venus" to "♀", "Mars" to "♂", "Jupiter" to "♃", "Saturn" to "♄")
    fun post(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (!Settings.lockHour) { nm.cancel(ID); return }
        nm.createNotificationChannel(NotificationChannel(CH, "Hour on the lock screen", NotificationManager.IMPORTANCE_LOW).apply {
            description = "The current planetary hour, pinned and silent"; lockscreenVisibility = Notification.VISIBILITY_PUBLIC; setShowBadge(false) })
        val now = ZonedDateTime.now(Settings.current.zone); val eng = AstroEngine(); val h = eng.currentHour(now); val m = eng.moon(now)
        val open = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.let { android.app.PendingIntent.getActivity(ctx, 0, it, android.app.PendingIntent.FLAG_IMMUTABLE) }
        val n = Notification.Builder(ctx, CH).setSmallIcon(android.R.drawable.ic_menu_recent_history)
            .setContentTitle("${GL[h.ruler] ?: ""} Hour of ${h.ruler} until ${h.end.format(DateTimeFormatter.ofPattern("h:mm a"))}")
            .setContentText("Moon in ${m.sign}, ${m.phaseName}" + if (m.voidNow) " · void of course" else "")
            .setOngoing(true).setOnlyAlertOnce(true).setShowWhen(false).setVisibility(Notification.VISIBILITY_PUBLIC).setContentIntent(open).build()
        runCatching { nm.notify(ID, n) }
    }
}
