package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountTree
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.Analysis
import com.example.data.CodeLensPrompts
import com.example.data.DebugSession
import com.example.data.Flowchart
import com.example.data.PracticeSession
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalCoral
import com.example.ui.theme.SignalEmerald
import java.text.SimpleDateFormat
import java.util.Locale

private fun formatTimestamp(seconds: Long?): String {
    if (seconds == null || seconds <= 0L) return "Synced just now"
    return SimpleDateFormat("MMM d, HH:mm", Locale.getDefault()).format(seconds * 1000L)
}

@Composable
fun ResultHandoffBar(
    onSaveProject: (() -> Unit)? = null,
    onOpenStudio: (() -> Unit)? = null,
    onOpenDebug: (() -> Unit)? = null,
    onOpenFlowchart: (() -> Unit)? = null,
    onAskTutor: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        onSaveProject?.let {
            HandoffChip("Save Project", Icons.Outlined.BookmarkAdd, "handoff_save_project", it)
        }
        onOpenStudio?.let {
            HandoffChip("Studio", Icons.Outlined.AutoAwesome, "handoff_open_studio", it)
        }
        onOpenDebug?.let {
            HandoffChip("Debug", Icons.Outlined.BugReport, "handoff_open_debug", it)
        }
        onOpenFlowchart?.let {
            HandoffChip("Flowchart", Icons.Outlined.AccountTree, "handoff_open_flowchart", it)
        }
        onAskTutor?.let {
            HandoffChip("Ask Tutor", Icons.Outlined.Forum, "handoff_ask_tutor", it)
        }
    }
}

@Composable
private fun HandoffChip(
    label: String,
    icon: ImageVector,
    testTag: String,
    onClick: () -> Unit
) {
    AssistChip(
        onClick = onClick,
        label = { Text(label, style = MaterialTheme.typography.labelMedium) },
        leadingIcon = {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(16.dp),
                tint = MaterialTheme.colorScheme.primary
            )
        },
        modifier = Modifier.testTag(testTag)
    )
}

