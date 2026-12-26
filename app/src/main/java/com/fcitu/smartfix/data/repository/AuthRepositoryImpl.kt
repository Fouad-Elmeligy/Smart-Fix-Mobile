package com.fcitu.smartfix.data.repository

import com.fcitu.smartfix.data.remote.firebase.dto.AddressDto
import com.fcitu.smartfix.data.remote.firebase.dto.TechnicianDto
import com.fcitu.smartfix.data.remote.firebase.dto.UserDto
import com.fcitu.smartfix.data.remote.firebase.mapper.mapFirebaseException
import com.fcitu.smartfix.data.remote.mapper.toEntity
import com.fcitu.smartfix.domain.entity.User
import com.fcitu.smartfix.domain.exception.NoNetworkException
import com.fcitu.smartfix.domain.exception.PermissionDeniedException
import com.fcitu.smartfix.domain.exception.ProfileNotFoundException
import com.fcitu.smartfix.domain.exception.ServiceUnavailableException
import com.fcitu.smartfix.domain.exception.SmartFixException
import com.fcitu.smartfix.domain.exception.UnauthorizedException
import com.fcitu.smartfix.domain.model.ServiceCategory
import com.fcitu.smartfix.domain.model.UserRole
import com.fcitu.smartfix.domain.repository.AuthRepository
import com.fcitu.smartfix.domain.repository.AuthState
import com.fcitu.smartfix.domain.repository.IdentityRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.tasks.await

