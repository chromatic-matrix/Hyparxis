package net.magnum.suite

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.ui.*

/** The pictures removed by hand, newest first, each with a way back. */
@Composable
fun RemovedPicturesScreen(back: () -> Unit) {
    val ctx = LocalContext.current; val tick = Hidden.tick.intValue; val list = remember(tick) { Hidden.list(ctx) }
    LazyColumn(Modifier.fillMaxSize().statusBarsPadding()) {
        item { TopBar("Removed pictures", "${list.size} removed by you", Gold, back) }
        item { Text(if (list.isEmpty()) "Nothing has been removed. Open any picture, tap Remove at the bottom, and it leaves every gallery; it is listed here so you can bring it back." else "Bring back returns a picture to its galleries. A picture that came by picture pack was deleted from the phone when you removed it: bring it back here, then add its pack again.", Modifier.padding(16.dp), color = Soft, fontSize = 14.sp, lineHeight = 20.sp) }
        items(list, key = { it[0] }) { r -> Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) { Text(r[1], color = Ink, fontSize = 15.sp); Text(listOf(r[2], r[3]).filter { it.isNotBlank() }.joinToString(" · "), color = Dim, fontSize = 12.sp) }
            TextButton({ Hidden.restore(ctx, r[0]) }) { Text("Bring back") } } }
        if (list.size > 1) item { TextButton({ list.forEach { Hidden.restore(ctx, it[0]) } }, Modifier.padding(horizontal = 8.dp)) { Text("Bring them all back") } }
        item { Spacer(Modifier.height(24.dp)) } }
}
