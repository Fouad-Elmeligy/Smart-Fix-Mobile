package com.fcitu.smartfix.ui.screen.technician.home

import androidx.lifecycle.viewModelScope
import com.fcitu.smartfix.domain.entity.Order
import com.fcitu.smartfix.domain.model.OrderStatus
import com.fcitu.smartfix.domain.repository.OrderRepository
import com.fcitu.smartfix.domain.repository.TechnicianRepository
import com.fcitu.smartfix.ui.shared.BaseViewModel
import com.fcitu.smartfix.ui.utils.InternetConnectionAvailability
import kotlinx.coroutines.Dispatchers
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
    private var lastServerOrderIds: Set<String> = emptySet()

    init {
        loadTechnicianInfo()
    }

    /**
     * Called by the screen on every lifecycle resume: refreshes the network
     * flag, loads the profile the first time, and on later resumes restarts
     * a dead orders observer without reloading the profile.
     */
    fun onResumed() {
        if (!networkConnection.isNetworkAvailable()) {
            updateState { it.copy(hasNetworkConnection = false) }
            return
        }
        updateState { it.copy(hasNetworkConnection = true) }
        if (!profileLoaded) {
            loadTechnicianInfo()
        } else {
            syncObserving()
        }
    }

    /**
     * Runs [action] only while the device is online; otherwise flags the
     * state, shows an error effect, and skips [action].
     */
    private fun requireNetwork(action: () -> Unit) {
        if (!networkConnection.isNetworkAvailable()) {
            updateState { it.copy(hasNetworkConnection = false) }
            emitEffect(TechHomeUiEffect.ShowError("No Internet Connection"))
            return
        }
        updateState { it.copy(hasNetworkConnection = true) }
        action()
    }

    /**
     * Loads the signed-in technician's profile once (deduplicated through
     * [profileLoadJob]), seeds the availability state from it, then starts
     * or stops the orders observer and fetches the active job when needed.
     */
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

    /**
     * Keeps the orders observer aligned with the availability state: it runs
     * only while the technician is available and not on a job.
     */
    private fun syncObserving() {
        val shouldObserve = state.value.isAvailable && !state.value.isOnJob
        if (shouldObserve) startObservingOrders() else stopObservingOrders()
    }

    /**
     * Opens the realtime stream of orders addressed to this technician in
     * PENDING_CONFIRMATION (the Direct Dispatch contract — the customer picks
     * ONE technician, there is no broadcast) and reconciles every emission
     * into the UI state. No-op when the observer is already running.
     */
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
                emitEffect(TechHomeUiEffect.ShowError(error.message ?: "Failed to observe new orders"))
            }
        )
    }

    /** Cancels the orders observer job, if one is running. */
    private fun stopObservingOrders() {
        ordersObserverJob?.cancel()
        ordersObserverJob = null
    }

    /**
     * Server-truth reconciliation of one incoming emission:
     * - orders the server still lists stay visible, except the ones hidden by
     *   a recent local decline (the optimistic hide survives stale snapshots);
     * - orders the UI still shows but the server no longer lists were resolved
     *   elsewhere (timeout, accepted, declined from another device) — they are
     *   flagged rejected so their exit animation plays, then cleaned up;
     * - [lastServerOrderIds] is refreshed so [scheduleRejectedCleanup] can
     *   tell "the decline failed, still pending" from "the order left".
     */
    private fun reconcileIncomingOrders(incomingOrders: List<Order>) {
        var vanishedIds: Set<String> = emptySet()
        updateState { current ->
            val serverIds = incomingOrders.map { it.id }.toSet()
            val animatingOut = current.pendingOrders.filter { it.id in current.rejectedOrderIds }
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

    /**
     * Ends the optimistic hide for [orderIds] after the exit animation: they
     * leave the visible list and rejectedOrderIds. Ids still present in the
     * latest server emission (the decline write failed) come back with the
     * next emission, so a failed decline never swallows an order; ids the
     * server dropped stay gone for good.
     */
    private fun scheduleRejectedCleanup(orderIds: Set<String>) {
        viewModelScope.launch {
            delay(EXIT_ANIMATION_MS)
            val gone = orderIds - lastServerOrderIds
            updateState { current ->
                current.copy(
                    pendingOrders = current.pendingOrders.filter { it.id !in gone },
                    rejectedOrderIds = current.rejectedOrderIds - orderIds,
                )
            }
        }
    }

    /**
     * Guards the availability switch: going online is blocked while on a job,
     * and going offline with pending orders first releases those customers.
     */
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

    /**
     * Commits the availability change on the server, re-syncs the orders
     * observer with the resulting state, and reverts the switch on failure.
     */
    private fun toggleAvailabilityOnServer(isAvailable: Boolean) {
        tryToExecute(
            onStart = { updateState { it.copy(isTogglingAvailability = true) } },
            execute = { technicianRepository.updateAvailability(isAvailable) },
            onSuccess = { newStatus ->
                updateState { it.copy(isAvailable = newStatus, isTogglingAvailability = false) }
                syncObserving()
            },
            onError = { error ->
                updateState { it.copy(isAvailable = !isAvailable, isTogglingAvailability = false) }
                syncObserving()
                emitEffect(TechHomeUiEffect.ShowError(error.message ?: "Failed to update status"))
            }
        )
    }

    /**
     * Going offline while customers are still waiting: declines every pending
     * order (each customer can pick another technician from the same order),
     * lets the cards play their exit animation, then commits the switch.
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

    /**
     * Fires declineOrder() for every id in parallel on the IO dispatcher and
     * never fails the caller: a failed decline (offline moment) is harmless
     * because reconcileIncomingOrders() brings a still-pending order back on
     * the next emission.
     */
    private fun declineOrdersInBackground(orderIds: Set<String>) {
        if (orderIds.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            orderIds.forEach { id ->
                launch {
                    runCatching { orderRepository.declineOrder(id) }
                }
            }
        }
    }

    /**
     * Accepts the order through the repository transaction (order -> ASSIGNED,
     * technician marked busy), then resolves the accepted order and hands the
     * screen over to the active-job flow.
     */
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

    /**
     * Returns the order from the visible list when possible, falling back to
     * a server fetch (the card may already be animating out of the state).
     */
    private suspend fun resolveOrder(orderId: String): Order? =
        state.value.pendingOrders.find { it.id == orderId }
            ?: orderRepository.getById(orderId)

    /**
     * Celebrates the won order: shows the accepted card, marks the technician
     * busy and unavailable, declines all concurrent pending orders in the
     * background, and navigates to the order details after the exit animation.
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

    /** Manual reject from the card button — same path as the timer timeout. */
    override fun onRejectOrder(orderId: String) = rejectOrder(orderId)

    /** The 2-minute timer on the card expired — same path as a manual reject. */
    override fun onOrderTimeout(orderId: String) = rejectOrder(orderId)

    /**
     * Shared reject path: hides the card optimistically, calls declineOrder()
     * (the order returns to PENDING_ASSIGNMENT so the customer can pick
     * another technician), and releases the hide on failure so the order
     * becomes visible again for a retry.
     */
    private fun rejectOrder(orderId: String) = requireNetwork {
        updateState { it.copy(rejectedOrderIds = it.rejectedOrderIds + orderId) }
        tryToExecute(
            execute = { orderRepository.declineOrder(orderId) },
            onSuccess = { scheduleRejectedCleanup(setOf(orderId)) },
            onError = { error ->
                updateState { it.copy(rejectedOrderIds = it.rejectedOrderIds - orderId) }
                emitEffect(TechHomeUiEffect.ShowError(error.message ?: "Failed to decline the order"))
            },
        )
    }

    /**
     * Fetches the technician's current active order (ASSIGNED / ON_WAY /
     * ARRIVED / IN_PROGRESS) to populate the active-job banner.
     */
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

    /** Opens the order details bottom sheet for the tapped card. */
    override fun onViewOrderDetails(order: Order) = requireNetwork {
        updateState { it.copy(selectedOrderForSheet = order, isOrderDetailsVisible = true) }
    }

    /** Closes the order details bottom sheet. */
    override fun onDismissDetailsSheet() {
        updateState { it.copy(selectedOrderForSheet = null, isOrderDetailsVisible = false) }
    }

    /** Fires the navigation effect to the notifications destination. */
    override fun onNotificationClicked() = requireNetwork {
        emitEffect(TechHomeUiEffect.NavigateToNotifications)
    }

    /** Navigates back into the flow of the job the technician already accepted. */
    override fun onContinueActiveJob() = requireNetwork {
        val orderId = state.value.acceptedOrder?.id ?: state.value.acceptedOrderId
        if (orderId != null) emitEffect(TechHomeUiEffect.NavigateToActiveJob(orderId))
    }

    /** Retry entry point of the no-network error screen. */
    override fun onTryAgainClicked() = requireNetwork {
        loadTechnicianInfo()
    }

    companion object {
        private const val EXIT_ANIMATION_MS = 1_500L
    }
}
