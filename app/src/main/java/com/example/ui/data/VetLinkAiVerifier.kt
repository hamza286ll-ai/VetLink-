package com.example.ui.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

private const val TAG = "VetLinkAiVerifier"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class ReceiptAiCheckResult(
    val verdict: String, // "likely_valid" | "needs_review" | "suspicious"
    val confidence: Int,
    val isPaymentReceipt: Boolean,
    val detectedAmountSdg: Int?,
    val detectedReference: String,
    val detectedSender: String,
    val detectedReceiver: String,
    val detectedDate: String,
    val summaryArabic: String,
    val summaryEnglish: String,
    val issues: List<String>,
)

data class CertificateAiCheckResult(
    val verdict: String, // "likely_valid" | "needs_review" | "suspicious"
    val confidence: Int,
    val isValidDocumentType: Boolean,
    val detectedName: String,
    val detectedLicenseNumber: String,
    val detectedIssuer: String,
    val detectedDate: String,
    val summaryArabic: String,
    val summaryEnglish: String,
    val issues: List<String>,
)

sealed interface AiCheckUiState<out T> {
    data object Idle : AiCheckUiState<Nothing>
    data object Loading : AiCheckUiState<Nothing>
    data class Success<T>(val result: T) : AiCheckUiState<T>
    data class Error(val message: String) : AiCheckUiState<Nothing>
}

