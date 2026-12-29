package com.policysafeguard.mobile.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policysafeguard.mobile.model.AppSettings
import com.policysafeguard.mobile.model.RiskLevel
import com.policysafeguard.mobile.model.ScanRecord
import com.policysafeguard.mobile.ui.theme.PsColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeScreen(
    settings: AppSettings,
    history: List<ScanRecord>,
    accessibilityEnabled: Boolean,
    overlayEnabled: Boolean,
    onOpenAccessibilitySettings: () -> Unit,
    onOpenOverlaySettings: () -> Unit,
    onPasteClick: () -> Unit,
    onUrlClick: () -> Unit,
    onScreenshotClick: () -> Unit,
    onDemoClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onHistoryClick: (ScanRecord) -> Unit,
    onClearHistory: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PsColors.SurfaceBg)
    ) {
        // Obsidian Slate Hero Header with proper status bar spacing
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.linearGradient(listOf(PsColors.Obsidian, PsColors.DeepIndigo)))
                .statusBarsPadding()
                .padding(horizontal = 20.dp, vertical = 20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Brush.linearGradient(listOf(PsColors.IndigoLight, PsColors.Indigo))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Shield, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Policy Safeguard",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color.White
                        )
                        Text(
                            "Android Context-Aware Analyzer",
                            fontSize = 12.sp,
                            color = PsColors.IndigoMuted
                        )
                    }
                }
                IconButton(
                    onClick = onSettingsClick,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.White.copy(alpha = 0.1f))
                ) {
                    Icon(Icons.Default.Settings, contentDescription = "Settings", tint = Color.White)
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Active AI Tier Badge
            item {
                val aiMode = when {
                    settings.geminiApiKey.isNotBlank() -> "Tier 1 Active · Free Gemini API + Fallback"
                    settings.backendUrl.isNotBlank() -> "Tier 2 Active · FastAPI Backend Connected"
                    else -> "Tier 3 Active · 100% Offline On-Device Engine"
                }
                Surface(
                    color = PsColors.IndigoSoft,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PsColors.IndigoBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = PsColors.Indigo, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(aiMode, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF3730A3))
                    }
                }
            }

            // Live Auto-Detect Permissions Card
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = PsColors.CardWhite),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, PsColors.Border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            "LIVE FLOATING PILL PROTECTION",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = PsColors.TextMuted,
                            letterSpacing = 0.6.sp
                        )
                        PermissionRow(
                            icon = Icons.Default.AccessibilityNew,
                            title = "Accessibility Scanner",
                            subtitle = if (accessibilityEnabled) "Monitoring policy screens across apps" else "Required to detect Terms inside any app",
                            enabled = accessibilityEnabled,
                            onEnableClick = onOpenAccessibilitySettings
                        )
                        PermissionRow(
                            icon = Icons.Default.Layers,
                            title = "Floating Pill Overlay",
                            subtitle = if (overlayEnabled) "Ready to pop up over apps & browsers" else "Allows the 'Analyze Policy' pill on top",
                            enabled = overlayEnabled,
                            onEnableClick = onOpenOverlaySettings
                        )
                    }
                }
            }

            // 4 Quick Scan Modes
            item {
                Text(
                    "SCAN ANY POLICY",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PsColors.TextMuted,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ModeTile(
                        icon = Icons.Default.ContentPaste,
                        title = "Paste Text",
                        subtitle = "Copy from any app",
                        accent = PsColors.Indigo,
                        modifier = Modifier.weight(1f),
                        onClick = onPasteClick
                    )
                    ModeTile(
                        icon = Icons.Default.Link,
                        title = "Scan URL",
                        subtitle = "Web privacy link",
                        accent = Color(0xFF0284C7),
                        modifier = Modifier.weight(1f),
                        onClick = onUrlClick
                    )
                }
            }
            item {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    ModeTile(
                        icon = Icons.Default.CameraAlt,
                        title = "Screenshot OCR",
                        subtitle = "Scan popup terms",
                        accent = Color(0xFF7C3AED),
                        modifier = Modifier.weight(1f),
                        onClick = onScreenshotClick
                    )
                    ModeTile(
                        icon = Icons.Default.Shield,
                        title = "Demo Loan App",
                        subtitle = "Try instant scan",
                        accent = PsColors.Danger,
                        modifier = Modifier.weight(1f),
                        onClick = onDemoClick
                    )
                }
            }

            // Recent History
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "RECENT SCANS (${history.size})",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PsColors.TextMuted,
                        letterSpacing = 0.6.sp
                    )
                    if (history.isNotEmpty()) {
                        TextButton(onClick = onClearHistory, contentPadding = PaddingValues(0.dp)) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clear", fontSize = 12.sp)
                        }
                    }
                }
            }

            if (history.isEmpty()) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = PsColors.CardWhite),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, PsColors.Border),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "No scans yet. Share any policy link from Chrome/Play Store, enable the Floating Pill, or tap 'Demo Loan App' above.",
                            fontSize = 12.5.sp,
                            color = PsColors.TextMuted,
                            lineHeight = 18.sp,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            } else {
                items(history, key = { it.id }) { record ->
                    HistoryCard(record = record, onClick = { onHistoryClick(record) })
                }
            }

            item { Spacer(Modifier.height(12.dp)) }
        }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onEnableClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(if (enabled) PsColors.SafeBg else Color(0xFFF8FAFC))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(if (enabled) PsColors.Safe.copy(alpha = 0.16f) else PsColors.IndigoSoft),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (enabled) Icons.Default.CheckCircle else icon,
                    contentDescription = null,
                    tint = if (enabled) PsColors.SafeDark else PsColors.Indigo,
                    modifier = Modifier.size(19.dp)
                )
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = PsColors.TextPrimary)
                Text(subtitle, fontSize = 11.sp, color = PsColors.TextSecondary, lineHeight = 15.sp)
            }
        }
        Spacer(Modifier.width(8.dp))
        if (enabled) {
            Text("ON", fontSize = 11.sp, fontWeight = FontWeight.ExtraBold, color = PsColors.SafeDark)
        } else {
            Button(
                onClick = onEnableClick,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PsColors.Obsidian)
            ) {
                Text("Enable", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ModeTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = PsColors.CardWhite),
        shape = RoundedCornerShape(15.dp),
        border = BorderStroke(1.dp, PsColors.Border)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(10.dp))
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = PsColors.TextPrimary)
            Text(subtitle, fontSize = 11.5.sp, color = PsColors.TextMuted)
        }
    }
}

@Composable
private fun HistoryCard(record: ScanRecord, onClick: () -> Unit) {
    val bg = when (record.level) {
        RiskLevel.SAFE -> PsColors.SafeBg
        RiskLevel.CAUTION -> PsColors.CautionBg
        RiskLevel.DANGEROUS -> PsColors.DangerBg
    }
    val fg = when (record.level) {
        RiskLevel.SAFE -> PsColors.SafeDark
        RiskLevel.CAUTION -> PsColors.CautionDark
        RiskLevel.DANGEROUS -> PsColors.DangerDark
    }
    val dateStr = SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(record.timestamp))
    val diffTxt = if (record.previousScore != null && record.previousScore != record.score) {
        " · was ${record.previousScore}"
    } else ""

    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = PsColors.CardWhite),
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, PsColors.Border)
    ) {
        Row(
            modifier = Modifier.padding(13.dp).fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f).padding(end = 10.dp)) {
                Text(
                    record.label,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = PsColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "${record.contextLabel} · $dateStr$diffTxt",
                    fontSize = 11.sp,
                    color = PsColors.TextMuted
                )
            }
            Surface(color = bg, shape = RoundedCornerShape(999.dp)) {
                Text(
                    "${record.score}/100",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = fg,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
