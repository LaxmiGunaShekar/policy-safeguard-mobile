package com.policysafeguard.mobile.engine

import com.policysafeguard.mobile.model.GroupedClause
import com.policysafeguard.mobile.model.RiskLevel
import com.policysafeguard.mobile.model.RiskMatch
import com.policysafeguard.mobile.model.RiskReport
import com.policysafeguard.mobile.model.Severity
import com.policysafeguard.mobile.model.SeverityCounts

object RiskEngine {
    private const val CONTEXT_WINDOW = 220
    private const val MIN_POLICY_WORDS = 60

    private val WHITESPACE_RX = Regex("""\s+""")

    private val NEGATION_PREFIX_RX = Regex(
        """\b(?:do\s+not|does\s+not|did\s+not|don't|doesn't|will\s+not|won't|never|cannot|can\s+not|strictly\s+prohibit\w*|no\s+longer|refuse\s+to|refrain\s+from|without\s+selling|not\s+knowingly|not\s+sell|not\s+share|not\s+collect|not\s+track|not\s+use|neither\s+sell|nor\s+sell|we\s+avoid)\b""",
        RegexOption.IGNORE_CASE
    )

    private val USER_RIGHT_RX = Regex(
        """\b(?:you\s+(?:may|can|have\s+the\s+right\s+to)\s+(?:request|delete|remove|erase|export|cancel|close|opt[\s-]?out)|request\s+(?:data\s+export\s+or\s+)?(?:permanent\s+)?deletion\s+of\s+your\s+account|only\s+if\s+you\s+(?:choose|explicitly\s+opt\s+in)|at\s+your\s+request)\b""",
        RegexOption.IGNORE_CASE
    )

    private val CONTRAST_IN_MATCH_RX = Regex(
        """\b(?:but|however|except\s+(?:that|when|for)|although)\b""",
        RegexOption.IGNORE_CASE
    )

    private val CONTRAST_RX = Regex(
        """\b(?:but|however|except|unless|although)\b""",
        RegexOption.IGNORE_CASE
    )

    private val NEGATION_SENSITIVE = setOf(
        "Data Selling to Third Parties",
        "Contact List Access",
        "Location Tracking",
        "Camera & Microphone Access",
        "Children's Data Collection",
        "Biometric Data Collection",
        "Cross-Device Tracking",
        "Indefinite Data Retention"
    )

    private val NEVER_SUPPRESS_IDS = setOf("DATA_SELL_005", "TERM_002", "RETAIN_003")

