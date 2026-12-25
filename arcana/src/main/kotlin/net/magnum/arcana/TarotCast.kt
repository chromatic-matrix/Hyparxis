package net.magnum.arcana

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import net.magnum.core.*
import net.magnum.ui.*
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * The owner's own tarot pack, kept on the phone between readings exactly as it was left: its order and which cards lie reversed
 * (core/Casting.kt, [Pack]). Every reading in the app is dealt from the top of this one pack after it has been shuffled and cut.
 */
object TarotPack {
    private const val KEY = "pack_v1"
    private fun p(ctx: Context) = ctx.getSharedPreferences("tarot", Context.MODE_PRIVATE)
    /** [deck] null = the Tarot; another name keeps that deck's own pack (your oracle or custom decks). */
    fun load(ctx: Context, names: List<String>, deck: String? = null) = Pack(names, p(ctx).getString(deck?.let { "$KEY:$it" } ?: KEY, null))
    fun save(ctx: Context, pack: Pack, deck: String? = null) { p(ctx).edit().putString(deck?.let { "$KEY:$it" } ?: KEY, pack.save()).apply() }
    fun forget(ctx: Context) { p(ctx).edit().remove(KEY).apply() }
    /** Reversed cards in use (Waite) or not (Golden Dawn, Thoth: the reading goes by dignity). */
    fun reversals(ctx: Context) = p(ctx).getBoolean("reversals", true)
    fun setReversals(ctx: Context, on: Boolean) { p(ctx).edit().putBoolean("reversals", on).apply() }
    /** Daily cards kept on this phone: how many came upright and how many reversed. */
    fun dailyTally(ctx: Context): Pair<Int, Int> {
        val v = p(ctx).all.filterKeys { it.startsWith("day:") }.values.map { it.toString() }
        return v.count { it.endsWith("|false") } to v.count { it.endsWith("|true") }
    }
}

data class CastResult(val cards: List<Tarot.Drawn>, val receipt: String)

/** Waite's notes on the practice of divination, word for word (The Pictorial Key to the Tarot, 1911, public domain; the owner's copy p. 123). */
val WAITE_NOTES = listOf(
    "Before beginning the operation, formulate your question definitely, and repeat it aloud.",
    "Make your mind as blank as possible while shuffling the cards.",
    "Put out of the mind personal bias and preconceived ideas as far as possible, or your judgment will be tinctured thereby.",
    "On this account it is more easy to divine correctly for a stranger than for yourself or a friend.")

private val BackDeep = Color(0xFF17143A)

private fun DrawScope.cardBack(center: Offset, w: Float, h: Float, turnDeg: Float = 0f, layers: Int = 1) {
    rotate(turnDeg, center) {
        for (i in layers - 1 downTo 0) {
            val o = i * 2.2f; val tl = Offset(center.x - w / 2 + o, center.y - h / 2 + o)
            drawRoundRect(BackDeep, tl, Size(w, h), CornerRadius(w * 0.08f))
            drawRoundRect(Gold.copy(alpha = if (i == 0) 0.9f else 0.35f), tl, Size(w, h), CornerRadius(w * 0.08f), style = Stroke(if (i == 0) 2.4f else 1.2f))
        }
        val tl = Offset(center.x - w / 2, center.y - h / 2); val m = w * 0.12f
        drawRoundRect(Gold.copy(alpha = 0.45f), Offset(tl.x + m, tl.y + m), Size(w - 2 * m, h - 2 * m), CornerRadius(w * 0.04f), style = Stroke(1.4f))
        val d = Path().apply { moveTo(center.x, center.y - h * 0.30f); lineTo(center.x + w * 0.26f, center.y); lineTo(center.x, center.y + h * 0.30f); lineTo(center.x - w * 0.26f, center.y); close() }
        drawPath(d, Gold.copy(alpha = 0.55f), style = Stroke(1.6f))
        // a mark at one end only, so a packet turned end for end can be seen to have turned
        drawCircle(Gold.copy(alpha = 0.8f), w * 0.035f, Offset(center.x, center.y - h * 0.38f))
        drawCircle(Gold.copy(alpha = 0.25f), w * 0.11f, center, style = Stroke(1.2f))
    }
}

