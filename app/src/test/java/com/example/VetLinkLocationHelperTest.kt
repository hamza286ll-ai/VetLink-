package com.example

import com.example.ui.util.VerifiedProviderLocation
import com.example.ui.util.VetLinkLocationHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class VetLinkLocationHelperTest {

    @Test
    fun `haversineDistanceKm returns zero for identical coordinates`() {
        val distance = VetLinkLocationHelper.haversineDistanceKm(15.5007, 32.5599, 15.5007, 32.5599)
        assertEquals(0.0, distance, 0.001)
    }

    @Test
    fun `findNearestSupportedRegion matches Khartoum`() {
        val result = VetLinkLocationHelper.findNearestSupportedRegion(
            latitude = 15.5120,
            longitude = 32.5560,
            accuracyMeters = 25f,
        )
        assertTrue(result.isWithinCoverageArea)
        assertEquals("الخرطوم", result.nearestRegion)
        assertEquals("الخرطوم", result.closestCityName)
        assertTrue(result.distanceToRegionKm < 5.0)
    }

    @Test
    fun `findNearestSupportedRegion matches Omdurman`() {
        val result = VetLinkLocationHelper.findNearestSupportedRegion(
            latitude = 15.6500,
            longitude = 32.4700,
        )
        assertTrue(result.isWithinCoverageArea)
        assertEquals("أم درمان", result.nearestRegion)
    }

    @Test
    fun `findNearestSupportedRegion matches Bahri`() {
        val result = VetLinkLocationHelper.findNearestSupportedRegion(
            latitude = 15.6390,
            longitude = 32.5400,
        )
        assertTrue(result.isWithinCoverageArea)
        assertEquals("بحري", result.nearestRegion)
    }

    @Test
    fun `findNearestSupportedRegion matches all remaining Khartoum State localities`() {
        val eastNile = VetLinkLocationHelper.findNearestSupportedRegion(15.5900, 32.6400)
        assertTrue(eastNile.isWithinCoverageArea)
        assertEquals("شرق النيل", eastNile.nearestRegion)

        val karari = VetLinkLocationHelper.findNearestSupportedRegion(15.7080, 32.4850)
        assertTrue(karari.isWithinCoverageArea)
        assertEquals("كرري", karari.nearestRegion)

        val ombada = VetLinkLocationHelper.findNearestSupportedRegion(15.6330, 32.4180)
        assertTrue(ombada.isWithinCoverageArea)
        assertEquals("أمبدة", ombada.nearestRegion)

        val jabalAwliya = VetLinkLocationHelper.findNearestSupportedRegion(15.2400, 32.4980)
        assertTrue(jabalAwliya.isWithinCoverageArea)
        assertEquals("جبل أولياء", jabalAwliya.nearestRegion)
    }

    @Test
    fun `findNearestSupportedRegion marks distant city outside coverage honestly`() {
        // Port Sudan approximate coordinates (~670 km from Khartoum)
        val result = VetLinkLocationHelper.findNearestSupportedRegion(
            latitude = 19.6158,
            longitude = 37.2164,
        )
        assertFalse(result.isWithinCoverageArea)
        assertEquals(VetLinkLocationHelper.ALL_REGIONS_LABEL, result.nearestRegion)
        assertTrue(result.distanceToRegionKm > VetLinkLocationHelper.COVERAGE_RADIUS_KM)
    }

    @Test
    fun `sortProvidersByDistance orders closest provider first`() {
        val farProvider = VerifiedProviderLocation(
            id = "p_far",
            name = "Far",
            categoryId = "clinics",
            region = "أم درمان",
            latitude = 15.6445,
            longitude = 32.4777,
        )
        val nearProvider = VerifiedProviderLocation(
            id = "p_near",
            name = "Near",
            categoryId = "doctors",
            region = "الخرطوم",
            latitude = 15.5050,
            longitude = 32.5580,
        )

        val sorted = VetLinkLocationHelper.sortProvidersByDistance(
            userLatitude = 15.5007,
            userLongitude = 32.5599,
            providers = listOf(farProvider, nearProvider),
        )
        assertEquals("p_near", sorted.first().provider.id)
        assertTrue(sorted[0].distanceKm < sorted[1].distanceKm)
    }

    @Test
    fun `formatDistanceKm formats short medium and long distances in Arabic`() {
        assertEquals("أقل من 1 كم", VetLinkLocationHelper.formatDistanceKm(0.4))
        assertEquals("3.5 كم", VetLinkLocationHelper.formatDistanceKm(3.46))
        assertEquals("14 كم", VetLinkLocationHelper.formatDistanceKm(14.2))
    }
}
