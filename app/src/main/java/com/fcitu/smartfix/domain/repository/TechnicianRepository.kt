package com.fcitu.smartfix.domain.repository

import com.fcitu.smartfix.domain.entity.Address
import com.fcitu.smartfix.domain.entity.Technician
import com.fcitu.smartfix.domain.model.ServiceCategory
import kotlinx.coroutines.flow.Flow

interface TechnicianRepository {
    suspend fun getMyProfile(): Technician
    suspend fun getById(id: String): Technician?
    fun observeById(id: String): Flow<Technician?>
    fun observeByCategory(category: ServiceCategory): Flow<List<Technician>>
    fun observeAvailableByCategory(category: ServiceCategory): Flow<List<Technician>>
    suspend fun search(category: ServiceCategory?, minRating: Float?, limit: Int, startAfterId: String?): List<Technician>
    suspend fun update(updates: Map<String, Any>)
    suspend fun updateAvailability(isAvailable: Boolean): Boolean
    suspend fun updateLocation(lat: Double, lng: Double)
    suspend fun updateAvatar(localPath: String?)
    suspend fun updateFcmToken(token: String?)
    /// claude









}