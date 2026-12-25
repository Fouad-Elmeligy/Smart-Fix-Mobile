package com.fcitu.smartfix.ui.screen.shared.splash

import com.fcitu.smartfix.domain.repository.AuthRepository
import com.fcitu.smartfix.domain.repository.AuthState
import com.fcitu.smartfix.domain.repository.IdentityRepository
import com.fcitu.smartfix.ui.shared.BaseViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

class SplashScreenViewModel(
    private val authRepository: AuthRepository,
    private val identityRepository: IdentityRepository
) : BaseViewModel<SplashScreenUiState, SplashScreenUiEffect>(
    SplashScreenUiState()
) {

    init {
        resolveNavigation()
    }

    private fun resolveNavigation() {
        tryToExecute(
            onStart = { updateState { it.copy(isLoading = true) } },
            execute = ::resolveDestination,
            onSuccess = { updateState { it.copy(isLoading = false) } },
            onError = { onResolveError() }
        )
    }

    /**
     * Keeps the splash visible for branding, then waits for Firebase Auth to
     * restore (or drop) the session before deciding the destination.
     * This is source of truth for the session; the DataStore cache is only a hint.
     */
    private suspend fun resolveDestination() {
        delay(1500)
        val authState = authRepository.observeAuthState().first { it !is AuthState.Loading }
        when (authState) {
            is AuthState.Authenticated -> navigateAuthenticated()
            AuthState.Unauthenticated -> navigateUnauthenticated()
            AuthState.EmailNotVerified -> navigateUnauthenticated()
            AuthState.Loading -> navigateUnauthenticated()
        }
    }

    private suspend fun navigateAuthenticated() {
        // Firebase session is alive; refresh the local role from Firestore
        val user = authRepository.getCurrentUser()
        if (user == null) {
            // Signed in on Firebase but the profile document is missing → force login
            runCatching { authRepository.logout() }
            navigateUnauthenticated()
        } else {
            identityRepository.saveSession(
                role = user.role,
                isLoggedIn = true,
                userId = user.id,
                cachedName = user.firstName
            )
            emitEffect(SplashScreenUiEffect.NavigateToHome(user.role))
        }
    }

    private suspend fun navigateUnauthenticated() {
        val isFirstLaunch = identityRepository.getIsFirstLaunch()
        emitEffect(SplashScreenUiEffect.NavigateToLogin(isFirstLaunch = isFirstLaunch))
    }

    private fun onResolveError() {
        updateState { it.copy(isLoading = false) }
        // Could not determine the auth state (e.g. no Google Play services) → fail safe to Login
        emitEffect(SplashScreenUiEffect.NavigateToLogin(isFirstLaunch = false))
    }
}