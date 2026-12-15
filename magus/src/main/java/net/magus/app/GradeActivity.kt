package net.magus.app

import android.app.Activity
import android.app.DatePickerDialog
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.widget.Button
import android.widget.CheckBox
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONObject
import java.time.LocalDate

/**
 * Golden Dawn self-initiation tracker (Cicero, Self-Initiation into the Golden Dawn Tradition, mined record GDQ-0354).
 * Your current grade and when you entered it; time in grade against the book's minimum; the grade's rituals and practices
 * to tick off each day you do them, with a running count; the grade's lectures, exams, names and assignments.
 */
class GradeActivity : Activity() {
    private val gold = Color.rgb(227, 193, 105); private val ink = Color.rgb(236, 233, 245); private val dim = Color.rgb(161, 159, 184)
    private lateinit var col: LinearLayout
    // Same tracker runs Cicero's GD grades (default) or Thorsson's Nine Doors (intent extra "book" = "ninedoors")
    private val which by lazy { intent?.getStringExtra("book") ?: "cicero" }
    private val prefs by lazy { getSharedPreferences(which, Context.MODE_PRIVATE) }
    private val book by lazy { JSONObject(assets.open("$which.json").bufferedReader().readText()) }
    private var showing: Int? = null

    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; setPadding(36, 36, 36, 60) }
        setContentView(ScrollView(this).apply { setBackgroundColor(Color.rgb(8, 8, 15)); addView(col) })
        render()
    }

    private fun tv(s: String, size: Float = 14f, color: Int = ink, bold: Boolean = false) = TextView(this).apply {
        text = s; textSize = size; setTextColor(color); if (bold) setTypeface(null, Typeface.BOLD); setPadding(0, 8, 0, 4); col.addView(this)
    }
    private fun button(label: String, onClick: () -> Unit) = col.addView(Button(this).apply { text = label; setOnClickListener { onClick() } })

    private fun render() {
        col.removeAllViews()
        val grades = book.getJSONArray("grades")
        val cur = prefs.getInt("grade", 0).coerceIn(0, grades.length() - 1)
        val idx = showing ?: cur
        val g = grades.getJSONObject(idx)
        val today = LocalDate.now(Hours.settings(this).zone)
        tv((if (which == "ninedoors") "Nine Doors of Midgard: " else "Self-initiation: ") + g.getString("title"), 22f, gold, true)
        tv("${book.optString("source")}. ${book.optString("note")}", 11f, dim)
        if (idx == cur) {
            val startS = prefs.getString("start$cur", null)
            button(if (startS == null) "When did you begin this grade?" else "Began $startS (change)") {
                val d = startS?.let { LocalDate.parse(it) } ?: today
                DatePickerDialog(this, { _, y, m, dd -> prefs.edit().putString("start$cur", LocalDate.of(y, m + 1, dd).toString()).apply(); render() }, d.year, d.monthValue - 1, d.dayOfMonth).show()
            }
            if (startS != null) {
                if (g.has("days")) {   // Nine Doors: lengths in days
                    val done = java.time.temporal.ChronoUnit.DAYS.between(LocalDate.parse(startS), today)
                    val need = if (g.isNull("days")) null else g.getInt("days")
                    tv("Day ${done + 1} of this door. Book's length: ${g.optString("duration")} (pp. ${g.optString("duration_page")}).", 14f)
                    need?.let { tv(if (done >= it) "The door's time has run. Thorsson also asks for its work and records to be complete." else "Door's time completes on ${LocalDate.parse(startS).plusDays(it.toLong())}.", 13f, if (done >= it) gold else dim) }
                } else {
                val p = Curriculum.progress(LocalDate.parse(startS), today, if (g.isNull("months")) null else g.getInt("months"))
                tv("${p.monthsDone} months (${p.daysDone} days) in grade. Book's guidance: ${g.optString("duration")} (p. ${g.optString("duration_page")}).", 14f)
                p.eligibleOn?.let { tv(if (p.ready) "The minimum time has passed. The book also asks for the grade's work and exam to be complete." else "Minimum time reached on $it.", 13f, if (p.ready) gold else dim) }
                }
            }
            if (cur < grades.length() - 1) button("I have taken the next grade: ${grades.getJSONObject(cur + 1).getString("title")}") {
                prefs.edit().putInt("grade", cur + 1).putString("start${cur + 1}", today.toString()).apply(); showing = null; render()
            }
        } else tv("Viewing another grade. Your current grade: ${grades.getJSONObject(cur).getString("title")}.", 13f, dim)
        val nav = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        for (i in 0 until grades.length()) nav.addView(Button(this).apply {
            text = grades.getJSONObject(i).getString("id").let { if (which == "ninedoors") it.removePrefix("Door ") else it.take(5) }; textSize = 10f; setOnClickListener { showing = i; render() }
        })
        col.addView(nav)

        tv("Work of the grade · tick what you did today", 17f, gold, true)
        val items = g.getJSONArray("items")
        for (i in 0 until items.length()) {
            val it = items.getJSONObject(i); val id = "${g.getString("id")}:${it.getString("name")}"
            val count = prefs.getInt("n:$id", 0)
            col.addView(CheckBox(this).apply {
                text = "${it.getString("name")}  (${it.getString("kind")}, p. ${it.optString("pages")})${if (count > 0) " · done $count×" else ""}"
                setTextColor(ink); isChecked = prefs.getBoolean("$today:$id", false)
                setOnCheckedChangeListener { _, v ->
                    prefs.edit().putBoolean("$today:$id", v).putInt("n:$id", (prefs.getInt("n:$id", 0) + if (v) 1 else -1).coerceAtLeast(0)).apply(); render()
                }
            })
            if (it.optString("timing").isNotBlank()) tv("   ${it.optString("timing")}", 12f, dim)
            val st = it.optJSONArray("steps")
            if (st != null && st.length() > 0) {
                val open = prefs.getBoolean("open:$id", false)
                col.addView(Button(this).apply { text = if (open) "Hide steps" else "Show ${st.length()} steps"; textSize = 11f
                    setOnClickListener { prefs.edit().putBoolean("open:$id", !open).apply(); render() } })
                if (open) for (k in 0 until st.length()) tv("   ${k + 1}. ${st.getString(k)}", 13f)
            }
        }
        val facts = g.getJSONArray("facts")
        if (facts.length() > 0) {
            tv("Lectures, exams, names and assignments", 17f, gold, true)
            for (i in 0 until facts.length()) facts.getJSONObject(i).let { tv("${it.getString("key").replaceFirstChar { c -> c.uppercase() }}: ${it.getString("value")} (p. ${it.optString("page")})", 13f) }
        }
        val s = book.getJSONArray("safety")
        if (s.length() > 0) { tv("Cautions from the book", 15f, gold, true); for (i in 0 until s.length()) tv("• ${s.getString(i)}", 12f, dim) }
    }
}
