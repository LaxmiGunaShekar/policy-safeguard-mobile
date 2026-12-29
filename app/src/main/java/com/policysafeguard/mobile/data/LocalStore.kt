package com.policysafeguard.mobile.data

import android.content.Context
import com.policysafeguard.mobile.model.AppSettings
import com.policysafeguard.mobile.model.RiskLevel
import com.policysafeguard.mobile.model.RiskReport
import com.policysafeguard.mobile.model.ScanRecord
import org.json.JSONArray
import org.json.JSONObject

class LocalStore(context: Context) {
    private val prefs = context.getSharedPreferences("policy_safeguard_prefs", Context.MODE_PRIVATE)

    fun loadSettings(): AppSettings = AppSettings(
        geminiApiKey = prefs.getString("gemini_api_key", "") ?: "",
        geminiModel = prefs.getString("gemini_model", "gemini-3.5-flash-lite") ?: "gemini-3.5-flash-lite",
        backendUrl = prefs.getString("backend_url", "") ?: "",
        responseLanguage = prefs.getString("response_language", "en") ?: "en",
        floatingPillEnabled = prefs.getBoolean("floating_pill_enabled", true),
        autoDetectEnabled = prefs.getBoolean("auto_detect_enabled", true)
    )

    fun saveSettings(settings: AppSettings) {
        prefs.edit()
            .putString("gemini_api_key", settings.geminiApiKey.trim())
            .putString("gemini_model", settings.geminiModel.trim().ifEmpty { "gemini-3.5-flash-lite" })
            .putString("backend_url", HybridAiService.normalizeBackendUrl(settings.backendUrl))
            .putString("response_language", settings.responseLanguage.ifBlank { "en" })
            .putBoolean("floating_pill_enabled", settings.floatingPillEnabled)
            .putBoolean("auto_detect_enabled", settings.autoDetectEnabled)
            .apply()
    }

    fun loadHistory(): List<ScanRecord> {
        val raw = prefs.getString("scan_history", "[]") ?: "[]"
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ScanRecord(
                            id = o.optString("id"),
                            label = o.optString("label"),
                            url = o.optString("url"),
                            score = o.optInt("score"),
                            level = RiskLevel.fromScore(o.optInt("score")),
                            contextLabel = o.optString("contextLabel", "General Web / App"),
                            redCount = o.optInt("redCount"),
                            yellowCount = o.optInt("yellowCount"),
                            greenCount = o.optInt("greenCount"),
                            timestamp = o.optLong("timestamp"),
                            previousScore = if (o.has("previousScore") && !o.isNull("previousScore")) o.getInt("previousScore") else null,
                            policyText = o.optString("policyText", "")
                        )
                    )
                }
            }.sortedByDescending { it.timestamp }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveScan(report: RiskReport, policyText: String): ScanRecord {
        val existing = loadHistory().toMutableList()
        val key = (report.sourceUrl.ifBlank { report.sourceLabel }).lowercase().take(120)
        val prev = existing.firstOrNull { it.id == key }

        val record = ScanRecord(
            id = key,
            label = report.sourceLabel.ifBlank { "Scanned Policy" },
            url = report.sourceUrl,
            score = report.overallRiskScore,
            level = report.riskLevel,
            contextLabel = report.contextLabel,
            redCount = report.severityCounts.red,
            yellowCount = report.severityCounts.yellow,
            greenCount = report.severityCounts.green,
            timestamp = System.currentTimeMillis(),
            previousScore = prev?.score,
            policyText = policyText.take(25_000)
        )

        existing.removeAll { it.id == key }
        existing.add(0, record)
        val trimmed = existing.take(30)

        val arr = JSONArray()
        for (r in trimmed) {
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("label", r.label)
                    put("url", r.url)
                    put("score", r.score)
                    put("contextLabel", r.contextLabel)
                    put("redCount", r.redCount)
                    put("yellowCount", r.yellowCount)
                    put("greenCount", r.greenCount)
                    put("timestamp", r.timestamp)
                    if (r.previousScore != null) put("previousScore", r.previousScore)
                    put("policyText", r.policyText)
                }
            )
        }
        prefs.edit().putString("scan_history", arr.toString()).apply()
        return record
    }

    fun clearHistory() {
        prefs.edit().remove("scan_history").apply()
    }
}
