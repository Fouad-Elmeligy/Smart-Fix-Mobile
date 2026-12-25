package com.fcitu.smartfix.data.repository

import com.fcitu.smartfix.data.remote.firebase.dto.UserDto
import com.fcitu.smartfix.data.remote.mapper.toEntity
import com.fcitu.smartfix.domain.entity.User
import com.fcitu.smartfix.domain.exception.EmailAlreadyInUseException
import com.fcitu.smartfix.domain.exception.NoNetworkException
import com.fcitu.smartfix.domain.exception.ProfileNotFoundException
import com.fcitu.smartfix.domain.exception.SmartFixException
import com.fcitu.smartfix.domain.exception.TooManyRequestsException
import com.fcitu.smartfix.domain.exception.UnauthorizedException
import com.fcitu.smartfix.domain.exception.UserDisabledException
import com.fcitu.smartfix.domain.exception.UserNotRegisteredException
import com.fcitu.smartfix.domain.exception.WeakPasswordException
import com.fcitu.smartfix.domain.model.UserRole
import com.fcitu.smartfix.domain.repository.AuthRepository
import com.fcitu.smartfix.domain.repository.AuthState
import com.fcitu.smartfix.domain.repository.IdentityRepository
import com.google.firebase.FirebaseNetworkException
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthTooManyRequestsException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import java.io.IOException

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
        } catch (e: FirebaseAuthInvalidUserException) {
            if (e.errorCode == ERROR_USER_DISABLED) throw UserDisabledException()
            throw UserNotRegisteredException()
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            throw UnauthorizedException()
        } catch (e: FirebaseAuthTooManyRequestsException) {
            throw TooManyRequestsException()
        } catch (e: FirebaseNetworkException) {
            throw NoNetworkException()
        } catch (e: IOException) {
            throw NoNetworkException()
        }

        val firebaseUser = authResult.user
            ?: throw UnauthorizedException("Auth returned null user")

        val user = fetchUserFromFirestore(firebaseUser.uid)
        saveSessionLocally(user)
        return user
    }

    override suspend fun register(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        phone: String,
        role: UserRole
    ): User {
        val authResult = try {
            auth.createUserWithEmailAndPassword(email, password).await()
        } catch (e: FirebaseAuthWeakPasswordException) {
            throw WeakPasswordException(e.reason)
        } catch (e: FirebaseAuthUserCollisionException) {
            throw EmailAlreadyInUseException()
        } catch (e: FirebaseAuthTooManyRequestsException) {
            throw TooManyRequestsException()
        } catch (e: FirebaseNetworkException) {
            throw NoNetworkException()
        } catch (e: IOException) {
            throw NoNetworkException()
        }

        val uid = authResult.user?.uid
            ?: throw UnauthorizedException("Auth returned null user")

        val now = System.currentTimeMillis()
        val userDto = UserDto(
            id = uid,
            phoneNumber = phone,
            firstName = firstName,
            lastName = lastName,
            email = email,
            role = role.name,
            createdAt = now,
            updatedAt = now
        )

        try {
            val batch = firestore.batch()
            batch.set(firestore.collection("users").document(uid), userDto)
            if (role == UserRole.TECHNICIAN) {
                batch.set(
                    firestore.collection("technicians").document(uid),
                    buildTechnicianDocument(uid, firstName, lastName, phone, email)
                )
            }
            batch.commit().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: FirebaseFirestoreException) {
            deleteJustCreatedAuthUser()
            throw mapFirestoreException(e)
        } catch (e: IOException) {
            deleteJustCreatedAuthUser()
            throw NoNetworkException()
        }

        val user = userDto.copy(id = uid).toEntity()
        saveSessionLocally(user)
        return user
    }

    override suspend fun logout() {
        auth.signOut()
        identityRepository.clearSession()
    }

    override suspend fun resetPassword(email: String) {
        try {
            auth.sendPasswordResetEmail(email).await()
        } catch (e: FirebaseAuthInvalidUserException) {
            if (e.errorCode == ERROR_USER_DISABLED) throw UserDisabledException()
            throw UserNotRegisteredException()
        } catch (e: FirebaseAuthTooManyRequestsException) {
            throw TooManyRequestsException()
        } catch (e: FirebaseNetworkException) {
            throw NoNetworkException()
        } catch (e: IOException) {
            throw NoNetworkException()
        }
    }

    override suspend fun sendEmailVerification() {
        val user = auth.currentUser
            ?: throw UnauthorizedException("No signed-in user to verify")
        try {
            user.sendEmailVerification().await()
        } catch (e: FirebaseAuthTooManyRequestsException) {
            throw TooManyRequestsException()
        } catch (e: FirebaseNetworkException) {
            throw NoNetworkException()
        } catch (e: IOException) {
            throw NoNetworkException()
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
        } catch (e: FirebaseNetworkException) {
            throw NoNetworkException()
        } catch (e: IOException) {
            throw NoNetworkException()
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
        } catch (e: UnauthorizedException) {
            throw e
        } catch (e: Exception) {
            null
        }
    }

    private suspend fun fetchUserFromFirestore(uid: String): User {
        val doc = try {
            firestore.collection("users").document(uid).get().await()
        } catch (e: FirebaseFirestoreException) {
            throw mapFirestoreException(e)
        } catch (e: IOException) {
            throw NoNetworkException()
        }
        if (!doc.exists()) {
            throw ProfileNotFoundException()
        }
        val userDto = doc.toObject<UserDto>()
            ?: throw SmartFixException("Cannot parse user profile")
        return userDto.copy(id = uid).toEntity()
    }

    private fun mapFirestoreException(e: FirebaseFirestoreException): Exception =
        when (e.code) {
            FirebaseFirestoreException.Code.UNAVAILABLE,
            FirebaseFirestoreException.Code.DEADLINE_EXCEEDED,
            FirebaseFirestoreException.Code.CANCELLED -> NoNetworkException()

            FirebaseFirestoreException.Code.PERMISSION_DENIED ->
                UnauthorizedException("You don't have permission to access your profile")

            else -> SmartFixException("Firestore error: ${e.code}")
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
            auth.currentUser?.delete().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // Best-effort: the Firestore side is already clean because the
            // batch is atomic. If deletion fails, the next register attempt
            // with the same email surfaces EmailAlreadyInUseException.
        }
    }

    private fun buildTechnicianDocument(
        uid: String, firstName: String, lastName: String, phone: String, email: String,
    ): Map<String, Any> = mapOf(
        "userId" to uid,
        "serviceCategory" to "ELECTRICITY",
        "isAvailable" to false,
        "isOnJob" to false,
        "yearsOfExperience" to 0,
        "bio" to "",
        "rating" to 0.0,
        "reviewCount" to 0,
        "completedJobs" to 0,
        "firstName" to firstName,
        "lastName" to lastName,
        "phone" to phone,
        "email" to email,
    )

    private companion object {
        const val ERROR_USER_DISABLED = "ERROR_USER_DISABLED"
    }
}
