package com.fcitu.smartfix.data.remote.firebase.dto

import com.google.firebase.firestore.PropertyName

data class OrderDto(

    @get:PropertyName("id")
    @set:PropertyName("id")
    var id: String = "",

    @get:PropertyName("customer")
    @set:PropertyName("customer")
    var customer: UserInfoDto = UserInfoDto(),

    @get:PropertyName("technician")
    @set:PropertyName("technician")
    var technician: TechnicianInfoDto = TechnicianInfoDto(),

    @get:PropertyName("details")
    @set:PropertyName("details")
    var details: OrderDetailsDto = OrderDetailsDto(),

    @get:PropertyName("repair_photos")
    @set:PropertyName("repair_photos")
    var repairPhotos: RepairPhotosDto = RepairPhotosDto(),

    @get:PropertyName("status")
    @set:PropertyName("status")
    var status: String = "PENDING_ASSIGNMENT",

    @get:PropertyName("timeline")
    @set:PropertyName("timeline")
    var timeline: OrderTimelineDto = OrderTimelineDto(),

    @get:PropertyName("cancel_reason")
    @set:PropertyName("cancel_reason")
    var cancelReason: String? = null
)

data class UserInfoDto(

    @get:PropertyName("id")
    @set:PropertyName("id")
    var id: String = "",

    @get:PropertyName("name")
    @set:PropertyName("name")
    var name: String = "",

    @get:PropertyName("phone")
    @set:PropertyName("phone")
    var phone: String = "",

    @get:PropertyName("photo_profile_local_path")
    @set:PropertyName("photo_profile_local_path")
    var photoProfileLocalPhat: String = ""
)

data class TechnicianInfoDto(

    @get:PropertyName("id")
    @set:PropertyName("id")
    var id: String = "",

    @get:PropertyName("name")
    @set:PropertyName("name")
    var name: String = "",

    @get:PropertyName("phone")
    @set:PropertyName("phone")
    var phone: String = "",

    @get:PropertyName("photo_profile_local_phat")
    @set:PropertyName("photo_profile_local_phat")
    var photoProfileLocalPhat: String = "",

    @get:PropertyName("rating")
    @set:PropertyName("rating")
    var rating: Double = 0.0,

    @get:PropertyName("review_count")
    @set:PropertyName("review_count")
    var reviewCount: Int = 0
)

data class OrderDetailsDto(

    @get:PropertyName("service_category")
    @set:PropertyName("service_category")
    var serviceCategory: String = "ELECTRICITY",

    @get:PropertyName("title")
    @set:PropertyName("title")
    var title: String = "",

    @get:PropertyName("description")
    @set:PropertyName("description")
    var description: String = "",

    @get:PropertyName("problem_photo_local_paths")
    @set:PropertyName("problem_photo_local_paths")
    var problemPhotoLocalPaths: List<String> = emptyList(),

    @get:PropertyName("address")
    @set:PropertyName("address")
    var address: AddressDto = AddressDto(),

    @get:PropertyName("additional_notes")
    @set:PropertyName("additional_notes")
    var additionalNotes: String = ""
)

data class RepairPhotosDto(

    @get:PropertyName("before_repair_local_paths")
    @set:PropertyName("before_repair_local_paths")
    var beforeRepairLocalPaths: List<String> = emptyList(),

    @get:PropertyName("after_repair_local_paths")
    @set:PropertyName("after_repair_local_paths")
    var afterRepairLocalPaths: List<String> = emptyList()
)

data class OrderTimelineDto(

    @get:PropertyName("created_at")
    @set:PropertyName("created_at")
    var createdAt: Long = 0,

    @get:PropertyName("accepted_at")
    @set:PropertyName("accepted_at")
    var acceptedAt: Long = 0,

    @get:PropertyName("on_way_at")
    @set:PropertyName("on_way_at")
    var onWayAt: Long = 0,

    @get:PropertyName("arrived_at")
    @set:PropertyName("arrived_at")
    var arrivedAt: Long = 0,

    @get:PropertyName("started_at")
    @set:PropertyName("started_at")
    var startedAt: Long = 0,

    @get:PropertyName("completed_at")
    @set:PropertyName("completed_at")
    var completedAt: Long = 0
)
