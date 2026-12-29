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
 * Monitors active screen text across ALL Android apps, modals, bottom sheets,
 * WebViews, and browsers.
 *
 * Robustness upgrades:
 *  1. Scans ALL interactive windows (not just rootInActiveWindow) to catch popup Terms dialogs.
 *  2. Uses a 450ms trailing debounce instead of dropping late WebView render events.
 *  3. Uses flagIncludeNotImportantViews (configured in XML) for React Native / Flutter / WebViews.
 *  4. Broadened fintech/app consent keywords + smarter thresholds.
 *  5. Supports manual on-demand scanning from the Quick Settings Tile ("Scan Policy").
 */
class PolicyAccessibilityService : AccessibilityService() {

    private var overlay: FloatingPillOverlay? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingScanRunnable: Runnable? = null
    private var lastExtractedText: String = ""
    private var lastCapturedUrl: String = ""
    private var lastSourcePackage: String = ""
    private var dismissedForPackage: String = ""

    // Strong title/heading signals — even 1 + 15 words should trigger the pill inside apps
    private val strongTitleRegex = Regex(
        """\b(?:privacy\s+policy|terms\s+of\s+(?:service|use)|terms\s*(?:&|and)\s*conditions|user\s+agreement|data\s+policy|loan\s+agreement|key\s+facts\s+statement|privacy\s+notice)\b""",
        RegexOption.IGNORE_CASE
    )

    // Broader in-app / fintech consent signals
    private val generalSignalRegex = Regex(
        """\b(?:terms|consent|permissions?|third[\s-]?part(?:y|ies)|personal\s+(?:data|information)|data\s+(?:retention|sharing|usage|collection)|we\s+(?:collect|share|sell|use)|credit\s+bureau|kyc|grievance|disclosures?|refund|arbitration|auto[\s-]?debit|sms\s+access|contact\s+list|i\s+agree|agree\s*(?:&|and)\s*continue|by\s+continuing)\b""",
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
        instance = this
        overlay = FloatingPillOverlay(
            context = this,
            onScanClick = { launchAnalyzerWithCapturedText() },
            onDismissClick = { dismissedForPackage = lastSourcePackage }
        )
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg.isEmpty() || pkg == packageName || pkg.contains("systemui") || pkg.contains("launcher")) {
            return
        }

