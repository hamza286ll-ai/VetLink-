package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AccessTime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PowerSettingsNew
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ui.components.VetIncomingRequestsCard
import com.example.ui.components.VetLinkFooter
import com.example.ui.components.VetPayoutPricingCard
import com.example.ui.components.VetResponsiveContainer
import com.example.ui.data.AutoOffTimerMode
import com.example.ui.data.FirestoreUiState
import com.example.ui.data.ServiceRequestRecord
import com.example.ui.data.VetAvailabilityLogic
import com.example.ui.data.VetAvailabilityRepository
import com.example.ui.data.VetAvailabilityViewModel
import com.example.ui.data.VetPresenceStatus
import com.example.ui.data.VetProfileRecord
import com.example.ui.data.attemptAutoSignIn
import com.example.ui.data.onGoogleSignInClicked
import com.example.ui.data.signOutGoogle
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetError
import com.example.ui.theme.VetErrorBg
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetOliveAccent
import com.example.ui.theme.VetOliveTint
import com.example.ui.theme.VetPeachAccent
import com.example.ui.theme.VetPeachTint
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealDeep
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.LocationUiState
import com.example.ui.util.VetLinkLocationHelper
import com.example.ui.util.VetLinkTextLocalizer
import com.example.ui.util.displayLabel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

@Composable
fun VetAvailabilityScreen(
    selectedRegion: String,
    locationState: LocationUiState,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(runCatching { Firebase.auth.currentUser }.getOrNull()) }
    var authError by remember { mutableStateOf<String?>(null) }
    var authLoading by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val auth = runCatching { Firebase.auth }.getOrNull()
        val listener = FirebaseAuth.AuthStateListener { firebaseAuth ->
            currentUser = firebaseAuth.currentUser
        }
        auth?.addAuthStateListener(listener)
        onDispose { auth?.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = runCatching { Firebase.auth.currentUser }.getOrNull() },
                onUnauthenticated = {},
                scope = scope,
            )
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(VetCanvas),
    ) {
        item {
            VetResponsiveContainer(
                modifier = Modifier.padding(vertical = 22.dp),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                Text(
                    text = stringResource(R.string.avail_breadcrumb),
                    style = MaterialTheme.typography.labelMedium,
                    color = VetTextMuted,
                )
                Text(
                    text = stringResource(R.string.avail_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = VetNavy,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = stringResource(R.string.avail_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                )

                val signedInUser = currentUser
                if (signedInUser == null) {
                    GoogleAuthGateCard(
                        isLoading = authLoading,
                        errorMessage = authError,
                        onSignInClick = {
                            authError = null
                            authLoading = true
                            onGoogleSignInClicked(
                                context = context,
                                credentialManager = credentialManager,
                                onAuthSuccess = {
                                    authLoading = false
                                    currentUser = runCatching { Firebase.auth.currentUser }.getOrNull()
                                },
                                onAuthError = { msg ->
                                    authLoading = false
                                    authError = msg
                                },
                                scope = scope,
                                onAuthCancelled = { authLoading = false },
                            )
                        },
                    )
                } else {
                    val uid = signedInUser.uid
                    val detected = (locationState as? LocationUiState.Detected)?.result
                    val fallbackCenter = VetLinkLocationHelper.supportedRegionCenters.firstOrNull {
                        it.name == selectedRegion
                    } ?: VetLinkLocationHelper.supportedRegionCenters.first()

                    key(uid) {
                        val vm: VetAvailabilityViewModel = viewModel(
                            key = uid,
                            factory = viewModelFactory {
                                initializer {
                                    VetAvailabilityViewModel(
                                        repository = VetAvailabilityRepository(context),
                                        defaultRegion = if (VetLinkLocationHelper.isAllRegions(selectedRegion)) "الخرطوم" else selectedRegion,
                                        defaultDisplayName = signedInUser.displayName ?: "طبيب بيطري",
                                        defaultLat = detected?.latitude ?: fallbackCenter.latitude,
                                        defaultLon = detected?.longitude ?: fallbackCenter.longitude,
                                    )
                                }
                            },
                        )

                        VetAvailabilityDashboardBody(
                            viewModel = vm,
                            onSignOut = {
                                signOutGoogle(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onSignOutComplete = { currentUser = null },
                                )
                            },
                        )
                    }
                }
                }
            }
        }
        item { VetLinkFooter(onBrandClick = onBack) }
    }
}

@Composable
private fun GoogleAuthGateCard(
    isLoading: Boolean,
    errorMessage: String?,
    onSignInClick: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(VetMintSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.PowerSettingsNew,
                    contentDescription = null,
                    tint = VetTeal,
                    modifier = Modifier.size(28.dp),
                )
            }
            Text(
                text = stringResource(R.string.avail_sign_in_title),
                style = MaterialTheme.typography.titleLarge,
                color = VetNavy,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.avail_sign_in_body),
                style = MaterialTheme.typography.bodyMedium,
                color = VetTextSecondary,
                textAlign = TextAlign.Center,
            )
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = VetError,
                    textAlign = TextAlign.Center,
                )
            }
            Button(
                onClick = onSignInClick,
                enabled = !isLoading,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 50.dp)
                    .testTag("avail_google_sign_in_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = VetTeal,
                    contentColor = Color.White,
                ),
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = Color.White,
                        strokeWidth = 2.dp,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.avail_sign_in_button),
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    }
}

