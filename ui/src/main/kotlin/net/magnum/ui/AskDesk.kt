package net.magnum.ui

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Something the owner wants read from his books: what the app worked out ([facts]), what he asks, and, when he asked about a whole screen, its picture. */
class AskAbout(val title: String, val facts: String, val question: String, val image: ByteArray? = null,
               /** A composer's own rules and answer form in place of the reader's (the rite designer), how long the answer may be, extra words to search the books by, and a name to keep the answer under in My rites. */
               val system: String? = null, val form: String? = null, val longest: Int = 5000, val search: String? = null, val keepAs: String? = null)

/** Any screen may lay a matter on the desk; the suite opens the reader over it (AskAboutScreen). [capture] asks the suite to photograph the screen first. */
object AskDesk { val open = mutableStateOf<AskAbout?>(null); val capture = mutableStateOf<String?>(null) }

/** A button under a computed result: sends what was worked out, with the passages of the owner's books that bear on it, to the reader he chooses. */
@Composable
fun AskBooks(title: String, question: String = "What does this mean for me now, and what do my books say to do with it?", label: String = "Read this from my books", search: String? = null, facts: () -> String) {
    OutlinedButton({ AskDesk.open.value = AskAbout(title, facts(), question, search = search) }, Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("✦  $label", fontSize = 15.sp) }
}
