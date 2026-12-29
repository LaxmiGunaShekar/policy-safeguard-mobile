package com.policysafeguard.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.OfflineBolt
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policysafeguard.mobile.data.HybridAiService
import com.policysafeguard.mobile.model.AppLanguage
import com.policysafeguard.mobile.model.AppSettings
import com.policysafeguard.mobile.ui.theme.PsColors
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    current: AppSettings,
    accessibilityEnabled: Boolean,
    overlayEnabled: Boolean,
    onBack: () -> Unit,
    onSave: (AppSettings) -> Unit,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var apiKey by remember(current) { mutableStateOf(current.geminiApiKey) }
    var showKey by remember { mutableStateOf(false) }
    var model by remember(current) { mutableStateOf(current.geminiModel) }
    var backendUrl by remember(current) { mutableStateOf(current.backendUrl) }
    var responseLanguage by remember(current) { mutableStateOf(current.responseLanguage) }
    var autoDetect by remember(current) { mutableStateOf(current.autoDetectEnabled) }
    var floatingPill by remember(current) { mutableStateOf(current.floatingPillEnabled) }

    var testingGemini by remember { mutableStateOf(false) }
    var geminiStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    var testingBackend by remember { mutableStateOf(false) }
    var backendStatus by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PsColors.SurfaceBg)
    ) {
        // Obsidian Header with status-bar inset
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(PsColors.Obsidian, PsColors.DeepIndigo)))
                .statusBarsPadding()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
            }
            Column {
                Text(
                    "Settings & AI Engine",
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    "Configure 3-tier AI, backend & live floating pill",
                    color = PsColors.IndigoMuted,
                    fontSize = 11.5.sp
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Active Tier Overview Banner
            item {
                val tierTitle = when {
                    apiKey.isNotBlank() -> "Tier 1 Configured · Free Gemini Direct"
                    backendUrl.isNotBlank() -> "Tier 2 Configured · FastAPI Backend"
                    else -> "Tier 3 Active · Offline On-Device Mode"
                }
                val tierSub = when {
                    apiKey.isNotBlank() -> "AI Lawyer, Ask Q&A, and Screenshot OCR run directly via Gemini with automatic model fallback."
                    backendUrl.isNotBlank() -> "AI Lawyer & Ask route through your FastAPI server. Tap Test Backend below to verify."
                    else -> "All 42 rules work offline! Add a free Gemini key OR FastAPI URL below to unlock live AI Lawyer & Ask."
                }
                Surface(
                    color = PsColors.IndigoSoft,
                    border = BorderStroke(1.dp, PsColors.IndigoBorder),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = PsColors.Indigo, modifier = Modifier.size(20.dp).padding(top = 2.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(tierTitle, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = PsColors.DeepIndigo)
                            Spacer(Modifier.height(3.dp))
                            Text(tierSub, fontSize = 12.sp, color = Color(0xFF3730A3), lineHeight = 17.sp)
                        }
                    }
                }
            }

            // Response Language Card (English / Telugu / Hindi)
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PsColors.Border)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Translate, contentDescription = null, tint = PsColors.Indigo, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("AI Explanation Language", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Friendly, everyday explanation — not word-for-word translation", fontSize = 11.sp, color = PsColors.TextMuted)
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            AppLanguage.entries.forEach { lang ->
                                FilterChip(
                                    selected = responseLanguage == lang.code,
                                    onClick = { responseLanguage = lang.code },
                                    label = {
                                        Text(
                                            if (lang == AppLanguage.ENGLISH) lang.nativeLabel else "${lang.nativeLabel} (${lang.englishName})",
                                            fontSize = 12.5.sp,
                                            fontWeight = if (responseLanguage == lang.code) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // Tier 1: Direct Gemini API Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PsColors.Border)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Cloud, contentDescription = null, tint = PsColors.Indigo, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Tier 1 · Google Gemini API (Free Tier)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Get a free key from aistudio.google.com — stored locally only", fontSize = 11.sp, color = PsColors.TextMuted)
                            }
                        }

                        OutlinedTextField(
                            value = apiKey,
                            onValueChange = {
                                apiKey = it
                                geminiStatus = null
                            },
                            label = { Text("GEMINI_API_KEY") },
                            placeholder = { Text("AIza…") },
                            singleLine = true,
                            visualTransformation = if (showKey) VisualTransformation.None else PasswordVisualTransformation(),
                            trailingIcon = {
                                IconButton(onClick = { showKey = !showKey }) {
                                    Icon(
                                        if (showKey) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle visibility"
                                    )
                                }
                            },
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text("Preferred Model (auto-falls back on 429/503)", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = PsColors.TextSecondary)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HybridAiService.AVAILABLE_MODELS.take(4).forEach { m ->
                                FilterChip(
                                    selected = model == m,
                                    onClick = { model = m },
                                    label = { Text(m, fontSize = 11.sp) }
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                testingGemini = true
                                geminiStatus = null
                                scope.launch {
                                    val res = HybridAiService.testGeminiKey(apiKey, model)
                                    geminiStatus = res.fold(
                                        onSuccess = { true to it },
                                        onFailure = { false to (it.message ?: "Connection failed") }
                                    )
                                    testingGemini = false
                                }
                            },
                            enabled = !testingGemini && apiKey.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (testingGemini) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Testing Gemini…")
                            } else {
                                Text("Test Gemini Key", fontWeight = FontWeight.Bold)
                            }
                        }

                        geminiStatus?.let { (ok, msg) -> StatusPill(ok = ok, message = msg) }
                    }
                }
            }

            // Tier 2: Optional FastAPI Backend
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PsColors.Border)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Dns, contentDescription = null, tint = Color(0xFF0284C7), modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Column {
                                Text("Tier 2 · FastAPI Backend (Optional)", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text("Keep your API key on your laptop/cloud server instead", fontSize = 11.sp, color = PsColors.TextMuted)
                            }
                        }

                        OutlinedTextField(
                            value = backendUrl,
                            onValueChange = {
                                backendUrl = it
                                backendStatus = null
                            },
                            label = { Text("Server URL") },
                            placeholder = { Text("http://192.168.1.5:8000") },
                            singleLine = true,
                            shape = RoundedCornerShape(11.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            "Tip: On your PC run `uvicorn app.main:app --host 0.0.0.0 --port 8000` and use your Wi-Fi IPv4 from `ipconfig`.",
                            fontSize = 11.sp,
                            color = PsColors.TextMuted,
                            lineHeight = 16.sp
                        )

                        OutlinedButton(
                            onClick = {
                                testingBackend = true
                                backendStatus = null
                                scope.launch {
                                    val res = HybridAiService.testBackend(backendUrl)
                                    backendStatus = res.fold(
                                        onSuccess = { true to it },
                                        onFailure = { false to (it.message ?: "Unreachable") }
                                    )
                                    testingBackend = false
                                }
                            },
                            enabled = !testingBackend && backendUrl.isNotBlank(),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            if (testingBackend) {
                                CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Checking /health…")
                            } else {
                                Text("Test Backend Connection", fontWeight = FontWeight.Bold)
                            }
                        }

                        backendStatus?.let { (ok, msg) -> StatusPill(ok = ok, message = msg) }
                    }
                }
            }

            // Tier 3 Info
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PsColors.Border)
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.OfflineBolt, contentDescription = null, tint = PsColors.Safe, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Tier 3 · Always-On Offline Engine", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "All 42 regex rules, 8 app context profiles, negation filtering, GDPR/CCPA/DPDPA compliance checks, and PNG Report Cards always work with zero network or API key.",
                                fontSize = 11.5.sp,
                                color = PsColors.TextSecondary,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }
            }

            // Floating Pill & Detection Controls
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PsColors.Border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("FLOATING PILL & PERMISSIONS", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = PsColors.TextMuted, letterSpacing = 0.6.sp)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Auto-detect policy screens", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                Text("Triggers inside browsers & apps", fontSize = 11.sp, color = PsColors.TextMuted)
                            }
                            Switch(checked = autoDetect, onCheckedChange = { autoDetect = it })
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Show floating pill overlay", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                Text("Displays draggable scan pill", fontSize = 11.sp, color = PsColors.TextMuted)
                            }
                            Switch(checked = floatingPill, onCheckedChange = { floatingPill = it })
                        }

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = onOpenAccessibilitySettings,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.AccessibilityNew, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (accessibilityEnabled) "Access: ON" else "Enable Access", fontSize = 11.5.sp)
                            }
                            OutlinedButton(
                                onClick = onOpenOverlaySettings,
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(vertical = 8.dp)
                            ) {
                                Icon(Icons.Default.Layers, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(if (overlayEnabled) "Overlay: ON" else "Enable Overlay", fontSize = 11.5.sp)
                            }
                        }
                        Text(
                            "Tip: For banking/protected apps that block screen reading, swipe down Quick Settings → tap 'Scan Policy' tile (add it via the pencil edit icon), or share a screenshot to Policy Safeguard for OCR!",
                            fontSize = 11.sp,
                            color = PsColors.TextMuted,
                            lineHeight = 16.sp
                        )
                    }
                }
            }

            item { Spacer(Modifier.height(6.dp)) }
        }

        // Sticky Save Bar with navigation bar inset
        Surface(
            color = Color.White,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp)
            ) {
                Button(
                    onClick = {
                        onSave(
                            AppSettings(
                                geminiApiKey = apiKey,
                                geminiModel = model,
                                backendUrl = backendUrl,
                                responseLanguage = responseLanguage,
                                autoDetectEnabled = autoDetect,
                                floatingPillEnabled = floatingPill
                            )
                        )
                        onBack()
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PsColors.Indigo),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text("Save Settings", fontSize = 14.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun StatusPill(ok: Boolean, message: String) {
    Surface(
        color = if (ok) PsColors.SafeBg else PsColors.DangerBg,
        border = BorderStroke(1.dp, if (ok) PsColors.SafeBorder else PsColors.DangerBorder),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                if (ok) Icons.Default.CheckCircle else Icons.Default.ErrorOutline,
                contentDescription = null,
                tint = if (ok) PsColors.SafeDark else PsColors.DangerDark,
                modifier = Modifier.size(17.dp)
            )
            Spacer(Modifier.width(8.dp))
            Text(
                message,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (ok) PsColors.SafeDark else PsColors.DangerDark,
                lineHeight = 16.sp
            )
        }
    }
}