@Composable
private fun VetAvailabilityDashboardBody(
    viewModel: VetAvailabilityViewModel,
    onSignOut: () -> Unit,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    val profileState by viewModel.vetProfileState.collectAsStateWithLifecycle()
    val incomingRequestsState by viewModel.incomingRequestsState.collectAsStateWithLifecycle()
    val timerMode by viewModel.selectedTimerMode.collectAsStateWithLifecycle()
    val isMutating by viewModel.isMutating.collectAsStateWithLifecycle()
    val actionMessage by viewModel.actionMessage.collectAsStateWithLifecycle()

    when (val state = profileState) {
        FirestoreUiState.Loading -> {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(color = VetTeal)
            }
        }

        is FirestoreUiState.Error -> {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = VetErrorBg,
                border = BorderStroke(1.dp, VetError.copy(alpha = 0.4f)),
            ) {
                Text(
                    text = stringResource(R.string.avail_sync_error),
                    modifier = Modifier.padding(16.dp),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetError,
                )
            }
        }

        is FirestoreUiState.Success -> {
            val vet: VetProfileRecord? = state.data
            val status = vet?.presenceStatus ?: VetPresenceStatus.OFFLINE
            val isAvailable = status == VetPresenceStatus.AVAILABLE
            val isBusy = status == VetPresenceStatus.BUSY

            val statusDotColor = when (status) {
                VetPresenceStatus.AVAILABLE -> VetOliveAccent
                VetPresenceStatus.BUSY -> VetPeachAccent
                VetPresenceStatus.OFFLINE -> VetTextMuted
            }
            val bannerBg = when (status) {
                VetPresenceStatus.AVAILABLE -> VetOliveTint
                VetPresenceStatus.BUSY -> VetPeachTint
                VetPresenceStatus.OFFLINE -> VetErrorBg
            }

            // Small prominent offline/busy banner
            if (!isAvailable) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = bannerBg,
                    border = BorderStroke(1.dp, if (isBusy) VetPeachAccent.copy(alpha = 0.4f) else VetError.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = if (isBusy) VetPeachAccent else VetError,
                            modifier = Modifier.size(20.dp),
                        )
                        Text(
                            text = stringResource(
                                if (isBusy) R.string.avail_busy_banner else R.string.avail_offline_banner,
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            // Large Available / Offline Switch Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = VetSurface,
                border = BorderStroke(
                    width = 1.5.dp,
                    color = when (status) {
                        VetPresenceStatus.AVAILABLE -> VetOliveAccent.copy(alpha = 0.65f)
                        VetPresenceStatus.BUSY -> VetPeachAccent.copy(alpha = 0.65f)
                        VetPresenceStatus.OFFLINE -> VetCardBorder
                    },
                ),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(statusDotColor),
                            )
                            Column {
                                Text(
                                    text = status.displayLabel(isEnglish),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = VetNavy,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                Text(
                                    text = stringResource(
                                        if (isAvailable) R.string.avail_toggle_on_desc else R.string.avail_toggle_off_desc,
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = VetTextSecondary,
                                )
                            }
                        }

                        Switch(
                            checked = isAvailable,
                            onCheckedChange = { checked ->
                                viewModel.toggleAvailability(checked, vet)
                            },
                            enabled = !isMutating && !isBusy,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("vet_availability_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = VetOliveAccent,
                                uncheckedThumbColor = Color.White,
                                uncheckedTrackColor = VetTextMuted.copy(alpha = 0.55f),
                            ),
                        )
                    }

                    // Verification status indicator
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (vet?.isVerified == true) VetMintSoft else VetCanvas,
                        border = BorderStroke(1.dp, if (vet?.isVerified == true) VetMintBorder else VetCardBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.VerifiedUser,
                                contentDescription = null,
                                tint = if (vet?.isVerified == true) VetTealDeep else VetTextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(
                                    if (vet?.isVerified == true) R.string.avail_verify_note_verified
                                    else R.string.avail_verify_note_pending,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = VetTextSecondary,
                            )
                        }
                    }

                    // Auto-off timer selector
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Schedule,
                                contentDescription = null,
                                tint = VetTeal,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = stringResource(R.string.avail_timer_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = VetNavy,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            AutoOffTimerMode.entries.forEach { mode ->
                                val selected = timerMode == mode
                                Surface(
                                    onClick = { viewModel.selectTimerMode(mode) },
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 48.dp)
                                        .testTag("timer_mode_${mode.wireValue}"),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) VetMintSoft else VetCanvas,
                                    border = BorderStroke(1.dp, if (selected) VetTeal else VetCardBorder),
                                ) {
                                    Box(
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = mode.displayLabel(isEnglish),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = VetNavy,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            textAlign = TextAlign.Center,
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = stringResource(R.string.avail_timer_note),
                            style = MaterialTheme.typography.labelSmall,
                            color = VetTextMuted,
                        )
                    }

                    // Active consultation Busy -> Auto-restore toggle
                    if (vet != null) {
                        OutlinedButton(
                            onClick = { viewModel.toggleConsultationBusy(vet) },
                            enabled = !isMutating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("vet_consultation_toggle_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, if (isBusy) VetTeal else VetPeachAccent.copy(alpha = 0.55f)),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = if (isBusy) VetMintSoft else VetPeachTint.copy(alpha = 0.5f),
                                contentColor = if (isBusy) VetTealDeep else VetPeachAccent,
                            ),
                        ) {
                            Icon(
                                imageVector = if (isBusy) Icons.Outlined.CheckCircle else Icons.Outlined.MedicalServices,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(
                                    if (isBusy) R.string.avail_consultation_finish else R.string.avail_consultation_start,
                                ),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    if (actionMessage != null) {
                        Text(
                            text = actionMessage.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = VetTealDeep,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            val incomingRequests = (incomingRequestsState as? FirestoreUiState.Success<List<ServiceRequestRecord>>)?.data.orEmpty()

            // Incoming client requests where the vet sets price, confirms arrival, and sends quote
            VetIncomingRequestsCard(
                requests = incomingRequests,
                vet = vet,
                isMutating = isMutating,
                onConfirmAndSendPrice = { reqId, tier, finalPrice, note ->
                    viewModel.confirmArrivalAndSendPrice(
                        requestId = reqId,
                        serviceTier = tier,
                        finalPriceSdg = finalPrice,
                        vetPriceNote = note,
                    )
                },
                onCompleteRequest = { reqId ->
                    viewModel.completeAssignedRequest(reqId)
                },
            )

            // Vet Direct Payout Account & Capped Exam Pricing Card
            VetPayoutPricingCard(
                vet = vet,
                isSaving = isMutating,
                onSave = { accountNo, bankOrWallet, holder, offersRoutine, offersEmergency, rPrice, ePrice ->
                    viewModel.savePayoutAndPricing(
                        payoutAccountNumber = accountNo,
                        payoutBankOrWallet = bankOrWallet,
                        payoutAccountHolder = holder,
                        offersRoutine = offersRoutine,
                        offersEmergency = offersEmergency,
                        routinePriceSdg = rPrice,
                        emergencyPriceSdg = ePrice,
                    )
                },
            )

            // Today's Stats Card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                color = VetSurface,
                border = BorderStroke(1.dp, VetCardBorder),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.AccessTime,
                            contentDescription = null,
                            tint = VetTeal,
                            modifier = Modifier.size(19.dp),
                        )
                        Text(
                            text = stringResource(R.string.avail_stats_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StatCardTile(
                            label = stringResource(R.string.avail_stat_hours),
                            value = VetLinkTextLocalizer.onlineDuration(vet?.onlineSecondsToday ?: 0L, isEnglish),
                            modifier = Modifier.weight(1f),
                        )
                        StatCardTile(
                            label = stringResource(R.string.avail_stat_received),
                            value = (vet?.requestsReceivedToday ?: 0L).toString(),
                            modifier = Modifier.weight(1f),
                        )
                        StatCardTile(
                            label = stringResource(R.string.avail_stat_missed),
                            value = (vet?.requestsMissedToday ?: 0L).toString(),
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }

            // Push Notification Policy Note
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = VetCanvas,
                border = BorderStroke(1.dp, VetCardBorder),
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = null,
                        tint = VetTeal,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.avail_push_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = VetTextSecondary,
                    )
                }
            }

            // Sign out
            OutlinedButton(
                onClick = onSignOut,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("avail_sign_out_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VetCardBorder),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.Logout,
                    contentDescription = null,
                    tint = VetNavy,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.avail_sign_out_button), color = VetNavy)
            }
        }
    }
}

@Composable
private fun StatCardTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = VetCanvas,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = VetNavy,
                fontWeight = FontWeight.ExtraBold,
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = VetTextMuted,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun VetStatusLegendCard(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = VetCanvas,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = stringResource(R.string.avail_legend_title),
                style = MaterialTheme.typography.labelLarge,
                color = VetNavy,
                fontWeight = FontWeight.Bold,
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                StatusDotItem(color = VetOliveAccent, label = stringResource(R.string.avail_status_available))
                StatusDotItem(color = VetPeachAccent, label = stringResource(R.string.avail_status_busy))
                StatusDotItem(color = VetTextMuted, label = stringResource(R.string.avail_status_offline))
            }
        }
    }
}

@Composable
private fun StatusDotItem(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(color),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = VetTextSecondary,
        )
    }
}
