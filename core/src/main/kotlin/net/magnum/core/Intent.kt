package net.magnum.core

/**
 * Statement-of-intent checks for the Intent studio (owner request 13 Dec 2026: NLP, autosuggestion, affirmations, statements of intent,
 * reduction sigils, repetition). The checks are the common working rules of modern practice (first person, present or completed tense,
 * stated as what is wanted rather than what is not), offered as advice, never as a gate.
 */
object Intent {
    data class Note(val ok: Boolean, val text: String)
    private val NEG = Regex("\\b(not|no|never|don't|dont|won't|wont|can't|cant|stop|without|quit|lose|less)\\b", RegexOption.IGNORE_CASE)
    private val FUTURE = Regex("\\b(will|shall|going to|gonna|someday|one day|hope|try|trying|wish)\\b", RegexOption.IGNORE_CASE)
    private val FIRST = Regex("\\b(i|my|me|mine|i'm|im)\\b", RegexOption.IGNORE_CASE)
    fun check(s: String): List<Note> { val t = s.trim(); if (t.isEmpty()) return emptyList()
        return listOf(
            if (FIRST.containsMatchIn(t)) Note(true, "Spoken in the first person.") else Note(false, "Say it as yourself: \"I…\" or \"It is my will…\"."),
            NEG.find(t)?.let { Note(false, "\"${it.value}\" names what you do not want; the mind keeps the image. Say what you want instead.") } ?: Note(true, "Stated as what you want."),
            FUTURE.find(t)?.let { Note(false, "\"${it.value}\" puts it in the future or in doubt. Present or completed tense holds better (\"I am…\", \"I have…\").") } ?: Note(true, "Present or completed tense."),
            if (t.split(Regex("\\s+")).size in 3..25) Note(true, "A length that can be said in one breath.") else Note(false, "Aim for 3 to 25 words: one breath, easy to repeat."),
        ) }
    /** Repetitions done today out of the target, from a log of ISO dates (one entry per repetition). */
    fun countToday(log: List<String>, today: java.time.LocalDate) = log.count { it == today.toString() }
    fun streak(log: List<String>, today: java.time.LocalDate): Int { val days = log.toSet(); var n = 0; var d = today
        if (d.toString() !in days) d = d.minusDays(1)
        while (d.toString() in days) { n++; d = d.minusDays(1) }; return n }
}
