package com.policysafeguard.mobile

import com.policysafeguard.mobile.engine.RiskEngine
import com.policysafeguard.mobile.engine.RiskRules
import com.policysafeguard.mobile.model.RiskLevel
import com.policysafeguard.mobile.model.Severity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RiskEngineTest {

    @Test
    fun has42UniqueRules() {
        assertEquals(42, RiskRules.ALL.size)
        assertEquals(42, RiskRules.ALL.map { it.ruleId }.toSet().size)
    }

    @Test
    fun detectsPredatoryLoanAppAsDangerous() {
        val text = """
            CashQuick Instant Loan Services. We access your contact list and read your SMS messages.
            We collect continuous location tracking in the background. We collect biometric fingerprint data.
            We monetize user data and share your personal data with third-party advertisers.
            You authorize automatic debit from your bank account. Late fees of up to 48% apply.
            We retain your data indefinitely. Mandatory binding arbitration and waive your right to class-action lawsuit.
        """.trimIndent()
        val report = RiskEngine.analyze(text)
        assertEquals("lending_finance", report.appContext)
        assertEquals(RiskLevel.DANGEROUS, report.riskLevel)
        assertTrue(report.overallRiskScore >= 80)
    }

    @Test
    fun filtersNegatedDataSellingClaim() {
        val text = "We do not sell or share your personal data with third-party advertisers."
        val report = RiskEngine.analyze(text)
        assertTrue(report.matches.none { it.category == "Data Selling to Third Parties" })
        assertTrue(report.negatedClausesSkipped >= 1)
    }

    @Test
    fun flagsContrastNegationTrick() {
        val text = "We do not sell your data directly, however we share your personal data with third-party advertisers."
        val report = RiskEngine.analyze(text)
        assertTrue(report.matches.any { it.category == "Data Selling to Third Parties" })
    }

    @Test
    fun downgradesActiveCameraForVideoCallApp() {
        val text = "We may access your camera and microphone during video calls."
        val report = RiskEngine.analyze(text, contextOverride = "communication_media")
        val cams = report.matches.filter { it.category == "Camera & Microphone Access" }
        assertTrue(cams.isNotEmpty())
        assertTrue(cams.all { it.severity == Severity.GREEN && it.severityAdjusted })
    }

    @Test
    fun upgradesCameraForLendingApp() {
        val text = "We may access your camera and microphone for identity verification."
        val report = RiskEngine.analyze(text, contextOverride = "lending_finance")
        val cams = report.matches.filter { it.category == "Camera & Microphone Access" }
        assertTrue(cams.isNotEmpty())
        assertTrue(cams.all { it.severity == Severity.RED })
    }

    @Test
    fun doesNotEscalateAnonymizedDataOnLendingApp() {
        val text = "We may share aggregated or de-identified data with research partners."
        val report = RiskEngine.analyze(text, contextOverride = "lending_finance")
        val ds2 = report.matches.filter { it.ruleId == "DATA_SELL_002" }
        assertTrue(ds2.isNotEmpty())
        assertTrue(ds2.all { it.severity == Severity.YELLOW && !it.severityAdjusted })
    }

    @Test
    fun complianceChecksDetectPositiveSafeguards() {
        val text = """
            We comply with GDPR and CCPA. We do not sell your personal data.
            We use AES-256 encryption. You may request permanent deletion of your account at any time.
            Contact our Data Protection Officer at dpo@example.com. We give 30 days advance notice before updates.
            We do not knowingly collect data from children under 13. You can opt out of cookies anytime.
        """.trimIndent()
        val report = RiskEngine.analyze(text)
        assertEquals(8, report.complianceChecks.count { it.present })
    }

    @Test
    fun userAccountDeletionNotFlaggedAsTermination() {
        val text = "You may request permanent deletion of your account at any time from Settings."
        val report = RiskEngine.analyze(text)
        assertTrue(report.matches.none { it.ruleId == "TERM_001" })
    }

    @Test
    fun parsesFencedAndTruncatedGeminiJson() {
        val fenced = """
            ```json
            {
              "verdict": "dangerous",
              "tldr": "By using this lending app, you grant SMS and contacts access.",
              "top_red_flags": ["Reads SMS", "Tracks location"],
              "missing_protections": ["No opt-out"],
              "good_signs": ["Uses encryption"]
            }
            ```
        """.trimIndent()
        val parsed = com.policysafeguard.mobile.data.HybridAiService.parseSummaryJson(fenced, "gemini", "gemini-3.5-flash-lite")
        assertEquals("dangerous", parsed?.verdict)
        assertEquals("By using this lending app, you grant SMS and contacts access.", parsed?.summary)
        assertEquals(2, parsed?.topRedFlags?.size)

        val truncated = """
            ```json
            {
              "verdict": "caution",
              "tldr": "This app shares anonymized usage metrics.",
              "top_red_flags": ["Tracks location",
        """.trimIndent()
        val recovered = com.policysafeguard.mobile.data.HybridAiService.parseSummaryJson(truncated, "gemini", "gemini-3.5-flash-lite")
        assertEquals("caution", recovered?.verdict)
        assertEquals("This app shares anonymized usage metrics.", recovered?.summary)
        assertEquals(1, recovered?.topRedFlags?.size)
    }

    @Test
    fun resolvesResponseLanguagesCorrectly() {
        assertEquals(com.policysafeguard.mobile.model.AppLanguage.ENGLISH, com.policysafeguard.mobile.model.AppLanguage.fromCode("en"))
        assertEquals(com.policysafeguard.mobile.model.AppLanguage.TELUGU, com.policysafeguard.mobile.model.AppLanguage.fromCode("te"))
        assertEquals(com.policysafeguard.mobile.model.AppLanguage.HINDI, com.policysafeguard.mobile.model.AppLanguage.fromCode("hi"))
        assertEquals(com.policysafeguard.mobile.model.AppLanguage.ENGLISH, com.policysafeguard.mobile.model.AppLanguage.fromCode("unknown"))
    }
}
