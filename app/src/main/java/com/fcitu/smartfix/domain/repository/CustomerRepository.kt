package com.fcitu.smartfix.domain.repository

import com.fcitu.smartfix.domain.entity.Address
import com.fcitu.smartfix.domain.entity.User
import kotlinx.coroutines.flow.Flow

interface CustomerRepository {
    suspend fun getProfile(): User
    fun observeProfile(): Flow<User?>
    suspend fun updateProfile(updates: Map<String, Any>)
    suspend fun updateAvatar(localPath: String?)
    suspend fun updateAddress(address: Address)
    suspend fun updateFcmToken(token: String?)
}