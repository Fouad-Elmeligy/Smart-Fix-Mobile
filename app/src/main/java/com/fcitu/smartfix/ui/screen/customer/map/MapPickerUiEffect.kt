package com.fcitu.smartfix.ui.screen.customer.map

sealed interface MapPickerUiEffect {
    data class ShowSnackBar(val message: String, val isError: Boolean = true) : MapPickerUiEffect
}
