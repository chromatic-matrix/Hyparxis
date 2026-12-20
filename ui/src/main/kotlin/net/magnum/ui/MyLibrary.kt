package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb

/**
 * "My library": the app opens the owner's OWN PDFs on the phone at the cited page, so the full text of every book is
 * readable beside the mined (paraphrased) data, without any book text being copied into the app. The owner picks his
 * books folder once; files are matched to the archive by exact file name, then by file size.
 */
object MyLibrary {
    private fun prefs(ctx: Context) = ctx.getSharedPreferences("my_library", Context.MODE_PRIVATE)
    fun uriFor(ctx: Context, archiveId: String): Uri? = prefs(ctx).getString("doc:$archiveId", null)?.let(Uri::parse)
    fun count(ctx: Context) = prefs(ctx).all.keys.count { it.startsWith("doc:") }
    fun folder(ctx: Context) = prefs(ctx).getString("tree", null)

    /** Walk the chosen folder tree, match PDFs to sources; returns matched count. */
    fun scan(ctx: Context, tree: Uri, sources: List<Triple<String, String, Long>>): Int {
        val found = mutableListOf<Triple<String, Long, Uri>>()
        val cr = ctx.contentResolver
        fun walk(docId: String, depth: Int) {
            if (depth > 8) return
            val kids = DocumentsContract.buildChildDocumentsUriUsingTree(tree, docId)
            cr.query(kids, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID, DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE, DocumentsContract.Document.COLUMN_SIZE), null, null, null)?.use { c ->
                while (c.moveToNext()) {
                    val id = c.getString(0); val name = c.getString(1) ?: ""; val mime = c.getString(2) ?: ""
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) walk(id, depth + 1)
                    else if (name.endsWith(".pdf", true)) found += Triple(name, c.getLong(3), DocumentsContract.buildDocumentUriUsingTree(tree, id))
                }
            }
        }
        walk(DocumentsContract.getTreeDocumentId(tree), 0)
        val byName = found.groupBy { it.first.lowercase() }; val bySize = found.groupBy { it.second }
        val e = prefs(ctx).edit(); var n = 0
        for ((aid, fname, bytes) in sources) {
            val hit = byName[fname.lowercase()]?.firstOrNull() ?: bySize[bytes]?.singleOrNull()?.takeIf { bytes > 0 }
            if (hit != null) { e.putString("doc:$aid", hit.third.toString()); n++ }
        }
        e.putString("tree", tree.toString()).apply(); return n
    }
}

