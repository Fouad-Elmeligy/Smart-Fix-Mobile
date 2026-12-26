package com.fcitu.smartfix.ui.screen.shared.orderDetails

import com.fcitu.smartfix.domain.entity.Address
import com.fcitu.smartfix.domain.entity.Order

data class OrderDetailsUiState(
    val orderId: String = "",
    val technicianId: String = "",
    val title: String = "",
    val description: String = "",
    val address: Address = Address(),
    val problemPhotoUrls: List<String> = emptyList(),
    val timeline: Order.OrderTimeline = Order.OrderTimeline(),
    val repairPhotos: Order.RepairPhotos = Order.RepairPhotos(),
    val showRatingBottomSheet: Boolean = false,
    val isRatingSuccess: Boolean = false,
    val isSubmittingRating: Boolean = false,
    val rating: Int = 0,
    val comment: String = "",
    val isLoading: Boolean = false,
    val error: String? = null,
)