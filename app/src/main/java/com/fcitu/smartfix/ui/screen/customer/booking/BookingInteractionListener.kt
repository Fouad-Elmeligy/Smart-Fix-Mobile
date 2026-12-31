package com.fcitu.smartfix.ui.screen.customer.booking

import android.net.Uri

interface BookingInteractionListener {
    fun onShortTitleChanged(title: String)
    fun onDetailedDescriptionChanged(description: String)
    fun onProblemPhotoAdded(uris: List<Uri>)
    fun onProblemPhotoRemoved(uri: Uri)
    fun onAddPhotoClicked()
    fun onFloorChanged(floor: String)
    fun onApartmentNoChanged(apartmentNo: String)
    fun onAdditionalNotesChanged(notes: String)
    fun onFindServiceClicked()
    fun onGetCurrentLocationClick()
    fun onUseCurrentLocationClicked()
    /** "Choose on map" option: opens the real map picker screen. */
    fun onChooseOnMapClicked()
    /** "Type address manually" option: switches the dialog to a text field. */
    fun onManualLocationEntryClicked()
    fun onManualLocationDraftChanged(address: String)
    /** Leaves manual entry back to the three options. */
    fun onBackToLocationOptions()
    /** Saves the typed address with its geocoded coordinates. */
    fun onManualAddressConfirmed()
    /** Called by the UI once the location permission has been granted. */
    fun onCurrentLocationPermissionGranted()
    fun onDismissLocationDialog()
    fun onBottomSheetDismissed()
    fun onConfirmDeletePhoto()
    fun onDismissDeletePhoto()
    fun onFindAvailableTechnicianClicked()
    fun onLocationSelected(location: String, latitude: Double? = null, longitude: Double? = null)
}
