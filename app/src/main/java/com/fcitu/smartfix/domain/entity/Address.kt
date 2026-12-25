package com.fcitu.smartfix.domain.entity

data class Address(
    val fullAddress: String = "",
    val location: Location? = null,
    val floor: String = "",
    val apartmentNo: String = "",
    val label: String = "home"
) {
    data class Location(
        val latitude: Double = 0.0,
        val longitude: Double = 0.0
    )
}