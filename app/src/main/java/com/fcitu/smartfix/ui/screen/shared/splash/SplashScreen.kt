package com.fcitu.smartfix.ui.screen.shared.splash

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.fcitu.smartfix.domain.model.UserRole
import com.fcitu.smartfix.domain.repository.AuthRepository
import com.fcitu.smartfix.domain.repository.AuthState
import com.fcitu.smartfix.domain.repository.IdentityRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.koin.compose.koinInject

private const val SPLASH_DURATION_MS = 1500L

// Checks if the user is logged in (Firebase Auth is the source of truth) and
// navigates to the appropriate screen.
// Resolution order:
//   1. Cached session role (written at login) - fast path, no network
//   2. One-time Firestore fallback if the cache is empty (e.g. fresh install
//      while Firebase still holds a session), then re-cached for next launches
//   3. Authenticated but no role anywhere -> stale session, force logout -> Login
// Any unexpected failure falls back safely to Login without crashing.
@Composable
fun SplashScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToCustomerHome: () -> Unit,
    onNavigateToTechnicianHome: () -> Unit,
    authRepository: AuthRepository = koinInject(),
    identityRepository: IdentityRepository = koinInject()
) {
    LaunchedEffect(Unit) {
        delay(SPLASH_DURATION_MS)
        val destination = resolveStartDestination(authRepository, identityRepository)
        when (destination) {
            SplashDestination.CUSTOMER_HOME -> onNavigateToCustomerHome()
            SplashDestination.TECHNICIAN_HOME -> onNavigateToTechnicianHome()
            SplashDestination.LOGIN -> onNavigateToLogin()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text("SmartFix")
    }
}

private enum class SplashDestination {
    LOGIN,
    CUSTOMER_HOME,
    TECHNICIAN_HOME,
}

private suspend fun resolveStartDestination(
    authRepository: AuthRepository,
    identityRepository: IdentityRepository
): SplashDestination {
    return try {
        val authState = authRepository.observeAuthState().first { it !is AuthState.Loading }
        if (authState !is AuthState.Authenticated) return SplashDestination.LOGIN

        // 1) Fast path: role cached at login time
        val cachedRole = identityRepository.getUserRole().first()
        if (cachedRole != null) return cachedRole.toDestination()

        // 2) Firestore fallback (getCurrentUser is null-safe; it returns null when
        //    the profile is missing or unreachable)
        val user = authRepository.getCurrentUser()
        if (user == null) {
            // Firebase session exists but the profile is gone: clear the stale
            // Firebase + DataStore session so we don't loop here every launch.
            authRepository.logout()
            return SplashDestination.LOGIN
        }

        // Re-cache the recovered session so the next launch takes the fast path
        identityRepository.saveSession(
            role = user.role,
            isLoggedIn = true,
            userId = user.id,
            cachedName = user.firstName,
        )
        user.role.toDestination()
    } catch (e: CancellationException) {
        // Never swallow coroutine cancellation (screen disposed mid-resolution)
        throw e
    } catch (e: Exception) {
        SplashDestination.LOGIN
    }
}

private fun UserRole.toDestination(): SplashDestination = when (this) {
    UserRole.CUSTOMER -> SplashDestination.CUSTOMER_HOME
    UserRole.TECHNICIAN -> SplashDestination.TECHNICIAN_HOME
}