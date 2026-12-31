package com.fcitu.smartfix.data.repository

import com.fcitu.smartfix.data.remote.firebase.dto.OrderDto
import com.fcitu.smartfix.data.remote.firebase.dto.TechnicianDto
import com.fcitu.smartfix.data.remote.firebase.mapper.mapFirebaseException
import com.fcitu.smartfix.data.remote.mapper.toDto
import com.fcitu.smartfix.data.remote.mapper.toEntity
import com.fcitu.smartfix.domain.entity.Order
import com.fcitu.smartfix.domain.exception.BadRequestException
import com.fcitu.smartfix.domain.exception.InvalidRequestException
import com.fcitu.smartfix.domain.exception.NotFoundException
import com.fcitu.smartfix.domain.exception.SessionExpiredException
import com.fcitu.smartfix.domain.exception.SmartFixException
import com.fcitu.smartfix.domain.model.OrderStatus
import com.fcitu.smartfix.domain.model.ServiceCategory
import com.fcitu.smartfix.domain.repository.OrderRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.Transaction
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
    private val techniciansCollection get() = db.collection("technicians")

    // Statuses that mean the signed-in technician owns the job right now.
    private val activeOrderStatuses = listOf(
        OrderStatus.ASSIGNED,
        OrderStatus.ON_WAY,
        OrderStatus.ARRIVED,
        OrderStatus.IN_PROGRESS,
    )

    // Strict stage machine for the active-job flow: the app may only move one
    // step forward, and CANCELLED is reachable from every active stage. The
    // guard lives in updateStatus() inside a transaction, so a racing caller
    // (customer cancel vs technician complete) cannot double-move a status.
    private val allowedStatusTransitions = mapOf(
        OrderStatus.ASSIGNED to listOf(OrderStatus.ON_WAY, OrderStatus.CANCELLED),
        OrderStatus.ON_WAY to listOf(OrderStatus.ARRIVED, OrderStatus.CANCELLED),
        OrderStatus.ARRIVED to listOf(OrderStatus.IN_PROGRESS, OrderStatus.CANCELLED),
        OrderStatus.IN_PROGRESS to listOf(OrderStatus.COMPLETED, OrderStatus.CANCELLED),
    )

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

    // Equality on technician.id only — no composite index needed.
    override suspend fun getTechnicianOrders(): List<Order> {
        val uid = currentTechnicianId()
        val snap = try {
            ordersCollection
                .whereEqualTo("technician.id", uid)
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

    override suspend fun getOrderDetails(orderId: String): Order =
        getById(orderId) ?: throw NotFoundException("Order $orderId not found")

    /**
     * Direct dispatch accept — one atomic transaction:
     * - the order must still be PENDING_CONFIRMATION (not timed out, not
     *   already taken) and must be addressed to this technician
     * - order -> ASSIGNED with timeline.accepted_at
     * - technician -> is_available=false, is_on_job=true (one job at a time)
     *
     * Concurrent accepts (two devices, or a client racing the server
     * timeout) are safe: the first transaction wins, later ones fail the
     * status check and surface a clear error.
     */
    override suspend fun acceptOrder(orderId: String) {
        val uid = currentTechnicianId()
        val orderRef = ordersCollection.document(orderId)
        val technicianRef = techniciansCollection.document(uid)
        try {
            db.runTransaction(Transaction.Function<Void> { tx ->
                val snap = tx.get(orderRef)
                if (!snap.exists()) {
                    throw NotFoundException("Order $orderId not found")
                }
                val status = snap.getString("status")
                val assignedTechId = snap.getString("technician.id")
                val alreadyAcceptedByMe = status == OrderStatus.ASSIGNED.name && assignedTechId == uid
                if (!alreadyAcceptedByMe) {
                    if (status != OrderStatus.PENDING_CONFIRMATION.name ||
                        (assignedTechId != null && assignedTechId != uid)
                    ) {
                        throw InvalidRequestException("This order is no longer waiting for your confirmation")
                    }
                    val now = System.currentTimeMillis()
                    tx.update(
                        orderRef,
                        mapOf(
                            "status" to OrderStatus.ASSIGNED.name,
                            "timeline.accepted_at" to now,
                            "updated_at" to now,
                        ),
                    )
                    tx.update(
                        technicianRef,
                        mapOf(
                            "is_available" to false,
                            "is_on_job" to true,
                            "updated_at" to now,
                        ),
                    )
                }
                null
            }).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SmartFixException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    /**
     * Decline (manual or via the client 2-minute timer): the order goes back
     * to PENDING_ASSIGNMENT so the customer can pick another technician from
     * the SAME order, and the declining technician is recorded in
     * declined_technician_ids so the customer's list can exclude them.
     *
     * Safe no-op when the order already moved on (another technician accepted
     * it, the server timeout fired first, ...).
     */
    override suspend fun declineOrder(orderId: String) {
        val uid = currentTechnicianId()
        val orderRef = ordersCollection.document(orderId)
        try {
            db.runTransaction(Transaction.Function<Void> { tx ->
                val snap = tx.get(orderRef)
                if (snap.exists() &&
                    snap.getString("status") == OrderStatus.PENDING_CONFIRMATION.name
                ) {
                    val now = System.currentTimeMillis()
                    tx.update(
                        orderRef,
                        mapOf(
                            "status" to OrderStatus.PENDING_ASSIGNMENT.name,
                            "technician" to emptyMap<String, Any>(),
                            "declined_technician_ids" to FieldValue.arrayUnion(uid),
                            "timeline.pending_confirmation_at" to FieldValue.delete(),
                            "timeline.accepted_at" to FieldValue.delete(),
                            "updated_at" to now,
                        ),
                    )
                }
                null
            }).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SmartFixException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    override suspend fun getTechnicianActiveOrder(): Order? {
        val uid = currentTechnicianId()
        val snap = try {
            ordersCollection
                .whereEqualTo("technician.id", uid)
                .limit(100)
                .get()
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        return snap.documents.mapNotNull { it.toObject<OrderDto>()?.toEntity() }
            .filter { it.status in activeOrderStatuses }
            .maxByOrNull { it.timeline.createdAt ?: 0L }
    }

    /**
     * Thin wrapper kept for interface compatibility: it runs through the same
     * guarded stage machine and technician release as [updateStatus], with no
     * cancel reason.
     */
    override suspend fun updateOrderStatus(
        orderId: String,
        status: OrderStatus
    ) {
        updateStatus(orderId, status, null)
    }

    /**
     * Appends a batch of before-repair photo local paths to the order in one
     * write (arrayUnion ignores duplicates). Until Firebase Storage is wired
     * in, photos follow the existing local-path storage pattern.
     */
    override suspend fun uploadBeforeRepairPhotos(
        orderId: String,
        photos: List<String>
    ) {
        if (photos.isEmpty()) return
        try {
            ordersCollection.document(orderId)
                .update(
                    "repair_photos.before_repair_local_paths",
                    FieldValue.arrayUnion(*photos.toTypedArray()),
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    /**
     * Appends a batch of after-repair photo local paths to the order in one
     * write (arrayUnion ignores duplicates). Until Firebase Storage is wired
     * in, photos follow the existing local-path storage pattern.
     */
    override suspend fun uploadAfterRepairPhotos(
        orderId: String,
        photos: List<String>
    ) {
        if (photos.isEmpty()) return
        try {
            ordersCollection.document(orderId)
                .update(
                    "repair_photos.after_repair_local_paths",
                    FieldValue.arrayUnion(*photos.toTypedArray()),
                )
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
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

    // Equality-only filters (technician.id + status) — no composite index
    // needed; created_at sorting runs in memory. The order leaves the query
    // result on ANY status change (accepted / declined / timed out) because
    // the status moves or the technician snapshot is cleared — the server
    // list is the single source of truth for what is still pending.
    override fun observeByTechnician(
        technicianId: String,
        status: OrderStatus?
    ): Flow<List<Order>> = callbackFlow {
        val reg = ordersCollection
            .whereEqualTo("technician.id", technicianId)
            .whereEqualTo("status", status?.name)
            .limit(100)
            .addSnapshotListener { snap, error ->
                if (error != null) {
                    close(error); return@addSnapshotListener
                }
                val list = snap?.documents
                    ?.mapNotNull { doc -> doc.toObject<OrderDto>()?.toEntity() }
                    ?.sortedByDescending { it.timeline.createdAt ?: 0L }
                    ?: emptyList()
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

    /**
     * Moves an active order one step forward through the strict stage machine:
     * ASSIGNED -> ON_WAY -> ARRIVED -> IN_PROGRESS -> COMPLETED, with
     * CANCELLED reachable from every active stage. Anything else throws.
     *
     * Runs in a transaction so two racing callers (customer cancel vs
     * technician complete) cannot both pass validation. On COMPLETED or
     * CANCELLED the technician document is released in the SAME atomic write:
     * is_on_job=false, is_available=true — the reset that was missing and
     * kept technicians permanently busy after their first job.
     */
    override suspend fun updateStatus(
        orderId: String,
        status: OrderStatus,
        cancelReason: String?
    ) {
        val orderRef = ordersCollection.document(orderId)
        try {
            db.runTransaction(Transaction.Function<Void> { tx ->
                val snap = tx.get(orderRef)
                if (!snap.exists()) {
                    throw NotFoundException("Order $orderId not found")
                }
                val current = snap.getString("status")
                    ?.let { name -> OrderStatus.entries.firstOrNull { it.name == name } }
                if (current == null || current !in allowedStatusTransitions) {
                    throw InvalidRequestException("This order cannot move from its current state")
                }
                if (status !in (allowedStatusTransitions[current] ?: emptyList())) {
                    throw InvalidRequestException(
                        "Cannot move the order from ${current.name} to ${status.name}"
                    )
                }
                val now = System.currentTimeMillis()
                val updates = mutableMapOf<String, Any>(
                    "status" to status.name,
                    "updated_at" to now,
                )
                when (status) {
                    OrderStatus.ON_WAY -> updates["timeline.on_way_at"] = now
                    OrderStatus.ARRIVED -> updates["timeline.arrived_at"] = now
                    OrderStatus.IN_PROGRESS -> updates["timeline.started_at"] = now
                    OrderStatus.COMPLETED -> updates["timeline.completed_at"] = now
                    OrderStatus.CANCELLED -> {
                        if (cancelReason != null) updates["cancel_reason"] = cancelReason
                    }

                    else -> {}
                }
                tx.update(orderRef, updates)
                val technicianId = snap.getString("technician.id")
                if (technicianId != null &&
                    (status == OrderStatus.COMPLETED || status == OrderStatus.CANCELLED)
                ) {
                    tx.update(
                        techniciansCollection.document(technicianId),
                        mapOf(
                            "is_available" to true,
                            "is_on_job" to false,
                            "updated_at" to now,
                        ),
                    )
                }
                null
            }).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SmartFixException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    /**
     * Customer picked a technician: the order moves to PENDING_CONFIRMATION
     * (NOT ASSIGNED) so the technician gets the 2-minute accept/decline
     * window. Writes a full technician snapshot so the order and the
     * customer's history stay readable, plus timeline.pending_confirmation_at
     * which the server-side Cloud Function uses as the authoritative timeout
     * source.
     *
     * Guard inside the transaction: the customer cannot re-pick a technician
     * who already declined this order — declined_technician_ids is checked
     * server-side, not only in the (possibly stale) customer UI. This closes
     * the back door through which a declined card could reappear on the
     * technician's home screen.
     */
    override suspend fun assignTechnician(
        orderId: String,
        technicianId: String,
        technicianName: String
    ) {
        val orderRef = ordersCollection.document(orderId)
        val technicianDoc = try {
            techniciansCollection.document(technicianId).get().await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
        if (!technicianDoc.exists()) {
            throw NotFoundException("Technician $technicianId not found")
        }
        val tech = technicianDoc.toObject<TechnicianDto>()
            ?: throw BadRequestException("Cannot parse the technician document")
        if (!tech.isAvailable || tech.isOnJob) {
            throw InvalidRequestException("This technician is not available right now")
        }
        val snapshotName = technicianName.ifBlank {
            "${tech.firstName} ${tech.lastName}".trim()
        }
        // Keys must match TechnicianInfoDto's @PropertyName mapping exactly.
        val technicianSnapshot = mapOf(
            "id" to tech.id,
            "name" to snapshotName,
            "phone" to tech.phoneNumber,
            "photo_profile_local_phat" to (tech.profilePhotoLocalPath ?: ""),
            "rating" to tech.averageRating.toDouble(),
            "review_count" to tech.reviewCount,
        )
        try {
            db.runTransaction(Transaction.Function<Void> { tx ->
                val snap = tx.get(orderRef)
                if (!snap.exists()) {
                    throw NotFoundException("Order $orderId not found")
                }
                if (snap.getString("status") != OrderStatus.PENDING_ASSIGNMENT.name) {
                    throw InvalidRequestException("This order is no longer waiting for a technician")
                }
                val declinedIds = snap.get("declined_technician_ids") as? List<*>
                if (declinedIds != null && technicianId in declinedIds) {
                    throw InvalidRequestException("This technician is no longer available for this order")
                }
                val now = System.currentTimeMillis()
                tx.update(
                    orderRef,
                    mapOf(
                        "technician" to technicianSnapshot,
                        "status" to OrderStatus.PENDING_CONFIRMATION.name,
                        "timeline.pending_confirmation_at" to now,
                        "updated_at" to now,
                    ),
                )
                null
            }).await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: SmartFixException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    override suspend fun appendBeforeRepairPhoto(
        orderId: String,
        imageLocalId: String
    ) {
        try {
            ordersCollection.document(orderId)
                .update("repair_photos.before_repair_local_paths", FieldValue.arrayUnion(imageLocalId))
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    override suspend fun appendAfterRepairPhoto(
        orderId: String,
        imageLocalId: String
    ) {
        try {
            ordersCollection.document(orderId)
                .update("repair_photos.after_repair_local_paths", FieldValue.arrayUnion(imageLocalId))
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    override suspend fun appendProblemPhoto(orderId: String, imageLocalId: String) {
        try {
            ordersCollection.document(orderId)
                .update("details.problem_photo_local_paths", FieldValue.arrayUnion(imageLocalId))
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    override suspend fun removePhoto(
        orderId: String,
        imageLocalId: String,
        isBefore: Boolean
    ) {
        val field = if (isBefore) "repair_photos.before_repair_local_paths"
        else "repair_photos.after_repair_local_paths"
        try {
            ordersCollection.document(orderId)
                .update(field, FieldValue.arrayRemove(imageLocalId))
                .await()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            throw mapFirebaseException(e)
        }
    }

    private fun currentTechnicianId(): String =
        auth.currentUser?.uid ?: throw SessionExpiredException()
}
