package net.magnum.core

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.ZonedDateTime

/** One practice session, stamped with the sky at the moment it was logged. */
data class PracticeEntry(
    val at: ZonedDateTime, val title: String, val riteId: String?, val minutes: Int,
    val dayRuler: String, val hourRuler: String, val moonSign: String, val moonPhase: String, val mansion: Int,
    val moodBefore: Int?, val moodAfter: Int?, val energyBefore: Int?, val energyAfter: Int?,
    val notes: String, val followUp: LocalDate?, val outcome: String,
    /** Staged follow-ups (13 Dec 2026): stage key ("24h", "3d", "7d", "30d") -> what the practitioner noticed by then. */
    val checks: Map<String, String> = emptyMap(),
) {
    /** The staged check-in dates of this working; empty when it was logged without follow-ups. */
    fun stageDates(): List<Pair<String, LocalDate>> = if (followUp == null) emptyList() else PracticeLog.STAGES.map { (k, d) -> k to at.toLocalDate().plusDays(d) }
    /** The earliest stage whose date has come and that is not yet answered. */
    fun nextDueStage(today: LocalDate): String? = stageDates().firstOrNull { (k, d) -> !d.isAfter(today) && checks[k].isNullOrBlank() }?.first
    fun json(): JSONObject = JSONObject().put("at", at.toString()).put("title", title).put("rite", riteId ?: "").put("min", minutes)
        .put("day", dayRuler).put("hour", hourRuler).put("moonSign", moonSign).put("moonPhase", moonPhase).put("mansion", mansion)
        .put("mb", moodBefore ?: -1).put("ma", moodAfter ?: -1).put("eb", energyBefore ?: -1).put("ea", energyAfter ?: -1)
        .put("notes", notes).put("follow", followUp?.toString() ?: "").put("outcome", outcome).put("checks", JSONObject(checks))
    companion object {
        fun of(o: JSONObject) = PracticeEntry(ZonedDateTime.parse(o.getString("at")), o.optString("title"), o.optString("rite").ifBlank { null }, o.optInt("min"),
            o.optString("day"), o.optString("hour"), o.optString("moonSign"), o.optString("moonPhase"), o.optInt("mansion"),
            o.optInt("mb", -1).takeIf { it > 0 }, o.optInt("ma", -1).takeIf { it > 0 }, o.optInt("eb", -1).takeIf { it > 0 }, o.optInt("ea", -1).takeIf { it > 0 },
            o.optString("notes"), o.optString("follow").ifBlank { null }?.let(LocalDate::parse), o.optString("outcome"),
            o.optJSONObject("checks")?.let { c -> c.keys().asSequence().associateWith { c.optString(it) } } ?: emptyMap())
    }
}

/** The practice log (owner choice B4): automatic sky stamps, streaks and a consistency calendar, mood and energy before and
 *  after, and a results journal with follow-up dates. Kept in the app's private "practice_log" store (included in encrypted backups). */
object PracticeLog {
    /** After-ritual check-ins (owner requirement, 13 Dec 2026): a day, three days, a week and a month after the working. */
    val STAGES = listOf("24h" to 1L, "3d" to 3L, "7d" to 7L, "30d" to 30L)
    val STAGE_LABEL = mapOf("24h" to "After a day", "3d" to "After three days", "7d" to "After a week", "30d" to "After a month")
    private fun p(ctx: Context) = ctx.getSharedPreferences("practice_log", Context.MODE_PRIVATE)
    fun all(ctx: Context): List<PracticeEntry> = runCatching { JSONArray(p(ctx).getString("entries", "[]")).let { a -> (0 until a.length()).map { PracticeEntry.of(a.getJSONObject(it)) } } }
        .getOrDefault(emptyList()).sortedByDescending { it.at }
    private fun saveAll(ctx: Context, list: List<PracticeEntry>) { p(ctx).edit().putString("entries", JSONArray(list.map { it.json() }).toString()).apply() }

    /** The sky at [at]: day and hour rulers, Moon sign, phase and mansion. */
    fun stamp(eng: AstroEngine, at: ZonedDateTime): Triple<String, String, MoonState> =
        Triple(eng.dayRuler(Daily.planetaryDate(eng, at)), eng.currentHour(at).ruler, eng.moon(at))

    fun log(ctx: Context, title: String, riteId: String? = null, minutes: Int = 0, moodBefore: Int? = null, moodAfter: Int? = null,
            energyBefore: Int? = null, energyAfter: Int? = null, notes: String = "", followUpDays: Int? = null,
            at: ZonedDateTime = ZonedDateTime.now(Settings.current.zone), eng: AstroEngine = AstroEngine()): PracticeEntry {
        val (day, hour, m) = stamp(eng, at)
        val e = PracticeEntry(at, title, riteId, minutes, day, hour, m.sign, m.phaseName, m.mansion, moodBefore, moodAfter, energyBefore, energyAfter,
            notes, followUpDays?.let { at.toLocalDate().plusDays(it.toLong()) }, "")
        saveAll(ctx, listOf(e) + all(ctx)); return e
    }
    fun setOutcome(ctx: Context, at: ZonedDateTime, outcome: String) = saveAll(ctx, all(ctx).map { if (it.at == at) it.copy(outcome = outcome) else it })
    fun setCheck(ctx: Context, at: ZonedDateTime, stage: String, note: String) = saveAll(ctx, all(ctx).map { if (it.at == at) it.copy(checks = it.checks + (stage to note)) else it })
    fun delete(ctx: Context, at: ZonedDateTime) = saveAll(ctx, all(ctx).filterNot { it.at == at })
    /** Put a deleted entry back (Undo), newest first as before. */
    fun restore(ctx: Context, e: PracticeEntry) = saveAll(ctx, (all(ctx).filterNot { it.at == e.at } + e).sortedByDescending { it.at })

    /** Consecutive days with at least one session, ending today (or yesterday, so a streak is not lost before today's practice). */
    fun streak(days: Set<LocalDate>, today: LocalDate): Int {
        var d = if (today in days) today else today.minusDays(1); var n = 0
        while (d in days) { n++; d = d.minusDays(1) }
        return n
    }
    fun days(list: List<PracticeEntry>): Set<LocalDate> = list.map { it.at.toLocalDate() }.toSet()
    /** Workings whose follow-up date has come and that have no recorded outcome yet. */
    fun followUpsDue(list: List<PracticeEntry>, today: LocalDate) = list.filter { it.nextDueStage(today) != null || (it.followUp != null && !it.followUp.isAfter(today) && it.outcome.isBlank() && it.checks.isEmpty() && it.stageDates().isEmpty()) }
}
