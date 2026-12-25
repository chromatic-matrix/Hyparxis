package net.magnum.suite

import net.magnum.ui.FilterChip
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.arcana.Decks
import net.magnum.arcana.trumpForPath
import net.magnum.core.CoreDb
import net.magnum.core.gsFor
import net.magnum.ui.Gold
import java.io.File

/**
 * Tarot cards for the AR engines: the bundled Tarot of the Golden Serpent, or any deck the owner has imported into the app from his own
 * files (Grimoire, Tarot, Decks: the Thoth and Rider-Waite-Smith decks come in that way and stay in the app's private storage).
 * Cards are used as the doors on the paths of the Tree and as a door-sized card to stand or sit before.
 */
internal class ArTarot(private val ctx: Context, core: CoreDb) {
    private val alts = runCatching { core.tarotAlts() }.getOrDefault(emptyMap())
    val cards: List<String> = runCatching { core.tarot().map { it[0] } }.getOrDefault(emptyList())
    val decks: List<Pair<String, String>> = listOfNotNull(if (Decks.hasStone(ctx)) Decks.STONE to "Golden Serpent in stone" else null, if (Decks.upgraded(ctx).isNotEmpty()) Decks.UPGRADED to "Golden Serpent, upgraded" else null, "gs" to "Golden Serpent") + runCatching { Decks.list(ctx).map { it.id to it.name } }.getOrDefault(emptyList())
    fun trump(path: Int): String = trumpForPath(path)
    fun title(card: String) = alts[card]?.let { a -> listOf(a.gsName, a.gdTitle).filter { it.isNotBlank() }.joinToString(" · ") }.orEmpty()
    fun meaning(card: String) = alts[card]?.gdMeaning.orEmpty()
    /** The card's picture in the chosen deck, or null if that deck has no picture for it. */
    fun bitmap(deck: String, card: String, maxDim: Int = 1104): Bitmap? = runCatching {
        val best = if (deck == Decks.UPGRADED) Decks.versions(ctx, card).let { v -> val n = Decks.choice(ctx, card); if (n < 0) null else v.getOrNull(n) ?: v.firstOrNull() } else if (deck == Decks.STONE) Decks.stonePath(card).takeIf { net.magnum.ui.Packs.has(ctx, it) }?.let { Decks.Version(it, "") } else null
        if (best != null) asset(ctx, best.path, maxDim)
        else if (deck == "gs" || deck == Decks.UPGRADED || deck == Decks.STONE || deck.isBlank()) gsFor(card, alts, false)?.image?.takeIf { it.isNotBlank() }?.let { asset(ctx, it, maxDim) }
        else Decks.list(ctx).firstOrNull { it.id == deck }?.let { d -> d.cards[card]?.let { name -> val f = File(d.dir, name)
            val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }; BitmapFactory.decodeFile(f.path, o); var s = 1; while (maxOf(o.outWidth, o.outHeight) / s > maxDim) s *= 2
            BitmapFactory.decodeFile(f.path, BitmapFactory.Options().apply { inSampleSize = s }) } } }.getOrNull()
}

/** Deck, card and size, and the button that stands the card before the operator. Shared by both AR engines. */
@Composable
internal fun TarotPicker(tarot: ArTarot, deck: String, card: String, height: Float, onDeck: (String) -> Unit, onCard: (String) -> Unit, onHeight: (Float) -> Unit, stand: () -> Unit, clear: (() -> Unit)?) {
    var q by remember { mutableStateOf("") }
    Chips(tarot.decks, deck, onDeck)
    if (tarot.decks.size <= 2) Text("To use your Thoth or Rider-Waite-Smith deck here, import its pictures once under Grimoire, Tarot, Decks; they then appear in this row.", color = Color(0xFF9A93B0), fontSize = 12.sp)
    OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), singleLine = true, label = { Text("Find a card (78)") }, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } })
    LazyRow { items(tarot.cards.filter { q.isBlank() || it.contains(q, true) }) { c -> FilterChip(c == card, { onCard(c) }, { Text(c, maxLines = 1) }, Modifier.padding(2.dp)) } }
    Text(listOf(card, tarot.title(card)).filter { it.isNotBlank() }.joinToString(" · "), color = Gold, fontSize = 14.sp)
    tarot.meaning(card).takeIf { it.isNotBlank() }?.let { Text(it, color = Color.White, fontSize = 13.sp, maxLines = 3) }
    Chips(listOf(2.0f to "Door, 2 m", 1.2f to "Seated, 1.2 m", 0.6f to "Altar, 60 cm", 0.3f to "Card, 30 cm"), height, onHeight)
    Row(Modifier.horizontalScroll(rememberScrollState())) { Button(stand, Modifier.padding(2.dp)) { Text("Stand it before me") }; if (clear != null) OutlinedButton(clear, Modifier.padding(2.dp)) { Text("Take it away") } }
}
