package com.policysafeguard.mobile.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.policysafeguard.mobile.engine.ContextProfiler
import com.policysafeguard.mobile.engine.RiskEngine
import com.policysafeguard.mobile.model.AiSummaryResult
import com.policysafeguard.mobile.model.GroupedClause
import com.policysafeguard.mobile.model.QaMessage
import com.policysafeguard.mobile.model.RiskLevel
import com.policysafeguard.mobile.model.RiskReport
import com.policysafeguard.mobile.model.Severity
import com.policysafeguard.mobile.ui.components.ScoreRing
import com.policysafeguard.mobile.ui.theme.PsColors

@Composable
fun ReportScreen(
    report: RiskReport,
    previousScore: Int?,
    activeTab: Int,
    aiSummary: AiSummaryResult?,
    aiLoading: Boolean,
    qaMessages: List<QaMessage>,
    qaLoading: Boolean,
    onBack: () -> Unit,
    onTabSelected: (Int) -> Unit,
    onContextChanged: (String) -> Unit,
    onGenerateAi: () -> Unit,
    onAskQuestion: (String) -> Unit,
    onShareCard: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val groups = remember(report.matches) { RiskEngine.groupMatches(report.matches) }
    val passed = report.complianceChecks.count { it.present }
    val tabs = listOf(
        "Overview",
        "Clauses (${groups.size})",
        "AI Lawyer",
        "Ask",
        "Checklist ($passed/${report.complianceChecks.size})"
    )

    Column(modifier = Modifier.fillMaxSize().background(PsColors.SurfaceBg)) {
        // Obsidian Header with proper status bar inset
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
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    report.sourceLabel,
                    color = Color.White,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    "Policy Safeguard · ${report.contextLabel}",
                    color = PsColors.IndigoMuted,
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(
                onClick = onShareCard,
                modifier = Modifier
                    .padding(end = 6.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.White.copy(alpha = 0.12f))
            ) {
                Icon(Icons.Default.Share, contentDescription = "Share PNG Report Card", tint = Color.White)
            }
        }

        // 5-Tab Bar
        ScrollableTabRow(
            selectedTabIndex = activeTab,
            containerColor = Color.White,
            contentColor = PsColors.Indigo,
            edgePadding = 8.dp
        ) {
            tabs.forEachIndexed { idx, title ->
                Tab(
                    selected = activeTab == idx,
                    onClick = { onTabSelected(idx) },
                    text = {
                        Text(
                            title,
                            fontSize = 12.5.sp,
                            fontWeight = if (activeTab == idx) FontWeight.Bold else FontWeight.Medium,
                            color = if (activeTab == idx) PsColors.Indigo else PsColors.TextMuted
                        )
                    }
                )
            }
        }

        when (activeTab) {
            0 -> OverviewTab(
                report = report,
                groups = groups,
                previousScore = previousScore,
                onContextChanged = onContextChanged,
                onOpenClauses = { onTabSelected(1) },
                onOpenAi = {
                    onTabSelected(2)
                    if (aiSummary == null && !aiLoading) onGenerateAi()
                },
                onOpenAsk = { onTabSelected(3) },
                onShareCard = onShareCard
            )
            1 -> ClausesTab(groups = groups)
            2 -> AiLawyerTab(
                report = report,
                aiSummary = aiSummary,
                aiLoading = aiLoading,
                onGenerate = onGenerateAi,
                onOpenSettings = onOpenSettings
            )
            3 -> AskTab(
                messages = qaMessages,
                loading = qaLoading,
                onAsk = onAskQuestion
            )
            4 -> ChecklistTab(report = report)
        }
    }
}

