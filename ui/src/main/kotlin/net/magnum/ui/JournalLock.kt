package net.magnum.ui

import androidx.compose.runtime.saveable.rememberSaveable
import android.hardware.biometrics.BiometricManager
import android.hardware.biometrics.BiometricPrompt
import android.os.Build
import android.os.CancellationSignal
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.magnum.core.Settings

/** Fingerprint, face or screen-lock gate for the journals (owner choice F3). Built on Android's own prompt (no extra library).
 *  An unlock lasts 5 minutes. When the setting is off, or the phone has no screen lock, the content shows directly. */
object JournalLock {
    @Volatile private var until = 0L
    fun unlocked() = !Settings.journalLock || System.currentTimeMillis() < until
    fun grant() { until = System.currentTimeMillis() + 5 * 60_000 }
    fun prompt(ctx: android.content.Context, onOk: () -> Unit, onFail: (String) -> Unit) {
        if (Build.VERSION.SDK_INT < 28) { grant(); onOk(); return }
        val b = BiometricPrompt.Builder(ctx).setTitle("Open your journal").setSubtitle("Private: fingerprint, face or screen lock")
        if (Build.VERSION.SDK_INT >= 30) b.setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        else @Suppress("DEPRECATION") b.setDeviceCredentialAllowed(true)
        runCatching { b.build().authenticate(CancellationSignal(), ctx.mainExecutor, object : BiometricPrompt.AuthenticationCallback() {
            override fun onAuthenticationSucceeded(r: BiometricPrompt.AuthenticationResult) { grant(); onOk() }
            override fun onAuthenticationError(code: Int, msg: CharSequence) {
                if (code == BiometricPrompt.BIOMETRIC_ERROR_NO_DEVICE_CREDENTIAL || code == BiometricPrompt.BIOMETRIC_ERROR_HW_NOT_PRESENT) { grant(); onOk() } else onFail(msg.toString()) }
        }) }.onFailure { onFail(it.message ?: "Unlock not available") }
    }
}

@Composable
fun LockedGate(what: String, content: @Composable () -> Unit) {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(JournalLock.unlocked()) }
    var msg by rememberSaveable { mutableStateOf("") }
    if (open) { content(); return }
    LaunchedEffect(Unit) { JournalLock.prompt(ctx, { open = true }, { msg = it }) }
    Column(Modifier.fillMaxSize().padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Text("🔒︎", fontSize = 40.sp, color = Gold); Text("$what is locked", fontSize = 18.sp, color = Gold, modifier = Modifier.padding(8.dp))
        if (msg.isNotBlank()) Text(msg, color = Dim, fontSize = 13.sp)
        Button({ JournalLock.prompt(ctx, { open = true }, { msg = it }) }, Modifier.padding(16.dp)) { Text("Unlock") }
    }
}
