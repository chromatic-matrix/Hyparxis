package net.magnum.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.ReaderRequest

/** The reading laid before the reader (suite TarotReaderScreen); any tarot screen may put one here. */
object ReadingDesk { val open = mutableStateOf<ReaderRequest?>(null) }

@Composable
fun ReadFromBooks(build: () -> ReaderRequest) { Button({ ReadingDesk.open.value = build() }, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)) { Text("Read these cards from my books", fontSize = 16.sp) } }
