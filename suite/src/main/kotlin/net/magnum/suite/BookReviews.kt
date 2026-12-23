package net.magnum.suite

import net.magnum.ui.FilterChip
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*
import org.json.JSONArray
import org.json.JSONObject

/**
 * What each reader found in a book, and what the owner decided about it (assets/book_reviews.json, tools/gen_book_reviews.py). He alone decides
 * which books are used; a decision made here is kept on the phone and wins over the one in the build. A book left out disappears from the lists
 * and the search of "In your books", never from the database.
 */
object BookReviews {
    data class Review(val id: String, val title: String, val what: String, val best: List<String>, val weak: List<String>, val suggest: String, val why: String, val decided: String, val on: String)
    val USES = listOf("all" to "Use all", "parts" to "Use parts", "out" to "Leave out")
    fun label(u: String) = USES.firstOrNull { it.first == u }?.second ?: "Not decided"
    @Volatile private var cache: Map<String, Review>? = null
    private fun JSONArray?.l() = if (this == null) emptyList() else List(length()) { optString(it) }
    fun parse(s: String): Map<String, Review> { val o = JSONObject(s); return o.keys().asSequence().associateWith { k -> o.getJSONObject(k).let { Review(k, it.optString("title"), it.optString("what"), it.optJSONArray("best").l(), it.optJSONArray("weak").l(), it.optString("suggest"), it.optString("why"), it.optString("decided"), it.optString("on")) } } }
    fun all(ctx: Context): Map<String, Review> = cache ?: runCatching { parse(ctx.assets.open("book_reviews.json").bufferedReader().use { it.readText() }) }.getOrDefault(emptyMap()).also { cache = it }
    private fun sp(ctx: Context) = ctx.getSharedPreferences("book_use", Context.MODE_PRIVATE)
    val changed = mutableIntStateOf(0)
    fun use(ctx: Context, id: String): String = sp(ctx).getString(id, null) ?: all(ctx)[id]?.decided.orEmpty()
    fun decide(ctx: Context, id: String, use: String) { sp(ctx).edit().putString(id, use).apply(); changed.intValue++ }
    fun leftOut(ctx: Context): Set<String> = (all(ctx).keys + sp(ctx).all.keys).filter { use(ctx, it) == "out" }.toSet()
    /** His decisions as plain text, to paste into the chat. */
    fun text(ctx: Context): String = all(ctx).values.sortedBy { it.title }.joinToString("\n") { "${it.title}: ${label(use(ctx, it.id))}" }
}

@Composable
internal fun ReviewCard(r: BookReviews.Review, title: Boolean) {
    val ctx = LocalContext.current; val n = BookReviews.changed.intValue; val use = remember(r.id, n) { BookReviews.use(ctx, r.id) }
    Folio(if (title) r.title else "Is this book worth using?", Gold, initiallyOpen = false, key = "rev_" + r.id + title, summary = "You: ${BookReviews.label(use)} · Reader: ${BookReviews.label(r.suggest)}") {
        Text(r.what, color = Ink, fontSize = 15.sp)
        Text("Best things", Modifier.padding(top = 10.dp), color = Gold, fontSize = 15.sp); r.best.forEach { Text("• $it", color = Ink, fontSize = 15.sp) }
        Text("Weak points", Modifier.padding(top = 10.dp), color = Gold, fontSize = 15.sp); r.weak.forEach { Text("• $it", color = Ink, fontSize = 15.sp) }
        if (r.why.isNotBlank()) Text("Reader's advice: ${BookReviews.label(r.suggest).lowercase()}. ${r.why}", Modifier.padding(top = 10.dp), color = Soft, fontSize = 14.sp)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) { BookReviews.USES.forEach { (k, t) -> FilterChip(use == k, { BookReviews.decide(ctx, r.id, k) }, { Text(t) }) } }
    }
}

@Composable
internal fun MlReviewsTab() {
    val ctx = LocalContext.current; val n = BookReviews.changed.intValue; val clip = LocalClipboardManager.current
    val all = remember { BookReviews.all(ctx).values.toList() }; val waiting = remember(n) { all.filter { BookReviews.use(ctx, it.id).isEmpty() }.map { it.id }.toSet() }
    LazyColumn(Modifier.fillMaxSize(), state = rememberKeptListState()) {
        item { Column(Modifier.padding(16.dp)) {
            Text(if (waiting.isEmpty()) "You have decided on all ${all.size} reviewed books. You can change your mind at any time." else "${waiting.size} of ${all.size} books wait for your decision.", color = Ink, fontSize = 16.sp)
            Text("A book you leave out is hidden from the lists and the search here. Nothing is deleted.", color = Dim, fontSize = 13.sp)
            TextButton({ clip.setText(AnnotatedString(BookReviews.text(ctx))) }) { Text("Copy my decisions") } } }
        items(all.sortedWith(compareBy({ it.id !in waiting }, { it.title })), key = { it.id }) { ReviewCard(it, true) }
        item { Spacer(Modifier.height(32.dp)) }
    }
}
