package net.magnum.astra

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.RemoteViews
import net.magnum.core.*
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/**
 * Lunar widget: Moon phase and sign, the current planetary hour, and the void-of-course window.
 * Refreshed by the system every 30 minutes (the platform minimum) and by the app's own alarm at every
 * planetary-hour boundary and void-of-course change. Shows the time it was computed, so stale data is visible.
 */
class LunarWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val pr: PendingResult? = goAsync()
        Thread { try { net.magnum.ui.CrashLog.guard(ctx, "widget") { render(ctx.applicationContext) } } finally { pr?.finish() } }.start()
    }
    companion object {
        private val HM = DateTimeFormatter.ofPattern("h:mm a")
        fun render(ctx: Context) {
            Settings.load(ctx)
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, LunarWidget::class.java))
            if (ids.isEmpty()) return
            val v = RemoteViews(ctx.packageName, R.layout.widget_daily)
            try {
                val eng = AstroEngine(); val now = ZonedDateTime.now(eng.place.zone)
                val m = eng.moon(now); val (hour, until, day) = WidgetText.hourLine(eng, now)
                v.setTextViewText(R.id.w_title, "☽ " + WidgetText.moonLine(m))
                v.setTextViewText(R.id.w_line1, "$hour $until")
                v.setTextViewText(R.id.w_line2, listOf(day, WidgetText.voidLine(m)).filter { it.isNotEmpty() }.joinToString(" · "))
                v.setTextViewText(R.id.w_stamp, "computed ${now.format(HM)} · ${eng.place.name}")
            } catch (e: Exception) {
                v.setTextViewText(R.id.w_title, "Astra Operandi"); v.setTextViewText(R.id.w_line1, "Data unavailable. Tap to open.")
                v.setTextViewText(R.id.w_line2, ""); v.setTextViewText(R.id.w_stamp, e.javaClass.simpleName)
            }
            val open = PendingIntent.getActivity(ctx, 10, Intent(Intent.ACTION_VIEW, Uri.parse("astra://moon")).setPackage(ctx.packageName),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            v.setOnClickPendingIntent(R.id.w_root, open)
            mgr.updateAppWidget(ids, v)
        }
    }
}

/**
 * Planetary-hour widget: ruler glyph in its planet colour, ordinal hour of day/night, progress through the hour, time left, next ruler,
 * day ruler, and a receipt line (method, place, time computed). Refreshed at every hour boundary by the app's chime alarm and by the
 * system every 30 minutes; if computation fails it says so instead of showing stale numbers as live. Tap opens Astra at Hours.
 */
class HourWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
        val pr: PendingResult? = goAsync()
        Thread { try { net.magnum.ui.CrashLog.guard(ctx, "widget") { render(ctx.applicationContext) } } finally { pr?.finish() } }.start()
    }
    companion object {
        private val HM = DateTimeFormatter.ofPattern("h:mm a")
        fun render(ctx: Context) {
            Settings.load(ctx)
            val mgr = AppWidgetManager.getInstance(ctx)
            val ids = mgr.getAppWidgetIds(ComponentName(ctx, HourWidget::class.java))
            if (ids.isEmpty()) return
            val v = RemoteViews(ctx.packageName, R.layout.widget_hour)
            try {
                val eng = AstroEngine(); val now = ZonedDateTime.now(eng.place.zone)
                val c = HourCards.of(eng, now)
                val left = java.time.Duration.between(now, c.end).toMinutes()
                v.setTextViewText(R.id.h_glyph, c.glyph); v.setTextColor(R.id.h_glyph, HourCards.COLOR[c.ruler] ?: 0xFFE3C169.toInt())
                v.setTextViewText(R.id.h_title, "Hour of ${c.ruler}")
                v.setTextViewText(R.id.h_line, "${HourCards.ordinal(c.ordinal)} hour of the ${if (c.isDay) "day" else "night"} · ${left} min left · until ${c.end.format(HM)}")
                v.setProgressBar(R.id.h_bar, 1000, (c.fraction * 1000).toInt(), false)
                v.setTextViewText(R.id.h_day, "Next: ${HourCards.GLYPH[c.next]} ${c.next} · Day of ${c.dayRuler}")
                v.setTextViewText(R.id.h_receipt, c.receipt)
                v.setContentDescription(R.id.h_root, "Planetary hour of ${c.ruler}, ${left} minutes left, next ${c.next}")
            } catch (e: Exception) {
                v.setTextViewText(R.id.h_glyph, "?"); v.setTextViewText(R.id.h_title, "Planetary hour unavailable")
                v.setTextViewText(R.id.h_line, "Tap to open Astra and check the location in Settings."); v.setTextViewText(R.id.h_day, "")
                v.setTextViewText(R.id.h_receipt, "not computed: ${e.javaClass.simpleName}")
            }
            val open = PendingIntent.getActivity(ctx, 11, Intent(Intent.ACTION_VIEW, Uri.parse("astra://hours")).setPackage(ctx.packageName),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            v.setOnClickPendingIntent(R.id.h_root, open)
            mgr.updateAppWidget(ids, v)
        }
    }
}
