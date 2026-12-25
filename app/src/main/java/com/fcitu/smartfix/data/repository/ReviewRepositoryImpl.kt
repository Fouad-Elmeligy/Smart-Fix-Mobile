package com.fcitu.smartfix.data.repository


import com.fcitu.smartfix.data.remote.firebase.dto.ReviewDto
import com.fcitu.smartfix.data.remote.firebase.dto.UserDto
import com.fcitu.smartfix.data.remote.mapper.toToEntity
import com.fcitu.smartfix.domain.entity.Review
import com.fcitu.smartfix.domain.repository.ReviewRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
class ReviewRepositoryImpl(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) : ReviewRepository {
    private val reviewsCollection get() = db.collection("reviews")
    override suspend fun submitReview(
        orderId: String,
        technicianId: String,
        rating: Int,
        comment: String,
        imagesLocalPaths: List<String>
    ) {

        val uid = auth.currentUser?.uid ?: throw Exception("Not signed in")
        val userSnap = db.collection("users").document(uid).get().await()
        val userDto = userSnap.toObject<UserDto>() ?: throw Exception("User not found")
        val reviewDto = ReviewDto(
            id = "",
            reviewerName = "${'$'}{userDto.firstName} ${'$'}{userDto.lastName}".trim(),
            rating = rating,
            comment = comment,
            orderId = orderId,
            customerId = uid,
            technicianId = technicianId,
            customerAvatarLocalPath = userDto.profilePhotoLocalPath,
            customerPhone = userDto.phoneNumber,
            imagesLocalPaths = imagesLocalPaths,
            createdAt = System.currentTimeMillis(),
            updatedAt = System.currentTimeMillis()
        )
        val reviewRef = reviewsCollection.document()
        val reviewWithId = reviewDto.copy(id = reviewRef.id)
        val batch = db.batch()
        batch.set(reviewRef, reviewWithId)
        batch.update(
            db.collection("technicians").document(technicianId),
            "review_count", FieldValue.increment(1)
        )
        batch.commit().await()
        recalcAverageRating(technicianId)
    }

    override fun observeByTechnician(technicianId: String): Flow<List<Review>> = callbackFlow {
        val reg = reviewsCollection.whereEqualTo("technician_id", technicianId)
            .orderBy("created_at", Query.Direction.DESCENDING).limit(100)
            .addSnapshotListener { snapshots, exception ->
                if (exception != null) {
                    close(exception)
                    return@addSnapshotListener
                }
                val list = snapshots?.documents?.mapNotNull { doc ->
                    doc.toObject<ReviewDto>()?.toToEntity()
                } ?: emptyList()
                trySend(list)

            }
        awaitClose { reg.remove() }

    }

    override fun observeByOrder(orderId: String): Flow<List<Review>> {
        TODO("Not yet implemented")
    }

    override suspend fun updateReviewSnapshots(
        customerId: String,
        newName: String,
        newPhone: String?,
        newAvatarPath: String?
    ) {
        val customerReviews =
            reviewsCollection.whereEqualTo("customer_id", customerId).get().await()
        val batch = db.batch()
        val updates = mutableMapOf<String, Any?>("reviewer_name" to newName)
        if (newPhone != null) updates["customer_phone"] = newPhone
        updates["customer_avatar_local_path"] = newAvatarPath
        for (doc in customerReviews) {
            batch.update(doc.reference, updates)
        }
        batch.commit().await()

    }

    private suspend fun recalcAverageRating(technicianId: String) {
        val snap = reviewsCollection
            .whereEqualTo("technician_id", technicianId)
            .get().await()
        val ratings = snap.documents.mapNotNull { doc ->
            doc.toObject<ReviewDto>()?.rating
        }
        val avg = if (ratings.isEmpty()) 0.0f
        else ratings.map { it.toFloat() }.average().toFloat()
        db.collection("technicians").document(technicianId)
            .update("average_rating", avg).await()
    }

}