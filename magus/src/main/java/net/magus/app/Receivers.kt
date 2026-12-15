package net.magus.app

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import java.time.Instant

class HourReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) { net.magnum.ui.CrashLog.guard(ctx, "hour notification") { Notify.channels(ctx); Notify.fire(ctx) } }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) { net.magnum.ui.CrashLog.guard(ctx, "alarm scheduling") { Notify.channels(ctx); Notify.schedule(ctx) } }
}

class HourWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) { net.magnum.ui.CrashLog.guard(ctx, "Hour widget") { render(ctx, mgr, ids); Notify.schedule(ctx) } }
    companion object {
        fun render(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
            val v = RemoteViews(ctx.packageName, R.layout.magus_widget_hour)
            try {
                val s = Hours.settings(ctx); val now = Instant.now()
                val (day, i) = Hours.at(now, s); val h = day.hours[i]
                val next = if (i < 23) day.hours[i + 1].planet else Hours.CH[(Hours.CH.indexOf(h.planet) + 1) % 7]
                val m = Hours.moon(now, s)
                v.setTextViewText(R.id.w_hour, "${Hours.GL[h.planet]} ${h.planet} hour")
                v.setTextViewText(R.id.w_until, "until ${Hours.hm(h.end, s.zone)} · next ${Hours.GL[next]} $next · ${Hours.USE[h.planet]}")
                v.setTextViewText(R.id.w_day, "${Hours.GL[day.ruler]} ${Hours.WORD[day.ruler]} · ☽ ${m.phaseName} ${m.illuminatedPercent}% ${m.sign}${if (m.voidNow) " · VOID" else ""}")
                v.setTextViewText(R.id.w_stamp, "computed ${Hours.hm(now, s.zone)}${if (Hours.isFree(now, s)) "" else " · work time"}")
            } catch (e: Exception) {
                // never leave the widget blank or silently stale: say so, and let a tap reopen the app
                v.setTextViewText(R.id.w_hour, "Magus"); v.setTextViewText(R.id.w_until, "Data unavailable. Tap to open.")
                v.setTextViewText(R.id.w_day, ""); v.setTextViewText(R.id.w_stamp, e.javaClass.simpleName)
            }
            val open = PendingIntent.getActivity(ctx, 0, Intent(ctx, MainActivity::class.java).setData(android.net.Uri.parse("magus://clock")),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            v.setOnClickPendingIntent(R.id.w_root, open)
            mgr.updateAppWidget(ids, v)
        }
    }
}
