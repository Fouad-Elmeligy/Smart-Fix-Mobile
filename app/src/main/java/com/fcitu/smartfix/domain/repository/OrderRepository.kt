package com.fcitu.smartfix.domain.repository

import com.fcitu.smartfix.domain.entity.Order
import com.fcitu.smartfix.domain.model.OrderStatus
import com.fcitu.smartfix.domain.model.ServiceCategory
import kotlinx.coroutines.flow.Flow

interface OrderRepository {
    suspend fun getCustomerOrders(): List<Order>
    suspend fun getOrdersByStatuses(statuses: List<OrderStatus>): List<Order>
    suspend fun getActivePendingOrder(): Order?
    suspend fun getTechnicianOrders(): List<Order>

    suspend fun getOrderDetails(orderId: String): Order

    suspend fun acceptOrder(orderId: String)

    suspend fun declineOrder(orderId: String)
    fun observeAvailableOrders(): Flow<Order>

    suspend fun getTechnicianActiveOrder(): Order?
    suspend fun updateOrderStatus(orderId: String, status: OrderStatus)

    suspend fun uploadBeforeRepairPhotos(orderId: String, photos: List<String>)

    suspend fun uploadAfterRepairPhotos(orderId: String, photos: List<String>)

    /// with firebase
    suspend fun create(order: Order): String
    suspend fun getById(id: String): Order?
    fun observeById(id: String): Flow<Order?>
    fun observeByCustomer(customerId: String, status: OrderStatus?): Flow<List<Order>>
    fun observeByTechnician(technicianId: String, status: OrderStatus?): Flow<List<Order>>
    fun observePendingByCategory(category: ServiceCategory): Flow<List<Order>>
    suspend fun updateStatus(orderId: String, status: OrderStatus, cancelReason: String? = null)
    suspend fun assignTechnician(orderId: String, technicianId: String, technicianName: String)
    suspend fun appendBeforeRepairPhoto(orderId: String, imageLocalId: String)
    suspend fun appendAfterRepairPhoto(orderId: String, imageLocalId: String)
    suspend fun appendProblemPhoto(orderId: String, imageLocalId: String)
    suspend fun removePhoto(orderId: String, imageLocalId: String, isBefore: Boolean)

}