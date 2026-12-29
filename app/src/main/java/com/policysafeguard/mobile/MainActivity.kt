package com.policysafeguard.mobile

import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.text.TextUtils
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.policysafeguard.mobile.export.ReportCardRenderer
import com.policysafeguard.mobile.service.PolicyAccessibilityService
import com.policysafeguard.mobile.ui.MainViewModel
import com.policysafeguard.mobile.ui.components.PasteTextDialog
import com.policysafeguard.mobile.ui.components.UrlScannerDialog
import com.policysafeguard.mobile.ui.screens.HomeScreen
import com.policysafeguard.mobile.ui.screens.ReportScreen
import com.policysafeguard.mobile.ui.screens.SettingsScreen
import com.policysafeguard.mobile.ui.theme.PolicySafeguardTheme
import com.policysafeguard.mobile.ui.theme.PsColors

class MainActivity : ComponentActivity() {
    private val vm: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.WHITE,
                android.graphics.Color.WHITE
            )
        )
        handleIncomingIntent(intent)

        setContent {
            PolicySafeguardTheme {
                val state by vm.state.collectAsState()
                var showPaste by remember { mutableStateOf(false) }
                var showUrl by remember { mutableStateOf(false) }
                var showSettings by remember { mutableStateOf(false) }
                var accessibilityOn by remember { mutableStateOf(isAccessibilityEnabled()) }
                var overlayOn by remember { mutableStateOf(Settings.canDrawOverlays(this)) }

                val lifecycleOwner = LocalLifecycleOwner.current
                LaunchedEffect(lifecycleOwner) {
                    lifecycleOwner.lifecycle.addObserver(LifecycleEventObserver { _, event ->
                        if (event == Lifecycle.Event.ON_RESUME) {
                            accessibilityOn = isAccessibilityEnabled()
                            overlayOn = Settings.canDrawOverlays(this@MainActivity)
                        }
                    })
                }

                val screenshotPicker = rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.GetContent()
                ) { uri: Uri? ->
                    if (uri != null) vm.analyzeScreenshot(uri)
                }

                Box(modifier = Modifier.fillMaxSize()) {
                    val report = state.currentReport
                    when {
                        showSettings -> {
                            SettingsScreen(
                                current = state.settings,
                                accessibilityEnabled = accessibilityOn,
                                overlayEnabled = overlayOn,
                                onBack = { showSettings = false },
                                onSave = {
                                    vm.saveSettings(it)
                                    Toast.makeText(this@MainActivity, "Settings saved", Toast.LENGTH_SHORT).show()
                                },
                                onOpenAccessibilitySettings = {
                                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                },
                                onOpenOverlaySettings = {
                                    startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:$packageName")
                                        )
                                    )
                                }
                            )
                        }
                        report == null -> {
                            HomeScreen(
                                settings = state.settings,
                                history = state.history,
                                accessibilityEnabled = accessibilityOn,
                                overlayEnabled = overlayOn,
                                onOpenAccessibilitySettings = {
                                    startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                                },
                                onOpenOverlaySettings = {
                                    startActivity(
                                        Intent(
                                            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                            Uri.parse("package:$packageName")
                                        )
                                    )
                                },
                                onPasteClick = { showPaste = true },
                                onUrlClick = { showUrl = true },
                                onScreenshotClick = { screenshotPicker.launch("image/*") },
                                onDemoClick = { vm.runDemoLoanPolicy() },
                                onSettingsClick = { showSettings = true },
                                onHistoryClick = { vm.openHistoryRecord(it) },
                                onClearHistory = { vm.clearHistory() }
                            )
                        }
                        else -> {
                            ReportScreen(
                                report = report,
                                previousScore = state.previousScore,
                                activeTab = state.activeTab,
                                aiSummary = state.aiSummary,
                                aiLoading = state.aiLoading,
                                qaMessages = state.qaMessages,
                                qaLoading = state.qaLoading,
                                onBack = { vm.goHome() },
                                onTabSelected = { vm.selectTab(it) },
                                onContextChanged = { vm.changeContext(it) },
                                onGenerateAi = { vm.generateAiSummary() },
                                onAskQuestion = { vm.askQuestion(it) },
                                onShareCard = {
                                    ReportCardRenderer.shareReportCard(this@MainActivity, report, state.aiSummary)
                                        .onFailure {
                                            Toast.makeText(this@MainActivity, "Share failed: ${it.message}", Toast.LENGTH_SHORT).show()
                                        }
                                },
                                onOpenSettings = { showSettings = true }
                            )
                        }
                    }

                    if (state.busyMessage != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.42f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(color = Color.White, shape = RoundedCornerShape(16.dp)) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    CircularProgressIndicator(color = PsColors.Indigo)
                                    Spacer(Modifier.height(12.dp))
                                    Text(state.busyMessage.orEmpty(), fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }

                if (showPaste) {
                    PasteTextDialog(
                        onDismiss = { showPaste = false },
                        onAnalyze = { text, title ->
                            showPaste = false
                            vm.analyzeText(text = text, label = title)
                        }
                    )
                }

                if (showUrl) {
                    UrlScannerDialog(
                        onDismiss = { showUrl = false },
                        onScan = { url ->
                            showUrl = false
                            vm.analyzeUrl(url)
                        }
                    )
                }

                if (state.errorMessage != null) {
                    AlertDialog(
                        onDismissRequest = { vm.clearError() },
                        title = { Text("Notice", fontWeight = FontWeight.Bold) },
                        text = { Text(state.errorMessage.orEmpty()) },
                        confirmButton = {
                            TextButton(onClick = { vm.clearError() }) { Text("OK") }
                        }
                    )
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        PolicyAccessibilityService.instance?.onHostAppVisibilityChanged(true)
    }

    override fun onPause() {
        PolicyAccessibilityService.instance?.onHostAppVisibilityChanged(false)
        super.onPause()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent == null) return

        val captured = intent.getStringExtra(EXTRA_CAPTURED_TEXT)
        if (!captured.isNullOrBlank()) {
            val label = intent.getStringExtra(EXTRA_SOURCE_LABEL) ?: "On-Screen Policy"
            val url = intent.getStringExtra(EXTRA_SOURCE_URL).orEmpty()
            vm.analyzeText(text = captured, label = label, url = url)
            return
        }

        if (intent.action == Intent.ACTION_SEND) {
            val type = intent.type.orEmpty()
            if (type.startsWith("image/")) {
                @Suppress("DEPRECATION")
                val uri = intent.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)
                if (uri != null) vm.analyzeScreenshot(uri)
            } else if (type == "text/plain") {
                val shared = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
                if (shared.isNotEmpty()) {
                    val urlMatch = Regex("""https?://\S+""").find(shared)?.value
                    if (urlMatch != null && shared.length < urlMatch.length + 40) {
                        vm.analyzeUrl(urlMatch)
                    } else {
                        vm.analyzeText(text = shared, label = "Shared Policy")
                    }
                }
            }
        }
    }

    private fun isAccessibilityEnabled(): Boolean {
        val expected = ComponentName(this, PolicyAccessibilityService::class.java).flattenToString()
        val enabled = Settings.Secure.getString(contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
            ?: return false
        val splitter = TextUtils.SimpleStringSplitter(':')
        splitter.setString(enabled)
        while (splitter.hasNext()) {
            if (splitter.next().equals(expected, ignoreCase = true)) return true
        }
        return false
    }

    companion object {
        const val EXTRA_CAPTURED_TEXT = "extra_captured_text"
        const val EXTRA_SOURCE_LABEL = "extra_source_label"
        const val EXTRA_SOURCE_URL = "extra_source_url"
    }
}
