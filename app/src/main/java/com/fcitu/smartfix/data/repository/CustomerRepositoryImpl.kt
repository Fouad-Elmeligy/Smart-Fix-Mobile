package com.fcitu.smartfix.data.repository

import com.fcitu.smartfix.data.remote.firebase.dto.UserDto
import com.fcitu.smartfix.data.remote.firebase.mapper.mapFirebaseException
import com.fcitu.smartfix.data.remote.mapper.toDto
import com.fcitu.smartfix.data.remote.mapper.toEntity
import com.fcitu.smartfix.domain.entity.Address
import com.fcitu.smartfix.domain.entity.User
import com.fcitu.smartfix.domain.exception.BadRequestException
import com.fcitu.smartfix.domain.exception.NotFoundException
import com.fcitu.smartfix.domain.exception.SessionExpiredException
import com.fcitu.smartfix.domain.repository.CustomerRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class CustomerRepositoryImpl(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) : CustomerRepository {
    private val collection get() = db.collection("users")

    override suspend fun getProfile(): User {
        val uid = auth.currentUser?.uid
            ?: throw SessionExpiredException()

        val snap = try {
            collection.document(uid).get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }

        if (!snap.exists()) {
            throw NotFoundException("Profile document not found: users/$uid")
        }

        val dto = snap.toObject<UserDto>()
        return dto?.toEntity()
            ?: throw BadRequestException("Cannot parse the profile document users/$uid")
    }

    override fun observeProfile(): Flow<User?> = callbackFlow {
        val uid = auth.currentUser?.uid
        if (uid == null) {
            trySend(null)
            awaitClose { }
            return@callbackFlow
        }
        val reg = collection.document(uid).addSnapshotListener { snap, error ->
            if (error != null) {
                close(error); return@addSnapshotListener
            }
            if (snap == null || !snap.exists()) {
                trySend(null); return@addSnapshotListener
            }
            val dto = snap.toObject(UserDto::class.java)
            trySend(dto?.toEntity())
        }
        awaitClose { reg.remove() }
    }

    override suspend fun updateProfile(updates: Map<String, Any>) {
        val uid = auth.currentUser?.uid ?: throw Exception("Not signed in")
        val payload = updates.toMutableMap()
        payload["updated_at"] = System.currentTimeMillis()
        collection.document(uid).update(payload).await()
    }

    override suspend fun updateAvatar(localPath: String?) {
        val uid = auth.currentUser?.uid ?: throw Exception("Not signed in")
        collection.document(uid)
            .update(
                "profile_photo_local_path", localPath,
                "updated_at", System.currentTimeMillis()
            ).await()
    }

    override suspend fun updateAddress(address: Address) {
        val uid = auth.currentUser?.uid ?: throw Exception("Not signed in")
        collection.document(uid)
            .update(
                "address", address.toDto(),
                "updated_at", System.currentTimeMillis()
            ).await()
    }

    override suspend fun updateFcmToken(token: String?) {
        val uid = auth.currentUser?.uid ?: throw Exception("Not signed in")
        collection.document(uid)
            .update(
                "fcm_token", token,
                "updated_at", System.currentTimeMillis()
            ).await()
    }
}
