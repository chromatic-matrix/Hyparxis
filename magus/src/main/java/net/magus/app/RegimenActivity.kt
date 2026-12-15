package net.magus.app

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.view.ViewGroup
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate

/** Abramelin preparation tracker: today's tasks from the book, checked off and kept on the phone, plus the phase texts. */
class RegimenActivity : Activity() {
    private val gold = Color.rgb(227, 193, 105); private val ink = Color.rgb(236, 233, 245); private val dim = Color.rgb(161, 159, 184)
    private lateinit var col: LinearLayout
    private val prefs by lazy { getSharedPreferences("abramelin", Context.MODE_PRIVATE) }
    private val book by lazy { JSONObject(assets.open("abramelin.json").bufferedReader().readText()) }

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 36, 36, 60) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.rgb(8, 8, 15)); addView(col) })
        render()
    }

    private fun tv(s: String, size: Float = 14f, color: Int = ink, bold: Boolean = false) = TextView(this).apply {
        this.text = s; textSize = size; setTextColor(color); if (bold) setTypeface(null, Typeface.BOLD); setPadding(0, 8, 0, 4); col.addView(this)
    }

    private fun render() {
        col.removeAllViews()
        tv("Abramelin: the preparation", 22f, gold, true)
        tv("Tasks and texts from ${book.optString("source")}. The dates are the app's arithmetic: a Moon is a lunar month counted from your start.", 12f, dim)
        val startS = prefs.getString("start", null)
        col.addView(Button(this).apply {
            this.text = if (startS == null) "Choose the start date" else "Start: $startS (change)"
            setOnClickListener {
                val d = startS?.let { LocalDate.parse(it) } ?: LocalDate.now()
                DatePickerDialog(this@RegimenActivity, { _, y, m, dd -> prefs.edit().putString("start", LocalDate.of(y, m + 1, dd).toString()).apply(); render() }, d.year, d.monthValue - 1, d.dayOfMonth).show()
            }
        })
        if (startS == null) tv("The book begins on the first morning after Passover or Easter (p. 30). Pick that date, or any date you choose.", 13f, dim)
        else {
            val start = LocalDate.parse(startS); val today = LocalDate.now(Hours.settings(this).zone); val day = Regimen.day(start, today)
            tv("Today · day ${day.dayNumber} · ${day.title}", 17f, gold, true)
            try {
                val s = Hours.settings(this); val hrs = Hours.forDate(today, s)
                tv("Sunrise ${Hours.hm(hrs.hours[0].start, s.zone)} (morning prayer by ${Hours.hm(hrs.hours[0].start.minusSeconds(900), s.zone)}) · sunset ${Hours.hm(hrs.hours[12].start, s.zone)}", 13f, dim)
            } catch (_: Exception) {}
            day.tasks.forEach { t ->
                val key = "$today:${t.key}"
                col.addView(CheckBox(this).apply {
                    this.text = "${t.text}  (p. ${t.page})"; setTextColor(ink); isChecked = prefs.getBoolean(key, false)
                    setOnCheckedChangeListener { _, v -> prefs.edit().putBoolean(key, v).putString("last", Instant.now().toString()).apply() }
                })
            }
            val streak = (0 until 400).takeWhile { i -> val d = today.minusDays(i.toLong() + 1); !d.isBefore(start) &&
                Regimen.day(start, d).tasks.filter { it.key in setOf("morning", "evening", "noon") }.all { prefs.getBoolean("$d:${it.key}", false) } }.count()
            tv("Days in a row with every prayer kept: $streak", 13f, dim)
            day.phase?.let { p -> section(book.getJSONArray("phases").getJSONObject(p - 1)) }
            if (day.ceremonialDay != null) section(if (day.ceremonialDay!! <= 3) book.getJSONObject("invocation") else book.getJSONArray("convocation").getJSONObject(day.ceremonialDay!! - 4))
        }
        tv("Rules of the operation", 17f, gold, true)
        val rules = book.getJSONArray("rules"); for (i in 0 until rules.length()) rules.getJSONObject(i).let { tv("• ${it.optString("rule")} (p. ${it.optString("page")})", 13f) }
        tv("Before you begin", 17f, gold, true)
        listOf("oratory", "vestments", "consecration").forEach { section(book.getJSONObject(it)) }
        val q = book.getJSONArray("open_questions")
        if (q.length() > 0) { tv("Where the book disagrees with itself", 15f, gold, true); for (i in 0 until q.length()) tv("• ${q.getString(i)}", 12f, dim) }
    }

    private fun section(r: JSONObject) {
        tv(r.optString("name"), 15f, gold, true)
        listOf("timing", "materials", "preparation").forEach { k -> r.optString(k).takeIf { it.isNotBlank() }?.let { tv("${k.replaceFirstChar { c -> c.uppercase() }}: $it", 13f) } }
        val st = r.optJSONArray("steps"); if (st != null) for (i in 0 until st.length()) tv("${i + 1}. ${st.getString(i)}", 13f)
        tv("Pages ${r.optString("pages")}", 11f, dim)
    }
}
