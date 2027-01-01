package com.example.data.remote

import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import com.google.android.gms.tasks.Task
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class SmsLogItem(
    val id: String = "",
    val recipientCount: Int = 0,
    val recipientsPreview: String = "",
    val senderId: String = "",
    val messageType: String = "SINGLE", // OTP, SINGLE, BROADCAST
    val messagePreview: String = "",
    val status: String = "SENT", // SENT, FAILED
    val providerMessage: String = "",
    val sentByUid: String = "",
    val sentByName: String = "",
    val scheduledAt: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

data class SmsTemplateItem(
    val id: String = "",
    val name: String = "",
    val category: String = "NOTICE", // OTP, QUIZ, REMINDER, NOTICE
    val body: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

object MnotifyCloudStore {
    private suspend fun <T> Task<T>.awaitSafe(): T? = suspendCancellableCoroutine { cont ->
        addOnCompleteListener { task ->
            if (!cont.isActive) return@addOnCompleteListener
            if (task.isSuccessful) cont.resume(task.result)
            else cont.resumeWithException(task.exception ?: RuntimeException("Firestore task failed"))
        }
    }

    fun observeSmsLogs(): Flow<List<SmsLogItem>> = flow {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            emit(emptyList())
            return@flow
        }
        val db = FirebaseFirestoreSync.requireDb()
        emitAll(
            db.collection("sms_logs")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .limit(100)
                .snapshots()
                .map { snap ->
                    snap.documents.map { doc ->
                        SmsLogItem(
                            id = doc.id,
                            recipientCount = doc.getLong("recipientCount")?.toInt() ?: 0,
                            recipientsPreview = doc.getString("recipientsPreview") ?: "",
                            senderId = doc.getString("senderId") ?: "",
                            messageType = doc.getString("messageType") ?: "SINGLE",
                            messagePreview = doc.getString("messagePreview") ?: "",
                            status = doc.getString("status") ?: "SENT",
                            providerMessage = doc.getString("providerMessage") ?: "",
                            sentByUid = doc.getString("sentByUid") ?: "",
                            sentByName = doc.getString("sentByName") ?: "",
                            scheduledAt = doc.getString("scheduledAt") ?: "",
                            timestamp = doc.getLong("timestamp") ?: 0L
                        )
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null && FirebaseFirestoreSync.hasAuthenticatedUser()) {
                        handleFirestoreError(fsErr, OperationType.LIST, "sms_logs")
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun saveSmsLog(item: SmsLogItem): Result<Unit> {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) return Result.success(Unit)
        return try {
            val payload = mapOf(
                "id" to item.id.take(128),
                "recipientCount" to item.recipientCount.coerceIn(0, 10000),
                "recipientsPreview" to item.recipientsPreview.take(300),
                "senderId" to item.senderId.take(20),
                "messageType" to item.messageType.take(20),
                "messagePreview" to item.messagePreview.take(300),
                "status" to item.status.take(20),
                "providerMessage" to item.providerMessage.take(300),
                "sentByUid" to item.sentByUid.take(128),
                "sentByName" to item.sentByName.take(120),
                "scheduledAt" to item.scheduledAt.take(40),
                "timestamp" to item.timestamp
            )
            FirebaseFirestoreSync.requireDb().collection("sms_logs").document(item.id).set(payload).awaitSafe()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, "sms_logs/${item.id}")
            Result.failure(e)
        }
    }

    fun observeTemplates(): Flow<List<SmsTemplateItem>> = flow {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            emit(emptyList())
            return@flow
        }
        val db = FirebaseFirestoreSync.requireDb()
        emitAll(
            db.collection("sms_templates")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.documents.map { doc ->
                        SmsTemplateItem(
                            id = doc.id,
                            name = doc.getString("name") ?: "",
                            category = doc.getString("category") ?: "NOTICE",
                            body = doc.getString("body") ?: "",
                            updatedAt = doc.getLong("updatedAt") ?: 0L
                        )
                    }
                }
                .catch { error ->
                    val fsErr = generateSequence(error) { it.cause }
                        .filterIsInstance<com.google.firebase.firestore.FirebaseFirestoreException>()
                        .firstOrNull()
                    if (fsErr == null && error is CancellationException) throw error
                    if (fsErr != null && FirebaseFirestoreSync.hasAuthenticatedUser()) {
                        handleFirestoreError(fsErr, OperationType.LIST, "sms_templates")
                    }
                    emit(emptyList())
                }
        )
    }

    suspend fun saveTemplate(item: SmsTemplateItem): Result<Unit> {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            return Result.failure(Exception("Sign in with Google as an Admin to save SMS templates."))
        }
        return try {
            val payload = mapOf(
                "id" to item.id.take(128),
                "name" to item.name.trim().take(120),
                "category" to item.category.take(30),
                "body" to item.body.trim().take(918),
                "updatedAt" to System.currentTimeMillis()
            )
            FirebaseFirestoreSync.requireDb().collection("sms_templates").document(item.id).set(payload).awaitSafe()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "sms_templates/${item.id}")
            Result.failure(e)
        }
    }

    suspend fun deleteTemplate(id: String): Result<Unit> {
        if (!FirebaseFirestoreSync.hasAuthenticatedUser()) {
            return Result.failure(Exception("Sign in with Google as an Admin to delete SMS templates."))
        }
        return try {
            FirebaseFirestoreSync.requireDb().collection("sms_templates").document(id).delete().awaitSafe()
            Result.success(Unit)
        } catch (ce: CancellationException) {
            throw ce
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, "sms_templates/$id")
            Result.failure(e)
        }
    }
}
