package com.policysafeguard.mobile.engine

import com.policysafeguard.mobile.model.Severity

data class RiskRule(
    val ruleId: String,
    val category: RiskCategory,
    val severity: Severity,
    val pattern: Regex,
    val description: String,
    val recommendation: String
)

private fun rx(pattern: String): Regex =
    Regex(pattern, setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))

object RiskRules {
    val ALL: List<RiskRule> = listOf(
        // ── DATA SELLING ──
        RiskRule(
            "DATA_SELL_001", RiskCategory.DATA_SELLING, Severity.RED,
            rx("""(?:share|sell|disclose|transfer|provide)\s.{0,60}?(?:personal|user)\s.{0,30}?(?:data|information)\s.{0,40}?(?:third.part|advertis|market|partner|vendor|broker)"""),
            "Your personal data may be sold or shared with third-party advertisers or data brokers.",
            "Avoid this app or opt out of data sharing if possible."
        ),
        RiskRule(
            "DATA_SELL_002", RiskCategory.DATA_SELLING, Severity.YELLOW,
            rx("""(?:share|provide)\s.{0,40}?(?:aggregated|anonymized|de.identified)\s.{0,30}?(?:data|information)"""),
            "Anonymized or aggregated data may be shared with third parties.",
            "Lower risk, but check if anonymization is truly irreversible."
        ),
        RiskRule(
            "DATA_SELL_003", RiskCategory.DATA_SELLING, Severity.RED,
            rx("""(?:monetiz|commercializ)\w*\s.{0,40}?(?:user|personal|your)\s.{0,20}?(?:data|information)"""),
            "The company may monetize or commercialize your personal data.",
            "This is a major red flag. Avoid providing sensitive data."
        ),
        RiskRule(
            "DATA_SELL_004", RiskCategory.DATA_SELLING, Severity.YELLOW,
            rx("""(?:personal\s+data|user\s+data|your\s+information).{0,35}?(?:may|will|could)\s.{0,15}?(?:be\s)?(?:shared|disclosed|transferred)\s.{0,25}?(?:with|to)\s.{0,25}?(?:third|partner|affiliate|advertis|vendor|marketing)"""),
            "Your data may be shared or disclosed to external parties.",
            "Review who the data is shared with and for what purpose."
        ),
        RiskRule(
            "DATA_SELL_005", RiskCategory.DATA_SELLING, Severity.RED,
            rx("""(?:without|no)\s.{0,20}?(?:explicit|prior)?\s?(?:consent|permission|authorization).{0,40}?(?:share|sell|transfer|disclose)\s.{0,30}?(?:data|information)"""),
            "Your data may be shared without your explicit consent.",
            "Look for opt-in consent mechanisms before sharing any data."
        ),
        RiskRule(
            "DATA_SELL_006", RiskCategory.DATA_SELLING, Severity.YELLOW,
            rx("""(?:share|provide|disclose)\s.{0,40}?(?:data|information)\s.{0,30}?(?:government|law\s?enforcement|authorit|regulator|court\s?order)"""),
            "Your data may be shared with government or law enforcement.",
            "Standard for legal compliance, but verify scope of disclosure."
        ),

        // ── CONTACT ACCESS ──
        RiskRule(
            "CONTACT_001", RiskCategory.CONTACT_ACCESS, Severity.RED,
            rx("""(?:access|read|collect|upload|sync)\s.{0,30}?(?:contact\s?list|phone\s?book|address\s?book)"""),
            "This app may access and upload your phone contacts.",
            "Deny contact permissions. This is a common predatory loan app tactic."
        ),
        RiskRule(
            "CONTACT_002", RiskCategory.CONTACT_ACCESS, Severity.RED,
            rx("""(?:access|read|collect|monitor)\s.{0,30}?(?:call\s?log|sms|text\s?message|message\s?histor)"""),
            "This app may read your call logs or SMS messages.",
            "Major privacy violation. Do not grant SMS/call log permissions."
        ),
        RiskRule(
            "CONTACT_003", RiskCategory.CONTACT_ACCESS, Severity.RED,
            rx("""(?:contact|notify|inform|reach\s?out\s?to)\s.{0,40}?(?:your\s)?(?:contacts|references|friends|family|employer)"""),
            "The app may contact your friends, family, or employer (common in predatory loans).",
            "Extreme red flag — typical of predatory loan harassment tactics."
        ),
        RiskRule(
            "CONTACT_004", RiskCategory.CONTACT_ACCESS, Severity.RED,
            rx("""(?:access|read|scan|collect)\s.{0,30}?(?:storage|gallery|photo|file|media)\s.{0,20}?(?:on\s?your|device|phone)"""),
            "The app may access your device storage, photos, or files.",
            "Only grant storage access if the app genuinely needs it."
        ),

        // ── FINANCIAL / AUTO-DEBIT ──
        RiskRule(
            "FIN_001", RiskCategory.FINANCIAL_AUTO_DEBIT, Severity.RED,
            rx("""(?:auto|automatic)\s?.{0,10}?(?:debit|charge|deduct|withdraw|payment)"""),
            "Automatic debits or charges may be applied to your account.",
            "Ensure you understand the payment schedule and can cancel."
        ),
        RiskRule(
            "FIN_002", RiskCategory.FINANCIAL_AUTO_DEBIT, Severity.RED,
            rx("""(?:hidden|additional|processing|convenience|service)\s.{0,20}?(?:fee|charge|cost|surcharge)"""),
            "Hidden or additional fees may apply.",
            "Check the full fee schedule before agreeing."
        ),
        RiskRule(
            "FIN_003", RiskCategory.FINANCIAL_AUTO_DEBIT, Severity.RED,
            rx("""(?:penalt\w*\s?(?:fee|charge|interest)|late\s?fee|overdue\s?charge|default\s?charge|interest\s?rate\s?(?:of|up\s?to)\s?(?:[3-9]\d|\d{3})\s?%)"""),
            "Penalty fees or excessive interest rates (30%+) may be imposed.",
            "Read penalty clauses carefully. Interest rates above 36% APR are predatory."
        ),
        RiskRule(
            "FIN_004", RiskCategory.FINANCIAL_AUTO_DEBIT, Severity.YELLOW,
            rx("""(?:recurring|subscription|auto.?renew)\s.{0,30}?(?:payment|billing|charge)"""),
            "Recurring or auto-renewing payments may be set up.",
            "Confirm cancellation process before subscribing."
        ),
        RiskRule(
            "FIN_005", RiskCategory.FINANCIAL_AUTO_DEBIT, Severity.RED,
            rx("""(?:interest\s?rate|apr|annual\s?percentage)\s.{0,20}?(?:exceed|above|over|up\s?to)\s.{0,10}?\d{2,3}\s?%"""),
            "Interest rates may exceed standard limits (potentially predatory lending).",
            "Compare rates with regulated lenders. Rates above 36% APR are predatory."
        ),

        // ── LOCATION TRACKING ──
        RiskRule(
            "LOC_001", RiskCategory.LOCATION_TRACKING, Severity.YELLOW,
            rx("""(?:collect|gather|access|use|obtain)\s.{0,30}?(?:location|gps|geo.?location|geo.?spatial)\s.{0,20}?(?:data|information)"""),
            "Your location data may be collected.",
            "Grant location access only while using the app."
        ),
        RiskRule(
            "LOC_002", RiskCategory.LOCATION_TRACKING, Severity.RED,
            rx("""(?:continuous|background|persistent|real.?time|always.?on)\s.{0,20}?(?:location|gps|tracking)"""),
            "Continuous background location tracking is active.",
            "This is excessive. Deny background location permission."
        ),
        RiskRule(
            "LOC_003", RiskCategory.LOCATION_TRACKING, Severity.RED,
            rx("""(?:track|monitor)\s.{0,30}?(?:movement|whereabouts|physical\s?location|place)"""),
            "Your physical movements or whereabouts may be monitored.",
            "Only allow location access for apps that genuinely need it."
        ),
        RiskRule(
            "LOC_004", RiskCategory.LOCATION_TRACKING, Severity.RED,
            rx("""(?:install|app)\s.{0,30}?(?:track|monitor|record)\s.{0,20}?(?:location|position|gps).{0,30}?(?:even\s?(?:when|if|after)|without)"""),
            "The app may track your location even when not in use.",
            "Revoke location permissions in your phone settings."
        ),

        // ── CAMERA & MICROPHONE ──
        RiskRule(
            "CAM_001", RiskCategory.CAMERA_MIC_ACCESS, Severity.YELLOW,
            rx("""(?:access|use|activate)\s.{0,20}?(?:camera|photo\s?library|video\s?record)"""),
            "The app may access your camera or photo library.",
            "Only grant camera access if the app's core function requires it."
        ),
        RiskRule(
            "CAM_002", RiskCategory.CAMERA_MIC_ACCESS, Severity.RED,
            rx("""(?:access|use|activate|record)\s.{0,20}?(?:microphone|audio|voice)\s.{0,30}?(?:background|without|any\s?time|continuously)"""),
            "The app may record audio in the background without your knowledge.",
            "Major privacy risk. Deny microphone access."
        ),
        RiskRule(
            "CAM_003", RiskCategory.CAMERA_MIC_ACCESS, Severity.YELLOW,
            rx("""(?:access|use|activate|record)\s.{0,20}?(?:microphone|audio|voice)"""),
            "The app may access your microphone.",
            "Grant microphone access only when necessary."
        ),
        RiskRule(
            "CAM_004", RiskCategory.CAMERA_MIC_ACCESS, Severity.RED,
            rx("""(?:screen\s?record|screen\s?capture|screenshot|record\s?your\s?screen)"""),
            "The app may record or capture your screen.",
            "Screen recording can expose sensitive info. Deny unless essential."
        ),

        // ── DATA RETENTION ──
        RiskRule(
            "RETAIN_001", RiskCategory.DATA_RETENTION, Severity.RED,
            rx("""(?:retain|store|keep)\s.{0,40}?(?:data|information)\s.{0,30}?(?:indefinite|perpetual|forever|permanent|unlimited\s?(?:time|period))"""),
            "Your data may be stored indefinitely.",
            "Look for data deletion or account termination options."
        ),
        RiskRule(
            "RETAIN_002", RiskCategory.DATA_RETENTION, Severity.YELLOW,
            rx("""(?:retain\w*|stor\w*|keep\w*).{0,40}?(?:data|information).{0,30}?(?:after|even\s?(?:if|after|when)).{0,30}?(?:delet|terminat|clos|deactivat)"""),
            "Your data may be retained even after you delete your account.",
            "Request explicit data deletion under GDPR/DPDPA rights."
        ),
        RiskRule(
            "RETAIN_003", RiskCategory.DATA_RETENTION, Severity.YELLOW,
            rx("""(?:no|cannot|unable\s?to|not\s?(?:able|possible))\s.{0,20}?(?:delet|remov|eras)\s.{0,20}?(?:data|information|account)"""),
            "There may be no option to delete your data or account.",
            "This may violate your right to erasure. Consider alternatives."
        ),

        // ── WAIVER OF RIGHTS ──
        RiskRule(
            "WAIVER_001", RiskCategory.WAIVER_OF_RIGHTS, Severity.RED,
            rx("""(?:waiv\w*|relinquish\w*|surrender\w*|give\s?up|forgo\w*).{0,30}?(?:right|claim|entitlement).{0,30}?(?:class.?action|lawsuit|legal\s?action|litigation)"""),
            "You may be waiving your right to file a lawsuit or class-action.",
            "This limits your legal recourse. Consult legal advice if concerned."
        ),
        RiskRule(
            "WAIVER_002", RiskCategory.WAIVER_OF_RIGHTS, Severity.RED,
            rx("""(?:binding|mandatory|compulsory|forced)\s.{0,15}?(?:arbitration)"""),
            "Disputes must be resolved through binding arbitration (no court).",
            "You lose your right to a jury trial. Understand the implications."
        ),
        RiskRule(
            "WAIVER_003", RiskCategory.WAIVER_OF_RIGHTS, Severity.YELLOW,
            rx("""(?:limit|cap|restrict|exclud)\s.{0,30}?(?:liability|damage|compensation|responsib)"""),
            "The company limits its liability for damages.",
            "Standard but worth noting — check the extent of limitation."
        ),

        // ── UNILATERAL CHANGES ──
        RiskRule(
            "CHANGE_001", RiskCategory.UNILATERAL_CHANGES, Severity.YELLOW,
            rx("""(?:modif\w*|chang\w*|updat\w*|revis\w*|amend\w*).{0,30}?(?:term|polic|agreement|condition).{0,30}?(?:at\s?any\s?time|without\s?(?:prior\s?)?notice|without\s?(?:your\s?)?consent|sole\s?discretion)"""),
            "Terms may be changed at any time without notifying you.",
            "Bookmark and periodically review the terms page."
        ),
        RiskRule(
            "CHANGE_002", RiskCategory.UNILATERAL_CHANGES, Severity.YELLOW,
            rx("""(?:continued|ongoing|further).{0,20}?(?:use|access|usage).{0,30}?(?:constitut\w*|signif\w*|indicat\w*|mean\w*|impl\w*).{0,20}?(?:accept|agree|consent)"""),
            "Continuing to use the service means you accept any changes automatically.",
            "Be aware that silence = consent for policy changes."
        ),

        // ── ACCOUNT TERMINATION ──
        RiskRule(
            "TERM_001", RiskCategory.ACCOUNT_TERMINATION, Severity.YELLOW,
            rx("""(?:we|company|platform|provider|service)\s.{0,30}?(?:terminat\w*|suspend\w*|deactivat\w*|ban\w*|clos\w*).{0,30}?(?:account|access|service).{0,40}?(?:at\s?any\s?time|without\s?(?:prior\s?)?(?:notice|reason|cause)|sole\s?discretion)"""),
            "Your account may be terminated without notice or reason.",
            "Export your data regularly in case of sudden termination."
        ),
        RiskRule(
            "TERM_002", RiskCategory.ACCOUNT_TERMINATION, Severity.RED,
            rx("""(?:terminat\w*|suspend\w*|cancel\w*).{0,30}?(?:account|service).{0,40}?(?:without|no).{0,15}?(?:refund|reimburs\w*|compensation)"""),
            "Account termination may occur without any refund.",
            "Be cautious about prepaying or long-term commitments."
        ),

        // ── CHILD DATA ──
        RiskRule(
            "CHILD_001", RiskCategory.CHILD_DATA, Severity.RED,
            rx("""(?<!not\s)(?<!knowingly\s)(?:collect\w*|gather\w*|process\w*).{0,40}?(?:data|information).{0,30}?(?:from|of).{0,20}?(?:child\w*|minor\w*|under\s?(?:13|16|18)|kid\w*|teen\w*)"""),
            "Data may be collected from children or minors.",
            "Verify COPPA/age-gate compliance. Report if targeting minors."
        ),
        RiskRule(
            "CHILD_002", RiskCategory.CHILD_DATA, Severity.GREEN,
            rx("""(?:do\s?not|does\s?not|never)\s.{0,20}?(?:knowingly)\s.{0,20}?(?:collect|gather)\s.{0,30}?(?:child|minor|under\s?(?:13|16|18))"""),
            "The service states it does not knowingly collect data from children.",
            "Good sign — standard COPPA compliance language."
        ),

        // ── BIOMETRIC DATA ──
        RiskRule(
            "BIO_001", RiskCategory.BIOMETRIC_DATA, Severity.RED,
            rx("""(?:collect|capture|store|process|scan)\s.{0,30}?(?:biometric|fingerprint|face\s?(?:scan|recogni|print|id)|iris|retina|voice\s?print|palm\s?print)"""),
            "Biometric data (fingerprints, face scans, etc.) may be collected.",
            "Biometric data is permanent — once leaked, it cannot be changed."
        ),
        RiskRule(
            "BIO_002", RiskCategory.BIOMETRIC_DATA, Severity.YELLOW,
            rx("""(?:facial|face)\s.{0,15}?(?:recogni|detect|analy)"""),
            "Facial recognition or analysis technology may be used.",
            "Understand how and where your facial data is processed."
        ),

        // ── CROSS-DEVICE TRACKING ──
        RiskRule(
            "CROSS_001", RiskCategory.CROSS_DEVICE_TRACKING, Severity.YELLOW,
            rx("""(?:track|monitor|follow|identif)\s.{0,30}?(?:across|between|multiple)\s.{0,20}?(?:device|platform|service|browser|app)"""),
            "You may be tracked across multiple devices or platforms.",
            "Use privacy-focused browsers and limit cross-app tracking."
        ),
        RiskRule(
            "CROSS_002", RiskCategory.CROSS_DEVICE_TRACKING, Severity.YELLOW,
            rx("""(?:device\s?fingerprint|browser\s?fingerprint|canvas\s?fingerprint|unique\s?(?:device\s?)?identifier)"""),
            "Device or browser fingerprinting may be used to identify you.",
            "Consider using fingerprint-resistant browser extensions."
        ),
        RiskRule(
            "CROSS_003", RiskCategory.CROSS_DEVICE_TRACKING, Severity.YELLOW,
            rx("""(?:advertising\s?id|ad\s?identifier|idfa|gaid|tracking\s?cookie|pixel\s?tag|web\s?beacon)"""),
            "Advertising identifiers or tracking technologies are used.",
            "Reset your advertising ID regularly and opt out where possible."
        ),
        RiskRule(
            "CROSS_004", RiskCategory.CROSS_DEVICE_TRACKING, Severity.YELLOW,
            rx("""(?:social\s?media|facebook|instagram|twitter|linkedin)\s.{0,30}?(?:profile|data|information|activity|interaction)"""),
            "Your social media activity or profile data may be collected.",
            "Review app connections in your social media privacy settings."
        ),
        RiskRule(
            "CROSS_005", RiskCategory.CROSS_DEVICE_TRACKING, Severity.YELLOW,
            rx("""(?:wi.?fi|bluetooth|nearby\s?device|beacon)\s.{0,30}?(?:scan|detect|track|monitor|collect)"""),
            "WiFi, Bluetooth, or nearby device scanning may be used for tracking.",
            "Disable WiFi/Bluetooth scanning in your phone's location settings."
        )
    )
}
