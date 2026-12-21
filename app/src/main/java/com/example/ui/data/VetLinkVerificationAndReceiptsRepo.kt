package com.example.ui.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

const val ADMIN_EMAIL = "hamza286ll@gmail.com"

fun isAdminUser(user: FirebaseUser?): Boolean {
    val email = user?.email?.trim()?.lowercase() ?: return false
    return email == ADMIN_EMAIL && user.isEmailVerified
}

fun buildConsultationId(ownerUid: String, assignedVetId: String?): String {
    val cleanOwner = ownerUid.replace(Regex("[^a-zA-Z0-9_]"), "").take(24).ifBlank { "owner" }
    val cleanVet = (assignedVetId?.takeIf { it.isNotBlank() } ?: "general")
        .replace(Regex("[^a-zA-Z0-9_]"), "")
        .take(24)
        .ifBlank { "general" }
    return "c_${cleanOwner}_${cleanVet}"
}

@Keep
@IgnoreExtraProperties
data class PaymentReceiptRecord(
    val id: String = "",
    val ownerUid: String = "",
    val ownerEmail: String = "",
    val ownerName: String = "",
    val serviceTier: String = VetServiceTier.CONSULTATION.wireValue,
    val vetName: String = "",
    val expectedAmountSdg: Long = 0L,
    val providerName: String = "",
    val accountNumber: String = "",
    val transferReference: String = "",
    val note: String = "",
    val receiptPreviewBase64: String = "",
    val aiVerdict: String = "not_checked", // "not_checked" | "likely_valid" | "needs_review" | "suspicious"
    val aiConfidence: Long = 0L,
    val aiSummaryAr: String = "",
    val aiSummaryEn: String = "",
    val aiDetectedAmountSdg: Long? = null,
    val aiDetectedReference: String = "",
    val aiIssues: String = "",
    val status: String = "pending", // "pending" | "approved" | "rejected"
    val adminNote: String = "",
    val reviewedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class VetVerificationSubmissionRecord(
    val id: String = "",
    val applicantUid: String = "",
    val applicantEmail: String = "",
    val providerType: String = "veterinarian",
    val applicantName: String = "",
    val licenseNumber: String = "",
    val phone: String = "",
    val region: String = "الخرطوم",
    val notes: String = "",
    val documentCount: Long = 0L,
    val documentNames: String = "",
    val certificatePreviewBase64: String = "",
    val aiVerdict: String = "not_checked", // "not_checked" | "likely_valid" | "needs_review" | "suspicious"
    val aiConfidence: Long = 0L,
    val aiSummaryAr: String = "",
    val aiSummaryEn: String = "",
    val aiDetectedName: String = "",
    val aiDetectedLicense: String = "",
    val aiIssues: String = "",
    val status: String = "pending", // "pending" | "approved" | "rejected"
    val adminNote: String = "",
    val reviewedByEmail: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ConsultationMessageRecord(
    val id: String = "",
    val consultationId: String = "",
    val ownerUid: String = "",
    val assignedVetId: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderRole: String = "owner", // "owner" | "vet" | "admin"
    val text: String = "",
    val imagePreviewBase64: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
)

class VetLinkReviewRepository(private val db: FirebaseFirestore) {
    // CRITICAL: Always pass R.string.firestore_database_id (never parameterless Firebase.firestore).
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUser(): FirebaseUser {
        return auth.currentUser
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    suspend fun submitPaymentReceipt(
        serviceTier: VetServiceTier,
        vetName: String,
        expectedAmountSdg: Int,
        providerName: String,
        accountNumber: String,
        transferReference: String,
        note: String,
        receiptPreviewBase64: String,
        aiResult: ReceiptAiCheckResult?,
    ): Result<String> {
        var docPath = "paymentReceipts"
        return try {
            val user = requireUser()
            val ref = db.collection("paymentReceipts").document()
            docPath = ref.path
            val payload = hashMapOf<String, Any?>(
                "ownerUid" to user.uid,
                "ownerEmail" to (user.email.orEmpty()).take(120),
                "ownerName" to (user.displayName.orEmpty().ifBlank { "مستخدم VetLink" }).take(80),
                "serviceTier" to serviceTier.wireValue,
                "vetName" to vetName.trim().take(80),
                "expectedAmountSdg" to expectedAmountSdg.coerceIn(0, 500_000).toLong(),
                "providerName" to providerName.trim().take(80),
                "accountNumber" to accountNumber.trim().take(40),
                "transferReference" to transferReference.trim().take(80),
                "note" to note.trim().take(400),
                "receiptPreviewBase64" to receiptPreviewBase64.take(240_000),
                "aiVerdict" to (aiResult?.verdict ?: "not_checked"),
                "aiConfidence" to (aiResult?.confidence?.coerceIn(0, 100)?.toLong() ?: 0L),
                "aiSummaryAr" to (aiResult?.summaryArabic.orEmpty()).take(500),
                "aiSummaryEn" to (aiResult?.summaryEnglish.orEmpty()).take(500),
                "aiDetectedAmountSdg" to aiResult?.detectedAmountSdg?.coerceIn(0, 500_000)?.toLong(),
                "aiDetectedReference" to (aiResult?.detectedReference.orEmpty()).take(80),
                "aiIssues" to (aiResult?.issues?.joinToString(" • ").orEmpty()).take(500),
                "status" to "pending",
                "adminNote" to "",
                "reviewedByEmail" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeOwnPaymentReceipts(): Flow<List<PaymentReceiptRecord>> = flow {
        val user = requireUser()
        val path = "paymentReceipts"
        emitAll(
            db.collection("paymentReceipts")
                .whereEqualTo("ownerUid", user.uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(PaymentReceiptRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == user.uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeAllPaymentReceiptsForAdmin(): Flow<List<PaymentReceiptRecord>> = flow {
        val user = requireUser()
        val path = "paymentReceipts"
        emitAll(
            db.collection("paymentReceipts")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(PaymentReceiptRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == user.uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun updatePaymentReceiptDecision(
        receiptId: String,
        status: String,
        adminNote: String,
    ): Result<Unit> {
        val docPath = "paymentReceipts/$receiptId"
        return try {
            val user = requireUser()
            require(status in setOf("pending", "approved", "rejected")) { "Invalid receipt status." }
            db.collection("paymentReceipts").document(receiptId)
                .update(
                    mapOf(
                        "status" to status,
                        "adminNote" to adminNote.trim().take(300),
                        "reviewedByEmail" to user.email.orEmpty().take(120),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun submitVetVerification(
        providerType: String,
        applicantName: String,
        licenseNumber: String,
        phone: String,
        region: String,
        notes: String,
        documentCount: Int,
        documentNames: List<String>,
        certificatePreviewBase64: String,
        aiResult: CertificateAiCheckResult?,
    ): Result<String> {
        var docPath = "vetVerifications"
        return try {
            val user = requireUser()
            val ref = db.collection("vetVerifications").document()
            docPath = ref.path
            val payload = hashMapOf<String, Any?>(
                "applicantUid" to user.uid,
                "applicantEmail" to user.email.orEmpty().take(120),
                "providerType" to providerType.take(40),
                "applicantName" to applicantName.trim().take(100),
                "licenseNumber" to licenseNumber.trim().take(80),
                "phone" to phone.trim().take(40),
                "region" to region.trim().ifBlank { "الخرطوم" }.take(40),
                "notes" to notes.trim().take(400),
                "documentCount" to documentCount.coerceIn(0, 20).toLong(),
                "documentNames" to documentNames.joinToString(" • ").take(400),
                "certificatePreviewBase64" to certificatePreviewBase64.take(240_000),
                "aiVerdict" to (aiResult?.verdict ?: "not_checked"),
                "aiConfidence" to (aiResult?.confidence?.coerceIn(0, 100)?.toLong() ?: 0L),
                "aiSummaryAr" to (aiResult?.summaryArabic.orEmpty()).take(500),
                "aiSummaryEn" to (aiResult?.summaryEnglish.orEmpty()).take(500),
                "aiDetectedName" to (aiResult?.detectedName.orEmpty()).take(100),
                "aiDetectedLicense" to (aiResult?.detectedLicenseNumber.orEmpty()).take(80),
                "aiIssues" to (aiResult?.issues?.joinToString(" • ").orEmpty()).take(500),
                "status" to "pending",
                "adminNote" to "",
                "reviewedByEmail" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeOwnVetVerifications(): Flow<List<VetVerificationSubmissionRecord>> = flow {
        val user = requireUser()
        val path = "vetVerifications"
        emitAll(
            db.collection("vetVerifications")
                .whereEqualTo("applicantUid", user.uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(VetVerificationSubmissionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == user.uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    fun observeAllVetVerificationsForAdmin(): Flow<List<VetVerificationSubmissionRecord>> = flow {
        val user = requireUser()
        val path = "vetVerifications"
        emitAll(
            db.collection("vetVerifications")
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(VetVerificationSubmissionRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == user.uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun updateVetVerificationDecision(
        verificationId: String,
        status: String,
        adminNote: String,
    ): Result<Unit> {
        val docPath = "vetVerifications/$verificationId"
        return try {
            val user = requireUser()
            require(status in setOf("pending", "approved", "rejected")) { "Invalid verification status." }
            db.collection("vetVerifications").document(verificationId)
                .update(
                    mapOf(
                        "status" to status,
                        "adminNote" to adminNote.trim().take(300),
                        "reviewedByEmail" to user.email.orEmpty().take(120),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    fun observeConsultationMessages(consultationId: String): Flow<List<ConsultationMessageRecord>> = flow {
        val user = requireUser()
        val path = "consultations/$consultationId/messages"
        val baseQuery = if (isAdminUser(user)) {
            db.collection("consultations").document(consultationId).collection("messages")
        } else {
            db.collection("consultations").document(consultationId).collection("messages")
                .whereEqualTo("ownerUid", user.uid)
        }
        emitAll(
            baseQuery
                .snapshots()
                .map { snapshot ->
                    snapshot.documents.mapNotNull { doc ->
                        doc.toObject(ConsultationMessageRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                            ?.copy(id = doc.id)
                    }.sortedBy { it.createdAt?.toDate()?.time ?: Long.MAX_VALUE }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == user.uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun sendConsultationMessage(
        consultationId: String,
        assignedVetId: String,
        text: String,
        imagePreviewBase64: String = "",
    ): Result<String> {
        var docPath = "consultations/$consultationId/messages"
        return try {
            val user = requireUser()
            val trimmed = text.trim()
            require(trimmed.isNotEmpty() || imagePreviewBase64.isNotBlank()) { "Message cannot be empty." }
            val ref = db.collection("consultations")
                .document(consultationId)
                .collection("messages")
                .document()
            docPath = ref.path
            val role = when {
                isAdminUser(user) -> "admin"
                assignedVetId == user.uid -> "vet"
                else -> "owner"
            }
            val payload = hashMapOf<String, Any?>(
                "consultationId" to consultationId.take(80),
                "ownerUid" to user.uid,
                "assignedVetId" to assignedVetId.take(80),
                "senderUid" to user.uid,
                "senderName" to user.displayName.orEmpty().ifBlank { "مستخدم VetLink" }.take(80),
                "senderRole" to role,
                "text" to trimmed.take(1000),
                "imagePreviewBase64" to imagePreviewBase64.take(240_000),
                "createdAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
