package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.CodeLensPrompts
import com.example.data.Conversation
import com.example.data.ConversationMessage
import com.example.data.PracticeSession
import com.example.data.UiState
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.ErrorBanner
import com.example.ui.components.LanguageDropdownButton
import com.example.ui.components.ModeChip
import com.example.ui.components.PracticeSessionDetailSheet
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.SignalAmber
import com.example.ui.theme.SignalEmerald

@Composable
fun TutorPracticeScreen(
    selectedMode: String,
    onModeChange: (String) -> Unit,
    pendingTutorPrompt: String?,
    onConsumeTutorPrompt: () -> Unit,
    conversationsState: UiState<List<Conversation>>,
    selectedConversationId: String?,
    messagesState: UiState<List<ConversationMessage>>,
    tutorState: UiState<String>,
    practiceSessionsState: UiState<List<PracticeSession>>,
    practiceBusy: Boolean,
    defaultLanguage: String,
    onSelectConversation: (String?) -> Unit,
    onNewConversation: (String) -> Unit,
    onSendTutorMessage: (String) -> Unit,
    onStartPractice: (topic: String, language: String, difficulty: String) -> Unit,
    onSubmitPractice: (PracticeSession, String) -> Unit,
    onDeletePracticeSession: (String) -> Unit,
    onOpenInStudio: (code: String, lang: String) -> Unit,
    onSaveProject: (title: String, desc: String, lang: String, code: String, tagsRaw: String) -> Unit
) {
    var promptDraft by remember { mutableStateOf("") }
    var practiceTopic by remember { mutableStateOf("Hash Maps & Sliding Window") }
    var practiceLang by remember(defaultLanguage) { mutableStateOf(defaultLanguage) }
    var practiceDifficulty by remember { mutableStateOf("medium") }
    var activeSolution by remember { mutableStateOf("") }
    var selectedPractice by remember { mutableStateOf<PracticeSession?>(null) }

    LaunchedEffect(pendingTutorPrompt) {
        if (!pendingTutorPrompt.isNullOrBlank()) {
            promptDraft = pendingTutorPrompt
            onModeChange("tutor")
            onConsumeTutorPrompt()
        }
    }

    val conversations = (conversationsState as? UiState.Success)?.data.orEmpty()
    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    val practices = (practiceSessionsState as? UiState.Success)?.data.orEmpty()
    val activePractice = practices.firstOrNull { it.status == "in_progress" }
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        SectionHeader(
            title = if (selectedMode == "tutor") "AI Tutor" else "Practice Arena",
            subtitle = "Synced conversations & graded coding exercises"
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ModeChip("AI Tutor", selectedMode == "tutor", { onModeChange("tutor") }, "tab_ai_tutor")
            ModeChip("Practice", selectedMode == "practice", { onModeChange("practice") }, "tab_practice_arena")
        }

        if (selectedMode == "tutor") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onNewConversation("$defaultLanguage Mentoring") },
                    modifier = Modifier.testTag("new_tutor_thread_button")
                ) {
                    Icon(Icons.Outlined.AddComment, contentDescription = "New thread", modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New Thread")
                }
                conversations.take(8).forEach { conv ->
                    ModeChip(
                        label = conv.title.take(18),
                        selected = conv.id == selectedConversationId,
                        onClick = { onSelectConversation(conv.id) },
                        testTag = "conv_chip_${conv.id}"
                    )
                }
            }

            if (messages.isEmpty() && tutorState !is UiState.Streaming) {
                EmptyStateCard(
                    title = "Ask CodeLens AI Tutor",
                    hint = "Your conversation syncs live with the CodeLens AI Web client."
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    messages.forEach { msg ->
                        val isUser = msg.role == "user"
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = if (isUser) MaterialTheme.colorScheme.primaryContainer
                            else MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isUser) primary.copy(alpha = 0.5f)
                                else MaterialTheme.colorScheme.outline
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                StatusPill(
                                    if (isUser) "You" else "Tutor • ${msg.modelUsed ?: "Gemini"}",
                                    if (isUser) primary else SignalEmerald
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(msg.content, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }

                    if (tutorState is UiState.Streaming) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, primary.copy(alpha = 0.4f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                StatusPill("Streaming", primary)
                                Spacer(Modifier.height(6.dp))
                                Text(tutorState.partialText, style = MaterialTheme.typography.bodyMedium)
                            }
                        }
                    }
                }
            }

            if (tutorState is UiState.Error) ErrorBanner(tutorState.message)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = promptDraft,
                    onValueChange = { promptDraft = it },
                    placeholder = { Text("Ask about algorithms, bugs, patterns...") },
                    modifier = Modifier.weight(1f).testTag("tutor_message_input"),
                    maxLines = 5,
                    shape = RoundedCornerShape(14.dp)
                )
                IconButton(
                    onClick = {
                        val toSend = promptDraft
                        promptDraft = ""
                        onSendTutorMessage(toSend)
                    },
                    enabled = promptDraft.isNotBlank() && tutorState !is UiState.Loading && tutorState !is UiState.Streaming,
                    modifier = Modifier.testTag("send_tutor_button")
                ) {
                    if (tutorState is UiState.Loading || tutorState is UiState.Streaming) {
                        CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    } else {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Send,
                            contentDescription = "Send tutor message",
                            tint = primary
                        )
                    }
                }
            }
        } else {
            // Practice Generator
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = practiceTopic,
                        onValueChange = { practiceTopic = it },
                        label = { Text("Topic") },
                        modifier = Modifier.fillMaxWidth().testTag("practice_topic_input")
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LanguageDropdownButton(
                            label = "Lang",
                            selected = practiceLang,
                            options = CodeLensPrompts.SUPPORTED_LANGUAGES,
                            onSelect = { practiceLang = it },
                            testTag = "practice_lang_dropdown"
                        )
                        LanguageDropdownButton(
                            label = "Level",
                            selected = practiceDifficulty,
                            options = CodeLensPrompts.PRACTICE_DIFFICULTIES,
                            onSelect = { practiceDifficulty = it },
                            testTag = "practice_difficulty_dropdown"
                        )
                    }
                    Button(
                        onClick = { onStartPractice(practiceTopic, practiceLang, practiceDifficulty) },
                        enabled = !practiceBusy,
                        modifier = Modifier.fillMaxWidth().height(48.dp).testTag("generate_practice_button")
                    ) {
                        if (practiceBusy) {
                            CircularProgressIndicator(Modifier.size(18.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                        } else {
                            Icon(Icons.Outlined.School, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Generate Coding Challenge")
                        }
                    }
                }
            }

            if (activePractice != null) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, primary.copy(alpha = 0.5f))
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        StatusPill("${activePractice.difficulty} • ${activePractice.language}", SignalAmber)
                        Text(activePractice.prompt, style = MaterialTheme.typography.bodyMedium)
                        OutlinedTextField(
                            value = activeSolution,
                            onValueChange = { activeSolution = it },
                            label = { Text("Your solution") },
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFontFamily),
                            modifier = Modifier.fillMaxWidth().height(140.dp).testTag("practice_solution_input")
                        )
                        Button(
                            onClick = {
                                val sol = activeSolution
                                activeSolution = ""
                                onSubmitPractice(activePractice, sol)
                            },
                            enabled = !practiceBusy && activeSolution.isNotBlank(),
                            modifier = Modifier.fillMaxWidth().testTag("submit_practice_button")
                        ) {
                            Text("Submit & Grade Solution")
                        }
                    }
                }
            }

            SectionHeader("Practice History", "${practices.size} synced sessions • Tap to inspect")
            if (practices.isEmpty()) {
                EmptyStateCard("No practice sessions yet", "Generate a challenge above to track mastery scores.")
            } else {
                practices.take(8).forEach { session ->
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("practice_card_${session.id}")
                            .clickable { selectedPractice = session },
                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(session.topic, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                Spacer(Modifier.width(8.dp))
                                StatusPill(
                                    if (session.status == "completed") "${session.score}/100" else "In Progress",
                                    if (session.status == "completed") SignalEmerald else SignalAmber
                                )
                                Icon(
                                    Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                    contentDescription = "Open practice session details",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            if (session.feedback.isNotBlank()) {
                                Text(session.feedback, style = MaterialTheme.typography.bodySmall, maxLines = 4)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }

    selectedPractice?.let { session ->
        PracticeSessionDetailSheet(
            session = session,
            onDismiss = { selectedPractice = null },
            onOpenInStudio = onOpenInStudio,
            onAskTutor = { prompt ->
                promptDraft = prompt
                onModeChange("tutor")
            },
            onSaveProject = onSaveProject,
            onDelete = { onDeletePracticeSession(session.id) }
        )
    }
}
