package com.fcitu.smartfix.data.repository

import com.fcitu.smartfix.data.remote.firebase.dto.TechnicianDto
import com.fcitu.smartfix.data.remote.mapper.toEntity
import com.fcitu.smartfix.domain.entity.Technician
import com.fcitu.smartfix.domain.model.ServiceCategory
import com.fcitu.smartfix.domain.repository.TechnicianRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class TechnicianRepositoryImpl(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore
) : TechnicianRepository {
    private val techniciansCollection get() = db.collection("technicians")

    override suspend fun getMyProfile(): Technician {
        val currentUserId = auth.currentUser?.uid ?: ""
        val doc = techniciansCollection.document(currentUserId).get().await()
        val techDto = doc.toObject<TechnicianDto>()
        return techDto?.toEntity() ?: throw Exception("Your profile not found")
    }

    override suspend fun getById(id: String): Technician? {
        val doc = techniciansCollection.document(id).get().await()
        if (!doc.exists()) return null
        val dto = doc.toObject<TechnicianDto>()
        return dto?.toEntity()
    }

    override fun observeById(id: String): Flow<Technician?> = callbackFlow {
        val reg = techniciansCollection.document(id).addSnapshotListener { snapshot, exception ->
            if (exception != null) {
                close(exception)
                return@addSnapshotListener
            }
            val dto = snapshot?.toObject<TechnicianDto>()
            trySend(dto?.toEntity())
        }
        awaitClose { reg.remove() }

    }

    override fun observeByCategory(category: ServiceCategory): Flow<List<Technician>> =
        callbackFlow {
            val reg = techniciansCollection
                .whereEqualTo("service_category", category.name)
                .orderBy("average_rating", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        close(error); return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { doc ->
                        doc.toObject<TechnicianDto>()?.toEntity()
                    } ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }

    override fun observeAvailableByCategory(category: ServiceCategory): Flow<List<Technician>> =
        callbackFlow {
            val reg = techniciansCollection
                .whereEqualTo("service_category", category.name)
                .whereEqualTo("is_available", true)
                .orderBy("average_rating", Query.Direction.DESCENDING)
                .limit(30)
                .addSnapshotListener { snap, exception ->
                    if (exception != null) {
                        close(exception)
                        return@addSnapshotListener
                    }

                    val list = snap?.documents?.mapNotNull { doc ->
                        doc.toObject<TechnicianDto>()?.toEntity()
                    } ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }

    override suspend fun search(
        category: ServiceCategory?,
        minRating: Float?,
        limit: Int,
        startAfterId: String?
    ): List<Technician> {
        TODO("Not yet implemented")
    }

    override suspend fun update(updates: Map<String, Any>) {
        val uid = auth.currentUser?.uid ?: throw Exception("Not signed in")
        val payload = updates.toMutableMap()
        payload["updated_at"] = System.currentTimeMillis()
        techniciansCollection.document(uid).update(payload).await()
    }

    override suspend fun updateAvailability(isAvailable: Boolean): Boolean {
        val uid = auth.currentUser?.uid ?: throw Exception("Not signed in")
        techniciansCollection.document(uid)
            .update("is_available", isAvailable, "updated_at", System.currentTimeMillis())
            .await()
        return isAvailable
    }

    override suspend fun updateLocation(lat: Double, lng: Double) {
        val uid = auth.currentUser?.uid ?: throw Exception("Not signed in")
        techniciansCollection.document(uid)
            .update(
                "current_latitude", lat,
                "current_longitude", lng,
                "updated_at", System.currentTimeMillis()
            ).await()
    }

    override suspend fun updateAvatar(localPath: String?) {
        val uid = auth.currentUser?.uid ?: throw Exception("Not signed in")
        techniciansCollection.document(uid)
            .update("profile_photo_local_path", localPath, "updated_at", System.currentTimeMillis())
            .await()
    }

    override suspend fun updateFcmToken(token: String?) {
        val uid = auth.currentUser?.uid ?: throw Exception("Not signed in")
        techniciansCollection.document(uid)
            .update("fcm_token", token, "updated_at", System.currentTimeMillis())
            .await()
    }


}