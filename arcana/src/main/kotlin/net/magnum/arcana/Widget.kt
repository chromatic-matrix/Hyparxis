package net.magnum.arcana

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import net.magnum.core.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Practice-of-the-day widget. Shows the day's source-linked practice and opens it in the grimoire.
 * Refreshed by the system every 30 minutes (platform minimum), on boot, and on clock or time-zone changes.
 */
class PracticeWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val pr: PendingResult? = goAsync()
        Thread { try { net.magnum.ui.CrashLog.guard(ctx, "Practice widget") { render(ctx.applicationContext) } } finally { pr?.finish() } }.start()
    }
    companion object {
        fun render(ctx: Context) {
            Settings.load(ctx)
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, PracticeWidget::class.java))
            if (ids.isEmpty()) return
            val v = RemoteViews(ctx.packageName, R.layout.arcana_widget_daily)
            var link = "arcana://today"
            try {
                val eng = AstroEngine(); val now = ZonedDateTime.now(eng.place.zone); val core = CoreDb.get(ctx)
                val c = CodexBuilder.build(eng, core, now); val p = c.practiceRef(core)
                v.setTextViewText(R.id.w_title, p?.title ?: "No practice selected")
                v.setTextViewText(R.id.w_line1, "Day of ${c.dayRuler} · ${c.currentHour.ruler} hour · Moon ${c.moon.phaseMode.lowercase()}")
                v.setTextViewText(R.id.w_line2, p?.let { "Source ${it.sourceId ?: "not recorded"} · ${it.completeness}" } ?: "")
                v.setTextViewText(R.id.w_stamp, "computed ${now.format(DateTimeFormatter.ofPattern("h:mm a"))} · tap to open")
                p?.deepLink?.let { link = it }
            } catch (e: Exception) {
                v.setTextViewText(R.id.w_title, "Arcana Magnum"); v.setTextViewText(R.id.w_line1, "Data unavailable. Tap to open.")
                v.setTextViewText(R.id.w_line2, ""); v.setTextViewText(R.id.w_stamp, e.javaClass.simpleName)
            }
            val open = PendingIntent.getActivity(ctx, 11, Intent(Intent.ACTION_VIEW, Uri.parse(link)).setPackage(ctx.packageName),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            v.setOnClickPendingIntent(R.id.w_root, open)
            mgr.updateAppWidget(ids, v)
        }
    }
}

class RefreshReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val pr: PendingResult? = goAsync()
        Thread { try { net.magnum.ui.CrashLog.guard(ctx, "Practice widget refresh") { PracticeWidget.render(ctx.applicationContext) } } finally { pr?.finish() } }.start()
    }
}
