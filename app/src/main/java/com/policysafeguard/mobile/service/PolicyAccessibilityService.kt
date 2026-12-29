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
 * Filters browser chrome/navigation noise, captures the browser URL when
 * available (for desktop-parity Context Profiler detection), and shows the
 * floating Policy Safeguard pill when a policy screen is detected.
 */
class PolicyAccessibilityService : AccessibilityService() {

    private var overlay: FloatingPillOverlay? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastExtractedText: String = ""
    private var lastCapturedUrl: String = ""
    private var lastSourcePackage: String = ""
    private var dismissedForPackage: String = ""
    private var lastCheckTime = 0L

    private val policySignalRegex = Regex(
        """\b(?:privacy\s+policy|terms\s+of\s+(?:service|use)|terms\s+and\s+conditions|data\s+retention|third[\s-]?party|personal\s+(?:data|information)|we\s+(?:collect|share|sell))\b""",
        RegexOption.IGNORE_CASE
    )

    private val noiseLabels = setOf(
        "back", "home", "menu", "more options", "share", "close", "search",
        "navigate up", "new tab", "tabs", "refresh", "reload", "bookmarks",
        "downloads", "history", "settings", "accept all", "reject all",
        "search or type web address", "search or type url"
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
        val parts = mutableListOf<String>()
        var detectedUrl = ""
        val urlHolder = arrayOf("")
        collectText(root, parts, urlHolder, 0)
        detectedUrl = urlHolder[0]

        val screenText = parts.joinToString("\n").trim()
        val signalHits = policySignalRegex.findAll(screenText).take(3).count()
        val wordCount = screenText.split(Regex("""\s+""")).count { it.isNotBlank() }

        if (signalHits >= 2 && wordCount >= 35) {
            lastExtractedText = screenText.take(45_000)
            lastCapturedUrl = detectedUrl
            lastSourcePackage = pkg
            if (dismissedForPackage != pkg) {
                mainHandler.post { overlay?.show("Analyze Policy") }
            }
        } else if (pkg == lastSourcePackage && signalHits == 0 && wordCount > 15) {
            mainHandler.post { overlay?.hide() }
        }
    }

    private fun collectText(
        node: AccessibilityNodeInfo?,
        parts: MutableList<String>,
        urlHolder: Array<String>,
        depth: Int
    ) {
        if (node == null || depth > 24 || parts.size > 800) return

        // Capture Chrome / browser address bar URL for Context Profiler parity
        val viewId = node.viewIdResourceName.orEmpty()
        if (urlHolder[0].isEmpty() && (viewId.endsWith("url_bar") || viewId.endsWith("mozac_browser_toolbar_url_view"))) {
            val u = node.text?.toString()?.trim().orEmpty()
            if (u.contains('.')) {
                urlHolder[0] = if (u.startsWith("http")) u else "https://$u"
            }
            return
        }

        val txt = node.text?.toString()?.trim()
            ?: node.contentDescription?.toString()?.trim()?.takeIf { it.length >= 16 }

        if (!txt.isNullOrEmpty() && txt.length >= 3) {
            val low = txt.lowercase()
            val isNoise = low in noiseLabels || low.matches(Regex("""^\d{1,2}:\d{2}(?:\s?[ap]m)?$"""))
            val isDup = parts.lastOrNull() == txt
            if (!isNoise && !isDup) {
                parts.add(txt)
            }
        }

        val count = node.childCount
        for (i in 0 until count) {
            collectText(node.getChild(i), parts, urlHolder, depth + 1)
        }
    }

    private fun launchAnalyzerWithCapturedText() {
        val captured = lastExtractedText.ifBlank {
            val parts = mutableListOf<String>()
            val u = arrayOf("")
            collectText(rootInActiveWindow, parts, u, 0)
            if (lastCapturedUrl.isEmpty()) lastCapturedUrl = u[0]
            parts.joinToString("\n").trim()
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
            putExtra(MainActivity.EXTRA_SOURCE_URL, lastCapturedUrl)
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
