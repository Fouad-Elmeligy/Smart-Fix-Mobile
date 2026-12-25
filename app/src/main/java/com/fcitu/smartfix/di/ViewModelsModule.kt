package com.fcitu.smartfix.di

import com.fcitu.smartfix.ui.screen.customer.booking.BookingViewModel
import com.fcitu.smartfix.ui.screen.customer.home.HomeViewModel
import com.fcitu.smartfix.ui.screen.customer.myorders.MyOrdersViewModel
import com.fcitu.smartfix.ui.screen.customer.profile.CustomerProfileViewModel
import com.fcitu.smartfix.ui.screen.customer.techniciansList.TechnicianListViewModel
import com.fcitu.smartfix.ui.screen.shared.login.LoginScreenViewModel
import com.fcitu.smartfix.ui.screen.shared.orderDetails.OrderDetailsViewModel
import com.fcitu.smartfix.ui.screen.shared.splash.SplashScreenViewModel
import com.fcitu.smartfix.ui.screen.technician.home.TechHomeViewModel
import com.fcitu.smartfix.ui.screen.technician.profile.TechnicianProfileViewModel
import org.koin.core.module.dsl.viewModelOf
import org.koin.dsl.module

val viewModelsModule = module {
    // Splash Screen ViewModel
    viewModelOf(::SplashScreenViewModel)
    // Login Screen ViewModel
    viewModelOf(::LoginScreenViewModel)
    viewModelOf(::HomeViewModel)
    viewModelOf(::BookingViewModel)
    viewModelOf(::TechnicianListViewModel)
    viewModelOf(::MyOrdersViewModel)
    viewModelOf(::OrderDetailsViewModel)
    viewModelOf(::CustomerProfileViewModel)
    viewModelOf(::TechnicianProfileViewModel)
    viewModelOf(::TechHomeViewModel)
}