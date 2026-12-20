package net.magnum.ui

import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalContext
import net.magnum.core.Kept

/** A value kept while the app runs (rememberSaveable) and on the phone between runs (Kept, "kept_state"). [key] names it in the store.
 *  Drafts of typed text use keys "draft:<form>" and are emptied when the form is saved. */
@Composable
fun rememberKept(key: String, default: String? = null): MutableState<String?> {
    val ctx = LocalContext.current; val st = remember { Kept.Store(ctx) }
    val s = rememberSaveable(key) { mutableStateOf(st.string(key) ?: default) }
    LaunchedEffect(s.value) { st.putString(key, s.value) }
    return s
}

@Composable
fun rememberKeptText(key: String, default: String = ""): MutableState<String> {
    val ctx = LocalContext.current; val st = remember { Kept.Store(ctx) }
    val s = rememberSaveable(key) { mutableStateOf(st.string(key) ?: default) }
    LaunchedEffect(s.value) { st.putString(key, s.value) }
    return s
}

/** A number kept the same way (a tab). */
@Composable
fun rememberKeptInt(key: String, default: Int): MutableIntState {
    val ctx = LocalContext.current; val st = remember { Kept.Store(ctx) }
    val s = rememberSaveable(key) { mutableIntStateOf(st.string(key)?.toIntOrNull() ?: default) }
    LaunchedEffect(s.intValue) { st.putString(key, s.intValue.toString()) }
    return s
}

/** "Done today" marks on daily practice items; [tick] changes when one is toggled. */
object DoneToday {
    val tick = mutableIntStateOf(0)
    private fun day() = java.time.LocalDate.now(net.magnum.core.Settings.current.zone).toString()
    fun all(ctx: android.content.Context): Set<String> = Kept.Store(ctx).done(day())
    fun toggle(ctx: android.content.Context, id: String) { Kept.Store(ctx).toggleDone(day(), id); tick.intValue++ }
}