/** The pack lying face down. [riffle] and [turn] run 0..1 while those motions are shown. */
@Composable
private fun PackView(riffle: Float, turn: Float, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxWidth().height(210.dp).semantics { contentDescription = "The pack, face down. Swipe across it to riffle." }) {
        val h = size.height * 0.80f; val w = h * 0.62f; val c = center
        val s = sin(Math.PI * riffle).toFloat()
        if (riffle > 0f && riffle < 1f) {
            val gap = w * 0.62f * s
            cardBack(Offset(c.x - gap, c.y), w, h, -9f * s, layers = 4); cardBack(Offset(c.x + gap, c.y), w, h, 9f * s, layers = 4)
        } else if (turn > 0f && turn < 1f) {
            val lift = sin(Math.PI * turn).toFloat() * h * 0.18f
            cardBack(Offset(c.x, c.y + h * 0.03f), w, h, 0f, layers = 4)
            translate(0f, -lift) { cardBack(Offset(c.x - w * 0.04f, c.y - h * 0.03f), w, h, 180f * turn, layers = 3) }
        } else cardBack(c, w, h, 0f, layers = 7)
    }
}

/** The pack seen from the side: touch it where you would cut. The left end is the top of the pack. */
@Composable
private fun CutStrip(n: Int, onCut: (Int) -> Unit) {
    Canvas(Modifier.fillMaxWidth().height(64.dp).padding(horizontal = 18.dp, vertical = 8.dp)
        .semantics { contentDescription = "The pack from the side. Touch where you would cut." }
        .pointerInput(n) { detectTapGestures { o -> onCut(((o.x / size.width) * n).roundToInt().coerceIn(1, n - 1)) } }) {
        val step = size.width / n
        for (i in 0 until n) drawLine(Gold.copy(alpha = if (i % 2 == 0) 0.85f else 0.45f), Offset(i * step + step / 2, 0f), Offset(i * step + step / 2, size.height), (step * 0.62f).coerceAtLeast(1f))
    }
}

/**
 * The reading's shuffle, done by the querent. Riffle by swiping across the pack or with the button; turn some cards round if reversed cards
 * are in use; cut by touching the pack where you would cut it; then turn up the top card or deal from the top. "For me" carries out
 * Waite's "shuffle and cut three times". Every touch on this screen, and the phone's movement in the hand, is stirred into the pool
 * that the riffles draw on. Nothing about the result exists before these acts.
 */
