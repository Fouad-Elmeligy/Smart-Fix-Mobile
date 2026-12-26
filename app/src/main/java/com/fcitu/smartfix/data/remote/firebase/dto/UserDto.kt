package com.fcitu.smartfix.data.remote.firebase.dto

import com.google.firebase.firestore.PropertyName


data class UserDto(
    @PropertyName("id") val id: String = "",
    @PropertyName("phone_number") val phoneNumber: String = "",
    @PropertyName("first_name") val firstName: String = "",
    @PropertyName("last_name") val lastName: String = "",
    @PropertyName("username") val username: String = "",
    @PropertyName("birth_of_date") val birthOfDate: String = "",
    @PropertyName("national_id") val nationalId: String = "",
    @PropertyName("email") val email: String = "",
    @PropertyName("role") val role: String = "CUSTOMER",
    @PropertyName("profile_photo_local_path") val profilePhotoLocalPath: String? = null,
    @PropertyName("address") val address: AddressDto = AddressDto(),
    @PropertyName("phone_verified") val phoneVerified: Boolean = false,
    @PropertyName("fcm_token") val fcmToken: String? = null,
    @PropertyName("created_at") val createdAt: Long = 0,
    @PropertyName("updated_at") val updatedAt: Long = 0
)
data class AddressDto(
        @PropertyName("full_address") val fullAddress: String = "",
        @PropertyName("location") val location: LocationDto? = null,
        @PropertyName("floor") val floor: String = "",
        @PropertyName("apartment_no") val apartmentNo: String = "",
        @PropertyName("label") val label: String = "home"
    )
data class LocationDto(
        @PropertyName("latitude") val latitude: Double = 0.0,
        @PropertyName("longitude") val longitude: Double = 0.0
    )
