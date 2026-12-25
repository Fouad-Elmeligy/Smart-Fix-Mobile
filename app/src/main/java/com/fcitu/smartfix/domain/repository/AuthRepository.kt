package com.fcitu.smartfix.domain.repository

import com.fcitu.smartfix.domain.entity.User
import com.fcitu.smartfix.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    suspend fun login(
        email: String,
        password: String
    ): User
    suspend fun register(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        phone: String,
        role: UserRole,
    ): User
    suspend fun logout()
    suspend fun resetPassword(email: String)
    suspend fun sendEmailVerification()
    fun isEmailVerified(): Boolean
    suspend fun reloadCurrentUser()
    fun observeAuthState(): Flow<AuthState>
    suspend fun getCurrentUser(): User?
}
sealed class AuthState {
    data class Authenticated(val userId: String) : AuthState()
    data object Unauthenticated : AuthState()
    data object EmailNotVerified : AuthState()
    data object Loading : AuthState()
}