@Composable
fun TarotCast(names: List<String>, count: Int, title: String, without: Set<String> = emptySet(), deck: String? = null, reversalsOverride: Boolean? = null, onDone: (CastResult) -> Unit, onCancel: () -> Unit) {
    val ctx = LocalContext.current
    val pool = rememberPool()
    val reversals = remember { reversalsOverride ?: TarotPack.reversals(ctx) }
    val pack = remember { TarotPack.load(ctx, names, deck).also { it.takeUp(); if (!reversals) it.allUpright() } }
    var tick by remember { mutableIntStateOf(0) }
    var byHand by rememberSaveable { mutableStateOf(false) }
    var cutting by rememberSaveable { mutableStateOf(false) }
    val riffleAnim = remember { Animatable(0f) }; val turnAnim = remember { Animatable(0f) }
    val scope = rememberCoroutineScope(); val haptic = LocalHapticFeedback.current
    fun riffle() { pool.stir(System.nanoTime()); pack.riffle(pool); byHand = true; tick++; haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        scope.launch { riffleAnim.snapTo(0.01f); riffleAnim.animateTo(1f, tween(420)) } }
    fun turnSome() { pool.stir(System.nanoTime()); pack.turnPacket(0, pack.handCut(pool)); byHand = true; tick++; haptic.performHapticFeedback(HapticFeedbackType.LongPress)
        scope.launch { turnAnim.snapTo(0.01f); turnAnim.animateTo(1f, tween(520)) } }
    fun cutAt(k: Int) { pool.stir(System.nanoTime(), k.toLong()); pack.cut(k); byHand = true; cutting = false; tick++; haptic.performHapticFeedback(HapticFeedbackType.LongPress) }
    fun forMe() { pool.stir(System.nanoTime()); Casting.waite(pack, pool, reversals, riffles = maxOf(4, (Casting.enough(names.size) + 2) / 3)); tick++
        scope.launch { repeat(3) { riffleAnim.snapTo(0.01f); riffleAnim.animateTo(1f, tween(300)) } } }
    Dialog(onCancel, DialogProperties(usePlatformDefaultWidth = false)) {
        Surface(Modifier.fillMaxSize().stirTouches(pool), color = Base) {
            Column(Modifier.verticalScroll(net.magnum.ui.rememberKeptScrollState()).padding(bottom = 28.dp)) {
                TopBar(title, "Your own pack, face down · ${names.size - without.size} cards", onBack = onCancel)
                Section("Before you begin") {
                    WAITE_NOTES.forEachIndexed { i, n -> Text("${i + 1}. $n", Modifier.padding(vertical = 2.dp), fontSize = 13.sp, fontStyle = FontStyle.Italic, lineHeight = 18.sp) }
                    Text("A. E. Waite, The Pictorial Key to the Tarot (1911), notes on the practice of divination; your copy, p. 123.", fontSize = 12.sp, color = Dim)
                }
                PackView(riffleAnim.value, turnAnim.value, Modifier.pointerInput(Unit) { detectDragGestures(onDragEnd = { riffle() }) { _, _ -> } })
                Column(Modifier.padding(horizontal = 16.dp)) {
                    Text(tick.let { "Riffles ${pack.riffles} · packets turned round ${pack.turned} · cuts ${pack.cuts.size}" }, fontSize = 14.sp, color = Gold)
                    Row {
                        Button({ riffle() }, Modifier.padding(end = 6.dp)) { Text("Riffle") }
                        if (reversals) OutlinedButton({ turnSome() }, Modifier.padding(end = 6.dp)) { Text("Turn some round") }
                        OutlinedButton({ cutting = !cutting }) { Text("Cut") }
                    }
                    if (cutting) {
                        Text("Touch the pack where you would cut it. The left end is the top.", fontSize = 12.sp, color = Dim)
                        CutStrip(pack.size) { cutAt(it) }
                        TextButton({ cutAt(pack.handCut(pool)) }) { Text("Cut for me") }
                    }
                    PoolLine(pool, tick)
                    HorizontalDivider(Modifier.padding(vertical = 10.dp), color = Gold.copy(alpha = 0.25f))
                    OutlinedButton({ forMe() }) { Text("Shuffle and cut three times for me") }
                    Text("Waite's wording for the Celtic method: \"shuffle and cut the rest of the pack three times, keeping the faces of the cards downwards\" (p. 118)." +
                        (if (reversals) " One half is turned round in each shuffle, as his alternative method says: \"turn some of the cards round, so as to invert their tops\" (p. 121)." else ""), fontSize = 12.sp, color = Dim)
                    Button(enabled = tick.let { pack.riffles > 0 }, modifier = Modifier.padding(top = 12.dp), onClick = {
                        pool.stir(System.nanoTime()); val cards = pack.top(count, without); TarotPack.save(ctx, pack, deck)
                        onDone(CastResult(cards, pack.receipt(pool, reversals, byHand)))
                    }) { Text(if (count == 1) "Turn up the top card" else "Deal the first $count cards") }
                    if (tick.let { pack.riffles == 0 }) Text("Shuffle first: with no shuffle the card on top is simply the one left there last time" + (if (pack.fresh) " (in a new pack, the first card of the printed order)." else "."), fontSize = 12.sp, color = Dim)
                    Text("How this works. The pack is a real object in the app: " + (if (pack.fresh) "this one is new, in printed order, every card upright. " else "it lies as you left it after your last reading. ") +
                        "A riffle cuts it near the middle and lets the two halves fall together the way hands do (the Gilbert-Shannon-Reeds model); about ${Casting.enough(names.size)} riffles mix ${names.size} cards thoroughly. " +
                        "A card lies reversed only if a packet holding it has been turned end for end. " + (if (reversals) "" else "You have reversed cards switched off, so every card is kept upright. ") +
                        "The riffles draw on your touches and the movement of the phone in your hand as well as the phone's own generator, and the card is whatever lies on top when you turn it up.", Modifier.padding(top = 10.dp), fontSize = 12.sp, color = Dim, lineHeight = 15.sp)
                }
            }
        }
    }
}
