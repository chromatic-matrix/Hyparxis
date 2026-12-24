package net.magnum.suite

import android.graphics.BitmapFactory
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Makes
import androidx.compose.ui.graphics.asImageBitmap
import net.magnum.ui.*

/** The Making Bench: everything the mined books tell the reader to make, each with its materials, figure, lettering, steps, the book's own drawing and a picture prompt. */
@Composable
fun MakesScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { runCatching { Makes.load(ctx) }.getOrNull() }; val clip = LocalClipboardManager.current
    var book by rememberSaveable { mutableStateOf("") }; var kind by rememberSaveable { mutableStateOf("") }; var q by rememberSaveable { mutableStateOf("") }
    var open by rememberSaveable { mutableStateOf<String?>(null) }; var perform by remember { mutableStateOf<Makes.Make?>(null) }; var copied by remember { mutableStateOf(false) }
    if (d == null) { Column(Modifier.fillMaxSize().statusBarsPadding()) { TopBar("The Making Bench", "", Gold, back); Text("This part is not in this build.", Modifier.padding(16.dp), color = Dim) }; return }
    perform?.let { m -> RitualPlayer(m.thing, "make:${m.id}", d.steps(m), Gold) { perform = null } }
    androidx.activity.compose.BackHandler(enabled = open != null) { open = null; copied = false }
    open?.let { id -> d.makes.firstOrNull { it.id == id }?.let { m -> val fig = remember(m.pic) { if (m.pic.isBlank()) null else Packs.file(ctx, m.pic) }
        LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
            item { TopBar(m.thing, "${m.kind.replaceFirstChar { it.uppercase() }} · ${d.source(m)}", Gold) { open = null; copied = false } }
            if (m.flag.isNotBlank()) item { Text((if (m.apart) "Kept apart, for study: " else "Caution: ") + m.flag, Modifier.padding(horizontal = 16.dp, vertical = 6.dp), color = Warn, fontSize = 14.sp, lineHeight = 20.sp) }
            item { Section("What it is for", Gold) { Text(m.use.ifBlank { "The book does not say." }, color = Ink, fontSize = 15.sp, lineHeight = 22.sp)
                listOf("Made of" to m.materials, "Form and size" to m.form, "Colours" to m.colours, "When it is made" to m.whenMade, "In place of what cannot be had" to m.substitute).forEach { (k, v) -> if (v.isNotBlank()) Text("$k: $v", Modifier.padding(top = 3.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) } } }
            if (m.figure.isNotBlank() || m.pic.isNotBlank()) item { Section("The figure", Gold) { if (m.figure.isNotBlank()) Text(m.figure, color = Ink, fontSize = 14.sp, lineHeight = 21.sp)
                if (m.figure.isNotBlank() && m.pic.isBlank()) { val clipP = androidx.compose.ui.platform.LocalClipboardManager.current; var copiedP by remember(m.id) { mutableStateOf(false) }
                    OutlinedButton({ clipP.setText(androidx.compose.ui.text.AnnotatedString(net.magnum.core.PicturePrompt.of(m.thing, m.figure, listOf(if (m.materials.isNotBlank()) "Made of: ${m.materials}." else "", if (m.colours.isNotBlank()) "Colours: ${m.colours}." else "").filter { it.isNotBlank() }.joinToString(" "), if (m.sure) m.inscription else ""))); copiedP = true }, Modifier.padding(top = 6.dp)) { Text(if (copiedP) "Prompt copied" else "Copy a picture prompt for this") } }
                if (fig != null) OutlinedButton({ SacredView.show(SeeItem("make_${m.id}", m.thing, "From your own copy", credit = "${d.source(m)}. The book's own drawing, from your copy, for your own use.", load = { runCatching { fig.inputStream().use { BitmapFactory.decodeStream(it) } }.getOrNull() })) }, Modifier.padding(top = 6.dp)) { Text("See the book's own drawing") }
                else if (m.pic.isNotBlank()) Text("The book prints a drawing of this. Add the picture pack \"The books' own figures\" to see it here.", Modifier.padding(top = 6.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp)
                /* a thing the book describes in words only: a picture made from that description (owner, 24 Dec 2026), told apart from the book's own drawings */
                val made = remember(m.id, Packs.generation.intValue) { if (m.pic.isNotBlank()) null else Packs.file(ctx, "art_hi/made_" + m.id.replace(Regex("[^A-Za-z0-9]"), "_") + ".webp") }
                if (made != null) { val bmp = remember(made) { runCatching { made.inputStream().use { android.graphics.BitmapFactory.decodeStream(it) } }.getOrNull() }
                    if (bmp != null) { androidx.compose.foundation.Image(bmp.asImageBitmap(), "${m.thing}, pictured from the book's description", Modifier.fillMaxWidth().padding(top = 8.dp).clickable(onClickLabel = "Open the picture large") {
                            SacredView.show(SeeItem("made_${m.id}", m.thing, "Pictured from the book's words", credit = "Made on Hugging Face from the description in ${d.source(m)}. It is a picture of what the words say, not the book's own drawing; where the two differ, the words rule.", load = { bmp })) }, contentScale = androidx.compose.ui.layout.ContentScale.FillWidth)
                        Text("Pictured from the book's description; not the book's own drawing.", color = Dim, fontSize = 12.sp, lineHeight = 17.sp) } } } }
            if (m.inscription.isNotBlank()) item { Section("The lettering", Gold) { Text(m.inscription, color = Ink, fontSize = 16.sp, lineHeight = 24.sp)
                Text(if (m.sure) "Copied from the page image of your copy, letter by letter." else "Not confirmed letter by letter" + (if (m.check.isNotBlank()) " (${m.check})" else "") + ". Go by the book's own drawing.", Modifier.padding(top = 4.dp), color = if (m.sure) Soft else Warn, fontSize = 12.sp, lineHeight = 17.sp) } }
            if (m.how.isNotEmpty()) item { Section("How it is made", Gold) { m.how.forEachIndexed { i, s -> Text(if (m.how.size > 1) "${i + 1}. $s" else s, Modifier.padding(vertical = 2.dp), color = Ink, fontSize = 15.sp, lineHeight = 22.sp) } } }
            if (m.consecration.isNotEmpty()) item { Section("How it is consecrated", Gold) { m.consecration.forEachIndexed { i, s -> Text(if (m.consecration.size > 1) "${i + 1}. $s" else s, Modifier.padding(vertical = 2.dp), color = Ink, fontSize = 15.sp, lineHeight = 22.sp) } } }
            if (m.rule.isNotBlank()) item { Section("The rule to work it out", Gold) { Text(m.rule, color = Ink, fontSize = 14.sp, lineHeight = 21.sp) } }
            if (!m.apart && (m.how.isNotEmpty() || m.consecration.isNotEmpty())) item { Button({ perform = m }, Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp)) { Text("Make it step by step", fontSize = 16.sp) } }
            if (m.kind !in setOf("mixture", "calculation", "table")) item { Section("A picture of it", Gold) { Text("A prompt for Gemini, Flow or ChatGPT, built from this page only. " + (if (m.inscription.isNotBlank() && !m.sure) "The lettering is not confirmed, so the prompt asks for the book's drawing to be attached and kept." else if (m.sure) "The lettering is given character for character." else "It carries no writing."), color = Soft, fontSize = 13.sp, lineHeight = 19.sp)
                Button({ clip.setText(AnnotatedString(d.prompt(m))); copied = true }, Modifier.padding(top = 6.dp)) { Text("Copy the picture prompt") }; if (copied) Text("Copied.", color = Gold, fontSize = 13.sp) } }
            item { Text("As ${d.source(m)} gives it, restated. Nothing here is added to the book.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp) }
            item { Spacer(Modifier.height(24.dp)) } }; return } }
    val list = remember(book, kind, q) { d.find(book, kind, q) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("The Making Bench", "${d.makes.size} things your books tell you to make", Gold, back) }
        item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("Find a thing or a purpose") }, singleLine = true) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { d.kinds.forEach { k -> FilterChip(kind == k, { kind = if (kind == k) "" else k }, { Text(k) }, Modifier.padding(end = 6.dp)) } } }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { d.books.forEach { (b, t) -> FilterChip(book == b, { book = if (book == b) "" else b }, { Text(t.take(28)) }, Modifier.padding(end = 6.dp)) } } }
        item { Text("${list.size} shown", Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = Dim, fontSize = 12.sp) }
        items(list, key = { it.id }) { m -> Column(Modifier.fillMaxWidth().clickable { open = m.id }.padding(horizontal = 16.dp, vertical = 8.dp)) { Text(m.thing, color = Ink, fontSize = 16.sp)
            Text(listOf(m.kind, m.use.take(90)).filter { it.isNotBlank() }.joinToString(" · "), color = Dim, fontSize = 12.sp, maxLines = 2); if (m.apart) Text("Kept apart", color = Warn, fontSize = 12.sp) } }
        item { Spacer(Modifier.height(24.dp)) } }
}
