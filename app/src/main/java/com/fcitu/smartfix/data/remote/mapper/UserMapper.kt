@file:Suppress("DEPRECATION")

package com.fcitu.smartfix.data.remote.mapper

import com.fcitu.smartfix.data.remote.firebase.dto.UserDto
import com.fcitu.smartfix.domain.entity.User
import com.fcitu.smartfix.domain.model.UserRole
import com.google.firebase.firestore.PropertyName


fun UserDto.toEntity(): User {
    return User(
        id = id,
        phoneNumber = phoneNumber,
        firstName = firstName,
        lastName = lastName,
        birthOfDate = birthOfDate,
        nationalId = nationalId,
        email = email,
        role = role.let { UserRole.valueOf(it) },
        profilePhotoLocalPath = profilePhotoLocalPath,
        address = address.toEntity(),
        phoneVerified = phoneVerified,
        fcmToken = fcmToken,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun User.toDto(): UserDto {
    return UserDto(
        id = id,
        phoneNumber = phoneNumber,
        firstName = firstName,
        lastName = lastName,
        username = username,
        birthOfDate = birthOfDate,
        nationalId = nationalId,
        email = email,
        role = role.name,  // enum /> String
        profilePhotoLocalPath = profilePhotoLocalPath,
        address = address.toDto(),
        phoneVerified = phoneVerified,
        fcmToken = fcmToken,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun toSnapshot(dto: UserDto): UserSnapshotDto {
    return UserSnapshotDto(
        id = dto.id,
        firstName = dto.firstName,
        lastName = dto.lastName,
        phone = dto.phoneNumber,
        profilePhotoLocalPath = dto.profilePhotoLocalPath
    )
}



// ===== Snapshot DTO (for denormalization in Order/Review documents) =====
data class UserSnapshotDto(
    @field:PropertyName("id") val id: String = "",
    @field:PropertyName("first_name") val firstName: String = "",
    @field:PropertyName("last_name") val lastName: String = "",
    @field:PropertyName("username") val username: String = "",
    @field:PropertyName("phone") val phone: String = "",
    @field:PropertyName("profile_photo_local_path") val profilePhotoLocalPath: String? = null
)