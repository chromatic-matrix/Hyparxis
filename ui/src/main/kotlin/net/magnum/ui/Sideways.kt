package net.magnum.ui

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed

/** A row of chips that slides sideways when it is wider than the screen, so the last chip is never crushed. */
fun Modifier.sideways(): Modifier = composed { horizontalScroll(rememberScrollState()) }

/** Text set smaller until no word of it is broken across lines. */
@androidx.compose.runtime.Composable
fun WholeWords(text: String, modifier: Modifier = Modifier, color: androidx.compose.ui.graphics.Color = Ink, size: Float = 15f, least: Float = 9f, font: androidx.compose.ui.text.font.FontFamily? = null, align: androidx.compose.ui.text.style.TextAlign? = null, maxLines: Int = 3) {
    var fit by androidx.compose.runtime.remember(text, size) { androidx.compose.runtime.mutableFloatStateOf(size) }
    androidx.compose.material3.Text(text, modifier, color = color, fontSize = androidx.compose.ui.unit.TextUnit(fit, androidx.compose.ui.unit.TextUnitType.Sp), lineHeight = androidx.compose.ui.unit.TextUnit(fit * 1.25f, androidx.compose.ui.unit.TextUnitType.Sp), fontFamily = font, textAlign = align, maxLines = maxLines,
        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis, onTextLayout = { r -> if (fit > least && breaksAWord(text, r)) fit -= 1f })
}
internal fun breaksAWord(text: String, r: androidx.compose.ui.text.TextLayoutResult): Boolean = (0 until r.lineCount - 1).any { l -> val e = r.getLineEnd(l); e in 1 until text.length && !text[e - 1].isWhitespace() && text[e - 1] != '-' && !text[e].isWhitespace() }
