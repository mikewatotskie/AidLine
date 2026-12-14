package com.example.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Looper
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class LocationPermissionState {
    NOT_REQUESTED,
    GRANTED_PRECISE,
    GRANTED_APPROXIMATE,
    DENIED
}

data class GpsTelemetryState(
    val permissionState: LocationPermissionState = LocationPermissionState.NOT_REQUESTED,
    val isAcquiring: Boolean = false,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val accuracyMeters: Float? = null,
    val providerLabel: String = "",
    val fixTimestampMs: Long? = null,
    val resolvedAddress: String? = null,
    val isResolvingAddress: Boolean = false,
    val errorMessage: String? = null
) {
    val hasCoordinates: Boolean get() = latitude != null && longitude != null
}

/**
 * Pure coordinate & SOS message formatter for dispatcher readout, SMS handoff, and unit testing.
 */
object SosPayloadFormatter {

    fun formatDecimalCoordinates(latitude: Double, longitude: Double): String {
        val latDir = if (latitude >= 0.0) "N" else "S"
        val lonDir = if (longitude >= 0.0) "E" else "W"
        return String.format(
            Locale.US,
            "%.5f° %s, %.5f° %s",
            abs(latitude),
            latDir,
            abs(longitude),
            lonDir
        )
    }

    fun formatRawLatLon(latitude: Double, longitude: Double): String {
        return String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
    }

    fun buildGoogleMapsUrl(latitude: Double, longitude: Double): String {
        return String.format(Locale.US, "https://maps.google.com/?q=%.5f,%.5f", latitude, longitude)
    }

    fun buildSosMessage(
        emergencyNote: String,
        latitude: Double?,
        longitude: Double?,
        accuracyMeters: Float?,
        resolvedAddress: String?,
        manualLandmark: String
    ): String {
        val cleanNote = emergencyNote.trim().ifBlank { "Emergency — please help and contact me immediately." }
        val cleanAddress = resolvedAddress?.trim().orEmpty()
        val cleanLandmark = manualLandmark.trim()

        return buildString {
            append("SOS EMERGENCY: ")
            append(cleanNote)
            if (latitude != null && longitude != null) {
                append("\nGPS: ")
                append(formatDecimalCoordinates(latitude, longitude))
                if (accuracyMeters != null && accuracyMeters > 0f) {
                    append(" (±")
                    append(accuracyMeters.roundToInt())
                    append("m)")
                }
                append("\nMap: ")
                append(buildGoogleMapsUrl(latitude, longitude))
            }
            if (cleanAddress.isNotBlank()) {
                append("\nArea: ")
                append(cleanAddress)
            }
            if (cleanLandmark.isNotBlank()) {
                append("\nLandmark: ")
                append(cleanLandmark)
            }
            if (latitude == null && longitude == null && cleanAddress.isBlank() && cleanLandmark.isBlank()) {
                append("\nLocation: GPS signal pending — please call me back immediately.")
            }
        }
    }
}

/**
 * Native Android LocationManager + Geocoder engine for live GPS SOS coordinates.
 * Satellite GPS locks work 100% offline; human-readable street/barangay lookup enriches when online.
 */
class GpsLocationEngine(context: Context) {

    private val appContext = context.applicationContext
    private val locationManager = appContext.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _state = MutableStateFlow(GpsTelemetryState())
    val state: StateFlow<GpsTelemetryState> = _state.asStateFlow()

    private var timeoutJob: Job? = null
    private var geocodeJob: Job? = null
    private var activeListeners: List<LocationListener> = emptyList()
    @Volatile
    private var isReleased = false

    init {
        refreshPermissionState(markDeniedIfMissing = false)
    }

    fun refreshPermissionState(markDeniedIfMissing: Boolean = false): LocationPermissionState {
        val fineGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = ContextCompat.checkSelfPermission(
            appContext,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val next = when {
            fineGranted -> LocationPermissionState.GRANTED_PRECISE
            coarseGranted -> LocationPermissionState.GRANTED_APPROXIMATE
            markDeniedIfMissing -> LocationPermissionState.DENIED
            else -> LocationPermissionState.NOT_REQUESTED
        }
        _state.update { it.copy(permissionState = next) }
        return next
    }

    @SuppressLint("MissingPermission")
    fun acquireLocationFix() {
        if (isReleased) return
        val perm = refreshPermissionState(markDeniedIfMissing = false)
        if (perm != LocationPermissionState.GRANTED_PRECISE && perm != LocationPermissionState.GRANTED_APPROXIMATE) {
            _state.update {
                it.copy(
                    isAcquiring = false,
                    errorMessage = "Enable foreground location permission to read live GPS coordinates."
                )
            }
            return
        }

        val manager = locationManager
        if (manager == null) {
            _state.update {
                it.copy(
                    isAcquiring = false,
                    errorMessage = "Location hardware service is unavailable on this device."
                )
            }
            return
        }

        stopUpdates()

        // 1. Seed immediately from freshest cached location so emergency coordinates appear right away
        val candidateProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(LocationManager.FUSED_PROVIDER)
            }
            add(LocationManager.GPS_PROVIDER)
            add(LocationManager.NETWORK_PROVIDER)
            add(LocationManager.PASSIVE_PROVIDER)
        }

        val bestLastKnown = candidateProviders
            .mapNotNull { provider ->
                runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
            }
            .maxByOrNull { it.time }

