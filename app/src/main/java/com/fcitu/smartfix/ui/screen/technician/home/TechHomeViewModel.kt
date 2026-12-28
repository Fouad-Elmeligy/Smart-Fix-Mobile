package com.fcitu.smartfix.ui.screen.technician.home

import androidx.lifecycle.viewModelScope
import com.fcitu.smartfix.domain.entity.Order
import com.fcitu.smartfix.domain.model.OrderStatus
import com.fcitu.smartfix.domain.repository.OrderRepository
import com.fcitu.smartfix.domain.repository.TechnicianRepository
import com.fcitu.smartfix.ui.shared.BaseViewModel
import com.fcitu.smartfix.ui.utils.InternetConnectionAvailability
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class TechHomeViewModel(
    private val technicianRepository: TechnicianRepository,
    private val orderRepository: OrderRepository,
    private val networkConnection: InternetConnectionAvailability,
) : BaseViewModel<TechHomeUiState, TechHomeUiEffect>(TechHomeUiState()),
    TechHomeInteractionListener {

    private var ordersObserverJob: Job? = null
    private var profileLoadJob: Job? = null
    private var profileLoaded = false

    // Ids from the latest server emission — used to tell "the decline failed,
    // the order is still pending" apart from "the order left the server".
    private var lastServerOrderIds: Set<String> = emptySet()

    init {
        loadTechnicianInfo()
    }

    fun onResumed() {
        if (!networkConnection.isNetworkAvailable()) {
            updateState { it.copy(hasNetworkConnection = false) }
            return
        }
        updateState { it.copy(hasNetworkConnection = true) }
        if (!profileLoaded) {
            loadTechnicianInfo()
        } else {
            // Restart a dead orders observer (e.g. after a transient error)
            // without reloading the profile.
            syncObserving()
        }
    }

    // ─── Network ──────────────────────────────────────────────────────

    private fun requireNetwork(action: () -> Unit) {
        if (!networkConnection.isNetworkAvailable()) {
            updateState { it.copy(hasNetworkConnection = false) }
            emitEffect(TechHomeUiEffect.ShowError("No Internet Connection"))
            return
        }
        updateState { it.copy(hasNetworkConnection = true) }
        action()
    }

    // ─── Technician Info ──────────────────────────────────────────────

    private fun loadTechnicianInfo() = requireNetwork {
        if (profileLoadJob?.isActive == true) return@requireNetwork
        profileLoadJob = tryToExecute(
            onStart = { updateState { it.copy(isLoadingTechnicianInfo = true, error = null) } },
            execute = { technicianRepository.getMyProfile() },
            onSuccess = { technician ->
                profileLoaded = true
                updateState {
                    it.copy(
                        technician = technician,
                        isAvailable = technician.isAvailable,
                        isOnJob = technician.isOnJob,
                        canToggleAvailability = !technician.isOnJob,
                        isLoadingTechnicianInfo = false,
                    )
                }
                syncObserving()
                if (technician.isOnJob) loadActiveJob()
            },
            onError = { error ->
                updateState { it.copy(isLoadingTechnicianInfo = false, error = error.message) }
                emitEffect(TechHomeUiEffect.ShowError(error.message ?: "Failed to load your profile"))
            }
        )
    }

    // ─── Incoming Orders (Direct Dispatch) ────────────────────────────
    // The customer picks ONE technician; the order then sits in
    // PENDING_CONFIRMATION carrying that technician's id. This screen
    // listens to exactly those orders — there is no broadcast to every
    // technician of the category. Any status change (accepted / declined /
    // timed out) removes the order from the query result, so the server
    // list is the source of truth for what is still pending — the
    // "rejected order reappears" bug is impossible by construction.

    private fun syncObserving() {
        val shouldObserve = state.value.isAvailable && !state.value.isOnJob
        if (shouldObserve) startObservingOrders() else stopObservingOrders()
    }

    private fun startObservingOrders() {
        val technician = state.value.technician ?: return
        if (ordersObserverJob?.isActive == true) return

        ordersObserverJob = tryToCollect(
            collect = {
                orderRepository.observeByTechnician(
                    technicianId = technician.user.id,
                    status = OrderStatus.PENDING_CONFIRMATION,
                )
            },
            onCollect = { incomingOrders -> reconcileIncomingOrders(incomingOrders) },
            onError = { error ->
                updateState { it.copy(error = error.message) }
                emitEffect(TechHomeUiEffect.ShowError(error.message ?: "Failed to load new orders"))
            }
        )
    }

    private fun stopObservingOrders() {
        ordersObserverJob?.cancel()
        ordersObserverJob = null
    }

    private fun reconcileIncomingOrders(incomingOrders: List<Order>) {
        var vanishedIds: Set<String> = emptySet()
        updateState { current ->
            val serverIds = incomingOrders.map { it.id }.toSet()
            val animatingOut = current.pendingOrders.filter { it.id in current.rejectedOrderIds }
            // Orders the UI still shows but the server no longer lists were
            // resolved elsewhere (server timeout / accepted somewhere else) —
            // they go through the same exit animation as a manual reject.
            vanishedIds = current.pendingOrders
                .filter { it.id !in serverIds && it.id !in current.rejectedOrderIds }
                .map { it.id }
                .toSet()
            current.copy(
                pendingOrders = (incomingOrders + animatingOut).distinctBy { it.id },
                rejectedOrderIds = current.rejectedOrderIds + vanishedIds,
            )
        }
        lastServerOrderIds = incomingOrders.map { it.id }.toSet()
        if (vanishedIds.isNotEmpty()) scheduleRejectedCleanup(vanishedIds)
    }

    private fun scheduleRejectedCleanup(orderIds: Set<String>) {
        viewModelScope.launch {
            delay(EXIT_ANIMATION_MS)
            // Orders still pending on the server (the decline failed) become
            // visible again for a retry; the rest leave the list for good.
            val gone = orderIds - lastServerOrderIds
            updateState { current ->
                current.copy(
                    pendingOrders = current.pendingOrders.filter { it.id !in gone },
                    rejectedOrderIds = current.rejectedOrderIds - orderIds,
                )
            }
        }
    }

    // ─── Availability Toggle ──────────────────────────────────────

    override fun onToggleAvailability(isAvailable: Boolean) {
        if (isAvailable && state.value.isOnJob) {
            emitEffect(TechHomeUiEffect.ShowToast("Complete your current job first"))
            return
        }
        if (!isAvailable && state.value.pendingOrders.isNotEmpty()) {
            autoDeclinePendingAndGoOffline()
            return
        }
        toggleAvailabilityOnServer(isAvailable)
    }

    private fun toggleAvailabilityOnServer(isAvailable: Boolean) {
        tryToExecute(
            onStart = { updateState { it.copy(isTogglingAvailability = true) } },
            execute = { technicianRepository.updateAvailability(isAvailable) },
            onSuccess = { newStatus ->
                updateState { it.copy(isAvailable = newStatus, isTogglingAvailability = false) }
                syncObserving()
            },
            onError = { error ->
                // Revert the optimistic flip; syncObserving() restarts the
                // orders observer for the state that is actually true.
                updateState { it.copy(isAvailable = !isAvailable, isTogglingAvailability = false) }
                syncObserving()
                emitEffect(TechHomeUiEffect.ShowError(error.message ?: "Failed to update status"))
            }
        )
    }

    /**
     * Going offline while orders are still waiting on this technician: every
     * pending order is declined on the server (customers are released to pick
     * someone else), the cards play their exit animation, and only then the
     * availability switch is committed.
     */
    private fun autoDeclinePendingAndGoOffline() {
        val pendingIds = state.value.pendingOrders.map { it.id }.toSet()
        updateState {
            it.copy(
                isAvailable = false,
                isTogglingAvailability = true,
                rejectedOrderIds = it.rejectedOrderIds + pendingIds,
            )
        }
        stopObservingOrders()
        declineOrdersInBackground(pendingIds)
        viewModelScope.launch {
            delay(EXIT_ANIMATION_MS)
            updateState {
                it.copy(
                    pendingOrders = it.pendingOrders.filter { o -> o.id !in pendingIds },
                    rejectedOrderIds = it.rejectedOrderIds - pendingIds,
                )
            }
            toggleAvailabilityOnServer(isAvailable = false)
        }
    }

    private fun declineOrdersInBackground(orderIds: Set<String>) {
        if (orderIds.isEmpty()) return
        viewModelScope.launch {
            orderIds.forEach { id ->
                runCatching { orderRepository.declineOrder(id) }
            }
        }
    }

    // ─── Accept Order ──────────────────────────────────────────────

    override fun onAcceptOrder(orderId: String) = requireNetwork {
        tryToExecute(
            execute = {
                orderRepository.acceptOrder(orderId)
                resolveOrder(orderId)
            },
            onSuccess = { acceptedOrder -> handleOrderAccepted(orderId, acceptedOrder) },
            onError = { error ->
                emitEffect(TechHomeUiEffect.ShowError(error.message ?: "Failed to accept the order"))
            },
        )
    }

    private suspend fun resolveOrder(orderId: String): Order? =
        state.value.pendingOrders.find { it.id == orderId }
            ?: orderRepository.getById(orderId)

    /**
     * After a successful acceptOrder() the server already flipped the order
     * to ASSIGNED and the technician to is_on_job. The accepted card shows
     * "Accepted ✓" while the concurrent ones play their exit animation, then
     * the screen hands over to the order details.
     */
    private fun handleOrderAccepted(acceptedId: String, acceptedOrder: Order?) {
        val otherOrderIds = state.value.pendingOrders
            .filter { it.id != acceptedId }
            .map { it.id }
            .toSet()

        updateState {
            it.copy(
                acceptedOrder = acceptedOrder,
                acceptedOrderId = acceptedId,
                isAvailable = false,
                canToggleAvailability = false,
                rejectedOrderIds = it.rejectedOrderIds + otherOrderIds,
            )
        }
        stopObservingOrders()
        declineOrdersInBackground(otherOrderIds)
        viewModelScope.launch {
            delay(EXIT_ANIMATION_MS)
            updateState {
                it.copy(
                    pendingOrders = emptyList(),
                    rejectedOrderIds = emptySet(),
                    acceptedOrderId = null,
                    isOnJob = true,
                )
            }
            emitEffect(TechHomeUiEffect.NavigateToActiveJob(acceptedId))
        }
    }

    // ─── Reject / Timeout ──────────────────────────────────────────
    // Both paths do the same thing: the order goes back to
    // PENDING_ASSIGNMENT on the server so the customer can pick another
    // technician from the SAME order, and the card plays its exit animation.

    override fun onRejectOrder(orderId: String) = rejectOrder(orderId)

    override fun onOrderTimeout(orderId: String) = rejectOrder(orderId)

    private fun rejectOrder(orderId: String) = requireNetwork {
        updateState { it.copy(rejectedOrderIds = it.rejectedOrderIds + orderId) }
        tryToExecute(
            execute = { orderRepository.declineOrder(orderId) },
            onSuccess = { scheduleRejectedCleanup(setOf(orderId)) },
            onError = { error ->
                // Release the optimistic hide: if the order is still pending
                // on the server it comes back on the next emission.
                updateState { it.copy(rejectedOrderIds = it.rejectedOrderIds - orderId) }
                emitEffect(TechHomeUiEffect.ShowError(error.message ?: "Failed to decline the order"))
            },
        )
    }

    // ─── Active Job ────────────────────────────────────────────────

    private fun loadActiveJob() {
        tryToExecute(
            onStart = { updateState { it.copy(isLoadingActiveOrder = true) } },
            execute = { orderRepository.getTechnicianActiveOrder() },
            onSuccess = { order ->
                updateState {
                    it.copy(
                        acceptedOrder = order,
                        acceptedOrderId = order?.id,
                        isLoadingActiveOrder = false,
                    )
                }
                if (order == null && state.value.isOnJob) {
                    emitEffect(TechHomeUiEffect.ShowError("Failed to load your active job details"))
                }
            },
            onError = { error ->
                updateState { it.copy(isLoadingActiveOrder = false) }
                emitEffect(TechHomeUiEffect.ShowError(error.message ?: "Failed to load your active job details"))
            }
        )
    }

    // ─── Order Details Sheet ───────────────────────────────────────

    override fun onViewOrderDetails(order: Order) = requireNetwork {
        updateState { it.copy(selectedOrderForSheet = order, isOrderDetailsVisible = true) }
    }

    override fun onDismissDetailsSheet() {
        updateState { it.copy(selectedOrderForSheet = null, isOrderDetailsVisible = false) }
    }

    // ─── Navigation & Misc ─────────────────────────────────────────

    override fun onNotificationClicked() = requireNetwork {
        emitEffect(TechHomeUiEffect.NavigateToNotifications)
    }

    override fun onContinueActiveJob() = requireNetwork {
        val orderId = state.value.acceptedOrder?.id ?: state.value.acceptedOrderId
        if (orderId != null) emitEffect(TechHomeUiEffect.NavigateToActiveJob(orderId))
    }

    override fun onTryAgainClicked() = requireNetwork {
        loadTechnicianInfo()
    }

    companion object {
        // Matches the exit animation in NewOrdersSection (1s fade + 0.3s slide).
        private const val EXIT_ANIMATION_MS = 1_500L
    }
}
