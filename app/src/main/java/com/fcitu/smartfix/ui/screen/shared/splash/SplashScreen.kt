package com.fcitu.smartfix.ui.screen.shared.splash

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.fcitu.smartfix.domain.model.UserRole
import com.fcitu.smartfix.ui.designSystem.components.text.Text
import com.fcitu.smartfix.ui.designSystem.theme.Cairo
import com.fcitu.smartfix.ui.utils.EffectHandler
import kotlinx.coroutines.flow.SharedFlow
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun SplashScreen(
    onNavigateToLogin: () -> Unit,
    onNavigateToCustomerHome: () -> Unit,
    onNavigateToTechnicianHome: () -> Unit,
    viewModel: SplashScreenViewModel = koinViewModel<SplashScreenViewModel>()
) {
    EffectsHandler(
        effects = viewModel.effect,
        onNavigateToLogin = onNavigateToLogin,
        onNavigateToCustomerHome = onNavigateToCustomerHome,
        onNavigateToTechnicianHome = onNavigateToTechnicianHome
    )

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "SmartFix",
            style = TextStyle(
                fontFamily = Cairo,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                color = Color(0xFFFF4400)
            )
        )
    }
}

@Composable
private fun EffectsHandler(
    effects: SharedFlow<SplashScreenUiEffect>,
    onNavigateToLogin: () -> Unit,
    onNavigateToCustomerHome: () -> Unit,
    onNavigateToTechnicianHome: () -> Unit
) {
    EffectHandler(effects = effects) { effect ->
        when (effect) {
            is SplashScreenUiEffect.NavigateToHome -> {
                if (effect.role == UserRole.CUSTOMER) {
                    onNavigateToCustomerHome()
                } else {
                    onNavigateToTechnicianHome()
                }
            }

            is SplashScreenUiEffect.NavigateToLogin -> {
                onNavigateToLogin()
            }
        }
    }
}