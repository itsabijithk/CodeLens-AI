package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

private const val TAG = "CodeLensRepo"

class CodeLensRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        createConfiguredFirestore(context.applicationContext)
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        val uid = auth.currentUser?.uid
        if (uid.isNullOrBlank()) {
            throw IllegalStateException("Please sign in with Google before accessing cloud data.")
        }
        return uid
    }

    fun todayDateKey(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun <T> observeQuery(
        path: String,
        queryBuilder: (String) -> com.google.firebase.firestore.Query,
        mapper: (List<DocumentSnapshot>) -> T
    ): Flow<T> = flow {
        val uid = requireUserId()
        emitAll(
            queryBuilder(uid)
                .snapshots()
                .map { snapshot -> mapper(snapshot.documents) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    val toLog = fsError ?: (error as? Exception)
                    if (toLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(toLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    // ---- 1. User Profile ----

    suspend fun ensureUserProfile(): Result<UserProfile> {
        val user = auth.currentUser ?: return Result.failure(IllegalStateException("Not signed in."))
        val uid = user.uid
        val path = "users/$uid"
        return try {
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (snap.exists()) {
                val profile = snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: UserProfile(userId = uid, displayName = user.displayName ?: "Developer", email = user.email ?: "")
                Result.success(profile)
            } else {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to (user.displayName?.take(80)?.ifBlank { "Developer" } ?: "Developer"),
                    "email" to (user.email?.take(254)?.ifBlank { "user@codelens.app" } ?: "user@codelens.app"),
                    "photoUrl" to user.photoUrl?.toString()?.take(500),
                    "preferredLanguage" to "Kotlin",
                    "skillLevel" to "intermediate",
                    "themeMode" to "dark",
                    "dailyQuotaLimit" to 50L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
                Result.success(
                    UserProfile(
                        id = uid,
                        userId = uid,
                        displayName = payload["displayName"] as String,
                        email = payload["email"] as String,
                        photoUrl = payload["photoUrl"] as? String
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun updateProfile(
        displayName: String,
        preferredLanguage: String,
        skillLevel: String,
        themeMode: String
    ): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val path = "users/$uid"
        return try {
            val cleanName = displayName.trim().take(80)
            require(cleanName.isNotEmpty()) { "Display name cannot be empty." }
            require(preferredLanguage in CodeLensPrompts.SUPPORTED_LANGUAGES) { "Unsupported language." }
            require(skillLevel in CodeLensPrompts.SKILL_LEVELS) { "Invalid skill level." }
            require(themeMode in CodeLensPrompts.THEME_MODES) { "Invalid theme mode." }
            db.collection("users").document(uid).update(
                mapOf(
                    "displayName" to cleanName,
                    "preferredLanguage" to preferredLanguage,
                    "skillLevel" to skillLevel,
                    "themeMode" to themeMode,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // ---- 2. Projects ----

    fun observeProjects(): Flow<List<Project>> = observeQuery(
        path = "projects",
        queryBuilder = { uid -> db.collection("projects").whereEqualTo("userId", uid) },
        mapper = { docs ->
            docs.mapNotNull { it.toObject(Project::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }
    )

    suspend fun saveProject(
        existingId: String? = null,
        title: String,
        description: String,
        language: String,
        codeSnippet: String,
        tags: List<String>,
        archived: Boolean = false
    ): Result<String> {
        val docId = existingId?.takeIf { it.isNotBlank() } ?: "proj_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        var path = "projects/$docId"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Project title is required." }
            val cleanTags = tags.map { it.trim() }.filter { it.isNotEmpty() }.take(10)
            val docRef = db.collection("projects").document(docId)
            path = docRef.path
            if (existingId.isNullOrBlank()) {
                val payload = mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "description" to description.trim().take(1000),
                    "language" to language.trim().take(40),
                    "codeSnippet" to codeSnippet.take(50000),
                    "tags" to cleanTags,
                    "archived" to archived,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "title" to cleanTitle,
                        "description" to description.trim().take(1000),
                        "language" to language.trim().take(40),
                        "codeSnippet" to codeSnippet.take(50000),
                        "tags" to cleanTags,
                        "archived" to archived,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteProject(projectId: String): Result<Unit> = deleteDoc("projects", projectId)

    // ---- 3. Analyses ----

    fun observeAnalyses(): Flow<List<Analysis>> = observeQuery(
        path = "analyses",
        queryBuilder = { uid -> db.collection("analyses").whereEqualTo("userId", uid) },
        mapper = { docs ->
            docs.mapNotNull { it.toObject(Analysis::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    )

    suspend fun saveAnalysis(
        projectId: String?,
        mode: String,
        sourceLanguage: String,
        targetLanguage: String?,
        inputCode: String,
        result: AnalysisResultPayload
    ): Result<String> {
        val docId = "ana_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "analyses/$docId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "projectId" to projectId?.takeIf { it.isNotBlank() },
                "mode" to mode,
                "sourceLanguage" to sourceLanguage.take(40),
                "targetLanguage" to targetLanguage?.takeIf { it.isNotBlank() }?.take(40),
                "inputCode" to inputCode.take(50000),
                "summary" to result.summary.take(8000),
                "issues" to result.issues.take(30),
                "suggestions" to result.suggestions.take(30),
                "convertedCode" to result.convertedCode?.take(50000),
                "complexity" to result.complexity.take(200),
                "modelUsed" to result.modelUsed.take(80),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("analyses").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteAnalysis(analysisId: String): Result<Unit> = deleteDoc("analyses", analysisId)

    // ---- 4. Debug Sessions ----

    fun observeDebugSessions(): Flow<List<DebugSession>> = observeQuery(
        path = "debug_sessions",
        queryBuilder = { uid -> db.collection("debug_sessions").whereEqualTo("userId", uid) },
        mapper = { docs ->
            docs.mapNotNull { it.toObject(DebugSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }
    )

    suspend fun saveDebugSession(
        projectId: String?,
        language: String,
        code: String,
        errorMessage: String,
        result: DebugResultPayload
    ): Result<String> {
        val docId = "dbg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "debug_sessions/$docId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "projectId" to projectId?.takeIf { it.isNotBlank() },
                "language" to language.take(40),
                "code" to code.take(50000),
                "errorMessage" to errorMessage.take(4000),
                "rootCause" to result.rootCause.take(6000),
                "steps" to result.steps.take(25),
                "fixedCode" to result.fixedCode.take(50000),
                "status" to "open",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("debug_sessions").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun resolveDebugSession(sessionId: String): Result<Unit> {
        val path = "debug_sessions/$sessionId"
        return try {
            requireUserId()
            db.collection("debug_sessions").document(sessionId).update(
                mapOf(
                    "status" to "resolved",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteDebugSession(sessionId: String): Result<Unit> = deleteDoc("debug_sessions", sessionId)

    // ---- 5. Flowcharts ----

    fun observeFlowcharts(): Flow<List<Flowchart>> = observeQuery(
        path = "flowcharts",
        queryBuilder = { uid -> db.collection("flowcharts").whereEqualTo("userId", uid) },
        mapper = { docs ->
            docs.mapNotNull { it.toObject(Flowchart::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.createdAt?.seconds ?: 0L }
        }
    )

    suspend fun saveFlowchart(
        projectId: String?,
        language: String,
        sourceCode: String,
        result: FlowchartResultPayload
    ): Result<String> {
        val docId = "fc_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "flowcharts/$docId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "projectId" to projectId?.takeIf { it.isNotBlank() },
                "title" to result.title.take(120),
                "language" to language.take(40),
                "sourceCode" to sourceCode.take(50000),
                "nodes" to result.nodes.map { mapOf("id" to it.id, "label" to it.label, "type" to it.type) },
                "edges" to result.edges.map { mapOf("from" to it.from, "to" to it.to, "label" to it.label) },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("flowcharts").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteFlowchart(flowchartId: String): Result<Unit> = deleteDoc("flowcharts", flowchartId)

    // ---- 6. Practice Sessions ----

    fun observePracticeSessions(): Flow<List<PracticeSession>> = observeQuery(
        path = "practice_sessions",
        queryBuilder = { uid -> db.collection("practice_sessions").whereEqualTo("userId", uid) },
        mapper = { docs ->
            docs.mapNotNull { it.toObject(PracticeSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }
    )

    suspend fun createPracticeSession(
        topic: String,
        language: String,
        difficulty: String,
        prompt: String
    ): Result<String> {
        val docId = "prac_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "practice_sessions/$docId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "topic" to topic.trim().take(100),
                "language" to language.take(40),
                "difficulty" to difficulty,
                "prompt" to prompt.take(4000),
                "userSolution" to "",
                "feedback" to "",
                "score" to 0L,
                "status" to "in_progress",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("practice_sessions").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun completePracticeSession(
        sessionId: String,
        userSolution: String,
        eval: PracticeEvaluationPayload
    ): Result<Unit> {
        val path = "practice_sessions/$sessionId"
        return try {
            requireUserId()
            db.collection("practice_sessions").document(sessionId).update(
                mapOf(
                    "userSolution" to userSolution.take(30000),
                    "feedback" to eval.feedback.take(8000),
                    "score" to eval.score.coerceIn(0L, 100L),
                    "status" to "completed",
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deletePracticeSession(sessionId: String): Result<Unit> = deleteDoc("practice_sessions", sessionId)

    // ---- 7. Conversations & Messages ----

    fun observeConversations(): Flow<List<Conversation>> = observeQuery(
        path = "conversations",
        queryBuilder = { uid -> db.collection("conversations").whereEqualTo("userId", uid) },
        mapper = { docs ->
            docs.mapNotNull { it.toObject(Conversation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedByDescending { it.updatedAt?.seconds ?: 0L }
        }
    )

    fun observeMessages(conversationId: String): Flow<List<ConversationMessage>> = observeQuery(
        path = "conversations/$conversationId/messages",
        queryBuilder = { uid ->
            db.collection("conversations").document(conversationId)
                .collection("messages")
                .whereEqualTo("userId", uid)
        },
        mapper = { docs ->
            docs.mapNotNull { it.toObject(ConversationMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .sortedBy { it.createdAt?.toDate()?.time ?: 0L }
        }
    )

    suspend fun createConversation(title: String, topic: String, projectId: String? = null): Result<String> {
        val docId = "conv_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "conversations/$docId"
        return try {
            val uid = requireUserId()
            val payload = mapOf(
                "userId" to uid,
                "projectId" to projectId?.takeIf { it.isNotBlank() },
                "title" to title.trim().ifBlank { "Tutor Session" }.take(120),
                "topic" to topic.trim().ifBlank { "General Coding" }.take(100),
                "messageCount" to 0L,
                "lastMessagePreview" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("conversations").document(docId).set(payload).await()
            Result.success(docId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun appendMessage(
        conversationId: String,
        role: String,
        content: String,
        modelUsed: String? = null,
        nextMessageCount: Long
    ): Result<String> {
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        val path = "conversations/$conversationId/messages/$msgId"
        return try {
            val uid = requireUserId()
            val cleanContent = content.trim().take(20000)
            require(cleanContent.isNotEmpty()) { "Message content cannot be empty." }
            val batch = db.batch()
            val convRef = db.collection("conversations").document(conversationId)
            val msgRef = convRef.collection("messages").document(msgId)
            val msgPayload = mapOf(
                "userId" to uid,
                "role" to role,
                "content" to cleanContent,
                "modelUsed" to modelUsed?.take(80),
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            batch.set(msgRef, msgPayload)
            batch.update(
                convRef,
                mapOf(
                    "messageCount" to nextMessageCount,
                    "lastMessagePreview" to cleanContent.replace("\n", " ").take(280),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )
            batch.commit().await()
            Result.success(msgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // ---- 8. Usage Tracking ----

    fun observeTodayUsage(): Flow<UsageRecord?> = flow {
        val uid = requireUserId()
        val dateKey = todayDateKey()
        val usageId = "${uid}_$dateKey"
        val path = "usage/$usageId"
        emitAll(
            db.collection("usage").document(usageId)
                .snapshots()
                .map { snap -> snap.toObject(UsageRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }
                .catch { error ->
                    val fsError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsError == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsError ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    suspend fun incrementUsage(category: UsageCategory, dailyLimit: Long): Result<UsageRecord> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in."))
        val dateKey = todayDateKey()
        val usageId = "${uid}_$dateKey"
        val path = "usage/$usageId"
        return try {
            val docRef = db.collection("usage").document(usageId)
            val snap = docRef.get().await()
            val limit = dailyLimit.coerceIn(1L, 100L)
            if (!snap.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "dateKey" to dateKey,
                    "requestCount" to 1L,
                    "analysisCount" to if (category == UsageCategory.ANALYSIS) 1L else 0L,
                    "debugCount" to if (category == UsageCategory.DEBUG) 1L else 0L,
                    "flowchartCount" to if (category == UsageCategory.FLOWCHART) 1L else 0L,
                    "tutorCount" to if (category == UsageCategory.TUTOR) 1L else 0L,
                    "screenshotCount" to if (category == UsageCategory.SCREENSHOT) 1L else 0L,
                    "dailyLimit" to limit,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(payload, SetOptions.merge()).await()
                Result.success(
                    UsageRecord(
                        id = usageId,
                        userId = uid,
                        dateKey = dateKey,
                        requestCount = 1L,
                        analysisCount = payload["analysisCount"] as Long,
                        debugCount = payload["debugCount"] as Long,
                        flowchartCount = payload["flowchartCount"] as Long,
                        tutorCount = payload["tutorCount"] as Long,
                        screenshotCount = payload["screenshotCount"] as Long,
                        dailyLimit = limit
                    )
                )
            } else {
                val current = (snap.data?.get("requestCount") as? Number)?.toLong() ?: 0L
                val docLimit = (snap.data?.get("dailyLimit") as? Number)?.toLong() ?: limit
                if (current >= docLimit) {
                    return Result.failure(IllegalStateException("Daily AI quota reached ($current/$docLimit)."))
                }
                val categoryKey = when (category) {
                    UsageCategory.ANALYSIS -> "analysisCount"
                    UsageCategory.DEBUG -> "debugCount"
                    UsageCategory.FLOWCHART -> "flowchartCount"
                    UsageCategory.TUTOR -> "tutorCount"
                    UsageCategory.SCREENSHOT -> "screenshotCount"
                }
                docRef.update(
                    mapOf(
                        "requestCount" to FieldValue.increment(1L),
                        categoryKey to FieldValue.increment(1L),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(
                    UsageRecord(
                        id = usageId,
                        userId = uid,
                        dateKey = dateKey,
                        requestCount = current + 1L,
                        dailyLimit = docLimit
                    )
                )
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    /**
     * Deletes all owner-deletable Firestore documents before deleting the Firebase Auth user.
     * Note: `usage` documents are intentionally retained (`allow delete: if false` in firestore.rules)
     * to prevent quota bypass and contain no profile PII beyond the opaque UID + date key.
     */
    suspend fun deleteAllUserData(uid: String): Result<Unit> {
        return try {
            // 1. Delete conversation messages subcollections first, then conversations
            val convSnap = db.collection("conversations").whereEqualTo("userId", uid).get().await()
            for (convDoc in convSnap.documents) {
                val msgSnap = convDoc.reference.collection("messages").whereEqualTo("userId", uid).get().await()
                commitDeletesInChunks(msgSnap.documents.map { it.reference })
            }
            commitDeletesInChunks(convSnap.documents.map { it.reference })

            // 2. Delete top-level user-owned collections
            val collections = listOf("analyses", "debug_sessions", "flowcharts", "practice_sessions", "projects")
            for (col in collections) {
                val snap = db.collection(col).whereEqualTo("userId", uid).get().await()
                commitDeletesInChunks(snap.documents.map { it.reference })
            }

            // 3. Delete profile document last
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "users/$uid")
            Result.failure(e)
        }
    }

    private suspend fun commitDeletesInChunks(refs: List<com.google.firebase.firestore.DocumentReference>) {
        refs.chunked(400).forEach { chunk ->
            val batch = db.batch()
            chunk.forEach { batch.delete(it) }
            batch.commit().await()
        }
    }

    private suspend fun deleteDoc(collection: String, docId: String): Result<Unit> {
        val path = "$collection/$docId"
        return try {
            requireUserId()
            db.collection(collection).document(docId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    companion object {
        private fun createConfiguredFirestore(appContext: Context): FirebaseFirestore {
            val dbId = appContext.getString(R.string.firestore_database_id)
            val instance = FirebaseFirestore.getInstance(dbId)
            try {
                instance.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(persistentCacheSettings {})
                }
            } catch (e: IllegalStateException) {
                Log.d(TAG, "Firestore settings already initialized: ${e.message}")
            }
            return instance
        }
    }
}
