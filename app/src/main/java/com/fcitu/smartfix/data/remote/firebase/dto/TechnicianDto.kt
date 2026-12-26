package com.fcitu.smartfix.data.remote.firebase.dto


import com.google.firebase.firestore.PropertyName

data class TechnicianDto(
    @field:PropertyName("id") val id: String = "",
    @field:PropertyName("phone_number") val phoneNumber: String = "",
    @field:PropertyName("first_name") val firstName: String = "",
    @field:PropertyName("last_name") val lastName: String = "",
    @field:PropertyName("username") val username: String = "",
    @field:PropertyName("birth_of_date") val birthOfDate: String = "",
    @field:PropertyName("national_id") val nationalId: String = "",
    @field:PropertyName("email") val email: String = "",
    @field:PropertyName("profile_photo_local_path") val profilePhotoLocalPath: String? = null,
    @field:PropertyName("address") val address: AddressDto = AddressDto(),
    @field:PropertyName("phone_verified") val phoneVerified: Boolean = false,
// ===== Technician-specific fields =====
    @field:PropertyName("service_category") val serviceCategory: String = "ELECTRICITY",
    @field:PropertyName("is_available") val isAvailable: Boolean = false,
    @field:PropertyName("is_on_job") val isOnJob: Boolean = false,
    @field:PropertyName("years_of_experience") val yearsOfExperience: Int = 0,
    @field:PropertyName("bio") val bio: String = "",
    @field:PropertyName("average_rating") val averageRating: Float = 0.0f,
    @field:PropertyName("review_count") val reviewCount: Int = 0,
// ===== Firebase new fields =====
    @field:PropertyName("is_online") val isOnline: Boolean = false,
    @field:PropertyName("last_seen") val lastSeen: Long = 0,
    @field:PropertyName("current_latitude") val currentLatitude: Double? = null,
    @field:PropertyName("current_longitude") val currentLongitude: Double? = null,
    @field:PropertyName("fcm_token") val fcmToken: String? = null,
    @field:PropertyName("work_radius_km") val workRadiusKm: Int = 10,
    @field:PropertyName("total_jobs") val totalJobs: Int = 0,
    @field:PropertyName("completed_jobs") val completedJobs: Int = 0,
    @field:PropertyName("cancelled_jobs") val cancelledJobs: Int = 0,
    @field:PropertyName("created_at") val createdAt: Long = 0,
    @field:PropertyName("updated_at") val updatedAt: Long = 0
)