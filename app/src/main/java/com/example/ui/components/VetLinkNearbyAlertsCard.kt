package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.LocationOff
import androidx.compose.material.icons.outlined.Map
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetDivider
import com.example.ui.theme.VetError
import com.example.ui.theme.VetErrorBg
import com.example.ui.theme.VetMintBorder
import com.example.ui.theme.VetMintSoft
import com.example.ui.theme.VetNavy
import com.example.ui.theme.VetSurface
import com.example.ui.theme.VetTeal
import com.example.ui.theme.VetTealDeep
import com.example.ui.theme.VetTextMuted
import com.example.ui.theme.VetTextSecondary
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.LocationUiState
import com.example.ui.util.NotificationUiStatus
import com.example.ui.util.VetLinkLocationHelper
import com.example.ui.util.VetLinkNotificationHelper
import com.example.ui.util.VetLinkTextLocalizer
import kotlin.math.roundToInt

@Composable
fun VetLinkNearbyAlertsCard(
    locationState: LocationUiState,
    nearbyAlertsEnabled: Boolean,
    notificationStatus: NotificationUiStatus,
    onRequestLocation: () -> Unit,
    onToggleAlerts: (Boolean) -> Unit,
    onSendTestNotification: () -> Unit,
    onOpenRouteTracking: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Header
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = stringResource(R.string.nearby_card_kicker),
                    style = MaterialTheme.typography.labelLarge,
                    color = VetTeal,
                    fontWeight = FontWeight.SemiBold,
                )
                Text(
                    text = stringResource(R.string.nearby_card_title),
                    style = MaterialTheme.typography.titleLarge,
                    color = VetNavy,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = stringResource(R.string.nearby_card_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = VetTextSecondary,
                )
            }

            // Location Section
            val isLocating = locationState is LocationUiState.Locating
            val locationHasIssue = locationState is LocationUiState.PermissionDenied ||
                locationState is LocationUiState.LocationDisabled ||
                locationState is LocationUiState.Unavailable

            val locationBg = when {
                locationState is LocationUiState.Detected -> VetMintSoft
                locationHasIssue -> VetErrorBg
                else -> VetCanvas
            }
            val locationTint = when {
                locationState is LocationUiState.Detected -> VetTealDeep
                locationHasIssue -> VetError
                else -> VetTeal
            }

            val locationStatusText = when (locationState) {
                LocationUiState.Idle -> stringResource(R.string.location_idle_desc)
                LocationUiState.Locating -> stringResource(R.string.location_detecting)
                LocationUiState.PermissionDenied -> stringResource(R.string.location_permission_denied)
                LocationUiState.LocationDisabled -> stringResource(R.string.location_disabled)
                LocationUiState.Unavailable -> stringResource(R.string.location_unavailable)
                is LocationUiState.Detected -> {
                    val isEnglish = LocalAppLanguage.current.isEnglish
                    val result = locationState.result
                    val distanceText = VetLinkTextLocalizer.distanceKm(result.distanceToRegionKm, isEnglish)
                    val base = if (result.isWithinCoverageArea) {
                        stringResource(
                            R.string.location_detected_summary,
                            VetLinkTextLocalizer.region(result.nearestRegion, isEnglish),
                            distanceText,
                        )
                    } else {
                        stringResource(
                            R.string.location_outside_coverage,
                            VetLinkTextLocalizer.region(result.closestCityName, isEnglish),
                            distanceText,
                        )
                    }
                    val accuracySuffix = result.accuracyMeters?.let { meters ->
                        stringResource(R.string.location_accuracy_approx, meters.roundToInt())
                    }.orEmpty()
                    base + accuracySuffix
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(locationBg),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (locationHasIssue) Icons.Outlined.LocationOff else Icons.Outlined.MyLocation,
                            contentDescription = stringResource(R.string.cd_location_icon),
                            tint = locationTint,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.location_row_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = locationStatusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = if (locationHasIssue) VetError else VetTextSecondary,
                        )
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val stackButtons = maxWidth < 310.dp &&
                        (locationState is LocationUiState.LocationDisabled || locationState is LocationUiState.PermissionDenied)

                    val primaryLocationButton: @Composable (Modifier) -> Unit = { btnMod ->
                        Button(
                            onClick = onRequestLocation,
                            enabled = !isLocating,
                            modifier = btnMod
                                .heightIn(min = 48.dp)
                                .testTag("detect_location_button"),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = VetTeal,
                                contentColor = Color.White,
                            ),
                        ) {
                            if (isLocating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.location_detecting),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            } else {
                                Icon(
                                    imageVector = Icons.Outlined.MyLocation,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(
                                        if (locationHasIssue) R.string.location_retry
                                        else R.string.location_detect_button,
                                    ),
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    val secondaryActionButton: @Composable (Modifier) -> Unit = { btnMod ->
                        if (locationState is LocationUiState.LocationDisabled) {
                            OutlinedButton(
                                onClick = { VetLinkLocationHelper.openLocationSettings(context) },
                                modifier = btnMod
                                    .heightIn(min = 48.dp)
                                    .testTag("open_location_settings_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, VetCardBorder),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Settings,
                                    contentDescription = null,
                                    tint = VetNavy,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = stringResource(R.string.location_open_settings),
                                    color = VetNavy,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        } else if (locationState is LocationUiState.PermissionDenied) {
                            OutlinedButton(
                                onClick = { VetLinkLocationHelper.openAppSettings(context) },
                                modifier = btnMod
                                    .heightIn(min = 48.dp)
                                    .testTag("open_app_settings_button"),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, VetCardBorder),
                            ) {
                                Text(
                                    text = stringResource(R.string.location_open_app_settings),
                                    color = VetNavy,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }

                    if (stackButtons) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            primaryLocationButton(Modifier.fillMaxWidth())
                            secondaryActionButton(Modifier.fillMaxWidth())
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            primaryLocationButton(Modifier.weight(1f))
                            secondaryActionButton(Modifier)
                        }
                    }
                }
            }

            HorizontalDivider(color = VetDivider, thickness = 1.dp)

            // Notifications Section
            val notificationHasIssue = notificationStatus is NotificationUiStatus.PermissionDenied ||
                notificationStatus is NotificationUiStatus.SystemDisabled

            val notificationStatusText = when (notificationStatus) {
                NotificationUiStatus.Off -> stringResource(R.string.notifications_row_off)
                NotificationUiStatus.Enabled -> stringResource(R.string.notifications_row_enabled)
                NotificationUiStatus.TestSent -> stringResource(R.string.notifications_test_sent)
                NotificationUiStatus.PermissionDenied -> stringResource(R.string.notifications_permission_denied)
                NotificationUiStatus.SystemDisabled -> stringResource(R.string.notifications_system_disabled)
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                when {
                                    notificationHasIssue -> VetErrorBg
                                    nearbyAlertsEnabled -> VetMintSoft
                                    else -> VetCanvas
                                },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = if (nearbyAlertsEnabled && !notificationHasIssue) {
                                Icons.Outlined.NotificationsActive
                            } else {
                                Icons.Outlined.NotificationsOff
                            },
                            contentDescription = stringResource(R.string.cd_notifications_icon),
                            tint = when {
                                notificationHasIssue -> VetError
                                nearbyAlertsEnabled -> VetTealDeep
                                else -> VetTextMuted
                            },
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.notifications_row_title),
                            style = MaterialTheme.typography.titleMedium,
                            color = VetNavy,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = notificationStatusText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = when {
                                notificationHasIssue -> VetError
                                notificationStatus is NotificationUiStatus.TestSent -> VetTealDeep
                                else -> VetTextSecondary
                            },
                        )
                    }

                    Switch(
                        checked = nearbyAlertsEnabled,
                        onCheckedChange = onToggleAlerts,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("nearby_alerts_switch"),
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = VetTeal,
                            uncheckedThumbColor = VetSurface,
                            uncheckedTrackColor = VetCardBorder,
                        ),
                    )
                }

                if (nearbyAlertsEnabled && !notificationHasIssue) {
                    OutlinedButton(
                        onClick = onSendTestNotification,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("send_test_notification_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, VetMintBorder),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = VetMintSoft.copy(alpha = 0.55f),
                            contentColor = VetTealDeep,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.notifications_test_button),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                } else if (notificationHasIssue) {
                    OutlinedButton(
                        onClick = { VetLinkNotificationHelper.openNotificationSettings(context) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("open_notification_settings_button"),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, VetCardBorder),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Settings,
                            contentDescription = null,
                            tint = VetNavy,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.notifications_open_settings),
                            color = VetNavy,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }
            }

            // Route tracking preview button
            OutlinedButton(
                onClick = onOpenRouteTracking,
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp)
                    .testTag("nearby_open_tracking_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, VetMintBorder),
                colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = VetMintSoft.copy(alpha = 0.5f),
                    contentColor = VetTealDeep,
                ),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Map,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.tracking_home_cta),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                )
            }

            // Privacy pill
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = VetCanvas,
                border = BorderStroke(1.dp, VetCardBorder),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.VerifiedUser,
                        contentDescription = null,
                        tint = VetTeal,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.nearby_privacy_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = VetTextSecondary,
                    )
                }
            }
        }
    }
}