        // Trailing 450ms debounce: waits for slow in-app WebViews / dialogs to finish rendering
        pendingScanRunnable?.let { mainHandler.removeCallbacks(it) }
        val runnable = Runnable { inspectCurrentWindows(pkg) }
        pendingScanRunnable = runnable
        mainHandler.postDelayed(runnable, 450L)
    }

    private fun inspectCurrentWindows(activePkg: String) {
        val settings = (application as? PolicySafeguardApp)?.store?.loadSettings() ?: return
        if (!settings.autoDetectEnabled || !settings.floatingPillEnabled) {
            overlay?.hide()
            return
        }

        if (activePkg != lastSourcePackage) {
            dismissedForPackage = ""
        }

        val (screenText, detectedUrl, sourcePkg) = captureAllWindows(activePkg)
        if (screenText.isBlank()) return

        val strongHits = strongTitleRegex.findAll(screenText).take(2).count()
        val generalHits = generalSignalRegex.findAll(screenText).take(4).count()
        val wordCount = screenText.split(Regex("""\s+""")).count { it.isNotBlank() }

        val shouldTrigger =
            (strongHits >= 1 && wordCount >= 15) ||
                (generalHits >= 2 && wordCount >= 22)

        if (shouldTrigger) {
            lastExtractedText = screenText.take(45_000)
            lastCapturedUrl = detectedUrl
            lastSourcePackage = sourcePkg.ifBlank { activePkg }
            if (dismissedForPackage != lastSourcePackage) {
                overlay?.show("Analyze Policy")
            }
        } else if (activePkg == lastSourcePackage && strongHits == 0 && generalHits == 0 && wordCount > 12) {
            overlay?.hide()
        }
    }

    /** Called by the Quick Settings Tile ("Scan Policy") for instant manual capture on ANY app. */
    fun triggerManualScan(): Boolean {
        val (screenText, detectedUrl, sourcePkg) = captureAllWindows(lastSourcePackage)
        if (screenText.isBlank()) return false
        lastExtractedText = screenText.take(45_000)
        lastCapturedUrl = detectedUrl
        if (sourcePkg.isNotBlank()) lastSourcePackage = sourcePkg
        launchAnalyzerWithCapturedText()
        return true
    }

    private data class ScreenCapture(val text: String, val url: String, val pkg: String)

    private fun captureAllWindows(fallbackPkg: String): ScreenCapture {
        val parts = mutableListOf<String>()
        val urlHolder = arrayOf("")
        var bestPkg = fallbackPkg

        // Gather root nodes across ALL interactive windows (catches popup modals, bottom sheets, WebViews)
        val roots = mutableListOf<AccessibilityNodeInfo>()
        runCatching {
            val allWindows = windows
            if (!allWindows.isNullOrEmpty()) {
                for (win in allWindows) {
                    val r = win.root ?: continue
                    val p = r.packageName?.toString().orEmpty()
                    if (p == packageName || p.contains("systemui") || p.contains("inputmethod")) continue
                    if (p.isNotEmpty() && bestPkg.isEmpty()) bestPkg = p
                    roots.add(r)
                }
            }
        }

        if (roots.isEmpty()) {
            rootInActiveWindow?.let { r ->
                val p = r.packageName?.toString().orEmpty()
                if (p != packageName && !p.contains("systemui")) {
                    roots.add(r)
                    if (p.isNotEmpty()) bestPkg = p
                }
            }
        }

        for (root in roots) {
            collectText(root, parts, urlHolder, 0)
        }

        return ScreenCapture(
            text = parts.joinToString("\n").trim(),
            url = urlHolder[0],
            pkg = bestPkg
        )
    }

    private fun collectText(
        node: AccessibilityNodeInfo?,
        parts: MutableList<String>,
        urlHolder: Array<String>,
        depth: Int
    ) {
        if (node == null || depth > 28 || parts.size > 1000) return

        // Capture browser URL bar when present for Context Profiler parity
        val viewId = node.viewIdResourceName.orEmpty()
        if (urlHolder[0].isEmpty() &&
            (viewId.endsWith("url_bar") || viewId.endsWith("mozac_browser_toolbar_url_view"))
        ) {
            val u = node.text?.toString()?.trim().orEmpty()
            if (u.contains('.')) {
                urlHolder[0] = if (u.startsWith("http")) u else "https://$u"
            }
            return
        }

        val txt = node.text?.toString()?.trim()
            ?: node.contentDescription?.toString()?.trim()?.takeIf { it.length >= 14 }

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
            captureAllWindows(lastSourcePackage).text
        }
        if (captured.isBlank()) return

        mainHandler.post { overlay?.hide() }
        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(lastSourcePackage, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(
            lastSourcePackage.substringAfterLast('.').replaceFirstChar { it.uppercase() }.ifBlank { "App" }
        )

        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(MainActivity.EXTRA_CAPTURED_TEXT, captured)
            putExtra(MainActivity.EXTRA_SOURCE_LABEL, "$appLabel (On-Screen)")
            putExtra(MainActivity.EXTRA_SOURCE_URL, lastCapturedUrl)
        }
        startActivity(intent)
    }

    override fun onInterrupt() {
        pendingScanRunnable?.let { mainHandler.removeCallbacks(it) }
        mainHandler.post { overlay?.hide() }
    }

    override fun onDestroy() {
        pendingScanRunnable?.let { mainHandler.removeCallbacks(it) }
        mainHandler.post { overlay?.hide() }
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        var instance: PolicyAccessibilityService? = null
            private set
    }
}
