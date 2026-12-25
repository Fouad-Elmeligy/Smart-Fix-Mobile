package com.fcitu.smartfix.domain.entity


data class Review(
    val id: String,
    val reviewerName: String,
    val rating: Int,
    val comment: String,
    val orderId: String,
    val customerId: String,
    val technicianId: String,
    val customerAvatarLocalPath: String?, // snapshot for fast display
    val customerPhone: String,
    val imagesLocalPaths: List<String> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)