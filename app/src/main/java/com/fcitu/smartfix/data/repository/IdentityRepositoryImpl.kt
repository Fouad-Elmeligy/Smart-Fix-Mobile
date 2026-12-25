package com.fcitu.smartfix.data.repository

import com.fcitu.smartfix.data.local.UserDataStore
import com.fcitu.smartfix.domain.model.UserRole
import com.fcitu.smartfix.domain.repository.IdentityRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.firstOrNull

class IdentityRepositoryImpl(
    private val userDataStore: UserDataStore
) : IdentityRepository {

    override suspend fun saveSession(
        role: UserRole,
        isLoggedIn: Boolean,
        userId: String,
        cachedName: String,
    ) = userDataStore.saveSession(
        role = role,
        isLoggedIn = isLoggedIn,
        userId = userId,
        cachedName = cachedName,
    )

    override fun getIsLoggedIn(): Flow<Boolean> = userDataStore.isLoggedIn
    override fun getUserRole(): Flow<UserRole?> = userDataStore.userRole
    override suspend fun getUserId(): String? = userDataStore.userId.firstOrNull()
    override suspend fun getCachedName(): String? = userDataStore.cachedName.firstOrNull()
    override suspend fun setPhoneVerified(verified: Boolean) {
        userDataStore.setPhoneVerified(verified)
    }

    override suspend fun getIsFirstLaunch(): Boolean =
        userDataStore.isFirstLaunch.firstOrNull() ?: true

    override suspend fun markFirstLaunchDone() {
        userDataStore.markFirstLaunchDone()
    }

    override suspend fun clearSession() {
        userDataStore.clearSession()
    }
}