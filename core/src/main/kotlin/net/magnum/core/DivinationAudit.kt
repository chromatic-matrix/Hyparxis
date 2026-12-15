package net.magnum.core

import java.time.LocalDate
import org.json.JSONObject

/**
 * Keeping score of one's own divination: each saved reading can be given a window (30, 60 or 90 days, or a date) by which it should have
 * shown itself, and at that date a verdict: came true, partly, or did not. The app then reports how often each method has been right.
 * The owner judges; the app only counts. Stored on the phone (prefs "divination_audit"), keyed by the journal entry's id.
 */
object DivinationAudit {
    enum class Verdict(val label: String, val score: Double) { YES("Came true", 1.0), PARTLY("Partly", 0.5), NO("Did not", 0.0) }
    data class Mark(val entryId: Long, val due: LocalDate?, val verdict: Verdict?)
    data class Score(val kind: String, val judged: Int, val yes: Int, val partly: Int, val no: Int, val waiting: Int) {
        /** Share right, counting "partly" as half; null until something has been judged. */
        val accuracy: Double? get() = if (judged == 0) null else (yes + 0.5 * partly) / judged
    }

    fun score(kind: String, marks: List<Mark>): Score = Score(kind, marks.count { it.verdict != null }, marks.count { it.verdict == Verdict.YES },
        marks.count { it.verdict == Verdict.PARTLY }, marks.count { it.verdict == Verdict.NO }, marks.count { it.verdict == null && it.due != null })

    /** Readings whose window has closed and still have no verdict. */
    fun due(marks: List<Mark>, today: LocalDate): List<Mark> = marks.filter { it.verdict == null && it.due != null && !it.due.isAfter(today) }.sortedBy { it.due }

    class Store(ctx: android.content.Context) {
        private val sp = ctx.getSharedPreferences("divination_audit", android.content.Context.MODE_PRIVATE)
        fun get(id: Long): Mark? = sp.getString(id.toString(), null)?.let { s -> runCatching { val o = JSONObject(s)
            Mark(id, o.optString("due").takeIf { it.isNotBlank() }?.let(LocalDate::parse), o.optString("v").takeIf { it.isNotBlank() }?.let(Verdict::valueOf)) }.getOrNull() }
        fun all(): List<Mark> = sp.all.keys.mapNotNull { k -> k.toLongOrNull()?.let { get(it) } }
        fun set(m: Mark) = sp.edit().putString(m.entryId.toString(), JSONObject().put("due", m.due?.toString() ?: "").put("v", m.verdict?.name ?: "").toString()).apply()
        fun remove(id: Long) = sp.edit().remove(id.toString()).apply()
    }
}
