package com.fcitu.smartfix.domain.entity

import com.fcitu.smartfix.domain.model.ServiceCategory

data class Technician(
    val user: User,
    val serviceCategory: ServiceCategory,
    val isAvailable: Boolean,
    val isOnJob: Boolean,
    val yearsOfExperience: Int,
    val bio: String,
    val averageRating: Float,
    val reviewCount: Int,
    val isOnline: Boolean = false,
    val lastSeen: Long = System.currentTimeMillis(),
    val currentLatitude: Double? = null,
    val currentLongitude: Double? = null,
    val workRadiusKm: Int = 10,
    val totalJobs: Int = 0,
    val completedJobs: Int = 0,
    val cancelledJobs: Int = 0,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)