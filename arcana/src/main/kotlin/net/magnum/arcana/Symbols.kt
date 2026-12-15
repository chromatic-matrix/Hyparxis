package net.magnum.arcana

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*
import org.json.JSONObject

/** Symbol atlas: planets, signs and the 116 alchemical symbols of Unicode, glowing, with their Unicode names. */
@Composable
fun SymbolsScreen(onBack: () -> Unit) {
    val ctx = LocalContext.current
    val data = remember { JSONObject(ctx.assets.open("symbols.json").bufferedReader().readText()) }
    var tab by remember { mutableIntStateOf(0) }
    val key = listOf("planets", "zodiac", "alchemical")[tab]
    val arr = remember(tab) { data.getJSONArray(key).let { a -> List(a.length()) { a.getJSONObject(it) } } }
    LazyVerticalGrid(GridCells.Adaptive(96.dp), Modifier.fillMaxSize().background(Base)) {
        item(span = { GridItemSpan(maxLineSpan) }) { TopBar("Symbol atlas", "Planets, signs, alchemical symbols · Unicode names", onBack = onBack) }
        item(span = { GridItemSpan(maxLineSpan) }) { TabRow(tab, containerColor = Color.Transparent) { listOf("Planets", "Signs", "Alchemy").forEachIndexed { i, t -> Tab(tab == i, { tab = i }, text = { Text(t) }) } } }
        items(arr) { o -> Column(Modifier.padding(6.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(o.getString("ch"), fontFamily = SymbolFont, fontSize = 38.sp, color = Color.White, style = TextStyle(shadow = Shadow(Gold, Offset.Zero, 22f)))
            Text(o.getString("name"), fontSize = 12.sp, color = Gold, textAlign = TextAlign.Center, maxLines = 3)
            Text(o.getString("cp"), fontSize = 12.sp, color = Dim)
        } }
        item(span = { GridItemSpan(maxLineSpan) }) { Text(data.getString("source"), Modifier.padding(16.dp), fontSize = 12.sp, color = Dim) }
    }
}
