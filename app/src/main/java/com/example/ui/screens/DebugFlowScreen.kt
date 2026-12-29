package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CodeLensPrompts
import com.example.data.DebugResultPayload
import com.example.data.DebugSession
import com.example.data.Flowchart
import com.example.data.FlowchartResultPayload
import com.example.data.UiState
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.DebugSessionDetailSheet
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.FlowchartDetailSheet
import com.example.ui.components.FlowchartDiagram
import com.example.ui.components.LanguageDropdownButton
import com.example.ui.components.ModeChip
import com.example.ui.components.ResultHandoffBar
import com.example.ui.components.SaveProjectQuickDialog
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalEmerald

@Composable
fun DebugFlowScreen(
    selectedMode: String,
    onModeChange: (String) -> Unit,
    codeDraft: String,
    onCodeChange: (String) -> Unit,
    language: String,
    onLanguageChange: (String) -> Unit,
    debugResult: UiState<DebugResultPayload>,
    debugSessionsState: UiState<List<DebugSession>>,
    flowchartResult: UiState<FlowchartResultPayload>,
    flowchartsState: UiState<List<Flowchart>>,
    onRunDebug: (String, String, String) -> Unit,
    onResolveDebug: (String) -> Unit,
    onDeleteDebugSession: (String) -> Unit,
    onRunFlowchart: (String, String) -> Unit,
    onDeleteFlowchart: (String) -> Unit,
    onSaveProject: (title: String, desc: String, lang: String, code: String, tagsRaw: String) -> Unit,
    onOpenInStudio: (code: String, lang: String) -> Unit,
    onAskTutor: (prompt: String) -> Unit
) {
    var errorMessage by remember { mutableStateOf("") }
    var selectedDebugSession by remember { mutableStateOf<DebugSession?>(null) }
    var selectedFlowchart by remember { mutableStateOf<Flowchart?>(null) }
    var quickSavePayload by remember { mutableStateOf<Triple<String, String, String>?>(null) } // title, desc, code

    val debugSessions = (debugSessionsState as? UiState.Success)?.data.orEmpty()
    val savedFlowcharts = (flowchartsState as? UiState.Success)?.data.orEmpty()
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(
            title = if (selectedMode == "debug") "Debug Lab" else "Flowchart Studio",
            subtitle = "Diagnose bugs or visualize control flow across devices"
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeChip("Debug Lab", selectedMode == "debug", { onModeChange("debug") }, "tab_debug_lab")
            ModeChip("Flowcharts", selectedMode == "flowchart", { onModeChange("flowchart") }, "tab_flowchart_studio")
        }

        LanguageDropdownButton(
            label = "Language",
            selected = language,
            options = CodeLensPrompts.SUPPORTED_LANGUAGES,
            onSelect = onLanguageChange,
            testTag = "debug_flow_language"
        )

        OutlinedTextField(
            value = codeDraft,
            onValueChange = onCodeChange,
            label = { Text(if (selectedMode == "debug") "Code with bug" else "Source code for flowchart") },
            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
            modifier = Modifier
                .fillMaxWidth()
                .height(180.dp)
                .testTag("debug_flow_code_input"),
            shape = RoundedCornerShape(14.dp)
        )

        if (selectedMode == "debug") {
            OutlinedTextField(
                value = errorMessage,
                onValueChange = { errorMessage = it },
                label = { Text("Stack trace or error symptom (optional)") },
                modifier = Modifier.fillMaxWidth().testTag("debug_error_input"),
                maxLines = 3,
                shape = RoundedCornerShape(12.dp)
            )

            val busy = debugResult is UiState.Loading
            Button(
                onClick = { onRunDebug(language, codeDraft, errorMessage) },
                enabled = !busy && codeDraft.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("run_debug_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Diagnosing...")
                } else {
                    Icon(Icons.Outlined.BugReport, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Run Debug Analysis")
                }
            }

            when (debugResult) {
                is UiState.Error -> ErrorBanner(debugResult.message)
                is UiState.Success -> {
                    val res = debugResult.data
                    val targetCode = res.fixedCode.ifBlank { codeDraft }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StatusPill("Root Cause • ${res.modelUsed}", SignalAmber)
                            Text(res.rootCause, style = MaterialTheme.typography.bodyMedium)
                            ResultHandoffBar(
                                onSaveProject = { quickSavePayload = Triple("$language Bug Fix", res.rootCause, targetCode) },
                                onOpenStudio = { onOpenInStudio(targetCode, language) },
                                onOpenFlowchart = {
                                    onCodeChange(targetCode)
                                    onModeChange("flowchart")
                                },
                                onAskTutor = {
                                    onAskTutor("Explain this $language bug fix:\n${res.rootCause}\n\n```$language\n${targetCode.take(1200)}\n```")
                                }
                            )
                            Text("Fix Steps", style = MaterialTheme.typography.titleSmall, color = SignalEmerald)
                            res.steps.forEachIndexed { i, step ->
                                Text("${i + 1}. $step", style = MaterialTheme.typography.bodySmall)
                            }
                            CodeBlockCard("Corrected Code", res.fixedCode)
                        }
                    }
                }
                else -> Unit
            }

            SectionHeader("Debug History", "${debugSessions.size} synced sessions • Tap to inspect")
            if (debugSessions.isEmpty()) {
                EmptyStateCard("No debug sessions yet", "Diagnose a snippet above to save root causes and fixes.")
            } else {
                debugSessions.take(8).forEach { session ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("debug_card_${session.id}")
                            .clickable { selectedDebugSession = session },
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatusPill(
                                    session.status,
                                    if (session.status == "resolved") SignalEmerald else SignalAmber
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(session.language, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Icon(
                                        Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                        contentDescription = "Open debug session",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Text(session.rootCause, style = MaterialTheme.typography.bodySmall, maxLines = 3)
                            if (session.status == "open") {
                                OutlinedButton(
                                    onClick = { onResolveDebug(session.id) },
                                    modifier = Modifier.testTag("resolve_debug_${session.id}")
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Mark Resolved")
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val busy = flowchartResult is UiState.Loading
            Button(
                onClick = { onRunFlowchart(language, codeDraft) },
                enabled = !busy && codeDraft.isNotBlank(),
                modifier = Modifier.fillMaxWidth().height(50.dp).testTag("run_flowchart_button"),
                shape = RoundedCornerShape(14.dp)
            ) {
                if (busy) {
                    CircularProgressIndicator(Modifier.size(20.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text("Generating graph...")
                } else {
                    Icon(Icons.Outlined.AccountTree, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Generate Flowchart")
                }
            }

            when (flowchartResult) {
                is UiState.Error -> ErrorBanner(flowchartResult.message)
                is UiState.Success -> {
                    Text(flowchartResult.data.title, style = MaterialTheme.typography.titleMedium)
                    ResultHandoffBar(
                        onSaveProject = if (codeDraft.isNotBlank()) ({ quickSavePayload = Triple(flowchartResult.data.title, "Flowchart source code", codeDraft) }) else null,
                        onOpenStudio = if (codeDraft.isNotBlank()) ({ onOpenInStudio(codeDraft, language) }) else null,
                        onOpenDebug = { onModeChange("debug") },
                        onAskTutor = {
                            onAskTutor("Explain the control flow of \"${flowchartResult.data.title}\" ($language):\n\n```$language\n${codeDraft.take(1200)}\n```")
                        }
                    )
                    FlowchartDiagram(flowchartResult.data.nodes, flowchartResult.data.edges)
                }
                else -> Unit
            }

            SectionHeader("Saved Flowcharts", "${savedFlowcharts.size} synced diagrams • Tap to inspect")
            if (savedFlowcharts.isEmpty()) {
                EmptyStateCard("No flowcharts yet", "Generate a flowchart from code above to view it on both Android and Web.")
            } else {
                savedFlowcharts.take(6).forEach { fc ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("flowchart_card_${fc.id}")
                            .clickable { selectedFlowchart = fc },
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(fc.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                StatusPill("${fc.nodes.size} nodes", primary)
                                Icon(
                                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = "Open flowchart details",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            FlowchartDiagram(fc.nodes, fc.edges)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    selectedDebugSession?.let { session ->
        DebugSessionDetailSheet(
            session = session,
            onDismiss = { selectedDebugSession = null },
            onResolve = { onResolveDebug(session.id) },
            onOpenInStudio = onOpenInStudio,
            onOpenFlowchart = { code, lang ->
                onCodeChange(code)
                onLanguageChange(lang)
                onModeChange("flowchart")
            },
            onAskTutor = onAskTutor,
            onSaveProject = onSaveProject,
            onDelete = { onDeleteDebugSession(session.id) }
        )
    }

    selectedFlowchart?.let { fc ->
        FlowchartDetailSheet(
            flowchart = fc,
            onDismiss = { selectedFlowchart = null },
            onOpenInStudio = onOpenInStudio,
            onOpenDebug = { code, lang ->
                onCodeChange(code)
                onLanguageChange(lang)
                onModeChange("debug")
            },
            onAskTutor = onAskTutor,
            onSaveProject = onSaveProject,
            onDelete = { onDeleteFlowchart(fc.id) }
        )
    }

    quickSavePayload?.let { (title, desc, code) ->
        SaveProjectQuickDialog(
            defaultTitle = title,
            defaultDescription = desc,
            defaultLanguage = language,
            codeSnippet = code,
            defaultTags = selectedMode,
            onDismiss = { quickSavePayload = null },
            onSave = { t, d, l, c, tags ->
                onSaveProject(t, d, l, c, tags)
                quickSavePayload = null
            }
        )
    }
}
