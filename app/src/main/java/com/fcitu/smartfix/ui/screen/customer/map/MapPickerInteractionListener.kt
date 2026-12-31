package com.fcitu.smartfix.ui.screen.customer.map

interface MapPickerInteractionListener {

    /** One-shot after the screen enters composition: recentres on the user when permitted. */
    fun onMapReady()

    /** Fly the camera back to the user's position (my-location button / permission granted). */
    fun onMyLocationRequested()

    /** The camera settled on a new point — resolve its human-readable address. */
    fun onCameraCenterChanged(latitude: Double, longitude: Double)
}
