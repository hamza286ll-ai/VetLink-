package com.example.ui.util

import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import kotlin.math.ceil

data class MapPoint(
    val latitude: Double,
    val longitude: Double,
)

enum class ArrivalStage {
    EN_ROUTE,
    APPROACHING,
    ARRIVED,
}

data class RouteSnapshot(
    val waypoints: List<MapPoint>,
    val completedPoints: List<MapPoint>,
    val remainingPoints: List<MapPoint>,
    val vetPosition: MapPoint,
    val customerPosition: MapPoint,
    val totalDistanceKm: Double,
    val remainingDistanceKm: Double,
    val etaMinutes: Int,
    val stage: ArrivalStage,
    val progress: Float,
)

object VetLinkRouteHelper {
    private const val AVERAGE_URBAN_SPEED_KMH: Double = 30.0

    /**
     * Generates a realistic multi-turn preview route ending at [destination].
     * This is used strictly for the clearly labeled "Safety/Preview Mode" demo
     * until a live verified veterinarian backend is connected.
     */
    fun buildPreviewRoute(destination: MapPoint): List<MapPoint> {
        val dLat = destination.latitude
        val dLon = destination.longitude
        return listOf(
            MapPoint(dLat + 0.0220, dLon - 0.0260),
            MapPoint(dLat + 0.0190, dLon - 0.0190),
            MapPoint(dLat + 0.0135, dLon - 0.0165),
            MapPoint(dLat + 0.0105, dLon - 0.0100),
            MapPoint(dLat + 0.0060, dLon - 0.0085),
            MapPoint(dLat + 0.0028, dLon - 0.0038),
            MapPoint(dLat, dLon),
        )
    }

    fun defaultDestinationFor(region: String, detectedLocation: UserLocationResult?): MapPoint {
        if (detectedLocation != null) {
            return MapPoint(detectedLocation.latitude, detectedLocation.longitude)
        }
        val match = VetLinkLocationHelper.supportedRegionCenters.firstOrNull { it.name == region }
            ?: VetLinkLocationHelper.supportedRegionCenters.first()
        return MapPoint(match.latitude, match.longitude)
    }

    fun totalRouteDistanceKm(waypoints: List<MapPoint>): Double {
        if (waypoints.size < 2) return 0.0
        var total = 0.0
        for (i in 0 until waypoints.lastIndex) {
            total += VetLinkLocationHelper.haversineDistanceKm(
                waypoints[i].latitude,
                waypoints[i].longitude,
                waypoints[i + 1].latitude,
                waypoints[i + 1].longitude,
            )
        }
        return total
    }

    fun estimateEtaMinutes(remainingDistanceKm: Double): Int {
        if (remainingDistanceKm <= 0.05) return 0
        return ceil((remainingDistanceKm / AVERAGE_URBAN_SPEED_KMH) * 60.0).toInt().coerceAtLeast(1)
    }

    fun stageForProgress(progress: Float): ArrivalStage = when {
        progress >= 0.99f -> ArrivalStage.ARRIVED
        progress >= 0.72f -> ArrivalStage.APPROACHING
        else -> ArrivalStage.EN_ROUTE
    }

    /**
     * Interpolates exact vet position, completed polyline, remaining polyline,
     * distance, ETA, and arrival stage along [waypoints] for a normalized [progress] in 0..1.
     */
    fun snapshotAt(waypoints: List<MapPoint>, progress: Float): RouteSnapshot {
        val clamped = progress.coerceIn(0f, 1f)
        require(waypoints.size >= 2) { "Route requires at least 2 waypoints" }

        val segmentLengths = DoubleArray(waypoints.lastIndex) { i ->
            VetLinkLocationHelper.haversineDistanceKm(
                waypoints[i].latitude,
                waypoints[i].longitude,
                waypoints[i + 1].latitude,
                waypoints[i + 1].longitude,
            )
        }
        val total = segmentLengths.sum()
        val targetDist = total * clamped

        val completed = mutableListOf(waypoints.first())
        val remaining = mutableListOf<MapPoint>()
        var currentPos = waypoints.first()

        var accumulated = 0.0
        var splitDone = false

        for (i in segmentLengths.indices) {
            val segLen = segmentLengths[i]
            val start = waypoints[i]
            val end = waypoints[i + 1]

            if (!splitDone) {
                if (accumulated + segLen >= targetDist || i == segmentLengths.lastIndex) {
                    val fraction = if (segLen <= 0.0) 1.0 else ((targetDist - accumulated) / segLen).coerceIn(0.0, 1.0)
                    currentPos = MapPoint(
                        latitude = start.latitude + (end.latitude - start.latitude) * fraction,
                        longitude = start.longitude + (end.longitude - start.longitude) * fraction,
                    )
                    completed.add(currentPos)
                    remaining.add(currentPos)
                    remaining.add(end)
                    splitDone = true
                } else {
                    completed.add(end)
                }
                accumulated += segLen
            } else {
                remaining.add(end)
            }
        }

        val remainingDistance = (total - targetDist).coerceAtLeast(0.0)
        return RouteSnapshot(
            waypoints = waypoints,
            completedPoints = completed,
            remainingPoints = remaining,
            vetPosition = currentPos,
            customerPosition = waypoints.last(),
            totalDistanceKm = total,
            remainingDistanceKm = remainingDistance,
            etaMinutes = estimateEtaMinutes(remainingDistance),
            stage = stageForProgress(clamped),
            progress = clamped,
        )
    }

    fun isNetworkConnected(context: Context): Boolean {
        val manager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
            ?: return false
        val activeNetwork = manager.activeNetwork ?: return false
        val capabilities = manager.getNetworkCapabilities(activeNetwork) ?: return false
        return capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    fun openExternalDirections(
        context: Context,
        origin: MapPoint,
        destination: MapPoint,
    ): Boolean {
        val uri = Uri.parse(
            "https://www.google.com/maps/dir/?api=1" +
                "&origin=${origin.latitude},${origin.longitude}" +
                "&destination=${destination.latitude},${destination.longitude}" +
                "&travelmode=driving",
        )
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }
}
