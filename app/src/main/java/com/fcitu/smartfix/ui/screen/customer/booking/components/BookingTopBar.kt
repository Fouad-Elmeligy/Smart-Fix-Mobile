package com.fcitu.smartfix.ui.screen.customer.booking.components

import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.fcitu.smartfix.R
import com.fcitu.smartfix.ui.designSystem.components.appBar.AppBar

@Composable
fun BookingTopBar(
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    AppBar(
        title = stringResource(R.string.booking_top_bar_title),
        leadingContent = {
            Icon(
                painter = painterResource(id = R.drawable.ic_arrow_back),
                contentDescription = stringResource(R.string.booking_back_content_description)
            )
        },
        onLeadingClick = onNavigateBack,
        modifier = modifier
    )
}