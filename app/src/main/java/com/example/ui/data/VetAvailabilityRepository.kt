package com.example.ui.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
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
import java.util.Date

class VetAvailabilityRepository(private val db: FirebaseFirestore) {
    // CRITICAL: Always pass R.string.firestore_database_id (never parameterless Firebase.firestore).
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id),
        ),
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeOwnVetProfile(): Flow<VetProfileRecord?> = flow {
        val uid = requireUserId()
        val path = "vets/$uid"
        emitAll(
            db.collection("vets").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(VetProfileRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.GET, path)
                    }
                    throw error
                },
        )
    }

    /**
     * Queries strictly verified vets to match firestore.rules `allow list` predicate.
     */
    fun observeVerifiedVets(): Flow<List<VetProfileRecord>> = flow {
        val uid = requireUserId()
        val path = "vets"
        emitAll(
            db.collection("vets")
                .whereEqualTo("isVerified", true)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(VetProfileRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    suspend fun ensureOwnVetProfile(
        displayName: String,
        region: String,
        specialty: String,
        latitude: Double,
        longitude: Double,
    ): Result<Unit> {
        var docPath = "vets/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("vets").document(uid)
            docPath = ref.path
            val existing = ref.get().await()
            if (existing.exists()) return Result.success(Unit)

            val payload = mapOf(
                "ownerUid" to uid,
                "displayName" to displayName.trim().ifBlank { "طبيب بيطري" }.take(80),
                "region" to region.trim().ifBlank { "الخرطوم" }.take(40),
                "specialty" to specialty.trim().ifBlank { "طب بيطري عام" }.take(60),
                "isAvailable" to false,
                "status" to VetPresenceStatus.OFFLINE.wireValue,
                "previousStatus" to VetPresenceStatus.OFFLINE.wireValue,
                "isVerified" to false,
                "latitude" to latitude.coerceIn(-90.0, 90.0),
                "longitude" to longitude.coerceIn(-180.0, 180.0),
                "autoOffMode" to AutoOffTimerMode.MANUAL.wireValue,
                "onlineSecondsToday" to 0L,
                "requestsReceivedToday" to 0L,
                "requestsMissedToday" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            ref.set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setAvailability(
        available: Boolean,
        timerMode: AutoOffTimerMode,
        elapsedSecondsToAdd: Long = 0L,
        currentOnlineSeconds: Long = 0L,
    ): Result<Unit> {
        var docPath = "vets/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("vets").document(uid)
            docPath = ref.path
            val updates = mutableMapOf<String, Any?>(
                "isAvailable" to available,
                "status" to if (available) VetPresenceStatus.AVAILABLE.wireValue else VetPresenceStatus.OFFLINE.wireValue,
                "previousStatus" to if (available) VetPresenceStatus.AVAILABLE.wireValue else VetPresenceStatus.OFFLINE.wireValue,
                "autoOffMode" to timerMode.wireValue,
                "autoOffAt" to if (available) VetAvailabilityLogic.computeAutoOffTimestamp(timerMode) else null,
                "onlineSecondsToday" to (currentOnlineSeconds + elapsedSecondsToAdd.coerceAtLeast(0L)).coerceIn(0L, 86400L),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (available) {
                updates["availableSince"] = FieldValue.serverTimestamp()
                updates["lastOnlineAt"] = FieldValue.serverTimestamp()
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun setConsultationBusyState(
        inConsultation: Boolean,
        currentStatus: VetPresenceStatus,
        savedPreviousStatus: VetPresenceStatus,
    ): Result<Unit> {
        var docPath = "vets/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("vets").document(uid)
            docPath = ref.path
            val nextPair = if (inConsultation) {
                VetAvailabilityLogic.startConsultationState(currentStatus)
            } else {
                val restored = VetAvailabilityLogic.finishConsultationState(savedPreviousStatus)
                restored to restored
            }
            val nextStatus = nextPair.first
            val nextPrev = nextPair.second
            val updates = mutableMapOf<String, Any?>(
                "isAvailable" to (nextStatus == VetPresenceStatus.AVAILABLE),
                "status" to nextStatus.wireValue,
                "previousStatus" to nextPrev.wireValue,
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (nextStatus == VetPresenceStatus.AVAILABLE) {
                updates["lastOnlineAt"] = FieldValue.serverTimestamp()
            }
            ref.update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sendHeartbeat(onlineSecondsToday: Long): Result<Unit> {
        var docPath = "vets/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = db.collection("vets").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "lastOnlineAt" to FieldValue.serverTimestamp(),
                    "onlineSecondsToday" to onlineSecondsToday.coerceIn(0L, 86400L),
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

    suspend fun updatePayoutAndPricing(
        payoutAccountNumber: String,
        payoutBankOrWallet: String,
        payoutAccountHolder: String,
        offersRoutine: Boolean,
        offersEmergency: Boolean,
        routinePriceSdg: Int,
        emergencyPriceSdg: Int,
    ): Result<Unit> {
        var docPath = "vets/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val cleanNumber = payoutAccountNumber.trim().filter { it.isDigit() }
            if (cleanNumber.isNotEmpty()) {
                require(cleanNumber.length in 6..24) { "Invalid payout account number length." }
            }
            val safeRoutine = routinePriceSdg.coerceIn(
                VetServiceTier.ROUTINE.minPriceSdg,
                VetServiceTier.ROUTINE.maxPriceSdg,
            )
            val safeEmergency = emergencyPriceSdg.coerceIn(
                VetServiceTier.EMERGENCY.minPriceSdg,
                VetServiceTier.EMERGENCY.maxPriceSdg,
            )
            val ref = db.collection("vets").document(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "payoutAccountNumber" to cleanNumber,
                    "payoutBankOrWallet" to payoutBankOrWallet.trim().take(60),
                    "payoutAccountHolder" to payoutAccountHolder.trim().take(80),
                    "offersRoutine" to offersRoutine,
                    "offersEmergency" to offersEmergency,
                    "routinePriceSdg" to safeRoutine.toLong(),
                    "emergencyPriceSdg" to safeEmergency.toLong(),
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

    suspend fun createServiceRequest(
        region: String,
        categoryId: String,
        description: String,
        ownerLatitude: Double,
        ownerLongitude: Double,
        scheduledForTomorrow9Am: Boolean,
        assignedVetId: String? = null,
        serviceTier: VetServiceTier = VetServiceTier.ROUTINE,
        quotedPriceSdg: Int = serviceTier.defaultPriceSdg,
    ): Result<String> {
        var docPath = "requests"
        return try {
            val uid = requireUserId()
            val trimmedDesc = description.trim()
            require(trimmedDesc.length in 5..500) { "Description must be between 5 and 500 characters." }

            val docRef = db.collection("requests").document()
            docPath = docRef.path
            val payload = mutableMapOf<String, Any?>(
                "ownerId" to uid,
                "region" to region.trim().ifBlank { "الخرطوم" }.take(40),
                "categoryId" to categoryId.trim().ifBlank { "doctors" }.take(40),
                "serviceTier" to serviceTier.wireValue,
                "priority" to if (serviceTier.isEmergency) "urgent" else "normal",
                "quotedPriceSdg" to quotedPriceSdg.coerceIn(0, VetServiceTier.EMERGENCY.maxPriceSdg).toLong(),
                "description" to trimmedDesc,
                "ownerLatitude" to ownerLatitude.coerceIn(-90.0, 90.0),
                "ownerLongitude" to ownerLongitude.coerceIn(-180.0, 180.0),
                "status" to if (scheduledForTomorrow9Am) "scheduled" else "open",
                "vetConfirmedEnRoute" to false,
                "vetPriceNote" to "",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (assignedVetId != null) {
                payload["assignedVetId"] = assignedVetId
            }
            if (scheduledForTomorrow9Am) {
                payload["scheduledFor"] = Timestamp(VetAvailabilityLogic.tomorrowAt9Am())
            }
            docRef.set(payload.filterValues { it != null }).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    fun observeOwnRequests(): Flow<List<ServiceRequestRecord>> = flow {
        val uid = requireUserId()
        val path = "requests"
        emitAll(
            db.collection("requests")
                .whereEqualTo("ownerId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ServiceRequestRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    /**
     * Queries strictly requests assigned to the authenticated veterinarian
     * to match firestore.rules `allow list` predicate (`resource.data.assignedVetId == request.auth.uid`).
     */
    fun observeAssignedRequests(): Flow<List<ServiceRequestRecord>> = flow {
        val uid = requireUserId()
        val path = "requests"
        emitAll(
            db.collection("requests")
                .whereEqualTo("assignedVetId", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(ServiceRequestRecord::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                        .sortedByDescending { it.createdAt?.toDate()?.time ?: 0L }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val ex = firestoreError ?: (error as? Exception)
                    if (ex != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(ex, OperationType.LIST, path)
                    }
                    throw error
                },
        )
    }

    /**
     * Assigned veterinarian confirms they are on the way and sends the final service price to the client.
     */
    suspend fun confirmEnRouteAndSendPrice(
        requestId: String,
        serviceTier: VetServiceTier,
        finalPriceSdg: Int,
        vetPriceNote: String = "",
    ): Result<Unit> {
        var docPath = "requests/$requestId"
        return try {
            requireUserId()
            require(requestId.isNotBlank()) { "Request ID is required." }
            val safePrice = finalPriceSdg.coerceIn(serviceTier.minPriceSdg, serviceTier.maxPriceSdg)
            val ref = db.collection("requests").document(requestId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "status" to "accepted",
                    "quotedPriceSdg" to safePrice.toLong(),
                    "vetConfirmedEnRoute" to true,
                    "vetPriceNote" to vetPriceNote.trim().take(200),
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

    suspend fun markRequestCompleted(requestId: String): Result<Unit> {
        var docPath = "requests/$requestId"
        return try {
            requireUserId()
            require(requestId.isNotBlank()) { "Request ID is required." }
            val ref = db.collection("requests").document(requestId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "status" to "completed",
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
}
