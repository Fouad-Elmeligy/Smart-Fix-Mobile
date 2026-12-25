package com.fcitu.smartfix.data.remote.firebase.dto

import com.google.firebase.firestore.PropertyName

data class OrderDto(
    @PropertyName("id") val id: String = "",
    @PropertyName("customer") val customer: UserInfoDto = UserInfoDto(),
    @PropertyName("technician") val technician: TechnicianInfoDto = TechnicianInfoDto(),
    @PropertyName("details") val details: OrderDetailsDto = OrderDetailsDto(),
    @PropertyName("repair_photos") val repairPhotos: RepairPhotosDto = RepairPhotosDto(),
    @PropertyName("status") val status: String = "PENDING_ASSIGNMENT",
    @PropertyName("timeline") val timeline: OrderTimelineDto = OrderTimelineDto(),
    @PropertyName("cancel_reason") val cancelReason: String? = null
)

data class UserInfoDto(
    @PropertyName("id") val id: String = "",
    @PropertyName("name") val name: String = "",
    @PropertyName("phone") val phone: String = "",
    @PropertyName("photo_profile_local_phat") val photoProfileLocalPhat: String = "",
)

data class TechnicianInfoDto(
    @PropertyName("id") val id: String = "",
    @PropertyName("name") val name: String = "",
    @PropertyName("phone") val phone: String = "",
    @PropertyName("photo_profile_local_phat") val photoProfileLocalPhat: String = "",
    @PropertyName("rating") val rating: Double = 0.0,
    @PropertyName("review_count") val reviewCount: Int = 0
)

data class OrderDetailsDto(
    @PropertyName("service_category") val serviceCategory: String = "ELECTRICITY",
    @PropertyName("title") val title: String = "",
    @PropertyName("description") val description: String = "",
    @PropertyName("problem_photo_local_paths") val problemPhotoLocalPaths: List<String> = emptyList(),
    @PropertyName("address") val address: AddressDto = AddressDto(),
    @PropertyName("additional_notes") val additionalNotes: String = ""
)

data class RepairPhotosDto(
    @PropertyName("before_repair_local_paths") val beforeRepairLocalPaths: List<String> = emptyList(),
    @PropertyName("after_repair_local_paths") val afterRepairLocalPaths: List<String> = emptyList()
)

data class OrderTimelineDto(
    @PropertyName("created_at") val createdAt: Long = 0,
    @PropertyName("accepted_at") val acceptedAt: Long = 0,
    @PropertyName("on_way_at") val onWayAt: Long = 0,
    @PropertyName("arrived_at") val arrivedAt: Long = 0,
    @PropertyName("started_at") val startedAt: Long = 0,
    @PropertyName("completed_at") val completedAt: Long = 0
)