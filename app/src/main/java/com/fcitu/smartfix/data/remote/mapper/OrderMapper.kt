package com.fcitu.smartfix.data.remote.mapper

import com.fcitu.smartfix.data.remote.firebase.dto.OrderDetailsDto
import com.fcitu.smartfix.data.remote.firebase.dto.OrderDto
import com.fcitu.smartfix.data.remote.firebase.dto.OrderTimelineDto
import com.fcitu.smartfix.data.remote.firebase.dto.RepairPhotosDto
import com.fcitu.smartfix.data.remote.firebase.dto.TechnicianInfoDto
import com.fcitu.smartfix.data.remote.firebase.dto.UserInfoDto
import com.fcitu.smartfix.domain.entity.Order
import com.fcitu.smartfix.domain.model.OrderStatus
import com.fcitu.smartfix.domain.model.ServiceCategory

fun OrderDto.toEntity(): Order {
    return Order(
        id = id,
        customer = Order.UserInfo(
            id = customer.id,
            name = customer.name,
            phone = customer.phone,
            photoProfileLocalPhat = customer.photoProfileLocalPhat

        ),
        technician = Order.TechnicianInfo(
            id = technician.id,
            name = technician.name,
            phone = technician.phone,
            photoProfileLocalPhat = technician.photoProfileLocalPhat,
            rating = technician.rating,
            reviewCount = technician.reviewCount
        ),
        details = Order.OrderDetails(
            serviceCategory = details.serviceCategory.let { ServiceCategory.valueOf(it) },
            title = details.title,
            description = details.description,
            problemPhotoLocalPaths = details.problemPhotoLocalPaths,
            address = details.address.toEntity(),
            additionalNotes = details.additionalNotes
        ),
        repairPhotos = Order.RepairPhotos(
            beforeRepairLocalPaths = repairPhotos.beforeRepairLocalPaths,
            afterRepairLocalPaths = repairPhotos.afterRepairLocalPaths
        ),
        status = status.let { OrderStatus.valueOf(it) },
        timeline = Order.OrderTimeline(
            createdAt = timeline.createdAt,
            acceptedAt = timeline.acceptedAt,
            onWayAt = timeline.onWayAt,
            arrivedAt = timeline.arrivedAt,
            startedAt = timeline.startedAt,
            completedAt = timeline.completedAt
        ),
        cancelReason = cancelReason
    )
}

fun Order.toDto(): OrderDto {
    return OrderDto(
        id = id,
        customer = UserInfoDto(
            id = customer.id,
            name = customer.name,
            phone = customer.phone,
            photoProfileLocalPhat = customer.photoProfileLocalPhat
        ),
        technician = TechnicianInfoDto(
            id = technician.id,
            name = technician.name,
            phone = technician.phone,
            photoProfileLocalPhat = technician.photoProfileLocalPhat,
            reviewCount = technician.reviewCount,
            rating = technician.rating
        ),
        details = OrderDetailsDto(
            serviceCategory = details.serviceCategory.name,
            title = details.title,
            description = details.description,
            problemPhotoLocalPaths = details.problemPhotoLocalPaths,
            address = details.address.toDto(),
            additionalNotes = details.additionalNotes
        ),
        repairPhotos = RepairPhotosDto(
            beforeRepairLocalPaths = repairPhotos.beforeRepairLocalPaths,
            afterRepairLocalPaths = repairPhotos.afterRepairLocalPaths
        ),
        status = status.name,
        timeline = OrderTimelineDto(
            createdAt = timeline.createdAt ?: 0,
            acceptedAt = timeline.acceptedAt ?: 0,
            onWayAt = timeline.onWayAt ?: 0,
            arrivedAt = timeline.arrivedAt ?: 0,
            startedAt = timeline.startedAt ?: 0,
            completedAt = timeline.completedAt ?: 0
        ),
        cancelReason = cancelReason
    )
}