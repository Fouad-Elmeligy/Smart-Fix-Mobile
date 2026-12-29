package com.fcitu.smartfix.ui.screen.customer.booking

import android.content.Context
import android.net.Uri
import com.fcitu.smartfix.R
import com.fcitu.smartfix.domain.useCase.BookingUseCase
import com.fcitu.smartfix.ui.shared.BaseViewModel

class BookingViewModel(
    private val bookingUseCase: BookingUseCase,
    private val appContext: Context,
) : BaseViewModel<BookingUiState, BookingUiEffect>(BookingUiState()), BookingInteractionListener {

    private var serviceCategory: String = ""

    fun setServiceCategory(category: String) {
        serviceCategory = category
    }

    override fun onShortTitleChanged(title: String) {
        updateState {
            it.copy(
                shortTitle = title,
                isShortTitleValid = title.isNotBlank()
            )
        }
    }

    override fun onDetailedDescriptionChanged(description: String) {
        if (description.length > BookingUiState.MAX_DESCRIPTION_LENGTH) return
        updateState {
            it.copy(
                detailedDescription = description,
                isDetailedDescriptionValid = description.isNotBlank()
            )
        }
    }

    override fun onProblemPhotoAdded(uris: List<Uri>) {
        val currentPhotos = state.value.problemPhotos.toMutableList()
        var dropped = false
        uris.forEach { uri ->
            when {
                currentPhotos.contains(uri) -> Unit // skip duplicates silently
                currentPhotos.size < BookingUiState.MAX_PHOTOS -> currentPhotos.add(uri)
                else -> dropped = true
            }
        }
        updateState { it.copy(problemPhotos = currentPhotos) }
        if (dropped) {
            emitEffect(
                BookingUiEffect.ShowSnackBar(
                    appContext.getString(
                        R.string.booking_photos_limit_snackbar,
                        BookingUiState.MAX_PHOTOS
                    ),
                    isError = true
                )
            )
        }
    }

    override fun onProblemPhotoRemoved(uri: Uri) {
        updateState { it.copy(showDeletePhotoDialog = true, photoToDelete = uri) }
    }

    override fun onConfirmDeletePhoto() {
        val uri = state.value.photoToDelete ?: return
        val currentPhotos = state.value.problemPhotos.toMutableList()
        currentPhotos.remove(uri)
        updateState {
            it.copy(
                problemPhotos = currentPhotos,
                showDeletePhotoDialog = false,
                photoToDelete = null
            )
        }
    }

    override fun onDismissDeletePhoto() {
        updateState { it.copy(showDeletePhotoDialog = false, photoToDelete = null) }
    }

    override fun onAddPhotoClicked() {
        val remaining = BookingUiState.MAX_PHOTOS - state.value.problemPhotos.size
        if (remaining > 0) {
            emitEffect(BookingUiEffect.LaunchImagePicker)
        }
    }

    override fun onFloorChanged(floor: String) {
        updateState { it.copy(floor = floor) }
    }

    override fun onApartmentNoChanged(apartmentNo: String) {
        updateState { it.copy(apartmentNo = apartmentNo) }
    }

    override fun onAdditionalNotesChanged(notes: String) {
        if (notes.length > BookingUiState.MAX_NOTES_LENGTH) return
        updateState { it.copy(additionalNotes = notes) }
    }

    override fun onFindServiceClicked() {
        if (state.value.isFormValid) {
            updateState { it.copy(showOrderDetailsBottomSheet = true) }
        } else {
            emitEffect(
                BookingUiEffect.ShowSnackBar(
                    appContext.getString(R.string.booking_fill_required_fields),
                    isError = true
                )
            )
        }
    }

    override fun onGetCurrentLocationClick() {
        updateState { it.copy(showLocationDialog = true) }
    }

    override fun onUseCurrentLocationClicked() {
        updateState { it.copy(showLocationDialog = false) }
        emitEffect(BookingUiEffect.RequestLocation)
    }

    override fun onDismissLocationDialog() {
        updateState { it.copy(showLocationDialog = false) }
    }

    override fun onBottomSheetDismissed() {
        updateState { it.copy(showOrderDetailsBottomSheet = false) }
    }

    override fun onFindAvailableTechnicianClicked() {
        tryToExecute(
            onStart = { updateState { it.copy(isLoading = true) } },
            execute = {
                val currentState = state.value
                bookingUseCase(
                    serviceCategory = serviceCategory,
                    shortTitle = currentState.shortTitle,
                    detailedDescription = currentState.detailedDescription,
                    problemPhotos = currentState.problemPhotos,
                    location = currentState.location,
                    latitude = currentState.latitude,
                    longitude = currentState.longitude,
                    floor = currentState.floor.ifBlank { null },
                    apartmentNo = currentState.apartmentNo.ifBlank { null },
                    additionalNotes = currentState.additionalNotes.ifBlank { null }
                )
            },
            onSuccess = { result ->
                if (result.isSuccess) {
                    updateState {
                        it.copy(
                            isLoading = false,
                            showOrderDetailsBottomSheet = false
                        )
                    }
                    emitEffect(BookingUiEffect.ProblemSubmittedSuccessfully)
                } else {
                    val error = result.exceptionOrNull()
                    updateState { it.copy(isLoading = false, errorMessage = error?.message) }
                    emitEffect(
                        BookingUiEffect.ShowSnackBar(
                            error?.message ?: appContext.getString(R.string.error_unknown),
                            isError = true
                        )
                    )
                }
            },
            onError = { error ->
                updateState { it.copy(isLoading = false, errorMessage = error.message) }
                emitEffect(
                    BookingUiEffect.ShowSnackBar(
                        error.message ?: appContext.getString(R.string.error_unknown),
                        isError = true
                    )
                )
            }
        )
    }

    override fun onLocationSelected(location: String, latitude: Double?, longitude: Double?) {
        updateState {
            it.copy(
                location = location,
                latitude = latitude,
                longitude = longitude,
                isLocationValid = location.isNotBlank()
            )
        }
    }
}
