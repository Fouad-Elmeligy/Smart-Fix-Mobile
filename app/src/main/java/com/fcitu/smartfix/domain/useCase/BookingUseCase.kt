package com.fcitu.smartfix.domain.useCase

import android.content.Context
import android.location.Geocoder
import android.net.Uri
import com.fcitu.smartfix.domain.entity.Address
import com.fcitu.smartfix.domain.entity.Order
import com.fcitu.smartfix.domain.exception.InvalidRequestException
import com.fcitu.smartfix.domain.exception.SmartFixException
import com.fcitu.smartfix.domain.model.OrderStatus
import com.fcitu.smartfix.domain.model.ServiceCategory
import com.fcitu.smartfix.domain.repository.CustomerRepository
import com.fcitu.smartfix.domain.repository.OrderRepository
import kotlinx.coroutines.CancellationException
import java.io.File
import java.util.Locale
import java.util.UUID

/**
 * Creates a customer booking order from the booking screen form.
 *
 * Flow: validate input -> resolve the customer profile -> persist the picked
 * problem photos locally (photo-picker grants are temporary) -> resolve the
 * address coordinates (GPS/map coordinates when available, geocoding the
 * typed address otherwise) -> create the order in Firestore.
 *
 * All Firebase/IO failures arrive already mapped to [SmartFixException]
 * subtypes by the repositories, so the UI can show them directly.
 */
class BookingUseCase(
    private val orderRepository: OrderRepository,
    private val customerRepository: CustomerRepository,
    private val context: Context,
) {
    suspend operator fun invoke(
        serviceCategory: String,
        shortTitle: String,
        detailedDescription: String,
        problemPhotos: List<Uri>,
        location: String,
        latitude: Double?,
        longitude: Double?,
        floor: String?,
        apartmentNo: String?,
        additionalNotes: String?
    ): Result<Unit> {
        if (shortTitle.isBlank()) {
            return Result.failure(InvalidRequestException("Please add a short title for the problem"))
        }
        if (detailedDescription.isBlank()) {
            return Result.failure(InvalidRequestException("Please describe the problem"))
        }
        if (location.isBlank()) {
            return Result.failure(InvalidRequestException("Please select your location"))
        }

        return try {
            val category = runCatching { ServiceCategory.valueOf(serviceCategory) }
                .getOrDefault(ServiceCategory.ELECTRICITY)

            val customer = customerRepository.getProfile()
            val photoPaths = savePhotos(problemPhotos)
            val address = buildAddress(location, latitude, longitude, floor, apartmentNo)

            val order = Order(
                id = "", // the repository assigns the auto Firestore document ID
                customer = Order.UserInfo(
                    id = customer.id,
                    name = customer.fullName,
                    phone = customer.phoneNumber,
                    photoProfileLocalPhat = customer.profilePhotoLocalPath ?: ""
                ),
                details = Order.OrderDetails(
                    serviceCategory = category,
                    title = shortTitle.trim(),
                    description = detailedDescription.trim(),
                    problemPhotoLocalPaths = photoPaths,
                    address = address,
                    additionalNotes = additionalNotes?.trim().orEmpty()
                ),
                status = OrderStatus.PENDING_ASSIGNMENT,
                timeline = Order.OrderTimeline(createdAt = System.currentTimeMillis())
            )

            orderRepository.create(order)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Copies the picked photo URIs into app-internal storage and returns the
     * local file paths. Photo-picker access grants are temporary, so the
     * bytes must be copied while the URIs are still readable.
     */
    private fun savePhotos(photos: List<Uri>): List<String> {
        if (photos.isEmpty()) return emptyList()
        val dir = File(context.filesDir, "problem_photos").apply { mkdirs() }
        val saved = mutableListOf<File>()
        return try {
            photos.map { uri ->
                val file = File(dir, "${System.currentTimeMillis()}_${UUID.randomUUID()}.jpg")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                }
                saved += file
                file.absolutePath
            }
        } catch (e: Exception) {
            // Don't leave half-saved files behind when a photo fails mid-batch.
            saved.forEach { it.delete() }
            throw SmartFixException("Couldn't save the selected photos, please try again")
        }
    }

    /**
     * Coordinates come from the map/GPS flow. When the user typed the address
     * manually, fall back to geocoding the text so orders still carry a
     * location; a failed geocode keeps the address without coordinates
     * instead of failing the whole booking.
     */
    private fun buildAddress(
        location: String,
        latitude: Double?,
        longitude: Double?,
        floor: String?,
        apartmentNo: String?
    ): Address = Address(
        fullAddress = location,
        location = latitude?.let { lat -> longitude?.let { lng -> Address.Location(lat, lng) } }
            ?: geocode(location),
        floor = floor.orEmpty(),
        apartmentNo = apartmentNo.orEmpty()
    )

    private fun geocode(address: String): Address.Location? = try {
        @Suppress("DEPRECATION")
        Geocoder(context, Locale.getDefault())
            .getFromLocationName(address, 1)
            ?.firstOrNull()
            ?.let { Address.Location(it.latitude, it.longitude) }
    } catch (e: Exception) {
        null
    }
}
