package net.magnum.ui

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.Typeface
import android.speech.tts.TextToSpeech
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale

/**
 * Handwriting practice: trace a letter over its faint form; the tracing is scored against the letter's own shape.
 * Coverage = how much of the letter your strokes cover; stray = how much of your ink falls outside it (with a margin).
 * Scores are kept on this phone so practice can start from your weakest letters.
 */
object LetterPractice {
    data class Script(val key: String, val label: String, val letters: List<String>, val font: Int?, val rtl: Boolean = false)
    private val HEB = net.magnum.core.Lang.HEBREW.map { it.glyph.toString() }
    val SCRIPTS = listOf(
        Script("hebrew", "Hebrew", HEB + listOf("ך", "ם", "ן", "ף", "ץ"), null, true),
        Script("greek", "Greek", net.magnum.core.Lang.GREEK.map { it.upper.toString() } + net.magnum.core.Lang.GREEK.map { it.lower.toString() }, null),
        Script("enochian", "Enochian", net.magnum.core.Lang.ENOCHIAN.map { it.english.take(1) }, R.font.magus_enochian),
        Script("theban", "Theban", "ABCDEFGHIKLMNOPQRSTVXYZ".map { it.toString() }, R.font.magus_theban),
        Script("celestial", "Celestial", HEB, R.font.magus_celestial, true), Script("malachim", "Malachim", HEB, R.font.magus_malachim, true),
        Script("passage", "Passing of the River", HEB, R.font.magus_passage, true),
        Script("runes", "Elder Futhark", net.magnum.core.Runes.FUTHARK.map { it.glyph }, R.font.noto_runic))

    data class Score(val coverage: Double, val stray: Double) { val total get() = (coverage * (1 - stray) * 100).toInt().coerceIn(0, 100) }

    /** The letter drawn white-on-transparent at size px; [grow] widens it (a tolerance margin). */
    fun glyphMask(letter: String, tf: Typeface, size: Int, grow: Float = 0f): Bitmap {
        val b = Bitmap.createBitmap(size, size, Bitmap.Config.ALPHA_8); val c = android.graphics.Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { typeface = tf; textSize = size * 0.72f; textAlign = Paint.Align.CENTER
            if (grow > 0) { style = Paint.Style.FILL_AND_STROKE; strokeWidth = grow } }
        val fm = p.fontMetrics; c.drawText(letter, size / 2f, size / 2f - (fm.ascent + fm.descent) / 2, p); return b
    }

    fun score(letter: String, tf: Typeface, size: Int, strokes: List<List<Offset>>, width: Float): Score {
        val ink = glyphMask(letter, tf, size); val loose = glyphMask(letter, tf, size, width * 1.6f)
        val drawn = Bitmap.createBitmap(size, size, Bitmap.Config.ALPHA_8); val c = android.graphics.Canvas(drawn)
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = width; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
        strokes.forEach { s -> if (s.size == 1) c.drawPoint(s[0].x, s[0].y, p) else for (i in 1 until s.size) c.drawLine(s[i - 1].x, s[i - 1].y, s[i].x, s[i].y, p) }
        var inkN = 0; var hit = 0; var dN = 0; var out = 0
        fun alpha(bm: Bitmap): ByteArray { val buf = java.nio.ByteBuffer.allocate(size * size); bm.copyPixelsToBuffer(buf); return buf.array() }
        val i1 = alpha(ink); val i2 = alpha(loose); val d = alpha(drawn)
        for (k in 0 until size * size) { val isInk = (i1[k].toInt() and 0xFF) > 96; val isD = (d[k].toInt() and 0xFF) > 96
            if (isInk) { inkN++; if (isD) hit++ }; if (isD) { dN++; if ((i2[k].toInt() and 0xFF) <= 32) out++ } }
        return Score(if (inkN == 0) 0.0 else hit.toDouble() / inkN, if (dN == 0) 1.0 else out.toDouble() / dN)
    }

    class Scores(ctx: android.content.Context) {
        private val sp = ctx.getSharedPreferences("tracing", android.content.Context.MODE_PRIVATE)
        fun get(script: String, l: String): Int? = sp.getInt("$script:$l", -1).takeIf { it >= 0 }
        fun put(script: String, l: String, v: Int) = sp.edit().putInt("$script:$l", v).apply()
        /** Letters to practise: never traced first, then lowest score. */
        fun order(s: Script): List<String> = s.letters.distinct().sortedBy { get(s.key, it) ?: -1 }
    }

