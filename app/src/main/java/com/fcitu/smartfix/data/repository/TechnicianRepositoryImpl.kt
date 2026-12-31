package com.fcitu.smartfix.data.repository

import com.fcitu.smartfix.data.remote.firebase.dto.TechnicianDto
import com.fcitu.smartfix.data.remote.firebase.mapper.mapFirebaseException
import com.fcitu.smartfix.data.remote.mapper.toEntity
import com.fcitu.smartfix.domain.entity.Technician
import com.fcitu.smartfix.domain.exception.BadRequestException
import com.fcitu.smartfix.domain.exception.NotFoundException
import com.fcitu.smartfix.domain.exception.SessionExpiredException
import com.fcitu.smartfix.domain.exception.SmartFixException
import com.fcitu.smartfix.domain.model.ServiceCategory
import com.fcitu.smartfix.domain.repository.TechnicianRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.CancellationException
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
        val uid = auth.currentUser?.uid ?: throw SessionExpiredException()
        val doc = try {
            techniciansCollection.document(uid).get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SmartFixException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        if (!doc.exists()) {
            throw NotFoundException("Technician profile document not found (technicians/$uid)")
        }
        return doc.toObject<TechnicianDto>()?.toEntity()
            ?: throw BadRequestException("Cannot parse the technician profile document")
    }

    override suspend fun getById(id: String): Technician? {
        val doc = try {
            techniciansCollection.document(id).get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SmartFixException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        if (!doc.exists()) return null
        return doc.toObject<TechnicianDto>()?.toEntity()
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

    // The customer's technician list: currently online AND available (not on
    // a job). is_online is written together with is_available by
    // updateAvailability(), so technicians who never went online don't show
    // up until they flip the switch once.
    override fun observeAvailableByCategory(category: ServiceCategory): Flow<List<Technician>> =
        callbackFlow {
            val reg = techniciansCollection
                .whereEqualTo("service_category", category.name)
                .whereEqualTo("is_online", true)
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

    /**
     * One-shot technician search for the customer-side browse screens:
     * optional category, optional minimum rating, ordered by rating, cursor
     * pagination through [startAfterId]. Needs the service_category +
     * average_rating composite index only when a category filter is applied.
     */
    override suspend fun search(
        category: ServiceCategory?,
        minRating: Float?,
        limit: Int,
        startAfterId: String?
    ): List<Technician> {
        var query: Query = techniciansCollection
        if (category != null) {
            query = query.whereEqualTo("service_category", category.name)
        }
        if (minRating != null) {
            query = query.whereGreaterThanOrEqualTo("average_rating", minRating)
        }
        query = query
            .orderBy("average_rating", Query.Direction.DESCENDING)
            .limit(limit.coerceIn(1, 100))
        if (startAfterId != null) {
            val cursor = try {
                techniciansCollection.document(startAfterId).get().await()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw mapFirebaseException(e)
            }
            if (cursor.exists()) query = query.startAfter(cursor)
        }
        val snap = try {
            query.get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        return snap.documents.mapNotNull { it.toObject<TechnicianDto>()?.toEntity() }
    }

    override suspend fun update(updates: Map<String, Any>) {
        val uid = auth.currentUser?.uid ?: throw SessionExpiredException()
        val payload = updates.toMutableMap()
        payload["updated_at"] = System.currentTimeMillis()
        try {
            techniciansCollection.document(uid).update(payload).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SmartFixException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    // is_online mirrors is_available so the customer's technician list —
    // which filters on both — stays consistent from a single switch.
    override suspend fun updateAvailability(isAvailable: Boolean): Boolean {
        val uid = auth.currentUser?.uid ?: throw SessionExpiredException()
        try {
            techniciansCollection.document(uid)
                .update(
                    "is_available", isAvailable,
                    "is_online", isAvailable,
                    "updated_at", System.currentTimeMillis()
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SmartFixException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        return isAvailable
    }

    override suspend fun updateLocation(lat: Double, lng: Double) {
        val uid = auth.currentUser?.uid ?: throw SessionExpiredException()
        try {
            techniciansCollection.document(uid)
                .update(
                    "current_latitude", lat,
                    "current_longitude", lng,
                    "updated_at", System.currentTimeMillis()
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SmartFixException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    override suspend fun updateAvatar(localPath: String?) {
        val uid = auth.currentUser?.uid ?: throw SessionExpiredException()
        try {
            techniciansCollection.document(uid)
                .update("profile_photo_local_path", localPath, "updated_at", System.currentTimeMillis())
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SmartFixException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    override suspend fun updateFcmToken(token: String?) {
        val uid = auth.currentUser?.uid ?: throw SessionExpiredException()
        try {
            techniciansCollection.document(uid)
                .update("fcm_token", token, "updated_at", System.currentTimeMillis())
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SmartFixException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }
}
