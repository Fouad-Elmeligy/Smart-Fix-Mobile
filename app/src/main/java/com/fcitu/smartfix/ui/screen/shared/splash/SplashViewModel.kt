package com.fcitu.smartfix.ui.screen.shared.splash

import com.fcitu.smartfix.domain.exception.NoNetworkException
import com.fcitu.smartfix.domain.model.UserRole
import com.fcitu.smartfix.domain.repository.AuthRepository
import com.fcitu.smartfix.domain.repository.AuthState
import com.fcitu.smartfix.domain.repository.IdentityRepository
import com.fcitu.smartfix.ui.shared.BaseViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull

class SplashViewModel(
    private val authRepository: AuthRepository,
    private val identityRepository: IdentityRepository,
) : BaseViewModel<SplashUiState, SplashUiEffect>(SplashUiState()),
    SplashInteractionListener {

    private var resolveJob: Job? = null

    init {
        resolveSession(minimumDurationMs = SPLASH_DURATION_MS)
    }

    override fun onTryAgainClicked() {
        resolveSession(minimumDurationMs = NO_MINIMUM_DURATION)
    }

    private fun resolveSession(minimumDurationMs: Long) {
        // Cancel any stale resolution still in flight (e.g. a previous attempt
        // stuck on a slow network) so it can never emit a late navigation effect.
        resolveJob?.cancel()
        resolveJob = tryToExecute(
            onStart = {
                updateState { it.copy(isLoading = true, showConnectionError = false) }
            },
            execute = { resolveStartDestination(minimumDurationMs) },
            onSuccess = ::navigate,
            // Fix 1 + 3: any failure (network or otherwise) shows the Retry
            // screen. It never navigates to Login while the user is still
            // authenticated, and it never logs the user out because of a
            // network failure. CancellationException never reaches here:
            // CoroutineExceptionHandler treats it as normal cancellation when
            // the screen is disposed.
            onError = {
                updateState { it.copy(isLoading = false, showConnectionError = true) }
            }
        )
    }

    // Fix 4 + 5: 8s timeout, and verification runs in parallel with the
    // minimum splash duration instead of after it.
    private suspend fun resolveStartDestination(minimumDurationMs: Long): SplashDestination {
        return withTimeoutOrNull(SPLASH_TIMEOUT_MS) {
            coroutineScope {
                val resolution = async { verifySession() }
                delay(minimumDurationMs)
                resolution.await()
            }
        } ?: throw SplashRetryException()
    }

    private suspend fun verifySession(): SplashDestination {
        val authState = authRepository.observeAuthState().first { it !is AuthState.Loading }
        if (authState !is AuthState.Authenticated) return SplashDestination.LOGIN
        val uid = authState.userId

        // Fix 2: trust the cached session only if it belongs to the same uid.
        val cachedUserId = identityRepository.getUserId()
        val cachedRole = identityRepository.getUserRole().first()
        if (cachedRole != null && cachedUserId == uid) return cachedRole.toDestination()

        // Cache is empty or belongs to another account -> Firestore fallback.
        val user = try {
            authRepository.getCurrentUser()
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoNetworkException) {
            // Fix 1: network failure -> Retry, never logout.
            throw SplashRetryException()
        }

        if (user == null) {
            // The profile is genuinely gone from the server: clear the stale
            // Firebase + DataStore session so we don't loop here every launch.
            authRepository.logout()
            return SplashDestination.LOGIN
        }

        // Re-cache the recovered session (with the correct uid) so the next
        // launch takes the fast path.
        identityRepository.saveSession(
            role = user.role,
            isLoggedIn = true,
            userId = user.id,
            cachedName = user.firstName,
        )
        return user.role.toDestination()
    }

    private suspend fun navigate(destination: SplashDestination) {
        updateState { it.copy(isLoading = false) }
        emitEffect(
            when (destination) {
                SplashDestination.LOGIN -> SplashUiEffect.NavigateToLogin
                SplashDestination.CUSTOMER_HOME -> SplashUiEffect.NavigateToCustomerHome
                SplashDestination.TECHNICIAN_HOME -> SplashUiEffect.NavigateToTechnicianHome
            }
        )
    }

    private fun UserRole.toDestination(): SplashDestination = when (this) {
        UserRole.CUSTOMER -> SplashDestination.CUSTOMER_HOME
        UserRole.TECHNICIAN -> SplashDestination.TECHNICIAN_HOME
    }

    private enum class SplashDestination {
        LOGIN,
        CUSTOMER_HOME,
        TECHNICIAN_HOME,
    }

    // Fix 3: retryable failure marker - routes execution to onError (Retry UI).
    private class SplashRetryException : Exception()

    private companion object {
        const val SPLASH_DURATION_MS = 1500L
        const val NO_MINIMUM_DURATION = 0L
        const val SPLASH_TIMEOUT_MS = 8_000L
    }
}
