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

/**
 * Exam / service tiers ordered from cheapest to highest urgency.
 * Each tier enforces a fair min/max SDG price cap so vets cannot overcharge.
 */
enum class VetServiceTier(
    val wireValue: String,
    val arabicTitle: String,
    val arabicSubtitle: String,
    val minPriceSdg: Int,
    val maxPriceSdg: Int,
    val defaultPriceSdg: Int,
    val isEmergency: Boolean = false,
) {
    CONSULTATION(
        wireValue = "consultation",
        arabicTitle = "استشارة أونلاين",
        arabicSubtitle = "الأرخص · عن بُعد (مكالمة/محادثة) بنفس المبلغ",
        minPriceSdg = 2_000,
        maxPriceSdg = 8_000,
        defaultPriceSdg = 5_000,
        isEmergency = false,
    ),
    ROUTINE(
        wireValue = "routine",
        arabicTitle = "فحوصات دورية وتطعيم",
        arabicSubtitle = "فحص عام، تطعيمات ووقاية للحيوان أو القطيع",
        minPriceSdg = 6_000,
        maxPriceSdg = 20_000,
        defaultPriceSdg = 12_000,
        isEmergency = false,
    ),
    EMERGENCY(
        wireValue = "emergency",
        arabicTitle = "حالة طارئة",
        arabicSubtitle = "عاجل · استدعاء أقرب بيطري متصل بسرعة",
        minPriceSdg = 15_000,
        maxPriceSdg = 45_000,
        defaultPriceSdg = 25_000,
        isEmergency = true,
    );

    companion object {
        fun fromWire(raw: String?): VetServiceTier {
            return entries.firstOrNull { it.wireValue == raw } ?: CONSULTATION
        }
    }
}

val vetPayoutProviderSuggestions: List<String> = listOf(
    "كاشي لايت",
    "البنك الاسلامي السوداني",
    "بنك النيل الأزرق المشرق",
    "برافو",
    "اووكاش",
    "بنكك",
    "فوري",
)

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
    // Vet direct payout destination
    val payoutAccountNumber: String = "",
    val payoutBankOrWallet: String = "",
    val payoutAccountHolder: String = "",
    // Offered service tiers & capped pricing (SDG)
    val offersConsultation: Boolean = true,
    val offersRoutine: Boolean = true,
    val offersEmergency: Boolean = true,
    val consultationPriceSdg: Long = VetServiceTier.CONSULTATION.defaultPriceSdg.toLong(),
    val routinePriceSdg: Long = VetServiceTier.ROUTINE.defaultPriceSdg.toLong(),
    val emergencyPriceSdg: Long = VetServiceTier.EMERGENCY.defaultPriceSdg.toLong(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val presenceStatus: VetPresenceStatus
        get() = VetPresenceStatus.fromWire(status)

    val timerMode: AutoOffTimerMode
        get() = AutoOffTimerMode.fromWire(autoOffMode)

    val hasPayoutInfo: Boolean
        get() = payoutAccountNumber.isNotBlank() && payoutBankOrWallet.isNotBlank()

    fun offersTier(tier: VetServiceTier): Boolean = when (tier) {
        VetServiceTier.CONSULTATION -> offersConsultation
        VetServiceTier.ROUTINE -> offersRoutine
        VetServiceTier.EMERGENCY -> offersEmergency
    }

    fun priceForTier(tier: VetServiceTier): Int = when (tier) {
        VetServiceTier.CONSULTATION -> consultationPriceSdg.toInt()
            .coerceIn(tier.minPriceSdg, tier.maxPriceSdg)
        VetServiceTier.ROUTINE -> routinePriceSdg.toInt()
            .coerceIn(tier.minPriceSdg, tier.maxPriceSdg)
        VetServiceTier.EMERGENCY -> emergencyPriceSdg.toInt()
            .coerceIn(tier.minPriceSdg, tier.maxPriceSdg)
    }
}

@Keep
@IgnoreExtraProperties
data class ServiceRequestRecord(
    @DocumentId val id: String = "",
    val ownerId: String = "",
    val assignedVetId: String? = null,
    val region: String = "الخرطوم",
    val categoryId: String = "doctors",
    val serviceTier: String = VetServiceTier.CONSULTATION.wireValue,
    val priority: String = "normal",
    val quotedPriceSdg: Long = 0L,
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

sealed interface PriceValidationResult {
    data class Valid(val amountSdg: Int) : PriceValidationResult
    data class Invalid(val errorArabic: String) : PriceValidationResult
}

object VetAvailabilityLogic {
    const val MAX_MATCH_RADIUS_KM: Double = 15.0
    const val INACTIVITY_OFFLINE_MS: Long = 30L * 60L * 1000L

    fun formatSdg(amount: Int): String {
        val text = amount.coerceAtLeast(0).toString()
        val sb = StringBuilder()
        var count = 0
        for (i in text.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) sb.append(',')
            sb.append(text[i])
            count++
        }
        return "${sb.reverse()} ج.س"
    }

    /**
     * Validates a vet's exam price against the tier's fair min/max SDG cap.
     */
    fun validateServicePrice(tier: VetServiceTier, rawText: String): PriceValidationResult {
        val digits = rawText.trim().filter { it.isDigit() }
        val amount = digits.toIntOrNull()
            ?: return PriceValidationResult.Invalid("أدخل سعرًا صحيحًا بالأرقام لخدمة «${tier.arabicTitle}».")
        if (amount < tier.minPriceSdg) {
            return PriceValidationResult.Invalid(
                "الحد الأدنى لسعر «${tier.arabicTitle}» هو ${formatSdg(tier.minPriceSdg)}.",
            )
        }
        if (amount > tier.maxPriceSdg) {
            return PriceValidationResult.Invalid(
                "لا يمكن تجاوز الحد الأقصى (${formatSdg(tier.maxPriceSdg)}) لخدمة «${tier.arabicTitle}».",
            )
        }
        return PriceValidationResult.Valid(amount)
    }

    /**
     * Validates a vet's payout bank account or mobile wallet number (digits only, 6–24 digits).
     */
    fun validatePayoutAccountNumber(rawText: String): String? {
        val clean = rawText.trim().filter { it.isDigit() }
        if (clean.length !in 6..24) {
            return "يجب أن يكون رقم الحساب أو المحفظة بين 6 و24 رقمًا."
        }
        return null
    }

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
     * Returns the strictly closest online verified vet who offers emergency calls.
     * Searches across all Khartoum State localities so urgent cases always find the nearest online vet.
     */
    fun matchNearestEmergencyVet(
        ownerLat: Double,
        ownerLon: Double,
        vets: List<VetProfileRecord>,
    ): MatchedVetResult? {
        return vets
            .asSequence()
            .filter { vet ->
                vet.isVerified &&
                    vet.isAvailable &&
                    vet.presenceStatus == VetPresenceStatus.AVAILABLE &&
                    vet.offersEmergency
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
            .minByOrNull { it.distanceKm }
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
