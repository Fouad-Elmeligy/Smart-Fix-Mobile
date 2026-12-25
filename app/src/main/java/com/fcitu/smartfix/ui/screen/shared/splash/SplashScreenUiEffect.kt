package com.fcitu.smartfix.ui.screen.shared.splash

import com.fcitu.smartfix.domain.model.UserRole

sealed interface SplashScreenUiEffect {
    data class NavigateToHome(val role: UserRole) : SplashScreenUiEffect
    /**
     * isFirstLaunch == true means this is the very first time the app runs.
     * Today both paths navigate to Login; when the Onboarding screen exists,
     * navigate to it first for first-time users.
     */
    data class NavigateToLogin(val isFirstLaunch: Boolean) : SplashScreenUiEffect
}