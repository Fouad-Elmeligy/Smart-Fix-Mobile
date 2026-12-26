package com.fcitu.smartfix.ui.screen.shared.splash

import com.fcitu.smartfix.domain.exception.NoNetworkException
import com.fcitu.smartfix.domain.model.UserRole
import com.fcitu.smartfix.domain.repository.AuthRepository
import com.fcitu.smartfix.domain.repository.AuthState
import com.fcitu.smartfix.domain.repository.IdentityRepository
import com.fcitu.smartfix.ui.shared.BaseViewModel
import com.fcitu.smartfix.ui.shared.toUiMessage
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
        resolveJob?.cancel()
        resolveJob = tryToExecute(
            onStart = {
                updateState { it.copy(isLoading = true, showConnectionError = false, errorMessage = null) }
            },
            execute = { resolveStartDestination(minimumDurationMs) },
            onSuccess = ::navigate,
            onError = ::onResolveError
        )
    }

    private fun onResolveError(throwable: Throwable) {
        updateState {
            it.copy(
                isLoading = false,
                showConnectionError = true,
                // Network failures get the retry screen's default message;
                // every other mapped Firebase exception gets its own wording.
                errorMessage = if (throwable is NoNetworkException || throwable is SplashRetryException) {
                    null
                } else {
                    throwable.toUiMessage()
                }
            )
        }
    }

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

        val cachedUserId = identityRepository.getUserId()
        val cachedRole = identityRepository.getUserRole().first()
        if (cachedRole != null && cachedUserId == uid) return cachedRole.toDestination()

        val user = try {
            authRepository.getCurrentUser()
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoNetworkException) {
            throw SplashRetryException()
        }

        if (user == null) {
            authRepository.logout()
            return SplashDestination.LOGIN
        }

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

    private class SplashRetryException : Exception()

    private companion object {
        const val SPLASH_DURATION_MS = 1500L
        const val NO_MINIMUM_DURATION = 0L
        const val SPLASH_TIMEOUT_MS = 8_000L
    }
}
