package com.example.ui.data

import android.content.Context
import com.example.R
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class OwnerAnimalRepository(private val db: FirebaseFirestore) {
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

    fun observeOwnAnimals(): Flow<List<OwnerAnimalRecord>> = flow {
        val uid = requireUserId()
        val path = "owners/$uid/animals"
        emitAll(
            db.collection("owners").document(uid)
                .collection("animals")
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        OwnerAnimalRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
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

    fun observeCheckupsForAnimal(animalId: String): Flow<List<AnimalCheckupRecord>> = flow {
        val uid = requireUserId()
        val safeAnimalId = animalId.trim()
        require(safeAnimalId.isNotEmpty()) { "animalId must not be blank" }
        val path = "owners/$uid/animals/$safeAnimalId/checkups"
        emitAll(
            db.collection("owners").document(uid)
                .collection("animals").document(safeAnimalId)
                .collection("checkups")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        AnimalCheckupRecord::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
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

    suspend fun addAnimal(
        name: String,
        species: String,
        breed: String,
        ageText: String,
        weightKg: Double,
        notes: String,
    ): Result<String> {
        var docPath = "owners/${auth.currentUser?.uid ?: "unauthenticated"}/animals"
        return try {
            val uid = requireUserId()
            val trimmedName = name.trim()
            require(trimmedName.length in 2..60) { "Animal name must be 2-60 characters." }

            val docRef = db.collection("owners").document(uid).collection("animals").document()
            docPath = docRef.path
            val payload = mapOf(
                "ownerUid" to uid,
                "name" to trimmedName,
                "species" to species.trim().ifBlank { vetAnimalSpeciesOptions.first() }.take(40),
                "breed" to breed.trim().take(60),
                "ageText" to ageText.trim().take(30),
                "weightKg" to weightKg.coerceIn(0.0, 5000.0),
                "notes" to notes.trim().take(500),
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteAnimal(animalId: String): Result<Unit> {
        var docPath = "owners/${auth.currentUser?.uid ?: "unauthenticated"}/animals/$animalId"
        return try {
            val uid = requireUserId()
            val ref = db.collection("owners").document(uid).collection("animals").document(animalId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addCheckup(
        animalId: String,
        serviceTier: VetServiceTier,
        vetName: String,
        findings: String,
        treatment: String,
        costSdg: Int,
    ): Result<String> {
        var docPath = "owners/${auth.currentUser?.uid ?: "unauthenticated"}/animals/$animalId/checkups"
        return try {
            val uid = requireUserId()
            val trimmedFindings = findings.trim()
            require(trimmedFindings.length in 5..500) { "Findings must be 5-500 characters." }

            val dateLabel = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
            val animalRef = db.collection("owners").document(uid).collection("animals").document(animalId)
            val checkupRef = animalRef.collection("checkups").document()
            docPath = checkupRef.path

            val payload = mapOf(
                "ownerUid" to uid,
                "animalId" to animalId,
                "serviceTier" to serviceTier.wireValue,
                "examTypeLabel" to serviceTier.arabicTitle.take(60),
                "vetName" to vetName.trim().take(80),
                "findings" to trimmedFindings,
                "treatment" to treatment.trim().take(300),
                "costSdg" to costSdg.coerceIn(0, 100_000).toLong(),
                "checkupDateLabel" to dateLabel,
                "createdAt" to FieldValue.serverTimestamp(),
            )
            checkupRef.set(payload).await()
            // Bump updatedAt on the parent animal record so recently examined animals float to the top
            runCatching { animalRef.update("updatedAt", FieldValue.serverTimestamp()).await() }
            Result.success(checkupRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
