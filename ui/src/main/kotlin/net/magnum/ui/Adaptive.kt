package net.magnum.ui

import android.content.Context
import android.os.Build
import android.os.PowerManager
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import net.magnum.core.Settings

/**
 * Effects level actually used: the owner's choice, lowered one step on battery saver or moderate heat,
 * and to "off" when the phone is severely hot (Galaxy S24 throttles hard under sustained GPU load).
 */
object Adaptive {
    fun level(ctx: Context): String {
        val chosen = Settings.effects
        if (!Settings.effectsAuto || chosen == "off") return chosen
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return chosen
        val thermal = if (Build.VERSION.SDK_INT >= 29) pm.currentThermalStatus else 0
        return when {
            thermal >= 3 -> "off"                                   // SEVERE and above
            thermal >= 2 || pm.isPowerSaveMode -> if (chosen == "full") "calm" else chosen   // MODERATE or battery saver
            else -> chosen
        }
    }
    /** Why effects were lowered, for a small note in Settings; null when nothing was lowered. */
    fun reason(ctx: Context): String? {
        val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return null
        val thermal = if (Build.VERSION.SDK_INT >= 29) pm.currentThermalStatus else 0
        return when { !Settings.effectsAuto -> null; thermal >= 2 -> "The phone is warm, so effects are lowered for now."; pm.isPowerSaveMode -> "Battery saver is on, so motion is paused."; else -> null }
    }
}

/** Effects level as Compose state, re-checked every 20 seconds. */
@Composable
fun rememberEffectsLevel(): String {
    val ctx = LocalContext.current
    var lv by remember { mutableStateOf(Adaptive.level(ctx)) }
    LaunchedEffect(Unit) { while (true) { delay(20_000); lv = Adaptive.level(ctx) } }
    return lv
}
