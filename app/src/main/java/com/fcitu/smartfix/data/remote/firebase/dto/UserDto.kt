package com.fcitu.smartfix.data.remote.firebase.dto

import com.google.firebase.firestore.PropertyName

data class UserDto(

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

    @get:PropertyName("role")
    @set:PropertyName("role")
    var role: String = "CUSTOMER",

    @get:PropertyName("profile_photo_local_path")
    @set:PropertyName("profile_photo_local_path")
    var profilePhotoLocalPath: String? = null,

    @get:PropertyName("address")
    @set:PropertyName("address")
    var address: AddressDto = AddressDto(),

    @get:PropertyName("phone_verified")
    @set:PropertyName("phone_verified")
    var phoneVerified: Boolean = false,

    @get:PropertyName("fcm_token")
    @set:PropertyName("fcm_token")
    var fcmToken: String? = null,

    @get:PropertyName("created_at")
    @set:PropertyName("created_at")
    var createdAt: Long = 0L,

    @get:PropertyName("updated_at")
    @set:PropertyName("updated_at")
    var updatedAt: Long = 0L
)

data class AddressDto(

    @get:PropertyName("full_address")
    @set:PropertyName("full_address")
    var fullAddress: String = "",

    @get:PropertyName("location")
    @set:PropertyName("location")
    var location: LocationDto? = null,

    @get:PropertyName("floor")
    @set:PropertyName("floor")
    var floor: String = "",

    @get:PropertyName("apartment_no")
    @set:PropertyName("apartment_no")
    var apartmentNo: String = "",

    @get:PropertyName("label")
    @set:PropertyName("label")
    var label: String = "home"
)

data class LocationDto(

    @get:PropertyName("latitude")
    @set:PropertyName("latitude")
    var latitude: Double = 0.0,

    @get:PropertyName("longitude")
    @set:PropertyName("longitude")
    var longitude: Double = 0.0
)
