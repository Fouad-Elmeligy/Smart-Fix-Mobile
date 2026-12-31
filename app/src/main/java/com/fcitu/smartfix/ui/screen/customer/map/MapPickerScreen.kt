package com.fcitu.smartfix.ui.screen.customer.map

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fcitu.smartfix.R
import com.fcitu.smartfix.ui.designSystem.components.appBar.AppBar
import com.fcitu.smartfix.ui.designSystem.components.button.PrimaryButton
import com.fcitu.smartfix.ui.designSystem.components.button.TextButton
import com.fcitu.smartfix.ui.designSystem.components.scaffold.Scaffold
import com.fcitu.smartfix.ui.designSystem.components.snackBar.LocalSnackBarHostController
import com.fcitu.smartfix.ui.designSystem.components.snackBar.SnackBarData
import com.fcitu.smartfix.ui.designSystem.components.text.Text
import com.fcitu.smartfix.ui.designSystem.theme.Cairo
import com.fcitu.smartfix.ui.designSystem.theme.PrimaryOrange
import com.fcitu.smartfix.ui.utils.EffectHandler
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.rememberCameraPositionState
import kotlinx.coroutines.flow.SharedFlow
import org.koin.compose.viewmodel.koinViewModel

/** Fallback camera target while the user's position is unknown. */
private val DEFAULT_MAP_CENTER = LatLng(30.0444, 31.2357) // Cairo
private const val DEFAULT_MAP_ZOOM = 14f

/**
 * Real map location picker behind Route.Map: the map moves under a fixed
 * centre pin, so whatever sits beneath the pin is the picked location. The
 * camera recentres on the user when permission allows, the picked point's
 * address is resolved live, and confirming hands the address + coordinates
 * back to the booking screen through its savedStateHandle contract.
 */
@Composable
fun MapPickerScreen(
    onBack: () -> Unit,
    onLocationSelected: (String, Double, Double) -> Unit,
    viewModel: MapPickerViewModel = koinViewModel<MapPickerViewModel>(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current

    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED ||
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        hasLocationPermission =
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (hasLocationPermission) {
            viewModel.onMyLocationRequested()
        }
    }

    LaunchedEffect(Unit) { viewModel.onMapReady() }

    MapPickerEffectsHandler(effects = viewModel.effect)

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(DEFAULT_MAP_CENTER, DEFAULT_MAP_ZOOM)
    }

    // Whenever the camera settles on a point, resolve that point's address.
    LaunchedEffect(cameraPositionState.isMoving) {
        if (!cameraPositionState.isMoving) {
            val center = cameraPositionState.position.target
            viewModel.onCameraCenterChanged(center.latitude, center.longitude)
        }
    }

    // Fly the camera wherever the ViewModel sends it (e.g. the user's position).
    LaunchedEffect(state.cameraTarget, state.cameraRequestId) {
        state.cameraTarget?.let { target ->
            cameraPositionState.animate(
                CameraUpdateFactory.newLatLngZoom(
                    LatLng(target.latitude, target.longitude),
                    state.cameraZoom
                )
            )
        }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            AppBar(
                title = stringResource(R.string.map_title),
                leadingContent = {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_back),
                        contentDescription = stringResource(R.string.booking_back_content_description)
                    )
                },
                onLeadingClick = onBack
            )
        }
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    myLocationButtonEnabled = false,
                    compassEnabled = false
                ),
                properties = MapProperties(isMyLocationEnabled = hasLocationPermission)
            )

            // Fixed centre pin: the map moves under it, so whatever sits
            // beneath the pin is the picked location.
            Icon(
                painter = painterResource(id = R.drawable.ic_location),
                contentDescription = null,
                tint = PrimaryOrange,
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset(y = (-20).dp)
                    .size(40.dp)
            )

            if (hasLocationPermission) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.White)
                        .clickable { viewModel.onMyLocationRequested() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = R.drawable.ic_my_location),
                        contentDescription = stringResource(R.string.map_my_location),
                        tint = PrimaryOrange
                    )
                }
            } else {
                MapPermissionBanner(
                    onEnableClicked = {
                        permissionLauncher.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION
                            )
                        )
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(16.dp)
                )
            }

            MapAddressCard(
                address = state.selectedAddress,
                isConfirmEnabled = !state.isResolvingAddress &&
                    state.latitude != null && state.longitude != null,
                onConfirmClicked = {
                    val latitude = state.latitude
                    val longitude = state.longitude
                    if (latitude != null && longitude != null) {
                        onLocationSelected(state.selectedAddress, latitude, longitude)
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(16.dp)
            )
        }
    }
}

/** Shown until the user grants location permission — picking still works without it. */
@Composable
private fun MapPermissionBanner(
    onEnableClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Text(
            text = stringResource(R.string.map_permission_banner),
            style = TextStyle(
                fontFamily = Cairo,
                fontSize = 14.sp,
                color = Color.Gray
            )
        )
        Spacer(modifier = Modifier.height(8.dp))
        TextButton(
            text = stringResource(R.string.map_enable_location),
            onClick = onEnableClicked,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun MapAddressCard(
    address: String,
    isConfirmEnabled: Boolean,
    onConfirmClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(Color.White)
            .padding(16.dp)
    ) {
        Text(
            text = address,
            style = TextStyle(
                fontFamily = Cairo,
                fontWeight = FontWeight.SemiBold,
                fontSize = 16.sp
            )
        )
        Spacer(modifier = Modifier.height(12.dp))
        PrimaryButton(
            text = stringResource(R.string.map_confirm_location),
            onClick = onConfirmClicked,
            isEnabled = isConfirmEnabled,
            containerColor = PrimaryOrange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun MapPickerEffectsHandler(effects: SharedFlow<MapPickerUiEffect>) {
    val snackBarHostController = LocalSnackBarHostController.current
    EffectHandler(effects = effects) { effect ->
        when (effect) {
            is MapPickerUiEffect.ShowSnackBar -> {
                snackBarHostController.showSnackBar(
                    SnackBarData(
                        message = effect.message,
                        isError = effect.isError
                    )
                )
            }
        }
    }
}
