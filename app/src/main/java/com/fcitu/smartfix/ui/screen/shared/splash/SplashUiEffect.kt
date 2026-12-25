package com.fcitu.smartfix.ui.screen.shared.splash

sealed interface SplashUiEffect {
    data object NavigateToLogin : SplashUiEffect
    data object NavigateToCustomerHome : SplashUiEffect
    data object NavigateToTechnicianHome : SplashUiEffect
}
