package com.fcitu.smartfix.di

import com.fcitu.smartfix.ui.screen.customer.booking.BookingViewModel
import com.fcitu.smartfix.ui.screen.customer.home.HomeViewModel
import com.fcitu.smartfix.ui.screen.customer.map.MapPickerViewModel
import com.fcitu.smartfix.ui.screen.customer.myorders.MyOrdersViewModel
import com.fcitu.smartfix.ui.screen.customer.profile.CustomerProfileViewModel
import com.fcitu.smartfix.ui.screen.customer.techniciansList.TechnicianListViewModel
import com.fcitu.smartfix.ui.screen.shared.login.LoginScreenViewModel
import com.fcitu.smartfix.ui.screen.shared.orderDetails.OrderDetailsViewModel
import com.fcitu.smartfix.ui.screen.shared.splash.SplashViewModel
import com.fcitu.smartfix.ui.screen.technician.home.TechHomeViewModel
import com.fcitu.smartfix.ui.screen.technician.profile.TechnicianProfileViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelsModule = module {
    viewModelOf(::SplashViewModel)
    viewModelOf(::LoginScreenViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::BookingViewModel)
    viewModelOf(::MapPickerViewModel)
    viewModelOf(::TechnicianListViewModel)
    viewModelOf(::MyOrdersViewModel)
    viewModelOf(::OrderDetailsViewModel)
    viewModelOf(::CustomerProfileViewModel)
    viewModelOf(::TechnicianProfileViewModel)
    viewModelOf(::TechHomeViewModel)
}
