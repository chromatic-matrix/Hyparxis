package net.magnum.arcana

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.EntropyPool
import net.magnum.ui.Dim
import net.magnum.ui.Gold
import net.magnum.ui.stirTouches

/**
 * The geomancer's tray. Sixteen lines of points are made by the querent's own hand, one quick stroke for each line: the stroke leaves a
 * point for every short stretch the finger travels, as a stick leaves marks in sand, and nobody counts while marking. When the sixteenth
 * line is made the points of each line are counted: odd gives one point, even gives two (Greer's method: the app only counts).
 */
@Composable
fun SandTray(pool: EntropyPool, done: List<Int>, onLine: (List<Int>) -> Unit) {
    var current by remember { mutableStateOf(listOf<Offset>()) }
    val counts = remember { mutableStateListOf<Int>() }
    LaunchedEffect(done) { if (done != counts.toList()) { counts.clear(); counts.addAll(done.take(16)) } }      // smoothed, or struck for the querent
    val spacing = with(LocalDensity.current) { 13.dp.toPx() }
    Canvas(Modifier.fillMaxWidth().height(320.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF2A2318)).stirTouches(pool)
        .semantics { contentDescription = "Sand tray. Draw sixteen quick strokes, one for each line of points." }
        .pointerInput(Unit) {
            detectDragGestures(
                onDragStart = { o -> if (counts.size < 16) current = listOf(o) },
                onDragEnd = { if (current.isNotEmpty() && counts.size < 16) { counts += current.size; pool.stir(System.nanoTime(), current.size.toLong()); onLine(counts.toList()) }; current = emptyList() },
                onDragCancel = { current = emptyList() },
                onDrag = { change, _ -> change.consume(); val last = current.lastOrNull()
                    if (counts.size < 16 && (last == null || (change.position - last).getDistance() >= spacing)) current = current + change.position })
        }) {
        val rowH = size.height / 16f
        counts.forEachIndexed { i, n ->                              // finished lines, laid out as rows of marks, right to left as the art is done
            val y = (i + 0.5f) * rowH; val step = (size.width * 0.9f) / n.coerceAtLeast(1)
            for (k in 0 until n) drawCircle(Color(0xFFE8D9B0), rowH * 0.16f, Offset(size.width * 0.95f - k * step - step / 2, y))
            if (i % 4 == 3 && i < 15) drawLine(Color(0x33E8D9B0), Offset(0f, (i + 1) * rowH), Offset(size.width, (i + 1) * rowH), 1f)
        }
        current.forEach { drawCircle(Gold, rowH * 0.2f, it) }
    }
    Text(if (counts.size < 16) "Line ${counts.size + 1} of 16: one quick stroke across the tray, without counting." else "Sixteen lines made. Points in each: ${counts.joinToString(" ")}.", fontSize = 12.sp, color = Dim)
}
