package com.fcitu.smartfix.data.remote.firebase.dto

import com.google.firebase.firestore.PropertyName

data class ReviewDto(

    @get:PropertyName("id")
    @set:PropertyName("id")
    var id: String = "",

    @get:PropertyName("reviewer_name")
    @set:PropertyName("reviewer_name")
    var reviewerName: String = "",

    @get:PropertyName("rating")
    @set:PropertyName("rating")
    var rating: Int = 0,

    @get:PropertyName("comment")
    @set:PropertyName("comment")
    var comment: String = "",

    @get:PropertyName("order_id")
    @set:PropertyName("order_id")
    var orderId: String = "",

    @get:PropertyName("customer_id")
    @set:PropertyName("customer_id")
    var customerId: String = "",

    @get:PropertyName("technician_id")
    @set:PropertyName("technician_id")
    var technicianId: String = "",

    @get:PropertyName("customer_avatar_local_path")
    @set:PropertyName("customer_avatar_local_path")
    var customerAvatarLocalPath: String? = null,

    @get:PropertyName("customer_phone")
    @set:PropertyName("customer_phone")
    var customerPhone: String = "",

    @get:PropertyName("images_local_paths")
    @set:PropertyName("images_local_paths")
    var imagesLocalPaths: List<String> = emptyList(),

    @get:PropertyName("created_at")
    @set:PropertyName("created_at")
    var createdAt: Long = 0,

    @get:PropertyName("updated_at")
    @set:PropertyName("updated_at")
    var updatedAt: Long = 0
)
