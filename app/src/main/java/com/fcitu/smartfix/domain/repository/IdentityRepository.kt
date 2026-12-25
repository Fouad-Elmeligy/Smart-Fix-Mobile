package com.fcitu.smartfix.domain.repository

import com.fcitu.smartfix.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface IdentityRepository {
    suspend fun saveSession(
        role: UserRole,
        isLoggedIn: Boolean,
        userId: String,
        cachedName: String,
    )

    fun getIsLoggedIn(): Flow<Boolean>
    fun getUserRole(): Flow<UserRole?>
    suspend fun getUserId(): String?
    suspend fun getCachedName(): String?

    suspend fun setPhoneVerified(verified: Boolean)
    suspend fun getIsFirstLaunch(): Boolean
    suspend fun markFirstLaunchDone()
    suspend fun clearSession()
}