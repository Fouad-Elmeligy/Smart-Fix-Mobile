package com.fcitu.smartfix.data.remote.mapper

import com.fcitu.smartfix.data.remote.firebase.dto.ReviewDto
import com.fcitu.smartfix.domain.entity.Review

fun ReviewDto.toToEntity(): Review {

    return Review(
        id = id,
        reviewerName = reviewerName,
        rating = rating,
        comment = comment,
        orderId = orderId,
        customerId = customerId,
        technicianId = technicianId,
        customerAvatarLocalPath = customerAvatarLocalPath,
        customerPhone = customerPhone,
        imagesLocalPaths = imagesLocalPaths,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}

fun Review.toDto(): ReviewDto {
    return ReviewDto(
        id = id,
        reviewerName = reviewerName,
        rating = rating,
        comment = comment,
        orderId = orderId,
        customerId = customerId,
        technicianId = technicianId,
        customerAvatarLocalPath = customerAvatarLocalPath,
        customerPhone = customerPhone,
        imagesLocalPaths = imagesLocalPaths,
        createdAt = createdAt,
        updatedAt = updatedAt
    )
}