package com.policysafeguard.mobile.engine

import com.policysafeguard.mobile.model.Severity

data class ContextProfile(
    val key: String,
    val displayName: String,
    val description: String,
    val keywords: List<String>,
    val urlHints: List<String>,
    val expectedCategories: Set<String> = emptySet(),
    val elevatedCategories: Set<String> = emptySet(),
    val elevatedBonus: Int = 0
)

object ContextProfiler {
    val PROFILES: Map<String, ContextProfile> = linkedMapOf(
        "lending_finance" to ContextProfile(
            key = "lending_finance",
            displayName = "Lending & Finance",
            description = "Loan, credit, banking, wallet, or payment services.",
            keywords = listOf(
                "loan", "lending", "credit scor", "disbursement", "repayment",
                "interest rate", "apr", "borrow", "debt collection", "overdue",
                "bank account", "emi", "underwrit", "nbfc", "kyc", "mortgage"
            ),
            urlHints = listOf("loan", "credit", "lend", "cash", "pay", "bank", "fin", "wallet", "borrow"),
            elevatedCategories = setOf(
                "Contact List Access",
                "Location Tracking",
                "Camera & Microphone Access",
                "Auto-Debit & Financial Penalties",
                "Biometric Data Collection",
                "Data Selling to Third Parties"
            ),
            elevatedBonus = 5
        ),
        "communication_media" to ContextProfile(
            key = "communication_media",
            displayName = "Video, Voice & Media",
            description = "Video calling, conferencing, streaming, camera, or messaging apps.",
            keywords = listOf(
                "video call", "video conferenc", "voice call", "livestream",
                "meeting", "webinar", "screen shar", "podcast", "photo edit",
                "camera app", "voice memo", "audio recording app"
            ),
            urlHints = listOf("meet", "zoom", "video", "call", "chat", "stream", "camera", "voice"),
            expectedCategories = setOf("Camera & Microphone Access"),
            elevatedCategories = setOf(
                "Contact List Access",
                "Data Selling to Third Parties",
                "Biometric Data Collection"
            ),
            elevatedBonus = 4
        ),
        "navigation_maps" to ContextProfile(
            key = "navigation_maps",
            displayName = "Maps, Travel & Delivery",
            description = "Navigation, ride-hailing, travel booking, or delivery services.",
            keywords = listOf(
                "navigation", "turn-by-turn", "ride-hail", "rideshare", "driver",
                "delivery", "pickup", "drop-off", "route optimization", "maps",
                "fleet", "courier", "gps navigation"
            ),
            urlHints = listOf("map", "uber", "lyft", "ride", "nav", "travel", "delivery", "trip"),
            expectedCategories = setOf("Location Tracking"),
            elevatedCategories = setOf(
                "Contact List Access",
                "Camera & Microphone Access",
                "Biometric Data Collection"
            ),
            elevatedBonus = 4
        ),
        "health_fitness" to ContextProfile(
            key = "health_fitness",
            displayName = "Health & Wellness",
            description = "Medical, telehealth, fitness, or mental health services.",
            keywords = listOf(
                "health", "medical", "patient", "hipaa", "telehealth", "diagnosis",
                "prescription", "symptom", "fitness", "workout", "biometric",
                "heart rate", "mental health", "clinic", "hospital"
            ),
            urlHints = listOf("health", "med", "fit", "care", "clinic", "wellness", "pharma"),
            elevatedCategories = setOf(
                "Data Selling to Third Parties",
                "Cross-Device Tracking",
                "Location Tracking",
                "Indefinite Data Retention",
                "Biometric Data Collection"
            ),
            elevatedBonus = 6
        ),
        "ecommerce" to ContextProfile(
            key = "ecommerce",
            displayName = "E-Commerce & Retail",
            description = "Online shopping, marketplace, or subscription store.",
            keywords = listOf(
                "checkout", "shipping address", "order fulfillment", "shopping cart",
                "merchant", "refund policy", "marketplace", "purchase", "seller",
                "retail", "return policy", "ecommerce", "e-commerce"
            ),
            urlHints = listOf("shop", "store", "cart", "buy", "market", "mall", "retail", "amazon"),
            elevatedCategories = setOf(
                "Contact List Access",
                "Camera & Microphone Access",
                "Biometric Data Collection"
            ),
            elevatedBonus = 5
        ),
        "social_media" to ContextProfile(
            key = "social_media",
            displayName = "Social Media & Community",
            description = "Social networking, forums, creator, or content-sharing platforms.",
            keywords = listOf(
                "social network", "news feed", "followers", "user-generated content",
                "direct message", "public profile", "community guidelines",
                "posting content", "livestream", "hashtags"
            ),
            urlHints = listOf("social", "feed", "community", "forum", "reddit", "insta", "tiktok"),
            expectedCategories = setOf("Camera & Microphone Access"),
            elevatedCategories = setOf(
                "Data Selling to Third Parties",
                "Cross-Device Tracking",
                "Biometric Data Collection",
                "Children's Data Collection"
            ),
            elevatedBonus = 5
        ),
        "productivity_saas" to ContextProfile(
            key = "productivity_saas",
            displayName = "Productivity & SaaS",
            description = "Task management, docs, developer tools, cloud storage, or B2B software.",
            keywords = listOf(
                "productivity", "task management", "workspace", "team collaboration",
                "saas", "project management", "cloud software", "api key",
                "enterprise", "workflow", "notes", "documents", "spreadsheet"
            ),
            urlHints = listOf("docs", "cloud", "work", "notion", "slack", "github", "saas"),
            elevatedCategories = setOf(
                "Contact List Access",
                "Location Tracking",
                "Biometric Data Collection",
                "Data Selling to Third Parties"
            ),
            elevatedBonus = 5
        ),
        "general" to ContextProfile(
            key = "general",
            displayName = "General Web / App",
            description = "Standard consumer website or utility application.",
            keywords = emptyList(),
            urlHints = emptyList()
        )
    )

