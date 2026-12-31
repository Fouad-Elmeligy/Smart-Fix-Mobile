package com.fcitu.smartfix.ui.screen.customer.map

import android.content.Context
import com.fcitu.smartfix.R
import com.fcitu.smartfix.domain.entity.Address
import com.fcitu.smartfix.domain.service.LocationService
import com.fcitu.smartfix.ui.shared.BaseViewModel
import java.util.Locale

class MapPickerViewModel(
    private val locationService: LocationService,
    private val appContext: Context,
) : BaseViewModel<MapPickerUiState, MapPickerUiEffect>(MapPickerUiState()),
    MapPickerInteractionListener {

    override fun onMapReady() {
        moveToCurrentLocation()
    }

    override fun onMyLocationRequested() {
        moveToCurrentLocation()
    }

    override fun onCameraCenterChanged(latitude: Double, longitude: Double) {
        updateState {
            it.copy(latitude = latitude, longitude = longitude, isResolvingAddress = true)
        }
        tryToExecute(
            execute = {
                locationService.reverseGeocode(Address.Location(latitude, longitude))
                    ?: formatCoordinates(latitude, longitude)
            },
            onSuccess = { address ->
                updateState {
                    it.copy(selectedAddress = address, isResolvingAddress = false)
                }
            },
            onError = {
                // The picked point is still valid even without an address text:
                // keep the coordinates visible so the user can confirm as-is.
                updateState {
                    it.copy(
                        selectedAddress = formatCoordinates(latitude, longitude),
                        isResolvingAddress = false
                    )
                }
            }
        )
    }

    private fun moveToCurrentLocation() {
        // Without permission the map stays fully usable — the user can pick
        // any point; the screen shows an "enable location" banner instead.
        if (!locationService.hasPermission) return
        tryToExecute(
            onStart = { updateState { it.copy(isLoadingCurrentLocation = true) } },
            execute = { locationService.getCurrentLocation() },
            onSuccess = { point ->
                updateState {
                    it.copy(
                        isLoadingCurrentLocation = false,
                        cameraTarget = point,
                        cameraZoom = MapPickerUiState.DEFAULT_ZOOM,
                        cameraRequestId = it.cameraRequestId + 1
                    )
                }
            },
            onError = { error ->
                updateState { it.copy(isLoadingCurrentLocation = false) }
                emitEffect(
                    MapPickerUiEffect.ShowSnackBar(
                        error.message ?: appContext.getString(R.string.error_unknown)
                    )
                )
            }
        )
    }

    private fun formatCoordinates(latitude: Double, longitude: Double): String =
        String.format(Locale.US, "%.5f, %.5f", latitude, longitude)
}
