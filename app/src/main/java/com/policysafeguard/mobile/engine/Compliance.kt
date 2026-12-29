package com.policysafeguard.mobile.engine

import com.policysafeguard.mobile.model.ComplianceCheck

private data class ComplianceRule(
    val checkId: String,
    val title: String,
    val regulation: String,
    val pattern: Regex,
    val description: String
)

private fun crx(pattern: String): Regex =
    Regex(pattern, setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

object Compliance {
    private val RULES = listOf(
        ComplianceRule(
            "NO_SELL", "No Data Selling Pledge", "CCPA / DPDPA",
            crx("""(?:do\s+not|never|will\s+not)\s+(?:sell|rent|trade)\s+(?:your\s+)?(?:personal\s+)?(?:data|information)"""),
            "Explicitly commits not to sell, rent, or trade your personal data."
        ),
        ComplianceRule(
            "DELETION_RIGHT", "Data Deletion / Erasure Right", "GDPR / DPDPA",
            crx("""(?:request|permanent|right\s+to)\s+.{0,35}?(?:delet\w*|eras\w*|remov\w*).{0,35}?(?:account|personal\s+data|data|records)"""),
            "Explains how you can delete your account or request permanent erasure."
        ),
        ComplianceRule(
            "ENCRYPTION", "Encryption Safeguards", "GDPR / ISO 27001",
            crx("""(?:encrypt\w*|tls\s*1\.[23]|ssl|aes-?256|in\s+transit\s+and\s+at\s+rest)"""),
            "States that data is protected with industry-standard encryption."
        ),
        ComplianceRule(
            "DPO_CONTACT", "Privacy / DPO Contact", "GDPR / DPDPA",
            crx("""(?:data\s+protection\s+officer|grievance\s+officer|\bdpo\b|privacy@|dpo@|legal@)"""),
            "Provides a dedicated contact for privacy inquiries or grievances."
        ),
        ComplianceRule(
            "ADVANCE_NOTICE", "Advance Notice for Policy Changes", "Best Practice",
            crx("""(?:at\s+least\s+\d+\s+days?|advance\s+notice|prior\s+notice|notify\s+you\s+(?:before|prior))\s+.{0,40}?(?:chang\w*|updat\w*|effect|material)"""),
            "Commits to notifying you before material policy changes take effect."
        ),
        ComplianceRule(
            "CHILDREN_SAFEGUARD", "Children's Privacy Safeguard", "COPPA / DPDPA",
            crx("""(?:do\s+not|does\s+not|never)\s+(?:knowingly\s+)?(?:collect|gather)\s+.{0,30}?(?:child|minor|under\s+(?:13|16|18))"""),
            "Confirms safeguards against collecting data from minors."
        ),
        ComplianceRule(
            "OPT_OUT", "Cookie / Marketing Opt-Out", "GDPR / CCPA",
            crx("""(?:opt[\s-]?out|disable\s+cookies|unsubscribe|withdraw\s+(?:your\s+)?consent)"""),
            "Gives users control to opt out of cookies, tracking, or marketing."
        ),
        ComplianceRule(
            "REGULATION_REF", "Regulatory Framework Mentioned", "GDPR / CCPA / DPDPA",
            crx("""\b(?:gdpr|ccpa|cpra|dpdp[a]?|coppa|hipaa|digital\s+personal\s+data\s+protection)\b"""),
            "References recognized data protection legislation."
        )
    )

    fun runChecks(text: String): List<ComplianceCheck> = RULES.map { rule ->
        val match = rule.pattern.find(text)
        ComplianceCheck(
            checkId = rule.checkId,
            title = rule.title,
            regulation = rule.regulation,
            present = match != null,
            description = rule.description,
            evidence = match?.value?.trim()?.take(160) ?: ""
        )
    }
}
