package net.magnum.arcana

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import net.magnum.core.Tarot
import net.magnum.ui.Dim
import net.magnum.ui.Gold
import net.magnum.ui.Ink
import org.json.JSONArray
import org.json.JSONObject

/**
 * The reading on the table. It lives here, not inside the Tarot screen, so that opening a card's page (or anything else) and coming
 * back finds the same ten cards, question and Significator; it is also written to the phone ("tarot" prefs, reading_v1), so it is
 * still there after the app is closed. Owner report, 1 Dec 2026: looking at one card lost the whole reading.
 */
object TarotSession {
    var spread by mutableStateOf<List<Tarot.Drawn>?>(null)
    var how by mutableStateOf("")
    var question by mutableStateOf("")
    var sig by mutableStateOf<String?>(null)
    var saved by mutableStateOf(false)
    var dealtAt by mutableStateOf("")
    private var loaded = false

    fun load(ctx: Context) {
        if (loaded) return; loaded = true
        runCatching {
            val o = JSONObject(ctx.getSharedPreferences("tarot", Context.MODE_PRIVATE).getString("reading_v1", null) ?: return)
            val a = o.optJSONArray("cards") ?: JSONArray()
            spread = (0 until a.length()).map { a.getJSONObject(it) }.map { Tarot.Drawn(it.getString("card"), it.optBoolean("reversed")) }.takeIf { it.isNotEmpty() }
            how = o.optString("how"); question = o.optString("question"); sig = o.optString("sig").takeIf { it.isNotBlank() }; saved = o.optBoolean("saved"); dealtAt = o.optString("at")
        }
    }

    fun save(ctx: Context) {
        val p = ctx.getSharedPreferences("tarot", Context.MODE_PRIVATE).edit()
        val sp = spread
        if (sp == null && question.isBlank() && sig == null) p.remove("reading_v1")
        else p.putString("reading_v1", JSONObject().put("cards", JSONArray().also { a -> sp?.forEach { a.put(JSONObject().put("card", it.card).put("reversed", it.reversed)) } })
            .put("how", how).put("question", question).put("sig", sig ?: "").put("saved", saved).put("at", dealtAt).toString())
        p.apply()
    }

    /** Takes the cards up: a new reading starts from an empty table. */
    fun clear(ctx: Context) { spread = null; how = ""; question = ""; sig = null; saved = false; dealtAt = ""; loaded = true; save(ctx) }

    /** Forget what is in memory so the next load reads the phone's copy again (used by tests and after a restore). */
    fun forgetMemory() { spread = null; how = ""; question = ""; sig = null; saved = false; dealtAt = ""; loaded = false }
}

/** Where each of the ten cards lies in Waite's Celtic method (Pictorial Key, the diagram to pp. 299-305 of the owner's copy), in card widths and heights. */
private val CELTIC_AT = listOf(1f to 1.5f, 1f to 1.5f, 1f to 0.5f, 1f to 2.5f, 0f to 1.5f, 2f to 1.5f, 3.25f to 3f, 3.25f to 2f, 3.25f to 1f, 3.25f to 0f)

/**
 * The ten cards laid out as the cross and the staff. Every card is numbered and named; a touch opens it over the reading
 * ([onTap]), so the reading is never left. The second card lies across the first, as Waite directs.
 */
@Composable
fun CelticCross(sp: List<Tarot.Drawn>, positions: List<String>, img: (String) -> String, onTap: (Int) -> Unit) {
    val w = 62.dp; val h = 96.dp; val gapX = 14.dp; val gapY = 34.dp
    Box(Modifier.fillMaxWidth().padding(vertical = 6.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.size(w * 4.25f + gapX * 3.25f, h * 4 + gapY * 4)) {
            sp.take(10).forEachIndexed { i, c ->
                val (cx, cy) = CELTIC_AT[i]; val across = i == 1
                Column(Modifier.offset(x = (w + gapX) * cx, y = (h + gapY) * cy).width(w + gapX - 2.dp)
                    .semantics(mergeDescendants = true) { contentDescription = "Card ${i + 1}, ${positions.getOrNull(i) ?: ""}: ${c.card}, ${if (c.reversed) "reversed" else "upright"}" }
                    .clickable { onTap(i) }, horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(Modifier.size(w, h), contentAlignment = Alignment.Center) {
                        Box(if (across) Modifier.rotate(90f) else Modifier) { CardImage(img(c.card), c.reversed, h - 6.dp, 4, zoomable = false, onClick = { onTap(i) }) }
                        Box(Modifier.align(if (across) Alignment.CenterEnd else Alignment.TopStart).size(18.dp).background(Color(0xE6101018), CircleShape).border(1.dp, Gold, CircleShape), contentAlignment = Alignment.Center) {
                            Text("${i + 1}", fontSize = 12.sp, color = Gold) }
                    }
                    if (!across) Text(c.card + if (c.reversed) " ⟲" else "", fontSize = 12.sp, lineHeight = 10.sp, color = Ink, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
}

/** One card of the reading, opened over it: picture, position, name, way up and gist, with Previous and Next through the spread. */
@Composable
fun CardPeek(sp: List<Tarot.Drawn>, at: Int, positions: List<Pair<String, String>>, img: (String) -> String, gist: (String, Boolean) -> String,
             onMove: (Int) -> Unit, onFull: (Tarot.Drawn) -> Unit, onClose: () -> Unit) {
    val c = sp[at]; val pos = positions.getOrNull(at)
    Dialog(onDismissRequest = onClose, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxWidth(0.94f), shape = RoundedCornerShape(18.dp), color = Color(0xFF14121F)) {
            Column(Modifier.padding(14.dp).verticalScroll(net.magnum.ui.rememberKeptScrollState()), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("${at + 1} of ${sp.size}" + (pos?.first?.let { " · $it" } ?: ""), fontSize = 12.sp, color = Gold)
                Text(c.card, fontSize = 20.sp, color = Ink, textAlign = TextAlign.Center)
                Text(if (c.reversed) "reversed" else "upright", fontSize = 12.sp, color = Dim)
                Spacer(Modifier.height(6.dp))
                CardImage(img(c.card), c.reversed, 330.dp, 1, zoomable = true)
                pos?.second?.takeIf { it.isNotBlank() }?.let { Text(it, Modifier.padding(top = 6.dp), fontSize = 12.sp, color = Dim, textAlign = TextAlign.Center) }
                gist(c.card, c.reversed).takeIf { it.isNotBlank() }?.let { Text(it, Modifier.padding(top = 6.dp), fontSize = 13.sp, color = Ink, lineHeight = 18.sp) }
                Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton({ onMove(at - 1) }, enabled = at > 0) { Text("← Previous") }
                    TextButton({ onMove(at + 1) }, enabled = at < sp.lastIndex) { Text("Next →") }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton({ onFull(c) }) { Text("The card's full page") }
                    TextButton(onClose) { Text("Back to the reading") }
                }
            }
        }
    }
}
