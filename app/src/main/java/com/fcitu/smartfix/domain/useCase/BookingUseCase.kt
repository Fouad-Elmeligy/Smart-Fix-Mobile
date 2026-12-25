package com.fcitu.smartfix.domain.useCase

import android.net.Uri
import com.fcitu.smartfix.domain.entity.Address
import com.fcitu.smartfix.domain.entity.Order
import com.fcitu.smartfix.domain.model.ServiceCategory
import com.fcitu.smartfix.domain.repository.OrderRepository

class BookingUseCase(
    private val orderRepository: OrderRepository,
) {
    suspend operator fun invoke(
        serviceId: String,
        shortTitle: String,
        detailedDescription: String,
        problemPhotos: List<Uri>,
        location: String,
        floor: String?,
        apartmentNo: String?,
        additionalNotes: String?
    ): Result<Unit> {
        TODO()
}}
