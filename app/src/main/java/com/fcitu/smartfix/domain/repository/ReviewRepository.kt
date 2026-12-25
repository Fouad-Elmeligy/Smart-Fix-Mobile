package com.fcitu.smartfix.domain.repository

import com.fcitu.smartfix.domain.entity.Review
import kotlinx.coroutines.flow.Flow

interface ReviewRepository {
    suspend fun submitReview(
        orderId: String,
        technicianId: String,
        rating: Int,
        comment: String,
        imagesLocalPaths: List<String>
    )
    fun observeByTechnician(technicianId: String): Flow<List<Review>>
    fun observeByOrder(orderId: String): Flow<List<Review>>
    suspend fun updateReviewSnapshots(customerId: String, newName: String, newPhone: String?, newAvatarPath: String?)
}