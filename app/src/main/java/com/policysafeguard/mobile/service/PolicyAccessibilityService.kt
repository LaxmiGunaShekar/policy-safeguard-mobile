package com.policysafeguard.mobile.service

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent
import android.view.accessibility.AccessibilityNodeInfo
import com.policysafeguard.mobile.MainActivity
import com.policysafeguard.mobile.PolicySafeguardApp

/**
 * Monitors active screen text across Android apps & browsers.
 * When a Privacy Policy or Terms of Service screen is detected, displays the
 * floating Policy Safeguard pill so the user can scan with one tap.
 */
class PolicyAccessibilityService : AccessibilityService() {

    private var overlay: FloatingPillOverlay? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastExtractedText: String = ""
    private var lastSourcePackage: String = ""
    private var dismissedForPackage: String = ""
    private var lastCheckTime = 0L

    private val policySignalRegex = Regex(
        """\b(?:privacy\s+policy|terms\s+of\s+(?:service|use)|terms\s+and\s+conditions|data\s+retention|third[\s-]?party|personal\s+(?:data|information)|we\s+(?:collect|share|sell))\b""",
        RegexOption.IGNORE_CASE
    )

    override fun onServiceConnected() {
        super.onServiceConnected()
        overlay = FloatingPillOverlay(
            context = this,
            onScanClick = { launchAnalyzerWithCapturedText() },
            onDismissClick = { dismissedForPackage = lastSourcePackage }
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val now = System.currentTimeMillis()
        if (now - lastCheckTime < 750L) return
        lastCheckTime = now

        val pkg = event.packageName?.toString().orEmpty()
        if (pkg.isEmpty() || pkg == packageName || pkg.contains("systemui") || pkg.contains("launcher")) {
            return
        }

        val settings = (application as? PolicySafeguardApp)?.store?.loadSettings() ?: return
        if (!settings.autoDetectEnabled || !settings.floatingPillEnabled) {
            mainHandler.post { overlay?.hide() }
            return
        }

        if (pkg != lastSourcePackage) {
            dismissedForPackage = ""
        }

        val root = rootInActiveWindow ?: return
        val sb = StringBuilder()
        collectText(root, sb, 0)
        val screenText = sb.toString().trim()

        val signalHits = policySignalRegex.findAll(screenText).take(3).count()
        val wordCount = screenText.split(Regex("""\s+""")).count { it.isNotBlank() }

        if (signalHits >= 2 && wordCount >= 35) {
            lastExtractedText = screenText.take(45_000)
            lastSourcePackage = pkg
            if (dismissedForPackage != pkg) {
                mainHandler.post { overlay?.show("Analyze Policy") }
            }
        } else if (pkg == lastSourcePackage && signalHits == 0 && wordCount > 15) {
            mainHandler.post { overlay?.hide() }
        }
    }

    private fun collectText(node: AccessibilityNodeInfo?, sb: StringBuilder, depth: Int) {
        if (node == null || depth > 22 || sb.length > 48_000) return
        val txt = node.text?.toString()?.trim()
        if (!txt.isNullOrEmpty() && txt.length >= 2) {
            sb.append(txt).append(' ')
        } else {
            val desc = node.contentDescription?.toString()?.trim()
            if (!desc.isNullOrEmpty() && desc.length >= 8) {
                sb.append(desc).append(' ')
            }
        }
        val count = node.childCount
        for (i in 0 until count) {
            collectText(node.getChild(i), sb, depth + 1)
        }
    }

    private fun launchAnalyzerWithCapturedText() {
        val captured = lastExtractedText.ifBlank {
            val sb = StringBuilder()
            collectText(rootInActiveWindow, sb, 0)
            sb.toString().trim()
        }
        if (captured.isBlank()) return

        mainHandler.post { overlay?.hide() }
        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(lastSourcePackage, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(lastSourcePackage.substringAfterLast('.').replaceFirstChar { it.uppercase() })

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_CAPTURED_TEXT, captured)
            putExtra(MainActivity.EXTRA_SOURCE_LABEL, "$appLabel (On-Screen)")
        }
        startActivity(intent)
    }

    override fun onInterrupt() {
        mainHandler.post { overlay?.hide() }
    }

    override fun onDestroy() {
        mainHandler.post { overlay?.hide() }
        super.onDestroy()
    }
}
