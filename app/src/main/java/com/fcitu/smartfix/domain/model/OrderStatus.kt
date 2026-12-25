package com.fcitu.smartfix.domain.model

enum class OrderStatus {
    PENDING_ASSIGNMENT,
    PENDING_CONFIRMATION,
    ASSIGNED,
    ON_WAY,
    ARRIVED,
    IN_PROGRESS,
    COMPLETED,
    REVIEWED,
    CANCELLED
}

val OrderStatus.isActive: Boolean
    get() = this != OrderStatus.COMPLETED

val OrderStatus.isCompleted: Boolean
    get() = this == OrderStatus.COMPLETED


val OrderStatus.isPendingRequest: Boolean
    get() = this == OrderStatus.PENDING_ASSIGNMENT || this == OrderStatus.PENDING_CONFIRMATION