package com.fcitu.smartfix.data.repository

import com.fcitu.smartfix.data.remote.firebase.dto.OrderDto
import com.fcitu.smartfix.data.remote.firebase.mapper.mapFirebaseException
import com.fcitu.smartfix.data.remote.mapper.toDto
import com.fcitu.smartfix.data.remote.mapper.toEntity
import com.fcitu.smartfix.domain.entity.Order
import com.fcitu.smartfix.domain.exception.SessionExpiredException
import com.fcitu.smartfix.domain.model.OrderStatus
import com.fcitu.smartfix.domain.model.ServiceCategory
import com.fcitu.smartfix.domain.repository.OrderRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.toObject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class OrderRepositoryImpl(
    private val auth: FirebaseAuth,
    private val db: FirebaseFirestore,
) : OrderRepository {
    private val ordersCollection get() = db.collection("orders")

    override suspend fun getCustomerOrders(): List<Order> {
        val uid = currentCustomerId() ?: throw SessionExpiredException()
        val snap = try {
            ordersCollection
                .whereEqualTo("customer.id", uid)
                .limit(100)
                .get()
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        return snap.documents.mapNotNull { it.toObject<OrderDto>()?.toEntity() }
            .sortedByDescending { it.timeline.createdAt ?: 0L }
    }

    // Equality filters only (customer.id + status IN) — no composite index required.
    // Sorting by created_at is done in memory to avoid needing a composite index.
    override suspend fun getOrdersByStatuses(statuses: List<OrderStatus>): List<Order> {
        if (statuses.isEmpty()) return emptyList()
        val uid = currentCustomerId() ?: throw SessionExpiredException()
        val snap = try {
            ordersCollection
                .whereEqualTo("customer.id", uid)
                .whereIn("status", statuses.map { it.name })
                .get()
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        return snap.documents.mapNotNull { it.toObject<OrderDto>()?.toEntity() }
            .sortedByDescending { it.timeline.createdAt ?: 0L }
    }

    override suspend fun getActivePendingOrder(): Order? {
        val uid = currentCustomerId() ?: throw SessionExpiredException()
        val snap = try {
            ordersCollection
                .whereEqualTo("customer.id", uid)
                .whereIn(
                    "status",
                    listOf(
                        OrderStatus.PENDING_ASSIGNMENT.name,
                        OrderStatus.PENDING_CONFIRMATION.name
                    )
                )
                .limit(1)
                .get()
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        return snap.documents.firstOrNull()?.toObject<OrderDto>()?.toEntity()
    }

    private fun currentCustomerId(): String? = auth.currentUser?.uid

    override suspend fun getTechnicianOrders(): List<Order> {
        TODO("Not yet implemented")
    }

    override suspend fun getOrderDetails(orderId: String): Order {
        TODO("Not yet implemented")
    }

    override suspend fun acceptOrder(orderId: String) {
        TODO("Not yet implemented")
    }

    override suspend fun declineOrder(orderId: String) {
        TODO("Not yet implemented")
    }

    override fun observeAvailableOrders(): Flow<Order> {
        TODO("Not yet implemented")
    }

    override suspend fun getTechnicianActiveOrder(): Order? {
        TODO("Not yet implemented")
    }

    override suspend fun updateOrderStatus(
        orderId: String,
        status: OrderStatus
    ) {
        TODO("Not yet implemented")
    }

    override suspend fun uploadBeforeRepairPhotos(
        orderId: String,
        photos: List<String>
    ) {
        TODO("Not yet implemented")
    }

    override suspend fun uploadAfterRepairPhotos(
        orderId: String,
        photos: List<String>
    ) {
        TODO("Not yet implemented")
    }

    override suspend fun create(order: Order): String {
        val dto = order.toDto()
        val ref = ordersCollection.document()  // auto ID
        // created_at drives all in-memory sorting (no composite index needed),
        // so it must never be 0 on a freshly created order.
        val dtoWithTimestamps =
            if (dto.timeline.createdAt == 0L) {
                dto.copy(timeline = dto.timeline.copy(createdAt = System.currentTimeMillis()))
            } else {
                dto
            }
        val dtoWithId = dtoWithTimestamps.copy(id = ref.id)
        try {
            ref.set(dtoWithId).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        return ref.id
    }

    override suspend fun getById(id: String): Order? {
        val snap = try {
            ordersCollection.document(id).get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        if (!snap.exists()) return null
        val dto = snap.toObject<OrderDto>() ?: return null
        return dto.toEntity()
    }

    override fun observeById(id: String): Flow<Order?> = callbackFlow {
        val reg = ordersCollection.document(id).addSnapshotListener { snap, error ->
            if (error != null) {
                close(error); return@addSnapshotListener
            }
            if (snap == null || !snap.exists()) {
                trySend(null)
                return@addSnapshotListener
            }
            val dto = snap.toObject<OrderDto>()
            trySend(dto?.toEntity())
        }
        awaitClose { reg.remove() }
    }

    override fun observeByCustomer(
        customerId: String,
        status: OrderStatus?
    ): Flow<List<Order>> = callbackFlow {
        var query = ordersCollection.whereEqualTo("customer.id", customerId)
        if (status != null) query = query.whereEqualTo("status", status.name)
        query = query.orderBy("timeline.created_at", Query.Direction.DESCENDING)
        val reg = query.addSnapshotListener { snap, error ->
            if (error != null) {
                close(error); return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                doc.toObject<OrderDto>()?.toEntity()
            } ?: emptyList()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    override fun observeByTechnician(
        technicianId: String,
        status: OrderStatus?
    ): Flow<List<Order>> = callbackFlow {
        var query = ordersCollection.whereEqualTo("technician.id", technicianId)
        if (status != null) query = query.whereEqualTo("status", status.name)
        query = query.orderBy("timeline.created_at", Query.Direction.DESCENDING)
        val reg = query.addSnapshotListener { snap, error ->
            if (error != null) {
                close(error); return@addSnapshotListener
            }
            val list = snap?.documents?.mapNotNull { doc ->
                doc.toObject<OrderDto>()?.toEntity()
            } ?: emptyList()
            trySend(list)
        }
        awaitClose { reg.remove() }
    }

    override fun observePendingByCategory(category: ServiceCategory): Flow<List<Order>> =
        callbackFlow {
            val reg = ordersCollection
                .whereEqualTo("details.service_category", category.name)
                .whereIn(
                    "status",
                    listOf(
                        OrderStatus.PENDING_ASSIGNMENT.name,
                        OrderStatus.PENDING_CONFIRMATION.name
                    )
                )
                .orderBy("timeline.created_at", Query.Direction.DESCENDING)
                .limit(50)
                .addSnapshotListener { snap, error ->
                    if (error != null) {
                        close(error)
                        return@addSnapshotListener
                    }
                    val list = snap?.documents?.mapNotNull { doc ->
                        doc.toObject<OrderDto>()?.toEntity()
                    } ?: emptyList()
                    trySend(list)
                }
            awaitClose { reg.remove() }
        }

    override suspend fun updateStatus(
        orderId: String,
        status: OrderStatus,
        cancelReason: String?
    ) {
        val now = System.currentTimeMillis()
        val updates = mutableMapOf<String, Any>(
            "status" to status.name,
            "updated_at" to now
        )
// State machine: each status updates its own timeline field
        when (status) {
            OrderStatus.ASSIGNED -> updates["timeline.accepted_at"] = now
            OrderStatus.ON_WAY -> updates["timeline.on_way_at"] = now
            OrderStatus.ARRIVED -> updates["timeline.arrived_at"] = now
            OrderStatus.IN_PROGRESS -> updates["timeline.started_at"] = now
            OrderStatus.COMPLETED -> updates["timeline.completed_at"] = now
            OrderStatus.CANCELLED -> {
                if (cancelReason != null) updates["cancel_reason"] = cancelReason
            }

            else -> {}
        }
        ordersCollection.document(orderId).update(updates).await()
    }

    override suspend fun assignTechnician(
        orderId: String,
        technicianId: String,
        technicianName: String
    ) {
        val now = System.currentTimeMillis()
        ordersCollection.document(orderId).update(
            mapOf(
                "technician" to mapOf("id" to technicianId, "name" to technicianName),
                "status" to OrderStatus.ASSIGNED.name,
                "timeline.accepted_at" to now,
                "updated_at" to now
            )
        ).await()
    }

    override suspend fun appendBeforeRepairPhoto(
        orderId: String,
        imageLocalId: String
    ) {
        ordersCollection.document(orderId)
            .update("repair_photos.before_repair_local_paths", FieldValue.arrayUnion(imageLocalId))
            .await()
    }

    override suspend fun appendAfterRepairPhoto(
        orderId: String,
        imageLocalId: String
    ) {
        ordersCollection.document(orderId)
            .update("repair_photos.after_repair_local_paths", FieldValue.arrayUnion(imageLocalId))
            .await()
    }

    override suspend fun appendProblemPhoto(orderId: String, imageLocalId: String) {
        ordersCollection.document(orderId)
            .update("details.problem_photo_local_paths", FieldValue.arrayUnion(imageLocalId))
            .await()
    }

    override suspend fun removePhoto(
        orderId: String,
        imageLocalId: String,
        isBefore: Boolean
    ) {
        val field = if (isBefore) "repair_photos.before_repair_local_paths"
        else "repair_photos.after_repair_local_paths"
        ordersCollection.document(orderId)
            .update(field, FieldValue.arrayRemove(imageLocalId))
            .await()
    }


}
