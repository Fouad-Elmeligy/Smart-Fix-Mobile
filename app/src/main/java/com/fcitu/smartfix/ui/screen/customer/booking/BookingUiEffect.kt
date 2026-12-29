package com.fcitu.smartfix.ui.screen.customer.booking

sealed interface BookingUiEffect {
    data object RequestLocation : BookingUiEffect
    data class ShowSnackBar(val message: String, val isError: Boolean) : BookingUiEffect
    data object LaunchImagePicker : BookingUiEffect
    data object NavigateToMap : BookingUiEffect
    data object ProblemSubmittedSuccessfully : BookingUiEffect
}
