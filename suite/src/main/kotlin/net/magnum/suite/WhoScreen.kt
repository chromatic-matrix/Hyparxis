package net.magnum.suite

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.magnum.core.Myths
import net.magnum.core.Who
import net.magnum.ui.*

/** The families of the gods: any name in any spelling, its kin drawn as a tree, how two figures are related, and which gods of every people hold one office. From Coleman's dictionary by program (core/Who.kt). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WhoScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d by produceState<Who.Data?>(null) { value = withContext(Dispatchers.IO) { runCatching { Who.load(ctx) }.getOrNull() } }
    var tab by rememberSaveable { mutableIntStateOf(0) }; var q by rememberSaveable { mutableStateOf("") }; var open by rememberSaveable { mutableIntStateOf(-1) }; var trail by rememberSaveable { mutableStateOf(listOf<Int>()) }
    var a by rememberSaveable { mutableIntStateOf(-1) }; var b by rememberSaveable { mutableIntStateOf(-1) }; var office by rememberSaveable { mutableStateOf("") }
    val x = d; fun go(i: Int) { if (open >= 0 && open != i) trail = trail + open; open = i }
    fun up() { if (trail.isNotEmpty()) { open = trail.last(); trail = trail.dropLast(1) } else open = -1 }
    if (x == null) { Column(Modifier.fillMaxSize().statusBarsPadding()) { TopBar("The families of the gods", null, Gold, back); Text("Opening the dictionary…", Modifier.padding(16.dp), color = Soft) }; return }
    if (open in x.all.indices) { androidx.activity.compose.BackHandler { up() }; WhoPage(x, x.all[open], { go(it) }, { office = it; tab = 2; open = -1; trail = emptyList() }, { a = it; b = -1; tab = 1; open = -1; trail = emptyList() }) { up() }; return }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("The families of the gods", "${"%,d".format(x.all.size)} figures, places and things of the world's myths", Gold, back) }
        item { Row(Modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp)) { listOf("Find", "How are they related?", "Who rules what").forEachIndexed { i, t -> FilterChip(tab == i, { tab = i }, { Text(t) }, Modifier.padding(end = 6.dp)) } } }
        when (tab) {
            0 -> { item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(16.dp, 6.dp), label = { Text("Any name, in any spelling") }, singleLine = true) }
                if (q.isBlank()) item { Section("Begin with", Gold) { FlowRow { listOf("Hermes" to "Greek", "Thoth" to "Egyptian", "Odin" to "Norse", "Freya" to "Norse", "Inanna" to "Mesopotamian", "Shiva" to "Hindu", "Lugh" to "Irish", "Quetzalcoatl" to "Central American", "Amaterasu" to "Japanese").forEach { (n, p) -> x.named(n, p).maxByOrNull { it.kin.size }?.let { o -> AssistChip({ go(o.i) }, { Text(o.name, color = Ink) }, Modifier.padding(end = 6.dp)) } } } } }
                items(x.find(q), key = { it.i }) { WhoRow(it) { go(it.i) } } }
            1 -> { item { Text("Choose two figures. The app follows the lines of kinship from one to the other and tells you the shortest road.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
                item { WhoPick(x, "The first", a) { a = it } }; item { WhoPick(x, "The second", b) { b = it } }
                if (a >= 0 && b >= 0) item { val r = remember(a, b) { x.road(a, b) }; Section("${x.all[a].name} and ${x.all[b].name}", Gold) {
                    if (r == null) Text("The dictionary gives no line of kinship between them.", color = Ink, fontSize = 16.sp, lineHeight = 23.sp) else if (r.isEmpty()) Text("They are the same figure.", color = Ink, fontSize = 16.sp) else {
                        x.blood(r)?.let { w -> Text("${x.all[a].name} is ${x.all[b].name}'s $w.", color = Gold, fontSize = 20.sp, lineHeight = 27.sp) }
                        x.say(r).forEachIndexed { i, t -> Text("${i + 1}. $t", Modifier.fillMaxWidth().clickable { go(r[i].to) }.padding(vertical = 5.dp), color = Ink, fontSize = 16.sp, lineHeight = 23.sp) }
                        Text("This is the shortest road, and there may be others. Myths give rival parents to many figures; \"some say\" marks those the dictionary itself doubts.", Modifier.padding(top = 6.dp), color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } } } }
            else -> { if (office.isBlank()) { item { Text("Choose an office to see who holds it among each people, and how often it is a goddess and how often a god.", Modifier.padding(16.dp, 8.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
                    item { FlowRow(Modifier.padding(horizontal = 12.dp)) { x.offices.take(110).forEach { (o, n) -> AssistChip({ office = o }, { Text("$o  $n", color = Ink) }, Modifier.padding(end = 6.dp)) } } } }
                else { val h = x.holders(office); val sx = x.sexes(office); val f = sx.sumOf { it.second }; val m = sx.sumOf { it.third }
                    item { Row(Modifier.padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) { TextButton({ office = "" }) { Text("All offices") }; Text(office.replaceFirstChar { it.uppercase() }, color = Gold, fontSize = 20.sp) } }
                    if (f + m > 0) item { Section("Goddess or god", Gold) { Text("$f goddesses and $m gods among the ${h.values.sumOf { it.size }} whose entries show it.", color = Ink, fontSize = 16.sp, lineHeight = 23.sp)
                        sx.sortedByDescending { it.second + it.third }.take(12).forEach { (p, w, g) -> Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) { Text(p, Modifier.width(128.dp), color = Ink, fontSize = 13.sp, lineHeight = 17.sp)
                            Row(Modifier.weight(1f).height(14.dp)) { if (w > 0) Box(Modifier.weight(w.toFloat()).fillMaxHeight().background(Color(0xFFB9A7E8))); if (g > 0) Box(Modifier.weight(g.toFloat()).fillMaxHeight().background(Color(0xFFD9A441))) }; Text("$w / $g", Modifier.width(54.dp), color = Soft, fontSize = 12.sp, textAlign = TextAlign.End) } }
                        Text("Violet: goddesses. Gold: gods. A count of one dictionary's entries, so it shows what that book gathered, not the whole world.", Modifier.padding(top = 6.dp), color = Soft, fontSize = 12.sp, lineHeight = 17.sp) } }
                    h.forEach { (p, l) -> item(key = "h$p") { Text("$p  ·  ${l.size}", Modifier.padding(16.dp, 12.dp, 16.dp, 2.dp), color = Gold, fontSize = 15.sp) }; items(l, key = { "o" + it.i }) { WhoRow(it, false) { go(it.i) } } } } }
        }
        item { Text("Read by program from ${Who.SOURCE}, your copy: the names, spellings, offices and kin, not its stories. Two gods with one office are alike in that office; it does not make them one god.", Modifier.padding(16.dp), color = Dim, fontSize = 12.sp, lineHeight = 17.sp); Spacer(Modifier.height(40.dp)) }
    }
}

@Composable
private fun WhoRow(o: Who.One, people: Boolean = true, go: () -> Unit) { Column(Modifier.fillMaxWidth().clickable(onClickLabel = "Open this figure", onClick = go).padding(16.dp, 7.dp)) { Text(o.name + (if (people && o.people.isNotBlank()) "  ·  ${o.people}" else ""), color = Ink, fontSize = 16.sp, lineHeight = 22.sp); if (o.what.isNotBlank()) Text(o.what, color = Soft, fontSize = 13.sp, lineHeight = 18.sp, maxLines = 2, overflow = TextOverflow.Ellipsis) } }

@Composable
private fun WhoPick(x: Who.Data, label: String, now: Int, set: (Int) -> Unit) { var q by rememberSaveable(now) { mutableStateOf("") }
    Column(Modifier.padding(16.dp, 4.dp)) { if (now in x.all.indices) Row(verticalAlignment = Alignment.CenterVertically) { Text("$label: ${x.all[now].name}" + x.all[now].people.let { if (it.isBlank()) "" else " ($it)" }, Modifier.weight(1f), color = Gold, fontSize = 17.sp, lineHeight = 23.sp); TextButton({ set(-1) }) { Text("Change") } }
        else { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth(), label = { Text(label) }, singleLine = true); x.find(q, 12).filter { it.kin.isNotEmpty() }.take(6).forEach { o -> WhoRow(o) { set(o.i) } } } } }

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun WhoPage(x: Who.Data, o: Who.One, go: (Int) -> Unit, office: (String) -> Unit, relate: (Int) -> Unit, back: () -> Unit) {
    val ctx = LocalContext.current; val like = remember(o.i) { x.kindred(o) }
    val tales by produceState<List<Myths.Being>>(emptyList(), o.i) { value = withContext(Dispatchers.IO) { runCatching { val n = (listOf(o.name) + o.others.flatMap { Who.spellings(it) }).map { Who.norm(it) }.toSet(); Myths.load(ctx).beings.filter { Who.norm(it.name.substringBefore('(').substringBefore(',')) in n && (it.stories.isNotEmpty()) }.take(6) }.getOrDefault(emptyList()) } }
    val card = remember(o.i) { runCatching { FlowDeck.load(ctx)?.cards?.firstOrNull { c -> Who.norm(c.title.substringBefore('—').substringBefore('•')) == Who.norm(o.name) } }.getOrNull() }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding(), state = remember(o.i) { androidx.compose.foundation.lazy.LazyListState() }) {
        item { TopBar(o.name, o.people.ifBlank { null }, Gold, back) }
        item { Section("What the dictionary says", Gold) { o.lines.forEach { Text(it.replaceFirstChar { c -> c.uppercase() }, color = Ink, fontSize = 16.sp, lineHeight = 23.sp) }; Text("Coleman, pdf ${o.page}", Modifier.padding(top = 4.dp), color = Dim, fontSize = 12.sp) } }
        if (o.kin.isNotEmpty()) item { Section("The family", Gold) { FamilyTree(x, o, go); Text("Tap a name to go to it. A broken line means \"some say\".", color = Dim, fontSize = 12.sp); TextButton({ relate(o.i) }) { Text("How is ${o.name} related to someone else?") } } }
        val sib = x.siblings(o); if (sib.isNotEmpty()) item { Section("Brothers and sisters  ${sib.size}", Gold) { FlowRow { sib.take(40).forEach { k -> AssistChip({ go(k.to) }, { Text(x.all[k.to].name + if (k.doubt) " ?" else "", color = Ink) }, Modifier.padding(end = 6.dp)) } }; Text("Those the entry names, and others who share a parent.", color = Dim, fontSize = 12.sp) } }
        if (o.beside.isNotEmpty()) item { Section("Set beside", Gold) { o.beside.forEach { (p, n) -> val t = x.named(Who.spellings(n).first(), p).filter { p.isBlank() || it.people == p || it.people.isBlank() }.maxByOrNull { it.kin.size + it.lines.size }; Text("$n" + (if (p.isNotBlank()) "  ·  $p" else ""), Modifier.fillMaxWidth().clickable(enabled = t != null) { go(t!!.i) }.padding(vertical = 5.dp), color = if (t != null) Gold else Ink, fontSize = 16.sp) }
            Text("Figures of other peoples the dictionary matches with this one. A correspondence, not proof that they are one.", color = Soft, fontSize = 13.sp, lineHeight = 19.sp) } }
        if (o.offices.isNotEmpty()) item { Section("Offices", Gold) { FlowRow { o.offices.forEach { f -> AssistChip({ office(f) }, { Text(f, color = Ink) }, Modifier.padding(end = 6.dp)) } }
            if (like.isNotEmpty()) { Text("Nearest in office among other peoples", Modifier.padding(top = 8.dp), color = Gold, fontSize = 14.sp); like.take(8).forEach { (w, s) -> Text("${w.name} (${w.people}): ${s.joinToString(", ")}", Modifier.fillMaxWidth().clickable { go(w.i) }.padding(vertical = 4.dp), color = Ink, fontSize = 15.sp, lineHeight = 21.sp) }; Text("Counted by the app: rarer shared offices weigh more.", color = Dim, fontSize = 12.sp) } } }
        if (tales.isNotEmpty()) item { Section("In your stories", Gold) { val m = Myths.load(ctx); tales.flatMap { b -> b.stories.mapNotNull { m.story(it) }.map { it to m.source(b) } }.distinctBy { it.first.id }.take(10).forEach { (s, by) -> var on by rememberSaveable(s.id) { mutableStateOf(false) }
            Column(Modifier.fillMaxWidth().clickable { on = !on }.padding(vertical = 5.dp)) { Text(s.title, color = Gold, fontSize = 16.sp, lineHeight = 22.sp); Text(m.source(s), color = Dim, fontSize = 12.sp); if (on) Text(s.telling, Modifier.padding(top = 4.dp), color = Ink, fontSize = 16.sp, lineHeight = 24.sp) } } } }
        if (card != null) item { Section("On your oracle card", Gold) { val b = remember(card.id) { FlowDeck.bitmap(ctx, card.pics[FlowDeck.chosen(ctx, card)], true) }; if (b != null) androidx.compose.foundation.Image(b.asImageBitmap(), card.title, Modifier.width(170.dp)); Text(card.title, color = Ink, fontSize = 15.sp) } }
        if (o.others.isNotEmpty()) item { Section("Other names  ${o.others.size}", Gold) { Text(o.others.joinToString(", "), color = Ink, fontSize = 15.sp, lineHeight = 22.sp) } }
        item { Spacer(Modifier.height(40.dp)) }
    }
}

/** Grandparents, parents, the figure with its partners, and children, joined by lines; a broken line where the book says "some say". */
@Composable
private fun FamilyTree(x: Who.Data, o: Who.One, go: (Int) -> Unit) {
    val par = x.parents(o).take(4); val grand = par.flatMap { p -> x.parents(x.all[p.to]).take(2).map { p.to to it } }.distinctBy { it.second.to }.take(6); val mates = x.partners(o).take(6); val kids = x.children(o).take(24)
    val W = 112; val H = 44; val G = 34; val row4 = kids.chunked(8)
    val rows = listOf(grand.size, par.size, 1 + mates.size, row4.maxOfOrNull { it.size } ?: 0); val wide = maxOf(rows.max(), 3) * W; val tiers = listOf(grand.isNotEmpty(), par.isNotEmpty()); val y1 = if (tiers[0]) H + G else 0; val y2 = y1 + if (tiers[1]) H + G else 0; val y3 = y2 + H + G
    fun cx(i: Int, n: Int): Float { return wide / 2f + (i - (n - 1) / 2f) * W }
    val meX = cx(0, 1 + mates.size)
    val dens = androidx.compose.ui.platform.LocalDensity.current.density; Box(Modifier.horizontalScroll(remember(o.i) { androidx.compose.foundation.ScrollState(((meX - 150).coerceAtLeast(0f) * dens).toInt()) }).padding(vertical = 8.dp)) { Box(Modifier.size(wide.dp, (y3 + row4.size * (H + 8)).coerceAtLeast(y2 + H).dp)) {
        Canvas(Modifier.matchParentSize()) { fun line(ax: Float, ay: Float, bx: Float, by: Float, doubt: Boolean) = drawLine(Gold.copy(alpha = .75f), Offset(ax.dp.toPx(), ay.dp.toPx()), Offset(bx.dp.toPx(), by.dp.toPx()), 1.6.dp.toPx(), pathEffect = if (doubt) PathEffect.dashPathEffect(floatArrayOf(10f, 9f)) else null)
            grand.forEachIndexed { i, (child, g) -> val j = par.indexOfFirst { it.to == child }; line(cx(i, grand.size), H.toFloat(), cx(j, par.size), y1.toFloat(), g.doubt) }
            par.forEachIndexed { i, p -> line(cx(i, par.size), (y1 + H).toFloat(), meX, y2.toFloat(), p.doubt) }
            mates.forEachIndexed { i, m -> line(cx(i, 1 + mates.size) + W / 2f - 5, y2 + H / 2f, cx(i + 1, 1 + mates.size) - W / 2f + 5, y2 + H / 2f, m.doubt) }
            row4.firstOrNull()?.forEachIndexed { i, k -> line(meX, (y2 + H).toFloat(), cx(i, row4[0].size), y3.toFloat(), k.doubt) } }
        @Composable fun Name(i: Int, c: Float, y: Int, me: Boolean = false) { val w = x.all[i]; Box(Modifier.offset((c - W / 2f + 4).dp, y.dp).size((W - 8).dp, H.dp).background(if (me) Color(0xFF3A2C10) else Color(0xFF17142A), RoundedCornerShape(8.dp)).border(1.dp, Gold.copy(alpha = if (me) 1f else .5f), RoundedCornerShape(8.dp)).clickable(enabled = !me, onClickLabel = "Open ${w.name}") { go(i) }.padding(4.dp), contentAlignment = Alignment.Center) { Text(w.name, color = if (me) Gold else Ink, fontSize = 13.sp, lineHeight = 15.sp, textAlign = TextAlign.Center, maxLines = 2, overflow = TextOverflow.Ellipsis) } }
        grand.forEachIndexed { i, (_, g) -> Name(g.to, cx(i, grand.size), 0) }; par.forEachIndexed { i, p -> Name(p.to, cx(i, par.size), y1) }; Name(o.i, meX, y2, true); mates.forEachIndexed { i, m -> Name(m.to, cx(i + 1, 1 + mates.size), y2) }
        row4.forEachIndexed { r, l -> l.forEachIndexed { i, k -> Name(k.to, cx(i, l.size), y3 + r * (H + 8)) } } } }
    val more = x.children(o).size - kids.size; if (more > 0) Text("and $more more children", color = Soft, fontSize = 13.sp)
}
