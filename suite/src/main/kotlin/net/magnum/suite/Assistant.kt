package net.magnum.suite

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.withContext
import net.magnum.core.CoreDb
import net.magnum.core.Meaning
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * "Ask your books" (owner choices E2, E3, E4): answers only from numbered passages retrieved from the owner's library,
 * with citations. Runs on the phone (Gemini Nano through ML Kit GenAI) by default; Claude or the Gemini API only when
 * chosen, and only after the owner has seen exactly what would be sent. Keys are kept in this app's private storage.
 */
object Assistant {
    data class Passage(val n: Int, val source: String, val text: String, val ref: String)
    enum class Engine(val label: String) { LOCAL("On this phone (Gemini Nano)"), CLAUDE("Claude"), GEMINI("Gemini API") }

    private fun prefs(ctx: Context) = ctx.getSharedPreferences("assistant_keys", Context.MODE_PRIVATE)
    fun key(ctx: Context, e: Engine) = prefs(ctx).getString(e.name, "") ?: ""
    fun model(ctx: Context, e: Engine) = prefs(ctx).getString(e.name + "_model", if (e == Engine.CLAUDE) "claude-sonnet-5-6" else "gemini-2.5-flash")!!
    fun save(ctx: Context, e: Engine, key: String, model: String) = prefs(ctx).edit().putString(e.name, key.trim()).putString(e.name + "_model", model.trim()).apply()

