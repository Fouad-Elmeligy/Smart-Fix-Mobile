package com.fcitu.smartfix.data.remote.mapper

import com.fcitu.smartfix.data.remote.firebase.dto.TechnicianDto
import com.fcitu.smartfix.domain.entity.Technician
import com.fcitu.smartfix.domain.entity.User
import com.fcitu.smartfix.domain.model.ServiceCategory
import com.fcitu.smartfix.domain.model.UserRole
import com.google.firebase.firestore.PropertyName

fun TechnicianDto.toEntity(): Technician {
    return Technician(
        user = User(
            id = id,
            phoneNumber = phoneNumber,
            firstName = firstName,
            lastName = lastName,
            birthOfDate = birthOfDate,
            nationalId = nationalId,
            email = email,
            role = UserRole.TECHNICIAN,  // always TECHNICIAN for this collection
            profilePhotoLocalPath = profilePhotoLocalPath,
            address = address.toEntity(),
            phoneVerified = phoneVerified,
            fcmToken = fcmToken,
            createdAt = createdAt,
            updatedAt = updatedAt
        ),
        serviceCategory = serviceCategory.let { ServiceCategory.valueOf(it) },
        isAvailable = isAvailable,
        isOnJob = isOnJob,
        yearsOfExperience = yearsOfExperience,
        bio = bio,
        averageRating = averageRating,
        reviewCount = reviewCount,
        isOnline = isOnline,
        lastSeen = lastSeen,
        currentLatitude = currentLatitude,
        currentLongitude = currentLongitude,
        workRadiusKm = workRadiusKm,
        totalJobs = totalJobs,
        completedJobs = completedJobs,
        cancelledJobs = cancelledJobs,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun Technician.toDto(entity: Technician): TechnicianDto {
    val user = entity.user
    return TechnicianDto(
        id = user.id,
        phoneNumber = user.phoneNumber,
        firstName = user.firstName,
        lastName = user.lastName,
        username = user.username,
        birthOfDate = user.birthOfDate,
        nationalId = user.nationalId,
        email = user.email,
        profilePhotoLocalPath = user.profilePhotoLocalPath,
        address = user.address.toDto(),
        phoneVerified = user.phoneVerified,
        serviceCategory = entity.serviceCategory.name,
        isAvailable = entity.isAvailable,
        isOnJob = entity.isOnJob,
        yearsOfExperience = entity.yearsOfExperience,
        bio = entity.bio,
        averageRating = entity.averageRating,
        reviewCount = entity.reviewCount,
        isOnline = entity.isOnline,
        lastSeen = entity.lastSeen,
        currentLatitude = entity.currentLatitude,
        currentLongitude = entity.currentLongitude,
        fcmToken = user.fcmToken,
        workRadiusKm = entity.workRadiusKm,
        totalJobs = entity.totalJobs,
        completedJobs = entity.completedJobs,
        cancelledJobs = entity.cancelledJobs,
        createdAt = entity.createdAt,
        updatedAt = entity.updatedAt
    )
}

fun toSnapshot(dto: TechnicianDto): TechnicianSnapshotDto {
    return TechnicianSnapshotDto(
        id = dto.id,
        firstName = dto.firstName,
        lastName = dto.lastName,
        phone = dto.phoneNumber,
        profilePhotoLocalPath = dto.profilePhotoLocalPath,
        serviceCategory = dto.serviceCategory,
        averageRating = dto.averageRating,
    )
}

data class TechnicianSnapshotDto(
    @PropertyName("id") val id: String = "",
    @PropertyName("first_name") val firstName: String = "",
    @PropertyName("last_name") val lastName: String = "",
    @PropertyName("phone") val phone: String = "",
    @PropertyName("profile_photo_local_path") val profilePhotoLocalPath: String? = null,
    @PropertyName("service_category") val serviceCategory: String = "",
    @PropertyName("average_rating") val averageRating: Float = 0.0f,
    @PropertyName("hourly_rate") val hourlyRate: Double = 0.0
)