    fun typeface(ctx: android.content.Context, s: Script): Typeface = s.font?.let { runCatching { androidx.core.content.res.ResourcesCompat.getFont(ctx, it) }.getOrNull() } ?: Typeface.SERIF
}

@Composable
fun LetterTracer(script: LetterPractice.Script, accent: Color) {
    val ctx = LocalContext.current; val scores = remember { LetterPractice.Scores(ctx) }; val tf = remember(script) { LetterPractice.typeface(ctx, script) }
    var order by remember(script) { mutableStateOf(scores.order(script)) }; var idx by remember(script) { mutableIntStateOf(0) }
    val letter = order.getOrElse(idx) { order.first() }
    var size by remember { mutableStateOf(IntSize.Zero) }
    val strokes = remember(letter) { mutableStateListOf<List<Offset>>() }; var current by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var result by remember(letter) { mutableStateOf<LetterPractice.Score?>(null) }
    val guide = remember(letter, size) { if (size.width > 0) LetterPractice.glyphMask(letter, tf, size.width).asImageBitmap() else null }
    val penW = size.width * 0.045f
    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
        Text("Trace: $letter" + (scores.get(script.key, letter)?.let { "  ·  last score $it" } ?: "  ·  not traced yet"), color = accent)
        Box(Modifier.fillMaxWidth(0.85f).aspectRatio(1f).background(Raised).onSizeChanged { size = it }
            .pointerInput(letter) { detectDragGestures(onDragStart = { current = listOf(it) }, onDragEnd = { strokes += current; current = emptyList() }) { ch, _ -> current = current + ch.position } }) {
            Canvas(Modifier.fillMaxSize()) {
                guide?.let { drawImage(it, alpha = 0.22f, colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color.White)) }
                (strokes + listOf(current)).forEach { s -> if (s.isNotEmpty()) { val p = Path().apply { moveTo(s[0].x, s[0].y); s.drop(1).forEach { lineTo(it.x, it.y) } }
                    drawPath(p, accent, style = Stroke(penW, cap = StrokeCap.Round, join = StrokeJoin.Round)) } }
            }
        }
        result?.let { r -> Text("Score ${r.total}  ·  covered ${(r.coverage * 100).toInt()}%  ·  outside the letter ${(r.stray * 100).toInt()}%", fontSize = 13.sp, color = accent) }
        Row {
            TextButton({ strokes.clear(); result = null }) { Text("Clear") }
            TextButton({ if (size.width > 0 && strokes.isNotEmpty()) { val r = LetterPractice.score(letter, tf, size.width, strokes.toList(), penW); result = r; scores.put(script.key, letter, r.total) } }) { Text("Check") }
            TextButton({ idx = (idx + 1) % order.size; result = null }) { Text("Next letter") }
            TextButton({ order = scores.order(script); idx = 0; result = null }) { Text("Weakest first") }
        }
    }
}

/** Speak text with an installed voice for the language, if there is one (nothing leaves the phone). */
@Composable
fun SpeakButton(text: String, lang: String, label: String = "Speak") {
    val ctx = LocalContext.current; var status by remember(lang) { mutableStateOf<String?>(null) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) { onDispose { tts?.shutdown() } }
    Row(verticalAlignment = Alignment.CenterVertically) {
        TextButton({ val t = tts
            if (t == null) tts = TextToSpeech(ctx) { ok -> val e = tts ?: return@TextToSpeech
                if (ok != TextToSpeech.SUCCESS) { status = "Text to speech is not available."; return@TextToSpeech }
                val r = e.setLanguage(Locale.forLanguageTag(lang))
                if (r == TextToSpeech.LANG_MISSING_DATA || r == TextToSpeech.LANG_NOT_SUPPORTED) status = "No ${Locale.forLanguageTag(lang).displayLanguage} voice installed (Settings › Text-to-speech to add one)."
                else { status = null; e.speak(text, TextToSpeech.QUEUE_FLUSH, null, "magus") } }
            else t.speak(text, TextToSpeech.QUEUE_FLUSH, null, "magus") }) { Text("🔊 $label") }
        status?.let { Text(it, fontSize = 12.sp, color = Dim) }
    }
}
