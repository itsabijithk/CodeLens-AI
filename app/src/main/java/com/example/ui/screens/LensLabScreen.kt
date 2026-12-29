package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.PhotoLibrary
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AnalysisResultPayload
import com.example.data.CodeLensPrompts
import com.example.data.UiState
import com.example.ui.components.CodeBlockCard
import com.example.ui.components.ErrorBanner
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
fun LensLabScreen(
    selectedMode: String,
    onModeChange: (String) -> Unit,
    codeDraft: String,
    onCodeChange: (String) -> Unit,
    sourceLanguage: String,
    onLanguageChange: (String) -> Unit,
    analysisState: UiState<AnalysisResultPayload>,
    onRunAnalysis: (mode: String, sourceLang: String, targetLang: String?, code: String) -> Unit,
    onRunScreenshot: (sourceLang: String, bitmap: Bitmap, notes: String) -> Unit,
    onSaveProject: (title: String, desc: String, lang: String, code: String, tagsRaw: String) -> Unit,
    onOpenDebug: (code: String, lang: String) -> Unit,
    onOpenFlowchart: (code: String, lang: String) -> Unit,
    onAskTutor: (prompt: String) -> Unit
) {
    val context = LocalContext.current
    var targetLanguage by remember { mutableStateOf("Python") }
    var screenshotNotes by remember { mutableStateOf("") }
    var pickedBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var showQuickSave by remember { mutableStateOf(false) }

    // Zero-permission Android Photo Picker (Play Policy compliant)
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream)
                }
            }.onSuccess { bmp ->
                pickedBitmap = bmp
            }
        }
    }

    val isBusy = analysisState is UiState.Loading || analysisState is UiState.Streaming

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(
            title = "Lens Studio",
            subtitle = "Analyze, explain, convert code, or scan IDE screenshots"
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ModeChip("Analyze", selectedMode == "analyze", { onModeChange("analyze") }, "mode_analyze")
            ModeChip("Explain", selectedMode == "explain", { onModeChange("explain") }, "mode_explain")
            ModeChip("Convert", selectedMode == "convert", { onModeChange("convert") }, "mode_convert")
            ModeChip("Screenshot", selectedMode == "screenshot", { onModeChange("screenshot") }, "mode_screenshot")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LanguageDropdownButton(
                label = "Source",
                selected = sourceLanguage,
                options = CodeLensPrompts.SUPPORTED_LANGUAGES,
                onSelect = onLanguageChange,
                testTag = "source_language_dropdown"
            )
            if (selectedMode == "convert") {
                LanguageDropdownButton(
                    label = "Target",
                    selected = targetLanguage,
                    options = CodeLensPrompts.SUPPORTED_LANGUAGES,
                    onSelect = { targetLanguage = it },
                    testTag = "target_language_dropdown"
                )
            }
        }

        if (selectedMode == "screenshot") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            photoPicker.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        modifier = Modifier.fillMaxWidth().testTag("pick_screenshot_button"),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Outlined.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(if (pickedBitmap == null) "Select Code Screenshot (Photo Picker)" else "Change Screenshot")
                    }

                    pickedBitmap?.let { bmp ->
                        Image(
                            bitmap = bmp.asImageBitmap(),
                            contentDescription = "Selected code screenshot preview",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                        )
                    }

                    OutlinedTextField(
                        value = screenshotNotes,
                        onValueChange = { screenshotNotes = it },
                        label = { Text("Optional context or error symptom") },
                        modifier = Modifier.fillMaxWidth().testTag("screenshot_notes_input"),
                        maxLines = 3
                    )
                }
            }
        } else {
            OutlinedTextField(
                value = codeDraft,
                onValueChange = onCodeChange,
                label = { Text("Code snippet ($sourceLanguage)") },
                placeholder = { Text("Paste code to ${selectedMode}...") },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .testTag("studio_code_input"),
                shape = RoundedCornerShape(14.dp)
            )
        }

        Button(
            onClick = {
                if (selectedMode == "screenshot") {
                    pickedBitmap?.let { onRunScreenshot(sourceLanguage, it, screenshotNotes) }
                } else {
                    onRunAnalysis(
                        selectedMode,
                        sourceLanguage,
                        if (selectedMode == "convert") targetLanguage else null,
                        codeDraft
                    )
                }
            },
            enabled = !isBusy && (if (selectedMode == "screenshot") pickedBitmap != null else codeDraft.isNotBlank()),
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp)
                .testTag("run_lens_button"),
            shape = RoundedCornerShape(14.dp)
        ) {
            if (isBusy) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    color = MaterialTheme.colorScheme.onPrimary,
                    strokeWidth = 2.dp
                )
                Spacer(Modifier.width(8.dp))
                Text(if (analysisState is UiState.Streaming) "Streaming response..." else "Analyzing with Gemini...")
            } else {
                Icon(Icons.Outlined.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    when (selectedMode) {
                        "explain" -> "Explain Code"
                        "convert" -> "Convert to $targetLanguage"
                        "screenshot" -> "Scan Screenshot"
                        else -> "Analyze Code"
                    }
                )
            }
        }

        when (analysisState) {
            is UiState.Error -> ErrorBanner(analysisState.message)
            is UiState.Streaming -> {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        StatusPill("Live Stream", MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.height(8.dp))
                        Text(
                            text = analysisState.partialText.take(600),
                            fontFamily = JetBrainsMonoFontFamily,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
            is UiState.Success -> {
                val res = analysisState.data
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            StatusPill("Model: ${res.modelUsed}", SignalEmerald)
                            Text(res.complexity, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("Summary", style = MaterialTheme.typography.titleMedium)
                        Text(res.summary, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)

                        val handoffCode = res.convertedCode?.takeIf { it.isNotBlank() }
                            ?: res.extractedCode.takeIf { it.isNotBlank() }
                            ?: codeDraft
                        val handoffLang = if (!res.convertedCode.isNullOrBlank()) targetLanguage else sourceLanguage

                        ResultHandoffBar(
                            onSaveProject = if (handoffCode.isNotBlank()) ({ showQuickSave = true }) else null,
                            onOpenDebug = if (handoffCode.isNotBlank()) ({ onOpenDebug(handoffCode, handoffLang) }) else null,
                            onOpenFlowchart = if (handoffCode.isNotBlank()) ({ onOpenFlowchart(handoffCode, handoffLang) }) else null,
                            onAskTutor = {
                                onAskTutor("Help me understand this $sourceLanguage $selectedMode result:\n${res.summary}\n\n```$handoffLang\n${handoffCode.take(1200)}\n```")
                            }
                        )

                        if (res.issues.isNotEmpty()) {
                            Text("Issues Found (${res.issues.size})", style = MaterialTheme.typography.titleSmall, color = SignalAmber)
                            res.issues.forEach { issue ->
                                Text("• $issue", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        if (res.suggestions.isNotEmpty()) {
                            Text("Recommendations", style = MaterialTheme.typography.titleSmall, color = SignalEmerald)
                            res.suggestions.forEach { tip ->
                                Text("• $tip", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface)
                            }
                        }

                        if (!res.convertedCode.isNullOrBlank()) {
                            CodeBlockCard(label = "Converted ($targetLanguage)", code = res.convertedCode)
                        } else if (selectedMode == "screenshot" && res.extractedCode.isNotBlank()) {
                            CodeBlockCard(label = "Extracted Code", code = res.extractedCode)
                        }
                    }
                }

                if (showQuickSave) {
                    val saveCode = res.convertedCode?.takeIf { it.isNotBlank() }
                        ?: res.extractedCode.takeIf { it.isNotBlank() }
                        ?: codeDraft
                    val saveLang = if (!res.convertedCode.isNullOrBlank()) targetLanguage else sourceLanguage
                    SaveProjectQuickDialog(
                        defaultTitle = "$saveLang ${selectedMode.replaceFirstChar { it.uppercase() }}",
                        defaultDescription = res.summary,
                        defaultLanguage = saveLang,
                        codeSnippet = saveCode,
                        defaultTags = selectedMode,
                        onDismiss = { showQuickSave = false },
                        onSave = { title, desc, lang, code, tags ->
                            onSaveProject(title, desc, lang, code, tags)
                            showQuickSave = false
                        }
                    )
                }
            }
            else -> Unit
        }
        Spacer(Modifier.height(16.dp))
    }
}
