package com.fcitu.smartfix.data.repository

import com.fcitu.smartfix.data.remote.firebase.dto.UserDto
import com.fcitu.smartfix.data.remote.mapper.toEntity
import com.fcitu.smartfix.domain.entity.User
import com.fcitu.smartfix.domain.exception.UnauthorizedException
import com.fcitu.smartfix.domain.exception.UserNotRegisteredException
import com.fcitu.smartfix.domain.model.UserRole
import com.fcitu.smartfix.domain.repository.AuthRepository
import com.fcitu.smartfix.domain.repository.AuthState
import com.fcitu.smartfix.domain.repository.IdentityRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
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
        try {
            val authResult = auth.signInWithEmailAndPassword(email, password).await()
            val firebaseUser = authResult.user
                ?: throw UnauthorizedException("Auth returned null user")
            val user = fetchUserFromFirestore(firebaseUser.uid)
            saveSessionLocally(user)
            return user
        } catch (e: FirebaseAuthInvalidUserException) {
            // Account deleted or disabled in Firebase
            throw UserNotRegisteredException()
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            throw UnauthorizedException()
        }
    }

    override suspend fun register(
        firstName: String,
        lastName: String,
        email: String,
        password: String,
        phone: String,
        role: UserRole
    ): User {
        TODO("Not yet implemented")
    }

    override suspend fun logout() {
        auth.signOut()
        identityRepository.clearSession()
    }

    override suspend fun resetPassword(email: String) {
        TODO("Not yet implemented")
    }

    override suspend fun sendEmailVerification() {
        TODO()
    }

    override fun isEmailVerified(): Boolean {
        TODO("Not yet implemented")
    }

    override suspend fun reloadCurrentUser() {
        TODO("Not yet implemented")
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
        } catch (e: Exception) {
            null
        }
    }

    //Helpers
    private suspend fun fetchUserFromFirestore(uid: String): User {
        val doc = firestore.collection("users").document(uid).get().await()
        if (!doc.exists()) {
            throw UnauthorizedException("User profile not found in Firestore")
        }
        val userDto =
            doc.toObject<UserDto>() ?: throw UnauthorizedException("Cannot parse user profile")
        return userDto.copy(id = uid).toEntity()
    }

    private suspend fun saveSessionLocally(user: User) {
        identityRepository.saveSession(
            role = user.role,
            isLoggedIn = true,
            userId = user.id,
            cachedName = user.firstName,
        )
    }

    private suspend fun createTechnicianDocument(
        uid: String, firstName: String, lastName: String, phone: String, email: String,
    ) {
        val techData = mapOf(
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
        firestore.collection("technicians").document(uid).set(techData).await()
    }
}