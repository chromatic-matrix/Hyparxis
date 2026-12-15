package net.magus.app

import android.app.Activity
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.SystemClock
import android.widget.Button
import android.widget.CheckBox
import android.widget.Chronometer
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.time.LocalDate

/**
 * Bardon, Initiation into Hermetics: the ten Steps as a trainer (mined record BAR-0004, paraphrased).
 * Time a session, log it, mark an exercise mastered. A Step shows as not yet reached until every exercise of the one before is mastered,
 * following Bardon's rule; you can still read ahead.
 */
class StepsActivity : Activity() {
    private val gold = Color.rgb(227, 193, 105); private val ink = Color.rgb(236, 233, 245); private val dim = Color.rgb(161, 159, 184)
    private lateinit var col: LinearLayout
    private val prefs by lazy { getSharedPreferences("bardon", Context.MODE_PRIVATE) }
    private val book by lazy { JSONObject(assets.open("bardon.json").bufferedReader().readText()) }
    private var showing = -1
    private var running: String? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 36, 36, 60) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.rgb(8, 8, 15)); addView(col) })
        render()
    }
    private fun tv(s: String, size: Float = 14f, color: Int = ink, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color); if (bold) setTypeface(null, Typeface.BOLD); setPadding(0, 8, 0, 4); col.addView(this)
    }
    private fun mastered(id: String) = prefs.getBoolean("m:$id", false)

    private fun render() {
        col.removeAllViews()
        val steps = book.getJSONArray("steps")
        val reached = (0 until steps.length()).firstOrNull { i -> val ex = steps.getJSONObject(i).getJSONArray("exercises"); (0 until ex.length()).any { !mastered(ex.getJSONObject(it).getString("id")) } } ?: (steps.length() - 1)
        val idx = if (showing < 0) reached else showing
        val st = steps.getJSONObject(idx)
        tv("Initiation into Hermetics · Step ${st.getString("step")}", 22f, gold, true)
        tv("${book.optString("source")}. ${book.optString("note")}", 11f, dim)
        tv(book.optString("rule"), 13f, gold)
        tv(if (idx == reached) "This is your current Step." else if (idx > reached) "Not yet reached: master Step ${steps.getJSONObject(reached).getString("step")} first. You can read ahead." else "Completed Step.", 13f, dim)
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (i in 0 until steps.length()) nav.addView(Button(this).apply { text = steps.getJSONObject(i).getString("step"); textSize = 10f; setOnClickListener { showing = i; render() } })
        col.addView(nav)
        val ex = st.getJSONArray("exercises"); var lastPart = ""
        for (i in 0 until ex.length()) {
            val e = ex.getJSONObject(i); val id = e.getString("id")
            if (e.getString("part") != lastPart) { lastPart = e.getString("part"); tv(lastPart.replaceFirstChar { it.uppercase() }, 16f, gold, true) }
            tv("${e.getString("name")} (p. ${e.optString("page")})", 15f, ink, true)
            if (e.optString("duration").isNotBlank()) tv("Time and criterion: ${e.optString("duration")}", 13f, dim)
            val s = e.optJSONArray("steps"); if (s != null) for (k in 0 until s.length()) tv("${k + 1}. ${s.getString(k)}", 13f)
            val n = prefs.getInt("n:$id", 0); val mins = prefs.getInt("min:$id", 0)
            tv("Sessions logged: $n${if (mins > 0) ", $mins minutes in all" else ""}${prefs.getString("last:$id", null)?.let { ", last $it" } ?: ""}", 12f, dim)
            if (running == id) {
                val ch = Chronometer(this).apply { base = prefs.getLong("t0", SystemClock.elapsedRealtime()); setTextColor(gold); textSize = 24f; start() }
                col.addView(ch)
                col.addView(Button(this).apply { text = "Stop and log this session"; setOnClickListener {
                    val m = ((SystemClock.elapsedRealtime() - prefs.getLong("t0", SystemClock.elapsedRealtime())) / 60000).toInt()
                    prefs.edit().putInt("n:$id", n + 1).putInt("min:$id", mins + m).putString("last:$id", LocalDate.now().toString()).apply(); running = null; render() } })
            } else col.addView(Button(this).apply { text = "Start a session"; setOnClickListener {
                prefs.edit().putLong("t0", SystemClock.elapsedRealtime()).apply(); running = id; render() } })
            col.addView(CheckBox(this).apply { text = "Mastered (meets the criterion above)"; setTextColor(ink); isChecked = mastered(id)
                setOnCheckedChangeListener { _, v -> prefs.edit().putBoolean("m:$id", v).apply(); render() } })
        }
        val sf = book.getJSONArray("safety"); tv("Bardon's cautions", 15f, gold, true); for (i in 0 until sf.length()) tv("• ${sf.getString(i)}", 12f, dim)
    }
}
