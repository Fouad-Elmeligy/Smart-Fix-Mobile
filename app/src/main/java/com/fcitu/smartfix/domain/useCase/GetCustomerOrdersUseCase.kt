package com.fcitu.smartfix.domain.useCase

import com.fcitu.smartfix.domain.entity.Order
import com.fcitu.smartfix.domain.model.OrderStatus
import com.fcitu.smartfix.domain.repository.OrderRepository

class GetCustomerOrdersUseCase(private val orderRepository: OrderRepository) {

    // Orders where the technician is already assigned / on the way / working.
    suspend fun getCustomerActiveOrders(): List<Order> = orderRepository.getOrdersByStatuses(
        listOf(
            OrderStatus.ASSIGNED,
            OrderStatus.ON_WAY,
            OrderStatus.ARRIVED,
            OrderStatus.IN_PROGRESS
        )
    )

    suspend fun getCustomerCompletedOrders(): List<Order> = orderRepository.getOrdersByStatuses(
        listOf(
            OrderStatus.COMPLETED,
            OrderStatus.REVIEWED,
            OrderStatus.CANCELLED
        )
    )

    suspend fun getCustomerPendingRequest(): Order? {
        return orderRepository.getActivePendingOrder()
    }
}
