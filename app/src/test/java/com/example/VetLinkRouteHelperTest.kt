package com.example

import com.example.ui.util.ArrivalStage
import com.example.ui.util.MapPoint
import com.example.ui.util.VetLinkRouteHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VetLinkRouteHelperTest {

    private val khartoumCenter = MapPoint(15.5007, 32.5599)

    @Test
    fun `buildPreviewRoute ends exactly at customer destination`() {
        val route = VetLinkRouteHelper.buildPreviewRoute(khartoumCenter)
        assertTrue(route.size >= 5)
        assertEquals(khartoumCenter, route.last())
    }

    @Test
    fun `snapshotAt zero places vet at start with full remaining distance`() {
        val route = VetLinkRouteHelper.buildPreviewRoute(khartoumCenter)
        val snap = VetLinkRouteHelper.snapshotAt(route, 0f)
        assertEquals(route.first().latitude, snap.vetPosition.latitude, 0.00001)
        assertEquals(route.first().longitude, snap.vetPosition.longitude, 0.00001)
        assertEquals(snap.totalDistanceKm, snap.remainingDistanceKm, 0.001)
        assertEquals(ArrivalStage.EN_ROUTE, snap.stage)
        assertTrue(snap.etaMinutes >= 1)
    }

    @Test
    fun `snapshotAt one marks arrived with zero remaining distance and zero ETA`() {
        val route = VetLinkRouteHelper.buildPreviewRoute(khartoumCenter)
        val snap = VetLinkRouteHelper.snapshotAt(route, 1f)
        assertEquals(khartoumCenter.latitude, snap.vetPosition.latitude, 0.00001)
        assertEquals(khartoumCenter.longitude, snap.vetPosition.longitude, 0.00001)
        assertEquals(0.0, snap.remainingDistanceKm, 0.001)
        assertEquals(0, snap.etaMinutes)
        assertEquals(ArrivalStage.ARRIVED, snap.stage)
    }

    @Test
    fun `snapshotAt midpoint splits completed and remaining segments cleanly`() {
        val route = VetLinkRouteHelper.buildPreviewRoute(khartoumCenter)
        val snap = VetLinkRouteHelper.snapshotAt(route, 0.5f)
        assertTrue(snap.completedPoints.size >= 2)
        assertTrue(snap.remainingPoints.size >= 2)
        assertEquals(snap.totalDistanceKm / 2.0, snap.remainingDistanceKm, 0.05)
        assertEquals(ArrivalStage.EN_ROUTE, snap.stage)
    }

    @Test
    fun `stageForProgress transitions en route approaching arrived`() {
        assertEquals(ArrivalStage.EN_ROUTE, VetLinkRouteHelper.stageForProgress(0.2f))
        assertEquals(ArrivalStage.APPROACHING, VetLinkRouteHelper.stageForProgress(0.8f))
        assertEquals(ArrivalStage.ARRIVED, VetLinkRouteHelper.stageForProgress(1.0f))
    }

    @Test
    fun `defaultDestinationFor uses Omdurman when no GPS fix exists`() {
        val point = VetLinkRouteHelper.defaultDestinationFor("أم درمان", null)
        assertEquals(15.6445, point.latitude, 0.0001)
        assertEquals(32.4777, point.longitude, 0.0001)
    }
}
