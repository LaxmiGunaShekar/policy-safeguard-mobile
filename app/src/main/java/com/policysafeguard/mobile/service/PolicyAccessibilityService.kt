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
 * Key stability guarantees:
 *  1. Hides the floating pill INSTANTLY when Policy Safeguard itself (or the home launcher)
 *     is in the foreground — never floats over our own app UI.
 *  2. Uses max-wait throttling (600ms) + fast state-change scan (180ms) instead of pure
 *     trailing debounce, so busy/animated pages NEVER starve detection for 10+ seconds.
 *  3. Keeps the pill steady while scrolling down a detected policy page (only re-evaluates
 *     to hide on real screen/app changes, never on mid-scroll paragraphs).
 *  4. Only reads dialog/modal windows belonging to the SAME foreground app package.
 */
class PolicyAccessibilityService : AccessibilityService() {

    private var overlay: FloatingPillOverlay? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingScanRunnable: Runnable? = null
    private var lastScanTime = 0L
    private var lastExtractedText: String = ""
    private var lastCapturedUrl: String = ""
    private var lastDetectedPackage: String = ""
    private var dismissedForPackage: String = ""

    private val strongTitleRegex = Regex(
        """\b(?:privacy\s+policy|terms\s+of\s+(?:service|use)|terms\s*(?:&|and)\s*conditions|user\s+agreement|data\s+policy|loan\s+agreement|key\s+facts\s+statement|privacy\s+notice)\b""",
        RegexOption.IGNORE_CASE
    )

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
            onDismissClick = { dismissedForPackage = lastDetectedPackage }
        )
    }

    /** Called by MainActivity.onResume / onPause for instant 0ms hide inside our own app. */
    fun onHostAppVisibilityChanged(inForeground: Boolean) {
        isOurAppInForeground = inForeground
        if (inForeground) {
            cancelPendingScan()
            mainHandler.post { overlay?.hide() }
        }
    }

    private fun cancelPendingScan() {
        pendingScanRunnable?.let { mainHandler.removeCallbacks(it) }
        pendingScanRunnable = null
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event == null) return
        val pkg = event.packageName?.toString().orEmpty()
        if (pkg.isEmpty()) return

        // Ignore keyboard & transient system chrome events completely
        if (pkg.contains("inputmethod") || pkg.contains("keyboard") || pkg.contains("systemui")) {
            return
        }

        // IMMEDIATELY hide pill whenever our own app or home launcher comes to front
        if (pkg == packageName || isOurAppInForeground) {
            cancelPendingScan()
            mainHandler.post { overlay?.hide() }
            return
        }
        if (isLauncherPackage(pkg)) {
            if (event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) {
                cancelPendingScan()
                lastDetectedPackage = ""
                dismissedForPackage = ""
                mainHandler.post { overlay?.hide() }
            }
            return
        }

        val isWindowChange = event.eventType == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED ||
            event.eventType == AccessibilityEvent.TYPE_WINDOWS_CHANGED
        val now = System.currentTimeMillis()
        val elapsed = now - lastScanTime

        // Max-wait hybrid scheduling:
        //  - New screen/dialog: scan quickly (~180ms)
        //  - Busy animating page: NEVER starve past 600ms
        val delay = when {
            isWindowChange -> 180L
            elapsed >= 600L -> 50L
            else -> (600L - elapsed).coerceAtLeast(120L)
        }

        // Only replace an existing pending runnable if this is a fresh window change
        if (pendingScanRunnable != null && !isWindowChange) return

        cancelPendingScan()
        val runnable = Runnable {
            pendingScanRunnable = null
            lastScanTime = System.currentTimeMillis()
            inspectCurrentWindows(isWindowChange)
        }
        pendingScanRunnable = runnable
        mainHandler.postDelayed(runnable, delay)
    }

    private fun inspectCurrentWindows(isWindowChange: Boolean) {
        if (isOurAppInForeground) {
            overlay?.hide()
            return
        }

        val settings = (application as? PolicySafeguardApp)?.store?.loadSettings() ?: return
        if (!settings.autoDetectEnabled || !settings.floatingPillEnabled) {
            overlay?.hide()
            return
        }

        val activeRoot = rootInActiveWindow ?: return
        val fgPkg = activeRoot.packageName?.toString().orEmpty()
        if (fgPkg.isEmpty() || fgPkg == packageName || isLauncherPackage(fgPkg)) {
            overlay?.hide()
            return
        }

        // User switched to a different app — clear old dismiss state
        if (fgPkg != lastDetectedPackage && isWindowChange) {
            dismissedForPackage = ""
        }

        val (screenText, detectedUrl) = captureForegroundAppWindows(activeRoot, fgPkg)
        if (screenText.isBlank()) return

        val strongHits = strongTitleRegex.findAll(screenText).take(2).count()
        val generalHits = generalSignalRegex.findAll(screenText).take(4).count()
        val wordCount = screenText.split(Regex("""\s+""")).count { it.isNotBlank() }

        val looksLikePolicy =
            (strongHits >= 1 && wordCount >= 15) ||
                (generalHits >= 2 && wordCount >= 22)

        if (looksLikePolicy) {
            lastExtractedText = screenText.take(45_000)
            lastCapturedUrl = detectedUrl
            lastDetectedPackage = fgPkg
            if (dismissedForPackage != fgPkg && !isOurAppInForeground) {
                overlay?.show("Analyze Policy")
            }
        } else if (isWindowChange && fgPkg != lastDetectedPackage) {
            // Only hide when switching to a DIFFERENT non-policy screen —
            // prevents flickering/disappearing while scrolling mid-policy!
            overlay?.hide()
        } else if (isWindowChange && fgPkg == lastDetectedPackage && strongHits == 0 && generalHits == 0 && wordCount >= 20) {
            // User navigated inside the same app (e.g. Chrome back to Google search)
            lastDetectedPackage = ""
            overlay?.hide()
        }
    }

    /** Called by Quick Settings Tile ("Scan Policy") for instant manual capture on ANY app. */
    fun triggerManualScan(): Boolean {
        if (isOurAppInForeground) return false
        val activeRoot = rootInActiveWindow ?: return false
        val fgPkg = activeRoot.packageName?.toString().orEmpty()
        if (fgPkg.isEmpty() || fgPkg == packageName) return false

        val (screenText, detectedUrl) = captureForegroundAppWindows(activeRoot, fgPkg)
        if (screenText.isBlank()) return false

        lastExtractedText = screenText.take(45_000)
        lastCapturedUrl = detectedUrl
        lastDetectedPackage = fgPkg
        launchAnalyzerWithCapturedText()
        return true
    }

    private fun isLauncherPackage(pkg: String): Boolean {
        val low = pkg.lowercase()
        return low.contains("launcher") || low.contains("trebuchet") || low == "com.nothing.launcher"
    }

    private fun captureForegroundAppWindows(
        activeRoot: AccessibilityNodeInfo,
        fgPkg: String
    ): Pair<String, String> {
        val parts = mutableListOf<String>()
        val urlHolder = arrayOf("")
        val roots = mutableListOf<AccessibilityNodeInfo>()

        // Gather ONLY windows belonging to the foreground app (catches its dialogs/modals,
        // without leaking background apps' text)
        runCatching {
            val allWindows = windows
            if (!allWindows.isNullOrEmpty()) {
                for (win in allWindows) {
                    val r = win.root ?: continue
                    val p = r.packageName?.toString().orEmpty()
                    if (p == fgPkg) roots.add(r)
                }
            }
        }
        if (roots.isEmpty()) roots.add(activeRoot)

        for (root in roots) {
            collectText(root, parts, urlHolder, 0)
        }
        return parts.joinToString("\n").trim() to urlHolder[0]
    }

    private fun collectText(
        node: AccessibilityNodeInfo?,
        parts: MutableList<String>,
        urlHolder: Array<String>,
        depth: Int
    ) {
        if (node == null || depth > 28 || parts.size > 1000) return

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
        val captured = lastExtractedText
        if (captured.isBlank()) return

        mainHandler.post { overlay?.hide() }
        val appLabel = runCatching {
            val info = packageManager.getApplicationInfo(lastDetectedPackage, 0)
            packageManager.getApplicationLabel(info).toString()
        }.getOrDefault(
            lastDetectedPackage.substringAfterLast('.').replaceFirstChar { it.uppercase() }.ifBlank { "App" }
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
        cancelPendingScan()
        mainHandler.post { overlay?.hide() }
    }

    override fun onDestroy() {
        cancelPendingScan()
        mainHandler.post { overlay?.hide() }
        if (instance === this) instance = null
        super.onDestroy()
    }

    companion object {
        @Volatile
        var instance: PolicyAccessibilityService? = null
            private set

        @Volatile
        var isOurAppInForeground: Boolean = false
            private set
    }
}