    private val NON_ESCALATING_RULE_IDS = setOf(
        "DATA_SELL_002", // Anonymized / aggregated data sharing
        "DATA_SELL_006", // Legal / government disclosure
        "WAIVER_003",    // Standard liability cap
        "CHILD_002"      // Positive COPPA safeguard
    )

    private val SEVERE_QUALIFIERS = listOf(
        "background", "continuous", "persistent", "without", "always-on", "secretly"
    )

    fun allOptions(): List<ContextProfile> = PROFILES.values.toList()

    fun detectContext(text: String, url: String? = null, overrideKey: String? = null): ContextProfile {
        if (!overrideKey.isNullOrBlank()) {
            PROFILES[overrideKey]?.let { return it }
        }
        val urlLower = (url ?: "").lowercase()
        val textSample = text.take(12_000).lowercase()

        var bestKey = "general"
        var bestScore = 0

        for ((key, profile) in PROFILES) {
            if (key == "general") continue
            var score = 0
            for (hint in profile.urlHints) {
                if (Regex("""(?:^|[^a-z0-9])${Regex.escape(hint)}""").containsMatchIn(urlLower)) {
                    score += 4
                }
            }
            for (kw in profile.keywords) {
                val hits = Regex(Regex.escape(kw)).findAll(textSample).count()
                if (hits > 0) score += minOf(hits, 3) * 2
            }
            if (score > bestScore) {
                bestScore = score
                bestKey = key
            }
        }
        return if (bestScore < 4) PROFILES.getValue("general") else PROFILES.getValue(bestKey)
    }

    data class Adjustment(val severity: Severity, val note: String, val adjusted: Boolean)

    fun evaluateClauseContext(
        category: String,
        baseSeverity: Severity,
        matchedText: String,
        profile: ContextProfile,
        ruleId: String
    ): Adjustment {
        if (ruleId in NON_ESCALATING_RULE_IDS) {
            return Adjustment(baseSeverity, "", false)
        }
        val matchedLower = matchedText.lowercase()
        val severeQualifier = SEVERE_QUALIFIERS.any { it in matchedLower }

        if (category in profile.expectedCategories && !severeQualifier) {
            if (baseSeverity == Severity.YELLOW) {
                return Adjustment(
                    Severity.GREEN,
                    "Proportionate for ${profile.displayName} apps when used actively.",
                    true
                )
            }
            if (baseSeverity == Severity.RED) {
                return Adjustment(
                    Severity.YELLOW,
                    "Core permission for ${profile.displayName}, though verify scope & opt-outs.",
                    true
                )
            }
        }

        if (category in profile.elevatedCategories) {
            if (baseSeverity == Severity.YELLOW) {
                return Adjustment(
                    Severity.RED,
                    "Disproportionate risk for a ${profile.displayName} service.",
                    true
                )
            }
            if (baseSeverity == Severity.RED) {
                return Adjustment(
                    Severity.RED,
                    "High-severity red flag for ${profile.displayName} services.",
                    false
                )
            }
        }
        return Adjustment(baseSeverity, "", false)
    }
}
