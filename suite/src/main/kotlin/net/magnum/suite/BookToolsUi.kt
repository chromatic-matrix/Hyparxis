package net.magnum.suite

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.RiteFlags
import net.magnum.ui.Dim
import net.magnum.ui.Gold
import net.magnum.ui.Ink
import net.magnum.ui.Soft

/** Small pieces shared by the three book tools of 21 Dec 2026 (Genii, Heptarchia, Psalm amulets). */
internal val BtWarn = Color(0xFFC62828)

@Composable internal fun BtTag(text: String, color: Color = BtWarn) {
    Text(text, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(end = 6.dp, top = 2.dp).background(color, RoundedCornerShape(4.dp)).padding(horizontal = 6.dp, vertical = 1.dp))
}

@Composable internal fun BtEmpty(text: String) = Text(text, Modifier.padding(16.dp), color = Dim, fontSize = 13.sp)

/** One labelled line: a small gold label and the value (blank values say "not given in the book"). */
@Composable internal fun BtField(label: String, value: String, missing: String = "not given in the book") {
    Column(Modifier.padding(vertical = 3.dp)) {
        Text(label, color = Gold, fontSize = 11.sp, letterSpacing = 1.sp)
        Text(value.ifBlank { missing }, color = if (value.isBlank()) Dim else Ink, fontSize = 14.sp)
    }
}

/** A printed error or a source note, shown in red beside the printed value (never a silent fix). */
@Composable internal fun BtNote(text: String, color: Color = BtWarn) = Text(text, color = color, fontSize = 12.sp, modifier = Modifier.padding(vertical = 2.dp))

/** The shared "Show flagged workings" switch (RiteFlags; the same one as Daily practice, Psalms, Angels and Kemet). */
@Composable internal fun BtFlaggedSwitch(on: Boolean, hidden: Int, set: (Boolean) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Show flagged workings (harm, binding, compelling)", Modifier.weight(1f), color = Soft, fontSize = 13.sp)
            Switch(on, set, Modifier.semantics { contentDescription = "Show flagged workings (harm, binding, compelling)" })
        }
        Text(if (on) RiteFlags.WARNING else "$hidden flagged entries are hidden.", color = if (on) BtWarn else Dim, fontSize = 12.sp)
    }
}
