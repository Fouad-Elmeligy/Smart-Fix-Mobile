package com.fcitu.smartfix.ui.utils

import com.fcitu.smartfix.R
import com.fcitu.smartfix.domain.entity.ServiceItem
import com.fcitu.smartfix.domain.model.ServiceCategory

object ServiceItemsProvider {
    val allServices: List<ServiceItem> = listOf(
        ServiceItem(
            serviceCategory = ServiceCategory.ELECTRICITY,
            serviceName = "Electricity",
            activeIcon = R.drawable.electricity_icon_active,
            inactiveIcon = R.drawable.electricity_icon
        ),
        ServiceItem(
            serviceCategory = ServiceCategory.PLUMBING,
            serviceName = "Plumbing",
            activeIcon = R.drawable.plumbing_icon_active,
            inactiveIcon = R.drawable.plumbing_icon
        ),
        ServiceItem(
            serviceCategory = ServiceCategory.CONDITIONING,
            serviceName = "Conditioning",
            activeIcon = R.drawable.conditioning_icon_active,
            inactiveIcon = R.drawable.conditioning_icon
        ),
        ServiceItem(
            serviceCategory = ServiceCategory.CARPENTRY,
            serviceName = "Carpentry",
            activeIcon = R.drawable.carpentry_icon_active,
            inactiveIcon = R.drawable.carpentry_icon
        ),
        ServiceItem(
            serviceCategory = ServiceCategory.PAINTING,
            serviceName = "Paints",
            activeIcon = R.drawable.painting_icon_active,
            inactiveIcon = R.drawable.painting_icon
        )
    )

    fun byCategory(category: ServiceCategory): ServiceItem? =
        allServices.find { it.serviceCategory == category }
}