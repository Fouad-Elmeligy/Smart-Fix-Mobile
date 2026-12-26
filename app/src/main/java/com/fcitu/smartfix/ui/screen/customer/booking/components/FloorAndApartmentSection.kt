package com.fcitu.smartfix.ui.screen.customer.booking.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fcitu.smartfix.R
import com.fcitu.smartfix.ui.designSystem.components.textField.TextField

@Composable
fun FloorAndApartmentSection(
    floor: String,
    apartmentNo: String,
    onFloorChanged: (String) -> Unit,
    onApartmentNoChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        TextField(
            value = floor,
            onValueChanged = onFloorChanged,
            title = stringResource(R.string.booking_floor_label),
            hint = stringResource(R.string.booking_floor_hint),
            modifier = Modifier.weight(1f)
        )
        TextField(
            value = apartmentNo,
            onValueChanged = onApartmentNoChanged,
            title = stringResource(R.string.booking_apartment_label),
            hint = stringResource(R.string.booking_apartment_hint),
            modifier = Modifier.weight(1f)
        )
    }
}