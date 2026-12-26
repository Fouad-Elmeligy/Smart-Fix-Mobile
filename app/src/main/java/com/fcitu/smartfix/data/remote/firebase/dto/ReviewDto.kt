package com.fcitu.smartfix.data.remote.firebase.dto

import com.google.firebase.firestore.PropertyName

data class ReviewDto(
    @field:PropertyName("id") val id: String = "",
    @field:PropertyName("reviewer_name") val reviewerName: String = "",
    @field:PropertyName("rating") val rating: Int = 0,
    @field:PropertyName("comment") val comment: String = "",
    @field:PropertyName("order_id") val orderId: String = "",
    @field:PropertyName("customer_id") val customerId: String = "",
    @field:PropertyName("technician_id") val technicianId: String = "",
    @field:PropertyName("customer_avatar_local_path") val customerAvatarLocalPath: String? = null,
    @field:PropertyName("customer_phone") val customerPhone: String = "",
    @field:PropertyName("images_local_paths") val imagesLocalPaths: List<String> = emptyList(),
    @field:PropertyName("created_at") val createdAt: Long = 0,
    @field:PropertyName("updated_at") val updatedAt: Long = 0
)