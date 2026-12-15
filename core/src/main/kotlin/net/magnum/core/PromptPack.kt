package net.magnum.core

import java.time.ZonedDateTime

/**
 * The owner's own master prompts (archive/prompts/templates, stored in core.sqlite table prompt_template) filled with
 * live app data, so a reading or a working can be handed to an outside AI (Google AI Studio, Claude, ...) by copy/share.
 *
 * Rules kept from the prompts themselves: the app never invents astrology. Sky and natal lines are computed by
 * [AstroEngine]; each line says what it is. Natal data is included only when the owner switches it on.
 */
object PromptPack {
    /** One card as dealt, with the attribution the app itself holds (Book T title; letter/path or decan). */
    data class CardIn(val position: String, val card: String, val reversed: Boolean, val gdTitle: String = "", val attribution: String = "")

    val TAROT_MODES = listOf("Strict Hermetic", "Hermetic + Practical", "Psychological", "Predictive", "Spiritual", "Magical Advisory", "Study", "Hybrid")

    /** Fills the "INPUT FORMAT" block both tarot prompts define (Question / Reading mode / Spread / Optional). */
    fun tarotInput(question: String, mode: String, cards: List<CardIn>, deck: String, impressions: String = "",
                   sky: List<String> = emptyList(), natal: List<String>? = null): String = buildString {
        appendLine("Question:"); appendLine(question.ifBlank { "(no question stated: general reading)" }); appendLine()
        appendLine("Reading mode:"); appendLine(mode); appendLine()
        appendLine("Spread:")
        cards.forEachIndexed { i, c ->
            append("[${i + 1}. ${c.position} = ${c.card}${if (c.reversed) ", reversed" else ""}]")
            val extra = listOf(c.gdTitle, c.attribution).filter { it.isNotBlank() }
            if (extra.isNotEmpty()) append("  (${extra.joinToString("; ")})")
            appendLine()
        }
        appendLine(); appendLine("Optional:")
        appendLine("- reversals: ${if (cards.any { it.reversed }) "used (marked above)" else "none drawn"}")
        appendLine("- deck: $deck. Titles in brackets are the Golden Dawn (Book T) titles held in the app; attributions as the app's tables give them.")
        if (impressions.isNotBlank()) appendLine("- my own impressions: $impressions")
        if (sky.isNotEmpty()) { appendLine("- current sky (computed by the app, tropical zodiac):"); sky.forEach { appendLine("  $it") } }
        if (natal != null) { appendLine("- natal chart data (computed by the app; tropical; Ascendant/Midheaven from the chart on file):"); natal.forEach { appendLine("  $it") } }
        else appendLine("- no natal data supplied: do not assume any.")
    }

    /** Template, then a clearly marked input block. */
    fun compose(template: String, input: String, header: String): String =
        template.trimEnd() + "\n\n==================================================\n" + header + "\n==================================================\n\n" + input.trimEnd() + "\n"

    /** Sky at [now]: Sun, Moon (phase, mansion, void), planetary day and hour, the planets. */
    fun skyLines(eng: AstroEngine, now: ZonedDateTime): List<String> {
        val t = eng.time(now); val m = eng.moon(now); val h = eng.currentHour(now)
        return buildList {
            add("time: ${now.toLocalDateTime().toString().take(16)} ${now.zone}")
            add("planetary day of ${eng.dayRuler(Daily.planetaryDate(eng, now))}; hour ${if (h.isDay) h.index else h.index - 12} of the ${if (h.isDay) "day" else "night"}, ruled by ${h.ruler}")
            add("Moon: ${Natal.format(m.longitude)}, ${m.phaseName}, ${m.illuminatedPercent}% lit, ${if (m.waxing) "waxing" else "waning"}, mansion ${m.mansion} ${m.mansionName}${if (m.voidNow) ", void of course" else ""}")
            for (p in listOf("Sun", "Mercury", "Venus", "Mars", "Jupiter", "Saturn")) add("$p: ${Natal.format(eng.longitude(p, t))}")
        }
    }

    /** Natal points and the tightest transits (orb 3 degrees). */
    fun natalLines(eng: AstroEngine, now: ZonedDateTime, maxTransits: Int = 8): List<String> =
        Natal.points(eng).map { (k, v) -> "natal $k: ${Natal.format(v)}" } +
            Natal.transits(eng, now).take(maxTransits).map { "transit: ${it.transiting} ${it.aspect} natal ${it.natal}, orb %.1f°, %s".format(it.orb, if (it.applying) "applying" else "separating") }

    /** Input for the owner's Planetary Solomonic Magick prompt: the working, its planet, and the windows the app found. */
    fun workingInput(working: String, planet: String, purpose: String, windows: List<String>, sky: List<String>, sources: List<String>): String = buildString {
        appendLine("Working: $working"); appendLine("Planet: $planet")
        appendLine("Purpose: ${purpose.ifBlank { "(not stated)" }}")
        if (windows.isNotEmpty()) { appendLine("Candidate times found by Astra Operandi (its scoring; check them yourself):"); windows.forEach { appendLine("- $it") } }
        if (sources.isNotEmpty()) { appendLine("Versions of this rite in my library (app ids and pages):"); sources.forEach { appendLine("- $it") } }
        if (sky.isNotEmpty()) { appendLine("Current sky (computed by the app, tropical):"); sky.forEach { appendLine("- $it") } }
    }

    /** Fills the Dream prompt's "INPUT FORMAT I MAY USE" block (Dream / Optional) from a journal entry. */
    fun dreamInput(text: String, typeAndEmotion: String, title: String, sky: String, sleepAndEvents: String): String = buildString {
        appendLine("Dream:"); appendLine("$title\n$text".trim()); appendLine(); appendLine("Optional:")
        val type = typeAndEmotion.substringBefore(";").trim(); val emo = typeAndEmotion.substringAfter("woke feeling:", "").trim()
        if (emo.isNotBlank()) appendLine("- emotion on waking: $emo")
        if (type.isNotBlank()) appendLine("- dream type as I logged it: $type")
        sleepAndEvents.lines().map { it.trim() }.filter { it.isNotBlank() && !it.endsWith(":") }.forEach { appendLine("- ${it.trim()}") }
        if (sky.isNotBlank()) appendLine("- Moon when recorded (computed by the app): $sky")
    }
}
