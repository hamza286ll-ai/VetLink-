package com.example.ui.util

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Approximate center of a currently supported VetLink service region in Greater Khartoum.
 * Used purely to map a device's real foreground coordinates to the closest region label.
 * These are NOT clinic or provider addresses.
 */
data class SupportedRegionCenter(
    val name: String,
    val latitude: Double,
    val longitude: Double,
)

data class UserLocationResult(
    val latitude: Double,
    val longitude: Double,
    val nearestRegion: String,
    val closestCityName: String,
    val distanceToRegionKm: Double,
    val isWithinCoverageArea: Boolean,
    val accuracyMeters: Float?,
)

/**
 * Future-ready model for verified provider sorting once a live VetLink backend is connected.
 */
data class VerifiedProviderLocation(
    val id: String,
    val name: String,
    val categoryId: String,
    val region: String,
    val latitude: Double,
    val longitude: Double,
)

data class ProviderWithDistance(
    val provider: VerifiedProviderLocation,
    val distanceKm: Double,
)

sealed interface LocationUiState {
    data object Idle : LocationUiState
    data object Locating : LocationUiState
    data class Detected(val result: UserLocationResult) : LocationUiState
    data object PermissionDenied : LocationUiState
    data object LocationDisabled : LocationUiState
    data object Unavailable : LocationUiState
}

object VetLinkLocationHelper {
    const val COVERAGE_RADIUS_KM: Double = 75.0
    const val ALL_REGIONS_LABEL: String = "كل محليات ولاية الخرطوم"
    private const val EARTH_RADIUS_KM: Double = 6371.0
    private const val FRESH_FIX_MAX_AGE_MS: Long = 5 * 60 * 1000L
    private const val LOCATION_TIMEOUT_MS: Long = 12_000L

    val supportedRegionCenters: List<SupportedRegionCenter> = listOf(
        SupportedRegionCenter(name = "الخرطوم", latitude = 15.5007, longitude = 32.5599),
        SupportedRegionCenter(name = "أم درمان", latitude = 15.6445, longitude = 32.4777),
        SupportedRegionCenter(name = "بحري", latitude = 15.6333, longitude = 32.5333),
        SupportedRegionCenter(name = "شرق النيل", latitude = 15.5880, longitude = 32.6370),
        SupportedRegionCenter(name = "كرري", latitude = 15.7025, longitude = 32.4820),
        SupportedRegionCenter(name = "أمبدة", latitude = 15.6310, longitude = 32.4210),
        SupportedRegionCenter(name = "جبل أولياء", latitude = 15.2350, longitude = 32.4950),
    )

    fun isAllRegions(label: String): Boolean {
        return label == ALL_REGIONS_LABEL || label == "كل المناطق"
    }

    /**
     * Computes great-circle distance in kilometers between two WGS84 coordinates.
     */
    fun haversineDistanceKm(
        lat1: Double,
        lon1: Double,
        lat2: Double,
        lon2: Double,
    ): Double {
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val rLat1 = Math.toRadians(lat1)
        val rLat2 = Math.toRadians(lat2)

        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(rLat1) * cos(rLat2) * sin(dLon / 2) * sin(dLon / 2)
        val c = 2 * asin(sqrt(a.coerceIn(0.0, 1.0)))
        return EARTH_RADIUS_KM * c
    }

    /**
     * Maps coordinates to the nearest supported city center.
     * If the user is farther than [COVERAGE_RADIUS_KM] from all supported cities,
     * returns [ALL_REGIONS_LABEL] as the selected region filter while honestly reporting
     * the closest city name and distance.
     */
    fun findNearestSupportedRegion(
        latitude: Double,
        longitude: Double,
        accuracyMeters: Float? = null,
    ): UserLocationResult {
        val closest = supportedRegionCenters.minBy { center ->
            haversineDistanceKm(latitude, longitude, center.latitude, center.longitude)
        }
        val distanceKm = haversineDistanceKm(latitude, longitude, closest.latitude, closest.longitude)
        val withinCoverage = distanceKm <= COVERAGE_RADIUS_KM
        return UserLocationResult(
            latitude = latitude,
            longitude = longitude,
            nearestRegion = if (withinCoverage) closest.name else ALL_REGIONS_LABEL,
            closestCityName = closest.name,
            distanceToRegionKm = distanceKm,
            isWithinCoverageArea = withinCoverage,
            accuracyMeters = accuracyMeters,
        )
    }

    /**
     * Sorts verified providers from closest to farthest relative to the customer's coordinates.
     */
    fun sortProvidersByDistance(
        userLatitude: Double,
        userLongitude: Double,
        providers: List<VerifiedProviderLocation>,
    ): List<ProviderWithDistance> {
        return providers
            .map { provider ->
                ProviderWithDistance(
                    provider = provider,
                    distanceKm = haversineDistanceKm(
                        userLatitude,
                        userLongitude,
                        provider.latitude,
                        provider.longitude,
                    ),
                )
            }
            .sortedBy { it.distanceKm }
    }

    fun formatDistanceKm(distanceKm: Double): String {
        return when {
            distanceKm < 1.0 -> "أقل من 1 كم"
            distanceKm < 10.0 -> {
                val rounded = (distanceKm * 10.0).roundToInt() / 10.0
                "$rounded كم"
            }
            else -> "${distanceKm.roundToInt()} كم"
        }
    }

    fun hasLocationPermission(context: Context): Boolean {
        val coarse = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
        return coarse || hasFineLocationPermission(context)
    }

