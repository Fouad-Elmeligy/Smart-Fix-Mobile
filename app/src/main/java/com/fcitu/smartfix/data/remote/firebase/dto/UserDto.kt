package com.fcitu.smartfix.data.remote.firebase.dto

import com.google.firebase.firestore.PropertyName


data class UserDto(
    @field:PropertyName("id") val id: String = "",
    @field:PropertyName("phone_number") val phoneNumber: String = "",
    @field:PropertyName("first_name") val firstName: String = "",
    @field:PropertyName("last_name") val lastName: String = "",
    @field:PropertyName("username") val username: String = "",
    @field:PropertyName("birth_of_date") val birthOfDate: String = "",
    @field:PropertyName("national_id") val nationalId: String = "",
    @field:PropertyName("email") val email: String = "",
    @field:PropertyName("role") val role: String = "CUSTOMER",
    @field:PropertyName("profile_photo_local_path") val profilePhotoLocalPath: String? = null,
    @field:PropertyName("address") val address: AddressDto = AddressDto(),
    @field:PropertyName("phone_verified") val phoneVerified: Boolean = false,
    @field:PropertyName("fcm_token") val fcmToken: String? = null,
    @field:PropertyName("created_at") val createdAt: Long = 0,
    @field:PropertyName("updated_at") val updatedAt: Long = 0
)
data class AddressDto(
        @field:PropertyName("full_address") val fullAddress: String = "",
        @field:PropertyName("location") val location: LocationDto? = null,
        @field:PropertyName("floor") val floor: String = "",
        @field:PropertyName("apartment_no") val apartmentNo: String = "",
        @field:PropertyName("label") val label: String = "home"
    )
data class LocationDto(
        @field:PropertyName("latitude") val latitude: Double = 0.0,
        @field:PropertyName("longitude") val longitude: Double = 0.0
    )
