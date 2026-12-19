package com.example.ui.util

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import kotlin.math.roundToInt

enum class ProviderVerificationType(val arabicLabel: String) {
    VETERINARIAN("طبيب بيطري"),
    PHARMACY("صيدلية بيطرية"),
}

data class DocumentSlotSpec(
    val id: String,
    val title: String,
    val description: String,
    val required: Boolean,
)

data class AttachedDocument(
    val slotId: String,
    val uriString: String,
    val displayName: String,
    val mimeType: String,
    val sizeBytes: Long,
)

sealed interface DocumentSelectionResult {
    data class Valid(val document: AttachedDocument) : DocumentSelectionResult
    data object UnsupportedType : DocumentSelectionResult
    data object FileTooLarge : DocumentSelectionResult
    data object Unreadable : DocumentSelectionResult
}

data class ProviderVerificationValidation(
    val missingName: Boolean,
    val missingLicenseNumber: Boolean,
    val invalidPhone: Boolean,
    val missingRequiredSlotIds: List<String>,
    val missingPledge: Boolean,
) {
    val isValid: Boolean
        get() = !missingName &&
            !missingLicenseNumber &&
            !invalidPhone &&
            missingRequiredSlotIds.isEmpty() &&
            !missingPledge
}

object VetLinkVerificationHelper {
    const val MAX_DOCUMENT_SIZE_BYTES: Long = 10L * 1024L * 1024L // 10 MB

    val allowedMimeTypes: Set<String> = setOf(
        "application/pdf",
        "image/jpeg",
        "image/jpg",
        "image/png",
        "image/webp",
    )

    val openDocumentMimeFilter: Array<String> = arrayOf(
        "application/pdf",
        "image/jpeg",
        "image/png",
        "image/webp",
    )

    fun requiredSlotsFor(type: ProviderVerificationType): List<DocumentSlotSpec> {
        return when (type) {
            ProviderVerificationType.VETERINARIAN -> listOf(
                DocumentSlotSpec(
                    id = "vet_national_id",
                    title = "إثبات الهوية الشخصية",
                    description = "بطاقة قومية أو جواز سفر ساري المفعول للطبيب البيطري.",
                    required = true,
                ),
                DocumentSlotSpec(
                    id = "vet_license_cert",
                    title = "ترخيص مزاولة المهنة / شهادة التخرج",
                    description = "شهادة التخرج المعتمدة أو رخصة مزاولة الطب البيطري.",
                    required = true,
                ),
                DocumentSlotSpec(
                    id = "vet_workplace_proof",
                    title = "إثبات مقر العمل أو بطاقة النقابة",
                    description = "يساعد على تسريع التحقق اليدوي من العيادة أو نطاق العمل.",
                    required = false,
                ),
            )

            ProviderVerificationType.PHARMACY -> listOf(
                DocumentSlotSpec(
                    id = "pharmacy_owner_id",
                    title = "هوية المالك أو المدير المسؤول",
                    description = "بطاقة قومية أو جواز سفر ساري المفعول لصاحب الصيدلية.",
                    required = true,
                ),
                DocumentSlotSpec(
                    id = "pharmacy_license",
                    title = "ترخيص الصيدلية البيطرية / السجل التجاري",
                    description = "وثيقة الترخيص الرسمية السارية لممارسة نشاط الصيدلية البيطرية.",
                    required = true,
                ),
                DocumentSlotSpec(
                    id = "pharmacy_pharmacist_cert",
                    title = "شهادة المختص المسؤول عن الصرف",
                    description = "شهادة أو قيد الطبيب البيطري أو الصيدلي المشرف على الصيدلية.",
                    required = true,
                ),
            )
        }
    }

    fun countAttachedRequired(
        type: ProviderVerificationType,
        attachments: Map<String, AttachedDocument>,
    ): Pair<Int, Int> {
        val requiredSlots = requiredSlotsFor(type).filter { it.required }
        val attached = requiredSlots.count { slot -> attachments.containsKey(slot.id) }
        return attached to requiredSlots.size
    }

    fun validateSubmission(
        type: ProviderVerificationType,
        name: String,
        licenseNumber: String,
        phone: String,
        attachments: Map<String, AttachedDocument>,
        acknowledgedManualReview: Boolean,
    ): ProviderVerificationValidation {
        val digitsOnlyPhone = phone.filter { it.isDigit() }
        val missingRequiredSlots = requiredSlotsFor(type)
            .filter { it.required }
            .filter { slot ->
                val doc = attachments[slot.id]
                doc == null ||
                    doc.mimeType.lowercase() !in allowedMimeTypes ||
                    doc.sizeBytes > MAX_DOCUMENT_SIZE_BYTES
            }
            .map { it.id }

        return ProviderVerificationValidation(
            missingName = name.trim().length < 3,
            missingLicenseNumber = licenseNumber.trim().length < 3,
            invalidPhone = digitsOnlyPhone.length < 9,
            missingRequiredSlotIds = missingRequiredSlots,
            missingPledge = !acknowledgedManualReview,
        )
    }

    fun sanitizeDisplayName(rawName: String?): String {
        val base = rawName
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            ?.replace(Regex("[\\r\\n\\t]+"), " ")
            ?.trim()
        return if (base.isNullOrBlank()) "مستند_مرفق" else base.take(80)
    }

    fun formatFileSize(sizeBytes: Long): String {
        if (sizeBytes <= 0L) return "حجم غير معروف"
        val kb = sizeBytes / 1024.0
        return when {
            kb < 1024.0 -> "${kb.roundToInt().coerceAtLeast(1)} كيلوبايت"
            else -> {
                val mb = ((kb / 1024.0) * 10.0).roundToInt() / 10.0
                "$mb ميجابايت"
            }
        }
    }

    /**
     * Reads document metadata safely from a zero-permission system picker URI
     * without copying bytes to disk or logging document names/paths.
     */
    fun resolveDocumentMetadata(
        context: Context,
        slotId: String,
        uri: Uri,
    ): DocumentSelectionResult {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(uri)?.lowercase().orEmpty()
        var displayName: String? = null
        var sizeBytes = 0L

        val queried = runCatching {
            resolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                    true
                } else {
                    false
                }
            } ?: false
        }.getOrDefault(false)

        if (!queried && rawMime.isBlank()) {
            return DocumentSelectionResult.Unreadable
        }

        val inferredMime = if (rawMime.isNotBlank()) {
            rawMime
        } else {
            val lowerName = displayName?.lowercase().orEmpty()
            when {
                lowerName.endsWith(".pdf") -> "application/pdf"
                lowerName.endsWith(".jpg") || lowerName.endsWith(".jpeg") -> "image/jpeg"
                lowerName.endsWith(".png") -> "image/png"
                lowerName.endsWith(".webp") -> "image/webp"
                else -> ""
            }
        }

        if (inferredMime !in allowedMimeTypes) {
            return DocumentSelectionResult.UnsupportedType
        }

        if (sizeBytes > MAX_DOCUMENT_SIZE_BYTES) {
            return DocumentSelectionResult.FileTooLarge
        }

        return DocumentSelectionResult.Valid(
            AttachedDocument(
                slotId = slotId,
                uriString = uri.toString(),
                displayName = sanitizeDisplayName(displayName),
                mimeType = inferredMime,
                sizeBytes = sizeBytes,
            ),
        )
    }
}
