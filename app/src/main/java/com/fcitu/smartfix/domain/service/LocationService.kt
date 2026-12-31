package com.fcitu.smartfix.domain.service

import com.fcitu.smartfix.domain.entity.Address
import com.fcitu.smartfix.domain.exception.SmartFixException
import kotlinx.coroutines.flow.Flow

/**
 * Device location + geocoding capabilities, expressed with domain types only
 * so no Android class leaks into the domain layer. The Android implementation
 * (FusedLocationProviderClient + Geocoder) lives in the data layer and is
 * bound to this interface by Koin — the same pattern as ImageUploader.
 *
 * One contract serves both features that need location:
 * - the booking flow today: current location, map picking (reverse geocoding)
 *   and typed addresses (forward geocoding);
 * - live tracking tomorrow: the technician's side collects [locationUpdates]
 *   while on the way and mirrors each fix to the order; the customer's side
 *   renders the technician's position on the map.
 */
interface LocationService {

    /** True when the app may read the device position right now. */
    val hasPermission: Boolean

    /**
     * One-shot current position: a fresh high-accuracy fix when possible,
     * the last known position as fallback. Fails with [SmartFixException]
     * carrying a user-readable message when permission is missing or no
     * fix can be produced (GPS off, no fix yet).
     */
    suspend fun getCurrentLocation(): Address.Location

    /**
     * Human-readable address text for a coordinate (reverse geocoding);
     * null when the device cannot resolve the point (no geocoder backend,
     * unsupported device).
     */
    suspend fun reverseGeocode(location: Address.Location): String?

    /**
     * First coordinate matching an address text (forward geocoding);
     * null when nothing matches or geocoding is unavailable.
     */
    suspend fun geocode(addressText: String): Address.Location?

    /**
     * Continuous position updates on a fixed interval — the foundation of
     * live tracking. Cold flow: updates start when the flow is collected
     * and stop when the collector is cancelled (so leaving the tracking
     * screen frees the GPS automatically).
     */
    fun locationUpdates(
        intervalMillis: Long = DEFAULT_UPDATE_INTERVAL_MILLIS,
    ): Flow<Address.Location>

    companion object {
        const val DEFAULT_UPDATE_INTERVAL_MILLIS = 10_000L
    }
}
