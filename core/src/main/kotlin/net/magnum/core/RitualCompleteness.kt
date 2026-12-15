package net.magnum.core

import org.json.JSONObject

/**
 * Ritual completeness checker (requirement RT-05, 13 Dec 2026): each rite judged on separate dimensions, so a gap shows
 * exactly what is missing instead of a single grade. Pure function of the rite's record, so the same check runs in the app
 * and in the build-time audit report.
 */
object RitualCompleteness {
    enum class Level(val mark: String) { FULL("✓"), PART("◐"), MISSING("✗"), NA("·") }
    data class Dim(val name: String, val level: Level, val note: String)

    private val EVOCATION = Regex("evocat|evoke|conjur(e|ation) of (the )?spirit|call(ing)? (up |forth )?(the |a )?(spirit|demon|daemon|angel|genius|intelligence)|into the triangle|to visible appearance", RegexOption.IGNORE_CASE)  // same rule as build_core _EVO
    private val DEPART = Regex("licen[cs]e to depart|licen[cs]e (the|each|him|them|it)|dismiss|depart in peace|go in peace|ite in pace|return to (thy|your) (proper )?place|discharge (the )?spirit", RegexOption.IGNORE_CASE)  // same rule as build_core _DEP
    private fun JSONObject.str(k: String) = optString(k).trim()
    private fun JSONObject.len(k: String) = optJSONArray(k)?.length() ?: if (str(k).isNotBlank()) 1 else 0

    fun check(rec: JSONObject): List<Dim> = buildList {
        val name = rec.str("name"); val all = rec.toString()
        add(Dim("Purpose", if (rec.str("objective").length > 10) Level.FULL else Level.MISSING, rec.str("objective").take(60)))
        val steps = rec.len("steps")
        add(Dim("Steps", when { steps >= 3 -> Level.FULL; steps > 0 -> Level.PART; else -> Level.MISSING }, "$steps step(s)"))
        add(Dim("Timing", if (rec.str("timing").length > 3 && !rec.str("timing").equals("not stated", true)) Level.FULL else Level.MISSING, rec.str("timing").take(60)))
        add(Dim("Materials and tools", if (rec.str("materials").length > 3 || rec.len("materials") > 0) Level.FULL else Level.MISSING, ""))
        add(Dim("Preparation", if (rec.len("preparation") > 0) Level.FULL else Level.MISSING, ""))
        val words = rec.len("words"); val spoken = rec.len("spoken"); val ws = rec.str("words_status").lowercase()
        add(Dim("Spoken words", when {
            words > 0 && ("verbatim" in ws || "pd" in ws || "traditional" in ws) -> Level.FULL
            words > 0 || spoken > 0 -> Level.PART
            ws.contains("no words") || ws.contains("silent") -> Level.NA
            else -> Level.MISSING }, when { words > 0 && ("verbatim" in ws || "pd" in ws) -> "verbatim, public domain"; spoken > 0 -> "$spoken passage(s) in your own copy"; words > 0 -> ws; else -> "none recorded" }))
        add(Dim("Safety and cautions", if (rec.len("safety") > 0 || rec.has("cautions")) Level.FULL else Level.NA, ""))
        if (EVOCATION.containsMatchIn(name + " " + rec.str("objective") + " " + rec.optJSONArray("steps")?.toString().orEmpty()))
            add(Dim("Licence to depart", if (DEPART.containsMatchIn(all)) Level.FULL else Level.MISSING, "every evocation ends with a licence to depart"))
        add(Dim("Closing", if (rec.len("closing") > 0 || DEPART.containsMatchIn(rec.optJSONArray("steps")?.let { it.optString(it.length() - 1) } ?: "")) Level.FULL else Level.PART, ""))
    }
    /** 0-100: full dimensions count 1, partial 0.5; "not applicable" ones are left out. */
    fun score(dims: List<Dim>): Int { val c = dims.filter { it.level != Level.NA }; if (c.isEmpty()) return 100
        return (100 * c.sumOf { when (it.level) { Level.FULL -> 1.0; Level.PART -> 0.5; else -> 0.0 } } / c.size).toInt() }
}