    fun analyze(
        rawText: String,
        url: String = "",
        sourceLabel: String = "Scanned Policy",
        contextOverride: String? = null
    ): RiskReport {
        val cleaned = rawText.replace(WHITESPACE_RX, " ").trim()
        val profile = ContextProfiler.detectContext(cleaned, url, contextOverride)

        if (cleaned.isEmpty()) {
            return RiskReport(
                totalMatches = 0,
                overallRiskScore = 0,
                riskLevel = RiskLevel.SAFE,
                severityCounts = SeverityCounts(),
                appContext = profile.key,
                contextLabel = profile.displayName,
                contextDescription = profile.description,
                negatedClausesSkipped = 0,
                wordCount = 0,
                policyWarning = "No text provided for analysis.",
                complianceChecks = emptyList(),
                matches = emptyList(),
                summary = "No text provided for analysis.",
                sourceLabel = sourceLabel,
                sourceUrl = url
            )
        }

        val wordCount = cleaned.split(' ').count { it.isNotBlank() }
        val matches = mutableListOf<RiskMatch>()
        val seenSpans = mutableSetOf<Triple<String, Int, Int>>()
        var skippedNegations = 0

        for (rule in RiskRules.ALL) {
            for (m in rule.pattern.findAll(cleaned)) {
                val start = m.range.first
                val end = m.range.last + 1
                val key = Triple(rule.ruleId, start, end)
                if (!seenSpans.add(key)) continue

                if (isFalsePositiveNegation(rule, cleaned, start, end)) {
                    skippedNegations++
                    continue
                }

                val matchedText = m.value.trim()
                val snippet = extractContext(cleaned, start, end)
                val adj = ContextProfiler.evaluateClauseContext(
                    category = rule.category.displayName,
                    baseSeverity = rule.severity,
                    matchedText = matchedText,
                    profile = profile,
                    ruleId = rule.ruleId
                )

                matches.add(
                    RiskMatch(
                        ruleId = rule.ruleId,
                        category = rule.category.displayName,
                        severity = adj.severity,
                        baseSeverity = rule.severity,
                        matchedText = matchedText,
                        contextSnippet = snippet,
                        description = rule.description,
                        recommendation = rule.recommendation,
                        contextNote = adj.note,
                        severityAdjusted = adj.adjusted
                    )
                )
            }
        }

        matches.sortBy { it.severity.ordinal }

        val counts = SeverityCounts(
            red = matches.count { it.severity == Severity.RED },
            yellow = matches.count { it.severity == Severity.YELLOW },
            green = matches.count { it.severity == Severity.GREEN }
        )

        val score = calculateScore(matches, profile)
        val level = RiskLevel.fromScore(score)
        val compliance = Compliance.runChecks(cleaned)
        val warning = if (wordCount < MIN_POLICY_WORDS) {
            "Only $wordCount words scanned. Open the full Privacy Policy/Terms page or paste the complete text for deeper results."
        } else ""

        return RiskReport(
            totalMatches = matches.size,
            overallRiskScore = score,
            riskLevel = level,
            severityCounts = counts,
            appContext = profile.key,
            contextLabel = profile.displayName,
            contextDescription = profile.description,
            negatedClausesSkipped = skippedNegations,
            wordCount = wordCount,
            policyWarning = warning,
            complianceChecks = compliance,
            matches = matches,
            summary = generateRuleSummary(matches, score, level, profile, skippedNegations),
            sourceLabel = sourceLabel,
            sourceUrl = url
        )
    }

    fun groupMatches(matches: List<RiskMatch>): List<GroupedClause> {
        val map = linkedMapOf<String, MutableList<RiskMatch>>()
        for (m in matches) {
            map.getOrPut(m.category) { mutableListOf() }.add(m)
        }
        return map.entries.map { (cat, list) ->
            val topSev = list.minBy { it.severity.ordinal }.severity
            val ctxMatch = list.firstOrNull { it.contextNote.isNotEmpty() }
            GroupedClause(
                category = cat,
                severity = topSev,
                contextNote = ctxMatch?.contextNote ?: "",
                wasAdjusted = ctxMatch?.severityAdjusted ?: false,
                descriptions = list.map { it.description }.distinct(),
                recommendations = list.map { it.recommendation }.distinct(),
                snippets = list.map { it.contextSnippet to it.matchedText }.distinctBy { it.first }
            )
        }.sortedBy { it.severity.ordinal }
    }

    private fun isFalsePositiveNegation(
        rule: RiskRule,
        text: String,
        start: Int,
        end: Int
    ): Boolean {
        if (rule.severity == Severity.GREEN) return false
        if (rule.ruleId in NEVER_SUPPRESS_IDS) return false

        val catName = rule.category.displayName
        val matchedLower = text.substring(start, end).lowercase()

        if (catName == "Arbitrary Account Termination") {
            val sentence = sentenceWindow(text, start, end)
            if (USER_RIGHT_RX.containsMatchIn(sentence)) return true
        }

        if (catName in NEGATION_SENSITIVE) {
            if (CONTRAST_IN_MATCH_RX.containsMatchIn(matchedLower)) return false
            val prefix = sentencePrefix(text, start).takeLast(65)
            val lastNeg = NEGATION_PREFIX_RX.findAll(prefix).lastOrNull()
            if (lastNeg != null) {
                val afterNeg = prefix.substring(lastNeg.range.last + 1)
                if (!CONTRAST_RX.containsMatchIn(afterNeg)) return true
            }
            if (matchedLower.startsWith("not ") || matchedLower.startsWith("never ")) return true
        }
        return false
    }

