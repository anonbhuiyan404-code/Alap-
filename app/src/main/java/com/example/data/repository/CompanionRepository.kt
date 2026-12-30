package com.example.data.repository

import android.content.Context
import com.example.R
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.example.data.model.ChatMessage
import com.example.data.model.CompanionAction
import com.example.data.model.CompanionType
import com.example.data.model.MemoryCategory
import com.example.data.model.MemoryItem
import com.example.data.model.UserGender
import com.example.data.model.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.security.MessageDigest

class CompanionRepository(private val db: FirebaseFirestore) {

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String =
        auth.currentUser?.uid?.takeIf { it.isNotBlank() }
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun unwrapAndLog(
        error: Throwable,
        operation: OperationType,
        path: String,
        uid: String
    ): Nothing {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val ex = firestoreError ?: (error as? Exception)
        if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, operation, path)
        }
        throw error
    }

    fun observeProfile(uid: String): Flow<UserProfile?> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(
                        UserProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> unwrapAndLog(error, OperationType.GET, path, uid) }
        )
    }

    suspend fun ensureProfileExists(displayName: String?): Result<UserProfile> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val snapshot = docRef.get().await()
            if (snapshot.exists()) {
                val existing = snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                )
                if (existing != null) return Result.success(existing)
            }
            val safeName = displayName.orEmpty().trim().take(80)
            val payload = buildMap<String, Any> {
                put("userId", uid)
                if (safeName.isNotEmpty()) put("displayName", safeName)
                put("gender", UserGender.UNSET.id)
                put("activeCompanion", CompanionType.MAYA.id)
                put("saveMemoryEnabled", true)
                put("createdAt", FieldValue.serverTimestamp())
                put("updatedAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(
                UserProfile(
                    id = uid,
                    userId = uid,
                    displayName = safeName,
                    gender = UserGender.UNSET.id,
                    activeCompanion = CompanionType.MAYA.id,
                    saveMemoryEnabled = true
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setGenderAndInitialCompanion(gender: UserGender): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            val companion = gender.initialCompanion()
            docRef.update(
                mapOf(
                    "gender" to gender.id,
                    "activeCompanion" to companion.id,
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

    suspend fun switchCompanion(companion: CompanionType): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "activeCompanion" to companion.id,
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

    suspend fun setSaveMemoryEnabled(enabled: Boolean): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "saveMemoryEnabled" to enabled,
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

    fun observeMemories(uid: String): Flow<List<MemoryItem>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/memories"
        emitAll(
            db.collection("users").document(uid).collection("memories")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        MemoryItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> unwrapAndLog(error, OperationType.LIST, path, uid) }
        )
    }

    /**
     * Deduplicates and updates lasting facts by deterministic ID built from category + memoryKey.
     */
    suspend fun upsertMemory(
        categoryRaw: String,
        keyRaw: String,
        valueRaw: String,
        sourceCompanion: String
    ): Result<Unit> {
        val category = MemoryCategory.fromId(categoryRaw)
        val cleanKey = keyRaw.trim().take(80).ifEmpty { category.id }
        val cleanValue = valueRaw.trim().take(400)
        if (cleanValue.isEmpty()) return Result.success(Unit)

        val safeSource = when (sourceCompanion.lowercase()) {
            "maya", "sami", "user" -> sourceCompanion.lowercase()
            else -> "maya"
        }

        val docId = memoryDocId(category.id, cleanKey)
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$docId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("memories").document(docId)
            docPath = docRef.path

            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(
                    mapOf(
                        "category" to category.id,
                        "memoryKey" to cleanKey,
                        "value" to cleanValue,
                        "sourceCompanion" to safeSource,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            } else {
                docRef.set(
                    mapOf(
                        "userId" to uid,
                        "category" to category.id,
                        "memoryKey" to cleanKey,
                        "value" to cleanValue,
                        "sourceCompanion" to safeSource,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateMemory(
        memoryId: String,
        category: MemoryCategory,
        memoryKey: String,
        value: String
    ): Result<Unit> {
        val cleanKey = memoryKey.trim().take(80).ifEmpty { category.id }
        val cleanValue = value.trim().take(400)
        require(memoryId.isNotBlank()) { "Memory ID must not be blank" }
        require(cleanValue.isNotBlank()) { "Memory value must not be blank" }

        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid)
                .collection("memories").document(memoryId)
            docPath = docRef.path
            docRef.update(
                mapOf(
                    "category" to category.id,
                    "memoryKey" to cleanKey,
                    "value" to cleanValue,
                    "sourceCompanion" to "user",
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

    suspend fun deleteMemory(memoryId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories/$memoryId"
        return try {
            val uid = requireUserId()
            require(memoryId.isNotBlank()) { "Memory ID must not be blank" }
            val docRef = db.collection("users").document(uid)
                .collection("memories").document(memoryId)
            docPath = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllMemories(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/memories"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("memories")
            path = col.path
            val snapshot = col.get().await()
            snapshot.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    fun observeMessages(uid: String): Flow<List<ChatMessage>> = flow {
        require(uid.isNotBlank()) { "UID must not be blank" }
        val path = "users/$uid/messages"
        emitAll(
            db.collection("users").document(uid).collection("messages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error -> unwrapAndLog(error, OperationType.LIST, path, uid) }
        )
    }

    suspend fun addMessage(
        companion: CompanionType,
        role: String,
        text: String,
        action: CompanionAction? = null,
        styleNote: String? = null,
        ttsText: String? = null
    ): Result<Unit> {
        val cleanText = text.trim().take(2000)
        if (cleanText.isEmpty()) return Result.success(Unit)
        val safeRole = if (role == "model") "model" else "user"

        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val docRef = db.collection("users").document(uid).collection("messages").document()
            docPath = docRef.path
            val payload = buildMap<String, Any> {
                put("userId", uid)
                put("companion", companion.id)
                put("role", safeRole)
                put("text", cleanText)
                if (action != null) put("action", action.id)
                val cleanStyle = styleNote?.trim()?.take(64)
                if (!cleanStyle.isNullOrEmpty()) put("styleNote", cleanStyle)
                val cleanTts = ttsText?.trim()?.take(2400)
                if (!cleanTts.isNullOrEmpty()) put("ttsText", cleanTts)
                put("createdAt", FieldValue.serverTimestamp())
            }
            docRef.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun clearAllMessages(): Result<Unit> {
        var path = "users/${auth.currentUser?.uid ?: "unauthenticated"}/messages"
        return try {
            val uid = requireUserId()
            val col = db.collection("users").document(uid).collection("messages")
            path = col.path
            val snapshot = col.get().await()
            snapshot.documents.chunked(400).forEach { chunk ->
                val batch = db.batch()
                chunk.forEach { doc -> batch.delete(doc.reference) }
                batch.commit().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    private fun memoryDocId(category: String, key: String): String {
        val ascii = "${category}_${key.lowercase()}"
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
        val digest = MessageDigest.getInstance("SHA-256")
            .digest("${category}:${key.lowercase().trim()}".toByteArray(Charsets.UTF_8))
        val hash = digest.take(6).joinToString("") { "%02x".format(it) }
        val prefix = ascii.take(40).ifEmpty { category }
        return "${prefix}_$hash"
    }
}
