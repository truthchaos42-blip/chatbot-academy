package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class AcademyRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun workspaceDocRef(userId: String) =
        db.collection("users").document(userId).collection("workspace").document("config")

    private fun customRulesCollection(userId: String) =
        db.collection("users").document(userId).collection("custom_rules")

    private fun kbSourcesCollection(userId: String) =
        db.collection("users").document(userId).collection("kb_sources")

    fun observeWorkspaceConfig(userId: String): Flow<WorkspaceConfigDoc?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/workspace/config"
        emitAll(
            workspaceDocRef(uid)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            WorkspaceConfigDoc::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    logScopedFlowError(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeCustomRules(userId: String): Flow<List<CustomRuleDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/custom_rules"
        emitAll(
            customRulesCollection(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CustomRuleDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logScopedFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeKbSources(userId: String): Flow<List<KnowledgeSourceDoc>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch." }
        val path = "users/$uid/kb_sources"
        emitAll(
            kbSourcesCollection(uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        KnowledgeSourceDoc::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    logScopedFlowError(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    suspend fun saveWorkspaceConfig(
        userId: String,
        config: WorkspaceConfigDoc,
        docAlreadyExists: Boolean
    ): Result<Unit> {
        val path = "users/$userId/workspace/config"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }

            val safeBotMode = if (config.botMode == "llm") "llm" else "rule"
            val safeSearch = if (config.searchMethod == "embeddings") "embeddings" else "exact"
            val safePrompt = config.systemPrompt.take(6000)
            val safeNotes = config.kbNotes.take(40000)
            val safeTemp = config.temperature.coerceIn(0.0, 1.0)
            val safeTopP = config.topP.coerceIn(0.0, 1.0)
            val safeFreq = config.frequencyPenalty.coerceIn(-2.0, 2.0)
            val safePres = config.presencePenalty.coerceIn(-2.0, 2.0)
            val safePersonaIdx = config.personaIndex.coerceIn(0, 20)
            val safeNotesIdx = config.notesPresetIndex.coerceIn(0, 20)
            val safeEvalScore = config.evalScore.coerceIn(0, 4)
            val safeModules = config.completedModules.distinct().take(10)
            val safeQuiz = config.quizAnswers.take(10)

            val docRef = workspaceDocRef(uid)
            val existsOnServer = if (docAlreadyExists) true else docRef.get().await().exists()

            if (!existsOnServer) {
                val createPayload = mapOf(
                    "userId" to uid,
                    "botMode" to safeBotMode,
                    "liveGeminiEnabled" to config.liveGeminiEnabled,
                    "systemPrompt" to safePrompt,
                    "personaIndex" to safePersonaIdx,
                    "temperature" to safeTemp,
                    "topP" to safeTopP,
                    "frequencyPenalty" to safeFreq,
                    "presencePenalty" to safePres,
                    "searchMethod" to safeSearch,
                    "kbNotes" to safeNotes,
                    "notesPresetIndex" to safeNotesIdx,
                    "calcToolEnabled" to config.calcToolEnabled,
                    "clockToolEnabled" to config.clockToolEnabled,
                    "completedModules" to safeModules,
                    "evalScore" to safeEvalScore,
                    "quizAnswers" to safeQuiz,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.set(createPayload).await()
            } else {
                val updatePayload = mapOf(
                    "botMode" to safeBotMode,
                    "liveGeminiEnabled" to config.liveGeminiEnabled,
                    "systemPrompt" to safePrompt,
                    "personaIndex" to safePersonaIdx,
                    "temperature" to safeTemp,
                    "topP" to safeTopP,
                    "frequencyPenalty" to safeFreq,
                    "presencePenalty" to safePres,
                    "searchMethod" to safeSearch,
                    "kbNotes" to safeNotes,
                    "notesPresetIndex" to safeNotesIdx,
                    "calcToolEnabled" to config.calcToolEnabled,
                    "clockToolEnabled" to config.clockToolEnabled,
                    "completedModules" to safeModules,
                    "evalScore" to safeEvalScore,
                    "quizAnswers" to safeQuiz,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
                docRef.update(updatePayload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun addCustomRule(
        userId: String,
        keywords: List<String>,
        reply: String
    ): Result<Unit> {
        var docPath = "users/$userId/custom_rules"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }

            val cleanedKeywords = keywords
                .map { it.trim().lowercase().take(60) }
                .filter { it.isNotEmpty() }
                .distinct()
                .take(10)
            require(cleanedKeywords.isNotEmpty()) { "At least one keyword is required." }

            val cleanedReply = reply.trim().take(500)
            require(cleanedReply.isNotEmpty()) { "Bot reply cannot be blank." }

            val docRef = customRulesCollection(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "keywords" to cleanedKeywords,
                "reply" to cleanedReply,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCustomRule(userId: String, ruleId: String): Result<Unit> {
        val docPath = "users/$userId/custom_rules/$ruleId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(ruleId.isNotBlank()) { "Rule ID cannot be blank." }
            customRulesCollection(uid).document(ruleId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addKnowledgeSource(
        userId: String,
        ingested: IngestedDocument
    ): Result<Unit> {
        var docPath = "users/$userId/kb_sources"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }

            val allowedTypes = setOf("TXT", "PDF", "DOCX", "URL")
            val safeType = if (ingested.sourceType in allowedTypes) ingested.sourceType else "TXT"
            val safeTitle = ingested.title.trim().ifEmpty { "Uploaded Source" }.take(200)
            val safeOrigin = ingested.origin.trim().ifEmpty { safeTitle }.take(1000)
            val safeContent = ingested.extractedContent.trim().take(30000)
            require(safeContent.isNotEmpty()) { "No readable text could be extracted from this source." }
            val safeLines = ingested.lineCount.coerceIn(0, 2000)

            val docRef = kbSourcesCollection(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "title" to safeTitle,
                "sourceType" to safeType,
                "origin" to safeOrigin,
                "extractedContent" to safeContent,
                "lineCount" to safeLines,
                "enabled" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleKnowledgeSource(
        userId: String,
        sourceId: String,
        enabled: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/kb_sources/$sourceId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user update." }
            require(sourceId.isNotBlank()) { "Source ID cannot be blank." }
            kbSourcesCollection(uid).document(sourceId).update(
                mapOf(
                    "enabled" to enabled,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun refreshKnowledgeSource(
        userId: String,
        sourceId: String,
        ingested: IngestedDocument
    ): Result<Unit> {
        val docPath = "users/$userId/kb_sources/$sourceId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user update." }
            require(sourceId.isNotBlank()) { "Source ID cannot be blank." }
            val safeTitle = ingested.title.trim().ifEmpty { "Scraped Website" }.take(200)
            val safeContent = ingested.extractedContent.trim().take(30000)
            require(safeContent.isNotEmpty()) { "No readable text could be extracted from this URL." }
            val safeLines = ingested.lineCount.coerceIn(0, 2000)
            kbSourcesCollection(uid).document(sourceId).update(
                mapOf(
                    "title" to safeTitle,
                    "extractedContent" to safeContent,
                    "lineCount" to safeLines,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteKnowledgeSource(userId: String, sourceId: String): Result<Unit> {
        val docPath = "users/$userId/kb_sources/$sourceId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user delete." }
            require(sourceId.isNotBlank()) { "Source ID cannot be blank." }
            kbSourcesCollection(uid).document(sourceId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun logScopedFlowError(
        error: Throwable,
        op: OperationType,
        path: String,
        uid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }
}
