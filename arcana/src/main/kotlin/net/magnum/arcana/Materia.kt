package net.magnum.arcana

import net.magnum.ui.FilterChip
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.*
import net.magnum.ui.*

private val MDim: androidx.compose.ui.graphics.Color get() = Dim

/** Materia: incenses with their plant sources (Skinner N20), the sixteen plants of Albertus Magnus (N7), and where each perfume
 *  appears in Skinner's planetary, zodiacal and Orphic perfume tables (N11-N18). Historical correspondences, not medical advice. */
@Composable
fun MateriaScreen(core: CoreDb, onBack: () -> Unit) {
    var tab by rememberSaveable { mutableStateOf(0) }
    var q by rememberSaveable { mutableStateOf("") }
    val perf = remember { core.skinnerTable("N20").groupBy { it[1] } }
    val albertus = remember { core.skinnerTable("N7").groupBy { it[1] } }
    LazyColumn(state = net.magnum.ui.rememberKeptListState()) {
        item { TopBar("Materia", "Incense, resins and plants · Skinner N", onBack = onBack) }
        item { Text("Historical correspondences only. Several of these plants are poisonous (mandrake, hellebore, henbane, belladonna among them): nothing here is advice to burn, eat or apply anything.",
            Modifier.padding(horizontal = 14.dp, vertical = 4.dp), fontSize = 12.sp, color = net.magnum.ui.Warn) }
        item { Row(Modifier.sideways().padding(horizontal = 10.dp)) { listOf("Perfumes", "Albertus plants").forEachIndexed { i, t -> FilterChip(tab == i, { tab = i }, { Text(t) }, Modifier.padding(2.dp)) } } }
        if (tab == 0) {
            item { OutlinedTextField(q, { q = it }, Modifier.fillMaxWidth().padding(horizontal = 12.dp), label = { Text("Find a perfume or plant") }, singleLine = true, trailingIcon = { net.magnum.ui.ClearButton(q) { q = "" } }) }
            items(perf.entries.filter { q.isBlank() || it.key.contains(q, true) || it.value.any { r -> r[3].contains(q, true) } }.toList()) { (ent, rows) ->
                val name = ent.removePrefix("Perfume ")
                val uses = remember(name) { core.skinnerSearch(name.substringBefore(" or ").substringBefore(" (")).filter { it[0].startsWith("N1") && it[0] != "N20" }.take(8) }
                Section(name) {
                    rows.forEach { KV(it[2].substringAfter(" - "), it[3]) }
                    uses.forEach { u -> Text("${u[0]} · ${u[3]}: ${u[5]}", fontSize = 12.sp, color = MDim) }
                    Text("Skinner N20, book p. ${rows.first()[5]}", fontSize = 12.sp, color = MDim)
                }
            }
        } else {
            items(albertus.entries.toList()) { (ent, rows) ->
                Section(ent.removePrefix("Albertus Magnus plant ").let { n -> "$n · " + (rows.firstOrNull { it[2].contains("Common") }?.get(3) ?: "") }) {
                    rows.forEach { KV(it[2].substringAfter(" - "), it[3]) }
                    Text("Skinner N7, book p. ${rows.first()[5]}. The 'Hebrew' and 'Greek' names are the traditional (corrupt) forms, in Latin letters.", fontSize = 12.sp, color = MDim)
                }
            }
        }
    }
}
