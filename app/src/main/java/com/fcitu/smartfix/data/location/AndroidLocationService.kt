package com.fcitu.smartfix.data.location

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Looper
import androidx.core.content.ContextCompat
import com.fcitu.smartfix.domain.entity.Address
import com.fcitu.smartfix.domain.exception.SmartFixException
import com.fcitu.smartfix.domain.service.LocationService
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.util.Locale

/**
 * Android implementation of [LocationService] built on Google Play
 * Services' FusedLocationProviderClient (power-efficient, merges GPS/Wi-Fi/
 * cell signals) plus the platform Geocoder for address <-> coordinate
 * translation.
 *
 * Every failure is mapped here, in the data layer, to a [SmartFixException]
 * with a user-readable message — the same policy as the Cloudinary uploader —
 * so screens never see raw Android exceptions.
 */
class AndroidLocationService(
    private val context: Context,
) : LocationService {

    private val fusedClient by lazy {
        LocationServices.getFusedLocationProviderClient(context)
    }

    override val hasPermission: Boolean
        get() = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED

    @SuppressLint("MissingPermission") // guarded by the hasPermission check above
    override suspend fun getCurrentLocation(): Address.Location = withContext(Dispatchers.IO) {
        if (!hasPermission) throw SmartFixException(PERMISSION_REQUIRED_MESSAGE)
        try {
            // A fresh high-accuracy fix first; when the device cannot produce
            // one quickly (indoors, GPS warming up), fall back to the last
            // known position instead of failing outright.
            val current = fusedClient
                .getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .await()
            val location = current ?: fusedClient.lastLocation.await()
            if (location == null) {
                throw SmartFixException(LOCATION_UNAVAILABLE_MESSAGE)
            }
            Address.Location(latitude = location.latitude, longitude = location.longitude)
        } catch (e: CancellationException) {
            // The caller moved on (e.g. left the screen) — cancellation is not
            // a location failure, so it propagates untouched.
            throw e
        } catch (e: SmartFixException) {
            throw e
        } catch (e: Exception) {
            // Play Services hiccup, SecurityException race, task failure —
            // one clear message instead of raw Android errors.
            throw SmartFixException(LOCATION_UNAVAILABLE_MESSAGE)
        }
    }

    override suspend fun reverseGeocode(location: Address.Location): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                @Suppress("DEPRECATION")
                Geocoder(context, Locale.getDefault())
                    .getFromLocation(location.latitude, location.longitude, 1)
                    ?.firstOrNull()
                    ?.getAddressLine(0)
            }.getOrNull()
        }

    override suspend fun geocode(addressText: String): Address.Location? =
        withContext(Dispatchers.IO) {
            runCatching {
                @Suppress("DEPRECATION")
                Geocoder(context, Locale.getDefault())
                    .getFromLocationName(addressText.trim(), 1)
                    ?.firstOrNull()
                    ?.let { Address.Location(latitude = it.latitude, longitude = it.longitude) }
            }.getOrNull()
        }

    @SuppressLint("MissingPermission") // guarded by the hasPermission check
    override fun locationUpdates(intervalMillis: Long): Flow<Address.Location> = callbackFlow {
        if (!hasPermission) {
            close(SmartFixException(PERMISSION_REQUIRED_MESSAGE))
            return@callbackFlow
        }
        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            intervalMillis,
        )
            .setMinUpdateIntervalMillis(intervalMillis / 2)
            .build()
        val callback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                result.lastLocation?.let {
                    trySend(Address.Location(latitude = it.latitude, longitude = it.longitude))
                }
            }
        }
        fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
        // Cancelling the collector (leaving the tracking screen) stops the
        // GPS updates and releases the callback.
        awaitClose { fusedClient.removeLocationUpdates(callback) }
    }

    private companion object {
        const val PERMISSION_REQUIRED_MESSAGE =
            "Location permission is required to use this feature"
        const val LOCATION_UNAVAILABLE_MESSAGE =
            "Couldn't get your location, please make sure GPS is on and try again"
    }
}
