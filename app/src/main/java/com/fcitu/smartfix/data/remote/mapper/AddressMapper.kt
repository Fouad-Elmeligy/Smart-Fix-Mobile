package com.fcitu.smartfix.data.remote.mapper

import com.fcitu.smartfix.data.remote.firebase.dto.AddressDto
import com.fcitu.smartfix.data.remote.firebase.dto.LocationDto
import com.fcitu.smartfix.domain.entity.Address


fun AddressDto.toEntity(): Address {
    return Address(
        fullAddress = fullAddress,
        location = location?.let { Address.Location(it.latitude, it.longitude) },
        floor = floor,
        apartmentNo = apartmentNo,
        label = label
    )
}

fun Address.toDto(): AddressDto {
    return AddressDto(
        fullAddress = fullAddress,
        location = location?.let { LocationDto(it.latitude, it.longitude) },
        floor = floor,
        apartmentNo = apartmentNo,
        label = label
    )
}