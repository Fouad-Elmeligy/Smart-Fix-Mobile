package com.fcitu.smartfix.ui.screen.customer.home


interface HomeInteractionListener {
    fun onCategorySelected(category: String)
    fun onChooseServiceClicked()
    fun onOrderClicked(orderId: String)
    fun onNotificationClicked()
    fun onViewAllOrdersClicked()
    fun onNavigateToAvailableTechnicianList(orderId: String)
    fun onTryAgainClicked()
}