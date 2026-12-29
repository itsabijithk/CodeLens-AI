package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Idle : UiState<Nothing>
    data object Loading : UiState<Nothing>
    data class Streaming(val partialText: String) : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String = "",
    val photoUrl: String? = null,
    val preferredLanguage: String = "Kotlin",
    val skillLevel: String = "intermediate",
    val themeMode: String = "dark",
    val dailyQuotaLimit: Long = 50L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Project(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val description: String = "",
    val language: String = "Kotlin",
    val codeSnippet: String = "",
    val tags: List<String> = emptyList(),
    val archived: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Analysis(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String? = null,
    val mode: String = "analyze",
    val sourceLanguage: String = "Kotlin",
    val targetLanguage: String? = null,
    val inputCode: String = "",
    val summary: String = "",
    val issues: List<String> = emptyList(),
    val suggestions: List<String> = emptyList(),
    val convertedCode: String? = null,
    val complexity: String = "",
    val modelUsed: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class DebugSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String? = null,
    val language: String = "Kotlin",
    val code: String = "",
    val errorMessage: String = "",
    val rootCause: String = "",
    val steps: List<String> = emptyList(),
    val fixedCode: String = "",
    val status: String = "open",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FlowchartNode(
    val id: String = "",
    val label: String = "",
    val type: String = "process" // start | process | decision | io | end
)

@Keep
@IgnoreExtraProperties
data class FlowchartEdge(
    val from: String = "",
    val to: String = "",
    val label: String = ""
)

@Keep
@IgnoreExtraProperties
data class Flowchart(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String? = null,
    val title: String = "",
    val language: String = "Kotlin",
    val sourceCode: String = "",
    val nodes: List<FlowchartNode> = emptyList(),
    val edges: List<FlowchartEdge> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class PracticeSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val topic: String = "",
    val language: String = "Kotlin",
    val difficulty: String = "medium",
    val prompt: String = "",
    val userSolution: String = "",
    val feedback: String = "",
    val score: Long = 0L,
    val status: String = "in_progress",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class Conversation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val projectId: String? = null,
    val title: String = "",
    val topic: String = "",
    val messageCount: Long = 0L,
    val lastMessagePreview: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConversationMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val role: String = "user", // user | model
    val content: String = "",
    val modelUsed: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UsageRecord(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val requestCount: Long = 0L,
    val analysisCount: Long = 0L,
    val debugCount: Long = 0L,
    val flowchartCount: Long = 0L,
    val tutorCount: Long = 0L,
    val screenshotCount: Long = 0L,
    val dailyLimit: Long = 50L,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

enum class UsageCategory {
    ANALYSIS,
    DEBUG,
    FLOWCHART,
    TUTOR,
    SCREENSHOT
}

data class AnalysisResultPayload(
    val extractedCode: String,
    val summary: String,
    val issues: List<String>,
    val suggestions: List<String>,
    val convertedCode: String?,
    val complexity: String,
    val modelUsed: String
)

data class DebugResultPayload(
    val rootCause: String,
    val steps: List<String>,
    val fixedCode: String,
    val modelUsed: String
)

data class FlowchartResultPayload(
    val title: String,
    val nodes: List<FlowchartNode>,
    val edges: List<FlowchartEdge>,
    val modelUsed: String
)

data class PracticeEvaluationPayload(
    val feedback: String,
    val score: Long,
    val modelUsed: String
)
