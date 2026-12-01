package com.example.sensors

import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.os.Build
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.coroutines.resume

data class DetectedLocation(
    val latitude: Double,
    val longitude: Double,
    val cityName: String,
    val countryName: String
)

class LocationHelper(private val context: Context) {
    private val fusedClient = LocationServices.getFusedLocationProviderClient(context)

    @SuppressLint("MissingPermission")
    suspend fun detectCurrentLocation(): Result<DetectedLocation> {
        return try {
            val coords = suspendCancellableCoroutine<Pair<Double, Double>?> { cont ->
                val cts = CancellationTokenSource()
                cont.invokeOnCancellation { cts.cancel() }

                fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cts.token)
                    .addOnSuccessListener { loc ->
                        if (loc != null) {
                            cont.resume(loc.latitude to loc.longitude)
                        } else {
                            fusedClient.lastLocation
                                .addOnSuccessListener { last ->
                                    if (last != null) cont.resume(last.latitude to last.longitude)
                                    else cont.resume(null)
                                }
                                .addOnFailureListener { cont.resume(null) }
                        }
                    }
                    .addOnFailureListener {
                        fusedClient.lastLocation
                            .addOnSuccessListener { last ->
                                if (last != null) cont.resume(last.latitude to last.longitude)
                                else cont.resume(null)
                            }
                            .addOnFailureListener { cont.resume(null) }
                    }
            } ?: return Result.failure(IllegalStateException("Unable to obtain GPS fix. Ensure location is turned on or search a city."))

            val (city, country) = reverseGeocode(coords.first, coords.second)
            Result.success(
                DetectedLocation(
                    latitude = coords.first,
                    longitude = coords.second,
                    cityName = city,
                    countryName = country
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @Suppress("DEPRECATION")
    private suspend fun reverseGeocode(lat: Double, lon: Double): Pair<String, String> = withContext(Dispatchers.IO) {
        try {
            val geocoder = Geocoder(context, Locale.getDefault())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                suspendCancellableCoroutine { cont ->
                    geocoder.getFromLocation(lat, lon, 1) { addresses ->
                        val addr = addresses.firstOrNull()
                        val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: "Current Location"
                        val country = addr?.countryName ?: ""
                        cont.resume(city to country)
                    }
                }
            } else {
                val list = geocoder.getFromLocation(lat, lon, 1)
                val addr = list?.firstOrNull()
                val city = addr?.locality ?: addr?.subAdminArea ?: addr?.adminArea ?: "Current Location"
                val country = addr?.countryName ?: ""
                city to country
            }
        } catch (_: Exception) {
            "Current Location" to String.format(Locale.US, "%.2f°, %.2f°", lat, lon)
        }
    }
}
