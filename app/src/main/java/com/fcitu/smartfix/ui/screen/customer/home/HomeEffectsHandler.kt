package com.fcitu.smartfix.ui.screen.customer.home

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavController
import com.fcitu.smartfix.R
import com.fcitu.smartfix.ui.designSystem.components.snackBar.LocalSnackBarHostController
import com.fcitu.smartfix.ui.designSystem.components.snackBar.SnackBarData
import com.fcitu.smartfix.ui.navigation.Route
import com.fcitu.smartfix.ui.utils.EffectHandler
import kotlinx.coroutines.flow.SharedFlow

@Composable
fun HomeEffectsHandler(
    effects: SharedFlow<HomeUiEffect>,
    navController: NavController
) {
    val snackBarHostController = LocalSnackBarHostController.current
    val errorTitle = stringResource(R.string.error_something_went_wrong)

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
                snackBarHostController.showSnackBar(
                    SnackBarData(
                        title = errorTitle,
                        message = effect.message,
                        isError = true
                    )
                )
            }
        }
    }
}
