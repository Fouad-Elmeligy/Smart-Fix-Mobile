package com.fcitu.smartfix.data.remote.firebase.dto


import com.google.firebase.firestore.PropertyName

data class TechnicianDto(
    @PropertyName("id") val id: String = "",
    @PropertyName("phone_number") val phoneNumber: String = "",
    @PropertyName("first_name") val firstName: String = "",
    @PropertyName("last_name") val lastName: String = "",
    @PropertyName("username") val username: String = "",
    @PropertyName("birth_of_date") val birthOfDate: String = "",
    @PropertyName("national_id") val nationalId: String = "",
    @PropertyName("email") val email: String = "",
    @PropertyName("profile_photo_local_path") val profilePhotoLocalPath: String? = null,
    @PropertyName("address") val address: AddressDto = AddressDto(),
    @PropertyName("phone_verified") val phoneVerified: Boolean = false,
// ===== Technician-specific fields =====
    @PropertyName("service_category") val serviceCategory: String = "ELECTRICITY",
    @PropertyName("is_available") val isAvailable: Boolean = false,
    @PropertyName("is_on_job") val isOnJob: Boolean = false,
    @PropertyName("years_of_experience") val yearsOfExperience: Int = 0,
    @PropertyName("bio") val bio: String = "",
    @PropertyName("average_rating") val averageRating: Float = 0.0f,
    @PropertyName("review_count") val reviewCount: Int = 0,
// ===== Firebase new fields =====
    @PropertyName("is_online") val isOnline: Boolean = false,
    @PropertyName("last_seen") val lastSeen: Long = 0,
    @PropertyName("current_latitude") val currentLatitude: Double? = null,
    @PropertyName("current_longitude") val currentLongitude: Double? = null,
    @PropertyName("fcm_token") val fcmToken: String? = null,
    @PropertyName("work_radius_km") val workRadiusKm: Int = 10,
    @PropertyName("total_jobs") val totalJobs: Int = 0,
    @PropertyName("completed_jobs") val completedJobs: Int = 0,
    @PropertyName("cancelled_jobs") val cancelledJobs: Int = 0,
    @PropertyName("created_at") val createdAt: Long = 0,
    @PropertyName("updated_at") val updatedAt: Long =0
)
