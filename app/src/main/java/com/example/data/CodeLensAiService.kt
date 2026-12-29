package com.example.data

import android.graphics.Bitmap
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "CodeLensAi"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

class CodeLensAiService {

    private val analysisSchema = Schema.obj(
        properties = mapOf(
            "extractedCode" to Schema.string(description = "Extracted code from screenshot or normalized source code"),
            "summary" to Schema.string(description = "Clear architectural summary or explanation"),
            "issues" to Schema.array(items = Schema.string(), description = "Concrete bugs, risks, or code smells"),
            "suggestions" to Schema.array(items = Schema.string(), description = "Actionable improvement steps"),
            "convertedCode" to Schema.string(description = "Converted code when mode is convert, else empty string"),
            "complexity" to Schema.string(description = "Estimated time and space complexity")
        ),
        optionalProperties = listOf("convertedCode")
    )

    private val debugSchema = Schema.obj(
        properties = mapOf(
            "rootCause" to Schema.string(description = "Precise root cause explanation"),
            "steps" to Schema.array(items = Schema.string(), description = "Ordered debugging and fix steps"),
            "fixedCode" to Schema.string(description = "Complete corrected code snippet")
        )
    )

    private val flowchartSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Concise flowchart title"),
            "nodes" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "id" to Schema.string(description = "Unique short node ID like n1, n2"),
                        "label" to Schema.string(description = "Short readable node label"),
                        "type" to Schema.enumeration(
                            values = listOf("start", "process", "decision", "io", "end"),
                            description = "Flowchart node shape category"
                        )
                    )
                ),
                description = "4 to 14 ordered control-flow nodes"
            ),
            "edges" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "from" to Schema.string(description = "Source node ID"),
                        "to" to Schema.string(description = "Target node ID"),
                        "label" to Schema.string(description = "Optional branch label like Yes or No")
                    ),
                    optionalProperties = listOf("label")
                )
            )
        )
    )

    private val practiceEvalSchema = Schema.obj(
        properties = mapOf(
            "feedback" to Schema.string(description = "Detailed constructive review of the user's solution"),
            "score" to Schema.integer(description = "Integer score from 0 to 100")
        )
    )

    private fun jsonModel(
        modelName: String,
        level: ThinkingLevel,
        systemText: String,
        schema: Schema,
        maxTokens: Int = 4096
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemText) },
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = maxTokens
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    private fun textModel(
        modelName: String,
        level: ThinkingLevel,
        systemText: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        systemInstruction = content { text(systemText) },
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                thinkingLevel = level
            }
        }
    )

    // Lazy models prevent Firebase.ai evaluation at class construction time.
    private val primaryAnalysisModel by lazy {
        jsonModel(CodeLensPrompts.PRIMARY_MODEL, ThinkingLevel.LOW, CodeLensPrompts.ANALYSIS_SYSTEM_INSTRUCTION, analysisSchema, 8192)
    }
    private val fallbackAnalysisModel by lazy {
        jsonModel(CodeLensPrompts.FALLBACK_MODEL, ThinkingLevel.MINIMAL, CodeLensPrompts.ANALYSIS_SYSTEM_INSTRUCTION, analysisSchema, 8192)
    }

    private val primaryDebugModel by lazy {
        jsonModel(CodeLensPrompts.PRIMARY_MODEL, ThinkingLevel.LOW, CodeLensPrompts.DEBUG_SYSTEM_INSTRUCTION, debugSchema, 4096)
    }
    private val fallbackDebugModel by lazy {
        jsonModel(CodeLensPrompts.FALLBACK_MODEL, ThinkingLevel.MINIMAL, CodeLensPrompts.DEBUG_SYSTEM_INSTRUCTION, debugSchema, 4096)
    }

    private val primaryFlowchartModel by lazy {
        jsonModel(CodeLensPrompts.PRIMARY_MODEL, ThinkingLevel.LOW, CodeLensPrompts.FLOWCHART_SYSTEM_INSTRUCTION, flowchartSchema, 4096)
    }
    private val fallbackFlowchartModel by lazy {
        jsonModel(CodeLensPrompts.FALLBACK_MODEL, ThinkingLevel.MINIMAL, CodeLensPrompts.FLOWCHART_SYSTEM_INSTRUCTION, flowchartSchema, 4096)
    }

    private val primaryTutorModel by lazy {
        textModel(CodeLensPrompts.PRIMARY_MODEL, ThinkingLevel.LOW, CodeLensPrompts.TUTOR_SYSTEM_INSTRUCTION)
    }
    private val fallbackTutorModel by lazy {
        textModel(CodeLensPrompts.FALLBACK_MODEL, ThinkingLevel.MINIMAL, CodeLensPrompts.TUTOR_SYSTEM_INSTRUCTION)
    }

    private val primaryPracticeModel by lazy {
        textModel(CodeLensPrompts.PRIMARY_MODEL, ThinkingLevel.LOW, CodeLensPrompts.PRACTICE_SYSTEM_INSTRUCTION)
    }
    private val fallbackPracticeModel by lazy {
        textModel(CodeLensPrompts.FALLBACK_MODEL, ThinkingLevel.MINIMAL, CodeLensPrompts.PRACTICE_SYSTEM_INSTRUCTION)
    }

    private val primaryPracticeEvalModel by lazy {
        jsonModel(CodeLensPrompts.PRIMARY_MODEL, ThinkingLevel.LOW, CodeLensPrompts.PRACTICE_SYSTEM_INSTRUCTION, practiceEvalSchema, 4096)
    }
    private val fallbackPracticeEvalModel by lazy {
        jsonModel(CodeLensPrompts.FALLBACK_MODEL, ThinkingLevel.MINIMAL, CodeLensPrompts.PRACTICE_SYSTEM_INSTRUCTION, practiceEvalSchema, 4096)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val msg = e.message.orEmpty().lowercase()
            if ("app check" in msg || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(msg) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (model: GenerativeModel, modelName: String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) {
                block(primary, CodeLensPrompts.PRIMARY_MODEL)
            }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) {
            block(fallback, CodeLensPrompts.FALLBACK_MODEL)
        }
    }

    private suspend fun streamPrompt(
        model: GenerativeModel,
        payload: Content,
        onPartial: ((String) -> Unit)? = null
    ): String {
        val buffer = StringBuilder()
        model.generateContentStream(payload).collect { chunk ->
            val delta = chunk.text
            if (!delta.isNullOrEmpty()) {
                buffer.append(delta)
                onPartial?.invoke(buffer.toString())
            }
        }
        return buffer.toString()
    }

    suspend fun analyzeCode(
        mode: String,
        sourceLanguage: String,
        targetLanguage: String?,
        code: String,
        onPartial: ((String) -> Unit)? = null
    ): AnalysisResultPayload {
        val taskDirective = when (mode) {
            "explain" -> "Explain the following $sourceLanguage code clearly for a developer, highlighting architecture and edge cases. Leave convertedCode empty."
            "convert" -> "Convert the following $sourceLanguage code into idiomatic ${targetLanguage ?: "Python"} code in convertedCode. Summarize key differences and edge cases."
            else -> "Perform a thorough code review and static analysis of the following $sourceLanguage code. Leave convertedCode empty."
        }
        val promptContent = content {
            text("$taskDirective\n\nCode:\n$code")
        }
        val (jsonText, modelUsed) = runWithFallback(primaryAnalysisModel, fallbackAnalysisModel) { model, name ->
            streamPrompt(model, promptContent, onPartial) to name
        }
        return parseAnalysisJson(jsonText, code, modelUsed)
    }

    suspend fun analyzeScreenshot(
        sourceLanguage: String,
        bitmap: Bitmap,
        notes: String,
        onPartial: ((String) -> Unit)? = null
    ): AnalysisResultPayload {
        val safeBitmap = scaleDownBitmap(bitmap, maxDimension = 1600)
        val promptContent = content {
            image(safeBitmap)
            text(
                "Extract the code visible in this IDE or terminal screenshot (expected language: $sourceLanguage). " +
                    "Put the extracted code in extractedCode, explain what it does, identify visible bugs or errors, and propose fixes. " +
                    if (notes.isNotBlank()) "User note: $notes" else ""
            )
        }
        val (jsonText, modelUsed) = runWithFallback(primaryAnalysisModel, fallbackAnalysisModel) { model, name ->
            streamPrompt(model, promptContent, onPartial) to name
        }
        return parseAnalysisJson(jsonText, "", modelUsed)
    }

    suspend fun debugCode(
        language: String,
        code: String,
        errorMessage: String
    ): DebugResultPayload {
        val promptContent = content {
            text(
                "Debug this $language code.\n" +
                    "Error / Symptom:\n${errorMessage.ifBlank { "Unexpected behavior / review for bugs" }}\n\n" +
                    "Code:\n$code"
            )
        }
        val (jsonText, modelUsed) = runWithFallback(primaryDebugModel, fallbackDebugModel) { model, name ->
            streamPrompt(model, promptContent) to name
        }
        if (jsonText.isBlank()) throw IllegalStateException("AI returned an empty debug response.")
        val json = JSONObject(jsonText)
        val rootCause = json.optString("rootCause").trim().take(6000)
        if (rootCause.isEmpty()) throw IllegalStateException("Debug response missing rootCause.")
        val stepsArr = json.optJSONArray("steps")
        val steps = if (stepsArr != null) {
            (0 until minOf(stepsArr.length(), 25))
                .map { stepsArr.optString(it).trim() }
                .filter { it.isNotEmpty() }
        } else {
            emptyList()
        }
        val fixedCode = json.optString("fixedCode").take(50000)
        return DebugResultPayload(rootCause = rootCause, steps = steps, fixedCode = fixedCode, modelUsed = modelUsed)
    }

    suspend fun generateFlowchart(
        language: String,
        code: String
    ): FlowchartResultPayload {
        val promptContent = content {
            text("Generate a clean directed control-flow flowchart for this $language code:\n\n$code")
        }
        val (jsonText, modelUsed) = runWithFallback(primaryFlowchartModel, fallbackFlowchartModel) { model, name ->
            streamPrompt(model, promptContent) to name
        }
        if (jsonText.isBlank()) throw IllegalStateException("AI returned an empty flowchart response.")
        val json = JSONObject(jsonText)
        val title = json.optString("title", "Code Flowchart").trim().ifBlank { "Code Flowchart" }.take(120)
        val allowedTypes = setOf("start", "process", "decision", "io", "end")
        val nodesArr = json.optJSONArray("nodes") ?: throw IllegalStateException("Flowchart missing nodes.")
        val nodes = (0 until minOf(nodesArr.length(), 40)).mapNotNull { idx ->
            val obj = nodesArr.optJSONObject(idx) ?: return@mapNotNull null
            val id = obj.optString("id").trim()
            val label = obj.optString("label").trim()
            val rawType = obj.optString("type", "process").trim().lowercase()
            if (id.isEmpty() || label.isEmpty()) null
            else FlowchartNode(
                id = id.take(32),
                label = label.take(100),
                type = if (rawType in allowedTypes) rawType else "process"
            )
        }
        if (nodes.isEmpty()) throw IllegalStateException("Flowchart contained zero valid nodes.")
        val nodeIds = nodes.map { it.id }.toSet()
        val edgesArr = json.optJSONArray("edges")
        val edges = if (edgesArr != null) {
            (0 until minOf(edgesArr.length(), 80)).mapNotNull { idx ->
                val obj = edgesArr.optJSONObject(idx) ?: return@mapNotNull null
                val from = obj.optString("from").trim()
                val to = obj.optString("to").trim()
                if (from in nodeIds && to in nodeIds) {
                    FlowchartEdge(from = from, to = to, label = obj.optString("label", "").trim().take(40))
                } else {
                    null
                }
            }
        } else {
            emptyList()
        }
        return FlowchartResultPayload(title = title, nodes = nodes, edges = edges, modelUsed = modelUsed)
    }

    suspend fun sendTutorMessage(
        history: List<ConversationMessage>,
        userMessage: String,
        onPartial: ((String) -> Unit)? = null
    ): Pair<String, String> {
        val sdkHistory = history.takeLast(20).map { msg ->
            val role = if (msg.role == "model") "model" else "user"
            content(role) { text(msg.content) }
        }
        return runWithFallback(primaryTutorModel, fallbackTutorModel) { model, name ->
            val chat = model.startChat(history = sdkHistory)
            val buffer = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartial?.invoke(buffer.toString())
                }
            }
            val reply = buffer.toString().trim()
            if (reply.isEmpty()) throw IllegalStateException("AI Tutor returned an empty reply.")
            reply to name
        }
    }

    suspend fun generatePracticePrompt(
        topic: String,
        language: String,
        difficulty: String
    ): Pair<String, String> {
        val promptContent = content {
            text(
                "Create one concise $difficulty-level coding challenge in $language about '$topic'. " +
                    "Include Problem Statement, Requirements, and 1-2 short Input/Output examples. Keep it under 220 words."
            )
        }
        return runWithFallback(primaryPracticeModel, fallbackPracticeModel) { model, name ->
            val text = streamPrompt(model, promptContent).trim()
            if (text.isEmpty()) throw IllegalStateException("AI returned an empty practice prompt.")
            text.take(4000) to name
        }
    }

    suspend fun evaluatePracticeSolution(
        language: String,
        prompt: String,
        solution: String
    ): PracticeEvaluationPayload {
        val evalContent = content {
            text("Challenge ($language):\n$prompt\n\nUser Solution:\n$solution\n\nGrade strictly from 0 to 100 and give actionable feedback.")
        }
        val (jsonText, modelUsed) = runWithFallback(primaryPracticeEvalModel, fallbackPracticeEvalModel) { model, name ->
            streamPrompt(model, evalContent) to name
        }
        if (jsonText.isBlank()) throw IllegalStateException("AI returned an empty evaluation.")
        val json = JSONObject(jsonText)
        val feedback = json.optString("feedback").trim().take(8000)
        if (feedback.isEmpty()) throw IllegalStateException("Evaluation response missing feedback.")
        val score = json.optLong("score", 0L).coerceIn(0L, 100L)
        return PracticeEvaluationPayload(feedback = feedback, score = score, modelUsed = modelUsed)
    }

    private fun parseAnalysisJson(
        jsonText: String,
        fallbackInputCode: String,
        modelUsed: String
    ): AnalysisResultPayload {
        if (jsonText.isBlank()) throw IllegalStateException("AI returned an empty analysis response.")
        val json = JSONObject(jsonText)
        val summary = json.optString("summary").trim().take(8000)
        if (summary.isEmpty()) throw IllegalStateException("Analysis response missing summary.")
        val extracted = json.optString("extractedCode").ifBlank { fallbackInputCode }.take(50000)
        val issuesArr = json.optJSONArray("issues")
        val issues = if (issuesArr != null) {
            (0 until minOf(issuesArr.length(), 30)).map { issuesArr.optString(it).trim() }.filter { it.isNotEmpty() }
        } else {
            emptyList()
        }
        val suggestionsArr = json.optJSONArray("suggestions")
        val suggestions = if (suggestionsArr != null) {
            (0 until minOf(suggestionsArr.length(), 30)).map { suggestionsArr.optString(it).trim() }.filter { it.isNotEmpty() }
        } else {
            emptyList()
        }
        val converted = json.optString("convertedCode").trim().take(50000).ifEmpty { null }
        val complexity = json.optString("complexity", "Not specified").trim().take(200)
        return AnalysisResultPayload(
            extractedCode = extracted,
            summary = summary,
            issues = issues,
            suggestions = suggestions,
            convertedCode = converted,
            complexity = complexity,
            modelUsed = modelUsed
        )
    }

    private fun scaleDownBitmap(source: Bitmap, maxDimension: Int): Bitmap {
        val width = source.width
        val height = source.height
        val longest = maxOf(width, height)
        if (longest <= maxDimension) return source
        val scale = maxDimension.toFloat() / longest.toFloat()
        return Bitmap.createScaledBitmap(
            source,
            (width * scale).toInt().coerceAtLeast(1),
            (height * scale).toInt().coerceAtLeast(1),
            true
        )
    }
}
