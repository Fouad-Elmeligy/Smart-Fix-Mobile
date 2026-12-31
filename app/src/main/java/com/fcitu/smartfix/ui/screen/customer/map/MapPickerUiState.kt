package com.fcitu.smartfix.ui.screen.customer.map

import com.fcitu.smartfix.domain.entity.Address

data class MapPickerUiState(
    /** Human-readable address of the picked point, shown in the bottom card. */
    val selectedAddress: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    /** True while the address of the latest camera position is being resolved. */
    val isResolvingAddress: Boolean = false,
    /** True while the current position is being fetched for re-centring. */
    val isLoadingCurrentLocation: Boolean = false,
    /** Where the camera should fly to next (e.g. the user's position). */
    val cameraTarget: Address.Location? = null,
    val cameraZoom: Float = DEFAULT_ZOOM,
    /** Bumped on every new target so repeated identical targets re-trigger. */
    val cameraRequestId: Int = 0,
) {
    companion object {
        /** Zoom used whenever the camera is repositioned programmatically. */
        const val DEFAULT_ZOOM = 17f
    }
}
