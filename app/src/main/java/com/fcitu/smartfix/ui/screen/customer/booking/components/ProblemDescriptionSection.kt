package com.fcitu.smartfix.ui.screen.customer.booking.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fcitu.smartfix.R
import com.fcitu.smartfix.ui.designSystem.components.text.Text
import com.fcitu.smartfix.ui.designSystem.components.textField.MultiLineTextField
import com.fcitu.smartfix.ui.designSystem.components.textField.TextField
import com.fcitu.smartfix.ui.designSystem.theme.Cairo
import com.fcitu.smartfix.ui.screen.customer.booking.BookingUiState

@Composable
fun ProblemDescriptionSection(
    shortTitle: String,
    detailedDescription: String,
    onShortTitleChanged: (String) -> Unit,
    onDetailedDescriptionChanged: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        // Short Title
        TextField(
            value = shortTitle,
            onValueChanged = onShortTitleChanged,
            title = stringResource(R.string.booking_short_title_label),
            hint = stringResource(R.string.booking_short_title_hint),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Detailed Description
        MultiLineTextField(
            value = detailedDescription,
            onValueChanged = onDetailedDescriptionChanged,
            title = stringResource(R.string.booking_detailed_description_label),
            hint = stringResource(R.string.booking_detailed_description_hint),
            modifier = Modifier.fillMaxWidth()
        )
        Text(
            text = "${detailedDescription.length} / ${BookingUiState.MAX_DESCRIPTION_LENGTH}",
            style = TextStyle(
                fontFamily = Cairo,
                fontSize = 11.sp,
                color = Color.Gray
            ),
            modifier = Modifier.align(Alignment.End)
        )
    }
}