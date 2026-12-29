package com.policysafeguard.mobile.data

import android.util.Base64
import com.policysafeguard.mobile.model.AiSummaryResult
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
 */
object HybridAiService {
    private val JSON_MEDIA = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .build()

    private val FALLBACK_MODELS = listOf(
        "gemini-3.5-flash-lite",
        "gemini-3.1-flash-lite",
        "gemini-3.6-flash",
        "gemini-3.5-flash",
        "gemini-3.7-flash"
    )

    private fun modelChain(primary: String): List<String> =
        (listOf(primary.trim()) + FALLBACK_MODELS).filter { it.isNotEmpty() }.distinct()

    suspend fun summarize(
        text: String,
        report: RiskReport,
        settings: AppSettings
    ): AiSummaryResult = withContext(Dispatchers.IO) {
        // Tier 1: Direct Gemini API key
        if (settings.geminiApiKey.isNotBlank()) {
            val prompt = buildSummaryPrompt(text, report)
            val (raw, usedModel) = callGemini(prompt, settings.geminiApiKey, settings.geminiModel)
            if (raw != null) {
                parseSummaryJson(raw, "gemini", usedModel)?.let { return@withContext it }
                return@withContext AiSummaryResult(
                    summary = raw,
                    source = "gemini",
                    verdict = report.riskLevel.key,
                    model = usedModel
                )
            }
        }

        // Tier 2: Optional FastAPI backend
        if (settings.backendUrl.isNotBlank()) {
            callBackendSummary(text, report, settings.backendUrl)?.let { return@withContext it }
        }

        // Tier 3: Honest 100% Offline On-Device Fallback
        buildOfflineSummary(report)
    }

