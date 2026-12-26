package com.fcitu.smartfix.ui.screen.customer.booking.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.fcitu.smartfix.R
import com.fcitu.smartfix.ui.designSystem.components.textField.MultiLineTextField

@Composable
fun AdditionalNotesSection(
    additionalNotes: String,
    onAdditionalNotesChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    MultiLineTextField(
        value = additionalNotes,
        onValueChanged = onAdditionalNotesChanged,
        title = stringResource(R.string.booking_additional_notes_label),
        hint = stringResource(R.string.booking_additional_notes_hint),
        modifier = Modifier.fillMaxWidth()
    )
}