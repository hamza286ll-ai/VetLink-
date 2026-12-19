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
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Directions
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import com.example.ui.components.VetLinkFooter
import com.example.ui.components.VetLinkOfflineRouteMap
import com.example.ui.components.VetLinkOsmRouteMap
import com.example.ui.components.VetResponsiveContainer
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetPeachAccent
import com.example.ui.theme.VetPeachTint
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealDeep
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary
import com.example.ui.util.ArrivalStage
import com.example.ui.util.LocationUiState
import com.example.ui.util.VetLinkLocationHelper
import com.example.ui.util.VetLinkRouteHelper
import kotlinx.coroutines.delay

@Composable
fun VetLinkRouteTrackingScreen(
    selectedRegion: String,
    locationState: LocationUiState,
    onStageAlert: (stage: ArrivalStage, regionLabel: String, remainingDistanceText: String) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)
    val context = LocalContext.current

    val isOnline = remember(context) { VetLinkRouteHelper.isNetworkConnected(context) }
    var useOsmMap by remember(isOnline) { mutableStateOf(isOnline) }
    var isPlaying by remember { mutableStateOf(false) }
    var progress by remember { mutableFloatStateOf(0.18f) }
    var mapsError by remember { mutableStateOf(false) }
    var notifiedApproaching by remember { mutableStateOf(false) }
    var notifiedArrived by remember { mutableStateOf(false) }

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
    val activeRegionLabel = if (VetLinkLocationHelper.isAllRegions(selectedRegion)) {
        detectedLocation?.closestCityName ?: "الخرطوم"
    } else {
        selectedRegion
    }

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

                // Map mode switcher pill (Live OpenStreetMap vs Offline Schematic)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MapModePill(
                        label = stringResource(R.string.tracking_mode_osm),
                        icon = Icons.Outlined.Map,
                        selected = useOsmMap,
                        tag = "tracking_mode_osm_button",
                        onClick = { useOsmMap = true },
                        modifier = Modifier.weight(1f),
                    )
                    MapModePill(
                        label = stringResource(R.string.tracking_mode_offline),
                        icon = Icons.Outlined.Layers,
                        selected = !useOsmMap,
                        tag = "tracking_mode_offline_button",
                        onClick = { useOsmMap = false },
                        modifier = Modifier.weight(1f),
                    )
                }

                if (!isOnline && !useOsmMap) {
                    Text(
                        text = stringResource(R.string.tracking_offline_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetTextSecondary,
                    )
                }

                // Interactive Map Container
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .testTag("route_map_container"),
                    shape = RoundedCornerShape(24.dp),
                    color = VetSurface,
                    border = BorderStroke(1.dp, VetCardBorder),
                    shadowElevation = 2.dp,
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (useOsmMap) {
                            VetLinkOsmRouteMap(
                                snapshot = snapshot,
                                zoomInTick = zoomInTick,
                                zoomOutTick = zoomOutTick,
                                recenterTick = recenterTick,
                                customerTitle = stringResource(R.string.tracking_destination_label),
                                vetTitle = stringResource(R.string.tracking_vet_label),
                            )
                        } else {
                            VetLinkOfflineRouteMap(snapshot = snapshot)
                        }

                        // Floating map controls (Google-Maps-style)
                        if (useOsmMap) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = VetSurface.copy(alpha = 0.96f),
                                    border = BorderStroke(1.dp, VetCardBorder),
                                    shadowElevation = 2.dp,
                                ) {
                                    Column {
                                        IconButton(
                                            onClick = { zoomInTick++ },
                                            modifier = Modifier.testTag("map_zoom_in_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Add,
                                                contentDescription = stringResource(R.string.cd_zoom_in),
                                                tint = VetNavy,
                                            )
                                        }
                                        IconButton(
                                            onClick = { zoomOutTick++ },
                                            modifier = Modifier.testTag("map_zoom_out_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Remove,
                                                contentDescription = stringResource(R.string.cd_zoom_out),
                                                tint = VetNavy,
                                            )
                                        }
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = VetSurface.copy(alpha = 0.96f),
                                    border = BorderStroke(1.dp, VetCardBorder),
                                    shadowElevation = 2.dp,
                                ) {
                                    IconButton(
                                        onClick = { recenterTick++ },
                                        modifier = Modifier.testTag("map_recenter_button"),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.MyLocation,
                                            contentDescription = stringResource(R.string.cd_recenter_map),
                                            tint = VetTealDeep,
                                        )
                                    }
                                }
                            }
                        }

                        // Legend pill top-start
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

                        if (useOsmMap) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(10.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = VetSurface.copy(alpha = 0.85f),
                            ) {
                                Text(
                                    text = stringResource(R.string.tracking_osm_attribution),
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
                                value = VetLinkLocationHelper.formatDistanceKm(snapshot.remainingDistanceKm),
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
                }
            }
        }
        item { VetLinkFooter(onBrandClick = onBack) }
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
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) VetTealDeep else VetTextSecondary,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = VetNavy,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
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
