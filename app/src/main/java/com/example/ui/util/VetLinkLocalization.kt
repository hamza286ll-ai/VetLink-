package com.example.ui.util

import android.content.Context
import android.content.ContextWrapper
import android.content.res.AssetManager
import android.content.res.Configuration
import android.content.res.Resources
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.LayoutDirection
import com.example.ui.data.AutoOffTimerMode
import com.example.ui.data.PriceValidationResult
import com.example.ui.data.VetPresenceStatus
import com.example.ui.data.VetServiceTier
import com.example.ui.model.AccountRoleType
import com.example.ui.model.ComingSoonPaymentMethod
import com.example.ui.model.PaymentAccount
import com.example.ui.model.VetServiceCategory
import java.util.Locale
import kotlin.math.roundToInt

enum class AppLanguage(
    val code: String,
    val layoutDirection: LayoutDirection,
) {
    AR("ar", LayoutDirection.Rtl),
    EN("en", LayoutDirection.Ltr);

    val isEnglish: Boolean
        get() = this == EN

    fun toggled(): AppLanguage = if (this == AR) EN else AR

    companion object {
        fun fromCode(code: String?): AppLanguage {
            return if (code == EN.code) EN else AR
        }
    }
}

val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.AR }

val LocalOpenPrivacyPolicy = compositionLocalOf<() -> Unit> { {} }

object VetLinkLanguagePrefs {
    private const val PREFS_NAME = "vetlink_language_prefs"
    private const val KEY_LANG = "selected_language_code"

    fun load(context: Context): AppLanguage {
        val prefs = runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }.getOrNull() ?: return AppLanguage.AR
        return AppLanguage.fromCode(prefs.getString(KEY_LANG, AppLanguage.AR.code))
    }

    fun save(context: Context, language: AppLanguage) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_LANG, language.code)
                .apply()
        }
    }
}

fun buildLocalizedContext(baseContext: Context, language: AppLanguage): Pair<Context, Configuration> {
    val locale = Locale.forLanguageTag(language.code)
    val config = Configuration(baseContext.resources.configuration).apply {
        setLocale(locale)
        setLayoutDirection(locale)
    }
    val configContext = baseContext.createConfigurationContext(config)
    val localizedWrapper = object : ContextWrapper(baseContext) {
        override fun getResources(): Resources = configContext.resources
        override fun getAssets(): AssetManager = configContext.assets
        override fun createConfigurationContext(overrideConfiguration: Configuration): Context {
            return configContext.createConfigurationContext(overrideConfiguration)
        }
    }
    return localizedWrapper to config
}

object VetLinkTextLocalizer {
    private val regionToEnglish: Map<String, String> = mapOf(
        "الخرطوم" to "Khartoum",
        "أم درمان" to "Omdurman",
        "بحري" to "Bahri (Khartoum North)",
        "شرق النيل" to "East Nile",
        "كرري" to "Karari",
        "أمبدة" to "Ombada",
        "جبل أولياء" to "Jabal Awliya",
        "كل محليات ولاية الخرطوم" to "All Khartoum State Localities",
        "كل المناطق" to "All Areas",
    )

    private val providerToEnglish: Map<String, String> = mapOf(
        "كاشي لايت" to "Cashi Lite",
        "البنك الاسلامي السوداني" to "Sudanese Islamic Bank",
        "بنك النيل الأزرق المشرق" to "Blue Nile Mashreg Bank",
        "برافو" to "Bravo",
        "اووكاش" to "OOCash",
        "بنكك" to "Bankak",
        "فوري" to "Fawry",
    )

    private val speciesToEnglish: Map<String, String> = mapOf(
        "أليف (قط/كلب)" to "Pet (Cat/Dog)",
        "أبقار" to "Cattle",
        "أغنام" to "Sheep",
        "ماعز" to "Goats",
        "إبل" to "Camels",
        "خيول" to "Horses",
        "دواجن" to "Poultry",
        "أخرى" to "Other",
    )

    fun region(raw: String, isEnglish: Boolean): String {
        return if (isEnglish) regionToEnglish[raw] ?: raw else raw
    }

    fun provider(raw: String, isEnglish: Boolean): String {
        return if (isEnglish) providerToEnglish[raw] ?: raw else raw
    }

