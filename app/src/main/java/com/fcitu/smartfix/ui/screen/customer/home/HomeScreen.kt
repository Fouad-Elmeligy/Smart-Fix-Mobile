package com.fcitu.smartfix.ui.screen.customer.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import com.fcitu.smartfix.R
import com.fcitu.smartfix.ui.designSystem.components.scaffold.Scaffold
import com.fcitu.smartfix.ui.screen.customer.home.component.HomeAppBar
import com.fcitu.smartfix.ui.screen.customer.home.component.OrderSection
import com.fcitu.smartfix.ui.screen.customer.home.component.PendingOrderSection
import com.fcitu.smartfix.ui.screen.customer.home.component.ServicesSection
import com.fcitu.smartfix.ui.screen.customer.home.component.UserProfileHeader
import com.fcitu.smartfix.ui.screen.shared.component.NetworkOutageScreen
import org.koin.androidx.compose.koinViewModel

@Composable
fun HomeScreen(
    navController: NavController,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    HomeEffectsHandler(
        effects = viewModel.effect,
        navController = navController
    )

    HomeContent(
        state = state,
        listener = viewModel
    )
}

@Composable
private fun HomeContent(
    state: HomeUiState,
    listener: HomeInteractionListener,
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        backgroundColor = Color(0xFFF2F4F7),
        statusBarColor = Color.Transparent,
        topBar = {
            HomeAppBar(title = stringResource(R.string.app_name), leadingContent = {
                Image(
                    painter = painterResource(R.drawable.notification_icon),
                    contentDescription = "",
                    modifier = Modifier.size(20.dp)
                )
            }, onLeadingClick = { listener.onNotificationClicked() })
        }
    ) {
        if (state.hasNetworkConnection) {
            val scrollState = rememberScrollState()

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(state = scrollState),
                verticalArrangement = Arrangement.SpaceEvenly
            ) {

                UserProfileHeader(state.userState, Modifier.padding(horizontal = 16.dp))

                if (state.hasPendingOrder) {
                    PendingOrderSection(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        orderId = state.pendingOrderId!! // Safe !!: the condition above guarantees it is not null
                    ) {
                        listener.onNavigateToAvailableTechnicianList(state.pendingOrderId)
                    }
                }

                OrderSection(state, listener, Modifier.padding(horizontal = 16.dp))
                ServicesSection(state, listener, Modifier.padding(horizontal = 16.dp))
            }
        } else {
            NetworkOutageScreen(onTryAgain = { listener.onTryAgainClicked() })
        }
    }
}
