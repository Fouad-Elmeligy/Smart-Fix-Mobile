package com.fcitu.smartfix.domain.entity

import com.fcitu.smartfix.domain.model.OrderStatus
import com.fcitu.smartfix.domain.model.ServiceCategory

data class Order(
    val id: String,
    val customer: UserInfo = UserInfo(),
    val technician: TechnicianInfo = TechnicianInfo(),
    val details: OrderDetails,
    val repairPhotos: RepairPhotos = RepairPhotos(),
    val status: OrderStatus = OrderStatus.PENDING_ASSIGNMENT,
    val timeline: OrderTimeline = OrderTimeline(),
    val cancelReason: String? = null
) {
    data class UserInfo(
        val id: String = "",
        val name: String = "",
        val phone: String = "",
        val photoProfileLocalPhat: String = "",
    )

    data class TechnicianInfo(
        val id: String = "",
        val name: String = "",
        val phone: String = "",
        val photoProfileLocalPhat: String = "",
        val rating: Double = 0.0,
        val reviewCount: Int = 0
    )

    data class OrderDetails(
        val serviceCategory: ServiceCategory,
        val title: String,
        val description: String,
        val problemPhotoLocalPaths: List<String>,
        val address: Address,
        val additionalNotes: String,
    )

    data class RepairPhotos(
        val beforeRepairLocalPaths: List<String> = emptyList(),
        val afterRepairLocalPaths: List<String> = emptyList()
    )

    data class OrderTimeline(
        val createdAt: Long? = null,
        val acceptedAt: Long? = null,
        val onWayAt: Long? = null,
        val arrivedAt: Long? = null,
        val startedAt: Long? = null,
        val completedAt: Long? = null,
    )
}