class AuthRepositoryImpl(
    private val auth: FirebaseAuth,
    private val firestore: FirebaseFirestore,
    private val identityRepository: IdentityRepository
) : AuthRepository {

    override suspend fun login(
        email: String,
        password: String
    ): User {
        val authResult = try {
            auth.signInWithEmailAndPassword(email, password).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }

        val firebaseUser = authResult.user
            ?: throw UnauthorizedException("Auth returned null user")

        val user = fetchUserFromFirestore(firebaseUser.uid)
        saveSessionLocally(user)
        return user
    }

    override suspend fun registerCustomer(
        firstName: String,
        lastName: String,
        username: String,
        email: String,
        password: String,
        phone: String,
        birthday: String,
        nationalId: String,
        location: String?,
    ): User {
        val uid = createAuthAccount(email, password)
        val userDto = buildUserDto(
            uid = uid,
            firstName = firstName,
            lastName = lastName,
            username = username,
            phone = phone,
            email = email,
            birthday = birthday,
            nationalId = nationalId,
            location = location,
        )
        // Customer profile lives only in the `users` collection.
        return persistCustomerProfile(uid, userDto)
    }

    override suspend fun registerTechnician(
        firstName: String,
        lastName: String,
        username: String,
        email: String,
        password: String,
        phone: String,
        birthday: String,
        nationalId: String,
        location: String?,
        serviceCategory: ServiceCategory,
        yearsOfExperience: Int,
        overview: String,
    ): User {
        val uid = createAuthAccount(email, password)
        val now = System.currentTimeMillis()
        val technicianDto = TechnicianDto(
            id = uid,
            phoneNumber = phone,
            firstName = firstName,
            lastName = lastName,
            username = username,
            birthOfDate = birthday,
            nationalId = nationalId,
            email = email,
            address = AddressDto(fullAddress = location ?: ""),
            serviceCategory = serviceCategory.name,
            isAvailable = false,
            isOnJob = false,
            yearsOfExperience = yearsOfExperience,
            bio = overview,
            createdAt = now,
            updatedAt = now,
        )
        // The technician profile lives ONLY in the `technicians` collection:
        // no document is written to `users` for technicians.
        return persistTechnicianProfile(uid, technicianDto)
    }

    override suspend fun logout() {
        auth.signOut()
        identityRepository.clearSession()
    }

    override suspend fun resetPassword(email: String) {
        try {
            auth.sendPasswordResetEmail(email).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    override suspend fun sendEmailVerification() {
        val user = auth.currentUser
            ?: throw UnauthorizedException("No signed-in user to verify")
        try {
            user.sendEmailVerification().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    override fun isEmailVerified(): Boolean {
        return auth.currentUser?.isEmailVerified == true
    }

    override suspend fun reloadCurrentUser() {
        val user = auth.currentUser
            ?: throw UnauthorizedException("No signed-in user to reload")
        try {
            user.reload().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    override fun observeAuthState(): Flow<AuthState> = callbackFlow {
        trySend(AuthState.Loading)
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            val currentUser = firebaseAuth.currentUser
            if (currentUser == null) {
                trySend(AuthState.Unauthenticated)
            } else {
                trySend(AuthState.Authenticated(currentUser.uid))
            }
        }
        auth.addAuthStateListener(listener)
        awaitClose { auth.removeAuthStateListener(listener) }
    }

    override suspend fun getCurrentUser(): User? {
        val uid = auth.currentUser?.uid ?: return null
        return try {
            fetchUserFromFirestore(uid)
        } catch (e: CancellationException) {
            throw e
        } catch (e: NoNetworkException) {
            throw e
        } catch (e: ServiceUnavailableException) {
            throw e
        } catch (e: PermissionDeniedException) {
            // Firestore rules denied the read: the profile may still exist, so
            // the caller must surface an error instead of treating this as
            // "no profile" and logging the user out of a valid session.
            throw e
        } catch (e: UnauthorizedException) {
            throw e
        } catch (e: Exception) {
            // Profile genuinely missing (e.g. the account was deleted):
            // signal "no user" so the caller can end the stale session.
            null
        }
    }

    // Helpers ──────────────────────────────────────────────────────────────────

    private suspend fun createAuthAccount(email: String, password: String): String {
        val authResult = try {
            auth.createUserWithEmailAndPassword(email, password).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        return authResult.user?.uid
            ?: throw UnauthorizedException("Auth returned null user")
    }

    /**
     * Writes the customer profile to `users`. A single Firestore document
     * write is atomic by itself. If it fails, the just-created Auth account
     * is deleted, so a failed registration can never leave an orphan account
     * without a profile.
     */
    private suspend fun persistCustomerProfile(
        uid: String,
        userDto: UserDto,
    ): User {
        try {
            firestore.collection("users").document(uid).set(userDto).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            deleteJustCreatedAuthUser()
            throw mapFirebaseException(e)
        }

        val user = userDto.copy(id = uid).toEntity()
        saveSessionLocally(user)
        return user
    }

    /**
     * Writes the technician profile to `technicians` only — never to `users`.
     * A single Firestore document write is atomic by itself. If it fails, the
     * just-created Auth account is deleted, so a failed registration can
     * never leave an orphan account without a profile.
     */
    private suspend fun persistTechnicianProfile(
        uid: String,
        technicianDto: TechnicianDto,
    ): User {
        try {
            firestore.collection("technicians").document(uid).set(technicianDto).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            deleteJustCreatedAuthUser()
            throw mapFirebaseException(e)
        }

        val user = technicianDto.copy(id = uid).toEntity().user
        saveSessionLocally(user)
        return user
    }

    /**
     * Resolves the profile of an authenticated user. The locally cached role
     * decides which collection is read first, so the common case (session
     * restore) is a single read; the other collection is only a fallback —
     * e.g. right after login, before any role has been cached for the
     * account.
     */
    private suspend fun fetchUserFromFirestore(uid: String): User {
        val cachedRole = runCatching { identityRepository.getUserRole().first() }.getOrNull()

        val user = if (cachedRole == UserRole.TECHNICIAN) {
            fetchTechnicianProfile(uid) ?: fetchCustomerProfile(uid)
        } else {
            fetchCustomerProfile(uid) ?: fetchTechnicianProfile(uid)
        }
        return user ?: throw ProfileNotFoundException()
    }

    /** Returns the customer profile, or null when no document exists. */
    private suspend fun fetchCustomerProfile(uid: String): User? {
        val doc = try {
            firestore.collection("users").document(uid).get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        if (!doc.exists()) return null
        val dto = doc.toObject<UserDto>()
            ?: throw SmartFixException("Cannot parse user profile")
        return dto.copy(id = uid).toEntity()
    }

    /** Returns the technician profile, or null when no document exists. */
    private suspend fun fetchTechnicianProfile(uid: String): User? {
        val doc = try {
            firestore.collection("technicians").document(uid).get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        if (!doc.exists()) return null
        val dto = doc.toObject<TechnicianDto>()
            ?: throw SmartFixException("Cannot parse technician profile")
        return dto.toEntity().user
    }

    private suspend fun saveSessionLocally(user: User) {
        identityRepository.saveSession(
            role = user.role,
            isLoggedIn = true,
            userId = user.id,
            cachedName = user.firstName,
        )
    }

    private suspend fun deleteJustCreatedAuthUser() {
        try {
            auth.currentUser?.delete()?.await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Best-effort: the Firestore side is already clean because the
            // profile write is a single atomic document write. If deletion
            // fails, the next register attempt with the same email surfaces
            // EmailAlreadyInUseException.
        }
    }

    private fun buildUserDto(
        uid: String,
        firstName: String,
        lastName: String,
        username: String,
        phone: String,
        email: String,
        birthday: String,
        nationalId: String,
        location: String?,
    ): UserDto {
        val now = System.currentTimeMillis()
        return UserDto(
            id = uid,
            phoneNumber = phone,
            firstName = firstName,
            lastName = lastName,
            username = username,
            birthOfDate = birthday,
            nationalId = nationalId,
            email = email,
            role = UserRole.CUSTOMER.name,
            address = AddressDto(fullAddress = location ?: ""),
            createdAt = now,
            updatedAt = now
        )
    }
}
