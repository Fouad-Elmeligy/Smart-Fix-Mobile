package com.fcitu.smartfix.ui.screen.customer.booking

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fcitu.smartfix.R
import com.fcitu.smartfix.ui.designSystem.components.bottomSheet.BottomSheet
import com.fcitu.smartfix.ui.designSystem.components.button.PrimaryButton
import com.fcitu.smartfix.ui.designSystem.components.button.TextButton
import com.fcitu.smartfix.ui.designSystem.components.dialog.BasicDialog
import com.fcitu.smartfix.ui.designSystem.components.scaffold.Scaffold
import com.fcitu.smartfix.ui.designSystem.components.snackBar.LocalSnackBarHostController
import com.fcitu.smartfix.ui.designSystem.components.snackBar.SnackBarData
import com.fcitu.smartfix.ui.designSystem.components.text.Text
import com.fcitu.smartfix.ui.designSystem.components.textField.TextField
import com.fcitu.smartfix.ui.designSystem.theme.Cairo
import com.fcitu.smartfix.ui.designSystem.theme.PrimaryOrange
import com.fcitu.smartfix.ui.screen.customer.booking.components.AdditionalNotesSection
import com.fcitu.smartfix.ui.screen.customer.booking.components.BookingTopBar
import com.fcitu.smartfix.ui.screen.customer.booking.components.FloorAndApartmentSection
import com.fcitu.smartfix.ui.screen.customer.booking.components.LocationSelectionSection
import com.fcitu.smartfix.ui.screen.customer.booking.components.OrderDetailsBottomSheetContent
import com.fcitu.smartfix.ui.screen.customer.booking.components.ProblemDescriptionSection
import com.fcitu.smartfix.ui.screen.customer.booking.components.ProblemHeaderSection
import com.fcitu.smartfix.ui.screen.customer.booking.components.ProblemPhotoPickerSection
import com.fcitu.smartfix.ui.utils.EffectHandler
import kotlinx.coroutines.flow.SharedFlow
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun BookingScreen(
    serviceCategory: String,
    onNavigateBack: () -> Unit,
    onNavigateToMap: () -> Unit,
    onProblemSubmitted: () -> Unit,
    viewModel: BookingViewModel = koinViewModel<BookingViewModel>(),
    selectedLocation: String? = null,
    latitude: Double? = null,
    longitude: Double? = null
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    LaunchedEffect(serviceCategory) {
        viewModel.setServiceCategory(serviceCategory)
    }

    LaunchedEffect(selectedLocation, latitude, longitude) {
        selectedLocation?.let {
            viewModel.onLocationSelected(it, latitude, longitude)
        }
    }

    BookingEffectsHandler(
        effects = viewModel.effect,
        onProblemSubmitted = onProblemSubmitted,
        onNavigateToMap = onNavigateToMap,
        viewModel = viewModel
    )

    BookingScreenContent(
        uiState = state,
        interactionListener = viewModel,
        onNavigateBack = onNavigateBack
    )
}

