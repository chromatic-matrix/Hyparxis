package net.magnum.core

/**
 * A picture prompt for one thing a book describes, made on the phone from the stored description (owner, 24 Dec 2026: "always engineer the prompts").
 * The same art direction as tools/prompts/gen_book_prompts.py. Nothing is added to what the book says is in the picture; writing is forbidden unless
 * an inscription already read against the page is given.
 */
object PicturePrompt {
    const val HEAD = "ONE picture, upright 4:5, the subject whole and near the middle. Look: ornate, decorative, sacred, divine, visionary, hyperrealistic and three-dimensional, " +
        "with the saturated jewel colour of psychedelic sacred art; a real thing in a real place: stone with grain and chips, gold worn and warm and never like plastic, bronze with patina, cloth with weave; " +
        "one main light with deep shadow; maximal exact ornament where the description leaves a surface free; no glow without a source. " +
        "Make exactly what is described and nothing it does not say: every figure, object, number, colour and material named is in the picture. Count heads, limbs, wings and objects. "
    fun of(name: String, what: String, extra: String = "", inscription: String = ""): String =
        HEAD + (if (inscription.isBlank()) "No writing anywhere: no letters, numerals, runes, glyphs, seals or signs." else "Writing: carve exactly these characters once and no others: $inscription") +
            "\n\n" + name.trim().uppercase() + ". " + what.trim().trimEnd('.') + "." + (if (extra.isBlank()) "" else " " + extra.trim())
    fun story(title: String, telling: String) = of(title, "One scene that shows the turning point of this story, as a great sacred painting or temple relief brought to life, with each figure it names: $telling")
}
