package com.example.ui.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

val vetAnimalSpeciesOptions: List<String> = listOf(
    "أليف (قط/كلب)",
    "أبقار",
    "أغنام",
    "ماعز",
    "إبل",
    "خيول",
    "دواجن",
    "أخرى",
)

@Keep
@IgnoreExtraProperties
data class OwnerAnimalRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val name: String = "",
    val species: String = vetAnimalSpeciesOptions.first(),
    val breed: String = "",
    val ageText: String = "",
    val weightKg: Double = 0.0,
    val notes: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class AnimalCheckupRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val animalId: String = "",
    val serviceTier: String = VetServiceTier.CONSULTATION.wireValue,
    val examTypeLabel: String = VetServiceTier.CONSULTATION.arabicTitle,
    val vetName: String = "",
    val findings: String = "",
    val treatment: String = "",
    val costSdg: Long = 0L,
    val checkupDateLabel: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val tier: VetServiceTier
        get() = VetServiceTier.fromWire(serviceTier)
}