    private fun sentencePrefix(text: String, start: Int): String {
        val windowStart = (start - 140).coerceAtLeast(0)
        val raw = text.substring(windowStart, start)
        val boundary = listOf(". ", "! ", "? ", "; ").maxOfOrNull { raw.lastIndexOf(it) } ?: -1
        return if (boundary != -1) raw.substring(boundary + 2) else raw
    }

    private fun sentenceWindow(text: String, start: Int, end: Int): String {
        val wStart = (start - 140).coerceAtLeast(0)
        val wEnd = (end + 140).coerceAtMost(text.length)
        var left = text.substring(wStart, start)
        var right = text.substring(end, wEnd)
        val lb = listOf(". ", "! ", "? ").maxOfOrNull { left.lastIndexOf(it) } ?: -1
        if (lb != -1) left = left.substring(lb + 2)
        val rb = listOf(". ", "! ", "? ").map { right.indexOf(it) }.filter { it >= 0 }.minOrNull()
        if (rb != null) right = right.substring(0, rb)
        return (left + text.substring(start, end) + right).trim()
    }

    private fun extractContext(text: String, start: Int, end: Int): String {
        var ctxStart = (start - CONTEXT_WINDOW).coerceAtLeast(0)
        var ctxEnd = (end + CONTEXT_WINDOW).coerceAtMost(text.length)
        if (ctxStart > 0) {
            val sp = text.indexOf(' ', ctxStart)
            if (sp in 1 until start) ctxStart = sp + 1
        }
        if (ctxEnd < text.length) {
            val sp = text.lastIndexOf(' ', ctxEnd)
            if (sp > end) ctxEnd = sp
        }
        var snippet = text.substring(ctxStart, ctxEnd).trim()
        if (ctxStart > 0) snippet = "...$snippet"
        if (ctxEnd < text.length) snippet = "$snippet..."
        return snippet
    }

    private fun calculateScore(matches: List<RiskMatch>, profile: ContextProfile): Int {
        val categoryWeights = mutableMapOf<String, Int>()
        for (m in matches) {
            val current = categoryWeights[m.category] ?: 0
            val w = when (m.severity) {
                Severity.RED -> 20 + if (m.category in profile.elevatedCategories) profile.elevatedBonus else 0
                Severity.YELLOW -> 10
                Severity.GREEN -> 2
            }
            categoryWeights[m.category] = maxOf(current, w)
        }
        return categoryWeights.values.sum().coerceAtMost(100)
    }

    private fun generateRuleSummary(
        matches: List<RiskMatch>,
        score: Int,
        level: RiskLevel,
        profile: ContextProfile,
        skippedNegations: Int
    ): String {
        val redCats = matches.filter { it.severity == Severity.RED }.map { it.category }.distinct().sorted()
        val yelCats = matches.filter { it.severity == Severity.YELLOW }.map { it.category }.distinct().sorted()
        val parts = mutableListOf("Context: ${profile.displayName}. Risk Score: $score/100 (${level.label.uppercase()}).")
        if (redCats.isEmpty() && yelCats.isEmpty()) {
            parts.add("No major red flags detected in the scanned policy.")
        } else {
            parts.add("Flagged issues across ${redCats.size + yelCats.size} risk area(s).")
        }
        if (redCats.isNotEmpty()) parts.add("Critical concerns: ${redCats.joinToString(", ")}.")
        if (skippedNegations > 0) {
            parts.add("Filtered $skippedNegations protective/negated clause(s) to reduce false positives.")
        }
        if (redCats.size >= 3) {
            parts.add("Multiple critical red flags detected — exercise extreme caution before agreeing.")
        } else if (redCats.isNotEmpty()) {
            parts.add("Review the red-flagged clauses before agreeing.")
        }
        return parts.joinToString(" ")
    }
}
