package com.fcitu.smartfix.domain.repository

import com.fcitu.smartfix.domain.entity.User
import com.fcitu.smartfix.domain.model.ServiceCategory
import com.fcitu.smartfix.domain.model.UserRole
import kotlinx.coroutines.flow.Flow

interface AuthRepository {
    suspend fun login(
        email: String,
        password: String
    ): User

    /**
     * Registers a customer account. Writes the profile document into the
     * `users` Firestore collection. On any Firestore failure the just-created
     * Auth account is deleted, so no orphan account is ever left behind.
     */
    suspend fun registerCustomer(
        firstName: String,
        lastName: String,
        username: String,
        email: String,
        password: String,
        phone: String,
        birthday: String,
        nationalId: String,
        location: String? = null,
    ): User

    /**
     * Registers a technician account. Writes the base profile document into
     * the `users` collection and the technician-specific document into the
     * `technicians` collection in one atomic batch. On any Firestore failure
     * the batch rolls back completely and the just-created Auth account is
     * deleted, so no orphan account is ever left behind.
     */
    suspend fun registerTechnician(
        firstName: String,
        lastName: String,
        username: String,
        email: String,
        password: String,
        phone: String,
        birthday: String,
        nationalId: String,
        location: String? = null,
        serviceCategory: ServiceCategory = ServiceCategory.ELECTRICITY,
        yearsOfExperience: Int = 0,
        overview: String = "",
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
