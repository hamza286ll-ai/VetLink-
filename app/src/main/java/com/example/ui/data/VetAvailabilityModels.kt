package com.example.ui.data

import androidx.annotation.Keep
import com.example.ui.util.VetLinkLocationHelper
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp
import java.util.Calendar
import java.util.Date

enum class VetPresenceStatus(val wireValue: String, val arabicLabel: String) {
    AVAILABLE("available", "متاح الآن"),
    BUSY("busy", "مشغول في استشارة"),
    OFFLINE("offline", "غير متصل");

    companion object {
        fun fromWire(raw: String?): VetPresenceStatus {
            return entries.firstOrNull { it.wireValue == raw } ?: OFFLINE
        }
    }
}

enum class AutoOffTimerMode(val wireValue: String, val arabicLabel: String, val durationMs: Long?) {
    MANUAL("manual", "حتى الإيقاف يدويًا", null),
    ONE_HOUR("one_hour", "بعد ساعة", 60L * 60L * 1000L),
    THREE_HOURS("three_hours", "بعد 3 ساعات", 3L * 60L * 60L * 1000L);

    companion object {
        fun fromWire(raw: String?): AutoOffTimerMode {
            return entries.firstOrNull { it.wireValue == raw } ?: MANUAL
        }
    }
}

@Keep
@IgnoreExtraProperties
data class VetProfileRecord(
    @DocumentId val id: String = "",
    val ownerUid: String = "",
    val displayName: String = "",
    val region: String = "الخرطوم",
    val specialty: String = "طب بيطري عام",
    @get:PropertyName("isAvailable")
    @PropertyName("isAvailable")
    val isAvailable: Boolean = false,
    val status: String = VetPresenceStatus.OFFLINE.wireValue,
    val previousStatus: String = VetPresenceStatus.OFFLINE.wireValue,
    @get:PropertyName("isVerified")
    @PropertyName("isVerified")
    val isVerified: Boolean = false,
    val latitude: Double = 15.5007,
    val longitude: Double = 32.5599,
    @ServerTimestamp val availableSince: Timestamp? = null,
    @ServerTimestamp val lastOnlineAt: Timestamp? = null,
    val autoOffAt: Timestamp? = null,
    val autoOffMode: String = AutoOffTimerMode.MANUAL.wireValue,
    val onlineSecondsToday: Long = 0L,
    val requestsReceivedToday: Long = 0L,
    val requestsMissedToday: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val presenceStatus: VetPresenceStatus
        get() = VetPresenceStatus.fromWire(status)

    val timerMode: AutoOffTimerMode
        get() = AutoOffTimerMode.fromWire(autoOffMode)
}

@Keep
@IgnoreExtraProperties
data class ServiceRequestRecord(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val assignedVetId: String? = null,
    val region: String = "الخرطوم",
    val categoryId: String = "doctors",
    val description: String = "",
    val ownerLatitude: Double = 15.5007,
    val ownerLongitude: Double = 32.5599,
    val status: String = "open",
    val scheduledFor: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

data class MatchedVetResult(
    val vet: VetProfileRecord,
    val distanceKm: Double,
)

object VetAvailabilityLogic {
    const val MAX_MATCH_RADIUS_KM: Double = 15.0
    const val INACTIVITY_OFFLINE_MS: Long = 30L * 60L * 1000L

    /**
     * Filters and sorts vets eligible to receive a NEW request:
     * ONLY where isAvailable == true AND status == "available" AND isVerified == true AND distance <= 15 km.
     * Offline and busy vets are strictly excluded.
     */
    fun matchAvailableVetsWithin15Km(
        ownerLat: Double,
        ownerLon: Double,
        vets: List<VetProfileRecord>,
        maxRadiusKm: Double = MAX_MATCH_RADIUS_KM,
    ): List<MatchedVetResult> {
        return vets
            .asSequence()
            .filter { vet ->
                vet.isVerified &&
                    vet.isAvailable &&
                    vet.presenceStatus == VetPresenceStatus.AVAILABLE
            }
            .map { vet ->
                MatchedVetResult(
                    vet = vet,
                    distanceKm = VetLinkLocationHelper.haversineDistanceKm(
                        ownerLat,
                        ownerLon,
                        vet.latitude,
                        vet.longitude,
                    ),
                )
            }
            .filter { it.distanceKm <= maxRadiusKm }
            .sortedBy { it.distanceKm }
            .toList()
    }

    /**
     * Computes the next status when starting a consultation (auto-sets BUSY and saves previous status).
     */
    fun startConsultationState(current: VetPresenceStatus): Pair<VetPresenceStatus, VetPresenceStatus> {
        val savedPrevious = if (current == VetPresenceStatus.BUSY) {
            VetPresenceStatus.AVAILABLE
        } else {
            current
        }
        return VetPresenceStatus.BUSY to savedPrevious
    }

    /**
     * Computes the restored status when finishing a consultation.
     */
    fun finishConsultationState(previous: VetPresenceStatus): VetPresenceStatus {
        return if (previous == VetPresenceStatus.AVAILABLE) {
            VetPresenceStatus.AVAILABLE
        } else {
            VetPresenceStatus.OFFLINE
        }
    }

    /**
     * Computes tomorrow at 9:00 AM local time for the "Schedule for later" option.
     */
    fun tomorrowAt9Am(nowMillis: Long = System.currentTimeMillis()): Date {
        val calendar = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return calendar.time
    }

    fun computeAutoOffTimestamp(mode: AutoOffTimerMode, nowMillis: Long = System.currentTimeMillis()): Timestamp? {
        val delta = mode.durationMs ?: return null
        return Timestamp(Date(nowMillis + delta))
    }

    fun formatOnlineDurationArabic(seconds: Long): String {
        val safeSeconds = seconds.coerceAtLeast(0L)
        val hours = safeSeconds / 3600L
        val minutes = (safeSeconds % 3600L) / 60L
        return when {
            hours > 0L && minutes > 0L -> "$hours س $minutes د"
            hours > 0L -> "$hours س"
            else -> "$minutes د"
        }
    }
}
