package com.fcitu.smartfix.domain.entity

import com.fcitu.smartfix.domain.model.UserRole
import kotlinx.datetime.LocalDate

data class User(
    val id: String = "",
    val phoneNumber: String = "",
    val phoneVerified: Boolean = false,
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val role: UserRole = UserRole.CUSTOMER,
    val profilePhotoLocalPath: String? = null,
    val birthOfDate: String = "",
    val nationalId: String = "",
    val address: Address = Address(),
    val fcmToken: String? = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()

) {
    val fullName: String get() = "$firstName $lastName".trim()
    val username: String get() = fullName.replace(" ", "_").lowercase()
}