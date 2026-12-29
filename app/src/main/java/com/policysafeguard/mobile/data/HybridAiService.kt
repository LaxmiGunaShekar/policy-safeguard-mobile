package com.policysafeguard.mobile.data

import android.util.Base64
import com.policysafeguard.mobile.model.AiSummaryResult
import com.policysafeguard.mobile.model.AppLanguage
import com.policysafeguard.mobile.model.AppSettings
import com.policysafeguard.mobile.model.RiskReport
import com.policysafeguard.mobile.model.Severity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

/**
 * 3-Tier Smart Hybrid AI Service:
 *  Tier 1: Direct free-tier Google Gemini API (with multi-model fallback chain)
 *  Tier 2: Optional FastAPI backend URL (laptop Wi-Fi IP or cloud deploy)
 *  Tier 3: 100% free, offline On-Device summary & extractive Q&A fallback
 *
 * Never swallows Tier 1/2 errors silently — surfaces exact diagnostics so users
 * always know whether AI ran live or why it fell back to On-Device Mode.
 */
object HybridAiService {
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    val AVAILABLE_MODELS = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
        "gemini-3.6-flash",
        "gemini-3.5-flash",
        "gemini-3.7-flash"
    )

    fun normalizeBackendUrl(raw: String): String {
        val trimmed = raw.trim().trimEnd('/')
        if (trimmed.isEmpty()) return ""
        val withScheme = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "http://$trimmed"
        }
        return withScheme.removeSuffix("/health").trimEnd('/')
    }

    private fun modelChain(primary: String): List<String> =
        (listOf(primary.trim()) + AVAILABLE_MODELS).filter { it.isNotEmpty() }.distinct()

    /** Quick live check for Settings "Test Gemini Key" button. */
    suspend fun testGeminiKey(apiKey: String, preferredModel: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val key = apiKey.trim()
                if (key.isEmpty()) error("Enter a Gemini API key first.")
                val (reply, model, err) = callGemini("Reply with the single word OK.", key, preferredModel)
                if (reply != null) {
                    "Connected · $model"
                } else {
                    error(err ?: "Could not reach Gemini API.")
                }
            }
        }

    /** Quick live check for Settings "Test Backend" button. */
    suspend fun testBackend(rawUrl: String): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val base = normalizeBackendUrl(rawUrl)
            if (base.isEmpty()) error("Enter a backend URL first (e.g. http://192.168.1.5:8000).")
            val req = Request.Builder().url("$base/health").get().build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) error("Backend returned HTTP ${resp.code}.")
                val body = resp.body?.string().orEmpty()
                val version = runCatching { JSONObject(body).optString("version", "ok") }.getOrDefault("ok")
                "Online · v$version ($base)"
            }
        }.recoverCatching { ex ->
            val msg = ex.message.orEmpty()
            if (msg.startsWith("Enter ") || msg.startsWith("Backend returned")) throw ex
            throw IllegalStateException("Cannot reach server ($msg). Make sure uvicorn runs with --host 0.0.0.0 --port 8000 and phone is on the same Wi-Fi.")
        }
    }

    suspend fun summarize(
        text: String,
        report: RiskReport,
        settings: AppSettings
    ): AiSummaryResult = withContext(Dispatchers.IO) {
        val notes = mutableListOf<String>()

        // Tier 1: Direct Gemini API key (request structured JSON mode directly!)
        if (settings.geminiApiKey.isNotBlank()) {
            val lang = AppLanguage.fromCode(settings.responseLanguage)
            val prompt = buildSummaryPrompt(text, report, lang)
            val (raw, usedModel, err) = callGemini(prompt, settings.geminiApiKey, settings.geminiModel, jsonMode = true)
            if (raw != null) {
                parseSummaryJson(raw, "gemini", usedModel)?.let { return@withContext it }
                val cleanText = stripJsonOrFallback(raw, report)
                return@withContext AiSummaryResult(
                    summary = cleanText,
                    source = "gemini",
                    verdict = report.riskLevel.key,
                    model = usedModel
                )
            }
            if (!err.isNullOrBlank()) notes.add("Gemini: $err")
        }

        // Tier 2: Optional FastAPI backend
        val baseUrl = normalizeBackendUrl(settings.backendUrl)
        if (baseUrl.isNotBlank()) {
            val (backendRes, err) = callBackendSummary(text, report, baseUrl)
            if (backendRes != null) return@withContext backendRes
            if (!err.isNullOrBlank()) notes.add("Backend: $err")
        }

        // Tier 3: Honest 100% Offline On-Device Fallback with exact diagnostic reason
        val reason = when {
            notes.isNotEmpty() -> notes.joinToString(" | ")
            else -> "No Gemini API key or FastAPI Backend URL configured in Settings."
        }
        buildOfflineSummary(report, reason)
    }

    suspend fun ask(
        text: String,
        question: String,
        report: RiskReport,
        settings: AppSettings
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val cleanQ = question.trim()
        if (cleanQ.isEmpty()) return@withContext ("Please enter a question." to "error")

        val notes = mutableListOf<String>()

        // Tier 1: Direct Gemini API
        if (settings.geminiApiKey.isNotBlank()) {
            val lang = AppLanguage.fromCode(settings.responseLanguage)
            val langInstruction = languageInstruction(lang)
            val prompt = """
                You are a warm, smart, trustworthy friend helping an everyday non-technical person understand a Privacy Policy / Terms page.
                App Context: ${report.contextLabel}

                HOW TO SPEAK:
                - Explain clearly in simple, friendly everyday language — NOT like a stiff corporate lawyer or robot.
                - Avoid heavy legal/tech jargon; if you mention a term (like "arbitration" or "biometric" or "third-party broker"), immediately explain what it actually means for the user's phone, privacy, or money.
                - Be honest and balanced: reassure them when something is normal/safe, warn them kindly when something feels risky.
                - Answer in 2-5 short, easy-to-read plain sentences (no markdown formatting).
                - If the policy does NOT mention it, say honestly that the policy doesn't clearly explain this (in the requested language).

                $langInstruction

                USER QUESTION: $cleanQ
                POLICY TEXT:
                ${text.take(28_000)}
            """.trimIndent()
            val (raw, _, err) = callGemini(prompt, settings.geminiApiKey, settings.geminiModel)
            if (!raw.isNullOrBlank()) return@withContext (raw to "gemini")
            if (!err.isNullOrBlank()) notes.add("Gemini: $err")
        }

        // Tier 2: Optional FastAPI backend
        val baseUrl = normalizeBackendUrl(settings.backendUrl)
        if (baseUrl.isNotBlank()) {
            val (ans, err) = callBackendAsk(text, cleanQ, report, baseUrl)
            if (ans != null) return@withContext (ans to "backend")
            if (!err.isNullOrBlank()) notes.add("Backend: $err")
        }

        // Tier 3: Offline extractive sentence retrieval + clear note
        val offline = buildOfflineAnswer(text, cleanQ)
        val suffix = if (notes.isNotEmpty()) "\n(${notes.joinToString(" | ")})" else ""
        (offline + suffix) to "on-device"
    }

    suspend fun extractTextFromImage(
        imageBytes: ByteArray,
        mimeType: String,
        settings: AppSettings
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (settings.geminiApiKey.isBlank()) {
                error("Add a free Gemini API key in Settings to use Screenshot OCR (or paste the text directly).")
            }
            val b64 = Base64.encodeToString(imageBytes, Base64.NO_WRAP)
            val bodyJson = JSONObject().apply {
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray()
                                .put(JSONObject().put("text", "Transcribe ALL visible Privacy Policy or Terms of Service text from this screenshot verbatim as plain text. No commentary."))
                                .put(
                                    JSONObject().put(
                                        "inlineData",
                                        JSONObject()
                                            .put("mimeType", mimeType)
                                            .put("data", b64)
                                    )
                                )
                        )
                    )
                )
            }
            var lastErr = "OCR failed"
            for (model in modelChain(settings.geminiModel)) {
                val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${settings.geminiApiKey.trim()}"
                val req = Request.Builder()
                    .url(url)
                    .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
                    .build()
                runCatching {
                    client.newCall(req).execute().use { resp ->
                        val str = resp.body?.string().orEmpty()
                        if (!resp.isSuccessful) {
                            lastErr = friendlyHttpError(resp.code, str, model)
                            return@use null
                        }
                        extractGeminiText(str)
                    }
                }.onFailure { lastErr = it.message ?: "Network error" }
                    .getOrNull()?.takeIf { it.isNotBlank() }?.let { return@runCatching it.trim() }
            }
            error(lastErr)
        }
    }

    private fun languageInstruction(lang: AppLanguage): String = when (lang) {
        AppLanguage.ENGLISH -> "LANGUAGE: Write in clear, natural, everyday English."
        AppLanguage.TELUGU -> """
            LANGUAGE: Write the ENTIRE explanation (tldr and all bullet points) in natural, everyday Telugu (తెలుగు script).
            CRITICAL: Do NOT do a stiff word-for-word translation! Explain the meaning warmly and naturally as a fluent Telugu speaker would explain it to their family or friend (keep brand names like SMS, OTP, GPS, KYC if commonly used in Telugu conversation).
        """.trimIndent()
        AppLanguage.HINDI -> """
            LANGUAGE: Write the ENTIRE explanation (tldr and all bullet points) in natural, everyday Hindi (देवनागरी script).
            CRITICAL: Do NOT do a stiff word-for-word translation! Explain the meaning warmly and naturally as a fluent Hindi speaker would explain it to their family or friend (keep common everyday words like SMS, OTP, GPS, KYC if helpful).
        """.trimIndent()
    }

    private fun buildSummaryPrompt(text: String, report: RiskReport, lang: AppLanguage): String {
        val flagged = report.matches.take(14).joinToString("\n") {
            "- [${it.severity.key.uppercase()}] ${it.category}: \"${it.matchedText}\""
        }.ifBlank { "None flagged by rules." }
        val missing = report.complianceChecks.filter { !it.present }.joinToString(", ") { it.title }
            .ifBlank { "None missing." }

        return """
            You are a warm, smart, trustworthy friend explaining a Privacy Policy / Terms of Service to an everyday person who does NOT understand legal or tech language.
            APP CONTEXT: ${report.contextLabel}
            RULE-ENGINE RISK SCORE: ${report.overallRiskScore}/100
            RULE-ENGINE FLAGGED CLAUSES:
            $flagged
            MISSING STANDARD PROTECTIONS: $missing

            HOW TO EXPLAIN (VERY IMPORTANT):
            - Talk like a helpful human friend, NOT a strict legal textbook or corporate robot.
            - Use simple, everyday examples of what actually happens to their phone, contacts, photos, location, or bank account.
            - Avoid dry legal/tech jargon. If a concept matters (like "binding arbitration" or "indefinite retention"), explain it plainly (e.g., "if a problem happens, you can't take them to court" or "they may keep your data forever").
            - Cross-check the policy text with the rule findings above — ignore any rule false positive if the policy actually protects the user or says they do NOT do that.
            - Be fair: if something is normal and harmless for a ${report.contextLabel} app, say so calmly!

            ${languageInstruction(lang)}

            Respond with ONLY valid JSON (keep the JSON keys in English, write all string values in the requested language above):
            {
              "verdict": "safe" | "caution" | "dangerous",
              "tldr": "3-4 friendly, crystal-clear everyday sentences telling the user what they are really agreeing to and whether they should worry.",
              "top_red_flags": ["Up to 4 short, easy-to-understand bullet points of real risks, or empty array if safe."],
              "missing_protections": ["Up to 3 short, plain-language bullets of helpful rights/protections that are missing."],
              "good_signs": ["Up to 3 short, plain-language bullets of good/safe things this app actually promises."]
            }

            POLICY TEXT:
            ${text.take(28_000)}
        """.trimIndent()
    }

    private data class GeminiCallResult(val text: String?, val model: String, val error: String?)

    private fun callGemini(
        prompt: String,
        apiKey: String,
        preferredModel: String,
        jsonMode: Boolean = false
    ): GeminiCallResult {
        val bodyJson = JSONObject().apply {
            put(
                "contents",
                JSONArray().put(
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", prompt))
                    )
                )
            )
            if (jsonMode) {
                put(
                    "generationConfig",
                    JSONObject()
                        .put("responseMimeType", "application/json")
                        .put("temperature", 0.2)
                        .put("maxOutputTokens", 1200)
                )
            }
        }
        var lastError: String? = null
        for (model in modelChain(preferredModel)) {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${apiKey.trim()}"
            val req = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
                .build()
            try {
                client.newCall(req).execute().use { resp ->
                    val bodyStr = resp.body?.string().orEmpty()
                    if (!resp.isSuccessful) {
                        lastError = friendlyHttpError(resp.code, bodyStr, model)
                        // Stop immediately on invalid API key (no point retrying other models)
                        if (resp.code == 400 && bodyStr.contains("API_KEY_INVALID", true)) {
                            return GeminiCallResult(null, model, "Invalid Gemini API key.")
                        }
                        if (resp.code == 401 || resp.code == 403) {
                            return GeminiCallResult(null, model, lastError)
                        }
                    } else {
                        val txt = extractGeminiText(bodyStr)
                        if (!txt.isNullOrBlank()) return GeminiCallResult(txt.trim(), model, null)
                        lastError = "$model returned an empty response."
                    }
                }
            } catch (ex: Exception) {
                lastError = "Network error (${ex.javaClass.simpleName}): check internet connection."
            }
        }
        return GeminiCallResult(null, preferredModel, lastError ?: "Gemini call failed.")
    }

    private fun friendlyHttpError(code: Int, body: String, model: String): String = when (code) {
        400 -> if (body.contains("API_KEY", true)) "Invalid Gemini API key." else "HTTP 400 on $model."
        401, 403 -> "API key rejected (HTTP $code). Check your key in Google AI Studio."
        404 -> "Model $model not found."
        429 -> "Free-tier quota limit reached on $model (HTTP 429)."
        503 -> "Gemini overloaded right now (HTTP 503)."
        else -> "HTTP $code on $model."
    }

    private fun extractGeminiText(jsonStr: String): String? = runCatching {
        val root = JSONObject(jsonStr)
        val candidates = root.optJSONArray("candidates") ?: return null
        if (candidates.length() == 0) return null
        val parts = candidates.getJSONObject(0)
            .optJSONObject("content")
            ?.optJSONArray("parts") ?: return null
        if (parts.length() == 0) return null
        parts.getJSONObject(0).optString("text", "").takeIf { it.isNotBlank() }
    }.getOrNull()

    internal fun parseSummaryJson(raw: String, source: String, model: String): AiSummaryResult? {
        val stripped = raw.trim()
            .replace(Regex("""^```(?:json)?\s*""", RegexOption.IGNORE_CASE), "")
            .replace(Regex("""\s*```$"""), "")
            .trim()
        val firstBrace = stripped.indexOf('{')
        val lastBrace = stripped.lastIndexOf('}')
        val candidate = if (firstBrace >= 0 && lastBrace > firstBrace) {
            stripped.substring(firstBrace, lastBrace + 1)
                .replace(Regex(""",\s*([}\]])"""), "$1")
        } else {
            stripped
        }

        // Primary strict JSON parse
        val strict = runCatching {
            val o = JSONObject(candidate)
            val verdict = o.optString("verdict", "caution").lowercase().let {
                if (it in setOf("safe", "caution", "dangerous")) it else "caution"
            }
            val tldr = o.optString("tldr").trim()
            if (tldr.isEmpty()) return@runCatching null
            AiSummaryResult(
                summary = tldr,
                source = source,
                verdict = verdict,
                topRedFlags = o.optJSONArray("top_red_flags").toStringList(5),
                missingProtections = o.optJSONArray("missing_protections").toStringList(4),
                goodSigns = o.optJSONArray("good_signs").toStringList(4),
                model = model
            )
        }.getOrNull()
        if (strict != null) return strict

        // Resilient field-by-field recovery (handles truncated or slightly malformed JSON)
        val tldrMatch = Regex(""""tldr"\s*:\s*"((?:\\.|[^"\\])*)"""").find(stripped)
            ?: return null
        val tldrText = tldrMatch.groupValues[1]
            .replace("\\\"", "\"")
            .replace("\\n", " ")
            .replace("\\\\", "\\")
            .trim()
        if (tldrText.isEmpty()) return null

        val verdictMatch = Regex(""""verdict"\s*:\s*"(safe|caution|dangerous)"""", RegexOption.IGNORE_CASE)
            .find(stripped)?.groupValues?.get(1)?.lowercase() ?: "caution"

        fun extractArrayItems(fieldName: String): List<String> {
            val block = Regex(""""$fieldName"\s*:\s*\[([^\]]*)\]?""", RegexOption.DOT_MATCHES_ALL)
                .find(stripped)?.groupValues?.get(1) ?: return emptyList()
            return Regex(""""((?:\\.|[^"\\])*)"""").findAll(block)
                .map { it.groupValues[1].replace("\\\"", "\"").trim() }
                .filter { it.isNotEmpty() }
                .take(5)
                .toList()
        }

        return AiSummaryResult(
            summary = tldrText,
            source = source,
            verdict = verdictMatch,
            topRedFlags = extractArrayItems("top_red_flags"),
            missingProtections = extractArrayItems("missing_protections"),
            goodSigns = extractArrayItems("good_signs"),
            model = model
        )
    }

    private fun stripJsonOrFallback(raw: String, report: RiskReport): String {
        val t = raw.trim()
        // Never dump raw JSON braces to the user
        if (t.startsWith("```") || (t.startsWith("{") && t.contains("\"tldr\""))) {
            return report.summary
        }
        return t
    }

    private fun callBackendSummary(text: String, report: RiskReport, backendUrl: String): Pair<AiSummaryResult?, String?> {
        return try {
            val payload = JSONObject().apply {
                put("text", text.take(40_000))
                put("url", report.sourceUrl)
                put("context_override", report.appContext)
            }
            val req = Request.Builder()
                .url("$backendUrl/ai-summary")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null to "HTTP ${resp.code}"
                val o = JSONObject(resp.body?.string().orEmpty())
                if (o.optString("source") == "unavailable") {
                    return null to o.optString("error", "AI unavailable on backend.")
                }
                AiSummaryResult(
                    summary = o.optString("summary"),
                    source = "backend",
                    verdict = o.optString("verdict", report.riskLevel.key),
                    topRedFlags = o.optJSONArray("top_red_flags").toStringList(5),
                    missingProtections = o.optJSONArray("missing_protections").toStringList(4),
                    goodSigns = o.optJSONArray("good_signs").toStringList(4),
                    model = o.optString("model")
                ) to null
            }
        } catch (ex: Exception) {
            null to "Unreachable (${ex.javaClass.simpleName})"
        }
    }

    private fun callBackendAsk(
        text: String,
        question: String,
        report: RiskReport,
        backendUrl: String
    ): Pair<String?, String?> {
        return try {
            val payload = JSONObject().apply {
                put("text", text.take(40_000))
                put("question", question)
                put("url", report.sourceUrl)
                put("context_override", report.appContext)
            }
            val req = Request.Builder()
                .url("$backendUrl/ask")
                .post(payload.toString().toRequestBody(JSON_MEDIA))
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return null to "HTTP ${resp.code}"
                val o = JSONObject(resp.body?.string().orEmpty())
                if (o.optString("source") == "unavailable") {
                    return null to o.optString("error", "AI unavailable on backend.")
                }
                o.optString("answer").takeIf { it.isNotBlank() } to null
            }
        } catch (ex: Exception) {
            null to "Unreachable (${ex.javaClass.simpleName})"
        }
    }

    private fun buildOfflineSummary(report: RiskReport, fallbackReason: String): AiSummaryResult {
        val redCats = report.matches.filter { it.severity == Severity.RED }.map { it.category }.distinct()
        val yellowCats = report.matches.filter { it.severity == Severity.YELLOW }.map { it.category }.distinct()
        val missing = report.complianceChecks.filter { !it.present }.map { it.title }.take(4)
        val present = report.complianceChecks.filter { it.present }.map { it.title }.take(4)

        val tldr = buildString {
            append("For a ${report.contextLabel} service, this policy scores ${report.overallRiskScore}/100 (${report.riskLevel.label.uppercase()}). ")
            if (redCats.isNotEmpty()) {
                append("Major concerns were flagged in: ${redCats.take(3).joinToString(", ")}. ")
            } else if (yellowCats.isNotEmpty()) {
                append("No critical red flags were found, though review warning clauses in: ${yellowCats.take(3).joinToString(", ")}. ")
            } else {
                append("No major risky clauses matched the 42-rule scanner. ")
            }
            if (report.negatedClausesSkipped > 0) {
                append("${report.negatedClausesSkipped} protective/negated statement(s) were filtered out.")
            }
        }

        return AiSummaryResult(
            summary = tldr.trim(),
            source = "on-device",
            verdict = report.riskLevel.key,
            topRedFlags = redCats.take(4),
            missingProtections = missing,
            goodSigns = present,
            model = "42-Rule Local Engine",
            error = fallbackReason
        )
    }

    private fun buildOfflineAnswer(text: String, question: String): String {
        val stopWords = setOf(
            "the", "and", "for", "that", "this", "with", "from", "your", "they", "them",
            "can", "will", "are", "does", "what", "how", "when", "about", "any", "have", "there"
        )
        val keywords = question.lowercase()
            .replace(Regex("""[^a-z0-9\s]"""), " ")
            .split(' ')
            .filter { it.length >= 3 && it !in stopWords }
            .distinct()

        if (keywords.isEmpty()) {
            return "On-device search: try specific keywords like 'sell data', 'delete account', 'auto-debit', 'contacts', or 'location'."
        }

        val sentences = text
            .replace(Regex("""\s+"""), " ")
            .split(Regex("""(?<=[.!?])\s+"""))
            .map { it.trim() }
            .filter { it.length in 25..420 }

        val ranked = sentences
            .map { s ->
                val low = s.lowercase()
                val score = keywords.sumOf { kw -> if (low.contains(kw)) 1 else 0 }
                s to score
            }
            .filter { it.second > 0 }
            .sortedByDescending { it.second }
            .take(2)

        return if (ranked.isEmpty()) {
            "On-device search: no sentence matched those keywords directly. Configure Gemini or FastAPI in Settings for semantic Q&A."
        } else {
            "Closest policy excerpts:\n" + ranked.joinToString("\n\n") { "• \"${it.first}\"" }
        }
    }

    private fun JSONArray?.toStringList(limit: Int): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until minOf(length(), limit)) {
                val s = optString(i).trim()
                if (s.isNotEmpty()) add(s)
            }
        }
    }
}
