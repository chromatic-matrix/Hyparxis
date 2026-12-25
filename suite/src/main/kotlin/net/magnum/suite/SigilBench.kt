package net.magnum.suite

import net.magnum.core.StatementSigil

/**
 * The statement sigil bench's rules, kept free of Android so they can be tested on the JVM.
 *
 * Kind of claim: modern practice. Letter reduction is the method popularised by Austin Osman Spare and later chaos magic; it is not a
 * historical seal and not Golden Dawn rose-cross sigilization. The owner asked (quiz 4, C1) for "a variety of each" where the methods
 * differ, so the bench offers several reduction rules side by side; rule 1 is the app's own [StatementSigil.reduce], reused unchanged.
 */
object SigilBench {
    /** The owner's binding, appended to every statement before reduction (owner addition, not from a source). */
    const val DEFAULT_BINDING = "SO MOTE IT BE AND NO HARM DONE"

    enum class Rule(val label: String, val plain: String) {
        VOWELS_AND_REPEATS("Drop vowels and repeated letters",
            "The app's method (Intent studio, statement sigil): vowels A E I O U struck, then each letter kept where it first appears."),
        REPEATS_ONLY("Drop repeated letters only (keep first occurrences, vowels included)",
            "Vowels stay; each letter is kept where it first appears and its later repeats are struck. More letters, a richer line."),
        VOWELS_REPEATS_LAST("Drop vowels and repeated letters, keep the last occurrence",
            "The same letters as the app's method, put in the order in which each letter last appears: a different line."),
        VOWELS_ONLY("Drop vowels only (repeats kept)",
            "Vowels struck, every other letter kept in order, repeats included: a longer chain."),
    }

    data class Step(val label: String, val text: String)

    /** Upper case, accents taken off, everything that is not A-Z dropped (as [StatementSigil.reduce] does). */
    fun clean(text: String): String =
        java.text.Normalizer.normalize(text.uppercase(), java.text.Normalizer.Form.NFKD).filter { it in 'A'..'Z' }

    private fun noVowels(s: String) = s.filter { it !in "AEIOU" }

    /** The kept letters under [rule]. Rule 1 calls the app's own reducer. */
    fun chant(letters: String, full: String): String { val v = full.uppercase().filter { it in "AEIOU" }.ifEmpty { "A" }; val k = letters.uppercase().filter { it in 'A'..'Z' && it !in "AEIOU" }
        return k.mapIndexed { i, ch -> "$ch${v[i % v.length]}" }.chunked(3).joinToString(" ") { it.joinToString("") }.lowercase() }
    fun reduce(text: String, rule: Rule): String = when (rule) {
        Rule.VOWELS_AND_REPEATS -> StatementSigil.reduce(text)
        Rule.REPEATS_ONLY -> clean(text).toList().distinct().joinToString("")
        Rule.VOWELS_REPEATS_LAST -> noVowels(clean(text)).let { s -> s.filterIndexed { i, ch -> s.lastIndexOf(ch) == i } }
        Rule.VOWELS_ONLY -> noVowels(clean(text))
    }

    /** The reduction shown one step at a time, each step named plainly. */
    fun steps(text: String, rule: Rule): List<Step> {
        val c = clean(text)
        val out = mutableListOf(Step("Statement with its binding", text.trim()), Step("Capitals; accents, spaces and marks dropped", c))
        when (rule) {
            Rule.VOWELS_AND_REPEATS -> { out += Step("Vowels A E I O U struck", noVowels(c)); out += Step("Repeated letters struck (first occurrence kept)", reduce(text, rule)) }
            Rule.REPEATS_ONLY -> out += Step("Repeated letters struck (first occurrence kept)", reduce(text, rule))
            Rule.VOWELS_REPEATS_LAST -> { out += Step("Vowels A E I O U struck", noVowels(c)); out += Step("Repeated letters struck (last occurrence kept)", reduce(text, rule)) }
            Rule.VOWELS_ONLY -> out += Step("Vowels A E I O U struck (repeats kept)", reduce(text, rule))
        }
        return out
    }

    /** The binding rule: the bench does not go on with an empty binding (or an empty statement). Returns the full text, or null. */
    fun withBinding(statement: String, binding: String): String? {
        val s = statement.trim(); val b = binding.trim()
        if (s.isEmpty() || b.isEmpty()) return null
        return "$s $b"
    }

    private val SELF_BIND = Regex("\\b(vow|vows|vowed|vowing|swear|swears|swore|sworn|oath|bind myself|binding myself|bound myself|forever|for ever|never again|for all time|eternally)\\b", RegexOption.IGNORE_CASE)

    /** Words of vowing or binding oneself found in the statement (the bench then offers the owner's failsafes; it never blocks). */
    fun selfBindingWords(statement: String): List<String> = SELF_BIND.findAll(statement).map { it.value.lowercase() }.distinct().toList()

    /** The owner's failsafes for a self-binding, offered as words to add. */
    fun failsafes(reviewDate: java.time.LocalDate): List<String> = listOf("until I review it on $reviewDate", "until I release it by my own word", "for my highest good")

    private const val OTHER = "(he|she|they|him|her|them|his|their|someone|somebody|anyone|my (ex|boss|neighbou?r|neighbou?rs|enemy|enemies|rival|rivals|husband|wife|partner|boyfriend|girlfriend|lover|mother|father|brother|sister|landlord|coworker|co-worker))"
    private val HARM_OTHER = Regex("\\b$OTHER\\b[^.!?]{0,40}\\b(suffer|suffers|die|dies|sicken|sickens|fall ill|falls ill|be hurt|is hurt|be harmed|be ruined|be punished|be cursed|pay for it|obey|obeys|submit|submits|love me|loves me|want me|wants me|need me|needs me|come back to me|comes back to me|return to me|returns to me|think of me|thinks of me|cannot resist|can't resist|be mine)\\b", RegexOption.IGNORE_CASE)
    private const val STRONG = "curse|curses|hex|hexes|harm|hurt|injure|punish|destroy|ruin|sicken|kill|control|dominate|compel|silence|bind|enslave"
    private val VERB_OTHER = Regex("\\b($STRONG)\\s+$OTHER\\b", RegexOption.IGNORE_CASE)
    private val VERB_NAME = Regex("\\b(?i:$STRONG|make|force)\\s+(?!I\\b)[A-Z][a-z]+\\b")
    private val NAMED_LOVE = Regex("\\b(?!I\\b)[A-Z][a-z]+\\s+(will |shall |must )?(love|loves|want|wants|obey|obeys|return to|returns to|come back to|comes back to)\\s+me\\b")

    /**
     * A heuristic: true when the statement names harm to, or control of, another person. The bench then shows the app's flagged-working
     * warning (RiteFlags.WARNING) instead of drawing the figure. Statements here are first person; "protect me from harm" is not flagged.
     */
    fun targetsAnother(statement: String): Boolean {
        val s = statement.trim(); if (s.isEmpty()) return false
        if (HARM_OTHER.containsMatchIn(s) || VERB_OTHER.containsMatchIn(s) || VERB_NAME.containsMatchIn(s)) return true
        return NAMED_LOVE.containsMatchIn(s)
    }
}
