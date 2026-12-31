package com.fcitu.smartfix.ui.screen.technician.home

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import com.fcitu.smartfix.R
import com.fcitu.smartfix.ui.designSystem.components.scaffold.Scaffold
import com.fcitu.smartfix.ui.designSystem.components.snackBar.LocalSnackBarHostController
import com.fcitu.smartfix.ui.designSystem.components.snackBar.SnackBarData
import com.fcitu.smartfix.ui.navigation.Route
import com.fcitu.smartfix.ui.screen.customer.home.component.HomeAppBar
import com.fcitu.smartfix.ui.screen.technician.home.component.ActiveJobSection
import com.fcitu.smartfix.ui.screen.technician.home.component.AvailabilityToggleCard
import com.fcitu.smartfix.ui.screen.technician.home.component.NewOrdersSection
import com.fcitu.smartfix.ui.screen.technician.home.component.TechnicianHeader
import com.fcitu.smartfix.ui.screen.technician.home.component.orderDetailsSheet
import com.fcitu.smartfix.ui.screen.shared.component.NetworkOutageScreen
import com.fcitu.smartfix.ui.utils.EffectHandler
import org.koin.androidx.compose.koinViewModel

@Composable
fun TechHomeScreen(
    navController: NavController,
    viewModel: TechHomeViewModel = koinViewModel(),
) {
    val context = LocalContext.current
    val state by viewModel.state.collectAsStateWithLifecycle()
    val snackBarHostController = LocalSnackBarHostController.current
    val errorTitle = stringResource(R.string.snackbar_error_title)

    LifecycleResumeEffect(Unit) {
        viewModel.onResumed()
        onPauseOrDispose { }
    }

    EffectHandler(effects = viewModel.effect) { effect ->
        when (effect) {
            is TechHomeUiEffect.NavigateToActiveJob -> {
                navController.navigate(Route.TechnicianOrderDetail(effect.orderId)) {
                    launchSingleTop = true
                }
            }

            TechHomeUiEffect.NavigateToNotifications -> {
                // No notifications screen yet
            }

            is TechHomeUiEffect.ShowError -> {
                snackBarHostController.showSnackBar(
                    SnackBarData(
                        title = errorTitle,
                        message = effect.message,
                        isError = true
                    )
                )
            }

            is TechHomeUiEffect.ShowToast -> {
                Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    TechHomeContent(
        state = state,
        listener = viewModel,
    )
}

@Composable
fun TechHomeContent(
    state: TechHomeUiState,
    listener: TechHomeInteractionListener,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        backgroundColor = Color(0xFFF2F4F7),
        statusBarColor = Color.Transparent,
        topBar = {
            HomeAppBar(
                stringResource(R.string.app_name),
                leadingContent = {
                    Image(
                        painter = painterResource(R.drawable.notification_icon),
                        contentDescription = "Notification icon"
                    )
                })
        },
        overlays = {
            orderDetailsSheet(
                state = state,
                isVisible = state.isOrderDetailsVisible,
                order = state.selectedOrderForSheet,
                onDismiss = { listener.onDismissDetailsSheet() }
            )
        }

    ) {
        if (!state.hasNetworkConnection) {
            NetworkOutageScreen(onTryAgain = { listener.onTryAgainClicked() })
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {

            // ── Technician Header ─────────────────────────────────────────────

            state.technician?.let { tech ->
                TechnicianHeader(
                    technician = tech,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }


            // ── Availability Toggle ───────────────────────────────────────
            AvailabilityToggleCard(
                isAvailable = state.isAvailable,
                canToggle = state.canToggleAvailability,
                onToggle = listener::onToggleAvailability,
                modifier = Modifier.padding(horizontal = 16.dp),
            )

            // ── Active Job Banner / New Orders ──────────────────────
            if (state.isOnJob) {
                val acceptedOrder = state.acceptedOrder
                when {
                    acceptedOrder != null -> ActiveJobSection(
                        order = acceptedOrder,
                        onClick = listener::onContinueActiveJob,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )

                    state.isLoadingActiveOrder -> Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = Color(0xFFFF4501))
                    }
                }
            } else {
                NewOrdersSection(
                    state = state,
                    listener = listener,
                    modifier = Modifier.padding(horizontal = 16.dp),
                )
            }
        }
    }
}
