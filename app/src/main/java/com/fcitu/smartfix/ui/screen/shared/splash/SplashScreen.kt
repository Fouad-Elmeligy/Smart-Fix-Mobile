package com.fcitu.smartfix.ui.screen.shared.splash

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fcitu.smartfix.R
import com.fcitu.smartfix.ui.screen.shared.component.NetworkOutageScreen
import com.fcitu.smartfix.ui.utils.EffectHandler
import org.koin.androidx.compose.koinViewModel

@Composable
fun SplashScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToCustomerHome: () -> Unit,
    onNavigateToTechnicianHome: () -> Unit,
    viewModel: SplashViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    EffectHandler(effects = viewModel.effect) { effect ->
        when (effect) {
            SplashUiEffect.NavigateToLogin -> onNavigateToLogin()
            SplashUiEffect.NavigateToCustomerHome -> onNavigateToCustomerHome()
            SplashUiEffect.NavigateToTechnicianHome -> onNavigateToTechnicianHome()
        }
    }

    SplashContent(state = state, listener = viewModel)
}

@Composable
private fun SplashContent(
    state: SplashUiState,
    listener: SplashInteractionListener,
) {
    if (state.showConnectionError) {
        NetworkOutageScreen(
            message = state.errorMessage,
            onTryAgain = { listener.onTryAgainClicked() }
        )
    } else {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(stringResource(R.string.app_name))
        }
    }
}