    /** The passages an answer may use: meaning matches and exact-word notes, each with its book or source. */
    fun retrieve(ctx: Context, question: String, budget: Int): List<Passage> {
        val core = CoreDb.get(ctx); val out = mutableListOf<Passage>(); var used = 0
        fun add(source: String, text: String, ref: String) { val t = text.replace(Regex("\\s+"), " ").trim(); if (t.isBlank() || used > budget) return
            val cut = t.take((budget - used).coerceAtMost(1400)); out += Passage(out.size + 1, source, cut, ref); used += cut.length }
        val hits = runCatching { Meaning.get(ctx).search(question, 10, setOf("Rite", "Text", "Name")) }.getOrDefault(emptyList())
        for (h in hits) when (h.doc.kind) {
            "Rite" -> core.ritual(h.doc.ref.substringAfterLast('/'))?.let { r -> val rec: JSONObject? = r.record
                val src = core.ritualSources(r.id, 1).firstOrNull()?.let { "${it.title}, pp. ${it.pages.take(4).joinToString(", ")}" } ?: "your library"
                add("Rite \"${r.name}\" ($src)", listOfNotNull(rec?.optString("objective"), r.timing.takeIf { it.isNotBlank() }?.let { "Timing: $it" },
                    rec?.optJSONArray("steps")?.let { a -> "Steps: " + (0 until minOf(a.length(), 8)).joinToString(" ") { "${it + 1}. ${a.optString(it)}" } },
                    rec?.optString("words")?.takeIf { it.isNotBlank() && it != "[]" }?.let { "Words: $it" }).joinToString(" "), h.doc.ref) }
            "Text" -> h.doc.ref.split(':').takeIf { it.size == 3 }?.let { (_, w, seq) -> core.pdText(w, seq.toInt())?.let { (t, page) ->
                add("${h.doc.detail}: ${h.doc.title}" + (if (page > 0) ", p. $page" else ""), t, "arcana://library") } }
            else -> add("${h.doc.title} (${h.doc.detail})", h.doc.title + " " + h.doc.detail, h.doc.ref)
        }
        runCatching { core.searchAll(question.split(' ').filter { it.length > 4 }.maxByOrNull { it.length } ?: question, 6).filter { it.kind == "Note" }
            .forEach { add("Notes from ${it.detail.substringAfterLast('(').removeSuffix(")")}: ${it.title}", it.detail.substringBeforeLast('('), "") } }
        return out
    }

    fun prompt(question: String, passages: List<Passage>) = buildString {
        append("You answer questions about the owner's own books of magic, astrology and religion for his private study and practice.\n")
        append("Use ONLY the numbered passages below. Cite them like [1] or [2][3] after each claim. Keep divine names, spellings and numbers exactly as written.\n")
        append("If the passages do not answer the question, say plainly that his books (as searched) do not cover it. Never invent a source, page or quotation.\n\n")
        passages.forEach { append("[${it.n}] ${it.source}\n${it.text}\n\n") }
        append("Question: ").append(question).append("\nAnswer:")
    }

    /**
     * The on-device models AICore may carry, in the order "Automatic" tries them: label, release stage, preference. The preview stage is
     * AICore's developer preview (Gemini Nano 4, as on the owner's S24: "Gemini Nano 4 Fast [Preview, NPU]"); stable is whatever the phone ships.
     * There is no call that lists them, so each is asked for its status in turn (ML Kit GenAI Prompt API, "Select a model").
     */
    val LOCAL_MODELS = listOf(Triple("Gemini Nano 4 Full (preview)", com.google.mlkit.genai.prompt.ModelReleaseStage.PREVIEW, com.google.mlkit.genai.prompt.ModelPreference.FULL),
        Triple("Gemini Nano 4 Fast (preview)", com.google.mlkit.genai.prompt.ModelReleaseStage.PREVIEW, com.google.mlkit.genai.prompt.ModelPreference.FAST),
        Triple("Gemini Nano (stable)", com.google.mlkit.genai.prompt.ModelReleaseStage.STABLE, com.google.mlkit.genai.prompt.ModelPreference.FULL),
        Triple("Gemini Nano Fast (stable)", com.google.mlkit.genai.prompt.ModelReleaseStage.STABLE, com.google.mlkit.genai.prompt.ModelPreference.FAST))
    /** "" = Automatic (the first that is ready), or one of the labels above. */
    @Volatile var localChoice = ""
    /** The model the last status check settled on, for the screen to name. */
    @Volatile var localName = ""; private set
    @Volatile private var localClient: com.google.mlkit.genai.prompt.GenerativeModel? = null
    private fun client(stage: Int, pref: Int) = com.google.mlkit.genai.prompt.Generation.getClient(com.google.mlkit.genai.prompt.GenerationConfig.Builder().apply {
        modelConfig = com.google.mlkit.genai.prompt.ModelConfig.Builder().apply { releaseStage = stage; preference = pref }.build() }.build())
    private fun word(status: Int) = when (status) { com.google.mlkit.genai.common.FeatureStatus.AVAILABLE -> "available"; com.google.mlkit.genai.common.FeatureStatus.DOWNLOADABLE -> "downloadable"
        com.google.mlkit.genai.common.FeatureStatus.DOWNLOADING -> "downloading"; else -> "unavailable" }
    /** Gemini Nano status: "available", "downloadable", "downloading" or "unavailable" (not supported on this phone). Picks the model as it goes. */
    suspend fun localStatus(): String {
        val tried = LOCAL_MODELS.filter { localChoice.isBlank() || it.first == localChoice }.map { (name, stage, pref) -> val c = runCatching { client(stage, pref) }.getOrNull()
            Triple(name, c, c?.let { runCatching { word(it.checkStatus()) }.getOrDefault("unavailable") } ?: "unavailable") }
        val pick = tried.firstOrNull { it.third == "available" } ?: tried.firstOrNull { it.third == "downloading" } ?: tried.firstOrNull { it.third == "downloadable" }
        localClient = pick?.second; localName = pick?.first ?: ""; return pick?.third ?: "unavailable"
    }
    /** Every model with its status, for the screen. */
    suspend fun localSurvey(): List<Pair<String, String>> = LOCAL_MODELS.map { (name, stage, pref) -> name to runCatching { word(client(stage, pref).checkStatus()) }.getOrDefault("unavailable") }
    suspend fun downloadLocal(progress: (String) -> Unit) { (localClient ?: com.google.mlkit.genai.prompt.Generation.getClient()).download().collect { progress(it.toString().substringAfterLast('.').take(60)) } }

    /** What Claude has been sent and has written this calendar month through this app: tokens in, tokens out, calls. Counted from the usage each answer reports. */
    fun usage(ctx: Context): Triple<Long, Long, Int> { val m = java.time.YearMonth.now().toString(); val p = prefs(ctx); return Triple(p.getLong("in_$m", 0), p.getLong("out_$m", 0), p.getInt("calls_$m", 0)) }
    private fun count(ctx: Context, r: JSONObject, model: String) { val u = r.optJSONObject("usage") ?: return; val m = java.time.YearMonth.now().toString(); val p = prefs(ctx)
        val i = u.optLong("input_tokens") + u.optLong("cache_creation_input_tokens") + u.optLong("cache_read_input_tokens"); val o = u.optLong("output_tokens")
        p.edit().putLong("in_$m", p.getLong("in_$m", 0) + i).putLong("out_$m", p.getLong("out_$m", 0) + o).putInt("calls_$m", p.getInt("calls_$m", 0) + 1)
            .putLong("in_${m}_$model", p.getLong("in_${m}_$model", 0) + i).putLong("out_${m}_$model", p.getLong("out_${m}_$model", 0) + o).apply() }
    /** List prices in US dollars for a million tokens in and out, from the Claude pricing page as read on 23 December 2026 (Haiku for prompts up to 100,000 tokens). They change; the Console's own Cost page is the true figure. */
    val PRICES = mapOf("claude-fable-5-2" to (8.0 to 40.0), "claude-opus-5-6" to (4.0 to 20.0), "claude-sonnet-5-6" to (2.0 to 10.0), "claude-haiku-5-5" to (0.10 to 0.50))
    fun cost(model: String, tokensIn: Long, tokensOut: Long): Double? = PRICES[model]?.let { (a, b) -> tokensIn / 1e6 * a + tokensOut / 1e6 * b }
    /** About what this month's calls through this app have cost, by the list prices, and the tokens that could not be priced (sent before the app kept a count by model, or to a model with no listed price). */
    fun spent(ctx: Context): Pair<Double, Long> { val m = java.time.YearMonth.now().toString(); val p = prefs(ctx); var usd = 0.0; var known = 0L
        PRICES.keys.forEach { k -> val i = p.getLong("in_${m}_$k", 0); val o = p.getLong("out_${m}_$k", 0); usd += cost(k, i, o) ?: 0.0; known += i + o }
        return usd to (p.getLong("in_$m", 0) + p.getLong("out_$m", 0) - known).coerceAtLeast(0) }
    fun budget(ctx: Context) = prefs(ctx).getInt("budget_usd", 100)
    fun setBudget(ctx: Context, usd: Int) = prefs(ctx).edit().putInt("budget_usd", usd.coerceIn(1, 100000)).apply()
    /** What Claude's refusal of a request means, in plain words, with its own message kept. The error kinds are those of the Messages API. */
    fun explain(code: Int, body: String): String { val e = runCatching { JSONObject(body).getJSONObject("error") }.getOrNull(); val type = e?.optString("type").orEmpty(); val msg = e?.optString("message").orEmpty().ifBlank { body.take(200) }
        val plain = when { msg.contains("credit", true) && (msg.contains("balance", true) || msg.contains("low", true)) -> "This key's account has no credit to spend. Look at Billing in the Claude Console."
            type == "authentication_error" || code == 401 -> "Claude did not accept the key. Check that the whole key was pasted (it begins sk-ant-) and that it has not been deleted or expired in the Console."
            type == "permission_error" || code == 403 -> "This key is not allowed to do that. Check the key's workspace and what it is permitted in the Console."
            type == "not_found_error" || code == 404 -> "That model is not open to this key. Choose another model."
            type == "request_too_large" || code == 413 -> "Too much was sent at once. Ask about less, or a smaller picture."
            type == "rate_limit_error" || code == 429 -> "Your account's limit for this minute is reached. Wait a minute and try again."
            type == "overloaded_error" || code == 529 -> "Claude is busy just now. Try again shortly."
            code >= 500 -> "Claude's servers returned an error. Try again shortly."
            else -> "Claude refused the request." }
        return "$plain (Claude said: $msg)" }
    /** A smallest possible call with the saved key and model, to prove the set-up end to end. Costs a fraction of a cent. */
    suspend fun test(ctx: Context): String = runCatching { val a = ask(ctx, Engine.CLAUDE, "Reply with the single word: ready", longest = 16); "The key works. Claude (${model(ctx, Engine.CLAUDE)}) answered: ${a.trim().take(40)}" }
        .getOrElse { x -> if (x is java.io.IOException) "No answer reached the phone: check that it is online. (${x.message.orEmpty().take(120)})" else x.message ?: "The test failed." }
    /** Whether Claude may be sent a matter without the approval box each time (the owner's own switch). */
    fun freely(ctx: Context) = prefs(ctx).getBoolean("claude_freely", false)
    fun setFreely(ctx: Context, on: Boolean) = prefs(ctx).edit().putBoolean("claude_freely", on).apply()
    val CLAUDE_MODELS = listOf("claude-haiku-5-5" to "Quick", "claude-sonnet-5-6" to "Full", "claude-opus-5-6" to "Deepest", "claude-fable-5-2" to "Most advanced")

    suspend fun ask(ctx: Context, engine: Engine, prompt: String, longest: Int = 1500, image: ByteArray? = null, system: String? = null): String = withContext(Dispatchers.IO) {
        when (engine) {
            Engine.LOCAL -> (localClient ?: com.google.mlkit.genai.prompt.Generation.getClient()).generateContent(prompt).candidates.firstOrNull()?.text ?: "(no answer)"
            Engine.CLAUDE -> post("https://api.anthropic.com/v1/messages", mapOf("x-api-key" to key(ctx, engine), "anthropic-version" to "2023-06-01"),
                JSONObject().put("model", model(ctx, engine)).put("max_tokens", longest).apply { if (system != null) put("system", system) }.put("messages", JSONArray().put(JSONObject().put("role", "user").put("content",
                    if (image == null) prompt else JSONArray().put(JSONObject().put("type", "image").put("source", JSONObject().put("type", "base64").put("media_type", "image/jpeg").put("data", android.util.Base64.encodeToString(image, android.util.Base64.NO_WRAP)))).put(JSONObject().put("type", "text").put("text", prompt)))))).let { r ->
                runCatching { count(ctx, JSONObject(r), model(ctx, engine)) }
                JSONObject(r).optJSONArray("content")?.let { a -> (0 until a.length()).joinToString("") { a.getJSONObject(it).optString("text") } } ?: r }
            Engine.GEMINI -> post("https://generativelanguage.googleapis.com/v1beta/models/${model(ctx, engine)}:generateContent", mapOf("x-goog-api-key" to key(ctx, engine)),
                JSONObject().put("contents", JSONArray().put(JSONObject().put("parts", JSONArray().put(JSONObject().put("text", prompt)))))).let { r ->
                runCatching { JSONObject(r).getJSONArray("candidates").getJSONObject(0).getJSONObject("content").getJSONArray("parts").getJSONObject(0).getString("text") }.getOrDefault(r) }
        }
    }
    /**
     * Claude doing a task with the app's own tools (owner, 24 Dec 2026: Claude option 6). Claude is told which tools exist; when it asks for one the app runs it
     * on the phone and sends back the result; at most [turns] rounds. [step] is told each tool as it runs, so the screen can show what was done.
     */
    suspend fun act(ctx: Context, request: String, system: String, tools: JSONArray, turns: Int = 6, longest: Int = 1800, step: (String) -> Unit = {}, run: suspend (String, JSONObject) -> String): String = withContext(Dispatchers.IO) {
        val msgs = JSONArray().put(JSONObject().put("role", "user").put("content", request)); val said = StringBuilder()
        repeat(turns) {
            val raw = post("https://api.anthropic.com/v1/messages", mapOf("x-api-key" to key(ctx, Engine.CLAUDE), "anthropic-version" to "2023-06-01"),
                JSONObject().put("model", model(ctx, Engine.CLAUDE)).put("max_tokens", longest).put("system", system).put("tools", tools).put("messages", msgs))
            val r = runCatching { JSONObject(raw) }.getOrElse { return@withContext raw }; runCatching { count(ctx, r, model(ctx, Engine.CLAUDE)) }
            val content = r.optJSONArray("content") ?: return@withContext (r.optJSONObject("error")?.optString("message") ?: raw)
            val results = JSONArray()
            for (i in 0 until content.length()) { val b = content.getJSONObject(i)
                when (b.optString("type")) { "text" -> said.append(b.optString("text")).append("\n")
                    "tool_use" -> { val name = b.optString("name"); val input = b.optJSONObject("input") ?: JSONObject(); step("$name $input")
                        val out = runCatching { run(name, input) }.getOrElse { "The tool failed: " + (it.message ?: it.javaClass.simpleName) }
                        results.put(JSONObject().put("type", "tool_result").put("tool_use_id", b.optString("id")).put("content", out.take(12000))) } } }
            if (r.optString("stop_reason") != "tool_use" || results.length() == 0) return@withContext said.toString().trim()
            said.setLength(0); msgs.put(JSONObject().put("role", "assistant").put("content", content)); msgs.put(JSONObject().put("role", "user").put("content", results))
        }
        said.toString().trim().ifBlank { "Stopped after $turns rounds of tools without a final answer." }
    }

    private fun post(url: String, headers: Map<String, String>, body: JSONObject): String {
        val c = (URL(url).openConnection() as HttpURLConnection).apply { requestMethod = "POST"; doOutput = true; connectTimeout = 20_000; readTimeout = 300_000
            setRequestProperty("content-type", "application/json"); headers.forEach { (k, v) -> setRequestProperty(k, v) } }
        c.outputStream.use { it.write(body.toString().toByteArray()) }
        val ok = c.responseCode in 200..299
        val text = (if (ok) c.inputStream else c.errorStream)?.bufferedReader()?.use { it.readText() } ?: ""
        if (!ok) throw IllegalStateException(if (url.contains("anthropic.com")) explain(c.responseCode, text) else "HTTP ${c.responseCode}: " + text.take(300))
        return text
    }
}
