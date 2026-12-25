package com.fcitu.smartfix.ui.screen.shared.splash

data class SplashUiState(
    val isLoading: Boolean = false,
    val showConnectionError: Boolean = false,
    val errorMessage: String? = null,
)
