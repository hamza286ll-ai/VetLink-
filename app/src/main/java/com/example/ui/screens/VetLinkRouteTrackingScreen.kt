package com.example.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.components.RouteMapStyle
import com.example.ui.components.VetLinkFooter
import com.example.ui.components.VetLinkOfflineRouteMap
import com.example.ui.components.VetLinkOsmRouteMap
import com.example.ui.components.VetResponsiveContainer
import com.example.ui.data.ServiceRequestRecord
import com.example.ui.data.VetAvailabilityLogic
import com.example.ui.data.VetProfileRecord
import com.example.ui.data.VetServiceTier
import com.example.ui.model.PaymentAccount
import com.example.ui.model.comingSoonPaymentMethods
import com.example.ui.model.vetPaymentAccounts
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
import com.example.ui.util.ArrivalStage
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.LocationUiState
import com.example.ui.util.VetLinkLocationHelper
import com.example.ui.util.VetLinkRouteHelper
import com.example.ui.util.VetLinkTextLocalizer
import com.example.ui.util.displayTitle
import kotlinx.coroutines.delay

@Composable
fun VetLinkRouteTrackingScreen(
    selectedRegion: String,
    locationState: LocationUiState,
    selectedVetName: String?,
    isVetEnRouteConfirmed: Boolean,
    onConfirmVetEnRoute: () -> Unit,
    onResetVetConfirmation: () -> Unit,
    onOpenPayments: () -> Unit,
    onStageAlert: (stage: ArrivalStage, regionLabel: String, remainingDistanceText: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    selectedServiceTier: VetServiceTier = VetServiceTier.ROUTINE,
    selectedVetRecord: VetProfileRecord? = null,
    emergencyDistanceKm: Double? = null,
    activeServiceRequest: ServiceRequestRecord? = null,
    isCreatingRequest: Boolean = false,
    requestFeedback: String? = null,
    onSendRequestToVet: () -> Unit = {},
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current
    val isEnglish = LocalAppLanguage.current.isEnglish

    val isOnline = remember(context) { VetLinkRouteHelper.isNetworkConnected(context) }
    var mapStyle by remember(isOnline) {
        mutableStateOf(if (isOnline) RouteMapStyle.SATELLITE else RouteMapStyle.OFFLINE)
    }
    val useOnlineMap = mapStyle != RouteMapStyle.OFFLINE
    var isPlaying by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0.18f) }
    var mapsError by remember { mutableStateOf(false) }
    var notifiedApproaching by remember { mutableStateOf(false) }
    var notifiedArrived by remember { mutableStateOf(false) }
    var isFullScreenMap by remember { mutableStateOf(false) }
    var copiedAccountId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(copiedAccountId) {
        if (copiedAccountId != null) {
            delay(2500L)
            copiedAccountId = null
        }
    }

    val copyAccountNumber: (PaymentAccount) -> Unit = { account ->
        val providerLabel = VetLinkTextLocalizer.provider(account.providerName, isEnglish)
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(
            ClipData.newPlainText(providerLabel, account.accountNumber),
        )
        copiedAccountId = account.id
        Toast.makeText(
            context,
            if (isEnglish) "Copied $providerLabel account number"
            else "تم نسخ رقم حساب ${account.providerName}",
            Toast.LENGTH_SHORT,
        ).show()
    }

    var zoomInTick by remember { mutableIntStateOf(0) }
    var zoomOutTick by remember { mutableIntStateOf(0) }
    var recenterTick by remember { mutableIntStateOf(0) }

    val detectedLocation = (locationState as? LocationUiState.Detected)?.result
    val destination = remember(selectedRegion, detectedLocation) {
        VetLinkRouteHelper.defaultDestinationFor(selectedRegion, detectedLocation)
    }
    val waypoints = remember(destination) {
        VetLinkRouteHelper.buildPreviewRoute(destination)
    }
    val snapshot = remember(waypoints, progress) {
        VetLinkRouteHelper.snapshotAt(waypoints, progress)
    }
    val rawRegionLabel = if (VetLinkLocationHelper.isAllRegions(selectedRegion)) {
        detectedLocation?.closestCityName ?: "الخرطوم"
    } else {
        selectedRegion
    }
    val activeRegionLabel = VetLinkTextLocalizer.region(rawRegionLabel, isEnglish)

    LaunchedEffect(isPlaying) {
        if (!isPlaying) return@LaunchedEffect
        while (isPlaying && progress < 1f) {
            delay(80L)
            progress = (progress + 0.006f).coerceAtMost(1f)
            val stage = VetLinkRouteHelper.stageForProgress(progress)
            val snap = VetLinkRouteHelper.snapshotAt(waypoints, progress)
            if (stage == ArrivalStage.APPROACHING && !notifiedApproaching) {
                notifiedApproaching = true
                onStageAlert(
                    ArrivalStage.APPROACHING,
                    activeRegionLabel,
                    VetLinkLocationHelper.formatDistanceKm(snap.remainingDistanceKm),
                )
            }
            if (stage == ArrivalStage.ARRIVED) {
                isPlaying = false
                if (!notifiedArrived) {
                    notifiedArrived = true
                    onStageAlert(
                        ArrivalStage.ARRIVED,
                        activeRegionLabel,
                        VetLinkLocationHelper.formatDistanceKm(0.0),
                    )
                }
            }
        }
    }

    val statusLabel = when (snapshot.stage) {
        ArrivalStage.EN_ROUTE -> stringResource(R.string.tracking_status_en_route)
        ArrivalStage.APPROACHING -> stringResource(R.string.tracking_status_approaching)
        ArrivalStage.ARRIVED -> stringResource(R.string.tracking_status_arrived)
    }
    val statusBg = when (snapshot.stage) {
        ArrivalStage.ARRIVED -> VetMintSoft
        ArrivalStage.APPROACHING -> VetPeachTint
        ArrivalStage.EN_ROUTE -> VetMintSoft.copy(alpha = 0.65f)
    }
    val statusTint = when (snapshot.stage) {
        ArrivalStage.ARRIVED -> VetTealDeep
        ArrivalStage.APPROACHING -> VetPeachAccent
        ArrivalStage.EN_ROUTE -> VetTeal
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
                    text = stringResource(R.string.tracking_breadcrumb),
                    style = MaterialTheme.typography.labelMedium,
                    color = VetTextMuted,
                )
                Text(
                    text = stringResource(R.string.tracking_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = VetNavy,
                    fontWeight = FontWeight.ExtraBold,
                )
                Text(
                    text = stringResource(R.string.tracking_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                )

                if (selectedServiceTier.isEmergency && selectedVetRecord != null) {
                    val distText = VetLinkTextLocalizer.distanceKm(emergencyDistanceKm ?: 0.0, isEnglish)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("emergency_tracking_banner"),
                        shape = RoundedCornerShape(16.dp),
                        color = VetErrorBg,
                        border = BorderStroke(1.5.dp, VetError.copy(alpha = 0.55f)),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.emergency_tracking_banner_title),
                                style = MaterialTheme.typography.titleSmall,
                                color = VetError,
                                fontWeight = FontWeight.ExtraBold,
                            )
                            Text(
                                text = stringResource(
                                    R.string.emergency_tracking_banner_body,
                                    selectedVetRecord.displayName,
                                    distText,
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = VetNavy,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    }
                }

                // Prominent Safety / Preview Mode banner
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = VetPeachTint,
                    border = BorderStroke(1.dp, VetPeachAccent.copy(alpha = 0.4f)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = VetPeachAccent,
                            modifier = Modifier.size(20.dp),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = stringResource(R.string.tracking_preview_banner_title),
                                style = MaterialTheme.typography.labelLarge,
                                color = VetNavy,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = stringResource(R.string.tracking_preview_banner_body),
                                style = MaterialTheme.typography.bodySmall,
                                color = VetTextSecondary,
                            )
                        }
                    }
                }

                // Map mode switcher pills (Real Satellite Hybrid vs OSM Streets vs Offline Schematic)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MapModePill(
                        label = stringResource(R.string.tracking_mode_satellite),
                        icon = Icons.Outlined.Public,
                        selected = mapStyle == RouteMapStyle.SATELLITE,
                        tag = "tracking_mode_satellite_button",
                        onClick = { mapStyle = RouteMapStyle.SATELLITE },
                        modifier = Modifier.weight(1.15f),
                    )
                    MapModePill(
                        label = stringResource(R.string.tracking_mode_streets),
                        icon = Icons.Outlined.Map,
                        selected = mapStyle == RouteMapStyle.STREETS,
                        tag = "tracking_mode_osm_button",
                        onClick = { mapStyle = RouteMapStyle.STREETS },
                        modifier = Modifier.weight(0.95f),
                    )
                    MapModePill(
                        label = stringResource(R.string.tracking_mode_offline),
                        icon = Icons.Outlined.Layers,
                        selected = mapStyle == RouteMapStyle.OFFLINE,
                        tag = "tracking_mode_offline_button",
                        onClick = { mapStyle = RouteMapStyle.OFFLINE },
                        modifier = Modifier.weight(0.9f),
                    )
                }

                if (!isOnline && mapStyle == RouteMapStyle.OFFLINE) {
                    Text(
                        text = stringResource(R.string.tracking_offline_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetTextSecondary,
                    )
                }

                Text(
                    text = stringResource(R.string.tracking_map_tip),
                    style = MaterialTheme.typography.labelSmall,
                    color = VetTextSecondary,
                )

                // Interactive Map Container (enlarged to 470dp for comfortable viewing)
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(470.dp)
                        .testTag("route_map_container"),
                    shape = RoundedCornerShape(24.dp),
                    color = VetSurface,
                    border = BorderStroke(1.dp, VetCardBorder),
                    shadowElevation = 2.dp,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (useOnlineMap) {
                            VetLinkOsmRouteMap(
                                snapshot = snapshot,
                                mapStyle = mapStyle,
                                zoomInTick = zoomInTick,
                                zoomOutTick = zoomOutTick,
                                recenterTick = recenterTick,
                                customerTitle = stringResource(R.string.tracking_destination_label),
                                vetTitle = stringResource(R.string.tracking_vet_label),
                            )
                        } else {
                            VetLinkOfflineRouteMap(snapshot = snapshot)
                        }

                        // Expand to full-screen button (top-start)
                        Surface(
                            onClick = { isFullScreenMap = true },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(12.dp)
                                .heightIn(min = 48.dp)
                                .testTag("map_expand_button"),
                            shape = RoundedCornerShape(50),
                            color = VetNavy.copy(alpha = 0.90f),
                            shadowElevation = 3.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Fullscreen,
                                    contentDescription = stringResource(R.string.cd_expand_map),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.tracking_expand_map),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        // Floating map controls (large 58dp touch targets for effortless zooming)
                        if (useOnlineMap) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(18.dp),
                                    color = VetSurface.copy(alpha = 0.98f),
                                    border = BorderStroke(1.5.dp, VetCardBorder),
                                    shadowElevation = 6.dp,
                                ) {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        IconButton(
                                            onClick = { zoomInTick++ },
                                            modifier = Modifier
                                                .size(58.dp)
                                                .testTag("map_zoom_in_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = stringResource(R.string.cd_zoom_in),
                                                tint = VetNavy,
                                                modifier = Modifier.size(30.dp),
                                            )
                                        }
                                        HorizontalDivider(
                                            modifier = Modifier.width(34.dp),
                                            color = VetCardBorder,
                                        )
                                        IconButton(
                                            onClick = { zoomOutTick++ },
                                            modifier = Modifier
                                                .size(58.dp)
                                                .testTag("map_zoom_out_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Remove,
                                                contentDescription = stringResource(R.string.cd_zoom_out),
                                                tint = VetNavy,
                                                modifier = Modifier.size(30.dp),
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = VetSurface.copy(alpha = 0.98f),
                                    border = BorderStroke(1.5.dp, VetTeal.copy(alpha = 0.55f)),
                                    shadowElevation = 6.dp,
                                ) {
                                    IconButton(
                                        onClick = { recenterTick++ },
                                        modifier = Modifier
                                            .size(58.dp)
                                            .testTag("map_recenter_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.MyLocation,
                                            contentDescription = stringResource(R.string.cd_recenter_map),
                                            tint = VetTealDeep,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                }
                            }
                        }

                        // Legend pill top-end
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(12.dp),
                            shape = RoundedCornerShape(50),
                            color = VetSurface.copy(alpha = 0.94f),
                            border = BorderStroke(1.dp, VetCardBorder),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                LegendDot(color = VetTealDeep, label = stringResource(R.string.tracking_vet_label))
                                LegendDot(color = VetNavy, label = stringResource(R.string.tracking_destination_label))
                            }
                        }

                        if (useOnlineMap) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = VetSurface.copy(alpha = 0.85f),
                            ) {
                                Text(
                                    text = stringResource(
                                        if (mapStyle == RouteMapStyle.SATELLITE) {
                                            R.string.tracking_satellite_attribution
                                        } else {
                                            R.string.tracking_osm_attribution
                                        },
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VetTextSecondary,
                                )
                            }
                        }
                    }
                }

                // Bottom ETA & Controls Card
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = VetSurface,
                    border = BorderStroke(1.dp, VetCardBorder),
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
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = statusBg,
                            ) {
                                Text(
                                    text = statusLabel,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = statusTint,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                            Text(
                                text = activeRegionLabel,
                                style = MaterialTheme.typography.labelLarge,
                                color = VetTextSecondary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            MetricTile(
                                label = stringResource(R.string.tracking_eta_label),
                                value = if (snapshot.stage == ArrivalStage.ARRIVED) {
                                    stringResource(R.string.tracking_eta_arrived)
                                } else {
                                    stringResource(R.string.tracking_eta_minutes, snapshot.etaMinutes)
                                },
                                modifier = Modifier.weight(1f),
                            )
                            MetricTile(
                                label = stringResource(R.string.tracking_distance_label),
                                value = VetLinkTextLocalizer.distanceKm(snapshot.remainingDistanceKm, isEnglish),
                                modifier = Modifier.weight(1f),
                            )
                        }

                        LinearProgressIndicator(
                            progress = { snapshot.progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50)),
                            color = VetTeal,
                            trackColor = VetMintSoft,
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Button(
                                onClick = {
                                    if (progress >= 1f) {
                                        progress = 0f
                                        notifiedApproaching = false
                                        notifiedArrived = false
                                    }
                                    isPlaying = !isPlaying
                                },
                                modifier = Modifier
                                    .weight(1.3f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tracking_play_pause_button"),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = VetTeal,
                                    contentColor = Color.White,
                                ),
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(
                                        if (isPlaying) R.string.tracking_pause else R.string.tracking_play,
                                    ),
                                    fontWeight = FontWeight.Bold,
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    isPlaying = false
                                    progress = 0f
                                    notifiedApproaching = false
                                    notifiedArrived = false
                                },
                                modifier = Modifier
                                    .weight(0.9f)
                                    .heightIn(min = 48.dp)
                                    .testTag("tracking_reset_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, VetCardBorder),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Replay,
                                    contentDescription = null,
                                    tint = VetNavy,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.tracking_reset),
                                    color = VetNavy,
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                val opened = VetLinkRouteHelper.openExternalDirections(
                                    context = context,
                                    origin = snapshot.vetPosition,
                                    destination = snapshot.customerPosition,
                                )
                                mapsError = !opened
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .testTag("tracking_open_google_maps_button"),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, VetMintBorder),
                            colors = ButtonDefaults.outlinedButtonColors(
                                containerColor = VetMintSoft.copy(alpha = 0.5f),
                                contentColor = VetTealDeep,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Directions,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.tracking_open_google_maps),
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        if (mapsError) {
                            Text(
                                text = stringResource(R.string.tracking_maps_unavailable),
                                style = MaterialTheme.typography.bodySmall,
                                color = VetPeachAccent,
                            )
                        }
                    }
                }

                // Vet En-Route Confirmation + Gated Payment Methods reveal
                VetEnRouteConfirmationCard(
                    selectedVetName = selectedVetName,
                    selectedServiceTier = selectedServiceTier,
                    selectedVetRecord = selectedVetRecord,
                    activeServiceRequest = activeServiceRequest,
                    isCreatingRequest = isCreatingRequest,
                    requestFeedback = requestFeedback,
                    onSendRequestToVet = onSendRequestToVet,
                    isConfirmed = isVetEnRouteConfirmed || activeServiceRequest?.vetConfirmedEnRoute == true,
                    copiedAccountId = copiedAccountId,
                    onConfirm = {
                        onConfirmVetEnRoute()
                        if (progress < 1f) {
                            isPlaying = true
                        }
                    },
                    onReset = onResetVetConfirmation,
                    onOpenPayments = onOpenPayments,
                    onCopyAccount = copyAccountNumber,
                    onCopyDirectVetAccount = {
                        val vet = selectedVetRecord ?: return@VetEnRouteConfirmationCard
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                        clipboard?.setPrimaryClip(
                            ClipData.newPlainText(vet.payoutBankOrWallet, vet.payoutAccountNumber),
                        )
                        copiedAccountId = "direct_vet_${vet.id}"
                        Toast.makeText(
                            context,
                            if (isEnglish) "Copied ${vet.displayName}'s account number"
                            else "تم نسخ رقم حساب ${vet.displayName}",
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                )
                }
            }
        }
        item { VetLinkFooter(onBrandClick = onBack) }
    }

    if (isFullScreenMap) {
        Dialog(
            onDismissRequest = { isFullScreenMap = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(VetNavy)
                    .testTag("fullscreen_map_dialog"),
            ) {
                if (useOnlineMap) {
                    VetLinkOsmRouteMap(
                        snapshot = snapshot,
                        mapStyle = mapStyle,
                        zoomInTick = zoomInTick,
                        zoomOutTick = zoomOutTick,
                        recenterTick = recenterTick,
                        customerTitle = stringResource(R.string.tracking_destination_label),
                        vetTitle = stringResource(R.string.tracking_vet_label),
                    )
                } else {
                    VetLinkOfflineRouteMap(snapshot = snapshot)
                }

                // Top floating bar: layer switcher + close button
                Column(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = { isFullScreenMap = false },
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("map_collapse_button"),
                            shape = RoundedCornerShape(50),
                            color = VetNavy.copy(alpha = 0.92f),
                            shadowElevation = 4.dp,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.cd_collapse_map),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = stringResource(R.string.tracking_collapse_map),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = VetSurface.copy(alpha = 0.96f),
                            shadowElevation = 3.dp,
                        ) {
                            Text(
                                text = if (snapshot.stage == ArrivalStage.ARRIVED) {
                                    stringResource(R.string.tracking_eta_arrived)
                                } else {
                                    stringResource(R.string.tracking_eta_minutes, snapshot.etaMinutes) +
                                        " · " + VetLinkTextLocalizer.distanceKm(snapshot.remainingDistanceKm, isEnglish)
                                },
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = VetNavy,
                                fontWeight = FontWeight.ExtraBold,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        MapModePill(
                            label = stringResource(R.string.tracking_mode_satellite),
                            icon = Icons.Outlined.Public,
                            selected = mapStyle == RouteMapStyle.SATELLITE,
                            tag = "fs_mode_satellite_button",
                            onClick = { mapStyle = RouteMapStyle.SATELLITE },
                            modifier = Modifier.weight(1.1f),
                        )
                        MapModePill(
                            label = stringResource(R.string.tracking_mode_streets),
                            icon = Icons.Outlined.Map,
                            selected = mapStyle == RouteMapStyle.STREETS,
                            tag = "fs_mode_streets_button",
                            onClick = { mapStyle = RouteMapStyle.STREETS },
                            modifier = Modifier.weight(0.95f),
                        )
                        MapModePill(
                            label = stringResource(R.string.tracking_mode_offline),
                            icon = Icons.Outlined.Layers,
                            selected = mapStyle == RouteMapStyle.OFFLINE,
                            tag = "fs_mode_offline_button",
                            onClick = { mapStyle = RouteMapStyle.OFFLINE },
                            modifier = Modifier.weight(0.9f),
                        )
                    }
                }

                // Bottom-start large zoom + recenter controls
                if (useOnlineMap) {
                    Column(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = VetSurface.copy(alpha = 0.98f),
                            border = BorderStroke(1.5.dp, VetCardBorder),
                            shadowElevation = 6.dp,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(
                                    onClick = { zoomInTick++ },
                                    modifier = Modifier.size(62.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Add,
                                        contentDescription = stringResource(R.string.cd_zoom_in),
                                        tint = VetNavy,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                                HorizontalDivider(
                                    modifier = Modifier.width(38.dp),
                                    color = VetCardBorder,
                                )
                                IconButton(
                                    onClick = { zoomOutTick++ },
                                    modifier = Modifier.size(62.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Remove,
                                        contentDescription = stringResource(R.string.cd_zoom_out),
                                        tint = VetNavy,
                                        modifier = Modifier.size(32.dp),
                                    )
                                }
                            }
                        }
                        Surface(
                            shape = CircleShape,
                            color = VetSurface.copy(alpha = 0.98f),
                            border = BorderStroke(1.5.dp, VetTeal.copy(alpha = 0.55f)),
                            shadowElevation = 6.dp,
                        ) {
                            IconButton(
                                onClick = { recenterTick++ },
                                modifier = Modifier.size(62.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MyLocation,
                                    contentDescription = stringResource(R.string.cd_recenter_map),
                                    tint = VetTealDeep,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VetEnRouteConfirmationCard(
    selectedVetName: String?,
    selectedServiceTier: VetServiceTier,
    selectedVetRecord: VetProfileRecord?,
    activeServiceRequest: ServiceRequestRecord?,
    isCreatingRequest: Boolean,
    requestFeedback: String?,
    onSendRequestToVet: () -> Unit,
    isConfirmed: Boolean,
    copiedAccountId: String?,
    onConfirm: () -> Unit,
    onReset: () -> Unit,
    onOpenPayments: () -> Unit,
    onCopyAccount: (PaymentAccount) -> Unit,
    onCopyDirectVetAccount: () -> Unit,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    val vetDisplayName = selectedVetName?.takeIf { it.isNotBlank() }
        ?: stringResource(R.string.confirm_vet_default_name)
    val vetConfirmedQuote = activeServiceRequest?.vetConfirmedEnRoute == true ||
        activeServiceRequest?.status == "accepted"
    val awaitingVetResponse = activeServiceRequest != null &&
        !vetConfirmedQuote &&
        activeServiceRequest.status in listOf("open", "scheduled")
    val displayedPriceSdg = activeServiceRequest
        ?.takeIf { it.quotedPriceSdg > 0L }
        ?.quotedPriceSdg?.toInt()
        ?: selectedVetRecord?.priceForTier(selectedServiceTier)
        ?: selectedServiceTier.defaultPriceSdg

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(22.dp),
            color = when {
                isConfirmed -> VetOliveTint
                awaitingVetResponse -> VetMintSoft
                else -> VetSurface
            },
            border = BorderStroke(
                width = 1.dp,
                color = when {
                    isConfirmed -> VetOliveAccent.copy(alpha = 0.5f)
                    awaitingVetResponse -> VetTeal.copy(alpha = 0.55f)
                    else -> VetCardBorder
                },
            ),
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = if (isConfirmed) Icons.Outlined.CheckCircle else Icons.Outlined.AccountBalanceWallet,
                        contentDescription = null,
                        tint = if (isConfirmed) VetOliveAccent else VetTealDeep,
                        modifier = Modifier.size(24.dp),
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = stringResource(
                                when {
                                    vetConfirmedQuote -> R.string.tracking_vet_confirmed_title
                                    isConfirmed -> R.string.confirm_vet_done_title
                                    awaitingVetResponse -> R.string.tracking_waiting_vet_title
                                    else -> R.string.confirm_vet_section_title
                                },
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.ExtraBold,
                        )
                        Text(
                            text = vetDisplayName,
                            style = MaterialTheme.typography.bodySmall,
                            color = VetTextSecondary,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (selectedServiceTier.isEmergency) VetErrorBg else VetMintSoft,
                    border = BorderStroke(
                        1.dp,
                        if (selectedServiceTier.isEmergency) VetError.copy(alpha = 0.35f) else VetMintBorder,
                    ),
                ) {
                    val tierSummary = when {
                        vetConfirmedQuote -> stringResource(
                            R.string.tracking_vet_confirmed_amount,
                            VetLinkTextLocalizer.sdg(displayedPriceSdg, isEnglish),
                        )
                        selectedVetRecord != null -> stringResource(
                            R.string.selected_tier_summary,
                            selectedServiceTier.displayTitle(isEnglish),
                            VetLinkTextLocalizer.sdg(displayedPriceSdg, isEnglish),
                        )
                        else -> stringResource(
                            R.string.selected_tier_cap_summary,
                            selectedServiceTier.displayTitle(isEnglish),
                            VetLinkTextLocalizer.sdg(selectedServiceTier.minPriceSdg, isEnglish),
                            VetLinkTextLocalizer.sdg(selectedServiceTier.maxPriceSdg, isEnglish),
                        )
                    }
                    Text(
                        text = tierSummary,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        style = MaterialTheme.typography.labelMedium,
                        color = VetNavy,
                        fontWeight = FontWeight.Bold,
                    )
                }

                if (vetConfirmedQuote && !activeServiceRequest?.vetPriceNote.isNullOrBlank()) {
                    Text(
                        text = activeServiceRequest?.vetPriceNote.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = VetNavy,
                        fontWeight = FontWeight.Medium,
                    )
                }

                if (awaitingVetResponse) {
                    Text(
                        text = stringResource(R.string.tracking_waiting_vet_body, vetDisplayName),
                        style = MaterialTheme.typography.bodySmall,
                        color = VetTextSecondary,
                    )
                } else if (!isConfirmed) {
                    if (selectedVetRecord != null) {
                        Button(
                            onClick = onSendRequestToVet,
                            enabled = !isCreatingRequest,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("send_request_to_vet_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VetTeal,
                                contentColor = Color.White,
                            ),
                        ) {
                            Text(
                                text = stringResource(R.string.tracking_send_request_cta),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (requestFeedback != null) {
                            Text(
                                text = requestFeedback,
                                style = MaterialTheme.typography.bodySmall,
                                color = VetTealDeep,
                                fontWeight = FontWeight.Medium,
                            )
                        }
                    } else {
                        Text(
                            text = stringResource(R.string.confirm_vet_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = VetTextSecondary,
                        )
                        Button(
                            onClick = onConfirm,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .testTag("confirm_vet_en_route_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VetTeal,
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CheckCircle,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.confirm_vet_button),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Button(
                            onClick = onOpenPayments,
                            modifier = Modifier
                                .weight(1.4f)
                                .heightIn(min = 48.dp)
                                .testTag("open_payments_after_confirm_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VetNavy,
                                contentColor = Color.White,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AccountBalanceWallet,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.confirm_vet_open_payments),
                                fontWeight = FontWeight.Bold,
                            )
                        }
                        if (!vetConfirmedQuote) {
                            OutlinedButton(
                                onClick = onReset,
                                modifier = Modifier
                                    .weight(0.8f)
                                    .heightIn(min = 48.dp)
                                    .testTag("reset_vet_confirmation_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, VetCardBorder),
                            ) {
                                Text(
                                    text = stringResource(R.string.confirm_vet_reset),
                                    color = VetNavy,
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = isConfirmed,
            enter = fadeIn() + expandVertically(),
            exit = fadeOut() + shrinkVertically(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("payments_unlocked_section"),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (selectedVetRecord != null && selectedVetRecord.hasPayoutInfo) {
                    DirectVetPayoutCard(
                        vet = selectedVetRecord,
                        serviceTier = selectedServiceTier,
                        quotedPriceSdg = displayedPriceSdg,
                        isCopied = copiedAccountId == "direct_vet_${selectedVetRecord.id}",
                        onCopy = onCopyDirectVetAccount,
                    )
                }
                Text(
                    text = stringResource(R.string.vet_official_transfer_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = VetNavy,
                    fontWeight = FontWeight.ExtraBold,
                )
                vetPaymentAccounts.forEach { account ->
                    PaymentAccountCard(
                        account = account,
                        isCopied = copiedAccountId == account.id,
                        onCopy = { onCopyAccount(account) },
                    )
                }
                Text(
                    text = stringResource(R.string.payments_coming_soon_section),
                    style = MaterialTheme.typography.titleSmall,
                    color = VetNavy,
                    fontWeight = FontWeight.Bold,
                )
                comingSoonPaymentMethods.forEach { method ->
                    ComingSoonPaymentCard(method = method)
                }
            }
        }
    }
}

@Composable
private fun MapModePill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier
            .heightIn(min = 48.dp)
            .testTag(tag),
        shape = RoundedCornerShape(14.dp),
        color = if (selected) VetMintSoft else VetSurface,
        border = BorderStroke(1.dp, if (selected) VetTeal else VetCardBorder),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) VetTealDeep else VetTextSecondary,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = VetNavy,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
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
            color = VetNavy,
        )
    }
}

@Composable
private fun MetricTile(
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
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = VetTeal,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = VetTextMuted,
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = VetNavy,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}