/** Opens one of the owner's PDFs at [page] (1-based PDF page). */
@Composable
fun BookPageViewer(uri: Uri, title: String, page: Int, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val pfd = remember(uri) { runCatching { ctx.contentResolver.openFileDescriptor(uri, "r") }.getOrNull() }
    val renderer = remember(pfd) { pfd?.let { runCatching { PdfRenderer(it) }.getOrNull() } }
    DisposableEffect(renderer) { onDispose { runCatching { renderer?.close(); pfd?.close() } } }
    var p by remember { mutableIntStateOf(page) }
    var scale by remember { mutableFloatStateOf(1f) }; var off by remember { mutableStateOf(androidx.compose.ui.geometry.Offset.Zero) }
    var bmp by remember { mutableStateOf<Bitmap?>(null) }
    LaunchedEffect(renderer, p) {
        val r = renderer ?: return@LaunchedEffect
        bmp = withContext(Dispatchers.IO) { synchronized(r) { runCatching { r.openPage((p - 1).coerceIn(0, r.pageCount - 1)).use { pg ->
            Bitmap.createBitmap(pg.width * 2, pg.height * 2, Bitmap.Config.ARGB_8888).also { it.eraseColor(android.graphics.Color.WHITE); pg.render(it, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY) } } }.getOrNull() } }
    }
    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Night)) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(title, Modifier.weight(1f), fontSize = 14.sp, color = Gold, maxLines = 2)
                TextButton(onClick = onClose) { Text("Close") }
            }
            val key = remember(uri) { "bm:" + uri.toString().hashCode() }
            val prefs = remember { ctx.getSharedPreferences("my_library_notes", android.content.Context.MODE_PRIVATE) }
            var marks by remember(key) { mutableStateOf(prefs.getString(key, "")!!.split(',').mapNotNull { it.toIntOrNull() }.toSortedSet()) }
            var note by remember(key, p) { mutableStateOf(prefs.getString("$key:$p", "")!!) }
            var showNote by rememberSaveable { mutableStateOf(false) }
            var jump by rememberSaveable { mutableStateOf("") }
            if (renderer != null) Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                TextButton({ marks = (if (p in marks) marks - p else marks + p).toSortedSet(); prefs.edit().putString(key, marks.joinToString(",")).apply() }) { Text(if (p in marks) "★ Bookmarked" else "☆ Bookmark") }
                TextButton({ showNote = !showNote }) { Text(if (note.isBlank()) "✎ Note" else "✎ Note •") }
                OutlinedTextField(jump, { jump = it.filter(Char::isDigit) }, Modifier.width(84.dp), singleLine = true, label = { Text("Page") })
                TextButton({ jump.toIntOrNull()?.let { p = it.coerceIn(1, renderer.pageCount); scale = 1f; off = androidx.compose.ui.geometry.Offset.Zero } }) { Text("Go") }
            }
            if (marks.isNotEmpty()) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp)) {
                marks.forEach { m -> AssistChip({ p = m; scale = 1f; off = androidx.compose.ui.geometry.Offset.Zero }, { Text("p.$m") }, Modifier.padding(end = 4.dp)) } }
            if (showNote) OutlinedTextField(note, { note = it; prefs.edit().putString("$key:$p", it).apply() }, Modifier.fillMaxWidth().padding(8.dp), label = { Text("Your note on page $p (kept on this phone)") })
            if (renderer == null) Text("Can't open this file. Re-choose your library folder in My library.", Modifier.padding(16.dp), color = Dim)
            else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    TextButton({ p = (p - 1).coerceAtLeast(1); scale = 1f; off = androidx.compose.ui.geometry.Offset.Zero }) { Text("‹ Prev") }
                    Text("PDF page $p of ${renderer.pageCount}", color = Color.White, fontSize = 13.sp)
                    TextButton({ p = (p + 1).coerceAtMost(renderer.pageCount); scale = 1f; off = androidx.compose.ui.geometry.Offset.Zero }) { Text("Next ›") }
                }
                Box(Modifier.fillMaxSize().pointerInput(Unit) { detectTransformGestures { _, pan, zoom, _ -> scale = (scale * zoom).coerceIn(1f, 6f); off += pan } }) {
                    bmp?.let { Image(it.asImageBitmap(), title, Modifier.fillMaxSize().graphicsLayer { scaleX = scale; scaleY = scale; translationX = off.x; translationY = off.y }) }
                }
            }
        }
    }
}

/** Pick the books folder, scan, list matched books. */
@Composable
fun MyLibraryScreen(core: CoreDb, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var status by remember { mutableStateOf(if (MyLibrary.folder(ctx) == null) "No folder chosen yet." else "${MyLibrary.count(ctx)} of your books matched.") }
    var tick by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf<Pair<Uri, String>?>(null) }
    val sources = remember { core.sourceFiles() }
    var busy by remember { mutableStateOf<Uri?>(null) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) { runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }; busy = uri }
    }
    LaunchedEffect(busy) { val u = busy ?: return@LaunchedEffect; status = "Scanning…"
        val n = withContext(Dispatchers.IO) { runCatching { MyLibrary.scan(ctx, u, sources) }.getOrDefault(-1) }
        status = if (n < 0) "Could not read that folder." else "$n of your ${sources.size} archived books found and linked."; busy = null; tick++ }
    val matched = remember(tick) { sources.mapNotNull { (aid, f, _) -> MyLibrary.uriFor(ctx, aid)?.let { Triple(aid, core.sourceTitle(aid), it) } }.sortedBy { it.second } }
    LazyColumn(Modifier.fillMaxSize().background(Base), state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("My library", "Your own PDFs, opened at the cited page", onBack = onBack) }
        item { Section("Your books folder") {
            Text("Choose the folder on this phone that holds your ebooks (subfolders included). The app only reads them to show pages; nothing is copied or sent anywhere.", fontSize = 12.sp, color = Dim)
            Button({ pick.launch(null) }) { Text(if (MyLibrary.folder(ctx) == null) "Choose folder" else "Choose again / rescan") }
            Text(status, Modifier.padding(top = 6.dp), fontSize = 13.sp, color = Gold)
        } }
        if (matched.isEmpty()) item { EmptyLine(if (MyLibrary.folder(ctx) == null) "No books yet. Choose the folder that holds your ebooks above." else "None of the books in the folder matches the library list. Choose again or rescan.") }
        items(matched) { (aid, t, u) -> Text(t, Modifier.fillMaxWidth().clickable { open = u to t }.padding(horizontal = 16.dp, vertical = 10.dp), fontSize = 14.sp) }
    }
    open?.let { (u, t) -> BookPageViewer(u, t, 1) { open = null } }
}

