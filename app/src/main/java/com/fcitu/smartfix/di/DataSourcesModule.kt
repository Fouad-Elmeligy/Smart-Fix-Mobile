package com.fcitu.smartfix.di

import com.fcitu.smartfix.data.local.UserDataStore
import com.fcitu.smartfix.data.location.AndroidLocationService
import com.fcitu.smartfix.data.remote.cloudinary.CloudinaryImageUploader
import com.fcitu.smartfix.domain.repository.ImageUploader
import com.fcitu.smartfix.domain.service.LocationService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.koin.android.ext.koin.androidContext
import org.koin.core.qualifier.named
import org.koin.dsl.bind
import org.koin.dsl.module

val dataSourceModule = module {
    // Application Scope

    // Data Sources
    single { UserDataStore(androidContext()) }
    single { CloudinaryImageUploader() } bind ImageUploader::class
    single { AndroidLocationService(androidContext()) } bind LocationService::class
}
