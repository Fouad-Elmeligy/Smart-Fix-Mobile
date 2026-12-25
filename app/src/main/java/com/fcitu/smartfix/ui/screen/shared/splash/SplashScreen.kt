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
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import org.koin.compose.koinInject

// Checks if the user is logged in (Firebase Auth is the source of truth) and
// navigates to the appropriate screen.
// The role comes from the cached session written at login; Firestore is only
// touched once if the cache is empty.
@Composable
fun SplashScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToCustomerHome: () -> Unit,
    onNavigateToTechnicianHome: () -> Unit,
    authRepository: AuthRepository = koinInject(),
    identityRepository: IdentityRepository = koinInject()
) {
    LaunchedEffect(Unit) {
        delay(1500)
        val authState = authRepository.observeAuthState().first { it !is AuthState.Loading }
        if (authState is AuthState.Authenticated) {
            val role = identityRepository.getUserRole().first()
                ?: authRepository.getCurrentUser()?.role
            when (role) {
                UserRole.CUSTOMER -> onNavigateToCustomerHome()
                UserRole.TECHNICIAN -> onNavigateToTechnicianHome()
                else -> onNavigateToLogin()
            }
        } else {
            onNavigateToLogin()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text("SmartFix")
    }
}
