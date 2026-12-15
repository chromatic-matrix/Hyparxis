package net.magus.app

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import net.magnum.core.*
import java.time.Instant
import java.time.LocalDate
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

/** Combined daily brief: sky (shared engine), your chart (transits, lord of the year) and your trackers (Abramelin, grades, Bardon). */
object Brief {
    data class Trackers(val abramelin: String?, val grade: String?, val bardon: String?)

    fun trackers(ctx: Context): Trackers {
        val today = LocalDate.now(Hours.settings(ctx).zone)
        val ab = ctx.getSharedPreferences("abramelin", Context.MODE_PRIVATE).getString("start", null)?.let { Regimen.day(LocalDate.parse(it), today).title }
        val g = ctx.getSharedPreferences("cicero", Context.MODE_PRIVATE)
        val grade = runCatching {
            val book = org.json.JSONObject(ctx.assets.open("cicero.json").bufferedReader().readText()).getJSONArray("grades")
            val cur = g.getInt("grade", 0); val start = g.getString("start$cur", null) ?: return@runCatching null
            val gr = book.getJSONObject(cur); val p = Curriculum.progress(LocalDate.parse(start), today, if (gr.isNull("months")) null else gr.getInt("months"))
            "${gr.getString("id")}: ${p.monthsDone} of ${p.minimumMonths ?: "?"} months"
        }.getOrNull()
        val b = ctx.getSharedPreferences("bardon", Context.MODE_PRIVATE)
        val bardon = if (b.all.isEmpty()) null else runCatching {
            val steps = org.json.JSONObject(ctx.assets.open("bardon.json").bufferedReader().readText()).getJSONArray("steps")
            val idx = (0 until steps.length()).firstOrNull { i -> val ex = steps.getJSONObject(i).getJSONArray("exercises"); (0 until ex.length()).any { !b.getBoolean("m:" + ex.getJSONObject(it).getString("id"), false) } } ?: (steps.length() - 1)
            "Step ${steps.getJSONObject(idx).getString("step")}"
        }.getOrNull()
        return Trackers(ab, grade, bardon)
    }

    /** Pure: the brief's lines. */
    fun lines(eng: AstroEngine, now: ZonedDateTime, t: Trackers): List<String> {
        val HM = DateTimeFormatter.ofPattern("h:mm a"); val D = DateTimeFormatter.ofPattern("EEE d MMM")
        val date = Daily.planetaryDate(eng, now); val h = eng.currentHour(now); val m = eng.moon(now)
        val nm = eng.nextPhase(now, 0.0); val fm = eng.nextPhase(now, 180.0)
        val next = if (nm.isBefore(fm)) "New Moon ${nm.format(D)}" else "Full Moon ${fm.format(D)}"
        val tr = Natal.transits(eng, now, 2.0).firstOrNull()
        val prof = Hellenistic.profection(Natal.ASC, Natal.BIRTH.toLocalDate(), now.toLocalDate())
        return buildList {
            add("Day of ${eng.dayRuler(date)} · ${h.ruler} hour until ${h.end.format(HM)}")
            add("☽ ${lunationPhase(m.elongation)} phase · ${m.phaseName} ${m.illuminatedPercent}% in ${m.sign}${if (m.voidNow) " · VOID until ${m.void?.end?.format(HM)}" else ""} · next $next")
            add(listOfNotNull(tr?.let { "${it.transiting} ${it.aspect} natal ${it.natal} (%.1f°)".format(it.orb) }, "year lord ${prof.lord}", AgeLords.ptolemy(java.time.Duration.between(Natal.BIRTH, now).toDays() / 365.2422).let { "age of ${it.lord}" }).joinToString(" · "))
            listOfNotNull(t.abramelin?.let { "Abramelin $it" }, t.grade, t.bardon?.let { "Bardon $it" }).takeIf { it.isNotEmpty() }?.let { add(it.joinToString(" · ")) }
        }
    }
}

class BriefWidget : AppWidgetProvider() {
    override fun onUpdate(ctx: Context, mgr: AppWidgetManager, ids: IntArray) { val pr: PendingResult? = goAsync(); Thread { try { net.magnum.ui.CrashLog.guard(ctx, "Brief widget") { render(ctx, mgr, ids) } } finally { pr?.finish() } }.start() }
    companion object {
        fun refresh(ctx: Context) { val mgr = AppWidgetManager.getInstance(ctx); val ids = mgr.getAppWidgetIds(ComponentName(ctx, BriefWidget::class.java)); if (ids.isNotEmpty()) render(ctx, mgr, ids) }
        fun render(ctx: Context, mgr: AppWidgetManager, ids: IntArray) {
            val v = RemoteViews(ctx.packageName, R.layout.widget_brief)
            try {
                val s = Hours.settings(ctx); val eng = Hours.engine(s); val now = ZonedDateTime.now(s.zone)
                val l = Brief.lines(eng, now, Brief.trackers(ctx))
                v.setTextViewText(R.id.b1, l.getOrElse(0) { "" }); v.setTextViewText(R.id.b2, l.getOrElse(1) { "" })
                v.setTextViewText(R.id.b3, l.getOrElse(2) { "" }); v.setTextViewText(R.id.b4, l.getOrElse(3) { "Set up a tracker: Abramelin, Grades or Bardon" })
                v.setTextViewText(R.id.b5, "computed ${Hours.hm(Instant.now(), s.zone)}")
            } catch (e: Exception) { v.setTextViewText(R.id.b1, "Magus daily brief"); v.setTextViewText(R.id.b2, "Data unavailable. Tap to open."); v.setTextViewText(R.id.b5, e.javaClass.simpleName) }
            val open = PendingIntent.getActivity(ctx, 3, Intent(ctx, MainActivity::class.java).setData(android.net.Uri.parse("magus://brief")), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
            v.setOnClickPendingIntent(R.id.b_root, open); mgr.updateAppWidget(ids, v)
        }
    }
}