@Composable
fun ConfirmDeleteDialog(
    title: String,
    message: String,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SignalCoral,
                    contentColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.testTag("confirm_delete_button")
            ) {
                Text("Delete")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun SaveProjectQuickDialog(
    defaultTitle: String,
    defaultDescription: String,
    defaultLanguage: String,
    codeSnippet: String,
    defaultTags: String = "",
    onDismiss: () -> Unit,
    onSave: (title: String, desc: String, lang: String, code: String, tagsRaw: String) -> Unit
) {
    var title by remember { mutableStateOf(defaultTitle.take(100)) }
    var desc by remember { mutableStateOf(defaultDescription.take(400)) }
    var lang by remember { mutableStateOf(if (defaultLanguage in CodeLensPrompts.SUPPORTED_LANGUAGES) defaultLanguage else "Kotlin") }
    var tags by remember { mutableStateOf(defaultTags) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Save as Project") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Project title") },
                    modifier = Modifier.fillMaxWidth().testTag("quick_save_project_title")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Description") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                LanguageDropdownButton(
                    label = "Language",
                    selected = lang,
                    options = CodeLensPrompts.SUPPORTED_LANGUAGES,
                    onSelect = { lang = it },
                    testTag = "quick_save_project_lang"
                )
                OutlinedTextField(
                    value = tags,
                    onValueChange = { tags = it },
                    label = { Text("Tags (comma separated)") },
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "${codeSnippet.lines().size} lines of code will be saved.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title, desc, lang, codeSnippet, tags) },
                enabled = title.isNotBlank() && codeSnippet.isNotBlank(),
                modifier = Modifier.testTag("confirm_quick_save_project")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun DeleteAccountDialog(
    isBusy: Boolean,
    errorMessage: String?,
    onConfirmDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var acknowledged by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = { if (!isBusy) onDismiss() },
        title = { Text("Delete Account?") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    "This permanently deletes your Google-linked CodeLens AI profile, projects, analyses, debug sessions, flowcharts, practice history, and AI Tutor threads.",
                    style = MaterialTheme.typography.bodyMedium
                )
                Text(
                    "For abuse prevention, anonymous daily rate-limit counters are retained per quota policy. You may be asked to verify your Google account before deletion proceeds.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (!errorMessage.isNullOrBlank()) {
                    ErrorBanner(errorMessage)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Checkbox(
                        checked = acknowledged,
                        onCheckedChange = { acknowledged = it },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("delete_account_checkbox")
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "I understand this action cannot be undone.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmDelete,
                enabled = acknowledged && !isBusy,
                colors = ButtonDefaults.buttonColors(
                    containerColor = SignalCoral,
                    contentColor = MaterialTheme.colorScheme.surface
                ),
                modifier = Modifier.testTag("confirm_delete_account_button")
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        strokeWidth = 2.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Deleting…")
                } else {
                    Text("Delete Permanently")
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                enabled = !isBusy
            ) {
                Text("Cancel")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalysisDetailSheet(
    analysis: Analysis,
    onDismiss: () -> Unit,
    onOpenInStudio: (code: String, lang: String, mode: String) -> Unit,
    onOpenDebug: (code: String, lang: String) -> Unit,
    onOpenFlowchart: (code: String, lang: String) -> Unit,
    onAskTutor: (prompt: String) -> Unit,
    onSaveProject: (title: String, desc: String, lang: String, code: String, tags: String) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showConfirmDelete by remember { mutableStateOf(false) }
    var showQuickSave by remember { mutableStateOf(false) }
    val primaryCode = analysis.convertedCode?.takeIf { it.isNotBlank() } ?: analysis.inputCode
    val primaryLang = analysis.targetLanguage?.takeIf { it.isNotBlank() } ?: analysis.sourceLanguage

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(analysis.mode, MaterialTheme.colorScheme.primary)
                Text(
                    "${analysis.sourceLanguage}${analysis.targetLanguage?.let { " → $it" }.orEmpty()} • ${formatTimestamp(analysis.createdAt?.seconds)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (analysis.complexity.isNotBlank() || analysis.modelUsed.isNotBlank()) {
                Text(
                    "Complexity: ${analysis.complexity.ifBlank { "N/A" }} • Model: ${analysis.modelUsed.ifBlank { "Gemini" }}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text("Summary", style = MaterialTheme.typography.titleMedium)
            Text(analysis.summary, style = MaterialTheme.typography.bodyMedium)

            ResultHandoffBar(
                onSaveProject = { showQuickSave = true },
                onOpenStudio = {
                    onOpenInStudio(primaryCode, primaryLang, if (analysis.mode == "screenshot") "analyze" else analysis.mode)
                    onDismiss()
                },
                onOpenDebug = {
                    onOpenDebug(primaryCode, primaryLang)
                    onDismiss()
                },
                onOpenFlowchart = {
                    onOpenFlowchart(primaryCode, primaryLang)
                    onDismiss()
                },
                onAskTutor = {
                    onAskTutor("Help me understand this ${analysis.sourceLanguage} analysis:\n${analysis.summary}\n\n```${analysis.sourceLanguage}\n${primaryCode.take(1200)}\n```")
                    onDismiss()
                }
            )

            if (analysis.issues.isNotEmpty()) {
                Text("Issues Found (${analysis.issues.size})", style = MaterialTheme.typography.titleSmall, color = SignalAmber)
                analysis.issues.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            }

            if (analysis.suggestions.isNotEmpty()) {
                Text("Recommendations", style = MaterialTheme.typography.titleSmall, color = SignalEmerald)
                analysis.suggestions.forEach { Text("• $it", style = MaterialTheme.typography.bodySmall) }
            }

            if (!analysis.convertedCode.isNullOrBlank()) {
                CodeBlockCard("Converted (${analysis.targetLanguage ?: primaryLang})", analysis.convertedCode)
            }
            if (analysis.inputCode.isNotBlank()) {
                CodeBlockCard("Input Code (${analysis.sourceLanguage})", analysis.inputCode)
            }

            OutlinedButton(
                onClick = { showConfirmDelete = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalCoral),
                border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_analysis_sheet_button")
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Delete Analysis")
            }
        }
    }

    if (showConfirmDelete) {
        ConfirmDeleteDialog(
            title = "Delete analysis?",
            message = "This removes the analysis from your synced Android and Web history.",
            onConfirm = {
                showConfirmDelete = false
                onDelete()
                onDismiss()
            },
            onDismiss = { showConfirmDelete = false }
        )
    }

    if (showQuickSave) {
        SaveProjectQuickDialog(
            defaultTitle = "${analysis.sourceLanguage} ${analysis.mode.replaceFirstChar { it.uppercase() }}",
            defaultDescription = analysis.summary,
            defaultLanguage = primaryLang,
            codeSnippet = primaryCode,
            defaultTags = analysis.mode,
            onDismiss = { showQuickSave = false },
            onSave = { title, desc, lang, code, tags ->
                onSaveProject(title, desc, lang, code, tags)
                showQuickSave = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DebugSessionDetailSheet(
    session: DebugSession,
    onDismiss: () -> Unit,
    onResolve: () -> Unit,
    onOpenInStudio: (code: String, lang: String) -> Unit,
    onOpenFlowchart: (code: String, lang: String) -> Unit,
    onAskTutor: (prompt: String) -> Unit,
    onSaveProject: (title: String, desc: String, lang: String, code: String, tags: String) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showConfirmDelete by remember { mutableStateOf(false) }
    var showQuickSave by remember { mutableStateOf(false) }
    val targetCode = session.fixedCode.ifBlank { session.code }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(session.status, if (session.status == "resolved") SignalEmerald else SignalAmber)
                Text(
                    "${session.language} • ${formatTimestamp(session.updatedAt?.seconds)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (session.errorMessage.isNotBlank()) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = session.errorMessage,
                        fontFamily = JetBrainsMonoFontFamily,
                        style = MaterialTheme.typography.labelSmall,
                        color = SignalCoral,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            Text("Root Cause", style = MaterialTheme.typography.titleMedium)
            Text(session.rootCause, style = MaterialTheme.typography.bodyMedium)

            ResultHandoffBar(
                onSaveProject = { showQuickSave = true },
                onOpenStudio = {
                    onOpenInStudio(targetCode, session.language)
                    onDismiss()
                },
                onOpenFlowchart = {
                    onOpenFlowchart(targetCode, session.language)
                    onDismiss()
                },
                onAskTutor = {
                    onAskTutor("Explain this ${session.language} bug and fix in depth:\nRoot cause: ${session.rootCause}\n\n```${session.language}\n${targetCode.take(1200)}\n```")
                    onDismiss()
                }
            )

            if (session.steps.isNotEmpty()) {
                Text("Fix Steps", style = MaterialTheme.typography.titleSmall, color = SignalEmerald)
                session.steps.forEachIndexed { idx, step ->
                    Text("${idx + 1}. $step", style = MaterialTheme.typography.bodySmall)
                }
            }

            if (session.fixedCode.isNotBlank()) {
                CodeBlockCard("Corrected Code", session.fixedCode)
            }
            if (session.code.isNotBlank()) {
                CodeBlockCard("Original Code", session.code)
            }

            if (session.status == "open") {
                Button(
                    onClick = {
                        onResolve()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp).testTag("resolve_debug_sheet_button")
                ) {
                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Mark Resolved")
                }
            }

            OutlinedButton(
                onClick = { showConfirmDelete = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalCoral),
                border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_debug_sheet_button")
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Delete Debug Session")
            }
        }
    }

    if (showConfirmDelete) {
        ConfirmDeleteDialog(
            title = "Delete debug session?",
            message = "This permanently removes this session from your synced history.",
            onConfirm = {
                showConfirmDelete = false
                onDelete()
                onDismiss()
            },
            onDismiss = { showConfirmDelete = false }
        )
    }

    if (showQuickSave) {
        SaveProjectQuickDialog(
            defaultTitle = "${session.language} Bug Fix",
            defaultDescription = session.rootCause,
            defaultLanguage = session.language,
            codeSnippet = targetCode,
            defaultTags = "debug,fix",
            onDismiss = { showQuickSave = false },
            onSave = { title, desc, lang, code, tags ->
                onSaveProject(title, desc, lang, code, tags)
                showQuickSave = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FlowchartDetailSheet(
    flowchart: Flowchart,
    onDismiss: () -> Unit,
    onOpenInStudio: (code: String, lang: String) -> Unit,
    onOpenDebug: (code: String, lang: String) -> Unit,
    onAskTutor: (prompt: String) -> Unit,
    onSaveProject: (title: String, desc: String, lang: String, code: String, tags: String) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showConfirmDelete by remember { mutableStateOf(false) }
    var showQuickSave by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill("${flowchart.nodes.size} nodes", MaterialTheme.colorScheme.primary)
                Text(
                    "${flowchart.language} • ${formatTimestamp(flowchart.createdAt?.seconds)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(flowchart.title, style = MaterialTheme.typography.titleLarge)

            ResultHandoffBar(
                onSaveProject = if (flowchart.sourceCode.isNotBlank()) ({ showQuickSave = true }) else null,
                onOpenStudio = if (flowchart.sourceCode.isNotBlank()) ({
                    onOpenInStudio(flowchart.sourceCode, flowchart.language)
                    onDismiss()
                }) else null,
                onOpenDebug = if (flowchart.sourceCode.isNotBlank()) ({
                    onOpenDebug(flowchart.sourceCode, flowchart.language)
                    onDismiss()
                }) else null,
                onAskTutor = {
                    onAskTutor("Walk me through the control flow of \"${flowchart.title}\" (${flowchart.language}):\n\n```${flowchart.language}\n${flowchart.sourceCode.take(1200)}\n```")
                    onDismiss()
                }
            )

            FlowchartDiagram(flowchart.nodes, flowchart.edges)

            if (flowchart.sourceCode.isNotBlank()) {
                CodeBlockCard("Source Code (${flowchart.language})", flowchart.sourceCode)
            }

            OutlinedButton(
                onClick = { showConfirmDelete = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalCoral),
                border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_flowchart_sheet_button")
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Delete Flowchart")
            }
        }
    }

    if (showConfirmDelete) {
        ConfirmDeleteDialog(
            title = "Delete flowchart?",
            message = "This removes \"${flowchart.title}\" from your synced diagrams.",
            onConfirm = {
                showConfirmDelete = false
                onDelete()
                onDismiss()
            },
            onDismiss = { showConfirmDelete = false }
        )
    }

    if (showQuickSave) {
        SaveProjectQuickDialog(
            defaultTitle = flowchart.title,
            defaultDescription = "Code visualized in Flowchart Studio",
            defaultLanguage = flowchart.language,
            codeSnippet = flowchart.sourceCode,
            defaultTags = "flowchart",
            onDismiss = { showQuickSave = false },
            onSave = { title, desc, lang, code, tags ->
                onSaveProject(title, desc, lang, code, tags)
                showQuickSave = false
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PracticeSessionDetailSheet(
    session: PracticeSession,
    onDismiss: () -> Unit,
    onOpenInStudio: (code: String, lang: String) -> Unit,
    onAskTutor: (prompt: String) -> Unit,
    onSaveProject: (title: String, desc: String, lang: String, code: String, tags: String) -> Unit,
    onDelete: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var showConfirmDelete by remember { mutableStateOf(false) }
    var showQuickSave by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                StatusPill(
                    if (session.status == "completed") "${session.score}/100" else "In Progress",
                    if (session.status == "completed") SignalEmerald else SignalAmber
                )
                Text(
                    "${session.difficulty} • ${session.language} • ${formatTimestamp(session.updatedAt?.seconds)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Text(session.topic, style = MaterialTheme.typography.titleLarge)

            ResultHandoffBar(
                onSaveProject = if (session.userSolution.isNotBlank()) ({ showQuickSave = true }) else null,
                onOpenStudio = if (session.userSolution.isNotBlank()) ({
                    onOpenInStudio(session.userSolution, session.language)
                    onDismiss()
                }) else null,
                onAskTutor = {
                    onAskTutor("Help me improve my ${session.language} solution for \"${session.topic}\":\nPrompt: ${session.prompt.take(600)}\nFeedback: ${session.feedback.take(500)}")
                    onDismiss()
                }
            )

            Text("Challenge Prompt", style = MaterialTheme.typography.titleSmall)
            Text(session.prompt, style = MaterialTheme.typography.bodyMedium)

            if (session.userSolution.isNotBlank()) {
                CodeBlockCard("Your Solution", session.userSolution)
            }

            if (session.feedback.isNotBlank()) {
                Text("AI Feedback", style = MaterialTheme.typography.titleSmall, color = SignalEmerald)
                Text(session.feedback, style = MaterialTheme.typography.bodySmall)
            }

            OutlinedButton(
                onClick = { showConfirmDelete = true },
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SignalCoral),
                border = BorderStroke(1.dp, SignalCoral.copy(alpha = 0.5f)),
                modifier = Modifier.fillMaxWidth().height(48.dp).testTag("delete_practice_sheet_button")
            ) {
                Icon(Icons.Outlined.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Delete Practice Session")
            }
        }
    }

    if (showConfirmDelete) {
        ConfirmDeleteDialog(
            title = "Delete practice session?",
            message = "This removes \"${session.topic}\" from your synced practice history.",
            onConfirm = {
                showConfirmDelete = false
                onDelete()
                onDismiss()
            },
            onDismiss = { showConfirmDelete = false }
        )
    }

    if (showQuickSave) {
        SaveProjectQuickDialog(
            defaultTitle = session.topic,
            defaultDescription = "Practice solution (${session.difficulty}, ${session.score}/100)",
            defaultLanguage = session.language,
            codeSnippet = session.userSolution,
            defaultTags = "practice,${session.difficulty}",
            onDismiss = { showQuickSave = false },
            onSave = { title, desc, lang, code, tags ->
                onSaveProject(title, desc, lang, code, tags)
                showQuickSave = false
            }
        )
    }
}
