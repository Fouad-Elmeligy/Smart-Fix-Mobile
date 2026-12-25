package com.fcitu.smartfix.data.remote.firebase.dto

import com.google.firebase.firestore.PropertyName

data class ReviewDto(
    @PropertyName("id") val id: String = "",
    @PropertyName("reviewer_name") val reviewerName: String = "",
    @PropertyName("rating") val rating: Int = 0,
    @PropertyName("comment") val comment: String = "",
    @PropertyName("order_id") val orderId: String = "",
    @PropertyName("customer_id") val customerId: String = "",
    @PropertyName("technician_id") val technicianId: String = "",
    @PropertyName("customer_avatar_local_path") val customerAvatarLocalPath: String? = null,
    @PropertyName("customer_phone") val customerPhone: String = "",
    @PropertyName("images_local_paths") val imagesLocalPaths: List<String> = emptyList(),
    @PropertyName("created_at") val createdAt: Long = 0,
    @PropertyName("updated_at") val updatedAt: Long = 0
)