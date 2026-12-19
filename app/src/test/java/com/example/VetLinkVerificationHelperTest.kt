package com.example

import com.example.ui.util.AttachedDocument
import com.example.ui.util.ProviderVerificationType
import com.example.ui.util.VetLinkVerificationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VetLinkVerificationHelperTest {

    private fun validDoc(slotId: String, mime: String = "application/pdf", size: Long = 512_000L) =
        AttachedDocument(
            slotId = slotId,
            uriString = "content://example/$slotId",
            displayName = "$slotId.pdf",
            mimeType = mime,
            sizeBytes = size,
        )

    @Test
    fun `veterinarian requires two mandatory docs and one optional doc`() {
        val slots = VetLinkVerificationHelper.requiredSlotsFor(ProviderVerificationType.VETERINARIAN)
        assertEquals(3, slots.size)
        assertEquals(2, slots.count { it.required })
    }

    @Test
    fun `pharmacy requires all three mandatory docs`() {
        val slots = VetLinkVerificationHelper.requiredSlotsFor(ProviderVerificationType.PHARMACY)
        assertEquals(3, slots.size)
        assertEquals(3, slots.count { it.required })
    }

    @Test
    fun `submission rejected when required documents are missing`() {
        val validation = VetLinkVerificationHelper.validateSubmission(
            type = ProviderVerificationType.VETERINARIAN,
            name = "د. أحمد محمد",
            licenseNumber = "VET-2026-101",
            phone = "+249912345678",
            attachments = mapOf("vet_national_id" to validDoc("vet_national_id")),
            acknowledgedManualReview = true,
        )
        assertFalse(validation.isValid)
        assertEquals(listOf("vet_license_cert"), validation.missingRequiredSlotIds)
    }

    @Test
    fun `submission rejected when pledge is unchecked`() {
        val docs = mapOf(
            "vet_national_id" to validDoc("vet_national_id"),
            "vet_license_cert" to validDoc("vet_license_cert", mime = "image/jpeg"),
        )
        val validation = VetLinkVerificationHelper.validateSubmission(
            type = ProviderVerificationType.VETERINARIAN,
            name = "د. سارة علي",
            licenseNumber = "VET-909",
            phone = "0912345678",
            attachments = docs,
            acknowledgedManualReview = false,
        )
        assertFalse(validation.isValid)
        assertTrue(validation.missingPledge)
    }

    @Test
    fun `submission rejected when document exceeds 10MB or has disallowed MIME`() {
        val docs = mapOf(
            "pharmacy_owner_id" to validDoc("pharmacy_owner_id"),
            "pharmacy_license" to validDoc("pharmacy_license", size = VetLinkVerificationHelper.MAX_DOCUMENT_SIZE_BYTES + 1L),
            "pharmacy_pharmacist_cert" to validDoc("pharmacy_pharmacist_cert", mime = "application/x-msdownload"),
        )
        val validation = VetLinkVerificationHelper.validateSubmission(
            type = ProviderVerificationType.PHARMACY,
            name = "صيدلية النيل البيطرية",
            licenseNumber = "PH-442",
            phone = "0123456789",
            attachments = docs,
            acknowledgedManualReview = true,
        )
        assertFalse(validation.isValid)
        assertEquals(
            listOf("pharmacy_license", "pharmacy_pharmacist_cert"),
            validation.missingRequiredSlotIds,
        )
    }

    @Test
    fun `valid pharmacy submission with all required docs passes`() {
        val docs = mapOf(
            "pharmacy_owner_id" to validDoc("pharmacy_owner_id", mime = "image/png"),
            "pharmacy_license" to validDoc("pharmacy_license", mime = "application/pdf"),
            "pharmacy_pharmacist_cert" to validDoc("pharmacy_pharmacist_cert", mime = "image/webp"),
        )
        val validation = VetLinkVerificationHelper.validateSubmission(
            type = ProviderVerificationType.PHARMACY,
            name = "صيدلية الشفاء البيطرية",
            licenseNumber = "PH-2026-88",
            phone = "0912345678",
            attachments = docs,
            acknowledgedManualReview = true,
        )
        assertTrue(validation.isValid)
    }

    @Test
    fun `sanitizeDisplayName strips directory separators and formats sizes in Arabic`() {
        assertEquals("license.pdf", VetLinkVerificationHelper.sanitizeDisplayName("foo/bar\\license.pdf"))
        assertEquals("500 كيلوبايت", VetLinkVerificationHelper.formatFileSize(500L * 1024L))
        assertEquals("2.5 ميجابايت", VetLinkVerificationHelper.formatFileSize((2.5 * 1024 * 1024).toLong()))
    }
}
