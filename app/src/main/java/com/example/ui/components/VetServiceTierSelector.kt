package com.example.ui.components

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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.Vaccines
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.data.VetAvailabilityLogic
import com.example.ui.data.VetServiceTier
import com.example.ui.theme.VetCanvas
import com.example.ui.theme.VetCardBorder
import com.example.ui.theme.VetError
import com.example.ui.theme.VetErrorBg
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
import com.example.ui.util.LocalAppLanguage
import com.example.ui.util.VetLinkTextLocalizer
import com.example.ui.util.displaySubtitle
import com.example.ui.util.displayTitle

/**
 * Service tier picker ordered from cheapest (Consultation) to mid (Routine & Vaccination)
 * to urgent (Emergency — dispatches the nearest online verified vet immediately).
 */
@Composable
fun VetServiceTierSelector(
    selectedTier: VetServiceTier,
    onSelectTier: (VetServiceTier) -> Unit,
    modifier: Modifier = Modifier,
    onEmergencyDispatch: (() -> Unit)? = null,
    emergencyFeedback: String? = null,
) {
    val isEnglish = LocalAppLanguage.current.isEnglish
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("service_tier_selector_card"),
        shape = RoundedCornerShape(22.dp),
        color = VetSurface,
        border = BorderStroke(1.dp, VetCardBorder),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(VetMintSoft),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MedicalServices,
                        contentDescription = null,
                        tint = VetTealDeep,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                    Text(
                        text = stringResource(R.string.tier_selector_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = VetNavy,
                        fontWeight = FontWeight.ExtraBold,
                    )
                    Text(
                        text = stringResource(R.string.tier_selector_subtitle),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetTextSecondary,
                    )
                }
            }

            VetServiceTier.entries.forEach { tier ->
                val isSelected = selectedTier == tier
                val icon = when (tier) {
                    VetServiceTier.CONSULTATION -> Icons.Outlined.Forum
                    VetServiceTier.ROUTINE -> Icons.Outlined.Vaccines
                    VetServiceTier.EMERGENCY -> Icons.Outlined.Bolt
                }
                val accentColor = when (tier) {
                    VetServiceTier.CONSULTATION -> VetTealDeep
                    VetServiceTier.ROUTINE -> VetPeachAccent
                    VetServiceTier.EMERGENCY -> VetError
                }
                val selectedBg = when (tier) {
                    VetServiceTier.CONSULTATION -> VetMintSoft
                    VetServiceTier.ROUTINE -> VetPeachTint
                    VetServiceTier.EMERGENCY -> VetErrorBg
                }
                val selectedBorder = when (tier) {
                    VetServiceTier.CONSULTATION -> VetTeal
                    VetServiceTier.ROUTINE -> VetPeachAccent
                    VetServiceTier.EMERGENCY -> VetError
                }

                Surface(
                    onClick = { onSelectTier(tier) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .testTag("service_tier_${tier.wireValue}"),
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) selectedBg else VetCanvas,
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) selectedBorder else VetCardBorder,
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (isSelected) Color.White.copy(alpha = 0.85f) else VetSurface,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tier.displayTitle(isEnglish),
                                tint = accentColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = tier.displayTitle(isEnglish),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VetNavy,
                                    fontWeight = FontWeight.ExtraBold,
                                )
                                if (tier == VetServiceTier.CONSULTATION) {
                                    TierMiniBadge(
                                        text = stringResource(R.string.tier_cheapest_badge),
                                        bg = VetMintSoft,
                                        border = VetMintBorder,
                                        fg = VetTealDeep,
                                    )
                                } else if (tier.isEmergency) {
                                    TierMiniBadge(
                                        text = stringResource(R.string.tier_urgent_badge),
                                        bg = VetErrorBg,
                                        border = VetError.copy(alpha = 0.4f),
                                        fg = VetError,
                                    )
                                }
                            }
                            Text(
                                text = tier.displaySubtitle(isEnglish),
                                style = MaterialTheme.typography.labelSmall,
                                color = VetTextSecondary,
                            )
                            Text(
                                text = stringResource(
                                    R.string.tier_price_range_label,
                                    VetLinkTextLocalizer.sdg(tier.minPriceSdg, isEnglish),
                                    VetLinkTextLocalizer.sdg(tier.maxPriceSdg, isEnglish),
                                ),
                                style = MaterialTheme.typography.labelSmall,
                                color = accentColor,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        Icon(
                            imageVector = if (isSelected) Icons.Outlined.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                            contentDescription = null,
                            tint = if (isSelected) selectedBorder else VetTextMuted,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedTier == VetServiceTier.CONSULTATION,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("online_consultation_note"),
                    shape = RoundedCornerShape(12.dp),
                    color = VetMintSoft,
                    border = BorderStroke(1.dp, VetMintBorder),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Forum,
                            contentDescription = null,
                            tint = VetTealDeep,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = stringResource(R.string.tier_online_same_price_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = VetNavy,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = selectedTier.isEmergency && onEmergencyDispatch != null,
                enter = fadeIn() + expandVertically(),
                exit = fadeOut() + shrinkVertically(),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Button(
                        onClick = { onEmergencyDispatch?.invoke() },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("emergency_dispatch_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VetError,
                            contentColor = Color.White,
                        ),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Bolt,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.emergency_dispatch_cta),
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                    Text(
                        text = stringResource(R.string.emergency_dispatch_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = VetTextSecondary,
                    )
                }
            }

            if (selectedTier.isEmergency && !emergencyFeedback.isNullOrBlank()) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("emergency_feedback_card"),
                    shape = RoundedCornerShape(12.dp),
                    color = VetErrorBg,
                    border = BorderStroke(1.dp, VetError.copy(alpha = 0.35f)),
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = null,
                            tint = VetError,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = emergencyFeedback,
                            style = MaterialTheme.typography.bodySmall,
                            color = VetNavy,
                            fontWeight = FontWeight.Medium,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TierMiniBadge(
    text: String,
    bg: Color,
    border: Color,
    fg: Color,
) {
    Surface(
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, border),
    ) {
        Text(
            text = text,
            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            fontWeight = FontWeight.Bold,
        )
    }
}