        if (bestLastKnown != null) {
            applyLocation(bestLastKnown, keepAcquiring = true)
        } else {
            _state.update { it.copy(isAcquiring = true, errorMessage = null) }
        }

        // 2. Request live satellite/network fix updates
        val activeProviders = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                runCatching { manager.isProviderEnabled(LocationManager.FUSED_PROVIDER) }.getOrDefault(false)
            ) {
                add(LocationManager.FUSED_PROVIDER)
            }
            if (runCatching { manager.isProviderEnabled(LocationManager.GPS_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.GPS_PROVIDER)
            }
            if (runCatching { manager.isProviderEnabled(LocationManager.NETWORK_PROVIDER) }.getOrDefault(false)) {
                add(LocationManager.NETWORK_PROVIDER)
            }
        }

        if (activeProviders.isEmpty()) {
            _state.update {
                it.copy(
                    isAcquiring = false,
                    errorMessage = if (it.hasCoordinates) {
                        "Device Location/GPS toggle is off — showing last cached fix."
                    } else {
                        "Device Location (GPS) is turned off. Turn on Location in Android Quick Settings or type a landmark below."
                    }
                )
            }
            return
        }

        val listeners = activeProviders.map { provider ->
            object : LocationListener {
                override fun onLocationChanged(location: Location) {
                    val isSharpFix = location.hasAccuracy() && location.accuracy <= 35f
                    applyLocation(location, keepAcquiring = !isSharpFix)
                    if (isSharpFix) {
                        stopUpdates()
                    }
                }

                @Deprecated("Deprecated in Android API")
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) = Unit
            }
        }

        activeListeners = listeners
        activeProviders.zip(listeners).forEach { (provider, listener) ->
            runCatching {
                manager.requestLocationUpdates(
                    provider,
                    1_000L,
                    0f,
                    listener,
                    Looper.getMainLooper()
                )
            }
        }

        timeoutJob?.cancel()
        timeoutJob = scope.launch {
            delay(15_000L)
            stopUpdates()
            _state.update { current ->
                current.copy(
                    isAcquiring = false,
                    errorMessage = if (!current.hasCoordinates) {
                        "GPS satellites still locking indoors. Step near a window or enter a manual landmark below."
                    } else {
                        null
                    }
                )
            }
        }
    }

    private fun applyLocation(location: Location, keepAcquiring: Boolean) {
        val providerLabel = when (location.provider) {
            LocationManager.GPS_PROVIDER -> "GPS Satellite"
            LocationManager.NETWORK_PROVIDER -> "Cell / Wi-Fi"
            "fused" -> "Fused GPS"
            else -> "Device Sensor"
        }

        _state.update {
            it.copy(
                isAcquiring = keepAcquiring,
                latitude = location.latitude,
                longitude = location.longitude,
                accuracyMeters = if (location.hasAccuracy()) location.accuracy else null,
                providerLabel = providerLabel,
                fixTimestampMs = System.currentTimeMillis(),
                errorMessage = null
            )
        }

        reverseGeocodeAsync(location.latitude, location.longitude)
    }

    private fun reverseGeocodeAsync(latitude: Double, longitude: Double) {
        if (isReleased || !Geocoder.isPresent()) return
        geocodeJob?.cancel()
        geocodeJob = scope.launch {
            _state.update { it.copy(isResolvingAddress = true) }
            runCatching {
                val geocoder = Geocoder(appContext, Locale.getDefault())
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    geocoder.getFromLocation(latitude, longitude, 1, object : Geocoder.GeocodeListener {
                        override fun onGeocode(addresses: MutableList<Address>) {
                            val formatted = addresses.firstOrNull()?.let { formatAddress(it) }
                            _state.update {
                                it.copy(
                                    resolvedAddress = formatted ?: it.resolvedAddress,
                                    isResolvingAddress = false
                                )
                            }
                        }

                        override fun onError(errorMessage: String?) {
                            _state.update { it.copy(isResolvingAddress = false) }
                        }
                    })
                } else {
                    @Suppress("DEPRECATION")
                    val addresses = geocoder.getFromLocation(latitude, longitude, 1)
                    val formatted = addresses?.firstOrNull()?.let { formatAddress(it) }
                    _state.update {
                        it.copy(
                            resolvedAddress = formatted ?: it.resolvedAddress,
                            isResolvingAddress = false
                        )
                    }
                }
            }.onFailure {
                _state.update { it.copy(isResolvingAddress = false) }
            }
        }
    }

    private fun formatAddress(address: Address): String? {
        val parts = listOfNotNull(
            address.thoroughfare?.takeIf { it.isNotBlank() },
            address.subLocality?.takeIf { it.isNotBlank() },
            address.locality?.takeIf { it.isNotBlank() },
            address.adminArea?.takeIf { it.isNotBlank() }
        ).distinct()
        return if (parts.isNotEmpty()) {
            parts.joinToString(", ")
        } else {
            address.getAddressLine(0)?.takeIf { it.isNotBlank() }
        }
    }

    fun stopUpdates() {
        timeoutJob?.cancel()
        timeoutJob = null
        val manager = locationManager ?: return
        activeListeners.forEach { listener ->
            runCatching { manager.removeUpdates(listener) }
        }
        activeListeners = emptyList()
    }

    fun release() {
        if (isReleased) return
        isReleased = true
        stopUpdates()
        geocodeJob?.cancel()
        scope.cancel()
    }
}