    fun species(raw: String, isEnglish: Boolean): String {
        return if (isEnglish) speciesToEnglish[raw] ?: raw else raw
    }

    fun distanceKm(distanceKm: Double, isEnglish: Boolean): String {
        if (!isEnglish) return VetLinkLocationHelper.formatDistanceKm(distanceKm)
        return when {
            distanceKm < 1.0 -> "Less than 1 km"
            distanceKm < 10.0 -> {
                val rounded = (distanceKm * 10.0).roundToInt() / 10.0
                "$rounded km"
            }
            else -> "${distanceKm.roundToInt()} km"
        }
    }

    fun sdg(amount: Int, isEnglish: Boolean): String {
        val text = amount.coerceAtLeast(0).toString()
        val sb = StringBuilder()
        var count = 0
        for (i in text.length - 1 downTo 0) {
            if (count > 0 && count % 3 == 0) sb.append(',')
            sb.append(text[i])
            count++
        }
        return if (isEnglish) "${sb.reverse()} SDG" else "${sb.reverse()} ج.س"
    }

    fun onlineDuration(seconds: Long, isEnglish: Boolean): String {
        val safeSeconds = seconds.coerceAtLeast(0L)
        val hours = safeSeconds / 3600L
        val minutes = (safeSeconds % 3600L) / 60L
        return if (isEnglish) {
            when {
                hours > 0L && minutes > 0L -> "${hours}h ${minutes}m"
                hours > 0L -> "${hours}h"
                else -> "${minutes}m"
            }
        } else {
            when {
                hours > 0L && minutes > 0L -> "$hours س $minutes د"
                hours > 0L -> "$hours س"
                else -> "$minutes د"
            }
        }
    }

    fun fileSize(sizeBytes: Long, isEnglish: Boolean): String {
        if (!isEnglish) return VetLinkVerificationHelper.formatFileSize(sizeBytes)
        if (sizeBytes <= 0L) return "Unknown size"
        val kb = sizeBytes / 1024.0
        return when {
            kb < 1024.0 -> "${kb.roundToInt().coerceAtLeast(1)} KB"
            else -> {
                val mb = ((kb / 1024.0) * 10.0).roundToInt() / 10.0
                "$mb MB"
            }
        }
    }

    fun priceValidationError(tier: VetServiceTier, validation: PriceValidationResult.Invalid, isEnglish: Boolean): String {
        if (!isEnglish) return validation.errorArabic
        val title = tier.displayTitle(true)
        return when {
            validation.errorArabic.contains("الحد الأدنى") ->
                "Minimum price for \"$title\" is ${sdg(tier.minPriceSdg, true)}."
            validation.errorArabic.contains("الحد الأقصى") ->
                "Price for \"$title\" cannot exceed ${sdg(tier.maxPriceSdg, true)}."
            else -> "Enter a valid numeric price for \"$title\"."
        }
    }

    fun payoutAccountError(rawText: String, isEnglish: Boolean): String? {
        val err = com.example.ui.data.VetAvailabilityLogic.validatePayoutAccountNumber(rawText) ?: return null
        return if (isEnglish) "Account or wallet number must be between 6 and 24 digits." else err
    }

    fun categoryTitle(cat: VetServiceCategory, isEnglish: Boolean): String {
        if (!isEnglish) return cat.title
        return when (cat.id) {
            "doctors" -> "Veterinarians"
            "clinics" -> "Clinics & Hospitals"
            "pharmacies" -> "Vet Pharmacies"
            "labs" -> "Veterinary Labs"
            "home-visits" -> "Home Visits"
            "livestock" -> "Livestock Care"
            else -> cat.title
        }
    }

    fun categorySubtitle(cat: VetServiceCategory, isEnglish: Boolean): String {
        if (!isEnglish) return cat.subtitle
        return when (cat.id) {
            "doctors" -> "Consultations & specialist care"
            "clinics" -> "In-clinic exams & treatment"
            "pharmacies" -> "Medicines & animal supplies"
            "labs" -> "Diagnostics & lab tests"
            "home-visits" -> "Care right where you are"
            "livestock" -> "Field care for farms & herds"
            else -> cat.subtitle
        }
    }

