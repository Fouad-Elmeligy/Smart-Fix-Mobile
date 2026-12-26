package com.fcitu.smartfix.ui.screen.customer.home

import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import com.fcitu.smartfix.ui.navigation.Route
import com.fcitu.smartfix.ui.utils.EffectHandler
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun HomeEffectsHandler(
    effects: SharedFlow<HomeUiEffect>,
    navController: NavController
) {
    val context = LocalContext.current

    EffectHandler(effects = effects) { effect ->
        when (effect) {
            is HomeUiEffect.NavigateToBooking -> {
                navController.navigate(Route.Booking(effect.selectedCategory))
            }
            is HomeUiEffect.NavigateToTrackingOrder -> {
                navController.navigate(Route.Tracking(effect.orderId))
            }
            is HomeUiEffect.NavigateToNotifications -> {}// No notifications screen yet
            is HomeUiEffect.NavigateToAllActiveOrders -> {
                navController.navigate(Route.CustomerOrders)
            }
            is HomeUiEffect.NavigateToAvailableTechnicianList -> {
                navController.navigate(Route.TechnicianList)
            }
            is HomeUiEffect.ShowError -> {
                Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
            }
        }
    }
}