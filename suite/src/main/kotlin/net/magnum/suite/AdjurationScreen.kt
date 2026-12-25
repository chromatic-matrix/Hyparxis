package net.magnum.suite

import android.content.Intent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*
import org.json.JSONArray
import org.json.JSONObject

/** Composes a Hebrew adjuration by the two forms of Swart's Immediate Magic Part 1 (pdf 368-371) from the names and angels he lists for each purpose. */
object Adjuration {
    data class Text3(val hebrew: String, val spoken: String, val english: String)
    /** [form] 1 speaks to the angels, 2 prays to God and calls the angels by His Names. */
    fun make(form: Int, names: List<Pair<String, String>>, angels: List<Pair<String, String>>, st: Triple<String, String, String>): Text3 {
        val dh = names.joinToString(" ") { it.second }; val dt = names.joinToString(" ") { it.first }; val ah = angels.joinToString(" ") { it.second }; val at = angels.joinToString(" ") { it.first }; val one = angels.size == 1
        val endH = "מעתה ועד עולם אמן וכן יהי רצון"; val endT = "me'atah v'ad olam omein v'ken y'hi ratzon"; val endE = "from now to eternity, amen, be it so willed."
        fun j(vararg x: String) = x.filter { it.isNotBlank() }.joinToString(" ")
        return if (form == 1) Text3(if (st.first.isBlank()) "" else j(if (one) "אני משביעך המלאך" else "משביע אני עליכם המלאכים הקדושים", ah, "בשם", dh, st.first, endH), j(if (one) "Ani mashbi'acha ha-malach" else "Mashbi'a ani aleichem ha-malachim ha-k'doshim", at, "b'shem", dt, st.second, endT) + ".",
            "I adjure you, " + (if (one) "angel " else "holy angels ") + at + ", in the name " + dt + ", " + st.third + ", " + endE)
        else Text3(if (st.first.isBlank()) "" else j("יהי רצון מלפניך יהוה אלהי ואלהי אבותי בשם", dh, if (one) "ועל ידי המלאך" else "ועל ידי המלאכים", ah, st.first, endH), j("Y'hi ratzon milfanecha YHVH Elohai v'Elohei avotai b'shem", dt, if (one) "v'al y'dei ha-malach" else "v'al y'dei ha-malachim", at, st.second, endT) + ".",
            "May it be your will, YHVH my God and God of my fathers, in the name " + dt + ", and by the angel" + (if (one) " " else "s ") + at + ", " + st.third + ", " + endE) }
    fun list(a: JSONArray) = (0 until a.length()).map { a.getString(it) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable fun AdjurationScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val d = remember { JSONObject(ctx.assets.open("adjurations.json").bufferedReader().use { it.readText() }) }; val ps = d.getJSONArray("purposes"); val dn = d.getJSONObject("divine"); val an = d.getJSONObject("angel")
    var pick by rememberSaveable { mutableIntStateOf(0) }; var form by rememberSaveable { mutableIntStateOf(2) }; var s by rememberSaveable(pick) { mutableIntStateOf(0) }; val p = ps.getJSONObject(pick); val dl = Adjuration.list(p.getJSONArray("divine")); val al = Adjuration.list(p.getJSONArray("angels"))
    var ds by remember(pick) { mutableStateOf(dl.take(2).toSet()) }; var asel by remember(pick) { mutableStateOf(al.take(3).toSet()) }; var open by rememberSaveable { mutableIntStateOf(-1) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Adjuration maker", "Hebrew calls from Swart's lists of Names and angels", Gold, back) }
        item { Section("1. What is it for?", Gold) { FlowRow { for (i in 0 until ps.length()) FilterChip(pick == i, { pick = i }, { Text(ps.getJSONObject(i).getString("title")) }, Modifier.padding(end = 6.dp)) }; if (p.getString("note").isNotBlank()) Text(p.getString("note"), Modifier.padding(top = 6.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) } }
        item { Section("2. The Names of God", Gold) { Text("Fewer, well known and truly felt, is better than many.", color = Soft, fontSize = 14.sp); FlowRow { dl.forEach { n -> FilterChip(n in ds, { ds = if (n in ds) ds - n else ds + n }, { Column(Modifier.padding(vertical = 4.dp)) { Text(dn.getString(n), fontSize = 17.sp); Text(n, fontSize = 12.sp) } }, Modifier.padding(end = 6.dp, bottom = 4.dp)) } } } }
        item { Section("3. The angels", Gold) { FlowRow { al.forEach { n -> FilterChip(n in asel, { asel = if (n in asel) asel - n else asel + n }, { Column(Modifier.padding(vertical = 4.dp)) { Text(an.getString(n), fontSize = 17.sp); Text(n, fontSize = 12.sp) } }, Modifier.padding(end = 6.dp, bottom = 4.dp)) } } } }
        item { Section("4. The form and the wish", Gold) { Row { FilterChip(form == 2, { form = 2 }, { Text("Prayer: May it be your will") }, Modifier.padding(end = 6.dp)); FilterChip(form == 1, { form = 1 }, { Text("Call to the angels") }) }
            val st = p.getJSONArray("statements"); for (i in 0 until st.length()) Row { RadioButton(s == i, { s = i }); Text(st.getJSONObject(i).getString("en"), Modifier.padding(top = 12.dp), color = Ink) } } }
        item { Section("Your adjuration", Gold) { val st = p.getJSONArray("statements").let { it.getJSONObject(s.coerceAtMost(it.length() - 1)) }; val nd = dl.filter { it in ds }; val na = al.filter { it in asel }
            if (nd.isEmpty() || na.isEmpty()) Text("Choose at least one Name and one angel.", color = Soft) else { val t = Adjuration.make(form, nd.map { it to dn.getString(it) }, na.map { it to an.getString(it) }, Triple(st.getString("he"), st.getString("tr"), st.getString("en")))
                if (t.hebrew.isNotBlank()) Text(t.hebrew, Modifier.fillMaxWidth().padding(vertical = 8.dp), color = Gold, fontSize = 22.sp, lineHeight = 36.sp, textAlign = TextAlign.Right, style = androidx.compose.ui.text.TextStyle(textDirection = androidx.compose.ui.text.style.TextDirection.Rtl)) else Text("Hebrew letters are not given for this wish, because the book's sentence was shortened.", color = Dim, fontSize = 13.sp)
                Text(t.spoken, Modifier.padding(vertical = 6.dp), color = Ink, fontSize = 18.sp, lineHeight = 27.sp); Text(t.english, color = Soft, fontSize = 16.sp, lineHeight = 24.sp)
                Button({ runCatching { ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, listOf(t.hebrew, t.spoken, t.english).filter { it.isNotBlank() }.joinToString("\n\n")), "Keep or share")) } }, Modifier.padding(top = 8.dp)) { Text("Keep or share") }
                Text("How to say it: wash first, become still, and lay your active hand on your chest until the feeling of the wish is truly there. Whisper it or say it low. Names, angels and wishes: Swart, pdf ${p.getString("pages")}; the two forms, pdf 368-371. The joining words are set by the app after his examples.", Modifier.padding(top = 10.dp), color = Dim, fontSize = 13.sp, lineHeight = 19.sp) } } }
        val w = d.getJSONArray("workings"); item { Section("Practices and workings from the same book", Gold) { for (i in 0 until w.length()) { val x = w.getJSONObject(i); TextButton({ open = if (open == i) -1 else i }) { Text(x.getString("title"), color = if (open == i) Gold else Ink, fontSize = 17.sp) }
            if (open == i) { Adjuration.list(x.getJSONArray("steps")).forEachIndexed { k, q -> Text("${k + 1}. $q", Modifier.padding(start = 12.dp, bottom = 6.dp), color = Soft, fontSize = 16.sp, lineHeight = 23.sp) }; Text("Swart, pdf ${x.getString("pages")}", Modifier.padding(start = 12.dp), color = Dim, fontSize = 12.sp) } } } }
    }
}