@Composable
private fun BookingScreenContent(
    uiState: BookingUiState,
    interactionListener: BookingInteractionListener,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        topBar = {
            BookingTopBar(onNavigateBack = onNavigateBack)
        },
        overlays = {
            dialog(isVisible = uiState.showDeletePhotoDialog) { isVisible ->
                BasicDialog(
                    isVisible = isVisible,
                    onDismiss = interactionListener::onDismissDeletePhoto,
                    onCancelClick = interactionListener::onDismissDeletePhoto,
                    actionButtons = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PrimaryButton(
                                text = stringResource(R.string.booking_confirm_action),
                                onClick = interactionListener::onConfirmDeletePhoto,
                                containerColor = PrimaryOrange,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                text = stringResource(R.string.booking_cancel_action),
                                onClick = interactionListener::onDismissDeletePhoto,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.booking_delete_photo_title),
                            style = TextStyle(
                                fontFamily = Cairo,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = stringResource(R.string.booking_delete_photo_message),
                            style = TextStyle(
                                fontFamily = Cairo,
                                fontSize = 14.sp,
                                color = Color.Gray
                            )
                        )
                    }
                }
            }

            // Location options: all three ways to set the address in one
            // dialog, opened by clicking the location image on the form.
            dialog(isVisible = uiState.showLocationDialog && !uiState.isManualLocationEntry) { isVisible ->
                BasicDialog(
                    isVisible = isVisible,
                    onDismiss = interactionListener::onDismissLocationDialog,
                    onCancelClick = interactionListener::onDismissLocationDialog,
                    actionButtons = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PrimaryButton(
                                text = stringResource(R.string.booking_use_current_location),
                                onClick = interactionListener::onUseCurrentLocationClicked,
                                containerColor = PrimaryOrange,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                text = stringResource(R.string.booking_choose_on_map),
                                onClick = interactionListener::onChooseOnMapClicked,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                text = stringResource(R.string.booking_type_address),
                                onClick = interactionListener::onManualLocationEntryClicked,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                ) {
                    Text(
                        text = stringResource(R.string.booking_choose_location_title),
                        style = TextStyle(
                            fontFamily = Cairo,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        ),
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }

            // Manual address entry mode of the same dialog: the typed address
            // is saved with its coordinates resolved right away.
            dialog(isVisible = uiState.showLocationDialog && uiState.isManualLocationEntry) { isVisible ->
                BasicDialog(
                    isVisible = isVisible,
                    onDismiss = interactionListener::onBackToLocationOptions,
                    onCancelClick = interactionListener::onBackToLocationOptions,
                    actionButtons = {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 16.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            PrimaryButton(
                                text = stringResource(R.string.booking_manual_address_save),
                                onClick = interactionListener::onManualAddressConfirmed,
                                isEnabled = !uiState.isLocating &&
                                    uiState.manualLocationDraft.isNotBlank(),
                                containerColor = PrimaryOrange,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            TextButton(
                                text = stringResource(R.string.booking_back_to_options),
                                onClick = interactionListener::onBackToLocationOptions,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.booking_manual_address_title),
                            style = TextStyle(
                                fontFamily = Cairo,
                                fontWeight = FontWeight.Bold,
                                fontSize = 18.sp
                            )
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        TextField(
                            value = uiState.manualLocationDraft,
                            onValueChanged = interactionListener::onManualLocationDraftChanged,
                            title = stringResource(R.string.booking_manual_address_label),
                            hint = stringResource(R.string.booking_manual_address_hint),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            bottomSheet(isVisible = uiState.showOrderDetailsBottomSheet) { isVisible ->
                BottomSheet(
                    isVisible = isVisible,
                    onDismissRequest = interactionListener::onBottomSheetDismissed,
                    sheetContent = {
                        OrderDetailsBottomSheetContent(
                            shortTitle = uiState.shortTitle,
                            detailedDescription = uiState.detailedDescription,
                            problemPhotos = uiState.problemPhotos,
                            location = uiState.location,
                            isLoading = uiState.isLoading,
                            onFindAvailableTechnicianClicked = interactionListener::onFindAvailableTechnicianClicked
                        )
                    }, skipPartiallyExpanded = true
                )
            }
        }
    ) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            ProblemHeaderSection()

            Spacer(modifier = Modifier.height(16.dp))

            ProblemDescriptionSection(
                shortTitle = uiState.shortTitle,
                detailedDescription = uiState.detailedDescription,
                onShortTitleChanged = interactionListener::onShortTitleChanged,
                onDetailedDescriptionChanged = interactionListener::onDetailedDescriptionChanged
            )

            Spacer(modifier = Modifier.height(16.dp))

            ProblemPhotoPickerSection(
                problemPhotos = uiState.problemPhotos,
                onAddPhotoClicked = interactionListener::onAddPhotoClicked,
                onRemovePhoto = interactionListener::onProblemPhotoRemoved
            )

            Spacer(modifier = Modifier.height(16.dp))

            LocationSelectionSection(
                location = uiState.location,
                onLocationChanged = { interactionListener.onLocationSelected(it) },
                onMapPlaceholderClicked = interactionListener::onGetCurrentLocationClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            FloorAndApartmentSection(
                floor = uiState.floor,
                apartmentNo = uiState.apartmentNo,
                onFloorChanged = interactionListener::onFloorChanged,
                onApartmentNoChanged = interactionListener::onApartmentNoChanged
            )

            Spacer(modifier = Modifier.height(16.dp))

            AdditionalNotesSection(
                additionalNotes = uiState.additionalNotes,
                onAdditionalNotesChanged = interactionListener::onAdditionalNotesChanged
            )

            Spacer(modifier = Modifier.height(24.dp))

            // Always enabled: clicking with an invalid form shows the user
            // exactly what is missing instead of a silently disabled button.
            PrimaryButton(
                text = stringResource(R.string.booking_confirm),
                onClick = interactionListener::onFindServiceClicked,
                isEnabled = true,
                containerColor = PrimaryOrange,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun BookingEffectsHandler(
    effects: SharedFlow<BookingUiEffect>,
    onProblemSubmitted: () -> Unit,
    onNavigateToMap: () -> Unit,
    viewModel: BookingViewModel
) {
    val context = LocalContext.current
    val snackBarHostController = LocalSnackBarHostController.current
    val permissionRequiredMessage =
        stringResource(R.string.booking_location_permission_required)

    fun hasLocationPermission(): Boolean {
        return ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED || ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        if (permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        ) {
            // Permission granted — the ViewModel owns the fetch through the
            // LocationService and reports the result back through the state.
            viewModel.onCurrentLocationPermissionGranted()
        } else {
            viewModel.emitEffect(
                BookingUiEffect.ShowSnackBar(permissionRequiredMessage, isError = true)
            )
        }
    }

    val pickMultipleVisualMedia = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia(maxItems = BookingUiState.MAX_PHOTOS)
    ) { uris ->
        if (uris.isNotEmpty()) {
            viewModel.onProblemPhotoAdded(uris)
        }
    }

    EffectHandler(effects = effects) { effect ->
        when (effect) {
            BookingUiEffect.RequestLocation -> {
                if (hasLocationPermission()) {
                    viewModel.onCurrentLocationPermissionGranted()
                } else {
                    locationPermissionLauncher.launch(
                        arrayOf(
                            Manifest.permission.ACCESS_FINE_LOCATION,
                            Manifest.permission.ACCESS_COARSE_LOCATION
                        )
                    )
                }
            }

            is BookingUiEffect.ShowSnackBar -> {
                snackBarHostController.showSnackBar(
                    SnackBarData(
                        message = effect.message,
                        isError = effect.isError
                    )
                )
            }

            BookingUiEffect.LaunchImagePicker -> {
                pickMultipleVisualMedia.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            }

            BookingUiEffect.NavigateToMap -> onNavigateToMap()

            BookingUiEffect.ProblemSubmittedSuccessfully -> onProblemSubmitted()
        }
    }
}