    fun hasFineLocationPermission(context: Context): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION,
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun isLocationEnabled(context: Context): Boolean {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return false
        return LocationManagerCompat.isLocationEnabled(manager)
    }

    fun openLocationSettings(context: Context) {
        val intent = Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openAppSettings(context: Context) {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    /**
     * Fetches a single foreground device location using Android's built-in [LocationManager].
     * Coordinates are kept strictly in memory and never logged or written to disk.
     *
     * @return a cancel lambda that stops any in-flight location request cleanly.
     */
    @SuppressLint("MissingPermission")
    fun fetchCurrentLocation(
        context: Context,
        onResult: (UserLocationResult) -> Unit,
        onError: (LocationUiState) -> Unit,
    ): () -> Unit {
        if (!hasLocationPermission(context)) {
            onError(LocationUiState.PermissionDenied)
            return {}
        }

        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        if (manager == null || !LocationManagerCompat.isLocationEnabled(manager)) {
            onError(LocationUiState.LocationDisabled)
            return {}
        }

        val lastKnown = getBestLastKnownLocation(context, manager)
        val nowMs = System.currentTimeMillis()
        if (lastKnown != null && (nowMs - lastKnown.time) in 0L..FRESH_FIX_MAX_AGE_MS) {
            onResult(lastKnown.toResult())
            return {}
        }

        val candidateProvider = pickBestEnabledProvider(context, manager)
        if (candidateProvider == null) {
            if (lastKnown != null) {
                onResult(lastKnown.toResult())
            } else {
                onError(LocationUiState.Unavailable)
            }
            return {}
        }

        val mainHandler = Handler(Looper.getMainLooper())
        var completed = false
        var cancelAction: () -> Unit = {}

        val timeoutRunnable = Runnable {
            if (!completed) {
                completed = true
                cancelAction()
                if (lastKnown != null) {
                    onResult(lastKnown.toResult())
                } else {
                    onError(LocationUiState.Unavailable)
                }
            }
        }
        mainHandler.postDelayed(timeoutRunnable, LOCATION_TIMEOUT_MS)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val signal = CancellationSignal()
            cancelAction = { signal.cancel() }
            try {
                manager.getCurrentLocation(
                    candidateProvider,
                    signal,
                    ContextCompat.getMainExecutor(context),
                ) { location ->
                    if (completed) return@getCurrentLocation
                    completed = true
                    mainHandler.removeCallbacks(timeoutRunnable)
                    val chosen = location ?: lastKnown
                    if (chosen != null) {
                        onResult(chosen.toResult())
                    } else {
                        onError(LocationUiState.Unavailable)
                    }
                }
            } catch (_: SecurityException) {
                completed = true
                mainHandler.removeCallbacks(timeoutRunnable)
                onError(LocationUiState.PermissionDenied)
            } catch (_: IllegalArgumentException) {
                completed = true
                mainHandler.removeCallbacks(timeoutRunnable)
                if (lastKnown != null) onResult(lastKnown.toResult())
                else onError(LocationUiState.Unavailable)
            }
        } else {
            val listener = object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    if (completed) return
                    completed = true
                    mainHandler.removeCallbacks(timeoutRunnable)
                    runCatching { manager.removeUpdates(this) }
                    onResult(location.toResult())
                }

                @Deprecated("Deprecated in Java")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
            }
            cancelAction = { runCatching { manager.removeUpdates(listener) } }
            try {
                @Suppress("DEPRECATION")
                manager.requestSingleUpdate(candidateProvider, listener, Looper.getMainLooper())
            } catch (_: SecurityException) {
                completed = true
                mainHandler.removeCallbacks(timeoutRunnable)
                onError(LocationUiState.PermissionDenied)
            } catch (_: IllegalArgumentException) {
                completed = true
                mainHandler.removeCallbacks(timeoutRunnable)
                if (lastKnown != null) onResult(lastKnown.toResult())
                else onError(LocationUiState.Unavailable)
            }
        }

        return {
            if (!completed) {
                completed = true
                mainHandler.removeCallbacks(timeoutRunnable)
                cancelAction()
            }
        }
    }

    @SuppressLint("MissingPermission")
    private fun getBestLastKnownLocation(context: Context, manager: LocationManager): Location? {
        if (!hasLocationPermission(context)) return null
        val providers = buildList {
            if (hasFineLocationPermission(context)) add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }
        return providers
            .mapNotNull { provider ->
                runCatching {
                    if (manager.isProviderEnabled(provider)) manager.getLastKnownLocation(provider)
                    else null
                }.getOrNull()
            }
            .minByOrNull { loc ->
                // Prefer newer fixes, breaking ties with tighter accuracy
                val agePenalty = ((System.currentTimeMillis() - loc.time).coerceAtLeast(0L) / 60_000L) * 50f
                (if (loc.hasAccuracy()) loc.accuracy else 1000f) + agePenalty
            }
    }

    private fun pickBestEnabledProvider(context: Context, manager: LocationManager): String? {
        val preferred = buildList {
            if (hasFineLocationPermission(context)) {
                add(LocationManager.NETWORK_PROVIDER)
                add(LocationManager.GPS_PROVIDER)
            } else {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }
        return preferred.firstOrNull { provider ->
            runCatching { manager.isProviderEnabled(provider) }.getOrDefault(false)
        }
    }

    private fun Location.toResult(): UserLocationResult {
        return findNearestSupportedRegion(
            latitude = latitude,
            longitude = longitude,
            accuracyMeters = if (hasAccuracy()) accuracy else null,
        )
    }
}