@Composable
private fun OverviewTab(
    report: RiskReport,
    groups: List<GroupedClause>,
    previousScore: Int?,
    onContextChanged: (String) -> Unit,
    onOpenClauses: () -> Unit,
    onOpenAi: () -> Unit,
    onOpenAsk: () -> Unit,
    onShareCard: () -> Unit
) {
    var dropdownOpen by remember { mutableStateOf(false) }
    val levelBg = when (report.riskLevel) {
        RiskLevel.SAFE -> PsColors.SafeBg
        RiskLevel.CAUTION -> PsColors.CautionBg
        RiskLevel.DANGEROUS -> PsColors.DangerBg
    }
    val levelFg = when (report.riskLevel) {
        RiskLevel.SAFE -> PsColors.SafeDark
        RiskLevel.CAUTION -> PsColors.CautionDark
        RiskLevel.DANGEROUS -> PsColors.DangerDark
    }
    val topAccent = when (report.riskLevel) {
        RiskLevel.SAFE -> PsColors.Safe
        RiskLevel.CAUTION -> PsColors.Caution
        RiskLevel.DANGEROUS -> PsColors.Danger
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        if (previousScore != null && previousScore != report.overallRiskScore) {
            val diff = report.overallRiskScore - previousScore
            item {
                Surface(
                    color = if (diff > 0) PsColors.DangerBg else PsColors.SafeBg,
                    border = BorderStroke(1.dp, if (diff > 0) PsColors.DangerBorder else PsColors.SafeBorder),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        "Changed since last scan: $previousScore → ${report.overallRiskScore} (${if (diff > 0) "+" else ""}$diff pts)",
                        color = if (diff > 0) PsColors.DangerDark else PsColors.SafeDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        if (report.policyWarning.isNotBlank()) {
            item {
                Surface(
                    color = PsColors.CautionBg,
                    border = BorderStroke(1.dp, PsColors.CautionBorder),
                    shape = RoundedCornerShape(11.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(report.policyWarning, color = PsColors.CautionDark, fontSize = 12.sp, modifier = Modifier.padding(12.dp))
                }
            }
        }

        // Hero Score Card
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, PsColors.Border)
            ) {
                Column {
                    Box(modifier = Modifier.fillMaxWidth().height(5.dp).background(topAccent))
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            ScoreRing(score = report.overallRiskScore, level = report.riskLevel)
                            Spacer(Modifier.width(16.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Surface(color = levelBg, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        report.riskLevel.label.uppercase(),
                                        color = levelFg,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    when (report.riskLevel) {
                                        RiskLevel.SAFE -> "Looks Safe"
                                        RiskLevel.CAUTION -> "Caution Advised"
                                        RiskLevel.DANGEROUS -> "High Risk Detected"
                                    },
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PsColors.TextPrimary
                                )
                                Text(
                                    "${report.wordCount} words · ${report.negatedClausesSkipped} safe negations filtered",
                                    fontSize = 11.5.sp,
                                    color = PsColors.TextMuted
                                )
                            }
                        }

                        Spacer(Modifier.height(14.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            StatTile("${report.severityCounts.red}", "Critical", PsColors.DangerBg, PsColors.DangerBorder, PsColors.DangerDark, Modifier.weight(1f))
                            StatTile("${report.severityCounts.yellow}", "Warning", PsColors.CautionBg, PsColors.CautionBorder, PsColors.CautionDark, Modifier.weight(1f))
                            StatTile("${report.severityCounts.green}", "Info", PsColors.SafeBg, PsColors.SafeBorder, PsColors.SafeDark, Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // App Context Dropdown Switcher
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(13.dp),
                border = BorderStroke(1.dp, PsColors.Border)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("App Context", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PsColors.TextSecondary)
                    Box {
                        OutlinedButton(onClick = { dropdownOpen = true }, shape = RoundedCornerShape(9.dp)) {
                            Text(report.contextLabel, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Icon(Icons.Default.ExpandMore, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                        DropdownMenu(expanded = dropdownOpen, onDismissRequest = { dropdownOpen = false }) {
                            ContextProfiler.allOptions().forEach { profile ->
                                DropdownMenuItem(
                                    text = { Text(profile.displayName, fontSize = 13.sp) },
                                    onClick = {
                                        dropdownOpen = false
                                        onContextChanged(profile.key)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Actions
        item {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(
                    onClick = onOpenAi,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PsColors.Indigo)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("AI Summary", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onOpenAsk,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(11.dp)
                ) {
                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Ask Policy", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onShareCard,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(11.dp)
            ) {
                Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share Visual Report Card (PNG)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Key Findings Preview
        if (groups.isNotEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, PsColors.Border)
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Key Findings", fontSize = 13.5.sp, fontWeight = FontWeight.Bold)
                            Text(
                                "View all ${groups.size}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = PsColors.Indigo,
                                modifier = Modifier.clickable(onClick = onOpenClauses)
                            )
                        }
                        groups.take(4).forEach { g ->
                            val dotColor = when (g.severity) {
                                Severity.RED -> PsColors.Danger
                                Severity.YELLOW -> PsColors.Caution
                                Severity.GREEN -> PsColors.Safe
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenClauses)
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(Modifier.size(9.dp).clip(CircleShape).background(dotColor))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(g.category, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = PsColors.TextPrimary)
                                    Text("${g.snippets.size} excerpt(s) · ${g.severity.label}", fontSize = 11.sp, color = PsColors.TextMuted)
                                }
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = PsColors.TextMuted, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatTile(value: String, label: String, bg: Color, bd: Color, fg: Color, modifier: Modifier) {
    Surface(
        color = bg,
        border = BorderStroke(1.dp, bd),
        shape = RoundedCornerShape(10.dp),
        modifier = modifier
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(vertical = 10.dp)) {
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = fg)
            Text(label, fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = fg)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ClausesTab(groups: List<GroupedClause>) {
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<Severity?>(null) }

    val filtered = remember(groups, query, filter) {
        groups.filter { g ->
            (filter == null || g.severity == filter) &&
                (query.isBlank() || g.category.contains(query, true) || g.descriptions.any { it.contains(query, true) })
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxSize().navigationBarsPadding()
    ) {
        item {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Filter clauses…", fontSize = 13.sp) },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(selected = filter == null, onClick = { filter = null }, label = { Text("All (${groups.size})") })
                FilterChip(selected = filter == Severity.RED, onClick = { filter = Severity.RED }, label = { Text("Critical") })
                FilterChip(selected = filter == Severity.YELLOW, onClick = { filter = Severity.YELLOW }, label = { Text("Warning") })
                FilterChip(selected = filter == Severity.GREEN, onClick = { filter = Severity.GREEN }, label = { Text("Info") })
            }
        }

        if (filtered.isEmpty()) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("No matching clauses.", modifier = Modifier.padding(20.dp), color = PsColors.TextMuted)
                }
            }
        } else {
            items(filtered, key = { it.category }) { g ->
                ClauseCard(group = g)
            }
        }
    }
}

@Composable
private fun ClauseCard(group: GroupedClause) {
    var expanded by remember { mutableStateOf(group.severity == Severity.RED) }
    val stripe = when (group.severity) {
        Severity.RED -> PsColors.Danger
        Severity.YELLOW -> PsColors.Caution
        Severity.GREEN -> PsColors.Safe
    }
    val badgeBg = when (group.severity) {
        Severity.RED -> PsColors.DangerBg
        Severity.YELLOW -> PsColors.CautionBg
        Severity.GREEN -> PsColors.SafeBg
    }
    val badgeFg = when (group.severity) {
        Severity.RED -> PsColors.DangerDark
        Severity.YELLOW -> PsColors.CautionDark
        Severity.GREEN -> PsColors.SafeDark
    }

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.White),
        shape = RoundedCornerShape(13.dp),
        border = BorderStroke(1.dp, PsColors.Border)
    ) {
        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
            Box(modifier = Modifier.width(5.dp).fillMaxHeight().background(stripe))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { expanded = !expanded }
                        .padding(horizontal = 13.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(group.category, fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = PsColors.TextPrimary)
                        Text("${group.snippets.size} excerpt(s)", fontSize = 11.sp, color = PsColors.TextMuted)
                    }
                    Surface(color = badgeBg, shape = RoundedCornerShape(999.dp)) {
                        Text(
                            group.severity.label.uppercase(),
                            color = badgeFg,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        tint = PsColors.TextMuted
                    )
                }

                AnimatedVisibility(visible = expanded) {
                    Column(modifier = Modifier.padding(start = 13.dp, end = 13.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (group.contextNote.isNotEmpty()) {
                            Surface(
                                color = PsColors.IndigoSoft,
                                border = BorderStroke(1.dp, PsColors.IndigoBorder),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    "${if (group.wasAdjusted) "Adjusted:" else "Context:"} ${group.contextNote}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF3730A3),
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                        group.descriptions.forEach { d ->
                            Text(d, fontSize = 12.5.sp, color = PsColors.TextSecondary, lineHeight = 18.sp)
                        }
                        Surface(color = badgeBg, shape = RoundedCornerShape(9.dp), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text("RECOMMENDATION", fontSize = 9.5.sp, fontWeight = FontWeight.ExtraBold, color = badgeFg)
                                group.recommendations.forEach { r ->
                                    Text(r, fontSize = 11.5.sp, color = badgeFg, lineHeight = 16.sp)
                                }
                            }
                        }
                        val markBg = when (group.severity) {
                            Severity.RED -> Color(0xFFFEE2E2)
                            Severity.YELLOW -> Color(0xFFFEF3C7)
                            Severity.GREEN -> Color(0xFFD1FAE5)
                        }
                        val markFg = when (group.severity) {
                            Severity.RED -> Color(0xFF991B1B)
                            Severity.YELLOW -> Color(0xFF92400E)
                            Severity.GREEN -> Color(0xFF065F46)
                        }
                        group.snippets.forEach { (ctx, matched) ->
                            val highlighted = remember(ctx, matched, group.severity) {
                                buildAnnotatedString {
                                    append(ctx)
                                    val idx = if (matched.isNotBlank()) ctx.indexOf(matched, ignoreCase = true) else -1
                                    if (idx >= 0) {
                                        addStyle(
                                            SpanStyle(
                                                background = markBg,
                                                color = markFg,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            idx,
                                            (idx + matched.length).coerceAtMost(ctx.length)
                                        )
                                    }
                                }
                            }
                            Surface(
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, PsColors.Border),
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(highlighted, fontSize = 12.sp, color = PsColors.TextSecondary, lineHeight = 18.sp, modifier = Modifier.padding(11.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiLawyerTab(
    report: RiskReport,
    aiSummary: AiSummaryResult?,
    aiLoading: Boolean,
    onGenerate: () -> Unit,
    onOpenSettings: () -> Unit
) {
    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxSize().navigationBarsPadding()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = PsColors.IndigoSoft),
                shape = RoundedCornerShape(15.dp),
                border = BorderStroke(1.dp, PsColors.IndigoBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = PsColors.Indigo)
                        Spacer(Modifier.width(7.dp))
                        Text("Hybrid AI Policy Lawyer", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = PsColors.DeepIndigo)
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Cross-checks all ${report.totalMatches} rule findings with the ${report.contextLabel} context. Uses Gemini → Backend → On-Device fallback automatically.",
                        fontSize = 12.sp,
                        color = Color(0xFF3730A3),
                        lineHeight = 17.sp
                    )
                    Spacer(Modifier.height(12.dp))
                    Button(
                        onClick = onGenerate,
                        enabled = !aiLoading,
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PsColors.Indigo)
                    ) {
                        if (aiLoading) {
                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Analyzing…")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(if (aiSummary == null) "Generate Summary" else "Regenerate Summary", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (aiSummary != null) {
            item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    shape = RoundedCornerShape(15.dp),
                    border = BorderStroke(1.dp, PsColors.Border)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val sourceLabel = when (aiSummary.source) {
                            "gemini" -> "GEMINI AI · ${aiSummary.model}"
                            "backend" -> "FASTAPI BACKEND AI"
                            else -> "ON-DEVICE MODE (OFFLINE)"
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(color = PsColors.IndigoSoft, shape = RoundedCornerShape(999.dp)) {
                                Text(
                                    sourceLabel,
                                    color = PsColors.Indigo,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                )
                            }
                            if (aiSummary.verdict in setOf("safe", "caution", "dangerous")) {
                                val vBg = when (aiSummary.verdict) {
                                    "safe" -> PsColors.SafeBg
                                    "caution" -> PsColors.CautionBg
                                    else -> PsColors.DangerBg
                                }
                                val vFg = when (aiSummary.verdict) {
                                    "safe" -> PsColors.SafeDark
                                    "caution" -> PsColors.CautionDark
                                    else -> PsColors.DangerDark
                                }
                                Surface(color = vBg, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        aiSummary.verdict.uppercase(),
                                        color = vFg,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                        Text(aiSummary.summary, fontSize = 13.5.sp, color = PsColors.TextPrimary, lineHeight = 20.sp)

                        BulletSection("TOP RED FLAGS", aiSummary.topRedFlags, PsColors.DangerBg, PsColors.DangerDark)
                        BulletSection("MISSING PROTECTIONS", aiSummary.missingProtections, PsColors.CautionBg, PsColors.CautionDark)
                        BulletSection("GOOD SIGNS", aiSummary.goodSigns, PsColors.SafeBg, PsColors.SafeDark)

                        if (aiSummary.source == "on-device" && !aiSummary.error.isNullOrBlank()) {
                            Surface(
                                color = PsColors.CautionBg,
                                border = BorderStroke(1.dp, PsColors.CautionBorder),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(11.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Text(
                                        "Offline fallback reason: ${aiSummary.error}",
                                        fontSize = 11.5.sp,
                                        color = PsColors.CautionDark,
                                        lineHeight = 16.sp
                                    )
                                    OutlinedButton(
                                        onClick = onOpenSettings,
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
                                    ) {
                                        Text("Configure AI in Settings", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BulletSection(title: String, items: List<String>, bg: Color, fg: Color) {
    if (items.isEmpty()) return
    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text(title, fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, color = PsColors.TextMuted)
        items.forEach { item ->
            Surface(color = bg, shape = RoundedCornerShape(8.dp), modifier = Modifier.fillMaxWidth()) {
                Text(item, fontSize = 12.sp, color = fg, modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AskTab(
    messages: List<QaMessage>,
    loading: Boolean,
    onAsk: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }
    val suggestions = listOf(
        "Can they sell my data?",
        "How do I delete my account?",
        "Are there auto-debit or hidden fees?",
        "Can they contact my family?"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            suggestions.forEach { s ->
                FilterChip(
                    selected = false,
                    onClick = { onAsk(s) },
                    label = { Text(s, fontSize = 11.5.sp) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(9.dp)
        ) {
            if (messages.isEmpty()) {
                item {
                    Surface(
                        color = Color.White,
                        border = BorderStroke(1.dp, PsColors.Border),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "Ask anything about this policy. Works via Gemini API, optional FastAPI backend, or offline keyword retrieval.",
                            fontSize = 12.5.sp,
                            color = PsColors.TextSecondary,
                            modifier = Modifier.padding(13.dp)
                        )
                    }
                }
            }
            items(messages) { msg ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = if (msg.isUser) Arrangement.End else Arrangement.Start
                ) {
                    Surface(
                        color = if (msg.isUser) PsColors.Obsidian else Color.White,
                        border = if (msg.isUser) null else BorderStroke(1.dp, PsColors.Border),
                        shape = RoundedCornerShape(13.dp),
                        modifier = Modifier.widthIn(max = 310.dp)
                    ) {
                        Column(modifier = Modifier.padding(11.dp)) {
                            Text(
                                msg.text,
                                fontSize = 12.5.sp,
                                color = if (msg.isUser) Color.White else PsColors.TextPrimary,
                                lineHeight = 18.sp
                            )
                            if (!msg.isUser && msg.source.isNotBlank()) {
                                Text(
                                    msg.source.uppercase(),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PsColors.TextMuted,
                                    modifier = Modifier.padding(top = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
            if (loading) {
                item {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(4.dp)) {
                        CircularProgressIndicator(strokeWidth = 2.dp, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Checking policy…", fontSize = 12.sp, color = PsColors.TextMuted)
                    }
                }
            }
        }

        Spacer(Modifier.height(10.dp))
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Ask about these terms…", fontSize = 12.5.sp) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(8.dp))
            Button(
                onClick = {
                    if (input.isNotBlank()) {
                        onAsk(input)
                        input = ""
                    }
                },
                enabled = !loading && input.isNotBlank(),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PsColors.Indigo),
                modifier = Modifier.height(52.dp)
            ) {
                Text("Ask", fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun ChecklistTab(report: RiskReport) {
    val checks = report.complianceChecks
    val passed = checks.count { it.present }
    val pct = if (checks.isNotEmpty()) passed.toFloat() / checks.size else 0f

    LazyColumn(
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(11.dp),
        modifier = Modifier.fillMaxSize().navigationBarsPadding()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, PsColors.Border)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Column {
                            Text("Privacy Protections", fontSize = 15.sp, fontWeight = FontWeight.ExtraBold)
                            Text("$passed of ${checks.size} GDPR / CCPA / DPDPA signals found", fontSize = 12.sp, color = PsColors.TextMuted)
                        }
                        Text(
                            "${(pct * 100).toInt()}%",
                            fontSize = 22.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = if (pct >= 0.65f) PsColors.SafeDark else PsColors.CautionDark
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    LinearProgressIndicator(
                        progress = { pct },
                        color = if (pct >= 0.65f) PsColors.Safe else PsColors.Caution,
                        trackColor = PsColors.Border,
                        modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(99.dp))
                    )
                }
            }
        }

        items(checks, key = { it.checkId }) { c ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, if (c.present) PsColors.SafeBorder else PsColors.CautionBorder)
            ) {
                Row(modifier = Modifier.padding(13.dp), verticalAlignment = Alignment.Top) {
                    Icon(
                        if (c.present) Icons.Default.CheckCircle else Icons.Default.WarningAmber,
                        contentDescription = null,
                        tint = if (c.present) PsColors.Safe else PsColors.Caution,
                        modifier = Modifier.size(20.dp).padding(top = 1.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text("${c.title}  ·  ${c.regulation}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PsColors.TextPrimary)
                        Text(
                            if (c.present && c.evidence.isNotBlank()) "Detected: \"${c.evidence}\"" else c.description,
                            fontSize = 11.5.sp,
                            color = PsColors.TextSecondary,
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }
    }
}
