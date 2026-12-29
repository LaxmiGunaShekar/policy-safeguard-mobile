package com.policysafeguard.mobile.model

enum class Severity(val key: String, val label: String, val weight: Int) {
    RED("red", "Critical", 20),
    YELLOW("yellow", "Warning", 10),
    GREEN("green", "Info", 2);

    companion object {
        fun fromKey(key: String): Severity =
            entries.firstOrNull { it.key.equals(key, ignoreCase = true) } ?: GREEN
    }
}

enum class RiskLevel(val key: String, val label: String) {
    SAFE("safe", "Safe"),
    CAUTION("caution", "Caution"),
    DANGEROUS("dangerous", "Dangerous");

    companion object {
        fun fromScore(score: Int): RiskLevel = when {
            score <= 25 -> SAFE
            score <= 55 -> CAUTION
            else -> DANGEROUS
        }
    }
}

data class RiskMatch(
    val ruleId: String,
    val category: String,
    val severity: Severity,
    val baseSeverity: Severity,
    val matchedText: String,
    val contextSnippet: String,
    val description: String,
    val recommendation: String,
    val contextNote: String = "",
    val severityAdjusted: Boolean = false
)

data class GroupedClause(
    val category: String,
    val severity: Severity,
    val contextNote: String,
    val wasAdjusted: Boolean,
    val descriptions: List<String>,
    val recommendations: List<String>,
    val snippets: List<Pair<String, String>> // (contextSnippet, matchedText)
)

data class SeverityCounts(
    val red: Int = 0,
    val yellow: Int = 0,
    val green: Int = 0
)

data class ComplianceCheck(
    val checkId: String,
    val title: String,
    val regulation: String,
    val present: Boolean,
    val description: String,
    val evidence: String = ""
)

data class RiskReport(
    val totalMatches: Int,
    val overallRiskScore: Int,
    val riskLevel: RiskLevel,
    val severityCounts: SeverityCounts,
    val appContext: String,
    val contextLabel: String,
    val contextDescription: String,
    val negatedClausesSkipped: Int,
    val wordCount: Int,
    val policyWarning: String,
    val complianceChecks: List<ComplianceCheck>,
    val matches: List<RiskMatch>,
    val summary: String,
    val sourceLabel: String = "Pasted Policy",
    val sourceUrl: String = ""
)

data class AiSummaryResult(
    val summary: String,
    val source: String, // "gemini" | "backend" | "on-device" | "unavailable"
    val verdict: String, // "safe" | "caution" | "dangerous" | "unknown"
    val topRedFlags: List<String> = emptyList(),
    val missingProtections: List<String> = emptyList(),
    val goodSigns: List<String> = emptyList(),
    val model: String = "",
    val error: String? = null
)

data class QaMessage(
    val isUser: Boolean,
    val text: String,
    val source: String = "" // "gemini" | "backend" | "on-device" | "error"
)

data class ScanRecord(
    val id: String,
    val label: String,
    val url: String,
    val score: Int,
    val level: RiskLevel,
    val contextLabel: String,
    val redCount: Int,
    val yellowCount: Int,
    val greenCount: Int,
    val timestamp: Long,
    val previousScore: Int? = null,
    val policyText: String = ""
)

enum class AppLanguage(val code: String, val englishName: String, val nativeLabel: String) {
    ENGLISH("en", "English", "English"),
    TELUGU("te", "Telugu", "తెలుగు"),
    HINDI("hi", "Hindi", "हिन्दी");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: ENGLISH
    }
}

data class AppSettings(
    val geminiApiKey: String = "",
    val geminiModel: String = "gemini-3.5-flash-lite",
    val backendUrl: String = "",
    val responseLanguage: String = "en",
    val floatingPillEnabled: Boolean = true,
    val autoDetectEnabled: Boolean = true
)
