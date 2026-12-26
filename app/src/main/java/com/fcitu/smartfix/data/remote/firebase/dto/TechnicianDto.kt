package com.fcitu.smartfix.data.remote.firebase.dto

import com.google.firebase.firestore.PropertyName

data class TechnicianDto(

    @get:PropertyName("id")
    @set:PropertyName("id")
    var id: String = "",

    @get:PropertyName("phone_number")
    @set:PropertyName("phone_number")
    var phoneNumber: String = "",

    @get:PropertyName("first_name")
    @set:PropertyName("first_name")
    var firstName: String = "",

    @get:PropertyName("last_name")
    @set:PropertyName("last_name")
    var lastName: String = "",

    @get:PropertyName("username")
    @set:PropertyName("username")
    var username: String = "",

    @get:PropertyName("birth_of_date")
    @set:PropertyName("birth_of_date")
    var birthOfDate: String = "",

    @get:PropertyName("national_id")
    @set:PropertyName("national_id")
    var nationalId: String = "",

    @get:PropertyName("email")
    @set:PropertyName("email")
    var email: String = "",

    @get:PropertyName("profile_photo_local_path")
    @set:PropertyName("profile_photo_local_path")
    var profilePhotoLocalPath: String? = null,

    @get:PropertyName("address")
    @set:PropertyName("address")
    var address: AddressDto = AddressDto(),

    @get:PropertyName("phone_verified")
    @set:PropertyName("phone_verified")
    var phoneVerified: Boolean = false,

    // ===== Technician-specific fields =====
    @get:PropertyName("service_category")
    @set:PropertyName("service_category")
    var serviceCategory: String = "ELECTRICITY",

    @get:PropertyName("is_available")
    @set:PropertyName("is_available")
    var isAvailable: Boolean = false,

    @get:PropertyName("is_on_job")
    @set:PropertyName("is_on_job")
    var isOnJob: Boolean = false,

    @get:PropertyName("years_of_experience")
    @set:PropertyName("years_of_experience")
    var yearsOfExperience: Int = 0,

    @get:PropertyName("bio")
    @set:PropertyName("bio")
    var bio: String = "",

    @get:PropertyName("average_rating")
    @set:PropertyName("average_rating")
    var averageRating: Float = 0.0f,

    @get:PropertyName("review_count")
    @set:PropertyName("review_count")
    var reviewCount: Int = 0,

    // ===== Firebase new fields =====
    @get:PropertyName("is_online")
    @set:PropertyName("is_online")
    var isOnline: Boolean = false,

    @get:PropertyName("last_seen")
    @set:PropertyName("last_seen")
    var lastSeen: Long = 0,

    @get:PropertyName("current_latitude")
    @set:PropertyName("current_latitude")
    var currentLatitude: Double? = null,

    @get:PropertyName("current_longitude")
    @set:PropertyName("current_longitude")
    var currentLongitude: Double? = null,

    @get:PropertyName("fcm_token")
    @set:PropertyName("fcm_token")
    var fcmToken: String? = null,

    @get:PropertyName("work_radius_km")
    @set:PropertyName("work_radius_km")
    var workRadiusKm: Int = 10,

    @get:PropertyName("total_jobs")
    @set:PropertyName("total_jobs")
    var totalJobs: Int = 0,

    @get:PropertyName("completed_jobs")
    @set:PropertyName("completed_jobs")
    var completedJobs: Int = 0,

    @get:PropertyName("cancelled_jobs")
    @set:PropertyName("cancelled_jobs")
    var cancelledJobs: Int = 0,

    @get:PropertyName("created_at")
    @set:PropertyName("created_at")
    var createdAt: Long = 0,

    @get:PropertyName("updated_at")
    @set:PropertyName("updated_at")
    var updatedAt: Long = 0
)
