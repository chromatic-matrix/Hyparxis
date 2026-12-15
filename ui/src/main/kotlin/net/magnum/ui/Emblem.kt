package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.json.JSONObject

/** Emblem of the day: one historical plate (Splendor Solis, Ripley, Khunrath, Kircher, Musaeum Hermeticum, Mutus Liber) chosen by date, with its credit. */
@Composable
fun EmblemOfTheDay() {
    val ctx = LocalContext.current
    val day = java.time.LocalDate.now().dayOfYear
    val pick = remember(day) { runCatching { JSONObject(ctx.assets.open("commons/commons.json").bufferedReader().readText()).getJSONArray("images").let { a -> a.getJSONObject(day % a.length()) } }.getOrNull() } ?: return
    val bmp = rememberAssetBitmap(pick.getString("file")).value ?: return
    var big by rememberSaveable { mutableStateOf(false) }
    Section("Emblem of the day · ${pick.optString("group").substringAfter(": ")}") {
        Image(bmp, null, Modifier.fillMaxWidth().heightIn(max = if (big) 640.dp else 260.dp).clip(RoundedCornerShape(12.dp)).clickable { big = !big }, contentScale = ContentScale.Fit)
        Text(pick.optString("title").removePrefix("File:").substringBeforeLast('.').replace('_', ' '), fontSize = 13.sp, color = Ink, modifier = Modifier.padding(top = 6.dp))
        Text(pick.optString("credit"), fontSize = 12.sp, color = Dim)
    }
}