    suspend fun ask(
        text: String,
        question: String,
        report: RiskReport,
        settings: AppSettings
    ): Pair<String, String> = withContext(Dispatchers.IO) {
        val cleanQ = question.trim()
        if (cleanQ.isEmpty()) return@withContext ("Please enter a question." to "error")

        // Tier 1: Direct Gemini API
        if (settings.geminiApiKey.isNotBlank()) {
            val prompt = """
                You are a concise privacy lawyer assistant. Answer strictly from the policy text below.
                App Context: ${report.contextLabel}
                Rules:
                - 2-4 plain sentences, no markdown formatting.
                - If the policy does not specify, say "The policy does not clearly specify this."
                QUESTION: $cleanQ
                POLICY TEXT:
                ${text.take(28_000)}
            """.trimIndent()
            val (raw, _) = callGemini(prompt, settings.geminiApiKey, settings.geminiModel)
            if (!raw.isNullOrBlank()) return@withContext (raw to "gemini")
        }

        // Tier 2: Optional FastAPI backend
        if (settings.backendUrl.isNotBlank()) {
            callBackendAsk(text, cleanQ, report, settings.backendUrl)?.let { return@withContext it }
        }

        // Tier 3: Offline extractive sentence retrieval
        buildOfflineAnswer(text, cleanQ) to "on-device"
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
                            lastErr = "HTTP ${resp.code} on $model"
                            return@use null
                        }
                        extractGeminiText(str)
                    }
                }.getOrNull()?.takeIf { it.isNotBlank() }?.let { return@runCatching it.trim() }
            }
            error(lastErr)
        }
    }

    private fun buildSummaryPrompt(text: String, report: RiskReport): String {
        val flagged = report.matches.take(14).joinToString("\n") {
            "- [${it.severity.key.uppercase()}] ${it.category}: \"${it.matchedText}\""
        }.ifBlank { "None flagged by rules." }
        val missing = report.complianceChecks.filter { !it.present }.joinToString(", ") { it.title }
            .ifBlank { "None missing." }

        return """
            You are an expert privacy lawyer and consumer advocate reviewing a Privacy Policy / Terms of Service.
            APP CONTEXT: ${report.contextLabel}
            RULE-ENGINE RISK SCORE: ${report.overallRiskScore}/100
            RULE-ENGINE FLAGGED CLAUSES:
            $flagged
            MISSING STANDARD PROTECTIONS: $missing

            Cross-check the policy text with the findings above. Respond with ONLY valid JSON (no commentary outside JSON):
            {
              "verdict": "safe" | "caution" | "dangerous",
              "tldr": "3-4 plain-English sentences explaining what the user is agreeing to.",
              "top_red_flags": ["Up to 4 short strings describing real risks, or empty array if safe."],
              "missing_protections": ["Up to 3 short strings for missing protections."],
              "good_signs": ["Up to 3 short strings for user-friendly protections present."]
            }

            POLICY TEXT:
            ${text.take(28_000)}
        """.trimIndent()
    }

    private fun callGemini(prompt: String, apiKey: String, preferredModel: String): Pair<String?, String> {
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
        }
        for (model in modelChain(preferredModel)) {
            val url = "https://generativelanguage.googleapis.com/v1beta/models/$model:generateContent?key=${apiKey.trim()}"
            val req = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody(JSON_MEDIA))
                .build()
            val text = runCatching {
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@use null
                    extractGeminiText(resp.body?.string().orEmpty())
                }
            }.getOrNull()
            if (!text.isNullOrBlank()) return text.trim() to model
        }
        return null to preferredModel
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

    private fun parseSummaryJson(raw: String, source: String, model: String): AiSummaryResult? = runCatching {
        val cleaned = Regex("""```(?:json)?\s*(\{.*})\s*```""", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
            .find(raw)?.groupValues?.get(1)
            ?: Regex("""\{.*}""", RegexOption.DOT_MATCHES_ALL).find(raw)?.value
            ?: return null
        val o = JSONObject(cleaned)
        val verdict = o.optString("verdict", "caution").lowercase().let {
            if (it in setOf("safe", "caution", "dangerous")) it else "caution"
        }
        AiSummaryResult(
            summary = o.optString("tldr").ifBlank { raw },
            source = source,
            verdict = verdict,
            topRedFlags = o.optJSONArray("top_red_flags").toStringList(5),
            missingProtections = o.optJSONArray("missing_protections").toStringList(4),
            goodSigns = o.optJSONArray("good_signs").toStringList(4),
            model = model
        )
    }.getOrNull()

    private fun callBackendSummary(text: String, report: RiskReport, backendUrl: String): AiSummaryResult? = runCatching {
        val payload = JSONObject().apply {
            put("text", text.take(40_000))
            put("url", report.sourceUrl)
            put("context_override", report.appContext)
        }
        val req = Request.Builder()
            .url("${backendUrl.trimEnd('/')}/ai-summary")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val o = JSONObject(resp.body?.string().orEmpty())
            if (o.optString("source") == "unavailable") return null
            AiSummaryResult(
                summary = o.optString("summary"),
                source = "backend",
                verdict = o.optString("verdict", report.riskLevel.key),
                topRedFlags = o.optJSONArray("top_red_flags").toStringList(5),
                missingProtections = o.optJSONArray("missing_protections").toStringList(4),
                goodSigns = o.optJSONArray("good_signs").toStringList(4),
                model = o.optString("model")
            )
        }
    }.getOrNull()

    private fun callBackendAsk(
        text: String,
        question: String,
        report: RiskReport,
        backendUrl: String
    ): Pair<String, String>? = runCatching {
        val payload = JSONObject().apply {
            put("text", text.take(40_000))
            put("question", question)
            put("url", report.sourceUrl)
            put("context_override", report.appContext)
        }
        val req = Request.Builder()
            .url("${backendUrl.trimEnd('/')}/ask")
            .post(payload.toString().toRequestBody(JSON_MEDIA))
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return null
            val o = JSONObject(resp.body?.string().orEmpty())
            if (o.optString("source") == "unavailable") return null
            o.optString("answer").takeIf { it.isNotBlank() }?.let { it to "backend" }
        }
    }.getOrNull()

    private fun buildOfflineSummary(report: RiskReport): AiSummaryResult {
        val redCats = report.matches.filter { it.severity == Severity.RED }.map { it.category }.distinct()
        val yellowCats = report.matches.filter { it.severity == Severity.YELLOW }.map { it.category }.distinct()
        val missing = report.complianceChecks.filter { !it.present }.map { it.title }.take(4)
        val present = report.complianceChecks.filter { it.present }.map { it.title }.take(4)

        val tldr = buildString {
            append("On-device summary (offline mode — add a free Gemini key or backend URL in Settings for full AI nuance). ")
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
            model = "42-Rule Local Engine"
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
            return "On-device search: try asking with specific keywords like 'sell data', 'delete account', 'auto-debit', 'contacts', or 'location'."
        }

        val sentences = text
            .replace(Regex("""\s+"""), " ")
            .split(Regex("""(?<=[.!?])\s+"""))
            .map { it.trim() }
            .filter { it.length in 25..400 }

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
            "On-device search: no sentence matched those keywords directly. Add a free Gemini key in Settings for full semantic Q&A."
        } else {
            "Closest policy excerpts (on-device mode): " + ranked.joinToString(" | ") { "\"${it.first}\"" }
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