/** A small "Open my copy" button for any source + page, shown only when that book is linked. */
@Composable
fun OpenMyCopy(archiveId: String, title: String, page: Int) {
    val ctx = LocalContext.current
    val uri = remember(archiveId) { MyLibrary.uriFor(ctx, archiveId) } ?: return
    var show by rememberSaveable { mutableStateOf(false) }
    TextButton({ show = true }) { Text("Open my copy · p. $page", fontSize = 12.sp) }
    if (show) BookPageViewer(uri, title, page) { show = false }
}

/** Link one book to a PDF the owner picks (when the folder scan did not match it). */
fun MyLibrary.link(ctx: Context, archiveId: String, uri: Uri) {
    runCatching { ctx.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    ctx.getSharedPreferences("my_library", Context.MODE_PRIVATE).edit().putString("doc:$archiveId", uri.toString()).apply()
}

/** Renders pdf page [page] (1-based) of [uri] at [widthPx] wide; null if it cannot be read. */
fun renderPdfPage(ctx: Context, uri: Uri, page: Int, widthPx: Int = 1200): android.graphics.Bitmap? = runCatching {
    ctx.contentResolver.openFileDescriptor(uri, "r")!!.use { pfd -> android.graphics.pdf.PdfRenderer(pfd).use { r ->
        if (page < 1 || page > r.pageCount) return null
        r.openPage(page - 1).use { pg -> val s = widthPx.toFloat() / pg.width
            val bmp = android.graphics.Bitmap.createBitmap(widthPx, (pg.height * s).toInt().coerceAtLeast(1), android.graphics.Bitmap.Config.ARGB_8888)
            bmp.eraseColor(android.graphics.Color.WHITE)
            pg.render(bmp, null, android.graphics.Matrix().apply { postScale(s, s) }, android.graphics.pdf.PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY); bmp } } }
}.getOrNull()

/**
 * The rite as printed: the cited pages of the owner's own copy, rendered in place (RIGHTS-02 original source reader).
 * The words are read from the owner's file on the phone; nothing of the book is stored in the app. Unlinked: a button to
 * link that book's PDF. Tap a page to open the full viewer there.
 */
@Composable
fun SourcePagesInline(archiveId: String, title: String, pages: List<Int>, accent: androidx.compose.ui.graphics.Color = Gold) {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    val uri = remember(archiveId, tick) { MyLibrary.uriFor(ctx, archiveId) }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { u -> if (u != null) { MyLibrary.link(ctx, archiveId, u); tick++ } }
    val shown = pages.distinct().sorted().take(8)
    if (uri == null) {
        Text("Your copy of $title is not linked on this phone yet. Link it once and the full printed words of this rite appear here, page by page.", fontSize = 13.sp, color = Soft)
        Row { Button({ pick.launch(arrayOf("application/pdf")) }) { Text("Choose the PDF of this book") } }
        Text("Or link your whole books folder in Archive → My library.", fontSize = 12.sp, color = Dim)
        return
    }
    var full by remember { mutableStateOf<Int?>(null) }
    shown.forEach { p ->
        val bmp by produceState<android.graphics.Bitmap?>(null, uri, p) { value = withContext(Dispatchers.IO) { renderPdfPage(ctx, uri, p) } }
        Text("p. $p", color = accent, fontSize = 12.sp, modifier = Modifier.padding(top = 6.dp))
        bmp?.let { androidx.compose.foundation.Image(it.asImageBitmap(), "Page $p of $title", Modifier.fillMaxWidth().clickable { full = p }) }
            ?: Text("Opening page $p…", color = Dim, fontSize = 12.sp)
    }
    if (pages.size > shown.size) Text("${pages.size - shown.size} more pages: open the full viewer.", fontSize = 12.sp, color = Dim)
    full?.let { p -> BookPageViewer(uri, title, p) { full = null } }
}