    fun paymentTypeLabel(account: PaymentAccount, isEnglish: Boolean): String {
        if (!isEnglish) return account.typeLabel
        return if (account.isWallet) "Mobile Wallet" else "Bank Account"
    }

    fun comingSoonSubtitle(method: ComingSoonPaymentMethod, isEnglish: Boolean): String {
        if (!isEnglish) return method.subtitle
        return when (method.id) {
            "bankak" -> "Bank of Khartoum — coming soon"
            "fawry" -> "Electronic payment — coming soon"
            else -> method.subtitle
        }
    }

    fun accountRoleLabel(role: AccountRoleType, isEnglish: Boolean): String {
        if (!isEnglish) return role.label
        return when (role) {
            AccountRoleType.OWNER -> "Animal Owner"
            AccountRoleType.PROVIDER -> "Veterinary Provider"
        }
    }

    fun documentSlotTitle(slot: DocumentSlotSpec, isEnglish: Boolean): String {
        if (!isEnglish) return slot.title
        return when (slot.id) {
            "vet_national_id" -> "Government ID Proof"
            "vet_license_cert" -> "Practice License / Degree Certificate"
            "vet_workplace_proof" -> "Workplace Proof or Syndicate Card"
            "pharmacy_owner_id" -> "Owner or Manager ID"
            "pharmacy_license" -> "Vet Pharmacy License / Commercial Reg."
            "pharmacy_pharmacist_cert" -> "Responsible Pharmacist / Vet Certificate"
            else -> slot.title
        }
    }

    fun documentSlotDescription(slot: DocumentSlotSpec, isEnglish: Boolean): String {
        if (!isEnglish) return slot.description
        return when (slot.id) {
            "vet_national_id" -> "Valid national ID card or passport for the veterinarian."
            "vet_license_cert" -> "Accredited degree certificate or official veterinary practice license."
            "vet_workplace_proof" -> "Helps speed up manual review of your clinic or coverage area."
            "pharmacy_owner_id" -> "Valid national ID or passport of the pharmacy owner or manager."
            "pharmacy_license" -> "Valid official license to operate a veterinary pharmacy."
            "pharmacy_pharmacist_cert" -> "Certificate or registration of the supervising vet or pharmacist."
            else -> slot.description
        }
    }
}

fun VetServiceTier.displayTitle(isEnglish: Boolean): String {
    if (!isEnglish) return arabicTitle
    return when (this) {
        VetServiceTier.CONSULTATION -> "Online Consultation"
        VetServiceTier.ROUTINE -> "Routine Checkup & Vaccines"
        VetServiceTier.EMERGENCY -> "Emergency Case"
    }
}

fun VetServiceTier.displaySubtitle(isEnglish: Boolean): String {
    if (!isEnglish) return arabicSubtitle
    return when (this) {
        VetServiceTier.CONSULTATION -> "Most affordable · Text consultation, no vet visit needed"
        VetServiceTier.ROUTINE -> "General exams, vaccinations & herd prevention"
        VetServiceTier.EMERGENCY -> "Urgent · Dispatch nearest online verified vet"
    }
}

fun VetPresenceStatus.displayLabel(isEnglish: Boolean): String {
    if (!isEnglish) return arabicLabel
    return when (this) {
        VetPresenceStatus.AVAILABLE -> "Available Now"
        VetPresenceStatus.BUSY -> "Busy in Consultation"
        VetPresenceStatus.OFFLINE -> "Offline"
    }
}

fun AutoOffTimerMode.displayLabel(isEnglish: Boolean): String {
    if (!isEnglish) return arabicLabel
    return when (this) {
        AutoOffTimerMode.MANUAL -> "Until turned off"
        AutoOffTimerMode.ONE_HOUR -> "After 1 hour"
        AutoOffTimerMode.THREE_HOURS -> "After 3 hours"
    }
}

fun ProviderVerificationType.displayLabel(isEnglish: Boolean): String {
    if (!isEnglish) return arabicLabel
    return when (this) {
        ProviderVerificationType.VETERINARIAN -> "Veterinarian"
        ProviderVerificationType.PHARMACY -> "Vet Pharmacy"
    }
}
