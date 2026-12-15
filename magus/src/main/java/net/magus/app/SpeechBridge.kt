package net.magus.app

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.webkit.JavascriptInterface
import android.webkit.WebView
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Native text-to-speech for the Magus pages. Android's WebView has no Web Speech API, which is why Practice said
 * "speech not available". The page sees the same speechSynthesis interface through a small JS shim (assets/tts_shim.js)
 * that calls this bridge; completion and errors come back through window.__ttsDone(id, error).
 */
class SpeechBridge(ctx: Context, private val web: WebView) : TextToSpeech.OnInitListener {
    private val tts = TextToSpeech(ctx.applicationContext, this)
    @Volatile private var ready = false
    @Volatile private var failed = false
    private val queued = mutableListOf<() -> Unit>()

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            ready = true
            tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(id: String?) {}
                override fun onDone(id: String?) = back(id, null)
                @Deprecated("old API") override fun onError(id: String?) = back(id, "error")
                override fun onError(id: String?, code: Int) = back(id, "error $code")
                override fun onStop(id: String?, interrupted: Boolean) = back(id, "interrupted")
            })
            synchronized(queued) { queued.forEach { it() }; queued.clear() }
            web.post { web.evaluateJavascript("window.__ttsVoices && window.__ttsVoices()", null) }
        } else { failed = true; synchronized(queued) { queued.clear() } }
    }
    private fun back(id: String?, err: String?) {
        if (id == null) return
        val e = if (err == null) "null" else JSONObject.quote(err)
        web.post { web.evaluateJavascript("window.__ttsDone && window.__ttsDone(${JSONObject.quote(id)}, $e)", null) }
    }

    @JavascriptInterface fun available(): Boolean = !failed
    @JavascriptInterface fun voices(): String {
        if (!ready) return "[]"
        val a = JSONArray()
        runCatching { tts.voices }.getOrNull().orEmpty()
            .filter { !it.features.contains(TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED) }
            .sortedWith(compareBy({ it.isNetworkConnectionRequired }, { it.name }))
            .forEach { v -> a.put(JSONObject().put("name", v.name).put("lang", v.locale.toLanguageTag()).put("localService", !v.isNetworkConnectionRequired)) }
        if (a.length() == 0) a.put(JSONObject().put("name", "default").put("lang", Locale.getDefault().toLanguageTag()).put("localService", true))
        return a.toString()
    }
    @JavascriptInterface fun speak(text: String, rate: Double, pitch: Double, volume: Double, voice: String, id: String) {
        val job = {
            tts.setSpeechRate(rate.toFloat().coerceIn(0.1f, 4f)); tts.setPitch(pitch.toFloat().coerceIn(0.5f, 2f))
            if (voice.isNotBlank() && voice != "default") runCatching { tts.voices?.firstOrNull { it.name == voice }?.let { tts.voice = it } }
            val p = Bundle().apply { putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.toFloat().coerceIn(0f, 1f)) }
            if (tts.speak(text, TextToSpeech.QUEUE_ADD, p, id) != TextToSpeech.SUCCESS) back(id, "speak refused")
        }
        when { failed -> back(id, "no speech engine"); ready -> job(); else -> synchronized(queued) { queued += job } }
    }
    @JavascriptInterface fun stop() { if (ready) tts.stop() }
    fun shutdown() { runCatching { tts.stop(); tts.shutdown() } }
}
