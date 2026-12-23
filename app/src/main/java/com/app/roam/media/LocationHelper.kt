package com.app.roam.media

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class TaggedLocation(
    val latitude: Double,
    val longitude: Double,
    val locationName: String?
)

class LocationHelper(private val context: Context) {

    fun hasLocationPermission(): Boolean {
        val fine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fine || coarse
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(reverseGeocode: Boolean = true): TaggedLocation? {
        if (!hasLocationPermission()) return null

        val fusedLocation = runCatching { fetchFusedLocation() }.getOrNull()
        val location = fusedLocation ?: runCatching { fetchLastKnownLocationManager() }.getOrNull()
            ?: return null

        val label = if (reverseGeocode) {
            reverseGeocodeName(location.latitude, location.longitude)
        } else {
            null
        }
        return TaggedLocation(
            latitude = location.latitude,
            longitude = location.longitude,
            locationName = label
        )
    }

    @SuppressLint("MissingPermission")
    private suspend fun fetchFusedLocation(): Location? =
        suspendCancellableCoroutine { cont ->
            val client = LocationServices.getFusedLocationProviderClient(context)
            val cts = CancellationTokenSource()
            cont.invokeOnCancellation { cts.cancel() }

            client.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        if (cont.isActive) cont.resume(loc)
                    } else {
                        client.lastLocation
                            .addOnSuccessListener { last ->
                                if (cont.isActive) cont.resume(last)
                            }
                            .addOnFailureListener {
                                if (cont.isActive) cont.resume(null)
                            }
                    }
                }
                .addOnFailureListener {
                    if (cont.isActive) cont.resume(null)
                }
        }

    @SuppressLint("MissingPermission")
    private fun fetchLastKnownLocationManager(): Location? {
        val manager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
            ?: return null
        val providers = listOf(
            LocationManager.GPS_PROVIDER,
            LocationManager.NETWORK_PROVIDER,
            LocationManager.PASSIVE_PROVIDER
        )
        return providers.mapNotNull { provider ->
            runCatching { manager.getLastKnownLocation(provider) }.getOrNull()
        }.maxByOrNull { it.time }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocodeName(lat: Double, lon: Double): String? =
        withContext(Dispatchers.IO) {
            if (!Geocoder.isPresent()) return@withContext null
            try {
                val geocoder = Geocoder(context, Locale.getDefault())
                val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lon, 1) { list ->
                            if (cont.isActive) cont.resume(list)
                        }
                    }
                } else {
                    geocoder.getFromLocation(lat, lon, 1)
                }
                val address = addresses?.firstOrNull() ?: return@withContext null
                val parts = listOfNotNull(
                    address.subLocality ?: address.featureName?.takeIf { it.length > 2 && !it.all { c -> c.isDigit() } },
                    address.locality ?: address.subAdminArea,
                    address.adminArea
                ).distinct()
                parts.take(2).joinToString(", ").ifBlank { address.countryName }
            } catch (_: Exception) {
                null
            }
        }
}
