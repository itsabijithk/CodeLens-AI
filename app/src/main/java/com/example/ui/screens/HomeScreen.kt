package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.Analysis
import com.example.data.Project
import com.example.data.UiState
import com.example.data.UsageRecord
import com.example.data.UserProfile
import com.example.ui.components.AnalysisDetailSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalEmerald

@Composable
fun HomeScreen(
    profileState: UiState<UserProfile?>,
    projectsState: UiState<List<Project>>,
    analysesState: UiState<List<Analysis>>,
    usageState: UiState<UsageRecord?>,
    onOpenAnalysisMode: (String) -> Unit,
    onOpenDebugFlowMode: (String) -> Unit,
    onOpenTutorPracticeMode: (String) -> Unit,
    onHandoffToStudio: (code: String, lang: String, mode: String) -> Unit,
    onHandoffToDebug: (code: String, lang: String) -> Unit,
    onHandoffToFlowchart: (code: String, lang: String) -> Unit,
    onAskTutor: (prompt: String) -> Unit,
    onSaveProject: (title: String, desc: String, lang: String, code: String, tagsRaw: String) -> Unit,
    onDeleteAnalysis: (String) -> Unit
) {
    val profile = (profileState as? UiState.Success)?.data
    val projects = (projectsState as? UiState.Success)?.data.orEmpty()
    val analyses = (analysesState as? UiState.Success)?.data.orEmpty()
    val usage = (usageState as? UiState.Success)?.data
    val quotaLimit = profile?.dailyQuotaLimit ?: usage?.dailyLimit ?: 50L
    val usedCount = usage?.requestCount ?: 0L
    val progress = (usedCount.toFloat() / quotaLimit.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

    var selectedAnalysis by remember { mutableStateOf<Analysis?>(null) }

    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val bgColor = MaterialTheme.colorScheme.background

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_hero_codelens_1798556074312)
    } else null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item { Spacer(Modifier.height(4.dp)) }

        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 7.5f)
                    .clip(RoundedCornerShape(18.dp))
            ) {
                AsyncImage(
                    model = R.drawable.img_hero_codelens_1798556074312,
                    contentDescription = "CodeLens AI workspace banner",
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                listOf(bgColor.copy(alpha = 0.94f), bgColor.copy(alpha = 0.45f))
                            )
                        )
                )
                Column(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(18.dp)
                ) {
                    StatusPill("Synced Ecosystem", SignalEmerald)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "Welcome, ${profile?.displayName?.substringBefore(" ") ?: "Developer"}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = "One Firebase account across Android & Web",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // KPI & Quota row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KpiCard("Projects", projects.size.toString(), primary, Modifier.weight(1f))
                KpiCard("Analyses", analyses.size.toString(), secondary, Modifier.weight(1f))
                KpiCard("Daily AI", "$usedCount/$quotaLimit", SignalAmber, Modifier.weight(1f))
            }
        }

        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Today's AI Quota", style = MaterialTheme.typography.titleSmall)
                        Text(
                            "${(quotaLimit - usedCount).coerceAtLeast(0L)} remaining",
                            style = MaterialTheme.typography.labelMedium,
                            color = primary
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(4.dp)),
                        color = if (progress > 0.85f) SignalAmber else primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                }
            }
        }

        item {
            SectionHeader(title = "AI Toolkit", subtitle = "All 7 modes + practice powered by Gemini")
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolTile("Analyze", "Code review & risks", Icons.Outlined.Code, primary, Modifier.weight(1f), "tool_analyze") {
                        onOpenAnalysisMode("analyze")
                    }
                    ToolTile("Explain", "Line-by-line guide", Icons.Outlined.MenuBook, secondary, Modifier.weight(1f), "tool_explain") {
                        onOpenAnalysisMode("explain")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolTile("Screenshot", "Photo Picker Lens", Icons.Outlined.CameraAlt, secondary, Modifier.weight(1f), "tool_screenshot") {
                        onOpenAnalysisMode("screenshot")
                    }
                    ToolTile("Convert", "Cross-language port", Icons.Outlined.SwapHoriz, SignalEmerald, Modifier.weight(1f), "tool_convert") {
                        onOpenAnalysisMode("convert")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolTile("Debug Lab", "Root-cause & fix", Icons.Outlined.BugReport, SignalAmber, Modifier.weight(1f), "tool_debug") {
                        onOpenDebugFlowMode("debug")
                    }
                    ToolTile("Flowcharts", "Visual control graph", Icons.Outlined.AccountTree, secondary, Modifier.weight(1f), "tool_flowchart") {
                        onOpenDebugFlowMode("flowchart")
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    ToolTile("AI Tutor", "Live code mentoring", Icons.Outlined.Forum, primary, Modifier.weight(1f), "tool_tutor") {
                        onOpenTutorPracticeMode("tutor")
                    }
                    ToolTile("Practice", "Graded challenges", Icons.Outlined.School, SignalEmerald, Modifier.weight(1f), "tool_practice") {
                        onOpenTutorPracticeMode("practice")
                    }
                }
            }
        }

        item {
            SectionHeader(title = "Recent Synced Analyses", subtitle = "Tap any item for full details, handoff, or delete")
        }

        if (analyses.isEmpty()) {
            item {
                EmptyStateCard(
                    title = "No analyses yet",
                    hint = "Open Lens Studio or capture a code screenshot to save your first synced analysis."
                )
            }
        } else {
            items(analyses.take(6), key = { it.id }) { item ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("analysis_card_${item.id}")
                        .clickable { selectedAnalysis = item },
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill(item.mode, primary)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    item.sourceLanguage,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = "Open analysis details",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = item.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "${item.issues.size} issues • ${item.complexity}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item { Spacer(Modifier.height(16.dp)) }
    }

    selectedAnalysis?.let { analysis ->
        AnalysisDetailSheet(
            analysis = analysis,
            onDismiss = { selectedAnalysis = null },
            onOpenInStudio = onHandoffToStudio,
            onOpenDebug = onHandoffToDebug,
            onOpenFlowchart = onHandoffToFlowchart,
            onAskTutor = onAskTutor,
            onSaveProject = onSaveProject,
            onDelete = { onDeleteAnalysis(analysis.id) }
        )
    }
}

@Composable
private fun KpiCard(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(4.dp))
            Text(
                value,
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                color = accent
            )
        }
    }
}

@Composable
private fun ToolTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    testTag: String,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .testTag(testTag)
            .clickable(onClick = onClick),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column {
                Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
