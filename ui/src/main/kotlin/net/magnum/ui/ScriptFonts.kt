package net.magnum.ui

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily

/**
 * Vector fonts for the magical scripts, traced (AI upscale, then potrace Bezier curves) from the letter images the app
 * already shows, and proofed back against them (archive/tools/build_script_fonts.py):
 *  Theban, Celestial, Malachim, Passing of the River - Agrippa III.29-30 plates (owner's copy, private use);
 *  Enochian - Dee, Sloane MS 3188 fol. 64v (1583).
 * Theban and Enochian are typed with Latin letters (I/J, V/U/W share; Enochian also C/K, I/Y);
 * the three Hebrew-based scripts with Hebrew letters (final forms use the ordinary glyph). Alternates are at U+E000.
 */
object ScriptFonts {
    val theban by lazy { FontFamily(Font(R.font.magus_theban)) }
    val celestial by lazy { FontFamily(Font(R.font.magus_celestial)) }
    val malachim by lazy { FontFamily(Font(R.font.magus_malachim)) }
    val passage by lazy { FontFamily(Font(R.font.magus_passage)) }
    val enochian by lazy { FontFamily(Font(R.font.magus_enochian)) }
    fun of(script: String): FontFamily? = when (script) { "theban" -> theban; "celestial" -> celestial; "malachim" -> malachim; "passage" -> passage; "enochian" -> enochian; else -> null }
    /** True for scripts typed with Hebrew letters (written right to left). */
    fun hebrewBased(script: String) = script in setOf("celestial", "malachim", "passage")
}