object VetLinkImageHelper {
    suspend fun decodeScaledBitmap(context: Context, uri: Uri, maxDimPx: Int = 1280): Bitmap? =
        withContext(Dispatchers.IO) {
            runCatching {
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                }
                val rawW = boundsOpts.outWidth
                val rawH = boundsOpts.outHeight
                if (rawW <= 0 || rawH <= 0) return@runCatching null

                var sample = 1
                while (max(rawW / sample, rawH / sample) > maxDimPx * 2) {
                    sample *= 2
                }
                val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
                val decoded = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@runCatching null

                scaleBitmapDown(decoded, maxDimPx)
            }.getOrNull()
        }

    fun scaleBitmapDown(bitmap: Bitmap, maxDimPx: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDimPx) return bitmap
        val ratio = maxDimPx.toFloat() / largest.toFloat()
        val w = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }

    /**
     * Encodes a compact JPEG thumbnail suitable for storing inside a Firestore document (< 180 KB Base64).
     */
    fun encodeThumbnailBase64(bitmap: Bitmap, maxDimPx: Int = 720, maxBytes: Int = 135_000): String {
        val scaled = scaleBitmapDown(bitmap, maxDimPx)
        var quality = 72
        var bytes: ByteArray
        do {
            val out = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
            bytes = out.toByteArray()
            quality -= 12
        } while (bytes.size > maxBytes && quality >= 28)

        if (bytes.size > maxBytes) {
            val smaller = scaleBitmapDown(scaled, 480)
            val out = ByteArrayOutputStream()
            smaller.compress(Bitmap.CompressFormat.JPEG, 55, out)
            bytes = out.toByteArray()
        }
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun decodeBase64Bitmap(encoded: String): Bitmap? {
        if (encoded.isBlank()) return null
        return runCatching {
            val bytes = Base64.decode(encoded, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }.getOrNull()
    }
}

class VetLinkAiVerifier {
    private val receiptSchema = Schema.obj(
        properties = mapOf(
            "verdict" to Schema.enumeration(
                values = listOf("likely_valid", "needs_review", "suspicious"),
                description = "Overall assessment of the transfer receipt image.",
            ),
            "confidence" to Schema.integer(description = "Confidence score from 0 to 100."),
            "isPaymentReceipt" to Schema.boolean(description = "True if the image clearly shows a bank or mobile wallet transfer receipt."),
            "detectedAmountSdg" to Schema.integer(description = "Detected transfer amount in SDG if visible.", nullable = true),
            "detectedReference" to Schema.string(description = "Transaction/reference ID if visible, else empty string."),
            "detectedSender" to Schema.string(description = "Sender name or account if visible, else empty string."),
            "detectedReceiver" to Schema.string(description = "Receiver/beneficiary name or account if visible, else empty string."),
            "detectedDate" to Schema.string(description = "Transfer date/time text if visible, else empty string."),
            "summaryArabic" to Schema.string(description = "Clear concise Arabic summary for the user and admin."),
            "summaryEnglish" to Schema.string(description = "Clear concise English summary for the user and admin."),
            "issues" to Schema.array(
                items = Schema.string(),
                description = "List of any mismatches, blurriness, missing info, or tampering signs.",
            ),
        ),
        optionalProperties = listOf("detectedAmountSdg"),
    )

    private val certificateSchema = Schema.obj(
        properties = mapOf(
            "verdict" to Schema.enumeration(
                values = listOf("likely_valid", "needs_review", "suspicious"),
                description = "Overall assessment of the veterinary certificate, license, or ID document.",
            ),
            "confidence" to Schema.integer(description = "Confidence score from 0 to 100."),
            "isValidDocumentType" to Schema.boolean(description = "True if the image depicts a genuine-looking certificate, practice license, commercial reg, or government ID."),
            "detectedName" to Schema.string(description = "Full name visible on the document, else empty string."),
            "detectedLicenseNumber" to Schema.string(description = "License, registration, or ID number visible on the document, else empty string."),
            "detectedIssuer" to Schema.string(description = "Issuing university, council, or government authority if visible."),
            "detectedDate" to Schema.string(description = "Issue or expiry date if visible, else empty string."),
            "summaryArabic" to Schema.string(description = "Clear concise Arabic summary for the applicant and admin."),
            "summaryEnglish" to Schema.string(description = "Clear concise English summary for the applicant and admin."),
            "issues" to Schema.array(
                items = Schema.string(),
                description = "List of any mismatches, blurriness, expired dates, or tampering signs.",
            ),
        ),
    )

    private fun createReceiptModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = receiptSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    private fun createCertificateModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = certificateSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig { thinkingLevel = level }
            },
        )

    private val primaryReceiptModel by lazy {
        createReceiptModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackReceiptModel by lazy {
        createReceiptModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private val primaryCertificateModel by lazy {
        createCertificateModel("gemini-4-hydrogen", ThinkingLevel.LOW)
    }
    private val fallbackCertificateModel by lazy {
        createCertificateModel("gemini-3.5-flash-lite", ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { it in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun verifyPaymentReceipt(
        bitmap: Bitmap,
        expectedAmountSdg: Int,
        expectedAccountNumber: String,
        expectedProvider: String,
        expectedHolder: String,
        userEnteredReference: String,
    ): ReceiptAiCheckResult {
        val scaled = VetLinkImageHelper.scaleBitmapDown(bitmap, 1280)
        val promptText = """
            You are an advisory verification assistant for VetLink, a Sudanese veterinary app.
            Analyze the attached image carefully to check whether it is a genuine-looking Sudanese bank or mobile wallet payment receipt.
            Expected details to compare against (if provided):
            - Expected amount (SDG): $expectedAmountSdg
            - Expected beneficiary/holder: ${expectedHolder.ifBlank { "Not specified" }}
            - Expected bank/wallet: ${expectedProvider.ifBlank { "Not specified" }}
            - Expected account number: ${expectedAccountNumber.ifBlank { "Not specified" }}
            - User-entered reference: ${userEnteredReference.ifBlank { "Not provided" }}

            Rules:
            - Never claim 100% certainty; final approval is always done by a human admin.
            - Use "likely_valid" only if it is clearly a transfer receipt with readable details and no obvious mismatch/tampering.
            - Use "needs_review" if unreadable, partial, or missing key fields to compare.
            - Use "suspicious" if it is not a receipt, shows signs of editing/manipulation, wrong currency/amount, or wrong recipient.
            - Provide concise, honest summaries in both Arabic and English.
        """.trimIndent()

        val input = content {
            image(scaled)
            text(promptText)
        }

        val rawJson = runWithFallback(primaryReceiptModel, fallbackReceiptModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(input).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (rawJson.isBlank()) error("Model returned an empty response.")

        val obj = JSONObject(rawJson)
        val issuesArray = obj.optJSONArray("issues")
        val issues = buildList {
            if (issuesArray != null) {
                for (i in 0 until issuesArray.length()) {
                    val item = issuesArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }
        return ReceiptAiCheckResult(
            verdict = obj.optString("verdict", "needs_review"),
            confidence = obj.optInt("confidence", 0).coerceIn(0, 100),
            isPaymentReceipt = obj.optBoolean("isPaymentReceipt", false),
            detectedAmountSdg = if (obj.has("detectedAmountSdg") && !obj.isNull("detectedAmountSdg")) {
                obj.optInt("detectedAmountSdg")
            } else null,
            detectedReference = obj.optString("detectedReference", ""),
            detectedSender = obj.optString("detectedSender", ""),
            detectedReceiver = obj.optString("detectedReceiver", ""),
            detectedDate = obj.optString("detectedDate", ""),
            summaryArabic = obj.optString("summaryArabic", ""),
            summaryEnglish = obj.optString("summaryEnglish", ""),
            issues = issues,
        )
    }

    suspend fun verifyVetCertificate(
        bitmap: Bitmap,
        providerTypeLabel: String,
        expectedName: String,
        expectedLicenseNumber: String,
    ): CertificateAiCheckResult {
        val scaled = VetLinkImageHelper.scaleBitmapDown(bitmap, 1280)
        val promptText = """
            You are an advisory verification assistant for VetLink, a Sudanese veterinary platform.
            Analyze the attached image carefully to check whether it is a valid-looking professional credential (veterinary degree certificate, practice license, commercial pharmacy registration, or government ID).
            Submitted application details:
            - Provider type: $providerTypeLabel
            - Applicant name: ${expectedName.ifBlank { "Not specified" }}
            - License/Registration number: ${expectedLicenseNumber.ifBlank { "Not specified" }}

            Rules:
            - Never grant final approval; this is a preliminary AI screening before manual admin review.
            - Use "likely_valid" only if the image clearly depicts an official certificate/license/ID matching the applicant details with no visible tampering or obvious expiry.
            - Use "needs_review" if blurry, cropped, hard to read, or missing fields to verify.
            - Use "suspicious" if it is unrelated (selfie/random photo), shows obvious digital editing/overlay, or mismatches the applicant name/number.
            - Provide concise, honest summaries in both Arabic and English.
        """.trimIndent()

        val input = content {
            image(scaled)
            text(promptText)
        }

        val rawJson = runWithFallback(primaryCertificateModel, fallbackCertificateModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(input).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }
        if (rawJson.isBlank()) error("Model returned an empty response.")

        val obj = JSONObject(rawJson)
        val issuesArray = obj.optJSONArray("issues")
        val issues = buildList {
            if (issuesArray != null) {
                for (i in 0 until issuesArray.length()) {
                    val item = issuesArray.optString(i).trim()
                    if (item.isNotEmpty()) add(item)
                }
            }
        }
        return CertificateAiCheckResult(
            verdict = obj.optString("verdict", "needs_review"),
            confidence = obj.optInt("confidence", 0).coerceIn(0, 100),
            isValidDocumentType = obj.optBoolean("isValidDocumentType", false),
            detectedName = obj.optString("detectedName", ""),
            detectedLicenseNumber = obj.optString("detectedLicenseNumber", ""),
            detectedIssuer = obj.optString("detectedIssuer", ""),
            detectedDate = obj.optString("detectedDate", ""),
            summaryArabic = obj.optString("summaryArabic", ""),
            summaryEnglish = obj.optString("summaryEnglish", ""),
            issues = issues,
        )
    }
}
