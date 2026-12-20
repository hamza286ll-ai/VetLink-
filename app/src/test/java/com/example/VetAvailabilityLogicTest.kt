package com.example

import com.example.ui.data.AutoOffTimerMode
import com.example.ui.data.PriceValidationResult
import com.example.ui.data.VetAvailabilityLogic
import com.example.ui.data.VetPresenceStatus
import com.example.ui.data.VetProfileRecord
import com.example.ui.data.VetServiceTier
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class VetAvailabilityLogicTest {

    @Test
    fun `matchAvailableVetsWithin15Km includes only verified available vets within radius`() {
        val ownerLat = 15.5007
        val ownerLon = 32.5599

        val vets = listOf(
            VetProfileRecord(
                id = "near_available",
                displayName = "د. متاح قريب",
                isVerified = true,
                isAvailable = true,
                status = VetPresenceStatus.AVAILABLE.wireValue,
                latitude = 15.5200,
                longitude = 32.5700,
            ),
            VetProfileRecord(
                id = "near_offline",
                displayName = "د. غير متصل",
                isVerified = true,
                isAvailable = false,
                status = VetPresenceStatus.OFFLINE.wireValue,
                latitude = 15.5100,
                longitude = 32.5650,
            ),
            VetProfileRecord(
                id = "near_busy",
                displayName = "د. مشغول",
                isVerified = true,
                isAvailable = false,
                status = VetPresenceStatus.BUSY.wireValue,
                latitude = 15.5050,
                longitude = 32.5620,
            ),
            VetProfileRecord(
                id = "near_unverified",
                displayName = "د. غير موثق",
                isVerified = false,
                isAvailable = true,
                status = VetPresenceStatus.AVAILABLE.wireValue,
                latitude = 15.5050,
                longitude = 32.5620,
            ),
            VetProfileRecord(
                id = "far_available",
                displayName = "د. بعيد",
                isVerified = true,
                isAvailable = true,
                status = VetPresenceStatus.AVAILABLE.wireValue,
                latitude = 15.8000, // > 30 km away
                longitude = 32.5599,
            ),
        )

        val matched = VetAvailabilityLogic.matchAvailableVetsWithin15Km(ownerLat, ownerLon, vets)
        assertEquals(1, matched.size)
        assertEquals("near_available", matched.first().vet.id)
        assertTrue(matched.first().distanceKm <= VetAvailabilityLogic.MAX_MATCH_RADIUS_KM)
    }

    @Test
    fun `consultation busy state saves and restores previous status`() {
        val (busyFromAvail, savedAvail) = VetAvailabilityLogic.startConsultationState(VetPresenceStatus.AVAILABLE)
        assertEquals(VetPresenceStatus.BUSY, busyFromAvail)
        assertEquals(VetPresenceStatus.AVAILABLE, savedAvail)
        assertEquals(VetPresenceStatus.AVAILABLE, VetAvailabilityLogic.finishConsultationState(savedAvail))

        val (busyFromOffline, savedOffline) = VetAvailabilityLogic.startConsultationState(VetPresenceStatus.OFFLINE)
        assertEquals(VetPresenceStatus.BUSY, busyFromOffline)
        assertEquals(VetPresenceStatus.OFFLINE, savedOffline)
        assertEquals(VetPresenceStatus.OFFLINE, VetAvailabilityLogic.finishConsultationState(savedOffline))
    }

    @Test
    fun `tomorrowAt9Am returns next calendar day at exactly 09_00_00`() {
        val now = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 19, 18, 45, 30)
            set(Calendar.MILLISECOND, 0)
        }
        val scheduled = Calendar.getInstance().apply {
            time = VetAvailabilityLogic.tomorrowAt9Am(now.timeInMillis)
        }
        assertEquals(2026, scheduled.get(Calendar.YEAR))
        assertEquals(Calendar.DECEMBER, scheduled.get(Calendar.MONTH))
        assertEquals(20, scheduled.get(Calendar.DAY_OF_MONTH))
        assertEquals(9, scheduled.get(Calendar.HOUR_OF_DAY))
        assertEquals(0, scheduled.get(Calendar.MINUTE))
        assertEquals(0, scheduled.get(Calendar.SECOND))
    }

    @Test
    fun `computeAutoOffTimestamp returns null for manual and exact future timestamp for timers`() {
        val base = 1_700_000_000_000L
        assertNull(VetAvailabilityLogic.computeAutoOffTimestamp(AutoOffTimerMode.MANUAL, base))

        val oneHour = VetAvailabilityLogic.computeAutoOffTimestamp(AutoOffTimerMode.ONE_HOUR, base)
        assertNotNull(oneHour)
        assertEquals(base + 3_600_000L, oneHour!!.toDate().time)

        val threeHours = VetAvailabilityLogic.computeAutoOffTimestamp(AutoOffTimerMode.THREE_HOURS, base)
        assertNotNull(threeHours)
        assertEquals(base + 10_800_000L, threeHours!!.toDate().time)
    }

    @Test
    fun `formatOnlineDurationArabic formats minutes and hours clearly`() {
        assertEquals("0 د", VetAvailabilityLogic.formatOnlineDurationArabic(0L))
        assertEquals("15 د", VetAvailabilityLogic.formatOnlineDurationArabic(900L))
        assertEquals("2 س", VetAvailabilityLogic.formatOnlineDurationArabic(7200L))
        assertEquals("1 س 30 د", VetAvailabilityLogic.formatOnlineDurationArabic(5400L))
    }

    @Test
    fun `validateServicePrice enforces fair min and max caps for every tier`() {
        // Consultation: 2,000 - 8,000
        assertTrue(VetAvailabilityLogic.validateServicePrice(VetServiceTier.CONSULTATION, "1500") is PriceValidationResult.Invalid)
        assertTrue(VetAvailabilityLogic.validateServicePrice(VetServiceTier.CONSULTATION, "9000") is PriceValidationResult.Invalid)
        assertEquals(
            PriceValidationResult.Valid(5000),
            VetAvailabilityLogic.validateServicePrice(VetServiceTier.CONSULTATION, "5000"),
        )

        // Routine: 6,000 - 20,000
        assertTrue(VetAvailabilityLogic.validateServicePrice(VetServiceTier.ROUTINE, "5999") is PriceValidationResult.Invalid)
        assertTrue(VetAvailabilityLogic.validateServicePrice(VetServiceTier.ROUTINE, "25000") is PriceValidationResult.Invalid)
        assertEquals(
            PriceValidationResult.Valid(12000),
            VetAvailabilityLogic.validateServicePrice(VetServiceTier.ROUTINE, "12,000"),
        )

        // Emergency: 15,000 - 45,000
        assertTrue(VetAvailabilityLogic.validateServicePrice(VetServiceTier.EMERGENCY, "14999") is PriceValidationResult.Invalid)
        assertTrue(VetAvailabilityLogic.validateServicePrice(VetServiceTier.EMERGENCY, "45001") is PriceValidationResult.Invalid)
        assertEquals(
            PriceValidationResult.Valid(30000),
            VetAvailabilityLogic.validateServicePrice(VetServiceTier.EMERGENCY, "30000"),
        )
    }

    @Test
    fun `validatePayoutAccountNumber requires 6 to 24 digits`() {
        assertNotNull(VetAvailabilityLogic.validatePayoutAccountNumber("12345"))
        assertNotNull(VetAvailabilityLogic.validatePayoutAccountNumber("1".repeat(25)))
        assertNull(VetAvailabilityLogic.validatePayoutAccountNumber("07030004638998"))
        assertNull(VetAvailabilityLogic.validatePayoutAccountNumber("14031532700001"))
    }

    @Test
    fun `matchNearestEmergencyVet picks strictly closest verified online vet offering emergency`() {
        val ownerLat = 15.5007
        val ownerLon = 32.5599

        val vets = listOf(
            VetProfileRecord(
                id = "closest_offline",
                displayName = "غير متصل",
                isVerified = true,
                isAvailable = false,
                status = VetPresenceStatus.OFFLINE.wireValue,
                offersEmergency = true,
                latitude = 15.5010,
                longitude = 32.5600,
            ),
            VetProfileRecord(
                id = "closest_no_emergency",
                displayName = "لا يقدم طوارئ",
                isVerified = true,
                isAvailable = true,
                status = VetPresenceStatus.AVAILABLE.wireValue,
                offersEmergency = false,
                latitude = 15.5020,
                longitude = 32.5610,
            ),
            VetProfileRecord(
                id = "closest_busy",
                displayName = "مشغول",
                isVerified = true,
                isAvailable = false,
                status = VetPresenceStatus.BUSY.wireValue,
                offersEmergency = true,
                latitude = 15.5025,
                longitude = 32.5615,
            ),
            VetProfileRecord(
                id = "closest_unverified",
                displayName = "غير موثق",
                isVerified = false,
                isAvailable = true,
                status = VetPresenceStatus.AVAILABLE.wireValue,
                offersEmergency = true,
                latitude = 15.5030,
                longitude = 32.5620,
            ),
            VetProfileRecord(
                id = "eligible_far",
                displayName = "بعيد متاح",
                isVerified = true,
                isAvailable = true,
                status = VetPresenceStatus.AVAILABLE.wireValue,
                offersEmergency = true,
                latitude = 15.6500,
                longitude = 32.5599,
            ),
            VetProfileRecord(
                id = "eligible_nearest",
                displayName = "أقرب طوارئ متاح",
                isVerified = true,
                isAvailable = true,
                status = VetPresenceStatus.AVAILABLE.wireValue,
                offersEmergency = true,
                latitude = 15.5300,
                longitude = 32.5700,
            ),
        )

        val nearest = VetAvailabilityLogic.matchNearestEmergencyVet(ownerLat, ownerLon, vets)
        assertNotNull(nearest)
        assertEquals("eligible_nearest", nearest!!.vet.id)
    }

    @Test
    fun `formatSdg inserts thousands separator and Arabic currency suffix`() {
        assertEquals("2,000 ج.س", VetAvailabilityLogic.formatSdg(2000))
        assertEquals("45,000 ج.س", VetAvailabilityLogic.formatSdg(45000))
    }
}
