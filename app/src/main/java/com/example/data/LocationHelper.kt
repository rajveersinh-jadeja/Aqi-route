package com.example.data

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.domain.MonitoredLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

class LocationHelper(private val context: Context) {

    fun hasFineLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun hasLocationPermission(): Boolean {
        return hasFineLocationPermission() || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    @SuppressLint("MissingPermission")
    suspend fun getCurrentLocation(): Result<MonitoredLocation> {
        if (!hasLocationPermission()) {
            return Result.failure(SecurityException("Location permission not granted"))
        }

        val fusedClient = LocationServices.getFusedLocationProviderClient(context)
        val priority = if (hasFineLocationPermission()) {
            Priority.PRIORITY_HIGH_ACCURACY
        } else {
            Priority.PRIORITY_BALANCED_POWER_ACCURACY
        }

        val androidLocation = suspendCancellableCoroutine<android.location.Location?> { cont ->
            val tokenSource = CancellationTokenSource()
            cont.invokeOnCancellation { tokenSource.cancel() }

            fusedClient.getCurrentLocation(priority, tokenSource.token)
                .addOnSuccessListener { loc ->
                    if (loc != null) {
                        if (cont.isActive) cont.resume(loc)
                    } else {
                        fusedClient.lastLocation
                            .addOnSuccessListener { last ->
                                if (cont.isActive) cont.resume(last)
                            }
                            .addOnFailureListener {
                                if (cont.isActive) cont.resume(null)
                            }
                    }
                }
                .addOnFailureListener {
                    fusedClient.lastLocation
                        .addOnSuccessListener { last ->
                            if (cont.isActive) cont.resume(last)
                        }
                        .addOnFailureListener {
                            if (cont.isActive) cont.resume(null)
                        }
                }
        } ?: return Result.failure(IllegalStateException("Unable to determine device location right now"))

        val (placeName, region, country) = reverseGeocode(
            androidLocation.latitude,
            androidLocation.longitude
        )

        return Result.success(
            MonitoredLocation(
                id = "gps_current",
                name = placeName,
                region = region,
                country = country,
                latitude = androidLocation.latitude,
                longitude = androidLocation.longitude,
                isCurrentGps = true
            )
        )
    }

    private suspend fun reverseGeocode(lat: Double, lon: Double): Triple<String, String, String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val geocoder = Geocoder(context, Locale.getDefault())
                @Suppress("DEPRECATION")
                val addresses = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(lat, lon, 1) { list ->
                            if (cont.isActive) cont.resume(list)
                        }
                    }
                } else {
                    geocoder.getFromLocation(lat, lon, 1) ?: emptyList()
                }
                val first = addresses.firstOrNull()
                val streetOrArea = listOfNotNull(
                    first?.thoroughfare?.takeIf { it.isNotBlank() },
                    first?.subLocality?.takeIf { it.isNotBlank() }
                ).distinct().joinToString(", ")
                val city = first?.locality ?: first?.subAdminArea ?: ""
                val placeName = when {
                    streetOrArea.isNotBlank() -> streetOrArea
                    !first?.featureName.isNullOrBlank() && first?.featureName != first?.countryName -> first!!.featureName
                    city.isNotBlank() -> city
                    !first?.adminArea.isNullOrBlank() -> first!!.adminArea
                    else -> "My Location"
                }
                val region = listOfNotNull(
                    city.takeIf { it.isNotBlank() && it != placeName },
                    first?.adminArea?.takeIf { it.isNotBlank() && it != placeName }
                ).distinct().joinToString(", ")
                val country = first?.countryName ?: ""
                Triple(placeName, region, country)
            }.getOrElse {
                Triple("My Location", "", "")
            }
        }
}
