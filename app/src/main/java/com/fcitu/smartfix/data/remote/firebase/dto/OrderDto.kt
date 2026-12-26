package com.fcitu.smartfix.data.remote.firebase.dto

import com.google.firebase.firestore.PropertyName

data class OrderDto(
    @field:PropertyName("id") val id: String = "",
    @field:PropertyName("customer") val customer: UserInfoDto = UserInfoDto(),
    @field:PropertyName("technician") val technician: TechnicianInfoDto = TechnicianInfoDto(),
    @field:PropertyName("details") val details: OrderDetailsDto = OrderDetailsDto(),
    @field:PropertyName("repair_photos") val repairPhotos: RepairPhotosDto = RepairPhotosDto(),
    @field:PropertyName("status") val status: String = "PENDING_ASSIGNMENT",
    @field:PropertyName("timeline") val timeline: OrderTimelineDto = OrderTimelineDto(),
    @field:PropertyName("cancel_reason") val cancelReason: String? = null
)

data class UserInfoDto(
    @field:PropertyName("id") val id: String = "",
    @field:PropertyName("name") val name: String = "",
    @field:PropertyName("phone") val phone: String = "",
    @field:PropertyName("photo_profile_local_phat") val photoProfileLocalPhat: String = "",
)

data class TechnicianInfoDto(
    @field:PropertyName("id") val id: String = "",
    @field:PropertyName("name") val name: String = "",
    @field:PropertyName("phone") val phone: String = "",
    @field:PropertyName("photo_profile_local_phat") val photoProfileLocalPhat: String = "",
    @field:PropertyName("rating") val rating: Double = 0.0,
    @field:PropertyName("review_count") val reviewCount: Int = 0
)

data class OrderDetailsDto(
    @field:PropertyName("service_category") val serviceCategory: String = "ELECTRICITY",
    @field:PropertyName("title") val title: String = "",
    @field:PropertyName("description") val description: String = "",
    @field:PropertyName("problem_photo_local_paths") val problemPhotoLocalPaths: List<String> = emptyList(),
    @field:PropertyName("address") val address: AddressDto = AddressDto(),
    @field:PropertyName("additional_notes") val additionalNotes: String = ""
)

data class RepairPhotosDto(
    @field:PropertyName("before_repair_local_paths") val beforeRepairLocalPaths: List<String> = emptyList(),
    @field:PropertyName("after_repair_local_paths") val afterRepairLocalPaths: List<String> = emptyList()
)

data class OrderTimelineDto(
    @field:PropertyName("created_at") val createdAt: Long = 0,
    @field:PropertyName("accepted_at") val acceptedAt: Long = 0,
    @field:PropertyName("on_way_at") val onWayAt: Long = 0,
    @field:PropertyName("arrived_at") val arrivedAt: Long = 0,
    @field:PropertyName("started_at") val startedAt: Long = 0,
    @field:PropertyName("completed_at") val completedAt: Long = 0
)